import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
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

    @Override
    public void start(Stage stage) {
        try {
            loadNativeLibrary();
            
            stage.setTitle("SUMO Traffic Simulation");
            stage.setWidth(800);
            stage.setHeight(800);
            
            canvas = new Canvas(800, 800);
            drawInitialCanvas();
            
            StackPane root = new StackPane(canvas);
            Scene scene = new Scene(root);
            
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
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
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
        
        // Clear canvas
        gc.setFill(Color.WHITE);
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
