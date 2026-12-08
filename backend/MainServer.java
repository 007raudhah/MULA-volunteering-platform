import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import core.FileManager;
import core.GeminiClient;
import exceptions.*;
import models.*;
import services.AdminAndNgoService;
import services.AdminSessionService;
import services.NgoSessionService;
import services.DiscoveryAndRafiqService;
import services.EventCheckInService;
import services.LocationService;
import services.UserAndGovernanceService;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * MULA Platform Entry Point: Pure Java HttpServer on port 8080 bridging
 * Web UI (/frontend) and FOP-compliant plain-array + .txt persistence services.
 */
public class MainServer {

    private static FileManager fileManager;
    private static GeminiClient geminiClient;
    private static DiscoveryAndRafiqService discoveryService;
    private static UserAndGovernanceService userService;
    private static AdminAndNgoService adminNgoService;
    private static EventCheckInService checkInService;
    private static LocationService locationService;
    private static AdminSessionService adminSessionService;
    private static NgoSessionService ngoSessionService;
    private static File frontendRoot;

    public static void main(String[] args) throws Exception {
        fileManager = new FileManager();
        fileManager.loadAllData();
        geminiClient = new GeminiClient();

        adminNgoService = new AdminAndNgoService(fileManager, geminiClient);
        discoveryService = new DiscoveryAndRafiqService(fileManager, geminiClient);
        discoveryService.setAdminNgoService(adminNgoService);
        userService = new UserAndGovernanceService(fileManager);
        checkInService = new EventCheckInService(fileManager, adminSessionService, ngoSessionService);
        locationService = new LocationService(fileManager);
        adminSessionService = new AdminSessionService(fileManager);
        ngoSessionService = new NgoSessionService(fileManager);
        adminNgoService.setUserService(userService);
        adminNgoService.setNgoSessionService(ngoSessionService);
        adminNgoService.setCheckInService(checkInService);

        File directFrontend = new File("frontend");
        frontendRoot = directFrontend.exists() ? directFrontend.getCanonicalFile() : new File("../frontend").getCanonicalFile();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/", new ApiHandler());
        server.createContext("/", new StaticFileHandler());
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("MULA Server running at http://localhost:8080");
        System.out.println("Gemini Live API: " + (geminiClient.isLiveKeyConfigured() ? "ENABLED" : "LOCAL SMART FALLBACK"));
    }

