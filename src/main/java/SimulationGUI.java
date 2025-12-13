package sim;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.sumo.libtraci.TraCIColor;
import org.eclipse.sumo.libtraci.Vehicle;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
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
 *
 */
public class SimulationGUI extends Application {

    // GUI instance
    private static SimulationGUI gui; // give Main.java access to GUI instance

    // Static controller and config passed from Main
    private static SimulationController staticController;
    private static sim.config.SimConfig staticConfig;

    // Simulation components
    private final VehicleManager vehicleManager = staticController.getVehicleManager();
    private final TrafficLightManager tlManager = staticController.getTrafficLightManager();
    private int simStep = 0;
    private Thread simulationThread;

    // GUI components
    private Button switchButton;
    private Button deleteVehicleButton;
    private Button stopButton;
    private Button startButton;
    private Button stepButton;
    private Button pauseButton;
    private TextField findStreetField;
    private TextField findVehicleField;
    private TextField addCarField;
    private TextField speedParamField;
    private TextField colorParamField;
    private TextField routeParamField;
    private TextField filterMaxSpeedField;
    private TextField filterLocationField;
    private TextField filterColorField;
    private VBox logInfo; 
    private ScrollPane logScroll;
    private Canvas canvas;
    private ComboBox<TextField> vehicleParameters;
    private ComboBox<TextField> filterVehicles;
    private Label hudLabel;
    private Label statusValueLabel;

    // Network shapes loaded from SUMO .net.xml
    private final List<List<Point2D>> netPolylines = new ArrayList<>();
    private double netMinX = Double.POSITIVE_INFINITY;
    private double netMinY = Double.POSITIVE_INFINITY;
    private double netMaxX = Double.NEGATIVE_INFINITY;
    private double netMaxY = Double.NEGATIVE_INFINITY;

