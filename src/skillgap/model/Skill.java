package skillgap.model;

import java.io.Serializable;

/**
 * Encapsulates a benchmark skill required by a target role, with invariant validation.
 */
public final class Skill implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_LEVEL = 5;

    private final String id;
    private final String name;
    private final String category;
    private final int requiredLevel;
    private final Priority priority;
    private final String resourceTitle;
    private final String resourceUrl;
    private final int estimatedHours;

    public Skill(String id, String name, String category, int requiredLevel, Priority priority,
                 String resourceTitle, String resourceUrl, int estimatedHours) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Skill name is required");
        }
        this.id = id == null ? "" : id.trim();
        this.name = name.trim();
        this.category = (category == null || category.isBlank()) ? "Core" : category.trim();
        this.requiredLevel = Math.max(1, Math.min(MAX_LEVEL, requiredLevel));
        this.priority = priority == null ? Priority.MEDIUM : priority;
        this.resourceTitle = (resourceTitle == null || resourceTitle.isBlank())
                ? "Self-Directed Study" : resourceTitle.trim();
        this.resourceUrl = resourceUrl == null ? "" : resourceUrl.trim();
        this.estimatedHours = Math.max(1, estimatedHours);
    }

    public Skill(String name, String category, int requiredLevel, Priority priority) {
        this("", name, category, requiredLevel, priority, "Self-Directed Study", "https://roadmap.sh", 12);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public Priority getPriority() {
        return priority;
    }

    public String getResourceTitle() {
        return resourceTitle;
    }

    public String getResourceUrl() {
        return resourceUrl;
    }

    public int getEstimatedHours() {
        return estimatedHours;
    }
}
