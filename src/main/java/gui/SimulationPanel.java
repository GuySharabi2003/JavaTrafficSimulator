package gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.eclipse.sumo.libtraci.TraCIColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import sim.core.SimulationController;
import sim.manager.StatsSnapshot;
import sim.model.SimVehicle;


/**
 * Visual panel that draws the SUMO network and all vehicles.
 * It handles zooming, panning, mouse clicks and traffic light visualization.
 */
public class SimulationPanel {

    /**
     * Markiert eine Edge anhand ihrer ID (z.B. für Start/Destination/Streetname-Auswahl).
     * Sucht die Polyline und ruft setSelectedEdge auf.
     * @param edgeId Die zu markierende Edge-ID
     * @return true, wenn die Edge gefunden und markiert wurde, sonst false
     */
    public boolean highlightEdgeById(String edgeId) {
        System.out.println("[DEBUG] highlightEdgeById called with edgeOrStreetName=" + edgeId);
        if (edgeId == null) {
            System.out.println("[DEBUG] edgeOrStreetName is null, clearing selection");
            clearSelectedEdge();
            return false;
        }
        // Try street name mapping first
        java.util.List<LaneShape> lanes = streetNameToLanes.get(edgeId);
        if (lanes != null && !lanes.isEmpty()) {
            java.util.List<java.util.List<javafx.geometry.Point2D>> polylines = new java.util.ArrayList<>();
            for (LaneShape lane : lanes) {
                polylines.add(lane.poly);
            }
            setSelectedEdgeMulti(edgeId, polylines);
            return true;
        }
        // Fallback: treat as edgeId prefix
        List<javafx.geometry.Point2D> combinedPolyline = new ArrayList<>();
        int laneCount = 0;
        for (LaneShape lane : laneShapes) {
            if (lane.laneId.startsWith(edgeId)) {
                combinedPolyline.addAll(lane.poly);
                laneCount++;
            }
        }
        if (laneCount > 0) {
            setSelectedEdgeSingle(edgeId, combinedPolyline);
            return true;
        }
        clearSelectedEdge();
        return false;
    }

    /**
     * Entfernt die aktuelle Edge-Markierung (z.B. wenn Auswahl aufgehoben wird).
     */
    public void clearEdgeHighlight() {
        clearSelectedEdge();
    }
    private String selectedEdgeId = null;
    private List<List<javafx.geometry.Point2D>> selectedEdgePolylines = null;

    private List<List<javafx.geometry.Point2D>> selectedEdgePolylinesWorld = null;

    public void setSelectedEdgeSingle(String edgeId, List<javafx.geometry.Point2D> polyline) {
        List<List<javafx.geometry.Point2D>> polylines = new ArrayList<>();
        polylines.add(polyline);
        setSelectedEdgeMulti(edgeId, polylines);
    }

    // New: highlight multiple polylines (all lanes of an edge)
    public void setSelectedEdgeMulti(String edgeId, List<List<javafx.geometry.Point2D>> polylines) {
        this.selectedEdgeId = edgeId;
        this.selectedEdgePolylinesWorld = polylines;
        updateEdgeHighlightOverlay();
    }

    private void updateEdgeHighlightOverlay() {
        if (selectedEdgePolylinesWorld == null) {
            edgeHighlightLayer.clearSelection();
            return;
        }
        List<List<javafx.geometry.Point2D>> canvasPolylines = new ArrayList<>();
        for (List<javafx.geometry.Point2D> poly : selectedEdgePolylinesWorld) {
            List<javafx.geometry.Point2D> mapped = new ArrayList<>();
            for (javafx.geometry.Point2D p : poly) {
                mapped.add(mapToCanvas(p.getX(), p.getY()));
            }
            canvasPolylines.add(mapped);
        }
        edgeHighlightLayer.setSelectedEdge(selectedEdgeId, canvasPolylines);
    }

    public void clearSelectedEdge() {
        this.selectedEdgeId = null;
        this.selectedEdgePolylinesWorld = null;
        edgeHighlightLayer.clearSelection();
    }

    public String getSelectedEdgeId() {
        return selectedEdgeId;
    }

