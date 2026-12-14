package skillgap.service;

import skillgap.model.Role;
import skillgap.model.StudentAssessment;
import skillgap.model.UserSession;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Local Java Serialization store for guest/offline assessment persistence.
 */
public class LocalFileAssessmentStore implements AssessmentStore {
    private final Path file;

    public LocalFileAssessmentStore(Path file) {
        this.file = file;
    }

    @Override
    public synchronized Optional<StudentAssessment> loadForRole(UserSession session, String roleId) {
        Map<String, StudentAssessment> map = readAll();
        return Optional.ofNullable(map.get(roleId));
    }

    @Override
    public synchronized void save(UserSession session, Role role, StudentAssessment assessment, GapAnalysis analysis) {
        Map<String, StudentAssessment> map = readAll();
        assessment.setReadinessScore(analysis.readinessScore());
        map.put(role.getId(), assessment);
        writeAll(map);
    }

    @Override
    public synchronized List<UserSession.SavedSummary> listSaved(UserSession session) {
        return readAll().values().stream()
                .map(a -> new UserSession.SavedSummary(a.getId(), a.getRoleId(), a.getReadinessScore(), a.getNotes()))
                .toList();
    }

    @Override
    public synchronized void deleteSaved(UserSession session, String assessmentId) {
        Map<String, StudentAssessment> map = readAll();
        map.values().removeIf(a -> a.getId().equals(assessmentId));
        writeAll(map);
    }

    @SuppressWarnings("unchecked")
    private Map<String, StudentAssessment> readAll() {
        if (!Files.exists(file)) return new LinkedHashMap<>();
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            Object obj = in.readObject();
            if (obj instanceof Map<?, ?> m) {
                return (Map<String, StudentAssessment>) m;
            }
        } catch (IOException | ClassNotFoundException ignored) {}
        return new LinkedHashMap<>();
    }

    private void writeAll(Map<String, StudentAssessment> map) {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
                out.writeObject(map);
            }
        } catch (IOException ignored) {}
    }
}