    static class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange.getResponseHeaders());
            String method = exchange.getRequestMethod();
            if ("OPTIONS".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getRawQuery();
            String body = readBody(exchange.getRequestBody());

            try {
                if ("/api/health".equals(path)) {
                    sendJson(exchange, 200, "{\"status\":\"UP\",\"geminiLive\":" + geminiClient.isLiveKeyConfigured() + "}");
                    return;
                }

                // === MEMBER 1: DISCOVERY, RAFIQ AI, QR PASS & SCANNER ===
                if ("/api/stats".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, discoveryService.getLandingStatsJson());
                    return;
                }
                if ("/api/locations/search".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String q = getQueryParam(query, "q");
                    sendJson(exchange, 200, locationService.search(q));
                    return;
                }
                if ("/api/programmes".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String userId = getQueryParam(query, "userId");
                    String q = getQueryParam(query, "q");
                    String category = getQueryParam(query, "category");
                    String hub = getQueryParam(query, "hub");
                    sendJson(exchange, 200, discoveryService.getProgrammesJson(userId, q, category, hub));
                    return;
                }
                if ("/api/programmes/detail".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String id = getQueryParam(query, "id");
                    String userId = getQueryParam(query, "userId");
                    String detail = discoveryService.getProgrammeDetailsJson(id, userId);
                    if (detail.isEmpty()) {
                        sendError(exchange, 404, "Programme not found.");
                    } else {
                        sendJson(exchange, 200, detail);
                    }
                    return;
                }
                if ("/api/rafiq/chat".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String message = JsonHelper.extractField(body, "message");
                    String history = JsonHelper.extractJsonValue(body, "history");
                    sendJson(exchange, 200, discoveryService.chatWithRafiq(userId, message, history));
                    return;
                }
                if ("/api/registrations".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String userId = getQueryParam(query, "userId");
                    sendJson(exchange, 200, discoveryService.getVolunteerRegistrationsJson(userId));
                    return;
                }
                if ("/api/registrations".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    String tshirtSize = JsonHelper.extractField(body, "tshirtSize");
                    String dietaryPref = JsonHelper.extractField(body, "dietaryPref");
                    String allergies = JsonHelper.extractField(body, "allergies");
                    Registration reg = discoveryService.registerVolunteer(userId, programmeId, tshirtSize, dietaryPref, allergies);
                    sendJson(exchange, 201, reg.toJson());
                    return;
                }
                if ("/api/registrations/cancel".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String regId = JsonHelper.extractField(body, "regId");
                    String userId = JsonHelper.extractField(body, "userId");
                    Registration reg = discoveryService.cancelRegistration(regId, userId);
                    if (reg == null) sendError(exchange, 404, "Registration not found.");
                    else sendJson(exchange, 200, reg.toJson());
                    return;
                }
                if ("/api/bookmarks/toggle".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    sendJson(exchange, 200, "{\"bookmarks\":" + discoveryService.toggleBookmark(userId, programmeId) + "}");
                    return;
                }
                if ("/api/feedback".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    int rating = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "rating"), 5);
                    String vibeTag = JsonHelper.extractField(body, "vibeTag");
                    String comment = JsonHelper.extractField(body, "comment");
                    Feedback fb = discoveryService.submitFeedback(userId, programmeId, rating, vibeTag, comment);
                    if (fb == null) sendError(exchange, 400, "Could not submit feedback.");
                    else sendJson(exchange, 201, fb.toJson());
                    return;
                }
                if ("/api/qr/scan".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String qrToken = JsonHelper.extractField(body, "qrToken");
                    String expectedProg = JsonHelper.extractField(body, "programmeId");
                    String scannerName = JsonHelper.extractField(body, "scannerName");
                    sendJson(exchange, 200, discoveryService.scanQrPass(qrToken, expectedProg, scannerName));
                    return;
                }
                if ("/api/qr/logs".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, discoveryService.getAttendanceHistoryJson());
                    return;
                }

                // === EVENT CHECK-IN: PASSWORDLESS ONE-TIME SCANNER LINK & ATTENDANCE ===
                if ("/api/checkin/verify-link".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String progId = getQueryParam(query, "progId");
                    String eventKey = getQueryParam(query, "eventKey");
                    String json = checkInService.verifyScannerLink(progId, eventKey);
                    if (json.isEmpty()) sendError(exchange, 403, "Invalid or Expired Event Scanner Link");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/checkin".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String progId = JsonHelper.extractField(body, "progId");
                    String eventKey = JsonHelper.extractField(body, "eventKey");
                    String qrToken = JsonHelper.extractField(body, "qrToken");
                    String json = checkInService.processQrCheckIn(progId, eventKey, qrToken);
                    if (json.isEmpty()) sendError(exchange, 403, "Invalid or Expired Event Scanner Link");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/checkin/scanner-link/generate".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String progId = JsonHelper.extractField(body, "progId");
                    // Authorisation: verified admin session (cookie) or owning OTP-verified NGO
                    String denial = checkInService.authoriseCheckInManagement(progId,
                            getSessionCookie(exchange),
                            getNgoSessionCookie(exchange));
                    if (denial != null) { sendError(exchange, 403, denial); return; }
                    String json = checkInService.generateScannerLink(progId, JsonHelper.extractField(body, "adminName"));
                    if (json.isEmpty()) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/checkin/close-event".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String progId = JsonHelper.extractField(body, "progId");
                    // Same authorisation as scanner-link generation
                    String denial = checkInService.authoriseCheckInManagement(progId,
                            getSessionCookie(exchange),
                            getNgoSessionCookie(exchange));
                    if (denial != null) { sendError(exchange, 403, denial); return; }
                    String json = checkInService.closeEventAndTallyAbsences(progId, JsonHelper.extractField(body, "adminName"));
                    if (json.isEmpty()) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }

                // === MEMBER 2: AUTH, 5-STEP ONBOARDING, PROFILE, SETTINGS, GOVERNANCE ===
                if ("/api/auth/login".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String password = JsonHelper.extractField(body, "password");
                    User user = userService.login(email, password);
                    sendJson(exchange, 200, user.toJson());
                    return;
                }
                if ("/api/auth/signup".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String fullName = JsonHelper.extractField(body, "fullName");
                    String email = JsonHelper.extractField(body, "email");
                    String phone = JsonHelper.extractField(body, "phone");
                    String password = JsonHelper.extractField(body, "password");
                    String responseJson = userService.registerVolunteerAccount(fullName, email, phone, password);
                    sendJson(exchange, 201, responseJson);
                    return;
                }
                if ("/api/auth/verify-signup-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String otpCode = JsonHelper.extractField(body, "otpCode");
                    Volunteer verified = userService.verifySignupOtp(email, otpCode);
                    sendJson(exchange, 200, verified.toJson());
                    return;
                }
                if ("/api/auth/resend-signup-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    sendJson(exchange, 200, userService.resendSignupOtp(email));
                    return;
                }
                if ("/api/auth/request-reset".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    sendJson(exchange, 200, userService.requestPasswordReset(email));
                    return;
                }
                if ("/api/auth/reset-password".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String resetCode = JsonHelper.extractField(body, "resetCode");
                    String newPassword = JsonHelper.extractField(body, "newPassword");
                    boolean ok = userService.resetPassword(email, resetCode, newPassword);
                    if (!ok) sendError(exchange, 400, "Account not found or password too short (min 6 chars).");
                    else sendJson(exchange, 200, "{\"status\":\"RESET_OK\"}");
                    return;
                }
                if ("/api/users/profile".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String userId = getQueryParam(query, "userId");
                    User u = fileManager.findUserById(userId);
                    if (u == null) sendError(exchange, 404, "User not found.");
                    else sendJson(exchange, 200, u.toJson());
                    return;
                }
                if ("/api/users/detected-location".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String detected = JsonHelper.extractField(body, "detectedLocation");
                    User u = userService.saveDetectedLocation(userId, detected);
                    if (u == null) sendError(exchange, 404, "User not found.");
                    else sendJson(exchange, 200, "{\"status\":\"DETECTED_LOCATION_SAVED\",\"detectedLocation\":" + JsonHelper.jsonStr(u instanceof models.Volunteer ? ((models.Volunteer) u).getDetectedLocation() : "") + "}");
                    return;
                }
                if ("/api/users/onboarding".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String fullName = JsonHelper.extractField(body, "fullName");
                    String phone = JsonHelper.extractField(body, "phone");
                    String icNumber = JsonHelper.extractField(body, "icNumber");
                    String birthdate = JsonHelper.extractField(body, "birthdate");
                    String tshirtSize = JsonHelper.extractField(body, "tshirtSize");
                    String interests = JsonHelper.extractField(body, "interests");
                    String roles = JsonHelper.extractField(body, "roles");
                    String preferredHub = JsonHelper.extractField(body, "preferredHub");
                    int radius = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "travelRadiusKm"), 20);
                    String availability = JsonHelper.extractField(body, "availability");
                    String dietaryPref = JsonHelper.extractField(body, "dietaryPref");
                    String allergies = JsonHelper.extractField(body, "allergies");
                    String dietaryNotes = JsonHelper.extractField(body, "dietaryNotes");
                    String emergencyContact = JsonHelper.extractField(body, "emergencyContact");
                    String emergencyContactName = JsonHelper.extractField(body, "emergencyContactName");
                    String emergencyContactRelation = JsonHelper.extractField(body, "emergencyContactRelation");
                    String bio = JsonHelper.extractField(body, "bio");
                    String skills = JsonHelper.extractField(body, "skills");
                    Volunteer v = userService.saveOnboarding(userId, fullName, phone, icNumber, birthdate, tshirtSize,
                            interests, roles, preferredHub, radius, availability, dietaryPref, allergies, dietaryNotes,
                            emergencyContact, emergencyContactName, emergencyContactRelation, bio, skills);
                    if (v == null) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/users/settings".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String fullName = body.contains("\"fullName\"") ? JsonHelper.extractField(body, "fullName") : null;
                    String phone = body.contains("\"phone\"") ? JsonHelper.extractField(body, "phone") : null;
                    String preferredHub = JsonHelper.extractField(body, "preferredHub");
                    int radius = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "travelRadiusKm"), 0);
                    String tshirtSize = JsonHelper.extractField(body, "tshirtSize");
                    String interests = JsonHelper.extractField(body, "interests");
                    String availability = JsonHelper.extractField(body, "availability");
                    String dietaryPref = JsonHelper.extractField(body, "dietaryPref");
                    // Route to the right updateSettings overload by payload shape:
                    // profile causes editor sends interests only (origin/main 9-arg);
                    // settings page sends the extended member2 payload (15-arg)
                    if (body.contains("\"interests\"") && !body.contains("\"emergencyContact\"") && !body.contains("\"availability\"")) {
                        String allergiesS = JsonHelper.extractField(body, "allergies");
                        String dietaryNotesS = JsonHelper.extractField(body, "dietaryNotes");
                        Volunteer v9 = userService.updateSettings(userId, fullName, phone, preferredHub, tshirtSize, dietaryPref, allergiesS, dietaryNotesS, interests);
                        if (v9 == null) sendError(exchange, 404, "Volunteer not found.");
                        else sendJson(exchange, 200, v9.toJson());
                        return;
                    }
                    String allergies = body.contains("\"allergies\"") ? JsonHelper.extractField(body, "allergies") : null;
                    String dietaryNotes = body.contains("\"dietaryNotes\"") ? JsonHelper.extractField(body, "dietaryNotes") : null;
                    String emergencyContact = JsonHelper.extractField(body, "emergencyContact");
                    String bio = JsonHelper.extractField(body, "bio");
                    String skills = JsonHelper.extractField(body, "skills");
                    String notificationPrefs = JsonHelper.extractField(body, "notificationPrefs");
                    Volunteer v = userService.updateSettings(userId, fullName, phone, preferredHub, radius, tshirtSize,
                            interests, availability, dietaryPref, allergies, dietaryNotes, emergencyContact, bio, skills,
                            notificationPrefs);
                    if (v == null) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/users/password".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String currentPassword = JsonHelper.extractField(body, "currentPassword");
                    String newPassword = JsonHelper.extractField(body, "newPassword");
                    Volunteer v = userService.changePassword(userId, currentPassword, newPassword);
                    sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/governance/flagged".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, userService.getFlaggedVolunteersJson());
                    return;
                }
                if ("/api/governance/appeals".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String userId = getQueryParam(query, "userId");
                    sendJson(exchange, 200, userService.getAppealsJson(userId));
                    return;
                }
                if ("/api/governance/appeal".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String reason = JsonHelper.extractField(body, "reason");
                    String evidence = JsonHelper.extractField(body, "evidenceNote");
                    Appeal a = userService.submitAppeal(userId, reason, evidence);
                    if (a == null) sendError(exchange, 400, "Could not submit appeal.");
                    else sendJson(exchange, 201, a.toJson());
                    return;
                }
                if ("/api/governance/resolve".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String decision = JsonHelper.extractField(body, "decision");
                    String adminNote = JsonHelper.extractField(body, "adminNote");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    String res = userService.resolveGovernanceCase(userId, decision, adminNote, adminName);
                    if (res.isEmpty()) sendError(exchange, 404, "Volunteer case not found.");
                    else sendJson(exchange, 200, res);
                    return;
                }

                // === MEMBER 3: NGO PARTNER PORTAL, ADMIN 2FA, AI COPILOT, LOGISTICS ===
                if ("/api/ngos/register".equals(path) && "POST".equalsIgnoreCase(method)) {
                    NGO ngo = adminNgoService.registerNgo(
                            JsonHelper.extractField(body, "name"),
                            JsonHelper.extractField(body, "rosNumber"),
                            JsonHelper.extractField(body, "liaisonName"),
                            JsonHelper.extractField(body, "liaisonEmail"),
                            JsonHelper.extractField(body, "liaisonPhone"),
                            JsonHelper.extractField(body, "category"),
                            JsonHelper.extractField(body, "location"),
                            JsonHelper.extractField(body, "mission"),
                            JsonHelper.extractField(body, "documents")
                    );
                    sendJson(exchange, 201, ngo.toJson());
                    return;
                }
                if ("/api/ngos/request-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String ngoId = JsonHelper.extractField(body, "ngoId");
                    String email = JsonHelper.extractField(body, "liaisonEmail");
                    sendJson(exchange, 200, adminNgoService.requestNgoOtp(ngoId, email));
                    return;
                }
                if ("/api/ngos/verify-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String ngoId = JsonHelper.extractField(body, "ngoId");
                    String code = JsonHelper.extractField(body, "otpCode");
                    // Returns the trusted session id (server-side store); cookie set HttpOnly
                    String sessionId = adminNgoService.verifyNgoOtp(ngoId, code);
                    long maxAge = 8L * 60 * 60;
                    setSessionCookie(exchange, NgoSessionService.buildSessionCookie(sessionId, maxAge));
                    NGO ngo = ngoSessionService.validate(sessionId);
                    sendJson(exchange, 200, ngo.toJson());
                    return;
                }
                if ("/api/ngos/logout".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String sessionId = getNgoSessionCookie(exchange);
                    ngoSessionService.invalidate(sessionId);
                    setSessionCookie(exchange, NgoSessionService.buildLogoutCookie());
                    sendJson(exchange, 200, "{\"status\":\"LOGGED_OUT\"}");
                    return;
                }
                if ("/api/proposals".equals(path) && "POST".equalsIgnoreCase(method)) {
                    Proposal p = adminNgoService.submitProposal(
                            JsonHelper.extractField(body, "ngoId"),
                            JsonHelper.extractField(body, "title"),
                            JsonHelper.extractField(body, "category"),
                            JsonHelper.extractField(body, "hub"),
                            JsonHelper.extractField(body, "venue"),
                            JsonHelper.extractField(body, "eventDate"),
                            JsonHelper.parseIntSafe(JsonHelper.extractField(body, "quota"), 30),
                            JsonHelper.extractField(body, "safetyPermits"),
                            JsonHelper.extractField(body, "volunteerDuties"),
                            JsonHelper.extractField(body, "logisticsSummary")
                    );
                    sendJson(exchange, 201, p.toJson());
                    return;
                }
                if ("/api/admin/login-step1".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String password = JsonHelper.extractField(body, "password");
                    Admin admin = userService.verifyAdminCredentials(email, password);
                    sendJson(exchange, 200, "{\"requires2fa\":true,\"admin\":" + admin.toJson() + "}");
                    return;
                }
                if ("/api/admin/login".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String password = JsonHelper.extractField(body, "password");
                    String totp = JsonHelper.extractField(body, "totpCode");
                    boolean trustDevice = "true".equalsIgnoreCase(JsonHelper.extractField(body, "trustDevice"));
                    // Both factors verified server-side before any session exists
                    Admin admin = adminNgoService.verifyAdmin2fa(email, password, totp);
                    String sessionId = adminSessionService.createSession(admin, trustDevice);
                    long maxAge = trustDevice ? 30L * 24 * 60 * 60 : 12L * 60 * 60;
                    setSessionCookie(exchange, AdminSessionService.buildSessionCookie(sessionId, maxAge));
                    sendJson(exchange, 200, admin.toJson());
                    return;
                }
                if ("/api/admin/logout".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String sessionId = getSessionCookie(exchange);
                    adminSessionService.invalidate(sessionId);
                    setSessionCookie(exchange, AdminSessionService.buildLogoutCookie());
                    sendJson(exchange, 200, "{\"status\":\"LOGGED_OUT\"}");
                    return;
                }
                if ("/api/admin/session".equals(path) && "GET".equalsIgnoreCase(method)) {
                    // Page-load session check: refreshes identity from the trusted server store
                    Admin sessionAdmin = getAuthenticatedAdmin(exchange);
                    if (sessionAdmin == null) {
                        setSessionCookie(exchange, AdminSessionService.buildLogoutCookie());
                        sendError(exchange, 401, "No active admin session — please sign in.");
                    } else {
                        sendJson(exchange, 200, sessionAdmin.toJson());
                    }
                    return;
                }
                if ("/api/admin/request-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    sendJson(exchange, 200, adminNgoService.requestAdminOtp(email));
                    return;
                }
                // === Protected admin data routes: valid server-side session required ===
                if (path.startsWith("/api/admin/") && !path.equals("/api/admin/login-step1")
                        && !path.equals("/api/admin/login") && !path.equals("/api/admin/request-otp")
                        && !path.equals("/api/admin/logout") && !path.equals("/api/admin/session")) {
                    Admin sessionAdmin = getAuthenticatedAdmin(exchange);
                    if (sessionAdmin == null) {
                        sendError(exchange, 401, "Admin session required — sign in and complete 2FA.");
                        return;
                    }
                }
                if ("/api/admin/overview".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, adminNgoService.getAdminOverviewJson());
                    return;
                }
                if ("/api/admin/proposals".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String status = getQueryParam(query, "status");
                    sendJson(exchange, 200, adminNgoService.getProposalsJson(status));
                    return;
                }
                if ("/api/admin/proposals/draft-email".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String decision = JsonHelper.extractField(body, "decision");
                    String draft = adminNgoService.draftProposalDecisionEmail(proposalId, decision);
                    if (draft.isEmpty()) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, draft);
                    return;
                }
                if ("/api/admin/proposals/ask-ai".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String question = JsonHelper.extractField(body, "question");
                    String reply = adminNgoService.askProposalCopilot(proposalId, question);
                    if (reply.isEmpty()) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, reply);
                    return;
                }
                if ("/api/admin/listings/generate".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String draft = adminNgoService.generateRafiqListingDraft(proposalId);
                    if (draft.isEmpty()) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, draft);
                    return;
                }
                if ("/api/admin/listings/approve-draft".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    String res = adminNgoService.approveAiListingDraft(proposalId, adminName);
                    if (res.isEmpty()) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, res);
                    return;
                }
                if ("/api/admin/listings/publish".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String publicTitle = JsonHelper.extractField(body, "publicTitle");
                    String shortDescription = JsonHelper.extractField(body, "shortDescription");
                    String fullDescription = JsonHelper.extractField(body, "fullDescription");
                    String shuttleInfo = JsonHelper.extractField(body, "shuttleInfo");
                    String ageReq = JsonHelper.extractField(body, "ageReq");
                    String certReq = JsonHelper.extractField(body, "certReq");
                    boolean providesMeals = "true".equalsIgnoreCase(JsonHelper.extractField(body, "providesMeals"));
                    String packingList = JsonHelper.extractField(body, "packingList");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    Programme published = adminNgoService.publishProgrammeListing(
                            proposalId, publicTitle, shortDescription, fullDescription,
                            shuttleInfo, ageReq, certReq, providesMeals, packingList, adminName
                    );
                    if (published == null) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, published.toJson(100));
                    return;
                }
                if ("/api/admin/listings/takedown".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    String reason = JsonHelper.extractField(body, "reason");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    Programme taken = adminNgoService.takeDownProgramme(programmeId, reason, adminName);
                    if (taken == null) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, taken.toJson(100));
                    return;
                }
                if ("/api/admin/listings/republish".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    Programme restored = adminNgoService.republishProgramme(programmeId, adminName);
                    if (restored == null) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, restored.toJson(100));
                    return;
                }
                if ("/api/admin/proposals/archive".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    Proposal p = adminNgoService.archiveProposal(proposalId, JsonHelper.extractField(body, "adminName"));
                    if (p == null) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, p.toJson());
                    return;
                }
                if ("/api/admin/proposals/decide".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String proposalId = JsonHelper.extractField(body, "proposalId");
                    String decision = JsonHelper.extractField(body, "decision");
                    String emailBody = JsonHelper.extractField(body, "emailBody");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    Proposal updated = adminNgoService.decideProposal(proposalId, decision, emailBody, adminName);
                    if (updated == null) sendError(exchange, 404, "Proposal not found.");
                    else sendJson(exchange, 200, updated.toJson());
                    return;
                }
                if ("/api/admin/logistics".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String programmeId = getQueryParam(query, "programmeId");
                    String json = adminNgoService.getProgrammeLogisticsJson(programmeId);
                    if (json.isEmpty()) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/admin/volunteers".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, adminNgoService.getVolunteerDirectoryJson());
                    return;
                }
                if ("/api/admin/volunteers/detail".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String userId = getQueryParam(query, "userId");
                    String json = adminNgoService.getVolunteerDetailJson(userId);
                    if (json.isEmpty()) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/admin/volunteers/excuse-strike".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    Volunteer v = adminNgoService.excuseStrike(userId, JsonHelper.extractField(body, "adminName"));
                    if (v == null) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/admin/volunteers/status".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String newStatus = JsonHelper.extractField(body, "status");
                    int sanctionDays = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "sanctionDays"), 0);
                    String sanctionReason = JsonHelper.extractField(body, "sanctionReason");
                    Volunteer v = adminNgoService.setVolunteerStatus(userId, newStatus, JsonHelper.extractField(body, "adminName"), sanctionDays, sanctionReason);
                    if (v == null) sendError(exchange, 404, "Volunteer not found or invalid status.");
                    else sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/admin/audit-logs".equals(path) && "GET".equalsIgnoreCase(method)) {
                    StringBuilder sb = new StringBuilder("[");
                    int start = Math.max(0, fileManager.auditLogCount - 300);
                    int idx = 0;
                    for (int i = fileManager.auditLogCount - 1; i >= start; i--) {
                        if (idx > 0) sb.append(",");
                        sb.append(fileManager.auditLogs[i].toJson());
                        idx++;
                    }
                    sb.append("]");
                    sendJson(exchange, 200, sb.toString());
                    return;
                }
                if ("/api/admin/settings".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String fullName = JsonHelper.extractField(body, "fullName");
                    String phone = JsonHelper.extractField(body, "phone");
                    String department = JsonHelper.extractField(body, "department");
                    Admin a = adminNgoService.updateAdminSettings(userId, fullName, phone, department, JsonHelper.extractField(body, "adminName"));
                    if (a == null) sendError(exchange, 404, "Admin not found.");
                    else sendJson(exchange, 200, a.toJson());
                    return;
                }
                if ("/api/admin/programme-directory".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, adminNgoService.getProgrammeDirectoryJson());
                    return;
                }
                if ("/api/admin/volunteer-management".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, adminNgoService.getVolunteerManagementJson());
                    return;
                }
                if ("/api/admin/logistics/polish".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    String currentBody = JsonHelper.extractField(body, "body");
                    String instruction = JsonHelper.extractField(body, "instruction");
                    String res = adminNgoService.polishLogisticsEmailWithRafiq(programmeId, currentBody, instruction);
                    if (res.isEmpty()) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, res);
                    return;
                }
                if ("/api/admin/logistics/send".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String programmeId = JsonHelper.extractField(body, "programmeId");
                    String recipient = JsonHelper.extractField(body, "recipientEmail");
                    String emailBody = JsonHelper.extractField(body, "body");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    sendJson(exchange, 200, adminNgoService.dispatchLogisticsEmail(programmeId, recipient, emailBody, adminName));
                    return;
                }
                if ("/api/admin/ngos".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String status = getQueryParam(query, "status");
                    sendJson(exchange, 200, adminNgoService.getNgosJson(status));
                    return;
                }
                // Public application-status check for accountless NGOs (by ROS/SSM number)
                if ("/api/ngos/status".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String ros = getQueryParam(query, "ros");
                    String json = adminNgoService.checkApplicationStatus(ros);
                    if (json.isEmpty()) {
                        sendJson(exchange, 200, "{\"found\":false,\"message\":\"No application found with that ROS/SSM registration number.\"}");
                    } else {
                        sendJson(exchange, 200, json);
                    }
                    return;
                }
                // Proposal status tracking for verified NGOs (by NGO ID)
                if ("/api/ngos/proposals".equals(path) && "GET".equalsIgnoreCase(method)) {
                    sendJson(exchange, 200, adminNgoService.getNgoProposalsJson(getQueryParam(query, "ngoId")));
                    return;
                }
                // Auto-generated public NGO profile (verification, stats, programmes)
                if ("/api/ngos/profile".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String json = adminNgoService.getNgoProfileJson(getQueryParam(query, "ngoId"));
                    if (json.isEmpty()) sendError(exchange, 404, "NGO not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                // Admin edit of NGO public profile details
                if ("/api/admin/ngos/profile".equals(path) && "POST".equalsIgnoreCase(method)) {
                    NGO updated = adminNgoService.updateNgoProfile(
                            JsonHelper.extractField(body, "ngoId"),
                            JsonHelper.extractField(body, "name"),
                            JsonHelper.extractField(body, "mission"),
                            JsonHelper.extractField(body, "location"),
                            JsonHelper.extractField(body, "adminName"));
                    if (updated == null) sendError(exchange, 404, "NGO not found.");
                    else sendJson(exchange, 200, updated.toJson());
                    return;
                }
                // Admin verification dossier for the organisation profile page
                if ("/api/admin/ngos/dossier".equals(path) && "GET".equalsIgnoreCase(method)) {
                    String json = adminNgoService.getNgoVerificationDossierJson(getQueryParam(query, "ngoId"));
                    if (json.isEmpty()) sendError(exchange, 404, "Organisation not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/admin/ngos/status".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String ngoId = JsonHelper.extractField(body, "ngoId");
                    String status = JsonHelper.extractField(body, "status");
                    int sanctionDays = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "sanctionDays"), 0);
                    String sanctionReason = JsonHelper.extractField(body, "sanctionReason");
                    String adminName = JsonHelper.extractField(body, "adminName");
                    NGO updated = adminNgoService.updateNgoStatus(ngoId, status, adminName, sanctionDays, sanctionReason);
                    if (updated == null) sendError(exchange, 404, "Organisation not found.");
                    else sendJson(exchange, 200, updated.toJson());
                    return;
                }

                sendError(exchange, 404, "API endpoint not found: " + path);
            } catch (ProgrammeFullException | DuplicateRegistrationException | RegistrationClosedException e) {
                sendError(exchange, 409, e.getMessage());
            } catch (SuspendedAccountException | UnverifiedProgrammeException e) {
                sendError(exchange, 403, e.getMessage());
            } catch (IncompleteProfileException e) {
                sendError(exchange, 400, e.getMessage());
            } catch (InvalidCredentialsException e) {
                sendError(exchange, 401, e.getMessage());
            } catch (DataPersistenceException e) {
                sendError(exchange, 500, e.getMessage());
            } catch (Exception e) {
                sendError(exchange, 500, "Server error: " + e.getMessage());
            }
        }
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String reqPath = exchange.getRequestURI().getPath();
            if ("/".equals(reqPath) || reqPath.isEmpty()) {
                reqPath = "/member1-discovery/index.html";
            }
            if (reqPath.startsWith("/frontend/")) {
                reqPath = reqPath.substring("/frontend".length());
            }

            File target = new File(frontendRoot, reqPath.substring(1)).getCanonicalFile();
            if (!target.getPath().startsWith(frontendRoot.getPath()) || !target.exists() || target.isDirectory()) {
                String notFound = "<h1>404 Not Found</h1><p><a href=\"/\">Return to MULA Home</a></p>";
                byte[] bytes = notFound.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            }

            String mime = detectMime(target.getName());
            exchange.getResponseHeaders().set("Content-Type", mime);
            byte[] data = readFileBytes(target);
            exchange.sendResponseHeaders(200, data.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(data);
            }
        }

        private String detectMime(String name) {
            String lower = name.toLowerCase();
            if (lower.endsWith(".html")) return "text/html; charset=UTF-8";
            if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
            if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
            if (lower.endsWith(".svg")) return "image/svg+xml";
            if (lower.endsWith(".png")) return "image/png";
            if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
            return "application/octet-stream";
        }

        private byte[] readFileBytes(File f) throws IOException {
            try (FileInputStream fis = new FileInputStream(f);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int read;
                while ((read = fis.read(buf)) != -1) {
                    bos.write(buf, 0, read);
                }
                return bos.toByteArray();
            }
        }
    }

    private static void addCorsHeaders(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        headers.set("Content-Type", "application/json; charset=UTF-8");
    }

    // ===== Admin session (HttpOnly cookie) helpers =====

    /** Extracts the mula_admin_session cookie value from the request, or "" when absent. */
    private static String getSessionCookie(HttpExchange ex) {
        Headers headers = ex.getRequestHeaders();
        String cookieHeader = headers.getFirst("Cookie");
        if (cookieHeader == null || cookieHeader.isEmpty()) return "";
        String[] pairs = cookieHeader.split(";");
        for (int i = 0; i < pairs.length; i++) {
            String pair = pairs[i].trim();
            if (pair.startsWith("mula_admin_session=")) {
                return pair.substring("mula_admin_session=".length()).trim();
            }
        }
        return "";
    }

    /** Adds the Set-Cookie header; Secure is appended for HTTPS requests. */
    private static void setSessionCookie(HttpExchange ex, String cookieValue) {
        String cookie = cookieValue;
        if (ex.getRequestURI().getScheme() != null && "https".equalsIgnoreCase(ex.getRequestURI().getScheme())) {
            cookie += "; Secure";
        }
        ex.getResponseHeaders().add("Set-Cookie", cookie);
    }

    /** Returns the authenticated Admin for this request, or null when no valid session exists. */
    private static Admin getAuthenticatedAdmin(HttpExchange ex) {
        return adminSessionService.validate(getSessionCookie(ex));
    }

    /** Extracts the mula_ngo_session cookie value from the request, or "" when absent. */
    private static String getNgoSessionCookie(HttpExchange ex) {
        Headers headers = ex.getRequestHeaders();
        String cookieHeader = headers.getFirst("Cookie");
        if (cookieHeader == null || cookieHeader.isEmpty()) return "";
        String[] pairs = cookieHeader.split(";");
        for (int i = 0; i < pairs.length; i++) {
            String pair = pairs[i].trim();
            if (pair.startsWith("mula_ngo_session=")) {
                return pair.substring("mula_ngo_session=".length()).trim();
            }
        }
        return "";
    }

    /** Returns the OTP-verified NGO for this request, or null when no valid session exists. */
    private static NGO getAuthenticatedNgo(HttpExchange ex) {
        return ngoSessionService.validate(getNgoSessionCookie(ex));
    }

    private static String readBody(InputStream is) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[2048];
        int n;
        while ((n = is.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toString(StandardCharsets.UTF_8);
    }

    private static String getQueryParam(String query, String key) {
        if (query == null || query.isEmpty()) return "";
        String[] pairs = query.split("&");
        for (int i = 0; i < pairs.length; i++) {
            int eq = pairs[i].indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pairs[i].substring(0, eq), StandardCharsets.UTF_8);
                if (k.equals(key)) {
                    return URLDecoder.decode(pairs[i].substring(eq + 1), StandardCharsets.UTF_8);
                }
            }
        }
        return "";
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange ex, int status, String message) throws IOException {
        sendJson(ex, status, "{\"error\":" + JsonHelper.jsonStr(message) + "}");
    }
}
