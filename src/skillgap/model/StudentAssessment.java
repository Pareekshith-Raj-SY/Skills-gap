package skillgap.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Encapsulates a student's skill ratings, study notes, and roadmap tasks for a target role.
 */
public class StudentAssessment extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private String roleId;
    private String cloudAssessmentId;
    private String studentName = "Guest Student";
    private String notes = "";
    private int readinessScore;
    private final Map<String, Integer> ratings = new LinkedHashMap<>();
    private final List<RoadmapTask> tasks = new ArrayList<>();

    public StudentAssessment(String id, String roleId) {
        super(id);
        this.roleId = roleId == null ? "" : roleId;
    }

    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        if (roleId != null && !roleId.isBlank()) {
            this.roleId = roleId;
        }
    }

    public String getCloudAssessmentId() {
        return cloudAssessmentId;
    }

    public void setCloudAssessmentId(String cloudAssessmentId) {
        this.cloudAssessmentId = cloudAssessmentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        if (studentName != null && !studentName.isBlank()) {
            this.studentName = studentName.trim();
        }
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public int getReadinessScore() {
        return readinessScore;
    }

    public void setReadinessScore(int readinessScore) {
        this.readinessScore = Math.max(0, Math.min(100, readinessScore));
    }

    public int ratingOf(String skillName) {
        return ratings.getOrDefault(skillName, 0);
    }

    public Map<String, Integer> getRatings() {
        return Collections.unmodifiableMap(ratings);
    }

    public void rate(String skillName, int level) {
        if (skillName == null || skillName.isBlank()) return;
        ratings.put(skillName, Math.max(0, Math.min(Skill.MAX_LEVEL, level)));
    }

    public void resetRatings(Role role) {
        for (Skill s : role.getSkills()) {
            ratings.put(s.getName(), 0);
        }
    }

    public List<RoadmapTask> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    public void replaceTasks(List<RoadmapTask> nextTasks) {
        tasks.clear();
        if (nextTasks != null) {
            tasks.addAll(nextTasks);
        }
    }

    public void addTask(RoadmapTask task) {
        if (task != null) {
            tasks.add(0, task);
        }
    }

    public Optional<RoadmapTask> findTask(String taskId) {
        return tasks.stream().filter(t -> t.getId().equals(taskId)).findFirst();
    }

    public void removeTask(String taskId) {
        tasks.removeIf(t -> t.getId().equals(taskId));
    }

    @Override
    public String displayLabel() {
        return studentName + " (" + readinessScore + "% ready)";
    }
}
