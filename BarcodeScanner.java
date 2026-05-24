package LogInGui;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.sql.*;

/**
 * BarcodeScanner — captures USB/HID barcode scanner input.
 *
 * A USB barcode scanner acts like a keyboard: it types characters rapidly and
 * then sends an Enter keystroke. This class attaches a hidden JTextField to
 * any window, keeps it focused, and fires a callback when a complete scan
 * arrives (buffer filled + Enter key within 100 ms).
 *
 * HOW TO USE in Products panel (add to createProductsPanel()):
 *
 *   BarcodeScanner scanner = new BarcodeScanner(panel, barcode -> {
 *       // look up product by barcode and fill the form fields
 *       fillProductByBarcode(barcode, fName, fPrice, fStock, typeBox);
 *   });
 *   scanner.attach();
 *
 * HOW TO USE in Orders panel (map barcode → add to cart):
 *
 *   BarcodeScanner scanner = new BarcodeScanner(panel, barcode -> {
 *       addToCartByBarcode(barcode, prodNames, prodPrices, prodTypes, cartModel, totalPrice, total);
 *   });
 *   scanner.attach();
 */
public class BarcodeScanner {

    /** Called when a complete barcode scan is received. */
    public interface ScanCallback {
        void onScan(String barcode);
    }

    private static final int SCAN_TIMEOUT_MS = 120;  // scanners finish in < 100 ms

    private final JPanel      parentPanel;
    private final ScanCallback callback;
    private final StringBuilder buffer = new StringBuilder();
    private       long          lastChar = 0;

    // Hidden text field that captures raw scanner keystrokes
    private final JTextField captureField = new JTextField();

    public BarcodeScanner(JPanel parentPanel, ScanCallback callback) {
        this.parentPanel = parentPanel;
        this.callback    = callback;

        captureField.setVisible(false);
        captureField.setBounds(0, 0, 0, 0);

        captureField.addActionListener(e -> {
            // Enter key received — scanner finished transmitting
            String scanned = captureField.getText().trim();
            captureField.setText("");
            buffer.setLength(0);
            if (!scanned.isEmpty()) {
                SwingUtilities.invokeLater(() -> callback.onScan(scanned));
            }
        });

        captureField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { onChar(); }
            public void removeUpdate(DocumentEvent e)  {}
            public void changedUpdate(DocumentEvent e) {}

            void onChar() {
                long now = System.currentTimeMillis();
                if (now - lastChar > SCAN_TIMEOUT_MS) {
                    // Too long since last character — likely human typing, reset
                    captureField.setText(captureField.getText()
                        .substring(captureField.getText().length() - 1));
                }
                lastChar = now;
            }
        });
    }

    /** Adds the hidden capture field to the panel and requests focus. */
    public void attach() {
        parentPanel.add(captureField);
        // Re-grab focus whenever the panel is clicked so the scanner always lands here
        parentPanel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                captureField.requestFocusInWindow();
            }
        });
    }

    /** Programmatically simulate a scan (useful for testing). */
    public void simulateScan(String barcode) {
        captureField.setText(barcode);
        captureField.postActionEvent();
    }

    // ── Static DB helpers (called from the scan callbacks) ─────────────────────

    /**
     * Looks up a product by barcode and fills the Products panel form fields.
     * Call this from the ScanCallback in createProductsPanel().
     */
    public static void fillProductByBarcode(String barcode,
                                            JTextField fName,
                                            JTextField fPrice,
                                            JTextField fStock,
                                            JComboBox<String> typeBox) {
        String sql = "SELECT product_name, type, price, stock FROM products WHERE barcode = ?";
        try (Connection conn = DBConfig.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                fName.setText(rs.getString("product_name"));
                fPrice.setText(String.valueOf(rs.getInt("price")));
                fStock.setText(String.valueOf(rs.getInt("stock")));
                typeBox.setSelectedItem(rs.getString("type"));
                // Brief visual confirmation
                fName.setBackground(new java.awt.Color(30, 60, 30));
                new Timer(800, ev -> {
                    fName.setBackground(LogIn.CARD_INNER);
                    ((Timer) ev.getSource()).stop();
                }).start();
            } else {
                JOptionPane.showMessageDialog(null,
                    "No product found for barcode: " + barcode,
                    "Barcode Not Found", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Looks up a product by barcode and adds it to the Orders cart.
     * Call this from the ScanCallback in createOrdersPanel().
     *
     * @param cartModel   the DefaultTableModel backing the cart table
     * @param totalPrice  int[1] running total (pass by reference via array)
     * @param totalLabel  the JLabel showing "Total: ₱N"
     */
    public static void addToCartByBarcode(String barcode,
                                          DefaultTableModel cartModel,
                                          int[] totalPrice,
                                          JLabel totalLabel) {
        String sql = "SELECT product_name, type, price, stock FROM products WHERE barcode = ?";
        try (Connection conn = DBConfig.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                String name  = rs.getString("product_name");
                String type  = rs.getString("type");
                int    price = rs.getInt("price");
                int    stock = rs.getInt("stock");
                if (stock <= 0) {
                    JOptionPane.showMessageDialog(null,
                        name + " is out of stock.", "Out of Stock", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                cartModel.addRow(new Object[]{name, type, 1, "₱" + price, "₱" + price});
                totalPrice[0] += price;
                totalLabel.setText("Total:  ₱" + totalPrice[0]);
            } else {
                JOptionPane.showMessageDialog(null,
                    "No product found for barcode: " + barcode,
                    "Barcode Not Found", JOptionPane.WARNING_MESSAGE);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public ScanCallback getCallback() {
		return callback;
	}

	// Inner alias so the callback can use the standard import
    private static class DefaultTableModel extends javax.swing.table.DefaultTableModel {
        /**
		 * 
		 */
		private static final long serialVersionUID = 1L;

		@SuppressWarnings("unused")
		DefaultTableModel() { super(); }
    }
}