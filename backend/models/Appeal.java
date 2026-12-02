package models;

/**
 * Suspended or flagged volunteer appeal record for 3-strike governance.
 */
public class Appeal {
    private String appealId;
    private String userId;
    private String userName;
    private String email;
    private int strikeCount;
    private String reason;
    private String evidenceNote;
    private String status;
    private String adminNote;
    private String submittedAt;
    private String resolvedAt;

    public Appeal(String appealId, String userId, String userName, String email,
                  int strikeCount, String reason, String evidenceNote, String status,
                  String adminNote, String submittedAt, String resolvedAt) {
        this.appealId = appealId;
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.strikeCount = strikeCount;
        this.reason = reason;
        this.evidenceNote = evidenceNote;
        this.status = status;
        this.adminNote = adminNote;
        this.submittedAt = submittedAt;
        this.resolvedAt = resolvedAt;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(appealId),
                JsonHelper.sanitizePipe(userId),
                JsonHelper.sanitizePipe(userName),
                JsonHelper.sanitizePipe(email),
                String.valueOf(strikeCount),
                JsonHelper.sanitizePipe(reason),
                JsonHelper.sanitizePipe(evidenceNote),
                JsonHelper.sanitizePipe(status),
                JsonHelper.sanitizePipe(adminNote),
                JsonHelper.sanitizePipe(submittedAt),
                JsonHelper.sanitizePipe(resolvedAt)
        );
    }

    public String toJson() {
        return "{"
                + "\"appealId\":" + JsonHelper.jsonStr(appealId) + ","
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"userName\":" + JsonHelper.jsonStr(userName) + ","
                + "\"email\":" + JsonHelper.jsonStr(email) + ","
                + "\"strikeCount\":" + strikeCount + ","
                + "\"reason\":" + JsonHelper.jsonStr(reason) + ","
                + "\"evidenceNote\":" + JsonHelper.jsonStr(evidenceNote) + ","
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"adminNote\":" + JsonHelper.jsonStr(adminNote) + ","
                + "\"submittedAt\":" + JsonHelper.jsonStr(submittedAt) + ","
                + "\"resolvedAt\":" + JsonHelper.jsonStr(resolvedAt)
                + "}";
    }

    public String getAppealId() { return appealId; }
    public String getUserId() { return userId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
    public void setResolvedAt(String resolvedAt) { this.resolvedAt = resolvedAt; }
}
