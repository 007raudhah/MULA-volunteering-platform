package services;

import core.FileManager;
import java.security.MessageDigest;
import exceptions.DataPersistenceException;
import exceptions.DuplicateRegistrationException;
import exceptions.IncompleteProfileException;
import exceptions.InvalidCredentialsException;
import models.*;

/**
 * Member 2 (Raudhah): Volunteer Auth (.edu.my), Password Recovery,
 * 5-Step Onboarding State Machine, IC/Birthdate Tiering, Profile & Settings,
 * Admin Step-1 Credential Verification, and 3-Strike Governance/Appeals.
 * Strictly FOP-compliant: fixed-capacity arrays and integer counters only.
 */
public class UserAndGovernanceService {

    private static final int MAX_RESET_TOKENS = 50;

    private final FileManager fm;

    // Plain-array storage for password reset verification codes (no Java Collections)
    private final String[] resetEmails = new String[MAX_RESET_TOKENS];
    private final String[] resetCodes = new String[MAX_RESET_TOKENS];
    private final long[] resetExpiresAt = new long[MAX_RESET_TOKENS];
    private int resetCount = 0;

    // Plain-array storage for sign-up email verification OTPs (no Java Collections)
    private static final int MAX_SIGNUP_OTPS = 50;
    private final String[] otpEmails = new String[MAX_SIGNUP_OTPS];
    private final String[] otpCodes = new String[MAX_SIGNUP_OTPS];
    private final long[] otpExpiresAt = new long[MAX_SIGNUP_OTPS];
    private int otpCount = 0;

    public UserAndGovernanceService(FileManager fm) {
        this.fm = fm;
    }

    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_SALT_BYTES = 16;
    private static final int PBKDF2_KEY_BITS = 256;

    /**
     * One-way PBKDF2WithHmacSHA256 password hashing with a unique random salt
     * per password (JDK standard SecretKeyFactory — no third-party dependencies).
     * Stored format: "pbkdf2:iterations:saltHex:hashHex" — plaintext passwords are never stored.
     * Returns the encoded hash, or null if hashing is unavailable (caller must abort).
     */
    private String hashPassword(String raw) {
        byte[] salt = new byte[PBKDF2_SALT_BYTES];
        new java.security.SecureRandom().nextBytes(salt);
        byte[] key = pbkdf2(raw, salt, PBKDF2_ITERATIONS);
        if (key == null) return null;
        return "pbkdf2:" + PBKDF2_ITERATIONS + ":" + toHex(salt) + ":" + toHex(key);
    }

