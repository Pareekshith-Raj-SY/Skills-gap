# Skill GAP — Student Skill Analysis & Learning Roadmap (Java OOP + InsForge)

Student skill-gap analysis, competency radar visualization, and personalized learning roadmap built in **pure Java 21 OOP** (JDK `HttpServer` + `java.net.http.HttpClient`) with **InsForge** cloud database & authentication support, running on Vercel's Container Runtime.

## Live Links

- **Vercel Production**: https://skill-gap-insforge.vercel.app/skill-gap
- **Vercel Root**: https://skill-gap-insforge.vercel.app
- **GitHub Repository**: https://github.com/Pareekshith-Raj-SY/Skills-gap
- **InsForge Backend**: `https://sz2ur75g.us-east.insforge.app`

## OOP Concepts Used in This Codebase

Click any OOP concept below to jump directly to its Java code, or click any file link to open the full class.

### OOP Usage Breakdown (across 31 `.java` files in `src/skillgap`)

| OOP Concept | Share of OOP Architecture | Files Using Concept |
|---|---|---|
| [**3. Encapsulation**](#3-encapsulation) | **36.2%** | 25 / 31 (80.6%) |
| [**6. Composition & Dependency Injection**](#6-composition--dependency-injection) | **20.3%** | 14 / 31 (45.2%) |
| [**4. Interfaces & Polymorphism**](#4-interfaces--polymorphism) | **17.4%** | 12 / 31 (38.7%) |
| [**8. Serialization & Immutability**](#8-serialization--immutability) | **8.7%** | 6 / 31 (19.4%) |
| [**2. Inheritance**](#2-inheritance) | **7.2%** | 5 / 31 (16.1%) |
| [**5. Enums with Behavior**](#5-enums-with-behavior) | **4.3%** | 3 / 31 (9.7%) |
| [**1. Abstraction**](#1-abstraction) | **2.9%** | 2 / 31 (6.5%) |
| [**7. Nested Static Classes & Records**](#7-nested-static-classes--records) | **2.9%** | 2 / 31 (6.5%) |

### Concept Details & File Mapping

| OOP Concept | Where Used | Purpose |
|---|---|---|
| [**1. Abstraction**](#1-abstraction) | [`BaseEntity.java`](src/skillgap/model/BaseEntity.java), [`BaseController.java`](src/skillgap/web/BaseController.java) | Defines abstract contracts (`displayLabel()`, `handleRequest(...)`) and hides shared identity, session-cookie, and HTTP response plumbing. |
| [**2. Inheritance**](#2-inheritance) | [`Role.java`](src/skillgap/model/Role.java), [`RoadmapTask.java`](src/skillgap/model/RoadmapTask.java), [`StudentAssessment.java`](src/skillgap/model/StudentAssessment.java), [`SkillGapController.java`](src/skillgap/web/SkillGapController.java), [`InsForgeException.java`](src/skillgap/model/InsForgeException.java) | Reuses ID, timestamps, equality, and HTTP session/error handling while adding domain-specific behavior. |
| [**3. Encapsulation**](#3-encapsulation) | [`Skill.java`](src/skillgap/model/Skill.java), [`StudentAssessment.java`](src/skillgap/model/StudentAssessment.java), [`UserSession.java`](src/skillgap/model/UserSession.java), [`InsForgeClient.java`](src/skillgap/service/InsForgeClient.java), [`Request.java`](src/skillgap/web/Request.java) | Keeps fields `private`, validates invariants in constructors/setters (e.g., clamping skill ratings `0..5`), and exposes unmodifiable views. |
| [**4. Interfaces & Polymorphism**](#4-interfaces--polymorphism) | [`RoleRepository.java`](src/skillgap/service/RoleRepository.java), [`AssessmentStore.java`](src/skillgap/service/AssessmentStore.java), [`ReadinessScorer.java`](src/skillgap/service/ReadinessScorer.java), [`AuthService.java`](src/skillgap/service/AuthService.java) | Allows swapping cloud InsForge persistence and local/in-memory implementations transparently at runtime and in tests. |
| [**5. Enums with Behavior**](#5-enums-with-behavior) | [`Priority.java`](src/skillgap/model/Priority.java), [`TaskStatus.java`](src/skillgap/model/TaskStatus.java), [`GapLevel.java`](src/skillgap/model/GapLevel.java) | Encapsulates domain weights (`1.5`, `1.2`, `1.0`), CSS classes, DB values, state transitions (`next()`), and gap classification (`GapLevel.of(...)`). |
| [**6. Composition & Dependency Injection**](#6-composition--dependency-injection) | [`Main.java`](src/skillgap/Main.java), [`SkillGapController.java`](src/skillgap/web/SkillGapController.java), [`GapAnalysis.java`](src/skillgap/service/GapAnalysis.java), [`PageRenderer.java`](src/skillgap/web/PageRenderer.java) | Collaborators are injected through constructors instead of hard-coded globals. |
| [**7. Nested Static Classes & Records**](#7-nested-static-classes--records) | [`GapAnalysis.java`](src/skillgap/service/GapAnalysis.java), [`UserSession.java`](src/skillgap/model/UserSession.java) | Groups tightly coupled immutable value types (`Row`, `CategoryStat`, `SavedSummary`) inside their enclosing domain aggregate. |
| [**8. Serialization & Immutability**](#8-serialization--immutability) | [`BaseEntity.java`](src/skillgap/model/BaseEntity.java), [`LocalFileAssessmentStore.java`](src/skillgap/service/LocalFileAssessmentStore.java), [`GapAnalysis.java`](src/skillgap/service/GapAnalysis.java) | Persists guest assessments to disk via `ObjectOutputStream`/`ObjectInputStream` and produces immutable analysis snapshots. |

---

## OOP Concepts — Code Reference

### 1. Abstraction
Files: [`src/skillgap/model/BaseEntity.java`](src/skillgap/model/BaseEntity.java) · [`src/skillgap/web/BaseController.java`](src/skillgap/web/BaseController.java)

```java
// BaseEntity.java — abstract domain superclass
public abstract class BaseEntity implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final Instant createdAt;

    protected BaseEntity(String id, Instant createdAt) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id.trim();
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public String getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }

    /** Polymorphic summary implemented by each concrete entity subclass. */
    public abstract String displayLabel();
}
```

```java
// BaseController.java — Template Method pattern for HTTP request lifecycle
public abstract class BaseController implements HttpHandler {
    @Override
    public final void handle(HttpExchange ex) throws IOException {
        try {
            Request req = new Request(ex);
            UserSession session = resolveSession(ex, req);
            synchronized (session) {
                handleRequest(ex, req, session);
            }
        } catch (Exception e) {
            sendText(ex, 500, "text/plain; charset=utf-8", "Internal error: " + e.getMessage());
        } finally {
            ex.close();
        }
    }

    protected abstract void handleRequest(HttpExchange ex, Request req, UserSession session) throws IOException;
}
```

### 2. Inheritance
Files: [`src/skillgap/model/Role.java`](src/skillgap/model/Role.java) · [`src/skillgap/model/RoadmapTask.java`](src/skillgap/model/RoadmapTask.java) · [`src/skillgap/web/SkillGapController.java`](src/skillgap/web/SkillGapController.java) · [`src/skillgap/model/InsForgeException.java`](src/skillgap/model/InsForgeException.java)

```java
// Role extends BaseEntity and overrides displayLabel()
public class Role extends BaseEntity {
    private final String title;
    private final String category;
    private final List<Skill> skills = new ArrayList<>();

    public Role(String id, String slug, String title, String category, String level,
                String salaryRange, String description, boolean systemRole, List<Skill> skills) {
        super(id);
        this.title = title.trim();
        this.category = category.trim();
        if (skills != null) this.skills.addAll(skills);
    }

    @Override
    public String displayLabel() {
        return title + " (" + category + ")";
    }
}
```

```java
// SkillGapController inherits session cookie & response helpers from BaseController
public class SkillGapController extends BaseController {
    @Override
    protected void handleRequest(HttpExchange ex, Request req, UserSession session) throws IOException {
        // Routes /skill-gap, /skill-gap/rate, /skill-gap/save, /skill-gap/auth/*, etc.
    }
}
```

### 3. Encapsulation
Files: [`src/skillgap/model/Skill.java`](src/skillgap/model/Skill.java) · [`src/skillgap/model/StudentAssessment.java`](src/skillgap/model/StudentAssessment.java) · [`src/skillgap/model/UserSession.java`](src/skillgap/model/UserSession.java)

```java
// Skill.java — private final fields + constructor invariant validation
public final class Skill implements Serializable {
    public static final int MAX_LEVEL = 5;
    private final String name;
    private final int requiredLevel;
    private final Priority priority;

    public Skill(String id, String name, String category, int requiredLevel, Priority priority,
                 String resourceTitle, String resourceUrl, int estimatedHours) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Skill name is required");
        }
        this.name = name.trim();
        this.requiredLevel = Math.max(1, Math.min(MAX_LEVEL, requiredLevel));
        this.priority = priority == null ? Priority.MEDIUM : priority;
        // ...
    }
}
```

```java
// StudentAssessment.java — controlled mutation & unmodifiable views
public void rate(String skillName, int level) {
    if (skillName == null || skillName.isBlank()) return;
    ratings.put(skillName, Math.max(0, Math.min(Skill.MAX_LEVEL, level)));
}

public Map<String, Integer> getRatings() {
    return Collections.unmodifiableMap(ratings);
}

public List<RoadmapTask> getTasks() {
    return Collections.unmodifiableList(tasks);
}
```

### 4. Interfaces & Polymorphism
Files: [`src/skillgap/service/ReadinessScorer.java`](src/skillgap/service/ReadinessScorer.java) · [`src/skillgap/service/WeightedReadinessScorer.java`](src/skillgap/service/WeightedReadinessScorer.java) · [`src/skillgap/service/RoleRepository.java`](src/skillgap/service/RoleRepository.java) · [`src/skillgap/service/InsForgeRoleRepository.java`](src/skillgap/service/InsForgeRoleRepository.java) · [`src/skillgap/service/InMemoryRoleRepository.java`](src/skillgap/service/InMemoryRoleRepository.java) · [`src/skillgap/service/AssessmentStore.java`](src/skillgap/service/AssessmentStore.java)

```java
// Strategy interface
public interface ReadinessScorer {
    int score(Role role, StudentAssessment assessment);

    default String label(int score) {
        if (score >= 85) return "Job Ready";
        if (score >= 65) return "Almost There";
        if (score >= 40) return "Building Momentum";
        return "Early Stage";
    }
}

// Polymorphic implementation using Priority weights
public class WeightedReadinessScorer implements ReadinessScorer {
    @Override
    public int score(Role role, StudentAssessment assessment) {
        double weightedSum = 0.0, totalWeight = 0.0;
        for (Skill skill : role.getSkills()) {
            double weight = skill.getPriority().weight();
            double ratio = Math.min(assessment.ratingOf(skill.getName()), skill.getRequiredLevel())
                    / (double) skill.getRequiredLevel();
            weightedSum += ratio * weight;
            totalWeight += weight;
        }
        return totalWeight == 0.0 ? 0 : (int) Math.round((weightedSum / totalWeight) * 100.0);
    }
}
```

```java
// Repository & Store interfaces allow swapping InsForge cloud vs. local/in-memory implementations
public interface RoleRepository {
    List<Role> findAll(UserSession session);
    Optional<Role> findById(UserSession session, String id);
    Role createCustomRole(UserSession session, String title, String category, String description, List<Skill> skills);
}

public interface AssessmentStore {
    Optional<StudentAssessment> loadForRole(UserSession session, String roleId);
    void save(UserSession session, Role role, StudentAssessment assessment, GapAnalysis analysis);
    List<UserSession.SavedSummary> listSaved(UserSession session);
    void deleteSaved(UserSession session, String assessmentId);
}
```

### 5. Enums with Behavior
Files: [`src/skillgap/model/Priority.java`](src/skillgap/model/Priority.java) · [`src/skillgap/model/TaskStatus.java`](src/skillgap/model/TaskStatus.java) · [`src/skillgap/model/GapLevel.java`](src/skillgap/model/GapLevel.java)

```java
// Priority.java — enum constants holding weights and sort order
public enum Priority {
    CRITICAL(1.5, "Critical", "critical", 0),
    HIGH(1.2, "High", "high", 1),
    MEDIUM(1.0, "Medium", "medium", 2);

    private final double weight;
    private final String label;
    private final String cssClass;
    private final int sortOrder;
    // constructor + getters + parse(...)
}
```

```java
// TaskStatus.java — state transitions encapsulated on the enum
public enum TaskStatus {
    TODO("todo", "To Do", "todo"),
    IN_PROGRESS("in_progress", "In Progress", "in_progress"),
    COMPLETED("completed", "Completed", "completed");

    public TaskStatus next() {
        return switch (this) {
            case TODO -> IN_PROGRESS;
            case IN_PROGRESS -> COMPLETED;
            case COMPLETED -> TODO;
        };
    }
}
```

### 6. Composition & Dependency Injection
Files: [`src/skillgap/Main.java`](src/skillgap/Main.java) · [`src/skillgap/web/SkillGapController.java`](src/skillgap/web/SkillGapController.java)

```java
// Main.java — constructor dependency injection wiring interfaces to concrete implementations
InsForgeClient insForgeClient = new InsForgeClient();
RoleRepository fallbackRoles = new InMemoryRoleRepository();
RoleRepository roleRepository = new InsForgeRoleRepository(insForgeClient, fallbackRoles);
ReadinessScorer scorer = new WeightedReadinessScorer();
RoadmapGenerator generator = new RoadmapGenerator();
AssessmentStore cloudStore = new InsForgeAssessmentStore(insForgeClient);
AssessmentStore localStore = new LocalFileAssessmentStore(storePath);
AuthService authService = new InsForgeAuthService(insForgeClient);
PageRenderer renderer = new PageRenderer();

SkillGapController controller = new SkillGapController(
        roleRepository, scorer, generator, cloudStore, localStore, authService, renderer
);
```

### 7. Nested Static Classes & Records
Files: [`src/skillgap/service/GapAnalysis.java`](src/skillgap/service/GapAnalysis.java) · [`src/skillgap/model/UserSession.java`](src/skillgap/model/UserSession.java)

```java
// GapAnalysis.java — nested static value classes inside the enclosing aggregate
public final class GapAnalysis {
    public static final class Row {
        private final Skill skill;
        private final int currentLevel;
        private final int gap;
        private final GapLevel gapLevel;

        Row(Skill skill, int currentLevel) {
            this.skill = skill;
            this.currentLevel = currentLevel;
            this.gap = Math.max(0, skill.getRequiredLevel() - currentLevel);
            this.gapLevel = GapLevel.of(this.gap, skill.getPriority());
        }
        // accessors
    }

    public static final class CategoryStat {
        private final String category;
        private final int masteryPercent;
        // constructor + accessors
    }
}
```

```java
// UserSession.java — nested immutable Java record for saved cloud assessments
public record SavedSummary(String assessmentId, String roleId, int readinessScore, String notes) {}
```

### 8. Serialization & Immutability
Files: [`src/skillgap/service/LocalFileAssessmentStore.java`](src/skillgap/service/LocalFileAssessmentStore.java) · [`src/skillgap/service/GapAnalysis.java`](src/skillgap/service/GapAnalysis.java)

```java
// LocalFileAssessmentStore.java — Java object serialization for offline/guest persistence
private void writeAll(Map<String, StudentAssessment> map) {
    try {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(map);
        }
    } catch (IOException ignored) {}
}
```

---

## Project Layout

```text
src/skillgap/
  Main.java                         Entry point & constructor dependency injection
  model/
    BaseEntity.java                 Abstract base entity
    Priority.java                   Enum with priority weights (1.5 / 1.2 / 1.0)
    TaskStatus.java                 Enum with state-transition logic (next())
    GapLevel.java                   Enum classifying MET / SMALL / CRITICAL gaps
    Skill.java                      Validated benchmark skill model
    Role.java                       Target career role entity
    RoadmapTask.java                Learning task entity
    StudentAssessment.java          Ratings, notes, and roadmap container
    UserSession.java                Authenticated session & guest drafts
    InsForgeException.java          Custom API/auth exception
  service/
    InsForgeClient.java             JDK HttpClient wrapper for InsForge REST API
    RoleRepository.java             Repository interface
    InsForgeRoleRepository.java     InsForge PostgreSQL roles repository (with fallback)
    InMemoryRoleRepository.java     Seeded 6-role fallback/test repository
    ReadinessScorer.java            Scoring strategy interface
    WeightedReadinessScorer.java    Priority-weighted readiness scorer
    GapAnalysis.java                Immutable gap metrics + Row / CategoryStat
    RoadmapGenerator.java           Prioritized roadmap generator
    AssessmentStore.java            Persistence interface
    InsForgeAssessmentStore.java    InsForge cloud assessment & task sync
    LocalFileAssessmentStore.java   Java serialization local guest store
    AuthService.java                Auth contract
    InsForgeAuthService.java        InsForge Auth (sign-in, sign-up, OTP verify)
  util/
    Json.java                       Zero-dependency JSON parser & serializer
    Html.java                       HTML escaping & safe URL sanitization
  web/
    Request.java                    HTTP query, form body, and cookie parser
    BaseController.java             Abstract HttpHandler with session cookies
    SkillGapController.java         Routes & action handlers
    RadarChart.java                 SVG competency radar generator
    PageRenderer.java               Server-side HTML renderer
    style.css                       Modern responsive UI stylesheet
test/skillgap/
  SkillGapTest.java                 Pure-Java unit tests for OOP models & services
Dockerfile                          Multi-stage JDK 21 build + test + JRE runtime
vercel.json                         Vercel Container Runtime config
```

## Run Locally

```bash
./run.sh          # Windows: run.bat
```

Then open http://localhost:8080/skill-gap.
