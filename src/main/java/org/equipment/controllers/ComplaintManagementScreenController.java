package org.equipment.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import org.equipment.models.Complaint;
import org.equipment.utils.DBUtil;

import java.io.FileOutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.itextpdf.text.*;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.pdf.*;

public class ComplaintManagementScreenController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> departmentCombo;
    @FXML private ComboBox<String> statusCombo;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private Button applyFilterBtn;
    @FXML private Button resetFilterBtn;
    @FXML private Button exportPdfBtn;
    @FXML private Button exportExcelBtn;
    @FXML private Label totalComplaintsLabel;

    @FXML private TableView<Complaint> complaintTable;
    @FXML private TableColumn<Complaint, String> colComplaintId;
    @FXML private TableColumn<Complaint, String> colEquipmentName;
    @FXML private TableColumn<Complaint, String> colUrgency;
    @FXML private TableColumn<Complaint, String> colDepartment;
    @FXML private TableColumn<Complaint, String> colLocation;
    @FXML private TableColumn<Complaint, String> colDate;
    @FXML private TableColumn<Complaint, String> colStatus;
    @FXML private TableColumn<Complaint, Void> colActions;

    @FXML private Pagination pagination;
    @FXML private VBox dynamicChartContainer;

    private static final int PAGE_SIZE = 10;
    private int totalRows = 0;

    @FXML
    public void initialize() {
        loadDepartments();

        statusCombo.getItems().addAll("All", "pending", "in_progress", "awaiting_feedback", "resolved");
        statusCombo.getSelectionModel().selectFirst();

        setupTableColumns();

        pagination.setPageFactory(this::createPage);

        applyFilterBtn.setOnAction(e -> refreshPagination());
        resetFilterBtn.setOnAction(e -> {
            searchField.clear();
            departmentCombo.getSelectionModel().selectFirst();
            statusCombo.getSelectionModel().selectFirst();
            fromDatePicker.setValue(null);
            toDatePicker.setValue(null);
            refreshPagination();
        });

        exportPdfBtn.setOnAction(e -> exportPdf(fetchAllFilteredData()));
        exportExcelBtn.setOnAction(e -> exportExcel(fetchAllFilteredData()));

        refreshPagination();
    }

    private void loadDepartments() {
        departmentCombo.getItems().clear();
        departmentCombo.getItems().add("All");
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT DISTINCT department FROM locations ORDER BY department");
            while (rs != null && rs.next()) {
                departmentCombo.getItems().add(rs.getString("department"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        departmentCombo.getSelectionModel().selectFirst();
    }

    private void setupTableColumns() {
        colComplaintId.setCellValueFactory(new PropertyValueFactory<>("complaintCode"));
        colEquipmentName.setCellValueFactory(new PropertyValueFactory<>("equipmentName"));
        colUrgency.setCellValueFactory(new PropertyValueFactory<>("urgency"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("locationName"));

        colDate.setCellValueFactory(cellData -> {
            LocalDateTime dt = cellData.getValue().getCreatedAt();
            String str = dt != null ? dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : "";
            return javafx.beans.property.SimpleStringProperty.stringExpression(
                    javafx.beans.binding.Bindings.createStringBinding(() -> str));
        });

        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        addActionButtonsToTable();
    }

    private void addActionButtonsToTable() {
        TableColumn<Complaint, Void> actionCol = colActions;

        Callback<TableColumn<Complaint, Void>, TableCell<Complaint, Void>> cellFactory =
                new Callback<TableColumn<Complaint, Void>, TableCell<Complaint, Void>>() {
                    @Override
                    public TableCell<Complaint, Void> call(final TableColumn<Complaint, Void> param) {
                        return new TableCell<Complaint, Void>() {
                            private final Button btn = new Button("View / Update");

                            {
                                btn.setStyle("-fx-background-radius: 8; -fx-padding: 6 10;");
                                btn.setOnAction(e -> {
                                    Complaint c = getTableView().getItems().get(getIndex());
                                    if (c != null) {
                                        showComplaintDetailAndUpdate(c);
                                    }
                                });
                            }

                            @Override
                            protected void updateItem(Void item, boolean empty) {
                                super.updateItem(item, empty);
                                if (empty) {
                                    setGraphic(null);
                                } else {
                                    setGraphic(btn);
                                }
                            }
                        };
                    }
                };

        actionCol.setCellFactory(cellFactory);
    }



    private Node createPage(int pageIndex) {
        int offset = pageIndex * PAGE_SIZE;
        ObservableList<Complaint> pageData = fetchPage(offset, PAGE_SIZE);
        complaintTable.setItems(pageData);
        return complaintTable;
    }

    private void refreshPagination() {
        totalRows = countFilteredRows();
        int pageCount = (int) Math.ceil((double) Math.max(totalRows, 1) / PAGE_SIZE);
        pagination.setPageCount(Math.max(pageCount, 1));
        pagination.setCurrentPageIndex(0);
        createPage(0);
        totalComplaintsLabel.setText("Total Complaints: " + totalRows);
    }

    private String buildFilterWhereClause() {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");

        String search = (searchField.getText() != null) ? searchField.getText().trim() : "";
        if (!search.isEmpty()) {
            String s = search.replace("'", "''");
            where.append(" AND (c.complaint_code LIKE '%").append(s)
                 .append("%' OR e.equipment_name LIKE '%").append(s)
                 .append("%' OR c.description LIKE '%").append(s).append("%')");
        }

        String dept = departmentCombo.getValue();
        if (dept != null && !"All".equals(dept)) {
            where.append(" AND l.department = '").append(dept.replace("'", "''")).append("'");
        }

        String status = statusCombo.getValue();
        if (status != null && !"All".equals(status)) {
            where.append(" AND c.status = '").append(status).append("'");
        }

        LocalDate from = fromDatePicker.getValue();
        if (from != null) {
            where.append(" AND c.created_at >= '").append(from).append(" 00:00:00' ");
        }
        LocalDate to = toDatePicker.getValue();
        if (to != null) {
            where.append(" AND c.created_at <= '").append(to).append(" 23:59:59' ");
        }

        return where.toString();
    }

    private int countFilteredRows() {
        String sql = "SELECT COUNT(*) AS cnt FROM complaints c " +
                "JOIN locations l ON c.location_id = l.location_id " +
                "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                "JOIN users u ON c.username = u.username " +
                buildFilterWhereClause();
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            if (rs != null && rs.next()) {
                return rs.getInt("cnt");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    private ObservableList<Complaint> fetchPage(int offset, int limit) {
        ObservableList<Complaint> list = FXCollections.observableArrayList();
        String sql = "SELECT c.*, e.equipment_name, l.location_name, l.department, u.name AS user_name " +
                "FROM complaints c " +
                "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                "JOIN locations l ON c.location_id = l.location_id " +
                "JOIN users u ON c.username = u.username " +
                buildFilterWhereClause() + " ORDER BY c.created_at DESC LIMIT " + limit + " OFFSET " + offset;
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) list.add(mapResultSetToComplaint(rs));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    private ObservableList<Complaint> fetchAllFilteredData() {
        ObservableList<Complaint> list = FXCollections.observableArrayList();
        String sql = "SELECT c.*, e.equipment_name, l.location_name, l.department, u.name AS user_name " +
                "FROM complaints c " +
                "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                "JOIN locations l ON c.location_id = l.location_id " +
                "JOIN users u ON c.username = u.username " +
                buildFilterWhereClause() + " ORDER BY c.created_at DESC";
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) list.add(mapResultSetToComplaint(rs));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    private Complaint mapResultSetToComplaint(ResultSet rs) throws SQLException {
        Complaint c = new Complaint();
        c.setComplaintId(rs.getInt("complaint_id"));
        c.setComplaintCode(rs.getString("complaint_code"));
        c.setUsername(rs.getString("username"));
        c.setEquipmentId(rs.getInt("equipment_id"));
        c.setLocationId(rs.getInt("location_id"));
        c.setDescription(rs.getString("description"));
        c.setUrgency(rs.getString("urgency"));
        c.setStatus(rs.getString("status"));
        if (rs.getTimestamp("created_at") != null)
            c.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        c.setEquipmentName(rs.getString("equipment_name"));
        c.setLocationName(rs.getString("location_name"));
        c.setDepartment(rs.getString("department"));
        return c;
    }

    // --- Export PDF with Urgency Column ---
    private void exportPdf(ObservableList<Complaint> data) {
        try {
            String desktop = System.getProperty("user.home") + "/Desktop";
            String fileName = desktop + "/Complaints_Report_" + LocalDate.now() + ".pdf";

            Document document = new Document();
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Paragraph title = new Paragraph("Complaints Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph("Generated: " + LocalDate.now()));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            table.setSpacingBefore(10f);

            String[] cols = {"ID", "Code", "Equipment", "Department", "Urgency", "Status", "Created At"};
            for (String h : cols) {
                PdfPCell cell = new PdfPCell(new Phrase(h));
                cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            for (Complaint c : data) {
                table.addCell(String.valueOf(c.getComplaintId()));
                table.addCell(nvl(c.getComplaintCode()));
                table.addCell(nvl(c.getEquipmentName()));
                table.addCell(nvl(c.getDepartment()));
                table.addCell(nvl(c.getUrgency()));
                table.addCell(nvl(c.getStatus()));
                table.addCell(c.getCreatedAt() == null ? "" : c.getCreatedAt().format(dtf));
            }

            document.add(table);
            document.close();

            showInfo("✅ PDF exported successfully to Desktop:\n" + fileName);

        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error exporting PDF: " + ex.getMessage());
        }
    }

    // --- Export Excel with Urgency Column ---
    private void exportExcel(ObservableList<Complaint> data) {
        String desktop = System.getProperty("user.home") + "/Desktop";
        String fileName = desktop + "/Complaints_Report_" + LocalDate.now() + ".xlsx";

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Complaints");

        String[] cols = {"ID", "Code", "Equipment", "Department", "Urgency", "Status", "Created At"};
        Row header = sheet.createRow(0);
        CellStyle hStyle = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font fh = workbook.createFont();
        fh.setBold(true);
        hStyle.setFont(fh);

        for (int i = 0; i < cols.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(cols[i]);
            cell.setCellStyle(hStyle);
        }

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        int r = 1;
        for (Complaint c : data) {
            Row row = sheet.createRow(r++);
            row.createCell(0).setCellValue(c.getComplaintId());
            row.createCell(1).setCellValue(nvl(c.getComplaintCode()));
            row.createCell(2).setCellValue(nvl(c.getEquipmentName()));
            row.createCell(3).setCellValue(nvl(c.getDepartment()));
            row.createCell(4).setCellValue(nvl(c.getUrgency()));
            row.createCell(5).setCellValue(nvl(c.getStatus()));
            row.createCell(6).setCellValue(c.getCreatedAt() == null ? "" : c.getCreatedAt().format(dtf));
        }

        for (int i = 0; i < cols.length; i++) sheet.autoSizeColumn(i);

        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            workbook.write(fos);
            showInfo("✅ Excel exported successfully to Desktop:\n" + fileName);
        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error exporting Excel: " + ex.getMessage());
        } finally {
            try { workbook.close(); } catch (Exception ignored) {}
        }
    }

    private String nvl(String s) {
        return (s == null) ? "" : s;
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void showComplaintDetailAndUpdate(Complaint c) {
        String sql = "SELECT c.*, e.category, u.name AS user_name " +
                     "FROM complaints c " +
                     "JOIN equipment e ON c.equipment_id = e.equipment_id " +
                     "JOIN users u ON c.username = u.username " +
                     "WHERE c.complaint_id = " + c.getComplaintId();

        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            if (rs != null && rs.next()) {

                // === Fetch full details ===
                String category = rs.getString("category");
                String userFullName = rs.getString("user_name");
                String feedback = rs.getString("user_feedback");
                java.sql.Timestamp fbAt = rs.getTimestamp("feedback_at");
                LocalDateTime feedbackAt = (fbAt != null) ? fbAt.toLocalDateTime() : null;

                // === Dialog Setup ===
                Dialog<Void> dialog = new Dialog<>();
                dialog.setTitle("Complaint Details & Update");
                dialog.setHeaderText(null);
                dialog.getDialogPane().setPrefSize(720, 700); // width = 720, height < 800
                dialog.getDialogPane().setMaxHeight(700);
                dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
                dialog.getDialogPane().setStyle("-fx-background-radius: 12; -fx-padding: 15;");

                // === Complaint Information Card ===
                Label titleLabel = new Label("🧾 Complaint Information");
                titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

                TextArea descArea = new TextArea(c.getDescription() != null ? c.getDescription() : "N/A");
                descArea.setWrapText(true);
                descArea.setEditable(false);
                descArea.setPrefRowCount(4);
                descArea.setStyle("-fx-font-size: 13px; -fx-background-radius: 8; -fx-control-inner-background: #ffffff;");

                VBox complaintBox = new VBox(8,
                    titleLabel,
                    new Label("Complaint ID: " + c.getComplaintId()),
                    new Label("Complaint Code: " + c.getComplaintCode()),
                    new Label("Equipment: " + c.getEquipmentName()),
                    new Label("Category: " + (category != null ? category : "N/A")),
                    new Label("Department: " + c.getDepartment()),
                    new Label("Location: " + c.getLocationName()),
                    new Label("Urgency: " + c.getUrgency()),
                    new Label("Description:"),
                    descArea
                );
                complaintBox.setStyle("-fx-background-color: #f9fafb; -fx-padding: 15; -fx-background-radius: 12;");

                // === Submitted By Card ===
                VBox userBox = new VBox(8,
                    lblTitle("👤 Submitted By"),
                    new Label("Full Name: " + (userFullName != null ? userFullName : "N/A")),
                    new Label("Username: " + c.getUsername())
                );
                userBox.setStyle("-fx-background-color: #e2e8f0; -fx-padding: 15; -fx-background-radius: 12;");

                // === Feedback Information Card ===
                VBox feedbackBox = new VBox(8,
                    lblTitle("💬 Feedback Information"),
                    new Label("Feedback: " + ((feedback != null && !feedback.isEmpty()) ? feedback : "No feedback yet")),
                    new Label("Feedback Date: " + (feedbackAt != null
                            ? feedbackAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                            : "N/A"))
                );
                feedbackBox.setStyle("-fx-background-color: #fef9c3; -fx-padding: 15; -fx-background-radius: 12;");

                // === Status Update Section ===
                Label statusLabel = lblTitle("🔄 Update Status");

                ComboBox<String> statusComboBox = new ComboBox<>();
                statusComboBox.getItems().addAll("pending", "in_progress", "awaiting_feedback", "resolved", "rejected");
                statusComboBox.setValue(c.getStatus());
                statusComboBox.setPrefWidth(200);

                Button updateBtn = new Button("Update");
                updateBtn.setStyle("-fx-background-color: #1e293b; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 8 18;");

                updateBtn.setOnAction(e -> {
                    String newStatus = statusComboBox.getValue();
                    if (!newStatus.equals(c.getStatus())) {
                        try {
                            boolean success = updateComplaintStatus(c.getComplaintId(), newStatus);
                            if (success) {
                                c.setStatus(newStatus);
                                dialog.close();
                                showInfoAlert("Status Updated", "Complaint status updated to: " + newStatus);
                                refreshPagination();
                            } else {
                                showErrorAlert("Error", "Failed to update status. Please try again.");
                            }
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            showErrorAlert("Database Error", ex.getMessage());
                        }
                    } else {
                        showInfoAlert("No Change", "Status is already set to: " + newStatus);
                    }
                });

                HBox updateBox = new HBox(10, new Label("Status:"), statusComboBox, updateBtn);
                updateBox.setAlignment(Pos.CENTER_LEFT);

                VBox statusBox = new VBox(8, statusLabel, updateBox);
                statusBox.setStyle("-fx-background-color: #dcfce7; -fx-padding: 15; -fx-background-radius: 12;");

                // === Combine All Sections ===
                VBox allContent = new VBox(15, complaintBox, userBox, feedbackBox, statusBox);
                allContent.setStyle("-fx-padding: 10 20 20 20; -fx-font-size: 13px;");

                // === ScrollPane (for overflow) ===
                ScrollPane scrollPane = new ScrollPane(allContent);
                scrollPane.setFitToWidth(true);
                scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                scrollPane.setPrefViewportHeight(550); // visible area < 800
                scrollPane.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");

                dialog.getDialogPane().setContent(scrollPane);
                dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
                dialog.showAndWait();
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            showErrorAlert("Error", "Failed to fetch complaint details: " + ex.getMessage());
        }
    }


    // helper for section title
    private Label lblTitle(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-padding: 5 0 3 0;");
        return l;
    }

    
    private boolean updateComplaintStatus(int complaintId, String newStatus) throws SQLException {
        String sql = "UPDATE complaints SET status = '" + newStatus + "' WHERE complaint_id = " + complaintId;
        int rows = DBUtil.executeUpdate(sql);
		return rows > 0;
    }

    private void showInfoAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }

    private void showErrorAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }



}
