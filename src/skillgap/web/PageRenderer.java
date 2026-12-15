package skillgap.web;

import skillgap.model.Priority;
import skillgap.model.RoadmapTask;
import skillgap.model.Role;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;
import skillgap.model.UserSession;
import skillgap.service.GapAnalysis;
import skillgap.util.Html;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Server-side HTML renderer building the full Skill GAP UI from Java OOP domain models.
 */
public class PageRenderer {
    private static final String[] LEVEL_LABELS = {"None", "Aware", "Basic", "Interm.", "Proficient", "Expert"};
    private final RadarChart radar = new RadarChart();

    public String render(List<Role> roles, GapAnalysis analysis, UserSession session,
                         StudentAssessment assessment, String flash, String flashType) {
        Role activeRole = analysis.role();
        StringBuilder h = new StringBuilder(24_000);
        h.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
         .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
         .append("<title>Skill Gap Student Analysis Performance</title>")
         .append("<link rel=\"preconnect\" href=\"https://fonts.googleapis.com\">")
         .append("<link rel=\"preconnect\" href=\"https://fonts.gstatic.com\" crossorigin>")
         .append("<link href=\"https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;600;700&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap\" rel=\"stylesheet\">")
         .append("<link rel=\"stylesheet\" href=\"/static/style.css\">")
         .append("</head><body><div class=\"bg-grid\" aria-hidden=\"true\"></div>");

        renderTopbar(h, roles, session);

        h.append("<main id=\"top\" class=\"container main-shell\">");
        if (flash != null && !flash.isBlank()) {
            String css = ("error".equals(flashType) || "success".equals(flashType)) ? flashType : "info";
            h.append("<div class=\"flash-banner ").append(css).append("\" role=\"status\">")
             .append(Html.esc(flash)).append("</div>");
        }

        renderHeroAndRoles(h, roles, activeRole, session);
        renderKpiSection(h, analysis);

        h.append("<section class=\"analysis-grid\">");
        renderSkillMatrix(h, analysis);
        renderVisualSidebar(h, analysis, assessment);
        h.append("</section>");

        renderRoadmap(h, analysis, session, assessment);
        renderOopFooterBanner(h);
        h.append("</main>");

        h.append("<footer class=\"footer\"><div class=\"container footer-inner\">")
         .append("<span>Skill Gap Student Analysis Performance &bull; Built by <strong>Pareekshith Raj</strong> &bull; Pure Java 21 OOP (JDK HttpServer) &amp; InsForge</span>")
         .append("<a href=\"https://insforge.dev\" target=\"_blank\" rel=\"noopener noreferrer\">Powered by InsForge</a>")
         .append("</div></footer></body></html>");
        return h.toString();
    }

    private void renderTopbar(StringBuilder h, List<Role> roles, UserSession session) {
        h.append("<header class=\"topbar\"><div class=\"container topbar-inner\">")
         .append("<a href=\"/skill-gap\" class=\"brand\" aria-label=\"Skill GAP Home\">")
         .append("<span class=\"brand-mark\" aria-hidden=\"true\">")
         .append("<svg width=\"22\" height=\"22\" viewBox=\"0 0 24 24\" fill=\"none\">")
         .append("<path d=\"M12 2L21 7V17L12 22L3 17V7L12 2Z\" stroke=\"currentColor\" stroke-width=\"2.1\" stroke-linejoin=\"round\"/>")
         .append("<path d=\"M12 7L17 10V15.5L12 18.5L7 15.5V10L12 7Z\" fill=\"currentColor\" fill-opacity=\"0.22\" stroke=\"currentColor\" stroke-width=\"1.6\"/>")
         .append("</svg></span>")
         .append("<span class=\"brand-text\"><strong>Skill Gap</strong><small>Student Analysis Performance</small></span></a>");

        h.append("<div class=\"topbar-actions\">");
        if (session.isAuthenticated()) {
            h.append("<div class=\"sync-pill synced\"><span class=\"sync-dot\"></span><span>Synced to InsForge</span></div>");
            renderSavedAnalysesPopover(h, roles, session);
        } else {
            h.append("<div class=\"sync-pill\"><span class=\"sync-dot\"></span><span>Guest Mode (InsForge Ready)</span></div>");
        }

        renderCustomRolePopover(h);
        renderAuthControls(h, session);
        h.append("</div></div></header>");
    }

