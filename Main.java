import java.awt.*;
import java.sql.*;
import javax.swing.*;

public class Main {
    private static final String HALL = "hall";
    private static final CardLayout cards = new CardLayout();
    private static final JPanel root = new JPanel(cards);
    private static final String[] KEYS = {"campaigns", "characters", "items", "rules"};
    private static final SectionPanel[] sections = new SectionPanel[4];
    private static PlayerAuthService.UserSession currentSession;
    private static int dmId = -1;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();

            PlayerAuthService authService = new PlayerAuthService();
            LoginDialog loginDialog = new LoginDialog(null, authService);
            PlayerAuthService.UserSession session = loginDialog.showAndGetSession();

            if (session == null) {
                System.exit(0);
                return;
            }

            currentSession = session;
            buildWindow();
        });
    }

    // ---------- window ----------
    private static void buildWindow() {
        String title = "Dungeon Master's Codex";
        if (currentSession != null) {
            title += " — " + currentSession.username() + " (" + currentSession.role() + ")";
        }

        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(buildContent());
        frame.setSize(1180, 780);
        frame.setMinimumSize(new Dimension(1120, 720));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    static JComponent buildContent() {
        ReportPanel.Source reports = new ReportService();

        // 1. Campaigns -------------------------------------------------
        SectionPanel campaigns = new SectionPanel("Campaigns", "Chronicles & Realms",
                Icons.CAMPAIGN, Theme.ARCANE, Main::goHome);
        campaigns.addTab("Records", new CrudPanel("Campaign", "campaign_id", true, "campaign",
                Field.text("campaign_name"),
                Field.longText("campaign_description").label("Description"),
                Field.text("campaign_theme"),
                Field.text("campaign_setting"),
                Field.userId("user_id")));
        campaigns.addTab("Party Roster", new RosterPanel());
        campaigns.addTab("Report", new ReportPanel(new String[]{
                "Party activity by campaign", "Campaign themes and settings"}, reports));

        // 2. Characters ------------------------------------------------
        SectionPanel characters = new SectionPanel("Characters", "Heroes & Companions",
                Icons.CHARACTER, Theme.CRIMSON, Main::goHome);
        characters.addTab("Records", new CrudPanel("Character", "character_id", true, "character",
                Field.text("character_name"),
                Field.choice("character_species", "Aasimar", "Dragonborn", "Dwarf", "Elf", "Gnome",
                        "Goliath", "Halfling", "Human", "Orc", "Tiefling").label("Species"),
                Field.choice("character_class", "Barbarian", "Bard", "Cleric", "Druid", "Fighter", "Monk",
                        "Paladin", "Ranger", "Rogue", "Sorcerer", "Warlock", "Wizard").label("Class"),
                Field.num("character_level").label("Level"),
                Field.lookup("item_id", "Item", "item_id", "item_name", true).label("Equipped Item"),
                Field.userId("user_id")));
        characters.addTab("Report", new ReportPanel(new String[]{
                "Characters by class and level", "Species and class mix"}, reports));

        // 3. Items -----------------------------------------------------
        SectionPanel items = new SectionPanel("Items", "Treasures & Arms",
                Icons.ITEM, Theme.AMBER, Main::goHome);
        items.addTab("Records", new CrudPanel("Item", "item_id", true, "item",
                Field.text("item_name"),
                Field.choice("item_type", "Weapon", "Armor", "Tools", "Currency").label("Type"),
                Field.choice("item_tier", "Common", "Uncommon", "Rare", "VeryRare", "Legendary").label("Tier"),
                Field.lookup("rule_name", "Reference", "rule_name", "rule_name", false).label("Rulebook Entry")));
        items.addTab("Report", new ReportPanel(new String[]{
                "Items by tier and type", "Items and their rulebook entries"}, reports));

        // 4. Rules -----------------------------------------------------
        SectionPanel rules = new SectionPanel("Rules", "Lore & Reference",
                Icons.RULES, Theme.EMERALD, Main::goHome);
        rules.addTab("Records", new CrudPanel("Reference", "rule_name", false, "rule",
                Field.text("rule_name"),
                Field.choice("rule_category", "Character", "Spells", "Gear").label("Category"),
                Field.longText("rule_description").label("Description")));
        rules.addTab("Report", new ReportPanel(new String[]{
                "Rules by category", "Rule usage across items"}, reports));

        sections[0] = campaigns; sections[1] = characters; sections[2] = items; sections[3] = rules;

        // the hall (first screen)
        Runnable[] open = new Runnable[4];
        for (int i = 0; i < 4; i++) { final int k = i; open[i] = () -> goTo(k); }
        root.add(new HomePanel(open), HALL);
        for (int i = 0; i < 4; i++) root.add(sections[i], KEYS[i]);
        cards.show(root, HALL);
        return root;
    }

    private static void goTo(int i) {
        cards.show(root, KEYS[i]);
        sections[i].refresh();      // reload the data each time you walk in
    }

    private static void goHome() {
        cards.show(root, HALL);
    }

    public static PlayerAuthService.UserSession getCurrentSession() {
        return currentSession;
    }

    // ---------- owner user ----------
    public static synchronized int defaultUserId() throws SQLException {
        if (currentSession != null && currentSession.id() > 0) return currentSession.id();
        if (dmId > 0) return dmId;
        try (Connection c = DBConnection.get(); Statement st = c.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT MIN(user_id) FROM `User`");
            if (rs.next() && rs.getInt(1) > 0) return dmId = rs.getInt(1);
            st.executeUpdate("INSERT INTO `User` (user_name, user_password, user_email) " +
                    "VALUES ('dungeon_master', SHA2(UUID(), 256), 'dm@localhost')", Statement.RETURN_GENERATED_KEYS);
            rs = st.getGeneratedKeys();
            rs.next();
            return dmId = rs.getInt(1);
        }
    }
}