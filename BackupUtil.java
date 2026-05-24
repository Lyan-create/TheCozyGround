package LogInGui;

import javax.swing.*;
import java.io.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * BackupUtil — provides database backup via mysqldump (preferred) with a
 * pure-JDBC CSV fallback when mysqldump is not on the system PATH.
 *
 * Usage (from any admin panel):
 *   BackupUtil.runInteractive(parentComponent);
 */
public class BackupUtil {

    /**
     * Shows a save-file chooser, then runs the backup on a background thread.
     * Call this from the EDT (e.g. a button's ActionListener).
     */
    public static void runInteractive(java.awt.Component parent) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save database backup");
        String defaultName = "cozy_ground_backup_"
            + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date()) + ".sql";
        fc.setSelectedFile(new File(defaultName));
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("SQL files (*.sql)", "sql"));

        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File dest = fc.getSelectedFile();
        if (!dest.getName().endsWith(".sql")) dest = new File(dest.getAbsolutePath() + ".sql");

        final File finalDest = dest;

        // Disable UI feedback — run on background thread
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                try {
                    // ── Try mysqldump first ───────────────────────────────
                    if (hasMysqldump()) {
                        return dumpViaMysqldump(finalDest);
                    } else {
                        return dumpViaJdbc(finalDest);
                    }
                } catch (Exception e) {
                    return "ERROR: " + e.getMessage();
                }
            }

            @Override
            protected void done() {
                try {
                    String result = get();
                    if (result.startsWith("ERROR:")) {
                        JOptionPane.showMessageDialog(parent,
                            "Backup failed.\n" + result.substring(6),
                            "Backup Error", JOptionPane.ERROR_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(parent,
                            "Backup saved to:\n" + finalDest.getAbsolutePath(),
                            "Backup Complete", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    // ── mysqldump path ────────────────────────────────────────────────────────
    private static boolean hasMysqldump() {
        try {
            Process p = new ProcessBuilder("mysqldump", "--version").start();
            return p.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static String dumpViaMysqldump(File dest) throws Exception {
        // Parse connection details from DBConfig
        DBConfig cfg = DBConfig.getInstance();
        // Extract host, port, dbname from JDBC URL
        // jdbc:mysql://localhost:3306/cozy_ground_db?...
        String jdbcUrl = cfg.getConnection().getMetaData().getURL();
        String host = "localhost", port = "3306", dbName = "cozy_ground_db";
        try {
            String stripped = jdbcUrl.replace("jdbc:mysql://", "");
            String[] hp = stripped.split("/")[0].split(":");
            host = hp[0];
            if (hp.length > 1) port = hp[1];
            dbName = stripped.split("/")[1].split("\\?")[0];
        } catch (Exception ignored) {}

        ProcessBuilder pb = new ProcessBuilder(
            "mysqldump",
            "-h", host,
            "-P", port,
            "-u", "root",
            "--result-file=" + dest.getAbsolutePath(),
            "--single-transaction",
            "--routines",
            "--triggers",
            dbName
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        StringBuilder out = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) out.append(line).append("\n");
        }
        int exit = p.waitFor();
        if (exit != 0) return "ERROR: mysqldump exited with code " + exit + "\n" + out;
        return "OK";
    }

    // ── Pure-JDBC CSV fallback ────────────────────────────────────────────────
    private static String dumpViaJdbc(File dest) throws Exception {
        try (Connection conn = DBConfig.getInstance().getConnection();
             PrintWriter pw  = new PrintWriter(new FileWriter(dest))) {

            pw.println("-- The Cozy Ground — JDBC backup (mysqldump not found)");
            pw.println("-- Generated: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            pw.println("-- NOTE: This is a data-only CSV-style dump. Schema must be applied separately.");
            pw.println();

            String[] tables = {"users", "customers", "products", "orders", "order_details", "audit_log"};
            Statement st = conn.createStatement();

            for (String table : tables) {
                pw.println("-- TABLE: " + table);
                try {
                    ResultSet rs = st.executeQuery("SELECT * FROM " + table);
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();

                    // Column header
                    StringBuilder header = new StringBuilder("-- ");
                    for (int i = 1; i <= cols; i++) {
                        header.append(meta.getColumnName(i));
                        if (i < cols) header.append(", ");
                    }
                    pw.println(header);

                    // Rows as INSERT statements
                    while (rs.next()) {
                        StringBuilder ins = new StringBuilder("INSERT INTO `")
                            .append(table).append("` VALUES (");
                        for (int i = 1; i <= cols; i++) {
                            String val = rs.getString(i);
                            if (val == null) ins.append("NULL");
                            else ins.append("'").append(val.replace("'", "\\'")).append("'");
                            if (i < cols) ins.append(", ");
                        }
                        ins.append(");");
                        pw.println(ins);
                    }
                } catch (SQLException ex) {
                    pw.println("-- (table not present: " + ex.getMessage() + ")");
                }
                pw.println();
            }
        }
        return "OK";
    }
}