    private void renderSavedAnalysesPopover(StringBuilder h, List<Role> roles, UserSession session) {
        List<UserSession.SavedSummary> saved = session.getSavedSummaries();
        h.append("<details class=\"pop-details\"><summary class=\"btn btn-ghost btn-sm\">")
         .append("Saved Analyses <span class=\"badge-count\">").append(saved.size()).append("</span></summary>")
         .append("<div class=\"pop-card\">")
         .append("<span class=\"eyebrow\">InsForge Database</span>")
         .append("<h3 style=\"margin:0 0 0.75rem;\">Your Saved Skill Analyses</h3>");

        if (saved.isEmpty()) {
            h.append("<div class=\"empty-state\">No saved analyses yet. Rate a role and click Save to Cloud!</div>");
        } else {
            h.append("<div class=\"saved-list\">");
            for (UserSession.SavedSummary item : saved) {
                String title = roles.stream()
                        .filter(r -> r.getId().equals(item.roleId()))
                        .map(Role::getTitle)
                        .findFirst()
                        .orElse("Saved Role");
                h.append("<div class=\"saved-item\"><div><strong>").append(Html.esc(title)).append("</strong>")
                 .append("<div class=\"mono-meta\">Readiness: ").append(item.readinessScore()).append("%</div></div>")
                 .append("<div class=\"saved-actions\">")
                 .append("<a class=\"btn btn-secondary btn-xs\" href=\"/skill-gap?role=")
                 .append(Html.urlEncode(item.roleId())).append("\">Open</a>")
                 .append("<form method=\"post\" action=\"/skill-gap/saved/delete\">")
                 .append("<input type=\"hidden\" name=\"id\" value=\"").append(Html.esc(item.assessmentId())).append("\">")
                 .append("<button class=\"btn btn-ghost btn-xs\" type=\"submit\">Delete</button></form>")
                 .append("</div></div>");
            }
            h.append("</div>");
        }
        h.append("</div></details>");
    }

    private void renderCustomRolePopover(StringBuilder h) {
        h.append("<details class=\"pop-details\"><summary class=\"btn btn-secondary btn-sm\">+ Custom Role</summary>")
         .append("<div class=\"pop-card pop-card-lg\">")
         .append("<span class=\"eyebrow\">Custom Benchmark</span>")
         .append("<h3 style=\"margin:0 0 0.25rem;\">Create a Custom Target Role</h3>")
         .append("<p style=\"margin:0 0 0.9rem;font-size:0.84rem;color:var(--ink-secondary);\">")
         .append("Saved to InsForge when signed in, or in session memory as a guest.</p>")
         .append("<form method=\"post\" action=\"/skill-gap/role\" class=\"stack-form\">")
         .append("<div class=\"form-row\">")
         .append("<div class=\"field\"><label>Role Title</label><input name=\"title\" required maxlength=\"60\" placeholder=\"e.g., Embedded Systems Engineer\"></div>")
         .append("<div class=\"field\"><label>Category</label><select name=\"category\">")
         .append("<option>Engineering</option><option>Data &amp; AI</option><option>Cloud &amp; DevOps</option>")
         .append("<option>Security</option><option>Product &amp; Design</option></select></div></div>")
         .append("<div class=\"field\"><label>Role Summary</label>")
         .append("<input name=\"description\" required maxlength=\"160\" placeholder=\"Build real-time firmware and reliable services.\"></div>")
         .append("<div class=\"field\"><label>Required Skills (one per line: Name | Category | Level 1-5 | critical/high/medium)</label>")
         .append("<textarea name=\"skills\" rows=\"4\" required placeholder=\"System Architecture | Architecture | 4 | critical&#10;Core Programming | Core | 4 | high&#10;Testing &amp; Tooling | Tools | 3 | medium\"></textarea></div>")
         .append("<button class=\"btn btn-primary btn-block\" type=\"submit\">Save Target Role</button>")
         .append("</form></div></details>");
    }

