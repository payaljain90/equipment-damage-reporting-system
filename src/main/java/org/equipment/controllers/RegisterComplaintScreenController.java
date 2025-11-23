package org.equipment.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.equipment.utils.CodeGenerator;
import org.equipment.utils.DBUtil;
import org.equipment.utils.UserSession;
import org.equipment.models.Complaint;
import org.equipment.models.User;

import java.sql.ResultSet;
import java.sql.SQLException;

public class RegisterComplaintScreenController {

    @FXML
    private ComboBox<String> equipmentComboBox;

    @FXML
    private ComboBox<String> locationComboBox;

    @FXML
    private TextArea descriptionTextArea;

    @FXML
    private RadioButton lowUrgency, mediumUrgency, highUrgency;

    @FXML
    private ToggleGroup urgencyGroup;

    @FXML
    private Button submitButton;

    @FXML
    private Label fileLabel;  // currently unused

    public void initialize() {
        loadEquipment();
        loadLocations();

        submitButton.setOnAction(e -> submitComplaint());
    }
    
    private Complaint complaintToEdit = null;

    public void setComplaintToEdit(Complaint complaint) {
        this.complaintToEdit = complaint;
        if (complaint != null) {
            // Pre-fill values
            equipmentComboBox.setValue(complaint.getEquipmentName());
            locationComboBox.setValue(complaint.getLocationName());
            descriptionTextArea.setText(complaint.getDescription());

            String urgency = complaint.getUrgency();
            if ("Low".equalsIgnoreCase(urgency)) lowUrgency.setSelected(true);
            else if ("Medium".equalsIgnoreCase(urgency)) mediumUrgency.setSelected(true);
            else if ("High".equalsIgnoreCase(urgency)) highUrgency.setSelected(true);

            submitButton.setText("Update Complaint");
            
            System.out.println("Description fetched: " + complaint.getDescription());

        }
    }


    // Load equipment names
    private void loadEquipment() {
        ObservableList<String> equipmentList = FXCollections.observableArrayList();
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT equipment_name FROM equipment");
            while (rs != null && rs.next()) {
                equipmentList.add(rs.getString("equipment_name"));
            }
            equipmentComboBox.setItems(equipmentList);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Load locations
    private void loadLocations() {
        ObservableList<String> locationList = FXCollections.observableArrayList();
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT location_name FROM locations where status='active' ");
            while (rs != null && rs.next()) {
                locationList.add(rs.getString("location_name"));
            }
            locationComboBox.setItems(locationList);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Submit complaint
    private void submitComplaint() {
        String equipmentName = equipmentComboBox.getValue();
        String locationName = locationComboBox.getValue();
        String description = descriptionTextArea.getText();

        if (equipmentName == null || locationName == null || description.isEmpty()) {
            showAlert("Error", "Please fill in all fields before submitting.");
            return;
        }

        String urgency = "Low";
        if (mediumUrgency.isSelected()) urgency = "Medium";
        else if (highUrgency.isSelected()) urgency = "High";

        try {
            // Fetch location and equipment IDs
            ResultSet rs = DBUtil.executeQuery("SELECT location_id FROM locations WHERE location_name = '" + locationName + "'");
            int locationId = rs != null && rs.next() ? rs.getInt("location_id") : 0;

            rs = DBUtil.executeQuery("SELECT equipment_id FROM equipment WHERE equipment_name = '" + equipmentName + "'");
            int equipmentId = rs != null && rs.next() ? rs.getInt("equipment_id") : 0;

            if (complaintToEdit == null) {
                // ===== INSERT new complaint =====
                String complaintCode = org.equipment.utils.CodeGenerator.generateComplaintCode();
                String username = UserSession.getCurrentUser().getUsername();
                String insert = "INSERT INTO complaints (complaint_code, username, equipment_id, location_id, description, urgency) " +
                        "VALUES ('" + complaintCode + "', '" + username + "', " + equipmentId + ", " + locationId + ", '" + description + "', '" + urgency + "')";
                DBUtil.executeUpdate(insert);
                showAlert("Success", "Complaint submitted successfully! Code: " + complaintCode);
            } else {
                // ===== UPDATE existing complaint =====
                String update = "UPDATE complaints SET equipment_id=" + equipmentId +
                        ", location_id=" + locationId +
                        ", description='" + description + "', urgency='" + urgency +
                        "' WHERE complaint_code='" + complaintToEdit.getComplaintCode() + "'";
                DBUtil.executeUpdate(update);
                showAlert("Success", "Complaint updated successfully!");
                
            }

            clearForm();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Database error: " + e.getMessage());
        }
    }


    private void clearForm() {
        equipmentComboBox.setValue(null);
        locationComboBox.setValue(null);
        descriptionTextArea.clear();
        lowUrgency.setSelected(true);
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
