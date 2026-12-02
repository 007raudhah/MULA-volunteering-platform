package models;

/**
 * Volunteer registration / booking record with cryptographically-styled QR token.
 */
public class Registration {
    private String regId;
    private String userId;
    private String userName;
    private String programmeId;
    private String programmeTitle;
    private String qrToken;
    private String status;
    private String registeredAt;
    private String tshirtSize;
    private String dietaryPref;
    private String allergies;

    public Registration(String regId, String userId, String userName, String programmeId,
                        String programmeTitle, String qrToken, String status, String registeredAt,
                        String tshirtSize, String dietaryPref, String allergies) {
        this.regId = regId;
        this.userId = userId;
        this.userName = userName;
        this.programmeId = programmeId;
        this.programmeTitle = programmeTitle;
        this.qrToken = qrToken;
        this.status = status;
        this.registeredAt = registeredAt;
        this.tshirtSize = tshirtSize;
        this.dietaryPref = dietaryPref;
        this.allergies = allergies;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(regId),
                JsonHelper.sanitizePipe(userId),
                JsonHelper.sanitizePipe(userName),
                JsonHelper.sanitizePipe(programmeId),
                JsonHelper.sanitizePipe(programmeTitle),
                JsonHelper.sanitizePipe(qrToken),
                JsonHelper.sanitizePipe(status),
                JsonHelper.sanitizePipe(registeredAt),
                JsonHelper.sanitizePipe(tshirtSize),
                JsonHelper.sanitizePipe(dietaryPref),
                JsonHelper.sanitizePipe(allergies)
        );
    }

    public String toJson() {
        return "{"
                + "\"regId\":" + JsonHelper.jsonStr(regId) + ","
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"userName\":" + JsonHelper.jsonStr(userName) + ","
                + "\"programmeId\":" + JsonHelper.jsonStr(programmeId) + ","
                + "\"programmeTitle\":" + JsonHelper.jsonStr(programmeTitle) + ","
                + "\"qrToken\":" + JsonHelper.jsonStr(qrToken) + ","
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"registeredAt\":" + JsonHelper.jsonStr(registeredAt) + ","
                + "\"tshirtSize\":" + JsonHelper.jsonStr(tshirtSize) + ","
                + "\"dietaryPref\":" + JsonHelper.jsonStr(dietaryPref) + ","
                + "\"allergies\":" + JsonHelper.jsonStr(allergies)
                + "}";
    }

    public String getRegId() { return regId; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getProgrammeId() { return programmeId; }
    public String getProgrammeTitle() { return programmeTitle; }
    public String getQrToken() { return qrToken; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRegisteredAt() { return registeredAt; }
    public String getTshirtSize() { return tshirtSize; }
    public String getDietaryPref() { return dietaryPref; }
    public String getAllergies() { return allergies; }
}
