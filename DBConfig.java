package LogInGui;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DBConfig — singleton that reads db.properties from the classpath and
 * provides a single getConnection() method for all panels.
 *
 * Replace the three sets of hardcoded DB_URL / DB_USER / DB_PASS constants
 * that were spread across LogIn, Parent, and CustomerPanel with calls to
 * DBConfig.getConnection().
 */
public class DBConfig {

    private static final DBConfig INSTANCE = new DBConfig();

    private String url;
    private String user;
    private String password;
    private int    lowStockThreshold;
    private String adminActionPassword;

    private DBConfig() {
        Properties props = new Properties();
        try (InputStream in = DBConfig.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            } else {
                System.err.println("[DBConfig] db.properties not found on classpath — using built-in defaults.");
            }
        } catch (Exception e) {
            System.err.println("[DBConfig] Failed to load db.properties: " + e.getMessage());
        }

        url                 = props.getProperty("db.url",      "jdbc:mysql://localhost:3306/cozy_ground_db?useSSL=false&serverTimezone=UTC");
        user                = props.getProperty("db.user",     "root");
        password            = props.getProperty("db.password", "");
        lowStockThreshold   = parseInt(props.getProperty("inventory.low_stock_threshold", "10"), 10);
        adminActionPassword = props.getProperty("admin.action_password", "admin123");
    }

    public static DBConfig getInstance() { return INSTANCE; }

    /** Opens and returns a new JDBC connection. Caller is responsible for closing it. */
    public Connection getConnection() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { System.err.println("[DBConfig] MySQL driver not found: " + e.getMessage()); }
        return DriverManager.getConnection(url, user, password);
    }

    public int    getLowStockThreshold()   { return lowStockThreshold; }
    public String getAdminActionPassword() { return adminActionPassword; }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }
}