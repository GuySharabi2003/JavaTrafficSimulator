package gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.eclipse.sumo.libtraci.TraCIColor;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import sim.model.SimVehicle;

/**
 * Panel that contains the drawing canvas for the map and the vehicles.
 * <p>
 * It is responsible for loading the static SUMO net file, mapping world
 * coordinates to canvas coordinates and rendering the network and all
 * vehicle snapshots.
 */
public class SimulationPanel {

    private final SimulationViewModel viewModel;
    private final Canvas canvas;            // Fahrzeuge + Lane-Ampeln
    private final Canvas backgroundCanvas;  // statisches Netz
    private final StackPane canvasContainer;
    private final Label hudLabel;

    // Network shapes loaded from SUMO .net.xml
    private final List<List<Point2D>> netPolylines = new ArrayList<>();
    private double netMinX = Double.POSITIVE_INFINITY;
    private double netMinY = Double.POSITIVE_INFINITY;
    private double netMaxX = Double.NEGATIVE_INFINITY;
    private double netMaxY = Double.NEGATIVE_INFINITY;

    // Liste der Lane-Geometrien (zusammen mit Lane-IDs)
    private static class LaneShape {
        final String laneId;
        final List<Point2D> poly;

        LaneShape(String laneId, List<Point2D> poly) {
            this.laneId = laneId;
            this.poly = poly;
        }
    }
    private final List<LaneShape> laneShapes = new ArrayList<>();

    public SimulationPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;

        this.backgroundCanvas = new Canvas(800, 800);
        this.canvas = new Canvas(800, 800);
        this.canvasContainer = new StackPane();
        canvasContainer.getStyleClass().add("canvas");

        // Hintergrund zuerst, dann Fahrzeuge / Lane-Ampeln
        canvasContainer.getChildren().add(backgroundCanvas);
        canvasContainer.getChildren().add(canvas);

        backgroundCanvas.setManaged(false);
        backgroundCanvas.widthProperty().bind(canvasContainer.widthProperty());
        backgroundCanvas.heightProperty().bind(canvasContainer.heightProperty());

        canvas.setManaged(false);
        canvas.widthProperty().bind(canvasContainer.widthProperty());
        canvas.heightProperty().bind(canvasContainer.heightProperty());

        // HUD label for vehicle count
        hudLabel = new Label("🚗 Vehicles found on Map");
        hudLabel.getStyleClass().add("hud_label");
        StackPane.setAlignment(hudLabel, Pos.TOP_LEFT);
        StackPane.setMargin(hudLabel, new Insets(12, 0, 0, 12));
        canvasContainer.getChildren().add(hudLabel);

