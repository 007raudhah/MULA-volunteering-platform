package core;

import exceptions.DataPersistenceException;
import models.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Pure Java FOP File I/O & in-memory plain-array store.
 * Uses fixed-capacity arrays with integer counters (no Java Collections).
 */
public class FileManager {

    public static final int MAX_USERS = 300;
    public static final int MAX_NGOS = 150;
    public static final int MAX_PROGRAMMES = 250;
    public static final int MAX_REGISTRATIONS = 600;
    public static final int MAX_FEEDBACK = 600;
    public static final int MAX_ATTENDANCE = 600;
    public static final int MAX_PROPOSALS = 250;
    public static final int MAX_APPEALS = 150;
    public static final int MAX_AUDIT_LOGS = 800;
    public static final int MAX_OTPS = 100;
    public static final int MAX_LOCATIONS = 400;

    private final String dataDir;

    public User[] users = new User[MAX_USERS];
    public int userCount = 0;

    public NGO[] ngos = new NGO[MAX_NGOS];
    public int ngoCount = 0;

    public Programme[] programmes = new Programme[MAX_PROGRAMMES];
    public int programmeCount = 0;

    public Registration[] registrations = new Registration[MAX_REGISTRATIONS];
    public int registrationCount = 0;

    public Feedback[] feedbacks = new Feedback[MAX_FEEDBACK];
    public int feedbackCount = 0;

    public AttendanceRecord[] attendanceRecords = new AttendanceRecord[MAX_ATTENDANCE];
    public int attendanceCount = 0;

    public Proposal[] proposals = new Proposal[MAX_PROPOSALS];
    public int proposalCount = 0;

    public Appeal[] appeals = new Appeal[MAX_APPEALS];
    public int appealCount = 0;

    public AuditLog[] auditLogs = new AuditLog[MAX_AUDIT_LOGS];
    public int auditLogCount = 0;

    // Plain-array OTP storage for zero-password NGO verification
    public String[] otpNgoIds = new String[MAX_OTPS];
    public String[] otpCodes = new String[MAX_OTPS];
    public long[] otpExpiresAt = new long[MAX_OTPS];
    public int otpCount = 0;

    // Plain-array Malaysia location dataset (name|state|type) for nationwide onboarding search
    public String[] locationNames = new String[MAX_LOCATIONS];
    public String[] locationStates = new String[MAX_LOCATIONS];
    public String[] locationTypes = new String[MAX_LOCATIONS];
    public int locationCount = 0;

    public FileManager() {
        File direct = new File("data");
        if (direct.exists() && direct.isDirectory()) {
            this.dataDir = "data";
        } else {
            this.dataDir = "../data";
        }
    }

    public synchronized void loadAllData() throws DataPersistenceException {
        userCount = 0;
        ngoCount = 0;
        programmeCount = 0;
        registrationCount = 0;
        feedbackCount = 0;
        attendanceCount = 0;
        proposalCount = 0;
        appealCount = 0;
        auditLogCount = 0;

        loadUsers();
        loadLocations();
        loadNgos();
        loadProgrammes();
        loadRegistrations();
        loadFeedback();
        loadAttendance();
        loadProposals();
        loadAppeals();
        loadAuditLogs();
    }

    public synchronized void saveAllData() throws DataPersistenceException {
        saveUsers();
        saveNgos();
        saveProgrammes();
        saveRegistrations();
        saveFeedback();
        saveAttendance();
        saveProposals();
        saveAppeals();
        saveAuditLogs();
    }

