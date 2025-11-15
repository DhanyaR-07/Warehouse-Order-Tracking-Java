package com.gsv;
import javax.swing.JPanel;
public interface UIPanelCreator {
    JPanel createPanel(WarehouseMainUI mainUI, String companyName);
}