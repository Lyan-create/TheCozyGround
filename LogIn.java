package LogInGui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class LogIn extends JFrame {
    private static final long serialVersionUID = 1L;

    private JPanel contentPane;
    private JTextField txtUsername;
    private JPasswordField txtPassword;
    private JLabel lblHeader;
    private int attempts = 3;

    private static final String DB_URL  = "jdbc:mysql://localhost:3306/cozy_ground_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";

    // ── PALETTE ──────────────────────────────────────────────────────────────
    static final Color BG_DARK      = new Color(12, 10, 8);
    static final Color CARD_SURFACE = new Color(22, 17, 13);
    static final Color CARD_INNER   = new Color(30, 23, 17);
    static final Color ACCENT       = new Color(196, 140, 72);
    static final Color ACCENT_GLOW  = new Color(220, 165, 95);
    static final Color TEXT_WARM    = new Color(235, 215, 185);
    static final Color TEXT_MUTED   = new Color(130, 105, 78);
    static final Color BORDER_DARK  = new Color(50, 38, 26);
    static final Color DANGER       = new Color(185, 75, 75);
    static final Color SUCCESS      = new Color(85, 158, 108);
    static final Color SIDEBAR_DARK = new Color(8, 6, 4);

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try { new LogIn().setVisible(true); }
            catch (Exception e) { e.printStackTrace(); }
        });
    }

    public LogIn() {
        setTitle("The Cozy Ground — Login");
        setSize(480, 480);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // ── BACKGROUND WITH COFFEE SHOP IMAGE ────────────────────────────────
        contentPane = new JPanel(null) {
            private Image bgImage = null;

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Load image once
                if (bgImage == null) {
                    try {
                        // Try resource first (works in JAR)
                        java.net.URL imgUrl = getClass().getResource("/coffeeshop___.jpg");
                        if (imgUrl != null) {
                            bgImage = new ImageIcon(imgUrl).getImage();
                        } else {
                            // Fallback: direct file path (works in Eclipse)
                            bgImage = new ImageIcon("src/coffeeshop___.jpg").getImage();
                        }
                    } catch (Exception e) {
                        bgImage = null;
                    }
                }

                if (bgImage != null) {
                    // Draw background image stretched to fill
                    g2.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                    // Dark overlay to keep card readable
                    g2.setColor(new Color(0, 0, 0, 130));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                } else {
                    // Fallback gradient if image not found
                    g2.setColor(new Color(28, 20, 12));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        contentPane.setBackground(BG_DARK);
        setContentPane(contentPane);

        // ── CARD ─────────────────────────────────────────────────────────────
        JPanel card = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Semi-transparent card background
                g2.setColor(new Color(22, 17, 13, 220));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(BORDER_DARK);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBounds(40, 28, 394, 412);
        contentPane.add(card);

        // ── LOGO ─────────────────────────────────────────────────────────────
        JLabel dot = new JLabel("◆", SwingConstants.CENTER);
        dot.setFont(new Font("Serif", Font.PLAIN, 13));
        dot.setForeground(ACCENT);
        dot.setBounds(0, 22, 394, 16);
        card.add(dot);

        JLabel lblBrand = new JLabel("The Cozy Ground", SwingConstants.CENTER);
        lblBrand.setFont(new Font("Garamond", Font.BOLD, 28));
        lblBrand.setForeground(TEXT_WARM);
        lblBrand.setBounds(0, 38, 394, 36);
        card.add(lblBrand);

        JLabel lblSub = new JLabel("CAFÉ MANAGEMENT SYSTEM", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        lblSub.setForeground(new Color(100, 80, 60));
        lblSub.setBounds(0, 74, 394, 14);
        card.add(lblSub);

        // divider
        JPanel divider = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(BORDER_DARK); g2.fillRect(0, 0, getWidth(), 1);
            }
        };
        divider.setOpaque(false);
        divider.setBounds(40, 96, 314, 1);
        card.add(divider);

        lblHeader = new JLabel("Sign in to continue", SwingConstants.CENTER);
        lblHeader.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblHeader.setForeground(TEXT_MUTED);
        lblHeader.setBounds(0, 102, 394, 16);
        card.add(lblHeader);

        // ── FIELDS ───────────────────────────────────────────────────────────
        JLabel lblUser = fieldLabel("USERNAME");
        lblUser.setBounds(60, 128, 200, 11);
        card.add(lblUser);

        txtUsername = buildField();
        txtUsername.setBounds(60, 141, 272, 38);
        card.add(txtUsername);

        JLabel lblPass = fieldLabel("PASSWORD");
        lblPass.setBounds(60, 189, 200, 11);
        card.add(lblPass);

        txtPassword = new JPasswordField();
        styleField(txtPassword);
        txtPassword.setBounds(60, 202, 272, 38);
        card.add(txtPassword);

        // ── SHOW PASSWORD ────────────────────────────────────────────────────
        JCheckBox chkShow = new JCheckBox("Show password");
        chkShow.setBounds(60, 248, 150, 18);
        chkShow.setOpaque(false);
        chkShow.setForeground(TEXT_MUTED);
        chkShow.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        chkShow.setFocusPainted(false);
        card.add(chkShow);
        chkShow.addActionListener(e ->
            txtPassword.setEchoChar(chkShow.isSelected() ? (char) 0 : '●')
        );

        // ── SIGN IN BUTTON ───────────────────────────────────────────────────
        JButton btnLogin = accentButton("SIGN IN");
        btnLogin.setBounds(60, 276, 272, 40);
        card.add(btnLogin);

        // ── BOTTOM LINKS ─────────────────────────────────────────────────────
        JButton btnClear    = makeLink("Clear");
        JButton btnRegister = makeLink("Register");
        JButton btnForgot   = makeLink("Forgot password?");
        JButton btnExit     = makeLink("Exit");

        btnClear.setBounds(60,  324, 55,  20);
        btnRegister.setBounds(118, 324, 75,  20);
        btnForgot.setBounds(196, 324, 136, 20);
        btnExit.setBounds(60,  348, 50,  20);
        btnExit.setForeground(DANGER);

        card.add(btnClear); card.add(btnRegister); card.add(btnForgot); card.add(btnExit);

        // ── ACTIONS ──────────────────────────────────────────────────────────
        btnLogin.addActionListener(e -> {
            String user = txtUsername.getText().trim();
            String pass = new String(txtPassword.getPassword());
            if (user.isEmpty() || pass.isEmpty()) {
                setStatus("Please enter username and password.", DANGER); return;
            }
            String role = validateLogin(user, pass);
            if (role != null) {
                syncUserToCustomers(user);
                new Parent(user, role).setVisible(true);
                dispose();
            } else {
                attempts--;
                setStatus("Invalid credentials — " + attempts + " attempt(s) left.", DANGER);
                if (attempts <= 0) btnLogin.setEnabled(false);
            }
        });

        btnClear.addActionListener(e -> {
            txtUsername.setText(""); txtPassword.setText("");
            setStatus("Sign in to continue.", TEXT_MUTED);
            attempts = 3; btnLogin.setEnabled(true);
        });

        btnExit.addActionListener(e -> System.exit(0));
        btnRegister.addActionListener(e -> showRegisterDialog());
        btnForgot.addActionListener(e -> {
            String user  = JOptionPane.showInputDialog(this, "Enter username:");
            if (user == null) return;
            String color = JOptionPane.showInputDialog(this, "Favorite color?");
            String pet   = JOptionPane.showInputDialog(this, "Favorite pet?");
            String food  = JOptionPane.showInputDialog(this, "Favorite food?");
            recoverPassword(user, color, pet, food);
        });

        txtPassword.addActionListener(e -> btnLogin.doClick());
    }

    private void setStatus(String msg, Color color) {
        lblHeader.setText(msg); lblHeader.setForeground(color);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REGISTER DIALOG
    // ─────────────────────────────────────────────────────────────────────────
    private void showRegisterDialog() {
        JDialog dialog = new JDialog(this, "Create Account", true);
        dialog.setSize(460, 680);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);
        dialog.setLayout(null);
        dialog.getContentPane().setBackground(BG_DARK);

        JPanel dCard = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_SURFACE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(BORDER_DARK);
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 16, 16);
                g2.dispose();
            }
        };
        dCard.setOpaque(false);
        dCard.setBounds(20, 16, 416, 642);
        dialog.add(dCard);

        JLabel dTitle = new JLabel("Create Account", SwingConstants.CENTER);
        dTitle.setFont(new Font("Garamond", Font.BOLD, 22));
        dTitle.setForeground(TEXT_WARM);
        dTitle.setBounds(0, 18, 416, 30);
        dCard.add(dTitle);

        JLabel dSub = new JLabel("Fill in all fields to register", SwingConstants.CENTER);
        dSub.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        dSub.setForeground(TEXT_MUTED);
        dSub.setBounds(0, 48, 416, 14);
        dCard.add(dSub);

        JPanel hr = new JPanel();
        hr.setBackground(BORDER_DARK);
        hr.setBounds(30, 68, 356, 1);
        dCard.add(hr);

        int y = 80;
        int fX = 30, fW = 356;

        JTextField txtFullName = dialogField(dCard, "FULL NAME", fX, y, fW); y += 54;
        JTextField txtUser     = dialogField(dCard, "USERNAME", fX, y, fW); y += 54;
        JTextField txtMobile   = dialogField(dCard, "MOBILE NUMBER (+63...)", fX, y, fW); y += 54;
        JTextField txtAddress  = dialogField(dCard, "ADDRESS", fX, y, fW); y += 54;

        JPasswordField txtPass = new JPasswordField();
        JLabel passLabel = fieldLabel("PASSWORD");
        passLabel.setBounds(fX, y, fW, 11);
        dCard.add(passLabel);
        styleField(txtPass);
        txtPass.setBounds(fX, y + 13, fW, 36);
        dCard.add(txtPass);

        JPanel barBg = new JPanel(null);
        barBg.setBackground(new Color(38, 28, 18));
        barBg.setBounds(fX, y + 52, fW, 4);
        dCard.add(barBg);

        JPanel barFill = new JPanel();
        barFill.setBackground(DANGER);
        barFill.setBounds(0, 0, 0, 4);
        barBg.add(barFill);

        JLabel strengthLbl = new JLabel("Enter a password");
        strengthLbl.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        strengthLbl.setForeground(TEXT_MUTED);
        strengthLbl.setBounds(fX, y + 58, fW, 12);
        dCard.add(strengthLbl);
        y += 76;

        JPasswordField txtConfirm = new JPasswordField();
        JLabel confirmLabel = fieldLabel("CONFIRM PASSWORD");
        confirmLabel.setBounds(fX, y, fW, 11);
        dCard.add(confirmLabel);
        styleField(txtConfirm);
        txtConfirm.setBounds(fX, y + 13, fW, 36);
        dCard.add(txtConfirm);

        JLabel matchLbl = new JLabel(" ");
        matchLbl.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        matchLbl.setForeground(DANGER);
        matchLbl.setBounds(fX, y + 52, fW, 12);
        dCard.add(matchLbl);
        y += 70;

        JLabel roleLabel = fieldLabel("ROLE");
        roleLabel.setBounds(fX, y, fW, 11);
        dCard.add(roleLabel);
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"user", "admin"});
        roleBox.setBounds(fX, y + 13, fW, 36);
        roleBox.setBackground(CARD_INNER); roleBox.setForeground(TEXT_WARM);
        roleBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        roleBox.setBorder(BorderFactory.createLineBorder(BORDER_DARK));
        dCard.add(roleBox);
        y += 56;

        JTextField txtColor = dialogField(dCard, "FAVORITE COLOR",  fX,          y, (fW-8)/3);
        JTextField txtPet   = dialogField(dCard, "FAVORITE PET",   fX + (fW-8)/3 + 4, y, (fW-8)/3);
        JTextField txtFood  = dialogField(dCard, "FAVORITE FOOD",  fX + 2*((fW-8)/3 + 4), y, fW - 2*((fW-8)/3 + 4));
        y += 54;

        txtPass.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { updateStrength(); }
            public void removeUpdate(DocumentEvent e)  { updateStrength(); }
            public void changedUpdate(DocumentEvent e) { updateStrength(); }

            void updateStrength() {
                String p = new String(txtPass.getPassword());
                int score = 0;
                if (p.length() >= 8)                          score++;
                if (p.matches(".*[A-Z].*"))                   score++;
                if (p.matches(".*[0-9].*"))                   score++;
                if (p.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) score++;

                Color[] colors = {DANGER, new Color(200,130,40), new Color(200,180,40), SUCCESS};
                String[] labels = {"Weak — add uppercase, numbers & symbols",
                                   "Fair — add numbers & symbols",
                                   "Good — add a symbol for maximum strength",
                                   "Strong ✓"};
                int idx = Math.max(0, score - 1);
                barFill.setBackground(score == 0 ? DANGER : colors[idx]);
                barFill.setBounds(0, 0, (int)(fW * (score / 4.0)), 4);
                barBg.revalidate(); barBg.repaint();
                strengthLbl.setForeground(score == 0 ? TEXT_MUTED : colors[idx]);
                strengthLbl.setText(p.isEmpty() ? "Enter a password" : labels[idx]);
            }
        });

        DocumentListener matchListener = new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { check(); }
            public void removeUpdate(DocumentEvent e)  { check(); }
            public void changedUpdate(DocumentEvent e) { check(); }
            void check() {
                String p1 = new String(txtPass.getPassword());
                String p2 = new String(txtConfirm.getPassword());
                if (p2.isEmpty()) { matchLbl.setText(" "); return; }
                if (p1.equals(p2)) {
                    matchLbl.setForeground(SUCCESS); matchLbl.setText("✓ Passwords match");
                } else {
                    matchLbl.setForeground(DANGER); matchLbl.setText("✗ Passwords do not match");
                }
            }
        };
        txtPass.getDocument().addDocumentListener(matchListener);
        txtConfirm.getDocument().addDocumentListener(matchListener);

        JLabel rulesLbl = new JLabel("<html><font color='#82694E'>Password must be at least 8 characters, include an uppercase letter, a number, and a symbol.</font></html>");
        rulesLbl.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        rulesLbl.setBounds(fX, y, fW, 24);
        dCard.add(rulesLbl);
        y += 28;

        JButton btnSubmit = accentButton("CREATE ACCOUNT");
        btnSubmit.setBounds(fX, y, fW, 40);
        dCard.add(btnSubmit);

        dialog.setSize(460, y + 100);

        btnSubmit.addActionListener(ev -> {
            String fullName = txtFullName.getText().trim();
            String uname    = txtUser.getText().trim();
            String mobile   = txtMobile.getText().trim();
            String address  = txtAddress.getText().trim();
            String pass     = new String(txtPass.getPassword());
            String confirm  = new String(txtConfirm.getPassword());
            String role     = roleBox.getSelectedItem().toString();
            String color    = txtColor.getText().trim();
            String pet      = txtPet.getText().trim();
            String food     = txtFood.getText().trim();

            if (fullName.isEmpty() || uname.isEmpty() || pass.isEmpty()) {
                showDialogError(dialog, "Full name, username, and password are required.");
                return;
            }
            if (!mobile.isEmpty() && !mobile.matches("^(\\+63|0)\\d{9,10}$")) {
                showDialogError(dialog, "Mobile number must be in format +639XXXXXXXXX or 09XXXXXXXXX.");
                return;
            }
            if (pass.length() < 8) {
                showDialogError(dialog, "Password must be at least 8 characters long."); return;
            }
            if (!pass.matches(".*[A-Z].*")) {
                showDialogError(dialog, "Password must include at least one uppercase letter."); return;
            }
            if (!pass.matches(".*[0-9].*")) {
                showDialogError(dialog, "Password must include at least one number."); return;
            }
            if (!pass.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
                showDialogError(dialog, "Password must include at least one special character (!@#$%...)."); return;
            }
            if (!pass.equals(confirm)) {
                showDialogError(dialog, "Passwords do not match."); return;
            }

            registerUser(uname, pass, role, fullName, mobile, address, color, pet, food);
            dialog.dispose();
        });

        dialog.setVisible(true);
    }

    private void showDialogError(JDialog d, String msg) {
        JOptionPane.showMessageDialog(d, msg, "Validation Error", JOptionPane.WARNING_MESSAGE);
    }

    // ── FIELD BUILDERS ───────────────────────────────────────────────────────
    private JTextField dialogField(JPanel parent, String label, int x, int y, int w) {
        JLabel lbl = fieldLabel(label);
        lbl.setBounds(x, y, w, 11);
        parent.add(lbl);
        JTextField tf = buildField();
        tf.setBounds(x, y + 13, w, 36);
        parent.add(tf);
        return tf;
    }

    private JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 8));
        lbl.setForeground(new Color(120, 95, 70));
        return lbl;
    }

    private JTextField buildField() {
        JTextField tf = new JTextField();
        styleField(tf);
        return tf;
    }

    private void styleField(JTextField tf) {
        tf.setBackground(CARD_INNER);
        tf.setForeground(TEXT_WARM);
        tf.setCaretColor(ACCENT);
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_DARK, 1),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)));
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    }

    private JButton makeLink(String text) {
        JButton btn = new JButton(text);
        btn.setForeground(ACCENT);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        btn.setOpaque(false); btn.setContentAreaFilled(false);
        btn.setBorderPainted(false); btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton accentButton(String text) {
        return new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? ACCENT_GLOW : ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(new Color(255,255,255,18));
                g2.fillRoundRect(0, 0, getWidth(), getHeight()/2, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
            {
                setForeground(new Color(28, 18, 8));
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setBorderPainted(false); setContentAreaFilled(false);
                setOpaque(false); setFocusPainted(false);
                setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
        };
    }

    // ── CRYPTO ───────────────────────────────────────────────────────────────
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return password; }
    }

    // ── DB ───────────────────────────────────────────────────────────────────
    private Connection getConnection() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (ClassNotFoundException e) { e.printStackTrace(); }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    private String validateLogin(String user, String pass) {
        String sql = "SELECT role FROM users WHERE username=? AND password=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user); ps.setString(2, hashPassword(pass));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("role");
        } catch (SQLException ex) { ex.printStackTrace(); }
        return null;
    }

    private void syncUserToCustomers(String username) {
        String check  = "SELECT id FROM customers WHERE name=?";
        String insert = "INSERT INTO customers (name, phone, address) VALUES (?, '', '')";
        try (Connection conn = getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(check)) {
                ps.setString(1, username);
                if (ps.executeQuery().next()) return;
            }
            try (PreparedStatement ps = conn.prepareStatement(insert)) {
                ps.setString(1, username); ps.executeUpdate();
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    private void registerUser(String uname, String pass, String role,
                              String fullName, String mobile, String address,
                              String color, String pet, String food) {
        ensureColumns();
        String sql = "INSERT INTO users (username, password, role, full_name, mobile, address, color, pet, food) " +
                     "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uname);   ps.setString(2, hashPassword(pass));
            ps.setString(3, role);    ps.setString(4, fullName);
            ps.setString(5, mobile);  ps.setString(6, address);
            ps.setString(7, color);   ps.setString(8, pet);
            ps.setString(9, food);
            ps.executeUpdate();
            String chk = "SELECT id FROM customers WHERE name=?";
            String ins = "INSERT INTO customers (name, phone, address) VALUES (?,?,?)";
            try (PreparedStatement ps2 = conn.prepareStatement(chk)) {
                ps2.setString(1, uname);
                if (!ps2.executeQuery().next()) {
                    try (PreparedStatement ps3 = conn.prepareStatement(ins)) {
                        ps3.setString(1, uname); ps3.setString(2, mobile); ps3.setString(3, address);
                        ps3.executeUpdate();
                    }
                }
            }
            JOptionPane.showMessageDialog(this, "Account created! You can now sign in.");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    private void ensureColumns() {
        String[] cols = {
            "ALTER TABLE users ADD COLUMN role      VARCHAR(20)  NOT NULL DEFAULT 'user'",
            "ALTER TABLE users ADD COLUMN full_name VARCHAR(120) NOT NULL DEFAULT ''",
            "ALTER TABLE users ADD COLUMN mobile    VARCHAR(20)  NOT NULL DEFAULT ''",
            "ALTER TABLE users ADD COLUMN address   VARCHAR(255) NOT NULL DEFAULT ''"
        };
        try (Connection conn = getConnection()) {
            for (String sql : cols) {
                try (java.sql.Statement st = conn.createStatement()) {
                    st.executeUpdate(sql);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    private void recoverPassword(String u, String c, String pt, String f) {
        String sql = "SELECT password FROM users WHERE username=? AND color=? AND pet=? AND food=?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u); ps.setString(2, c); ps.setString(3, pt); ps.setString(4, f);
            ResultSet rs = ps.executeQuery();
            if (rs.next())
                JOptionPane.showMessageDialog(this,
                    "Your password is stored as a SHA-256 hash.\nPlease contact an admin to reset it.");
            else
                JOptionPane.showMessageDialog(this, "No matching account found.");
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    public static Color getSidebarDark() { return SIDEBAR_DARK; }
}