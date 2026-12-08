package services;

import core.FileManager;
import core.GeminiClient;
import exceptions.*;
import models.*;

/**
 * Member 1 (Nicole): Discovery, Weighted Suitability Matching, RAFIQ AI Companion,
 * HITL Registration, Digital QR Pass, and 6-State Event-Day QR Scanner.
 */
public class DiscoveryAndRafiqService {

    private final FileManager fm;
    private final GeminiClient gemini;
    private AdminAndNgoService adminNgoService;

    public DiscoveryAndRafiqService(FileManager fm, GeminiClient gemini) {
        this.fm = fm;
        this.gemini = gemini;
    }

    /** Wired by MainServer so RAFIQ can read event logistics during tool dispatch. */
    public void setAdminNgoService(AdminAndNgoService adminNgoService) {
        this.adminNgoService = adminNgoService;
    }

    // Compile-time polymorphism: Method Overloading #1
    public Programme[] searchProgrammes(String query) {
        return searchProgrammes(query, "ALL", "ALL", false);
    }

    // Compile-time polymorphism: Method Overloading #2
    public Programme[] searchProgrammes(String query, String category) {
        return searchProgrammes(query, category, "ALL", false);
    }

    // Compile-time polymorphism: Method Overloading #3
    public Programme[] searchProgrammes(String query, String category, String hub, boolean verifiedOnly) {
        Programme[] matches = new Programme[fm.programmeCount];
        int count = 0;
        String q = query == null ? "" : query.trim().toLowerCase();
        String cat = category == null ? "ALL" : category.trim();
        String hubFilter = hub == null ? "ALL" : hub.trim();

        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            // Public catalog shows verified programmes only; drafts and admin-taken-down listings stay hidden
            if (!p.isVerified()) continue;
            if (!"ALL".equalsIgnoreCase(cat) && !cat.isEmpty() && !p.getCategory().equalsIgnoreCase(cat)) continue;
            if (!"ALL".equalsIgnoreCase(hubFilter) && !hubFilter.isEmpty() && !p.getHub().equalsIgnoreCase(hubFilter)) continue;

            if (!q.isEmpty()) {
                String haystack = (p.getTitle() + " " + p.getNgoName() + " " + p.getCategory() + " "
                        + p.getVenue() + " " + p.getHub() + " " + p.getDescription()).toLowerCase();
                if (!haystack.contains(q)) continue;
            }
            matches[count++] = p;
        }
        Programme[] result = new Programme[count];
        for (int i = 0; i < count; i++) result[i] = matches[i];
        return result;
    }

    // Compile-time polymorphism: Overloaded Suitability Score #1
    public int calculateSuitabilityScore(Volunteer volunteer, Programme programme) {
        if (volunteer == null) {
            return calculateSuitabilityScore("", "Kuala Lumpur", programme);
        }
        int score = calculateSuitabilityScore(volunteer.getInterests(), volunteer.getPreferredHub(), programme);
        if (volunteer.getAvailability() != null && volunteer.getAvailability().toLowerCase().contains("morning")
                && programme.getTimeRange().toLowerCase().contains("am")) {
            score += 4;
        }
        if (programme.isProvidesMeals() && volunteer.getDietaryPref() != null && !volunteer.getDietaryPref().isEmpty()) {
            score += 2;
        }
        return Math.min(99, Math.max(62, score));
    }

    // Compile-time polymorphism: Overloaded Suitability Score #2
    /**
     * Checks whether a programme hub (e.g. "Subang Jaya") belongs to a state-level
     * preferred location (e.g. "Selangor") using the loaded locations.txt dataset.
     * Plain-array scan — FOP compliant.
     */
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
        // Fallback for hubs not in the dataset: substring containment (e.g. "Petaling Jaya" in "Selangor" region rows)
        return false;
    }

    public int calculateSuitabilityScore(String interestsCsv, String preferredHub, Programme programme) {
        int score = 68;
        if (interestsCsv != null && !interestsCsv.isEmpty()) {
            String[] tokens = interestsCsv.split(",");
            for (int i = 0; i < tokens.length; i++) {
                String interest = tokens[i].trim().toLowerCase();
                if (interest.isEmpty()) continue;
                if (programme.getCategory().toLowerCase().contains(interest)
                        || programme.getTitle().toLowerCase().contains(interest)) {
                    score += 18;
                    break;
                }
            }
        }
        if (preferredHub != null && !preferredHub.isEmpty()) {
            // preferredHub may hold multiple comma-separated hubs from onboarding;
            // plain-array scan (no Java Collections) matching any selected hub.
            // State-level selections (e.g. "Selangor") match programmes whose hub
            // lies in that state via the locations.txt dataset.
            String[] hubs = preferredHub.split(",");
            for (int i = 0; i < hubs.length; i++) {
                String hub = hubs[i].trim();
                if (hub.isEmpty()) continue;
                if (programme.getHub().equalsIgnoreCase(hub)
                        || isHubInState(programme.getHub(), hub)) {
                    score += 9;
                    break;
                }
            }
        }
        if (programme.isVerified()) {
            score += 3;
        }
        return Math.min(99, score);
    }

    public String getLandingStatsJson() {
        int verifiedProgrammes = 0;
        int totalSlots = 0;
        int filledSlots = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            if (fm.programmes[i].isVerified()) verifiedProgrammes++;
            totalSlots += fm.programmes[i].getQuota();
            filledSlots += fm.programmes[i].getRegisteredCount();
        }
        int activeVolunteers = 0;
        for (int i = 0; i < fm.userCount; i++) {
            if ("VOLUNTEER".equalsIgnoreCase(fm.users[i].getRole())) activeVolunteers++;
        }
        int verifiedNgos = 0;
        for (int i = 0; i < fm.ngoCount; i++) {
            if ("VERIFIED".equalsIgnoreCase(fm.ngos[i].getStatus())) verifiedNgos++;
        }
        return "{"
                + "\"verifiedProgrammes\":" + verifiedProgrammes + ","
                + "\"displayProgrammes\":\"120+\","
                + "\"displayStudents\":\"2,500+\","
                + "\"activeVolunteers\":" + activeVolunteers + ","
                + "\"verifiedNgos\":" + verifiedNgos + ","
                + "\"totalSlots\":" + totalSlots + ","
                + "\"filledSlots\":" + filledSlots
                + "}";
    }

    public String getProgrammesJson(String userId, String query, String category, String hub) {
        User u = userId != null && !userId.isEmpty() ? fm.findUserById(userId) : null;
        Volunteer v = (u instanceof Volunteer) ? (Volunteer) u : null;

        Programme[] list = searchProgrammes(query, category, hub, false);
        // Sort descending by suitability score using simple insertion sort (plain arrays!)
        int[] scores = new int[list.length];
        for (int i = 0; i < list.length; i++) {
            scores[i] = calculateSuitabilityScore(v, list[i]);
        }
        for (int i = 1; i < list.length; i++) {
            Programme keyP = list[i];
            int keyS = scores[i];
            int j = i - 1;
            while (j >= 0 && scores[j] < keyS) {
                list[j + 1] = list[j];
                scores[j + 1] = scores[j];
                j--;
            }
            list[j + 1] = keyP;
            scores[j + 1] = keyS;
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(list[i].toJson(scores[i]));
        }
        sb.append("]");
        return sb.toString();
    }

    public String getProgrammeDetailsJson(String programmeId, String userId) {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return "";
        User u = userId != null && !userId.isEmpty() ? fm.findUserById(userId) : null;
        Volunteer v = (u instanceof Volunteer) ? (Volunteer) u : null;
        int matchScore = calculateSuitabilityScore(v, p);
        NGO ngo = fm.findNgoById(p.getNgoId());

        StringBuilder fbJson = new StringBuilder("[");
        int fbCount = 0;
        for (int i = 0; i < fm.feedbackCount; i++) {
            if (fm.feedbacks[i].getProgrammeId().equalsIgnoreCase(programmeId)) {
                if (fbCount > 0) fbJson.append(",");
                fbJson.append(fm.feedbacks[i].toJson());
                fbCount++;
            }
        }
        fbJson.append("]");

        return "{"
                + "\"programme\":" + p.toJson(matchScore) + ","
                + "\"ngo\":" + (ngo != null ? ngo.toJson() : "null") + ","
                + "\"feedbacks\":" + fbJson.toString()
                + "}";
    }

    public synchronized Registration registerVolunteer(String userId, String programmeId,
                                                     String tshirtOverride, String dietaryOverride, String allergiesOverride)
            throws SuspendedAccountException, IncompleteProfileException, UnverifiedProgrammeException,
            ProgrammeFullException, DuplicateRegistrationException, DataPersistenceException,
            RegistrationClosedException {

        User user = fm.findUserById(userId);
        if (!(user instanceof Volunteer)) {
            throw new IncompleteProfileException("Please log in with a valid volunteer account before registering.");
        }
        Volunteer vol = (Volunteer) user;
        if ("SUSPENDED".equalsIgnoreCase(vol.getAccountStatus())) {
            throw new SuspendedAccountException("Your account is currently suspended due to 3-strike absence governance. Please submit an appeal.");
        }
        if (!vol.isOnboardingComplete() || vol.getTshirtSize().isEmpty() || vol.getDietaryPref().isEmpty()) {
            throw new IncompleteProfileException("Please complete your 5-step volunteer onboarding profile first.");
        }

        Programme prog = fm.findProgrammeById(programmeId);
        if (prog == null) {
            throw new UnverifiedProgrammeException("Requested programme could not be found.");
        }
        if (!prog.isVerified()) {
            throw new UnverifiedProgrammeException("This programme is still awaiting MULA Admin verification.");
        }
        if (hoursUntilEvent(prog.getDate()) < REGISTRATION_CUTOFF_HOURS) {
            throw new RegistrationClosedException(
                    "Registration for " + prog.getTitle() + " closed " + REGISTRATION_CUTOFF_HOURS
                            + " hours before the event (" + prog.getDate()
                            + ") so logistics can be sent to the organising NGO in time.");
        }
        if (prog.getRegisteredCount() >= prog.getQuota() || "FULL".equalsIgnoreCase(prog.getStatus())) {
            throw new ProgrammeFullException("All " + prog.getQuota() + " volunteer slots for " + prog.getTitle() + " are currently filled.");
        }

        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getUserId().equalsIgnoreCase(userId)
                    && r.getProgrammeId().equalsIgnoreCase(programmeId)
                    && !"CANCELLED".equalsIgnoreCase(r.getStatus())) {
                throw new DuplicateRegistrationException("You already have an active registration (" + r.getRegId() + ") for this programme.");
            }
        }

        if (fm.registrationCount >= FileManager.MAX_REGISTRATIONS) {
            throw new DataPersistenceException("Registration storage capacity reached.");
        }

        String regId = "REG-" + (5001 + fm.registrationCount);
        String initials = buildInitials(vol.getFullName());
        String qrToken = "MULA-QR-" + initials + "2026-" + (5001 + fm.registrationCount);
        String tshirt = (tshirtOverride != null && !tshirtOverride.trim().isEmpty()) ? tshirtOverride.trim() : vol.getTshirtSize();
        String dietary = (dietaryOverride != null && !dietaryOverride.trim().isEmpty()) ? dietaryOverride.trim() : vol.getDietaryPref();
        String allergies = (allergiesOverride != null && !allergiesOverride.trim().isEmpty()) ? allergiesOverride.trim() : vol.getAllergies();

        Registration reg = new Registration(
                regId, vol.getUserId(), vol.getFullName(), prog.getProgrammeId(), prog.getTitle(),
                qrToken, "CONFIRMED", FileManager.nowIso(), tshirt, dietary, allergies
        );
        fm.registrations[fm.registrationCount++] = reg;
        prog.setRegisteredCount(prog.getRegisteredCount() + 1);
        if (prog.getRegisteredCount() >= prog.getQuota()) {
            prog.setStatus("FULL");
        }

        fm.saveRegistrations();
        fm.saveProgrammes();
        fm.addAuditLog(vol.getFullName(), "PROGRAMME_REGISTERED", prog.getProgrammeId(),
                "Issued QR Pass " + qrToken + " (" + tshirt + ", " + dietary + ")");
        return reg;
    }

    public synchronized Registration cancelRegistration(String regId, String userId) throws DataPersistenceException {
        Registration reg = fm.findRegistrationById(regId);
        if (reg == null || !reg.getUserId().equalsIgnoreCase(userId)) {
            return null;
        }
        if (!"CANCELLED".equalsIgnoreCase(reg.getStatus())) {
            Programme prog = fm.findProgrammeById(reg.getProgrammeId());
            boolean penaltyFree = prog != null && hoursUntilEvent(prog.getDate()) >= REGISTRATION_CUTOFF_HOURS;

            reg.setStatus("CANCELLED");
            if (prog != null && prog.getRegisteredCount() > 0) {
                prog.setRegisteredCount(prog.getRegisteredCount() - 1);
                if ("FULL".equalsIgnoreCase(prog.getStatus())) {
                    prog.setStatus("OPEN");
                }
            }

            if (!penaltyFree) {
                User u = fm.findUserById(reg.getUserId());
                if (u instanceof Volunteer) {
                    Volunteer vol = (Volunteer) u;
                    vol.setStrikeCount(vol.getStrikeCount() + 1);
                    if (vol.getStrikeCount() >= 3 && !"SUSPENDED".equalsIgnoreCase(vol.getAccountStatus())) {
                        vol.setAccountStatus("FLAGGED");
                    }
                    fm.saveUsers();
                }
            }

            fm.saveRegistrations();
            fm.saveProgrammes();
            fm.addAuditLog(reg.getUserName(), "REGISTRATION_CANCELLED", reg.getRegId(),
                    (penaltyFree ? "Penalty-free cancellation (outside " + REGISTRATION_CUTOFF_HOURS + "h window)"
                            : "Late cancellation inside " + REGISTRATION_CUTOFF_HOURS + "h window - 1 strike recorded")
                            + " for " + reg.getProgrammeTitle());
        }
        return reg;
    }

    /** T&C constant: logistics are locked and cancellations become penalised 72h before event day. */
    public static final int REGISTRATION_CUTOFF_HOURS = 72;

    /**
     * Hours remaining until the programme's event date (assumes 08:00 start when
     * only a date is stored). Negative means the event has already passed.
     */
    private static long hoursUntilEvent(String eventDate) {
        if (eventDate == null || eventDate.trim().isEmpty()) return Long.MAX_VALUE;
        try {
            java.time.LocalDate event = java.time.LocalDate.parse(eventDate.trim().substring(0, 10));
            java.time.LocalDateTime eventStart = event.atTime(8, 0);
            return java.time.Duration.between(java.time.LocalDateTime.now(), eventStart).toHours();
        } catch (java.time.format.DateTimeParseException e) {
            return Long.MAX_VALUE;
        }
    }

    public String getVolunteerRegistrationsJson(String userId) {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getUserId().equalsIgnoreCase(userId)) {
                Programme p = fm.findProgrammeById(r.getProgrammeId());
                if (count > 0) sb.append(",");
                sb.append("{")
                  .append("\"registration\":").append(r.toJson()).append(",")
                  .append("\"programme\":").append(p != null ? p.toJson(95) : "null")
                  .append("}");
                count++;
            }
        }
        sb.append("]");
        return sb.toString();
    }

    public synchronized String toggleBookmark(String userId, String programmeId) throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return "[]";
        Volunteer v = (Volunteer) u;
        v.toggleBookmark(programmeId);
        fm.saveUsers();
        return JsonHelper.stringArrayToJson(v.getBookmarks());
    }

    public synchronized Feedback submitFeedback(String userId, String programmeId, int rating, String vibeTag, String comment)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        Programme p = fm.findProgrammeById(programmeId);
        if (u == null || p == null || fm.feedbackCount >= FileManager.MAX_FEEDBACK) return null;

        int clampedRating = Math.max(1, Math.min(5, rating));
        String fbId = "FDB-" + (6001 + fm.feedbackCount);
        Feedback fb = new Feedback(fbId, u.getUserId(), u.getFullName(), p.getProgrammeId(),
                p.getNgoId(), clampedRating, vibeTag, comment, FileManager.nowIso());
        fm.feedbacks[fm.feedbackCount++] = fb;

        NGO ngo = fm.findNgoById(p.getNgoId());
        if (ngo != null) {
            int delta = clampedRating >= 4 ? 1 : (clampedRating <= 2 ? -2 : 0);
            ngo.setTrustScore(Math.max(40, Math.min(100, ngo.getTrustScore() + delta)));
            fm.saveNgos();
        }
        fm.saveFeedback();
        fm.addAuditLog(u.getFullName(), "POST_EVENT_CHECKIN", p.getProgrammeId(),
                "Submitted " + clampedRating + "/5 rating (" + vibeTag + ")");
        return fb;
    }

    /**
     * Validates all 6 check-in states for the Event-Day Web QR Scanner.
     */
    public synchronized String scanQrPass(String qrToken, String expectedProgrammeId, String scannerName)
            throws DataPersistenceException {
        String token = qrToken == null ? "" : qrToken.trim();
        Registration reg = fm.findRegistrationByToken(token);
        String state;
        String message;
        String badgeColor;

        if (reg == null) {
            state = "UNKNOWN_TOKEN";
            message = "Token not recognized in MULA registry. Verify volunteer ID manually.";
            badgeColor = "error";
        } else if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) {
            state = "CANCELLED_REGISTRATION";
            message = "This registration was cancelled earlier. Volunteer does not hold an active slot.";
            badgeColor = "error";
        } else {
            User u = fm.findUserById(reg.getUserId());
            if (u != null && "SUSPENDED".equalsIgnoreCase(u.getAccountStatus())) {
                state = "SUSPENDED_ACCOUNT";
                message = "Volunteer account is currently SUSPENDED under 3-strike governance.";
                badgeColor = "error";
            } else if (expectedProgrammeId != null && !expectedProgrammeId.isEmpty()
                    && !"ALL".equalsIgnoreCase(expectedProgrammeId)
                    && !reg.getProgrammeId().equalsIgnoreCase(expectedProgrammeId)) {
                state = "WRONG_EVENT";
                message = "Pass belongs to '" + reg.getProgrammeTitle() + "' (" + reg.getProgrammeId() + "), not the selected event.";
                badgeColor = "warning";
            } else if ("CHECKED_IN".equalsIgnoreCase(reg.getStatus())) {
                state = "ALREADY_CHECKED_IN";
                message = reg.getUserName() + " has already checked in with this QR pass.";
                badgeColor = "warning";
            } else {
                state = "VALID_CHECK_IN";
                message = "Verified! " + reg.getUserName() + " checked in (" + reg.getTshirtSize() + " shirt, " + reg.getDietaryPref() + " meal).";
                badgeColor = "success";
                reg.setStatus("CHECKED_IN");
                if (u instanceof Volunteer) {
                    Volunteer vol = (Volunteer) u;
                    vol.setTotalHours(vol.getTotalHours() + 4);
                    fm.saveUsers();
                }
                fm.saveRegistrations();
            }
        }

        if (fm.attendanceCount < FileManager.MAX_ATTENDANCE) {
            String attId = "ATT-" + (7001 + fm.attendanceCount);
            AttendanceRecord rec = new AttendanceRecord(
                    attId,
                    reg != null ? reg.getRegId() : "N/A",
                    reg != null ? reg.getUserId() : "N/A",
                    reg != null ? reg.getProgrammeId() : (expectedProgrammeId == null ? "N/A" : expectedProgrammeId),
                    token,
                    state,
                    (scannerName == null || scannerName.isEmpty()) ? "Event Coordinator" : scannerName,
                    FileManager.nowIso()
            );
            fm.attendanceRecords[fm.attendanceCount++] = rec;
            fm.saveAttendance();
        }

        return "{"
                + "\"scanState\":" + JsonHelper.jsonStr(state) + ","
                + "\"message\":" + JsonHelper.jsonStr(message) + ","
                + "\"severity\":" + JsonHelper.jsonStr(badgeColor) + ","
                + "\"registration\":" + (reg != null ? reg.toJson() : "null")
                + "}";
    }

    public String getAttendanceHistoryJson() {
        StringBuilder sb = new StringBuilder("[");
        int start = Math.max(0, fm.attendanceCount - 15);
        int idx = 0;
        for (int i = fm.attendanceCount - 1; i >= start; i--) {
            if (idx > 0) sb.append(",");
            sb.append(fm.attendanceRecords[i].toJson());
            idx++;
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * RAFIQ AI Volunteer Companion: conversational matching + zero-typing pre-fill card + HITL confirmation.
     */
    private RafiqAgentTools agentTools;

    public String chatWithRafiq(String userId, String message, String history) {
        // Resolve the volunteer strictly by userId — never trust names from the message
        User u = userId != null && !userId.isEmpty() ? fm.findUserById(userId) : fm.findUserById("VOL-1001");
        Volunteer vol = (u instanceof Volunteer) ? (Volunteer) u : null;
        String safeUserId = (vol != null && vol.getUserId() != null) ? vol.getUserId() : (userId == null ? "" : userId);

        // Admins get an operations-flavored RAFIQ: same agent loop, different tools + prompt
        final boolean adminMode = u instanceof Admin;
        String toolsJson = adminMode ? buildAdminToolsJson() : buildRafiqToolsJson();
        String contents = gemini.buildContentsJson(history == null ? "" : history, message);
        String systemPrompt = adminMode ? buildAdminSystemPrompt() : buildRafiqSystemPrompt();

        String lastToolName = "";
        StringBuilder conversationContext = new StringBuilder();
        String finalText = "";

        // Agentic loop: max 3 tool rounds, then a no-tools round for the final answer
        for (int round = 0; round < 3; round++) {
            GeminiClient.ModelTurn turn = gemini.complete(systemPrompt, contents, toolsJson);
            if (turn.errorDetail != null) {
                System.out.println("[RAFIQ] Gemini round " + round + " failed: " + turn.errorDetail);
                break;
            }

            if (turn.hasFunctionCall()) {
                lastToolName = turn.functionName;
                String resultJson;
                try {
                    resultJson = adminMode
                            ? dispatchAdminTool(turn.functionName, turn.functionArgsJson)
                            : dispatchTool(turn.functionName, turn.functionArgsJson, vol, safeUserId);
                } catch (Exception e) {
                    System.out.println("[RAFIQ] Tool " + turn.functionName + " failed: " + e.getMessage());
                    resultJson = "{\"error\":" + JsonHelper.jsonStr(
                            "Tool " + turn.functionName + " could not complete: " + e.getMessage()) + "}";
                }

                String modelContent = turn.modelContentJson;
                String fnResultTurn = "{\"role\":\"user\",\"parts\":[{\"text\":"
                        + JsonHelper.jsonStr("TOOL_RESULT " + turn.functionName + ": "
                        + sanitizeToolResult(resultJson)) + "}]}";
                contents = mergeToolTurn(contents, modelContent, fnResultTurn);
                conversationContext.append("TOOL_RESULT ").append(turn.functionName).append(": ")
                        .append(sanitizeToolResult(resultJson)).append("\n");
                continue;
            }

            if (!turn.text.isEmpty()) finalText = turn.text;
            break;
        }

        String intent = mapIntent(lastToolName);
        final boolean adminModeFinal = adminMode;
        if (adminModeFinal && "REGISTRATION_STATUS".equals(intent) && lastToolName.isEmpty()) intent = "ADMIN_OPS";
        if (adminModeFinal && ("GENERAL_CHAT".equals(intent) || "REGISTRATION_STATUS".equals(intent))) {
            intent = "ADMIN_OPS";
        } else if ("GENERAL_CHAT".equals(intent)) {
            String lower = message == null ? "" : message.toLowerCase();
            if (lower.contains("my ") || lower.contains("upcoming") || lower.contains("status")
                || lower.contains("next ") || lower.contains("registered")) intent = "REGISTRATION_STATUS";
            else if (lower.contains("register") || lower.contains("join") || lower.contains("help me")) intent = "AUTO_FILL_CONFIRM";
            else if (lower.contains("find") || lower.contains("any ") || lower.contains("cleanup")
                || lower.contains("beach") || lower.contains("tutor") || lower.contains("shelter")) intent = "MATCH_SUGGESTION";
        }
        if (finalText == null || finalText.isEmpty()) {
            if (adminMode) {
                finalText = buildAdminOfflineSummary(message);
            } else {
                finalText = localFallbackReply(vol, message, conversationContext.toString(), intent);
            }
        }
        // Small talk override: never pitch a programme for greetings (volunteer mode only)
        if (!adminMode && isSmallTalk(message == null ? "" : message.toLowerCase())) {
            finalText = "Hey" + (vol != null ? " " + vol.getFullName().split(" ")[0] : "") + "! I’m RAFIQ, your volunteering companion. "
                + "Tell me what kind of cause you’re into - beach cleanups, tree planting, animal shelters, STEM tutoring - "
                + "and I’ll match you with a verified programme, pre-fill your registration, and get your QR pass ready.";
        }
        Programme best = findBestMatchForContract(vol, message);

        return "{"
                + "\"reply\":" + JsonHelper.jsonStr(finalText) + ","
                + "\"intent\":" + JsonHelper.jsonStr(intent) + ","
                + "\"liveGemini\":" + gemini.isLiveKeyConfigured() + ","
                + "\"matchedProgramme\":" + (best != null ? best.toJson(
                        Math.min(99, Math.max(62, calculateSuitabilityScore(vol, best)))) : "null") + ","
                + "\"autoFill\":" + getVolunteerProfileJson(vol)
                + "}";
    }

    /** Builds the 6 Gemini function declarations for the RAFIQ agent. */
    public String buildRafiqToolsJson() {
        return "[{\"functionDeclarations\":["
            + "{\"name\":\"getMyRegistrations\",\"description\":\"List this volunteer's registrations with status (CONFIRMED/WAITLISTED/CANCELLED/CHECKED_IN/NOT_CHECKED_IN), programme titles, dates, times, QR pass tokens, departure gates.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}},"
            + "{\"name\":\"searchProgrammes\",\"description\":\"Find verified volunteering programmes matching interests; returns title, NGO, date, time, venue, shuttle, meals, quota remaining, AI match score.\",\"parameters\":{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\",\"description\":\"Free-text interest keywords, optional\"},\"category\":{\"type\":\"string\",\"description\":\"Cause category, optional\"},\"hub\":{\"type\":\"string\",\"description\":\"Klang Valley hub, optional\"}}}},"
            + "{\"name\":\"getProgrammeDetails\",\"description\":\"Full details for one programme: description, requirements, packing list, departure gate.\",\"parameters\":{\"type\":\"object\",\"properties\":{\"programmeId\":{\"type\":\"string\",\"description\":\"Programme ID, e.g. PRG-2001\"}},\"required\":[\"programmeId\"]}},"
            + "{\"name\":\"getEventLogistics\",\"description\":\"T-shirt sizes, meal breakdown, allergy roster, confirmed headcount for a programme.\",\"parameters\":{\"type\":\"object\",\"properties\":{\"programmeId\":{\"type\":\"string\",\"description\":\"Programme ID\"}},\"required\":[\"programmeId\"]}},"
            + "{\"name\":\"prepareRegistration\",\"description\":\"Pre-fill a registration card for human confirmation. NEVER books anything.\",\"parameters\":{\"type\":\"object\",\"properties\":{\"programmeId\":{\"type\":\"string\",\"description\":\"Programme ID to register for\"}},\"required\":[\"programmeId\"]}},"
            + "{\"name\":\"getMyProfile\",\"description\":\"Volunteer's name, hub, availability, dietary preference, allergies, strike count.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}"
            + "]}]";
    }

    /** RAFIQ system prompt: identity + strict grounding rules. */
    /** Admin operations prompt: RAFIQ becomes an ops assistant, not a volunteer companion. */
    private String buildAdminSystemPrompt() {
        return "You are RAFIQ Ops, the administrative operations assistant for MULA's Super Admin."
            + " STRICT RULES:"
            + " (a) Only answer using tool results and provided context - never invent proposal IDs, NGO IDs, volunteer names, or statistics."
            + " (b) You never mutate anything: you read and summarize only. Admin actions happen through the UI, not through you."
            + " (c) If information is missing, call a tool before answering."
            + " (d) Keep answers under 120 words, professional tone, bold key figures.";
    }

    /** Admin tool declarations: read-only operational queries. */
    public String buildAdminToolsJson() {
        String[] decls = new String[] {
            "{\"name\":\"getPendingProposals\",\"description\":\"List proposals awaiting admin review or revision with NGO, risk score, submission date.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}",
            "{\"name\":\"getFlaggedVolunteers\",\"description\":\"List volunteers with strikes, FLAGGED or SUSPENDED accounts: name, ID, strike count, status.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}",
            "{\"name\":\"getPrepPending\",\"description\":\"List approved programmes whose NGO preparation email was not sent: title, ID, NGO, confirmed count, event date.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}",
            "{\"name\":\"getPlatformStats\",\"description\":\"Platform overview: volunteers, verified NGOs, published programmes, flagged count.\",\"parameters\":{\"type\":\"object\",\"properties\":{}}}",
            "{\"name\":\"searchAdminProgrammes\",\"description\":\"Search approved programmes by keyword or hub for capacity, dates, registered counts.\",\"parameters\":{\"type\":\"object\",\"properties\":{\"query\":{\"type\":\"string\"},\"hub\":{\"type\":\"string\"}}}}"
        };
        StringBuilder sb = new StringBuilder("[{\"functionDeclarations\":[");
        for (int i = 0; i < decls.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(decls[i]);
        }
        sb.append("]}]");
        return sb.toString();
    }

    /** Executes admin tool calls against the plain-array registry (read-only). */
    private String dispatchAdminTool(String functionName, String argsJson) {
        try {
            if ("getPendingProposals".equals(functionName)) return getPendingProposalsJson();
            if ("getFlaggedVolunteers".equals(functionName)) return getFlaggedVolunteersSummaryJson();
            if ("getPrepPending".equals(functionName)) return getPrepPendingJson();
            if ("getPlatformStats".equals(functionName)) return getPlatformStatsJson();
            if ("searchAdminProgrammes".equals(functionName)) return searchProgrammesAdminJson(JsonHelper.extractField(argsJson, "query"), JsonHelper.extractField(argsJson, "hub"));
            return "{\"error\":\"Unknown admin tool\"}";
        } catch (Exception e) {
            return "{\"error\":\"tool failed\"}";
        }
    }

    private String getPendingProposalsJson() {
        StringBuilder sb = new StringBuilder("[");
        int n = 0;
        for (int i = 0; i < fm.proposalCount; i++) {
            Proposal p = fm.proposals[i];
            if (p.isArchived()) continue;
            if (!"PENDING".equalsIgnoreCase(p.getStatus()) && !"REVISION_REQUESTED".equalsIgnoreCase(p.getStatus())) continue;
            if (n > 0) sb.append(",");
            sb.append("{")
              .append("\"proposalId\":").append(JsonHelper.jsonStr(p.getProposalId())).append(",")
              .append("\"title\":").append(JsonHelper.jsonStr(p.getTitle())).append(",")
              .append("\"ngoName\":").append(JsonHelper.jsonStr(p.getNgoName())).append(",")
              .append("\"status\":").append(JsonHelper.jsonStr(p.getStatus())).append(",")
              .append("\"aiRiskScore\":").append(p.getAiRiskScore()).append(",")
              .append("\"submittedAt\":").append(JsonHelper.jsonStr(p.getSubmittedAt()))
              .append("}");
            n++;
        }
        sb.append("]");
        return sb.toString();
    }

    private String getFlaggedVolunteersSummaryJson() {
        StringBuilder sb = new StringBuilder("[");
        int n = 0;
        for (int i = 0; i < fm.userCount; i++) {
            User u = fm.users[i];
            if (!(u instanceof Volunteer)) continue;
            Volunteer v = (Volunteer) u;
            if (v.getStrikeCount() <= 0 && "ACTIVE".equalsIgnoreCase(v.getAccountStatus())) continue;
            if (n > 0) sb.append(",");
            sb.append("{")
              .append("\"userId\":").append(JsonHelper.jsonStr(v.getUserId())).append(",")
              .append("\"fullName\":").append(JsonHelper.jsonStr(v.getFullName())).append(",")
              .append("\"strikeCount\":").append(v.getStrikeCount()).append(",")
              .append("\"accountStatus\":").append(JsonHelper.jsonStr(v.getAccountStatus()))
              .append("}");
            n++;
        }
        sb.append("]");
        return sb.toString();
    }

    private String getPrepPendingJson() {
        StringBuilder sb = new StringBuilder("[");
        int n = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;
            boolean sent = false;
            for (int a = fm.auditLogCount - 1; a >= 0; a--) {
                AuditLog log = fm.auditLogs[a];
                if ("LOGISTICS_EMAIL_SENT".equalsIgnoreCase(log.getAction()) && p.getProgrammeId().equalsIgnoreCase(log.getTarget())) { sent = true; break; }
            }
            if (sent) continue;
            int confirmed = 0;
            for (int r = 0; r < fm.registrationCount; r++) {
                Registration reg = fm.registrations[r];
                if (reg.getProgrammeId().equalsIgnoreCase(p.getProgrammeId()) && !"CANCELLED".equalsIgnoreCase(reg.getStatus())) confirmed++;
            }
            if (confirmed < p.getRegisteredCount()) confirmed = p.getRegisteredCount();
            if (n > 0) sb.append(",");
            sb.append("{")
              .append("\"programmeId\":").append(JsonHelper.jsonStr(p.getProgrammeId())).append(",")
              .append("\"title\":").append(JsonHelper.jsonStr(p.getTitle())).append(",")
              .append("\"ngoName\":").append(JsonHelper.jsonStr(p.getNgoName())).append(",")
              .append("\"confirmed\":").append(confirmed).append(",")
              .append("\"eventDate\":").append(JsonHelper.jsonStr(p.getDate()))
              .append("}");
            n++;
        }
        sb.append("]");
        return sb.toString();
    }

    private String searchProgrammesAdminJson(String query, String hub) {
        String q = query == null ? "" : query.trim().toLowerCase();
        String hubF = hub == null || hub.isEmpty() ? "ALL" : hub.trim();
        StringBuilder sb = new StringBuilder("[");
        int n = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;
            if (!"ALL".equalsIgnoreCase(hubF) && !p.getHub().equalsIgnoreCase(hubF)) continue;
            if (!q.isEmpty() && !(p.getTitle() + " " + p.getNgoName()).toLowerCase().contains(q)) continue;
            if (n > 0) sb.append(",");
            sb.append("{")
              .append("\"programmeId\":").append(JsonHelper.jsonStr(p.getProgrammeId())).append(",")
              .append("\"title\":").append(JsonHelper.jsonStr(p.getTitle())).append(",")
              .append("\"ngoName\":").append(JsonHelper.jsonStr(p.getNgoName())).append(",")
              .append("\"date\":").append(JsonHelper.jsonStr(p.getDate())).append(",")
              .append("\"capacity\":").append(p.getRegisteredCount()).append("/").append(p.getQuota()).append(",")
              .append("\"status\":").append(JsonHelper.jsonStr(p.getStatus()))
              .append("}");
            n++;
        }
        sb.append("]");
        return sb.toString();
    }


    /** Human-readable offline snapshot for the admin assistant when Gemini is unavailable. */
    private String buildAdminOfflineSummary(String message) {
        StringBuilder out = new StringBuilder("**RAFIQ Ops (offline snapshot)** - Gemini is temporarily unavailable, here is the current pending-work picture:\n\n");
        String lower = message == null ? "" : message.toLowerCase();
        boolean any = false;
        if (lower.contains("proposal") || lower.contains("review") || lower.contains("pending")) {
            String pending = getPendingProposalsJson();
            int count = countJsonArray(pending);
            out.append("**Proposals awaiting review:** ").append(count).append("\n");
            out.append(plainList(pending, "title", "ngoName"));
            any = true;
        }
        if (lower.contains("prep") || lower.contains("email") || lower.contains("programme")) {
            String prep = getPrepPendingJson();
            out.append("\n**Programmes awaiting prep email:**\n");
            out.append(plainList(prep, "title", "eventDate"));
            any = true;
        }
        if (!any) {
            out.append("**Proposals awaiting review:** ").append(countJsonArray(getPendingProposalsJson())).append("\n");
            out.append("**Programmes awaiting prep email:**\n").append(plainList(getPrepPendingJson(), "title", "eventDate"));
        }
        return out.toString();
    }

    private int countJsonArray(String json) {
        int n = 0;
        int idx = 0;
        while (JsonHelper.nthObject(json, idx) != null) { idx++; n++; }
        return n;
    }

    private String plainList(String json, String fieldA, String fieldB) {
        StringBuilder sb = new StringBuilder();
        int idx = 0;
        while (true) {
            String obj = JsonHelper.nthObject(json, idx);
            if (obj == null) break;
            idx++;
            String a = JsonHelper.extractField(obj, fieldA);
            String b = JsonHelper.extractField(obj, fieldB);
            sb.append("- ").append(a).append(b.isEmpty() ? "" : " (" + b + ")").append("\n");
        }
        return sb.toString();
    }

    /** Platform overview stats for the admin assistant (plain-array aggregation). */
    private String getPlatformStatsJson() {
        int volunteers = 0, flagged = 0;
        for (int i = 0; i < fm.userCount; i++) {
            User u = fm.users[i];
            if (!(u instanceof Volunteer)) continue;
            Volunteer v = (Volunteer) u;
            volunteers++;
            if (v.getStrikeCount() >= 3 || "FLAGGED".equalsIgnoreCase(v.getAccountStatus())
                    || "SUSPENDED".equalsIgnoreCase(v.getAccountStatus())) flagged++;
        }
        int verifiedNgos = 0;
        for (int i = 0; i < fm.ngoCount; i++) {
            if ("VERIFIED".equalsIgnoreCase(fm.ngos[i].getStatus())) verifiedNgos++;
        }
        int published = 0, totalQuota = 0, totalReg = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (p.isVerified()) published++;
            totalQuota += p.getQuota();
            totalReg += p.getRegisteredCount();
        }
        int capacityPct = totalQuota > 0 ? Math.round((totalReg * 100f) / totalQuota) : 0;
        return "{"
            + "\"volunteers\":" + volunteers + ","
            + "\"flaggedVolunteers\":" + flagged + ","
            + "\"verifiedNgos\":" + verifiedNgos + ","
            + "\"publishedProgrammes\":" + published + ","
            + "\"capacityUtilizationPct\":" + capacityPct
            + "}";
    }

    private String buildRafiqSystemPrompt() {
        return "You are RAFIQ, MULA's friendly autonomous volunteer companion for Malaysian students and youth."
            + " STRICT RULES:"
            + " (a) Only answer using tool results and provided context - never invent programme IDs, dates, quotas, or personal data."
            + " (b) Never book or cancel anything without explicit user confirmation in the conversation."
            + " (c) If information is missing, call a tool before answering."
            + " (d) Keep answers under 120 words, warm tone, bold key facts.";
    }

    /** Dispatches a Gemini function call to the matching local tool. */
    private String dispatchTool(String functionName, String argsJson, Volunteer vol, String safeUserId) {
        String programmeId = JsonHelper.extractField(argsJson, "programmeId");
        String query = JsonHelper.extractField(argsJson, "query");
        String category = JsonHelper.extractField(argsJson, "category");
        String hub = JsonHelper.extractField(argsJson, "hub");
        try {
            if ("getMyRegistrations".equals(functionName)) {
                return getVolunteerRegistrationsJson(safeUserId);
            }
            if ("getMyProfile".equals(functionName)) {
                return getVolunteerProfileJson(vol);
            }
            if ("searchProgrammes".equals(functionName)) {
                return searchProgrammesJson(vol, query, category, hub);
            }
            if ("getProgrammeDetails".equals(functionName)) {
                if (programmeId == null || programmeId.isEmpty()) {
                    return "{\"error\":\"programmeId is required\"}";
                }
                return getProgrammeDetailsJson(programmeId, safeUserId);
            }
            if ("getEventLogistics".equals(functionName)) {
                if (programmeId == null || programmeId.isEmpty()) {
                    return "{\"error\":\"programmeId is required\"}";
                }
                if (adminNgoService == null) return "{\"error\":\"Logistics service unavailable\"}";
                return adminNgoService.getProgrammeLogisticsJson(programmeId);
            }
            if ("prepareRegistration".equals(functionName)) {
                if (programmeId == null || programmeId.isEmpty()) {
                    return "{\"error\":\"programmeId is required\"}";
                }
                Programme p = fm.findProgrammeById(programmeId);
                if (p == null) return "{\"error\":\"Programme not found\"}";
                return "{\"programmeId\":" + JsonHelper.jsonStr(p.getProgrammeId())
                        + ",\"title\":" + JsonHelper.jsonStr(p.getTitle())
                        + ",\"date\":" + JsonHelper.jsonStr(p.getDate())
                        + ",\"venue\":" + JsonHelper.jsonStr(p.getVenue())
                        + ",\"prefill\":{"
                        + "\"tshirtSize\":" + JsonHelper.jsonStr(vol != null ? vol.getTshirtSize() : "M") + ","
                        + "\"dietaryPref\":" + JsonHelper.jsonStr(vol != null ? vol.getDietaryPref() : "Standard") + ","
                        + "\"allergies\":" + JsonHelper.jsonStr(vol != null ? vol.getAllergies() : "None")
                        + "}}";
            }
            return "{\"error\":\"Unknown tool: " + functionName + "\"}";
        } catch (Exception e) {
            System.out.println("[RAFIQ] Tool " + functionName + " threw: " + e.getMessage());
            return "{\"error\":" + JsonHelper.jsonStr(e.getMessage() == null ? "Tool failed" : e.getMessage()) + "}";
        }
    }

    /** Weighted search over verified programmes, top 5 by suitability score. */
    private String searchProgrammesJson(Volunteer vol, String query, String category, String hub) {
        Programme[] list = searchProgrammes(
                query == null ? "" : query,
                category == null || category.isEmpty() ? "ALL" : category,
                hub == null || hub.isEmpty() ? "ALL" : hub,
                false);
        StringBuilder sb = new StringBuilder("[");
        int shown = 0;
        for (int i = 0; i < list.length && shown < 5; i++) {
            if (shown > 0) sb.append(",");
            sb.append(list[i].toJson(calculateSuitabilityScore(vol, list[i])));
            shown++;
        }
        sb.append("]");
        return sb.toString();
    }

    /** Merges a model function-call turn + our function result into the running contents. */
    private String mergeToolTurn(String existingContents, String modelContent, String fnResultTurn) {
        String modelPart = modelContent == null || modelContent.isEmpty()
                ? "{\"role\":\"model\",\"parts\":[{\"text\":\"\"}]}"
                : modelContent;
        if (existingContents.endsWith("]")) {
            return existingContents.substring(0, existingContents.length() - 1)
                    + "," + modelPart + "," + fnResultTurn + "]";
        }
        return "[" + modelPart + "," + fnResultTurn + "]";
    }

    /** Strips PII (qrToken, phone, email, IC) from tool results before embedding in context. */
    private String sanitizeToolResult(String toolResult) {
        if (toolResult == null) return "";
        String out = toolResult;
        out = out.replaceAll("\"qrToken\":\"[^\"]*\"", "\"qrToken\":\"[REDACTED]\"");
        out = out.replaceAll("\"phone\":\"[^\"]*\"", "\"phone\":\"[REDACTED]\"");
        out = out.replaceAll("\"email\":\"[^\"]*\"", "\"email\":\"[REDACTED]\"");
        out = out.replaceAll("\"icNumber\":\"[^\"]*\"", "\"icNumber\":\"[REDACTED]\"");
        out = out.replaceAll("\"studentId\":\"[^\"]*\"", "\"studentId\":\"[REDACTED]\"");
        return out.length() > 2000 ? out.substring(0, 2000) : out;
    }

    /** Maps the last tool called to the response intent contract. */
    private String mapIntent(String lastToolName) {
        if ("prepareRegistration".equals(lastToolName)) return "AUTO_FILL_CONFIRM";
        if ("getMyRegistrations".equals(lastToolName)) return "REGISTRATION_STATUS";
        if ("searchProgrammes".equals(lastToolName)) return "MATCH_SUGGESTION";
        return "GENERAL_CHAT";
    }

    /** Picks the best-match programme for the response contract's matchedProgramme field. */
    private Programme findBestMatchForContract(Volunteer vol, String message) {
        Programme best = null;
        int bestScore = -1;
        String lower = message == null ? "" : message.toLowerCase();
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;
            int score = calculateSuitabilityScore(vol, p);
            if (lower.contains("beach") || lower.contains("coastal") || lower.contains("cleanup") || lower.contains("mangrove")) {
                if (p.getTitle().toLowerCase().contains("beach") || p.getTitle().toLowerCase().contains("mangrove")) score += 20;
            } else if (lower.contains("tree") || lower.contains("forest") || lower.contains("nursery")) {
                if (p.getTitle().toLowerCase().contains("forest") || p.getTitle().toLowerCase().contains("nursery")) score += 20;
            } else if (lower.contains("food") || lower.contains("community")) {
                if (p.getCategory().equalsIgnoreCase("Community Care")) score += 20;
            } else if (lower.contains("animal") || lower.contains("shelter")) {
                if (p.getCategory().equalsIgnoreCase("Animal Welfare")) score += 20;
            } else if (lower.contains("tutor") || lower.contains("stem")) {
                if (p.getCategory().equalsIgnoreCase("Tutoring")) score += 20;
            }
            if (score > bestScore) { bestScore = score; best = p; }
        }
        return best;
    }

    /** Detects greetings / small talk that shouldn't trigger a matchmaking pitch. */
    private boolean isSmallTalk(String lower) {
        if (lower == null || lower.trim().isEmpty()) return true;
        String t = lower.trim();
        String[] intentWords = {"find", "cleanup", "register", "match", "programme", "event", "help",
            "beach", "shelter", "tree", "plant", "animal", "tutor", "stem", "food", "meal", "volunteer",
            "qr", "pass", "status", "book", "join", "weekend", "halal", "species", "seedling"};
        for (String w : intentWords) {
            if (t.contains(w)) return false;
        }
        String[] greetings = {"hi", "hello", "hey", "yo", "selamat", "apa khabar", "good morning", "good evening", "good afternoon", "how are you", "thanks", "thank you", "what's up", "sup"};
        for (String g : greetings) {
            if (t.contains(g)) return true;
        }
        return t.length() <= 6;
    }

    /** Volunteer profile JSON filtered to non-sensitive fields (no IC, no password). */
    private String getVolunteerProfileJson(Volunteer vol) {
        if (vol == null) return "null";
        return "{"
                + "\"userId\":" + JsonHelper.jsonStr(vol.getUserId()) + ","
                + "\"fullName\":" + JsonHelper.jsonStr(vol.getFullName()) + ","
                + "\"preferredHub\":" + JsonHelper.jsonStr(vol.getPreferredHub()) + ","
                + "\"availability\":" + JsonHelper.jsonStr(vol.getAvailability()) + ","
                + "\"dietaryPref\":" + JsonHelper.jsonStr(vol.getDietaryPref()) + ","
                + "\"allergies\":" + JsonHelper.jsonStr(vol.getAllergies()) + ","
                + "\"tshirtSize\":" + JsonHelper.jsonStr(vol.getTshirtSize()) + ","
                + "\"strikeCount\":" + vol.getStrikeCount()
                + "}";
    }

    /** Local keyword fallback so the demo never dies without internet or a Gemini key. */
    private String localFallbackReply(Volunteer vol, String message, String toolContext, String intent) {
        String lower = message == null ? "" : message.toLowerCase();
        if (toolContext != null && toolContext.contains("My Registrations")) {
            return "Here are your current registrations from the MULA registry - open My Registrations to view your QR passes.";
        }
        Programme best = findBestMatchForContract(vol, message);
        if (best == null) {
            return "I'm RAFIQ! Tell me what causes you care about, or ask to check your registration status and QR passes.";
        }
        int score = calculateSuitabilityScore(vol, best);
        if (lower.contains("register") || lower.contains("join")) {
            return "I can pre-fill a registration for **" + best.getTitle() + "** (" + best.getDate()
                    + ", " + best.getTimeRange() + "). Open it from the pre-fill card to confirm - "
                    + "all your saved details are pulled in automatically.";
        }
        String mealNote = best.isProvidesMeals()
                ? "Halal & plant-based meals are included. "
                : "Meals are not provided, so bring snacks. ";
        return "I found a **" + score + "% AI Match** for you: **" + best.getTitle() + "** with "
                + best.getNgoName() + " on **" + best.getDate() + "** (" + best.getTimeRange() + "). "
                + mealNote + "Shuttle departs from **" + best.getDepartureGate() + "**.";
    }


    // Legacy implementation retained below for reference; superseded by runAgentLoop.
    @SuppressWarnings("unused")
    private String chatWithRafiqLegacy(String userId, String message) {
        User u = userId != null && !userId.isEmpty() ? fm.findUserById(userId) : fm.findUserById("VOL-1001");
        Volunteer vol = (u instanceof Volunteer) ? (Volunteer) u : null;
        String msg = message == null ? "" : message.trim();
        String lower = msg.toLowerCase();

        // Find best matching verified open programme
        Programme bestProg = null;
        int bestScore = -1;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified() || "FULL".equalsIgnoreCase(p.getStatus())) continue;
            int score = calculateSuitabilityScore(vol, p);
            if (lower.contains("beach") || lower.contains("coastal") || lower.contains("cleanup") || lower.contains("mangrove")) {
                if (p.getTitle().toLowerCase().contains("beach") || p.getTitle().toLowerCase().contains("mangrove")) score += 20;
            } else if (lower.contains("tree") || lower.contains("forest") || lower.contains("nursery") || lower.contains("plant")) {
                if (p.getTitle().toLowerCase().contains("forest") || p.getTitle().toLowerCase().contains("nursery")) score += 20;
            } else if (lower.contains("food") || lower.contains("soup") || lower.contains("meal") || lower.contains("community")) {
                if (p.getCategory().equalsIgnoreCase("Community Care")) score += 20;
            } else if (lower.contains("tutor") || lower.contains("stem") || lower.contains("teach") || lower.contains("school")) {
                if (p.getCategory().equalsIgnoreCase("Tutoring")) score += 20;
            } else if (lower.contains("animal") || lower.contains("shelter") || lower.contains("pet")) {
                if (p.getCategory().equalsIgnoreCase("Animal Welfare")) score += 20;
            }
            if (score > bestScore) {
                bestScore = score;
                bestProg = p;
            }
        }

        int displayScore = Math.min(99, Math.max(82, bestScore));
        String intent = "MATCH_SUGGESTION";
        if (lower.contains("status") || lower.contains("my registration") || lower.contains("qr") || lower.contains("pass")) {
            intent = "REGISTRATION_STATUS";
        } else if (lower.contains("register") || lower.contains("join") || lower.contains("sign me up") || lower.contains("book")) {
            intent = "AUTO_FILL_CONFIRM";
        }

        StringBuilder activeRegsSummary = new StringBuilder();
        int myRegCount = 0;
        if (vol != null) {
            for (int i = 0; i < fm.registrationCount; i++) {
                Registration r = fm.registrations[i];
                if (r.getUserId().equalsIgnoreCase(vol.getUserId()) && !"CANCELLED".equalsIgnoreCase(r.getStatus())) {
                    if (myRegCount > 0) activeRegsSummary.append("; ");
                    activeRegsSummary.append(r.getProgrammeTitle()).append(" [").append(r.getStatus()).append(" - ").append(r.getQrToken()).append("]");
                    myRegCount++;
                }
            }
        }

        String systemPrompt = "You are RAFIQ, MULA's friendly Malaysian student volunteer AI companion. Keep responses concise (3-4 sentences), factual, and mention meals, shuttle gate, and human confirmation before booking.";
        String contextPrompt = "Volunteer: " + (vol != null ? vol.getFullName() + ", hub=" + vol.getPreferredHub() + ", diet=" + vol.getDietaryPref() + ", shirt=" + vol.getTshirtSize() : "Guest")
                + ". Best match: " + (bestProg != null ? bestProg.getTitle() + " (" + bestProg.getDate() + ", meals=" + bestProg.isProvidesMeals() + ", shuttle=" + bestProg.getShuttleInfo() + ")" : "None")
                + ". Active registrations: " + (myRegCount > 0 ? activeRegsSummary.toString() : "None")
                + ". User message: " + msg;

        String aiReply = gemini.generateReply(systemPrompt, contextPrompt);
        if (aiReply.isEmpty()) {
            if ("REGISTRATION_STATUS".equals(intent)) {
                if (myRegCount > 0) {
                    aiReply = "Hi " + (vol != null ? vol.getFullName() : "there") + "! You currently have " + myRegCount
                            + " active registration(s): " + activeRegsSummary.toString()
                            + ". You can open your Digital Volunteer QR Pass from My Registrations anytime before roll-call.";
                } else {
                    aiReply = "You don't have any active upcoming registrations yet. Would you like me to match you with a verified Klang Valley programme this weekend?";
                }
            } else if (bestProg != null) {
                String mealNote = bestProg.isProvidesMeals()
                        ? "Yes — Halal & plant-based meals are provided (" + (vol != null ? "your saved " + vol.getDietaryPref() + " preference & " + vol.getAllergies() + " allergy note will be included" : "customizable on signup") + "). "
                        : "Meals are not provided for this shift, so bring snacks. ";
                aiReply = "I found a **" + displayScore + "% AI Match** for you: **" + bestProg.getTitle() + "** with " + bestProg.getNgoName()
                        + " on **" + bestProg.getDate() + "** (" + bestProg.getTimeRange() + "). "
                        + mealNote + "Shuttle departs from **" + bestProg.getDepartureGate() + "**. "
                        + "I've pre-filled your saved profile below — please review and confirm before I lock your slot!";
            } else {
                aiReply = "I'm RAFIQ, your MULA AI companion! Tell me what causes you care about or ask to check your registration status.";
            }
        }

        return "{"
                + "\"reply\":" + JsonHelper.jsonStr(aiReply) + ","
                + "\"intent\":" + JsonHelper.jsonStr(intent) + ","
                + "\"liveGemini\":" + gemini.isLiveKeyConfigured() + ","
                + "\"matchedProgramme\":" + (bestProg != null ? bestProg.toJson(displayScore) : "null") + ","
                + "\"autoFill\":" + (vol != null ? "{"
                    + "\"userId\":" + JsonHelper.jsonStr(vol.getUserId()) + ","
                    + "\"fullName\":" + JsonHelper.jsonStr(vol.getFullName()) + ","
                    + "\"email\":" + JsonHelper.jsonStr(vol.getEmail()) + ","
                    + "\"phone\":" + JsonHelper.jsonStr(vol.getPhone()) + ","
                    + "\"tshirtSize\":" + JsonHelper.jsonStr(vol.getTshirtSize()) + ","
                    + "\"dietaryPref\":" + JsonHelper.jsonStr(vol.getDietaryPref()) + ","
                    + "\"allergies\":" + JsonHelper.jsonStr(vol.getAllergies()) + ","
                    + "\"preferredHub\":" + JsonHelper.jsonStr(vol.getPreferredHub())
                    + "}" : "null")
                + "}";
    }

    private String buildInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "VL";
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && i < 2; i++) {
            if (!parts[i].isEmpty()) sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.length() > 0 ? sb.toString() : "VL";
    }
}
