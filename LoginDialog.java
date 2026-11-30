import java.awt.*;
import java.sql.SQLException;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

public class LoginDialog extends JDialog {

    private final PlayerAuthService authService;
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JTextField emailField = new JTextField(20);
    private final JLabel emailLabel = Theme.caption("Email");
    private final JCheckBox registerModeBox = new JCheckBox("Create a new player account");
    private final FantasyButton submitButton = new FantasyButton("Sign In", FantasyButton.Kind.GOLD);
    private final FantasyButton cancelButton = new FantasyButton("Exit", FantasyButton.Kind.NIGHT);
    private final JLabel statusLabel = Theme.label(" ", Font.ITALIC, 13, Theme.CRIMSON);

    private PlayerAuthService.UserSession authenticatedSession;

    public LoginDialog(Frame owner, PlayerAuthService authService) {
        super(owner, "Dungeon Master's Codex — Sign In", true);
        this.authService = authService;

        setUndecorated(true);
        setContentPane(buildContent());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setMinimumSize(new Dimension(440, getHeight()));
        setLocationRelativeTo(owner);

        syncMode();
    }

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setPaint(new GradientPaint(0, 0, Theme.INK_LIGHT, 0, getHeight(), Theme.INK));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.GOLD);
                g2.fillRect(0, 0, getWidth(), 4);
                g2.dispose();
            }
        };
        root.setBorder(new CompoundBorder(
                new LineBorder(Theme.GOLD_DARK, 2),
                new EmptyBorder(24, 28, 22, 28)));

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        JLabel title = Theme.label("Dungeon Master's Codex", Font.BOLD, 24, Theme.GOLD);
        JLabel subtitle = Theme.label("Enter your adventurer credentials to continue.",
                Font.ITALIC, 14, Theme.PARCH_DARK);
        header.add(title);
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        Theme.field(usernameField);
        Theme.field(passwordField);
        Theme.field(emailField);

        registerModeBox.setOpaque(false);
        registerModeBox.setForeground(Theme.PARCH_LIGHT);
        registerModeBox.setFont(Theme.serif(Font.PLAIN, 14));
        registerModeBox.setFocusPainted(false);
        registerModeBox.addActionListener(e -> syncMode());

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        int row = 0;
        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 4, 0);
        form.add(Theme.caption("Username"), gc);

        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 12, 0);
        form.add(usernameField, gc);

        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 4, 0);
        form.add(Theme.caption("Password"), gc);

        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 12, 0);
        form.add(passwordField, gc);

        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 4, 0);
        form.add(emailLabel, gc);

        gc.gridy = row++;
        gc.insets = new Insets(0, 0, 12, 0);
        form.add(emailField, gc);

        gc.gridy = row++;
        gc.insets = new Insets(2, 0, 6, 0);
        form.add(registerModeBox, gc);

        gc.gridy = row;
        gc.insets = new Insets(2, 0, 0, 0);
        form.add(statusLabel, gc);

        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        cancelButton.addActionListener(e -> {
            authenticatedSession = null;
            dispose();
        });
        submitButton.addActionListener(e -> handleSubmit());
        buttons.add(cancelButton);
        buttons.add(submitButton);
        root.add(buttons, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(submitButton);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ESCAPE"), "closeLogin");
        root.getActionMap().put("closeLogin", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                authenticatedSession = null;
                dispose();
            }
        });

        return root;
    }

    private void syncMode() {
        boolean registering = registerModeBox.isSelected();
        emailLabel.setVisible(registering);
        emailField.setVisible(registering);
        if (registering) submitButton.setText("Register & Enter");
        else submitButton.setText("Sign In");
        setError(" ");
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void handleSubmit() {
        String username = "";
        if (usernameField.getText() != null) username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String email = "";
        if (emailField.getText() != null) email = emailField.getText().trim();

        if (username.isEmpty()) {
            setError("Please enter a username.");
            usernameField.requestFocusInWindow();
            return;
        }
        if (password.isEmpty()) {
            setError("Please enter a password.");
            passwordField.requestFocusInWindow();
            return;
        }

        boolean registering = registerModeBox.isSelected();
        if (registering) {
            if (email.isEmpty() || !email.contains("@")) {
                setError("Please enter a valid email address.");
                emailField.requestFocusInWindow();
                return;
            }
        }

        submitButton.setEnabled(false);
        try {
            if (registering) {
                boolean created = authService.register(
                        username, password, email, PlayerAuthService.Role.PLAYER);
                if (!created) {
                    setError("Could not register. Use 3–20 lowercase letters/numbers/underscores, a valid email, and a unique username.");
                    return;
                }
            }

            PlayerAuthService.UserSession session = authService.login(username, password);
            if (session == null) {
                setError("Invalid username or password.");
                return;
            }

            authenticatedSession = session;
            dispose();
        } catch (SQLException ex) {
            setError("Database error: " + ex.getMessage());
        } finally {
            passwordField.setText("");
            submitButton.setEnabled(true);
        }
    }

    private void setError(String msg) {
        if (msg == null || msg.isBlank()) {
            statusLabel.setText(" ");
        } else {
            statusLabel.setText(msg);
        }
    }

    public PlayerAuthService.UserSession showAndGetSession() {
        setVisible(true);
        return authenticatedSession;
    }
}
