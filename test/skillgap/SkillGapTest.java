package skillgap;

import skillgap.model.BaseEntity;
import skillgap.model.GapLevel;
import skillgap.model.Priority;
import skillgap.model.RoadmapTask;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;
import skillgap.model.UserSession;
import skillgap.service.GapAnalysis;
import skillgap.service.InMemoryRoleRepository;
import skillgap.service.LocalFileAssessmentStore;
import skillgap.service.ReadinessScorer;
import skillgap.service.RoadmapGenerator;
import skillgap.service.RoleRepository;
import skillgap.service.WeightedReadinessScorer;
import skillgap.util.Html;
import skillgap.util.Json;
import skillgap.web.PageRenderer;
import skillgap.web.RadarChart;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Pure-Java unit test suite covering all OOP models, services, JSON, and HTML/SVG rendering. */
public class SkillGapTest {
    public static void main(String[] args) throws Exception {
        testEncapsulationAndEnums();
        testInheritanceAndPolymorphism();
        testWeightedScoringAndGapAnalysis();
        testRoadmapGenerationAndLifecycle();
        testLocalSerializationStore();
        testJsonRoundTrip();
        testRenderingAndXssEscaping();
        System.out.println("ALL SKILL-GAP OOP TESTS PASSED");
    }

    private static void testEncapsulationAndEnums() {
        Skill clamped = new Skill("Java", "Core", 99, Priority.CRITICAL);
        assertEquals(5, clamped.getRequiredLevel(), "Skill level clamped to MAX_LEVEL");
        assertEquals(1.5, Priority.CRITICAL.weight(), "Critical priority weight");
        assertEquals(TaskStatus.IN_PROGRESS, TaskStatus.TODO.next(), "Status next from TODO");
        assertEquals(TaskStatus.COMPLETED, TaskStatus.IN_PROGRESS.next(), "Status next from IN_PROGRESS");
        assertEquals(TaskStatus.TODO, TaskStatus.COMPLETED.next(), "Status wraps to TODO");
        assertEquals(GapLevel.CRITICAL, GapLevel.of(1, Priority.CRITICAL), "Critical priority gap level");
        assertEquals(GapLevel.SMALL, GapLevel.of(1, Priority.MEDIUM), "Small gap level");
        assertEquals(GapLevel.MET, GapLevel.of(0, Priority.CRITICAL), "Met gap level");
    }

    private static void testInheritanceAndPolymorphism() {
        RoleRepository repo = new InMemoryRoleRepository();
        UserSession session = new UserSession("test-sid");
        List<Role> roles = repo.findAll(session);
        assertTrue(roles.size() == 6, "Seeded 6 roles");

        Role role = roles.get(0);
        RoadmapTask task = new RoadmapTask("t1", "Java", "Study Streams", "https://dev.java", 4, Priority.HIGH, TaskStatus.TODO);
        StudentAssessment assessment = new StudentAssessment("a1", role.getId());
        assessment.setReadinessScore(75);

        List<BaseEntity> entities = List.of(role, task, assessment);
        assertTrue(entities.get(0).displayLabel().contains(role.getTitle()), "Role displayLabel");
        assertTrue(entities.get(1).displayLabel().contains("To Do"), "Task displayLabel");
        assertTrue(entities.get(2).displayLabel().contains("75%"), "Assessment displayLabel");

        Role custom = repo.createCustomRole(session, "Java Architect", "Engineering", "Design systems",
                List.of(new Skill("JVM Tuning", "Core", 4, Priority.CRITICAL)));
        assertTrue(!custom.isSystemRole(), "Custom role flag");
        assertEquals(7, repo.findAll(session).size(), "Custom role persisted in repo");
    }

    private static void testWeightedScoringAndGapAnalysis() {
        Role role = new Role("r1", "be", "Backend", "Engineering", "Junior", "$80k", "APIs", true, List.of(
                new Skill("s1", "Java", "Core", 4, Priority.CRITICAL, "Java Docs", "https://dev.java", 20),
                new Skill("s2", "SQL", "Data", 4, Priority.MEDIUM, "SQL Guide", "https://postgresqltutorial.com", 10)
        ));
        StudentAssessment assessment = new StudentAssessment("a1", "r1");
        assessment.rate("Java", 4);
        assessment.rate("SQL", 2);

        ReadinessScorer scorer = new WeightedReadinessScorer();
        GapAnalysis analysis = new GapAnalysis(role, assessment, scorer);
        // (1.0 * 1.5 + 0.5 * 1.0) / (1.5 + 1.0) = 2.0 / 2.5 = 80%
        assertEquals(80, analysis.readinessScore(), "Weighted readiness score");
        assertEquals(1, analysis.gapCount(), "One skill gap found");
        assertEquals(0, analysis.criticalGaps(), "Zero critical gaps below target");
        assertEquals(5, analysis.estimatedHours(), "Half of 10h remaining");
        assertEquals(2, analysis.categoryStats().size(), "Two category mastery stats");
    }

