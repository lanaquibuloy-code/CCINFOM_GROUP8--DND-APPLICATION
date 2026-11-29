import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import javax.swing.table.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/** All the fantasy look-and-feel lives here: colours, fonts, painted panels and widget styling. */
public final class Theme {
    private Theme() {}

    // ---------- palette ----------
    public static final Color NIGHT_TOP    = new Color(0x0e0919);
    public static final Color NIGHT_BOTTOM = new Color(0x2d1c43);
    public static final Color INK          = new Color(0x1c1430);
    public static final Color INK_LIGHT    = new Color(0x2f2347);
    public static final Color PARCH_LIGHT  = new Color(0xf6ebd1);
    public static final Color PARCH_DARK   = new Color(0xe0cc9b);
    public static final Color PARCH_FIELD  = new Color(0xfcf6e4);
    public static final Color PARCH_ALT    = new Color(0xf1e4c1);
    public static final Color BROWN        = new Color(0x3a281a);
    public static final Color BROWN_SOFT   = new Color(0x735a3d);
    public static final Color GOLD_LIGHT   = new Color(0xffeeb0);
    public static final Color GOLD         = new Color(0xe3b857);
    public static final Color GOLD_DARK    = new Color(0x8f6a22);
    public static final Color CRIMSON      = new Color(0x9c3030);
    public static final Color EMERALD      = new Color(0x2f7b60);
    public static final Color ARCANE       = new Color(0x6b50b9);
    public static final Color AMBER        = new Color(0xc98a2c);

    // ---------- fonts ----------
    private static final String SERIF = pickFont("Palatino Linotype", "Book Antiqua", "Palatino",
            "Cambria", "Georgia", "Times New Roman", Font.SERIF);

