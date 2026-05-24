package LogInGui;

import java.sql.*;

/**
 * AuditLog — writes every admin action to the audit_log table.
 *
 * HOW TO USE: call AuditLog.log(username, action, detail) anywhere an
 * admin performs a sensitive operation:
 *
 *   AuditLog.log(currentUser, "ADD_PRODUCT",    "Added: Iced Latte, ₱85, stock=40");
 *   AuditLog.log(currentUser, "DELETE_PRODUCT", "Deleted: Americano");
 *   AuditLog.log(currentUser, "PLACE_ORDER",    "Order #42, total ₱320");
 *   AuditLog.log(currentUser, "DELETE_CUSTOMER","Deleted customer ID 7 (Maria)");
 *   AuditLog.log(currentUser, "BACKUP",         "Backup saved to C:\\backups\\...sql");
 *
 * The audit_log table is created by schema.sql.
 * Fire-and-forget: runs on a background thread, never blocks the UI.
 */
public class AuditLog {

    /**
     * Logs an action asynchronously.
     *
     * @param username  the logged-in user who performed the action
     * @param action    short action code, e.g. "ADD_PRODUCT", "DELETE_ORDER"
     * @param detail    human-readable description of what changed (nullable)
     */
    public static void log(String username, String action, String detail) {
        // Fire on a daemon thread so it never blocks the EDT
        Thread t = new Thread(() -> {
            String sql = "INSERT INTO audit_log (username, action, detail) VALUES (?, ?, ?)";
            try (Connection conn = DBConfig.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, username);
                ps.setString(2, action);
                ps.setString(3, detail);
                ps.executeUpdate();
            } catch (SQLException ex) {
                // Non-critical — log to stderr but don't surface to user
                System.err.println("[AuditLog] Failed to write audit entry: " + ex.getMessage());
            }
        });
        t.setDaemon(true);
        t.start();
    }
}