package cop4027.project4;

import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.shape.Line;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Pane;
import javafx.scene.control.Label;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.ChoiceDialog;

import java.util.Optional;

import cop4027.clientside.ClientConnection;

/**
 * JavaFX App
 */
public class App extends Application {
	private Label roundLabel;
	private Label phaseLabel;
	private Label timerLabel;
	private Label winnerLabel;
	private Label selectionLabel;
	private Label clientId;
	private int clientNumber = -1;
	
	private int currentRound = -1;
	private String currentPhase = "WAITING";
	private int currentRevision = 0;
	private int popupShownRound = -1;
	
	private int snapshotRound = -1;
	private int snapshotRevision = -1;
	private StringBuilder snapshotBuffer = null;
	
	private Label[] horseIcons = new Label[6];
	private Label[] horseOwners = new Label[6];

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #111827; -fx-padding: 20;");
        
        ClientConnection clientConnection = new ClientConnection();
        
        String serverHost = "localhost";
        int serverPort = 55002;
        
        
        int[] selectedHorse = {-1};
        
        Label title = new Label("Network Horse Race");
        title.setStyle(
        	    "-fx-font-size: 28px;" +
        	    "-fx-font-weight: bold;" +
        	    "-fx-text-fill: white;"
        );
        Label connectionStatus = new Label("Status: Disconnected");
        clientId = new Label("Client: Not Connected");
        connectionStatus.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 13px;");
        clientId.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 13px;");
        
        Thread connectionThread = new Thread(() -> {
        	boolean success = clientConnection.connect(serverHost,  serverPort);
        	
        	Platform.runLater(() -> {
        		if (success) {
        			connectionStatus.setText("Status: Connected");
        			clientConnection.sendMessage("CONNECT");
        			clientConnection.startListening(
        					message -> Platform.runLater(() -> {
        						handleServerMessag(message);
        					}),
        					() -> Platform.runLater(() -> {
        						connectionStatus.setText("Status: Disconnected");
        						clientId.setText("Client: Not Connected");
        						clientNumber = -1;
        					})
        			);
        		} else {
        			connectionStatus.setText("Status: Connection Failed");
        		}
        	});
        });
               
        HBox playerInfo = new HBox(20);
        playerInfo.getChildren().addAll(connectionStatus, clientId);
        
        VBox top = new VBox(10);
        top.getChildren().addAll(title, playerInfo);
        
        root.setTop(top);
        
        roundLabel = new Label("Round 1");
        phaseLabel = new Label("Phase: WAITING");
        timerLabel = new Label("Time Remaining: 20 seconds");
        roundLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        phaseLabel.setStyle("-fx-text-fill: #60A5FA; -fx-font-weight: bold;");
        timerLabel.setStyle("-fx-text-fill: #A78BFA; -fx-font-weight: bold;");
        
        HBox raceInfo = new HBox(20);
        raceInfo.getChildren().addAll(roundLabel, phaseLabel, timerLabel);
        
        VBox header = new VBox(15);
        header.getChildren().addAll(top, raceInfo);
        
        root.setTop(header);
        
        VBox lanes = new VBox(15);
        
        for (int i = 1; i <= 6; i++) {
        	Label horseName = new Label("Horse " + i);
        	Label horseOwner = new Label("Available");
        	
        	
        	horseName.setStyle(
        		    "-fx-text-fill: white;" +
        		    "-fx-font-weight: bold;" +
        		    "-fx-font-size: 13px;"
        		);

        		horseOwner.setStyle(
        		    "-fx-text-fill: #34D399;" +
        		    "-fx-font-size: 12px;"
        		);
        	
        	Pane track = new Pane();
        	track.setPrefSize(650, 50);
        	track.setStyle(
        		    "-fx-background-color: #1F2937;" +
        		    "-fx-background-radius: 8;" +
        		    "-fx-border-color: #374151;" +
        		    "-fx-border-radius: 8;"
        		);
        	
        	Label horse = new Label("♞");
        	horse.setStyle("-fx-font-size: 30px; -fx-text-fill: #111111;");
        	horse.setStyle("-fx-font-size: 22px;");
        	horse.setLayoutX(5);
        	horse.setLayoutY(10);
        	
        	horseIcons[i - 1] = horse;
        	horseOwners[i - 1] = horseOwner;
        	
        	Line finishLine = new Line(630, 0, 630, 50);
        	finishLine.setStrokeWidth(3);
        	finishLine.setStyle("-fx-stroke: #60A5FA;");
        	
        	track.getChildren().addAll(horse, finishLine);
        	
        	HBox lane = new HBox(15);
        	lane.getChildren().addAll(horseName, track, horseOwner);
        	
        	lanes.getChildren().add(lane);
        }
        
        root.setCenter(lanes);
        
