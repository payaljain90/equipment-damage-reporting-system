package org.equipment.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import org.equipment.models.User;
import org.equipment.screen.AdminDashboardScreen;
import org.equipment.screen.DashboardScreen;
import org.equipment.screen.ForgotPasswordScreen;
import org.equipment.screen.RegisterScreen;
import org.equipment.utils.DBUtil;
import org.equipment.utils.UserSession;

import java.sql.ResultSet;

public class LoginScreenController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    //  LOGIN BUTTON 
    @FXML
    void btnLogin(ActionEvent event) {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Please enter both username and password.");
            return;
        }

        try {
            String query = "SELECT * FROM users WHERE username='" + username + "' AND password='" + password + "'";
            ResultSet rs = DBUtil.executeQuery(query);

            if (rs != null && rs.next()) {
                //  User model object and filling details from DB
                User user = new User();
                user.setUsername(rs.getString("username"));
                user.setName(rs.getString("name"));
                user.setEmail(rs.getString("email"));
                user.setRole(rs.getString("role"));
                user.setDepartment(rs.getString("department"));
                user.setContact(rs.getString("contact"));

                // Store user in session
                UserSession.setCurrentUser(user);

                showAlert(Alert.AlertType.INFORMATION, "Login Successful!");

                txtUsername.clear();
                txtPassword.clear();

                // Redirect to Dashboard
                String role = user.getRole();

                if (role.equals("student") || role.equals("staff")) {
                    new DashboardScreen().show();
                } else if (role.equals("admin")) {
                    new AdminDashboardScreen().show();
                }
                
            } else {
                showAlert(Alert.AlertType.ERROR, "Invalid Username or Password!");
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error while logging in:\n" + e.getMessage());
        }
    }

    //  NAVIGATE TO REGISTER 
    @FXML
    void linkRegister(ActionEvent event) {
        new RegisterScreen().show();
    }

    //  NAVIGATE TO FORGOT PASSWORD 
    @FXML
    void linkForgot(ActionEvent event) {
        new ForgotPasswordScreen().show();
    }

    //  ALERT 
    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
