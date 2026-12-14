package skillgap.service;

import skillgap.model.RoadmapTask;
import skillgap.model.Skill;
import skillgap.model.StudentAssessment;
import skillgap.model.TaskStatus;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Derives prioritized learning roadmap tasks from a student's skill gaps.
 */
public class RoadmapGenerator {
    public List<RoadmapTask> buildFromAnalysis(GapAnalysis analysis) {
        return analysis.rows().stream()
                .filter(row -> row.gap() > 0)
                .sorted(Comparator
                        .comparingInt((GapAnalysis.Row r) -> r.skill().getPriority().sortOrder())
                        .thenComparing(Comparator.comparingInt(GapAnalysis.Row::gap).reversed()))
                .map(row -> {
                    Skill s = row.skill();
                    double gapRatio = row.gap() / (double) s.getRequiredLevel();
                    int estHours = Math.max(2, (int) Math.round(s.getEstimatedHours() * gapRatio));
                    String title = "Study " + s.getResourceTitle()
                            + " (Lv " + row.currentLevel() + " -> Lv " + s.getRequiredLevel() + ")";
                    return new RoadmapTask(
                            UUID.randomUUID().toString(),
                            s.getName(),
                            title,
                            s.getResourceUrl(),
                            estHours,
                            s.getPriority(),
                            TaskStatus.TODO
                    );
                })
                .toList();
    }

    public int regenerate(GapAnalysis analysis, StudentAssessment assessment) {
        List<RoadmapTask> generated = buildFromAnalysis(analysis);
        assessment.replaceTasks(generated);
        return generated.size();
    }
}
