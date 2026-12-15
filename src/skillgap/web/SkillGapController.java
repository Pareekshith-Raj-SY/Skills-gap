package skillgap.web;

import com.sun.net.httpserver.HttpExchange;
import skillgap.model.InsForgeException;
import skillgap.model.Priority;
import skillgap.model.RoadmapTask;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;
import skillgap.model.UserSession;
import skillgap.service.AssessmentStore;
import skillgap.service.AuthService;
import skillgap.service.GapAnalysis;
import skillgap.service.ReadinessScorer;
import skillgap.service.RoadmapGenerator;
import skillgap.service.RoleRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Concrete HTTP controller extending BaseController and receiving all collaborators via DI.
 */
public class SkillGapController extends BaseController {
    private final RoleRepository roleRepository;
    private final ReadinessScorer scorer;
    private final RoadmapGenerator roadmapGenerator;
    private final AssessmentStore cloudStore;
    private final AssessmentStore localStore;
    private final AuthService authService;
    private final PageRenderer renderer;

    public SkillGapController(RoleRepository roleRepository,
                              ReadinessScorer scorer,
                              RoadmapGenerator roadmapGenerator,
                              AssessmentStore cloudStore,
                              AssessmentStore localStore,
                              AuthService authService,
                              PageRenderer renderer) {
        this.roleRepository = roleRepository;
        this.scorer = scorer;
        this.roadmapGenerator = roadmapGenerator;
        this.cloudStore = cloudStore;
        this.localStore = localStore;
        this.authService = authService;
        this.renderer = renderer;
    }

    @Override
    protected void handleRequest(HttpExchange ex, Request req, UserSession session) throws IOException {
        String path = req.path();
        if ("/health".equals(path) || "/healthz".equals(path)) {
            sendText(ex, 200, "text/plain; charset=utf-8", "ok");
            return;
        }
        if ("/static/style.css".equals(path)) {
            sendText(ex, 200, "text/css; charset=utf-8", PageRenderer.loadCss());
            return;
        }
        if ("/skill-gap/auth/google".equals(path)) {
            handleGoogleStart(ex, session);
            return;
        }
        if ("/skill-gap/auth/callback".equals(path)) {
            handleGoogleCallback(ex, req, session);
            return;
        }
        if ("/".equals(path) || "/skill-gap".equals(path)) {
            if (req.isPost()) {
                sendText(ex, 405, "text/plain; charset=utf-8", "Method not allowed");
                return;
            }
            renderPage(ex, req, session);
            return;
        }
        if (!req.isPost() || !path.startsWith("/skill-gap/")) {
            sendText(ex, 404, "text/plain; charset=utf-8", "Not found");
            return;
        }

        String flashType = "info";
        String flashMsg;
        try {
            switch (path) {
                case "/skill-gap/rate" -> { flashMsg = handleSingleRate(req, session); flashType = "success"; }
                case "/skill-gap/sample" -> { flashMsg = handleSample(session); flashType = "success"; }
                case "/skill-gap/reset" -> flashMsg = handleReset(session);
                case "/skill-gap/save" -> { flashMsg = handleSave(session); flashType = "success"; }
                case "/skill-gap/notes" -> { flashMsg = handleNotes(req, session); flashType = "success"; }
                case "/skill-gap/generate" -> { flashMsg = handleGenerate(session); flashType = "success"; }
                case "/skill-gap/role" -> { flashMsg = handleCreateRole(req, session); flashType = "success"; }
                case "/skill-gap/task" -> flashMsg = handleTaskAction(req, session);
                case "/skill-gap/task/add" -> { flashMsg = handleAddTask(req, session); flashType = "success"; }
                case "/skill-gap/saved/delete" -> flashMsg = handleDeleteSaved(req, session);
                case "/skill-gap/auth/signin" -> { flashMsg = handleSignIn(req, session); flashType = "success"; }
                case "/skill-gap/auth/signup" -> { flashMsg = handleSignUp(req, session); flashType = "success"; }
                case "/skill-gap/auth/verify" -> { flashMsg = handleVerifyEmail(req, session); flashType = "success"; }
                case "/skill-gap/auth/signout" -> flashMsg = handleSignOut(session);
                default -> {
                    sendText(ex, 404, "text/plain; charset=utf-8", "Not found");
                    return;
                }
            }
        } catch (InsForgeException | IllegalArgumentException e) {
            flashMsg = e.getMessage();
            flashType = "error";
        }
        redirectWithFlash(ex, "/skill-gap", flashMsg, flashType);
    }

