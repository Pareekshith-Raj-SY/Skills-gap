package skillgap.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Target tech career role inheriting identity from BaseEntity and composing benchmark skills.
 */
public class Role extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private final String slug;
    private final String title;
    private final String category;
    private final String level;
    private final String salaryRange;
    private final String description;
    private final boolean systemRole;
    private final List<Skill> skills = new ArrayList<>();

    public Role(String id, String slug, String title, String category, String level,
                String salaryRange, String description, boolean systemRole, List<Skill> skills) {
        super(id);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Role title is required");
        }
        this.slug = (slug == null || slug.isBlank()) ? title.toLowerCase().replaceAll("[^a-z0-9]+", "-") : slug.trim();
        this.title = title.trim();
        this.category = (category == null || category.isBlank()) ? "Engineering" : category.trim();
        this.level = (level == null || level.isBlank()) ? "Junior / Entry" : level.trim();
        this.salaryRange = (salaryRange == null || salaryRange.isBlank()) ? "Custom Role" : salaryRange.trim();
        this.description = description == null ? "" : description.trim();
        this.systemRole = systemRole;
        if (skills != null) {
            this.skills.addAll(skills);
        }
    }

    public String getSlug() {
        return slug;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getLevel() {
        return level;
    }

    public String getSalaryRange() {
        return salaryRange;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSystemRole() {
        return systemRole;
    }

    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    @Override
    public String displayLabel() {
        return title + " (" + category + ")";
    }
}