    private void renderAuthControls(StringBuilder h, UserSession session) {
        if (session.isAuthenticated()) {
            String label = session.getDisplayName();
            String initial = label.isBlank() ? "S" : label.substring(0, 1).toUpperCase(Locale.ROOT);
            h.append("<div class=\"user-chip\" title=\"").append(Html.esc(session.getEmail())).append("\">")
             .append("<span class=\"user-avatar\">").append(Html.esc(initial)).append("</span>")
             .append("<span>").append(Html.esc(label)).append("</span></div>")
             .append("<form method=\"post\" action=\"/skill-gap/auth/signout\" style=\"margin:0;\">")
             .append("<button class=\"btn btn-ghost btn-sm\" type=\"submit\">Sign Out</button></form>");
            return;
        }

        String openAttr = session.getPendingVerifyEmail().isEmpty() ? "" : " open";
        h.append("<details class=\"pop-details\"").append(openAttr).append("><summary class=\"btn btn-primary btn-sm\">Sign In / Sync</summary>")
         .append("<div class=\"pop-card\">")
         .append("<span class=\"eyebrow\">InsForge Cloud Sync</span>")
         .append("<h3 style=\"margin:0 0 0.25rem;\">Sign in to save your progress</h3>")
         .append("<p style=\"margin:0 0 0.9rem;font-size:0.84rem;color:var(--ink-secondary);\">")
         .append("Persist skill ratings, roadmaps, and custom roles in InsForge.</p>");

        if (!session.getPendingVerifyEmail().isEmpty()) {
            h.append("<form method=\"post\" action=\"/skill-gap/auth/verify\" class=\"stack-form\">")
             .append("<p style=\"margin:0;font-size:0.84rem;\">Enter the 6-digit verification code sent to <strong>")
             .append(Html.esc(session.getPendingVerifyEmail())).append("</strong>.</p>")
             .append("<div class=\"field\"><label>6-Digit Code</label>")
             .append("<input name=\"otp\" pattern=\"[0-9]{6}\" maxlength=\"6\" required placeholder=\"123456\"></div>")
             .append("<button class=\"btn btn-primary btn-block\" type=\"submit\">Verify &amp; Sign In</button></form>");
        } else {
            h.append("<a class=\"btn btn-oauth btn-block\" href=\"/skill-gap/auth/google\">")
             .append("<span>G</span> Continue with Google</a>")
             .append("<div class=\"auth-divider\"><span>or with email</span></div>")
             .append("<form method=\"post\" action=\"/skill-gap/auth/signin\" class=\"stack-form\">")
             .append("<div class=\"field\"><label>Email</label><input name=\"email\" type=\"email\" required placeholder=\"student@university.edu\"></div>")
             .append("<div class=\"field\"><label>Password</label><input name=\"password\" type=\"password\" minlength=\"6\" required placeholder=\"••••••••\"></div>")
             .append("<button class=\"btn btn-primary btn-block\" type=\"submit\">Sign In</button></form>")
             .append("<details class=\"drawer-panel\"><summary>Create a new InsForge account</summary>")
             .append("<form method=\"post\" action=\"/skill-gap/auth/signup\" class=\"stack-form\">")
             .append("<div class=\"field\"><label>Full Name</label><input name=\"name\" required placeholder=\"Alex Rivera\"></div>")
             .append("<div class=\"field\"><label>Email</label><input name=\"email\" type=\"email\" required placeholder=\"student@university.edu\"></div>")
             .append("<div class=\"field\"><label>Password (min 6 chars)</label><input name=\"password\" type=\"password\" minlength=\"6\" required></div>")
             .append("<button class=\"btn btn-secondary btn-block\" type=\"submit\">Create Account</button></form></details>");
        }
        h.append("</div></details>");
    }

