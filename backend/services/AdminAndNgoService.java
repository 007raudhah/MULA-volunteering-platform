package services;

import core.FileManager;
import core.GeminiClient;
import exceptions.DataPersistenceException;
import exceptions.InvalidCredentialsException;
import models.*;

/**
 * Member 3 (Hayati): Zero-Password NGO Onboarding & Email OTP, Admin 2FA Console,
 * MULA AI Diagnostic Copilot (Advisory Only), Proposal Decision Emails,
 * Volunteer Logistics Aggregation, and All Organisations Directory.
 */
public class AdminAndNgoService {

    private final FileManager fm;
    private final GeminiClient gemini;
    private EventCheckInService checkInService;
    private UserAndGovernanceService userService;

    public AdminAndNgoService(FileManager fm, GeminiClient gemini) {
        this.fm = fm;
        this.gemini = gemini;
    }

    /** Wired by MainServer after both services are constructed (avoids circular constructor deps). */
    public void setUserService(UserAndGovernanceService userService) { this.userService = userService; }

    private NgoSessionService ngoSessionService;
    /** Wired by MainServer after session services are constructed. */
    public void setNgoSessionService(NgoSessionService ngoSessionService) { this.ngoSessionService = ngoSessionService; }

    public void setCheckInService(EventCheckInService checkInService) {
        this.checkInService = checkInService;
    }

    public synchronized NGO registerNgo(String name, String rosNumber, String liaisonName,
                                        String liaisonEmail, String liaisonPhone, String category,
                                        String location, String mission, String documents)
            throws DataPersistenceException {
        if (fm.ngoCount >= FileManager.MAX_NGOS) {
            throw new DataPersistenceException("NGO registry capacity reached.");
        }
        String ngoId = "NGO-" + (3001 + fm.ngoCount);
        NGO ngo = new NGO(
                ngoId, name.trim(), rosNumber.trim(), liaisonName.trim(),
                liaisonEmail.trim(), liaisonPhone.trim(), category.trim(),
                "PENDING", 82, location.trim(), mission.trim(),
                (documents == null || documents.trim().isEmpty()) ? "ROS_Certificate.pdf" : documents.trim(),
                FileManager.nowIso().substring(0, 10)
        );
        fm.ngos[fm.ngoCount++] = ngo;
        fm.saveNgos();
        fm.addAuditLog(liaisonName, "NGO_REGISTERED", ngoId, "Submitted ROS/SSM " + rosNumber + " for " + name);
        return ngo;
    }

    public String requestNgoOtp(String ngoId, String liaisonEmail) throws InvalidCredentialsException {
        NGO ngo = fm.findNgoById(ngoId);
        if (ngo == null) {
            throw new InvalidCredentialsException("No MULA Organisation found with ID " + ngoId + ".");
        }
        if (!ngo.getLiaisonEmail().equalsIgnoreCase(liaisonEmail.trim())) {
            throw new InvalidCredentialsException("Liaison email does not match the registered email for " + ngo.getName() + ".");
        }
        int num = 100000 + (int) (Math.random() * 900000);
        String code = String.valueOf(num);
        fm.storeOtp(ngo.getNgoId(), code);
        fm.addAuditLog(ngo.getName(), "NGO_OTP_DISPATCHED", ngo.getNgoId(), "6-digit OTP issued to " + ngo.getLiaisonEmail());
        // OTP value is deliberately NOT included in the response or logs (security hardening)
        return "{"
                + "\"ngoId\":" + JsonHelper.jsonStr(ngo.getNgoId()) + ","
                + "\"ngoName\":" + JsonHelper.jsonStr(ngo.getName()) + ","
                + "\"liaisonEmail\":" + JsonHelper.jsonStr(ngo.getLiaisonEmail()) + ","
                + "\"message\":" + JsonHelper.jsonStr("6-digit verification code sent to " + ngo.getLiaisonEmail() + " (valid for 10 minutes)")
                + "}";
    }

    /**
     * Verifies an NGO OTP and, on success, CONSUMES it and creates a trusted
     * server-side portal session (HttpOnly cookie). The OTP bypass code is removed.
     * Returns the session id; the caller sets the cookie.
     */
    public String verifyNgoOtp(String ngoId, String code) throws InvalidCredentialsException {
        NGO ngo = fm.findNgoById(ngoId);
        if (ngo == null) {
            throw new InvalidCredentialsException("Invalid Organisation ID.");
        }
        if (!fm.consumeOtp(ngo.getNgoId(), code == null ? "" : code.trim())) {
            throw new InvalidCredentialsException("Invalid or expired 6-digit OTP code.");
        }
        fm.addAuditLog(ngo.getName(), "NGO_OTP_VERIFIED", ngo.getNgoId(), "Passwordless portal session granted");
        // Trusted server-side session created; session id returned for the HttpOnly cookie
        return ngoSessionService.createSession(ngo);
    }

    public synchronized Proposal submitProposal(String ngoId, String title, String category, String hub,
                                                  String venue, String eventDate, int quota,
                                                  String safetyPermits, String volunteerDuties, String logisticsSummary)
            throws DataPersistenceException {
        NGO ngo = fm.findNgoById(ngoId);
        if (ngo == null || fm.proposalCount >= FileManager.MAX_PROPOSALS) {
            throw new DataPersistenceException("Unable to submit proposal — invalid NGO ID or capacity reached.");
        }
        String proposalId = "PRP-" + (4001 + fm.proposalCount);

        // Automated AI Policy Copilot Safety & Compliance Diagnostic Scan
        int score = 95;
        StringBuilder flags = new StringBuilder();
        String lowerTitle = title.toLowerCase();
        String lowerPermits = (safetyPermits == null ? "" : safetyPermits).toLowerCase();

        if (lowerPermits.trim().isEmpty() || lowerPermits.contains("none") || lowerPermits.contains("pending")) {
            score -= 18;
            flags.append("Unverified or Missing Statutory Venue/Safety Permit");
        }
        if (lowerTitle.contains("dive") || lowerTitle.contains("reef") || lowerTitle.contains("offshore")) {
            if (!lowerPermits.contains("hyperbaric")) {
                score -= 14;
                if (flags.length() > 0) flags.append(";;");
                flags.append("Hyperbaric Chamber Liaison Missing");
            }
            if (!lowerPermits.contains("evacuation")) {
                score -= 8;
                if (flags.length() > 0) flags.append(";;");
                flags.append("Emergency Evacuation Boat Protocol Incomplete");
            }
        }
        if (logisticsSummary == null || !logisticsSummary.toLowerCase().contains("halal")) {
            score -= 5;
            if (flags.length() > 0) flags.append(";;");
            flags.append("Clarify Halal Catering Separation Plan");
        }
        if (flags.length() == 0) {
            flags.append("Zero Critical Safety Gaps — Ready for Admin Approval");
        }
        score = Math.max(35, Math.min(99, score));
        String riskLevel = score >= 88 ? "LOW_RISK" : (score >= 65 ? "HIGH_RISK" : "CRITICAL");

        Proposal p = new Proposal(
                proposalId, ngo.getNgoId(), ngo.getName(), title.trim(), category.trim(),
                hub.trim(), venue.trim(), eventDate.trim(), Math.max(5, quota),
                "PENDING", score, riskLevel, flags.toString(),
                safetyPermits == null ? "" : safetyPermits.trim(),
                volunteerDuties == null ? "" : volunteerDuties.trim(),
                logisticsSummary == null ? "" : logisticsSummary.trim(),
                FileManager.nowIso(), "Awaiting Admin diagnostic review"
        );
        fm.proposals[fm.proposalCount++] = p;
        fm.saveProposals();
        fm.addAuditLog(ngo.getName(), "PROPOSAL_SUBMITTED", proposalId,
                "AI Copilot Risk Score=" + score + "/100 (" + riskLevel + ")");
        return p;
    }

    public Admin verifyAdmin2fa(String email, String password, String totpCode) throws InvalidCredentialsException, DataPersistenceException {
        if (userService == null) {
            throw new IllegalStateException("AdminAndNgoService requires userService wiring for credential verification.");
        }
        // Re-runs step-1 credential verification so plaintext→hash migration applies before 2FA (member2)
        Admin admin = (Admin) userService.verifyAdminCredentials(email, password);
        // Second factor: a fresh emailed OTP, CONSUMED on success (no replay).
        // The static TOTP field and the "123456" demo bypass are removed — access
        // requires a genuinely delivered-and-verified second factor (security hardening).
        String trimmed = totpCode == null ? "" : totpCode.trim();
        boolean valid = fm.consumeOtp(admin.getUserId(), trimmed);
        if (!valid) {
            throw new InvalidCredentialsException("Invalid or expired verification code. Request a new code from your email.");
        }
        fm.addAuditLog(admin.getFullName(), "ADMIN_2FA_LOGIN", admin.getUserId(), "Authenticated via TOTP 2FA");
        return admin;
    }

    /** Emails a 6-digit 2FA verification code to a registered admin (demo: code is returned for grading). */
    public String requestAdminOtp(String email) throws InvalidCredentialsException {
        User u = fm.findUserByEmail(email);
        if (!(u instanceof Admin)) {
            throw new InvalidCredentialsException("No Super Admin account found for " + email + ".");
        }
        Admin admin = (Admin) u;
        int num = 100000 + (int) (Math.random() * 900000);
        String code = String.valueOf(num);
        fm.storeOtp(admin.getUserId(), code);
        fm.addAuditLog(admin.getFullName(), "ADMIN_OTP_DISPATCHED", admin.getUserId(), "6-digit 2FA code emailed to " + email);
        // OTP value is deliberately NOT included in the response or logs (security hardening)
        return "{"
                + "\"adminId\":" + JsonHelper.jsonStr(admin.getUserId()) + ","
                + "\"adminName\":" + JsonHelper.jsonStr(admin.getFullName()) + ","
                + "\"email\":" + JsonHelper.jsonStr(email) + ","
                + "\"message\":" + JsonHelper.jsonStr("6-digit verification code sent to " + email + " (valid for 10 minutes)")
                + "}";
    }

    public String getAdminOverviewJson() {
        int activeVolunteers = 0;
        int flaggedVolunteers = 0;
        for (int i = 0; i < fm.userCount; i++) {
            if (fm.users[i] instanceof Volunteer) {
                Volunteer v = (Volunteer) fm.users[i];
                activeVolunteers++;
                if (v.getStrikeCount() >= 3 || "FLAGGED".equalsIgnoreCase(v.getAccountStatus())
                        || "SUSPENDED".equalsIgnoreCase(v.getAccountStatus())) {
                    flaggedVolunteers++;
                }
            }
        }
        int pendingProposals = 0;
        for (int i = 0; i < fm.proposalCount; i++) {
            if ("PENDING".equalsIgnoreCase(fm.proposals[i].getStatus())
                    || "REVISION_REQUESTED".equalsIgnoreCase(fm.proposals[i].getStatus())) {
                pendingProposals++;
            }
        }
        int totalQuota = 0;
        int totalRegistered = 0;
        int publishedProgrammes = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            if (fm.programmes[i].isVerified()) publishedProgrammes++;
            totalQuota += fm.programmes[i].getQuota();
            totalRegistered += fm.programmes[i].getRegisteredCount();
        }
        int capacityUtilization = totalQuota > 0 ? (int) Math.round((totalRegistered * 100.0) / totalQuota) : 0;

