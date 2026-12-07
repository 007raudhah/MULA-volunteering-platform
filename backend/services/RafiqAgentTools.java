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
        // preferredHub may hold multiple comma-separated hubs from onboarding (plain-array scan)
        if (vol.getPreferredHub() != null && !vol.getPreferredHub().isEmpty()) {
            String[] hubs = vol.getPreferredHub().split(",");
            for (int i = 0; i < hubs.length; i++) {
                if (p.getHub().equalsIgnoreCase(hubs[i].trim())) { score += 10; break; }
            }
        }
        if (p.isProvidesMeals()) score += 4;
        return Math.min(99, score);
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

    /** Tool 3: structured payload that opens the embedded registration modal. */
    public String prepareEmbeddedRegistration(Volunteer vol, Programme p, int matchScore) {
        if (vol == null || p == null) return "null";
        return "{"
            + "\"action\":\"OPEN_REGISTRATION_MODAL\","
            + "\"prefillData\":{"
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
            + "}}";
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
            + "\"packingEssentials\":" + JsonHelper.jsonStr(packing) + ","
            + "\"departureHub\":" + JsonHelper.jsonStr(p != null ? p.getShuttleInfo() : "") + ","
            + "\"transitTime\":" + JsonHelper.jsonStr(p != null ? p.getTimeRange() : "")
            + "}}";
    }

    /** Agentic loop: chains up to 5 tool executions, feeds results to Gemini, returns unified JSON. */
    public String runAgentLoop(Volunteer vol, String message, String history) {
        // Track what RAFIQ already said this session so fallback replies vary
        java.util.List<String> priorReplies = new java.util.ArrayList<>();
        if (history != null && !history.isEmpty()) {
            // history is a JSON array; each assistant reply contains "text":"..." — pull those out
        // Extract each assistant reply text using indexOf (no regex quote escaping headaches)
        String needle = "\"text\":\"";
        int p = 0;
        while (true) {
            int s = history.indexOf(needle, p);
            if (s == -1) break;
            s += needle.length();
            int e = history.indexOf("\"", s);
            if (e == -1) break;
            String txt = history.substring(s, e);
            if (txt.length() > 10) priorReplies.add(txt.toLowerCase());
            p = e + 1;
        }
        }
        try {
            String lower = message == null ? "" : message.toLowerCase();
            int[] scoreOut = new int[1];

            // Iteration 1: profile + matchmaking
            String profileJson = getVolunteerProfileJson(vol);
            Programme best = searchOpportunities(vol, message, scoreOut, vol != null ? vol.getUserId() : "");
            int matchScore = scoreOut[0];

            // Iteration 2: intent + registration prefill payload
            String intent = "MATCH_SUGGESTION";
            String action = "NONE";
            String prefill = "null";
            Registration existing = null;
            boolean wantsRegister = lower.contains("register") || lower.contains("join") || lower.contains("sign me up")
                || lower.contains("book") || lower.contains("help me") || lower.contains("count me in");
            boolean wantsStatus = lower.contains("status") || lower.contains("my registration") || lower.contains("qr")
                || lower.contains("pass") || lower.contains("ready") || lower.contains("packing");

            if (vol != null && best != null) {
                for (int i = 0; i < fm.registrationCount; i++) {
                    Registration r = fm.registrations[i];
                    if (r.getUserId().equalsIgnoreCase(vol.getUserId())
                        && r.getProgrammeId().equalsIgnoreCase(best.getProgrammeId())
                        && !"CANCELLED".equalsIgnoreCase(r.getStatus())) { existing = r; break; }
                }
                if (existing != null) {
                    intent = "REGISTRATION_STATUS";
                } else if (wantsRegister) {
                    intent = "AUTO_FILL_CONFIRM";
                    action = "OPEN_REGISTRATION_MODAL";
                    prefill = prepareEmbeddedRegistration(vol, best, matchScore);
                }
            }

            // Iteration 3: readiness + QR pass for existing registration
            String readiness = "null";
            if (existing != null) {
                readiness = getEventReadinessAndPass(vol, best, existing);
                intent = "REGISTRATION_STATUS";
            }

            // Iteration 4: Gemini composes the reply with tool results fed back
            String aiReply = "";
            try {
                String systemPrompt = "You are RAFIQ, MULA's autonomous volunteer companion for Malaysian students."
                    + " Reply in 3-4 concise sentences using the tool results provided. Mention meals, shuttle/transit,"
                    + " and that final confirmation happens via the pre-filled form (human-in-the-loop)."
                    + " If already registered, share their QR pass and readiness guidance.";
                String contextPrompt = "Tool results — Volunteer profile: " + profileJson
                    + ". Matched opportunity: " + (best != null
                        ? best.getTitle() + " (" + matchScore + "% AI Match, " + best.getDate()
                          + ", meals=" + best.isProvidesMeals() + ", shuttle=" + best.getShuttleInfo() + ")"
                        : "none")
                    + ". Intent: " + intent
                    + ". Registration modal ready: " + !"null".equals(prefill)
                    + ". Existing registration: " + (existing != null ? existing.getStatus() + " QR=" + existing.getQrToken() : "none")
                    + ". Conversation so far (do NOT repeat these answers; build on them or answer the NEW question): "
                    + (history == null || history.isEmpty() ? "(this is the first message)" : history)
                    + ". User message: " + message;
                aiReply = gemini.generateReply(systemPrompt, contextPrompt);
            } catch (Exception e) {
                System.out.println("[RAFIQ] Gemini call failed, using local fallback: " + e.getMessage());
                aiReply = "";
            }

            // Iteration 5: deterministic fallback (always safe without Gemini)
            if (aiReply == null || aiReply.isEmpty()) {
                boolean alreadySaidMatch = false;
                for (String prior : priorReplies) {
                    if (prior.contains("ai match") || prior.contains("i found a **")) { alreadySaidMatch = true; break; }
                }
                // Count how many match pitches we've already given to vary the framing
                int priorPitches = 0;
                for (String prior : priorReplies) {
                    if (prior.contains("ai match") || prior.contains("i found a")) priorPitches++;
                }
                if ("AUTO_FILL_CONFIRM".equals(intent) && "OPEN_REGISTRATION_MODAL".equals(action)) {
                    // Modal is open with prefilled data — guide the user to confirm
                    aiReply = "**" + best.getTitle() + "** is my top pick (" + matchScore
                        + "% match, " + best.getDate() + ", " + best.getShuttleInfo() + "). "
                        + "Your registration modal is open below — just hit confirm and you're booked!";
                } else if (isSmallTalk(lower)) {
                    aiReply = "Hey" + (vol != null ? " " + vol.getFullName().split(" ")[0] : "") + "! I'm RAFIQ, your volunteering companion. "
                        + "Tell me what kind of cause you're into — beach cleanups, tree planting, animal shelters, STEM tutoring — "
                        + "and I'll match you with a verified programme, pre-fill your registration, and get your QR pass ready.";
                } else if ("REGISTRATION_STATUS".equals(intent) && existing != null && best != null) {
                    aiReply = "You're registered for **" + best.getTitle() + "** on **" + best.getDate()
                        + "** (" + existing.getStatus() + "). Your QR pass is ready — departure: **"
                        + best.getShuttleInfo() + "**. Pack: reusable water bottle, sunblock & covered shoes.";
                } else if (best != null && priorPitches == 0) {
                    String mealNote = best.isProvidesMeals()
                        ? "Halal & plant-based meals are included. "
                        : "Meals are not provided, so bring snacks. ";
                    aiReply = "I found a **" + matchScore + "% AI Match** for you: **" + best.getTitle() + "** with "
                        + best.getNgoName() + " on **" + best.getDate() + "** (" + best.getTimeRange() + "). "
                        + mealNote + "Shuttle departs from **" + best.getDepartureGate()
                        + "**. I've pre-filled your saved profile — review and confirm to lock your slot!";
                } else if (best != null && priorPitches == 1 && "AUTO_FILL_CONFIRM".equals(intent)) {
                    aiReply = "**" + best.getTitle() + "** is my top pick (" + matchScore
                        + "% match, " + best.getDate() + ", " + best.getShuttleInfo() + "). "
                        + "Your registration modal is open below — just hit confirm and you're booked!";
                } else if (best != null && priorPitches == 1) {
                    aiReply = "Another strong option is **" + best.getTitle() + "** (" + matchScore + "% match) — "
                        + best.getDate() + ", " + best.getTimeRange() + ", run by " + best.getNgoName()
                        + " at " + best.getVenue() + ". " + (best.isProvidesMeals()
                        ? "Halal meals and vegetarian options are catered. " : "Bring your own snacks. ")
                        + "Capacity " + best.getQuota() + " volunteers. Want me to open the registration form?";
                } else if (best != null && priorPitches >= 2) {
                    aiReply = "Based on our chat so far, **" + best.getTitle() + "** (" + matchScore
                        + "% match on " + best.getDate() + ") still fits best — " + best.getShuttleInfo()
                        + ". " + (best.isProvidesMeals() ? "Meals catered. " : "")
                        + "Ready to lock it in? The registration form is open below.";
                } else {
                    aiReply = "I'm RAFIQ! Tell me what causes you care about, or ask to check your registration status and QR passes.";
                }
            }

            return "{"
                + "\"reply\":" + JsonHelper.jsonStr(aiReply) + ","
                + "\"intent\":" + JsonHelper.jsonStr(intent) + ","
                + "\"action\":" + JsonHelper.jsonStr(action) + ","
                + "\"prefillData\":" + prefill + ","
                + "\"qrPass\":" + readiness + ","
                + "\"matchedProgramme\":" + (best != null ? best.toJson(matchScore) : "null") + ","
                + "\"autoFill\":" + profileJson + ","
                + "\"liveGemini\":" + gemini.isLiveKeyConfigured()
                + "}";
        } catch (Exception e) {
            System.out.println("[RAFIQ] Agent loop error: " + e.getMessage());
            return "{"
                + "\"reply\":" + JsonHelper.jsonStr("Sorry — I hit a snag processing that. Please try again in a moment.") + ","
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
}
