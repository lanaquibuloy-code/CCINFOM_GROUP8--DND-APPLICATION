import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** One realm: a header with a way back, tabs (Records / Roster / Report) and a parchment page. */
public class SectionPanel extends Theme.NightPanel implements Refreshable {
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JPanel tabBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private final Map<String, FantasyButton> buttons = new LinkedHashMap<>();
    private String current;

    public SectionPanel(String title, String tagline, String icon, Color accent, Runnable back) {
        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(20, 28, 26, 28));

        // ----- header -----
        FantasyButton home = new FantasyButton("Return to the Hall", FantasyButton.Kind.NIGHT);
        home.setIcon(Theme.arrow(0, Theme.GOLD, 9));
        home.setIconTextGap(10);
        home.addActionListener(e -> back.run());

        JComponent badge = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                Icons.medallion(g2, icon, getWidth() / 2.0, getHeight() / 2.0, 27, accent, 0.4f, 1.35);
                g2.dispose();
            }
        };
        badge.setPreferredSize(new Dimension(76, 76));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 0));
        titles.setOpaque(false);
        titles.add(Theme.label(title, Font.BOLD, 32, Theme.GOLD));
        titles.add(Theme.label(tagline, Font.ITALIC, 15, Theme.PARCH_DARK));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        left.add(home);
        left.add(badge);
        left.add(titles);

        tabBar.setOpaque(false);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(left, BorderLayout.WEST);
        JPanel tabHolder = new JPanel(new GridBagLayout());
        tabHolder.setOpaque(false);
        tabHolder.add(tabBar);
        header.add(tabHolder, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ----- parchment page -----
        Theme.Parchment page = new Theme.Parchment();
        page.setLayout(new BorderLayout());
        page.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        body.setOpaque(false);
        page.add(body, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
    }

    public void addTab(String name, JComponent content) {
        pages.put(name, content);
        body.add(content, name);
        FantasyButton b = new FantasyButton(name, FantasyButton.Kind.NIGHT);
        b.addActionListener(e -> select(name));
        buttons.put(name, b);
        tabBar.add(b);
        if (current == null) select(name);
    }

    public void select(String name) {
        current = name;
        cards.show(body, name);
        for (Map.Entry<String, FantasyButton> e : buttons.entrySet())
            e.getValue().setKind(e.getKey().equals(name) ? FantasyButton.Kind.GOLD : FantasyButton.Kind.NIGHT);
        JComponent c = pages.get(name);
        if (c instanceof Refreshable) ((Refreshable) c).refresh();
    }

    /** Called each time the person walks into this realm. */
    @Override public void refresh() {
        if (current != null) select(current);
    }
}
