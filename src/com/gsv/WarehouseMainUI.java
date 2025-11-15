package com.gsv;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
public class WarehouseMainUI extends JFrame {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/warehousing?serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";
    private String currentUserRole = null;
    private String currentCompanyName = null;
    private JPanel mainContentPanel;
    private CardLayout mainLayout;
    public JPanel warehouseCards;
    public CardLayout warehouseCardLayout;
    public JPanel companyCards;
    public CardLayout companyCardLayout;
    public DefaultTableModel warehouseListModel;
    public DefaultTableModel warehousePendingModel;
    public DefaultTableModel companyOrdersModel;
    public DefaultTableModel historyModel;
    public DefaultTableModel statusModel;
    public JPanel orderStatusCompanyButtonsContainer;
    private JTable companyCurrentOrderTable;
    public WarehouseMainUI() {
        setTitle("Warehouse Inventory & Order Tracking System");
        setSize(800, 500); 
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);       
        mainLayout = new CardLayout();
        mainContentPanel = new JPanel(mainLayout);
        try {
            createTablesIfNotExist();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "DB init error: " + e.getMessage());
            e.printStackTrace();
        }
        mainContentPanel.add(createWelcomePanel(), "WELCOME");

        add(mainContentPanel);
        setVisible(true);
        mainLayout.show(mainContentPanel, "WELCOME");
    } private JPanel createWelcomePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(new Color(240, 248, 255));      
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.gridwidth = 2;
        gbc.gridx = 0;
        gbc.gridy = 0;
        JLabel title = new JLabel("Warehouse Inventory & Order Tracking System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(new Color(2, 60, 110));
        p.add(title, gbc);
        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.gridx = 0;      
        JButton managerLoginBtn = createAuthButton("Warehouse Manager Login", new Color(0, 102, 204));
        managerLoginBtn.addActionListener(e -> showManagerLoginDialog()); 
        p.add(managerLoginBtn, gbc);
        gbc.gridx = 1;       
        JButton companyLoginBtn = createAuthButton("Company Login", new Color(0, 140, 80));
        companyLoginBtn.addActionListener(e -> showCompanyAuthPanel());
        p.add(companyLoginBtn, gbc);
        return p;
    }   
    private JButton createAuthButton(String text, Color background) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 16));
        b.setBackground(background);
        b.setForeground(Color.WHITE);
        b.setPreferredSize(new Dimension(250, 50));
        return b;
    }
    private void showManagerLoginDialog() {
        int res = JOptionPane.showConfirmDialog(this, "Proceed to Manager Dashboard?", "Manager Access", JOptionPane.YES_NO_OPTION);
        if (res == JOptionPane.YES_OPTION) {
            currentUserRole = "MANAGER";
            showMainDashboard();
        }
    }
    private void showCompanyAuthPanel() {
        JPanel authPanel = new JPanel(new GridBagLayout());
        authPanel.setBackground(new Color(232, 245, 233));   
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);      
        JButton signUpBtn = createAuthButton("Sign Up New Company", new Color(0, 140, 80));
        signUpBtn.addActionListener(e -> showCompanySignupDialog());
        gbc.gridy = 0;
        authPanel.add(signUpBtn, gbc);       
        JButton loginBtn = createAuthButton("Login (Enter Company Name)", new Color(0, 102, 204));
        loginBtn.addActionListener(e -> showCompanyLoginDialog());
        gbc.gridy = 1;
        authPanel.add(loginBtn, gbc);     
        mainContentPanel.add(authPanel, "COMPANY_AUTH");
        mainLayout.show(mainContentPanel, "COMPANY_AUTH");
        this.setSize(500, 350);
        this.setLocationRelativeTo(null);
    }  
    private void showCompanySignupDialog() {
        JTextField companyNameField = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(1, 2, 10, 10));
        form.add(new JLabel("New Company Name:")); form.add(companyNameField);
        int res = JOptionPane.showConfirmDialog(this, form, "Company Sign Up", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String companyName = companyNameField.getText().trim();
            if (companyName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Company Name cannot be empty.");
                return;
            }
            registerNewCompany(companyName);
        }
    }  
    private void showCompanyLoginDialog() {
        JTextField companyNameField = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(1, 2, 10, 10));
        form.add(new JLabel("Enter Company Name:")); form.add(companyNameField);
        int res = JOptionPane.showConfirmDialog(this, form, "Company Login", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String companyName = companyNameField.getText().trim();
            if (companyName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a Company Name.");
                return;
            }
            authenticateCompany(companyName);
        }
    }
    private void authenticateCompany(String companyName) {
        if (companyExists(companyName)) {
            currentUserRole = "COMPANY";
            currentCompanyName = companyName;
            showMainDashboard();
        } else {
            JOptionPane.showMessageDialog(this, "Company not found. Please Sign Up.");
        }
    }  
    private void registerNewCompany(String companyName) {
        try {
            if (companyExists(companyName)) {
                 JOptionPane.showMessageDialog(this, "Company '" + companyName + "' already exists. Please login.");
                 return;
            }
            insertOrGetCompanyId(companyName);
            JOptionPane.showMessageDialog(this, "Company '" + companyName + "' registered successfully! You can now log in.");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error during registration: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private boolean companyExists(String companyName) {
        String sql = "SELECT 1 FROM companies WHERE name = ?";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, companyName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    private void showMainDashboard() {
        mainContentPanel.removeAll();  
        JPanel dashboard = new JPanel(new BorderLayout());     
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(2, 60, 110));
        topBar.add(createLogoutButton(), BorderLayout.EAST);      
        dashboard.add(topBar, BorderLayout.NORTH);
        if ("MANAGER".equals(currentUserRole)) {
            dashboard.add(buildManagerLeftPanel(), BorderLayout.WEST);
            dashboard.add(buildManagerRightPanel(), BorderLayout.CENTER);       
            this.setSize(1250, 760);
            this.setLocationRelativeTo(null);        
            loadWarehouseItems();
            loadPendingOrders();
            if(warehouseCards != null) warehouseCardLayout.show(warehouseCards, "W_LIST");         
        } else if ("COMPANY".equals(currentUserRole)) {
            dashboard.add(new CompanyPanelFactory().createPanel(this, currentCompanyName), BorderLayout.CENTER);          
            this.setSize(900, 650);
            this.setLocationRelativeTo(null);
        }
        mainContentPanel.add(dashboard, "DASHBOARD");
        mainLayout.show(mainContentPanel, "DASHBOARD");
        mainContentPanel.revalidate();
        mainContentPanel.repaint();
    }  
    private JButton createLogoutButton() {
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBackground(new Color(255, 100, 100));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        logoutBtn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));    
        logoutBtn.addActionListener(e -> {
            currentUserRole = null;
            currentCompanyName = null;         
            mainContentPanel.removeAll();
            mainContentPanel.add(createWelcomePanel(), "WELCOME");
            mainLayout.show(mainContentPanel, "WELCOME");           
            this.setSize(600, 400); 
            this.setLocationRelativeTo(null);
            this.revalidate();
            this.repaint();
        });
        return logoutBtn;
    }
    private JPanel buildManagerLeftPanel() {
        JPanel left = new JPanel();
        left.setBackground(new Color(2, 60, 110));
        left.setPreferredSize(new Dimension(260, 760));
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));
        JLabel title = new JLabel("<html><center>MANAGER<br>TOOLS</center></html>", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setBorder(BorderFactory.createEmptyBorder(10, 0, 20, 0));
        left.add(title);
        JButton btnWarehouse = createLeftButton("Inventory & Orders");
        JButton btnHistory = createLeftButton("History");     
        left.add(btnWarehouse);
        left.add(Box.createVerticalStrut(12));
        left.add(btnHistory);
        left.add(Box.createVerticalGlue());    
        btnWarehouse.addActionListener(e -> {
            loadWarehouseItems();
            loadPendingOrders();
            warehouseCardLayout.show(warehouseCards, "W_LIST"); 
        });       
        btnHistory.addActionListener(e -> {
            loadHistoryIntoModel(historyModel);
            warehouseCardLayout.show(warehouseCards, "W_HIST");
        });      
        return left;
    }
    private JButton createLeftButton(String text) {
        JButton b = new JButton(text);
        b.setMaximumSize(new Dimension(240, 64));
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setBackground(new Color(0, 102, 204));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setFont(new Font("Segoe UI", Font.BOLD, 16));
        b.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        return b;
    }
    private JPanel buildManagerRightPanel() {
        return new WarehousePanelFactory().createPanel(this, null);
    }
    public JPanel createWarehouseListPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(230, 245, 255));
        warehouseListModel = new DefaultTableModel(new Object[]{"Item ID", "Item Name", "Cost per Unit"}, 0);
        JTable table = new JTable(warehouseListModel);
        table.setRowHeight(28);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBackground(new Color(230, 245, 255));
        JButton add = new JButton("Add Item");
        JButton edit = new JButton("Edit Selected");
        JButton del = new JButton("Delete Selected");
        JButton load = new JButton("Load Items");
        bottom.add(add);
        bottom.add(edit);
        bottom.add(del);
        bottom.add(load);
        p.add(bottom, BorderLayout.SOUTH); 
        load.addActionListener(e -> loadWarehouseItems());   
        add.addActionListener(e -> {
            JTextField nameF = new JTextField();
            JTextField costF = new JTextField();
            JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
            form.add(new JLabel("Item Name:")); form.add(nameF);
            form.add(new JLabel("Cost per Unit:")); form.add(costF);
            int res = JOptionPane.showConfirmDialog(this, form, "Add Item", JOptionPane.OK_CANCEL_OPTION);
            if (res == JOptionPane.OK_OPTION) {
                String name = nameF.getText().trim();
                String costS = costF.getText().trim();
                if (name.isEmpty() || costS.isEmpty()) { JOptionPane.showMessageDialog(this, "Fill fields"); return; }
                try {
                    double cost = Double.parseDouble(costS);
                    insertWarehouseItemIfNotExists(name, cost);
                    loadWarehouseItems();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Invalid cost");
                }
            }
        });
        edit.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select a row"); return; }
            int itemId = (int) warehouseListModel.getValueAt(r, 0);
            String curName = (String) warehouseListModel.getValueAt(r, 1);
            double curCost = ((Number) warehouseListModel.getValueAt(r, 2)).doubleValue();
            JTextField nameF = new JTextField(curName);
            JTextField costF = new JTextField(String.valueOf(curCost));
            JPanel form = new JPanel(new GridLayout(2, 2, 8, 8));
            form.add(new JLabel("Item Name:")); form.add(nameF);
            form.add(new JLabel("Cost per Unit:")); form.add(costF);
            int res = JOptionPane.showConfirmDialog(this, form, "Edit Item", JOptionPane.OK_CANCEL_OPTION);
            if (res == JOptionPane.OK_OPTION) {
                try {
                    String newName = nameF.getText().trim();
                    double newCost = Double.parseDouble(costF.getText().trim());
                    updateWarehouseItem(itemId, newName, newCost);
                    loadWarehouseItems();
                } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Invalid cost"); }
            }
        });
        del.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select a row"); return; }
            int id = (int) warehouseListModel.getValueAt(r, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Delete item id " + id + "?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                deleteWarehouseItem(id);
                loadWarehouseItems();
            }
        });      
        loadWarehouseItems();
        return p;
    }
    public JPanel createWarehouseCurrentOrdersPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(230, 245, 255));
        JLabel t = new JLabel("Warehouse - Current Orders (Pending)", SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(t, BorderLayout.NORTH);
        warehousePendingModel = new DefaultTableModel(new Object[]{"Order ID","Company", "Item", "Qty", "Amount", "Status", "Placed At"}, 0);
        JTable tableOrders = new JTable(warehousePendingModel); 
        tableOrders.setRowHeight(26);
        p.add(new JScrollPane(tableOrders), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBackground(new Color(230, 245, 255));
        JButton load = new JButton("Load Pending");
        JButton accept = new JButton("Accept");
        JButton reject = new JButton("Reject");
        bottom.add(load); bottom.add(accept); bottom.add(reject);
        p.add(bottom, BorderLayout.SOUTH);
        load.addActionListener(e -> loadPendingOrders());
        accept.addActionListener(e -> {
            int r = tableOrders.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select order"); return; }
            int orderId = (int) warehousePendingModel.getValueAt(r, 0);
            acceptOrder(orderId);
            loadPendingOrders();
        });
        reject.addActionListener(e -> {
            int r = tableOrders.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select order"); return; }
            int orderId = (int) warehousePendingModel.getValueAt(r, 0);
            updateOrderStatus(orderId, "Rejected");
            loadPendingOrders();
        });
        loadPendingOrders();
        return p;
    }   
    public JPanel createWarehouseOrderStatusPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(230, 245, 255));
        JLabel t = new JLabel("Order Status - Select Company", SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(t, BorderLayout.NORTH);
        orderStatusCompanyButtonsContainer = new JPanel();
        orderStatusCompanyButtonsContainer.setLayout(new FlowLayout(FlowLayout.LEFT));
        orderStatusCompanyButtonsContainer.setBackground(new Color(230, 245, 255));
        JScrollPane leftScroll = new JScrollPane(orderStatusCompanyButtonsContainer);
        leftScroll.setPreferredSize(new Dimension(0, 90));
        p.add(leftScroll, BorderLayout.PAGE_START);
        statusModel = new DefaultTableModel(new Object[]{"Order ID", "Item", "Qty", "Amount", "Status", "Placed At"}, 0);
        JTable statusTable = new JTable(statusModel);
        statusTable.setRowHeight(26);
        p.add(new JScrollPane(statusTable), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBackground(new Color(230, 245, 255));
        JButton refresh = new JButton("Refresh Companies");
        JButton change = new JButton("Change Status");
        bottom.add(refresh); bottom.add(change);
        p.add(bottom, BorderLayout.SOUTH);
        refresh.addActionListener(e -> refreshOrderStatusCompanies());
        change.addActionListener(e -> {
            int r = statusTable.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select an order"); return; }
            int orderId = (int) statusModel.getValueAt(r, 0);
            String cur = (String) statusModel.getValueAt(r, 4);
            String newStatus = (String) JOptionPane.showInputDialog(this, "Choose new status", "Update",
                    JOptionPane.PLAIN_MESSAGE, null, new String[]{"Pending", "Processing", "Delivered", "Rejected"}, cur);
            if (newStatus != null) {
                updateOrderStatus(orderId, newStatus);
                refreshOrderStatusCompanies(); 
            }
        });
        refreshOrderStatusCompanies();
        return p;
    }
    public JPanel createWarehouseHistoryPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(230, 245, 255));
        JLabel t = new JLabel("Warehouse - History (Delivered / Rejected / Accepted)", SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(t, BorderLayout.NORTH);
        historyModel = new DefaultTableModel(new Object[]{"Order ID", "Company", "Item", "Qty", "Amount", "Status", "Placed At"}, 0);
        JTable table = new JTable(historyModel);
        table.setRowHeight(26);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        JButton load = new JButton("Load History");
        p.add(load, BorderLayout.SOUTH);
        load.addActionListener(e -> loadHistoryIntoModel(historyModel));
        return p;
    }   
    public JPanel createCompanyCreatePanel(String companyName) {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JLabel("Use 'Place New Order' button above to place order for " + companyName, SwingConstants.CENTER), BorderLayout.CENTER);
        return p;
    }
    public JPanel createCompanyCurrentPanel(String companyName) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(232, 245, 233));
        JLabel t = new JLabel("Current Orders & Status for " + companyName, SwingConstants.CENTER);
        t.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(t, BorderLayout.NORTH);
        companyOrdersModel = new DefaultTableModel(new Object[]{"Order ID", "Item", "Qty", "Amount", "Status", "Placed At"}, 0);
        companyCurrentOrderTable = new JTable(companyOrdersModel);
        companyCurrentOrderTable.setRowHeight(26);
        p.add(new JScrollPane(companyCurrentOrderTable), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBackground(new Color(232, 245, 233));
        JButton statusBtn = new JButton("Show Selected Status");
        JButton resubmitBtn = new JButton("Resubmit Rejected Order");
        
        statusBtn.addActionListener(e -> {
            int r = companyCurrentOrderTable.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select an order"); return; }
            String status = (String) companyOrdersModel.getValueAt(r, 4);
            JOptionPane.showMessageDialog(this, "Current Status: " + status);
        });    
        resubmitBtn.addActionListener(e -> {
            int r = companyCurrentOrderTable.getSelectedRow();
            if (r == -1) { JOptionPane.showMessageDialog(this, "Select a rejected order"); return; }
            int orderId = (int) companyOrdersModel.getValueAt(r, 0);
            String status = (String) companyOrdersModel.getValueAt(r, 4);
            if ("Rejected".equals(status)) {
                int confirm = JOptionPane.showConfirmDialog(this, 
                    "Order " + orderId + " was rejected. Do you want to resubmit it (set back to Pending)?", 
                    "Resubmit Order", JOptionPane.YES_NO_OPTION);             
                if (confirm == JOptionPane.YES_OPTION) {
                    updateOrderStatus(orderId, "Pending");
                    loadCompanyOrdersIntoModel(companyName);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Only rejected orders can be resubmitted.");
            }
        });      
        bottom.add(statusBtn);
        bottom.add(resubmitBtn);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }   
    public JPanel createCompanyHistoryPanel(String companyName) {
        JPanel p = new JPanel(new BorderLayout()); 
        p.setBackground(new Color(232, 245, 233));       
        JLabel title = new JLabel(companyName + " - Order History", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        p.add(title, BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Order ID", "Item", "Qty", "Amount", "Status", "Placed At"}, 0);
        JTable table = new JTable(model);
        table.setRowHeight(26);
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }
    private Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {}
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    } 
    public void createTablesIfNotExist() throws SQLException {
        try (Connection con = getConnection();
             Statement st = con.createStatement()) {

            st.executeUpdate("CREATE TABLE IF NOT EXISTS companies (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(200) NOT NULL UNIQUE)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS warehouse_items (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(200) NOT NULL, cost DOUBLE NOT NULL)");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS orders (" +
                            "id INT AUTO_INCREMENT PRIMARY KEY, company_id INT NOT NULL, item_id INT NOT NULL, " +
                            "quantity INT NOT NULL, delivery_address TEXT, amount DOUBLE, status VARCHAR(50) DEFAULT 'Pending', " +
                            "placed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                            "FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE RESTRICT ON UPDATE CASCADE, " +
                            "FOREIGN KEY (item_id) REFERENCES warehouse_items(id) ON DELETE RESTRICT ON UPDATE CASCADE)");
        }
    }   
    private int insertOrGetCompanyId(String companyName) throws SQLException {
        int compId = -1;
        try (Connection con = getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO companies (name) VALUES (?) ON DUPLICATE KEY UPDATE name = name",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, companyName);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) compId = rs.getInt(1);
                }
            }
            if (compId == -1) {
                try (PreparedStatement ps2 = con.prepareStatement("SELECT id FROM companies WHERE name=?")) {
                    ps2.setString(1, companyName);
                    try (ResultSet r2 = ps2.executeQuery()) {
                        if (r2.next()) compId = r2.getInt(1);
                    }
                }
            }
        }
        if (compId == -1) {
            throw new SQLException("Could not determine company id for " + companyName);
        }
        return compId;
    } 
    private List<Item> loadWarehouseItemsAsList() {
        List<Item> items = new ArrayList<>();
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, name, cost FROM warehouse_items ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(new Item(rs.getInt(1), rs.getString(2), rs.getDouble(3)));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return items;
    } 
    public void loadWarehouseItems() {
        if (warehouseListModel == null) return;
        warehouseListModel.setRowCount(0);
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, name, cost FROM warehouse_items ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                warehouseListModel.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getDouble(3)});
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading items: " + e.getMessage());
            e.printStackTrace();
        }
    } 
    private void insertWarehouseItemIfNotExists(String name, double cost) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO warehouse_items (name, cost) VALUES (?, ?)")) {
            ps.setString(1, name);
            ps.setDouble(2, cost);
            ps.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error inserting item: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private void updateWarehouseItem(int itemId, String name, double cost) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE warehouse_items SET name=?, cost=? WHERE id=?")) {
            ps.setString(1, name);
            ps.setDouble(2, cost);
            ps.setInt(3, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error updating item: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private void deleteWarehouseItem(int itemId) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM warehouse_items WHERE id=?")) {
            ps.setInt(1, itemId);
            ps.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error deleting item: " + e.getMessage());
            e.printStackTrace();
        }
    } 
    public void showCreateOrderDialog(String companyName) {
        List<Item> items = loadWarehouseItemsAsList();
        if (items.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No items available. Add items to warehouse first.");
            return;
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        JComboBox<String> cbItems = new JComboBox<>();
        for (Item it : items) cbItems.addItem(it.id + " - " + it.name + " (₹ " + it.cost + ")");
        JTextField qtyField = new JTextField();
        JTextArea addrField = new JTextArea(3, 20);
        JScrollPane addrScroll = new JScrollPane(addrField);
        form.add(new JLabel("Select Item:")); form.add(cbItems);
        form.add(new JLabel("Quantity:")); form.add(qtyField);
        form.add(new JLabel("Delivery Address:")); form.add(addrScroll);
        int res = JOptionPane.showConfirmDialog(this, form, "Create New Order for " + companyName, JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;     
        String qtys = qtyField.getText().trim();
        if (qtys.isEmpty()) { JOptionPane.showMessageDialog(this, "Fill required fields"); return; }      
        try {
            int qty = Integer.parseInt(qtys);
            int sel = cbItems.getSelectedIndex();
            Item chosen = items.get(sel);
            String addr = addrField.getText().trim();           
            insertOrder(companyName, chosen.id, qty, addr);           
            JOptionPane.showMessageDialog(this, "Order placed (Pending).");
            loadCompanyOrdersIntoModel(companyName);
            companyCardLayout.show(companyCards, "C_CUR");           
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid quantity");
        }
    }
    public void insertOrder(String companyName, int itemId, int qty, String addr) {
        try {
            int compId = insertOrGetCompanyId(companyName);

            try (Connection con = getConnection();
                 PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO orders (company_id, item_id, quantity, delivery_address, status) VALUES (?, ?, ?, ?, 'Pending')")) {
                ps.setInt(1, compId);
                ps.setInt(2, itemId);
                ps.setInt(3, qty);
                ps.setString(4, addr);
                ps.executeUpdate();
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error placing order: " + e.getMessage());
            e.printStackTrace();
        }
    } 
    public void loadPendingOrders() {
        if (warehousePendingModel == null) return;
        warehousePendingModel.setRowCount(0);
        String sql = "SELECT " +
                "o.id AS order_id, " +
                "c.name AS company_name, " + 
                "w.name, " +
                "o.quantity, " +
                "o.status, " +
                "o.placed_at " +
                "FROM orders o " +
                "JOIN warehouse_items w ON o.item_id = w.id " +
                "JOIN companies c ON o.company_id = c.id " + 
                "WHERE o.status='Pending' " +
                "ORDER BY o.placed_at DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                warehousePendingModel.addRow(new Object[]{
                        rs.getInt("order_id"),
                        rs.getString("company_name"), 
                        rs.getString("name"),
                        rs.getInt("quantity"),
                        0.0, 
                        rs.getString("status"),
                        rs.getTimestamp("placed_at")
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Error loading pending orders: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
    private double getItemCost(int itemId) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT cost FROM warehouse_items WHERE id=?")) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return 0.0;
    }
    public void acceptOrder(int orderId) {
        try (Connection con = getConnection();
             PreparedStatement ps1 = con.prepareStatement("SELECT item_id, quantity FROM orders WHERE id=?")) {
            ps1.setInt(1, orderId);
            try (ResultSet rs = ps1.executeQuery()) {
                if (!rs.next()) return;
                int itemId = rs.getInt(1);
                int qty = rs.getInt(2);
                double cost = getItemCost(itemId);
                double amount = cost * qty;
                try (PreparedStatement ps2 = con.prepareStatement("UPDATE orders SET amount=?, status=? WHERE id=?")) {
                    ps2.setDouble(1, amount);
                    ps2.setString(2, "Accepted");
                    ps2.setInt(3, orderId);
                    ps2.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Order " + orderId + " Accepted. Amount calculated: ₹" + String.format("%.2f", amount));
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error accepting order: " + e.getMessage());
            e.printStackTrace();
        }
    }
    public void updateOrderStatus(int orderId, String status) {
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE orders SET status=? WHERE id=?")) {
            ps.setString(1, status);
            ps.setInt(2, orderId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Order " + orderId + " status updated to " + status + ".");
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error updating order: " + e.getMessage());
            e.printStackTrace();
        }
    }
    public List<String> getDistinctCompanies() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT c.name FROM companies c JOIN orders o ON c.id = o.company_id ORDER BY c.name";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    } 
    public void refreshOrderStatusCompanies() {
        if (orderStatusCompanyButtonsContainer == null) return;
        orderStatusCompanyButtonsContainer.removeAll();
        List<String> companies = getDistinctCompanies();
        ButtonGroup bg = new ButtonGroup();
        for (String c : companies) {
            JToggleButton t = new JToggleButton(c);
            t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            t.setFocusPainted(false);
            bg.add(t);
            orderStatusCompanyButtonsContainer.add(t);
            t.addActionListener(e -> loadOrdersForCompanyIntoStatusModel(c));
        }
        orderStatusCompanyButtonsContainer.revalidate();
        orderStatusCompanyButtonsContainer.repaint();
    }
    public void loadOrdersForCompanyIntoStatusModel(String company) {
        statusModel.setRowCount(0);
        String sql = "SELECT o.id, w.name, o.quantity, o.amount, o.status, o.placed_at " +
                     "FROM orders o JOIN warehouse_items w ON o.item_id = w.id JOIN companies c ON o.company_id = c.id " +
                     "WHERE c.name=? ORDER BY o.placed_at DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, company);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    statusModel.addRow(new Object[]{
                            rs.getInt(1),
                            rs.getString(2),
                            rs.getInt(3),
                            rs.getObject(4) == null ? 0.0 : rs.getDouble(4),
                            rs.getString(5),
                            rs.getTimestamp(6)
                    });
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading company orders: " + e.getMessage());
        }
    }   
    public void loadCompanyOrdersIntoModel(String company) {
        companyOrdersModel.setRowCount(0);
        String sql = "SELECT o.id, w.name, o.quantity, o.amount, o.status, o.placed_at " +
                "FROM orders o JOIN companies c ON o.company_id = c.id JOIN warehouse_items w ON o.item_id = w.id " +
                "WHERE c.name = ? AND o.status NOT IN ('Delivered') ORDER BY o.placed_at DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, company);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    companyOrdersModel.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getObject("amount") == null ? 0.0 : rs.getDouble("amount"),
                            rs.getString("status"),
                            rs.getTimestamp("placed_at")
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading company orders: " + e.getMessage());
            e.printStackTrace();
        }
    }   
    private void loadCompanyHistoryIntoModel(String companyName, DefaultTableModel m) {
        m.setRowCount(0);
        String sql = "SELECT o.id, w.name, o.quantity, o.amount, o.status, o.placed_at " +
                "FROM orders o JOIN companies c ON o.company_id = c.id JOIN warehouse_items w ON o.item_id = w.id " +
                "WHERE c.name = ? AND o.status IN ('Delivered','Rejected') ORDER BY o.placed_at DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, companyName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getObject("amount") == null ? 0.0 : rs.getDouble("amount"),
                            rs.getString("status"),
                            rs.getTimestamp("placed_at")
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading company history: " + e.getMessage());
            e.printStackTrace();
        }
    }  
    public void loadCompanyHistoryPanel(String companyName) {
        JPanel p = (JPanel) companyCards.getComponent(2);       
        JScrollPane scrollPane = (JScrollPane) p.getComponent(1);
        JTable table = (JTable) scrollPane.getViewport().getView();
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        JLabel title = (JLabel) p.getComponent(0); 
        title.setText(companyName + " - Order History");
        loadCompanyHistoryIntoModel(companyName, model);
        p.revalidate();
        p.repaint();
    }    
    public void loadHistoryIntoModel(DefaultTableModel m) {
        m.setRowCount(0);
        String sql = "SELECT o.id, c.name, w.name, o.quantity, o.amount, o.status, o.placed_at " +
                "FROM orders o JOIN companies c ON o.company_id = c.id JOIN warehouse_items w ON o.item_id = w.id " +
                "WHERE o.status IN ('Delivered','Rejected', 'Accepted') ORDER BY o.placed_at DESC";
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                m.addRow(new Object[]{
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getInt(4),
                        rs.getObject(5) == null ? 0.0 : rs.getDouble(5),
                        rs.getString(6),
                        rs.getTimestamp(7)
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }private static class Item {
        int id; String name; double cost;
        Item(int id, String name, double cost) { this.id = id; this.name = name; this.cost = cost; }
    }
     public static void main(String[] args) {
        SwingUtilities.invokeLater(WarehouseMainUI::new);
    }
}