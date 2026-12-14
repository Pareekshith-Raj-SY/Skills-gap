package skillgap.model;

import java.util.Locale;

/**
 * Enum with state-transition behavior (next()) and InsForge DB value mapping.
 */
public enum TaskStatus {
    TODO("todo", "To Do", "todo"),
    IN_PROGRESS("in_progress", "In Progress", "in_progress"),
    COMPLETED("completed", "Completed", "completed");

    private final String dbValue;
    private final String label;
    private final String cssClass;

    TaskStatus(String dbValue, String label, String cssClass) {
        this.dbValue = dbValue;
        this.label = label;
        this.cssClass = cssClass;
    }

    public String dbValue() {
        return dbValue;
    }

    public String label() {
        return label;
    }

    public String cssClass() {
        return cssClass;
    }

    /** Cycles To Do -> In Progress -> Completed -> To Do. */
    public TaskStatus next() {
        return switch (this) {
            case TODO -> IN_PROGRESS;
            case IN_PROGRESS -> COMPLETED;
            case COMPLETED -> TODO;
        };
    }

    public static TaskStatus parse(String raw) {
        if (raw == null || raw.isBlank()) return TODO;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "in_progress" -> IN_PROGRESS;
            case "completed", "done" -> COMPLETED;
            default -> TODO;
        };
    }
}
