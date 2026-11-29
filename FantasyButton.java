import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** A painted, rounded, gold-trimmed button. */
public class FantasyButton extends JButton {
    public enum Kind { GOLD, CRIMSON, EMERALD, ARCANE, GHOST, NIGHT }

    private Kind kind;

    public FantasyButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.serif(Font.BOLD, 14));
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public void setKind(Kind k) { this.kind = k; repaint(); }

    private Color textColor() {
        if (!isEnabled()) return new Color(0xd6cfbc);
        switch (kind) {
            case GOLD:  return new Color(0x2b1a08);
            case GHOST: return Theme.BROWN;
            case NIGHT: return Theme.GOLD;
            default:    return Theme.PARCH_LIGHT;
        }
    }

    @Override public Color getForeground() { return kind == null ? super.getForeground() : textColor(); }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth(), h = getHeight();
        ButtonModel m = getModel();
        boolean hover = m.isRollover() && isEnabled();
        RoundRectangle2D rr = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 14, 14);

        Color top, bottom, edge;
        switch (kind) {
            case GOLD:    top = new Color(0xf3cf74); bottom = new Color(0xb98b2e); edge = Theme.GOLD_DARK; break;
            case CRIMSON: top = new Color(0xb94242); bottom = new Color(0x6e1f1f); edge = Theme.GOLD_DARK; break;
            case EMERALD: top = new Color(0x41a07c); bottom = new Color(0x1f5841); edge = Theme.GOLD_DARK; break;
            case ARCANE:  top = new Color(0x8a70d6); bottom = new Color(0x48338f); edge = Theme.GOLD_DARK; break;
            case GHOST:   top = Theme.alpha(Theme.GOLD_DARK, hover ? 70 : 0); bottom = top; edge = Theme.BROWN_SOFT; break;
            default:      top = Theme.alpha(Theme.GOLD, hover ? 60 : 0); bottom = top; edge = Theme.GOLD; break;
        }
        if (!isEnabled()) { top = new Color(0x9b9484); bottom = new Color(0x777061); edge = new Color(0x6a6455); }
        else if (m.isPressed() && kind != Kind.GHOST && kind != Kind.NIGHT) { top = top.darker(); bottom = bottom.darker(); }
        else if (hover && kind != Kind.GHOST && kind != Kind.NIGHT) { top = brighten(top); bottom = brighten(bottom); }

        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fill(rr);
        if (kind != Kind.GHOST && kind != Kind.NIGHT && isEnabled()) {
            g2.setColor(new Color(255, 255, 255, 70));                       // top highlight
            g2.drawLine(8, 2, w - 9, 2);
        }
        g2.setColor(edge);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(rr);
        g2.dispose();
        super.paintComponent(g);
    }

    private static Color brighten(Color c) {
        return new Color(Math.min(255, c.getRed() + 22), Math.min(255, c.getGreen() + 22),
                Math.min(255, c.getBlue() + 22), c.getAlpha());
    }
}
