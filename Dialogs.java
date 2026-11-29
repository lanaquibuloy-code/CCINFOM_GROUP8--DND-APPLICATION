import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/** Message boxes that match the fantasy theme (replacing the grey JOptionPane). */
public final class Dialogs {
    private Dialogs() {}

    public static void info(Component parent, String title, String msg) {
        show(parent, title, msg, "OK", null, FantasyButton.Kind.GOLD, Theme.GOLD);
    }

    public static void error(Component parent, String msg) {
        show(parent, "Something went wrong", msg, "OK", null, FantasyButton.Kind.CRIMSON, Theme.CRIMSON.brighter());
    }

    public static boolean confirm(Component parent, String title, String msg, String yesText) {
        return show(parent, title, msg, yesText, "Cancel", FantasyButton.Kind.CRIMSON, Theme.CRIMSON.brighter());
    }

    private static boolean show(Component parent, String title, String msg, String okText, String cancelText,
                                FantasyButton.Kind okKind, Color accent) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        boolean[] result = {false};

        JPanel root = new JPanel(new BorderLayout(0, 14)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setPaint(new GradientPaint(0, 0, Theme.INK_LIGHT, 0, getHeight(), Theme.INK));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(accent);
                g2.fillRect(0, 0, getWidth(), 4);
                g2.dispose();
            }
        };
        root.setBorder(new CompoundBorder(new LineBorder(Theme.GOLD_DARK, 2), new EmptyBorder(22, 28, 18, 28)));

        JLabel t = Theme.label(title, Font.BOLD, 21, Theme.GOLD);
        root.add(t, BorderLayout.NORTH);

        JTextArea m = new JTextArea(msg);
        m.setEditable(false);
        m.setOpaque(false);
        m.setLineWrap(true);
        m.setWrapStyleWord(true);
        m.setFont(Theme.serif(Font.PLAIN, 15));
        m.setForeground(Theme.PARCH_LIGHT);
        m.setSize(new Dimension(390, 1));
        m.setPreferredSize(new Dimension(390, m.getPreferredSize().height));
        root.add(m, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        if (cancelText != null) {
            FantasyButton cancel = new FantasyButton(cancelText, FantasyButton.Kind.NIGHT);
            cancel.addActionListener(e -> d.dispose());
            buttons.add(cancel);
        }
        FantasyButton ok = new FantasyButton(okText, okKind);
        ok.addActionListener(e -> { result[0] = true; d.dispose(); });
        buttons.add(ok);
        root.add(buttons, BorderLayout.SOUTH);

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        root.getActionMap().put("close", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { d.dispose(); }
        });

        d.setContentPane(root);
        d.getRootPane().setDefaultButton(ok);
        d.pack();
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
        return result[0];
    }
}
