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
 * Gemini API client with graceful offline/unconfigured fallback so RAFIQ and MULA AI Copilot
 * remain responsive both with and without GEMINI_API_KEY.
 */
public class GeminiClient {

    private final String apiKey;
    private final HttpClient httpClient;

    public GeminiClient() {
        this.apiKey = resolveApiKey();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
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
                try (BufferedReader br = new BufferedReader(new FileReader(envFile))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        String trimmed = line.trim();
                        if (trimmed.startsWith("GEMINI_API_KEY=")) {
                            return trimmed.substring("GEMINI_API_KEY=".length()).trim().replace("\"", "");
                        }
                    }
                } catch (IOException ignored) {
                }
            }
        }
        return "";
    }

    public boolean isLiveKeyConfigured() {
        return apiKey != null && !apiKey.isEmpty();
    }

    /**
     * Calls Gemini REST API when GEMINI_API_KEY is present; returns empty string on fallback.
     */
    public String generateReply(String systemPrompt, String userPrompt) {
        if (!isLiveKeyConfigured()) {
            return "";
        }
        try {
            String endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + apiKey;
            String body = "{"
                    + "\"system_instruction\":{\"parts\":[{\"text\":" + JsonHelper.jsonStr(systemPrompt) + "}]},"
                    + "\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":" + JsonHelper.jsonStr(userPrompt) + "}]}],"
                    + "\"generationConfig\":{\"temperature\":0.4,\"maxOutputTokens\":500}"
                    + "}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String extracted = JsonHelper.extractField(response.body(), "text");
                if (extracted != null && !extracted.isEmpty()) {
                    return extracted;
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
