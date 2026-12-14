package skillgap.service;

import skillgap.model.Role;
import skillgap.model.StudentAssessment;

/**
 * Strategy interface for computing a student's readiness score against a target role.
 */
public interface ReadinessScorer {
    int score(Role role, StudentAssessment assessment);

    default String label(int score) {
        if (score >= 85) return "Job Ready";
        if (score >= 65) return "Almost There";
        if (score >= 40) return "Building Momentum";
        return "Early Stage";
    }
}
