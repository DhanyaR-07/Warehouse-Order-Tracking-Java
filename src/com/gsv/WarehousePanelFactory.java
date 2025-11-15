package com.gsv;
import javax.swing.*;
import java.awt.*;
public class WarehousePanelFactory implements UIPanelCreator {
    public JPanel createPanel(WarehouseMainUI mainUI, String companyName) {
        JPanel warehouseMain = new JPanel(new BorderLayout());
        warehouseMain.setBackground(new Color(230, 245, 255));
        JLabel whTitle = new JLabel("Warehouse Manager Dashboard", SwingConstants.CENTER);
        whTitle.setFont(new Font("Segoe UI", Font.BOLD, 26));
        whTitle.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        whTitle.setForeground(new Color(0, 77, 153));
        warehouseMain.add(whTitle, BorderLayout.NORTH);
        JPanel whNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        whNav.setBackground(new Color(230, 245, 255));
        JButton whCurBtn = new JButton("Current Orders");
        JButton whListBtn = new JButton("List (Inventory)");
        JButton whStatusBtn = new JButton("Order Status");    
        for (JButton b : new JButton[]{whCurBtn, whListBtn, whStatusBtn}) {
            b.setFocusPainted(false);
            b.setBackground(new Color(0, 123, 204));
            b.setForeground(Color.WHITE);
            whNav.add(b);
        }
        warehouseMain.add(whNav, BorderLayout.AFTER_LAST_LINE);
        mainUI.warehouseCardLayout = new CardLayout();
        mainUI.warehouseCards = new JPanel(mainUI.warehouseCardLayout);
        mainUI.warehouseCards.add(mainUI.createWarehouseCurrentOrdersPanel(), "W_CUR");
        mainUI.warehouseCards.add(mainUI.createWarehouseListPanel(), "W_LIST");
        mainUI.warehouseCards.add(mainUI.createWarehouseOrderStatusPanel(), "W_STATUS");
        mainUI.warehouseCards.add(mainUI.createWarehouseHistoryPanel(), "W_HIST");
        warehouseMain.add(mainUI.warehouseCards, BorderLayout.CENTER);
        whCurBtn.addActionListener(e -> {
            mainUI.loadPendingOrders();
            mainUI.warehouseCardLayout.show(mainUI.warehouseCards, "W_CUR");
        });
        whListBtn.addActionListener(e -> {
            mainUI.loadWarehouseItems();
            mainUI.warehouseCardLayout.show(mainUI.warehouseCards, "W_LIST");
        });
        whStatusBtn.addActionListener(e -> {
            mainUI.refreshOrderStatusCompanies();
            mainUI.warehouseCardLayout.show(mainUI.warehouseCards, "W_STATUS");
        });
        return warehouseMain;
    }
}