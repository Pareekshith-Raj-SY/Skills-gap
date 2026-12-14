package skillgap.model;

import java.util.Locale;

/**
 * Enum with encapsulated weight and presentation behavior for skill & task priorities.
 */
public enum Priority {
    CRITICAL(1.5, "Critical", "critical", 0),
    HIGH(1.2, "High", "high", 1),
    MEDIUM(1.0, "Medium", "medium", 2);

    private final double weight;
    private final String label;
    private final String cssClass;
    private final int sortOrder;

    Priority(double weight, String label, String cssClass, int sortOrder) {
        this.weight = weight;
        this.label = label;
        this.cssClass = cssClass;
        this.sortOrder = sortOrder;
    }

    public double weight() {
        return weight;
    }

    public String label() {
        return label;
    }

    public String cssClass() {
        return cssClass;
    }

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int sortOrder() {
        return sortOrder;
    }

    public static Priority parse(String raw) {
        if (raw == null || raw.isBlank()) return MEDIUM;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "critical" -> CRITICAL;
            case "high" -> HIGH;
            default -> MEDIUM;
        };
    }
}
