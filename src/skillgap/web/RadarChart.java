package skillgap.web;

import skillgap.service.GapAnalysis;
import skillgap.util.Html;

import java.util.List;
import java.util.Locale;

/**
 * Generates an inline SVG competency radar comparing target role benchmarks with student ratings.
 */
public class RadarChart {
    private static final double CX = 180.0;
    private static final double CY = 160.0;
    private static final double MAX_R = 104.0;
    private static final int MAX_LEVEL = 5;

    public String render(GapAnalysis analysis) {
        List<GapAnalysis.Row> rows = analysis.rows();
        int count = rows.size();
        if (count < 3) {
            return "<svg id=\"radarChart\" viewBox=\"0 0 360 320\" role=\"img\" aria-label=\"Skill Gap Radar Chart\">"
                    + "<text x=\"180\" y=\"160\" text-anchor=\"middle\" fill=\"#64748b\" font-size=\"13\">"
                    + "Add at least 3 skills to render radar</text></svg>";
        }

        StringBuilder svg = new StringBuilder(2048);
        svg.append("<svg id=\"radarChart\" viewBox=\"0 0 360 320\" role=\"img\" aria-label=\"Skill Gap Radar Chart\">");

        // 5 concentric benchmark rings
        for (int ring = 1; ring <= MAX_LEVEL; ring++) {
            StringBuilder pts = new StringBuilder();
            for (int i = 0; i < count; i++) {
                if (i > 0) pts.append(' ');
                pts.append(pointStr(i, count, ring));
            }
            svg.append("<polygon points=\"").append(pts)
               .append("\" fill=\"none\" stroke=\"#cbd5e1\" stroke-width=\"")
               .append(ring == 5 ? "1.4" : "0.9").append("\" opacity=\"0.85\" />");
        }

        // Spokes and axis labels
        StringBuilder labels = new StringBuilder();
        for (int i = 0; i < count; i++) {
            double[] outer = pointAt(i, count, MAX_LEVEL);
            svg.append(String.format(Locale.US,
                    "<line x1=\"%.1f\" y1=\"%.1f\" x2=\"%.1f\" y2=\"%.1f\" stroke=\"#cbd5e1\" stroke-width=\"1\" />",
                    CX, CY, outer[0], outer[1]));

            double angle = (Math.PI * 2.0 * i) / count - Math.PI / 2.0;
            double lx = CX + (MAX_R + 22.0) * Math.cos(angle);
            double ly = CY + (MAX_R + 18.0) * Math.sin(angle);
            double cos = Math.cos(angle);
            String anchor = cos > 0.25 ? "start" : (cos < -0.25 ? "end" : "middle");
            String name = rows.get(i).skill().getName();
            String shortName = name.length() > 16 ? name.substring(0, 15) + "…" : name;
            labels.append(String.format(Locale.US,
                    "<text x=\"%.1f\" y=\"%.1f\" text-anchor=\"%s\" dominant-baseline=\"middle\" font-size=\"10.5\" font-weight=\"600\" fill=\"#334155\">%s</text>",
                    lx, ly, anchor, Html.esc(shortName)));
        }

        // Target benchmark polygon
        StringBuilder targetPts = new StringBuilder();
        StringBuilder currentPts = new StringBuilder();
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < count; i++) {
            GapAnalysis.Row row = rows.get(i);
            if (i > 0) {
                targetPts.append(' ');
                currentPts.append(' ');
            }
            targetPts.append(pointStr(i, count, row.skill().getRequiredLevel()));
            currentPts.append(pointStr(i, count, row.currentLevel()));
            double[] curPt = pointAt(i, count, row.currentLevel());
            dots.append(String.format(Locale.US,
                    "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"3.8\" fill=\"#4f46e5\" stroke=\"#fff\" stroke-width=\"1.5\" />",
                    curPt[0], curPt[1]));
        }

        svg.append("<polygon points=\"").append(targetPts)
           .append("\" fill=\"rgba(245, 158, 11, 0.1)\" stroke=\"#f59e0b\" stroke-width=\"2\" stroke-dasharray=\"5 3\" />");
        svg.append("<polygon points=\"").append(currentPts)
           .append("\" fill=\"rgba(79, 70, 229, 0.24)\" stroke=\"#4f46e5\" stroke-width=\"2.2\" />");
        svg.append(dots).append(labels).append("</svg>");
        return svg.toString();
    }

    private static double[] pointAt(int index, int count, double value) {
        double angle = (Math.PI * 2.0 * index) / count - Math.PI / 2.0;
        double r = (value / MAX_LEVEL) * MAX_R;
        return new double[]{CX + r * Math.cos(angle), CY + r * Math.sin(angle)};
    }

    private static String pointStr(int index, int count, double value) {
        double[] pt = pointAt(index, count, value);
        return String.format(Locale.US, "%.1f,%.1f", pt[0], pt[1]);
    }
}
