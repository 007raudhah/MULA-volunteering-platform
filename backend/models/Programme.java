package models;

/**
 * Volunteering programme listing domain model.
 */
public class Programme {
    private String programmeId;
    private String ngoId;
    private String ngoName;
    private String title;
    private String category;
    private String hub;
    private String venue;
    private String date;
    private String timeRange;
    private int quota;
    private int registeredCount;
    private boolean verified;
    private String status;
    private String shuttleInfo;
    private String ageReq;
    private String certReq;
    private boolean providesMeals;
    private String packingList;
    private String description;
    private String departureGate;
    private String eventKey;
    private boolean isScannerActive;

    public Programme(String programmeId, String ngoId, String ngoName, String title,
                     String category, String hub, String venue, String date, String timeRange,
                     int quota, int registeredCount, boolean verified, String status,
                     String shuttleInfo, String ageReq, String certReq, boolean providesMeals,
                     String packingList, String description, String departureGate) {
        this(programmeId, ngoId, ngoName, title, category, hub, venue, date, timeRange,
                quota, registeredCount, verified, status, shuttleInfo, ageReq, certReq,
                providesMeals, packingList, description, departureGate, "", false);
    }

    public Programme(String programmeId, String ngoId, String ngoName, String title,
                     String category, String hub, String venue, String date, String timeRange,
                     int quota, int registeredCount, boolean verified, String status,
                     String shuttleInfo, String ageReq, String certReq, boolean providesMeals,
                     String packingList, String description, String departureGate,
                     String eventKey, boolean scannerActive) {
        this.programmeId = programmeId;
        this.ngoId = ngoId;
        this.ngoName = ngoName;
        this.title = title;
        this.category = category;
        this.hub = hub;
        this.venue = venue;
        this.date = date;
        this.timeRange = timeRange;
        this.quota = quota;
        this.registeredCount = registeredCount;
        this.verified = verified;
        this.status = status;
        this.shuttleInfo = shuttleInfo;
        this.ageReq = ageReq;
        this.certReq = certReq;
        this.providesMeals = providesMeals;
        this.packingList = packingList;
        this.description = description;
        this.departureGate = departureGate;
        this.eventKey = eventKey;
        this.isScannerActive = scannerActive;
    }

    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(programmeId),
                JsonHelper.sanitizePipe(ngoId),
                JsonHelper.sanitizePipe(ngoName),
                JsonHelper.sanitizePipe(title),
                JsonHelper.sanitizePipe(category),
                JsonHelper.sanitizePipe(hub),
                JsonHelper.sanitizePipe(venue),
                JsonHelper.sanitizePipe(date),
                JsonHelper.sanitizePipe(timeRange),
                String.valueOf(quota),
                String.valueOf(registeredCount),
                String.valueOf(verified),
                JsonHelper.sanitizePipe(status),
                JsonHelper.sanitizePipe(shuttleInfo),
                JsonHelper.sanitizePipe(ageReq),
                JsonHelper.sanitizePipe(certReq),
                String.valueOf(providesMeals),
                JsonHelper.sanitizePipe(packingList),
                JsonHelper.sanitizePipe(description),
                JsonHelper.sanitizePipe(departureGate),
                JsonHelper.sanitizePipe(eventKey),
                String.valueOf(isScannerActive)
        );
    }

    public String toJson(int matchScore) {
        return "{"
                + "\"programmeId\":" + JsonHelper.jsonStr(programmeId) + ","
                + "\"ngoId\":" + JsonHelper.jsonStr(ngoId) + ","
                + "\"ngoName\":" + JsonHelper.jsonStr(ngoName) + ","
                + "\"title\":" + JsonHelper.jsonStr(title) + ","
                + "\"category\":" + JsonHelper.jsonStr(category) + ","
                + "\"hub\":" + JsonHelper.jsonStr(hub) + ","
                + "\"venue\":" + JsonHelper.jsonStr(venue) + ","
                + "\"date\":" + JsonHelper.jsonStr(date) + ","
                + "\"timeRange\":" + JsonHelper.jsonStr(timeRange) + ","
                + "\"quota\":" + quota + ","
                + "\"registeredCount\":" + registeredCount + ","
                + "\"slotsRemaining\":" + Math.max(0, quota - registeredCount) + ","
                + "\"isVerified\":" + verified + ","
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"shuttleInfo\":" + JsonHelper.jsonStr(shuttleInfo) + ","
                + "\"ageReq\":" + JsonHelper.jsonStr(ageReq) + ","
                + "\"certReq\":" + JsonHelper.jsonStr(certReq) + ","
                + "\"providesMeals\":" + providesMeals + ","
                + "\"packingList\":" + JsonHelper.stringArrayToJson(packingList) + ","
                + "\"description\":" + JsonHelper.jsonStr(description) + ","
                + "\"departureGate\":" + JsonHelper.jsonStr(departureGate) + ","
                + "\"eventKey\":" + JsonHelper.jsonStr(eventKey) + ","
                + "\"isScannerActive\":" + isScannerActive + ","
                + "\"matchScore\":" + matchScore
                + "}";
    }

    public String getProgrammeId() { return programmeId; }
    public String getNgoId() { return ngoId; }
    public String getNgoName() { return ngoName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public String getHub() { return hub; }
    public String getVenue() { return venue; }
    public String getDate() { return date; }
    public String getTimeRange() { return timeRange; }
    public int getQuota() { return quota; }
    public int getRegisteredCount() { return registeredCount; }
    public void setRegisteredCount(int registeredCount) { this.registeredCount = registeredCount; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getShuttleInfo() { return shuttleInfo; }
    public void setShuttleInfo(String shuttleInfo) { this.shuttleInfo = shuttleInfo; }
    public String getAgeReq() { return ageReq; }
    public void setAgeReq(String ageReq) { this.ageReq = ageReq; }
    public String getCertReq() { return certReq; }
    public void setCertReq(String certReq) { this.certReq = certReq; }
    public boolean isProvidesMeals() { return providesMeals; }
    public void setProvidesMeals(boolean providesMeals) { this.providesMeals = providesMeals; }
    public String getPackingList() { return packingList; }
    public void setPackingList(String packingList) { this.packingList = packingList; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDepartureGate() { return departureGate; }
    public String getEventKey() { return eventKey; }
    public void setEventKey(String eventKey) { this.eventKey = eventKey; }
    public boolean isScannerActive() { return isScannerActive; }
    public void setScannerActive(boolean scannerActive) { isScannerActive = scannerActive; }
}
