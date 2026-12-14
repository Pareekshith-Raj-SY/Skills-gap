package skillgap.model;

/**
 * Learning roadmap item extending BaseEntity with encapsulated status transitions.
 */
public class RoadmapTask extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private final String skillName;
    private final String title;
    private final String resourceUrl;
    private final int estimatedHours;
    private final Priority priority;
    private TaskStatus status;

    public RoadmapTask(String id, String skillName, String title, String resourceUrl,
                       int estimatedHours, Priority priority, TaskStatus status) {
        super(id);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Task title is required");
        }
        this.skillName = skillName == null ? "General" : skillName.trim();
        this.title = title.trim();
        this.resourceUrl = resourceUrl == null ? "" : resourceUrl.trim();
        this.estimatedHours = Math.max(1, estimatedHours);
        this.priority = priority == null ? Priority.HIGH : priority;
        this.status = status == null ? TaskStatus.TODO : status;
    }

    public String getSkillName() {
        return skillName;
    }

    public String getTitle() {
        return title;
    }

    public String getResourceUrl() {
        return resourceUrl;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }

    public Priority getPriority() {
        return priority;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        if (status != null) {
            this.status = status;
        }
    }

    public void advanceStatus() {
        this.status = this.status.next();
    }

    @Override
    public String displayLabel() {
        return "[" + status.label() + "] " + title;
    }
}
