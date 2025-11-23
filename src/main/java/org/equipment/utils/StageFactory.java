package org.equipment.utils;

import javafx.stage.Stage;

public class StageFactory {

    private static Stage stage;

    // store main stage from Main
    public static void setStage(Stage primaryStage) {
        stage = primaryStage;
    }

    //stage anywhere in the project
    public static Stage getStage() {
        if (stage == null) {
            System.err.println("Problem while loading..! Closing application..");
            System.exit(0);
        }
        return stage;
    }
}
