package org.equipment.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.equipment.screen.LoginScreen;
import org.equipment.utils.DBUtil;

import java.sql.ResultSet;

public class RegisterScreenController {

    @FXML
    private TextField usernameField;

    @FXML
    private TextField nameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private ComboBox<String> roleComboBox;

    @FXML
    private TextField departmentField;

    @FXML
    private TextField contactField;

    @FXML
    public void initialize() {
        // Populate role dropdown
        roleComboBox.getItems().addAll("admin", "staff", "student");
    }

    // ---- REGISTER BUTTON ----
    @FXML
    void registerButton(ActionEvent event) 
    {
        String username = usernameField.getText().trim();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText().trim();
        String role = roleComboBox.getValue();
        String department = departmentField.getText().trim();
        String contact = contactField.getText().trim();

        if (username.isEmpty() || name.isEmpty() || email.isEmpty() ||
            password.isEmpty() || role == null || department.isEmpty() || contact.isEmpty()) 
        {
            showAlert(Alert.AlertType.WARNING, "All fields are required!");
            return;
        }

        try 
        {
            // Check if username already exists
            String checkQuery = "SELECT * FROM users WHERE username='" + username + "'";
            ResultSet rs = DBUtil.executeQuery(checkQuery);

            if (rs != null && rs.next()) 
            {
                showAlert(Alert.AlertType.ERROR, "Username already exists!");
                return;
            }

            // Insert into login table
            String insertQuery = "INSERT INTO users (username, password, role, name, email, department, contact) " +
                    "VALUES ('" + username + "', '" + password + "', '" + role + "', '" + name + "', '" + email + "', '" + department + "', '" + contact + "')";
            int rows = DBUtil.executeUpdate(insertQuery);

            if (rows > 0) 
            {
                showAlert(Alert.AlertType.INFORMATION, "Registration Successful!");
                clearFields();
                new LoginScreen().show();
            } 
            else 
            {
                showAlert(Alert.AlertType.ERROR, "Failed to register user.");
            }
        } 
        catch (Exception e) 
        {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error during registration:\n" + e.getMessage());
        }
    }

    // LOGIN LINK 
    @FXML
    void loginLink(ActionEvent event) {
        new LoginScreen().show();
    }

    // CLEAR FIELDS 
    private void clearFields() {
        usernameField.clear();
        nameField.clear();
        emailField.clear();
        passwordField.clear();
        departmentField.clear();
        contactField.clear();
        roleComboBox.getSelectionModel().clearSelection();
    }

    // ALERT
    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
