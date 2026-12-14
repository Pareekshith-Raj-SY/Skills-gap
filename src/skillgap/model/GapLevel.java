package skillgap.model;

/**
 * Classifies the severity of a skill gap based on target delta and skill priority.
 */
public enum GapLevel {
    MET("Target Met", "status-met", "gap-met"),
    SMALL("Small Gap", "status-warn", "gap-warn"),
    CRITICAL("Critical Gap", "status-danger", "gap-danger");

    private final String label;
    private final String rowCss;
    private final String badgeCss;

    GapLevel(String label, String rowCss, String badgeCss) {
        this.label = label;
        this.rowCss = rowCss;
        this.badgeCss = badgeCss;
    }

    public String label() {
        return label;
    }

    public String rowCss() {
        return rowCss;
    }

    public String badgeCss() {
        return badgeCss;
    }

    public static GapLevel of(int gap, Priority priority) {
        if (gap <= 0) return MET;
        if (priority == Priority.CRITICAL || gap >= 2) return CRITICAL;
        return SMALL;
    }
}
