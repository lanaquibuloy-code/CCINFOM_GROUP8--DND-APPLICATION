import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** One place for the connection settings. */
public class DBConnection {
    private static final String URL  = "jdbc:mysql://localhost:3306/dnd_app";
    private static final String USER = "lana";
    private static final String PASS = "lana1234";   

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
