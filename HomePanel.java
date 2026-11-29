import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

public class HomePanel extends Theme.NightPanel {

    public HomePanel(Runnable[] open) {
        setLayout(new BorderLayout());

        add(new TitleBanner(), BorderLayout.NORTH);

        JPanel row = new JPanel(new GridLayout(1, 4, 26, 0));
        row.setOpaque(false);
        row.add(new RealmCard(Icons.CAMPAIGN, "Campaigns", "Chronicles & Realms",
                "Plan every quest, setting and theme, and decide which heroes march in each party.",
                Theme.ARCANE, open[0]));
        row.add(new RealmCard(Icons.CHARACTER, "Characters", "Heroes & Companions",
                "Keep a roll of your adventurers: species, class, level and the gear they carry.",
                Theme.CRIMSON, open[1]));
        row.add(new RealmCard(Icons.ITEM, "Items", "Treasures & Arms",
                "Catalogue weapons, armor and trinkets, ranked from Common to Legendary.",
                Theme.AMBER, open[2]));
        row.add(new RealmCard(Icons.RULES, "Rules", "Lore & Reference",
                "Store the rulebook entries for characters, spells and gear that items draw upon.",
                Theme.EMERALD, open[3]));

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(row);
        add(center, BorderLayout.CENTER);

        JLabel foot = Theme.label("BY CCINFOM GROUP 8 S40B",
                Font.ITALIC, 14, Theme.alpha(Theme.PARCH_DARK, 200));
        foot.setHorizontalAlignment(SwingConstants.CENTER);
        foot.setBorder(BorderFactory.createEmptyBorder(0, 0, 26, 0));
        add(foot, BorderLayout.SOUTH);
    }

