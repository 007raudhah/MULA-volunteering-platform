package services;

import core.FileManager;
import exceptions.DataPersistenceException;
import exceptions.InvalidCredentialsException;
import models.*;

/**
 * Member 2 (Raudhah): Volunteer Auth (.edu.my), 5-Step Onboarding State Machine,
 * IC Birthdate Calculation, Expressive Profile & Settings, and 3-Strike Governance/Appeals.
 */
public class UserAndGovernanceService {

    private final FileManager fm;

    public UserAndGovernanceService(FileManager fm) {
        this.fm = fm;
    }

    public User login(String email, String password) throws InvalidCredentialsException {
        User u = fm.findUserByEmail(email);
        if (u == null || !u.getPasswordHash().equals(password)) {
            throw new InvalidCredentialsException("Invalid email or password. Please check your credentials.");
        }
        fm.addAuditLog(u.getFullName(), "USER_LOGIN", u.getUserId(), "Role=" + u.getRole() + ", Status=" + u.getAccountStatus());
        return u;
    }

    public synchronized Volunteer registerVolunteerAccount(String fullName, String email, String phone, String password)
            throws InvalidCredentialsException, DataPersistenceException {
        if (email == null || !email.trim().toLowerCase().contains(".edu.my")) {
            throw new InvalidCredentialsException("Volunteer sign-up requires a valid Malaysian university .edu.my email address.");
        }
        if (fm.findUserByEmail(email) != null) {
            throw new InvalidCredentialsException("An account with this .edu.my email already exists.");
        }
        if (password == null || password.length() < 6) {
            throw new InvalidCredentialsException("Password must be at least 6 characters long.");
        }
        if (fm.userCount >= FileManager.MAX_USERS) {
            throw new DataPersistenceException("Maximum user capacity reached.");
        }

        String userId = "VOL-" + (1001 + fm.userCount);
        Volunteer v = new Volunteer(
                userId, fullName.trim(), email.trim(), password, "ACTIVE",
                phone == null ? "" : phone.trim(),
                "", "", "Undergraduate (18-24)", "M",
                "Conservation", "Kuala Lumpur", 20, "Sat-Morning,Flexible",
                "Halal", "None", "", 85, 0, 0, false, "", "New Volunteer", 100
        );
        fm.users[fm.userCount++] = v;
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "VOLUNTEER_SIGNUP", v.getUserId(), "Registered with " + v.getEmail());
        return v;
    }

    public synchronized boolean resetPassword(String email, String newPassword) throws DataPersistenceException {
        User u = fm.findUserByEmail(email);
        if (u == null || newPassword == null || newPassword.length() < 6) {
            return false;
        }
        u.setPasswordHash(newPassword);
        fm.saveUsers();
        fm.addAuditLog(u.getFullName(), "PASSWORD_RESET", u.getUserId(), "Password updated via recovery portal");
        return true;
    }

    public synchronized Volunteer saveOnboarding(String userId, String fullName, String phone, String icNumber,
                                               String tshirtSize, String interests, String preferredHub,
                                               int travelRadiusKm, String availability, String dietaryPref,
                                               String allergies, String dietaryNotes)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;

        if (fullName != null && !fullName.trim().isEmpty()) v.setFullName(fullName.trim());
        if (phone != null && !phone.trim().isEmpty()) v.setPhone(phone.trim());
        if (icNumber != null && !icNumber.trim().isEmpty()) {
            v.setIcNumber(icNumber.trim());
            String[] icMeta = parseMalaysianIc(icNumber.trim());
            v.setBirthdate(icMeta[0]);
            v.setAgeBracket(icMeta[1]);
        }
        if (tshirtSize != null && !tshirtSize.trim().isEmpty()) v.setTshirtSize(tshirtSize.trim());
        if (interests != null && !interests.trim().isEmpty()) v.setInterests(interests.trim());
        if (preferredHub != null && !preferredHub.trim().isEmpty()) v.setPreferredHub(preferredHub.trim());
        if (travelRadiusKm > 0) v.setTravelRadiusKm(travelRadiusKm);
        if (availability != null && !availability.trim().isEmpty()) v.setAvailability(availability.trim());
        if (dietaryPref != null && !dietaryPref.trim().isEmpty()) v.setDietaryPref(dietaryPref.trim());
        if (allergies != null) v.setAllergies(allergies.trim().isEmpty() ? "None" : allergies.trim());
        if (dietaryNotes != null) v.setDietaryNotes(dietaryNotes.trim());

        v.setOnboardingComplete(true);
        v.setSynergyScore(Math.min(98, 86 + (v.getInterests().split(",").length * 3)));
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "ONBOARDING_COMPLETED", v.getUserId(),
                "Hub=" + v.getPreferredHub() + ", Shirt=" + v.getTshirtSize() + ", Diet=" + v.getDietaryPref());
        return v;
    }

    public String[] parseMalaysianIc(String ic) {
        String digits = ic.replaceAll("[^0-9]", "");
        if (digits.length() < 6) {
            return new String[]{"2004-01-01", "Undergraduate (18-24)"};
        }
        int yy = Integer.parseInt(digits.substring(0, 2));
        String mm = digits.substring(2, 4);
        String dd = digits.substring(4, 6);
        int year = (yy <= 26) ? (2000 + yy) : (1900 + yy);
        int age = 2026 - year;
        String bracket = age <= 20 ? "Youth (18-20)" : (age <= 24 ? "Undergraduate (21-24)" : "Young Professional (25+)");
        return new String[]{year + "-" + mm + "-" + dd, bracket};
    }

    public synchronized Volunteer updateSettings(String userId, String fullName, String phone, String preferredHub,
                                               String tshirtSize, String dietaryPref, String allergies, String dietaryNotes,
                                               String interests)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;
        if (fullName != null && !fullName.trim().isEmpty()) v.setFullName(fullName.trim());
        if (phone != null && !phone.trim().isEmpty()) v.setPhone(phone.trim());
        if (preferredHub != null && !preferredHub.trim().isEmpty()) v.setPreferredHub(preferredHub.trim());
        if (tshirtSize != null && !tshirtSize.trim().isEmpty()) v.setTshirtSize(tshirtSize.trim());
        if (dietaryPref != null && !dietaryPref.trim().isEmpty()) v.setDietaryPref(dietaryPref.trim());
        if (allergies != null) v.setAllergies(allergies.trim());
        if (dietaryNotes != null) v.setDietaryNotes(dietaryNotes.trim());
        if (interests != null && !interests.trim().isEmpty()) v.setInterests(interests.trim());
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "SETTINGS_UPDATED", v.getUserId(), "Updated profile & logistics pack");
        return v;
    }

    public String getFlaggedVolunteersJson() {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.userCount; i++) {
            if (fm.users[i] instanceof Volunteer) {
                Volunteer v = (Volunteer) fm.users[i];
                if (v.getStrikeCount() > 0 || "FLAGGED".equalsIgnoreCase(v.getAccountStatus())
                        || "SUSPENDED".equalsIgnoreCase(v.getAccountStatus())) {
                    if (count > 0) sb.append(",");
                    Appeal latestAppeal = findLatestAppealForUser(v.getUserId());
                    sb.append("{")
                      .append("\"volunteer\":").append(v.toJson()).append(",")
                      .append("\"appeal\":").append(latestAppeal != null ? latestAppeal.toJson() : "null")
                      .append("}");
                    count++;
                }
            }
        }
        sb.append("]");
        return sb.toString();
    }

    public String getAppealsJson(String userId) {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.appealCount; i++) {
            Appeal a = fm.appeals[i];
            if (userId == null || userId.isEmpty() || a.getUserId().equalsIgnoreCase(userId)) {
                if (count > 0) sb.append(",");
                sb.append(a.toJson());
                count++;
            }
        }
        sb.append("]");
        return sb.toString();
    }

    public synchronized Appeal submitAppeal(String userId, String reason, String evidenceNote)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer) || fm.appealCount >= FileManager.MAX_APPEALS) return null;
        Volunteer v = (Volunteer) u;
        String appealId = "APL-" + (8001 + fm.appealCount);
        Appeal appeal = new Appeal(
                appealId, v.getUserId(), v.getFullName(), v.getEmail(),
                v.getStrikeCount(), reason, evidenceNote, "PENDING",
                "Submitted for Admin Review", FileManager.nowIso(), ""
        );
        fm.appeals[fm.appealCount++] = appeal;
        fm.saveAppeals();
        fm.addAuditLog(v.getFullName(), "APPEAL_SUBMITTED", appealId, "Reason: " + reason);
        return appeal;
    }

    public synchronized String resolveGovernanceCase(String userId, String decision, String adminNote, String adminName)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return "";
        Volunteer v = (Volunteer) u;

        if ("SUSPEND_5_MONTHS".equalsIgnoreCase(decision)) {
            v.setAccountStatus("SUSPENDED");
        } else if ("DISMISS_FLAG".equalsIgnoreCase(decision)) {
            v.setAccountStatus("ACTIVE");
            v.setStrikeCount(0);
            v.setReliabilityPercent(Math.max(85, v.getReliabilityPercent()));
        }

        Appeal latest = findLatestAppealForUser(userId);
        if (latest != null) {
            latest.setStatus("SUSPEND_5_MONTHS".equalsIgnoreCase(decision) ? "UPHELD_SUSPENSION" : "FLAG_DISMISSED");
            latest.setAdminNote(adminNote);
            latest.setResolvedAt(FileManager.nowIso());
            fm.saveAppeals();
        }
        fm.saveUsers();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "GOVERNANCE_" + decision.toUpperCase(), v.getUserId(), adminNote);

        return "{"
                + "\"volunteer\":" + v.toJson() + ","
                + "\"appeal\":" + (latest != null ? latest.toJson() : "null")
                + "}";
    }

    private Appeal findLatestAppealForUser(String userId) {
        for (int i = fm.appealCount - 1; i >= 0; i--) {
            if (fm.appeals[i].getUserId().equalsIgnoreCase(userId)) {
                return fm.appeals[i];
            }
        }
        return null;
    }
}
