import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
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

    @Override
    public void start(Stage stage) {
        try {
            loadNativeLibrary();
            
            stage.setTitle("SUMO Traffic Simulation - Map");
            stage.setWidth(1200);
            stage.setHeight(578);
            
            canvas = new Canvas(840, 400);
            switch_btn = new Button("Switch to Dashboard");


            GridPane root = new GridPane();

            // Configure two columns: left for canvas, right for sidebar
            ColumnConstraints leftCol = new ColumnConstraints();
            leftCol.setPercentWidth(75);
            ColumnConstraints rightCol = new ColumnConstraints();
            rightCol.setPercentWidth(25);
            root.getColumnConstraints().addAll(leftCol, rightCol);
            RowConstraints row = new RowConstraints();
            row.setPercentHeight(100);
            root.getRowConstraints().add(row);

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

            // Bind canvas size to the canvas cell so it fills the grid cell
            canvas.widthProperty().bind(canvasCell.widthProperty());
            canvas.heightProperty().bind(canvasCell.heightProperty());

            root.add(canvasCell, 0, 0, 1, 1);
            VBox sidebar = new VBox();
            root.add(sidebar, 1, 0, 1, 1);

            // Place the switch button in the top-right of the grid (column 1, row 0)
            root.add(switch_btn, 1, 0);
            GridPane.setHalignment(switch_btn, HPos.RIGHT);
            GridPane.setValignment(switch_btn, VPos.TOP);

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
