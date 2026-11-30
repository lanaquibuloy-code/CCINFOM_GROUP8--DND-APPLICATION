import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Makes a JTable show ALL of its text, whatever the window size:
 *   - column widths follow the content (short columns stay narrow, long ones get more room)
 *   - text that still does not fit wraps onto more lines instead of ending in "..."
 *   - row heights grow to fit, and everything re-fits when the window is resized
 *
 * Usage:   WrapTable wt = WrapTable.install(table, scrollPane);
 *          ... after you fill the table with new data:  wt.relayout();
 */
public class WrapTable {
    private static final int MAX_NATURAL = 520;   // a single column never asks for more than this
    private static final int MIN_FLOOR   = 90;    // narrowest a column is squeezed before a scrollbar appears
    private static final int PAD         = 28;    // cell padding (left + right) plus a little slack

    private final JTable table;
    private final JScrollPane scroll;
    private int lastWidth = -1;

    private WrapTable(JTable table, JScrollPane scroll) {
        this.table = table;
        this.scroll = scroll;
    }

    public static WrapTable install(JTable table, JScrollPane scroll) {
        WrapTable wt = new WrapTable(table, scroll);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);       // we size the columns ourselves
        WrapRenderer r = new WrapRenderer();
        table.setDefaultRenderer(Object.class, r);
        table.setDefaultRenderer(Number.class, r);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { wt.relayout(false); }
            @Override public void componentShown(ComponentEvent e)   { wt.relayout(true); }
        });
        return wt;
    }

    /** Call after the table's data has changed. */
    public void relayout() { relayout(true); }

    private void relayout(boolean force) {
        int available = scroll.getViewport().getWidth();
        int n = table.getColumnCount();
        if (available <= 0 || n == 0 || table.getRowCount() == 0) return;
        if (!force && available == lastWidth) return;
        lastWidth = available;

        // 1. how wide would each column like to be (one line, no wrapping)?
        FontMetrics fm = table.getFontMetrics(table.getFont());
        FontMetrics hm = table.getTableHeader().getFontMetrics(Theme.serif(Font.BOLD, 14));
        int[] natural = new int[n], min = new int[n];
        for (int c = 0; c < n; c++) {
            int header = hm.stringWidth(String.valueOf(table.getColumnModel().getColumn(c).getHeaderValue())) + PAD;
            int widest = header;
            for (int r = 0; r < table.getRowCount(); r++) {
                Object v = table.getValueAt(r, c);
                widest = Math.max(widest, fm.stringWidth(v == null ? "" : v.toString()) + PAD);
            }
            natural[c] = Math.min(widest, MAX_NATURAL);
            min[c] = Math.min(natural[c], Math.max(MIN_FLOOR, header));
        }

        // 2. share the available width out
        int[] w = allocate(natural, min, available);
        for (int c = 0; c < n; c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(w[c]);
            table.getColumnModel().getColumn(c).setWidth(w[c]);
        }

        // 3. now that the widths are known, make every row tall enough for its wrapped text
        for (int r = 0; r < table.getRowCount(); r++) {
            int h = 32;
            for (int c = 0; c < n; c++) {
                Component comp = table.prepareRenderer(table.getCellRenderer(r, c), r, c);
                comp.setSize(w[c], Short.MAX_VALUE);
                h = Math.max(h, comp.getPreferredSize().height);
            }
            if (table.getRowHeight(r) != h) table.setRowHeight(r, h);
        }
        table.revalidate();
        table.repaint();
    }

    /**
     * Columns that already fit keep their natural width; the rest split what is left.
     * If everything fits, the spare room is handed out in proportion to each column's size.
     */
    private static int[] allocate(int[] natural, int[] min, int total) {
        int n = natural.length;
        int[] w = new int[n];
        boolean[] fixed = new boolean[n];
        int remaining = total, open = n;

        boolean changed = true;
        while (changed && open > 0) {
            changed = false;
            int fair = remaining / open;
            for (int i = 0; i < n; i++) {
                if (!fixed[i] && natural[i] <= fair) {
                    w[i] = natural[i]; fixed[i] = true;
                    remaining -= natural[i]; open--; changed = true;
                }
            }
        }
        if (open > 0) {                                   // some columns must wrap: split the rest evenly
            int share = remaining / open;
            for (int i = 0; i < n; i++) if (!fixed[i]) w[i] = Math.max(min[i], share);
        } else if (remaining > 0) {                       // everything fits: spread the spare room
            int sum = 0;
            for (int x : natural) sum += x;
            for (int i = 0; i < n; i++) w[i] += (int) ((long) remaining * natural[i] / sum);
        }

        int used = 0;
        for (int x : w) used += x;
        if (used < total) w[n - 1] += total - used;       // no gap on the right edge
        return w;
    }

    // ------------------------------------------------------------------
    /** Draws a cell as wrapped text. */
    private static class WrapRenderer extends JTextArea implements TableCellRenderer {
        WrapRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setOpaque(true);
            setBorder(new EmptyBorder(7, 12, 7, 12));
        }

        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            setFont(Theme.serif(Font.PLAIN, 14));
            setText(v == null ? "" : v.toString());
            if (sel) { setBackground(Theme.CRIMSON); setForeground(Theme.PARCH_LIGHT); }
            else {
                setBackground(r % 2 == 0 ? Theme.PARCH_FIELD : Theme.PARCH_ALT);
                setForeground(Theme.BROWN);
            }
            return this;
        }
    }
}
