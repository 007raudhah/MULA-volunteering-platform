package core;

import models.JsonHelper;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Gemini REST client. Conversation turns are sent as a contents array.
 * Failures are logged; this class does not invent a reply.
 */
public class GeminiClient {

    public static final class ModelTurn {
        public final String text;
        public final String functionName;
        public final String functionArgsJson;
        public final String modelContentJson;
        public final String errorDetail;

        private ModelTurn(String text, String functionName, String functionArgsJson,
                          String modelContentJson, String errorDetail) {
            this.text = text == null ? "" : text;
            this.functionName = functionName == null ? "" : functionName;
            this.functionArgsJson = functionArgsJson == null ? "" : functionArgsJson;
            this.modelContentJson = modelContentJson == null ? "" : modelContentJson;
            this.errorDetail = errorDetail;
        }

        public static ModelTurn error(String detail) {
            return new ModelTurn("", "", "", "", detail);
        }

        public static ModelTurn ok(String text, String functionName, String functionArgsJson, String modelContentJson) {
            return new ModelTurn(text, functionName, functionArgsJson, modelContentJson, null);
        }

        public boolean hasFunctionCall() {
            return functionName != null && !functionName.isEmpty();
        }
    }

    private final String apiKey;
    private final HttpClient httpClient;

    public GeminiClient() {
        this.apiKey = resolveApiKey();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        if (!isLiveKeyConfigured()) {
            System.out.println("[Gemini] GEMINI_API_KEY is missing. Live calls will fail until it is set.");
        }
    }

    private String resolveApiKey() {
        String envKey = System.getenv("GEMINI_API_KEY");
        if (envKey != null && !envKey.trim().isEmpty()) {
            return envKey.trim();
        }
        String[] paths = {".env", "../.env"};
        for (int i = 0; i < paths.length; i++) {
            File envFile = new File(paths[i]);
            if (envFile.exists() && envFile.isFile()) {
                try (BufferedReader br = new BufferedReader(
                        new java.io.InputStreamReader(new java.io.FileInputStream(envFile), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String value = extractEnvValue(line, "GEMINI_API_KEY");
                        if (!value.isEmpty()) {
                            return value;
                        }
                    }
                } catch (IOException e) {
                    System.out.println("[Gemini] Could not read " + envFile.getPath() + ": " + e.getMessage());
                }
            }
        }
        return "";
    }

    /**
     * Parses one .env line for the given key. Tolerates a UTF-8 BOM, an optional
     * "export " prefix, whitespace around "=", inline comments (outside quotes),
     * and single/double-quoted values. Returns "" when the line does not define
     * the key. The value is never logged or exposed elsewhere.
     */
    static String extractEnvValue(String rawLine, String key) {
        if (rawLine == null) return "";
        String line = rawLine;
        // Strip a UTF-8 BOM if the file was saved with one
        if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
            line = line.substring(1);
        }
        line = line.trim();
        if (line.isEmpty() || line.startsWith("#")) return "";
        if (line.startsWith("export ")) line = line.substring(7).trim();
        int eq = line.indexOf('=');
        if (eq <= 0) return "";
        String k = line.substring(0, eq).trim();
        if (!k.equals(key)) return "";
        String v = line.substring(eq + 1).trim();
        // Strip an inline comment outside quotes (e.g. KEY=value # comment)
        if (v.length() > 1 && v.charAt(0) != '"' && v.charAt(0) != '\'') {
            int hash = v.indexOf(" #");
            if (hash != -1) v = v.substring(0, hash).trim();
        }
        // Remove matching surrounding quotes
        if (v.length() >= 2 && ((v.charAt(0) == '"' && v.charAt(v.length() - 1) == '"')
                || (v.charAt(0) == '\'' && v.charAt(v.length() - 1) == '\''))) {
            v = v.substring(1, v.length() - 1).trim();
        }
        return v;
    }

    public boolean isLiveKeyConfigured() {
        return apiKey != null && !apiKey.isEmpty();
    }

    /**
     * Single-turn helper used by the admin copilot. Empty string means the call failed;
     * the failure is printed above the return.
     */
    public String generateReply(String systemPrompt, String userPrompt) {
        String contents = buildContentsJson("", userPrompt);
        ModelTurn turn = complete(systemPrompt, contents, null);
        if (turn.errorDetail != null || turn.text.isEmpty()) {
            return "";
        }
        return turn.text;
    }

