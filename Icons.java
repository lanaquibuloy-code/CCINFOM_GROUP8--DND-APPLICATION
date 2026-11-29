import java.awt.*;
import java.awt.geom.*;

/** Vector icons for the four realms, drawn with Java2D (no image files needed). */
public final class Icons {
    private Icons() {}

    public static final String CAMPAIGN = "campaign", CHARACTER = "character", ITEM = "item", RULES = "rules";

    /** Round glowing badge with an icon inside. hover is 0..1. */
    public static void medallion(Graphics2D g, String kind, double cx, double cy, double r, Color accent, float hover) {
        medallion(g, kind, cx, cy, r, accent, hover, 1.9);
    }

    public static void medallion(Graphics2D g, String kind, double cx, double cy, double r, Color accent, float hover, double glow) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (r * glow),
                new float[]{0f, 1f}, new Color[]{Theme.alpha(accent, (int) (80 + 90 * hover)), Theme.alpha(accent, 0)}));
        g.fill(new Ellipse2D.Double(cx - r * glow, cy - r * glow, r * glow * 2, r * glow * 2));

        g.setPaint(new GradientPaint((float) cx, (float) (cy - r), lighten(accent), (float) cx, (float) (cy + r), accent.darker().darker()));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(Theme.GOLD);
        g.setStroke(new BasicStroke((float) Math.max(2, r / 14)));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(Theme.alpha(Theme.GOLD, 120));
        g.setStroke(new BasicStroke(1f));
        g.draw(new Ellipse2D.Double(cx - r + 5, cy - r + 5, r * 2 - 10, r * 2 - 10));

        paint(g, kind, cx, cy, r * 1.15, Theme.PARCH_LIGHT, accent.darker().darker());
    }

    private static Color lighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 60), Math.min(255, c.getGreen() + 60), Math.min(255, c.getBlue() + 60));
    }

    /** fg = colour of the icon body, cut = colour of the details cut out of it. */
    public static void paint(Graphics2D g0, String kind, double cx, double cy, double u, Color fg, Color cut) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(fg);
        switch (kind) {
            case CAMPAIGN: castle(g, cx, cy, u, cut); break;
            case CHARACTER: shield(g, cx, cy, u, cut); break;
            case ITEM: sword(g, cx, cy, u, cut); break;
            default: book(g, cx, cy, u, cut);
        }
        g.dispose();
    }

    private static void rect(Graphics2D g, double x, double y, double w, double h) {
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }

    private static void castle(Graphics2D g, double cx, double cy, double u, Color cut) {
        rect(g, cx - .46 * u, cy - .20 * u, .24 * u, .62 * u);
        rect(g, cx + .22 * u, cy - .20 * u, .24 * u, .62 * u);
        rect(g, cx - .26 * u, cy - .02 * u, .52 * u, .44 * u);
        for (double tx : new double[]{cx - .46 * u, cx + .22 * u})
            for (int i = 0; i < 3; i++) rect(g, tx + i * .085 * u, cy - .31 * u, .07 * u, .12 * u);
        for (int i = 0; i < 3; i++) rect(g, cx - .26 * u + i * .225 * u, cy - .13 * u, .07 * u, .12 * u);
        g.setColor(cut);
        rect(g, cx - .08 * u, cy + .20 * u, .16 * u, .22 * u);
        g.fill(new Ellipse2D.Double(cx - .08 * u, cy + .12 * u, .16 * u, .16 * u));
        rect(g, cx - .37 * u, cy - .04 * u, .06 * u, .13 * u);
        rect(g, cx + .31 * u, cy - .04 * u, .06 * u, .13 * u);
    }

    private static void shield(Graphics2D g, double cx, double cy, double u, Color cut) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx - .34 * u, cy - .40 * u);
        p.lineTo(cx + .34 * u, cy - .40 * u);
        p.lineTo(cx + .34 * u, cy + .02 * u);
        p.quadTo(cx + .32 * u, cy + .30 * u, cx, cy + .46 * u);
        p.quadTo(cx - .32 * u, cy + .30 * u, cx - .34 * u, cy + .02 * u);
        p.closePath();
        g.fill(p);
        g.setColor(cut);
        Path2D star = new Path2D.Double();                       // four-pointed star
        double sr = .24 * u, ir = .07 * u;
        for (int i = 0; i < 8; i++) {
            double ang = Math.PI / 4 * i - Math.PI / 2, rad = i % 2 == 0 ? sr : ir;
            double x = cx + Math.cos(ang) * rad, y = cy - .02 * u + Math.sin(ang) * rad;
            if (i == 0) star.moveTo(x, y); else star.lineTo(x, y);
        }
        star.closePath();
        g.fill(star);
    }

    private static void sword(Graphics2D g, double cx, double cy, double u, Color cut) {
        g.rotate(Math.toRadians(40), cx, cy);
        Path2D blade = new Path2D.Double();
        blade.moveTo(cx, cy - .50 * u);
        blade.lineTo(cx + .07 * u, cy - .38 * u);
        blade.lineTo(cx + .07 * u, cy + .12 * u);
        blade.lineTo(cx - .07 * u, cy + .12 * u);
        blade.lineTo(cx - .07 * u, cy - .38 * u);
        blade.closePath();
        g.fill(blade);
        g.fill(new RoundRectangle2D.Double(cx - .23 * u, cy + .12 * u, .46 * u, .08 * u, 4, 4));
        rect(g, cx - .035 * u, cy + .20 * u, .07 * u, .17 * u);
        g.fill(new Ellipse2D.Double(cx - .07 * u, cy + .35 * u, .14 * u, .14 * u));
        g.setColor(cut);
        g.setStroke(new BasicStroke((float) (.025 * u)));
        g.draw(new Line2D.Double(cx, cy - .32 * u, cx, cy + .05 * u));
    }

    private static void book(Graphics2D g, double cx, double cy, double u, Color cut) {
        Path2D left = new Path2D.Double();
        left.moveTo(cx - .47 * u, cy - .30 * u);
        left.quadTo(cx - .25 * u, cy - .40 * u, cx - .02 * u, cy - .24 * u);
        left.lineTo(cx - .02 * u, cy + .38 * u);
        left.quadTo(cx - .25 * u, cy + .25 * u, cx - .47 * u, cy + .32 * u);
        left.closePath();
        g.fill(left);
        g.fill(new Path2D.Double(left, new AffineTransform(-1, 0, 0, 1, 2 * cx, 0)));   // mirrored right page
        g.setColor(cut);
        g.setStroke(new BasicStroke((float) (.03 * u), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double y = cy - .12 * u + i * .12 * u;
            g.draw(new Line2D.Double(cx - .38 * u, y, cx - .12 * u, y + .02 * u));
            g.draw(new Line2D.Double(cx + .12 * u, y + .02 * u, cx + .38 * u, y));
        }
    }
}
