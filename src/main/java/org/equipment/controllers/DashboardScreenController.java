package org.equipment.controllers;

import java.net.URL;
import java.sql.ResultSet;
import java.util.ResourceBundle;

import org.equipment.models.Complaint;
import org.equipment.models.User;
import org.equipment.screen.DashboardScreen;
import org.equipment.screen.LoginScreen;
import org.equipment.utils.DBUtil;
import org.equipment.utils.UserSession;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class DashboardScreenController implements Initializable {

    @FXML
    private Circle avatarCircle;

    @FXML
    private Label initialsLabel, welcomeLabel, pendingCount, progressCount, awaitingCount, resolvedCount;

    @FXML
    private VBox contentArea;

    @FXML
    private TableView<Complaint> complaintsTable;

    @FXML
    private TableColumn<Complaint, String> complaintCodeCol;

    @FXML
    private TableColumn<Complaint, String> equipmentNameCol;

    @FXML
    private TableColumn<Complaint, String> locationCol;

    @FXML
    private TableColumn<Complaint, String> descriptionCol;

    @FXML
    private TableColumn<Complaint, String> statusCol;
    
    @FXML
    private TableColumn<Complaint, String> urgencyCol;

    private ObservableList<Complaint> complaintList = FXCollections.observableArrayList();
    private User loggedUser;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loggedUser = UserSession.getCurrentUser();

        if (loggedUser == null) {
            showAlert(Alert.AlertType.ERROR, "Session expired! Please log in again.");
            new LoginScreen().show();
            return;
        }

        setUserInfo();
        setupTableColumns();
        loadComplaintCounts();
        loadRecentComplaints();
    }

    private void setUserInfo() {
        String[] nameParts = loggedUser.getName().split(" ");
        String firstName = nameParts[0];
        String lastName = (nameParts.length > 1) ? nameParts[1] : "";
        String initials = ("" + firstName.charAt(0) + (lastName.isEmpty() ? "" : lastName.charAt(0))).toUpperCase();

        initialsLabel.setText(initials);
        welcomeLabel.setText("Welcome, " + firstName);
        avatarCircle.setFill(Color.web("#3b82f6"));
    }

    private void setupTableColumns() {
        complaintCodeCol.setCellValueFactory(new PropertyValueFactory<>("complaintCode"));
        equipmentNameCol.setCellValueFactory(new PropertyValueFactory<>("equipmentName"));
        locationCol.setCellValueFactory(new PropertyValueFactory<>("locationName"));
        descriptionCol.setCellValueFactory(new PropertyValueFactory<>("description"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        urgencyCol.setCellValueFactory(new PropertyValueFactory<>("urgency"));
    }

    private void loadComplaintCounts() {
        try {
            String sql = "SELECT status, COUNT(*) AS count FROM complaints " +
                         "WHERE username = '" + loggedUser.getUsername() + "' GROUP BY status";
            ResultSet rs = DBUtil.executeQuery(sql);

            int pending = 0, progress = 0, awaiting = 0, resolved = 0;

            while (rs != null && rs.next()) {
                String status = rs.getString("status");
                int count = rs.getInt("count");

                if ("pending".equals(status)) {
                    pending = count;
                } else if ("in_progress".equals(status)) {
                    progress = count;
                } else if ("awaiting_feedback".equals(status)) {
                    awaiting = count;
                } else if ("resolved".equals(status)) {
                    resolved = count;
                }
            }

            pendingCount.setText(String.valueOf(pending));
            progressCount.setText(String.valueOf(progress));
            awaitingCount.setText(String.valueOf(awaiting));
            resolvedCount.setText(String.valueOf(resolved));

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error loading complaint counts: " + e.getMessage());
        }
    }

    private void loadRecentComplaints() {
        complaintList.clear();
        try {
            String sql = "SELECT c.complaint_code, e.equipment_name, l.location_name, " +
                         "c.description, c.urgency, c.status " +
                         "FROM complaints c " +
                         "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                         "JOIN locations l ON c.location_id = l.location_id " +
                         "WHERE c.username = '" + loggedUser.getUsername() + "' " +
                         "ORDER BY c.created_at DESC " +
                         "LIMIT 10";

            ResultSet rs = DBUtil.executeQuery(sql);

            while (rs != null && rs.next()) {
                Complaint c = new Complaint();
                c.setComplaintCode(rs.getString("complaint_code"));
                c.setEquipmentName(rs.getString("equipment_name"));
                c.setLocationName(rs.getString("location_name"));
                c.setDescription(rs.getString("description"));
                c.setStatus(rs.getString("status"));
                c.setUrgency(rs.getString("urgency"));
                complaintList.add(c);
            }

            complaintsTable.setItems(complaintList);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error loading recent complaints: " + e.getMessage());
        }
    }

    // BUTTON HANDLERS - onAction
    @FXML private void handleDashboardClick() { reloadDashboard(); }
    @FXML private void handleRegisterComplaintClick() { loadCenterContent("/fxml/RegisterComplaint.fxml"); }
    @FXML private void handleMyComplaintsClick() { loadCenterContent("/fxml/MyComplaints.fxml"); }
    @FXML private void handleProfileClick() { loadCenterContent("/fxml/Profile.fxml"); }
    @FXML private void handleAboutClick() { loadCenterContent("/fxml/About.fxml"); }
    @FXML private void handleLogoutClick() {
        UserSession.clearSession();
        new LoginScreen().show();
    }

    // Helper Method
    private void loadCenterContent(String fxmlPath) {
        try {
            Parent pane = FXMLLoader.load(getClass().getResource(fxmlPath));
            contentArea.getChildren().setAll(pane);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Unable to load screen: " + e.getMessage());
        }
    }

    private void reloadDashboard() {
        new DashboardScreen().show();
    }

    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