    private File resolveFile(String name) throws DataPersistenceException {
        File dir = new File(dataDir);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new DataPersistenceException("Unable to create data directory: " + dataDir);
        }
        return new File(dir, name);
    }

    private void loadUsers() throws DataPersistenceException {
        File file = resolveFile("users.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                // Merged 33-column schema: cols 1-32 as member2 (emergency contact,
                // detectedLocation, bio, skills, notificationPrefs) + col 33 = suspensionMeta
                String[] f = JsonHelper.splitPipe(line, 33);
                if (userCount >= MAX_USERS) break;
                if ("ADMIN".equalsIgnoreCase(f[1])) {
                    users[userCount++] = new Admin(
                            f[0], f[2], f[3], f[4], f[5], f[6],
                            f[23].isEmpty() ? "Super Admin" : f[23],
                            f[24].isEmpty() ? "123456" : f[24],
                            f[11].isEmpty() ? "Operations,Safety" : f[11]
                    );
                } else {
                    Volunteer vol = new Volunteer(
                            f[0], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10],
                            f[11], f[12], JsonHelper.parseIntSafe(f[13], 20), f[14], f[15],
                            f[16], f[17], JsonHelper.parseIntSafe(f[18], 85),
                            JsonHelper.parseIntSafe(f[19], 0), JsonHelper.parseIntSafe(f[20], 0),
                            JsonHelper.parseBoolSafe(f[21], false), f[22], f[23],
                            JsonHelper.parseIntSafe(f[24], 95),
                            f[25], f[28], f[29], f[30]
                    );
                    vol.setEmergencyContactName(f[26]);
                    vol.setEmergencyContactRelation(f[27]);
                    vol.setDetectedLocation(f[28]);
                    vol.setSuspensionMeta(f[32] == null ? "" : f[32]);
                    users[userCount++] = vol;
                }
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading users.txt", e);
        }
    }

    private void loadLocations() throws DataPersistenceException {
        File file = resolveFile("locations.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 3);
                if (locationCount >= MAX_LOCATIONS) break;
                locationNames[locationCount] = f[0];
                locationStates[locationCount] = f[1];
                locationTypes[locationCount] = f[2];
                locationCount++;
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading locations.txt", e);
        }
    }

    private void loadNgos() throws DataPersistenceException {
        File file = resolveFile("ngos.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 14);
                if (ngoCount >= MAX_NGOS) break;
                NGO ngo = new NGO(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7],
                        JsonHelper.parseIntSafe(f[8], 80), f[9], f[10], f[11], f[12]
                );
                ngo.setSuspensionMeta(f[13] == null ? "" : f[13]);
                ngos[ngoCount++] = ngo;
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading ngos.txt", e);
        }
    }

    private void loadProgrammes() throws DataPersistenceException {
        File file = resolveFile("programmes.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                // Backward-compatible: legacy 20-column rows parse cleanly (eventKey/isScannerActive padded empty)
                String[] f = JsonHelper.splitPipe(line, 22);
                if (programmeCount >= MAX_PROGRAMMES) break;
                programmes[programmeCount++] = new Programme(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8],
                        JsonHelper.parseIntSafe(f[9], 30),
                        JsonHelper.parseIntSafe(f[10], 0),
                        JsonHelper.parseBoolSafe(f[11], false),
                        f[12], f[13], f[14], f[15],
                        JsonHelper.parseBoolSafe(f[16], true),
                        f[17], f[18], f[19],
                        f[20],
                        JsonHelper.parseBoolSafe(f[21], false)
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading programmes.txt", e);
        }
    }

    private void loadRegistrations() throws DataPersistenceException {
        File file = resolveFile("registrations.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 11);
                if (registrationCount >= MAX_REGISTRATIONS) break;
                registrations[registrationCount++] = new Registration(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10]
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading registrations.txt", e);
        }
    }

    private void loadFeedback() throws DataPersistenceException {
        File file = resolveFile("feedback.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 9);
                if (feedbackCount >= MAX_FEEDBACK) break;
                feedbacks[feedbackCount++] = new Feedback(
                        f[0], f[1], f[2], f[3], f[4],
                        JsonHelper.parseIntSafe(f[5], 5), f[6], f[7], f[8]
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading feedback.txt", e);
        }
    }

    private void loadAttendance() throws DataPersistenceException {
        File file = resolveFile("attendance.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 8);
                if (attendanceCount >= MAX_ATTENDANCE) break;
                attendanceRecords[attendanceCount++] = new AttendanceRecord(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading attendance.txt", e);
        }
    }

    private void loadProposals() throws DataPersistenceException {
        File file = resolveFile("proposals.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                // Backward-compatible: legacy 18-column rows; column 19 = archived flag
                String[] f = JsonHelper.splitPipe(line, 19);
                if (proposalCount >= MAX_PROPOSALS) break;
                proposals[proposalCount++] = new Proposal(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7],
                        JsonHelper.parseIntSafe(f[8], 30), f[9],
                        JsonHelper.parseIntSafe(f[10], 85), f[11], f[12], f[13],
                        f[14], f[15], f[16], f[17],
                        JsonHelper.parseBoolSafe(f[18], false)
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading proposals.txt", e);
        }
    }

    private void loadAppeals() throws DataPersistenceException {
        File file = resolveFile("appeals.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 11);
                if (appealCount >= MAX_APPEALS) break;
                appeals[appealCount++] = new Appeal(
                        f[0], f[1], f[2], f[3], JsonHelper.parseIntSafe(f[4], 3),
                        f[5], f[6], f[7], f[8], f[9], f[10]
                );
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading appeals.txt", e);
        }
    }

    private void loadAuditLogs() throws DataPersistenceException {
        File file = resolveFile("audit_logs.txt");
        if (!file.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                String[] f = JsonHelper.splitPipe(line, 6);
                if (auditLogCount >= MAX_AUDIT_LOGS) break;
                auditLogs[auditLogCount++] = new AuditLog(f[0], f[1], f[2], f[3], f[4], f[5]);
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed loading audit_logs.txt", e);
        }
    }

    public synchronized void saveUsers() throws DataPersistenceException {
        File file = resolveFile("users.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# userId|role|fullName|email|passwordHash|accountStatus|phone|icNumber|birthdate|ageBracket|tshirtSize|interests|preferredHub|travelRadiusKm|availability|dietaryPref|allergies|dietaryNotes|synergyScore|strikeCount|totalHours|onboardingComplete|bookmarks|badgeTitle|reliabilityPercent|emergencyContact|emergencyContactName|emergencyContactRelation|detectedLocation|bio|skills|notificationPrefs|suspensionMeta");
            bw.newLine();
            for (int i = 0; i < userCount; i++) {
                bw.write(users[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving users.txt", e);
        }
    }

    public synchronized void saveNgos() throws DataPersistenceException {
        File file = resolveFile("ngos.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# ngoId|name|rosNumber|liaisonName|liaisonEmail|liaisonPhone|category|status|trustScore|location|mission|documents|createdAt|suspensionMeta");
            bw.newLine();
            for (int i = 0; i < ngoCount; i++) {
                bw.write(ngos[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving ngos.txt", e);
        }
    }

    public synchronized void saveProgrammes() throws DataPersistenceException {
        File file = resolveFile("programmes.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# programmeId|ngoId|ngoName|title|category|hub|venue|date|timeRange|quota|registeredCount|isVerified|status|shuttleInfo|ageReq|certReq|providesMeals|packingList|description|departureGate|eventKey|isScannerActive");
            bw.newLine();
            for (int i = 0; i < programmeCount; i++) {
                bw.write(programmes[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving programmes.txt", e);
        }
    }

    public synchronized void saveRegistrations() throws DataPersistenceException {
        File file = resolveFile("registrations.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# regId|userId|userName|programmeId|programmeTitle|qrToken|status|registeredAt|tshirtSize|dietaryPref|allergies");
            bw.newLine();
            for (int i = 0; i < registrationCount; i++) {
                bw.write(registrations[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving registrations.txt", e);
        }
    }

    public synchronized void saveFeedback() throws DataPersistenceException {
        File file = resolveFile("feedback.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# feedbackId|userId|userName|programmeId|ngoId|rating|vibeTag|comment|submittedAt");
            bw.newLine();
            for (int i = 0; i < feedbackCount; i++) {
                bw.write(feedbacks[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving feedback.txt", e);
        }
    }

    public synchronized void saveAttendance() throws DataPersistenceException {
        File file = resolveFile("attendance.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# attendanceId|regId|userId|programmeId|qrToken|scanState|scannedBy|scannedAt");
            bw.newLine();
            for (int i = 0; i < attendanceCount; i++) {
                bw.write(attendanceRecords[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving attendance.txt", e);
        }
    }

    public synchronized void saveProposals() throws DataPersistenceException {
        File file = resolveFile("proposals.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# proposalId|ngoId|ngoName|title|category|hub|venue|eventDate|quota|status|aiRiskScore|aiRiskLevel|aiFlags|safetyPermits|volunteerDuties|logisticsSummary|submittedAt|decisionNotes|archived");
            bw.newLine();
            for (int i = 0; i < proposalCount; i++) {
                bw.write(proposals[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving proposals.txt", e);
        }
    }

    public synchronized void saveAppeals() throws DataPersistenceException {
        File file = resolveFile("appeals.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# appealId|userId|userName|email|strikeCount|reason|evidenceNote|status|adminNote|submittedAt|resolvedAt");
            bw.newLine();
            for (int i = 0; i < appealCount; i++) {
                bw.write(appeals[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving appeals.txt", e);
        }
    }

    public synchronized void saveAuditLogs() throws DataPersistenceException {
        File file = resolveFile("audit_logs.txt");
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            bw.write("# logId|actor|action|target|details|timestamp");
            bw.newLine();
            for (int i = 0; i < auditLogCount; i++) {
                bw.write(auditLogs[i].toPipeString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Failed saving audit_logs.txt", e);
        }
    }

    public synchronized void addAuditLog(String actor, String action, String target, String details) {
        if (auditLogCount >= MAX_AUDIT_LOGS) {
            for (int i = 1; i < auditLogCount; i++) {
                auditLogs[i - 1] = auditLogs[i];
            }
            auditLogCount--;
        }
        String logId = "LOG-" + (9001 + auditLogCount);
        String now = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        auditLogs[auditLogCount++] = new AuditLog(logId, actor, action, target, details, now);
        try {
            saveAuditLogs();
        } catch (DataPersistenceException ignored) {
        }
    }

    public synchronized User findUserById(String userId) {
        for (int i = 0; i < userCount; i++) {
            if (users[i].getUserId().equalsIgnoreCase(userId)) return users[i];
        }
        return null;
    }

    public synchronized User findUserByEmail(String email) {
        if (email == null) return null;
        for (int i = 0; i < userCount; i++) {
            if (users[i].getEmail().equalsIgnoreCase(email.trim())) return users[i];
        }
        return null;
    }

    public synchronized NGO findNgoById(String ngoId) {
        for (int i = 0; i < ngoCount; i++) {
            if (ngos[i].getNgoId().equalsIgnoreCase(ngoId)) return ngos[i];
        }
        return null;
    }

    /** Status-check lookup: finds an NGO application by its statutory ROS/SSM registration number. */
    public synchronized NGO findNgoByRos(String rosNumber) {
        if (rosNumber == null) return null;
        String needle = rosNumber.trim();
        if (needle.isEmpty()) return null;
        for (int i = 0; i < ngoCount; i++) {
            if (ngos[i].getRosNumber().equalsIgnoreCase(needle)) return ngos[i];
        }
        return null;
    }

    public synchronized Programme findProgrammeById(String programmeId) {
        for (int i = 0; i < programmeCount; i++) {
            if (programmes[i].getProgrammeId().equalsIgnoreCase(programmeId)) return programmes[i];
        }
        return null;
    }

    public synchronized Proposal findProposalById(String proposalId) {
        for (int i = 0; i < proposalCount; i++) {
            if (proposals[i].getProposalId().equalsIgnoreCase(proposalId)) return proposals[i];
        }
        return null;
    }

    public synchronized Registration findRegistrationById(String regId) {
        for (int i = 0; i < registrationCount; i++) {
            if (registrations[i].getRegId().equalsIgnoreCase(regId)) return registrations[i];
        }
        return null;
    }

    public synchronized Registration findRegistrationByToken(String token) {
        if (token == null) return null;
        for (int i = 0; i < registrationCount; i++) {
            if (registrations[i].getQrToken().equalsIgnoreCase(token.trim())) return registrations[i];
        }
        return null;
    }

    public synchronized AttendanceRecord findCheckedInAttendance(String regId) {
        for (int i = 0; i < attendanceCount; i++) {
            AttendanceRecord a = attendanceRecords[i];
            if (a.getRegId().equalsIgnoreCase(regId) && "VALID_CHECK_IN".equalsIgnoreCase(a.getScanState())) {
                return a;
            }
        }
        return null;
    }

    public synchronized void storeOtp(String ngoId, String code) {
        long expiry = System.currentTimeMillis() + (10 * 60 * 1000L);
        for (int i = 0; i < otpCount; i++) {
            if (otpNgoIds[i].equalsIgnoreCase(ngoId)) {
                otpCodes[i] = code;
                otpExpiresAt[i] = expiry;
                return;
            }
        }
        if (otpCount < MAX_OTPS) {
            otpNgoIds[otpCount] = ngoId;
            otpCodes[otpCount] = code;
            otpExpiresAt[otpCount] = expiry;
            otpCount++;
        }
    }

    public synchronized boolean verifyOtp(String ngoId, String code) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < otpCount; i++) {
            if (otpNgoIds[i].equalsIgnoreCase(ngoId)) {
                return otpCodes[i].equals(code) && now <= otpExpiresAt[i];
            }
        }
        return false;
    }

    /**
     * Verifies AND consumes a one-time OTP: the stored code is removed on success
     * so the same code cannot be replayed within its validity window.
     * NGO portal verification intentionally uses verifyOtp (non-consuming) because
     * the portal re-checks the session OTP on each privileged request; admin login
     * consumes via this method since the resulting session supersedes the OTP.
     */
    public synchronized boolean consumeOtp(String ownerId, String code) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < otpCount; i++) {
            if (otpNgoIds[i].equalsIgnoreCase(ownerId) && otpCodes[i].equals(code) && now <= otpExpiresAt[i]) {
                for (int j = i; j < otpCount - 1; j++) {
                    otpNgoIds[j] = otpNgoIds[j + 1];
                    otpCodes[j] = otpCodes[j + 1];
                    otpExpiresAt[j] = otpExpiresAt[j + 1];
                }
                otpCount--;
                otpNgoIds[otpCount] = null;
                otpCodes[otpCount] = null;
                return true;
            }
        }
        return false;
    }

    public static String nowIso() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
    }
}
