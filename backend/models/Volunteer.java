package models;

/**
 * Volunteer domain model extending User with onboarding, preferences, and 3-strike fields.
 */
public class Volunteer extends User {
    private String icNumber;
    private String birthdate;
    private String ageBracket;
    private String tshirtSize;
    private String interests;
    private String preferredHub;
    private int travelRadiusKm;
    private String availability;
    private String dietaryPref;
    private String allergies;
    private String dietaryNotes;
    private int synergyScore;
    private int strikeCount;
    private int totalHours;
    private boolean onboardingComplete;
    private String bookmarks;
    private String badgeTitle;
    private int reliabilityPercent;
    private String emergencyContact;
    private String emergencyContactName;
    private String emergencyContactRelation;
    private String detectedLocation;
    private String bio;
    private String skills;
    private String notificationPrefs;
    // Suspension metadata: "durationDays|reason|issuedAt" (empty when not suspended) — from origin/main
    private String suspensionMeta = "";

    public Volunteer(String userId, String fullName, String email, String passwordHash,
                     String accountStatus, String phone, String icNumber, String birthdate,
                     String ageBracket, String tshirtSize, String interests, String preferredHub,
                     int travelRadiusKm, String availability, String dietaryPref, String allergies,
                     String dietaryNotes, int synergyScore, int strikeCount, int totalHours,
                     boolean onboardingComplete, String bookmarks, String badgeTitle, int reliabilityPercent) {
        this(userId, fullName, email, passwordHash, accountStatus, phone, icNumber, birthdate,
                ageBracket, tshirtSize, interests, preferredHub, travelRadiusKm, availability,
                dietaryPref, allergies, dietaryNotes, synergyScore, strikeCount, totalHours,
                onboardingComplete, bookmarks, badgeTitle, reliabilityPercent,
                "", "", "", "recs=true,confirm=true,waitlist=true,pdpa=true");
    }

    public Volunteer(String userId, String fullName, String email, String passwordHash,
                     String accountStatus, String phone, String icNumber, String birthdate,
                     String ageBracket, String tshirtSize, String interests, String preferredHub,
                     int travelRadiusKm, String availability, String dietaryPref, String allergies,
                     String dietaryNotes, int synergyScore, int strikeCount, int totalHours,
                     boolean onboardingComplete, String bookmarks, String badgeTitle, int reliabilityPercent,
                     String emergencyContact, String bio, String skills, String notificationPrefs) {
        super(userId, "VOLUNTEER", fullName, email, passwordHash, accountStatus, phone);
        this.icNumber = icNumber;
        this.birthdate = birthdate;
        this.ageBracket = ageBracket;
        this.tshirtSize = tshirtSize;
        this.interests = interests;
        this.preferredHub = preferredHub;
        this.travelRadiusKm = travelRadiusKm;
        this.availability = availability;
        this.dietaryPref = dietaryPref;
        this.allergies = allergies;
        this.dietaryNotes = dietaryNotes;
        this.synergyScore = synergyScore;
        this.strikeCount = strikeCount;
        this.totalHours = totalHours;
        this.onboardingComplete = onboardingComplete;
        this.bookmarks = bookmarks;
        this.badgeTitle = badgeTitle;
        this.reliabilityPercent = reliabilityPercent;
        this.emergencyContact = emergencyContact == null ? "" : emergencyContact;
        this.emergencyContactName = "";
        this.emergencyContactRelation = "";
        this.detectedLocation = "";
        this.bio = bio == null ? "" : bio;
        this.skills = skills == null ? "" : skills;
        this.notificationPrefs = (notificationPrefs == null || notificationPrefs.isEmpty())
                ? "recs=true,confirm=true,waitlist=true,pdpa=true"
                : notificationPrefs;
    }

    @Override
    public String getDashboardRoute() {
        if ("SUSPENDED".equalsIgnoreCase(accountStatus)) {
            return "/member2-account/suspended.html";
        }
        if (!onboardingComplete) {
            return "/member2-account/onboarding.html";
        }
        return "/member2-account/dashboard.html";
    }

    @Override
    public String getDisplayBadge() {
        if (badgeTitle != null && !badgeTitle.isEmpty()) {
            return badgeTitle;
        }
        return totalHours >= 40 ? "Gold Volunteer" : "Active Volunteer";
    }

