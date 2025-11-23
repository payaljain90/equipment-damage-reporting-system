package org.equipment.controllers;

import java.io.IOException;
import java.net.URL;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;
import java.time.format.DateTimeFormatter;

import org.equipment.models.Complaint;
import org.equipment.utils.DBUtil;
import org.equipment.utils.UserSession;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class MyComplaintsScreenController implements Initializable {

    @FXML
    private TableView<Complaint> complaintsTable;
    @FXML
    private TableColumn<Complaint, String> colID, colDate, colEquipment, colLocation, colUrgency, colStatus, colDescription;
    @FXML
    private TableColumn<Complaint, Void> colActions;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> statusFilter, categoryFilter;

    @FXML
    private Button resetFiltersBtn;

    @FXML
    private Pagination pagination;

    private ObservableList<Complaint> allComplaints = FXCollections.observableArrayList();
    private ObservableList<Complaint> filteredComplaints = FXCollections.observableArrayList();

    private final int ROWS_PER_PAGE = 10;

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTableColumns();
        loadStatusFilter();
        loadCategoryFilter();
        loadComplaints();

        setupSearchFilter();
        resetFiltersBtn.setOnAction(e -> resetFilters());
    }

    //  TABLE SETUP 
    private void setupTableColumns() {
        colID.setCellValueFactory(new PropertyValueFactory<>("complaintCode"));
        colDate.setCellValueFactory(cellData -> {
            if (cellData.getValue().getCreatedAt() != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    cellData.getValue().getCreatedAt().format(formatter)
                );
            } else {
                return new javafx.beans.property.SimpleStringProperty("");
            }
        });
        colEquipment.setCellValueFactory(new PropertyValueFactory<>("equipmentName"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("locationName"));
        colUrgency.setCellValueFactory(new PropertyValueFactory<>("urgency"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        addActionButtons();
    }

    //  LOAD DATA 
    private void loadComplaints() {
        allComplaints.clear();
        try {
        	String sql = "SELECT c.complaint_code, c.created_at, e.equipment_name, l.location_name, " +
                    "c.urgency, c.status, c.description " +  
                    "FROM complaints c " +
                    "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                    "JOIN locations l ON c.location_id = l.location_id " +
                    "WHERE c.username = '" + UserSession.getCurrentUser().getUsername() + "' " +
                    "ORDER BY c.created_at DESC";

            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) {
                Complaint complaint = new Complaint();
                complaint.setComplaintCode(rs.getString("complaint_code"));
                complaint.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                complaint.setEquipmentName(rs.getString("equipment_name"));
                complaint.setLocationName(rs.getString("location_name"));
                complaint.setUrgency(rs.getString("urgency"));
                complaint.setDescription(rs.getString("description"));
                complaint.setStatus(rs.getString("status"));
                allComplaints.add(complaint);
            }

            filteredComplaints.setAll(allComplaints);
            updatePagination();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error loading complaints: " + e.getMessage());
        }
    }

    //  FILTERS 
    private void loadStatusFilter() {
        statusFilter.setItems(FXCollections.observableArrayList(
                "All", "pending", "in_progress", "awaiting_feedback", "resolved"
        ));
        statusFilter.setValue("All");
        statusFilter.setOnAction(e -> applyFilters());
    }

    private void loadCategoryFilter() {
    	ObservableList<String> equipments = FXCollections.observableArrayList();
        equipments.add("All");
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT DISTINCT equipment_name FROM equipment");
            while (rs != null && rs.next()) {
                equipments.add(rs.getString("equipment_name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        categoryFilter.setItems(equipments);
        categoryFilter.setValue("All");
        categoryFilter.setOnAction(e -> applyFilters());
    }

    private void setupSearchFilter() {
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    private void applyFilters() {
        String searchText = searchField.getText().trim().toLowerCase();
        String selectedStatus = statusFilter.getValue();
        String selectedCategory = categoryFilter.getValue();

        filteredComplaints.setAll(allComplaints.filtered(c -> {
            boolean matchesSearch = c.getComplaintCode().toLowerCase().contains(searchText);
            boolean matchesStatus = selectedStatus.equals("All") || c.getStatus().equalsIgnoreCase(selectedStatus);
            boolean matchesCategory = selectedCategory.equals("All") || c.getEquipmentName().equalsIgnoreCase(selectedCategory);
            return matchesSearch && matchesStatus && matchesCategory;
        }));

        updatePagination();
    }

    private void resetFilters() {
        searchField.clear();
        statusFilter.setValue("All");
        categoryFilter.setValue("All");
        filteredComplaints.setAll(allComplaints);
        updatePagination();
    }

    // PAGINATION
    private void updatePagination() {
        int pageCount = (int) Math.ceil((double) filteredComplaints.size() / ROWS_PER_PAGE);
        pagination.setPageCount(Math.max(pageCount, 1));
        pagination.setPageFactory(this::createPage);
    }

    private TableView<Complaint> createPage(int pageIndex) {
        int fromIndex = pageIndex * ROWS_PER_PAGE;
        int toIndex = Math.min(fromIndex + ROWS_PER_PAGE, filteredComplaints.size());
        complaintsTable.setItems(FXCollections.observableArrayList(filteredComplaints.subList(fromIndex, toIndex)));
        return complaintsTable;
    }

    //  ACTION BUTTONS 
    private void addActionButtons() {
        colActions.setCellFactory(param -> new TableCell<Complaint, Void>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Delete");
            private final Button feedbackBtn = new Button("Feedback");
            private final HBox box = new HBox(8, editBtn, deleteBtn, feedbackBtn);

            {
                editBtn.setStyle("-fx-background-color:#3b82f6; -fx-text-fill:white; -fx-background-radius:6;");
                deleteBtn.setStyle("-fx-background-color:#ef4444; -fx-text-fill:white; -fx-background-radius:6;");
                feedbackBtn.setStyle("-fx-background-color:#10b981; -fx-text-fill:white; -fx-background-radius:6;");

                editBtn.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
                feedbackBtn.setOnAction(e -> handleFeedback(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }

                Complaint complaint = getTableView().getItems().get(getIndex());
                String status = complaint.getStatus();

                // Disable/enable buttons based on status
                feedbackBtn.setVisible("awaiting_feedback".equalsIgnoreCase(status));
                deleteBtn.setDisable(!"pending".equalsIgnoreCase(status));
                editBtn.setDisable(!"pending".equalsIgnoreCase(status));

                setGraphic(box);
            }
        });
    }

    //  ACTION HANDLERS 
    private void handleEdit(Complaint complaint) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/RegisterComplaint.fxml"));
            Parent root = loader.load();

            // Get controller and pass complaint data
            RegisterComplaintScreenController controller = loader.getController();
            controller.setComplaintToEdit(complaint);

            // Create popup stage
            Stage popupStage = new Stage();
            popupStage.setTitle("Edit Complaint");
            popupStage.initModality(Modality.APPLICATION_MODAL); // block only this popup
            popupStage.initStyle(StageStyle.DECORATED); // or TRANSPARENT if you want overlay look
            popupStage.setScene(new Scene(root));

            popupStage.showAndWait();

            // Refresh after close
            loadComplaints();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error opening edit window: " + e.getMessage());
        }
    }


    private void handleDelete(Complaint complaint) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete complaint " + complaint.getComplaintCode() + "?",
                ButtonType.YES, ButtonType.NO);
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            String sql = "DELETE FROM complaints WHERE complaint_code = '" + complaint.getComplaintCode() + "'";
            int result = DBUtil.executeUpdate(sql);
            if (result > 0) {
                allComplaints.remove(complaint);
                applyFilters();
                showAlert(Alert.AlertType.INFORMATION, "Complaint deleted successfully.");
            }
        }
    }

    private void handleFeedback(Complaint complaint) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/Feedback.fxml"));
            Parent root = loader.load();

            FeedbackScreenController controller = loader.getController();
            controller.setComplaintCode(complaint.getComplaintCode());

            Stage popupStage = new Stage();
            popupStage.setTitle("Submit Feedback");
            popupStage.initModality(Modality.APPLICATION_MODAL);
            popupStage.initStyle(StageStyle.DECORATED);
            popupStage.setScene(new Scene(root));

            popupStage.showAndWait();

            loadComplaints(); // Refresh after feedback submission
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error opening feedback window: " + e.getMessage());
        }
    }


    //  UTILS 
    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