    private void renderHeroAndRoles(StringBuilder h, List<Role> roles, Role activeRole, UserSession session) {
        h.append("<section class=\"hero-panel\"><div class=\"hero-head\"><div>")
         .append("<span class=\"eyebrow\">Student Career Readiness Engine</span>")
         .append("<h1>Benchmark your skills &amp; close the gap faster.</h1>")
         .append("<p class=\"hero-sub\">Select your target role, rate your current proficiency from 0–5, and generate an actionable learning roadmap powered by Java OOP &amp; InsForge.</p></div>")
         .append("<div class=\"hero-quick-actions\">")
         .append(postBtn("/skill-gap/sample", "Try Sample Student", "btn-secondary"))
         .append(postBtn("/skill-gap/reset", "Reset Ratings", "btn-ghost"))
         .append(postBtn("/skill-gap/save", session.isAuthenticated() ? "Save to Cloud" : "Save Progress", "btn-primary"))
         .append("</div></div>");

        Set<String> categories = new LinkedHashSet<>();
        categories.add("All");
        for (Role r : roles) categories.add(r.getCategory());

        String activeCat = session.getSelectedCategory();
        h.append("<div class=\"category-bar\" role=\"tablist\" aria-label=\"Filter target roles by category\">");
        for (String cat : categories) {
            boolean selected = cat.equals(activeCat);
            h.append("<a class=\"cat-chip").append(selected ? " active" : "")
             .append("\" href=\"/skill-gap?cat=").append(Html.urlEncode(cat)).append("\">")
             .append(Html.esc(cat)).append("</a>");
        }
        h.append("</div>");

        List<Role> visibleRoles = "All".equals(activeCat)
                ? roles
                : roles.stream().filter(r -> r.getCategory().equals(activeCat)).toList();

        h.append("<div class=\"role-grid\">");
        for (Role r : visibleRoles) {
            boolean isSelected = r.getId().equals(activeRole.getId());
            h.append("<a class=\"role-card").append(isSelected ? " active" : "")
             .append("\" href=\"/skill-gap?role=").append(Html.urlEncode(r.getId())).append("\">")
             .append("<div class=\"role-card-top\"><span class=\"pill ")
             .append(r.isSystemRole() ? "pill-indigo" : "pill-high").append("\">")
             .append(Html.esc(r.isSystemRole() ? r.getCategory() : "Custom")).append("</span>")
             .append("<span class=\"mono-meta\">").append(r.getSkills().size()).append(" skills</span></div>")
             .append("<h3>").append(Html.esc(r.getTitle())).append("</h3>")
             .append("<p>").append(Html.esc(r.getDescription())).append("</p></a>");
        }
        h.append("</div></section>");
    }

    private void renderKpiSection(StringBuilder h, GapAnalysis a) {
        Role role = a.role();
        double circumference = 2.0 * Math.PI * 35.0;
        double offset = circumference - (a.readinessScore() / 100.0) * circumference;
        String strokeColor = a.readinessScore() >= 80 ? "#10b981" : (a.readinessScore() >= 50 ? "#4f46e5" : "#f59e0b");
        int taskPct = a.tasksTotal() == 0 ? 0 : (int) Math.round((100.0 * a.tasksCompleted()) / a.tasksTotal());

        h.append("<section class=\"kpi-section\" aria-label=\"Skill readiness metrics\">")
         .append("<div class=\"selected-role-banner\"><div class=\"role-banner-meta\">")
         .append("<span class=\"pill pill-indigo\">").append(Html.esc(role.getCategory())).append("</span>")
         .append("<span class=\"pill pill-neutral\">").append(Html.esc(role.getLevel())).append("</span>")
         .append("<span class=\"mono-meta\">").append(Html.esc(role.getSalaryRange())).append("</span></div>")
         .append("<h2>").append(Html.esc(role.getTitle())).append("</h2>")
         .append("<p>").append(Html.esc(role.getDescription())).append("</p></div>");

        h.append("<div class=\"kpi-grid\">")
         .append("<article class=\"kpi-card kpi-readiness\"><div class=\"kpi-ring-wrap\">")
         .append("<svg class=\"ring-svg\" viewBox=\"0 0 84 84\" aria-hidden=\"true\">")
         .append("<circle class=\"ring-track\" cx=\"42\" cy=\"42\" r=\"35\" />")
         .append(String.format(Locale.US,
                 "<circle class=\"ring-progress\" cx=\"42\" cy=\"42\" r=\"35\" style=\"stroke:%s;stroke-dashoffset:%.2f;\" />",
                 strokeColor, offset))
         .append("</svg><span class=\"ring-label\">").append(a.readinessScore()).append("%</span></div>")
         .append("<div><span class=\"kpi-label\">Readiness Score</span>")
         .append("<strong class=\"kpi-value\">").append(Html.esc(a.readinessLabel())).append("</strong>")
         .append("<p class=\"kpi-hint\">Weighted by skill priority</p></div></article>")

         .append("<article class=\"kpi-card\"><span class=\"kpi-label\">Skill Gaps Found</span>")
         .append("<strong class=\"kpi-value mono\">").append(a.gapCount()).append(" / ").append(a.rows().size()).append("</strong>")
         .append("<p class=\"kpi-hint\">").append(a.criticalGaps()).append(a.criticalGaps() == 1 ? " critical priority" : " critical priorities")
         .append(" below target</p></article>")

         .append("<article class=\"kpi-card\"><span class=\"kpi-label\">Estimated Study Time</span>")
         .append("<strong class=\"kpi-value mono\">").append(a.estimatedHours()).append("h</strong>")
         .append("<p class=\"kpi-hint\">Focused hours to reach benchmark</p></article>")

         .append("<article class=\"kpi-card\"><span class=\"kpi-label\">Roadmap Progress</span>")
         .append("<strong class=\"kpi-value mono\">").append(a.tasksCompleted()).append(" / ").append(a.tasksTotal()).append("</strong>")
         .append("<div class=\"mini-progress-track\"><div class=\"mini-progress-fill\" style=\"width:")
         .append(taskPct).append("%\"></div></div></article>")
         .append("</div></section>");
    }