        Button selectHorse = new Button("Select Horse");
        Button watch = new Button("Watch Only");
        Button start = new Button("Start Race");
        Button newRace = new Button("New Race");
        String buttonStyle =
        	    "-fx-background-color: #2563EB;" +
        	    "-fx-text-fill: white;" +
        	    "-fx-font-size: 13px;" +
        	    "-fx-font-weight: bold;" +
        	    "-fx-background-radius: 8;" +
        	    "-fx-padding: 10 18 10 18;";
        
        selectHorse.setStyle(buttonStyle);
        watch.setStyle(buttonStyle);
        start.setStyle(buttonStyle);
        newRace.setStyle(buttonStyle);
        
        HBox controls = new HBox(15);
        controls.getChildren().addAll(selectHorse, watch, start, newRace);
        
        selectionLabel = new Label("Your Selection: None");
        selectionLabel.setStyle(
        	    "-fx-text-fill: white;" +
        	    "-fx-font-size: 14px;" +
        	    "-fx-font-weight: bold;"
        	);
        
        winnerLabel = new Label("Winner: Not determined");
        winnerLabel.setStyle(
        	    "-fx-text-fill: #FACC15;" +
        	    "-fx-font-size: 18px;" +
        	    "-fx-font-weight: bold;"
        	);
        
        VBox bottom = new VBox(10);
        bottom.getChildren().addAll(winnerLabel, selectionLabel, controls);
        
        root.setBottom(bottom);
        
        watch.setOnAction(event -> {
            selectedHorse[0] = -1;
            selectionLabel.setText("Your Selection: Watching Only");

            clientConnection.sendMessage("WATCH_ONLY " + currentRound + " " + clientNumber);
        });
        
        selectHorse.setOnAction(event -> {
        	if (clientNumber < 0) {
        		return;
        	}
        	
        	ChoiceDialog<Integer> dialog = new ChoiceDialog<>(1, 1, 2, 3, 4, 5, 6);
        	
        	dialog.setTitle("Select Your Horse");
        	dialog.setHeaderText("Choose a horse");
        	dialog.setContentText("Horse: ");
        	
        	Optional<Integer> result = dialog.showAndWait();

        	result.ifPresent(horseNumber -> {
        		String message = "SELECT_HORSE " + currentRound + " " + clientNumber + " " + horseNumber;
        	    System.out.println(message);
        	    clientConnection.sendMessage(message);
        	});
        });
        
        start.setOnAction(event -> {
//        	Alert alert = new Alert(Alert.AlertType.INFORMATION);
//        	
//        	alert.setTitle("Start Race");
//   		alert.setHeaderText("Server Connection Required");
//        	alert.setContentText("The start request will be sent to the server once connected.");
//        	alert.showAndWait();
        	clientConnection.sendMessage("START_RACE " + currentRound);
        });
        
        newRace.setOnAction(event -> {
        	
        	selectedHorse[0] = -1;
        	
        	selectionLabel.setText("Your Selection: None");
        	winnerLabel.setText("Winner: Not determined");
        	
//        	Alert alert = new Alert(Alert.AlertType.INFORMATION);
//        	
//        	alert.setTitle("New Race");
//        	alert.setHeaderText("Server Connection Required");
//        	alert.setContentText("A new race will be requested from the server once connected.");
//        	alert.showAndWait();
        	clientConnection.sendMessage("NEW_RACE " + currentRound);
        });
        
        Scene scene = new Scene(root, 1000, 700);
        
        stage.setTitle("Network Horse Race");
        stage.setScene(scene);
        stage.show();
        
