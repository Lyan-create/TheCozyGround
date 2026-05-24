package LogInGui;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.sql.*;

public class Parent extends JFrame {
    private static final long serialVersionUID = 1L;

    private final String currentUser;
    private final String currentRole;

    private JPanel     mainPanel;
    private CardLayout cardLayout;
    private JLabel     lblDateTime;

    private JPanel           calendarGrid;
    private JLabel           lblMonthYear;
    private Calendar         currentCal;
    private JComboBox<String> calMonthBox;
    private JTextField        calYearField;

    private static final String DB_URL      = "jdbc:mysql://localhost:3306/cozy_ground_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER_DB  = "root";
    private static final String DB_PASSWORD = "";
    private static final String ADMIN_PASSWORD = "admin123";

    // ── PALETTE (static fields kept for backward compat, but use ThemeManager getters at paint time) ──
    static final Color BG_DARK      = new Color(12, 10, 8);
    static final Color SIDEBAR_DARK = new Color(8, 6, 5);
    static final Color CARD_SURFACE = new Color(22, 17, 13);
    static final Color CARD_INNER   = new Color(30, 23, 17);
    static final Color ACCENT       = new Color(196, 140, 72);
    static final Color ACCENT_HOVER = new Color(220, 165, 95);
    static final Color TEXT_WARM    = new Color(235, 215, 185);
    static final Color TEXT_MUTED   = new Color(130, 105, 78);
    static final Color BORDER_DARK  = new Color(42, 32, 22);
    static final Color DANGER       = new Color(185, 75, 75);
    static final Color SUCCESS      = new Color(85, 158, 108);
    static final Color ROW_ALT      = new Color(27, 21, 15);
    static final Color SEL_BG       = new Color(60, 42, 24);
    static final Color INVALID_BORDER = new Color(185, 75, 75);

    // ── THEME HELPERS ─────────────────────────────────────────────────────────
    private Color bg()        { return ThemeManager.bg(); }
    private Color sidebar()   { return ThemeManager.sidebar(); }
    private Color card()      { return ThemeManager.card(); }
    private Color cardInner() { return ThemeManager.cardInner(); }
    private Color textWarm()  { return ThemeManager.textWarm(); }
    private Color textMuted() { return ThemeManager.textMuted(); }
    private Color border()    { return ThemeManager.border(); }
    private Color rowAlt()    { return ThemeManager.rowAlt(); }
    private Color selBg()     { return ThemeManager.selBg(); }

    // Keep references to repaint on theme change
    private JPanel sidebarPanel;
    private JPanel topBarPanel;
    private JButton btnTheme;