    private void renderSkillMatrix(StringBuilder h, GapAnalysis a) {
        h.append("<div class=\"panel matrix-panel\"><div class=\"panel-header\"><div>")
         .append("<h3>Skill Proficiency Matrix</h3>")
         .append("<p>Rate your current mastery (0 = None, 5 = Expert) against the role target.</p></div>")
         .append("<div class=\"legend-inline\">")
         .append("<span class=\"legend-chip\"><span class=\"dot dot-met\"></span>Met</span>")
         .append("<span class=\"legend-chip\"><span class=\"dot dot-warn\"></span>Small Gap</span>")
         .append("<span class=\"legend-chip\"><span class=\"dot dot-danger\"></span>Critical Gap</span>")
         .append("</div></div><div class=\"skill-matrix-list\">");

        for (GapAnalysis.Row row : a.rows()) {
            var skill = row.skill();
            int current = row.currentLevel();
            int target = skill.getRequiredLevel();
            int diff = current - target;
            String badgeText = diff >= 0 ? "Target Met ✓" : ("Gap " + diff + " (Target Lv " + target + ")");

            h.append("<div class=\"skill-row ").append(row.gapLevel().rowCss()).append("\">")
             .append("<div class=\"skill-row-top\"><div class=\"skill-title-group\">")
             .append("<span class=\"skill-name\">").append(Html.esc(skill.getName())).append("</span>")
             .append("<span class=\"pill pill-neutral\">").append(Html.esc(skill.getCategory())).append("</span>")
             .append("<span class=\"pill pill-").append(skill.getPriority().cssClass()).append("\">")
             .append(Html.esc(skill.getPriority().label())).append("</span></div>")
             .append("<span class=\"skill-gap-badge ").append(row.gapLevel().badgeCss()).append("\">")
             .append(Html.esc(badgeText)).append("</span></div>");

            h.append("<form method=\"post\" action=\"/skill-gap/rate\" class=\"rating-bar\">")
             .append("<input type=\"hidden\" name=\"skill\" value=\"").append(Html.esc(skill.getName())).append("\">");
            for (int lv = 0; lv <= 5; lv++) {
                String cls = "rate-btn" + (current == lv ? " selected" : "") + (target == lv ? " is-target" : "");
                h.append("<button class=\"").append(cls).append("\" name=\"level\" value=\"").append(lv)
                 .append("\" type=\"submit\"><strong>").append(lv).append("</strong><span>")
                 .append(LEVEL_LABELS[lv]).append("</span></button>");
            }
            h.append("</form></div>");
        }
        h.append("</div></div>");
    }