    public boolean hasBookmark(String programmeId) {
        if (bookmarks == null || bookmarks.isEmpty() || programmeId == null) return false;
        String[] ids = bookmarks.split(",");
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].trim().equals(programmeId.trim())) return true;
        }
        return false;
    }

    public void toggleBookmark(String programmeId) {
        if (programmeId == null || programmeId.trim().isEmpty()) return;
        String target = programmeId.trim();
        if (bookmarks == null || bookmarks.trim().isEmpty()) {
            bookmarks = target;
            return;
        }
        String[] ids = bookmarks.split(",");
        StringBuilder sb = new StringBuilder();
        boolean removed = false;
        for (int i = 0; i < ids.length; i++) {
            String cur = ids[i].trim();
            if (cur.isEmpty()) continue;
            if (cur.equals(target)) {
                removed = true;
            } else {
                if (sb.length() > 0) sb.append(",");
                sb.append(cur);
            }
        }
        if (!removed) {
            if (sb.length() > 0) sb.append(",");
            sb.append(target);
        }
        bookmarks = sb.toString();
    }

    @Override
    public String toPipeString() {
        return String.join("|",
                JsonHelper.sanitizePipe(userId),
                "VOLUNTEER",
                JsonHelper.sanitizePipe(fullName),
                JsonHelper.sanitizePipe(email),
                JsonHelper.sanitizePipe(passwordHash),
                JsonHelper.sanitizePipe(accountStatus),
                JsonHelper.sanitizePipe(phone),
                JsonHelper.sanitizePipe(icNumber),
                JsonHelper.sanitizePipe(birthdate),
                JsonHelper.sanitizePipe(ageBracket),
                JsonHelper.sanitizePipe(tshirtSize),
                JsonHelper.sanitizePipe(interests),
                JsonHelper.sanitizePipe(preferredHub),
                String.valueOf(travelRadiusKm),
                JsonHelper.sanitizePipe(availability),
                JsonHelper.sanitizePipe(dietaryPref),
                JsonHelper.sanitizePipe(allergies),
                JsonHelper.sanitizePipe(dietaryNotes),
                String.valueOf(synergyScore),
                String.valueOf(strikeCount),
                String.valueOf(totalHours),
                String.valueOf(onboardingComplete),
                JsonHelper.sanitizePipe(bookmarks),
                JsonHelper.sanitizePipe(badgeTitle),
                String.valueOf(reliabilityPercent),
                JsonHelper.sanitizePipe(emergencyContact),
                JsonHelper.sanitizePipe(emergencyContactName),
                JsonHelper.sanitizePipe(emergencyContactRelation),
                JsonHelper.sanitizePipe(detectedLocation),
                JsonHelper.sanitizePipe(bio),
                JsonHelper.sanitizePipe(skills),
                JsonHelper.sanitizePipe(notificationPrefs),
                JsonHelper.sanitizePipe(suspensionMeta)
        );
    }

    @Override
    public String toJson() {
        return "{"
                + "\"userId\":" + JsonHelper.jsonStr(userId) + ","
                + "\"role\":" + JsonHelper.jsonStr(role) + ","
                + "\"fullName\":" + JsonHelper.jsonStr(fullName) + ","
                + "\"email\":" + JsonHelper.jsonStr(email) + ","
                + "\"accountStatus\":" + JsonHelper.jsonStr(accountStatus) + ","
                + "\"phone\":" + JsonHelper.jsonStr(phone) + ","
                + "\"icNumber\":" + JsonHelper.jsonStr(icNumber) + ","
                + "\"birthdate\":" + JsonHelper.jsonStr(birthdate) + ","
                + "\"ageBracket\":" + JsonHelper.jsonStr(ageBracket) + ","
                + "\"tshirtSize\":" + JsonHelper.jsonStr(tshirtSize) + ","
                + "\"interests\":" + JsonHelper.jsonStr(interests) + ","
                + "\"preferredHub\":" + JsonHelper.jsonStr(preferredHub) + ","
                + "\"travelRadiusKm\":" + travelRadiusKm + ","
                + "\"availability\":" + JsonHelper.jsonStr(availability) + ","
                + "\"dietaryPref\":" + JsonHelper.jsonStr(dietaryPref) + ","
                + "\"allergies\":" + JsonHelper.jsonStr(allergies) + ","
                + "\"dietaryNotes\":" + JsonHelper.jsonStr(dietaryNotes) + ","
                + "\"synergyScore\":" + synergyScore + ","
                + "\"strikeCount\":" + strikeCount + ","
                + "\"totalHours\":" + totalHours + ","
                + "\"onboardingComplete\":" + onboardingComplete + ","
                + "\"bookmarks\":" + JsonHelper.stringArrayToJson(bookmarks) + ","
                + "\"badgeTitle\":" + JsonHelper.jsonStr(getDisplayBadge()) + ","
                + "\"reliabilityPercent\":" + reliabilityPercent + ","
                + "\"emergencyContact\":" + JsonHelper.jsonStr(emergencyContact) + ","
                + "\"emergencyContactName\":" + JsonHelper.jsonStr(emergencyContactName) + ","
                + "\"emergencyContactRelation\":" + JsonHelper.jsonStr(emergencyContactRelation) + ","
                + "\"detectedLocation\":" + JsonHelper.jsonStr(detectedLocation) + ","
                + "\"bio\":" + JsonHelper.jsonStr(bio) + ","
                + "\"skills\":" + JsonHelper.jsonStr(skills) + ","
                + "\"notificationPrefs\":" + JsonHelper.jsonStr(notificationPrefs) + ","
                + "\"suspensionDays\":" + getSanctionDays() + ","
                + "\"suspensionReason\":" + JsonHelper.jsonStr(getSanctionReason()) + ","
                + "\"suspensionIssuedAt\":" + JsonHelper.jsonStr(getSanctionIssuedAt()) + ","
                + "\"dashboardRoute\":" + JsonHelper.jsonStr(getDashboardRoute())
                + "}";
    }

    public String getSuspensionMeta() { return suspensionMeta; }
    public void setSuspensionMeta(String meta) { this.suspensionMeta = meta == null ? "" : meta; }

    public int getSanctionDays() {
        if (suspensionMeta == null || suspensionMeta.isEmpty()) return 0;
        int idx = suspensionMeta.indexOf('|');
        try { return Integer.parseInt(suspensionMeta.substring(0, idx < 0 ? suspensionMeta.length() : idx)); }
        catch (NumberFormatException e) { return 0; }
    }

    public String getSanctionReason() {
        if (suspensionMeta == null) return "";
        int first = suspensionMeta.indexOf('|');
        if (first < 0) return "";
        int second = suspensionMeta.indexOf('|', first + 1);
        return second < 0 ? suspensionMeta.substring(first + 1) : suspensionMeta.substring(first + 1, second);
    }

    public String getSanctionIssuedAt() {
        if (suspensionMeta == null) return "";
        int first = suspensionMeta.indexOf('|');
        if (first < 0) return "";
        int second = suspensionMeta.indexOf('|', first + 1);
        return second < 0 ? "" : suspensionMeta.substring(second + 1);
    }

    public String getIcNumber() { return icNumber; }
    public void setIcNumber(String icNumber) { this.icNumber = icNumber; }
    public String getBirthdate() { return birthdate; }
    public void setBirthdate(String birthdate) { this.birthdate = birthdate; }
    public String getAgeBracket() { return ageBracket; }
    public void setAgeBracket(String ageBracket) { this.ageBracket = ageBracket; }
    public String getTshirtSize() { return tshirtSize; }
    public void setTshirtSize(String tshirtSize) { this.tshirtSize = tshirtSize; }
    public String getInterests() { return interests; }
    public void setInterests(String interests) { this.interests = interests; }
    public String getPreferredHub() { return preferredHub; }
    public void setPreferredHub(String preferredHub) { this.preferredHub = preferredHub; }
    public int getTravelRadiusKm() { return travelRadiusKm; }
    public void setTravelRadiusKm(int travelRadiusKm) { this.travelRadiusKm = travelRadiusKm; }
    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = availability; }
    public String getDietaryPref() { return dietaryPref; }
    public void setDietaryPref(String dietaryPref) { this.dietaryPref = dietaryPref; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public String getDietaryNotes() { return dietaryNotes; }
    public void setDietaryNotes(String dietaryNotes) { this.dietaryNotes = dietaryNotes; }
    public int getSynergyScore() { return synergyScore; }
    public void setSynergyScore(int synergyScore) { this.synergyScore = synergyScore; }
    public int getStrikeCount() { return strikeCount; }
    public void setStrikeCount(int strikeCount) { this.strikeCount = strikeCount; }
    public int getTotalHours() { return totalHours; }
    public void setTotalHours(int totalHours) { this.totalHours = totalHours; }
    public boolean isOnboardingComplete() { return onboardingComplete; }
    public void setOnboardingComplete(boolean onboardingComplete) { this.onboardingComplete = onboardingComplete; }
    public String getBookmarks() { return bookmarks; }
    public void setBookmarks(String bookmarks) { this.bookmarks = bookmarks; }
    public String getBadgeTitle() { return badgeTitle; }
    public void setBadgeTitle(String badgeTitle) { this.badgeTitle = badgeTitle; }
    public int getReliabilityPercent() { return reliabilityPercent; }
    public void setReliabilityPercent(int reliabilityPercent) { this.reliabilityPercent = reliabilityPercent; }
    public String getEmergencyContact() { return emergencyContact; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact == null ? "" : emergencyContact; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName == null ? "" : emergencyContactName; }
    public String getEmergencyContactRelation() { return emergencyContactRelation; }
    public void setEmergencyContactRelation(String emergencyContactRelation) { this.emergencyContactRelation = emergencyContactRelation == null ? "" : emergencyContactRelation; }
    public String getDetectedLocation() { return detectedLocation; }
    public void setDetectedLocation(String detectedLocation) { this.detectedLocation = detectedLocation == null ? "" : detectedLocation; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio == null ? "" : bio; }
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills == null ? "" : skills; }
    public String getNotificationPrefs() { return notificationPrefs; }
    public void setNotificationPrefs(String notificationPrefs) { this.notificationPrefs = notificationPrefs == null ? "" : notificationPrefs; }
}
