import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PlayerAuthService {

    public enum Role {
        PLAYER,
        ADMIN;

        public static Role fromDb(String value) {
            if (value == null) return PLAYER;
            try {
                return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return PLAYER;
            }
        }
    }

    public record UserSession(int id, String username, Role role) {
        public boolean isAdmin() {
            return role == Role.ADMIN;
        }

        public boolean isPlayer() {
            return role == Role.PLAYER;
        }
    }

    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_BYTES = 16;
    private final SecureRandom random = new SecureRandom();

    private Connection openConnection() throws SQLException {
        return DBConnection.get();
    }

    public boolean register(String username, String password) throws SQLException {
        return register(username, password, null, Role.PLAYER);
    }

    public boolean register(String username, String password, Role role) throws SQLException {
        return register(username, password, null, role);
    }

    public boolean register(String username, String password, String email, Role role) throws SQLException {
        String normalized = normalize(username);
        String cleanEmail = "";
        if (email != null) cleanEmail = email.trim();
        if (!normalized.matches("^[a-z0-9_]{3,20}$")
                || password == null || password.length() < 4
                || cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return false;
        }

        Role assignedRole = role;
        if (role == null) assignedRole = Role.PLAYER;
        boolean isAdmin = assignedRole == Role.ADMIN;
        String storedPass;
        if (isAdmin) storedPass = sha256Hex(password);
        else storedPass = pbkdf2(password);

        String sql = "INSERT INTO `User` (user_name, user_password, user_email, user_admin) VALUES (?, ?, ?, ?)";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            ps.setString(2, storedPass);
            ps.setString(3, cleanEmail);
            ps.setBoolean(4, isAdmin);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState()) || e.getErrorCode() == 1062) {
                return false;
            }
            throw e;
        }
    }

    public UserSession login(String username, String password) throws SQLException {
        String normalized = normalize(username);
        if (normalized.isEmpty() || password == null) {
            return null;
        }

        String sql = "SELECT user_id, user_name, user_password, user_admin FROM `User` WHERE LOWER(user_name) = ?";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                int id = rs.getInt("user_id");
                String dbUser = rs.getString("user_name");
                String stored = rs.getString("user_password");
                boolean isAdmin = rs.getBoolean("user_admin");

                if (verifyPassword(password, stored)) {
                    Role role = Role.PLAYER;
                    if (isAdmin) role = Role.ADMIN;
                    return new UserSession(id, dbUser, role);
                }
                return null;
            }
        }
    }

    private boolean verifyPassword(String password, String stored) {
        if (stored == null) return false;

        if (stored.startsWith("pbkdf2$")) {
            String[] parts = stored.split("\\$");
            if (parts.length != 4) return false;
            try {
                int iters = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = deriveKey(password, salt, iters, expected.length * 8);
                return MessageDigest.isEqual(expected, actual);
            } catch (Exception ex) {
                return false;
            }
        }

        String sha = sha256Hex(password);
        if (MessageDigest.isEqual(
                stored.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                sha.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }

        return password.equals(stored);
    }

    private String pbkdf2(String password) {
        byte[] saltBytes = new byte[SALT_BYTES];
        random.nextBytes(saltBytes);
        byte[] derived = deriveKey(password, saltBytes, ITERATIONS, KEY_LENGTH);
        return "pbkdf2$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(saltBytes) + "$"
                + Base64.getEncoder().encodeToString(derived);
    }

    private byte[] deriveKey(String password, byte[] salt, int iterations, int keyLengthBits) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Error hashing password", e);
        } finally {
            spec.clearPassword();
        }
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Error hashing password", e);
        }
    }

    private String normalize(String username) {
        if (username == null) {
            return "";
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