    private static String pickFont(String... names) {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String n : names) if (have.contains(n)) return n;
        return Font.SERIF;
    }

    public static Font serif(int style, float size) {
        return new Font(SERIF, style, 12).deriveFont(style, size);
    }

    /** One-time setup: look and feel plus a few global defaults. */
    public static void install() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        UIManager.put("ToolTip.background", INK);
        UIManager.put("ToolTip.foreground", GOLD_LIGHT);
        UIManager.put("ToolTip.font", serif(Font.PLAIN, 13));
        UIManager.put("ToolTip.border", new CompoundBorder(new LineBorder(GOLD_DARK, 1), new EmptyBorder(4, 8, 4, 8)));
    }

    /** campaign_name -> Campaign Name */
    public static String pretty(String column) {
        StringBuilder sb = new StringBuilder();
        for (String part : column.split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(part.equalsIgnoreCase("id") ? "ID" : Character.toUpperCase(part.charAt(0)) + part.substring(1));
        }
        return sb.toString();
    }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    public static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Simple word wrap for painted text. */
    public static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(test) > width && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    // ---------- painted containers ----------

    /** Starry night sky. Every screen sits on one of these. */
    public static class NightPanel extends JPanel {
        private final float[][] stars = new float[150][4];

        public NightPanel() {
            setOpaque(true);
            Random r = new Random(11);
            for (float[] s : stars) {
                s[0] = r.nextFloat();
                s[1] = r.nextFloat();
                s[2] = 1f + r.nextFloat() * 1.8f;
                s[3] = 0.25f + r.nextFloat() * 0.7f;
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, NIGHT_TOP, 0, h, NIGHT_BOTTOM));
            g2.fillRect(0, 0, w, h);

            // arcane glow rising from the top
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, -h * 0.1f), Math.max(w, h) * 0.8f,
                    new float[]{0f, 1f}, new Color[]{alpha(ARCANE, 90), alpha(ARCANE, 0)}));
            g2.fillRect(0, 0, w, h);

            for (float[] s : stars) {
                g2.setColor(new Color(1f, 0.96f, 0.82f, s[3]));
                g2.fill(new Ellipse2D.Float(s[0] * w, s[1] * h, s[2], s[2]));
            }

            // vignette
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h / 2f), Math.max(w, h) * 0.75f,
                    new float[]{0.55f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
            g2.fillRect(0, 0, w, h);
            g2.dispose();
        }
    }

    /** A sheet of old parchment with a gold frame. */
    public static class Parchment extends JPanel {
        private final int arc;

        public Parchment() { this(22); }
        public Parchment(int arc) {
            this.arc = arc;
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, w - 3, h - 3, arc, arc);
            g2.setColor(new Color(0, 0, 0, 90));
            g2.fill(new RoundRectangle2D.Float(4, 6, w - 6, h - 6, arc, arc));   // soft shadow
            g2.setPaint(new GradientPaint(0, 0, PARCH_LIGHT, 0, h, PARCH_DARK));
            g2.fill(shape);
            g2.setColor(GOLD_DARK);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(shape);
            g2.setColor(alpha(GOLD_DARK, 110));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(7, 7, w - 15, h - 15, arc - 8, arc - 8));
            g2.dispose();
        }
    }

    /** A darker inset box used for side panels on parchment. */
    public static class Inset extends JPanel {
        public Inset() { setOpaque(false); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1.5f, getHeight() - 1.5f, 16, 16);
            g2.setColor(alpha(PARCH_DARK, 150));
            g2.fill(shape);
            g2.setColor(alpha(GOLD_DARK, 150));
            g2.draw(shape);
            g2.dispose();
        }
    }

    // ---------- small helpers ----------

    public static JLabel label(String text, int style, float size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(serif(style, size));
        l.setForeground(color);
        return l;
    }

    /** Caption that sits above an input. */
    public static JLabel caption(String text) {
        JLabel l = label(text, Font.BOLD, 13, BROWN_SOFT);
        l.setBorder(new EmptyBorder(0, 2, 2, 0));
        return l;
    }

    /** Small arrow drawn with shapes, so we never depend on font glyphs. dir: 0 left, 1 right, 2 up, 3 down. */
    public static Icon arrow(int dir, Color color, int size) {
        return new Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = aa(g);
                g2.setColor(color);
                Path2D p = new Path2D.Float();
                float s = size;
                switch (dir) {
                    case 0: p.moveTo(x + s, y); p.lineTo(x, y + s / 2); p.lineTo(x + s, y + s); break;
                    case 1: p.moveTo(x, y); p.lineTo(x + s, y + s / 2); p.lineTo(x, y + s); break;
                    case 2: p.moveTo(x, y + s); p.lineTo(x + s / 2, y); p.lineTo(x + s, y + s); break;
                    default: p.moveTo(x, y); p.lineTo(x + s / 2, y + s); p.lineTo(x + s, y);
                }
                p.closePath();
                g2.fill(p);
                g2.dispose();
            }
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
        };
    }

    // ---------- widget styling ----------

    public static void field(JTextComponent t) {
        t.setFont(serif(Font.PLAIN, 15));
        t.setBackground(PARCH_FIELD);
        t.setForeground(BROWN);
        t.setCaretColor(BROWN);
        t.setSelectionColor(ARCANE);
        t.setSelectedTextColor(Color.WHITE);
        t.setDisabledTextColor(BROWN_SOFT);
        t.setBorder(new CompoundBorder(new LineBorder(GOLD_DARK, 1), new EmptyBorder(5, 8, 5, 8)));
    }

    /** Greys an input out (used for a key that must not be edited). */
    public static void lock(JComponent c, boolean locked) {
        c.setEnabled(!locked);
        if (c instanceof JTextComponent) c.setBackground(locked ? PARCH_ALT : PARCH_FIELD);
    }

    /** Only digits may be typed. */
    public static void digitsOnly(JTextField t) {
        ((AbstractDocument) t.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                if (s != null && s.matches("\\d*")) super.insertString(fb, off, s, a);
            }
            @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                if (s == null || s.matches("\\d*")) super.replace(fb, off, len, s, a);
            }
        });
    }

    public static <T> void combo(JComboBox<T> cb) {
        cb.setUI(new ComboUI());
        cb.setFont(serif(Font.PLAIN, 15));
        cb.setForeground(BROWN);
        cb.setBackground(PARCH_FIELD);
        cb.setBorder(new LineBorder(GOLD_DARK, 1));
        cb.setRenderer(new ListRenderer());
        cb.setMaximumRowCount(10);
        cb.setPreferredSize(new Dimension(cb.getPreferredSize().width + 10, 34));
    }

    private static class ListRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                 boolean sel, boolean focus) {
            super.getListCellRendererComponent(list, value, index, sel, false);
            String t = value == null ? "" : value.toString();
            setText(t.isEmpty() ? "(none)" : t);
            setFont(serif(Font.PLAIN, 15));
            setBorder(new EmptyBorder(5, 9, 5, 9));
            if (index >= 0) {
                setBackground(sel ? ARCANE : PARCH_FIELD);
                setForeground(sel ? Color.WHITE : BROWN);
            }
            return this;
        }
    }

    private static class ComboUI extends BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = aa(g);
                    g2.setColor(isEnabled() ? PARCH_DARK : PARCH_ALT);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    g2.setColor(GOLD_DARK);
                    g2.fillRect(0, 0, 1, getHeight());
                    g2.setColor(isEnabled() ? BROWN : BROWN_SOFT);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    g2.fill(new Polygon(new int[]{cx - 5, cx + 5, cx}, new int[]{cy - 2, cy - 2, cy + 3}, 3));
                    g2.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setFocusable(false);
            b.setContentAreaFilled(false);
            return b;
        }

        @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean hasFocus) {
            g.setColor(comboBox.isEnabled() ? PARCH_FIELD : PARCH_ALT);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override @SuppressWarnings("unchecked")
        public void paintCurrentValue(Graphics g, Rectangle r, boolean hasFocus) {
            ListCellRenderer<Object> rend = comboBox.getRenderer();
            Component c = rend.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
            c.setFont(comboBox.getFont());
            c.setForeground(comboBox.isEnabled() ? BROWN : BROWN_SOFT);
            c.setBackground(comboBox.isEnabled() ? PARCH_FIELD : PARCH_ALT);
            currentValuePane.paintComponent(g, c, comboBox, r.x, r.y, r.width, r.height, c instanceof JPanel);
        }

        @Override protected ComboPopup createPopup() {
            BasicComboPopup p = new BasicComboPopup(comboBox);
            p.setBorder(new LineBorder(GOLD_DARK, 1));
            for (Component c : p.getComponents())
                if (c instanceof JScrollPane) styleScrollBars((JScrollPane) c);
            return p;
        }
    }

    private static class ScrollUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = GOLD_DARK;
            trackColor = PARCH_DARK;
        }
        @Override protected JButton createDecreaseButton(int o) { return none(); }
        @Override protected JButton createIncreaseButton(int o) { return none(); }
        private JButton none() {
            JButton b = new JButton();
            Dimension d = new Dimension(0, 0);
            b.setPreferredSize(d); b.setMinimumSize(d); b.setMaximumSize(d);
            return b;
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(PARCH_DARK);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = aa(g);
            g2.setColor(isDragging || isThumbRollover() ? GOLD : GOLD_DARK);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
            g2.dispose();
        }
    }

    private static void styleScrollBars(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new ScrollUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(13, 0));
        if (sp.getHorizontalScrollBar() != null) {
            sp.getHorizontalScrollBar().setUI(new ScrollUI());
            sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 13));
        }
        sp.getVerticalScrollBar().setUnitIncrement(18);
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        if (c instanceof JTable) sp.setColumnHeaderView(((JTable) c).getTableHeader());
        sp.setBorder(new LineBorder(GOLD_DARK, 1));
        sp.getViewport().setBackground(PARCH_FIELD);
        styleScrollBars(sp);
        return sp;
    }

    public static void table(JTable t) {
        t.setRowHeight(32);
        t.setFont(serif(Font.PLAIN, 14));
        t.setForeground(BROWN);
        t.setBackground(PARCH_FIELD);
        t.setGridColor(new Color(0xdcc791));
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(CRIMSON);
        t.setSelectionForeground(PARCH_LIGHT);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableCellRenderer cells = new CellRenderer();
        t.setDefaultRenderer(Object.class, cells);
        t.setDefaultRenderer(Number.class, cells);
        JTableHeader h = t.getTableHeader();
        h.setDefaultRenderer(new HeaderRenderer());
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 36));
        h.setBackground(INK_LIGHT);
    }

    private static class CellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setHorizontalAlignment(LEFT);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setFont(serif(Font.PLAIN, 14));
            if (!sel) {
                setBackground(r % 2 == 0 ? PARCH_FIELD : PARCH_ALT);
                setForeground(BROWN);
            }
            String s = v == null ? "" : v.toString();
            setToolTipText(s.length() > 28 ? s : null);
            return this;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            setBackground(INK_LIGHT);
            setForeground(GOLD);
            setFont(serif(Font.BOLD, 14));
            setHorizontalAlignment(LEFT);
            setBorder(new CompoundBorder(new MatteBorder(0, 0, 2, 0, GOLD_DARK), new EmptyBorder(0, 12, 0, 12)));
            setIcon(null);
            RowSorter<?> rs = t.getRowSorter();
            if (rs != null && !rs.getSortKeys().isEmpty()) {
                RowSorter.SortKey k = rs.getSortKeys().get(0);
                if (k.getColumn() == t.convertColumnIndexToModel(c) && k.getSortOrder() != SortOrder.UNSORTED) {
                    setHorizontalTextPosition(LEFT);
                    setIconTextGap(8);
                    setIcon(arrow(k.getSortOrder() == SortOrder.ASCENDING ? 2 : 3, GOLD, 8));
                }
            }
            return this;
        }
    }
}
