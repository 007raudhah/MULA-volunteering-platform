package models;

/**
 * NGO programme proposal awaiting or reviewed by Admin + AI Diagnostic Copilot.
 */
public class Proposal {
    private String proposalId;
    private String ngoId;
    private String ngoName;
    private String title;
    private String category;
    private String hub;
    private String venue;
    private String eventDate;
    private int quota;
    private String status;
    private int aiRiskScore;
    private String aiRiskLevel;
    private String aiFlags;
    private String safetyPermits;
    private String volunteerDuties;
    private String logisticsSummary;
    private String submittedAt;
    private String decisionNotes;
    private boolean archived;

    public Proposal(String proposalId, String ngoId, String ngoName, String title,
                    String category, String hub, String venue, String eventDate, int quota,
                    String status, int aiRiskScore, String aiRiskLevel, String aiFlags,
                    String safetyPermits, String volunteerDuties, String logisticsSummary,
                    String submittedAt, String decisionNotes) {
        this(proposalId, ngoId, ngoName, title, category, hub, venue, eventDate, quota,
                status, aiRiskScore, aiRiskLevel, aiFlags, safetyPermits, volunteerDuties,
                logisticsSummary, submittedAt, decisionNotes, false);
    }

    public Proposal(String proposalId, String ngoId, String ngoName, String title,
                    String category, String hub, String venue, String eventDate, int quota,
                    String status, int aiRiskScore, String aiRiskLevel, String aiFlags,
                    String safetyPermits, String volunteerDuties, String logisticsSummary,
                    String submittedAt, String decisionNotes, boolean archived) {
        this.proposalId = proposalId;
        this.ngoId = ngoId;
        this.ngoName = ngoName;
        this.title = title;
        this.category = category;
        this.hub = hub;
        this.venue = venue;
        this.eventDate = eventDate;
        this.quota = quota;
        this.status = status;
        this.aiRiskScore = aiRiskScore;
        this.aiRiskLevel = aiRiskLevel;
        this.aiFlags = aiFlags;
        this.safetyPermits = safetyPermits;
        this.volunteerDuties = volunteerDuties;
        this.logisticsSummary = logisticsSummary;
        this.submittedAt = submittedAt;
        this.decisionNotes = decisionNotes;
        this.archived = archived;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(proposalId),
                JsonHelper.sanitizePipe(ngoId),
                JsonHelper.sanitizePipe(ngoName),
                JsonHelper.sanitizePipe(title),
                JsonHelper.sanitizePipe(category),
                JsonHelper.sanitizePipe(hub),
                JsonHelper.sanitizePipe(venue),
                JsonHelper.sanitizePipe(eventDate),
                String.valueOf(quota),
                JsonHelper.sanitizePipe(status),
                String.valueOf(aiRiskScore),
                JsonHelper.sanitizePipe(aiRiskLevel),
                JsonHelper.sanitizePipe(aiFlags),
                JsonHelper.sanitizePipe(safetyPermits),
                JsonHelper.sanitizePipe(volunteerDuties),
                JsonHelper.sanitizePipe(logisticsSummary),
                JsonHelper.sanitizePipe(submittedAt),
                JsonHelper.sanitizePipe(decisionNotes),
                String.valueOf(archived)
        );
    }

    public String toJson() {
        String[] flags = aiFlags == null || aiFlags.isEmpty() ? new String[0] : aiFlags.split(";;");
        StringBuilder flagsJson = new StringBuilder("[");
        for (int i = 0; i < flags.length; i++) {
            if (i > 0) flagsJson.append(",");
            flagsJson.append(JsonHelper.jsonStr(flags[i].trim()));
        }
        flagsJson.append("]");

        return "{"
                + "\"proposalId\":" + JsonHelper.jsonStr(proposalId) + ","
                + "\"ngoId\":" + JsonHelper.jsonStr(ngoId) + ","
                + "\"ngoName\":" + JsonHelper.jsonStr(ngoName) + ","
                + "\"title\":" + JsonHelper.jsonStr(title) + ","
                + "\"category\":" + JsonHelper.jsonStr(category) + ","
                + "\"hub\":" + JsonHelper.jsonStr(hub) + ","
                + "\"venue\":" + JsonHelper.jsonStr(venue) + ","
                + "\"eventDate\":" + JsonHelper.jsonStr(eventDate) + ","
                + "\"quota\":" + quota + ","
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"archived\":" + archived + ","
                + "\"aiRiskScore\":" + aiRiskScore + ","
                + "\"aiRiskLevel\":" + JsonHelper.jsonStr(aiRiskLevel) + ","
                + "\"aiFlags\":" + flagsJson.toString() + ","
                + "\"safetyPermits\":" + JsonHelper.jsonStr(safetyPermits) + ","
                + "\"volunteerDuties\":" + JsonHelper.jsonStr(volunteerDuties) + ","
                + "\"logisticsSummary\":" + JsonHelper.jsonStr(logisticsSummary) + ","
                + "\"submittedAt\":" + JsonHelper.jsonStr(submittedAt) + ","
                + "\"decisionNotes\":" + JsonHelper.jsonStr(decisionNotes)
                + "}";
    }

    public String getProposalId() { return proposalId; }
    public String getNgoId() { return ngoId; }
    public String getNgoName() { return ngoName; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getHub() { return hub; }
    public String getVenue() { return venue; }
    public String getEventDate() { return eventDate; }
    public int getQuota() { return quota; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getAiRiskScore() { return aiRiskScore; }
    public String getAiRiskLevel() { return aiRiskLevel; }
    public String getAiFlags() { return aiFlags; }
    public String getSafetyPermits() { return safetyPermits; }
    public String getVolunteerDuties() { return volunteerDuties; }
    public String getLogisticsSummary() { return logisticsSummary; }
    public String getSubmittedAt() { return submittedAt; }
    public String getDecisionNotes() { return decisionNotes; }
    public void setDecisionNotes(String decisionNotes) { this.decisionNotes = decisionNotes; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }
}
