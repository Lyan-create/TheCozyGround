package LogInGui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * SalesChartPanel — a lightweight Java2D bar+line chart panel for the
 * Reports screen. No external charting library required.
 *
 * HOW TO USE — add to createReportsPanel() after the existing scroll pane:
 *
 *   SalesChartPanel chart = new SalesChartPanel();
 *   chart.setBounds(18, 440, 730, 200);
 *   panel.add(chart);
 *
 * Then call chart.setData(labels, values) after generating a report.
 * The chart auto-repaints.
 *
 * Example (inside the SwingWorker's done() block):
 *
 *   List<String> labels = new ArrayList<>();
 *   List<Integer> values = new ArrayList<>();
 *   for (int i = 0; i < rm.getRowCount(); i++) {
 *       labels.add(rm.getValueAt(i, 0).toString());
 *       values.add(parseAmount(rm.getValueAt(i, 3).toString()));
 *   }
 *   chart.setData(labels, values);
 */
public class SalesChartPanel extends JPanel {

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	// ── Palette (matches the app) ─────────────────────────────────────────────
    private static final Color BG          = new Color(18, 14, 10);
    private static final Color BAR_BASE    = new Color(196, 140, 72);
    private static final Color BAR_HOVER   = new Color(220, 165, 95);
    private static final Color LINE_COLOR  = new Color(85, 158, 108);
    private static final Color GRID_COLOR  = new Color(38, 28, 18);
    private static final Color TEXT_PRIMARY= new Color(235, 215, 185);
    private static final Color TEXT_MUTED  = new Color(130, 105, 78);
    private static final Color BORDER_COL  = new Color(42, 32, 22);

    // ── Chart state ───────────────────────────────────────────────────────────
    private List<String>  labels = new ArrayList<>();
    private List<Integer> values = new ArrayList<>();
    private int           hoveredBar = -1;
    private ChartType     chartType  = ChartType.BAR;

    public enum ChartType { BAR, LINE }

    // ── Layout constants ──────────────────────────────────────────────────────
    private static final int PAD_LEFT   = 60;
    private static final int PAD_RIGHT  = 20;
    private static final int PAD_TOP    = 18;
    private static final int PAD_BOTTOM = 46;

    public SalesChartPanel() {
        setBackground(BG);
        setPreferredSize(new Dimension(730, 200));
        setBorder(BorderFactory.createLineBorder(BORDER_COL, 1));

        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int bar = barAt(e.getX());
                if (bar != hoveredBar) { hoveredBar = bar; repaint(); }
            }
        });
        addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (hoveredBar != -1) { hoveredBar = -1; repaint(); }
            }
        });
    }

    /** Load data from the DB for the last N months and paint immediately. */
    public void loadLast6Months() {
        new SwingWorker<Void, Void>() {
            List<String>  lb = new ArrayList<>();
            List<Integer> vl = new ArrayList<>();

            protected Void doInBackground() {
                String sql =
                    "SELECT DATE_FORMAT(order_date,'%b %Y') AS period, " +
                    "COALESCE(SUM(total_amount),0) AS total " +
                    "FROM orders " +
                    "WHERE order_date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) " +
                    "GROUP BY DATE_FORMAT(order_date,'%Y-%m') " +
                    "ORDER BY MIN(order_date)";
                try (Connection conn = DBConfig.getInstance().getConnection();
                     Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery(sql)) {
                    while (rs.next()) {
                        lb.add(rs.getString("period"));
                        vl.add(rs.getInt("total"));
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
                return null;
            }

            protected void done() {
                if (lb.isEmpty()) {
                    lb.add("No data"); vl.add(0);
                }
                setData(lb, vl);
            }
        }.execute();
    }

    /** Set chart data and trigger a repaint. Safe to call from any thread. */
    public void setData(List<String> newLabels, List<Integer> newValues) {
        SwingUtilities.invokeLater(() -> {
            labels.clear(); labels.addAll(newLabels);
            values.clear(); values.addAll(newValues);
            hoveredBar = -1;
            repaint();
        });
    }

    public void setChartType(ChartType type) { this.chartType = type; repaint(); }

    // ── Painting ──────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        int chartW = w - PAD_LEFT - PAD_RIGHT;
        int chartH = h - PAD_TOP - PAD_BOTTOM;

        if (values.isEmpty()) {
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            String msg = "Generate a report to see the chart";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            return;
        }

        int maxVal = values.stream().mapToInt(Integer::intValue).max().orElse(1);
        if (maxVal == 0) maxVal = 1;

        // Grid lines + Y axis labels
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.setColor(TEXT_MUTED);
        int gridCount = 4;
        for (int i = 0; i <= gridCount; i++) {
            int yPos = PAD_TOP + (int)(chartH * (1.0 - (double)i / gridCount));
            g2.setColor(GRID_COLOR);
            g2.drawLine(PAD_LEFT, yPos, PAD_LEFT + chartW, yPos);
            g2.setColor(TEXT_MUTED);
            String label = "₱" + formatK((int)(maxVal * i / gridCount));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, PAD_LEFT - fm.stringWidth(label) - 4, yPos + 4);
        }

        int n = values.size();
        int barW = Math.max(8, chartW / n - 4);

        if (chartType == ChartType.BAR) {
            // ── Bar chart ─────────────────────────────────────────────────────
            for (int i = 0; i < n; i++) {
                int barH = (int)((double) values.get(i) / maxVal * chartH);
                int x    = PAD_LEFT + i * (chartW / n) + (chartW / n - barW) / 2;
                int y    = PAD_TOP  + chartH - barH;

                // Gradient-like effect: slightly lighter top
                g2.setColor(i == hoveredBar ? BAR_HOVER : BAR_BASE);
                g2.fillRoundRect(x, y, barW, barH, 4, 4);

                // Value label on hovered bar
                if (i == hoveredBar && values.get(i) > 0) {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    String val = "₱" + values.get(i);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(TEXT_PRIMARY);
                    g2.drawString(val, x + (barW - fm.stringWidth(val)) / 2, y - 4);
                }

                // X-axis label
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                g2.setColor(TEXT_MUTED);
                String lbl = truncate(labels.get(i), 9);
                FontMetrics fm = g2.getFontMetrics();
                int lx = x + (barW - fm.stringWidth(lbl)) / 2;
                g2.drawString(lbl, lx, PAD_TOP + chartH + 14);
            }
        } else {
            // ── Line chart ────────────────────────────────────────────────────
            int[] px = new int[n];
            int[] py = new int[n];
            for (int i = 0; i < n; i++) {
                px[i] = PAD_LEFT + i * chartW / Math.max(n - 1, 1);
                py[i] = PAD_TOP + chartH - (int)((double) values.get(i) / maxVal * chartH);
            }

            // Fill area under the line
            if (n > 1) {
                Path2D fill = new Path2D.Float();
                fill.moveTo(px[0], PAD_TOP + chartH);
                for (int i = 0; i < n; i++) fill.lineTo(px[i], py[i]);
                fill.lineTo(px[n-1], PAD_TOP + chartH);
                fill.closePath();
                g2.setColor(new Color(BAR_BASE.getRed(), BAR_BASE.getGreen(), BAR_BASE.getBlue(), 30));
                g2.fill(fill);

                // Line stroke
                g2.setColor(LINE_COLOR);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 0; i < n - 1; i++) {
                    g2.drawLine(px[i], py[i], px[i+1], py[i+1]);
                }
                g2.setStroke(new BasicStroke(1f));
            }

            // Data points
            for (int i = 0; i < n; i++) {
                boolean hov = i == hoveredBar;
                g2.setColor(hov ? BAR_HOVER : LINE_COLOR);
                g2.fillOval(px[i] - 5, py[i] - 5, 10, 10);
                if (hov) {
                    g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                    String val = "₱" + values.get(i);
                    g2.setColor(TEXT_PRIMARY);
                    g2.drawString(val, px[i] + 6, py[i] - 4);
                }
                // X label
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                g2.setColor(TEXT_MUTED);
                String lbl = truncate(labels.get(i), 9);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(lbl, px[i] - fm.stringWidth(lbl) / 2, PAD_TOP + chartH + 14);
            }
        }

        // Y axis line
        g2.setColor(BORDER_COL);
        g2.drawLine(PAD_LEFT, PAD_TOP, PAD_LEFT, PAD_TOP + chartH);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private int barAt(int mouseX) {
        if (values.isEmpty()) return -1;
        int n = values.size();
        int chartW = getWidth() - PAD_LEFT - PAD_RIGHT;
        int slotW  = chartW / n;
        int slot   = (mouseX - PAD_LEFT) / slotW;
        return (slot >= 0 && slot < n) ? slot : -1;
    }

    private static String formatK(int v) {
        if (v >= 1_000_000) return (v / 1_000_000) + "M";
        if (v >= 1_000)     return (v / 1_000) + "k";
        return String.valueOf(v);
    }

    private static String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    /** Parse "₱1234" or "1234" to int safely. */
    public static int parseAmount(String s) {
        try { return Integer.parseInt(s.replace("₱", "").replace(",", "").trim()); }
        catch (NumberFormatException e) { return 0; }
    }
}