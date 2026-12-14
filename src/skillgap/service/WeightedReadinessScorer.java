package skillgap.service;

import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;

/**
 * Polymorphic ReadinessScorer implementation weighting skills by Priority (1.5 / 1.2 / 1.0).
 */
public class WeightedReadinessScorer implements ReadinessScorer {
    @Override
    public int score(Role role, StudentAssessment assessment) {
        if (role == null || role.getSkills().isEmpty()) return 0;
        double weightedSum = 0.0;
        double totalWeight = 0.0;
        for (Skill skill : role.getSkills()) {
            int current = assessment.ratingOf(skill.getName());
            int required = skill.getRequiredLevel();
            double weight = skill.getPriority().weight();
            double ratio = Math.min(current, required) / (double) required;
            weightedSum += ratio * weight;
            totalWeight += weight;
        }
        return totalWeight == 0.0 ? 0 : (int) Math.round((weightedSum / totalWeight) * 100.0);
    }
}
