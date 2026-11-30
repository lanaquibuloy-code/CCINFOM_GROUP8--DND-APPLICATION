import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import javax.swing.text.JTextComponent;

/**
 * Records management for one table: list + search/filter, view (click a row),
 * add, update and delete.
 */
public class CrudPanel extends JPanel implements Refreshable {
    private static final int FORM_COLUMNS = 3;

    private final String table;
    private final String pk;          // primary key column (must be the first column of the table)
    private final boolean autoPk;     // true if the database generates the key (AUTO_INCREMENT)
    private final String noun;        // "campaign", "character" ... used in messages
    private final Field[] fields;
    private final JComponent[] inputs;

    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int r, int c) { return false; }
        @Override public Class<?> getColumnClass(int c) {
            for (int r = 0; r < getRowCount(); r++) {
                Object v = getValueAt(r, c);
                if (v != null) return v.getClass();
            }
            return Object.class;
        }
    };
    private final JTable grid = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);

    private final JTextField search = new JTextField(18);
    private final JComboBox<String> searchIn = new JComboBox<>();
    private final List<String> searchColumns = new ArrayList<>();
    private final JLabel count = Theme.label("", Font.ITALIC, 13, Theme.BROWN_SOFT);
    private final JLabel status = Theme.label(" ", Font.ITALIC, 14, Theme.EMERALD);

    private Object selectedPk = null;

    public CrudPanel(String table, String pk, boolean autoPk, String noun, Field... fields) {
        this.table = table;
        this.pk = pk;
        this.autoPk = autoPk;
        this.noun = noun;
        this.fields = fields;
        this.inputs = new JComponent[fields.length];

        setOpaque(false);
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(6, 6, 4, 6));

        add(buildFilterBar(), BorderLayout.NORTH);

        Theme.table(grid);
        grid.setRowSorter(sorter);
        grid.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && grid.getSelectedRow() >= 0)
                fill(grid.convertRowIndexToModel(grid.getSelectedRow()));
        });
        add(Theme.scroll(grid), BorderLayout.CENTER);

        add(buildFormArea(), BorderLayout.SOUTH);

        refresh();
    }

    // ---------------------------------------------------------------- layout

    private JComponent buildFilterBar() {
        Theme.field(search);
        searchIn.addItem("All fields");
        if (autoPk) { searchColumns.add(pk); searchIn.addItem("ID"); }
        for (Field f : fields) {
            if (f.type == Field.Type.USER_ID) continue;
            searchColumns.add(f.column);
            searchIn.addItem(f.label);
        }
        Theme.combo(searchIn);                       // after the items, so it is wide enough
        searchIn.addActionListener(e -> applyFilter());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        search.setToolTipText("Type to filter the list");

        FantasyButton reset = new FantasyButton("Reset", FantasyButton.Kind.GHOST);
        reset.addActionListener(e -> { search.setText(""); searchIn.setSelectedIndex(0); });

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(Theme.label("Search", Font.BOLD, 15, Theme.BROWN));
        left.add(search);
        left.add(Theme.label("in", Font.PLAIN, 15, Theme.BROWN));
        left.add(searchIn);
        left.add(reset);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.add(left, BorderLayout.WEST);
        bar.add(count, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildFormArea() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        // short inputs first, long text boxes last
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < fields.length; i++)
            if (fields[i].type != Field.Type.USER_ID && fields[i].type != Field.Type.LONGTEXT) order.add(i);
        for (int i = 0; i < fields.length; i++)
            if (fields[i].type == Field.Type.LONGTEXT) order.add(i);

        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        gc.anchor = GridBagConstraints.WEST;
        int col = 0, row = 0;
        for (int i : order) {
            Field f = fields[i];
            boolean wide = f.type == Field.Type.LONGTEXT;
            if (wide && col != 0) { row++; col = 0; }

            JComponent input = makeInput(f);
            inputs[i] = input;

            gc.gridx = col;
            gc.gridwidth = wide ? FORM_COLUMNS : 1;
            gc.insets = new Insets(0, col == 0 ? 0 : 14, 0, 0);
            gc.gridy = row * 2;
            form.add(Theme.caption(f.label), gc);
            gc.gridy = row * 2 + 1;
            gc.insets = new Insets(0, col == 0 ? 0 : 14, 10, 0);
            form.add(input, gc);

            if (wide) { row++; col = 0; }
            else if (++col == FORM_COLUMNS) { col = 0; row++; }
        }

        FantasyButton add = new FantasyButton("Add " + cap(noun), FantasyButton.Kind.GOLD);
        FantasyButton update = new FantasyButton("Update", FantasyButton.Kind.ARCANE);
        FantasyButton delete = new FantasyButton("Delete", FantasyButton.Kind.CRIMSON);
        FantasyButton clear = new FantasyButton("Clear Form", FantasyButton.Kind.GHOST);
        add.addActionListener(e -> insert());
        update.addActionListener(e -> update());
        delete.addActionListener(e -> delete());
        clear.addActionListener(e -> { clear(); setStatus(null, false); });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(add); buttons.add(update); buttons.add(delete); buttons.add(clear);

        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.add(buttons, BorderLayout.WEST);
        buttonRow.add(status, BorderLayout.CENTER);
        status.setBorder(new EmptyBorder(0, 18, 0, 0));

        Theme.Inset box = new Theme.Inset();
        box.setLayout(new BorderLayout(0, 4));
        box.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel heading = Theme.label(cap(noun) + " Details", Font.BOLD, 16, Theme.BROWN);
        heading.setBorder(new EmptyBorder(0, 0, 8, 0));
        box.add(heading, BorderLayout.NORTH);
        box.add(form, BorderLayout.CENTER);
        box.add(buttonRow, BorderLayout.SOUTH);
        return box;
    }

    private JComponent makeInput(Field f) {
        switch (f.type) {
            case ENUM: {
                JComboBox<String> cb = new JComboBox<>();
                cb.addItem("");
                for (String o : f.options) cb.addItem(o);
                Theme.combo(cb);
                return cb;
            }
            case LOOKUP: {
                JComboBox<Choice> cb = new JComboBox<>();
                cb.addItem(new Choice("", ""));
                Theme.combo(cb);
                return cb;
            }
            case LONGTEXT: {
                JTextArea ta = new JTextArea(2, 20);
                ta.setLineWrap(true);
                ta.setWrapStyleWord(true);
                Theme.field(ta);
                JScrollPane sp = Theme.scroll(ta);
                sp.setPreferredSize(new Dimension(100, 62));
                return new WrapScroll(sp, ta);
            }
            default: {
                JTextField tf = new JTextField();
                Theme.field(tf);
                if (f.type == Field.Type.INT) Theme.digitsOnly(tf);
                return tf;
            }
        }
    }

    /** Lets us treat a scroll-wrapped text area like a plain text component. */
    private static class WrapScroll extends JPanel {
        final JTextArea area;
        WrapScroll(JScrollPane sp, JTextArea area) {
            super(new BorderLayout());
            this.area = area;
            setOpaque(false);
            add(sp);
        }
    }

    // ---------------------------------------------------------------- reading

    private String userOwnerColumn() {
        for (Field f : fields) {
            if (f.type == Field.Type.USER_ID) return f.column;
        }
        return null;
    }

    @Override
    public void refresh() {
        String userCol = userOwnerColumn();
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        boolean scopeByUser = userCol != null && session != null && !session.isAdmin();

        try (Connection c = DBConnection.get()) {
            String sql = "SELECT * FROM `" + table + "`";
            if (scopeByUser) {
                sql += " WHERE `" + userCol + "` = ?";
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                if (scopeByUser) {
                    ps.setInt(1, session.id());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    ResultSetMetaData md = rs.getMetaData();
                    int n = md.getColumnCount();
                    String[] cols = new String[n];
                    for (int i = 0; i < n; i++) cols[i] = md.getColumnLabel(i + 1);
                    model.setRowCount(0);
                    model.setColumnIdentifiers(cols);
                    while (rs.next()) {
                        Object[] row = new Object[n];
                        for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                        model.addRow(row);
                    }
                }
            }
            loadLookups(c);
            tidyColumns();
            setStatus(null, false);
        } catch (SQLException e) {
            setStatus("The database could not be reached. " + friendly(e), true);
        }
        applyFilter();
        clear();
    }

    private void loadLookups(Connection c) throws SQLException {
        for (int i = 0; i < fields.length; i++) {
            Field f = fields[i];
            if (f.type != Field.Type.LOOKUP) continue;
            @SuppressWarnings("unchecked") JComboBox<Choice> cb = (JComboBox<Choice>) inputs[i];
            cb.removeAllItems();
            cb.addItem(new Choice("", ""));
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT `" + f.refValueCol + "`, `" + f.refLabelCol
                         + "` FROM `" + f.refTable + "` ORDER BY `" + f.refLabelCol + "`")) {
                while (rs.next()) {
                    String v = rs.getString(1), l = rs.getString(2);
                    cb.addItem(new Choice(v, v.equals(l) ? l : l + "  (#" + v + ")"));
                }
            }
        }
    }

    /** Friendly column titles, and hide the technical user_id column. */
    private void tidyColumns() {
        for (int i = grid.getColumnCount() - 1; i >= 0; i--) {
            TableColumn tc = grid.getColumnModel().getColumn(i);
            String name = String.valueOf(tc.getIdentifier());
            boolean hidden = false;
            for (Field f : fields) if (f.type == Field.Type.USER_ID && f.column.equals(name)) hidden = true;
            if (hidden) { grid.removeColumn(tc); continue; }
            String title = Theme.pretty(name);
            for (Field f : fields) if (f.column.equals(name)) title = f.label;
            if (name.equals(pk) && autoPk) { title = "ID"; tc.setPreferredWidth(56); tc.setMaxWidth(90); }
            tc.setHeaderValue(title);
        }
    }

    private void applyFilter() {
        String q = search.getText().trim();
        sorter.setRowFilter(null);
        if (!q.isEmpty()) {
            String regex = "(?i)" + Pattern.quote(q);
            int idx = searchIn.getSelectedIndex();
            try {
                if (idx <= 0) sorter.setRowFilter(RowFilter.regexFilter(regex));
                else {
                    int col = model.findColumn(searchColumns.get(idx - 1));
                    if (col >= 0) sorter.setRowFilter(RowFilter.regexFilter(regex, col));
                }
            } catch (Exception ex) {
                sorter.setRowFilter(null);
            }
        }
        count.setText(grid.getRowCount() + " of " + model.getRowCount() + " " + noun + " records");
    }

    private void fill(int modelRow) {
        selectedPk = model.getValueAt(modelRow, 0);
        for (int i = 0; i < fields.length; i++) {
            if (inputs[i] == null) continue;
            int col = model.findColumn(fields[i].column);
            if (col < 0) continue;
            Object v = model.getValueAt(modelRow, col);
            setValue(i, v == null ? "" : v.toString());
            if (fields[i].column.equals(pk)) Theme.lock(inputs[i], true);   // the key itself never changes
        }
        setStatus("Viewing " + noun + " " + selectedPk + " - edit it, then press Update.", false);
    }

    private void clear() {
        selectedPk = null;
        grid.clearSelection();
        for (int i = 0; i < fields.length; i++) {
            if (inputs[i] == null) continue;
            setValue(i, "");
            Theme.lock(inputs[i], false);
        }
    }

    // ---------------------------------------------------------------- writing

    private void insert() {
        if (fields[0].type != Field.Type.USER_ID && text(0).isEmpty()) {
            error("Please fill in \"" + fields[0].label + "\" first.");
            return;
        }
        List<Field> fs = new ArrayList<>();
        List<String> vs = new ArrayList<>();
        StringBuilder cols = new StringBuilder(), qs = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (cols.length() > 0) { cols.append(", "); qs.append(", "); }
            cols.append('`').append(fields[i].column).append('`');
            qs.append('?');
            fs.add(fields[i]);
            vs.add(text(i));
        }
        execute("INSERT INTO `" + table + "` (" + cols + ") VALUES (" + qs + ")", fs, vs, null,
                cap(noun) + " added.");
    }

    private void update() {
        if (selectedPk == null) { error("Click a row in the list first, then change its details."); return; }
        List<Field> fs = new ArrayList<>();
        List<String> vs = new ArrayList<>();
        StringBuilder set = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            Field f = fields[i];
            if (f.column.equals(pk) || f.type == Field.Type.USER_ID) continue;   // never change the key or owner
            if (set.length() > 0) set.append(", ");
            set.append('`').append(f.column).append("` = ?");
            fs.add(f);
            vs.add(text(i));
        }
        String sql = "UPDATE `" + table + "` SET " + set + " WHERE `" + pk + "` = ?";
        String userCol = userOwnerColumn();
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        if (userCol != null && session != null && !session.isAdmin()) {
            sql += " AND `" + userCol + "` = ?";
        }
        execute(sql, fs, vs, selectedPk, cap(noun) + " updated.");
    }

    private void delete() {
        if (selectedPk == null) { error("Click a row in the list first, then press Delete."); return; }
        if (!Dialogs.confirm(this, "Delete this " + noun + "?",
                "The selected " + noun + " will be removed for good. This cannot be undone.", "Delete"))
            return;
        String sql = "DELETE FROM `" + table + "` WHERE `" + pk + "` = ?";
        String userCol = userOwnerColumn();
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        if (userCol != null && session != null && !session.isAdmin()) {
            sql += " AND `" + userCol + "` = ?";
        }
        execute(sql, new ArrayList<>(), new ArrayList<>(), selectedPk, cap(noun) + " deleted.");
    }

    private void execute(String sql, List<Field> fs, List<String> vs, Object pkValue, String okMessage) {
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            int k = 1;
            for (int i = 0; i < fs.size(); i++) bind(ps, k++, fs.get(i), vs.get(i));
            if (pkValue != null) ps.setObject(k++, pkValue);

            String userCol = userOwnerColumn();
            PlayerAuthService.UserSession session = Main.getCurrentSession();
            if (pkValue != null && userCol != null && session != null && !session.isAdmin()) {
                ps.setInt(k++, session.id());
            }

            int affected = ps.executeUpdate();
            refresh();
            if (pkValue != null && affected == 0) {
                error("No matching " + noun + " record was modified (it may belong to another user).");
            } else {
                setStatus(okMessage, false);
            }
        } catch (SQLException e) {
            error(friendly(e));
        } catch (NumberFormatException e) {
            error("A number box contains something that is not a number.");
        }
    }

    private void bind(PreparedStatement ps, int idx, Field f, String v) throws SQLException {
        if (f.type == Field.Type.USER_ID) { ps.setInt(idx, Main.defaultUserId()); return; }
        if (v.isEmpty()) { ps.setNull(idx, Types.VARCHAR); return; }
        boolean number = f.type == Field.Type.INT || (f.type == Field.Type.LOOKUP && f.numeric);
        if (number) ps.setInt(idx, Integer.parseInt(v));
        else ps.setString(idx, v);
    }

    // ---------------------------------------------------------------- input helpers

    private void setValue(int i, String s) {
        JComponent c = inputs[i];
        if (c instanceof WrapScroll) ((WrapScroll) c).area.setText(s);
        else if (c instanceof JTextComponent) ((JTextComponent) c).setText(s);
        else if (c instanceof JComboBox) {
            JComboBox<?> cb = (JComboBox<?>) c;
            cb.setSelectedIndex(0);
            for (int k = 0; k < cb.getItemCount(); k++) {
                Object it = cb.getItemAt(k);
                String v = it instanceof Choice ? ((Choice) it).value : String.valueOf(it);
                if (v.equals(s)) { cb.setSelectedIndex(k); break; }
            }
        }
    }

    private String text(int i) {
        JComponent c = inputs[i];
        if (c == null) return "";
        if (c instanceof WrapScroll) return ((WrapScroll) c).area.getText().trim();
        if (c instanceof JComboBox) {
            Object o = ((JComboBox<?>) c).getSelectedItem();
            return o == null ? "" : o instanceof Choice ? ((Choice) o).value : o.toString();
        }
        return ((JTextComponent) c).getText().trim();
    }

    private void setStatus(String msg, boolean problem) {
        status.setForeground(problem ? Theme.CRIMSON : Theme.EMERALD);
        status.setText(msg == null ? " " : msg);
    }

    private static String cap(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private void error(String msg) { Dialogs.error(this, msg); }

    private static String friendly(SQLException e) {
        String m = String.valueOf(e.getMessage());
        String low = m.toLowerCase();
        if (low.contains("duplicate")) return "A record with that name or key already exists.";
        if (low.contains("foreign key"))
            return "This record is linked to other records (or points to one that does not exist), so the change was refused.";
        if (low.contains("cannot be null") || low.contains("doesn't have a default"))
            return "Some required details are missing. Please fill in every required box.";
        if (low.contains("communications link") || low.contains("connection refused") || low.contains("access denied")
                || low.contains("unknown database") || low.contains("no suitable driver"))
            return "Check DBConnection.java (URL, user, password) and make sure MySQL is running.";
        return m;
    }
}