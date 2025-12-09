import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.Lane;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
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

    private int simStep = 0;
    private Thread simulationThread;
    private Button switch_btn;
    private Button delete_vehicle_btn;
    private Button stop_btn;
    private Button start_btn;
    private Button step_btn;
    private Button pause_btn;
    private TextField find_street_field;
    private TextField find_vehicle_field;
    private TextField add_car_field;
    private TextField speed_param_field;
    private TextField color_param_field;
    private TextField route_param_field;
    private TextField filter_max_speed_field;
    private TextField filter_min_speed_field;
    private TextField filter_color_field;
    private VBox log_info; 
    private ScrollPane log_scroll;
    private Canvas canvas;
    private ComboBox<TextField> vehicle_parameters;
    private ComboBox<TextField> filter_vehicles;

    @Override
    public void start(Stage stage) {
        try {
            loadNativeLibrary();
            
            stage.setTitle("SUMO Traffic Simulation - Map");
            stage.setWidth(1200);
            stage.setHeight(578);
            

        GridPane root = new GridPane();

          
        // --- Columns ---
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(10);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(10);

        ColumnConstraints col3 = new ColumnConstraints();
        col3.setPercentWidth(25);

        ColumnConstraints col4 = new ColumnConstraints();
        col4.setPercentWidth(10);  

        ColumnConstraints col5 = new ColumnConstraints();
        col5.setPercentWidth(5);  

        ColumnConstraints col6 = new ColumnConstraints();
        col6.setPercentWidth(25);

        ColumnConstraints col7 = new ColumnConstraints();
        col7.setPercentWidth(15);

        

        root.getColumnConstraints().addAll(col1, col2, col3, col4, col5, col6, col7);

        // --- Rows ---

        // First row
        RowConstraints row1 = new RowConstraints();
        row1.setPercentHeight(15);
        root.getRowConstraints().add(row1);

        // Next 6 rows
        for (int i = 0; i < 8; i++) {
            RowConstraints row = new RowConstraints();
            row.setPercentHeight(10);
            root.getRowConstraints().add(row);
        }

            // Main canvas for drawing simulation
            canvas = new Canvas(800, 800);
            canvas.setManaged(false);
            // Buttons
            switch_btn = new Button("Switch to Dashboard");
            delete_vehicle_btn = new Button("Delete Vehicle");
            stop_btn = new Button("Stop");
            start_btn = new Button("Start");
            step_btn = new Button("Step");
            pause_btn = new Button("Pause");

            // Text fields
            find_street_field = new TextField();
            find_street_field.setPromptText("Find Street");
            find_vehicle_field = new TextField();
            find_vehicle_field.setPromptText("Find Vehicle");
            add_car_field = new TextField();
            add_car_field.setPromptText("Add Car at (x,y)");

            // Dropdown Text fields
            speed_param_field = new TextField();
            speed_param_field.setPromptText("Speed");
            color_param_field = new TextField();
            color_param_field.setPromptText("Color");
            route_param_field = new TextField();
            route_param_field.setPromptText("Route");
            filter_max_speed_field = new TextField();
            filter_max_speed_field.setPromptText("Max Speed");
            filter_min_speed_field = new TextField();
            filter_min_speed_field.setPromptText("Min Speed");
            filter_color_field = new TextField();
            filter_color_field.setPromptText("Color");

            // Dropdowns
            vehicle_parameters = new ComboBox<>();
            vehicle_parameters.setPromptText("Vehicle Parameters");
            vehicle_parameters.getItems().addAll(
                speed_param_field,
                color_param_field,
                route_param_field
            );

            filter_vehicles = new ComboBox<>();
            filter_vehicles.setPromptText("Filter Vehicles by");
            filter_vehicles.getItems().addAll(
                filter_max_speed_field,
                filter_min_speed_field,
                filter_color_field
            );
            

            // Log info 
            log_info = new VBox();
            log_info.getChildren().addAll(
                new Label("Simulation Log:"),
                new Label("------------------")
            );
            log_scroll = new ScrollPane(log_info);
            


            // Put the canvas into a StackPane cell so we can overlay controls
            StackPane canvasCell = new StackPane();
            canvasCell.getChildren().add(canvas);
            canvasCell.getStyleClass().add("canvas-cell");
            // add a visible border for debugging so we can see the canvas bounds
            canvasCell.setStyle("-fx-border-color: red; -fx-border-width: 2;");
            




            // Button styles and actions
            switch_btn.getStyleClass().add("switch_button");
            switch_btn.setOnAction(e -> {
                // Handle view switching
            });
            delete_vehicle_btn.getStyleClass().add("standard_button");
            delete_vehicle_btn.setOnAction(e -> {
                // Handle vehicle deletion
            });
            stop_btn.getStyleClass().add("stop_button");
            stop_btn.setOnAction(e -> {
                // Handle simulation stop
            });
            start_btn.getStyleClass().add("start_button");
            start_btn.setOnAction(e -> {
                // Handle simulation start
            });
            step_btn.getStyleClass().add("step_button");
            step_btn.setOnAction(e -> {
                // Handle simulation step
            });
            pause_btn.getStyleClass().add("pause_button");
            pause_btn.setOnAction(e -> {
                // Handle simulation pause
            });

            // Text field styles and actions
            find_street_field.getStyleClass().add("textfield");
            find_street_field.setOnAction(e -> {
                // Handle find street action
            });

            find_vehicle_field.getStyleClass().add("textfield");
            find_vehicle_field.setOnAction(e -> {System.out.println("Find Vehicle button clicked");
                // Handle find vehicle action
            });

            add_car_field.getStyleClass().add("textfield");
            add_car_field.setOnAction(e -> {
                // Handle add car action
            });


            speed_param_field.getStyleClass().add("textfield");
            color_param_field.getStyleClass().add("textfield");
            route_param_field.getStyleClass().add("textfield");
            filter_max_speed_field.getStyleClass().add("textfield");
            filter_min_speed_field.getStyleClass().add("textfield");
            filter_color_field.getStyleClass().add("textfield");

            // Dropdown styles
            vehicle_parameters.getStyleClass().add("textfield");
            filter_vehicles.getStyleClass().add("textfield");
            
            // Log scroll styles
            log_scroll.getStyleClass().add("log_scroll");


            // Bind canvas size to the canvas cell so it fills the grid cell
            canvas.widthProperty().bind(canvasCell.widthProperty());
            canvas.heightProperty().bind(canvasCell.heightProperty());

            // Add components to the grid
            root.add(canvasCell, 0, 0, 4, 6);
            root.add(switch_btn, 5, 0);
            root.add(find_street_field, 5, 1);
            root.add(find_vehicle_field, 5, 2);
            root.add(add_car_field, 5, 3);
            root.add(log_scroll, 5, 7, 1, 3);
            root.add(vehicle_parameters, 5, 4);
            root.add(delete_vehicle_btn, 5, 5);
            root.add(filter_vehicles, 5, 6);
            root.add(stop_btn, 0, 8);
            root.add(start_btn, 0, 7);
            root.add(step_btn, 1, 8);
            root.add(pause_btn, 1, 7);

            root.getStyleClass().add("root"); // CSS styling for the background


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
        gc.setFill(Color.web("#ffffffff"));
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        // small test marker
        gc.setFill(Color.ORANGE);
        gc.fillOval(10, 10, 12, 12);
    }

    private List<String> getEdges() {


    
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
                    sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
                } else if (os.contains("mac")) {
                    sumoBinary = "/opt/homebrew/bin/sumo";
                } else {
                    sumoBinary = "sumo";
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
        Label log_entry = new Label(message);
        log_info.getChildren().add(log_entry);
        log_scroll.setVvalue(1.0);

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
