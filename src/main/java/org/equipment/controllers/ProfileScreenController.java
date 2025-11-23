package org.equipment.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.event.ActionEvent;
import java.sql.ResultSet;

import org.equipment.utils.DBUtil;
import org.equipment.utils.UserSession;
import org.equipment.models.User;

public class ProfileScreenController {

    @FXML
    private TextField nameField, usernameField, departmentField, emailField, contactField;

    @FXML
    private PasswordField oldPasswordField, newPasswordField, confirmPasswordField;

    @FXML
    private Button updateInfoBtn, updatePasswordBtn;

    private User loggedUser;
    
    @FXML
    private Label initialsLabel;


    @FXML
    public void initialize() {
        loggedUser = UserSession.getCurrentUser();

        if (loggedUser == null) {
            showAlert(Alert.AlertType.ERROR, "Session expired! Please log in again.");
            return;
        }

        loadUserProfile();
    }

    /**
     * Load the logged-in user's profile
     */
    private void loadUserProfile() {
        try {
            String query = "SELECT name, username, department, email, contact FROM users WHERE username = '" 
                         + loggedUser.getUsername() + "'";
            ResultSet rs = DBUtil.executeQuery(query);

            if (rs != null && rs.next()) {
                String name = rs.getString("name");
                nameField.setText(name);
                usernameField.setText(rs.getString("username"));
                departmentField.setText(rs.getString("department"));
                emailField.setText(rs.getString("email"));
                contactField.setText(rs.getString("contact"));

                // Make some fields read-only
                nameField.setEditable(false);
                usernameField.setEditable(false);
                departmentField.setEditable(false);

                // Set dynamic initials
                setInitials(name);
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error loading profile: " + e.getMessage());
        }
    }

    private void setInitials(String fullName) {
        if (fullName == null || fullName.isEmpty()) {
            initialsLabel.setText("");
            return;
        }

        String[] parts = fullName.split(" ");
        String firstName = parts[0];
        String lastName = (parts.length > 1) ? parts[parts.length - 1] : "";

        String initials = ("" + firstName.charAt(0) + (lastName.isEmpty() ? "" : lastName.charAt(0))).toUpperCase();
        initialsLabel.setText(initials);
    }


    /**
     * Update user’s email and contact
     */
    @FXML
    private void handleUpdateInfo(ActionEvent event) {
        String username = loggedUser.getUsername();
        String email = emailField.getText().trim();
        String contact = contactField.getText().trim();

        if (email.isEmpty() || contact.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Please fill in all fields!");
            return;
        }

        try {
            String sql = "UPDATE users SET email = '" + email + "', contact = '" + contact + "' WHERE username = '" + username + "'";
            int result = DBUtil.executeUpdate(sql);

            if (result > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Profile updated successfully!");
                // Update session details too
                loggedUser.setEmail(email);
                loggedUser.setContact(contact);
                UserSession.setCurrentUser(loggedUser);
            } else {
                showAlert(Alert.AlertType.ERROR, "Failed to update profile.");
            }

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error updating profile: " + e.getMessage());
        }
    }

    /**
     * Change password for logged-in user
     */
    @FXML
    private void handleUpdatePassword(ActionEvent event) {
        String username = loggedUser.getUsername();
        String oldPass = oldPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirmPass = confirmPasswordField.getText();

        if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Please fill in all password fields!");
            return;
        }

        if (!newPass.equals(confirmPass)) {
            showAlert(Alert.AlertType.WARNING, "New passwords do not match!");
            return;
        }

        try {
            String checkQuery = "SELECT password FROM users WHERE username = '" + username + "'";
            ResultSet rs = DBUtil.executeQuery(checkQuery);

            if (rs != null && rs.next()) {
                String currentPass = rs.getString("password");

                if (!currentPass.equals(oldPass)) {
                    showAlert(Alert.AlertType.ERROR, "Incorrect old password!");
                    return;
                }

                String updateQuery = "UPDATE users SET password = '" + newPass + "' WHERE username = '" + username + "'";
                int result = DBUtil.executeUpdate(updateQuery);

                if (result > 0) {
                    showAlert(Alert.AlertType.INFORMATION, "Password updated successfully!");
                    oldPasswordField.clear();
                    newPasswordField.clear();
                    confirmPasswordField.clear();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Failed to update password.");
                }
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Error updating password: " + e.getMessage());
        }
    }

    /**
     * Common alert box utility
     */
    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