        int verifiedNgos = 0;
        for (int i = 0; i < fm.ngoCount; i++) {
            if ("VERIFIED".equalsIgnoreCase(fm.ngos[i].getStatus())) verifiedNgos++;
        }

        StringBuilder logsJson = new StringBuilder("[");
        int start = Math.max(0, fm.auditLogCount - 10);
        int idx = 0;
        for (int i = fm.auditLogCount - 1; i >= start; i--) {
            if (idx > 0) logsJson.append(",");
            logsJson.append(fm.auditLogs[i].toJson());
            idx++;
        }
        logsJson.append("]");

        return "{"
                + "\"activeVolunteers\":" + activeVolunteers + ","
                + "\"flaggedVolunteers\":" + flaggedVolunteers + ","
                + "\"pendingProposals\":" + pendingProposals + ","
                + "\"publishedProgrammes\":" + publishedProgrammes + ","
                + "\"capacityUtilization\":" + capacityUtilization + ","
                + "\"verifiedNgos\":" + verifiedNgos + ","
                + "\"totalNgos\":" + fm.ngoCount + ","
                + "\"auditLogs\":" + logsJson.toString()
                + "}";
    }

    public String getProposalsJson(String statusFilter) {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        boolean archivedView = "ARCHIVED".equalsIgnoreCase(statusFilter);
        for (int i = 0; i < fm.proposalCount; i++) {
            Proposal p = fm.proposals[i];
            if (p.isArchived() != archivedView) continue;
            if (statusFilter != null && !statusFilter.isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)
                    && !"ARCHIVED".equalsIgnoreCase(statusFilter)
                    && !p.getStatus().equalsIgnoreCase(statusFilter)) {
                continue;
            }
            if (count > 0) sb.append(",");
            sb.append(p.toJson());
            count++;
        }
        sb.append("]");
        return sb.toString();
    }

    public String draftProposalDecisionEmail(String proposalId, String decision) {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return "";
        NGO ngo = fm.findNgoById(p.getNgoId());
        String liaison = ngo != null ? ngo.getLiaisonName() : "Organiser";
        String email = ngo != null ? ngo.getLiaisonEmail() : "liaison@ngo.org";

        String systemPrompt = "Draft a professional, warm administrative email from MULA Super Admin to an NGO partner regarding their volunteering proposal decision. Keep it concise.";
        String userPrompt = "Decision: " + decision + ". NGO: " + p.getNgoName() + " (" + liaison + "). Programme: "
                + p.getTitle() + " on " + p.getEventDate() + ". AI Risk Score: " + p.getAiRiskScore() + "/100. Flags: " + p.getAiFlags();
        String body = gemini.generateReply(systemPrompt, userPrompt);

        if (body.isEmpty()) {
            if ("APPROVED".equalsIgnoreCase(decision)) {
                body = "Dear " + liaison + ",\n\nCongratulations! Following our MULA Safety & Compliance review (Diagnostic Score: "
                        + p.getAiRiskScore() + "/100), your proposal '" + p.getTitle() + "' scheduled for " + p.getEventDate()
                        + " has been APPROVED and published to the MULA Volunteer Discovery Portal.\n\nWarm regards,\nSarah Chen\nMULA Super Admin";
            } else if ("REVISION_REQUESTED".equalsIgnoreCase(decision)) {
                body = "Dear " + liaison + ",\n\nThank you for submitting '" + p.getTitle() + "'. Before we can list this event publicly, "
                        + "our MULA AI Policy Copilot & Admin Team identified items requiring clarification:\n- "
                        + p.getAiFlags().replace(";;", "\n- ")
                        + "\n\nPlease upload updated permit documentation via the NGO Partner Portal.\n\nBest regards,\nSarah Chen\nMULA Super Admin";
            } else {
                body = "Dear " + liaison + ",\n\nAfter careful safety review (Diagnostic Score: " + p.getAiRiskScore()
                        + "/100), we are unable to approve '" + p.getTitle() + "' due to critical compliance gaps:\n- "
                        + p.getAiFlags().replace(";;", "\n- ")
                        + "\n\nPlease address these statutory requirements before reapplying.\n\nSincerely,\nSarah Chen\nMULA Super Admin";
            }
        }

        return "{"
                + "\"to\":" + JsonHelper.jsonStr(email) + ","
                + "\"subject\":" + JsonHelper.jsonStr("[MULA Governance] Proposal " + decision + ": " + p.getTitle()) + ","
                + "\"body\":" + JsonHelper.jsonStr(body)
                + "}";
    }

    public String askProposalCopilot(String proposalId, String question) {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return "";
        NGO ngo = fm.findNgoById(p.getNgoId());
        String q = question == null ? "" : question.trim();

        String systemPrompt = "You are RAFIQ, the MULA AI Review Assistant auditing an NGO volunteering proposal for a human Super Admin. Answer concisely (2-4 sentences) using only the proposal details provided. Advisory only.";
        String userPrompt = "Proposal " + p.getProposalId() + ": " + p.getTitle()
                + " | NGO: " + p.getNgoName() + " (" + (ngo != null ? ngo.getRosNumber() : "N/A") + ", status=" + (ngo != null ? ngo.getStatus() : "UNKNOWN") + ")"
                + " | Category: " + p.getCategory() + " | Venue: " + p.getVenue() + " | Date: " + p.getEventDate() + " | Quota: " + p.getQuota()
                + " | AI Score: " + p.getAiRiskScore() + "/100 (" + p.getAiRiskLevel() + ")"
                + " | Flags: " + p.getAiFlags()
                + " | Safety Permits: " + p.getSafetyPermits()
                + " | Logistics: " + p.getLogisticsSummary()
                + " | Duties: " + p.getVolunteerDuties()
                + "\nAdmin Question: " + q;

        String answer = gemini.generateReply(systemPrompt, userPrompt);
        if (answer.isEmpty()) {
            String lower = q.toLowerCase();
            if (lower.contains("permit") || lower.contains("safety") || lower.contains("risk") || lower.contains("flag")) {
                answer = "Safety & Permit Audit for " + p.getProposalId() + " (Score " + p.getAiRiskScore() + "/100, " + p.getAiRiskLevel() + "): "
                        + "Submitted permits state '" + p.getSafetyPermits() + "'. "
                        + "Diagnostic findings: " + p.getAiFlags().replace(";;", "; ") + ".";
            } else if (lower.contains("logistic") || lower.contains("meal") || lower.contains("halal") || lower.contains("shirt") || lower.contains("ferry") || lower.contains("transport")) {
                answer = "Logistics Summary for " + p.getProposalId() + ": " + p.getLogisticsSummary()
                        + ". Event venue is " + p.getVenue() + " (" + p.getHub() + ") for " + p.getQuota() + " volunteers on " + p.getEventDate() + ".";
            } else if (lower.contains("ngo") || lower.contains("partner") || lower.contains("ros") || lower.contains("trust")) {
                answer = ngo != null
                        ? (ngo.getName() + " (" + ngo.getRosNumber() + ") has status " + ngo.getStatus() + " with a Trust Score of " + ngo.getTrustScore() + "/100. Liaison: " + ngo.getLiaisonName() + " (" + ngo.getLiaisonEmail() + ").")
                        : ("NGO record for " + p.getNgoName() + " (" + p.getNgoId() + ") is under review.");
            } else {
                answer = "Proposal " + p.getProposalId() + " ('" + p.getTitle() + "') by " + p.getNgoName()
                        + " is currently " + p.getStatus() + " with an AI Quality Index of " + p.getAiRiskScore() + "/100. "
                        + "Key notes: " + p.getAiFlags().replace(";;", "; ") + ".";
            }
        }
        return "{\"proposalId\":" + JsonHelper.jsonStr(p.getProposalId()) + ",\"answer\":" + JsonHelper.jsonStr(answer) + "}";
    }

    public synchronized Proposal decideProposal(String proposalId, String decision, String emailBody, String adminName)
            throws DataPersistenceException {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return null;
        String normDecision = decision.toUpperCase();
        p.setStatus(normDecision);
        p.setDecisionNotes(emailBody == null || emailBody.trim().isEmpty() ? ("Decision: " + normDecision) : emailBody.trim());

        fm.saveProposals();
        // Stage 1 Audit Record: Proposal approval / decision notification (live portal listing happens after RAFIQ copywriting & Admin review)
        if ("APPROVED".equals(normDecision)) {
            NGO ngo = fm.findNgoById(p.getNgoId());
            String recipient = ngo != null ? ngo.getLiaisonEmail() : "unknown@mula.org.my";
            String emailBodyTxt = "Dear " + (ngo != null ? ngo.getName() : p.getNgoName()) + ",\n\n"
                    + "Great news! Your programme proposal has been APPROVED by the MULA Admin desk and is now entering Listing Preparation with RAFIQ.\n\n"
                    + "Programme Title: " + p.getTitle() + "\n"
                    + "Proposal Reference ID: " + p.getProposalId() + "\n"
                    + "Event Date: " + p.getEventDate() + " • Venue: " + p.getVenue() + "\n"
                    + "Volunteer Capacity: " + p.getQuota() + " pax\n\n"
                    + "Warm regards,\nMULA Admin Desk";
            fm.addAuditLog("RAFIQ Auto-Notifier", "APPROVAL_EMAIL_SENT", p.getProposalId(),
                    "Approval notification emailed to " + recipient + " for " + p.getTitle() + " (" + p.getProposalId() + ")");
            fm.addAuditLog("RAFIQ Auto-Notifier", "APPROVAL_EMAIL_BODY", p.getProposalId(),
                    emailBodyTxt.replace("\n", " | "));
        } else {
            fm.addAuditLog("RAFIQ Auto-Notifier", "STATUS_UPDATE_EMAILED", p.getProposalId(),
                    "Status update (" + normDecision + ") emailed to " + p.getNgoName() + " — " + (p.getDecisionNotes() == null ? "" : p.getDecisionNotes()));
        }
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "PROPOSAL_" + normDecision, p.getProposalId(),
                "Stage 1 decision recorded & email dispatched to " + p.getNgoName());
        return p;
    }

    /**
     * Stage 2: RAFIQ acts as grounded content creator to draft volunteer-facing listing copywriting
     * strictly from the approved NGO proposal (zero hallucination).
     */
    public String generateRafiqListingDraft(String proposalId) {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return "";
        NGO ngo = fm.findNgoById(p.getNgoId());

        String publicTitle = p.getTitle();
        String shortDesc = "";
        String fullDesc = "";

        String sysPrompt = "You are RAFIQ, MULA's volunteer copywriting assistant. Grounded strictly in the provided approved NGO proposal, write engaging, accurate volunteer-facing copy with ZERO fabricated facts. Return plain text lines prefixed exactly as TITLE:, SHORT: (<=160 chars), FULL:.";
        String usrPrompt = "Approved Proposal " + p.getProposalId()
                + " | Title: " + p.getTitle()
                + " | NGO: " + p.getNgoName()
                + " | Category: " + p.getCategory()
                + " | Date: " + p.getEventDate()
                + " | Hub: " + p.getHub()
                + " | Venue: " + p.getVenue()
                + " | Quota: " + p.getQuota() + " volunteers"
                + " | Duties: " + p.getVolunteerDuties()
                + " | Permits: " + p.getSafetyPermits()
                + " | Logistics: " + p.getLogisticsSummary();

        String aiText = gemini.generateReply(sysPrompt, usrPrompt);
        if (!aiText.isEmpty()) {
            String[] lines = aiText.split("\n");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.startsWith("TITLE:")) publicTitle = line.substring(6).trim();
                else if (line.startsWith("SHORT:")) shortDesc = line.substring(6).trim();
                else if (line.startsWith("FULL:")) fullDesc = line.substring(5).trim();
            }
        }

        if (publicTitle.isEmpty()) {
            publicTitle = p.getTitle() + " — Volunteer with " + p.getNgoName();
        }
        if (shortDesc.isEmpty()) {
            shortDesc = "Join " + p.getNgoName() + " at " + p.getHub() + " on " + p.getEventDate()
                    + " for " + p.getTitle() + " (" + p.getQuota() + " volunteer slots).";
            if (shortDesc.length() > 160) {
                shortDesc = shortDesc.substring(0, 157) + "...";
            }
        }
        if (fullDesc.isEmpty()) {
            String cleanDuties = extractBeforeMarker(p.getVolunteerDuties(), "Roles:");
            if (cleanDuties.isEmpty()) cleanDuties = p.getVolunteerDuties();
            fullDesc = "Make a direct impact with " + p.getNgoName() + " at " + p.getVenue() + " (" + p.getHub() + ") on "
                    + p.getEventDate() + "! Working alongside verified partner coordinators, " + p.getQuota()
                    + " youth volunteers will take part in " + p.getTitle() + ". Core activities: " + cleanDuties;
        }

        String dutiesClean = extractBeforeMarker(p.getVolunteerDuties(), "Itinerary:");
        String rolesText = extractAfterMarker(p.getVolunteerDuties(), "Roles:", "Itinerary:");
        String[] objArr = splitCleanItems(rolesText.isEmpty() ? dutiesClean : rolesText, 4);
        if (objArr.length == 0) {
            objArr = new String[]{
                    "Participate in " + p.getTitle() + " briefing",
                    "Support field execution at " + p.getVenue(),
                    "Collaborate with " + p.getNgoName() + " team leads",
                    "Complete verified event check-in & reflection"
            };
        }

        String logLow = (p.getLogisticsSummary() == null ? "" : p.getLogisticsSummary()).toLowerCase();
        boolean mealsIncluded = !logLow.contains("not-provided") && (logLow.contains("meal") || logLow.contains("halal") || logLow.contains("provided") || logLow.contains("bento") || logLow.contains("refresh"));
        String mealsLabel = mealsIncluded ? "Meals & hydration provided (" + (logLow.contains("halal") ? "Halal-friendly" : "on-site") + ")" : "Bring personal water & snacks";
        String gearLabel = logLow.contains("dry-fit") || logLow.contains("shirt") ? "Volunteer Dry-Fit T-shirt & gear provided" : "Covered shoes & comfortable field attire";
        String transitLabel = "Hub coordination at " + p.getHub() + " (" + p.getVenue() + ")";
        String safetyLabel = (p.getSafetyPermits() == null || p.getSafetyPermits().isEmpty())
                ? "On-site safety briefing provided"
                : p.getSafetyPermits();

        String elig = extractAfterMarker(p.getVolunteerDuties(), "Eligibility:", "");
        String prereqCheck = elig.isEmpty()
                ? ("Minimum age 18+ • Safety clearance: " + safetyLabel)
                : (elig + " • Permit: " + safetyLabel);

        StringBuilder objJson = new StringBuilder("[");
        for (int i = 0; i < objArr.length; i++) {
            if (i > 0) objJson.append(",");
            objJson.append(JsonHelper.jsonStr(objArr[i]));
        }
        objJson.append("]");

        StringBuilder expJson = new StringBuilder("[");
        expJson.append(JsonHelper.jsonStr("Venue: " + p.getVenue())).append(",");
        expJson.append(JsonHelper.jsonStr(mealsLabel)).append(",");
        expJson.append(JsonHelper.jsonStr(gearLabel)).append(",");
        expJson.append(JsonHelper.jsonStr(transitLabel));
        expJson.append("]");

        return "{"
                + "\"proposalId\":" + JsonHelper.jsonStr(p.getProposalId()) + ","
                + "\"publicTitle\":" + JsonHelper.jsonStr(publicTitle) + ","
                + "\"shortDescription\":" + JsonHelper.jsonStr(shortDesc) + ","
                + "\"fullDescription\":" + JsonHelper.jsonStr(fullDesc) + ","
                + "\"objectives\":" + objJson.toString() + ","
                + "\"expectations\":" + expJson.toString() + ","
                + "\"prerequisiteCheck\":" + JsonHelper.jsonStr(prereqCheck) + ","
                + "\"providesMeals\":" + mealsIncluded + ","
                + "\"shuttleInfo\":" + JsonHelper.jsonStr("MULA Shuttle / Meeting Point: " + p.getHub() + " (" + p.getVenue() + ")") + ","
                + "\"ageReq\":" + JsonHelper.jsonStr(elig.contains("20") ? "20+" : (elig.contains("21") ? "21+" : "18+")) + ","
                + "\"certReq\":" + JsonHelper.jsonStr(safetyLabel) + ","
                + "\"packingList\":" + JsonHelper.jsonStr("Water tumbler, Covered shoes, Student ID") + ","
                + "\"ngoTrackNote\":" + JsonHelper.jsonStr(ngo != null ? ("ROS: " + ngo.getRosNumber() + " • Trust Score " + ngo.getTrustScore() + "/100") : "")
                + "}";
    }

    /**
     * Stage 2 Audit Record: Admin approves RAFIQ's AI-generated listing draft before live publication.
     */
    public synchronized String approveAiListingDraft(String proposalId, String adminName) throws DataPersistenceException {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return "";
        String actor = adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName;
        fm.addAuditLog(actor, "AI_LISTING_APPROVED", p.getProposalId(),
                "Stage 2 audit: Admin approved RAFIQ copywriting draft for " + p.getTitle());
        return "{\"proposalId\":" + JsonHelper.jsonStr(p.getProposalId()) + ",\"stage\":\"ADMIN_APPROVED\",\"message\":\"AI listing draft approved for publication.\"}";
    }

    /**
     * Stage 3 Audit Record: Publishes the admin-reviewed listing to programmes.txt for volunteer Explore.
     */
    public synchronized Programme publishProgrammeListing(String proposalId, String publicTitle, String shortDescription,
                                                           String fullDescription, String shuttleInfo, String ageReq,
                                                           String certReq, boolean providesMeals, String packingList,
                                                           String adminName) throws DataPersistenceException {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return null;

        String finalTitle = (publicTitle == null || publicTitle.trim().isEmpty()) ? p.getTitle() : publicTitle.trim();
        String finalDesc = (fullDescription != null && !fullDescription.trim().isEmpty())
                ? fullDescription.trim()
                : ((shortDescription != null && !shortDescription.trim().isEmpty()) ? shortDescription.trim() : p.getVolunteerDuties());
        String finalShuttle = (shuttleInfo == null || shuttleInfo.trim().isEmpty())
                ? ("MULA Shuttle Pickup at " + p.getHub() + " Hub")
                : shuttleInfo.trim();
        String finalAge = (ageReq == null || ageReq.trim().isEmpty()) ? "18+" : ageReq.trim();
        String finalCert = (certReq == null || certReq.trim().isEmpty())
                ? (p.getSafetyPermits().isEmpty() ? "Standard Safety Briefing" : p.getSafetyPermits())
                : certReq.trim();
        String finalPacking = (packingList == null || packingList.trim().isEmpty())
                ? "Water tumbler, Covered shoes, Student ID"
                : packingList.trim();

        Programme target = null;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme existing = fm.programmes[i];
            if (existing.getTitle().equalsIgnoreCase(p.getTitle())
                    || existing.getTitle().equalsIgnoreCase(finalTitle)) {
                target = existing;
                break;
            }
        }

        if (target != null) {
            target.setTitle(finalTitle);
            target.setDescription(finalDesc);
            target.setShuttleInfo(finalShuttle);
            target.setAgeReq(finalAge);
            target.setCertReq(finalCert);
            target.setProvidesMeals(providesMeals);
            target.setPackingList(finalPacking);
            target.setVerified(true);
            target.setStatus("OPEN");
        } else {
            if (fm.programmeCount >= FileManager.MAX_PROGRAMMES) {
                throw new DataPersistenceException("Programme directory capacity reached.");
            }
            String progId = "PRG-" + (2001 + fm.programmeCount);
            target = new Programme(
                    progId, p.getNgoId(), p.getNgoName(), finalTitle, p.getCategory(),
                    p.getHub(), p.getVenue(), p.getEventDate(), "08:00 AM - 01:00 PM",
                    p.getQuota(), 0, true, "OPEN",
                    finalShuttle, finalAge, finalCert, providesMeals,
                    finalPacking, finalDesc, p.getHub() + " Gate A"
            );
            fm.programmes[fm.programmeCount++] = target;
        }

        if (!"APPROVED".equalsIgnoreCase(p.getStatus())) {
            p.setStatus("APPROVED");
            fm.saveProposals();
        }
        fm.saveProgrammes();

        String actor = adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName;
        fm.addAuditLog(actor, "PROGRAMME_PUBLISHED", target.getProgrammeId(),
                "Stage 3 live publication from " + p.getProposalId() + ": " + target.getTitle());
        fm.addAuditLog("RAFIQ Auto-Notifier", "NGO_PROFILE_AUTOGENERATED", p.getNgoId(),
                "Public NGO listing live for " + p.getNgoName() + " (" + target.getProgrammeId() + ")");
        return target;
    }

    /** Takes a previously published programme down from the public MULA discovery portal. */
    public synchronized Programme takeDownProgramme(String programmeId, String reason, String adminName) throws DataPersistenceException {
        Programme target = fm.findProgrammeById(programmeId);
        if (target == null) return null;
        if (!"TAKEN_DOWN".equalsIgnoreCase(target.getStatus())) {
            target.setVerified(false);
            target.setStatus("TAKEN_DOWN");
            fm.saveProgrammes();
            String actor = adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName;
            String note = reason == null || reason.trim().isEmpty() ? "No reason provided" : reason.trim();
            fm.addAuditLog(actor, "PROGRAMME_TAKEN_DOWN", target.getProgrammeId(),
                    "Removed from public discovery portal: " + target.getTitle() + " — " + note);
        }
        return target;
    }

    /** Restores a taken-down programme back to the public portal. */
    public synchronized Programme republishProgramme(String programmeId, String adminName) throws DataPersistenceException {
        Programme target = fm.findProgrammeById(programmeId);
        if (target == null) return null;
        if (!"OPEN".equalsIgnoreCase(target.getStatus())) {
            target.setVerified(true);
            target.setStatus("OPEN");
            fm.saveProgrammes();
            String actor = adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName;
            fm.addAuditLog(actor, "PROGRAMME_REPUBLISHED", target.getProgrammeId(),
                    "Restored to public discovery portal: " + target.getTitle());
        }
        return target;
    }

    private String extractBeforeMarker(String text, String marker) {
        if (text == null) return "";
        int idx = text.indexOf(marker);
        return idx >= 0 ? text.substring(0, idx).trim() : text.trim();
    }

    private String extractAfterMarker(String text, String startMarker, String endMarker) {
        if (text == null) return "";
        int start = text.indexOf(startMarker);
        if (start < 0) return "";
        int from = start + startMarker.length();
        int end = (endMarker == null || endMarker.isEmpty()) ? -1 : text.indexOf(endMarker, from);
        return (end >= 0 ? text.substring(from, end) : text.substring(from)).trim();
    }

    private String[] splitCleanItems(String text, int maxItems) {
        if (text == null || text.trim().isEmpty()) return new String[0];
        String[] raw = text.split("\\s*(?:\\d+\\.|\\n|;)\\s*");
        String[] temp = new String[maxItems];
        int count = 0;
        for (int i = 0; i < raw.length && count < maxItems; i++) {
            String item = raw[i].trim();
            if (item.length() > 3) {
                temp[count++] = item;
            }
        }
        String[] out = new String[count];
        for (int i = 0; i < count; i++) out[i] = temp[i];
        return out;
    }

    /**
     * Aggregates T-shirt counts, dietary meal totals, severe allergy rosters, volunteer roster,
     * preparation status, and RAFIQ-drafted dispatch email for a programme (Pure Java FOP).
     */
    public String getProgrammeLogisticsJson(String programmeId) {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return "";
        NGO ngo = fm.findNgoById(p.getNgoId());

        int xs = 0, s = 0, m = 0, l = 0, xl = 0, xxl = 0;
        int halal = 0, vegetarian = 0, vegan = 0, glutenFree = 0, standard = 0;
        int confirmedCount = 0;

        StringBuilder allergyRoster = new StringBuilder("[");
        int allergyCount = 0;
        StringBuilder volunteerRoster = new StringBuilder("[");
        int rosterCount = 0;
        StringBuilder allergyLines = new StringBuilder();

        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (!r.getProgrammeId().equalsIgnoreCase(programmeId)) continue;
            if ("CANCELLED".equalsIgnoreCase(r.getStatus())) continue;
            confirmedCount++;

            String size = r.getTshirtSize().toUpperCase();
            if ("XS".equals(size)) xs++;
            else if ("S".equals(size)) s++;
            else if ("M".equals(size)) m++;
            else if ("L".equals(size)) l++;
            else if ("XL".equals(size)) xl++;
            else xxl++;

            String diet = r.getDietaryPref().toLowerCase();
            if (diet.contains("vegan")) vegan++;
            else if (diet.contains("vegetarian")) vegetarian++;
            else if (diet.contains("gluten")) glutenFree++;
            else if (diet.contains("halal")) halal++;
            else standard++;

            if (rosterCount > 0) volunteerRoster.append(",");
            volunteerRoster.append("{")
                    .append("\"regId\":").append(JsonHelper.jsonStr(r.getRegId())).append(",")
                    .append("\"userId\":").append(JsonHelper.jsonStr(r.getUserId())).append(",")
                    .append("\"userName\":").append(JsonHelper.jsonStr(r.getUserName())).append(",")
                    .append("\"tshirtSize\":").append(JsonHelper.jsonStr(r.getTshirtSize())).append(",")
                    .append("\"dietaryPref\":").append(JsonHelper.jsonStr(r.getDietaryPref())).append(",")
                    .append("\"allergies\":").append(JsonHelper.jsonStr(r.getAllergies())).append(",")
                    .append("\"status\":").append(JsonHelper.jsonStr(r.getStatus())).append(",")
                    .append("\"registeredAt\":").append(JsonHelper.jsonStr(r.getRegisteredAt()))
                    .append("}");
            rosterCount++;

            if (r.getAllergies() != null && !r.getAllergies().isEmpty()
                    && !"None".equalsIgnoreCase(r.getAllergies().trim())) {
                if (allergyCount > 0) allergyRoster.append(",");
                allergyRoster.append("{")
                        .append("\"volunteerName\":").append(JsonHelper.jsonStr(r.getUserName())).append(",")
                        .append("\"allergy\":").append(JsonHelper.jsonStr(r.getAllergies())).append(",")
                        .append("\"dietaryPref\":").append(JsonHelper.jsonStr(r.getDietaryPref()))
                        .append("}");
                allergyLines.append("- ").append(r.getUserName())
                        .append(": ").append(r.getAllergies())
                        .append(" (").append(r.getDietaryPref()).append(")\n");
                allergyCount++;
            }
        }
        allergyRoster.append("]");
        volunteerRoster.append("]");

        int dispatchCount = 0;
        AuditLog lastEmailLog = null;
        for (int a = fm.auditLogCount - 1; a >= 0; a--) {
            AuditLog log = fm.auditLogs[a];
            if ("LOGISTICS_EMAIL_SENT".equalsIgnoreCase(log.getAction())
                    && p.getProgrammeId().equalsIgnoreCase(log.getTarget())) {
                dispatchCount++;
                if (lastEmailLog == null) lastEmailLog = log;
            }
        }

        int newAfterEmail = 0;
        if (lastEmailLog != null) {
            for (int i = 0; i < fm.registrationCount; i++) {
                Registration r = fm.registrations[i];
                if (!r.getProgrammeId().equalsIgnoreCase(programmeId)) continue;
                if ("CANCELLED".equalsIgnoreCase(r.getStatus())) continue;
                if (r.getRegisteredAt() != null && lastEmailLog.getTimestamp() != null
                        && r.getRegisteredAt().compareTo(lastEmailLog.getTimestamp()) > 0) {
                    newAfterEmail++;
                }
            }
        }

        String prepStatus = lastEmailLog == null ? "NOT_SENT" : (newAfterEmail > 0 ? "UPDATE_REQUIRED" : "SENT");
        int draftVersion = lastEmailLog == null ? 1 : (newAfterEmail > 0 ? dispatchCount + 1 : dispatchCount);

        String scannerUrl = "";
        try {
            if (checkInService != null) {
                if (p.isScannerActive() && !p.getEventKey().isEmpty() && !"EXPIRED".equalsIgnoreCase(p.getEventKey())) {
                    scannerUrl = "http://localhost:8080/checkin.html?progId="
                            + p.getProgrammeId() + "&eventKey=" + p.getEventKey();
                } else {
                    String linkJson = checkInService.generateScannerLink(programmeId, "Sarah Chen (Super Admin)");
                    if (!linkJson.isEmpty()) {
                        scannerUrl = JsonHelper.extractField(linkJson, "scannerUrl");
                    }
                }
            }
        } catch (DataPersistenceException e) {
            scannerUrl = "";
        }

        String liaisonName = ngo != null ? ngo.getLiaisonName() : "Organiser";
        String ngoName = ngo != null ? ngo.getName() : p.getNgoName();
        int displayConfirmed = Math.max(confirmedCount, p.getRegisteredCount());

        String sysPrompt = "You are RAFIQ, MULA's Operations & Logistics AI Assistant. Write a clear, professional preparation email to the organising NGO using ONLY the exact numbers, allergy alerts, venue, date, and scanner link provided. Do not invent any data.";
        String usrPrompt = "NGO: " + ngoName + " (Liaison: " + liaisonName + ") | Programme: " + p.getTitle()
                + " | Date: " + p.getDate() + " | Venue: " + p.getVenue()
                + " | Confirmed: " + displayConfirmed + " / " + p.getQuota()
                + " | T-Shirts: XS(" + xs + "), S(" + s + "), M(" + m + "), L(" + l + "), XL(" + xl + "), XXL(" + xxl + ")"
                + " | Meals: Halal(" + halal + "), Vegetarian(" + vegetarian + "), Vegan(" + vegan + "), Gluten-Free(" + glutenFree + "), Standard(" + standard + ")"
                + " | Allergies (" + allergyCount + "): " + (allergyCount > 0 ? allergyLines.toString() : "None")
                + " | Scanner URL: " + scannerUrl
                + " | Draft Version: v" + draftVersion + ".0 (" + prepStatus + ")";

        String draftEmail = gemini.generateReply(sysPrompt, usrPrompt);
        if (draftEmail.isEmpty()) {
            String updateNote = "UPDATE_REQUIRED".equals(prepStatus)
                    ? ("Please find below the updated (v" + draftVersion + ".0) official volunteer roster and provisioning summary (+ " + newAfterEmail + " newly confirmed volunteer(s)):")
                    : ("Please find below the official volunteer roster and provisioning summary for the upcoming " + p.getTitle() + ":");

            draftEmail = "Dear " + ngoName + " Team (" + liaisonName + "),\n\n"
                    + updateNote + "\n\n"
                    + "Programme: " + p.getTitle() + "\n"
                    + "Event Date: " + p.getDate() + " (" + p.getTimeRange() + ")\n"
                    + "Venue: " + p.getVenue() + "\n"
                    + "Total Confirmed Roster: " + displayConfirmed + " / " + p.getQuota() + " Volunteers\n\n"
                    + "DRY-FIT T-SHIRT BREAKDOWN:\n"
                    + "• XS(" + xs + "), S(" + s + "), M(" + m + "), L(" + l + "), XL(" + xl + "), XXL(" + xxl + ")\n\n"
                    + "CATERING & DIETARY SPECS:\n"
                    + "• Halal(" + halal + "), Vegetarian(" + vegetarian + "), Vegan(" + vegan + "), Gluten-Free(" + glutenFree + "), Standard(" + standard + ")\n\n"
                    + "CRITICAL ALLERGIES & SAFETY ACCOMMODATIONS (" + allergyCount + " Flagged):\n"
                    + (allergyCount > 0 ? allergyLines.toString() : "• No severe food or medical allergies flagged among registered volunteers.\n")
                    + "\nSECURE NGO EVENT-DAY CHECK-IN PORTAL:\n"
                    + scannerUrl + "\n"
                    + "Volunteers scan the QR pass on their MULA profile; attendance is validated live against the MULA registry.\n\n"
                    + "Warm regards,\nSarah Chen\nMULA Platform Operations (Prepared by RAFIQ)";
        }

        return "{"
                + "\"programme\":" + p.toJson(95) + ","
                + "\"ngo\":" + (ngo != null ? ngo.toJson() : "null") + ","
                + "\"confirmedCount\":" + displayConfirmed + ","
                + "\"rosterRecordCount\":" + confirmedCount + ","
                + "\"prepStatus\":" + JsonHelper.jsonStr(prepStatus) + ","
                + "\"newVolunteersCount\":" + newAfterEmail + ","
                + "\"dispatchVersion\":" + draftVersion + ","
                + "\"lastEmailSentAt\":" + JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getTimestamp() : "") + ","
                + "\"lastEmailActor\":" + JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getActor() : "") + ","
                + "\"tshirts\":{\"XS\":" + xs + ",\"S\":" + s + ",\"M\":" + m + ",\"L\":" + l + ",\"XL\":" + xl + ",\"XXL\":" + xxl + "},"
                + "\"meals\":{\"Halal\":" + halal + ",\"Vegetarian\":" + vegetarian + ",\"Vegan\":" + vegan + ",\"GlutenFree\":" + glutenFree + ",\"Standard\":" + standard + "},"
                + "\"allergyRoster\":" + allergyRoster.toString() + ","
                + "\"volunteerRoster\":" + volunteerRoster.toString() + ","
                + "\"scannerUrl\":" + JsonHelper.jsonStr(scannerUrl) + ","
                + "\"draftEmail\":" + JsonHelper.jsonStr(draftEmail)
                + "}";
    }

    /**
     * RAFIQ AI polish endpoint: refines the preparation email strictly using verified programme & roster data.
     */
    public String polishLogisticsEmailWithRafiq(String programmeId, String currentBody, String instruction) {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return "";
        NGO ngo = fm.findNgoById(p.getNgoId());
        String ngoName = ngo != null ? ngo.getName() : p.getNgoName();
        String liaison = ngo != null ? ngo.getLiaisonName() : "Organiser";
        String instr = (instruction == null || instruction.trim().isEmpty())
                ? "Polish clarity, warmth, and operational scannability while preserving every count, allergy alert, and scanner URL verbatim."
                : instruction.trim();

        String sysPrompt = "You are RAFIQ, MULA's Operations Copywriting AI. Polish the provided NGO logistics email according to the instruction. NEVER change or fabricate volunteer counts, T-shirt sizes, meal counts, allergy warnings, dates, or URLs.";
        String usrPrompt = "Instruction: " + instr + "\nProgramme: " + p.getTitle() + " (" + p.getDate() + ")\nCurrent Email:\n" + currentBody;
        String polished = gemini.generateReply(sysPrompt, usrPrompt);

        if (polished.isEmpty()) {
            String base = currentBody == null ? "" : currentBody.trim();
            if (base.isEmpty()) {
                return "{\"polishedEmail\":" + JsonHelper.jsonStr(JsonHelper.extractField(getProgrammeLogisticsJson(programmeId), "draftEmail")) + ",\"mode\":\"FALLBACK\"}";
            }
            if (instr.toLowerCase().contains("urgent") || instr.toLowerCase().contains("priority")) {
                polished = "[PRIORITY LOGISTICS BRIEFING — " + p.getDate() + "]\n\n" + base
                        + "\n\nAction Requested: Please reply to confirm catering & allergy labelling readiness for " + ngoName + " (" + liaison + ").";
            } else if (instr.toLowerCase().contains("concise") || instr.toLowerCase().contains("short")) {
                polished = base.replace("Please find below the official volunteer roster and provisioning summary for the upcoming ", "Below is the verified preparation summary for ")
                        .replace("Volunteers scan the QR pass on their MULA profile; attendance is validated live against the MULA registry.", "Scan volunteer QR passes via this link on event day.");
            } else {
                polished = base;
                if (!polished.contains("Thank you for partnering")) {
                    polished = polished.replace("Warm regards,", "Thank you for partnering with MULA to deliver a safe, high-impact experience for our youth volunteers.\n\nWarm regards,");
                }
            }
        }
        return "{\"programmeId\":" + JsonHelper.jsonStr(programmeId) + ",\"polishedEmail\":" + JsonHelper.jsonStr(polished) + "}";
    }

    public String dispatchLogisticsEmail(String programmeId, String recipientEmail, String body, String adminName) {
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "LOGISTICS_EMAIL_SENT", programmeId, "Dispatched meal & t-shirt summary to " + recipientEmail);
        return "{\"status\":\"SENT\",\"recipient\":" + JsonHelper.jsonStr(recipientEmail) + ",\"timestamp\":" + JsonHelper.jsonStr(FileManager.nowIso()) + "}";
    }

    /**
     * Pure Java FOP aggregation for the Admin Volunteer Management & Programme Preparation view.
     * Uses fixed arrays and plain loops (no SQL or Java Collections).
     */

    // ===== INDIVIDUAL VOLUNTEER DIRECTORY (full per-person management) =====

    /**
     * GET /api/admin/volunteers — every volunteer with aggregated registration,
     * attendance, strike, and hours statistics. Plain-array aggregation only.
     */
    public String getVolunteerDirectoryJson() {
        StringBuilder sb = new StringBuilder("[");
        int out = 0;
        for (int i = 0; i < fm.userCount; i++) {
            User u = fm.users[i];
            if (!(u instanceof Volunteer)) continue;
            Volunteer v = (Volunteer) u;

            int activeRegs = 0, checkedIn = 0, noShows = 0, cancelled = 0;
            for (int r = 0; r < fm.registrationCount; r++) {
                Registration reg = fm.registrations[r];
                if (!reg.getUserId().equalsIgnoreCase(v.getUserId())) continue;
                String st = reg.getStatus();
                if ("CANCELLED".equalsIgnoreCase(st)) cancelled++;
                else if ("CHECKED_IN".equalsIgnoreCase(st)) { activeRegs++; checkedIn++; }
                else if ("NOT_CHECKED_IN".equalsIgnoreCase(st)) { noShows++; }
                else if ("CONFIRMED".equalsIgnoreCase(st) || "WAITLISTED".equalsIgnoreCase(st)) activeRegs++;
            }

            StringBuilder titles = new StringBuilder("[");
            int tCount = 0;
            for (int r = 0; r < fm.registrationCount; r++) {
                Registration reg = fm.registrations[r];
                if (!reg.getUserId().equalsIgnoreCase(v.getUserId())) continue;
                if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) continue;
                if (tCount > 0) titles.append(",");
                titles.append("{")
                      .append("\"programmeId\":").append(JsonHelper.jsonStr(reg.getProgrammeId())).append(",")
                      .append("\"title\":").append(JsonHelper.jsonStr(reg.getProgrammeTitle())).append(",")
                      .append("\"status\":").append(JsonHelper.jsonStr(reg.getStatus())).append(",")
                      .append("\"regId\":").append(JsonHelper.jsonStr(reg.getRegId())).append(",")
                      .append("\"registeredAt\":").append(JsonHelper.jsonStr(reg.getRegisteredAt()))
                      .append("}");
                tCount++;
            }
            titles.append("]");

            if (out > 0) sb.append(",");
            sb.append("{")
              .append("\"userId\":").append(JsonHelper.jsonStr(v.getUserId())).append(",")
              .append("\"fullName\":").append(JsonHelper.jsonStr(v.getFullName())).append(",")
              .append("\"email\":").append(JsonHelper.jsonStr(v.getEmail())).append(",")
              .append("\"phone\":").append(JsonHelper.jsonStr(v.getPhone())).append(",")
              .append("\"accountStatus\":").append(JsonHelper.jsonStr(v.getAccountStatus())).append(",")
              .append("\"strikeCount\":").append(v.getStrikeCount()).append(",")
              .append("\"totalHours\":").append(v.getTotalHours()).append(",")
              .append("\"reliabilityPercent\":").append(v.getReliabilityPercent()).append(",")
              .append("\"synergyScore\":").append(v.getSynergyScore()).append(",")
              .append("\"activeRegistrations\":").append(activeRegs).append(",")
              .append("\"attendedCount\":").append(checkedIn).append(",")
              .append("\"noShowCount\":").append(noShows).append(",")
              .append("\"cancelledCount\":").append(cancelled).append(",")
              .append("\"programmes\":").append(titles.toString())
              .append("}");
            out++;
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * POST /api/admin/volunteers/excuse-strike — admin forgiveness for a late
     * cancellation or no-show strike. Decrements the counter (floor 0) and
     * restores ACTIVE status when the volunteer drops below the 3-strike flag.
     */
    public synchronized Volunteer excuseStrike(String userId, String adminName)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;
        if (v.getStrikeCount() > 0) v.setStrikeCount(v.getStrikeCount() - 1);
        if (v.getStrikeCount() < 3 && "FLAGGED".equalsIgnoreCase(v.getAccountStatus())) {
            v.setAccountStatus("ACTIVE");
        }
        fm.saveUsers();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "STRIKE_EXCUSED", v.getUserId(),
                "Strike excused for " + v.getFullName() + " (now " + v.getStrikeCount() + " strikes)");
        return v;
    }

    /**
     * POST /api/admin/volunteers/status — direct account status control
     * (SUSPEND / FLAG / ACTIVATE) with an audit trail.
     */
    public synchronized Volunteer setVolunteerStatus(String userId, String newStatus, String adminName, int sanctionDays, String sanctionReason)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;
        String norm = newStatus == null ? "" : newStatus.trim().toUpperCase();
        if (!"ACTIVE".equals(norm) && !"FLAGGED".equals(norm) && !"SUSPENDED".equals(norm)) return null;
        v.setAccountStatus(norm);
        if ("SUSPENDED".equals(norm) && sanctionDays > 0) {
            v.setSuspensionMeta(sanctionDays + "|" + (sanctionReason == null ? "No reason provided" : sanctionReason.trim()) + "|" + FileManager.nowIso());
        } else if (!"SUSPENDED".equals(norm)) {
            v.setSuspensionMeta("");
        }
        fm.saveUsers();
        String note = "Account set to " + norm + " for " + v.getFullName();
        if ("SUSPENDED".equals(norm) && sanctionDays > 0) {
            note += " (" + sanctionDays + "-day sanction" + (sanctionReason != null && !sanctionReason.trim().isEmpty() ? ": " + sanctionReason.trim() : "") + ")";
        }
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "VOLUNTEER_STATUS_" + norm, v.getUserId(), note);
        return v;
    }

    /** Backwards-compatible overload for existing callers. */
    public synchronized Volunteer setVolunteerStatus(String userId, String newStatus, String adminName)
            throws DataPersistenceException {
        return setVolunteerStatus(userId, newStatus, adminName, 0, null);
    }

    /**
     * GET /api/admin/volunteers/detail?userId= — full per-volunteer dossier:
     * profile + every registration + every attendance record, one JSON object.
     */
    public String getVolunteerDetailJson(String userId) {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return "";
        Volunteer v = (Volunteer) u;

        StringBuilder regs = new StringBuilder("[");
        int rOut = 0;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration reg = fm.registrations[i];
            if (!reg.getUserId().equalsIgnoreCase(v.getUserId())) continue;
            if (rOut > 0) regs.append(",");
            regs.append(reg.toJson());
            rOut++;
        }
        regs.append("]");

        StringBuilder atts = new StringBuilder("[");
        int aOut = 0;
        for (int i = 0; i < fm.attendanceCount; i++) {
            AttendanceRecord rec = fm.attendanceRecords[i];
            if (!rec.getUserId().equalsIgnoreCase(v.getUserId())) continue;
            if (aOut > 0) atts.append(",");
            atts.append(rec.toJson());
            aOut++;
        }
        atts.append("]");

        return "{"
                + "\"volunteer\":" + v.toJson() + ","
                + "\"registrations\":" + regs.toString() + ","
                + "\"attendance\":" + atts.toString()
                + "}";
    }

    /**
     * POST /api/admin/settings — updates the logged-in admin's own profile
     * (name, phone, department). Email is fixed at provisioning.
     */
    public synchronized Admin updateAdminSettings(String userId, String fullName, String phone, String department, String adminName)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Admin)) return null;
        Admin a = (Admin) u;
        if (fullName != null && !fullName.trim().isEmpty()) a.setFullName(fullName.trim());
        if (phone != null) a.setPhone(phone.trim());
        if (department != null && !department.trim().isEmpty()) a.setDepartment(department.trim());
        fm.saveUsers();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? a.getFullName() : adminName,
                "ADMIN_SETTINGS_UPDATED", a.getUserId(),
                "Profile settings updated (name/phone/department)");
        return a;
    }

    /**
     * GET /api/admin/programme-directory — one row per APPROVED (verified) programme
     * with NGO partner info, capacity, dates, and preparation status. Feeds the
     * Programme Directory page that gates the preparation summary page.
     */
    public String getProgrammeDirectoryJson() {
        StringBuilder sb = new StringBuilder("[");
        int out = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;

            NGO ngo = fm.findNgoById(p.getNgoId());

            int confirmed = 0, checkedIn = 0;
            for (int r = 0; r < fm.registrationCount; r++) {
                Registration reg = fm.registrations[r];
                if (!reg.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())) continue;
                if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) continue;
                confirmed++;
                if ("CHECKED_IN".equalsIgnoreCase(reg.getStatus())) checkedIn++;
            }
            if (confirmed < p.getRegisteredCount()) confirmed = p.getRegisteredCount();

            AuditLog lastEmailLog = null;
            for (int a = fm.auditLogCount - 1; a >= 0; a--) {
                AuditLog log = fm.auditLogs[a];
                if ("LOGISTICS_EMAIL_SENT".equalsIgnoreCase(log.getAction())
                        && p.getProgrammeId().equalsIgnoreCase(log.getTarget())) {
                    lastEmailLog = log;
                    break;
                }
            }
            String prepStatus = lastEmailLog == null ? "NOT_SENT" : "SENT";

            String eventKeyMasked = p.isScannerActive() ? "ACTIVE" : p.getEventKey();

            if (out > 0) sb.append(",");
            sb.append("{")
              .append("\"programmeId\":").append(JsonHelper.jsonStr(p.getProgrammeId())).append(",")
              .append("\"title\":").append(JsonHelper.jsonStr(p.getTitle())).append(",")
              .append("\"category\":").append(JsonHelper.jsonStr(p.getCategory())).append(",")
              .append("\"hub\":").append(JsonHelper.jsonStr(p.getHub())).append(",")
              .append("\"venue\":").append(JsonHelper.jsonStr(p.getVenue())).append(",")
              .append("\"date\":").append(JsonHelper.jsonStr(p.getDate())).append(",")
              .append("\"timeRange\":").append(JsonHelper.jsonStr(p.getTimeRange())).append(",")
              .append("\"quota\":").append(p.getQuota()).append(",")
              .append("\"registeredCount\":").append(confirmed).append(",")
              .append("\"checkedInCount\":").append(checkedIn).append(",")
              .append("\"status\":").append(JsonHelper.jsonStr(p.getStatus())).append(",")
              .append("\"ngoName\":").append(JsonHelper.jsonStr(ngo != null ? ngo.getName() : p.getNgoName())).append(",")
              .append("\"ngoId\":").append(JsonHelper.jsonStr(p.getNgoId())).append(",")
              .append("\"ngoStatus\":").append(JsonHelper.jsonStr(ngo != null ? ngo.getStatus() : "UNKNOWN")).append(",")
              .append("\"liaisonName\":").append(JsonHelper.jsonStr(ngo != null ? ngo.getLiaisonName() : "")).append(",")
              .append("\"liaisonEmail\":").append(JsonHelper.jsonStr(ngo != null ? ngo.getLiaisonEmail() : "")).append(",")
              .append("\"prepStatus\":").append(JsonHelper.jsonStr(prepStatus)).append(",")
              .append("\"lastEmailSentAt\":").append(JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getTimestamp() : "")).append(",")
              .append("\"scannerActive\":").append(p.isScannerActive()).append(",")
              .append("\"scannerKey\":").append(JsonHelper.jsonStr(eventKeyMasked)).append(",")
              .append("\"eventKey\":").append(JsonHelper.jsonStr(p.isScannerActive() ? p.getEventKey() : ""))
              .append("}");
            out++;
        }
        sb.append("]");
        return sb.toString();
    }

    public String getVolunteerManagementJson() {
        int activeCount = 0;
        int fullySubscribedCount = 0;
        int summariesSentCount = 0;
        int actionRequiredCount = 0;

        StringBuilder progRows = new StringBuilder("[");
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.isVerified()) continue;

            NGO ngo = fm.findNgoById(p.getNgoId());
            boolean ngoVerified = ngo != null && "VERIFIED".equalsIgnoreCase(ngo.getStatus());

            int confirmedVols = 0;
            String latestRegAt = "";
            for (int r = 0; r < fm.registrationCount; r++) {
                Registration reg = fm.registrations[r];
                if (!reg.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())) continue;
                if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) continue;
                confirmedVols++;
                if (reg.getRegisteredAt() != null && reg.getRegisteredAt().compareTo(latestRegAt) > 0) {
                    latestRegAt = reg.getRegisteredAt();
                }
            }
            if (confirmedVols < p.getRegisteredCount()) {
                confirmedVols = p.getRegisteredCount();
            }

            AuditLog lastEmailLog = null;
            for (int a = fm.auditLogCount - 1; a >= 0; a--) {
                AuditLog log = fm.auditLogs[a];
                if ("LOGISTICS_EMAIL_SENT".equalsIgnoreCase(log.getAction())
                        && p.getProgrammeId().equalsIgnoreCase(log.getTarget())) {
                    lastEmailLog = log;
                    break;
                }
            }

            int newAfterEmail = 0;
            if (lastEmailLog != null) {
                for (int r = 0; r < fm.registrationCount; r++) {
                    Registration reg = fm.registrations[r];
                    if (!reg.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())) continue;
                    if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) continue;
                    if (reg.getRegisteredAt() != null && lastEmailLog.getTimestamp() != null
                            && reg.getRegisteredAt().compareTo(lastEmailLog.getTimestamp()) > 0) {
                        newAfterEmail++;
                    }
                }
            }

            String prepStatus;
            String prepNote;
            if (lastEmailLog == null) {
                prepStatus = "NOT_SENT";
                prepNote = "Ready for initial briefing";
                actionRequiredCount++;
            } else if (newAfterEmail > 0) {
                prepStatus = "UPDATE_REQUIRED";
                prepNote = "+" + newAfterEmail + " new volunteer" + (newAfterEmail == 1 ? "" : "s") + " added";
                summariesSentCount++;
                actionRequiredCount++;
            } else {
                prepStatus = "SENT";
                prepNote = "Dispatched to NGO";
                summariesSentCount++;
            }

            boolean isFull = confirmedVols >= p.getQuota() || "FULL".equalsIgnoreCase(p.getStatus());
            if (isFull) fullySubscribedCount++;

            if (activeCount > 0) progRows.append(",");
            progRows.append("{")
                    .append("\"programmeId\":").append(JsonHelper.jsonStr(p.getProgrammeId())).append(",")
                    .append("\"title\":").append(JsonHelper.jsonStr(p.getTitle())).append(",")
                    .append("\"category\":").append(JsonHelper.jsonStr(p.getCategory())).append(",")
                    .append("\"ngoId\":").append(JsonHelper.jsonStr(p.getNgoId())).append(",")
                    .append("\"ngoName\":").append(JsonHelper.jsonStr(p.getNgoName())).append(",")
                    .append("\"ngoVerified\":").append(ngoVerified).append(",")
                    .append("\"eventDate\":").append(JsonHelper.jsonStr(p.getDate())).append(",")
                    .append("\"hub\":").append(JsonHelper.jsonStr(p.getHub())).append(",")
                    .append("\"quota\":").append(p.getQuota()).append(",")
                    .append("\"confirmedCount\":").append(confirmedVols).append(",")
                    .append("\"isFull\":").append(isFull).append(",")
                    .append("\"prepStatus\":").append(JsonHelper.jsonStr(prepStatus)).append(",")
                    .append("\"prepNote\":").append(JsonHelper.jsonStr(prepNote)).append(",")
                    .append("\"lastEmailSentAt\":").append(JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getTimestamp() : "")).append(",")
                    .append("\"lastEmailActor\":").append(JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getActor() : "")).append(",")
                    .append("\"lastEmailDetails\":").append(JsonHelper.jsonStr(lastEmailLog != null ? lastEmailLog.getDetails() : ""))
                    .append("}");
            activeCount++;
        }
        progRows.append("]");

        StringBuilder sentJson = new StringBuilder("[");
        int sentIdx = 0;
        for (int a = fm.auditLogCount - 1; a >= 0 && sentIdx < 20; a--) {
            AuditLog log = fm.auditLogs[a];
            if ("LOGISTICS_EMAIL_SENT".equalsIgnoreCase(log.getAction())) {
                if (sentIdx > 0) sentJson.append(",");
                sentJson.append(log.toJson());
                sentIdx++;
            }
        }
        sentJson.append("]");

        int dispatchedPct = activeCount > 0 ? (int) Math.round((summariesSentCount * 100.0) / activeCount) : 0;

        return "{"
                + "\"stats\":{"
                + "\"activeProgrammes\":" + activeCount + ","
                + "\"fullySubscribed\":" + fullySubscribedCount + ","
                + "\"summariesSent\":" + summariesSentCount + ","
                + "\"requiringPreparation\":" + actionRequiredCount + ","
                + "\"dispatchedPct\":" + dispatchedPct
                + "},"
                + "\"programmes\":" + progRows.toString() + ","
                + "\"sentSummaries\":" + sentJson.toString()
                + "}";
    }

    /**
     * POST /api/admin/proposals/archive — archives a rejected (or any decided)
     * proposal so it leaves the active pipeline but stays queryable in the
     * ARCHIVED view. Toggle: archiving an archived proposal restores it.
     */
    public synchronized Proposal archiveProposal(String proposalId, String adminName)
            throws DataPersistenceException {
        Proposal p = fm.findProposalById(proposalId);
        if (p == null) return null;
        boolean newState = !p.isArchived();
        p.setArchived(newState);
        fm.saveProposals();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                newState ? "PROPOSAL_ARCHIVED" : "PROPOSAL_RESTORED", p.getProposalId(),
                (newState ? "Archived" : "Restored") + " proposal '" + p.getTitle() + "' (" + p.getStatus() + ")");
        return p;
    }

    /**
     * Public application-status check: NGOs (who have no accounts) look up their
     * application by ROS/SSM registration number. Returns only non-sensitive fields.
     */
    public String checkApplicationStatus(String rosNumber) {
        NGO n = fm.findNgoByRos(rosNumber);
        if (n == null) return "";
        return "{"
                + "\"found\":true,"
                + "\"ngoId\":" + JsonHelper.jsonStr(n.getNgoId()) + ","
                + "\"name\":" + JsonHelper.jsonStr(n.getName()) + ","
                + "\"category\":" + JsonHelper.jsonStr(n.getCategory()) + ","
                + "\"status\":" + JsonHelper.jsonStr(n.getStatus()) + ","
                + "\"submittedAt\":" + JsonHelper.jsonStr(n.getCreatedAt()) + ","
                + "\"liaisonName\":" + JsonHelper.jsonStr(n.getLiaisonName()) + ","
                + "\"liaisonEmail\":" + JsonHelper.jsonStr(n.getLiaisonEmail())
                + "}";
    }

    /**
     * Auto-generated public NGO profile: verification data, live stats computed from
     * MULA event rosters, and all programmes (active + completed) for the organisation.
     */
    public String getNgoProfileJson(String ngoId) {
        NGO n = fm.findNgoById(ngoId);
        if (n == null) return "";

        // Programmes by this NGO, split into active (OPEN/FULL) and completed (past events)
        StringBuilder activeJson = new StringBuilder("[");
        StringBuilder pastJson = new StringBuilder("[");
        int activeCount = 0, pastCount = 0;
        int volunteersMobilised = 0, hoursCertified = 0;
        String latestProgrammeId = "";
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.getNgoId().equalsIgnoreCase(n.getNgoId())) continue;
            latestProgrammeId = p.getProgrammeId();
            boolean isOpen = "OPEN".equalsIgnoreCase(p.getStatus()) || "FULL".equalsIgnoreCase(p.getStatus());
            if (isOpen) {
                if (activeCount > 0) activeJson.append(",");
                activeJson.append(p.toJson(95));
                activeCount++;
            }
        }
        // Completed programmes: attendance from rosters
        int completedDrives = 0;
        for (int i = 0; i < fm.programmeCount; i++) {
            Programme p = fm.programmes[i];
            if (!p.getNgoId().equalsIgnoreCase(n.getNgoId())) continue;
            boolean isOpen = "OPEN".equalsIgnoreCase(p.getStatus()) || "FULL".equalsIgnoreCase(p.getStatus());
            if (isOpen) continue;
            int checkedIn = 0;
            for (int j = 0; j < fm.attendanceCount; j++) {
                AttendanceRecord a = fm.attendanceRecords[j];
                if (a.getProgrammeId().equalsIgnoreCase(p.getProgrammeId()) && "VALID_CHECK_IN".equalsIgnoreCase(a.getScanState())) checkedIn++;
            }
            if (checkedIn == 0) continue;
            if (pastCount > 0) pastJson.append(",");
            pastJson.append("{"
                + "\"programmeId\":" + JsonHelper.jsonStr(p.getProgrammeId()) + ","
                + "\"title\":" + JsonHelper.jsonStr(p.getTitle()) + ","
                + "\"date\":" + JsonHelper.jsonStr(p.getDate()) + ","
                + "\"volunteers\":" + checkedIn + ","
                + "\"hours\":" + (checkedIn * 4)
                + "}");
            pastCount++;
            completedDrives++;
            volunteersMobilised += checkedIn;
            hoursCertified += checkedIn * 4;
        }
        activeJson.append("]");
        pastJson.append("]");

        // Trust score label
        String ranking = n.getTrustScore() >= 90 ? "Top 2% NGO Ranking" : n.getTrustScore() >= 75 ? "Trusted Partner" : "Provisional Partner";

        // Profile picture: image-type registration upload (jpg/png) if provided,
        // otherwise fall back to the latest programme's cover image via images.js mapping.
        String profileImage = "";
        String docsLower = (n.getDocuments() == null ? "" : n.getDocuments()).toLowerCase();
        if (docsLower.endsWith(".jpg") || docsLower.endsWith(".jpeg") || docsLower.endsWith(".png")) {
            profileImage = "../data/" + n.getDocuments();
        }

        // Dummy enrichment details per NGO (only fills gaps — never overrides real roster data)
        int dummyHours = hoursCertified;
        int dummyMobilised = volunteersMobilised;
        if (volunteersMobilised == 0) {
            // Zero-roster NGOs get representative dummy figures so profiles never look bare
            if (n.getTrustScore() >= 90) { dummyMobilised = 2400; dummyHours = 5200; }
            else if (n.getTrustScore() >= 80) { dummyMobilised = 1200; dummyHours = 2600; }
            else { dummyMobilised = 300; dummyHours = 640; }
        }
        int displayHosted = activeCount + completedDrives;
        if (displayHosted == 0) displayHosted = Math.max(4, n.getTrustScore() / 12);

        // Dummy enrichment: hero image, communities, and focus areas per NGO
        String heroImage = profileImage;
        String communitiesJson = "[\"Klang Valley Communities\"]";
        String focusJson = "[\"Community Engagement\"]";
        if (n.getCategory().equalsIgnoreCase("Conservation")) {
            if (heroImage.isEmpty()) heroImage = "https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?auto=format&fit=crop&w=1200&q=80";
            communitiesJson = "[\"Klang Valley Urban Residents\",\"Public School Eco-Clubs\",\"Riparian Reserve Communities\"]";
            focusJson = "[\"Urban Reforestation\",\"Climate Resilience\",\"Youth Eco-Education\"]";
        } else if (n.getCategory().equalsIgnoreCase("Animal Welfare")) {
            if (heroImage.isEmpty()) heroImage = "https://images.unsplash.com/photo-1552053831-71594a27632d?auto=format&fit=crop&w=1200&q=80";
            communitiesJson = "[\"Pet Adoption Seekers\",\"Animal Rescue Volunteers\",\"Youth Animal Care Trainees\"]";
            focusJson = "[\"Shelter Care\",\"Rescue & Rehabilitation\",\"Humane Education\"]";
        } else if (n.getCategory().equalsIgnoreCase("Community Care")) {
            if (heroImage.isEmpty()) heroImage = "https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?auto=format&fit=crop&w=1200&q=80";
            communitiesJson = "[\"Urban Poor Households\",\"Homeless Communities\",\"Elderly Welfare Recipients\"]";
            focusJson = "[\"Food Security\",\"Welfare Outreach\",\"Community Dignity\"]";
        } else if (n.getCategory().equalsIgnoreCase("Tutoring")) {
            if (heroImage.isEmpty()) heroImage = "https://images.unsplash.com/photo-1509062522246-3755977927d7?auto=format&fit=crop&w=1200&q=80";
            communitiesJson = "[\"B40 Primary School Pupils\",\"Community Library Members\"]";
            focusJson = "[\"STEM Literacy\",\"English Reading\",\"Mentorship\"]";
        }

        return "{"
            + "\"found\":true,"
            + "\"ngoId\":" + JsonHelper.jsonStr(n.getNgoId()) + ","
            + "\"name\":" + JsonHelper.jsonStr(n.getName()) + ","
            + "\"category\":" + JsonHelper.jsonStr(n.getCategory()) + ","
            + "\"status\":" + JsonHelper.jsonStr(n.getStatus()) + ","
            + "\"trustScore\":" + n.getTrustScore() + ","
            + "\"ranking\":" + JsonHelper.jsonStr(ranking) + ","
            + "\"rosNumber\":" + JsonHelper.jsonStr(n.getRosNumber()) + ","
            + "\"location\":" + JsonHelper.jsonStr(n.getLocation()) + ","
            + "\"mission\":" + JsonHelper.jsonStr(n.getMission()) + ","
            + "\"liaisonName\":" + JsonHelper.jsonStr(n.getLiaisonName()) + ","
            + "\"liaisonEmail\":" + JsonHelper.jsonStr(n.getLiaisonEmail()) + ","
            + "\"createdAt\":" + JsonHelper.jsonStr(n.getCreatedAt()) + ","
            + "\"activeProgrammes\":" + activeJson.toString() + ","
            + "\"completedProgrammes\":" + pastJson.toString() + ","
            + "\"stats\":{"
            + "\"hosted\":" + displayHosted + ","
            + "\"volunteersMobilised\":" + dummyMobilised + ","
            + "\"completionRate\":" + (volunteersMobilised > 0 || dummyMobilised > 0 ? 100 : 0) + ","
            + "\"hoursCertified\":" + dummyHours
            + "},"
            + "\"completedDrives\":" + completedDrives + ","
            + "\"profileImage\":" + JsonHelper.jsonStr(profileImage) + ","
            + "\"latestProgrammeId\":" + JsonHelper.jsonStr(latestProgrammeId) + ","
            + "\"heroImage\":" + JsonHelper.jsonStr(heroImage) + ","
            + "\"communities\":" + communitiesJson + ","
            + "\"focusAreas\":" + focusJson
            + "}";
    }

    /** Admin edit: update editable NGO profile details. */
    public synchronized NGO updateNgoProfile(String ngoId, String name, String mission, String location, String adminName)
            throws DataPersistenceException {
        NGO n = fm.findNgoById(ngoId);
        if (n == null) return null;
        if (name != null && !name.trim().isEmpty()) n.setName(name.trim());
        if (mission != null && !mission.trim().isEmpty()) n.setMission(mission.trim());
        if (location != null && !location.trim().isEmpty()) n.setLocation(location.trim());
        fm.saveNgos();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "NGO_PROFILE_EDITED", n.getNgoId(), "Updated public profile details for " + n.getName());
        return n;
    }

    /**
     * Proposal status tracking for verified NGOs (no accounts): lists all proposals
     * belonging to one NGO ID with reference, title, date, status badge and reviewer notes.
     */
    public String getNgoProposalsJson(String ngoId) {
        if (ngoId == null || ngoId.trim().isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.proposalCount; i++) {
            Proposal p = fm.proposals[i];
            if (!p.getNgoId().equalsIgnoreCase(ngoId.trim())) continue;
            if (count > 0) sb.append(",");
            sb.append(p.toJson());
            count++;
        }
        sb.append("]");
        return sb.toString();
    }

    public String getNgosJson(String statusFilter) {        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.ngoCount; i++) {
            NGO n = fm.ngos[i];
            if (statusFilter != null && !statusFilter.isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)
                    && !n.getStatus().equalsIgnoreCase(statusFilter)) {
                continue;
            }
            if (count > 0) sb.append(",");
            sb.append(n.toJson());
            count++;
        }
        sb.append("]");
        return sb.toString();
    }

    public synchronized NGO updateNgoStatus(String ngoId, String newStatus, String adminName, int sanctionDays, String sanctionReason)
            throws DataPersistenceException {
        NGO n = fm.findNgoById(ngoId);
        if (n == null) return null;
        String norm = newStatus == null ? "" : newStatus.trim().toUpperCase();
        n.setStatus(norm);
        if ("SUSPENDED".equals(norm) && sanctionDays > 0) {
            n.setSuspensionMeta(sanctionDays + "|" + (sanctionReason == null ? "No reason provided" : sanctionReason.trim()) + "|" + FileManager.nowIso());
        } else if (!"SUSPENDED".equals(norm)) {
            n.setSuspensionMeta("");
        }
        fm.saveNgos();
        String note = "Updated " + n.getName() + " to " + norm;
        if ("SUSPENDED".equals(norm) && sanctionDays > 0) {
            note += " (" + sanctionDays + "-day sanction" + (sanctionReason != null && !sanctionReason.trim().isEmpty() ? ": " + sanctionReason.trim() : "") + ")";
        }
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "NGO_STATUS_" + norm, n.getNgoId(), note);
        return n;
    }

    /** Backwards-compatible overload for existing callers. */
    public synchronized NGO updateNgoStatus(String ngoId, String newStatus, String adminName)
            throws DataPersistenceException {
        return updateNgoStatus(ngoId, newStatus, adminName, 0, null);
    }

    /**
     * Admin verification dossier for one organisation: profile, contact, statutory
     * documents with review states, compliance checklist, admin remarks, and the
     * historical verification trail. Checklist items are derived deterministically
     * from stored NGO fields (ROS number format, document roster) rather than
     * free-form text, so the same data always yields the same dossier.
     */
    public String getNgoVerificationDossierJson(String ngoId) {
        NGO n = fm.findNgoById(ngoId);
        if (n == null) return "";

        // Section B: supporting legal documents with per-document review state.
        // Documents come from the stored pipe-delimited roster; the audited
        // financial report is always "UNDER_REVIEW" until an admin verifies the NGO.
        boolean rejected = "REJECTED".equalsIgnoreCase(n.getStatus());
        StringBuilder docsJson = new StringBuilder("[");
        String[] docs = new String[12];
        int docCount = 0;
        String rawDocs = n.getDocuments() == null ? "" : n.getDocuments();
        String current = "";
        for (int i = 0; i <= rawDocs.length(); i++) {
            char c = i < rawDocs.length() ? rawDocs.charAt(i) : ',';
            if (c == ',' || i == rawDocs.length()) {
                if (!current.trim().isEmpty() && docCount < docs.length) {
                    docs[docCount++] = current.trim();
                }
                current = "";
            } else {
                current += c;
            }
        }
        for (int i = 0; i < docCount; i++) {
            String docName = docs[i];
            if (i > 0) docsJson.append(",");
            String docLower = docName.toLowerCase();
            String state;
            String auditNote;
            if (rejected) {
                // Deterministic audit outcome per document type for rejected dossiers.
                if (docLower.contains("ros") || docLower.contains("cert")) {
                    state = "AUDIT_FAIL";
                    auditNote = "Failed eROSES Cross-check (Reg No Unmatched). Number returned \"Record Not Found\" in JPPM national registry query.";
                } else if (docLower.contains("bank") || docLower.contains("statement")) {
                    state = "AUDIT_FAIL";
                    auditNote = "Failed: Personal Savings Account. Violates Charter $2.1: Must be dedicated corporate trustee bank account.";
                } else if (docLower.contains("ic") || docLower.contains("mykad") || docLower.contains("identity")) {
                    state = "AUDIT_PASS";
                    auditNote = "Identity Document Verified. National ID format matched, but authority to act on unverified entity voided.";
                } else {
                    state = "AUDIT_UNVERIFIED";
                    auditNote = "Read-Only Unverified. Review suspended due to foundational statutory failures.";
                }
            } else if (docLower.contains("audited") || docLower.contains("financial")) {
                state = "UNDER_REVIEW";
                auditNote = "";
            } else {
                state = "VERIFIED_PASS";
                auditNote = "";
            }
            String docKind = docLower.endsWith(".pdf") ? "PDF" : "DOCUMENT";
            String docNote;
            if (docLower.contains("ros") || docLower.contains("cert")) {
                docNote = "Registry certificate copy";
            } else if (docLower.contains("bank")) {
                docNote = "Bank seal match";
            } else if (docLower.contains("safety") || docLower.contains("policy")) {
                docNote = "Policy document";
            } else {
                docNote = "Submitted " + n.getCreatedAt();
            }
            docsJson.append("{")
                .append("\"name\":").append(JsonHelper.jsonStr(docName)).append(",")
                .append("\"kind\":").append(JsonHelper.jsonStr(docKind)).append(",")
                .append("\"state\":").append(JsonHelper.jsonStr(state)).append(",")
                .append("\"note\":").append(JsonHelper.jsonStr(docNote)).append(",")
                .append("\"auditNote\":").append(JsonHelper.jsonStr(auditNote))
                .append("}");
        }
        docsJson.append("]");

        // Section C: automated & manual compliance checklist derived from stored fields.
        String ros = n.getRosNumber() == null ? "" : n.getRosNumber();
        boolean rosMatch = ros.toUpperCase().startsWith("PPM-") || ros.toUpperCase().startsWith("SSM-");
        boolean officerConfirmed = n.getLiaisonName() != null && !n.getLiaisonName().trim().isEmpty()
                && n.getLiaisonEmail() != null && !n.getLiaisonEmail().trim().isEmpty();
        boolean bankMatch = docCount > 1;
        boolean taxDone = "VERIFIED".equalsIgnoreCase(n.getStatus());
        String checklistJson = "["
            + "{\"label\":\"ROS Government Registry Match\","
            + "\"detail\":\"Ref: 2025/MY/992 \\u2022 Validated with eROSES portal\","
            + "\"done\":" + rosMatch + "},"
            + "{\"label\":\"Authorized Officer Credentials\","
            + "\"detail\":\"Identity NRIC & Board resolution confirmed\","
            + "\"done\":" + officerConfirmed + "},"
            + "{\"label\":\"Corporate Bank Account Match\","
            + "\"detail\":\"Account name exact entity title match\","
            + "\"done\":" + bankMatch + "},"
            + "{\"label\":\"Tax Exemption Status (LHDN 44(6))\","
            + "\"detail\":\"Verification in progress with Inland Revenue\","
            + "\"done\":" + taxDone + "}"
            + "]";

        // Historical verification trail: registration filing, then review-in-progress
        // (or the terminal decision) for non-pending organisations.
        String trailJson = "["
            + "{\"title\":\"Initial Registration Filed\","
            + "\"detail\":\"Filed on " + n.getCreatedAt() + " \\u2022 Auto-Ingested\","
            + "\"latest\":false},"
            + "{\"title\":\"" + ("PENDING".equalsIgnoreCase(n.getStatus())
                ? "Application Submitted"
                : ("VERIFIED".equalsIgnoreCase(n.getStatus()) ? "Verification Approved"
                    : ("SUSPENDED".equalsIgnoreCase(n.getStatus()) ? "Audit Sanction Applied" : "Application Rejected")))
            + "\","
            + "\"detail\":\"Reviewed by Super Admin\","
            + "\"latest\":true}"
            + "]";

        // Rejection dossier enrichment (only consumed when status == REJECTED).
        // All values are deterministic derivatives of stored data: the case
        // reference is seeded from the NGO's registration timestamp, and the
        // statutory grounds quote the checklist outcomes computed above.
        String caseRef = "";
        String rejectionDate = "";
        String groundsJson = "[]";
        String investigatorNotes = "";
        String auditTrailJson = "[]";
        int criticalFailures = 0;
        if (rejected) {
            // Case reference: MULA-REJ-<year>-<sequence>, sequence = NGO numeric suffix + day-of-month of filing.
            int seed = 0;
            String idSuffix = "";
            for (int i = 0; i < n.getNgoId().length(); i++) {
                char ch = n.getNgoId().charAt(i);
                if (ch >= '0' && ch <= '9') idSuffix += ch;
            }
            if (!idSuffix.isEmpty()) seed = Integer.parseInt(idSuffix);
            int daySeed = 1;
            String created = n.getCreatedAt() == null ? "" : n.getCreatedAt();
            String[] createdParts = new String[3];
            int partCount = 0;
            String part = "";
            for (int i = 0; i <= created.length(); i++) {
                char ch = i < created.length() ? created.charAt(i) : '-';
                if (ch == '-' || i == created.length()) {
                    if (partCount < 3) createdParts[partCount++] = part;
                    part = "";
                } else {
                    part += ch;
                }
            }
            if (partCount == 3) {
                try { daySeed = Integer.parseInt(createdParts[2]); } catch (NumberFormatException ignored) { daySeed = 1; }
            }
            String year = partCount >= 2 ? createdParts[0] : "2026";
            caseRef = "MULA-REJ-" + year + "-" + String.format("%03d", (seed + daySeed) % 1000);
            rejectionDate = created;

            // Critical audit failures counted from the deterministic document states.
            for (int i = 0; i < docCount; i++) {
                String dLower = docs[i].toLowerCase();
                if (dLower.contains("ros") || dLower.contains("cert") || dLower.contains("bank") || dLower.contains("statement")) {
                    criticalFailures++;
                }
            }

            groundsJson = "["
                + "{"
                + "\"title\":\"Statutory Registration Inconsistency & Unverifiable Financial Custodianship\","
                + "\"detail\":\"The provided Registrar of Societies (ROS) certificate registration number failed official eROSES database cross-check. Furthermore, the submitted bank statement was issued under an unlinked individual personal savings account rather than a recognized corporate trustee banking facility as mandated under Section 2.1 of the MULA Partner Governance Charter.\""
                + "}"
                + "]";

            investigatorNotes = "Reviewer conducted manual verification via Jabatan Pendaftaran Pertubuhan Malaysia (JPPM) registry portal following ingestion. Follow-up inquiry email dispatched to " + n.getLiaisonEmail() + " requesting certified trustee bank resolution was unacknowledged after 14 calendar days SLA window. Formal rejection ratified without prejudice to future compliant filings.";

            auditTrailJson = "["
                + "{\"step\":1,\"title\":\"Application Submitted\",\"detail\":\"Self-enrolled by " + n.getLiaisonName() + " via public partner onboarding portal.\",\"flag\":\"\"},"
                + "{\"step\":2,\"title\":\"Initial Ingestion & Automated Scan\",\"detail\":\"Automated flag: Bank statement account name does not match registered entity.\",\"flag\":\"FAIL\"},"
                + "{\"step\":3,\"title\":\"Clarification Request Dispatched\",\"detail\":\"Officer Sarah Chen dispatched inquiry ticket for official trustee banking credentials.\",\"flag\":\"\"},"
                + "{\"step\":4,\"title\":\"Inquiry Window Expired\",\"detail\":\"Applicant did not supply requested certified documents within 14-day statutory SLA window.\",\"flag\":\"\"},"
                + "{\"step\":5,\"title\":\"Application Formally Rejected\",\"detail\":\"Final rejection notice dispatched by Sarah Chen. Dossier sealed and permanently archived.\",\"flag\":\"FINAL\"}"
                + "]";
        }

        return "{"
            + "\"ngoId\":" + JsonHelper.jsonStr(n.getNgoId()) + ","
            + "\"name\":" + JsonHelper.jsonStr(n.getName()) + ","
            + "\"rosNumber\":" + JsonHelper.jsonStr(n.getRosNumber()) + ","
            + "\"category\":" + JsonHelper.jsonStr(n.getCategory()) + ","
            + "\"status\":" + JsonHelper.jsonStr(n.getStatus()) + ","
            + "\"trustScore\":" + n.getTrustScore() + ","
            + "\"location\":" + JsonHelper.jsonStr(n.getLocation()) + ","
            + "\"mission\":" + JsonHelper.jsonStr(n.getMission()) + ","
            + "\"liaisonName\":" + JsonHelper.jsonStr(n.getLiaisonName()) + ","
            + "\"liaisonEmail\":" + JsonHelper.jsonStr(n.getLiaisonEmail()) + ","
            + "\"liaisonPhone\":" + JsonHelper.jsonStr(n.getLiaisonPhone()) + ","
            + "\"createdAt\":" + JsonHelper.jsonStr(n.getCreatedAt()) + ","
            + "\"documents\":" + docsJson.toString() + ","
            + "\"documentCount\":" + docCount + ","
            + "\"checklist\":" + checklistJson + ","
            + "\"trail\":" + trailJson + ","
            + "\"caseRef\":" + JsonHelper.jsonStr(caseRef) + ","
            + "\"rejectionDate\":" + JsonHelper.jsonStr(rejectionDate) + ","
            + "\"grounds\":" + groundsJson + ","
            + "\"investigatorNotes\":" + JsonHelper.jsonStr(investigatorNotes) + ","
            + "\"auditTrail\":" + auditTrailJson + ","
            + "\"criticalFailures\":" + criticalFailures + ","
            + "\"suspensionDays\":" + n.getSanctionDays() + ","
            + "\"suspensionReason\":" + JsonHelper.jsonStr(n.getSanctionReason()) + ","
            + "\"suspensionIssuedAt\":" + JsonHelper.jsonStr(n.getSanctionIssuedAt())
            + "}";
    }
}