    /**
     * Builds Gemini contents so the newest user utterance is the last turn.
     * Earlier turns are kept in order. Consecutive same-role turns are merged
     * instead of being dropped or written over the latest message.
     */
    public String buildContentsJson(String historyJson, String latestUserMessage) {
        String[] roles = new String[24];
        String[] texts = new String[24];
        int n = 0;
        int index = 0;
        while (n < roles.length) {
            String obj = JsonHelper.nthObject(historyJson, index);
            if (obj == null) break;
            index++;
            String role = JsonHelper.extractField(obj, "role");
            String text = JsonHelper.extractField(obj, "text");
            if (text == null || text.trim().isEmpty()) continue;
            String geminiRole = ("assistant".equalsIgnoreCase(role) || "model".equalsIgnoreCase(role)
                    || "rafiq".equalsIgnoreCase(role)) ? "model" : "user";
            if (n > 0 && geminiRole.equals(roles[n - 1])) {
                texts[n - 1] = texts[n - 1] + "\n" + text.trim();
            } else {
                roles[n] = geminiRole;
                texts[n] = text.trim();
                n++;
            }
        }

        String latest = latestUserMessage == null ? "" : latestUserMessage.trim();
        if (!latest.isEmpty()) {
            boolean alreadyLast = n > 0 && "user".equals(roles[n - 1]) && latest.equals(texts[n - 1]);
            if (!alreadyLast && n > 0 && "user".equals(roles[n - 1])) {
                texts[n - 1] = texts[n - 1] + "\n" + latest;
            } else if (!alreadyLast) {
                if (n >= roles.length) {
                    for (int k = 0; k < n - 2; k++) {
                        roles[k] = roles[k + 2];
                        texts[k] = texts[k + 2];
                    }
                    n -= 2;
                }
                roles[n] = "user";
                texts[n] = latest;
                n++;
            }
        }

        if (n > 0 && "model".equals(roles[0])) {
            for (int k = 0; k < n - 1; k++) {
                roles[k] = roles[k + 1];
                texts[k] = texts[k + 1];
            }
            n--;
        }
        if (n == 0) {
            roles[0] = "user";
            texts[0] = latest.isEmpty() ? "Hello" : latest;
            n = 1;
        }

        StringBuilder sb = new StringBuilder("[");
        for (int t = 0; t < n; t++) {
            if (t > 0) sb.append(',');
            sb.append("{\"role\":").append(JsonHelper.jsonStr(roles[t]))
                    .append(",\"parts\":[{\"text\":").append(JsonHelper.jsonStr(texts[t])).append("}]}");
        }
        sb.append(']');
        return sb.toString();
    }

    public ModelTurn complete(String systemPrompt, String contentsJson, String toolsJson) {
        if (!isLiveKeyConfigured()) {
            String msg = "GEMINI_API_KEY is not set, so no Gemini request was sent.";
            System.out.println("[Gemini] " + msg);
            return ModelTurn.error(msg);
        }
        String contents = (contentsJson == null || contentsJson.trim().isEmpty())
                ? buildContentsJson("", "") : contentsJson;
        try {
            ModelTurn turn = postOnce(systemPrompt, contents, toolsJson, true);
            if (turn.errorDetail != null && turn.errorDetail.contains("HTTP 400")
                    && turn.errorDetail.toLowerCase().contains("think")) {
                System.out.println("[Gemini] Retrying without thinkingConfig. First error: " + turn.errorDetail);
                turn = postOnce(systemPrompt, contents, toolsJson, false);
            }
            return turn;
        } catch (Exception e) {
            String msg = e.getClass().getName() + ": " + e.getMessage();
            System.out.println("[Gemini] API call failed: " + msg);
            e.printStackTrace(System.out);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return ModelTurn.error(msg);
        }
    }

