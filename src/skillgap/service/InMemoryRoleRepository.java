package skillgap.service;

import skillgap.model.Priority;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.UserSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory RoleRepository seeded with the 6 default tech roles (used for tests and offline fallback).
 */
public class InMemoryRoleRepository implements RoleRepository {
    private final List<Role> roles = new ArrayList<>();

    public InMemoryRoleRepository() {
        seed();
    }

    @Override
    public synchronized List<Role> findAll(UserSession session) {
        return List.copyOf(roles);
    }

    @Override
    public synchronized Optional<Role> findById(UserSession session, String id) {
        return roles.stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    @Override
    public synchronized Role createCustomRole(UserSession session, String title, String category,
                                             String description, List<Skill> skills) {
        Role role = new Role(
                UUID.randomUUID().toString(),
                title.toLowerCase().replaceAll("[^a-z0-9]+", "-") + "-" + System.currentTimeMillis(),
                title,
                category,
                "Custom",
                "Custom Role",
                description,
                false,
                skills
        );
        roles.add(role);
        return role;
    }

    private static Skill s(String name, String cat, int level, Priority p, String resTitle, String resUrl, int hrs) {
        return new Skill("", name, cat, level, p, resTitle, resUrl, hrs);
    }

    private void add(String id, String slug, String title, String cat, String level, String salary,
                     String desc, Skill... skills) {
        roles.add(new Role(id, slug, title, cat, level, salary, desc, true, List.of(skills)));
    }

    private void seed() {
        Priority C = Priority.CRITICAL, H = Priority.HIGH, M = Priority.MEDIUM;

        add("05d6a9d6-dea0-4f05-9355-c2a5752f8ea0", "full-stack-dev", "Full-Stack Developer", "Engineering",
            "Junior / Entry", "$75k - $115k",
            "Build end-to-end web applications from responsive UI to relational databases, APIs, authentication, and deployment.",
            s("HTML, CSS & Responsive UI", "Core", 4, C, "MDN Learn Web Development", "https://developer.mozilla.org/en-US/docs/Learn", 16),
            s("JavaScript / TypeScript", "Core", 4, C, "JavaScript.info Modern Tutorial", "https://javascript.info/", 24),
            s("REST APIs & Auth Flows", "Architecture", 4, C, "roadmap.sh Backend Guide", "https://roadmap.sh/backend", 18),
            s("Git & Branch Workflows", "Tools", 4, H, "Pro Git Book (Free)", "https://git-scm.com/book/en/v2", 8),
            s("PostgreSQL & Data Modeling", "Core", 3, H, "PostgreSQL Tutorial", "https://www.postgresqltutorial.com/", 16),
            s("Cloud Deployment & CI/CD", "Tools", 3, H, "GitHub Actions Quickstart", "https://docs.github.com/en/actions/quickstart", 10),
            s("Automated Testing", "Tools", 3, M, "Playwright & Testing Guides", "https://playwright.dev/docs/intro", 12),
            s("Technical Communication", "Soft Skills", 3, M, "Write Useful Docs & PRs", "https://developers.google.com/tech-writing", 6));

        add("ba6093cd-d67b-4523-943d-17e4fcbd7f75", "frontend-ui-engineer", "Frontend & UI Engineer", "Engineering",
            "Junior / Entry", "$72k - $112k",
            "Craft accessible, high-performance interfaces with modern JavaScript, CSS architecture, state management, and testing.",
            s("Modern CSS (Grid, Flex, Tokens)", "Core", 5, C, "web.dev Learn CSS", "https://web.dev/learn/css", 16),
            s("Semantic HTML & Accessibility", "Core", 4, C, "web.dev Learn Accessibility", "https://web.dev/learn/accessibility", 12),
            s("JavaScript DOM & Async Flows", "Core", 4, C, "MDN JavaScript Guide", "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide", 20),
            s("State Management & Routing", "Core", 4, H, "Patterns.dev", "https://www.patterns.dev/", 14),
            s("UI/UX Design Systems", "Architecture", 4, H, "Refactoring UI / Design Systems", "https://www.designsystems.com/", 12),
            s("Web Performance & Core Vitals", "Architecture", 3, H, "web.dev Performance", "https://web.dev/learn/performance", 10),
            s("Cross-Browser & E2E Testing", "Tools", 3, M, "MDN Cross-browser Testing", "https://developer.mozilla.org/en-US/docs/Learn/Tools_and_testing/Cross_browser_testing", 10));

        add("1d61aa43-8eb5-48ff-81b7-34ac6bd5b0de", "ai-ml-engineer", "AI & ML Engineer", "Data & AI",
            "Junior / Entry", "$95k - $145k",
            "Design, train, evaluate, and ship machine learning models and LLM-powered applications into production.",
            s("Python & Scientific Stack", "Core", 5, C, "Official Python Tutorial", "https://docs.python.org/3/tutorial/", 20),
            s("Linear Algebra & Probability", "Core", 4, C, "3Blue1Brown Essence of Linear Algebra", "https://www.3blue1brown.com/topics/linear-algebra", 18),
            s("PyTorch / Deep Learning", "Core", 4, C, "PyTorch 60-Minute Blitz", "https://pytorch.org/tutorials/beginner/deep_learning_60min_blitz.html", 24),
            s("Data Preprocessing & Feature Eng.", "Core", 4, H, "Kaggle Learn: Feature Engineering", "https://www.kaggle.com/learn/feature-engineering", 12),
            s("LLM APIs & RAG Pipelines", "Architecture", 4, H, "DeepLearning.AI Short Courses", "https://www.deeplearning.ai/short-courses/", 14),
            s("Model Evaluation & MLOps", "Tools", 3, H, "Made With ML MLOps Guide", "https://madewithml.com/", 16),
            s("Vector Databases & Embeddings", "Architecture", 3, M, "pgvector Documentation", "https://github.com/pgvector/pgvector", 10));

        add("8bdd9f4f-ebf7-4e35-a689-e828f94ff658", "data-analyst", "Data Analyst / Scientist", "Data & AI",
            "Junior / Entry", "$70k - $110k",
            "Transform raw datasets into actionable insights through SQL, Python, statistical modeling, and visual storytelling.",
            s("SQL & Window Functions", "Core", 5, C, "Mode SQL Tutorial", "https://mode.com/sql-tutorial/", 18),
            s("Python (Pandas & NumPy)", "Core", 4, C, "Kaggle Learn: Pandas", "https://www.kaggle.com/learn/pandas", 14),
            s("Statistics & Hypothesis Testing", "Core", 4, C, "StatQuest Statistics Fundamentals", "https://statquest.org/video-index/", 16),
            s("Data Cleaning & ETL", "Architecture", 4, H, "Kaggle Learn: Data Cleaning", "https://www.kaggle.com/learn/data-cleaning", 10),
            s("Data Visualization & Dashboards", "Tools", 4, H, "Data-to-Viz Best Practices", "https://www.data-to-viz.com/", 12),
            s("Executive Storytelling", "Soft Skills", 4, H, "Storytelling with Data Guides", "https://www.storytellingwithdata.com/blog", 8),
            s("Scikit-Learn Predictive Modeling", "Core", 3, M, "Scikit-Learn User Guide", "https://scikit-learn.org/stable/user_guide.html", 18));

        add("4b350eb4-85d0-4717-8d96-4dd9a736f014", "cloud-devops", "Cloud & DevOps Engineer", "Cloud & DevOps",
            "Junior / Mid", "$90k - $135k",
            "Automate infrastructure, CI/CD pipelines, container orchestration, and observability across cloud environments.",
            s("Linux CLI & Shell Scripting", "Core", 4, C, "Linux Journey", "https://linuxjourney.com/", 16),
            s("Docker & Containers", "Tools", 4, C, "Docker Getting Started", "https://docs.docker.com/get-started/", 14),
            s("CI/CD Pipelines", "Architecture", 4, C, "GitHub Actions Docs", "https://docs.github.com/en/actions", 12),
            s("Networking (DNS, TLS, HTTP)", "Core", 4, H, "Cloudflare Learning Center", "https://www.cloudflare.com/learning/", 14),
            s("Infrastructure as Code (Terraform)", "Tools", 3, H, "HashiCorp Terraform Tutorials", "https://developer.hashicorp.com/terraform/tutorials", 18),
            s("Kubernetes Fundamentals", "Architecture", 3, M, "Kubernetes Interactive Tutorials", "https://kubernetes.io/docs/tutorials/", 20),
            s("Monitoring & Incident Response", "Soft Skills", 3, M, "Google SRE Book (Free)", "https://sre.google/sre-book/table-of-contents/", 10));

        add("1bacbbea-eb32-40d3-96da-3fb06c49449d", "cybersecurity-analyst", "Cybersecurity Analyst", "Security",
            "Junior / Entry", "$80k - $120k",
            "Protect systems and web apps through threat modeling, network analysis, vulnerability assessment, and incident response.",
            s("TCP/IP & Network Fundamentals", "Core", 4, C, "Professor Messer Network+", "https://www.professormesser.com/network-plus/n10-008/n10-008-video/n10-008-training-course/", 18),
            s("OWASP Top 10 Web Security", "Architecture", 4, C, "OWASP Top Ten", "https://owasp.org/www-project-top-ten/", 14),
            s("Linux & Windows Hardening", "Core", 4, H, "CIS Benchmarks Overview", "https://www.cisecurity.org/cis-benchmarks", 14),
            s("SIEM & Log Analysis", "Tools", 4, H, "Blue Team Labs Online", "https://blueteamlabs.online/", 16),
            s("Identity, Auth & Cryptography", "Architecture", 3, H, "Crypto 101 / OWASP Auth", "https://cheatsheetseries.owasp.org/cheatsheets/Authentication_Cheat_Sheet.html", 12),
            s("Incident Reporting & Risk Comm.", "Soft Skills", 4, M, "NIST Incident Handling Guide", "https://csrc.nist.gov/publications/detail/sp/800-61/rev-2/final", 8),
            s("Vulnerability Scanning & Triage", "Tools", 3, M, "PortSwigger Web Security Academy", "https://portswigger.net/web-security", 20));
    }
}