    public List<List<javafx.geometry.Point2D>> getSelectedEdgePolylines() {
        return selectedEdgePolylines;
    }
    private static final Logger log = LoggerFactory.getLogger(SimulationPanel.class);

    private final SimulationViewModel viewModel;
    private final Canvas canvas;            // Vehicles + lane signals
    private final Canvas backgroundCanvas;  // Static network
    private final EdgeHighlightLayer edgeHighlightLayer;
    private final StackPane canvasContainer;
    private final Label hudLabel;

    // Network shapes loaded from SUMO .net.xml
    private final List<List<Point2D>> netPolylines = new ArrayList<>();
    private double netMinX = Double.POSITIVE_INFINITY;
    private double netMinY = Double.POSITIVE_INFINITY;
    private double netMaxX = Double.NEGATIVE_INFINITY;
    private double netMaxY = Double.NEGATIVE_INFINITY;

    // Zoom + panning
    private double zoomFactor = 1.0;
    private double panX = 0;
    private double panY = 0;
    private double dragStartX;
    private double dragStartY;
    private double panStartX;
    private double panStartY;

    // Lane geometry
    private static class LaneShape {
        final String laneId;
        final List<Point2D> poly;
        LaneShape(String laneId, List<Point2D> poly) {
            this.laneId = laneId;
            this.poly = poly;
        }
    }

    private final List<LaneShape> laneShapes = new ArrayList<>();
    // World-space bounds for each lane polyline (same order as laneShapes)
    private final java.util.List<javafx.geometry.Rectangle2D> laneBoundsWorld = new java.util.ArrayList<>();
    // Cached lane end positions (in canvas space) for faster signal drawing
    private final java.util.Map<String, Point2D> laneEndPosCanvas = new java.util.HashMap<>();

    // Click hit data (kept per redraw)
    // Replaced inner-class-based clickable objects with simple refs and bounds

    // Click hit data (kept per redraw)
    private final List<SimVehicle> drawVehicleRefs = new ArrayList<>();
    private final List<Rectangle2D> drawVehicleBounds = new ArrayList<>();
    private final List<String> drawSignalLaneIds = new ArrayList<>();
    private final List<Rectangle2D> drawSignalBounds = new ArrayList<>();

    private final java.util.Map<String, java.util.List<LaneShape>> streetNameToLanes = new java.util.HashMap<>();

    /**
     * Creates a new simulation panel bound to the given view model.
     * It sets up the canvases, HUD, zoom controls and mouse handlers. 
     *
     * @param viewModel View model used to fetch current vehicles and log messages.
     */
    public SimulationPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.backgroundCanvas = new Canvas(800, 800);
        this.canvas = new Canvas(800, 800);
        this.edgeHighlightLayer = new EdgeHighlightLayer(800, 800);

        // Container
        this.canvasContainer = new StackPane();
        canvasContainer.getStyleClass().add("canvas");
        canvasContainer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        StackPane.setAlignment(backgroundCanvas, Pos.TOP_LEFT);
        StackPane.setAlignment(canvas, Pos.TOP_LEFT);
        StackPane.setAlignment(edgeHighlightLayer, Pos.TOP_LEFT);

        canvasContainer.getChildren().add(backgroundCanvas);
        canvasContainer.getChildren().add(canvas);
        canvasContainer.getChildren().add(edgeHighlightLayer);

        backgroundCanvas.setManaged(false);
        canvas.setManaged(false);
        edgeHighlightLayer.setManaged(false);

        canvas.widthProperty().addListener((obs, oldW, newW) -> edgeHighlightLayer.setPrefWidth(newW.doubleValue()));
        canvas.heightProperty().addListener((obs, oldH, newH) -> edgeHighlightLayer.setPrefHeight(newH.doubleValue()));
        canvasContainer.widthProperty().addListener((obs, oldW, newW) -> updateEdgeHighlightOverlay());
        canvasContainer.heightProperty().addListener((obs, oldH, newH) -> updateEdgeHighlightOverlay());