    private void renderVisualSidebar(StringBuilder h, GapAnalysis a, StudentAssessment assessment) {
        h.append("<aside class=\"panel visual-panel\"><div class=\"panel-header\"><div>")
         .append("<h3>Competency Radar</h3><p>Current skill footprint vs. target benchmark</p></div></div>")
         .append("<div class=\"radar-wrap\">").append(radar.render(a))
         .append("<div class=\"radar-legend\"><span><i class=\"swatch swatch-target\"></i>Target Role</span>")
         .append("<span><i class=\"swatch swatch-current\"></i>Your Level</span></div></div>");

        h.append("<div class=\"category-breakdown\"><h4>Category Mastery</h4><div class=\"category-bars\">");
        for (GapAnalysis.CategoryStat stat : a.categoryStats()) {
            h.append("<div class=\"cat-bar-item\"><div class=\"cat-bar-head\"><span>")
             .append(Html.esc(stat.category())).append("</span><span class=\"mono\">")
             .append(stat.masteryPercent()).append("%</span></div>")
             .append("<div class=\"cat-track\"><div class=\"cat-fill\" style=\"width:")
             .append(stat.masteryPercent()).append("%\"></div></div></div>");
        }
        h.append("</div></div>");

        h.append("<form method=\"post\" action=\"/skill-gap/notes\" class=\"notes-box\">")
         .append("<label for=\"assessmentNotes\">Personal Study Notes</label>")
         .append("<textarea id=\"assessmentNotes\" name=\"notes\" rows=\"3\" maxlength=\"2000\" placeholder=\"e.g., Focusing on PostgreSQL indexing &amp; REST auth before interviews...\">")
         .append(Html.esc(assessment.getNotes())).append("</textarea>")
         .append("<button class=\"btn btn-secondary btn-sm\" type=\"submit\">Save Notes</button></form></aside>");
    }

    private void renderRoadmap(StringBuilder h, GapAnalysis a, UserSession session, StudentAssessment assessment) {
        String filter = session.getRoadmapFilter();
        h.append("<section class=\"panel roadmap-panel\"><div class=\"panel-header\"><div>")
         .append("<h3>Personalized Learning Roadmap</h3>")
         .append("<p>Prioritized study plan derived from your largest skill gaps.</p></div>")
         .append("<div class=\"roadmap-controls\"><div class=\"filter-pills\" role=\"tablist\">");
        filterPill(h, "all", "All", filter);
        for (TaskStatus st : TaskStatus.values()) {
            filterPill(h, st.dbValue(), st.label(), filter);
        }
        h.append("</div>").append(postBtn("/skill-gap/generate", "Generate from Gaps", "btn-primary"))
         .append("</div></div>");

        List<RoadmapTask> filtered = assessment.getTasks().stream()
                .filter(t -> "all".equals(filter) || t.getStatus().dbValue().equalsIgnoreCase(filter))
                .toList();

        h.append("<div class=\"roadmap-list\">");
        if (filtered.isEmpty()) {
            h.append("<div class=\"empty-state\">")
             .append(assessment.getTasks().isEmpty()
                     ? "No skill gaps in this roadmap yet — rate skills or click <strong>Generate from Gaps</strong>."
                     : "No tasks match this status filter.")
             .append("</div>");
        } else {
            for (RoadmapTask task : filtered) {
                boolean done = task.getStatus() == TaskStatus.COMPLETED;
                String safeUrl = Html.safeUrl(task.getResourceUrl());
                h.append("<article class=\"task-card").append(done ? " is-completed" : "").append("\"><div>")
                 .append("<div class=\"task-top\"><span class=\"pill pill-").append(task.getPriority().cssClass()).append("\">")
                 .append(Html.esc(task.getPriority().label())).append("</span>")
                 .append("<span class=\"mono-meta\">").append(task.getEstimatedHours()).append("h</span></div>")
                 .append("<h4 class=\"task-title\">").append(Html.esc(task.getTitle())).append("</h4>")
                 .append("<div class=\"task-skill\">Skill: ").append(Html.esc(task.getSkillName())).append("</div></div>");

                h.append("<div class=\"task-footer\">")
                 .append("<form method=\"post\" action=\"/skill-gap/task\">")
                 .append("<input type=\"hidden\" name=\"id\" value=\"").append(Html.esc(task.getId())).append("\">")
                 .append("<button name=\"op\" value=\"advance\" class=\"status-pill-btn ")
                 .append(task.getStatus().cssClass()).append("\" title=\"Click to advance status\" type=\"submit\">")
                 .append(Html.esc(task.getStatus().label())).append("</button></form>")
                 .append("<div style=\"display:flex;gap:0.4rem;align-items:center;\">");
                if (!safeUrl.isEmpty()) {
                    h.append("<a class=\"btn btn-ghost btn-xs\" href=\"").append(Html.esc(safeUrl))
                     .append("\" target=\"_blank\" rel=\"noopener noreferrer\">Resource &#8599;</a>");
                }
                h.append("<form method=\"post\" action=\"/skill-gap/task\">")
                 .append("<input type=\"hidden\" name=\"id\" value=\"").append(Html.esc(task.getId())).append("\">")
                 .append("<button name=\"op\" value=\"delete\" class=\"btn btn-ghost btn-xs\" type=\"submit\" title=\"Remove task\">&times;</button></form>")
                 .append("</div></div></article>");
            }
        }
        h.append("</div>");

        h.append("<details class=\"drawer-panel\"><summary>+ Add Custom Learning Task</summary>")
         .append("<form method=\"post\" action=\"/skill-gap/task/add\" class=\"stack-form\">")
         .append("<div class=\"form-row\"><div class=\"field\"><label>Skill</label><select name=\"skill\">");
        for (GapAnalysis.Row r : a.rows()) {
            h.append("<option>").append(Html.esc(r.skill().getName())).append("</option>");
        }
        h.append("</select></div><div class=\"field\"><label>Task Title</label>")
         .append("<input name=\"title\" required maxlength=\"100\" placeholder=\"e.g., Build a CRUD API with RLS policies\"></div></div>")
         .append("<div class=\"form-row\"><div class=\"field\"><label>Estimated Hours</label>")
         .append("<input name=\"hours\" type=\"number\" min=\"1\" max=\"200\" value=\"6\" required></div>")
         .append("<div class=\"field\"><label>Priority</label><select name=\"priority\">");
        for (Priority p : Priority.values()) {
            h.append("<option value=\"").append(p.dbValue()).append("\"")
             .append(p == Priority.HIGH ? " selected" : "").append(">")
             .append(Html.esc(p.label())).append("</option>");
        }
        h.append("</select></div></div><div class=\"field\"><label>Resource URL (optional)</label>")
         .append("<input name=\"url\" type=\"url\" placeholder=\"https://developer.mozilla.org/...\"></div>")
         .append("<button class=\"btn btn-primary btn-sm\" type=\"submit\">Add to Roadmap</button></form></details></section>");
    }

