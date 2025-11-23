package org.equipment.controllers;

import org.equipment.utils.DBUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

public class AddEquipmentScreenController {

    @FXML
    private TextField equipmentNameField;

    @FXML
    private TextField categoryField;

    @FXML
    private Button saveButton;

    @FXML
    private Button resetButton;

    @FXML
    public void initialize() {
        // Save button action
        saveButton.setOnAction(e -> saveEquipment());

        // Reset button action
        resetButton.setOnAction(e -> resetForm());
    }

    // Save new equipment to DB
    private void saveEquipment() {
        String equipmentName = equipmentNameField.getText().trim();
        String category = categoryField.getText().trim();

        if (equipmentName.isEmpty() || category.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validation Error", "Please fill all fields.");
            return;
        }

        try {
            // Default status is 'active', assigned_admin can be null or empty
            String query = "INSERT INTO equipment (equipment_name, category, assigned_admin, status) VALUES ('"
                    + equipmentName.replace("'", "''") + "', '"
                    + category.replace("'", "''") + "', NULL, 'active')";

            int rows = DBUtil.executeUpdate(query);
            if (rows > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Equipment added successfully!");
                resetForm();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to add equipment.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "An error occurred: " + ex.getMessage());
        }
    }

    // Reset form fields
    private void resetForm() {
        equipmentNameField.clear();
        categoryField.clear();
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