    // ── CONSTRUCTOR ──────────────────────────────────────────────────────────
    public Parent(String username, String role) {
        this.currentUser = username;
        this.currentRole = role;
        setTitle("The Cozy Ground — " + (isAdmin() ? "Admin Dashboard" : "Dashboard"));
        setSize(980, 620);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                int res = JOptionPane.showConfirmDialog(Parent.this,
                    "Are you sure you want to exit The Cozy Ground?",
                    "Confirm Exit", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (res == JOptionPane.YES_OPTION) System.exit(0);
            }
        });
        setLocationRelativeTo(null);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().setBackground(bg());
        ensureTypeColumn();
        buildSidebar();
        buildTopBar();
        buildMainArea();
        startClock();
    }

    private boolean isAdmin() { return "admin".equalsIgnoreCase(currentRole); }

    private void ensureTypeColumn() {
        try (Connection conn = getConnection()) {
            try (java.sql.Statement st = conn.createStatement()) {
                st.executeUpdate("ALTER TABLE products ADD COLUMN type VARCHAR(20) NOT NULL DEFAULT 'Hot'");
            } catch (SQLException ignored) {}
        } catch (SQLException ex) { ex.printStackTrace(); }
    }

    // ── SIDEBAR ──────────────────────────────────────────────────────────────
    private void buildSidebar() {
        sidebarPanel = new JPanel(null);
        sidebarPanel.setBackground(sidebar());
        sidebarPanel.setPreferredSize(new Dimension(210, 0));

        JPanel brandBlock = new JPanel(null);
        brandBlock.setBackground(ThemeManager.isDark ? new Color(10, 8, 6) : new Color(220, 210, 195));
        brandBlock.setBounds(0, 0, 210, 72);
        sidebarPanel.add(brandBlock);

        JLabel dot = new JLabel("◆", SwingConstants.CENTER);
        dot.setFont(new Font("Serif", Font.PLAIN, 10));
        dot.setForeground(ACCENT);
        dot.setBounds(0, 12, 210, 14);
        brandBlock.add(dot);

        JLabel lblBrand = new JLabel("The Cozy Ground", SwingConstants.CENTER);
        lblBrand.setFont(new Font("Garamond", Font.BOLD, 16));
        lblBrand.setForeground(textWarm());
        lblBrand.setBounds(0, 26, 210, 22);
        brandBlock.add(lblBrand);

        JLabel lblSub = new JLabel("CAFÉ SYSTEM", SwingConstants.CENTER);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        lblSub.setForeground(textMuted());
        lblSub.setBounds(0, 50, 210, 12);
        brandBlock.add(lblSub);

        String[][] allNav = {
            {"⊞", "Dashboard"}, {"⊡", "Orders"},   {"⬡", "Products"},
            {"♟", "Customers"}, {"≡", "Reports"},   {"◷", "Calendar"}
        };

        java.util.List<JButton> navList  = new java.util.ArrayList<>();
        java.util.List<String>  nameList = new java.util.ArrayList<>();

        int navY = 80;
        for (String[] nav : allNav) {
            String pName = nav[1];
            boolean show = isAdmin() || pName.equals("Dashboard") || pName.equals("Orders") || pName.equals("Calendar");
            if (!show) continue;
            JButton btn = makeSidebarBtn(nav[0] + "   " + pName);
            btn.setBounds(0, navY, 210, 42);
            sidebarPanel.add(btn);
            navList.add(btn);
            nameList.add(pName);
            navY += 44;
        }

        if (isAdmin()) {
            JButton btnBackup = makeSidebarBtn("🗄   Backup DB");
            btnBackup.setBounds(0, 446, 210, 42);
            btnBackup.setForeground(new Color(100, 160, 100));
            btnBackup.setToolTipText("Backup the database to a .sql file");
            sidebarPanel.add(btnBackup);
            btnBackup.addActionListener(e -> BackupUtil.runInteractive(Parent.this));
        }

        // ── THEME TOGGLE BUTTON ───────────────────────────────────────────────
        btnTheme = makeSidebarBtn("☀   Light Mode");
        btnTheme.setBounds(0, 488, 210, 42);
        btnTheme.setForeground(new Color(180, 160, 100));
        btnTheme.setToolTipText("Switch between dark and light mode");
        sidebarPanel.add(btnTheme);

        btnTheme.addActionListener(e -> {
            ThemeManager.toggle();
            btnTheme.setText(ThemeManager.isDark ? "☀   Light Mode" : "🌙   Dark Mode");
            rebuildUI();
        });

        JButton btnLogout = makeSidebarBtn("⏏   Logout");
        btnLogout.setBounds(0, 530, 210, 42);
        btnLogout.setForeground(new Color(160, 70, 70));
        btnLogout.setToolTipText("Sign out and return to login");
        sidebarPanel.add(btnLogout);

        getContentPane().add(sidebarPanel, BorderLayout.WEST);

        JButton[] navBtns    = navList.toArray(new JButton[0]);
        String[]  panelNames = nameList.toArray(new String[0]);

        String[] navTips = {"Overview of today's activity", "Place a new order",
                            "Manage menu items and stock", "Manage customer records",
                            "View sales reports and analytics", "Calendar view"};
        for (int i = 0; i < navBtns.length; i++) {
            final String pName = panelNames[i];
            final JButton self = navBtns[i];
            if (i < navTips.length) self.setToolTipText(navTips[i]);
            navBtns[i].addActionListener(e -> {
                cardLayout.show(mainPanel, pName);
                for (JButton b : navBtns) b.setBackground(sidebar());
                self.setBackground(ThemeManager.isDark ? new Color(36, 26, 16) : new Color(200, 185, 165));
            });
        }
        if (navBtns.length > 0)
            navBtns[0].setBackground(ThemeManager.isDark ? new Color(36, 26, 16) : new Color(200, 185, 165));

        btnLogout.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(this,
                "Sign out of " + currentUser + "'s session?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) { dispose(); new LogIn().setVisible(true); }
        });
    }

    // ── TOP BAR ──────────────────────────────────────────────────────────────
    private void buildTopBar() {
        topBarPanel = new JPanel(null);
        topBarPanel.setBackground(ThemeManager.isDark ? new Color(15, 11, 8) : new Color(240, 232, 220));
        topBarPanel.setPreferredSize(new Dimension(0, 50));
        topBarPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, border()));

        JLabel lblWelcome = new JLabel("Welcome, " + currentUser + (isAdmin() ? "  ·  Admin" : "  ·  Customer"));
        lblWelcome.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblWelcome.setForeground(textMuted());
        lblWelcome.setBounds(18, 0, 400, 50);
        topBarPanel.add(lblWelcome);

        JLabel badge = new JLabel(isAdmin() ? " ADMIN " : " USER ", SwingConstants.CENTER);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 9));
        badge.setForeground(isAdmin() ? new Color(20,14,8) : textWarm());
        badge.setBackground(isAdmin() ? ACCENT : new Color(55,42,28));
        badge.setOpaque(true);
        badge.setBorder(BorderFactory.createEmptyBorder(2,6,2,6));
        badge.setBounds(320, 17, 55, 18);
        topBarPanel.add(badge);

        lblDateTime = new JLabel();
        lblDateTime.setFont(new Font("Courier New", Font.PLAIN, 11));
        lblDateTime.setForeground(new Color(150,120,80));
        lblDateTime.setBounds(620, 0, 320, 50);
        lblDateTime.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblDateTime.setToolTipText("Click to open Calendar");
        topBarPanel.add(lblDateTime);
        lblDateTime.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { cardLayout.show(mainPanel, "Calendar"); }
        });

        getContentPane().add(topBarPanel, BorderLayout.NORTH);
    }

    // ── MAIN AREA ─────────────────────────────────────────────────────────────
    private void buildMainArea() {
        cardLayout = new CardLayout();
        mainPanel  = new JPanel(cardLayout);
        mainPanel.setBackground(bg());

        mainPanel.add(createDashboardPanel(), "Dashboard");
        mainPanel.add(createOrdersPanel(),    "Orders");
        if (isAdmin()) {
            mainPanel.add(createProductsPanel(), "Products");
            mainPanel.add(new CustomerPanel(),   "Customers");
            mainPanel.add(createReportsPanel(),  "Reports");
        }
        mainPanel.add(createCalendarPanel(), "Calendar");
        getContentPane().add(mainPanel, BorderLayout.CENTER);
    }

    // ── REBUILD UI ON THEME CHANGE ────────────────────────────────────────────
    private void rebuildUI() {
        getContentPane().removeAll();
        getContentPane().setBackground(bg());
        buildSidebar();
        buildTopBar();
        buildMainArea();
        // Re-set the theme button text correctly
        if (btnTheme != null)
            btnTheme.setText(ThemeManager.isDark ? "☀   Light Mode" : "🌙   Dark Mode");
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    // ── SIDEBAR BUTTON ────────────────────────────────────────────────────────
    private JButton makeSidebarBtn(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btn.setForeground(textMuted());
        btn.setBackground(sidebar());
        btn.setBorderPainted(false); btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 0));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            Color activeBg = ThemeManager.isDark ? new Color(36,26,16) : new Color(200,185,165);
            public void mouseEntered(MouseEvent e) {
                if (!btn.getBackground().equals(activeBg)) btn.setForeground(textWarm());
            }
            public void mouseExited(MouseEvent e) {
                if (!btn.getBackground().equals(activeBg)) btn.setForeground(textMuted());
            }
        });
        return btn;
    }

    // ── DB ───────────────────────────────────────────────────────────────────
    Connection getConnection() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch (ClassNotFoundException e) { e.printStackTrace(); }
        return DriverManager.getConnection(DB_URL, DB_USER_DB, DB_PASSWORD);
    }

    boolean authenticateAction() {
        JPasswordField pf = new JPasswordField();
        pf.setBackground(cardInner()); pf.setForeground(textWarm()); pf.setCaretColor(ACCENT);
        int ok = JOptionPane.showConfirmDialog(this, pf, "Enter Admin Password:",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            if (new String(pf.getPassword()).equals(ADMIN_PASSWORD)) return true;
            JOptionPane.showMessageDialog(this,
                "Incorrect password. Action was not performed.",
                "Authorization Failed", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    String friendlyDbError(String raw) {
        if (raw == null) return "An unknown error occurred.";
        if (raw.contains("Duplicate entry")) return "A record with this name already exists.";
        if (raw.contains("foreign key")) return "This record is referenced by other data and cannot be deleted.";
        if (raw.contains("Communications link failure")) return "Database connection lost. Check your server.";
        return "Technical details: " + raw;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // DASHBOARD
    // ═════════════════════════════════════════════════════════════════════════
    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(bg());
        addPageTitle(panel, "Dashboard",
            "Today's overview — " + new SimpleDateFormat("EEEE, MMMM d").format(new java.util.Date()));

        String[] labels = {"TODAY'S SALES","ORDERS TODAY","CUSTOMERS","LOW STOCK"};
        Color[]  colors = {textWarm(), textWarm(), textWarm(), DANGER};
        JLabel[] vals   = new JLabel[4];
        int sx = 18;
        for (int i = 0; i < 4; i++) {
            JPanel sc = roundCard(sx, 76, 178, 90);
            panel.add(sc);
            JLabel lbl = new JLabel(labels[i]);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 8));
            lbl.setForeground(textMuted());
            lbl.setBounds(14,12,150,13); sc.add(lbl);
            JLabel val = new JLabel("—");
            val.setFont(new Font("Georgia", Font.BOLD, 26));
            val.setForeground(colors[i]);
            val.setBounds(14,26,150,34); sc.add(val); vals[i] = val;
            JLabel sub = new JLabel(i==3?"items need restock":"live data");
            sub.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            sub.setForeground(i==3 ? DANGER : new Color(100,80,55));
            sub.setBounds(14,62,150,14); sc.add(sub);
            sx += 186;
        }

        new SwingWorker<int[], Void>() {
            protected int[] doInBackground() throws Exception {
                int[] results = new int[4];
                try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                    ResultSet r1 = st.executeQuery("SELECT COALESCE(SUM(total_amount),0) s FROM orders WHERE DATE(order_date)=CURDATE()");
                    if (r1.next()) results[0] = r1.getInt("s");
                    ResultSet r2 = st.executeQuery("SELECT COUNT(*) c FROM orders WHERE DATE(order_date)=CURDATE()");
                    if (r2.next()) results[1] = r2.getInt("c");
                    ResultSet r3 = st.executeQuery("SELECT COUNT(*) c FROM customers");
                    if (r3.next()) results[2] = r3.getInt("c");
                    ResultSet r4 = st.executeQuery("SELECT COUNT(*) c FROM products WHERE stock < 10");
                    if (r4.next()) results[3] = r4.getInt("c");
                }
                return results;
            }
            protected void done() {
                try {
                    int[] r = get();
                    vals[0].setText("₱" + r[0]);
                    vals[1].setText(String.valueOf(r[1]));
                    vals[2].setText(String.valueOf(r[2]));
                    vals[3].setText(String.valueOf(r[3]));
                } catch (Exception ex) {
                    vals[0].setText("₱0"); vals[1].setText("0");
                    vals[2].setText("0");  vals[3].setText("0");
                }
            }
        }.execute();

        JPanel ordersCard = roundCard(18, 180, 360, 330);
        panel.add(ordersCard);
        addCardHeader(ordersCard, "RECENT ORDERS", 0, 14, 360);

        DefaultTableModel om = new DefaultTableModel(
            new Object[]{"#","Customer","Amount","Date"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable ot = buildTable(om);
        ot.setRowSorter(new TableRowSorter<>(om));
        JScrollPane os = buildScroll(ot);
        os.setBounds(12, 38, 336, 276);
        ordersCard.add(os);

        new SwingWorker<Void, Object[]>() {
            protected Void doInBackground() throws Exception {
                try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                    ResultSet rs = st.executeQuery(
                        "SELECT o.id, COALESCE(c.name,'Walk-in') AS n, o.total_amount, " +
                        "DATE_FORMAT(o.order_date,'%Y-%m-%d %H:%i') AS dt " +
                        "FROM orders o LEFT JOIN customers c ON o.customer_id=c.id " +
                        "ORDER BY o.id DESC LIMIT 10");
                    boolean hasRows = false;
                    while (rs.next()) {
                        hasRows = true;
                        publish(new Object[]{"#"+rs.getInt("id"), rs.getString("n"),
                            "₱"+rs.getInt("total_amount"), rs.getString("dt")});
                    }
                    if (!hasRows) publish(new Object[]{"—","No orders yet","—","—"});
                } catch (SQLException ex) {
                    publish(new Object[]{"—","DB connection failed","—","—"});
                }
                return null;
            }
            protected void process(java.util.List<Object[]> rows) {
                for (Object[] r : rows) om.addRow(r);
            }
        }.execute();

        JPanel stockCard = roundCard(392, 180, 350, 330);
        panel.add(stockCard);
        addCardHeader(stockCard, "PRODUCT STOCK", 0, 14, 350);

        DefaultTableModel sm = new DefaultTableModel(
            new Object[]{"Product","Type","Price","Stock","Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable st2 = buildTable(sm);
        st2.setRowSorter(new TableRowSorter<>(sm));
        st2.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t,v,sel,focus,row,col);
                String s = v==null?"":v.toString();
                setForeground(s.equals("LOW") ? DANGER : SUCCESS);
                setBackground(sel ? selBg() : (row%2==0 ? card() : rowAlt()));
                setHorizontalAlignment(CENTER);
                return c;
            }
        });
        JScrollPane ss2 = buildScroll(st2);
        ss2.setBounds(12, 38, 326, 276);
        stockCard.add(ss2);

        new SwingWorker<Void, Object[]>() {
            protected Void doInBackground() throws Exception {
                try (Connection conn = getConnection(); Statement st3 = conn.createStatement()) {
                    ResultSet rs = st3.executeQuery(
                        "SELECT product_name, type, price, stock FROM products ORDER BY stock ASC LIMIT 12");
                    while (rs.next()) {
                        int stk = rs.getInt("stock");
                        publish(new Object[]{
                            rs.getString("product_name"), rs.getString("type"),
                            "₱"+rs.getInt("price"), stk, stk<10?"LOW":"OK"});
                    }
                } catch (SQLException ex) {
                    publish(new Object[]{"Could not load","—","—","—","—"});
                }
                return null;
            }
            protected void process(java.util.List<Object[]> rows) {
                for (Object[] r : rows) sm.addRow(r);
            }
        }.execute();

        return panel;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // ORDERS
    // ═════════════════════════════════════════════════════════════════════════
    @SuppressWarnings("unused")
    private JPanel createOrdersPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(bg());
        addPageTitle(panel, "New Order", isAdmin() ? "Place an order for any customer" : "Place your order");

        JComboBox<String> customerBox = new JComboBox<>();
        customerBox.setBackground(card()); customerBox.setForeground(textWarm());
        customerBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        customerBox.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(border()), "Customer",
            0, 0, new Font("Segoe UI", Font.PLAIN, 9), textMuted()));
        customerBox.setBounds(18, 76, 280, 46);
        customerBox.setToolTipText("Select the customer for this order");
        panel.add(customerBox);

        if (isAdmin()) {
            try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                ResultSet rs = st.executeQuery("SELECT id, name FROM customers ORDER BY name");
                while (rs.next()) customerBox.addItem(rs.getInt("id") + " — " + rs.getString("name"));
            } catch (SQLException ex) { customerBox.addItem("0 — Walk-in"); }
        } else {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT id FROM customers WHERE name=?")) {
                ps.setString(1, currentUser);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) customerBox.addItem(rs.getInt("id") + " — " + currentUser);
                else customerBox.addItem("0 — " + currentUser);
            } catch (SQLException ex) { customerBox.addItem("0 — " + currentUser); }
            customerBox.setEnabled(false);
        }

        String[] typeLabels = {"All", "Ice", "Hot", "Frappe"};
        Color[]  typeBgOn   = {ACCENT, new Color(70,130,200), new Color(196,80,50), new Color(100,70,170)};
        Color[]  typeBgOff  = {cardInner(), cardInner(), cardInner(), cardInner()};
        String[] typeTips   = {"Show all drinks","Filter iced drinks","Filter hot drinks","Filter frappe drinks"};

        final String[] activeType = {"All"};
        JButton[] typeBtns = new JButton[typeLabels.length];

        int txStart = 310;
        for (int ti = 0; ti < typeLabels.length; ti++) {
            JButton tb = new JButton(typeLabels[ti]);
            tb.setBounds(txStart + ti * 90, 88, 80, 26);
            tb.setFont(new Font("Segoe UI", Font.BOLD, 11));
            tb.setFocusPainted(false); tb.setBorderPainted(false);
            tb.setCursor(new Cursor(Cursor.HAND_CURSOR));
            tb.setToolTipText(typeTips[ti]);
            if (ti == 0) {
                tb.setBackground(typeBgOn[0]); tb.setForeground(new Color(20,14,8));
            } else {
                tb.setBackground(typeBgOff[ti]); tb.setForeground(textMuted());
                tb.setBorder(BorderFactory.createLineBorder(border()));
            }
            typeBtns[ti] = tb;
            panel.add(tb);
        }

        java.util.List<String>  allNames  = new java.util.ArrayList<>();
        java.util.List<Integer> allPrices = new java.util.ArrayList<>();
        java.util.List<String>  allTypes  = new java.util.ArrayList<>();

        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT product_name, price, type FROM products ORDER BY product_name");
            while (rs.next()) {
                allNames.add(rs.getString("product_name"));
                allPrices.add(rs.getInt("price"));
                String t = rs.getString("type");
                allTypes.add(t == null || t.isEmpty() ? "Hot" : t);
            }
        } catch (SQLException ex) {
            String[] fn = {"Coffee","Tea","Cappuccino","Latte","Mocha","Americano"};
            int[]    fp = {50,40,70,75,80,60};
            String[] ft = {"Hot","Hot","Hot","Ice","Frappe","Hot"};
            for (int i = 0; i < fn.length; i++) {
                allNames.add(fn[i]); allPrices.add(fp[i]); allTypes.add(ft[i]);
            }
        }

        java.util.List<String>  prodNames  = new java.util.ArrayList<>(allNames);
        java.util.List<Integer> prodPrices = new java.util.ArrayList<>(allPrices);
        java.util.List<String>  prodTypes  = new java.util.ArrayList<>(allTypes);

        String[] iconPool = {"☕","🍵","🥤","☕","☕","🥤","☕","🍵"};
        String[] catPool  = {"Espresso","Tea","Frappes","Latte","Espresso","Americano","Espresso","Matcha"};

        final int CARD_W = 130, CARD_H = 175, VISIBLE = 5;
        final int[] carouselPage = {0};
        final int[] selectedIdx  = {0};

        JPanel carouselRow = new JPanel(null);
        carouselRow.setBackground(bg());
        carouselRow.setBounds(18, 130, VISIBLE * (CARD_W + 10), CARD_H);
        panel.add(carouselRow);

        JPanel dotsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 7, 0));
        dotsPanel.setBackground(bg());
        dotsPanel.setBounds(18, 310, VISIBLE * (CARD_W + 10), 16);
        panel.add(dotsPanel);

        JButton btnPrev = makeSmallBtn("◀"); btnPrev.setBounds(18, 330, 40, 26);
        JButton btnNext = makeSmallBtn("▶"); btnNext.setBounds(62, 330, 40, 26);
        btnPrev.setToolTipText("Previous page of products");
        btnNext.setToolTipText("Next page of products");

        JLabel lblSelected = new JLabel(
            prodNames.isEmpty() ? "No products" : prodNames.get(0) + "  ·  ₱" + prodPrices.get(0));
        lblSelected.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSelected.setForeground(ACCENT);
        lblSelected.setBounds(110, 330, 500, 26);
        panel.add(btnPrev); panel.add(btnNext); panel.add(lblSelected);

        Runnable render = () -> {
            carouselRow.removeAll();
            dotsPanel.removeAll();

            int totalProducts = prodNames.size();
            int totalPages = Math.max(1, (int) Math.ceil(totalProducts / (double) VISIBLE));
            if (carouselPage[0] >= totalPages) carouselPage[0] = 0;

            int dotCount = Math.min(totalPages, 8);
            for (int d = 0; d < dotCount; d++) {
                JLabel dl = new JLabel("●");
                dl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                dl.setForeground(d == carouselPage[0] ? ACCENT : textMuted());
                dotsPanel.add(dl);
            }

            int start = carouselPage[0] * VISIBLE;
            for (int slot = 0; slot < VISIBLE; slot++) {
                int idx = start + slot;
                if (idx >= totalProducts) break;
                final int fi = idx;

                String name  = prodNames.get(idx);
                int    price = prodPrices.get(idx);
                String typeS = prodTypes.get(idx);
                String catS  = catPool[idx % catPool.length];
                String icon  = iconPool[idx % iconPool.length];

                Color typeColor;
                if ("Ice".equalsIgnoreCase(typeS))      typeColor = new Color(90,150,210);
                else if ("Hot".equalsIgnoreCase(typeS)) typeColor = new Color(196,100,60);
                else                                     typeColor = new Color(150,100,210);

                JPanel c = new JPanel(null) {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(fi == selectedIdx[0] ? (ThemeManager.isDark ? new Color(58,38,18) : new Color(255,235,200)) : card());
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                        if (fi == selectedIdx[0]) {
                            g2.setColor(ACCENT); g2.setStroke(new BasicStroke(2f));
                            g2.drawRoundRect(1, 1, getWidth()-2, getHeight()-2, 14, 14);
                        } else {
                            g2.setColor(border());
                            g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 14, 14);
                        }
                        g2.dispose();
                    }
                };
                c.setOpaque(false);
                c.setBounds(slot * (CARD_W + 10), 0, CARD_W, CARD_H);
                c.setCursor(new Cursor(Cursor.HAND_CURSOR));
                c.setToolTipText("Click to select " + name + " (₱" + price + ")");

                JLabel typeBadge = new JLabel(typeS, SwingConstants.CENTER);
                typeBadge.setFont(new Font("Segoe UI", Font.BOLD, 8));
                typeBadge.setForeground(Color.WHITE);
                typeBadge.setBackground(typeColor);
                typeBadge.setOpaque(true);
                typeBadge.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                typeBadge.setBounds(CARD_W - 54, 6, 46, 16);
                c.add(typeBadge);

                JLabel ico = new JLabel(icon, SwingConstants.CENTER);
                ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
                ico.setBounds(0, 6, CARD_W - 54, 36); c.add(ico);

                JLabel nm = new JLabel("<html><center>" + name + "</center></html>", SwingConstants.CENTER);
                nm.setFont(new Font("Georgia", Font.BOLD, 11));
                nm.setForeground(textWarm());
                nm.setBounds(4, 46, CARD_W-8, 28); c.add(nm);

                JPanel sep = new JPanel(); sep.setBackground(border());
                sep.setBounds(12, 78, CARD_W-24, 1); c.add(sep);

                JLabel cat = new JLabel(catS);
                cat.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                cat.setForeground(textMuted());
                cat.setBounds(8, 84, CARD_W-16, 13); c.add(cat);

                JLabel pr = new JLabel("₱" + price, SwingConstants.CENTER);
                pr.setFont(new Font("Segoe UI", Font.BOLD, 13));
                pr.setForeground(ACCENT);
                pr.setBounds(0, 102, CARD_W, 18); c.add(pr);

                c.addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        selectedIdx[0] = fi;
                        lblSelected.setText(prodNames.get(fi) + "  ·  ₱" + prodPrices.get(fi)
                            + "  [" + prodTypes.get(fi) + "]");
                        carouselRow.repaint();
                    }
                });
                carouselRow.add(c);
            }
            if (selectedIdx[0] >= totalProducts) selectedIdx[0] = 0;
            if (totalProducts > 0) {
                lblSelected.setText(prodNames.get(selectedIdx[0]) + "  ·  ₱"
                    + prodPrices.get(selectedIdx[0])
                    + "  [" + prodTypes.get(selectedIdx[0]) + "]");
            } else {
                lblSelected.setText("No products in this category");
            }
            carouselRow.revalidate(); carouselRow.repaint();
            dotsPanel.revalidate(); dotsPanel.repaint();
        };
        render.run();

        for (int ti = 0; ti < typeLabels.length; ti++) {
            final int tiFinal = ti;
            final String typeLabel = typeLabels[ti];
            typeBtns[ti].addActionListener(e -> {
                activeType[0] = typeLabel;
                for (int k = 0; k < typeBtns.length; k++) {
                    if (k == tiFinal) {
                        typeBtns[k].setBackground(typeBgOn[k]);
                        typeBtns[k].setForeground(new Color(20,14,8));
                        typeBtns[k].setBorderPainted(false);
                    } else {
                        typeBtns[k].setBackground(cardInner());
                        typeBtns[k].setForeground(textMuted());
                        typeBtns[k].setBorder(BorderFactory.createLineBorder(border()));
                    }
                }
                prodNames.clear(); prodPrices.clear(); prodTypes.clear();
                for (int i = 0; i < allNames.size(); i++) {
                    if ("All".equals(typeLabel) || allTypes.get(i).equalsIgnoreCase(typeLabel)) {
                        prodNames.add(allNames.get(i));
                        prodPrices.add(allPrices.get(i));
                        prodTypes.add(allTypes.get(i));
                    }
                }
                carouselPage[0] = 0; selectedIdx[0] = 0;
                render.run();
            });
        }

        btnPrev.addActionListener(e -> {
            int totalPages = Math.max(1, (int) Math.ceil(prodNames.size() / (double) VISIBLE));
            if (carouselPage[0] > 0) { carouselPage[0]--; render.run(); }
        });
        btnNext.addActionListener(e -> {
            int totalPages = Math.max(1, (int) Math.ceil(prodNames.size() / (double) VISIBLE));
            if (carouselPage[0] < totalPages-1) { carouselPage[0]++; render.run(); }
        });

        int cartY = 362;

        JLabel lblQty = new JLabel("QTY");
        lblQty.setFont(new Font("Segoe UI", Font.BOLD, 8));
        lblQty.setForeground(textMuted());
        lblQty.setBounds(18, cartY, 40, 12);
        panel.add(lblQty);

        JTextField qty = new JTextField("1");
        qty.setBounds(18, cartY + 14, 52, 28);
        qty.setBackground(cardInner()); qty.setForeground(textWarm()); qty.setCaretColor(ACCENT);
        qty.setHorizontalAlignment(SwingConstants.CENTER);
        qty.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        qty.setBorder(BorderFactory.createLineBorder(border()));
        qty.setToolTipText("Quantity to add (press Enter to add to cart)");
        panel.add(qty);

        JButton minus   = makeIconBtn("−"); minus.setBounds(74,  cartY + 14, 28, 28);
        JButton plus    = makeIconBtn("+"); plus.setBounds(106,  cartY + 14, 28, 28);
        JButton addCart = makeAccentBtn("＋ Add to Cart"); addCart.setBounds(142, cartY + 10, 160, 34);
        minus.setToolTipText("Decrease quantity");
        plus.setToolTipText("Increase quantity");
        addCart.setToolTipText("Add item to cart (Enter)");
        panel.add(minus); panel.add(plus); panel.add(addCart);

        qty.addActionListener(e -> addCart.doClick());
        cartY += 50;

        DefaultTableModel cartModel = new DefaultTableModel(
            new Object[]{"Product","Type","Qty","Unit Price","Subtotal"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable cartTable = buildTable(cartModel);
        JScrollPane scroll = buildScroll(cartTable);
        scroll.setBounds(18, cartY, 730, 95);
        panel.add(scroll);
        cartY += 104;

        JLabel total = new JLabel("Total:  ₱0");
        total.setFont(new Font("Georgia", Font.BOLD, 16));
        total.setForeground(ACCENT);
        total.setBounds(18, cartY, 300, 26);
        panel.add(total);
        cartY += 32;

        JButton placeOrder = makeAccentBtn("✔  Place Order");
        placeOrder.setBounds(18, cartY, 180, 38);
        placeOrder.setToolTipText("Confirm and submit this order");
        JButton clear = makeSmallBtn("✕  Clear Cart");
        clear.setBounds(208, cartY, 140, 38);
        clear.setToolTipText("Remove all items from cart");
        panel.add(placeOrder);
        panel.add(clear);

        final int[] totalPrice = {0};

        minus.addActionListener(e -> {
            int q = safeInt(qty.getText(), 1);
            if (q > 1) qty.setText(String.valueOf(q - 1));
        });
        plus.addActionListener(e -> qty.setText(String.valueOf(safeInt(qty.getText(), 1) + 1)));

        addCart.addActionListener(e -> {
            if (prodNames.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "No products available in this category.",
                    "Nothing to Add", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            int idx = selectedIdx[0];
            if (idx >= prodNames.size()) idx = 0;
            String pName    = prodNames.get(idx);
            int    price    = prodPrices.get(idx);
            String pType    = prodTypes.get(idx);
            int    quantity = safeInt(qty.getText(), 1);
            if (quantity <= 0) {
                qty.setBorder(BorderFactory.createLineBorder(INVALID_BORDER, 2));
                JOptionPane.showMessageDialog(panel, "Please enter a valid quantity (1 or more).",
                    "Invalid Quantity", JOptionPane.WARNING_MESSAGE);
                qty.setText("1");
                qty.requestFocusInWindow();
                return;
            }
            qty.setBorder(BorderFactory.createLineBorder(border()));
            cartModel.addRow(new Object[]{pName, pType, quantity, "₱"+price, "₱"+(price*quantity)});
            totalPrice[0] += price * quantity;
            total.setText("Total:  ₱" + totalPrice[0]);
        });

        placeOrder.addActionListener(e -> {
            if (cartModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(panel, "Your cart is empty. Add at least one item first.",
                    "Empty Cart", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String custEntry = (String) customerBox.getSelectedItem();
            int customerId = 0;
            if (custEntry != null && custEntry.contains(" — ")) {
                try { customerId = Integer.parseInt(custEntry.split(" — ")[0].trim()); }
                catch (NumberFormatException ignored) {}
            }
            placeOrder.setEnabled(false);
            placeOrder.setText("Processing…");
            final int finalCustomerId = customerId;
            new SwingWorker<String, Void>() {
                int orderId = -1;
                protected String doInBackground() {
                    try (Connection conn = getConnection()) {
                        conn.setAutoCommit(false);
                        PreparedStatement ps = finalCustomerId > 0
                            ? conn.prepareStatement("INSERT INTO orders (customer_id, total_amount) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)
                            : conn.prepareStatement("INSERT INTO orders (total_amount) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
                        if (finalCustomerId > 0) { ps.setInt(1, finalCustomerId); ps.setInt(2, totalPrice[0]); }
                        else ps.setInt(1, totalPrice[0]);
                        ps.executeUpdate();
                        ResultSet gk = ps.getGeneratedKeys();
                        if (gk.next()) orderId = gk.getInt(1);
                        StringBuilder receipt = buildReceiptHeader(orderId);
                        try (PreparedStatement pd = conn.prepareStatement(
                                 "INSERT INTO order_details (order_id, product_name, quantity, total_price) VALUES (?,?,?,?)");
                             PreparedStatement pu = conn.prepareStatement(
                                 "UPDATE products SET stock = stock - ? WHERE product_name = ?")) {
                            for (int i = 0; i < cartModel.getRowCount(); i++) {
                                String pn = cartModel.getValueAt(i, 0).toString();
                                int    q  = safeInt(cartModel.getValueAt(i, 2).toString(), 1);
                                int    ip = safeInt(cartModel.getValueAt(i, 4).toString().replace("₱",""), 0);
                                pd.setInt(1, orderId); pd.setString(2, pn); pd.setInt(3, q); pd.setInt(4, ip);
                                pd.addBatch();
                                pu.setInt(1, q); pu.setString(2, pn);
                                pu.addBatch();
                                receipt.append(String.format("%-20s %-5d ₱%-8d\n", pn, q, ip));
                            }
                            pd.executeBatch(); pu.executeBatch();
                        }
                        conn.commit();
                        receipt.append(buildReceiptFooter(totalPrice[0]));
                        return receipt.toString();
                    } catch (SQLException ex) {
                        return "ERROR:" + friendlyDbError(ex.getMessage());
                    }
                }
                protected void done() {
                    placeOrder.setEnabled(true);
                    placeOrder.setText("✔  Place Order");
                    try {
                        String result = get();
                        if (result.startsWith("ERROR:")) {
                            JOptionPane.showMessageDialog(panel,
                                "Could not place order. " + result.substring(6),
                                "Order Failed", JOptionPane.ERROR_MESSAGE);
                        } else {
                            showReceiptDialog(result);
                            cartModel.setRowCount(0); totalPrice[0] = 0; total.setText("Total:  ₱0");
                        }
                    } catch (Exception ex) { ex.printStackTrace(); }
                }
            }.execute();
        });

        clear.addActionListener(e -> {
            if (cartModel.getRowCount() == 0) return;
            int confirm = JOptionPane.showConfirmDialog(panel,
                "Remove all " + cartModel.getRowCount() + " item(s) from the cart?",
                "Clear Cart", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                cartModel.setRowCount(0); totalPrice[0] = 0; qty.setText("1"); total.setText("Total:  ₱0");
            }
        });

        return panel;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // PRODUCTS (admin)
    // ═════════════════════════════════════════════════════════════════════════
    @SuppressWarnings("deprecation")
    private JPanel createProductsPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(bg());
        addPageTitle(panel, "Products", "Manage menu items and inventory");

        JTextField fName  = styledTF("Product Name", 18,  76, 200, 44);
        JTextField fPrice = styledTF("Price (₱)",    228, 76, 130, 44);
        JTextField fStock = styledTF("Stock",         368, 76, 110, 44);
        fName.setToolTipText("Product display name (required)");
        fPrice.setToolTipText("Selling price in Philippine Peso");
        fStock.setToolTipText("Current inventory quantity");
        panel.add(fName); panel.add(fPrice); panel.add(fStock);

        fName.setNextFocusableComponent(fPrice);
        fPrice.setNextFocusableComponent(fStock);

        panel.addAncestorListener(new javax.swing.event.AncestorListener() {
            public void ancestorAdded(javax.swing.event.AncestorEvent e) {
                SwingUtilities.invokeLater(() -> fName.requestFocusInWindow());
            }
            public void ancestorRemoved(javax.swing.event.AncestorEvent e) {}
            public void ancestorMoved(javax.swing.event.AncestorEvent e) {}
        });

        JLabel typeLabel = new JLabel("TYPE");
        typeLabel.setFont(new Font("Segoe UI", Font.BOLD, 8));
        typeLabel.setForeground(textMuted());
        typeLabel.setBounds(488, 78, 60, 11);
        panel.add(typeLabel);

        JComboBox<String> typeBox = new JComboBox<>(new String[]{"Hot","Ice","Frappe"});
        typeBox.setBackground(cardInner()); typeBox.setForeground(textWarm());
        typeBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        typeBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(border()),
            BorderFactory.createEmptyBorder(2,8,2,8)));
        typeBox.setBounds(488, 92, 110, 28);
        typeBox.setToolTipText("Drink serving type");
        panel.add(typeBox);

        JTextField searchProd = new JTextField();
        searchProd.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(border()),
                "🔍 Search products", 0, 0,
                new Font("Segoe UI", Font.PLAIN, 9), textMuted()),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        searchProd.setBackground(cardInner());
        searchProd.setForeground(textWarm());
        searchProd.setCaretColor(ACCENT);
        searchProd.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        searchProd.setBounds(618, 76, 150, 44);
        searchProd.setToolTipText("Filter products by name or type");
        panel.add(searchProd);

        DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Product","Type","Price","Stock","Status"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = buildTable(model);

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        searchProd.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { filterProd(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { filterProd(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterProd(); }
            void filterProd() {
                String txt = searchProd.getText().trim();
                sorter.setRowFilter(txt.isEmpty() ? null : RowFilter.regexFilter("(?i)" + txt));
            }
        });

        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t,v,sel,focus,row,col);
                String s = v == null ? "" : v.toString();
                setForeground(s.equals("LOW STOCK") ? DANGER : SUCCESS);
                setBackground(sel ? selBg() : (row%2==0 ? card() : rowAlt()));
                setHorizontalAlignment(CENTER);
                return c;
            }
        });
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t,v,sel,focus,row,col);
                String s = v == null ? "" : v.toString();
                if ("Ice".equalsIgnoreCase(s))         setForeground(new Color(90,150,210));
                else if ("Hot".equalsIgnoreCase(s))    setForeground(new Color(196,100,60));
                else if ("Frappe".equalsIgnoreCase(s)) setForeground(new Color(150,100,210));
                else                                    setForeground(textMuted());
                setBackground(sel ? selBg() : (row%2==0 ? card() : rowAlt()));
                setHorizontalAlignment(CENTER);
                return c;
            }
        });

        JScrollPane scroll = buildScroll(table);
        scroll.setBounds(18, 132, 730, 250);
        panel.add(scroll);

        JButton btnAdd    = makeAccentBtn("Add");    btnAdd.setBounds(18,  394, 120, 36);
        JButton btnUpdate = makeAccentBtn("Update"); btnUpdate.setBounds(148, 394, 120, 36);
        JButton btnDelete = makeSmallBtn("Delete");  btnDelete.setBounds(278, 394, 120, 36);
        JButton btnClear  = makeSmallBtn("Clear");   btnClear.setBounds(408, 394, 120, 36);

        btnAdd.setToolTipText("Add this product to the menu (Alt+A)");
        btnUpdate.setToolTipText("Update the selected product (Alt+U)");
        btnDelete.setToolTipText("Delete the selected product (Alt+D)");
        btnClear.setToolTipText("Clear all input fields (Alt+C)");
        btnAdd.setMnemonic(KeyEvent.VK_A);
        btnUpdate.setMnemonic(KeyEvent.VK_U);
        btnDelete.setMnemonic(KeyEvent.VK_D);
        btnClear.setMnemonic(KeyEvent.VK_C);

        panel.add(btnAdd); panel.add(btnUpdate); panel.add(btnDelete); panel.add(btnClear);

        try (Connection conn = getConnection(); Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT product_name, type, price, stock FROM products ORDER BY product_name")) {
            while (rs.next()) {
                int stk = rs.getInt("stock");
                model.addRow(new Object[]{
                    rs.getString("product_name"), rs.getString("type"),
                    "₱"+rs.getInt("price"), stk, stk<10?"LOW STOCK":"In Stock"});
            }
        } catch (SQLException ex) { System.err.println("Products load: " + ex.getMessage()); }

        table.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) return;
                int modelRow = table.convertRowIndexToModel(row);
                fName.setText(model.getValueAt(modelRow, 0).toString());
                String t = model.getValueAt(modelRow, 1).toString();
                typeBox.setSelectedItem(t);
                fPrice.setText(model.getValueAt(modelRow, 2).toString().replace("₱",""));
                fStock.setText(model.getValueAt(modelRow, 3).toString());
                fName.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createTitledBorder(BorderFactory.createLineBorder(border()),
                        "Product Name", 0, 0, new Font("Segoe UI", Font.PLAIN, 9), textMuted()),
                    BorderFactory.createEmptyBorder(2, 8, 2, 8)));
            }
        });

        btnAdd.addActionListener(e -> {
            String n = fName.getText().trim();
            if (n.isEmpty()) {
                fName.setBorder(BorderFactory.createLineBorder(INVALID_BORDER, 2));
                JOptionPane.showMessageDialog(panel, "Product name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                fName.requestFocusInWindow(); return;
            }
            int vp, vs;
            try { vp = Integer.parseInt(fPrice.getText().trim()); }
            catch (NumberFormatException ex) {
                fPrice.setBorder(BorderFactory.createLineBorder(INVALID_BORDER, 2));
                JOptionPane.showMessageDialog(panel, "Price must be a whole number (e.g. 75).", "Validation", JOptionPane.WARNING_MESSAGE);
                fPrice.requestFocusInWindow(); return;
            }
            try { vs = Integer.parseInt(fStock.getText().trim()); }
            catch (NumberFormatException ex) {
                fStock.setBorder(BorderFactory.createLineBorder(INVALID_BORDER, 2));
                JOptionPane.showMessageDialog(panel, "Stock must be a whole number (e.g. 50).", "Validation", JOptionPane.WARNING_MESSAGE);
                fStock.requestFocusInWindow(); return;
            }
            String vt = typeBox.getSelectedItem().toString();
            if (!authenticateAction()) return;
            btnAdd.setEnabled(false);
            new SwingWorker<Boolean, Void>() {
                protected Boolean doInBackground() {
                    try (Connection conn = getConnection();
                         PreparedStatement ps = conn.prepareStatement(
                             "INSERT INTO products (product_name, price, stock, type) VALUES (?,?,?,?)")) {
                        ps.setString(1,n); ps.setInt(2,vp); ps.setInt(3,vs); ps.setString(4,vt);
                        ps.executeUpdate(); return true;
                    } catch (SQLException ex) {
                        SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(panel,
                                "Could not add product. " + friendlyDbError(ex.getMessage()),
                                "Add Failed", JOptionPane.ERROR_MESSAGE));
                        return false;
                    }
                }
                protected void done() {
                    btnAdd.setEnabled(true);
                    try {
                        if (get()) {
                            model.addRow(new Object[]{n, vt, "₱"+vp, vs, vs<10?"LOW STOCK":"In Stock"});
                            fName.setText(""); fPrice.setText(""); fStock.setText(""); typeBox.setSelectedIndex(0);
                        }
                    } catch (Exception ex) { ex.printStackTrace(); }
                }
            }.execute();
        });

        btnUpdate.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a product from the table first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE); return;
            }
            String n = fName.getText().trim(); int vp, vs;
            try { vp = Integer.parseInt(fPrice.getText().trim());
                  vs = Integer.parseInt(fStock.getText().trim()); }
            catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(panel, "Price and Stock must be whole numbers.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String vt = typeBox.getSelectedItem().toString();
            if (!authenticateAction()) return;
            int modelRow = table.convertRowIndexToModel(row);
            String old = model.getValueAt(modelRow, 0).toString();
            btnUpdate.setEnabled(false);
            new SwingWorker<Boolean, Void>() {
                protected Boolean doInBackground() {
                    try (Connection conn = getConnection();
                         PreparedStatement ps = conn.prepareStatement(
                             "UPDATE products SET product_name=?, price=?, stock=?, type=? WHERE product_name=?")) {
                        ps.setString(1,n); ps.setInt(2,vp); ps.setInt(3,vs);
                        ps.setString(4,vt); ps.setString(5,old);
                        ps.executeUpdate(); return true;
                    } catch (SQLException ex) {
                        SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(panel,
                                "Could not update product. " + friendlyDbError(ex.getMessage()),
                                "Update Failed", JOptionPane.ERROR_MESSAGE));
                        return false;
                    }
                }
                protected void done() {
                    btnUpdate.setEnabled(true);
                    try {
                        if (get()) {
                            model.setValueAt(n, modelRow, 0); model.setValueAt(vt, modelRow, 1);
                            model.setValueAt("₱"+vp, modelRow, 2); model.setValueAt(vs, modelRow, 3);
                            model.setValueAt(vs<10?"LOW STOCK":"In Stock", modelRow, 4);
                        }
                    } catch (Exception ex) { ex.printStackTrace(); }
                }
            }.execute();
        });

        btnDelete.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(panel, "Please select a product from the table first.",
                    "No Selection", JOptionPane.INFORMATION_MESSAGE); return;
            }
            int modelRow = table.convertRowIndexToModel(row);
            String nameKey = model.getValueAt(modelRow, 0).toString();
            int confirm = JOptionPane.showConfirmDialog(panel,
                "Permanently delete \"" + nameKey + "\" from the menu?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
            if (!authenticateAction()) return;
            btnDelete.setEnabled(false);
            new SwingWorker<Boolean, Void>() {
                protected Boolean doInBackground() {
                    try (Connection conn = getConnection();
                         PreparedStatement ps = conn.prepareStatement("DELETE FROM products WHERE product_name=?")) {
                        ps.setString(1, nameKey); ps.executeUpdate(); return true;
                    } catch (SQLException ex) {
                        SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(panel,
                                "Could not delete product. " + friendlyDbError(ex.getMessage()),
                                "Delete Failed", JOptionPane.ERROR_MESSAGE));
                        return false;
                    }
                }
                protected void done() {
                    btnDelete.setEnabled(true);
                    try {
                        if (get()) {
                            model.removeRow(modelRow);
                            fName.setText(""); fPrice.setText(""); fStock.setText("");
                        }
                    } catch (Exception ex) { ex.printStackTrace(); }
                }
            }.execute();
        });

        btnClear.addActionListener(e -> {
            fName.setText(""); fPrice.setText(""); fStock.setText("");
            typeBox.setSelectedIndex(0); table.clearSelection();
            searchProd.setText("");
            fName.requestFocusInWindow();
        });
        return panel;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // REPORTS (admin)
    // ═════════════════════════════════════════════════════════════════════════
    JPanel createReportsPanel() {
        JPanel panel = new JPanel(null);
        panel.setBackground(bg());
        addPageTitle(panel, "Reports", "Sales analytics and export");

        JTextField txtStart = styledTF("Start Date (YYYY-MM-DD)", 18,  76, 180, 44);
        JTextField txtEnd   = styledTF("End Date (YYYY-MM-DD)",  208, 76, 180, 44);
        txtStart.setText("2026-01-01"); txtEnd.setText("2026-12-31");
        txtStart.setToolTipText("Enter start date in YYYY-MM-DD format");
        txtEnd.setToolTipText("Enter end date in YYYY-MM-DD format");
        panel.add(txtStart); panel.add(txtEnd);

        JComboBox<String> typeBox = new JComboBox<>(
            new String[]{"Daily Sales","Monthly Sales","Product Sales"});
        typeBox.setBackground(card()); typeBox.setForeground(textWarm());
        typeBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        typeBox.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(border()), "Report Type",
            0, 0, new Font("Segoe UI", Font.PLAIN, 9), textMuted()));
        typeBox.setBounds(398, 76, 200, 44);
        typeBox.setToolTipText("Choose the type of report to generate");
        panel.add(typeBox);

        DefaultTableModel rm = new DefaultTableModel(
            new Object[]{"Period / Date","Details","Qty Sold","Subtotal (₱)"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable rt = buildTable(rm);
        rt.setRowSorter(new TableRowSorter<>(rm));
        JScrollPane rs2 = buildScroll(rt);
        rs2.setBounds(18, 134, 730, 220);
        panel.add(rs2);

        JLabel lblTotal = new JLabel("Total Revenue:  ₱0");
        lblTotal.setFont(new Font("Georgia", Font.BOLD, 15));
        lblTotal.setForeground(ACCENT);
        lblTotal.setBounds(18, 364, 400, 26);
        panel.add(lblTotal);

        JButton btnGenerate = makeAccentBtn("Generate"); btnGenerate.setBounds(18,  400, 130, 36);
        JButton btnExport   = makeAccentBtn("Export");   btnExport.setBounds(158,  400, 110, 36);
        JButton btnPrint    = makeSmallBtn("Print");     btnPrint.setBounds(278,  400, 100, 36);
        btnGenerate.setToolTipText("Generate report for the selected date range");
        btnExport.setToolTipText("Export report to file (requires admin password)");
        btnPrint.setToolTipText("Print the current report table");
        panel.add(btnGenerate); panel.add(btnExport); panel.add(btnPrint);

        btnGenerate.addActionListener(e -> {
            String start = txtStart.getText().trim();
            String end   = txtEnd.getText().trim();
            if (!start.matches("\\d{4}-\\d{2}-\\d{2}") || !end.matches("\\d{4}-\\d{2}-\\d{2}")) {
                txtStart.setBorder(BorderFactory.createLineBorder(INVALID_BORDER, 2));
                JOptionPane.showMessageDialog(panel,
                    "Please enter dates in YYYY-MM-DD format (e.g. 2026-01-01).",
                    "Invalid Date", JOptionPane.WARNING_MESSAGE);
                return;
            }
            txtStart.setBorder(BorderFactory.createLineBorder(border()));
            String type = (String) typeBox.getSelectedItem();
            rm.setRowCount(0);
            btnGenerate.setEnabled(false);
            btnGenerate.setText("Loading…");
            new SwingWorker<Void, Object[]>() {
                int sum = 0;
                protected Void doInBackground() throws Exception {
                    try (Connection conn = getConnection()) {
                        ResultSet rs;
                        if ("Daily Sales".equals(type)) {
                            PreparedStatement ps = conn.prepareStatement(
                                "SELECT DATE(order_date) AS period, COUNT(*) AS cnt, " +
                                "COALESCE(SUM(total_amount),0) AS total FROM orders " +
                                "WHERE DATE(order_date) BETWEEN ? AND ? " +
                                "GROUP BY DATE(order_date) ORDER BY period DESC");
                            ps.setString(1, start); ps.setString(2, end);
                            rs = ps.executeQuery();
                            while (rs.next()) {
                                publish(new Object[]{rs.getString("period"), "Daily Orders", rs.getInt("cnt"), rs.getInt("total")});
                                sum += rs.getInt("total");
                            }
                        } else if ("Monthly Sales".equals(type)) {
                            PreparedStatement ps = conn.prepareStatement(
                                "SELECT DATE_FORMAT(order_date,'%Y-%m') AS period, " +
                                "COUNT(*) AS cnt, COALESCE(SUM(total_amount),0) AS total FROM orders " +
                                "WHERE DATE(order_date) BETWEEN ? AND ? " +
                                "GROUP BY DATE_FORMAT(order_date,'%Y-%m') ORDER BY period DESC");
                            ps.setString(1, start); ps.setString(2, end);
                            rs = ps.executeQuery();
                            while (rs.next()) {
                                publish(new Object[]{rs.getString("period"), "Monthly Gross", rs.getInt("cnt"), rs.getInt("total")});
                                sum += rs.getInt("total");
                            }
                        } else {
                            PreparedStatement ps = conn.prepareStatement(
                                "SELECT od.product_name, COALESCE(SUM(od.quantity),0) AS qty, " +
                                "COALESCE(SUM(od.total_price),0) AS total FROM order_details od " +
                                "JOIN orders o ON od.order_id=o.id " +
                                "WHERE DATE(o.order_date) BETWEEN ? AND ? " +
                                "GROUP BY od.product_name ORDER BY total DESC");
                            ps.setString(1, start); ps.setString(2, end);
                            rs = ps.executeQuery();
                            while (rs.next()) {
                                publish(new Object[]{start+" to "+end, rs.getString("product_name"), rs.getInt("qty"), rs.getInt("total")});
                                sum += rs.getInt("total");
                            }
                        }
                    } catch (SQLException ex) {
                        SwingUtilities.invokeLater(() ->
                            JOptionPane.showMessageDialog(panel,
                                "Could not generate report. " + friendlyDbError(ex.getMessage()),
                                "Report Error", JOptionPane.ERROR_MESSAGE));
                    }
                    return null;
                }
                protected void process(java.util.List<Object[]> rows) {
                    for (Object[] r : rows) rm.addRow(r);
                }
                protected void done() {
                    btnGenerate.setEnabled(true);
                    btnGenerate.setText("Generate");
                    lblTotal.setText("Total Revenue:  ₱" + sum);
                }
            }.execute();
        });

        btnExport.addActionListener(e -> {
            if (!authenticateAction()) return;
            String[] fmts = {"CSV","PDF","DOC"};
            String sel = (String) JOptionPane.showInputDialog(panel, "Select export format:", "Export",
                JOptionPane.QUESTION_MESSAGE, null, fmts, fmts[0]);
            if (sel != null) JOptionPane.showMessageDialog(panel, "Exported as " + sel + ".");
        });
        btnPrint.addActionListener(e -> { try { rt.print(); } catch (Exception ex) { ex.printStackTrace(); } });
        return panel;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // CALENDAR
    // ═════════════════════════════════════════════════════════════════════════
    private JPanel createCalendarPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(bg());
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        currentCal = new GregorianCalendar();

        JPanel navPanel = new JPanel(new BorderLayout());
        navPanel.setBackground(bg());
        JButton btnPrev = makeAccentBtn("◀  Prev");
        JButton btnNext = makeAccentBtn("Next  ▶");
        btnPrev.setToolTipText("Go to previous month");
        btnNext.setToolTipText("Go to next month");
        lblMonthYear = new JLabel("", SwingConstants.CENTER);
        lblMonthYear.setFont(new Font("Georgia", Font.BOLD, 20));
        lblMonthYear.setForeground(textWarm());
        navPanel.add(btnPrev, BorderLayout.WEST);
        navPanel.add(lblMonthYear, BorderLayout.CENTER);
        navPanel.add(btnNext, BorderLayout.EAST);

        calendarGrid = new JPanel(new GridLayout(0, 7, 6, 6));
        calendarGrid.setBackground(bg());

        JPanel setDatePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        setDatePanel.setBackground(bg());
        String[] months = {"January","February","March","April","May","June",
                           "July","August","September","October","November","December"};
        calMonthBox = new JComboBox<>(months);
        calMonthBox.setSelectedIndex(currentCal.get(Calendar.MONTH));
        calMonthBox.setBackground(card()); calMonthBox.setForeground(textWarm());
        calMonthBox.setToolTipText("Jump to a specific month");

        calYearField = new JTextField(String.valueOf(currentCal.get(Calendar.YEAR)), 5);
        calYearField.setBackground(card()); calYearField.setForeground(textWarm());
        calYearField.setCaretColor(ACCENT);
        calYearField.setBorder(BorderFactory.createLineBorder(border()));
        calYearField.setToolTipText("Enter a year (1900–2200) and press Go or Enter");

        JButton btnSet = makeAccentBtn("Go");
        btnSet.setToolTipText("Jump to the selected month and year");
        JLabel mLabel = new JLabel("Month:"); mLabel.setForeground(textMuted());
        JLabel yLabel = new JLabel("Year:");  yLabel.setForeground(textMuted());
        setDatePanel.add(mLabel); setDatePanel.add(calMonthBox);
        setDatePanel.add(yLabel); setDatePanel.add(calYearField); setDatePanel.add(btnSet);

        btnPrev.addActionListener(e -> { currentCal.add(Calendar.MONTH, -1); refreshCalendar(); });
        btnNext.addActionListener(e -> { currentCal.add(Calendar.MONTH,  1); refreshCalendar(); });
        btnSet.addActionListener(e -> {
            try {
                int y = Integer.parseInt(calYearField.getText().trim());
                if (y < 1900 || y > 2200) {
                    JOptionPane.showMessageDialog(this,
                        "Please enter a year between 1900 and 2200.",
                        "Invalid Year", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                currentCal.set(Calendar.YEAR, y);
                currentCal.set(Calendar.MONTH, calMonthBox.getSelectedIndex());
                currentCal.set(Calendar.DAY_OF_MONTH, 1);
                refreshCalendar();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this,
                    "Please enter a valid 4-digit year (e.g. 2026).",
                    "Invalid Year", JOptionPane.WARNING_MESSAGE);
            }
        });
        calYearField.addActionListener(e -> btnSet.doClick());

        panel.add(navPanel,     BorderLayout.NORTH);
        panel.add(calendarGrid, BorderLayout.CENTER);
        panel.add(setDatePanel, BorderLayout.SOUTH);
        refreshCalendar();
        return panel;
    }

    private void refreshCalendar() {
        calendarGrid.removeAll();
        String[] cols = {"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
        for (String c : cols) {
            JLabel l = new JLabel(c, SwingConstants.CENTER);
            l.setFont(new Font("Segoe UI", Font.BOLD, 10));
            l.setForeground(textMuted());
            calendarGrid.add(l);
        }
        lblMonthYear.setText(new SimpleDateFormat("MMMM yyyy").format(currentCal.getTime()));
        calMonthBox.setSelectedIndex(currentCal.get(Calendar.MONTH));
        calYearField.setText(String.valueOf(currentCal.get(Calendar.YEAR)));

        Calendar cal = (Calendar) currentCal.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int startDay = cal.get(Calendar.DAY_OF_WEEK);
        int maxDay   = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 1; i < startDay; i++) calendarGrid.add(new JLabel(""));

        Calendar today = Calendar.getInstance();
        for (int day = 1; day <= maxDay; day++) {
            boolean isToday = day == today.get(Calendar.DAY_OF_MONTH)
                && currentCal.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                && currentCal.get(Calendar.YEAR)  == today.get(Calendar.YEAR);
            JButton btn = new JButton(String.valueOf(day));
            btn.setFocusPainted(false);
            btn.setFont(new Font("Segoe UI", isToday ? Font.BOLD : Font.PLAIN, 12));
            btn.setToolTipText(new SimpleDateFormat("EEEE, MMMM d, yyyy").format(cal.getTime()));
            cal.add(Calendar.DAY_OF_MONTH, 1);
            if (isToday) {
                btn.setBackground(ACCENT); btn.setForeground(new Color(20,14,8));
                btn.setBorderPainted(false);
            } else {
                btn.setBackground(card()); btn.setForeground(textWarm());
                btn.setBorder(BorderFactory.createLineBorder(border(), 1));
            }
            calendarGrid.add(btn);
        }
        calendarGrid.revalidate(); calendarGrid.repaint();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // RECEIPT
    // ═════════════════════════════════════════════════════════════════════════
    private StringBuilder buildReceiptHeader(int orderId) {
        StringBuilder sb = new StringBuilder();
        sb.append("════════════════════════════════════════\n");
        sb.append("          THE COZY GROUND               \n");
        sb.append("════════════════════════════════════════\n");
        sb.append("Order #: ").append(orderId < 0 ? "N/A" : orderId).append("\n");
        sb.append("Date:    ").append(
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())).append("\n");
        sb.append("Cashier: ").append(currentUser).append("\n");
        sb.append("────────────────────────────────────────\n");
        sb.append(String.format("%-20s %-5s %-10s\n", "Item", "Qty", "Total"));
        sb.append("────────────────────────────────────────\n");
        return sb;
    }

    private String buildReceiptFooter(int grandTotal) {
        return "────────────────────────────────────────\n" +
               String.format("%-26s ₱%-10d\n", "GRAND TOTAL:", grandTotal) +
               "════════════════════════════════════════\n" +
               "      Thank you for visiting!           \n" +
               "════════════════════════════════════════\n";
    }

    private void showReceiptDialog(String text) {
        JTextArea ta = new JTextArea(text);
        ta.setFont(new Font("Courier New", Font.PLAIN, 12));
        ta.setBackground(card()); ta.setForeground(textWarm()); ta.setEditable(false);
        JScrollPane sp = new JScrollPane(ta);
        sp.setPreferredSize(new Dimension(380, 420));
        JOptionPane.showMessageDialog(null, sp, "Receipt — Order Placed", JOptionPane.INFORMATION_MESSAGE);
        int doPrint = JOptionPane.showConfirmDialog(null, "Would you like to print this receipt?",
            "Print Receipt", JOptionPane.YES_NO_OPTION);
        if (doPrint == JOptionPane.YES_OPTION) {
            try { ta.print(); }
            catch (java.awt.print.PrinterException ex) {
                JOptionPane.showMessageDialog(null,
                    "Could not print. Please check your printer connection.",
                    "Printer Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // HELPERS
    // ═════════════════════════════════════════════════════════════════════════
    private void addPageTitle(JPanel panel, String title, String subtitle) {
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Georgia", Font.BOLD, 24));
        lbl.setForeground(textWarm());
        lbl.setBounds(18, 14, 500, 32); panel.add(lbl);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sub.setForeground(textMuted());
        sub.setBounds(18, 46, 700, 16); panel.add(sub);
    }

    private void addCardHeader(JPanel card, String title, int x, int y, int w) {
        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 9));
        lbl.setForeground(ThemeManager.isDark ? new Color(110, 88, 65) : new Color(140, 100, 60));
        lbl.setBounds(x+14, y, w-28, 14); card.add(lbl);
        JPanel line = new JPanel(); line.setBackground(border());
        line.setBounds(x+14, y+16, w-28, 1); card.add(line);
    }

    private JPanel roundCard(int x, int y, int w, int h) {
        JPanel card = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ThemeManager.card());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(ThemeManager.border());
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 12, 12);
                g2.dispose();
            }
        };
        card.setOpaque(false); card.setBounds(x, y, w, h);
        return card;
    }

    JTable buildTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (!isRowSelected(row)) c.setBackground(row%2==0 ? card() : rowAlt());
                return c;
            }
        };
        table.setBackground(card());
        table.setForeground(textWarm());
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setGridColor(border());
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(selBg());
        table.setSelectionForeground(ACCENT);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(ThemeManager.isDark ? new Color(16, 12, 9) : new Color(220, 210, 195));
        header.setForeground(ThemeManager.isDark ? new Color(160, 130, 95) : new Color(100, 70, 40));
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, border()));
        header.setReorderingAllowed(false);
        header.setToolTipText("Click any column header to sort");

        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < model.getColumnCount(); i++)
            table.getColumnModel().getColumn(i).setCellRenderer(center);
        return table;
    }

    JScrollPane buildScroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(border(), 1));
        sp.getViewport().setBackground(card());
        sp.setBackground(card());
        sp.getVerticalScrollBar().setBackground(cardInner());
        sp.getHorizontalScrollBar().setBackground(cardInner());
        return sp;
    }

    JTextField styledTF(String title, int x, int y, int w, int h) {
        JTextField tf = new JTextField();
        tf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(BorderFactory.createLineBorder(border()),
                title, 0, 0, new Font("Segoe UI", Font.PLAIN, 9), textMuted()),
            BorderFactory.createEmptyBorder(2, 8, 2, 8)));
        tf.setBackground(card()); tf.setForeground(textWarm()); tf.setCaretColor(ACCENT);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tf.setBounds(x, y, w, h);
        return tf;
    }

    JButton makeAccentBtn(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(ACCENT); btn.setForeground(new Color(20, 14, 8));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false); btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    JButton makeSmallBtn(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(cardInner()); btn.setForeground(textMuted());
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btn.setBorder(BorderFactory.createLineBorder(border()));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton makeIconBtn(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(cardInner()); btn.setForeground(textWarm());
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(BorderFactory.createLineBorder(border()));
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    int safeInt(String s, int def) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return def; }
    }

    private void startClock() {
        new javax.swing.Timer(1000, e ->
            lblDateTime.setText(
                new SimpleDateFormat("yyyy-MM-dd   HH:mm:ss").format(new java.util.Date()))
        ).start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Parent("Admin", "admin").setVisible(true));
    }

    public void navigateTo(String string) {
        // TODO Auto-generated method stub
    }
}