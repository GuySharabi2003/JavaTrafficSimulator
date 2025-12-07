import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import sim.core.SimulationController;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;


/**
 * JavaFX GUI for SUMO traffic simulation visualization
 */
public class SimulationGUI extends Application {
    private SimulationController controller;
    private VehicleManager vehicleManager;
    private TrafficLightManager tlManager;
    private Canvas canvas;
    private int simStep = 0;
    private Thread simulationThread;
    private Button switch_btn;
    private Button find_street_button;
    private Button find_vehicle_button;
    private VBox log_info; 
    private ScrollPane log_scroll;

    @Override
    public void start(Stage stage) {
        try {
            loadNativeLibrary();
            
            stage.setTitle("SUMO Traffic Simulation - Map");
            stage.setWidth(1200);
            stage.setHeight(578);
            
            // Main canvas for drawing simulation
            canvas = new Canvas(800, 1000);

            // Buttons
            switch_btn = new Button("Switch to Dashboard");
            find_street_button = new Button("Find Street");
            find_vehicle_button = new Button("Find Vehicle");

            //log info
            log_info = new VBox();
            log_info.getChildren().addAll(
                new Label("Simulation Log:"),
                new Label("------------------")
            );
            log_scroll = new ScrollPane(log_info);
            



            GridPane root = new GridPane();

          
          
            // Collumns dimensions
            ColumnConstraints leftCol = new ColumnConstraints();
            leftCol.setPercentWidth(65);
            ColumnConstraints rightCol = new ColumnConstraints();
            rightCol.setPercentWidth(25);
            root.getColumnConstraints().addAll(leftCol, rightCol);

            // Rows dimensions
            RowConstraints row1 = new RowConstraints();
            row1.setPercentHeight(15);
            RowConstraints row2 = new RowConstraints();
            row2.setPercentHeight(7);
            RowConstraints row3 = new RowConstraints();
            row3.setPercentHeight(7);
            RowConstraints row4 = new RowConstraints();
            row4.setPercentHeight(7);
            root.getRowConstraints().addAll(row1, row2, row3, row4);

            // Put the canvas into a StackPane cell so we can overlay controls
            StackPane canvasCell = new StackPane();
            canvasCell.getChildren().add(canvas);
            canvasCell.getStyleClass().add("canvas-cell");
            // add a visible border for debugging so we can see the canvas bounds
            canvasCell.setStyle("-fx-border-color: red; -fx-border-width: 2;");

            // Style and add the switch button on top of the canvas (top-left)
            switch_btn.getStyleClass().add("switch_button");
            switch_btn.setOnAction(e -> {
                // Handle view switching
 });
            find_street_button.getStyleClass().add("standard_button");
            find_street_button.setOnAction(e -> {
                // Handle find street action
            });

            find_vehicle_button.getStyleClass().add("standard_button");
            find_vehicle_button.setOnAction(e -> {System.out.println("Find Vehicle button clicked");
                // Handle find vehicle action
            });


            // Bind canvas size to the canvas cell so it fills the grid cell
            canvas.widthProperty().bind(canvasCell.widthProperty());
            canvas.heightProperty().bind(canvasCell.heightProperty());

            // Canvas spans both rows on the left column
            root.add(canvasCell, 0, 0, 1, 4);

            // Place the switch button in the top-right (column 1, row 0)
            root.add(switch_btn, 1, 0);

            // Place the find street button in the bottom-right (column 1, row 1)
            root.add(find_street_button, 1, 1);

            // Place the find vehicle button in the bottom-right (column 1, row 2)
            root.add(find_vehicle_button, 1, 2);
   
            root.add(log_scroll, 1, 3, 1, 3);


            root.getStyleClass().add("root"); // CSS styling


            // Draw initial canvas after layout pass so size is available
            Platform.runLater(() -> drawInitialCanvas());

            Scene scene = new Scene(root, 1200, 578);

            scene.getStylesheets().add(
            getClass().getResource("gui-design.css").toExternalForm()
            );
            


            stage.setScene(scene);
            stage.show();
            
            stage.setOnCloseRequest(event -> {
                stopSimulation();
                System.exit(0);
            });
            
            startSimulation();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void drawInitialCanvas() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        // Paint a visible background so the canvas is easy to see
        gc.setFill(Color.web("#001233"));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        // small test marker
        gc.setFill(Color.ORANGE);
        gc.fillOval(10, 10, 12, 12);
    }

    private void startSimulation() {
        simulationThread = new Thread(() -> {
            try {
                controller = new SimulationController();
                vehicleManager = controller.getVehicleManager();
                tlManager = controller.getTrafficLightManager();
                
                // Generate random vehicles
                RandomVehicles.randomVehicles(100);
                String configFile = "SumoConfig/sumo.sumocfg";
                
                StringVector cmd = new StringVector();
                String os = System.getProperty("os.name").toLowerCase();
                String sumoBinary;
                if (os.contains("win")) {
                    sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo-gui.exe";
                } else if (os.contains("mac")) {
                    sumoBinary = "/opt/homebrew/bin/sumo-gui";
                } else {
                    sumoBinary = "sumo-gui";
                }
                
                cmd.add(sumoBinary);
                cmd.add("-c");
                cmd.add(configFile);
                cmd.add("--step-length");
                cmd.add("1.0");
                
                controller.start(cmd);
                
                for (int t = 0; t < 1000; t++) {
                    controller.step();
                    simStep = t;
                    
                    Platform.runLater(this::updateGUI);
                    
                    Thread.sleep(100);
                }
                
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        simulationThread.setDaemon(true);
        simulationThread.start();
    }

    private void stopSimulation() {
        try {
            if (controller != null) {
                controller.stop();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateGUI() {
        try {
            List<SimVehicle> vehicles = vehicleManager.getVehicles();
            drawSimulation(vehicles);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void drawSimulation(List<SimVehicle> vehicles) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        
        // Fill canvas background (match CSS) so contents are visible
        gc.setFill(Color.web("#001233"));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        
        // Draw grid
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(0.5);
        for (int i = 0; i < canvas.getWidth(); i += 50) {
            gc.strokeLine(i, 0, i, canvas.getHeight());
        }
        for (int i = 0; i < canvas.getHeight(); i += 50) {
            gc.strokeLine(0, i, canvas.getWidth(), i);
        }
        
        // Draw vehicles
        gc.setFill(Color.BLUE);
        for (SimVehicle v : vehicles) {
            double x = v.getX() % canvas.getWidth();
            double y = v.getY() % canvas.getHeight();
            gc.fillOval(x - 5, y - 5, 10, 10);
        }
        
        // Info text
        gc.setFill(Color.BLACK);
        gc.setFont(javafx.scene.text.Font.font(10));
        gc.fillText("Step: " + simStep + " | Vehicles: " + vehicles.size(), 10, 20);
    }

    private void addLog(String message) {
        System.out.println(message);
    }

    private void loadNativeLibrary() {
        String baseDir = System.getProperty("user.dir");
        String os = System.getProperty("os.name").toLowerCase();
        
        String libPath;
        if (os.contains("win")) {
            libPath = baseDir + "\\lib\\libtracijni.dll";
        } else if (os.contains("mac")) {
            libPath = baseDir + "/lib/libtracijni.jnilib";
        } else {
            libPath = baseDir + "/lib/libtracijni.so";
        }
        
        System.load(libPath);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
