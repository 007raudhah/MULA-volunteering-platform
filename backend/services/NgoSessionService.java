package services;

import core.FileManager;
import models.JsonHelper;
import models.NGO;

import java.security.SecureRandom;

/**
 * Server-side NGO portal session store — trusted authority for NGO identity.
 *
 * FOP-compliant: fixed-capacity parallel arrays with integer counters (no Java Collections).
 * Sessions are created ONLY after successful NGO OTP verification (verifyNgoOtp),
 * keyed by a cryptographically random SecureRandom session id delivered to the
 * browser as an HttpOnly cookie. Client-supplied ngoId/role/otpVerified values are
 * never trusted for privileged operations — ownership is resolved from this store.
 */
public class NgoSessionService {

    public static final int MAX_SESSIONS = 64;
    private static final long DEFAULT_TTL_MS = 8 * 60 * 60 * 1000L; // 8-hour portal session

    private final FileManager fm;
    private final SecureRandom random = new SecureRandom();

    // Parallel plain arrays — index i describes session i
    private final String[] sessionIds = new String[MAX_SESSIONS];
    private final String[] ngoIds = new String[MAX_SESSIONS];
    private final String[] ngoNames = new String[MAX_SESSIONS];
    private final String[] liaisonEmails = new String[MAX_SESSIONS];
    private final long[] expiresAt = new long[MAX_SESSIONS];
    private int sessionCount = 0;

    public NgoSessionService(FileManager fm) {
        this.fm = fm;
    }

    /**
     * Creates a session for an OTP-verified NGO. Returns the opaque session id
     * to set as an HttpOnly cookie.
     */
    public synchronized String createSession(NGO ngo) {
        String sessionId = newSessionId();
        if (sessionCount >= MAX_SESSIONS) {
            evictOldest();
        }
        sessionIds[sessionCount] = sessionId;
        ngoIds[sessionCount] = ngo.getNgoId();
        ngoNames[sessionCount] = ngo.getName();
        liaisonEmails[sessionCount] = ngo.getLiaisonEmail();
        expiresAt[sessionCount] = System.currentTimeMillis() + DEFAULT_TTL_MS;
        sessionCount++;
        fm.addAuditLog(ngo.getName(), "NGO_SESSION_CREATED", ngo.getNgoId(), "OTP-verified portal session (8h)");
        return sessionId;
    }

    /**
     * Validates a session id and re-resolves the NGO from the registry so
     * suspended/archived/deleted organisations lose access immediately.
     * Returns the verified NGO, or null when unknown/expired.
     */
    public synchronized NGO validate(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) return null;
        String id = sessionId.trim();
        long now = System.currentTimeMillis();
        for (int i = 0; i < sessionCount; i++) {
            if (sessionIds[i].equals(id)) {
                if (now > expiresAt[i]) {
                    removeAt(i);
                    return null;
                }
                NGO ngo = fm.findNgoById(ngoIds[i]);
                if (ngo == null) {
                    removeAt(i);
                    return null;
                }
                return ngo;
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
                fm.addAuditLog(ngoNames[i], "NGO_SESSION_LOGOUT", ngoIds[i], "Portal session invalidated");
                removeAt(i);
                return true;
            }
        }
        return false;
    }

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
            ngoIds[i] = ngoIds[i + 1];
            ngoNames[i] = ngoNames[i + 1];
            liaisonEmails[i] = liaisonEmails[i + 1];
            expiresAt[i] = expiresAt[i + 1];
        }
        sessionCount--;
        sessionIds[sessionCount] = null;
        ngoIds[sessionCount] = null;
        ngoNames[sessionCount] = null;
        liaisonEmails[sessionCount] = null;
    }

    /** Builds the Set-Cookie header value for the NGO portal session. */
    public static String buildSessionCookie(String sessionId, long maxAgeSeconds) {
        return "mula_ngo_session=" + sessionId
                + "; Path=/; HttpOnly; SameSite=Strict"
                + (maxAgeSeconds > 0 ? "; Max-Age=" + maxAgeSeconds : "; Max-Age=0");
    }

    public static String buildLogoutCookie() {
        return "mula_ngo_session=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0";
    }
}