        canvasContainer.widthProperty().addListener((obs, oldW, newW) -> {
            backgroundCanvas.setWidth(newW.doubleValue());
            canvas.setWidth(newW.doubleValue());
            drawNetworkOnce();
            redraw(null);
        });

        canvasContainer.heightProperty().addListener((obs, oldH, newH) -> {
            backgroundCanvas.setHeight(newH.doubleValue());
            canvas.setHeight(newH.doubleValue());
            drawNetworkOnce();
            redraw(null);
        });

            canvas.widthProperty().addListener((obs, oldW, newW) -> edgeHighlightLayer.setPrefWidth(newW.doubleValue()));
            canvas.heightProperty().addListener((obs, oldH, newH) -> edgeHighlightLayer.setPrefHeight(newH.doubleValue()));
            canvasContainer.widthProperty().addListener((obs, oldW, newW) -> edgeHighlightLayer.redraw());
            canvasContainer.heightProperty().addListener((obs, oldH, newH) -> edgeHighlightLayer.redraw());
        hudLabel = new Label("🚗 Vehicles found on Map");
        hudLabel.getStyleClass().add("hud_label");
        StackPane.setAlignment(hudLabel, Pos.TOP_LEFT);
        StackPane.setMargin(hudLabel, new Insets(12, 0, 0, 12));
        hudLabel.setMouseTransparent(true);
        canvasContainer.getChildren().add(hudLabel);

        // Zoom buttons
        Button zoomIn = new Button("＋");
        Button zoomOut = new Button("−");
        zoomIn.getStyleClass().add("zoom_button");
        zoomOut.getStyleClass().add("zoom_button");
        VBox zoomBox = new VBox(5, zoomIn, zoomOut);
        zoomBox.setAlignment(Pos.TOP_RIGHT);
        StackPane.setAlignment(zoomBox, Pos.TOP_RIGHT);
        StackPane.setMargin(zoomBox, new Insets(12, 12, 0, 0));
        canvasContainer.getChildren().add(zoomBox);

        zoomIn.setOnAction(e -> setZoomFactor(getZoomFactor() * 1.2));
        zoomOut.setOnAction(e -> setZoomFactor(getZoomFactor() / 1.2));

        // Mouse wheel zoom
        canvas.addEventFilter(ScrollEvent.SCROLL, ev -> {
            double factor = ev.getDeltaY() > 0 ? 1.1 : 0.9;
            setZoomFactor(getZoomFactor() * factor);
        });

        // Mouse click handling for vehicles and signals
        canvasContainer.setOnMouseClicked(event -> {
            double mx = event.getX();
            double my = event.getY();
            System.out.println("CLICK canvas: " + mx + "," + my);
            handleClick(mx, my);
        });

        // Drag for panning
        canvasContainer.setOnMousePressed(e -> {
            dragStartX = e.getX();
            dragStartY = e.getY();
            panStartX = panX;
            panStartY = panY;
        });

