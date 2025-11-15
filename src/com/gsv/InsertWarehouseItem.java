package com.gsv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class InsertWarehouseItem {
    private static final String url = "jdbc:mysql://localhost:3306/warehousing?serverTimezone=UTC";
    private static final String username = "root";
    private static final String password= "root"; 
    public static void main(String[] args) {
        String query1 = "INSERT INTO warehouse_items (name, cost) VALUES ('Boxes', 50.0)";
        String query2 = "INSERT INTO warehouse_items (name, cost) VALUES ('Crates', 120.5)";
        String query3 = "INSERT INTO warehouse_items (name, cost) VALUES ('Pallets', 80.25)";
        String query4 = "INSERT INTO warehouse_items (name, cost) VALUES ('Shipping Crate (Metal)', 250.75)";
        String query5 = "INSERT INTO warehouse_items (name, cost) VALUES ('Heavy Duty Tape', 5.00)";
        Connection con = null;
        Statement stmt = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(url,username,password);
            stmt = con.createStatement();
            stmt.executeUpdate(query1);
            stmt.executeUpdate(query2);
            stmt.executeUpdate(query3);
            stmt.executeUpdate(query4);
            stmt.executeUpdate(query5);
            System.out.println("Items added successfully to 'warehouse_items' table!");
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL JDBC Driver not found. Add mysql-connector-j.jar to your project.");
            e.printStackTrace();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println("Items already exist. Skipping insertion.");
            } else {
                System.out.println("SQL error occurred: " + e.getMessage());
                e.printStackTrace();
            }
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (con != null) con.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}