package models;

/**
 * NGO partner organisation domain model.
 */
public class NGO {
    private String ngoId;
    private String name;
    private String rosNumber;
    private String liaisonName;
    private String liaisonEmail;
    private String liaisonPhone;
    private String category;
    private String status;
    private int trustScore;
    private String location;
    private String mission;
    private String documents;
    private String createdAt;
    // Suspension metadata: "durationDays|reason|issuedAt" (empty when not suspended)
    private String suspensionMeta = "";

    public NGO(String ngoId, String name, String rosNumber, String liaisonName,
               String liaisonEmail, String liaisonPhone, String category, String status,
               int trustScore, String location, String mission, String documents, String createdAt) {
        this.ngoId = ngoId;
        this.name = name;
        this.rosNumber = rosNumber;
        this.liaisonName = liaisonName;
        this.liaisonEmail = liaisonEmail;
        this.liaisonPhone = liaisonPhone;
        this.category = category;
        this.status = status;
        this.trustScore = trustScore;
        this.location = location;
        this.mission = mission;
        this.documents = documents;
        this.createdAt = createdAt;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(ngoId),
                JsonHelper.sanitizePipe(name),
                JsonHelper.sanitizePipe(rosNumber),
                JsonHelper.sanitizePipe(liaisonName),
                JsonHelper.sanitizePipe(liaisonEmail),
                JsonHelper.sanitizePipe(liaisonPhone),
                JsonHelper.sanitizePipe(category),
                JsonHelper.sanitizePipe(status),
                String.valueOf(trustScore),
                JsonHelper.sanitizePipe(location),
                JsonHelper.sanitizePipe(mission),
                JsonHelper.sanitizePipe(documents),
                JsonHelper.sanitizePipe(createdAt),
                JsonHelper.sanitizePipe(suspensionMeta)
        );
    }

    public String toJson() {
        return "{"
                + "\"ngoId\":" + JsonHelper.jsonStr(ngoId) + ","
                + "\"name\":" + JsonHelper.jsonStr(name) + ","
                + "\"rosNumber\":" + JsonHelper.jsonStr(rosNumber) + ","
                + "\"liaisonName\":" + JsonHelper.jsonStr(liaisonName) + ","
                + "\"liaisonEmail\":" + JsonHelper.jsonStr(liaisonEmail) + ","
                + "\"liaisonPhone\":" + JsonHelper.jsonStr(liaisonPhone) + ","
                + "\"category\":" + JsonHelper.jsonStr(category) + ","
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"trustScore\":" + trustScore + ","
                + "\"location\":" + JsonHelper.jsonStr(location) + ","
                + "\"mission\":" + JsonHelper.jsonStr(mission) + ","
                + "\"documents\":" + JsonHelper.stringArrayToJson(documents) + ","
                + "\"createdAt\":" + JsonHelper.jsonStr(createdAt) + ","
                + "\"suspensionDays\":" + getSanctionDays() + ","
                + "\"suspensionReason\":" + JsonHelper.jsonStr(getSanctionReason()) + ","
                + "\"suspensionIssuedAt\":" + JsonHelper.jsonStr(getSanctionIssuedAt())
                + "}";
    }

    public String getNgoId() { return ngoId; }
    public String getName() { return name; }
    public String getRosNumber() { return rosNumber; }
    public String getLiaisonName() { return liaisonName; }
    public String getLiaisonEmail() { return liaisonEmail; }
    public String getLiaisonPhone() { return liaisonPhone; }
    public String getCategory() { return category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public void setName(String name) { this.name = name; }
    public void setMission(String mission) { this.mission = mission; }
    public void setLocation(String location) { this.location = location; }
    public int getTrustScore() { return trustScore; }
    public void setTrustScore(int trustScore) { this.trustScore = trustScore; }
    public String getLocation() { return location; }
    public String getMission() { return mission; }
    public String getDocuments() { return documents; }
    public String getCreatedAt() { return createdAt; }

    public String getSuspensionMeta() { return suspensionMeta; }
    public void setSuspensionMeta(String meta) { this.suspensionMeta = meta == null ? "" : meta; }

    public int getSanctionDays() {
        if (suspensionMeta.isEmpty()) return 0;
        int idx = suspensionMeta.indexOf('|');
        try { return Integer.parseInt(suspensionMeta.substring(0, idx < 0 ? suspensionMeta.length() : idx)); }
        catch (NumberFormatException e) { return 0; }
    }

    public String getSanctionReason() {
        int first = suspensionMeta.indexOf('|');
        if (first < 0) return "";
        int second = suspensionMeta.indexOf('|', first + 1);
        return second < 0 ? suspensionMeta.substring(first + 1) : suspensionMeta.substring(first + 1, second);
    }

    public String getSanctionIssuedAt() {
        int first = suspensionMeta.indexOf('|');
        if (first < 0) return "";
        int second = suspensionMeta.indexOf('|', first + 1);
        return second < 0 ? "" : suspensionMeta.substring(second + 1);
    }
}