        // Zoom buttons (nur Optik)
        Button zoomIn = new Button("＋");
        Button zoomOut = new Button("−");
        zoomIn.getStyleClass().add("zoom_button");
        zoomOut.getStyleClass().add("zoom_button");
        VBox zoomBox = new VBox(5, zoomIn, zoomOut);
        zoomBox.setAlignment(Pos.TOP_RIGHT);
        StackPane.setAlignment(zoomBox, Pos.TOP_RIGHT);
        StackPane.setMargin(zoomBox, new Insets(12, 12, 0, 0));
        canvasContainer.getChildren().add(zoomBox);
    }

    public StackPane getCanvasContainer() {
        return canvasContainer;
    }

    public Canvas getCanvas() {
        return canvas;
    }

    /**
     * Loads the static SUMO net file and extracts lane shapes
     * as polylines for drawing the road network.
     */
    public void loadNetFile(String netFilePath) {
        try {
            File f = new File(netFilePath);
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(f);
            resetNetPolylines(doc);
            drawNetworkOnce();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void resetNetPolylines(Document doc) {
        try {
            netPolylines.clear();
            laneShapes.clear();

            netMinX = Double.POSITIVE_INFINITY;
            netMinY = Double.POSITIVE_INFINITY;
            netMaxX = Double.NEGATIVE_INFINITY;
            netMaxY = Double.NEGATIVE_INFINITY;

            NodeList laneList = doc.getElementsByTagName("lane");
            for (int i = 0; i < laneList.getLength(); i++) {
                Element lane = (Element) laneList.item(i);
                String laneId = lane.getAttribute("id");
                String laneShape = lane.getAttribute("shape");
                if (laneShape == null || laneShape.isEmpty()) {
                    continue;
                }

                String[] points = laneShape.split("\\s+");
                List<Point2D> poly = new ArrayList<>();
                for (String p : points) {
                    String[] xy = p.split(",");
                    double x = Double.parseDouble(xy[0]);
                    double y = Double.parseDouble(xy[1]);
                    poly.add(new Point2D(x, y));

                    if (x < netMinX) netMinX = x;
                    if (y < netMinY) netMinY = y;
                    if (x > netMaxX) netMaxX = x;
                    if (y > netMaxY) netMaxY = y;
                }
                netPolylines.add(poly);
                laneShapes.add(new LaneShape(laneId, poly));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void redraw(List<SimVehicle> vehicles) {
        if (vehicles == null) {
            vehicles = viewModel.getVehicles();
        }
        drawSimulation(vehicles);
    }

    private void drawSimulation(List<SimVehicle> vehicles) {
        try {
            GraphicsContext gc = canvas.getGraphicsContext2D();
            gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

            int vehicleCount = vehicles != null ? vehicles.size() : 0;
            hudLabel.setText("🚗 " + vehicleCount + " Vehicles found on Map");

            // Lane-Ampeln zeichnen, Farben aus SimulationGUI
            Map<String, java.awt.Color> laneIdToColor = SimulationGUI.getGUI().getLaneIdToColor();
            double signalSize = 6.0;

            if (laneIdToColor != null) {
                for (LaneShape laneShape : laneShapes) {
                    java.awt.Color awtCol = laneIdToColor.get(laneShape.laneId);
                    if (awtCol == null) continue;

                    Color fxCol = Color.color(
                            awtCol.getRed() / 255.0,
                            awtCol.getGreen() / 255.0,
                            awtCol.getBlue() / 255.0
                    );
                    // Ampel am LANE-ENDE (letzter Punkt der Polyline)
                    List<Point2D> poly = laneShape.poly;
                    if (poly.isEmpty()) continue;
                    Point2D end = poly.get(poly.size() - 1);
                    Point2D mapped = mapToCanvas(end.getX(), end.getY());

                    gc.setFill(fxCol);
                    gc.fillRect(mapped.getX() - signalSize / 2,
                                mapped.getY() - signalSize / 2,
                                signalSize, signalSize);
                }
            }

            // Fahrzeuge zeichnen
            if (vehicles != null) {
                for (SimVehicle vehicle : vehicles) {
                    try {
                        TraCIColor c = vehicle.getColor();
                        double r = c.getR();
                        double g = c.getG();
                        double b = c.getB();
                        if (r > 1.0 || g > 1.0 || b > 1.0) {
                            r /= 255.0;
                            g /= 255.0;
                            b /= 255.0;
                        }
                        Color fxColor = new Color(r, g, b, 1.0);
                        gc.setFill(fxColor);

                        double length = vehicle.getLength();
                        double width = vehicle.getWidth();
                        double angle = vehicle.getAngle();

                        if (length <= 0) length = 4.5;
                        if (width <= 0) width = 1.8;

                        Point2D p0 = mapToCanvas(vehicle.getX(), vehicle.getY());
                        Point2D p1 = mapToCanvas(vehicle.getX() + 1, vehicle.getY());
                        double scale = p1.getX() - p0.getX();
                        double drawLength = length * scale;
                        double drawWidth = width * scale;

                        gc.save();
                        gc.translate(p0.getX(), p0.getY());
                        gc.rotate(-(angle - 90));
                        gc.fillRect(-drawLength / 2, -drawWidth / 2, drawLength, drawWidth);
                        gc.restore();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Zeichnet das Netz einmalig auf das Hintergrund-Canvas.
     */
    private void drawNetworkOnce() {
        try {
            GraphicsContext gc = backgroundCanvas.getGraphicsContext2D();
            gc.clearRect(0, 0, backgroundCanvas.getWidth(), backgroundCanvas.getHeight());
            if (!netPolylines.isEmpty() && netMaxX > netMinX && netMaxY > netMinY) {
                gc.setStroke(Color.web("#34332fff"));
                gc.setLineWidth(8.0);
                for (List<Point2D> poly : netPolylines) {
                    int polylineLength = poly.size();
                    double[] xs = new double[polylineLength];
                    double[] ys = new double[polylineLength];
                    for (int i = 0; i < polylineLength; i++) {
                        Point2D p = poly.get(i);
                        Point2D mapped = mapToCanvas(p.getX(), p.getY());
                        xs[i] = mapped.getX();
                        ys[i] = mapped.getY();
                    }
                    gc.strokePolyline(xs, ys, polylineLength);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Maps world (SUMO) coordinates to canvas coordinates.
     */
    private Point2D mapToCanvas(double worldX, double worldY) {
        double cw = canvas.getWidth();
        double ch = canvas.getHeight();

        double drawingWidth = netMaxX - netMinX;
        double drawingHeight = netMaxY - netMinY;

        if (drawingWidth <= 0 || drawingHeight <= 0) {
            return new Point2D(0, 0);
        }

        double scale = (ch / drawingHeight) * 0.95;

        double drawWidth = drawingWidth * scale;
        double drawHeight = drawingHeight * scale;

        double offsetX = (cw - drawWidth) / 2.0;
        double offsetY = (ch - drawHeight) / 2.0;

        double x = (worldX - netMinX) * scale + offsetX;
        double y = (netMaxY - worldY) * scale + offsetY;

        return new Point2D(x, y);
    }
}
