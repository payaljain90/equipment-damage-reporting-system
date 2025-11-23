package org.equipment.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.ResultSet;

import org.equipment.screen.LoginScreen;
import org.equipment.utils.DBUtil;

public class ForgotPasswordScreenController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    // ---- Save Password Button ----
    @FXML
    void savePasswordButton(ActionEvent event) 
    {
        String username = usernameField.getText().trim();
        String newPassword = newPasswordField.getText().trim();
        String confirmPassword = confirmPasswordField.getText().trim();

        if (username.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) 
        {
            showAlert(Alert.AlertType.WARNING, "All fields are required!");
            return;
        }

        if (!newPassword.equals(confirmPassword)) 
        {
            showAlert(Alert.AlertType.ERROR, "Passwords do not match!");
            return;
        }

        try 
        {
            String checkUserQuery = "SELECT * FROM users WHERE username='" + username + "'";
            ResultSet rs = DBUtil.executeQuery(checkUserQuery);

            if (rs != null && rs.next()) 
            {
                String updateQuery = "UPDATE users SET password='" + newPassword + "' WHERE username='" + username + "'";
                int rows = DBUtil.executeUpdate(updateQuery);

                if (rows > 0)
                {
                    showAlert(Alert.AlertType.INFORMATION, "Password updated successfully!");
                    // Clear fields
                    usernameField.clear();
                    newPasswordField.clear();
                    confirmPasswordField.clear();
                    // Redirect to login
                    new LoginScreen().show();
                } 
                else 
                {
                    showAlert(Alert.AlertType.ERROR, "Failed to update password.");
                }
            } 
            else 
            {
                showAlert(Alert.AlertType.ERROR, "Username not found!");
            }
        } 
        catch (Exception e) 
        {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error while updating password:\n" + e.getMessage());
        }
    }

    // ---- Back to Login ----
    @FXML
    void loginLink(ActionEvent event) {
        new LoginScreen().show();
    }

    // ---- Common Alert Method ----
    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