    @Override
    public void start(Stage stage) {
        try {
            gui = this; // expose instance for Main loop redraw requests
            stage.setTitle("SUMO Traffic Simulation - Map");

            GridPane root = new GridPane();
            root.getStyleClass().add("root");

            // Columns: 80% canvas, 20% sidebar
            ColumnConstraints canvasCol = new ColumnConstraints();
            canvasCol.setPercentWidth(80);
            canvasCol.setHgrow(Priority.ALWAYS);

            ColumnConstraints sidebarCol = new ColumnConstraints();
            sidebarCol.setPercentWidth(20);
            sidebarCol.setHgrow(Priority.NEVER);

            root.getColumnConstraints().addAll(canvasCol, sidebarCol);

            // Rows: 90% content, 10% control bar
            RowConstraints contentRow = new RowConstraints();
            contentRow.setPercentHeight(90);
            contentRow.setVgrow(Priority.ALWAYS);

            RowConstraints controlRow = new RowConstraints();
            controlRow.setPercentHeight(10);
            controlRow.setVgrow(Priority.NEVER);

            root.getRowConstraints().addAll(contentRow, controlRow);


            canvas = new Canvas(800, 800);
            StackPane canvasCell = new StackPane();
            canvasCell.getStyleClass().add("canvas");
            canvasCell.getChildren().add(canvas);

            canvas.setManaged(false);
            canvas.widthProperty().bind(canvasCell.widthProperty());
            canvas.heightProperty().bind(canvasCell.heightProperty());

            // HUD Label (top-left of the canvas)
            hudLabel = new Label("🚗 Vehicles found on Map");
            hudLabel.getStyleClass().add("hud_label");
            StackPane.setAlignment(hudLabel, Pos.TOP_LEFT);
            StackPane.setMargin(hudLabel, new Insets(12, 0, 0, 12));
            canvasCell.getChildren().add(hudLabel);

            // Zoom buttons (top-right of the canvas)
            Button zoomIn = new Button("＋");
            Button zoomOut = new Button("−");
            zoomIn.getStyleClass().add("zoom_button");
            zoomOut.getStyleClass().add("zoom_button");
            VBox zoomBox = new VBox(5, zoomIn, zoomOut);
            zoomBox.setAlignment(Pos.TOP_RIGHT);
            StackPane.setAlignment(zoomBox, Pos.TOP_RIGHT);
            StackPane.setMargin(zoomBox, new Insets(12, 12, 0, 0));
            canvasCell.getChildren().add(zoomBox);

            // === SIDEBAR ===
            VBox sidebar = new VBox(20);
            sidebar.getStyleClass().add("sidebar");
            sidebar.setPadding(new Insets(12));

            // Close button
            Button closeBtn = new Button("✕");
            closeBtn.getStyleClass().add("close_button");
            closeBtn.setOnAction(e -> System.exit(0));
            HBox closeBox = new HBox(closeBtn);
            closeBox.setAlignment(Pos.TOP_RIGHT);
            
            // Switch to Dashboard
            switchButton = new Button("🗺 Switch to Dashboard");
            switchButton.getStyleClass().add("switch_button");
            switchButton.setMaxWidth(Double.MAX_VALUE);

            // Search for Streetname
            findStreetField = new TextField();
            findStreetField.setPromptText("🔍 Search for Streetname");
            findStreetField.getStyleClass().add("textfield");

            // Search for Vehicle
            findVehicleField = new TextField();
            findVehicleField.setPromptText("🚗 Search for Vehicle");
            findVehicleField.getStyleClass().add("textfield");

            // Add Vehicle(s) button with amount field
            Button addVehicleBtn = new Button("🚗 Add Vehicle(s)");
            addVehicleBtn.getStyleClass().add("standard_button");
            HBox.setHgrow(addVehicleBtn, Priority.ALWAYS);
            addVehicleBtn.setMaxWidth(Double.MAX_VALUE);
            TextField amountField = new TextField();
            amountField.setPromptText("Amount");
            amountField.getStyleClass().add("amount_field");
            amountField.setPrefWidth(120);
            HBox addVehicleRow = new HBox(8, addVehicleBtn, amountField);

            // Change Traffic light state button with ID field
            Button changeTLSBtn = new Button("🚦 Change TLS");
            changeTLSBtn.getStyleClass().add("standard_button");
            changeTLSBtn.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(changeTLSBtn, Priority.ALWAYS); 
            TextField tlsIdField = new TextField();
            tlsIdField.setPromptText("Traffic Light ID");
            tlsIdField.getStyleClass().add("amount_field");
            tlsIdField.setPrefWidth(120);
            changeTLSBtn.setOnAction( e-> {
    
                String tlsId = tlsIdField.getText().trim();
                if (!tlsId.isEmpty() && staticController != null) {
                    try {
                        tlManager.setPhase(tlsId, tlManager.getPhaseCount(tlsId) + 1);
                        addLog("🚦 Changed traffic light state for TLS ID: " + tlsId);
                    } catch (Exception ex) {
                        addLog("❌ Error changing traffic light for TLS ID: " + tlsId + " - " + ex.getMessage());
                    }
                }
            });
            HBox changeTLSRow = new HBox(8, changeTLSBtn, tlsIdField);


            // Vehicle Parameters label
            Label vehicleParamsLabel = new Label("⚙ Vehicle Parameters");
            vehicleParamsLabel.getStyleClass().add("section_label");
            vehicleParamsLabel.setMaxWidth(Double.MAX_VALUE);

            // Parameter fields
            speedParamField = new TextField();
            speedParamField.setPromptText("💨 Speed:");
            speedParamField.getStyleClass().add("param_field");
            colorParamField = new TextField();
            colorParamField.setPromptText("🎨 Color:");
            colorParamField.getStyleClass().add("param_field");
            routeParamField = new TextField();
            routeParamField.setPromptText("🛤 Route:");
            routeParamField.getStyleClass().add("param_field");
            VBox paramFields = new VBox(6, speedParamField, colorParamField, routeParamField);

            // Delete Vehicle
            deleteVehicleButton = new Button("🗑 Delete Vehicle");
            deleteVehicleButton.getStyleClass().add("standard_button");
            deleteVehicleButton.setMaxWidth(Double.MAX_VALUE);

            // Filter Vehicles label
            Label filterVehiclesLabel = new Label("🔍 Filter Vehicles by");
            filterVehiclesLabel.getStyleClass().add("section_label");
            filterVehiclesLabel.setMaxWidth(Double.MAX_VALUE);

            // Filter fields
            filterMaxSpeedField = new TextField();
            filterMaxSpeedField.setPromptText("⏱ Speed:");
            filterMaxSpeedField.getStyleClass().add("param_field");
            filterColorField = new TextField();
            filterColorField.setPromptText("🎨 Color:");
            filterColorField.getStyleClass().add("param_field");
            filterLocationField = new TextField();
            filterLocationField.setPromptText("📍 Location:");
            filterLocationField.getStyleClass().add("param_field");
            VBox filterFields = new VBox(6, filterMaxSpeedField, filterColorField, filterLocationField);

            // Logs secttion
            Label logsLabel = new Label("📋 Logs");
            logsLabel.getStyleClass().add("logs_label");

            logInfo = new VBox(5);
            logInfo.getStyleClass().add("log_box");
            logScroll = new ScrollPane(logInfo);
            logScroll.getStyleClass().add("log_scroll");
            logScroll.setFitToWidth(true);
            VBox.setVgrow(logScroll, Priority.ALWAYS);

            sidebar.getChildren().addAll(
                closeBox,
                switchButton,
                findStreetField,
                findVehicleField,
                addVehicleRow,
                changeTLSRow,
                vehicleParamsLabel,
                paramFields,
                deleteVehicleButton,
                filterVehiclesLabel,
                filterFields,
                logsLabel,
                logScroll
            );

            // Control Bar
            HBox controlBar = new HBox(20);
            controlBar.getStyleClass().add("control_bar");
            controlBar.setPadding(new Insets(10, 10, 10, 10));
            controlBar.setAlignment(Pos.CENTER);


            // Control buttons
            startButton = new Button("Start");
            startButton.getStyleClass().add("start_button");
            startButton.setOnAction(e -> {
                startSimulationLoop();
                updateStatus("Running");
                addLog("▶️ Simulation started");
            });
            
            stepButton = new Button("Step");
            stepButton.getStyleClass().add("step_button");
            stepButton.setOnAction(e -> {
                staticController.step();
                updateStatus("Stepping");
                addLog("⏭️ Simulation step executed");
            });
            
            pauseButton = new Button("Pause");
            pauseButton.getStyleClass().add("pause_button");
            pauseButton.setOnAction(e -> {
                updateStatus("Paused");
                addLog("⏸️ Simulation paused");
            });
            
            stopButton = new Button("Stop");
            stopButton.getStyleClass().add("stop_button");
            stopButton.setOnAction(e -> {
                staticController.stop();
                updateStatus("Stopped");
                addLog("⏹️ Simulation stopped");
            });

            HBox controlBtns = new HBox(10, startButton, stepButton, pauseButton, stopButton);
            controlBtns.setAlignment(Pos.CENTER);

            // Status label - split into two parts
            Label statusTextLabel = new Label("Status: ");
            statusTextLabel.getStyleClass().add("status_text");
            statusValueLabel = new Label("Stopped");
            statusValueLabel.getStyleClass().add("status_value");
            updateStatus("Stopped");
            HBox statusBox = new HBox(0, statusTextLabel, statusValueLabel);
            statusBox.getStyleClass().add("status_box");
            statusBox.setAlignment(Pos.CENTER);
            statusBox.setPadding(new Insets(10, 40, 10, 40));

            // Speed controls
            Button speed50m = new Button("-50%");
            Button speed10m = new Button("-10%");
            Button speed10p = new Button("+10%");
            Button speed50p = new Button("+50%");
            TextField speedField = new TextField();
            speedField.setPromptText(" Speed %");
            speedField.getStyleClass().add("speed_field");
            speedField.setPrefWidth(180);
            speed50m.getStyleClass().add("speed_button");
            speed10m.getStyleClass().add("speed_button");
            speed10p.getStyleClass().add("speed_button");
            speed50p.getStyleClass().add("speed_button");
            HBox speedBox = new HBox(8, speed50m, speed10m, speedField, speed10p, speed50p);
            speedBox.setAlignment(Pos.CENTER);

            // Spacers
            HBox spacer1 = new HBox();
            HBox spacer2 = new HBox();
            HBox.setHgrow(spacer1, Priority.ALWAYS);
            HBox.setHgrow(spacer2, Priority.ALWAYS);

            controlBar.getChildren().addAll(controlBtns, spacer1, statusBox, speedBox, spacer2);

            // Add to the Grid
            root.add(canvasCell, 0, 0);
            root.add(sidebar, 1, 0, 1, 2);
            root.add(controlBar, 0, 1);

            // Redraw when canvas size changes
            canvas.widthProperty().addListener((obs, oldVal, newVal) -> redrawMapPreview(currentVehiclesSnapshot()));
            canvas.heightProperty().addListener((obs, oldVal, newVal) -> redrawMapPreview(currentVehiclesSnapshot()));

            Scene scene = new Scene(root);
            try {
                scene.getStylesheets().add(getClass().getResource("/gui-design.css").toExternalForm());
            } catch (Exception e) {
                // ignore missing CSS while debugging
            }

            stage.setScene(scene);
            stage.setFullScreen(true);
            stage.setFullScreenExitHint("");
            stage.setOnCloseRequest(event -> System.exit(0));
            stage.show();

            // Load the SUMO net file
            try {
                loadNetFile("SumoConfig/net.net.xml");
                System.out.println("Loaded net polylines: " + netPolylines.size());
            } catch (Exception e) {

                e.printStackTrace();
            }

            redrawMapPreview(currentVehiclesSnapshot());
 
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

        /**
     * Setter for the simulation controller from Main.
     * Call this before Application.launch().
     *
     * @param ctrl the simulation controller
     */
    public static void setController(SimulationController controller) {
        staticController = controller;
    }

    /**
     * Setter for the simulation config from Main.
     * Call this before Application.launch().
     *
     * @param config the simulation config
     */
    public static void setConfig(sim.config.SimConfig config) {
        staticConfig = config;
    }

    /**
     * Getter for the simulation controller.
     *
     * @return the simulation controller
     */
    public static SimulationController getController() {
        return staticController;
    }

    /**
     * Getter for the simulation config.
     *
     * @return the simulation config
     */
    public static sim.config.SimConfig getConfig() {
        return staticConfig;
    }

    /**
     * Starts the simulation loop in a background thread.
     */
    private void startSimulationLoop() {
        if (staticController == null) {
            System.err.println("No controller set - cannot start simulation loop");
            return;
        }

        simulationThread = new Thread(() -> {
            try {
                // Call Main.java simulation loop
                Main.runSimulationLoop(staticController);
            } catch (Exception e) {
                System.err.println("Simulation loop error: " + e.getMessage());
                e.printStackTrace();
            }
        });
        simulationThread.setDaemon(true);  // Thread will stop when GUI closes
        simulationThread.start();
    }
    /**
     * Getter for the GUI instance.
     *
     * @return the GUI instance
     */

    public static SimulationGUI getGUI() {
        return gui;
    }

    
    private void updateCanvas(GraphicsContext gc, List<SimVehicle> vehicles) {
        try {
            // Draw vehicles
            if (vehicles != null) {
                for (SimVehicle vehicle : vehicles) {
                    TraCIColor color = vehicle.getColor();
                    System.out.println("Vehicle RGB: R=" + color.getR() + ", G=" + color.getG() + ", B=" + color.getB());
                    String hexColor = String.format("#%02x%02x%02x", color.getR(), color.getG(), color.getB());
                    gc.setFill(Color.web(hexColor));
                    Point2D mapped = mapToCanvas(vehicle.getX(), vehicle.getY());
                    double size = 6.0; // vehicle size on canvas
                    double centerX = mapped.getX() - size / 2; // center the oval
                    double centerY = mapped.getY() - size / 2;
                    gc.fillOval(centerX, centerY, size, size);
                }
            }



        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void drawSimulation(List<SimVehicle> vehicles) {
        try {
            GraphicsContext gc = canvas.getGraphicsContext2D();
            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());  
            
            // Update vehicle count on HUD
            int vehicleCount = vehicles != null ? vehicles.size() : 0;
            hudLabel.setText("🚗 " + vehicleCount + " Vehicles found on Map");


            // Draw network if net file was loaded
            if (!netPolylines.isEmpty() && netMaxX > netMinX && netMaxY > netMinY) {
                gc.setStroke(Color.web("#34332fff")); // dark gray for roads
                gc.setLineWidth(8.0); // road line width

                // Create seperate arrays for X and Y coordinates
                for (List<Point2D> poly : netPolylines) {
                    int polylineLength = poly.size();
                    double[] xs = new double[polylineLength]; // X coordinates
                    double[] ys = new double[polylineLength]; // Y coordinates
                    for (int i = 0; i < polylineLength; i++) {
                        Point2D p = poly.get(i);
                        Point2D mapped = mapToCanvas(p.getX(), p.getY());
                        xs[i] = mapped.getX();
                        ys[i] = mapped.getY();
                    }

                // Draw the polyline
                gc.strokePolyline(xs, ys, polylineLength);
                updateCanvas(gc, vehicles);
                }



                    }
            } catch (Exception e) {
            e.printStackTrace();}
        

    }

    private void addLog(String message) {
        Platform.runLater(() -> {
            // Add timestamp
            String timestamp = java.time.LocalTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")
            );
            // Could potentially also do this with the Simulation Time
            Label logEntry = new Label("[" + timestamp + "] " + message);
            logEntry.getStyleClass().add("log_entry");
            logEntry.setWrapText(true);
            logInfo.getChildren().add(logEntry);
            
            // Auto-scroll to the bottom
            logScroll.setVvalue(1.0);
            
            // Optional: Limit the log entries to prevent too much memory usage
            if (logInfo.getChildren().size() > 100) {
                logInfo.getChildren().remove(0);
            }
        });
    }

    /**
     * Update the status label with the current simulation state.
     * Changes color based on state: Running=green, Paused=yellow, Stopped=red, Stepping=blue
     */
    private void updateStatus(String status) {
        Platform.runLater(() -> {
            statusValueLabel.setText(status);
            
            statusValueLabel.getStyleClass().removeAll("status_running", "status_paused", "status_stopped", "status_stepping");
            
            switch (status) {
                case "Running":
                    statusValueLabel.getStyleClass().add("status_running");
                    break;
                case "Paused":
                    statusValueLabel.getStyleClass().add("status_paused");
                    break;
                case "Stopped":
                    statusValueLabel.getStyleClass().add("status_stopped");
                    break;
                case "Stepping":
                    statusValueLabel.getStyleClass().add("status_stepping");
                    break;
            }
        });
    }


    private void redrawMapPreview(List<SimVehicle> vehicles) {
        Platform.runLater(() -> {
            try {
                List<SimVehicle> data = vehicles != null ? vehicles : currentVehiclesSnapshot();
                drawSimulation(data);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * Request a redraw from any thread (e.g. main simulation loop).
     * Falls back to current cached vehicles if none provided.
     */
    public static void requestRedrawMapPreview(List<SimVehicle> vehicles) {
        SimulationGUI instance = gui;
        if (instance == null) return;
        instance.redrawMapPreview(vehicles);
    }

    private List<SimVehicle> currentVehiclesSnapshot() {
        if (staticController == null) return new ArrayList<>();
        try {
            return staticController.getVehicleManager().getVehiclesCached();
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    /**
     * Load SUMO .net.xml and extract lane shapes.
     * Expects lane elements with a "shape" attribute like "x1,y1 x2,y2 ...".
     */
    private void loadNetFile(String netFilePath) {
        try {
            File f = new File(netFilePath);
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(f);
            resetNetPolylines(doc);} 
        catch (Exception e) { 
            e.printStackTrace();}
    }


    /**
     * Reset and load polylines from the SUMO net XML Document.
     * Gets shapes from lanes as strings and converts to lists of Point2D.
     * Determines network bounds while loading.
     * 
     * @param doc XML Document of the SUMO .net.xml file
     */
    private void resetNetPolylines(Document doc) {
        try {

            // Reset bounds to extremes
            netMinX = Double.POSITIVE_INFINITY;
            netMinY = Double.POSITIVE_INFINITY;
            netMaxX = Double.NEGATIVE_INFINITY;
            netMaxY = Double.NEGATIVE_INFINITY;

            NodeList laneList = doc.getElementsByTagName("lane");

            for (int i = 0; i < laneList.getLength(); i++) {
                Element lane = (Element) laneList.item(i);
                String laneShape = lane.getAttribute("shape"); // e.g. "x1,y1 x2,y2 ..."
                String[] points = laneShape.split("\\s+"); // split by whitespace
                List<Point2D> poly = new ArrayList<>();
                for (String p : points) {
                    String[] xy = p.split(","); // split x and y
                    double x = Double.parseDouble(xy[0]); // X Coordinate String to double
                    double y = Double.parseDouble(xy[1]); // Y Coordinate String to double
                    poly.add(new Point2D(x, y));

                    //determine new bounds
                    if (x < netMinX) {netMinX = x;}
                    if (y < netMinY) {netMinY = y;}
                    if (x > netMaxX) {netMaxX = x;}
                    if (y > netMaxY) {netMaxY = y;}
                }
                
                netPolylines.add(poly);
                
                }
        } catch (Exception e) {
            e.printStackTrace();
            }

    }

    /**
     * Map SUMO world coordinate to canvas coordinate.
     * Flips Y so SUMO's +Y up becomes canvas +Y down.
     */
    private Point2D mapToCanvas(double worldX, double worldY) {
        if (canvas == null) {
            return new Point2D(0, 0); // fail-safe in case canvas not initialized
        }
        double cw = canvas.getWidth();
        double ch = canvas.getHeight();

        double drawingWidth = netMaxX - netMinX; // width of the area to be drawn
        double drawingHeight = netMaxY - netMinY; // height of the area to be drawn

        double scale = (ch / drawingHeight) * 0.95; // scale to height (landscape) with small padding (95%)

        //scaling
        double drawWidth = drawingWidth * scale;
        double drawHeight = drawingHeight * scale;

        //centering offsets
        double offsetX = (cw - drawWidth) / 2.0;
        double offsetY = (ch - drawHeight) / 2.0;

        double x = (worldX - netMinX) * scale + offsetX;

        // flip y: SUMO positive Y is up, canvas positive Y is down
        double y = (netMaxY - worldY) * scale + offsetY;

        return new Point2D(x, y); // mapped canvas coordinate
    }

        public static void main(String[] args) {
        launch(args);
    }
}