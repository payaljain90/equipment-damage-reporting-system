package org.equipment.controllers;

import java.net.URL;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ResourceBundle;

import org.equipment.utils.DBUtil;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class FeedbackScreenController implements Initializable {

    @FXML
    private TextArea feedbackTextArea;
    @FXML
    private Button submitBtn, cancelBtn;

    private String complaintCode; // complaint identifier passed from parent

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        submitBtn.setOnAction(e -> handleSubmit());
        cancelBtn.setOnAction(e -> handleCancel());
    }

    // called from parent before showing popup
    public void setComplaintCode(String complaintCode) {
        this.complaintCode = complaintCode;
        loadExistingFeedback();   //  load feedback immediately after complaintCode is set
    }

    private void loadExistingFeedback() {
        try {
            String sql = "SELECT user_feedback FROM complaints WHERE complaint_code = '" + complaintCode + "'";
            ResultSet rs = DBUtil.executeQuery(sql);

            if (rs != null && rs.next()) {
                String existingFeedback = rs.getString("user_feedback");

                if (existingFeedback != null && !existingFeedback.trim().isEmpty()) {
                    feedbackTextArea.setText(existingFeedback);
                    feedbackTextArea.setEditable(false);   // disable editing
                    submitBtn.setDisable(true);            // disable submit
                    showAlert(Alert.AlertType.INFORMATION, "Feedback already submitted for this complaint.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error loading existing feedback: " + e.getMessage());
        }
    }

    private void handleSubmit() {
        String feedback = feedbackTextArea.getText().trim();

        if (feedback.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Please enter your feedback before submitting.");
            return;
        }

        try {
            String sql = "UPDATE complaints SET user_feedback = '" + feedback.replace("'", "''") +
                         "', feedback_at = '" + Timestamp.valueOf(LocalDateTime.now()) +
                         "' WHERE complaint_code = '" + complaintCode + "'";

            int result = DBUtil.executeUpdate(sql);

            if (result > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Thank you for your feedback!");
                closeWindow();
            } else {
                showAlert(Alert.AlertType.ERROR, "Unable to save feedback. Please try again.");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error: " + ex.getMessage());
        }
    }

    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) feedbackTextArea.getScene().getWindow();
        stage.close();
    }

    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
