package org.equipment.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import org.equipment.models.Location;
import org.equipment.utils.DBUtil;
import com.itextpdf.text.*;
import com.itextpdf.text.Font;
import com.itextpdf.text.pdf.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class ViewLocationsScreenController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> departmentCombo;
    @FXML private Button applyFilterBtn;
    @FXML private Button resetFilterBtn;
    @FXML private Button exportPdfBtn;
    @FXML private Button exportExcelBtn;
    @FXML private Label totalLocationsLabel;
    @FXML private TableView<Location> locationTable;
    @FXML private TableColumn<Location, Integer> colLocationId;
    @FXML private TableColumn<Location, String> colDepartment;
    @FXML private TableColumn<Location, String> colLocationName;
    @FXML private TableColumn<Location, String> colStatus;
    @FXML private TableColumn<Location, Void> colActions;
    @FXML private Pagination pagination;

    private static final int PAGE_SIZE = 10;
    private int totalRows = 0;

    @FXML
    public void initialize() {
        loadDepartments();
        setupTableColumns();

        pagination.setPageFactory(this::createPage);

        applyFilterBtn.setOnAction(e -> refreshPagination());
        resetFilterBtn.setOnAction(e -> {
            searchField.clear();
            departmentCombo.getSelectionModel().selectFirst();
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
        colLocationId.setCellValueFactory(new PropertyValueFactory<>("locationId"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colLocationName.setCellValueFactory(new PropertyValueFactory<>("locationName"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        addActionButtonsToTable();
    }

    private void addActionButtonsToTable() {
        Callback<TableColumn<Location, Void>, TableCell<Location, Void>> cellFactory =
            new Callback<TableColumn<Location, Void>, TableCell<Location, Void>>() {
                @Override
                public TableCell<Location, Void> call(final TableColumn<Location, Void> param) {
                    return new TableCell<Location, Void>() {
                        private final Button editBtn = new Button("Edit");
                        private final Button deleteBtn = new Button("Delete");
                        private final HBox pane = new HBox(10, editBtn, deleteBtn);

                        {
                            pane.setAlignment(Pos.CENTER);
                            editBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 4 10;");
                            deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 4 10;");

                            editBtn.setOnAction(e -> {
                                Location loc = getTableView().getItems().get(getIndex());
                                if (loc != null)
									try {
										showEditDialog(loc);
									} catch (SQLException e1) {
										// TODO Auto-generated catch block
										e1.printStackTrace();
									}
                            });

                            deleteBtn.setOnAction(e -> {
                                Location loc = getTableView().getItems().get(getIndex());
                                if (loc != null)
									try {
										deleteLocation(loc);
									} catch (SQLException e1) {
										// TODO Auto-generated catch block
										e1.printStackTrace();
									}
                            });
                        }

                        @Override
                        protected void updateItem(Void item, boolean empty) {
                            super.updateItem(item, empty);
                            if (empty) {
                                setGraphic(null);
                            } else {
                                setGraphic(pane);
                            }
                        }
                    };
                }
            };

        colActions.setCellFactory(cellFactory);
    }


    private Node createPage(int pageIndex) {
        int offset = pageIndex * PAGE_SIZE;
        ObservableList<Location> pageData = fetchPage(offset, PAGE_SIZE);
        locationTable.setItems(pageData);
        return locationTable;
    }

    private void refreshPagination() {
        totalRows = countFilteredRows();
        int pageCount = (int) Math.ceil((double) Math.max(totalRows, 1) / PAGE_SIZE);
        pagination.setPageCount(Math.max(pageCount, 1));
        pagination.setCurrentPageIndex(0);
        createPage(0);
        totalLocationsLabel.setText("Total Locations: " + totalRows);
    }

    private String buildFilterWhereClause() {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        String search = searchField.getText() != null ? searchField.getText().trim() : "";
        if (!search.isEmpty()) {
            where.append(" AND (location_name LIKE '%").append(search.replace("'", "''"))
                    .append("%' OR department LIKE '%").append(search.replace("'", "''")).append("%')");
        }
        String dept = departmentCombo.getValue();
        if (dept != null && !"All".equals(dept)) {
            where.append(" AND department = '").append(dept.replace("'", "''")).append("'");
        }
        return where.toString();
    }

    private int countFilteredRows() {
        try {
            String sql = "SELECT COUNT(*) AS cnt FROM locations" + buildFilterWhereClause();
            ResultSet rs = DBUtil.executeQuery(sql);
            if (rs != null && rs.next()) return rs.getInt("cnt");
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    private ObservableList<Location> fetchPage(int offset, int limit) {
        ObservableList<Location> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM locations" + buildFilterWhereClause() +
                     " ORDER BY location_id DESC LIMIT " + limit + " OFFSET " + offset;
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) {
                list.add(mapResultSetToLocation(rs));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    private ObservableList<Location> fetchAllFilteredData() {
        ObservableList<Location> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM locations" + buildFilterWhereClause() + " ORDER BY location_id DESC";
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) list.add(mapResultSetToLocation(rs));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    private Location mapResultSetToLocation(ResultSet rs) throws SQLException {
        return new Location(
                rs.getInt("location_id"),
                rs.getString("department"),
                rs.getString("location_name"),
                rs.getString("status")
        );
    }

    // === Delete Location ===
    private void deleteLocation(Location loc) throws SQLException {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to delete location: " + loc.getLocationName() + "?");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            int rows = DBUtil.executeUpdate("update locations set status='inactive' WHERE location_id = " + loc.getLocationId());
			if (rows > 0) {
			    showInfo("✅ Location deleted successfully!");
			    refreshPagination();
			}
        }
    }

    // === Edit Location Dialog ===
    private void showEditDialog(Location loc) throws SQLException {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Location");
        dialog.getDialogPane().setPrefSize(400, 300);
        dialog.getDialogPane().setHeaderText(null);

        TextField nameField = new TextField(loc.getLocationName());
        TextField deptField = new TextField(loc.getDepartment());
        ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList("active", "inactive"));
        statusCombo.setValue(loc.getStatus());

        VBox box = new VBox(10,
                new Label("Location Name:"), nameField,
                new Label("Department:"), deptField,
                new Label("Status:"), statusCombo
        );
        box.setStyle("-fx-padding: 15;");
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String sql = "UPDATE locations SET " +
				        "location_name='" + nameField.getText().replace("'", "''") + "', " +
				        "department='" + deptField.getText().replace("'", "''") + "', " +
				        "status='" + statusCombo.getValue() + "' " +
				        "WHERE location_id=" + loc.getLocationId();
				int rows = DBUtil.executeUpdate(sql);
				if (rows > 0) {
				    showInfo("✅ Location updated successfully!");
				    refreshPagination();
				}
            }
            return null;
        });

        dialog.showAndWait();
    }

    // === Export PDF ===
    private void exportPdf(ObservableList<Location> data) {
        try {
            String fileName = System.getProperty("user.home") + "/Desktop/Locations_Report_" + LocalDate.now() + ".pdf";
            Document document = new Document();
            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD);
            Paragraph title = new Paragraph("Locations Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph("Generated on: " + LocalDate.now()));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            String[] headers = {"Location ID", "Department", "Location Name", "Status"};

            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h));
                cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
                table.addCell(cell);
            }

            for (Location l : data) {
                table.addCell(String.valueOf(l.getLocationId()));
                table.addCell(nvl(l.getDepartment()));
                table.addCell(nvl(l.getLocationName()));
                table.addCell(nvl(l.getStatus()));
            }

            document.add(table);
            document.close();
            showInfo("✅ PDF exported successfully to Desktop!");
        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error exporting PDF: " + ex.getMessage());
        }
    }

    // === Export Excel ===
    private void exportExcel(ObservableList<Location> data) {
        String fileName = System.getProperty("user.home") + "/Desktop/Locations_Report_" + LocalDate.now() + ".xlsx";
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Locations");
            String[] headers = {"Location ID", "Department", "Location Name", "Status"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            int rowNum = 1;
            for (Location l : data) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(l.getLocationId());
                row.createCell(1).setCellValue(nvl(l.getDepartment()));
                row.createCell(2).setCellValue(nvl(l.getLocationName()));
                row.createCell(3).setCellValue(nvl(l.getStatus()));
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);

            FileOutputStream fos = new FileOutputStream(fileName);
            workbook.write(fos);
            fos.close();
            showInfo("✅ Excel exported successfully to Desktop!");
        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error exporting Excel: " + ex.getMessage());
        }
    }

    private String nvl(String s) { return s == null ? "" : s; }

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
}