        canvasContainer.setOnMouseDragged(e -> {
            double dx = e.getX() - dragStartX;
            double dy = e.getY() - dragStartY;
            panX = panStartX + dx;
            panY = panStartY + dy;
            drawNetworkOnce();
            redraw(null);
            updateEdgeHighlightOverlay();
        });
    }

    /**
     * Returns the container that holds both canvases and HUD.
     * This node is used as part of the main window layout. 
     *
     * @return StackPane containing the simulation view.
     */
    public StackPane getCanvasContainer() {
        return canvasContainer;
    }

    /**
     * Returns the foreground canvas where vehicles and signals are drawn.
     *
     * @return Canvas used for dynamic drawing.
     */
    public Canvas getCanvas() {
        return canvas;
    }

    /**
     * Loads a SUMO network file and prepares its geometry for drawing.
     * The network is then drawn once onto the background canvas.
     *
     * @param netFilePath Path to the SUMO .net.xml file.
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

    /**
     * Resets and rebuilds all lane polylines from the given network document.
     * It also updates the bounding box used for later coordinate mapping.
     *
     * @param doc Parsed XML document of the SUMO network.
     */
    private void resetNetPolylines(Document doc) {
        try {
            netPolylines.clear();
            laneShapes.clear();
            laneBoundsWorld.clear();
            laneEndPosCanvas.clear();
            streetNameToLanes.clear();
            netMinX = Double.POSITIVE_INFINITY;
            netMinY = Double.POSITIVE_INFINITY;
            netMaxX = Double.NEGATIVE_INFINITY;
            netMaxY = Double.NEGATIVE_INFINITY;

            // Build a map from edge id to street name
            java.util.Map<String, String> edgeIdToStreetName = new java.util.HashMap<>();
            NodeList edgeList = doc.getElementsByTagName("edge");
            for (int i = 0; i < edgeList.getLength(); i++) {
                Element edge = (Element) edgeList.item(i);
                String edgeId = edge.getAttribute("id");
                if (edgeId == null || edgeId.isEmpty() || edgeId.startsWith(":")) continue;
                String streetName = edge.getAttribute("name");
                if (streetName == null || streetName.isEmpty()) streetName = edgeId;
                edgeIdToStreetName.put(edgeId, streetName);
            }

            NodeList laneList = doc.getElementsByTagName("lane");
            for (int i = 0; i < laneList.getLength(); i++) {
                Element lane = (Element) laneList.item(i);
                String laneId = lane.getAttribute("id");
                String laneShape = lane.getAttribute("shape");
                if (laneShape == null || laneShape.isEmpty()) {
                    continue;
                }
                String[] points = laneShape.split(" ");
                List<Point2D> poly = new ArrayList<>();
                double lminX = Double.POSITIVE_INFINITY;
                double lminY = Double.POSITIVE_INFINITY;
                double lmaxX = Double.NEGATIVE_INFINITY;
                double lmaxY = Double.NEGATIVE_INFINITY;
                for (String p : points) {
                    String[] xy = p.split(",");
                    double x = Double.parseDouble(xy[0]);
                    double y = Double.parseDouble(xy[1]);
                    poly.add(new Point2D(x, y));

                    if (x < netMinX) netMinX = x;
                    if (y < netMinY) netMinY = y;
                    if (x > netMaxX) netMaxX = x;
                    if (y > netMaxY) netMaxY = y;

                    if (x < lminX) lminX = x;
                    if (y < lminY) lminY = y;
                    if (x > lmaxX) lmaxX = x;
                    if (y > lmaxY) lmaxY = y;
                }
                netPolylines.add(poly);
                laneShapes.add(new LaneShape(laneId, poly));
                // store world-space bounds for culling
                if (lminX != Double.POSITIVE_INFINITY && lminY != Double.POSITIVE_INFINITY
                        && lmaxX != Double.NEGATIVE_INFINITY && lmaxY != Double.NEGATIVE_INFINITY) {
                    laneBoundsWorld.add(new Rectangle2D(lminX, lminY, Math.max(0, lmaxX - lminX), Math.max(0, lmaxY - lminY)));
                } else {
                    laneBoundsWorld.add(new Rectangle2D(0, 0, 0, 0));
                }

                // Map lane to street name (by edge id prefix)
                String edgeId = laneId;
                int underscoreIdx = laneId.indexOf('_');
                if (underscoreIdx > 0) {
                    edgeId = laneId.substring(0, underscoreIdx);
                }
                String streetName = edgeIdToStreetName.getOrDefault(edgeId, edgeId);
                streetNameToLanes.computeIfAbsent(streetName, k -> new ArrayList<>()).add(new LaneShape(laneId, poly));
            }
            System.out.println("[DEBUG] Bounding Box nach Netz-Parsing: netMinX=" + netMinX + ", netMaxX=" + netMaxX + ", netMinY=" + netMinY + ", netMaxY=" + netMaxY);
            if (netMinX == Double.POSITIVE_INFINITY || netMaxX == Double.NEGATIVE_INFINITY || netMinY == Double.POSITIVE_INFINITY || netMaxY == Double.NEGATIVE_INFINITY) {
                System.out.println("[ERROR] Netz-Parsing: Bounding Box ist ungültig! Es wurden keine gültigen Koordinaten gefunden.");
            }
            if (netMinX == netMaxX || netMinY == netMaxY) {
                System.out.println("[WARN] Netz-Parsing: Bounding Box hat keine Ausdehnung! (min==max)");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Returns a sorted list of all unique street names in the network.
     * Only names that are not empty, not purely numeric, and not internal (no ':') are included.
     */
    public java.util.List<String> getAllStreetNames() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (String name : streetNameToLanes.keySet()) {
            if (name == null || name.isEmpty()) continue;
            if (name.startsWith(":")) continue;
            if (name.matches("-?\\d+(#\\d+)?")) continue;
            names.add(name);
        }
        names.sort(String::compareToIgnoreCase);
        return names;
    }
    /**
     * Redraws all dynamic simulation elements on the foreground canvas.
     * This includes vehicles and lane signals with the current zoom factor applied. 
     *
     * @param vehicles Optional list of vehicles; if null, vehicles are requested from the view model.
     */
    public void redraw(List<SimVehicle> vehicles) {
        if (vehicles == null) {
            vehicles = viewModel.getVehicles();
        }

        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setTransform(1, 0, 0, 1, 0, 0);
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        drawSimulation(vehicles, gc);
    }


    /**
     * Draws vehicles and traffic light signals onto the given graphics context.
     * Also updates the HUD text and internal lists of clickable objects. 
     *
     * @param vehicles List of vehicles to draw.
     * @param gc       GraphicsContext for the foreground canvas.
     */
    private void drawSimulation(List<SimVehicle> vehicles, GraphicsContext gc) {
    drawVehicleRefs.clear();
    drawVehicleBounds.clear();
    drawSignalLaneIds.clear();
    drawSignalBounds.clear();

        int vehicleCount = vehicles != null ? vehicles.size() : 0;
        
        // Get tick and tickspeed from snapshot if available
        StatsSnapshot snapshot = null;
        try {
            SimulationController controller = SimulationGUI.getController();
            if (controller != null) {
                snapshot = controller.getLatestStatsSnapshot();
            }
        } catch (Exception e) {
            // Ignore if controller is not available
        }
        
        String hudText = "🚗 " + vehicleCount + " Vehicles on Map";
        if (snapshot != null) {
            hudText += "  |  Tick: " + snapshot.tick;
            hudText += String.format("  |  Speed: %.1f ticks/s", snapshot.tickSpeed);
        }
        hudLabel.setText(hudText);

    Map<String, javafx.scene.paint.Color> laneIdToFx =
        SimulationGUI.getGUI().getLaneIdToFxColor();
        double signalSize = 6.0;

        // Draw signals (cull offscreen lanes)
        if (laneIdToFx != null) {
            Rectangle2D worldView = computeWorldViewportRect();
            for (int idx = 0; idx < laneShapes.size(); idx++) {
                LaneShape laneShape = laneShapes.get(idx);
                Rectangle2D lb = (idx < laneBoundsWorld.size()) ? laneBoundsWorld.get(idx) : null;
                if (lb != null && !intersects(lb, worldView)) {
                    continue;
                }
        Color fxCol = laneIdToFx.get(laneShape.laneId);
        if (fxCol == null) continue;
        Point2D mapped = laneEndPosCanvas.get(laneShape.laneId);
        if (mapped == null) continue;

                double x = mapped.getX() - signalSize / 2;
                double y = mapped.getY() - signalSize / 2;

                gc.setFill(fxCol);
                gc.fillRect(x, y, signalSize, signalSize);

                drawSignalLaneIds.add(laneShape.laneId);
                drawSignalBounds.add(new Rectangle2D(x, y, signalSize, signalSize));
            }
        }

        // Draw vehicles (cull by viewport to reduce draw calls on large maps)
        if (vehicles != null) {
            double scale = computeScale();
            Rectangle2D worldView = computeWorldViewportRect();
            for (SimVehicle vehicle : vehicles) {
                try {
                    double vx = vehicle.getX();
                    double vy = vehicle.getY();
                    if (vx < worldView.getMinX() || vx > worldView.getMaxX()
                            || vy < worldView.getMinY() || vy > worldView.getMaxY()) {
                        continue;
                    }
                    TraCIColor c = vehicle.getColor();
                    double r = c.getR(), g = c.getG(), b = c.getB();
                    if (r > 1 || g > 1 || b > 1) { r /= 255; g /= 255; b /= 255; }
                    Color fxColor = new Color(r, g, b, 1.0);
                    gc.setFill(fxColor);

                    double length = vehicle.getLength();
                    double width  = vehicle.getWidth();
                    double angle  = vehicle.getAngle();
                    
                    // Apply vehicle-type-specific sizes with very visible differences
                    String typeId = vehicle.getTypeID();
                    if (typeId != null) {
                        String typeLower = typeId.toLowerCase();
                        if (typeLower.contains("bus")) {
                            // Bus: 
                            length = 9.5;
                            width = 2.7;
                        } else if (typeLower.contains("truck") || typeLower.contains("trailer")) {
                            // Truck: 
                            length = 13.0;
                            width = 2.9;
                        } else if (typeLower.contains("emergency")) {
                            // Emergency: 
                            length = 7.0;
                            width = 2.4;
                        } else if (typeLower.contains("taxi")) {
                            // Taxi: 
                            length = 5.0;
                            width = 2.0;
                        } else {
                            // Normal car (passenger, car, default): 
                            length = 4.0;
                            width = 1.7;
                        }
                    } else {
                        // Fallback if typeId is null
                        length = 4.0;
                        width = 1.7;
                    }

                    Point2D p0 = mapToCanvas(vehicle.getX(),     vehicle.getY());
                    double drawLength = length * scale;
                    double drawWidth  = width  * scale;

                    gc.save();
                    gc.translate(p0.getX(), p0.getY());
                    gc.rotate(+(angle - 90));
                    gc.fillRect(-drawLength / 2, -drawWidth / 2, drawLength, drawWidth);
                    gc.restore();

            drawVehicleRefs.add(vehicle);
            drawVehicleBounds.add(new Rectangle2D(
                p0.getX() - drawLength / 2,
                p0.getY() - drawWidth / 2,
                drawLength,
                drawWidth));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    private double computeScale() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double padding = 40.0;
        double usableW = Math.max(1, w - 2 * padding);
        double usableH = Math.max(1, h - 2 * padding);
        double worldWidth  = netMaxX - netMinX;
        double worldHeight = netMaxY - netMinY;
        if (worldWidth <= 0 || worldHeight <= 0) return 1.0;
        double baseScale = Math.min(usableW / worldWidth, usableH / worldHeight);
        return baseScale * zoomFactor;
    }

    /**
     * Draws the static network once onto the background canvas.
     * Only lane geometries are rendered, respecting the current zoom and pan. 
     */
    private void drawNetworkOnce() {
        try {
            GraphicsContext gc = backgroundCanvas.getGraphicsContext2D();

            gc.setTransform(1, 0, 0, 1, 0, 0);
            gc.clearRect(0, 0, backgroundCanvas.getWidth(), backgroundCanvas.getHeight());

            if (!netPolylines.isEmpty()
                    && netMaxX > netMinX
                    && netMaxY > netMinY) {

                gc.setStroke(Color.web("#34332fff"));
                gc.setLineWidth(2.7);

                // Compute world-space viewport rectangle and cull lanes outside view
                Rectangle2D worldView = computeWorldViewportRect();
                for (int idx = 0; idx < laneShapes.size(); idx++) {
                    List<Point2D> poly = laneShapes.get(idx).poly;
                    Rectangle2D lb = (idx < laneBoundsWorld.size()) ? laneBoundsWorld.get(idx) : null;
                    if (lb != null && !intersects(lb, worldView)) {
                        continue; // skip lanes completely outside viewport
                    }

                    int n = poly.size();
                    double[] xs = new double[n];
                    double[] ys = new double[n];

                    for (int i = 0; i < n; i++) {
                        Point2D p = poly.get(i);
                        Point2D mapped = mapToCanvas(p.getX(), p.getY());
                        xs[i] = mapped.getX();
                        ys[i] = mapped.getY();
                    }
                    gc.strokePolyline(xs, ys, n);
                }
                // update cached signal positions based on current transform
                recomputeLaneEndPositions();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Computes the current world-space viewport rectangle corresponding to the full canvas.
     */
    private Rectangle2D computeWorldViewportRect() {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        Point2D tl = canvasToWorld(0.0, 0.0, zoomFactor);
        Point2D br = canvasToWorld(w, h, zoomFactor);
        double minX = Math.min(tl.getX(), br.getX());
        double maxX = Math.max(tl.getX(), br.getX());
        double minY = Math.min(tl.getY(), br.getY());
        double maxY = Math.max(tl.getY(), br.getY());
        return new Rectangle2D(minX, minY, Math.max(0, maxX - minX), Math.max(0, maxY - minY));
    }

    /**
     * Rectangle intersection test in world space.
     */
    private boolean intersects(Rectangle2D a, Rectangle2D b) {
        if (a == null || b == null) return false;
        return !(a.getMaxX() < b.getMinX()
              || a.getMinX() > b.getMaxX()
              || a.getMaxY() < b.getMinY()
              || a.getMinY() > b.getMaxY());
    }

    private void recomputeLaneEndPositions() {
        laneEndPosCanvas.clear();
        for (LaneShape laneShape : laneShapes) {
            List<Point2D> poly = laneShape.poly;
            if (poly.isEmpty()) continue;
            Point2D end = poly.get(poly.size() - 1);
            Point2D mapped = mapToCanvas(end.getX(), end.getY());
            laneEndPosCanvas.put(laneShape.laneId, mapped);
        }
    }


    /**
     * Maps world coordinates from the SUMO network into canvas coordinates.
     * It considers the network bounds, padding, zoom and current panning.
     *
     * @param x World x coordinate.
     * @param y World y coordinate.
     * @return Point in canvas space.
     */
    private Point2D mapToCanvas(double x, double y) {
    double w = canvas.getWidth();
    double h = canvas.getHeight();

    double minCanvas = Math.min(w, h);
    double padding = Math.max(20.0, minCanvas * 0.10);

    double usableW = Math.max(1, w - 2 * padding);
    double usableH = Math.max(1, h - 2 * padding);

    double worldWidth  = netMaxX - netMinX;
    double worldHeight = netMaxY - netMinY;

    if (worldWidth <= 0) worldWidth = 1.0;
    if (worldHeight <= 0) worldHeight = 1.0;

    double baseScale = Math.min(usableW / worldWidth, usableH / worldHeight);
    double scale = baseScale * zoomFactor;

    double offsetX = padding + (usableW - worldWidth  * baseScale) / 2.0;
    double offsetY = padding + (usableH - worldHeight * baseScale) / 2.0;

    double cx = offsetX + (x - netMinX) * scale;
    double cy = h - (offsetY + (y - netMinY) * scale);

    // Panning
    cx += panX;
    cy += panY;

    return new Point2D(cx, cy);
    }

    /**
     * Inverse of {@link #mapToCanvas(double, double)} for a given zoom factor.
     * Maps canvas coordinates back to world coordinates using the provided zoomFactor.
     * This is used to keep the visual center stable when changing zoom.
     *
     * @param cx         canvas x coordinate
     * @param cy         canvas y coordinate
     * @param zoom       zoom factor to use for inversion
     * @return point in world space corresponding to the given canvas coordinate
     */
    private Point2D canvasToWorld(double cx, double cy, double zoom) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        double minCanvas = Math.min(w, h);
        double padding = Math.max(20.0, minCanvas * 0.10);

        double usableW = Math.max(1, w - 2 * padding);
        double usableH = Math.max(1, h - 2 * padding);

        double worldWidth  = netMaxX - netMinX;
        double worldHeight = netMaxY - netMinY;
        if (worldWidth <= 0) worldWidth = 1.0;
        if (worldHeight <= 0) worldHeight = 1.0;

        double baseScale = Math.min(usableW / worldWidth, usableH / worldHeight);
        double scale = baseScale * zoom;

        double offsetX = padding + (usableW - worldWidth  * baseScale) / 2.0;
        double offsetY = padding + (usableH - worldHeight * baseScale) / 2.0;

        // Remove panning
        double cxNoPan = cx - panX;
        double cyNoPan = cy - panY;

        // Invert mapping
        double x = ((cxNoPan - offsetX) / scale) + netMinX;
        double y = ((h - cyNoPan - offsetY) / scale) + netMinY;

        return new Point2D(x, y);
    }

    /**
     * Handles mouse clicks on the canvas.
     * It checks if a vehicle or traffic light signal was clicked and logs actions or changes phases. 
     *
     * @param mx Mouse x position on the canvas.
     * @param my Mouse y position on the canvas.
     */
    private void handleClick(double mx, double my) {
        // Check vehicles (topmost first)
        for (int i = drawVehicleBounds.size() - 1; i >= 0; i--) {
            Rectangle2D r = drawVehicleBounds.get(i);
            if (r.contains(mx, my)) {
                SimulationGUI.getGUI().addLog("Vehicle clicked: " + drawVehicleRefs.get(i).getId());
                return;
            }
        }

        // Check signals
        for (int i = drawSignalBounds.size() - 1; i >= 0; i--) {
            Rectangle2D r = drawSignalBounds.get(i);
            if (r.contains(mx, my)) {

                SimulationGUI gui = SimulationGUI.getGUI();

                try {
                    var controller = SimulationGUI.getController();
                    var tlManager  = controller.getTrafficLightManager();

                    long currentTick = controller.getCurrentTick();

                    String laneId = drawSignalLaneIds.get(i);
                    String tlsId = tlManager.getTlsIdForLane(laneId);
                    gui.addLog("Signal clicked on lane: " + laneId + " (tls=" + tlsId + ")");

                    if (tlsId != null) {
                        tlManager.switchToNextPhase(tlsId, currentTick);
                    } else {
                        System.out.println("No TLS for lane " + laneId);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                return;
            }
        }
    }

    /**
     * Returns the current zoom factor.
     *
     * @return Zoom factor, where 1.0 means original scale.
     */
    public double getZoomFactor() {
        return zoomFactor;
    }

    /**
     * Sets a new zoom factor and redraws the network and vehicles.
     * The zoom level is clamped to a broader range to allow deeper zoom on large maps.
     *
     * @param zoomFactor New zoom factor to apply.
     */
    public void setZoomFactor(double zoomFactor) {
        // Center-screen zoom: adjust pan so the canvas center stays focused
        double oldZoom = this.zoomFactor;
        double newZoom = Math.max(0.25, Math.min(12.0, zoomFactor));

        double centerX = canvas.getWidth() / 2.0;
        double centerY = canvas.getHeight() / 2.0;

        // World point currently at the center (using old zoom)
        Point2D worldCenter = canvasToWorld(centerX, centerY, oldZoom);

        // Apply new zoom
        this.zoomFactor = newZoom;

        // Where would that world point render now? Compute delta and adjust pan
        Point2D mappedNew = mapToCanvas(worldCenter.getX(), worldCenter.getY());
        double dx = centerX - mappedNew.getX();
        double dy = centerY - mappedNew.getY();
        panX += dx;
        panY += dy;

        drawNetworkOnce();
        redraw(null);
        updateEdgeHighlightOverlay();
    }
    public java.util.List<java.util.List<javafx.geometry.Point2D>> getPolylinesForStreet(String streetName) {
        java.util.List<java.util.List<javafx.geometry.Point2D>> result = new java.util.ArrayList<>();
        java.util.List<LaneShape> lanes = streetNameToLanes.get(streetName);
        if (lanes != null) {
            for (LaneShape lane : lanes) {
                result.add(lane.poly);
            }
        }
        return result;
    }

    /**
     * Returns the first edgeId for a given street name, or null if not found.
     */
    public String getFirstEdgeIdForStreet(String streetName) {
        java.util.List<LaneShape> lanes = streetNameToLanes.get(streetName);
        if (lanes != null && !lanes.isEmpty()) {
            String laneId = lanes.get(0).laneId;
            int idx = laneId.indexOf('_');
            return (idx > 0) ? laneId.substring(0, idx) : laneId;
        }
        return null;
    }
}
