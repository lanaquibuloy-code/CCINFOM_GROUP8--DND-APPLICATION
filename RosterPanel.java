import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/** Party roster: which characters belong to which campaign (the Character_Campaign table). */
public class RosterPanel extends JPanel implements Refreshable {
    private final JComboBox<Choice> characters = new JComboBox<>();
    private final JComboBox<Choice> campaigns = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Character ID", "Character", "Campaign ID", "Campaign"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable grid = new JTable(model);
    private final JLabel status = Theme.label(" ", Font.ITALIC, 14, Theme.EMERALD);

    public RosterPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 12));
        setBorder(new EmptyBorder(6, 6, 4, 6));

        JLabel intro = Theme.label("Assign heroes to a campaign party. Each pairing appears once in the list below.",
                Font.ITALIC, 15, Theme.BROWN_SOFT);
        add(intro, BorderLayout.NORTH);

        Theme.table(grid);
        add(Theme.scroll(grid), BorderLayout.CENTER);

        Theme.combo(characters);
        Theme.combo(campaigns);
        characters.setPreferredSize(new Dimension(240, 34));
        campaigns.setPreferredSize(new Dimension(240, 34));

        FantasyButton add = new FantasyButton("Add to Party", FantasyButton.Kind.GOLD);
        FantasyButton remove = new FantasyButton("Remove Selected", FantasyButton.Kind.CRIMSON);
        add.addActionListener(e -> addLink());
        remove.addActionListener(e -> removeLink());

        JPanel pick = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pick.setOpaque(false);
        pick.add(Theme.label("Character", Font.BOLD, 15, Theme.BROWN)); pick.add(characters);
        pick.add(Theme.label("Campaign", Font.BOLD, 15, Theme.BROWN));  pick.add(campaigns);
        pick.add(add); pick.add(remove);

        Theme.Inset box = new Theme.Inset();
        box.setLayout(new BorderLayout(0, 6));
        box.setBorder(new EmptyBorder(14, 16, 12, 16));
        box.add(Theme.label("Party Roster", Font.BOLD, 16, Theme.BROWN), BorderLayout.NORTH);
        box.add(pick, BorderLayout.CENTER);
        box.add(status, BorderLayout.SOUTH);
        add(box, BorderLayout.SOUTH);

        refresh();
    }

    private boolean isAdmin() {
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        if (session == null) {
            return false;
        }
        return session.isAdmin();
    }

    private int currentUserId() {
        PlayerAuthService.UserSession session = Main.getCurrentSession();
        if (session == null) {
            return -1;
        }
        return session.id();
    }

    @Override
    public void refresh() {
        boolean admin = isAdmin();
        int userId = currentUserId();

        try (Connection c = DBConnection.get()) {
            characters.removeAllItems();
            campaigns.removeAllItems();

            String charSql;
            if (admin) {
                charSql = "SELECT character_id, character_name FROM `Character` ORDER BY character_name";
            } else {
                charSql = "SELECT character_id, character_name FROM `Character` " +
                          "WHERE user_id = ? OR user_id IS NULL ORDER BY character_name";
            }
            try (PreparedStatement ps = c.prepareStatement(charSql)) {
                if (!admin) {
                    ps.setInt(1, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        characters.addItem(new Choice(
                                rs.getString(1), rs.getString(2) + "  (#" + rs.getString(1) + ")"));
                    }
                }
            }

            String campSql;
            if (admin) {
                campSql = "SELECT campaign_id, campaign_name FROM Campaign ORDER BY campaign_name";
            } else {
                campSql = "SELECT campaign_id, campaign_name FROM Campaign " +
                          "WHERE user_id = ? OR user_id IS NULL ORDER BY campaign_name";
            }
            try (PreparedStatement ps = c.prepareStatement(campSql)) {
                if (!admin) {
                    ps.setInt(1, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        campaigns.addItem(new Choice(
                                rs.getString(1), rs.getString(2) + "  (#" + rs.getString(1) + ")"));
                    }
                }
            }

            model.setRowCount(0);
            String rosterSql;
            if (admin) {
                rosterSql = "SELECT cc.character_id, ch.character_name, cc.campaign_id, ca.campaign_name " +
                            "FROM Character_Campaign cc " +
                            "JOIN `Character` ch ON ch.character_id = cc.character_id " +
                            "JOIN Campaign ca ON ca.campaign_id = cc.campaign_id " +
                            "ORDER BY ca.campaign_name, ch.character_name";
            } else {
                rosterSql = "SELECT cc.character_id, ch.character_name, cc.campaign_id, ca.campaign_name " +
                            "FROM Character_Campaign cc " +
                            "JOIN `Character` ch ON ch.character_id = cc.character_id " +
                            "JOIN Campaign ca ON ca.campaign_id = cc.campaign_id " +
                            "WHERE ca.user_id = ? OR ca.user_id IS NULL " +
                            "ORDER BY ca.campaign_name, ch.character_name";
            }
            try (PreparedStatement ps = c.prepareStatement(rosterSql)) {
                if (!admin) {
                    ps.setInt(1, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4)});
                    }
                }
            }
            note(null, false);
        } catch (SQLException e) {
            note("The database could not be reached. Check DBConnection.java and that MySQL is running.", true);
        }
    }

    private boolean canManageCampaign(int campaignId) throws SQLException {
        if (isAdmin()) {
            return true;
        }
        int userId = currentUserId();
        String sql = "SELECT COUNT(*) FROM Campaign WHERE campaign_id = ? AND (user_id = ? OR user_id IS NULL)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, campaignId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private void addLink() {
        Choice ch = (Choice) characters.getSelectedItem();
        Choice ca = (Choice) campaigns.getSelectedItem();
        if (ch == null || ca == null) {
            Dialogs.error(this, "Create a character and a campaign first.");
            return;
        }
        int charId = Integer.parseInt(ch.value);
        int campId = Integer.parseInt(ca.value);
        try {
            if (!canManageCampaign(campId)) {
                Dialogs.error(this, "You can only add party members to your own campaigns.");
                return;
            }
        } catch (SQLException e) {
            Dialogs.error(this, e.getMessage());
            return;
        }
        if (run("INSERT INTO Character_Campaign (character_id, campaign_id) VALUES (?, ?)", charId, campId)) {
            note("Character added to the party.", false);
        }
    }

    private void removeLink() {
        int row = grid.getSelectedRow();
        if (row < 0) {
            Dialogs.error(this, "Click a row in the list first.");
            return;
        }
        int r = grid.convertRowIndexToModel(row);
        int charId = (Integer) model.getValueAt(r, 0);
        int campId = (Integer) model.getValueAt(r, 2);
        try {
            if (!canManageCampaign(campId)) {
                Dialogs.error(this, "You can only remove party members from your own campaigns.");
                return;
            }
        } catch (SQLException e) {
            Dialogs.error(this, e.getMessage());
            return;
        }
        if (!Dialogs.confirm(this, "Remove from party?",
                "This character will leave the selected campaign.", "Remove")) {
            return;
        }
        if (run("DELETE FROM Character_Campaign WHERE character_id = ? AND campaign_id = ?", charId, campId)) {
            note("Character removed from the party.", false);
        }
    }

    private boolean run(String sql, int a, int b) {
        List<Integer> params = new ArrayList<>();
        params.add(a);
        params.add(b);
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setInt(i + 1, params.get(i));
            }
            ps.executeUpdate();
            refresh();
            return true;
        } catch (SQLException e) {
            String message = String.valueOf(e.getMessage());
            if (message.contains("Duplicate")) {
                Dialogs.error(this, "That character is already in that campaign.");
            } else {
                Dialogs.error(this, message);
            }
            return false;
        }
    }

    private void note(String msg, boolean problem) {
        if (problem) {
            status.setForeground(Theme.CRIMSON);
        } else {
            status.setForeground(Theme.EMERALD);
        }
        if (msg == null) {
            status.setText(" ");
        } else {
            status.setText(msg);
        }
    }
}
