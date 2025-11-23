package org.equipment.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.StackPane;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.Parent;
import org.equipment.utils.StageFactory;

import java.io.IOException;

public class EquipmentManagementScreenController {

    @FXML
    private StackPane viewEquipmentsCard;

    @FXML
    private StackPane addEquipmentCard;

    @FXML
    private StackPane updateDeleteEquipmentCard;

    @FXML
    private StackPane reportsCard;

    @FXML
    public void initialize() {
        // Card click actions
        viewEquipmentsCard.setOnMouseClicked(e -> openPopup("/fxml/ViewEquipments.fxml", "View Equipments"));
        addEquipmentCard.setOnMouseClicked(e -> openPopup("/fxml/AddEquipment.fxml", "Add Equipment"));
        updateDeleteEquipmentCard.setOnMouseClicked(e -> openPopup("/fxml/UpdateRemoveEquipment.fxml", "Update / Remove Equipment"));
        reportsCard.setOnMouseClicked(e -> openPopup("/fxml/EquipmentReports.fxml", "Equipment Reports"));
    }

    /**
     * Opens a new FXML screen as a popup/modal over the dashboard.
     *
     * @param fxmlPath Path to the FXML file
     * @param title    Title of the popup window
     */
    private void openPopup(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();

            Stage popupStage = new Stage();
            popupStage.initOwner(StageFactory.getStage()); // Parent dashboard stage
            popupStage.initModality(Modality.WINDOW_MODAL); // Makes it modal
            popupStage.setTitle(title);

            Scene scene = new Scene(root);
            popupStage.setScene(scene);

            popupStage.showAndWait(); // Show as modal and wait until closed
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
