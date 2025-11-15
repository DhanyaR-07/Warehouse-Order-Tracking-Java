package com.gsv;
import javax.swing.*;
import java.awt.*;
public class CompanyPanelFactory implements UIPanelCreator {
    public JPanel createPanel(WarehouseMainUI mainUI, String companyName) {
        JPanel companyMain = new JPanel(new BorderLayout());
        companyMain.setBackground(new Color(232, 245, 233));        
        JLabel compTitle = new JLabel("🏢 " + companyName + "Client Dashboard", SwingConstants.CENTER);
        compTitle.setFont(new Font("Segoe UI", Font.BOLD, 26));
        compTitle.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        compTitle.setForeground(new Color(0, 90, 64));
        companyMain.add(compTitle, BorderLayout.NORTH);
        JPanel compNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        compNav.setBackground(new Color(232, 245, 233));
        JButton compCreateBtn = new JButton("Place New Order");
        JButton compCurBtn = new JButton("Current Orders & Status");
        JButton compHistBtn = new JButton("History");
        for (JButton b : new JButton[]{compCreateBtn, compCurBtn, compHistBtn}) {
            b.setFocusPainted(false);
            b.setBackground(new Color(0, 140, 80));
            b.setForeground(Color.WHITE);
        }
        compNav.add(compCreateBtn);
        compNav.add(compCurBtn);
        compNav.add(compHistBtn);
        companyMain.add(compNav, BorderLayout.AFTER_LAST_LINE);
        mainUI.companyCardLayout = new CardLayout();
        mainUI.companyCards = new JPanel(mainUI.companyCardLayout);     
        mainUI.companyCards.add(mainUI.createCompanyCreatePanel(companyName), "C_CREATE");
        mainUI.companyCards.add(mainUI.createCompanyCurrentPanel(companyName), "C_CUR");
        mainUI.companyCards.add(mainUI.createCompanyHistoryPanel(companyName), "C_HIST");
        companyMain.add(mainUI.companyCards, BorderLayout.CENTER);
        mainUI.loadCompanyOrdersIntoModel(companyName);
        mainUI.companyCardLayout.show(mainUI.companyCards, "C_CUR");
        compCreateBtn.addActionListener(e -> mainUI.showCreateOrderDialog(companyName));
        compCurBtn.addActionListener(e -> {
            mainUI.loadCompanyOrdersIntoModel(companyName);
            mainUI.companyCardLayout.show(mainUI.companyCards, "C_CUR");
        });
        compHistBtn.addActionListener(e -> {
            mainUI.loadCompanyHistoryPanel(companyName); 
            mainUI.companyCardLayout.show(mainUI.companyCards, "C_HIST");
        });
        return companyMain;
    }
}