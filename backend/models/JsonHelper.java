package models;

/**
 * Pure Java JSON and pipe-delimiter utility with zero Java Collections usage.
 */
public class JsonHelper {

    public static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"':  sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 32) {
                        sb.append(' ');
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    public static String jsonStr(String value) {
        return "\"" + escapeJson(value == null ? "" : value) + "\"";
    }

    public static String sanitizePipe(String value) {
        if (value == null) return "";
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }

    public static String[] splitPipe(String line, int minFields) {
        String[] raw = new String[minFields];
        int idx = 0;
        int start = 0;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '|') {
                if (idx < minFields - 1) {
                    raw[idx++] = line.substring(start, i);
                    start = i + 1;
                }
            }
        }
        if (idx < minFields) {
            raw[idx++] = start <= line.length() ? line.substring(start) : "";
        }
        while (idx < minFields) {
            raw[idx++] = "";
        }
        return raw;
    }

    public static int parseIntSafe(String text, int fallback) {
        if (text == null || text.trim().isEmpty()) return fallback;
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean parseBoolSafe(String text, boolean fallback) {
        if (text == null || text.trim().isEmpty()) return fallback;
        String t = text.trim().toLowerCase();
        if ("true".equals(t) || "1".equals(t) || "yes".equals(t)) return true;
        if ("false".equals(t) || "0".equals(t) || "no".equals(t)) return false;
        return fallback;
    }

    /**
     * Extracts a JSON string, number, or boolean value by key from a flat or nested JSON payload.
     */
    /**
     * Like extractField, but returns the COMPLETE raw JSON value for arrays and objects
     * (brace/bracket balanced) instead of truncating at the first comma. Needed for
     * structured payloads like the RAFIQ conversation history.
     */
    public static String extractJsonValue(String json, String key) {
        if (json == null || key == null) return "";
        String needle = "\"" + key + "\"";
        int keyPos = json.indexOf(needle);
        while (keyPos != -1) {
            int colon = skipWhitespace(json, keyPos + needle.length());
            if (colon < json.length() && json.charAt(colon) == ':') {
                int valStart = skipWhitespace(json, colon + 1);
                if (valStart >= json.length()) return "";
                char first = json.charAt(valStart);
                if (first == '[' || first == '{') {
                    // Balanced scan for the matching close
                    char open = first;
                    char close = (open == '[') ? ']' : '}';
                    int depth = 0;
                    boolean inString = false;
                    int i = valStart;
                    while (i < json.length()) {
                        char c = json.charAt(i);
                        if (inString) {
                            if (c == 92) { i += 2; continue; }  // 92 = backslash
                            if (c == '"') inString = false;
                        } else {
                            if (c == '"') inString = true;
                            else if (c == open) depth++;
                            else if (c == close) {
                                depth--;
                                if (depth == 0) return json.substring(valStart, i + 1).trim();
                            }
                        }
                        i++;
                    }
                    return "";
                }
                // Strings/numbers/null fall back to the simple extractor
                return extractField(json, key);
            }
            keyPos = json.indexOf(needle, keyPos + needle.length());
        }
        return "";
    }

    public static String extractField(String json, String key) {
        if (json == null || key == null) return "";
        String needle = "\"" + key + "\"";
        int keyPos = json.indexOf(needle);
        while (keyPos != -1) {
            int colon = skipWhitespace(json, keyPos + needle.length());
            if (colon < json.length() && json.charAt(colon) == ':') {
                int valStart = skipWhitespace(json, colon + 1);
                if (valStart >= json.length()) return "";
                char first = json.charAt(valStart);
                if (first == '"') {
                    return readJsonString(json, valStart + 1);
                } else if (first == 'n' && json.startsWith("null", valStart)) {
                    return "";
                } else {
                    int end = valStart;
                    while (end < json.length()) {
                        char ch = json.charAt(end);
                        if (ch == ',' || ch == '}' || ch == ']' || ch == '\n' || ch == '\r') break;
                        end++;
                    }
                    return json.substring(valStart, end).trim();
                }
            }
            keyPos = json.indexOf(needle, keyPos + needle.length());
        }
        return "";
    }

    private static int skipWhitespace(String s, int i) {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c != ' ' && c != '\t' && c != '\n' && c != '\r') break;
            i++;
        }
        return i;
    }

    private static String readJsonString(String s, int start) {
        StringBuilder out = new StringBuilder();
        boolean escaped = false;
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escaped) {
                switch (c) {
                    case 'n': out.append('\n'); break;
                    case 'r': out.append('\r'); break;
                    case 't': out.append('\t'); break;
                    case '"': out.append('"'); break;
                    case '\\': out.append('\\'); break;
                    case '/': out.append('/'); break;
                    default: out.append(c);
                }
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                return out.toString();
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Returns the JSON object or array that starts at {@code openIndex}, or "" if it is unbalanced.
     * String contents are skipped so braces inside text do not end the slice.
     */
    public static String sliceJsonContainer(String s, int openIndex) {
        if (s == null || openIndex < 0 || openIndex >= s.length()) return "";
        char open = s.charAt(openIndex);
        char close = open == '{' ? '}' : open == '[' ? ']' : 0;
        if (close == 0) return "";
        int depth = 0;
        boolean inString = false;
        for (int i = openIndex; i < s.length(); i++) {
            char c = s.charAt(i);
            if (inString) {
                if (c == '\\') { i++; continue; }
                if (c == '"') inString = false;
            } else if (c == '"') {
                inString = true;
            } else if (c == open) {
                depth++;
            } else if (c == close) {
                depth--;
                if (depth == 0) return s.substring(openIndex, i + 1);
            }
        }
        return "";
    }

    /**
     * Returns the index-th top-level object inside a JSON array, or null when there is no such object.
     * Nested objects stay inside the parent slice; they are not returned as their own entries.
     */
    public static String nthObject(String arrayJson, int index) {
        if (arrayJson == null || index < 0) return null;
        int i = 0;
        int found = 0;
        boolean inString = false;
        while (i < arrayJson.length()) {
            char c = arrayJson.charAt(i);
            if (inString) {
                if (c == '\\') { i += 2; continue; }
                if (c == '"') inString = false;
                i++;
                continue;
            }
            if (c == '"') {
                inString = true;
                i++;
                continue;
            }
            if (c == '{') {
                String obj = sliceJsonContainer(arrayJson, i);
                if (obj.isEmpty()) return null;
                if (found == index) return obj;
                found++;
                i += obj.length();
                continue;
            }
            i++;
        }
        return null;
    }

    public static String stringArrayToJson(String csv) {
        if (csv == null || csv.trim().isEmpty()) return "[]";
        String[] parts = csv.split(",");
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (!p.isEmpty()) {
                if (!first) sb.append(",");
                sb.append(jsonStr(p));
                first = false;
            }
        }
        sb.append("]");
        return sb.toString();
    }
}
