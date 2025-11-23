package org.equipment.screen;

import java.io.IOException;

import org.equipment.utils.StageFactory;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;

public class UpdateRemoveEquipmentScreen {
	public void show()
	{
		//setting title to UpdateRemoveEquipmentScreen screen by calling getStage() of StageFactory contains common stage object
		StageFactory.getStage().setTitle("Update Remove Equipment");
		
		Parent actorgroup=null;
		try 
		{
			actorgroup = FXMLLoader.load(getClass().getResource("/fxml/UpdateRemoveEquipment.fxml"));
		} 
		catch (IOException e) 
		{
			 e.printStackTrace();
			//displaying error msg
			 Alert alert = new Alert(Alert.AlertType.WARNING);
			 alert.setTitle("Error..!");
			 //header text setting as null
			 alert.setHeaderText(null); 
			 alert.setContentText("Problem while loading About Window..!\n Closing application..");
			 alert.showAndWait();
			 System.exit(0);
		}
		
		//creating scene
		Scene scene=new Scene(actorgroup);
		
		//setting UpdateRemoveEquipmentScreen scene to stage
		StageFactory.getStage().setScene(scene);
		
		//showing stage
		StageFactory.getStage().show();
	}
}
