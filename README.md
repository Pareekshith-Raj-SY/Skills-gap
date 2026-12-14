# Skill GAP — Student Skill Analysis & Learning Roadmap (Java OOP + InsForge)

Student skill-gap analysis, competency radar visualization, and personalized learning roadmap built in **pure Java 21 OOP** (JDK `HttpServer` + `java.net.http.HttpClient`) with **InsForge** cloud database & authentication support, running on Vercel's Container Runtime.

## Live Links

- **Vercel Production**: https://skill-gap-insforge.vercel.app/skill-gap
- **Vercel Root**: https://skill-gap-insforge.vercel.app
- **GitHub Repository**: https://github.com/Pareekshith-Raj-SY/Skills-gap
- **InsForge Backend**: `https://sz2ur75g.us-east.insforge.app`

## OOP Concepts Used in This Codebase

| OOP Concept | Where Used | Purpose |
|---|---|---|
| **Abstraction** | `BaseEntity` (`src/skillgap/model/BaseEntity.java`), `BaseController` (`src/skillgap/web/BaseController.java`) | Defines abstract contracts (`displayLabel()`, `handleRequest(...)`) and hides shared identity, session-cookie, and HTTP response plumbing. |
| **Inheritance** | `Role`, `RoadmapTask`, `StudentAssessment` extend `BaseEntity`; `SkillGapController` extends `BaseController`; `InsForgeException` extends `RuntimeException` | Reuses ID, timestamps, equality, and HTTP session/error handling while adding domain-specific behavior. |
| **Encapsulation** | `Skill`, `Role`, `RoadmapTask`, `StudentAssessment`, `UserSession`, `InsForgeClient`, `Request` | Keeps fields `private`, validates invariants in constructors/setters (e.g., clamping skill ratings `0..5`), and exposes `Collections.unmodifiableList`/`unmodifiableMap`. |
| **Interfaces & Polymorphism** | `RoleRepository` (`InsForgeRoleRepository`, `InMemoryRoleRepository`), `AssessmentStore` (`InsForgeAssessmentStore`, `LocalFileAssessmentStore`), `ReadinessScorer` (`WeightedReadinessScorer`), `AuthService` (`InsForgeAuthService`) | Allows swapping cloud InsForge persistence and local/in-memory implementations transparently at runtime and in tests. |
| **Enums with Behavior** | `Priority`, `TaskStatus`, `GapLevel` (`src/skillgap/model/`) | Encapsulates domain weights (`1.5`, `1.2`, `1.0`), CSS classes, DB values, state transitions (`TaskStatus.next()`), and gap classification (`GapLevel.of(...)`). |
| **Composition & Dependency Injection** | `Main` (`src/skillgap/Main.java`), `SkillGapController`, `GapAnalysis`, `PageRenderer` | Collaborators (`RoleRepository`, `ReadinessScorer`, `RoadmapGenerator`, `AssessmentStore`, `AuthService`) are injected through constructors instead of hard-coded globals. |
| **Nested Static Classes & Records** | `GapAnalysis.Row`, `GapAnalysis.CategoryStat`, `UserSession.SavedSummary` | Groups tightly coupled immutable value types inside their enclosing domain aggregate. |
| **Serialization & Immutability** | `BaseEntity` / domain models (`implements Serializable`), `LocalFileAssessmentStore`, `GapAnalysis` | Persists guest assessments to disk via `ObjectOutputStream`/`ObjectInputStream` and produces immutable analysis snapshots. |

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