    private void renderPage(HttpExchange ex, Request req, UserSession session) throws IOException {
        List<Role> roles = roleRepository.findAll(session);
        if (roles.isEmpty()) {
            sendText(ex, 500, "text/plain; charset=utf-8", "No target roles available.");
            return;
        }

        String catParam = req.param("cat");
        if (!catParam.isEmpty()) {
            session.setSelectedCategory(catParam);
        }

        String roleParam = req.param("role");
        if (!roleParam.isEmpty() && roles.stream().anyMatch(r -> r.getId().equals(roleParam))) {
            session.setSelectedRoleId(roleParam);
        } else if (session.getSelectedRoleId() == null
                || roles.stream().noneMatch(r -> r.getId().equals(session.getSelectedRoleId()))) {
            session.setSelectedRoleId(roles.get(0).getId());
        }

        String filterParam = req.param("filter");
        if (!filterParam.isEmpty()) {
            session.setRoadmapFilter(filterParam);
        }

        Role activeRole = resolveActiveRole(roles, session);
        StudentAssessment assessment = resolveAssessment(session, activeRole);
        GapAnalysis analysis = new GapAnalysis(activeRole, assessment, scorer);

        String html = renderer.render(roles, analysis, session, assessment, req.param("msg"), req.param("msgType"));
        sendText(ex, 200, "text/html; charset=utf-8", html);
    }

    private Role resolveActiveRole(List<Role> roles, UserSession session) {
        return roles.stream()
                .filter(r -> r.getId().equals(session.getSelectedRoleId()))
                .findFirst()
                .orElse(roles.get(0));
    }

    private StudentAssessment resolveAssessment(UserSession session, Role role) {
        StudentAssessment assessment = session.assessmentForRole(role.getId());
        if (session.isAuthenticated() && assessment.getCloudAssessmentId() == null) {
            cloudStore.loadForRole(session, role.getId()).ifPresent(loaded -> {
                session.putAssessment(role.getId(), loaded);
            });
            assessment = session.assessmentForRole(role.getId());
        } else if (!session.isAuthenticated() && assessment.getRatings().isEmpty() && assessment.getTasks().isEmpty()) {
            localStore.loadForRole(session, role.getId()).ifPresent(loaded -> {
                session.putAssessment(role.getId(), loaded);
            });
            assessment = session.assessmentForRole(role.getId());
        }

        if (assessment.getTasks().isEmpty()) {
            GapAnalysis initial = new GapAnalysis(role, assessment, scorer);
            roadmapGenerator.regenerate(initial, assessment);
        }
        return assessment;
    }

    private String handleSingleRate(Request req, UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        String skill = req.param("skill");
        int level = req.intParam("level", 0);
        assessment.rate(skill, level);
        persistIfAuthenticated(session, role, assessment);
        return "Updated " + skill + " to level " + level + ".";
    }

    private String handleSample(UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        Random rnd = new Random(42L + Math.abs(role.getId().hashCode()));
        for (Skill s : role.getSkills()) {
            int sample = Math.max(1, Math.min(5, s.getRequiredLevel() - rnd.nextInt(3)));
            assessment.rate(s.getName(), sample);
        }
        GapAnalysis analysis = new GapAnalysis(role, assessment, scorer);
        roadmapGenerator.regenerate(analysis, assessment);
        persistIfAuthenticated(session, role, assessment);
        return "Populated sample student profile for " + role.getTitle() + ".";
    }

    private String handleReset(UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        assessment.resetRatings(role);
        persistIfAuthenticated(session, role, assessment);
        return "Ratings reset to 0.";
    }

    private String handleSave(UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        GapAnalysis analysis = new GapAnalysis(role, assessment, scorer);
        if (session.isAuthenticated()) {
            cloudStore.save(session, role, assessment, analysis);
            session.replaceSavedSummaries(cloudStore.listSaved(session));
            return "Skill analysis saved to InsForge cloud!";
        }
        localStore.save(session, role, assessment, analysis);
        return "Progress saved locally (sign in to sync to InsForge cloud).";
    }

    private String handleNotes(Request req, UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        assessment.setNotes(req.param("notes"));
        persistIfAuthenticated(session, role, assessment);
        return "Study notes saved.";
    }

    private String handleGenerate(UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        GapAnalysis analysis = new GapAnalysis(role, assessment, scorer);
        int count = roadmapGenerator.regenerate(analysis, assessment);
        persistIfAuthenticated(session, role, assessment);
        return count == 0 ? "All role targets are already met!" : "Generated " + count + " roadmap tasks from your skill gaps.";
    }

