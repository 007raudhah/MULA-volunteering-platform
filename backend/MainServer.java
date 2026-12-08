import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import core.FileManager;
import core.GeminiClient;
import exceptions.*;
import models.*;
import services.AdminAndNgoService;
import services.DiscoveryAndRafiqService;
import services.EventCheckInService;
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
    private static File frontendRoot;

    public static void main(String[] args) throws Exception {
        fileManager = new FileManager();
        fileManager.loadAllData();
        geminiClient = new GeminiClient();

        adminNgoService = new AdminAndNgoService(fileManager, geminiClient);
        discoveryService = new DiscoveryAndRafiqService(fileManager, geminiClient);
        discoveryService.setAdminNgoService(adminNgoService);
        userService = new UserAndGovernanceService(fileManager);
        checkInService = new EventCheckInService(fileManager);
        adminNgoService.setCheckInService(checkInService);

        File directFrontend = new File("frontend");
        frontendRoot = directFrontend.exists() ? directFrontend.getCanonicalFile() : new File("../frontend").getCanonicalFile();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/", new ApiHandler());
        server.createContext("/", new StaticFileHandler());
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        // Mirror all tables into SQLite on shutdown so data/mula.db is always complete
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                fileManager.saveAllData();
                System.out.println("[DB] Final SQLite mirror written on shutdown.");
            } catch (Exception e) {
                System.out.println("[DB] Shutdown mirror failed: " + e.getMessage());
            }
        }));

        // Periodic full SQL mirror (every 5 min) — keeps data/mula.db complete even without saves
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "sqlite-mirror");
            t.setDaemon(true);
            return t;
        }).submit(() -> {
            int firstDelay = 3000; // initial mirror shortly after startup
            while (true) {
                try {
                    Thread.sleep(firstDelay);
                    firstDelay = 300000;
                    fileManager.saveAllData();
                    System.out.println("[DB] Full SQLite mirror written (data/mula.db).");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.out.println("[DB] Periodic mirror failed: " + e.getMessage());
                }
            }
        });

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
                    String json = checkInService.generateScannerLink(progId, JsonHelper.extractField(body, "adminName"));
                    if (json.isEmpty()) sendError(exchange, 404, "Programme not found.");
                    else sendJson(exchange, 200, json);
                    return;
                }
                if ("/api/checkin/close-event".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String progId = JsonHelper.extractField(body, "progId");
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
                    Volunteer vol = userService.registerVolunteerAccount(fullName, email, phone, password);
                    sendJson(exchange, 201, vol.toJson());
                    return;
                }
                if ("/api/auth/reset-password".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String newPassword = JsonHelper.extractField(body, "newPassword");
                    boolean ok = userService.resetPassword(email, newPassword);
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
                if ("/api/users/onboarding".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String fullName = JsonHelper.extractField(body, "fullName");
                    String phone = JsonHelper.extractField(body, "phone");
                    String icNumber = JsonHelper.extractField(body, "icNumber");
                    String tshirtSize = JsonHelper.extractField(body, "tshirtSize");
                    String interests = JsonHelper.extractField(body, "interests");
                    String preferredHub = JsonHelper.extractField(body, "preferredHub");
                    int radius = JsonHelper.parseIntSafe(JsonHelper.extractField(body, "travelRadiusKm"), 20);
                    String availability = JsonHelper.extractField(body, "availability");
                    String dietaryPref = JsonHelper.extractField(body, "dietaryPref");
                    String allergies = JsonHelper.extractField(body, "allergies");
                    String dietaryNotes = JsonHelper.extractField(body, "dietaryNotes");
                    Volunteer v = userService.saveOnboarding(userId, fullName, phone, icNumber, tshirtSize,
                            interests, preferredHub, radius, availability, dietaryPref, allergies, dietaryNotes);
                    if (v == null) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, v.toJson());
                    return;
                }
                if ("/api/users/settings".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String userId = JsonHelper.extractField(body, "userId");
                    String fullName = JsonHelper.extractField(body, "fullName");
                    String phone = JsonHelper.extractField(body, "phone");
                    String preferredHub = JsonHelper.extractField(body, "preferredHub");
                    String tshirtSize = JsonHelper.extractField(body, "tshirtSize");
                    String dietaryPref = JsonHelper.extractField(body, "dietaryPref");
                    String allergies = JsonHelper.extractField(body, "allergies");
                    String dietaryNotes = JsonHelper.extractField(body, "dietaryNotes");
                    String interests = JsonHelper.extractField(body, "interests");
                    Volunteer v = userService.updateSettings(userId, fullName, phone, preferredHub, tshirtSize, dietaryPref, allergies, dietaryNotes, interests);
                    if (v == null) sendError(exchange, 404, "Volunteer not found.");
                    else sendJson(exchange, 200, v.toJson());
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
                    NGO ngo = adminNgoService.verifyNgoOtp(ngoId, code);
                    sendJson(exchange, 200, ngo.toJson());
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
                if ("/api/admin/login".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    String password = JsonHelper.extractField(body, "password");
                    String totp = JsonHelper.extractField(body, "totpCode");
                    Admin admin = adminNgoService.verifyAdmin2fa(email, password, totp);
                    sendJson(exchange, 200, admin.toJson());
                    return;
                }
                if ("/api/admin/request-otp".equals(path) && "POST".equalsIgnoreCase(method)) {
                    String email = JsonHelper.extractField(body, "email");
                    sendJson(exchange, 200, adminNgoService.requestAdminOtp(email));
                    return;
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