    // ------------------------------------------------------------------
    private static class TitleBanner extends JComponent {
        TitleBanner() { setPreferredSize(new Dimension(10, 170)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            int w = getWidth(), cx = w / 2;

            Font small = Theme.serif(Font.BOLD, 15);
            g2.setFont(small);
            String over = "A   D & D   C A M P A I G N   M A N A G E R";
            g2.setColor(Theme.alpha(Theme.PARCH_DARK, 210));
            g2.drawString(over, cx - g2.getFontMetrics().stringWidth(over) / 2, 52);

            Font big = Theme.serif(Font.BOLD, 50);
            g2.setFont(big);
            String title = "Dungeon Master's Codex";
            FontMetrics fm = g2.getFontMetrics();
            int tx = cx - fm.stringWidth(title) / 2, ty = 106;
            g2.setColor(new Color(0, 0, 0, 170));
            g2.drawString(title, tx + 3, ty + 3);
            g2.setPaint(new GradientPaint(0, ty - 38, Theme.GOLD_LIGHT, 0, ty + 4, Theme.GOLD_DARK));
            g2.drawString(title, tx, ty);

            // ornamental divider
            int y = 128;
            g2.setPaint(new GradientPaint(cx - 230, y, Theme.alpha(Theme.GOLD, 0), cx - 14, y, Theme.GOLD));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(new Line2D.Float(cx - 230, y, cx - 16, y));
            g2.setPaint(new GradientPaint(cx + 16, y, Theme.GOLD, cx + 230, y, Theme.alpha(Theme.GOLD, 0)));
            g2.draw(new Line2D.Float(cx + 16, y, cx + 230, y));
            g2.setColor(Theme.GOLD);
            Path2D d = new Path2D.Float();
            d.moveTo(cx, y - 7); d.lineTo(cx + 7, y); d.lineTo(cx, y + 7); d.lineTo(cx - 7, y); d.closePath();
            g2.fill(d);
            g2.fill(new Ellipse2D.Float(cx - 24, y - 2.5f, 5, 5));
            g2.fill(new Ellipse2D.Float(cx + 19, y - 2.5f, 5, 5));

            g2.setFont(Theme.serif(Font.ITALIC, 18));
            String sub = "Choose thy realm, brave adventurer!";
            g2.setColor(Theme.PARCH_LIGHT);
            g2.drawString(sub, cx - g2.getFontMetrics().stringWidth(sub) / 2, 158);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    private static class RealmCard extends JComponent {
        private static final int LIFT = 10;
        private final String icon, title, tagline, blurb;
        private final Color accent;
        private float hover = 0f, target = 0f;
        private final Timer anim;

        RealmCard(String icon, String title, String tagline, String blurb, Color accent, Runnable onOpen) {
            this.icon = icon; this.title = title; this.tagline = tagline; this.blurb = blurb; this.accent = accent;
            setPreferredSize(new Dimension(256, 396 + LIFT));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Enter " + title);

            anim = new Timer(15, e -> {
                hover += (target - hover) * 0.28f;
                if (Math.abs(target - hover) < 0.01f) { hover = target; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { target = 1f; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { target = 0f; anim.start(); }
                @Override public void mouseReleased(MouseEvent e) {
                    if (contains(e.getPoint())) onOpen.run();
                }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            int w = getWidth(), h = getHeight() - LIFT;
            g2.translate(0, LIFT - LIFT * hover);

            // shadow
            g2.setColor(new Color(0, 0, 0, (int) (80 + 40 * hover)));
            g2.fill(new RoundRectangle2D.Float(6, 10, w - 12, h - 6, 26, 26));

            RoundRectangle2D card = new RoundRectangle2D.Float(2, 2, w - 5, h - 5, 26, 26);
            g2.setPaint(new GradientPaint(0, 0, Theme.INK_LIGHT, 0, h, Theme.INK));
            g2.fill(card);
            g2.setPaint(new GradientPaint(0, 0, Theme.alpha(accent, (int) (70 + 60 * hover)), 0, h * 0.6f, Theme.alpha(accent, 0)));
            g2.fill(card);

            g2.setStroke(new BasicStroke(2.2f));
            g2.setColor(hover > 0.5f ? Theme.GOLD : Theme.GOLD_DARK);
            g2.draw(card);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(Theme.alpha(Theme.GOLD, 70));
            g2.draw(new RoundRectangle2D.Float(8, 8, w - 17, h - 17, 20, 20));

            Icons.medallion(g2, icon, w / 2.0, 84, 46, accent, hover);

            g2.setFont(Theme.serif(Font.BOLD, 26));
            g2.setColor(Theme.GOLD);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(title, (w - fm.stringWidth(title)) / 2, 178);

            g2.setFont(Theme.serif(Font.ITALIC, 14));
            g2.setColor(Theme.alpha(Theme.PARCH_DARK, 220));
            fm = g2.getFontMetrics();
            g2.drawString(tagline, (w - fm.stringWidth(tagline)) / 2, 200);

            g2.setColor(Theme.alpha(Theme.GOLD, 150));
            g2.fill(diamond(w / 2f, 218, 4));

            g2.setFont(Theme.serif(Font.PLAIN, 14));
            g2.setColor(Theme.PARCH_LIGHT);
            fm = g2.getFontMetrics();
            int y = 244;
            for (String line : Theme.wrap(blurb, fm, w - 56)) {
                g2.drawString(line, (w - fm.stringWidth(line)) / 2, y);
                y += 19;
            }

            // enter pill
            int bw = w - 64, bh = 38, bx = 32, by = h - 62;
            RoundRectangle2D pill = new RoundRectangle2D.Float(bx, by, bw, bh, 20, 20);
            g2.setPaint(new GradientPaint(0, by, Theme.alpha(Theme.GOLD, (int) (hover * 255)), 0, by + bh,
                    Theme.alpha(Theme.GOLD_DARK, (int) (hover * 255))));
            g2.fill(pill);
            g2.setColor(Theme.GOLD);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(pill);
            g2.setFont(Theme.serif(Font.BOLD, 15));
            String label = "Enter the Realm!!";
            fm = g2.getFontMetrics();
            g2.setColor(hover > 0.5f ? new Color(0x2b1a08) : Theme.GOLD);
            g2.drawString(label, bx + (bw - fm.stringWidth(label)) / 2, by + 24);
            g2.dispose();
        }

        private static Shape diamond(float cx, float cy, float r) {
            Path2D p = new Path2D.Float();
            p.moveTo(cx, cy - r); p.lineTo(cx + r, cy); p.lineTo(cx, cy + r); p.lineTo(cx - r, cy); p.closePath();
            return p;
        }
    }
}
