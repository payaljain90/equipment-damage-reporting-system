package org.equipment.controllers;

import org.equipment.utils.DBUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

public class AddLocationScreenController {

    @FXML
    private TextField departmentField;

    @FXML
    private TextField locationNameField;

    @FXML
    private Button saveButton;

    @FXML
    private Button resetButton;

    @FXML
    public void initialize() {
        // Save button action
        saveButton.setOnAction(e -> saveLocation());

        // Reset button action
        resetButton.setOnAction(e -> resetForm());
    }

    // Save new location to DB
    private void saveLocation() {
        String department = departmentField.getText().trim();
        String locationName = locationNameField.getText().trim();

        if (department.isEmpty() || locationName.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill all fields.");
            return;
        }

        try {
            // Default status is 'active'
            String query = "INSERT INTO locations (department, location_name, status) VALUES ('"
                    + department.replace("'", "''") + "', '"
                    + locationName.replace("'", "''") + "', 'active')";

            int rows = DBUtil.executeUpdate(query);
            if (rows > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Location added successfully!");
                resetForm();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to add location.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "An error occurred: " + ex.getMessage());
        }
    }

    // Reset form fields
    private void resetForm() {
        departmentField.clear();
        locationNameField.clear();
    }

    // Common alert method
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
