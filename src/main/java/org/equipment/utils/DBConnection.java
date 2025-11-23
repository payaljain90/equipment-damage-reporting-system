package org.equipment.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

public class DBConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/equipment_damage_reporting_system ";
    private static final String USER = "root";
    private static final String PASSWORD = "Payal@j9067";
    private static Connection connection = null;

    // Returns a single shared database connection instance.
    public static Connection getConnection() {
        try 
        {
            if (connection == null || connection.isClosed()) 
            {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("Database connected successfully!");
            }
        } 
        catch (SQLException e) 
        {
            showError("Database Connection Error", 
                      "Failed to connect to the database.\n\n" + e.getMessage());
        }
        return connection;
    }

    
    //Closes the database connection safely.
    public static void closeConnection() {
        try 
        {
            if (connection != null && !connection.isClosed()) 
            {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } 
        catch (SQLException e) 
        {
            showError("Database Error", 
                      "Failed to close the database connection.\n\n" + e.getMessage());
        }
    }

 
    //Show popup error alert.
    private static void showError(String title, String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
