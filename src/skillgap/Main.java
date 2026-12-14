package skillgap;

import com.sun.net.httpserver.HttpServer;
import skillgap.service.AssessmentStore;
import skillgap.service.AuthService;
import skillgap.service.InMemoryRoleRepository;
import skillgap.service.InsForgeAssessmentStore;
import skillgap.service.InsForgeAuthService;
import skillgap.service.InsForgeClient;
import skillgap.service.InsForgeRoleRepository;
import skillgap.service.LocalFileAssessmentStore;
import skillgap.service.ReadinessScorer;
import skillgap.service.RoadmapGenerator;
import skillgap.service.RoleRepository;
import skillgap.service.WeightedReadinessScorer;
import skillgap.web.PageRenderer;
import skillgap.web.SkillGapController;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Application entry point wiring all OOP collaborators via constructor dependency injection.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        Path storePath = resolveStorePath();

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
                roleRepository,
                scorer,
                generator,
                cloudStore,
                localStore,
                authService,
                renderer
        );

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", controller);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("Skill GAP (Java OOP) running at http://localhost:" + port + "/skill-gap");
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0 && !args[0].isBlank()) {
            return Integer.parseInt(args[0].trim());
        }
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            return Integer.parseInt(envPort.trim());
        }
        return 8080;
    }

    private static Path resolveStorePath() {
        String dataDir = System.getenv("DATA_DIR");
        if (dataDir != null && !dataDir.isBlank()) {
            return Path.of(dataDir.trim(), "assessments.ser");
        }
        if (Files.isWritable(Path.of("."))) {
            return Path.of("data", "assessments.ser");
        }
        return Path.of(System.getProperty("java.io.tmpdir"), "skill-gap", "assessments.ser");
    }
}