        connectionThread.setDaemon(true);
        connectionThread.start();
    }
    
    private void updateConnectionDisplay(Label statusLabel, Label clientLabel, String status, String client) {
    	statusLabel.setText("Status: " + status);
    	clientLabel.setText("Client: " + client);
    }
    
    private void updateRaceDisplay(Label roundLabel, Label phaseLabel, Label timerLabel, int round, String phase, int seconds) {
    	roundLabel.setText("Round: " + round);
    	phaseLabel.setText("Phase: " + phase);
    	timerLabel.setText("Time Remaining: " + seconds + " seconds");
    }
    
    private void updateWinnerDisplay(Label winnerLabel, String winner) {
    	winnerLabel.setText("Winner: " + winner);
    }
    
    private void updateHorsePosition(Label horse, double position) {
    	horse.setLayoutX(position);
    }
    

	private void moveHorse(int horseNumber, double position) {
	    if (horseNumber >= 1 && horseNumber <= 6) {
	        double startX = 5;
	        double finishX = 600;
	
	        double horseX = startX + (position / 100.0) * (finishX - startX);
	
	        horseIcons[horseNumber - 1].setLayoutX(horseX);
	    }
	}

    
    private void updateHorseOwner(Label ownerLabel, String owner) {
    	ownerLabel.setText(owner);
    }
    
    private void updateSelectionDisplay(Label selectionLabel, int horseNumber) {
    	if (horseNumber == -1) {
    		selectionLabel.setText("Your Selection: Watching Only");
    	} else {
    		selectionLabel.setText("Your Selection: Horse " + horseNumber);
    	}
    }
    
    private void handleServerMessag(String message) {
    	if (message == null || message.isBlank()) {
    		return;
    	}
    	
    	String[] parts = message.split(" ");
    	
    	if (parts[0].equals("SNAPSHOT_BEGIN")) {
    	    snapshotRound = Integer.parseInt(parts[1]);
    	    snapshotRevision = Integer.parseInt(parts[2]);
    	    snapshotBuffer = new StringBuilder();
    	    return;
    	}

    	if (parts[0].equals("SNAPSHOT_END")) {
    	    if (snapshotBuffer == null) {
    	        return;
    	    }

    	    String[] snapshotLines = snapshotBuffer.toString().split("\\R");
    	    snapshotBuffer = null;

    	    if (snapshotRound > currentRound ||
    	        (snapshotRound == currentRound && snapshotRevision > currentRevision)) {

    	        currentRound = snapshotRound;
    	        currentRevision = snapshotRevision;
    	        roundLabel.setText("Round: " + currentRound);

    	        for (String line : snapshotLines) {
    	            if (!line.isBlank()) {
    	                handleServerMessag(line);
    	            }
    	        }
    	    }

    	    return;
    	}

    	if (snapshotBuffer != null) {
    	    snapshotBuffer.append(message).append("\n");
    	    return;
    	}
    	
    	switch (parts[0]) {
	    	case "CONNECTED":
	    		clientNumber = Integer.parseInt(parts[1]);
	    		clientId.setText("Client: " + parts[1]);
	    		System.out.println("assigned Client ID: " + parts[1]);
	    		break;
	    		
	    	case "HORSE_SELECTED":
	    		int selected = Integer.parseInt(parts[1]);
	    		System.out.println("Server confirmed selection: " + selected);
	    		updateSelectionDisplay(selectionLabel, selected);
	    		System.out.println("Selected Horse: " + selected);
	    		break;
	    		
	    	case "SELECTION_REJECTED":
	    	    Alert rejectionAlert = new Alert(Alert.AlertType.WARNING);
	    	    rejectionAlert.setTitle("Horse Unavailable");
	    	    rejectionAlert.setHeaderText("That horse is already taken!");
	    	    rejectionAlert.setContentText(
	    	        "Another player has already selected this horse.\n\n"
	    	        + "Please choose a different horse."
	    	    );
	    	    rejectionAlert.show();
	    	    break;
	    		
	    	case "COUNTDOWN":
	    		int seconds = Integer.parseInt(parts[1]);
	    		timerLabel.setText("Time Remaining: " + seconds + " seconds");
	    		break;
	    		
	    	case "PHASE":
	    	    currentPhase = parts[1];
	    	    phaseLabel.setText("Phase: " + currentPhase);

	    	    if (currentPhase.equals("RUNNING")) {
	    	        timerLabel.setText("Race in Progress!");
	    	    } else if (currentPhase.equals("FINISHED")) {
	    	        timerLabel.setText("Race Finished!");
	    	    }

	    	    break;
	    		
	    	case "HORSE_POSITION": {
	    		int horseNumber = Integer.parseInt(parts[1]);
	    		double position = Double.parseDouble(parts[2]);
	    		
	    		moveHorse(horseNumber, position);
	    		break;
	    	}
	    		
	    	case "RACE_FINISHED":
	    		int winner = Integer.parseInt(parts[1]);
	    		winnerLabel.setText("Winner: Horse " + winner);
	    		break;
	    		
	    	case "ELAPSED_TIME":
	    	    long elapsedMillis = Long.parseLong(parts[1]);
	    	    double elapsedSeconds = elapsedMillis / 1000.0;

	    	    if (popupShownRound != currentRound) {
	    	        popupShownRound = currentRound;

	    	        Alert raceAlert = new Alert(Alert.AlertType.INFORMATION);
	    	        raceAlert.setTitle("Race Finished");
	    	        raceAlert.setHeaderText(winnerLabel.getText());
	    	        raceAlert.setContentText(String.format("Race time: %.2f seconds", elapsedSeconds));
	    	        raceAlert.show();
	    	    }
	    	    break;
	    		
	    	case "HORSE_OWNER": {
	    		if (parts.length < 3) {
	    			System.out.println("Invalid HORSE_OWNER message: " + message);
	    			break;
	    		}
	    		
	    		int horseNumber = Integer.parseInt(parts[1]);
	    		String owner = parts[2];
	    		
	    		if (horseNumber >= 1 && horseNumber <= 6) {
	    			updateHorseOwner(horseOwners[horseNumber - 1], owner);
	    		}
	    		break;
	    	}
	    		
	    	default:
	    		System.out.println("Unknown server message: " + message);
	    		break;
    	}
    }

    public static void main(String[] args) {
        launch();
    }

}