    private static void testRoadmapGenerationAndLifecycle() {
        RoleRepository repo = new InMemoryRoleRepository();
        Role role = repo.findAll(new UserSession("s")).get(0);
        StudentAssessment assessment = new StudentAssessment("a2", role.getId());
        GapAnalysis analysis = new GapAnalysis(role, assessment, new WeightedReadinessScorer());
        RoadmapGenerator generator = new RoadmapGenerator();

        int count = generator.regenerate(analysis, assessment);
        assertEquals(role.getSkills().size(), count, "All unrated skills generate roadmap tasks");
        assertEquals(Priority.CRITICAL, assessment.getTasks().get(0).getPriority(), "Critical tasks sorted first");

        String firstId = assessment.getTasks().get(0).getId();
        assessment.findTask(firstId).ifPresent(RoadmapTask::advanceStatus);
        assertEquals(TaskStatus.IN_PROGRESS, assessment.findTask(firstId).orElseThrow().getStatus(), "Task advanced");
    }

    private static void testLocalSerializationStore() throws Exception {
        Path tmp = Files.createTempFile("skillgap-store", ".ser");
        try {
            LocalFileAssessmentStore store = new LocalFileAssessmentStore(tmp);
            RoleRepository repo = new InMemoryRoleRepository();
            UserSession session = new UserSession("s");
            Role role = repo.findAll(session).get(0);
            StudentAssessment assessment = new StudentAssessment("a3", role.getId());
            assessment.rate(role.getSkills().get(0).getName(), 4);
            assessment.setNotes("Focus on SQL");
            GapAnalysis analysis = new GapAnalysis(role, assessment, new WeightedReadinessScorer());

            store.save(session, role, assessment, analysis);
            StudentAssessment loaded = store.loadForRole(session, role.getId()).orElseThrow();
            assertEquals(4, loaded.ratingOf(role.getSkills().get(0).getName()), "Deserialized rating");
            assertEquals("Focus on SQL", loaded.getNotes(), "Deserialized notes");
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static void testJsonRoundTrip() {
        String raw = Json.stringify(Map.of("title", "Full-Stack \"Pro\"", "count", 3, "ok", true));
        Map<String, Object> parsed = Json.asObject(Json.parse(raw));
        assertEquals("Full-Stack \"Pro\"", Json.str(parsed, "title"), "JSON string round-trip");
        assertEquals(3, Json.num(parsed, "count", 0), "JSON int round-trip");
        assertTrue(Json.bool(parsed, "ok", false), "JSON bool round-trip");
    }

    private static void testRenderingAndXssEscaping() {
        RoleRepository repo = new InMemoryRoleRepository();
        UserSession session = new UserSession("s");
        List<Role> roles = repo.findAll(session);
        Role role = roles.get(0);
        StudentAssessment assessment = session.assessmentForRole(role.getId());
        assessment.setNotes("<script>alert(1)</script>");
        GapAnalysis analysis = new GapAnalysis(role, assessment, new WeightedReadinessScorer());

        String svg = new RadarChart().render(analysis);
        assertTrue(svg.contains("<polygon") && svg.contains("</svg>"), "Radar SVG rendered");

        String html = new PageRenderer().render(roles, analysis, session, assessment, "Saved", "success");
        assertTrue(html.contains("Skill GAP"), "Page title present");
        assertTrue(!html.contains("<script>alert(1)</script>"), "Notes XSS escaped");
        assertTrue(Html.safeUrl("javascript:alert(1)").isEmpty(), "Dangerous URL rejected");
        assertTrue(!Html.safeUrl("https://insforge.dev").isEmpty(), "HTTPS URL allowed");
    }

    private static void assertEquals(Object expected, Object actual, String msg) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError(msg + " — expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertEquals(double expected, double actual, String msg) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(msg + " — expected: " + expected + ", actual: " + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}
