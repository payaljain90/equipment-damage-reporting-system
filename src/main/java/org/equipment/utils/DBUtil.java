package org.equipment.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

public class DBUtil {

    private static Statement stmt;

    // Initialize statement object from DBConnection
    static 
    {
        try 
        {
            Connection con = DBConnection.getConnection();
            if (con != null) 
            {
                stmt = con.createStatement();
            }
        } 
        catch (SQLException e) 
        {
            showError("Database Error", "Error creating statement: " + e.getMessage());
        }
    }

    // Execute SELECT query
    public static ResultSet executeQuery(String query) 
    {
        try 
        {
            return stmt.executeQuery(query);
        } 
        catch (SQLException e) 
        {
            showError("Query Error", "Error executing query: " + e.getMessage());
            return null;
        }
    }

    // Execute INSERT, UPDATE, DELETE
    public static int executeUpdate(String query) 
    {
        try 
        {
            return stmt.executeUpdate(query);
        } 
        catch (SQLException e) 
        {
            showError("Update Error", "Error executing update: " + e.getMessage());
            return 0;
        }
    }

    // Common popup error message
    private static void showError(String title, String message) {
        Alert alert = new Alert(AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
