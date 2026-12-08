package services;

import core.FileManager;
import models.Admin;
import models.JsonHelper;
import models.User;

import java.security.SecureRandom;

/**
 * Server-side admin session store — the trusted authority for admin authentication.
 *
 * FOP-compliant: fixed-capacity parallel arrays with integer counters (no Java Collections).
 * Sessions are created ONLY after verifyAdminCredentials (step 1) + verifyAdmin2fa (step 2)
 * succeed, keyed by a cryptographically random SecureRandom session id delivered to the
 * browser as an HttpOnly cookie. The frontend can never assert identity — every protected
 * admin request is validated against this store by session id alone.
 */
public class AdminSessionService {

    public static final int MAX_SESSIONS = 64;
    private static final long DEFAULT_TTL_MS = 12 * 60 * 60 * 1000L;      // 12-hour admin session
    private static final long TRUSTED_TTL_MS = 30L * 24 * 60 * 60 * 1000L; // "trust this device" — 30 days

    private final FileManager fm;
    private final SecureRandom random = new SecureRandom();

    // Parallel plain arrays — index i describes session i
    private final String[] sessionIds = new String[MAX_SESSIONS];
    private final String[] adminUserIds = new String[MAX_SESSIONS];
    private final String[] adminNames = new String[MAX_SESSIONS];
    private final String[] adminEmails = new String[MAX_SESSIONS];
    private final long[] expiresAt = new long[MAX_SESSIONS];
    private final boolean[] trustedDevice = new boolean[MAX_SESSIONS];
    private int sessionCount = 0;

    public AdminSessionService(FileManager fm) {
        this.fm = fm;
    }

    /**
     * Creates a session for a fully verified admin (password + 2FA both passed).
     * Returns the opaque session id to set as an HttpOnly cookie.
     */
    public synchronized String createSession(Admin admin, boolean trustDevice) {
        String sessionId = newSessionId();
        long ttl = trustDevice ? TRUSTED_TTL_MS : DEFAULT_TTL_MS;
        if (sessionCount >= MAX_SESSIONS) {
            evictOldest();
        }
        sessionIds[sessionCount] = sessionId;
        adminUserIds[sessionCount] = admin.getUserId();
        adminNames[sessionCount] = admin.getFullName();
        adminEmails[sessionCount] = admin.getEmail();
        expiresAt[sessionCount] = System.currentTimeMillis() + ttl;
        trustedDevice[sessionCount] = trustDevice;
        sessionCount++;
        fm.addAuditLog(admin.getFullName(), "ADMIN_SESSION_CREATED", admin.getUserId(),
                trustDevice ? "Trusted device session (30d)" : "Standard session (12h)");
        return sessionId;
    }

    /**
     * Validates a session id. Returns the authenticated Admin, or null when the
     * session is unknown or expired (expired entries are removed lazily).
     * The Admin object is re-resolved from the registry so revoked/deleted admins
     * lose access immediately even with a valid cookie.
     */
    public synchronized Admin validate(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) return null;
        String id = sessionId.trim();
        long now = System.currentTimeMillis();
        for (int i = 0; i < sessionCount; i++) {
            if (sessionIds[i].equals(id)) {
                if (now > expiresAt[i]) {
                    removeAt(i);
                    return null;
                }
                Admin admin = findAdminByUserId(adminUserIds[i]);
                if (admin == null) {
                    removeAt(i);
                    return null;
                }
                return admin;
            }
        }
        return null;
    }

    /** Invalidates one session (logout). Returns true when a session was removed. */
    public synchronized boolean invalidate(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) return false;
        String id = sessionId.trim();
        for (int i = 0; i < sessionCount; i++) {
            if (sessionIds[i].equals(id)) {
                fm.addAuditLog(adminNames[i], "ADMIN_SESSION_LOGOUT", adminUserIds[i], "Server session invalidated");
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    /** resolves an admin identity for authorisation checks by session (QR routes etc.). */
    public synchronized Admin resolveAdmin(String sessionId) {
        return validate(sessionId);
    }

    private Admin findAdminByUserId(String userId) {
        for (int i = 0; i < fm.userCount; i++) {
            User u = fm.users[i];
            if (u instanceof Admin && u.getUserId().equalsIgnoreCase(userId)) {
                return (Admin) u;
            }
        }
        return null;
    }

    /** 256 bits of entropy, hex-encoded — unpredictable and unguessable. */
    private String newSessionId() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (int i = 0; i < bytes.length; i++) {
            sb.append(String.format("%02x", bytes[i]));
        }
        return sb.toString();
    }

    private void evictOldest() {
        int oldest = 0;
        for (int i = 1; i < sessionCount; i++) {
            if (expiresAt[i] < expiresAt[oldest]) oldest = i;
        }
        removeAt(oldest);
    }

    private void removeAt(int index) {
        for (int i = index; i < sessionCount - 1; i++) {
            sessionIds[i] = sessionIds[i + 1];
            adminUserIds[i] = adminUserIds[i + 1];
            adminNames[i] = adminNames[i + 1];
            adminEmails[i] = adminEmails[i + 1];
            expiresAt[i] = expiresAt[i + 1];
            trustedDevice[i] = trustedDevice[i + 1];
        }
        sessionCount--;
        sessionIds[sessionCount] = null;
        adminUserIds[sessionCount] = null;
        adminNames[sessionCount] = null;
        adminEmails[sessionCount] = null;
    }

    /** Builds the Set-Cookie header value for the session id. */
    public static String buildSessionCookie(String sessionId, long maxAgeSeconds) {
        return "mula_admin_session=" + sessionId
                + "; Path=/; HttpOnly; SameSite=Strict"
                + (maxAgeSeconds > 0 ? "; Max-Age=" + maxAgeSeconds : "; Max-Age=0");
        // Secure flag is added at send time when the request arrived over HTTPS
    }

    public static String buildLogoutCookie() {
        return "mula_admin_session=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0";
    }
}
