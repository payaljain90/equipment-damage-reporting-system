package org.equipment.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.Callback;
import org.equipment.models.Location;
import org.equipment.utils.DBUtil;

import java.sql.ResultSet;
import java.sql.SQLException;

public class UpdateRemoveLocationScreenController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> departmentCombo;
    @FXML private Button applyFilterBtn;
    @FXML private Button resetFilterBtn;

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
        setupActionButtons();

        pagination.setPageFactory(this::createPage);

        applyFilterBtn.setOnAction(e -> refreshPagination());
        resetFilterBtn.setOnAction(e -> {
            searchField.clear();
            departmentCombo.getSelectionModel().selectFirst();
            refreshPagination();
        });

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
    }

    private void setupActionButtons() {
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
									markInactive(loc);
								} catch (SQLException e1) {
									// TODO Auto-generated catch block
									e1.printStackTrace();
								}
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) setGraphic(null);
                        else setGraphic(pane);
                    }
                };
            }
        };
        colActions.setCellFactory(cellFactory);
    }

    private void showEditDialog(Location loc) throws SQLException {
        // Create a custom dialog
        Dialog<Location> dialog = new Dialog<>();
        dialog.setTitle("Edit Location");
        dialog.setHeaderText("Editing Location ID: " + loc.getLocationId());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // Create input fields
        TextField nameField = new TextField(loc.getLocationName());
        ComboBox<String> deptCombo = new ComboBox<>();
        deptCombo.getItems().addAll(getAllDepartments());
        deptCombo.setValue(loc.getDepartment());

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("active", "inactive");
        statusCombo.setValue(loc.getStatus());

        // Layout
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        grid.add(new Label("Location Name:"), 0, 0);
        grid.add(nameField, 1, 0);

        grid.add(new Label("Department:"), 0, 1);
        grid.add(deptCombo, 1, 1);

        grid.add(new Label("Status:"), 0, 2);
        grid.add(statusCombo, 1, 2);

        dialog.getDialogPane().setContent(grid);

        // Handle OK button
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                loc.setLocationName(nameField.getText().trim());
                loc.setDepartment(deptCombo.getValue());
                loc.setStatus(statusCombo.getValue());
                return loc;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedLoc -> {
            DBUtil.executeUpdate("UPDATE locations SET location_name='" + updatedLoc.getLocationName().replace("'", "''") +
			        "', department='" + updatedLoc.getDepartment().replace("'", "''") +
			        "', status='" + updatedLoc.getStatus() + "' WHERE location_id=" + updatedLoc.getLocationId());
			refreshPagination();
        });
    }

    // Helper to get all departments from DB
    private ObservableList<String> getAllDepartments() {
        ObservableList<String> list = FXCollections.observableArrayList();
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT DISTINCT department FROM locations ORDER BY department");
            while (rs != null && rs.next()) {
                list.add(rs.getString("department"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }


    private void markInactive(Location loc) throws SQLException {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to mark this location as inactive?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                DBUtil.executeUpdate("UPDATE locations SET status='inactive' WHERE location_id=" + loc.getLocationId());
				refreshPagination();
            }
        });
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
    }

    private int countFilteredRows() {
        String sql = "SELECT COUNT(*) AS cnt FROM locations " + buildFilterWhereClause();
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            if (rs != null && rs.next()) return rs.getInt("cnt");
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    private ObservableList<Location> fetchPage(int offset, int limit) {
        ObservableList<Location> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM locations " + buildFilterWhereClause() +
                " ORDER BY location_id ASC LIMIT " + limit + " OFFSET " + offset;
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

    private String buildFilterWhereClause() {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        String search = (searchField.getText() != null) ? searchField.getText().trim() : "";
        if (!search.isEmpty()) {
            where.append(" AND (location_name LIKE '%").append(search.replace("'", "''"))
                    .append("%' OR department LIKE '%").append(search.replace("'", "''")).append("%')");
        }
        String dept = departmentCombo.getValue();
        if (dept != null && !"All".equals(dept)) {
            where.append(" AND department='").append(dept.replace("'", "''")).append("'");
        }
        return where.toString();
    }

    private Location mapResultSetToLocation(ResultSet rs) throws SQLException {
        return new Location(
                rs.getInt("location_id"),
                rs.getString("department"),
                rs.getString("location_name"),
                rs.getString("status")
        );
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type, msg, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