    private byte[] pbkdf2(String raw, byte[] salt, int iterations) {
        try {
            javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                    raw.toCharArray(), salt, iterations, PBKDF2_KEY_BITS);
            javax.crypto.SecretKeyFactory skf =
                    javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] key = skf.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return key;
        } catch (java.security.GeneralSecurityException e) {
            return null;
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (int i = 0; i < bytes.length; i++) {
            sb.append(String.format("%02x", bytes[i]));
        }
        return sb.toString();
    }

    private byte[] fromHex(String hex) {
        int len = hex.length();
        if (len % 2 != 0) return new byte[0];
        byte[] out = new byte[len / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    /**
     * Checks a raw password against the stored value. Handles all three storage
     * generations transparently:
     *   1. PBKDF2 "pbkdf2:it:salt:hash" records — constant-time-style re-derivation;
     *   2. bare SHA-256 hex records (short-lived transitional format) — verified then
     *      transparently upgraded to PBKDF2;
     *   3. legacy plaintext records — verified then upgraded to PBKDF2.
     * Every successful verification of generation 2/3 rewrites data/users.txt fully hashed.
     */
    private synchronized boolean checkAndMigratePassword(User u, String rawPassword) throws DataPersistenceException {
        String stored = u.getPasswordHash() == null ? "" : u.getPasswordHash();
        boolean ok = verifyStoredPassword(stored, rawPassword);
        if (!ok) return false;
        if (!stored.startsWith("pbkdf2:")) {
            String upgraded = hashPassword(rawPassword);
            if (upgraded != null) {
                u.setPasswordHash(upgraded);
                fm.saveUsers();
            }
        }
        return true;
    }

    private boolean verifyStoredPassword(String stored, String rawPassword) {
        if (stored.startsWith("pbkdf2:")) {
            String[] parts = stored.split(":");
            if (parts.length != 4) return false;
            int iterations;
            try {
                iterations = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                return false;
            }
            byte[] salt = fromHex(parts[2]);
            byte[] expected = fromHex(parts[3]);
            if (salt.length == 0 || expected.length == 0) return false;
            byte[] actual = pbkdf2(rawPassword, salt, iterations);
            if (actual == null) return false;
            return java.security.MessageDigest.isEqual(expected, actual);
        }
        // Legacy plaintext or transitional bare SHA-256 record
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawPassword.getBytes("UTF-8"));
            if (toHex(digest).equals(stored)) return true;
        } catch (java.security.NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            // fall through to plaintext comparison
        }
        return stored.equals(rawPassword);
    }

    public User login(String email, String password) throws InvalidCredentialsException, DataPersistenceException {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new InvalidCredentialsException("Please enter both your email address and password.");
        }
        User u = fm.findUserByEmail(email.trim());
        if (u == null || !checkAndMigratePassword(u, password)) {
            throw new InvalidCredentialsException("Invalid email or password. Please check your credentials.");
        }
        // Prevent Admins from bypassing 2FA via the volunteer login portal
        if (u instanceof Admin) {
            throw new InvalidCredentialsException("Administrator accounts must sign in through the Admin 2FA Console.");
        }
        fm.addAuditLog(u.getFullName(), "USER_LOGIN", u.getUserId(),
                "Role=" + u.getRole() + ", Status=" + u.getAccountStatus());
        return u;
    }

    /**
     * Step 1 of Admin authentication: verifies email and password before 2FA TOTP challenge.
     */
    public Admin verifyAdminCredentials(String email, String password) throws InvalidCredentialsException, DataPersistenceException {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new InvalidCredentialsException("Please enter your Admin email and password.");
        }
        User u = fm.findUserByEmail(email.trim());
        if (!(u instanceof Admin) || !checkAndMigratePassword(u, password)) {
            throw new InvalidCredentialsException("Invalid Super Admin email or password.");
        }
        Admin admin = (Admin) u;
        fm.addAuditLog(admin.getFullName(), "ADMIN_STEP1_VERIFIED", admin.getUserId(),
                "Password verified — awaiting 2FA verification");
        return admin;
    }

    /**
     * Stage 1 of registration: validates the details, stores the account as
     * PENDING_VERIFICATION, and issues a 6-digit email OTP. The account only
     * becomes ACTIVE once the code is confirmed via verifySignupOtp.
     *
     * Returns the JSON response for the signup route: the volunteer record plus
     * the issued code. SMTP is not configured, so the code is surfaced in the UI
     * as a clearly-labelled DEMO OTP instead of being emailed.
     */
    public synchronized String registerVolunteerAccount(String fullName, String email, String phone, String password)
            throws InvalidCredentialsException, IncompleteProfileException, DataPersistenceException {
        if (fullName == null || fullName.trim().length() < 2) {
            throw new IncompleteProfileException("Please enter your full legal name (minimum 2 characters).");
        }
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        if (!isValidEmailSyntax(cleanEmail)) {
            throw new InvalidCredentialsException("Please enter a valid email address (e.g. name@example.com).");
        }
        if (fm.findUserByEmail(cleanEmail) != null) {
            throw new InvalidCredentialsException("An account with this email already exists.");
        }
        validatePasswordStrength(password);

        String hashed = hashPassword(password);
        if (hashed == null) {
            throw new DataPersistenceException("Password hashing is unavailable — registration aborted.");
        }
        if (fm.userCount >= FileManager.MAX_USERS) {
            throw new DataPersistenceException("Maximum user capacity reached.");
        }

        String userId = generateNextVolunteerId();
        Volunteer v = new Volunteer(
                userId, fullName.trim(), cleanEmail, hashed, "PENDING_VERIFICATION",
                phone == null ? "" : phone.trim(),
                "", "", "Undergraduate (18-24)", "M",
                "Conservation", "Kuala Lumpur", 20, "Sat-Morning,Flexible",
                "Halal", "None", "", 85, 0, 0, false, "", "New Volunteer", 100,
                "", "", "", "recs=true,confirm=true,waitlist=true,pdpa=true"
        );
        fm.users[fm.userCount++] = v;
        fm.saveUsers();
        String code = String.valueOf(100000 + (int) (Math.random() * 900000));
        storeSignupOtp(v.getEmail(), code);
        fm.addAuditLog(v.getFullName(), "VOLUNTEER_SIGNUP", v.getUserId(),
                "Registered " + v.getEmail() + " — email verification code issued");
        return "{"
                + "\"volunteer\":" + v.toJson() + ","
                + "\"email\":" + JsonHelper.jsonStr(v.getEmail()) + ","
                + "\"demoCode\":" + JsonHelper.jsonStr(code) + ","
                + "\"delivery\": \"none\","
                + "\"message\": \"DEMO OTP — Email delivery is not configured yet. Use the code shown on screen.\""
                + "}";
    }

    /**
     * Stage 2 of registration: confirms the 6-digit email OTP and activates the account.
     * Returns the verified Volunteer ready for 5-step onboarding.
     */
    public synchronized Volunteer verifySignupOtp(String email, String otpCode)
            throws InvalidCredentialsException, DataPersistenceException {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        User u = fm.findUserByEmail(cleanEmail);
        if (!(u instanceof Volunteer)) {
            throw new InvalidCredentialsException("No pending registration found for " + cleanEmail + ".");
        }
        Volunteer v = (Volunteer) u;
        if (!"PENDING_VERIFICATION".equals(v.getAccountStatus())) {
            throw new InvalidCredentialsException("This account has already been verified — please sign in.");
        }
        if (!verifySignupOtpCode(v.getEmail(), otpCode == null ? "" : otpCode.trim())) {
            throw new InvalidCredentialsException("Invalid or expired verification code. Request a new code and try again.");
        }
        v.setAccountStatus("ACTIVE");
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "EMAIL_VERIFIED", v.getUserId(),
                "Email ownership confirmed via 6-digit OTP — account activated");
        return v;
    }

    /**
     * Re-issues a fresh verification code for a registration still awaiting email confirmation.
     */
    public synchronized String resendSignupOtp(String email) throws InvalidCredentialsException {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        User u = fm.findUserByEmail(cleanEmail);
        if (!(u instanceof Volunteer) || !"PENDING_VERIFICATION".equals(u.getAccountStatus())) {
            throw new InvalidCredentialsException("No pending verification found for " + cleanEmail + ".");
        }
        String code = String.valueOf(100000 + (int) (Math.random() * 900000));
        storeSignupOtp(u.getEmail(), code);
        fm.addAuditLog(u.getFullName(), "SIGNUP_OTP_RESENT", u.getUserId(),
                "New 6-digit verification code issued to " + u.getEmail());
        return "{"
                + "\"status\":\"CODE_SENT\","
                + "\"email\":" + JsonHelper.jsonStr(u.getEmail()) + ","
                + "\"demoCode\":" + JsonHelper.jsonStr(code) + ","
                + "\"message\":" + JsonHelper.jsonStr("A new 6-digit verification code was sent to " + u.getEmail())
                + "}";
    }

    public synchronized String requestPasswordReset(String email) throws InvalidCredentialsException {
        String cleanEmail = email == null ? "" : email.trim();
        if (cleanEmail.isEmpty()) {
            throw new InvalidCredentialsException("Please enter your registered .edu.my email address.");
        }
        User u = fm.findUserByEmail(cleanEmail);
        if (u == null) {
            throw new InvalidCredentialsException("No volunteer account found for " + cleanEmail + ".");
        }
        if (u instanceof Admin) {
            throw new InvalidCredentialsException("Admin passwords cannot be reset from the volunteer portal.");
        }

        String code = String.valueOf(100000 + (int) (Math.random() * 900000));
        storeResetCode(u.getEmail(), code);
        fm.addAuditLog(u.getFullName(), "PASSWORD_RESET_CODE_SENT", u.getUserId(),
                "6-digit reset code issued to " + u.getEmail());

        return "{"
                + "\"status\":\"CODE_SENT\","
                + "\"email\":" + JsonHelper.jsonStr(u.getEmail()) + ","
                + "\"demoCode\":" + JsonHelper.jsonStr(code) + ","
                + "\"message\":" + JsonHelper.jsonStr("6-digit verification code sent to " + u.getEmail())
                + "}";
    }

    /**
     * Stores the browser-detected CURRENT location (from optional geolocation)
     * as a separate record from the user's preferred volunteering hubs.
     * Detection never modifies preferredHub or travelRadiusKm.
     */
    public synchronized User saveDetectedLocation(String userId, String detectedLocation)
            throws DataPersistenceException {
        User u = fm.findUserById(userId);
        if (u == null) return null;
        if (u instanceof Volunteer) {
            ((Volunteer) u).setDetectedLocation(detectedLocation == null ? "" : detectedLocation.trim());
            fm.saveUsers();
            fm.addAuditLog(u.getFullName(), "LOCATION_DETECTED", u.getUserId(),
                    "Browser geolocation recorded (stored separately from preferences)");
        }
        return u;
    }

    public synchronized boolean resetPassword(String email, String newPassword)
            throws InvalidCredentialsException, DataPersistenceException {
        return resetPassword(email, "", newPassword);
    }

    /**
     * Compile-time polymorphism (overloading): resets password with optional 6-digit recovery code check.
     */
    public synchronized boolean resetPassword(String email, String resetCode, String newPassword)
            throws InvalidCredentialsException, DataPersistenceException {
        String cleanEmail = email == null ? "" : email.trim();
        User u = fm.findUserByEmail(cleanEmail);
        if (u == null) {
            throw new InvalidCredentialsException("Account not found for that email address.");
        }
        if (u instanceof Admin) {
            throw new InvalidCredentialsException("Admin passwords cannot be reset from the volunteer portal.");
        }
        validatePasswordStrength(newPassword);
        if (resetCode != null && !resetCode.trim().isEmpty()) {
            if (!verifyResetCode(u.getEmail(), resetCode.trim())) {
                throw new InvalidCredentialsException("Invalid or expired 6-digit verification code.");
            }
        }
        validatePasswordStrength(newPassword);
        String hashed = hashPassword(newPassword);
        if (hashed == null) {
            throw new DataPersistenceException("Password hashing is unavailable — password reset aborted.");
        }
        u.setPasswordHash(hashed);
        fm.saveUsers();
        fm.addAuditLog(u.getFullName(), "PASSWORD_RESET", u.getUserId(), "Password updated via recovery portal");
        return true;
    }

    public synchronized Volunteer changePassword(String userId, String currentPassword, String newPassword)
            throws InvalidCredentialsException, DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) {
            throw new InvalidCredentialsException("Volunteer account not found.");
        }
        if (currentPassword == null || !checkAndMigratePassword(u, currentPassword)) {
            throw new InvalidCredentialsException("Current password is incorrect.");
        }
        validatePasswordStrength(newPassword);
        String hashed = hashPassword(newPassword);
        if (hashed == null) {
            throw new DataPersistenceException("Password hashing is unavailable — password change aborted.");
        }
        u.setPasswordHash(hashed);
        fm.saveUsers();
        fm.addAuditLog(u.getFullName(), "PASSWORD_CHANGED", u.getUserId(), "Password updated in Account Settings");
        return (Volunteer) u;
    }

    // Compile-time polymorphism #1: legacy 12-parameter onboarding signature
    public synchronized Volunteer saveOnboarding(String userId, String fullName, String phone, String icNumber,
                                               String tshirtSize, String interests, String preferredHub,
                                               int travelRadiusKm, String availability, String dietaryPref,
                                               String allergies, String dietaryNotes)
            throws IncompleteProfileException, DataPersistenceException {
        return saveOnboarding(userId, fullName, phone, icNumber, "", tshirtSize, interests, preferredHub,
                travelRadiusKm, availability, dietaryPref, allergies, dietaryNotes, "", "", "");
    }

    // Compile-time polymorphism #2: extended onboarding signature supporting DOB, emergency contact, bio & skills
    public synchronized Volunteer saveOnboarding(String userId, String fullName, String phone, String icNumber,
                                               String birthdate, String tshirtSize, String interests, String preferredHub,
                                               int travelRadiusKm, String availability, String dietaryPref,
                                               String allergies, String dietaryNotes, String emergencyContact,
                                               String bio, String skills)
            throws IncompleteProfileException, DataPersistenceException {
        return saveOnboarding(userId, fullName, phone, icNumber, birthdate, tshirtSize, interests, "", preferredHub,
                travelRadiusKm, availability, dietaryPref, allergies, dietaryNotes,
                emergencyContact, "", "", bio, skills);
    }

    // Compile-time polymorphism #3: full signature with structured emergency contact
    // (name, relationship, phone stored as separate validated fields) and preferred
    // volunteering roles (categories) stored alongside skills
    public synchronized Volunteer saveOnboarding(String userId, String fullName, String phone, String icNumber,
                                               String birthdate, String tshirtSize, String interests, String roles,
                                               String preferredHub,
                                               int travelRadiusKm, String availability, String dietaryPref,
                                               String allergies, String dietaryNotes, String emergencyContact,
                                               String emergencyContactName, String emergencyContactRelation,
                                               String bio, String skills)
            throws IncompleteProfileException, DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;

        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanPhone = phone == null ? "" : phone.trim();
        String cleanIc = icNumber == null ? "" : icNumber.trim();
        String cleanDob = birthdate == null ? "" : birthdate.trim();
        String cleanShirt = tshirtSize == null ? "" : tshirtSize.trim();
        String cleanInterests = interests == null ? "" : interests.trim();
        String cleanRoles = roles == null ? "" : roles.trim();
        String cleanHub = preferredHub == null ? "" : preferredHub.trim();
        String cleanAvail = availability == null ? "" : availability.trim();
        String cleanDiet = dietaryPref == null ? "" : dietaryPref.trim();

        if (cleanName.length() < 2) {
            throw new IncompleteProfileException("Please enter your full legal name.");
        }
        if (!cleanName.matches("[A-Za-z .'-]+")) {
            throw new IncompleteProfileException("Full legal name may only contain letters, spaces, hyphens and apostrophes.");
        }
        if (!isValidPhoneNumber(cleanPhone)) {
            throw new IncompleteProfileException("Enter a valid phone number (e.g. 012-3456789 or +60 12-345 6789).");
        }
        if (cleanIc.isEmpty() && cleanDob.isEmpty()) {
            throw new IncompleteProfileException("Please provide your Malaysian IC number or date of birth.");
        }
        if (!cleanIc.isEmpty() && !isValidMyKadFormat(cleanIc)) {
            throw new IncompleteProfileException("Enter a valid 12-digit MyKad number (e.g. 040512-10-1234) with a real birth date.");
        }
        if (cleanShirt.isEmpty()) {
            throw new IncompleteProfileException("Please select a T-shirt size.");
        }
        if (cleanInterests.isEmpty()) {
            throw new IncompleteProfileException("Please select at least one volunteering interest.");
        }
        if (cleanHub.isEmpty()) {
            throw new IncompleteProfileException("Select at least one preferred location or hub.");
        }
        if (cleanAvail.isEmpty()) {
            throw new IncompleteProfileException("Select at least one availability shift.");
        }
        validateAvailability(cleanAvail);
        if (cleanDiet.isEmpty()) {
            throw new IncompleteProfileException("Please select your dietary preference.");
        }

        v.setFullName(cleanName);
        v.setPhone(cleanPhone);

        if (!cleanIc.isEmpty()) {
            v.setIcNumber(cleanIc);
            String[] icMeta = parseMalaysianIc(cleanIc);
            v.setBirthdate(icMeta[0]);
            v.setAgeBracket(icMeta[1]);
        } else {
            String[] dobMeta = parseBirthdate(cleanDob);
            v.setBirthdate(dobMeta[0]);
            v.setAgeBracket(dobMeta[1]);
        }

        v.setTshirtSize(cleanShirt);
        v.setInterests(cleanInterests);
        v.setPreferredHub(cleanHub);
        // Radius segments from Step 3: 10 / 25 / 50 km, or 999 = Remote / Virtual
        int cleanRadius = travelRadiusKm;
        if (cleanRadius != 10 && cleanRadius != 25 && cleanRadius != 50 && cleanRadius != 999) {
            throw new IncompleteProfileException("Select a travel distance preference (10 km, 25 km, anywhere in state, or remote).");
        }
        v.setTravelRadiusKm(cleanRadius);
        v.setAvailability(cleanAvail);
        v.setDietaryPref(cleanDiet);
        v.setAllergies((allergies == null || allergies.trim().isEmpty()) ? "None" : allergies.trim());
        v.setDietaryNotes(dietaryNotes == null ? "" : dietaryNotes.trim());
        if (emergencyContactName == null || emergencyContactName.trim().length() < 2) {
            throw new IncompleteProfileException("Enter your emergency contact's name.");
        }
        if (!emergencyContactName.trim().matches("[A-Za-z .'-]+")) {
            throw new IncompleteProfileException("Emergency contact name may only contain letters, spaces, hyphens and apostrophes.");
        }
        if (emergencyContactRelation == null || emergencyContactRelation.trim().isEmpty()) {
            throw new IncompleteProfileException("Enter your relationship to the emergency contact (e.g. Mother, Father, Guardian, Sibling).");
        }
        if (!isValidPhoneNumber(emergencyContact.trim())) {
            throw new IncompleteProfileException("Enter a valid emergency contact phone number (e.g. 012-345 6789 or +60 12-345 6789).");
        }
        // Structured emergency contact: phone stored verbatim (no silent reformatting),
        // name and relationship saved as their own validated fields
        v.setEmergencyContact(emergencyContact == null ? "" : emergencyContact.trim());
        v.setEmergencyContactName(emergencyContactName.trim());
        v.setEmergencyContactRelation(emergencyContactRelation.trim());
        if (bio != null && !bio.trim().isEmpty()) {
            v.setBio(bio.trim());
        }
        if (skills != null && !skills.trim().isEmpty()) {
            v.setSkills(skills.trim());
        }
        // Preferred volunteering roles (categories): comma-separated, stored in the
        // dedicated skills column alongside any free-text skills from the profile page
        if (!cleanRoles.isEmpty()) {
            String existing = v.getSkills() == null ? "" : v.getSkills().trim();
            v.setSkills(existing.isEmpty() ? cleanRoles : existing + "," + cleanRoles);
        }

        v.setOnboardingComplete(true);
        int interestCount = cleanInterests.split(",").length;
        v.setSynergyScore(Math.min(98, 86 + (interestCount * 3)));
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "ONBOARDING_COMPLETED", v.getUserId(),
                "Hub=" + v.getPreferredHub() + ", Shirt=" + v.getTshirtSize() + ", Diet=" + v.getDietaryPref());
        return v;
    }

    /**
     * Validates the availability CSV: either the single token "Flexible", or
     * 1-21 "Day-Slot" tokens (7 days × 3 slots) with valid day and slot parts.
     * Plain-array parsing — FOP compliant.
     */
    private void validateAvailability(String csv) throws IncompleteProfileException {
        String[] tokens = csv.split(",");
        if (tokens.length == 1 && tokens[0].trim().equalsIgnoreCase("Flexible")) {
            return;
        }
        if (tokens.length > 21) {
            throw new IncompleteProfileException("Availability cannot exceed 21 day-slot combinations.");
        }
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i].trim();
            int dash = token.indexOf('-');
            if (dash <= 0 || dash == token.length() - 1) {
                throw new IncompleteProfileException("Availability entries must use the Day-Slot format (e.g. Sat-Morning).");
            }
            String day = token.substring(0, dash);
            String slot = token.substring(dash + 1);
            boolean validDay = day.matches("Mon|Tue|Wed|Thu|Fri|Sat|Sun");
            boolean validSlot = slot.matches("Morning|Afternoon|Evening");
            if (!validDay || !validSlot) {
                throw new IncompleteProfileException("Availability contains an invalid day or time slot: " + token);
            }
        }
    }

    /**
     * Phone number validation, no country selection required. Accepts:
     *  - Malaysian: 01X-XXXXXXX, 01XXXXXXXX, +60 12-345 6789 (spaces/hyphens optional)
     *  - International: + country code (1-3 digits) and 7-13 total digits
     * Digits-only comparison for structure; the entered value is never truncated or reformatted.
     */
    private boolean isValidPhoneNumber(String phone) {
        if (phone == null) return false;
        String t = phone.replace(" ", "").replace("-", "");
        if (t.isEmpty() || !t.matches("[+0-9]+")) return false;
        if (t.startsWith("+")) {
            // international or +60-prefixed: country code 1-3 digits + 7-13 subscriber digits
            return t.matches("\\+\\d{1,3}\\d{7,13}");
        }
        return t.matches("0?1[0-9]\\d{7,8}");
    }

    /**
     * 12-digit MyKad: YYMMDD-PB-####. Validates the real calendar date in the
     * YYMMDD portion, not just the character count.
     */
    private boolean isValidMyKadFormat(String ic) {
        if (ic == null) return false;
        String t = ic.trim();
        // Accept "YYMMDD-PB-####" or 12 plain digits — no mixed presentations
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(\\d{2})(\\d{2})(\\d{2})-(\\d{2})-(\\d{4})$|^(\\d{12})$")
                .matcher(t);
        if (!m.find()) return false;
        int yy, mm, dd;
        if (m.group(6) != null) {
            // plain 12-digit form
            yy = Integer.parseInt(m.group(6).substring(0, 2));
            mm = Integer.parseInt(m.group(6).substring(2, 4));
            dd = Integer.parseInt(m.group(6).substring(4, 6));
        } else {
            yy = Integer.parseInt(m.group(1));
            mm = Integer.parseInt(m.group(2));
            dd = Integer.parseInt(m.group(3));
        }
        if (mm < 1 || mm > 12 || dd < 1 || dd > 31) return false;
        int year = (yy <= 26) ? (2000 + yy) : (1900 + yy);
        try {
            java.time.LocalDate.of(year, mm, dd);
            return true;
        } catch (java.time.DateTimeException e) {
            return false;
        }
    }

    public String[] parseMalaysianIc(String ic) throws IncompleteProfileException {
        String digits = ic == null ? "" : ic.replaceAll("[^0-9]", "");
        if (digits.length() < 6) {
            throw new IncompleteProfileException("Malaysian IC must start with 6 YYMMDD digits (e.g. 040512-10-1234).");
        }
        int yy = Integer.parseInt(digits.substring(0, 2));
        int mm = Integer.parseInt(digits.substring(2, 4));
        int dd = Integer.parseInt(digits.substring(4, 6));
        if (mm < 1 || mm > 12 || dd < 1 || dd > 31) {
            throw new IncompleteProfileException("Invalid birth month or day in Malaysian IC.");
        }
        int year = (yy <= 26) ? (2000 + yy) : (1900 + yy);
        int age = 2026 - year;
        String bracket = calculateAgeBracket(age);
        return new String[]{year + "-" + digits.substring(2, 4) + "-" + digits.substring(4, 6), bracket};
    }

    private String[] parseBirthdate(String birthdate) throws IncompleteProfileException {
        if (birthdate == null || !birthdate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            throw new IncompleteProfileException("Please enter a valid date of birth (YYYY-MM-DD).");
        }
        int year = JsonHelper.parseIntSafe(birthdate.substring(0, 4), 2004);
        int month = JsonHelper.parseIntSafe(birthdate.substring(5, 7), 1);
        int day = JsonHelper.parseIntSafe(birthdate.substring(8, 10), 1);
        if (year < 1940 || year > 2012 || month < 1 || month > 12 || day < 1 || day > 31) {
            throw new IncompleteProfileException("Please enter a valid date of birth (age 14 or older).");
        }
        int age = 2026 - year;
        return new String[]{birthdate, calculateAgeBracket(age)};
    }

    private String calculateAgeBracket(int age) {
        if (age <= 20) return "Youth (18-20)";
        if (age <= 24) return "Undergraduate (21-24)";
        return "Young Professional (25+)";
    }

    // Compile-time polymorphism #1: legacy 8-parameter settings update (origin/main — used by profile causes editor)
    public synchronized Volunteer updateSettings(String userId, String fullName, String phone, String preferredHub,
                                               String tshirtSize, String dietaryPref, String allergies, String dietaryNotes,
                                               String interests)
            throws DataPersistenceException, IncompleteProfileException {
        return updateSettings(userId, fullName, phone, preferredHub, 0, tshirtSize, interests, "",
                dietaryPref, allergies, dietaryNotes, "", "", "", "");
    }

    // Compile-time polymorphism #2: extended settings/profile update for Stitch Profile & Settings pages (member2)
    public synchronized Volunteer updateSettings(String userId, String fullName, String phone, String preferredHub,
                                               int travelRadiusKm, String tshirtSize, String interests, String availability,
                                               String dietaryPref, String allergies, String dietaryNotes,
                                               String emergencyContact, String bio, String skills, String notificationPrefs)
            throws IncompleteProfileException, DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;

        if (fullName != null) {
            if (fullName.trim().length() < 2) {
                throw new IncompleteProfileException("Full name must be at least 2 characters.");
            }
            v.setFullName(fullName.trim());
        }
        if (phone != null) {
            if (phone.trim().length() < 7) {
                throw new IncompleteProfileException("Please enter a valid phone number.");
            }
            v.setPhone(phone.trim());
        }
        if (preferredHub != null && !preferredHub.trim().isEmpty()) v.setPreferredHub(preferredHub.trim());
        if (travelRadiusKm > 0) v.setTravelRadiusKm(travelRadiusKm);
        if (tshirtSize != null && !tshirtSize.trim().isEmpty()) v.setTshirtSize(tshirtSize.trim());
        if (interests != null && !interests.trim().isEmpty()) {
            v.setInterests(interests.trim());
            v.setSynergyScore(Math.min(98, 86 + (v.getInterests().split(",").length * 3)));
        }
        if (availability != null && !availability.trim().isEmpty()) v.setAvailability(availability.trim());
        if (dietaryPref != null && !dietaryPref.trim().isEmpty()) v.setDietaryPref(dietaryPref.trim());
        if (allergies != null) v.setAllergies(allergies.trim().isEmpty() ? "None" : allergies.trim());
        if (dietaryNotes != null) v.setDietaryNotes(dietaryNotes.trim());
        if (emergencyContact != null && !emergencyContact.trim().isEmpty()) v.setEmergencyContact(emergencyContact.trim());
        if (bio != null && !bio.trim().isEmpty()) v.setBio(bio.trim());
        if (skills != null && !skills.trim().isEmpty()) v.setSkills(skills.trim());
        if (notificationPrefs != null && !notificationPrefs.trim().isEmpty()) v.setNotificationPrefs(notificationPrefs.trim());
        fm.saveUsers();
        fm.addAuditLog(v.getFullName(), "SETTINGS_UPDATED", v.getUserId(), "Updated profile & preferences");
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
                      .append("\"appeal\":").append(latestAppeal != null ? latestAppeal.toJson() : "null").append(",")
                      .append("\"absentRegistrations\":").append(buildAbsentRegistrationsJson(v.getUserId())).append(",")
                      .append("\"auditHistory\":").append(buildVolunteerAuditHistoryJson(v))
                      .append("}");
                    count++;
                }
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private String buildAbsentRegistrationsJson(String userId) {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = 0; i < fm.registrationCount; i++) {
            Registration r = fm.registrations[i];
            if (r.getUserId().equalsIgnoreCase(userId) && "NOT_CHECKED_IN".equalsIgnoreCase(r.getStatus())) {
                if (count > 0) sb.append(",");
                Programme p = fm.findProgrammeById(r.getProgrammeId());
                sb.append("{")
                  .append("\"regId\":").append(JsonHelper.jsonStr(r.getRegId())).append(",")
                  .append("\"programmeId\":").append(JsonHelper.jsonStr(r.getProgrammeId())).append(",")
                  .append("\"programmeTitle\":").append(JsonHelper.jsonStr(r.getProgrammeTitle())).append(",")
                  .append("\"date\":").append(JsonHelper.jsonStr(p != null ? p.getDate() : "")).append(",")
                  .append("\"hub\":").append(JsonHelper.jsonStr(p != null ? p.getHub() : ""))
                  .append("}");
                count++;
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private String buildVolunteerAuditHistoryJson(Volunteer v) {
        StringBuilder sb = new StringBuilder("[");
        int count = 0;
        for (int i = fm.auditLogCount - 1; i >= 0 && count < 10; i--) {
            AuditLog log = fm.auditLogs[i];
            boolean matchesUser = log.getTarget().equalsIgnoreCase(v.getUserId())
                    || log.getActor().equalsIgnoreCase(v.getFullName())
                    || log.getDetails().toLowerCase().contains(v.getFullName().toLowerCase());
            if (matchesUser) {
                if (count > 0) sb.append(",");
                sb.append(log.toJson());
                count++;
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
            throws IncompleteProfileException, DuplicateRegistrationException, DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return null;
        Volunteer v = (Volunteer) u;

        if (v.getStrikeCount() <= 0
                && !"FLAGGED".equalsIgnoreCase(v.getAccountStatus())
                && !"SUSPENDED".equalsIgnoreCase(v.getAccountStatus())) {
            throw new IncompleteProfileException("Your account is in good standing with 0 strikes — no appeal is needed.");
        }
        if (reason == null || reason.trim().length() < 10) {
            throw new IncompleteProfileException("Please provide an appeal explanation of at least 10 characters.");
        }
        if (evidenceNote == null || evidenceNote.trim().isEmpty()) {
            throw new IncompleteProfileException("Please enter a supporting document reference (e.g. MC number or transit slip).");
        }
        Appeal latest = findLatestAppealForUser(v.getUserId());
        if (latest != null && "PENDING".equalsIgnoreCase(latest.getStatus())) {
            throw new DuplicateRegistrationException("You already have a pending appeal (" + latest.getAppealId() + ") under review.");
        }
        if (fm.appealCount >= FileManager.MAX_APPEALS) {
            throw new DataPersistenceException("Maximum appeal capacity reached.");
        }

        String appealId = generateNextAppealId();
        Appeal appeal = new Appeal(
                appealId, v.getUserId(), v.getFullName(), v.getEmail(),
                v.getStrikeCount(), reason.trim(), evidenceNote.trim(), "PENDING",
                "Submitted for Admin Review", FileManager.nowIso(), ""
        );
        fm.appeals[fm.appealCount++] = appeal;
        fm.saveAppeals();
        fm.addAuditLog(v.getFullName(), "APPEAL_SUBMITTED", appealId, "Reason: " + reason.trim());
        return appeal;
    }

    public synchronized String resolveGovernanceCase(String userId, String decision, String adminNote, String adminName)
            throws IncompleteProfileException, DataPersistenceException {
        User u = fm.findUserById(userId);
        if (!(u instanceof Volunteer)) return "";
        Volunteer v = (Volunteer) u;

        if (!"SUSPEND_5_MONTHS".equalsIgnoreCase(decision) && !"DISMISS_FLAG".equalsIgnoreCase(decision)) {
            throw new IncompleteProfileException("Invalid governance decision. Use SUSPEND_5_MONTHS or DISMISS_FLAG.");
        }

        if ("SUSPEND_5_MONTHS".equalsIgnoreCase(decision)) {
            v.setAccountStatus("SUSPENDED");
        } else {
            v.setAccountStatus("ACTIVE");
            v.setStrikeCount(0);
            v.setReliabilityPercent(Math.max(85, v.getReliabilityPercent()));
        }

        String finalNote = (adminNote == null || adminNote.trim().isEmpty())
                ? ("Decision recorded: " + decision)
                : adminNote.trim();

        Appeal latest = findLatestAppealForUser(userId);
        if (latest != null) {
            latest.setStatus("SUSPEND_5_MONTHS".equalsIgnoreCase(decision) ? "UPHELD_SUSPENSION" : "FLAG_DISMISSED");
            latest.setAdminNote(finalNote);
            latest.setResolvedAt(FileManager.nowIso());
            fm.saveAppeals();
        }
        fm.saveUsers();
        fm.addAuditLog(adminName == null || adminName.isEmpty() ? "Sarah Chen (Super Admin)" : adminName,
                "GOVERNANCE_" + decision.toUpperCase(), v.getUserId(), finalNote);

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

    /**
     * Accepts any valid email provider (Gmail, Outlook, Yahoo, university addresses).
     * A .edu.my address is welcome but no longer compulsory. Multi-level domains
     * (e.g. siswa.um.edu.my) are validated label-by-label, with no hardcoded
     * domain whitelist — any syntactically valid address passes.
     */
    private boolean isValidEmailSyntax(String email) {
        if (email == null || email.contains(" ")) return false;
        int at = email.indexOf('@');
        if (at <= 0 || at != email.lastIndexOf('@')) return false;
        String local = email.substring(0, at);
        String domain = email.substring(at + 1);
        if (local.isEmpty() || domain.isEmpty() || !domain.contains(".")) return false;
        // Local part: letters, digits and common safe punctuation only
        if (!local.matches("[A-Za-z0-9._%+'-]+")) return false;
        // Domain: every dot-separated label must be 1+ alphanumeric/hyphen chars,
        // and the final label (real TLD) must be 2+ letters
        String[] labels = domain.split("\\.");
        for (int i = 0; i < labels.length; i++) {
            if (labels[i].isEmpty() || labels[i].startsWith("-") || labels[i].endsWith("-")) return false;
            if (!labels[i].matches("[A-Za-z0-9-]+")) return false;
        }
        return labels[labels.length - 1].matches("[A-Za-z]{2,}");
    }

    /**
     * Shared password policy: minimum 8 characters, at least 1 number and 1 symbol.
     */
    private void validatePasswordStrength(String password) throws InvalidCredentialsException {
        if (password == null || password.length() < 8) {
            throw new InvalidCredentialsException("Password must be at least 8 characters long.");
        }
        if (!password.matches(".*[0-9].*")) {
            throw new InvalidCredentialsException("Password must contain at least one number.");
        }
        if (password.matches("[A-Za-z0-9]*")) {
            throw new InvalidCredentialsException("Password must contain at least one symbol.");
        }
    }

    private String generateNextVolunteerId() {
        int max = 1000;
        for (int i = 0; i < fm.userCount; i++) {
            String id = fm.users[i].getUserId();
            if (id != null && id.startsWith("VOL-")) {
                int num = JsonHelper.parseIntSafe(id.substring(4), 1000);
                if (num > max) max = num;
            }
        }
        return "VOL-" + (max + 1);
    }

    private String generateNextAppealId() {
        int max = 8000;
        for (int i = 0; i < fm.appealCount; i++) {
            String id = fm.appeals[i].getAppealId();
            if (id != null && id.startsWith("APL-")) {
                int num = JsonHelper.parseIntSafe(id.substring(4), 8000);
                if (num > max) max = num;
            }
        }
        return "APL-" + (max + 1);
    }

    private synchronized void storeSignupOtp(String email, String code) {
        long expiry = System.currentTimeMillis() + (10 * 60 * 1000L);
        for (int i = 0; i < otpCount; i++) {
            if (otpEmails[i].equalsIgnoreCase(email)) {
                otpCodes[i] = code;
                otpExpiresAt[i] = expiry;
                return;
            }
        }
        if (otpCount >= MAX_SIGNUP_OTPS) {
            for (int i = 1; i < otpCount; i++) {
                otpEmails[i - 1] = otpEmails[i];
                otpCodes[i - 1] = otpCodes[i];
                otpExpiresAt[i - 1] = otpExpiresAt[i];
            }
            otpCount--;
        }
        otpEmails[otpCount] = email;
        otpCodes[otpCount] = code;
        otpExpiresAt[otpCount] = expiry;
        otpCount++;
    }

    private synchronized boolean verifySignupOtpCode(String email, String code) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < otpCount; i++) {
            if (otpEmails[i].equalsIgnoreCase(email)) {
                return otpCodes[i].equals(code) && now <= otpExpiresAt[i];
            }
        }
        return false;
    }

    private synchronized void storeResetCode(String email, String code) {
        long expiry = System.currentTimeMillis() + (10 * 60 * 1000L);
        for (int i = 0; i < resetCount; i++) {
            if (resetEmails[i].equalsIgnoreCase(email)) {
                resetCodes[i] = code;
                resetExpiresAt[i] = expiry;
                return;
            }
        }
        if (resetCount >= MAX_RESET_TOKENS) {
            for (int i = 1; i < resetCount; i++) {
                resetEmails[i - 1] = resetEmails[i];
                resetCodes[i - 1] = resetCodes[i];
                resetExpiresAt[i - 1] = resetExpiresAt[i];
            }
            resetCount--;
        }
        resetEmails[resetCount] = email;
        resetCodes[resetCount] = code;
        resetExpiresAt[resetCount] = expiry;
        resetCount++;
    }

    private synchronized boolean verifyResetCode(String email, String code) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < resetCount; i++) {
            if (resetEmails[i].equalsIgnoreCase(email)) {
                return resetCodes[i].equals(code) && now <= resetExpiresAt[i];
            }
        }
        return false;
    }
}