    private ModelTurn postOnce(String systemPrompt, String contentsJson, String toolsJson, boolean disableThinking)
            throws IOException, InterruptedException {
        String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent?key=" + apiKey;
        StringBuilder body = new StringBuilder();
        body.append("{\"system_instruction\":{\"parts\":[{\"text\":")
                .append(JsonHelper.jsonStr(systemPrompt == null ? "" : systemPrompt))
                .append("}]},\"contents\":")
                .append(contentsJson);
        if (toolsJson != null && !toolsJson.trim().isEmpty()) {
            body.append(",\"tools\":").append(toolsJson);
        }
        body.append(",\"generationConfig\":{\"temperature\":0.7,\"maxOutputTokens\":1024");
        if (disableThinking) {
            body.append(",\"thinkingConfig\":{\"thinkingBudget\":0}");
        }
        body.append("}}");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        String responseBody = response.body() == null ? "" : response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String msg = "HTTP " + response.statusCode() + ": " + snippet(responseBody);
            System.out.println("[Gemini] " + msg);
            return ModelTurn.error(msg);
        }

        String text = extractAssistantText(responseBody);
        String functionCall = objectAfterKey(responseBody, "functionCall");
        String functionName = functionCall.isEmpty() ? "" : JsonHelper.extractField(functionCall, "name");
        String functionArgs = functionCall.isEmpty() ? "" : JsonHelper.extractJsonValue(functionCall, "args");
        if (functionArgs.isEmpty() && !functionName.isEmpty()) functionArgs = "{}";
        String modelContent = extractModelContent(responseBody);
        if (text.isEmpty() && functionName.isEmpty()) {
            System.out.println("[Gemini] HTTP 200 but no assistant text or functionCall. Body: " + snippet(responseBody));
        }
        return ModelTurn.ok(text, functionName, functionArgs, modelContent);
    }

    /** Last non-thought text parts. The first "text" field is often a thinking trace, not the reply. */
    private String extractAssistantText(String responseBody) {
        String content = extractModelContent(responseBody);
        if (content.isEmpty()) return "";
        String parts = arrayAfterKey(content, "parts");
        if (parts.isEmpty()) return JsonHelper.extractField(content, "text");
        StringBuilder out = new StringBuilder();
        int idx = 0;
        while (true) {
            String part = JsonHelper.nthObject(parts, idx);
            if (part == null) break;
            idx++;
            if (part.contains("\"functionCall\"")) continue;
            if (part.contains("\"thought\":true") || part.contains("\"thought\": true")) continue;
            String text = JsonHelper.extractField(part, "text");
            if (text.isEmpty()) continue;
            if (out.length() > 0) out.append('\n');
            out.append(text);
        }
        return out.toString().trim();
    }

    private String extractModelContent(String responseBody) {
        int from = 0;
        while (responseBody != null && from < responseBody.length()) {
            int key = responseBody.indexOf("\"content\"", from);
            if (key < 0) return "";
            int brace = responseBody.indexOf('{', key);
            if (brace < 0) return "";
            String obj = JsonHelper.sliceJsonContainer(responseBody, brace);
            if (obj.contains("\"parts\"")) return obj;
            from = brace + 1;
        }
        return "";
    }

    private String objectAfterKey(String json, String key) {
        return containerAfterKey(json, key, '{');
    }

    private String arrayAfterKey(String json, String key) {
        return containerAfterKey(json, key, '[');
    }

    private String containerAfterKey(String json, String key, char open) {
        if (json == null || key == null) return "";
        String needle = "\"" + key + "\"";
        int keyPos = json.indexOf(needle);
        while (keyPos != -1) {
            int colon = keyPos + needle.length();
            while (colon < json.length() && Character.isWhitespace(json.charAt(colon))) colon++;
            if (colon < json.length() && json.charAt(colon) == ':') {
                int val = colon + 1;
                while (val < json.length() && Character.isWhitespace(json.charAt(val))) val++;
                if (val < json.length() && json.charAt(val) == open) {
                    return JsonHelper.sliceJsonContainer(json, val);
                }
            }
            keyPos = json.indexOf(needle, keyPos + needle.length());
        }
        return "";
    }

    private String snippet(String text) {
        if (text == null) return "";
        String oneLine = text.replace('\n', ' ').replace('\r', ' ');
        return oneLine.length() > 400 ? oneLine.substring(0, 400) : oneLine;
    }
}
