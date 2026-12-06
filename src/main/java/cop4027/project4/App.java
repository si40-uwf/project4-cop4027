package cop4027.project4;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Pane;

/**
 * JavaFX App
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        
        Label title = new Label("Network Horse Race");
        Label connectionStatus = new Label("Status: Disconnected");
        Label clientId = new Label("Client: Not Connected");
        
        HBox playerInfo = new HBox(20);
        playerInfo.getChildren().addAll(connectionStatus, clientId);
        
        VBox top = new VBox(10);
        top.getChildren().addAll(title, playerInfo);
        
        root.setTop(top);
        
        Label round = new Label("Round 1");
        Label phase = new Label("Phase: WAITING");
        Label countDown = new Label("Time Remaining: 20 seconds");
        
        HBox raceInfo = new HBox(20);
        raceInfo.getChildren().addAll(round, phase, countDown);
        
        VBox header = new VBox(15);
        header.getChildren().addAll(top, raceInfo);
        
        root.setTop(header);
        
        VBox lanes = new VBox(15);
        
        for (int i = 1; i <= 6; i++) {
        	Label horseName = new Label("Horse " + i);
        	Label horseOwner = new Label("Available");
        	
        	Pane track = new Pane();
        	track.setPrefSize(650, 50);
        	track.setStyle("-fx-background-color: lightgray;");
        	
        	Label horse = new Label("🏇");
        	horse.setLayoutX(5);
        	horse.setLayoutY(10);
        	
        	track.getChildren().add(horse);
        	
        	HBox lane = new HBox(15);
        	lane.getChildren().addAll(horseName, track, horseOwner);
        	
        	lanes.getChildren().add(lane);
        }
        
        root.setCenter(lanes);
        
        Scene scene = new Scene(root, 1000, 700);
        
        stage.setTitle("Network Horse Race");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }

}