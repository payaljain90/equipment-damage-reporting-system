package org.equipment.controllers;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Callback;
import org.equipment.models.Equipment;
import org.equipment.utils.DBUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UpdateRemoveEquipmentScreenController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private Button applyFilterBtn;
    @FXML private Button resetFilterBtn;
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Integer> colEquipmentId;
    @FXML private TableColumn<Equipment, String> colEquipmentName;
    @FXML private TableColumn<Equipment, String> colCategory;
    @FXML private TableColumn<Equipment, String> colStatus;
    @FXML private TableColumn<Equipment, Void> colActions;
    @FXML private Pagination pagination;

    private static final int PAGE_SIZE = 10;
    private int totalRows = 0;

    @FXML
    public void initialize() {
        loadCategories();
        setupTableColumns();

        pagination.setPageFactory(this::createPage);

        applyFilterBtn.setOnAction(e -> refreshPagination());
        resetFilterBtn.setOnAction(e -> {
            searchField.clear();
            categoryCombo.getSelectionModel().selectFirst();
            refreshPagination();
        });

        refreshPagination();
    }

    private void loadCategories() {
        categoryCombo.getItems().clear();
        categoryCombo.getItems().add("All");
        try {
            ResultSet rs = DBUtil.executeQuery("SELECT DISTINCT category FROM equipment ORDER BY category");
            while (rs != null && rs.next()) {
                categoryCombo.getItems().add(rs.getString("category"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        categoryCombo.getSelectionModel().selectFirst();
    }

    private void setupTableColumns() {
        colEquipmentId.setCellValueFactory(new PropertyValueFactory<>("equipmentId"));
        colEquipmentName.setCellValueFactory(new PropertyValueFactory<>("equipmentName"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        addActionButtonsToTable();
    }

    private void addActionButtonsToTable() {
        Callback<TableColumn<Equipment, Void>, TableCell<Equipment, Void>> cellFactory =
            param -> new TableCell<Equipment, Void>() {  // Explicit type here
                private final Button editBtn = new Button("Edit");
                private final Button deleteBtn = new Button("Delete");
                private final HBox pane = new HBox(10, editBtn, deleteBtn);

                {
                    pane.setAlignment(Pos.CENTER);

                    editBtn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 4 10;");
                    deleteBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-background-radius: 8; -fx-padding: 4 10;");

                    editBtn.setOnAction(e -> {
                        Equipment eq = getTableView().getItems().get(getIndex());
                        if (eq != null) showEditDialog(eq);
                    });

                    deleteBtn.setOnAction(e -> {
                        Equipment eq = getTableView().getItems().get(getIndex());
                        if (eq != null) deleteEquipment(eq);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : pane);
                }
            };

        colActions.setCellFactory(cellFactory);
    }


    private Node createPage(int pageIndex) {
        int offset = pageIndex * PAGE_SIZE;
        ObservableList<Equipment> pageData = fetchPage(offset, PAGE_SIZE);
        equipmentTable.setItems(pageData);
        return equipmentTable;
    }

    private void refreshPagination() {
        totalRows = countFilteredRows();
        int pageCount = (int) Math.ceil((double) Math.max(totalRows, 1) / PAGE_SIZE);
        pagination.setPageCount(Math.max(pageCount, 1));
        pagination.setCurrentPageIndex(0);
        createPage(0);
    }

    private String buildFilterWhereClause() {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        String search = searchField.getText() != null ? searchField.getText().trim() : "";
        if (!search.isEmpty()) {
            where.append(" AND (equipment_name LIKE '%").append(search.replace("'", "''"))
                 .append("%' OR category LIKE '%").append(search.replace("'", "''")).append("%')");
        }
        String cat = categoryCombo.getValue();
        if (cat != null && !"All".equals(cat)) {
            where.append(" AND category = '").append(cat.replace("'", "''")).append("'");
        }
        return where.toString();
    }

    private int countFilteredRows() {
        try {
            String sql = "SELECT COUNT(*) AS cnt FROM equipment" + buildFilterWhereClause();
            ResultSet rs = DBUtil.executeQuery(sql);
            if (rs != null && rs.next()) return rs.getInt("cnt");
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    private ObservableList<Equipment> fetchPage(int offset, int limit) {
        ObservableList<Equipment> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM equipment" + buildFilterWhereClause() +
                     " ORDER BY equipment_id DESC LIMIT " + limit + " OFFSET " + offset;
        try {
            ResultSet rs = DBUtil.executeQuery(sql);
            while (rs != null && rs.next()) list.add(mapResultSetToEquipment(rs));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    private Equipment mapResultSetToEquipment(ResultSet rs) throws SQLException {
        return new Equipment(
                rs.getInt("equipment_id"),
                rs.getString("equipment_name"),
                rs.getString("category"),
                rs.getString("assigned_admin"),
                rs.getString("status")
        );
    }

    private void deleteEquipment(Equipment eq) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        confirm.setContentText("Are you sure you want to delete equipment: " + eq.getEquipmentName() + "?");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            int rows = DBUtil.executeUpdate("UPDATE equipment SET status='inactive' WHERE equipment_id=" + eq.getEquipmentId());
            if (rows > 0) {
                showInfo("✅ Equipment deleted successfully!");
                refreshPagination();
            }
        }
    }

    private void showEditDialog(Equipment eq) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Equipment");
        dialog.getDialogPane().setPrefSize(400, 300);
        dialog.getDialogPane().setHeaderText(null);

        TextField nameField = new TextField(eq.getEquipmentName());
        TextField categoryField = new TextField(eq.getCategory());
        ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList("active", "inactive"));
        statusCombo.setValue(eq.getStatus());

        VBox box = new VBox(10,
                new Label("Equipment Name:"), nameField,
                new Label("Category:"), categoryField,
                new Label("Status:"), statusCombo
        );
        box.setStyle("-fx-padding: 15;");
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String sql = "UPDATE equipment SET " +
                        "equipment_name='" + nameField.getText().replace("'", "''") + "', " +
                        "category='" + categoryField.getText().replace("'", "''") + "', " +
                        "status='" + statusCombo.getValue() + "' " +
                        "WHERE equipment_id=" + eq.getEquipmentId();
                int rows = DBUtil.executeUpdate(sql);
                if (rows > 0) {
                    showInfo("✅ Equipment updated successfully!");
                    refreshPagination();
                }
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
