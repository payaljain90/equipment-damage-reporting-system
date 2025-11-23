package org.equipment.screen;

import java.io.IOException;

import org.equipment.utils.StageFactory;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;

public class MyComplaintsScreen {
	public void show()
	{
		//setting title to MyComplaints screen by calling getStage() of StageFactory contains common stage object
		StageFactory.getStage().setTitle("MyComplaints");
		
		Parent actorgroup=null;
		try 
		{
			actorgroup = FXMLLoader.load(getClass().getResource("/fxml/MyComplaints.fxml"));
		} 
		catch (IOException e) 
		{
			 e.printStackTrace();
			//displaying error msg
			 Alert alert = new Alert(Alert.AlertType.WARNING);
			 alert.setTitle("Error..!");
			 //header text setting as null
			 alert.setHeaderText(null); 
			 alert.setContentText("Problem while loading MyComplaints Window..!\n Closing application..");
			 alert.showAndWait();
			 System.exit(0);
		}
		
		//creating scene
		Scene scene=new Scene(actorgroup);
		
		//setting MyComplaints scene to stage
		StageFactory.getStage().setScene(scene);
		
		//showing stage
		StageFactory.getStage().show();
	}
}
