import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javafx.application.Application;
import javafx.application.Platform;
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

    // Simulation components
    private SimulationController controller;
    private VehicleManager vehicleManager;
    private TrafficLightManager tlManager;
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
    private TextField filterMinSpeedField;
    private TextField filterColorField;
    private VBox logInfo; 
    private ScrollPane logScroll;
    private Canvas canvas;
    private ComboBox<TextField> vehicleParameters;
    private ComboBox<TextField> filterVehicles;
    private Label hudLabel;

    // Network shapes loaded from SUMO .net.xml
    private final List<List<Point2D>> netPolylines = new ArrayList<>();
    private double netMinX = Double.POSITIVE_INFINITY;
    private double netMinY = Double.POSITIVE_INFINITY;
    private double netMaxX = Double.NEGATIVE_INFINITY;
    private double netMaxY = Double.NEGATIVE_INFINITY;

    @Override
    public void start(Stage stage) {
        try {
            
            
            stage.setTitle("SUMO Traffic Simulation - Map");
            stage.setWidth(1200);
            stage.setHeight(578);
            

            GridPane root = new GridPane();

              
            // Columns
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

            // Rows

            // First row
            RowConstraints row1 = new RowConstraints();
            row1.setPercentHeight(15);
            root.getRowConstraints().add(row1);

            // Next 8 rows
            for (int i = 0; i < 8; i++) {
                RowConstraints row = new RowConstraints();
                row.setPercentHeight(10);
                root.getRowConstraints().add(row);
            }

            // Main canvas for drawing simulation
            canvas = new Canvas(800, 800);

            // Cell for the canvas
            StackPane canvasCell = new StackPane();
            canvasCell.getChildren().add(canvas);

            // Bind canvas size to the
            canvas.setManaged(false);
            canvas.widthProperty().bind(canvasCell.widthProperty());
            canvas.heightProperty().bind(canvasCell.heightProperty());

            // Buttons
            switchButton = new Button("Switch to Dashboard");
            deleteVehicleButton = new Button("Delete Vehicle");
            stopButton = new Button("Stop");
            startButton = new Button("Start");
            stepButton = new Button("Step");
            pauseButton = new Button("Pause");

            // Text fields
            findStreetField = new TextField();
            findStreetField.setPromptText("Find Street");
            findVehicleField = new TextField();
            findVehicleField.setPromptText("Find Vehicle");
            addCarField = new TextField();
            addCarField.setPromptText("Add Car at (x,y)");

            // Dropdown Text fields
            speedParamField = new TextField();
            speedParamField.setPromptText("Speed");
            colorParamField = new TextField();
            colorParamField.setPromptText("Color");
            routeParamField = new TextField();
            routeParamField.setPromptText("Route");
            filterMaxSpeedField = new TextField();
            filterMaxSpeedField.setPromptText("Max Speed");
            filterMinSpeedField = new TextField();
            filterMinSpeedField.setPromptText("Min Speed");
            filterColorField = new TextField();
            filterColorField.setPromptText("Color");

            // Dropdowns
            vehicleParameters = new ComboBox<>();
            vehicleParameters.setPromptText("Vehicle Parameters");
            vehicleParameters.getItems().addAll(
                speedParamField,
                colorParamField,
                routeParamField
            );

            filterVehicles = new ComboBox<>();
            filterVehicles.setPromptText("Filter Vehicles by");
            filterVehicles.getItems().addAll(
                filterMaxSpeedField,
                filterMinSpeedField,
                filterColorField
            );
            

            // Log info 
            logInfo = new VBox();
            logInfo.getChildren().addAll(
                new Label("Simulation Log:"),
                new Label("------------------")
            );
            logScroll = new ScrollPane(logInfo);

            //Labels
            hudLabel = new Label("Step: " + simStep + "\nVehicles: 0");


            // Button styles and actions
            switchButton.getStyleClass().add("switch_button");
            switchButton.setOnAction(e -> {
                // Handle view switching
            });
            deleteVehicleButton.getStyleClass().add("standard_button");
            deleteVehicleButton.setOnAction(e -> {
                // Handle vehicle deletion
            });
            stopButton.getStyleClass().add("stop_button");
            stopButton.setOnAction(e -> {
                // Handle simulation stop
            });
            startButton.getStyleClass().add("start_button");
            startButton.setOnAction(e -> {
                // Handle simulation start
            });
            stepButton.getStyleClass().add("step_button");
            stepButton.setOnAction(e -> {
                // Handle simulation step
            });
            pauseButton.getStyleClass().add("pause_button");
            pauseButton.setOnAction(e -> {
                // Handle simulation pause
            });

            // Text field styles and actions
            findStreetField.getStyleClass().add("textfield");
            findStreetField.setOnAction(e -> {
                // Handle find street action
            });

            findVehicleField.getStyleClass().add("textfield");
            findVehicleField.setOnAction(e -> {System.out.println("Find Vehicle button clicked");
                // Handle find vehicle action
            });

            addCarField.getStyleClass().add("textfield");
            addCarField.setOnAction(e -> {
                // Handle add car action
            });

            //Label styles
            hudLabel.getStyleClass().add("hud_label");

            // canvas styles
            canvasCell.getStyleClass().add("canvas");


            speedParamField.getStyleClass().add("textfield");
            colorParamField.getStyleClass().add("textfield");
            routeParamField.getStyleClass().add("textfield");
            filterMaxSpeedField.getStyleClass().add("textfield");
            filterMinSpeedField.getStyleClass().add("textfield");
            filterColorField.getStyleClass().add("textfield");

            // Dropdown styles
            vehicleParameters.getStyleClass().add("textfield");
            filterVehicles.getStyleClass().add("textfield");
            
            // Log scroll styles and location
            logScroll.getStyleClass().add("log_scroll");
            StackPane.setAlignment(hudLabel, Pos.TOP_LEFT);

            // Redraw when canvas size changes
            canvas.widthProperty().addListener((obs, oldVal, newVal) -> redrawMapPreview());
            canvas.heightProperty().addListener((obs, oldVal, newVal) -> redrawMapPreview());

            // Add components to the grid
            root.add(canvasCell, 0, 0, 4, 6);
            root.add(switchButton, 5, 0);
            root.add(findStreetField, 5, 1);
            root.add(findVehicleField, 5, 2);
            root.add(addCarField, 5, 3);
            root.add(logScroll, 5, 7, 1, 3);
            root.add(vehicleParameters, 5, 4);
            root.add(deleteVehicleButton, 5, 5);
            root.add(filterVehicles, 5, 6);
            root.add(stopButton, 0, 8);
            root.add(startButton, 0, 7);
            root.add(stepButton, 1, 8);
            root.add(pauseButton, 1, 7);
            canvasCell.getChildren().add(hudLabel);

            root.getStyleClass().add("root"); // CSS styling for the  main GUI background




            Scene scene = new Scene(root, 1200, 578);

            try {
                scene.getStylesheets().add(
                    getClass().getResource("gui-design.css").toExternalForm()
                );
            } catch (Exception e) {
                // ignore missing CSS while debugging
            }
            
            // Show stage
            stage.setScene(scene);
            stage.show();
            
            stage.setOnCloseRequest(event -> {
                System.exit(0);
            });
            
            // Load the SUMO net file (path relative to working dir). Adjust path if needed.
            try {
                loadNetFile("SumoConfig/net.net.xml");
                final String bounds = "[" + netMinX + "," + netMinY + "] - [" + netMaxX + "," + netMaxY + "]";
                System.out.println("Loaded net polylines: " + netPolylines.size() + " bounds: " + bounds);
            } catch (Exception e) {

                e.printStackTrace();
            }

            // Initial preview draw (so the canvas isn't blank)
            redrawMapPreview();
 
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateGUI() {
        try {
                // to be implemented: update HUD, vehicle list, map
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private void drawSimulation(List<SimVehicle> vehicles) {
        try {
            GraphicsContext gc = canvas.getGraphicsContext2D();  

            // Draw network if net file was loaded
            if (!netPolylines.isEmpty() && netMaxX > netMinX && netMaxY > netMinY) {
                gc.setStroke(Color.web("#34332fff")); // dark gray for roads
                gc.setLineWidth(2.0); // road line width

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
                }



                    }
            } catch (Exception e) {
            e.printStackTrace();}
        

    }

    private void addLog(String message) {
       
            Label logEntry = new Label(message);
            logInfo.getChildren().add(logEntry);
            logScroll.setVvalue(1.0);
        
    }


    private void redrawMapPreview() {
        Platform.runLater(() -> {
            try {
                drawSimulation(new ArrayList<>()); // vehicle list to be added later
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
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