    private void renderOopFooterBanner(StringBuilder h) {
        h.append("<section class=\"oop-strip\">")
         .append("<strong>Java OOP Architecture:</strong> ")
         .append("Abstraction (<code>BaseEntity</code>, <code>BaseController</code>) &bull; ")
         .append("Inheritance (<code>Role</code>, <code>RoadmapTask</code>, <code>StudentAssessment</code>, <code>SkillGapController</code>) &bull; ")
         .append("Polymorphism &amp; Interfaces (<code>RoleRepository</code> &rarr; <code>InsForgeRoleRepository</code> / <code>InMemoryRoleRepository</code>; ")
         .append("<code>AssessmentStore</code> &rarr; <code>InsForgeAssessmentStore</code> / <code>LocalFileAssessmentStore</code>; ")
         .append("<code>ReadinessScorer</code> &rarr; <code>WeightedReadinessScorer</code>) &bull; ")
         .append("Encapsulation &amp; Enums with Behavior (<code>Priority</code>, <code>TaskStatus</code>, <code>GapLevel</code>) &bull; ")
         .append("Composition &amp; Nested Classes (<code>GapAnalysis.Row</code>, <code>GapAnalysis.CategoryStat</code>)")
         .append("</section>");
    }

    private void filterPill(StringBuilder h, String value, String label, String active) {
        h.append("<a class=\"filter-pill").append(value.equalsIgnoreCase(active) ? " active" : "")
         .append("\" href=\"/skill-gap?filter=").append(Html.urlEncode(value)).append("\">")
         .append(Html.esc(label)).append("</a>");
    }

    private String postBtn(String action, String label, String btnClass) {
        return "<form method=\"post\" action=\"" + action + "\"><button class=\"btn " + btnClass + " btn-sm\" type=\"submit\">"
                + Html.esc(label) + "</button></form>";
    }

    public static String loadCss() throws IOException {
        try (InputStream in = PageRenderer.class.getResourceAsStream("style.css")) {
            if (in == null) throw new IOException("Missing style.css resource");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
