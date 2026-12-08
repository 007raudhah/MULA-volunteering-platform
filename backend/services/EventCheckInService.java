package services;

import core.FileManager;
import exceptions.DataPersistenceException;
import models.*;

/**
 * Passwordless One-Time Event Scanner Link & Backend Attendance Validation.
 * One-time scanner URLs, the strict 6-state check-in validation chain,
 * and post-event no-show tallying wired into the 3-strike governance system.
 */
public class EventCheckInService {

    private final FileManager fm;
    private final AdminSessionService checkInAdminSessions;
    private final NgoSessionService checkInNgoSessions;

    public EventCheckInService(FileManager fm, AdminSessionService adminSessionService, NgoSessionService ngoSessionService) {
        this.fm = fm;
        this.checkInAdminSessions = adminSessionService;
        this.checkInNgoSessions = ngoSessionService;
    }

    /**
     * Authorises a privileged check-in management action (scanner-link generation,
     * event close) against the SERVER-SIDE admin session store — frontend-supplied
     * role/sessionUserId values are never trusted.
     *  - Verified admin session (HttpOnly cookie) → full access;
     *  - NGO portal session (otpVerified) → only programmes owned by that NGO;
     *  - volunteers/unauthenticated → denied.
     * Returns null when authorised; otherwise a friendly denial message.
     */
    public String authoriseCheckInManagement(String programmeId, String adminSessionId, String ngoSessionId) {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) {
            return "Programme not found.";
        }
        // 1) Verified admin session (cookie id resolved against the trusted store)
        if (adminSessionId != null && !adminSessionId.trim().isEmpty()) {
            Admin admin = checkInAdminSessions.resolveAdmin(adminSessionId.trim());
            if (admin != null) {
                return null;
            }
        }
        // 2) Verified NGO portal session (cookie) — ownership: own programmes only
        if (ngoSessionId != null && !ngoSessionId.trim().isEmpty()) {
            NGO ngo = checkInNgoSessions.validate(ngoSessionId.trim());
            if (ngo != null) {
                if (!ngo.getNgoId().equalsIgnoreCase(p.getNgoId())) {
                    return "This programme belongs to a different organisation — access denied.";
                }
                return null;
            }
        }
        return "Authentication required — sign in as an admin (2FA) or the owning NGO liaison to manage event check-ins.";
    }

    /**
     * Generates a fresh 10-character alphanumeric eventKey, activates the scanner,
     * and persists to programmes.txt. Invalidates any previously issued link.
     */
    public synchronized String generateScannerLink(String programmeId, String adminName)
            throws DataPersistenceException {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return "";
        String eventKey = generateEventKey();
        p.setEventKey(eventKey);
        p.setScannerActive(true);
        fm.saveProgrammes();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "SCANNER_LINK_GENERATED", p.getProgrammeId(),
                "One-time check-in scanner activated for " + p.getTitle());
        return buildLinkJson(p, eventKey);
    }

    /**
     * Validates a one-time scanner link before the camera is enabled on checkin.html.
     * Returns empty string when the link is invalid/expired (caller sends HTTP 403).
     */
    public synchronized String verifyScannerLink(String programmeId, String eventKey) {
        Programme p = validateLink(programmeId, eventKey);
        if (p == null) return "";

        int checkedIn = countCheckedIn(p.getProgrammeId());
        return "{"
                + "\"valid\":true,"
                + "\"programme\":{"
                + "\"programmeId\":" + JsonHelper.jsonStr(p.getProgrammeId()) + ","
                + "\"title\":" + JsonHelper.jsonStr(p.getTitle()) + ","
                + "\"date\":" + JsonHelper.jsonStr(p.getDate()) + ","
                + "\"timeRange\":" + JsonHelper.jsonStr(p.getTimeRange()) + ","
                + "\"venue\":" + JsonHelper.jsonStr(p.getVenue()) + ","
                + "\"quota\":" + p.getQuota()
                + "},"
                + "\"checkedInCount\":" + checkedIn
                + "}";
    }

    /**
     * Strict 6-state validation chain for POST /api/checkin:
     * link validation -> token lookup -> programme match -> status checks ->
     * duplicate prevention -> valid check-in + attendance.txt append.
     * Returns empty string when the link itself is invalid (caller sends HTTP 403).
     */
    public synchronized String processQrCheckIn(String programmeId, String eventKey, String qrToken)
            throws DataPersistenceException {
        Programme p = validateLink(programmeId, eventKey);
        if (p == null) return "";

        String token = qrToken == null ? "" : qrToken.trim();

        // State 2: QR Token Lookup
        Registration reg = fm.findRegistrationByToken(token);
        if (reg == null) {
            return resultJson("INVALID_QR", "error", "Invalid QR Code", "");
        }
        // State 3: Programme Match
        if (!reg.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())) {
            return resultJson("WRONG_EVENT", "warning",
                    "Invalid Programme Registration — this pass belongs to '" + reg.getProgrammeTitle() + "'", "");
        }
        // State 4: Registration Status Checks
        if ("CANCELLED".equalsIgnoreCase(reg.getStatus())) {
            return resultJson("CANCELLED", "error", "Registration Cancelled", "");
        }
        if ("WAITLISTED".equalsIgnoreCase(reg.getStatus())) {
            return resultJson("WAITLISTED", "warning", "Not Eligible for Check-in", "");
        }
        // State 5: Duplicate Scan Prevention (no duplicate attendance record)
        if ("CHECKED_IN".equalsIgnoreCase(reg.getStatus())
                || fm.findCheckedInAttendance(reg.getRegId()) != null) {
            return resultJson("ALREADY_CHECKED_IN", "warning", "Already Checked In", reg.getUserName());
        }

        // State 6: Valid Check-In
        reg.setStatus("CHECKED_IN");
        if (fm.attendanceCount < FileManager.MAX_ATTENDANCE) {
            AttendanceRecord rec = new AttendanceRecord(
                    "ATT-" + (7001 + fm.attendanceCount),
                    reg.getRegId(),
                    reg.getUserId(),
                    p.getProgrammeId(),
                    token,
                    "VALID_CHECK_IN",
                    "Event Scanner Link (checkin.html)",
                    FileManager.nowIso()
            );
            fm.attendanceRecords[fm.attendanceCount++] = rec;
            fm.saveAttendance();
        }
        fm.saveRegistrations();
        fm.addAuditLog(reg.getUserName(), "EVENT_CHECK_IN", p.getProgrammeId(),
                "QR pass validated at " + p.getTitle() + " (" + token + ")");

        return resultJson("SUCCESS", "success", "Check-in Successful", reg.getUserName());
    }

    /**
     * Closes the event: deactivates the scanner (eventKey = EXPIRED) and tallies
     * every CONFIRMED volunteer still NOT_CHECKED_IN as an unexcused absence,
     * incrementing strike counters in users.txt (>= 3 flags the volunteer).
     */
    public synchronized String closeEventAndTallyAbsences(String programmeId, String adminName)
            throws DataPersistenceException {
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return "";
        p.setScannerActive(false);
        p.setEventKey("EXPIRED");
        fm.saveProgrammes();

        int absentCount = 0;
        StringBuilder flaggedNames = new StringBuilder("[");
        int flaggedIdx = 0;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (!r.getProgrammeId().equalsIgnoreCase(p.getProgrammeId())) continue;
            if ("CANCELLED".equalsIgnoreCase(r.getStatus()) || "WAITLISTED".equalsIgnoreCase(r.getStatus())) continue;
            if ("CHECKED_IN".equalsIgnoreCase(r.getStatus())) continue;

            User u = fm.findUserById(r.getUserId());
            if (u instanceof Volunteer) {
                Volunteer vol = (Volunteer) u;
                vol.setStrikeCount(vol.getStrikeCount() + 1);
                if (vol.getStrikeCount() >= 3 && !"SUSPENDED".equalsIgnoreCase(vol.getAccountStatus())) {
                    vol.setAccountStatus("FLAGGED");
                    if (flaggedIdx > 0) flaggedNames.append(",");
                    flaggedNames.append(JsonHelper.jsonStr(vol.getFullName()));
                    flaggedIdx++;
                }
            }
            r.setStatus("NOT_CHECKED_IN");
            fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                    "ABSENCE_TALLIED", p.getProgrammeId(),
                    r.getUserName() + " marked unexcused absence (no QR scan)");
            absentCount++;
        }
        flaggedNames.append("]");
        fm.saveRegistrations();
        fm.saveUsers();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "EVENT_CLOSED", p.getProgrammeId(),
                "Scanner deactivated — " + absentCount + " no-show(s) tallied");

        return "{"
                + "\"status\":\"CLOSED\","
                + "\"checkedInCount\":" + countCheckedIn(p.getProgrammeId()) + ","
                + "\"absentCount\":" + absentCount + ","
                + "\"flaggedVolunteers\":" + flaggedNames.toString() + ","
                + "\"message\":" + JsonHelper.jsonStr("Event closed — no-show strikes recorded in users.txt")
                + "}";
    }

    private Programme validateLink(String programmeId, String eventKey) {
        if (programmeId == null || programmeId.isEmpty() || eventKey == null || eventKey.isEmpty()) return null;
        Programme p = fm.findProgrammeById(programmeId);
        if (p == null) return null;
        if (!p.isScannerActive()) return null;
        if (!p.getEventKey().equalsIgnoreCase(eventKey.trim())) return null;
        return p;
    }

    private int countCheckedIn(String programmeId) {
        int count = 0;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getProgrammeId().equalsIgnoreCase(programmeId) && "CHECKED_IN".equalsIgnoreCase(r.getStatus())) {
                count++;
            }
        }
        return count;
    }

    private String generateEventKey() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(alphabet.charAt((int) (Math.random() * alphabet.length())));
        }
        return sb.toString();
    }

    private String resultJson(String status, String severity, String message, String volunteerName) {
        return "{"
                + "\"status\":" + JsonHelper.jsonStr(status) + ","
                + "\"severity\":" + JsonHelper.jsonStr(severity) + ","
                + "\"volunteerName\":" + JsonHelper.jsonStr(volunteerName) + ","
                + "\"message\":" + JsonHelper.jsonStr(message)
                + "}";
    }

    private String buildLinkJson(Programme p, String eventKey) {
        return "{"
                + "\"status\":\"ACTIVE\","
                + "\"programmeId\":" + JsonHelper.jsonStr(p.getProgrammeId()) + ","
                + "\"eventKey\":" + JsonHelper.jsonStr(eventKey) + ","
                + "\"scannerUrl\":" + JsonHelper.jsonStr("http://localhost:8080/checkin.html?progId="
                        + p.getProgrammeId() + "&eventKey=" + eventKey) + ","
                + "\"isScannerActive\":true,"
                + "\"message\":" + JsonHelper.jsonStr("Scanner link generated and embedded in preparation email")
                + "}";
    }
}
