package skillgap.service;

import skillgap.model.Role;
import skillgap.model.StudentAssessment;
import skillgap.model.UserSession;

import java.util.List;
import java.util.Optional;

/**
 * Abstraction for persisting and retrieving student assessments (cloud InsForge or local file).
 */
public interface AssessmentStore {
    Optional<StudentAssessment> loadForRole(UserSession session, String roleId);

    void save(UserSession session, Role role, StudentAssessment assessment, GapAnalysis analysis);

    List<UserSession.SavedSummary> listSaved(UserSession session);

    void deleteSaved(UserSession session, String assessmentId);
}
