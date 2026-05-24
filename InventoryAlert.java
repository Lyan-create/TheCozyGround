package LogInGui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * InventoryAlert — checks for low-stock products and surfaces alerts.
 *
 * HOW TO USE in Parent constructor (after buildSidebar() and buildMainArea()):
 *
 *   if (isAdmin()) {
 *       InventoryAlert.checkOnLogin(this);
 *   }
 *
 * The threshold is read from DBConfig (db.properties: inventory.low_stock_threshold).
 */
public class InventoryAlert {

    // ── Palette (matches Parent/LogIn) ────────────────────────────────────────
    private static final Color BG_DARK      = new Color(12, 10, 8);
    private static final Color CARD_SURFACE = new Color(22, 17, 13);
    private static final Color ACCENT       = new Color(196, 140, 72);
    private static final Color TEXT_WARM    = new Color(235, 215, 185);
    private static final Color TEXT_MUTED   = new Color(130, 105, 78);
    private static final Color BORDER_DARK  = new Color(42, 32, 22);
    private static final Color DANGER       = new Color(185, 75, 75);
    private static final Color SUCCESS      = new Color(85, 158, 108);

    /**
     * Queries low-stock products and, if any exist, shows a styled alert dialog.
     * Run this from the EDT after the main window is visible.
     *
     * @param owner  the Parent JFrame (used to center the dialog)
     */
    public static void checkOnLogin(JFrame owner) {
        int threshold = DBConfig.getInstance().getLowStockThreshold();

        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                List<Object[]> rows = new ArrayList<>();
                String sql = "SELECT product_name, type, stock FROM products " +
                             "WHERE stock < ? ORDER BY stock ASC";
                try (Connection conn = DBConfig.getInstance().getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, threshold);
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        rows.add(new Object[]{
                            rs.getString("product_name"),
                            rs.getString("type"),
                            rs.getInt("stock")
                        });
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
                return rows;
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    if (!rows.isEmpty()) showAlertDialog(owner, rows, threshold);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    // ── Alert dialog ──────────────────────────────────────────────────────────
    private static void showAlertDialog(JFrame owner, List<Object[]> rows, int threshold) {
        JDialog dlg = new JDialog(owner, "⚠  Inventory Alert", true);
        dlg.setSize(460, 340);
        dlg.setLocationRelativeTo(owner);
        dlg.setLayout(new BorderLayout(0, 0));
        dlg.getContentPane().setBackground(BG_DARK);

        // ── Header ────────────────────────────────────────────────────────────
        JPanel header = new JPanel(null);
        header.setBackground(new Color(55, 20, 20));
        header.setPreferredSize(new Dimension(0, 62));

        JLabel icon = new JLabel("⚠", SwingConstants.CENTER);
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        icon.setForeground(new Color(255, 180, 80));
        icon.setBounds(16, 0, 34, 62);
        header.add(icon);

        JLabel title = new JLabel(rows.size() + " item" + (rows.size() == 1 ? "" : "s") + " need restocking");
        title.setFont(new Font("Georgia", Font.BOLD, 16));
        title.setForeground(new Color(255, 200, 160));
        title.setBounds(54, 12, 360, 22);
        header.add(title);

        JLabel sub = new JLabel("Items below the threshold of " + threshold + " units are listed below.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        sub.setForeground(new Color(190, 130, 100));
        sub.setBounds(54, 36, 380, 16);
        header.add(sub);

        dlg.add(header, BorderLayout.NORTH);

        // ── Table ─────────────────────────────────────────────────────────────
        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Product", "Type", "Stock"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (Object[] row : rows) model.addRow(row);

        JTable table = new JTable(model);
        table.setBackground(CARD_SURFACE);
        table.setForeground(TEXT_WARM);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(26);
        table.setGridColor(BORDER_DARK);
        table.setSelectionBackground(new Color(60, 42, 24));
        table.setSelectionForeground(ACCENT);
        table.getTableHeader().setBackground(new Color(16, 12, 9));
        table.getTableHeader().setForeground(new Color(160, 130, 95));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));

        // Stock column — color by severity
        table.getColumnModel().getColumn(2).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, focus, row, col);
                int stock = Integer.parseInt(v.toString());
                setForeground(stock == 0 ? new Color(220, 80, 80) : DANGER);
                setHorizontalAlignment(CENTER);
                setBackground(sel ? new Color(60, 42, 24) : (row % 2 == 0 ? CARD_SURFACE : new Color(27, 21, 15)));
                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_DARK));
        scroll.getViewport().setBackground(CARD_SURFACE);
        scroll.setBackground(BG_DARK);
        JPanel scrollWrapper = new JPanel(new BorderLayout());
        scrollWrapper.setBackground(BG_DARK);
        scrollWrapper.setBorder(BorderFactory.createEmptyBorder(10, 16, 6, 16));
        scrollWrapper.add(scroll, BorderLayout.CENTER);
        dlg.add(scrollWrapper, BorderLayout.CENTER);

        // ── Footer ────────────────────────────────────────────────────────────
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 10));
        footer.setBackground(BG_DARK);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_DARK));

        JButton btnGo = new JButton("Go to Products");
        btnGo.setBackground(ACCENT);
        btnGo.setForeground(new Color(20, 14, 8));
        btnGo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnGo.setBorderPainted(false);
        btnGo.setFocusPainted(false);
        btnGo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnGo.addActionListener(e -> {
            dlg.dispose();
            // Navigate to Products panel
            if (owner instanceof Parent) {
                ((Parent) owner).navigateTo("Products");
            }
        });

        JButton btnDismiss = new JButton("Dismiss");
        btnDismiss.setBackground(new Color(30, 23, 17));
        btnDismiss.setForeground(TEXT_MUTED);
        btnDismiss.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnDismiss.setBorder(BorderFactory.createLineBorder(BORDER_DARK));
        btnDismiss.setFocusPainted(false);
        btnDismiss.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnDismiss.addActionListener(e -> dlg.dispose());

        footer.add(btnDismiss);
        footer.add(btnGo);
        dlg.add(footer, BorderLayout.SOUTH);

        dlg.setVisible(true);
    }

    /**
     * Returns the count of low-stock items. Used to update a sidebar badge.
     * Call on a background thread and use SwingUtilities.invokeLater for the UI update.
     */
    public static int getLowStockCount() {
        int threshold = DBConfig.getInstance().getLowStockThreshold();
        try (Connection conn = DBConfig.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT COUNT(*) FROM products WHERE stock < ?")) {
            ps.setInt(1, threshold);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

	public static Color getSuccess() {
		return SUCCESS;
	}
}