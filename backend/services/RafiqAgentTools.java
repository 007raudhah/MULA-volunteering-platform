package services;

import core.FileManager;
import core.GeminiClient;
import exceptions.DataPersistenceException;
import models.JsonHelper;
import models.Programme;
import models.Registration;
import models.Volunteer;

/**
 * RAFIQ agentic tool layer: 4 locally-executed tools plus a multi-turn agent loop
 * that chains tool results and produces a unified JSON response for the chat UI.
 */
public class RafiqAgentTools {

    private final FileManager fm;
    private final GeminiClient gemini;

    public RafiqAgentTools(FileManager fm, GeminiClient gemini) {
        this.fm = fm;
        this.gemini = gemini;
    }

    /** Tool 1: weighted opportunity matchmaking with explicit AI match score. */
    public Programme searchOpportunities(Volunteer vol, String message, int[] scoreOut) {
        Programme best = null;
        int bestScore = -1;
        String lower = message == null ? "" : message.toLowerCase();
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;
            int score = calculateScore(vol, p);
            if (lower.contains("beach") || lower.contains("coastal") || lower.contains("cleanup") || lower.contains("mangrove")) {
                if (p.getTitle().toLowerCase().contains("beach") || p.getTitle().toLowerCase().contains("mangrove")) score += 20;
            } else if (lower.contains("tree") || lower.contains("forest") || lower.contains("nursery") || lower.contains("plant")) {
                if (p.getTitle().toLowerCase().contains("forest") || p.getTitle().toLowerCase().contains("nursery")) score += 20;
            } else if (lower.contains("food") || lower.contains("soup") || lower.contains("meal") || lower.contains("community") || lower.contains("homeless")) {
                if (p.getCategory().equalsIgnoreCase("Community Care")) score += 20;
            } else if (lower.contains("tutor") || lower.contains("stem") || lower.contains("teach") || lower.contains("school") || lower.contains("reading")) {
                if (p.getCategory().equalsIgnoreCase("Tutoring")) score += 20;
            } else if (lower.contains("animal") || lower.contains("shelter") || lower.contains("pet") || lower.contains("spca")) {
                if (p.getCategory().equalsIgnoreCase("Animal Welfare")) score += 20;
            }
            if (lower.contains("weekend")) {
                if (p.getTimeRange().toLowerCase().contains("am")) score += 8;
            }
            if (score > bestScore) { bestScore = score; best = p; }
        }
        scoreOut[0] = Math.min(99, Math.max(62, bestScore));
        return best;
    }

    /** Exclude programmes the volunteer already holds an active registration for. */
    public Programme searchOpportunities(Volunteer vol, String message, int[] scoreOut, String excludeUserId) {
        Programme best = searchOpportunities(vol, message, scoreOut);
        if (vol == null || best == null) return best;
        boolean alreadyRegistered = false;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getUserId().equalsIgnoreCase(excludeUserId)
                && r.getProgrammeId().equalsIgnoreCase(best.getProgrammeId())
                && !"CANCELLED".equalsIgnoreCase(r.getStatus())) { alreadyRegistered = true; break; }
        }
        if (alreadyRegistered) {
            // Find next-best match excluding registered programmes
            Programme alt = null;
            int altScore = -1;
            String lower = message == null ? "" : message.toLowerCase();
            for (int i = 0; i < fm.programmeCount; i++) {
                Programme p = fm.programmes[i];
                if (!p.isVerified()) continue;
                boolean skip = false;
                for (int j = 0; j < fm.registrationCount; j++) {
                    Registration r = fm.registrations[j];
                    if (r.getUserId().equalsIgnoreCase(excludeUserId)
                        && r.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())
                        && !"CANCELLED".equalsIgnoreCase(r.getStatus())) { skip = true; break; }
                }
                if (skip) continue;
                int score = calculateScore(vol, p);
                if (score > altScore) { altScore = score; alt = p; }
            }
            if (alt != null) { scoreOut[0] = Math.min(99, Math.max(62, altScore)); return alt; }
        }
        return best;
    }

    private int calculateScore(Volunteer vol, Programme p) {
        if (vol == null) return 70;
        int score = 70;
        String interests = vol.getInterests() == null ? "" : vol.getInterests().toLowerCase();
        if (!interests.isEmpty() && p.getCategory().toLowerCase().contains(interests.split(",")[0].trim())) score += 12;
        // preferredHub may hold multiple comma-separated hubs from onboarding (plain-array scan);
        // state-level selections match via the locations.txt dataset
        if (vol.getPreferredHub() != null && !vol.getPreferredHub().isEmpty()) {
            String[] hubs = vol.getPreferredHub().split(",");
            for (int i = 0; i < hubs.length; i++) {
                String hub = hubs[i].trim();
                if (p.getHub().equalsIgnoreCase(hub) || isHubInState(p.getHub(), hub)) { score += 10; break; }
            }
        }
        if (p.isProvidesMeals()) score += 4;
        return Math.min(99, score);
    }

    /** State-level hub matching against data/locations.txt via FileManager's loaded dataset. */
    private boolean isHubInState(String programmeHub, String stateSelection) {
        if (programmeHub == null || stateSelection == null) return false;
        String hub = programmeHub.trim();
        String sel = stateSelection.trim();
        if (hub.isEmpty() || sel.isEmpty() || hub.equalsIgnoreCase(sel)) return false;
        for (int i = 0; i < fm.locationCount; i++) {
            if (fm.locationNames[i].equalsIgnoreCase(hub)
                    && fm.locationStates[i].equalsIgnoreCase(sel)) {
                return true;
            }
        }
        return false;
    }

    /** Detects greetings / small talk that shouldn't trigger a matchmaking pitch. */
    private boolean isSmallTalk(String lower) {
        if (lower == null || lower.trim().isEmpty()) return true;
        String t = lower.trim();
        // Any intent-bearing word means it's a real query
        String[] intentWords = {"find", "cleanup", "register", "match", "programme", "event", "help",
            "beach", "shelter", "tree", "plant", "animal", "tutor", "stem", "food", "meal", "volunteer",
            "qr", "pass", "status", "book", "join", "weekend", "halal", "species", "seedling"};
        for (String w : intentWords) {
            if (t.contains(w)) return false;
        }
        // Greeting-ish or very short without any real request = small talk
        String[] greetings = {"hi", "hello", "hey", "yo", "selamat", "apa khabar", "good morning", "good evening", "good afternoon", "how are you", "thanks", "thank you", "what's up", "sup"};
        for (String g : greetings) {
            if (t.contains(g)) return true;
        }
        return t.length() <= 6;
    }

    /** Tool 2: volunteer profile snapshot for zero-typing pre-fill. */
    public String getVolunteerProfileJson(Volunteer vol) {
        if (vol == null) return "null";
        return "{"
            + "\"userId\":" + JsonHelper.jsonStr(vol.getUserId()) + ","
            + "\"fullName\":" + JsonHelper.jsonStr(vol.getFullName()) + ","
            + "\"studentId\":" + JsonHelper.jsonStr(vol.getIcNumber()) + ","
            + "\"email\":" + JsonHelper.jsonStr(vol.getEmail()) + ","
            + "\"phone\":" + JsonHelper.jsonStr(vol.getPhone()) + ","
            + "\"tshirtSize\":" + JsonHelper.jsonStr(vol.getTshirtSize()) + ","
            + "\"dietaryPref\":" + JsonHelper.jsonStr(vol.getDietaryPref()) + ","
            + "\"allergies\":" + JsonHelper.jsonStr(vol.getAllergies()) + ","
            + "\"preferredHub\":" + JsonHelper.jsonStr(vol.getPreferredHub())
            + "}";
    }

    /** Tool 3: prefill object the registration modal reads (action is set by the caller). */
    public String prepareEmbeddedRegistration(Volunteer vol, Programme p, int matchScore) {
        if (vol == null || p == null) return "null";
        return "{"
            + "\"programmeId\":" + JsonHelper.jsonStr(p.getProgrammeId()) + ","
            + "\"programmeTitle\":" + JsonHelper.jsonStr(p.getTitle()) + ","
            + "\"fullName\":" + JsonHelper.jsonStr(vol.getFullName()) + ","
            + "\"studentId\":" + JsonHelper.jsonStr(vol.getIcNumber()) + ","
            + "\"email\":" + JsonHelper.jsonStr(vol.getEmail()) + ","
            + "\"phone\":" + JsonHelper.jsonStr(vol.getPhone()) + ","
            + "\"tshirtSize\":" + JsonHelper.jsonStr(vol.getTshirtSize()) + ","
            + "\"dietaryPref\":" + JsonHelper.jsonStr(vol.getDietaryPref()) + ","
            + "\"allergies\":" + JsonHelper.jsonStr(vol.getAllergies()) + ","
            + "\"emergencyContact\":\"On file with MULA registry\","
            + "\"matchScore\":" + matchScore
            + "}";
    }

    /** Tool 4: event readiness guidance + QR pass retrieval. */
    public String getEventReadinessAndPass(Volunteer vol, Programme p, Registration reg) {
        boolean checkedIn = reg != null && "CHECKED_IN".equalsIgnoreCase(reg.getStatus());
        String packing;
        if (p != null && p.getCategory().equalsIgnoreCase("Animal Welfare")) {
            packing = "Closed-toe shoes & old clothes";
        } else if (p != null && p.getCategory().equalsIgnoreCase("Community Care")) {
            packing = "Face mask & hand sanitiser";
        } else {
            packing = "Reusable water bottle, sunblock & covered shoes";
        }
        return "{"
            + "\"qrPass\":{"
            + "\"qrToken\":" + JsonHelper.jsonStr(reg != null ? reg.getQrToken() : "Not issued yet") + ","
            + "\"status\":" + JsonHelper.jsonStr(reg != null ? reg.getStatus() : "NOT_REGISTERED") + ","
            + "\"regId\":" + JsonHelper.jsonStr(reg != null ? reg.getRegId() : "-") + ","
            + "\"checkedIn\":" + checkedIn
            + "},"
            + "\"readiness\":{"
            + "\"packingEssentials\":[" + JsonHelper.jsonStr(packing) + "],"
            + "\"departureHub\":" + JsonHelper.jsonStr(p != null ? p.getShuttleInfo() : "") + ","
            + "\"transitTime\":" + JsonHelper.jsonStr(p != null ? p.getTimeRange() : "")
            + "}}";
    }

    private static final String TOOLS_JSON =
            "[{\"functionDeclarations\":["
            + "{\"name\":\"search_opportunities\",\"description\":\"Find one verified volunteering programme. Call ONLY when the user explicitly asks to find, recommend, or join an event.\",\"parameters\":{\"type\":\"OBJECT\",\"properties\":{\"query\":{\"type\":\"STRING\",\"description\":\"What the volunteer is looking for\"}},\"required\":[\"query\"]}},"
            + "{\"name\":\"get_volunteer_profile\",\"description\":\"Read the saved volunteer profile when they ask about their details or before registration.\",\"parameters\":{\"type\":\"OBJECT\",\"properties\":{}}},"
            + "{\"name\":\"prepare_registration\",\"description\":\"Open the human-in-the-loop registration form after the user agrees to join a programme.\",\"parameters\":{\"type\":\"OBJECT\",\"properties\":{\"programmeId\":{\"type\":\"STRING\"}}}},"
            + "{\"name\":\"get_registration_status\",\"description\":\"Look up the QR pass and packing notes when the user asks about registration status or their pass.\",\"parameters\":{\"type\":\"OBJECT\",\"properties\":{}}}"
            + "]}]";

    private static class AgentState {
        Programme best;
        int score;
        String intent = "CHAT";
        String action = "NONE";
        String prefill = "null";
        String readiness = "null";
        Registration existing;
        boolean searched;
        boolean fromGemini;
    }

    /** Agentic loop: history is real Gemini contents, tool calls end with a fresh text reply. */
    public String runAgentLoop(Volunteer vol, String message, String history) {
        AgentState st = new AgentState();
        String userText = message == null ? "" : message.trim();
        try {
            String systemPrompt = "You are RAFIQ, MULA's volunteer companion for Malaysian students. "
                    + "The last content turn is the latest user message. Answer that message. "
                    + "Never repeat an earlier reply verbatim. "
                    + "Call a tool only when the user asks to find a programme, register, or check a QR pass. "
                    + "For greetings and other questions, reply in plain language and do not call tools. "
                    + "After you receive a functionResponse, write a new natural-language answer and do not call the same tool again. "
                    + "When you recommend a programme, mention meals, shuttle, and that they confirm in the pre-filled form.";

            String contents = gemini.buildContentsJson(history, userText);
            String tools = isSmallTalk(userText.toLowerCase()) ? null : TOOLS_JSON;
            String lastTool = "";

            for (int round = 0; round < 4; round++) {
                GeminiClient.ModelTurn turn = gemini.complete(systemPrompt, contents, tools);
                if (turn.errorDetail != null) {
                    System.out.println("[RAFIQ] Gemini turn failed: " + turn.errorDetail);
                    if (tools != null && turn.errorDetail.contains("HTTP 400")) {
                        System.out.println("[RAFIQ] Retrying this turn without function declarations.");
                        tools = null;
                        continue;
                    }
                    break;
                }
                if (!turn.hasFunctionCall()) {
                    if (turn.text != null && !turn.text.trim().isEmpty()) {
                        st.fromGemini = true;
                        return buildResponse(vol, st, turn.text.trim());
                    }
                    System.out.println("[RAFIQ] Gemini returned no text and no functionCall. Raw content: "
                            + snippet(turn.modelContentJson));
                    break;
                }

                System.out.println("[RAFIQ] functionCall " + turn.functionName + " args=" + turn.functionArgsJson);
                String modelContent = turn.modelContentJson;
                if (modelContent == null || modelContent.isEmpty()) {
                    String args = (turn.functionArgsJson == null || turn.functionArgsJson.isEmpty())
                            ? "{}" : turn.functionArgsJson;
                    modelContent = "{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":"
                            + JsonHelper.jsonStr(turn.functionName) + ",\"args\":" + args + "}}]}";
                }

                String toolResult;
                if (turn.functionName.equals(lastTool)) {
                    System.out.println("[RAFIQ] Repeated functionCall for " + turn.functionName
                            + ". Sending functionResponse and requiring a text reply.");
                    toolResult = "{\"ok\":true,\"instruction\":\"This tool already ran. Answer the user in natural language now. Do not call tools.\"}";
                    tools = null;
                } else {
                    lastTool = turn.functionName;
                    toolResult = executeTool(turn.functionName, turn.functionArgsJson, vol, userText, st);
                }
                contents = appendFunctionResponse(contents, modelContent, turn.functionName, toolResult);
            }

            System.out.println("[RAFIQ] Using a message-specific local reply. user=\"" + userText + "\"");
            return buildResponse(vol, st, localReply(vol, userText, st));
        } catch (Exception e) {
            System.out.println("[RAFIQ] Agent loop error: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace(System.out);
            return "{"
                + "\"reply\":" + JsonHelper.jsonStr("Sorry — I hit a snag processing that (" + e.getClass().getSimpleName() + "). Please try again.") + ","
                + "\"intent\":\"ERROR\","
                + "\"action\":\"NONE\","
                + "\"prefillData\":null,"
                + "\"qrPass\":null,"
                + "\"matchedProgramme\":null,"
                + "\"autoFill\":null,"
                + "\"liveGemini\":false"
                + "}";
        }
    }

    private String executeTool(String name, String argsJson, Volunteer vol, String userMessage, AgentState st) {
        if ("search_opportunities".equals(name)) {
            String query = JsonHelper.extractField(argsJson, "query");
            if (query == null || query.trim().isEmpty()) query = userMessage;
            if (!isProgrammeRequest(userMessage) && !isProgrammeRequest(query)) {
                return "{\"found\":false,\"reason\":\"The user did not ask for a programme. Answer their latest message directly and do not repeat a previous recommendation.\"}";
            }
            int[] scoreOut = new int[1];
            Programme best = searchOpportunities(vol, query, scoreOut, vol != null ? vol.getUserId() : "");
            st.best = best;
            st.score = scoreOut[0];
            st.searched = true;
            if ("CHAT".equals(st.intent)) st.intent = "MATCH_SUGGESTION";
            if (best == null) return "{\"found\":false}";
            return "{"
                    + "\"found\":true,"
                    + "\"programmeId\":" + JsonHelper.jsonStr(best.getProgrammeId()) + ","
                    + "\"title\":" + JsonHelper.jsonStr(best.getTitle()) + ","
                    + "\"date\":" + JsonHelper.jsonStr(best.getDate()) + ","
                    + "\"timeRange\":" + JsonHelper.jsonStr(best.getTimeRange()) + ","
                    + "\"ngo\":" + JsonHelper.jsonStr(best.getNgoName()) + ","
                    + "\"matchScore\":" + st.score + ","
                    + "\"meals\":" + best.isProvidesMeals() + ","
                    + "\"shuttle\":" + JsonHelper.jsonStr(best.getShuttleInfo()) + ","
                    + "\"departureGate\":" + JsonHelper.jsonStr(best.getDepartureGate()) + ","
                    + "\"venue\":" + JsonHelper.jsonStr(best.getVenue())
                    + "}";
        }
        if ("get_volunteer_profile".equals(name)) {
            return "{\"profile\":" + getVolunteerProfileJson(vol) + "}";
        }
        if ("prepare_registration".equals(name)) {
            ensureMatch(vol, userMessage, st);
            if (st.best == null || vol == null) return "{\"opened\":false,\"reason\":\"No programme to register\"}";
            st.intent = "AUTO_FILL_CONFIRM";
            st.action = "OPEN_REGISTRATION_MODAL";
            st.prefill = prepareEmbeddedRegistration(vol, st.best, st.score);
            return "{\"opened\":true,\"prefill\":" + st.prefill + "}";
        }
        if ("get_registration_status".equals(name)) {
            st.existing = findActiveRegistration(vol);
            if (st.existing != null && st.best == null) {
                st.best = findProgramme(st.existing.getProgrammeId());
            }
            st.intent = "REGISTRATION_STATUS";
            st.readiness = getEventReadinessAndPass(vol, st.best, st.existing);
            return st.readiness;
        }
        return "{\"error\":\"unknown tool " + JsonHelper.escapeJson(name) + "\"}";
    }

    private void ensureMatch(Volunteer vol, String userMessage, AgentState st) {
        if (st.best != null) return;
        int[] scoreOut = new int[1];
        st.best = searchOpportunities(vol, userMessage, scoreOut, vol != null ? vol.getUserId() : "");
        st.score = scoreOut[0];
        st.searched = st.best != null;
    }

    private Registration findActiveRegistration(Volunteer vol) {
        if (vol == null) return null;
        Registration found = null;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getUserId().equalsIgnoreCase(vol.getUserId()) && !"CANCELLED".equalsIgnoreCase(r.getStatus())) {
                found = r;
            }
        }
        return found;
    }

    private Programme findProgramme(String programmeId) {
        if (programmeId == null || programmeId.isEmpty()) return null;
        for (int i = 0; i < fm.programmeCount; i++) {
            if (fm.programmes[i].getProgrammeId().equalsIgnoreCase(programmeId)) return fm.programmes[i];
        }
        return null;
    }

    private boolean isProgrammeRequest(String text) {
        if (text == null) return false;
        String t = text.toLowerCase();
        String[] words = {"find", "cleanup", "beach", "mangrove", "tree", "forest", "plant", "nursery",
                "animal", "shelter", "tutor", "stem", "teach", "food", "soup", "volunteer", "programme",
                "program", "event", "register", "join", "book", "recommend", "suggest", "weekend", "match", "slot"};
        for (int i = 0; i < words.length; i++) {
            if (t.contains(words[i])) return true;
        }
        return false;
    }

    private boolean isStatusRequest(String text) {
        if (text == null) return false;
        String t = text.toLowerCase();
        return t.contains("status") || t.contains("qr") || t.contains("pass")
                || t.contains("packing") || t.contains("my registration") || t.contains("checked in");
    }

    /** Used only when Gemini does not return text. Quotes the user's words so replies cannot be identical. */
    private String localReply(Volunteer vol, String userText, AgentState st) {
        String lower = userText.toLowerCase();
        String who = firstName(vol);
        if (isStatusRequest(lower)) {
            if (st.existing == null) st.existing = findActiveRegistration(vol);
            if (st.existing != null && st.best == null) st.best = findProgramme(st.existing.getProgrammeId());
            st.intent = "REGISTRATION_STATUS";
            if (st.readiness == null || "null".equals(st.readiness)) {
                st.readiness = getEventReadinessAndPass(vol, st.best, st.existing);
            }
            if (st.existing == null) {
                return "You asked \"" + userText + "\". You don't have an active registration yet, "
                        + (who.isEmpty() ? "" : who + ". ")
                        + "Ask me to find a beach cleanup, tree planting, animal shelter, or STEM tutoring slot.";
            }
            String title = st.best != null ? st.best.getTitle() : st.existing.getProgrammeTitle();
            return "You asked \"" + userText + "\". You're registered for **" + title
                    + "** (" + st.existing.getStatus() + "). QR token: **" + st.existing.getQrToken() + "**.";
        }
        if (isProgrammeRequest(lower) || st.searched) {
            ensureMatch(vol, userText, st);
            if ("CHAT".equals(st.intent)) st.intent = "MATCH_SUGGESTION";
            boolean wantsRegister = lower.contains("register") || lower.contains("join") || lower.contains("sign me up")
                    || lower.contains("book") || lower.contains("count me in");
            if (wantsRegister && st.best != null && vol != null && "NONE".equals(st.action)) {
                st.intent = "AUTO_FILL_CONFIRM";
                st.action = "OPEN_REGISTRATION_MODAL";
                st.prefill = prepareEmbeddedRegistration(vol, st.best, st.score);
            }
            if (st.best == null) {
                return "You asked \"" + userText + "\". I couldn't find a verified programme for that. Try a beach cleanup, forest planting, or STEM tutoring.";
            }
            String mealNote = st.best.isProvidesMeals()
                    ? "Halal and plant-based meals are included. "
                    : "Meals are not provided, so bring snacks. ";
            return "For \"" + userText + "\", I found a **" + st.score + "% AI Match**: **"
                    + st.best.getTitle() + "** with " + st.best.getNgoName() + " on **" + st.best.getDate()
                    + "** (" + st.best.getTimeRange() + "). " + mealNote
                    + "Shuttle: **" + st.best.getDepartureGate() + "**. Confirm in the form before the slot is locked.";
        }
        if (isSmallTalk(lower)) {
            return "Hey" + (who.isEmpty() ? "" : " " + who) + "! You said \"" + userText + "\". I'm RAFIQ. "
                    + "Tell me a cause — beach cleanup, tree planting, animal shelter, or STEM tutoring — "
                    + "and I'll match a verified programme. You can also ask me to check your QR pass.";
        }
        return "You asked \"" + userText + "\". I'm RAFIQ"
                + (who.isEmpty() ? "" : ", " + who)
                + ". I can match a verified Klang Valley programme, open a pre-filled registration, or check your QR pass. Which of those do you want?";
    }

    private String firstName(Volunteer vol) {
        if (vol == null || vol.getFullName() == null) return "";
        String name = vol.getFullName().trim();
        if (name.isEmpty()) return "";
        int space = name.indexOf(' ');
        return space < 0 ? name : name.substring(0, space);
    }

    private String buildResponse(Volunteer vol, AgentState st, String aiReply) {
        boolean showMatch = st.best != null
                && ("MATCH_SUGGESTION".equals(st.intent) || "AUTO_FILL_CONFIRM".equals(st.intent));
        return "{"
                + "\"reply\":" + JsonHelper.jsonStr(aiReply) + ","
                + "\"intent\":" + JsonHelper.jsonStr(st.intent) + ","
                + "\"action\":" + JsonHelper.jsonStr(st.action) + ","
                + "\"prefillData\":" + st.prefill + ","
                + "\"qrPass\":" + st.readiness + ","
                + "\"matchedProgramme\":" + (showMatch ? st.best.toJson(st.score) : "null") + ","
                + "\"autoFill\":" + getVolunteerProfileJson(vol) + ","
                + "\"liveGemini\":" + (st.fromGemini && gemini.isLiveKeyConfigured())
                + "}";
    }

    private String appendFunctionResponse(String contentsJson, String modelContentJson, String functionName, String responseObjectJson) {
        String trimmed = contentsJson == null ? "[]" : contentsJson.trim();
        if (trimmed.endsWith("]")) trimmed = trimmed.substring(0, trimmed.length() - 1);
        StringBuilder sb = new StringBuilder(trimmed);
        if (sb.length() > 1) sb.append(',');
        sb.append(modelContentJson);
        sb.append(",{\"role\":\"user\",\"parts\":[{\"functionResponse\":{\"name\":");
        sb.append(JsonHelper.jsonStr(functionName));
        sb.append(",\"response\":");
        sb.append(responseObjectJson == null || responseObjectJson.isEmpty() ? "{\"ok\":false}" : responseObjectJson);
        sb.append("}}]}]");
        return sb.toString();
    }

    private String snippet(String text) {
        if (text == null) return "";
        String oneLine = text.replace('\n', ' ').replace('\r', ' ');
        return oneLine.length() > 300 ? oneLine.substring(0, 300) : oneLine;
    }
}
