import java.awt.*;
import java.time.*;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class ReportPanel extends JPanel implements Refreshable {

    public enum Mode {
        DAY("Per Day"), MONTH("Per Month"), YEAR("Per Year");
        private final String label;
        Mode(String l) { label = l; }
        @Override public String toString() { return label; }
    }

    public static class Period {
        public final Mode mode;
        public final int year, month, day;

        public Period(Mode mode, int year, int month, int day) {
            this.mode = mode; this.year = year; this.month = month; this.day = day;
        }

        public LocalDate start() {
            switch (mode) {
                case DAY:   return LocalDate.of(year, month, day);
                case MONTH: return LocalDate.of(year, month, 1);
                default:    return LocalDate.of(year, 1, 1);
            }
        }

        public LocalDate end() {
            switch (mode) {
                case DAY:   return start().plusDays(1);
                case MONTH: return start().plusMonths(1);
                default:    return start().plusYears(1);
            }
        }

        public String describe() {
            String m = Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
            switch (mode) {
                case DAY:   return m + " " + day + ", " + year;
                case MONTH: return m + " " + year;
                default:    return String.valueOf(year);
            }
        }
    }

    public static class Result {
        public final String[] columns;
        public final List<Object[]> rows;
        public Result(String[] columns, List<Object[]> rows) { this.columns = columns; this.rows = rows; }
    }

    public interface Source {
        Result run(String reportName, Period period) throws Exception;
    }

    private final Source source;
    private final JComboBox<String> reports = new JComboBox<>();
    private final JLabel campaignLabel = Theme.caption("Campaign");
    private final JComboBox<String> campaignFilter = new JComboBox<>();
    private final JComboBox<Mode> mode = new JComboBox<>(Mode.values());
    private final JComboBox<Integer> year = new JComboBox<>();
    private final JComboBox<String> month = new JComboBox<>();
    private final JComboBox<Integer> day = new JComboBox<>();
    private final FantasyButton generate = new FantasyButton("Generate Report", FantasyButton.Kind.GOLD);

    private final JLabel timeDimLabel = Theme.caption("Time dimension");
    private final JLabel yearLabel = Theme.caption("Year");
    private final JLabel dayLabel = Theme.caption("Day");
    private final JLabel monthLabel = Theme.caption("Month");

    private final JLabel heading = Theme.label("Report Scroll", Font.BOLD, 22, Theme.BROWN);
    private final JLabel sub = Theme.label("Choose a report and a time period.", Font.ITALIC, 15, Theme.BROWN_SOFT);
    private final CardLayout resultCards = new CardLayout();
    private final JPanel results = new JPanel(resultCards);
    private final JLabel message = new JLabel("", SwingConstants.CENTER);
    private final DefaultTableModel model = new DefaultTableModel() {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable grid = new JTable(model);
    private WrapTable wrapper;

    private static final String[] SPEC_REPORTS = {
        "User data",
        "Campaign Data",
        "Character Data",
        "Item Data"
    };

    public ReportPanel(String[] reportNames, Source source) {
        this.source = source;
        setOpaque(false);
        setLayout(new BorderLayout(18, 0));
        setBorder(new EmptyBorder(6, 6, 4, 6));

        reloadReports();
        reloadCampaigns();

        LocalDate today = LocalDate.now();
        for (int y = today.getYear() + 1; y >= today.getYear() - 15; y--) year.addItem(y);
        for (int m = 1; m <= 12; m++) month.addItem(Month.of(m).getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        year.setSelectedItem(today.getYear());
        month.setSelectedIndex(today.getMonthValue() - 1);
        mode.setSelectedItem(Mode.MONTH);
        updateDays(today.getDayOfMonth());
        for (JComboBox<?> cb : new JComboBox<?>[]{reports, campaignFilter, mode, year, month, day}) Theme.combo(cb);

        reports.addActionListener(e -> syncEnabled());
        mode.addActionListener(e -> syncEnabled());
        year.addActionListener(e -> updateDays(-1));
        month.addActionListener(e -> updateDays(-1));
        generate.addActionListener(e -> generate());
        syncEnabled();

        add(buildSidebar(), BorderLayout.WEST);
        add(buildResults(), BorderLayout.CENTER);
    }

    private boolean isAdmin() {
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        return session == null || session.isAdmin();
    }

    private List<String> allowedReports() {
        List<String> list = new ArrayList<>();
        boolean admin = isAdmin();
        for (String r : SPEC_REPORTS) {
            if ("User data".equalsIgnoreCase(r) && !admin) continue;
            list.add(r);
        }
        return list;
    }

    private void reloadReports() {
        String previous = (String) reports.getSelectedItem();
        reports.removeAllItems();
        for (String r : allowedReports()) {
            reports.addItem(r);
        }
        if (previous != null) {
            for (int i = 0; i < reports.getItemCount(); i++) {
                if (previous.equals(reports.getItemAt(i))) {
                    reports.setSelectedIndex(i);
                    syncEnabled();
                    return;
                }
            }
        }
        if (reports.getItemCount() > 0) {
            reports.setSelectedIndex(0);
        }
        syncEnabled();
    }

    private JComponent buildSidebar() {
        Theme.Inset box = new Theme.Inset();
        box.setLayout(new GridBagLayout());
        box.setBorder(new EmptyBorder(16, 18, 18, 18));
        box.setPreferredSize(new Dimension(310, 10));

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL; gc.anchor = GridBagConstraints.NORTH;
        gc.gridwidth = 2;
        int y = 0;
        gc.gridy = y++; gc.insets = new Insets(0, 0, 14, 0);
        box.add(Theme.label("Report Settings", Font.BOLD, 18, Theme.BROWN), gc);

        gc.gridy = y++; gc.insets = new Insets(0, 0, 0, 0);  box.add(Theme.caption("Report"), gc);
        gc.gridy = y++; gc.insets = new Insets(0, 0, 14, 0); box.add(reports, gc);

        gc.gridy = y++; gc.insets = new Insets(0, 0, 0, 0);  box.add(campaignLabel, gc);
        gc.gridy = y++; gc.insets = new Insets(0, 0, 14, 0); box.add(campaignFilter, gc);

        gc.gridy = y++; gc.insets = new Insets(0, 0, 0, 0);  box.add(timeDimLabel, gc);
        gc.gridy = y++; gc.insets = new Insets(0, 0, 14, 0); box.add(mode, gc);

        gc.gridwidth = 1;
        gc.gridy = y; gc.gridx = 0; gc.insets = new Insets(0, 0, 0, 8);  box.add(yearLabel, gc);
        gc.gridx = 1; gc.insets = new Insets(0, 0, 0, 0);               box.add(dayLabel, gc);
        y++;
        gc.gridy = y; gc.gridx = 0; gc.insets = new Insets(0, 0, 14, 8); box.add(year, gc);
        gc.gridx = 1; gc.insets = new Insets(0, 0, 14, 0);              box.add(day, gc);
        y++;
        gc.gridwidth = 2; gc.gridx = 0;
        gc.gridy = y++; gc.insets = new Insets(0, 0, 0, 0);  box.add(monthLabel, gc);
        gc.gridy = y++; gc.insets = new Insets(0, 0, 20, 0); box.add(month, gc);

        generate.setPreferredSize(new Dimension(100, 42));
        gc.gridy = y++; gc.insets = new Insets(0, 0, 0, 0); box.add(generate, gc);

        gc.gridy = y; gc.weighty = 1; gc.fill = GridBagConstraints.BOTH;
        box.add(Box.createVerticalGlue(), gc);
        return box;
    }

    private JComponent buildResults() {
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(heading);
        titles.add(sub);
        right.add(titles, BorderLayout.NORTH);

        message.setFont(Theme.serif(Font.ITALIC, 17));
        message.setForeground(Theme.BROWN_SOFT);
        Theme.table(grid);
        JPanel empty = new JPanel(new BorderLayout());
        empty.setBackground(Theme.PARCH_FIELD);
        empty.setBorder(BorderFactory.createLineBorder(Theme.GOLD_DARK));
        empty.add(message);

        results.setOpaque(false);
        results.add(empty, "message");
        JScrollPane gridScroll = Theme.scroll(grid);
        wrapper = WrapTable.install(grid, gridScroll);
        results.add(gridScroll, "table");
        right.add(results, BorderLayout.CENTER);

        showMessage("Pick a report and a time period, then press \"Generate Report\".");
        return right;
    }

    private boolean isItemReport(String reportName) {
        return reportName != null && reportName.equalsIgnoreCase("Item Data");
    }

    private void reloadCampaigns() {
        String previous = (String) campaignFilter.getSelectedItem();
        campaignFilter.removeAllItems();
        campaignFilter.addItem("All Campaigns");
        if (source instanceof ReportService) {
            for (String camp : ((ReportService) source).getCampaignNames()) {
                campaignFilter.addItem(camp);
            }
        }
        if (previous != null) {
            for (int i = 0; i < campaignFilter.getItemCount(); i++) {
                if (previous.equals(campaignFilter.getItemAt(i))) {
                    campaignFilter.setSelectedIndex(i);
                    return;
                }
            }
        }
        campaignFilter.setSelectedIndex(0);
    }

    private void syncEnabled() {
        String selectedReport = (String) reports.getSelectedItem();
        boolean hasReport = selectedReport != null;
        generate.setEnabled(hasReport);

        boolean showCampaign = hasReport && isItemReport(selectedReport);
        boolean needsDate = hasReport && !showCampaign;

        campaignLabel.setVisible(showCampaign);
        campaignFilter.setVisible(showCampaign);

        timeDimLabel.setVisible(needsDate);
        mode.setVisible(needsDate);
        yearLabel.setVisible(needsDate);
        year.setVisible(needsDate);
        dayLabel.setVisible(needsDate);
        day.setVisible(needsDate);
        monthLabel.setVisible(needsDate);
        month.setVisible(needsDate);

        if (needsDate) {
            Mode m = (Mode) mode.getSelectedItem();
            month.setEnabled(m != Mode.YEAR);
            day.setEnabled(m == Mode.DAY);
        }
    }

    private void updateDays(int keep) {
        if (year.getSelectedItem() == null || month.getSelectedIndex() < 0) return;
        int selected = 1;
        if (keep > 0) selected = keep;
        else if (day.getSelectedItem() != null) selected = (Integer) day.getSelectedItem();
        int len = YearMonth.of((Integer) year.getSelectedItem(), month.getSelectedIndex() + 1).lengthOfMonth();
        day.removeAllItems();
        for (int d = 1; d <= len; d++) day.addItem(d);
        day.setSelectedItem(Math.min(selected, len));
    }

    private Period period() {
        Object selectedYear = year.getSelectedItem();
        int y = LocalDate.now().getYear();
        if (selectedYear instanceof Integer) y = (Integer) selectedYear;
        int m = Math.max(1, month.getSelectedIndex() + 1);
        int d = 1;
        if (day.getSelectedItem() instanceof Integer) d = (Integer) day.getSelectedItem();
        return new Period((Mode) mode.getSelectedItem(), y, m, d);
    }

    private void showMessage(String text) {
        message.setText("<html><div style='text-align:center;width:420px'>" + text + "</div></html>");
        resultCards.show(results, "message");
    }

    private void generate() {
        final String name = (String) reports.getSelectedItem();
        if (name == null) {
            showMessage("No reports available for your account.");
            return;
        }
        if ("User data".equalsIgnoreCase(name) && !isAdmin()) {
            showMessage("Only administrators can view User data reports.");
            return;
        }

        final String selectedCampaign = (String) campaignFilter.getSelectedItem();
        final Period p = period();
        heading.setText(name);

        if (isItemReport(name)) {
            sub.setText("Campaign: " + selectedCampaign);
        } else {
            sub.setText(p.mode + "  -  " + p.describe());
        }

        if (source == null) {
            showMessage("The report engine is not connected yet.<br>Once the queries are plugged into ReportService, "
                    + "your results will appear here.");
            return;
        }
        generate.setEnabled(false);
        showMessage("Gathering the records...");
        new SwingWorker<Result, Void>() {
            @Override protected Result doInBackground() throws Exception {
                if (source instanceof ReportService) {
                    return ((ReportService) source).run(name, p, selectedCampaign);
                }
                return source.run(name, p);
            }
            @Override protected void done() {
                try {
                    Result r = get();
                    if (r == null) {
                        showMessage("This report's queries are not connected yet.");
                    } else if (r.rows.isEmpty()) {
                        if (isItemReport(name)) {
                            showMessage("No items were found for <b>" + selectedCampaign + "</b>.");
                        } else {
                            showMessage("No records were found for <b>" + p.describe() + "</b>.");
                        }
                    } else {
                        model.setRowCount(0);
                        model.setColumnIdentifiers(r.columns);
                        for (Object[] row : r.rows) model.addRow(row);
                        resultCards.show(results, "table");
                        SwingUtilities.invokeLater(wrapper::relayout);
                    }
                } catch (Exception e) {
                    Throwable t = e;
                    if (e.getCause() != null) t = e.getCause();
                    showMessage("The report could not be generated.<br>" + t.getMessage());
                } finally {
                    generate.setEnabled(true);
                }
            }
        }.execute();
    }

    @Override public void refresh() {
        reloadReports();
        reloadCampaigns();
    }
}