    private String handleCreateRole(Request req, UserSession session) {
        String title = req.param("title").trim();
        String category = req.param("category").trim();
        String description = req.param("description").trim();
        List<Skill> skills = new ArrayList<>();
        for (String line : req.param("skills").split("\\R")) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|");
            String name = parts[0].trim();
            if (name.isEmpty()) continue;
            String cat = parts.length > 1 && !parts[1].isBlank() ? parts[1].trim() : "Core";
            int level = parts.length > 2 ? parseInt(parts[2].trim(), 3) : 3;
            Priority prio = parts.length > 3 ? Priority.parse(parts[3].trim()) : Priority.HIGH;
            skills.add(new Skill(name, cat, level, prio));
        }
        if (title.isEmpty() || skills.isEmpty()) {
            throw new IllegalArgumentException("Provide a role title and at least one skill.");
        }
        Role created = roleRepository.createCustomRole(session, title, category, description, skills);
        session.setSelectedCategory("All");
        session.setSelectedRoleId(created.getId());
        return "Created custom role: " + created.getTitle() + ".";
    }

    private String handleTaskAction(Request req, UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        String id = req.param("id");
        String op = req.param("op");
        if ("delete".equals(op)) {
            assessment.removeTask(id);
        } else {
            assessment.findTask(id).ifPresent(RoadmapTask::advanceStatus);
        }
        persistIfAuthenticated(session, role, assessment);
        return "Roadmap updated.";
    }

    private String handleAddTask(Request req, UserSession session) {
        Role role = resolveActiveRole(roleRepository.findAll(session), session);
        StudentAssessment assessment = resolveAssessment(session, role);
        String title = req.param("title").trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("Task title is required.");
        }
        RoadmapTask task = new RoadmapTask(
                UUID.randomUUID().toString(),
                req.param("skill"),
                title,
                req.param("url"),
                req.intParam("hours", 6),
                Priority.parse(req.param("priority")),
                TaskStatus.TODO
        );
        assessment.addTask(task);
        persistIfAuthenticated(session, role, assessment);
        return "Task added to roadmap.";
    }

    private String handleDeleteSaved(Request req, UserSession session) {
        String id = req.param("id");
        cloudStore.deleteSaved(session, id);
        session.replaceSavedSummaries(cloudStore.listSaved(session));
        return "Deleted saved analysis.";
    }

    private String handleSignIn(Request req, UserSession session) {
        authService.signIn(session, req.param("email").trim(), req.param("password"));
        session.replaceSavedSummaries(cloudStore.listSaved(session));
        return "Signed in and synced with InsForge!";
    }

    private String handleSignUp(Request req, UserSession session) {
        boolean needsOtp = authService.signUp(
                session,
                req.param("name").trim(),
                req.param("email").trim(),
                req.param("password")
        );
        if (needsOtp) {
            return "Account created! Open Sign In / Sync to enter your 6-digit verification code.";
        }
        session.replaceSavedSummaries(cloudStore.listSaved(session));
        return "Account created and signed in!";
    }

    private String handleVerifyEmail(Request req, UserSession session) {
        authService.verifyEmail(session, session.getPendingVerifyEmail(), req.param("otp").trim());
        session.replaceSavedSummaries(cloudStore.listSaved(session));
        return "Email verified! Your analyses are synced with InsForge.";
    }

    private String handleSignOut(UserSession session) {
        authService.signOut(session);
        return "Signed out.";
    }

    private void handleGoogleStart(HttpExchange ex, UserSession session) throws IOException {
        try {
            String host = ex.getRequestHeaders().getFirst("Host");
            if (host == null || host.isBlank()) host = "localhost:8080";
            String proto = ex.getRequestHeaders().getFirst("X-Forwarded-Proto");
            if (proto == null || proto.isBlank()) {
                proto = (host.startsWith("localhost") || host.startsWith("127.0.0.1")) ? "http" : "https";
            }
            String callbackUrl = proto + "://" + host + "/skill-gap/auth/callback";
            String authUrl = authService.startGoogleOAuth(session, callbackUrl);
            redirect(ex, authUrl);
        } catch (InsForgeException e) {
            redirectWithFlash(ex, "/skill-gap", e.getMessage(), "error");
        }
    }

    private void handleGoogleCallback(HttpExchange ex, Request req, UserSession session) throws IOException {
        String code = req.param("insforge_code");
        if (code.isBlank()) code = req.param("code");
        if (code.isBlank()) {
            String err = req.param("error_description");
            if (err.isBlank()) err = req.param("error");
            redirectWithFlash(ex, "/skill-gap", err.isBlank() ? "Google sign-in was canceled." : err, "error");
            return;
        }
        try {
            authService.completeOAuth(session, code);
            session.replaceSavedSummaries(cloudStore.listSaved(session));
            redirectWithFlash(ex, "/skill-gap", "Signed in with Google! Synced with InsForge.", "success");
        } catch (InsForgeException e) {
            redirectWithFlash(ex, "/skill-gap", e.getMessage(), "error");
        }
    }

    private void persistIfAuthenticated(UserSession session, Role role, StudentAssessment assessment) {
        if (session.isAuthenticated()) {
            GapAnalysis analysis = new GapAnalysis(role, assessment, scorer);
            cloudStore.save(session, role, assessment, analysis);
            session.replaceSavedSummaries(cloudStore.listSaved(session));
        }
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
