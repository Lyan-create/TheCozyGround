package LogInGui;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class CustomerPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private JTable table;
    private DefaultTableModel model;
    private JTextField txtName;
    private JTextField txtPhone;
    private JTextField txtAddress;

    private static final String DB_URL  = "jdbc:mysql://localhost:3306/cozy_ground_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    // ── FIXED COLORS (not theme-dependent) ───────────────────────────────────
    private static final Color ACCENT       = new Color(196, 140, 72);
    private static final Color ACCENT_HOVER = new Color(220, 165, 95);
    private static final Color DANGER       = new Color(185, 75, 75);
    private static final Color SUCCESS      = new Color(85, 158, 108);
    private static final Color SEL_FG       = new Color(255, 215, 140);

    // ── THEME HELPERS (delegate to ThemeManager) ──────────────────────────────
    private Color bg()        { return ThemeManager.bg(); }
    private Color card()      { return ThemeManager.card(); }
    private Color cardInner() { return ThemeManager.cardInner(); }
    private Color textWarm()  { return ThemeManager.textWarm(); }
    private Color textMuted() { return ThemeManager.textMuted(); }
    private Color border()    { return ThemeManager.border(); }
    private Color rowAlt()    { return ThemeManager.rowAlt(); }
    private Color selBg()     { return ThemeManager.selBg(); }

    public CustomerPanel() {
        setLayout(null);
        setBackground(bg());

        // ── Page title ───────────────────────────────────────────────────────
        JLabel title = new JLabel("Customers");
        title.setFont(new Font("Georgia", Font.BOLD, 24));
        title.setForeground(textWarm());
        title.setBounds(20, 14, 300, 32);
        add(title);

        JLabel subtitle = new JLabel("Manage customer records");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(textMuted());
        subtitle.setBounds(20, 46, 400, 16);
        add(subtitle);

        // ── Input fields ─────────────────────────────────────────────────────
        txtName    = styledTF("Customer Name", 20,  72, 210, 44);
        txtPhone   = styledTF("Phone",         240, 72, 160, 44);
        txtAddress = styledTF("Address",       410, 72, 280, 44);
        add(txtName); add(txtPhone); add(txtAddress);

        // ── Table ────────────────────────────────────────────────────────────
        model = new DefaultTableModel(new Object[]{"ID","Name","Phone","Address"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        styledScroll(scroll);
        scroll.setBounds(20, 126, 720, 270);
        add(scroll);

        // ── Buttons ──────────────────────────────────────────────────────────
        JButton btnAdd    = makeAccentBtn("＋  Add");    btnAdd.setBounds(20,  406, 130, 36);
        JButton btnUpdate = makeAccentBtn("✎  Update"); btnUpdate.setBounds(160, 406, 130, 36);
        JButton btnDelete = makeDangerBtn("✕  Delete"); btnDelete.setBounds(300, 406, 130, 36);
        JButton btnClear  = makeSmallBtn("↺  Clear");   btnClear.setBounds(440, 406, 130, 36);
        add(btnAdd); add(btnUpdate); add(btnDelete); add(btnClear);

        // ── Status label ─────────────────────────────────────────────────────
        JLabel statusLbl = new JLabel(" ");
        statusLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        statusLbl.setForeground(SUCCESS);
        statusLbl.setBounds(20, 448, 500, 16);
        add(statusLbl);

        loadCustomers();

        // ── Listeners ────────────────────────────────────────────────────────
        btnAdd.addActionListener(e -> {
            addCustomer();
            statusLbl.setForeground(SUCCESS);
            statusLbl.setText("✓ Customer added successfully.");
        });
        btnUpdate.addActionListener(e -> {
            updateCustomer();
            statusLbl.setForeground(new Color(200, 160, 60));
            statusLbl.setText("✎ Customer updated.");
        });
        btnDelete.addActionListener(e -> {
            deleteCustomer();
            statusLbl.setForeground(DANGER);
            statusLbl.setText("✕ Customer deleted.");
        });
        btnClear.addActionListener(e -> {
            clearFields();
            statusLbl.setText(" ");
        });

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (row != -1) {
                    txtName.setText(model.getValueAt(row, 1).toString());
                    txtPhone.setText(model.getValueAt(row, 2).toString());
                    txtAddress.setText(model.getValueAt(row, 3).toString());
                    statusLbl.setForeground(textMuted());
                    statusLbl.setText("Row " + (row + 1) + " selected.");
                }
            }
        });
    }

    // ── Called by Parent.rebuildUI() to refresh theme colors ─────────────────
    public void refreshTheme() {
        setBackground(bg());
        for (Component c : getComponents()) {
            if (c instanceof JLabel) {
                JLabel lbl = (JLabel) c;
                // Re-apply title / subtitle colors based on font size
                if (lbl.getFont().getSize() >= 20) lbl.setForeground(textWarm());
                else if (lbl.getText().equals("Manage customer records")) lbl.setForeground(textMuted());
            }
            if (c instanceof JTextField) {
                c.setBackground(cardInner());
                c.setForeground(textWarm());
            }
            if (c instanceof JScrollPane) {
                JScrollPane sp = (JScrollPane) c;
                sp.getViewport().setBackground(card());
                sp.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(ACCENT, 1),
                    BorderFactory.createLineBorder(border(), 2)));
            }
            if (c instanceof JButton) {
                JButton btn = (JButton) c;
                // Small / clear button only
                if (btn.getText().contains("Clear")) {
                    btn.setBackground(cardInner());
                    btn.setForeground(textMuted());
                    btn.setBorder(BorderFactory.createLineBorder(border()));
                }
            }
        }
        // Refresh table colors
        styleTable(table);
        repaint();
        revalidate();
    }

    private Connection getConnection() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException e) { e.printStackTrace(); }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private void loadCustomers() {
        model.setRowCount(0);
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM customers ORDER BY id")) {
            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("phone"),
                    rs.getString("address")
                });
            }
        } catch (Exception ex) { ex.printStackTrace(); }
    }

    private void addCustomer() {
        String name = txtName.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Customer name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String sql = "INSERT INTO customers(name, phone, address) VALUES(?,?,?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, txtPhone.getText().trim());
            ps.setString(3, txtAddress.getText().trim());
            ps.executeUpdate();
            loadCustomers();
            clearFields();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void updateCustomer() {
        int row = table.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Select a customer first."); return; }
        String name = txtName.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Customer name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int id = Integer.parseInt(model.getValueAt(row, 0).toString());
        String sql = "UPDATE customers SET name=?, phone=?, address=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, txtPhone.getText().trim());
            ps.setString(3, txtAddress.getText().trim());
            ps.setInt(4, id);
            ps.executeUpdate();
            loadCustomers();
            clearFields();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void deleteCustomer() {
        int row = table.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Select a customer first."); return; }
        String name = model.getValueAt(row, 1).toString();
        int confirm = JOptionPane.showConfirmDialog(this,
            "Delete customer \"" + name + "\"?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        int id = Integer.parseInt(model.getValueAt(row, 0).toString());
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM customers WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            loadCustomers();
            clearFields();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void clearFields() {
        txtName.setText(""); txtPhone.setText(""); txtAddress.setText("");
        table.clearSelection();
    }

    // ── TABLE STYLING (theme-aware) ───────────────────────────────────────────
    private void styleTable(JTable t) {
        t.setBackground(card());
        t.setForeground(textWarm());
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setRowHeight(34);
        t.setShowVerticalLines(true);
        t.setShowHorizontalLines(false);
        t.setGridColor(border());
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(selBg());
        t.setSelectionForeground(SEL_FG);
        t.setFillsViewportHeight(true);

        DefaultTableCellRenderer rowRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (isSelected) {
                    setBackground(selBg());
                    setForeground(SEL_FG);
                } else {
                    setBackground(row % 2 == 0 ? card() : rowAlt());
                    setForeground(textWarm());
                }
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                return this;
            }
        };
        for (int i = 0; i < t.getColumnCount(); i++)
            t.getColumnModel().getColumn(i).setCellRenderer(rowRenderer);

        // Header
        Color headerBg = ThemeManager.isDark ? new Color(16, 11, 7) : new Color(220, 210, 195);
        JTableHeader header = t.getTableHeader();
        header.setBackground(headerBg);
        header.setForeground(ACCENT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, ACCENT),
            BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        header.setPreferredSize(new Dimension(0, 36));
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBackground(headerBg);
                setForeground(ACCENT);
                setFont(new Font("Segoe UI", Font.BOLD, 12));
                setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
        for (int i = 0; i < t.getColumnCount(); i++)
            t.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);

        // Column widths
        if (t.getColumnCount() >= 4) {
            t.getColumnModel().getColumn(0).setPreferredWidth(50);
            t.getColumnModel().getColumn(0).setMaxWidth(60);
            t.getColumnModel().getColumn(1).setPreferredWidth(190);
            t.getColumnModel().getColumn(2).setPreferredWidth(140);
            t.getColumnModel().getColumn(3).setPreferredWidth(280);
        }
        t.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
    }

    // ── SCROLL STYLING (theme-aware) ──────────────────────────────────────────
    private void styledScroll(JScrollPane sp) {
        sp.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT, 1),
            BorderFactory.createLineBorder(border(), 2)));
        sp.getViewport().setBackground(card());
        sp.setBackground(card());
        sp.getVerticalScrollBar().setBackground(cardInner());
        sp.getHorizontalScrollBar().setBackground(cardInner());
        sp.getViewport().setBorder(null);
    }

    // ── FIELD & BUTTON HELPERS (theme-aware) ──────────────────────────────────
    private JTextField styledTF(String title, int x, int y, int w, int h) {
        JTextField tf = new JTextField();
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(border()),
                title, 0, 0, new Font("Segoe UI", Font.PLAIN, 9), textMuted()),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        tf.setBackground(cardInner());
        tf.setForeground(textWarm());
        tf.setCaretColor(ACCENT);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setBounds(x, y, w, h);
        return tf;
    }

    private JButton makeAccentBtn(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? ACCENT_HOVER : ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(new Color(20, 14, 8));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton makeDangerBtn(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? new Color(210, 90, 90) : DANGER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(new Color(255, 230, 220));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton makeSmallBtn(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(cardInner());
        btn.setForeground(textMuted());
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btn.setBorder(BorderFactory.createLineBorder(border()));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setForeground(textWarm()); }
            public void mouseExited(MouseEvent e)  { btn.setForeground(textMuted()); }
        });
        return btn;
    }

    public JPanel createOrdersPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(bg());

        JLabel title = new JLabel("Customer Orders");
        title.setFont(new Font("Georgia", Font.BOLD, 22));
        title.setForeground(textWarm());
        title.setBounds(20, 14, 300, 30);
        panel.add(title);

        JComboBox<String> customerBox = new JComboBox<>();
        customerBox.setBackground(card()); customerBox.setForeground(textWarm());
        customerBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        customerBox.setBounds(20, 52, 260, 30);
        customerBox.setBorder(BorderFactory.createLineBorder(border()));
        panel.add(customerBox);

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id, name FROM customers ORDER BY name")) {
            while (rs.next())
                customerBox.addItem(rs.getInt("id") + " — " + rs.getString("name"));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(panel, "Failed to load customers: " + ex.getMessage());
        }

        JComboBox<String> products = new JComboBox<>();
        products.setBackground(card()); products.setForeground(textWarm());
        products.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        products.setBounds(20, 90, 230, 30);
        products.setBorder(BorderFactory.createLineBorder(border()));
        panel.add(products);

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT product_name, price FROM products ORDER BY product_name")) {
            while (rs.next())
                products.addItem(rs.getString("product_name") + " - " + rs.getInt("price"));
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(panel, "Failed to load products: " + ex.getMessage());
        }

        JTextField qty = new JTextField("1");
        qty.setBounds(260, 90, 55, 30);
        qty.setBackground(cardInner()); qty.setForeground(textWarm()); qty.setCaretColor(ACCENT);
        qty.setBorder(BorderFactory.createLineBorder(border()));
        qty.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        qty.setHorizontalAlignment(SwingConstants.CENTER);

        JButton minus   = makeSmallBtn("−"); minus.setBounds(320, 90, 36, 30);
        JButton plus    = makeSmallBtn("+"); plus.setBounds(360, 90, 36, 30);
        JButton addCart = makeAccentBtn("＋ Add to Cart"); addCart.setBounds(402, 90, 150, 30);
        panel.add(qty); panel.add(minus); panel.add(plus); panel.add(addCart);

        DefaultTableModel cartModel = new DefaultTableModel(
            new Object[]{"Product","Qty","Price"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable cartTable = new JTable(cartModel);
        styleTable(cartTable);
        JScrollPane scroll = new JScrollPane(cartTable);
        styledScroll(scroll);
        scroll.setBounds(20, 130, 650, 170);
        panel.add(scroll);

        JLabel total = new JLabel("Total:  ₱0");
        total.setFont(new Font("Georgia", Font.BOLD, 16));
        total.setForeground(ACCENT);
        total.setBounds(20, 312, 250, 26);
        panel.add(total);

        JButton placeOrder = makeAccentBtn("✔  Place Order"); placeOrder.setBounds(20,  346, 170, 36);
        JButton clear      = makeSmallBtn("✕  Clear");        clear.setBounds(200, 346, 100, 36);
        panel.add(placeOrder); panel.add(clear);

        final int[] totalPrice = {0};

        plus.addActionListener(e -> {
            try { qty.setText(String.valueOf(Integer.parseInt(qty.getText()) + 1)); }
            catch (NumberFormatException ex) { qty.setText("1"); }
        });
        minus.addActionListener(e -> {
            try {
                int q = Integer.parseInt(qty.getText());
                if (q > 1) qty.setText(String.valueOf(q - 1));
            } catch (NumberFormatException ex) { qty.setText("1"); }
        });
        addCart.addActionListener(e -> {
            String item = (String) products.getSelectedItem();
            if (item == null) return;
            String[] parts = item.split(" - ");
            int price = Integer.parseInt(parts[1].trim());
            int quantity;
            try { quantity = Integer.parseInt(qty.getText()); }
            catch (NumberFormatException ex) { JOptionPane.showMessageDialog(panel, "Invalid Quantity!"); return; }
            cartModel.addRow(new Object[]{parts[0], quantity, price * quantity});
            totalPrice[0] += price * quantity;
            total.setText("Total:  ₱" + totalPrice[0]);
        });
        placeOrder.addActionListener(e -> {
            if (cartModel.getRowCount() == 0) { JOptionPane.showMessageDialog(panel, "Cart is empty."); return; }
            if (customerBox.getSelectedItem() == null) { JOptionPane.showMessageDialog(panel, "Select a customer."); return; }
            try (Connection conn = getConnection()) {
                conn.setAutoCommit(false);
                int customerId = Integer.parseInt(
                    customerBox.getSelectedItem().toString().split(" — ")[0].trim());
                int orderId = -1;
                try (PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO orders(customer_id, total_amount) VALUES (?,?)",
                         Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, customerId); ps.setInt(2, totalPrice[0]);
                    ps.executeUpdate();
                    ResultSet rs = ps.getGeneratedKeys();
                    if (rs.next()) orderId = rs.getInt(1);
                }
                try (PreparedStatement pd = conn.prepareStatement(
                         "INSERT INTO order_details(order_id, product_name, quantity, total_price) VALUES (?,?,?,?)")) {
                    for (int i = 0; i < cartModel.getRowCount(); i++) {
                        pd.setInt(1, orderId);
                        pd.setString(2, cartModel.getValueAt(i, 0).toString());
                        pd.setInt(3, Integer.parseInt(cartModel.getValueAt(i, 1).toString()));
                        pd.setInt(4, Integer.parseInt(cartModel.getValueAt(i, 2).toString()));
                        pd.addBatch();
                    }
                    pd.executeBatch();
                }
                conn.commit();
                JOptionPane.showMessageDialog(panel, "Order placed successfully!");
                cartModel.setRowCount(0); totalPrice[0] = 0; total.setText("Total:  ₱0");
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(panel, "Order Error: " + ex.getMessage());
            }
        });
        clear.addActionListener(e -> {
            cartModel.setRowCount(0); totalPrice[0] = 0;
            total.setText("Total:  ₱0"); qty.setText("1");
        });
        return panel;
    }

    public static Color getSidebarDark() {
        return ThemeManager.sidebar();
    }
}