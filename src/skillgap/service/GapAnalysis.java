package skillgap.service;

import skillgap.model.GapLevel;
import skillgap.model.Priority;
import skillgap.model.Role;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable analysis snapshot composing a Role, StudentAssessment, and ReadinessScorer.
 * Demonstrates composition and static nested classes (Row, CategoryStat).
 */
public final class GapAnalysis {
    /** Nested value class representing one row in the proficiency matrix. */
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

        public Skill skill() { return skill; }
        public int currentLevel() { return currentLevel; }
        public int gap() { return gap; }
        public GapLevel gapLevel() { return gapLevel; }
    }

    /** Nested class summarizing mastery percentage for a skill category. */
    public static final class CategoryStat {
        private final String category;
        private final int masteryPercent;

        CategoryStat(String category, int masteryPercent) {
            this.category = category;
            this.masteryPercent = masteryPercent;
        }

        public String category() { return category; }
        public int masteryPercent() { return masteryPercent; }
    }

    private final Role role;
    private final List<Row> rows = new ArrayList<>();
    private final List<CategoryStat> categoryStats = new ArrayList<>();
    private final int readinessScore;
    private final String readinessLabel;
    private final int gapCount;
    private final int criticalGaps;
    private final int estimatedHours;
    private final int tasksCompleted;
    private final int tasksTotal;

    public GapAnalysis(Role role, StudentAssessment assessment, ReadinessScorer scorer) {
        this.role = role;
        Map<String, double[]> catBuckets = new LinkedHashMap<>();
        int gaps = 0;
        int critical = 0;
        int hours = 0;

        for (Skill skill : role.getSkills()) {
            int cur = assessment.ratingOf(skill.getName());
            Row row = new Row(skill, cur);
            rows.add(row);

            int req = skill.getRequiredLevel();
            double ratio = Math.min(cur, req) / (double) req;
            if (cur < req) {
                gaps++;
                if (skill.getPriority() == Priority.CRITICAL) {
                    critical++;
                }
                hours += (int) Math.round(((req - cur) / (double) req) * skill.getEstimatedHours());
            }

            double[] bucket = catBuckets.computeIfAbsent(skill.getCategory(), k -> new double[2]);
            bucket[0] += ratio * 100.0;
            bucket[1] += 1.0;
        }

        for (Map.Entry<String, double[]> entry : catBuckets.entrySet()) {
            int pct = (int) Math.round(entry.getValue()[0] / entry.getValue()[1]);
            categoryStats.add(new CategoryStat(entry.getKey(), pct));
        }

        this.readinessScore = scorer.score(role, assessment);
        this.readinessLabel = scorer.label(readinessScore);
        this.gapCount = gaps;
        this.criticalGaps = critical;
        this.estimatedHours = hours;
        this.tasksTotal = assessment.getTasks().size();
        this.tasksCompleted = (int) assessment.getTasks().stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED)
                .count();
    }

    public Role role() { return role; }
    public List<Row> rows() { return Collections.unmodifiableList(rows); }
    public List<CategoryStat> categoryStats() { return Collections.unmodifiableList(categoryStats); }
    public int readinessScore() { return readinessScore; }
    public String readinessLabel() { return readinessLabel; }
    public int gapCount() { return gapCount; }
    public int criticalGaps() { return criticalGaps; }
    public int estimatedHours() { return estimatedHours; }
    public int tasksCompleted() { return tasksCompleted; }
    public int tasksTotal() { return tasksTotal; }
}
