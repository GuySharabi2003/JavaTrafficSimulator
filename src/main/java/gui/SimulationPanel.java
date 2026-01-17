package gui;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import org.eclipse.sumo.libtraci.TraCIColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.concurrent.Task;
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
import sim.RandomVehicles;
import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.StatsSnapshot;
import sim.model.SimVehicle;


/**
 * Visual panel that draws the SUMO network and all vehicles.
 * It handles zooming, panning, mouse clicks and traffic light visualization.
 */
public class SimulationPanel {

    private static String selectedVehicleID = null;


    /**
     * Marks a lane/edge by its ID (e.g. for start/destination/streetname selection).
     * Looks up the polyline and calls setSelectedEdge.
     * @param edgeId The ID of the edge to highlight
     * @return true, if the edge was found and highlighted, otherwise false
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
     * Removes the current edge highlight (e.g. when selection is cleared).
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

    public String getStreetByEdgeID(String edgeId) {
        try{
            for (String name : streetNameToLanes.keySet()) {
                java.util.List<LaneShape> lanes = streetNameToLanes.get(name);
                for (LaneShape lane : lanes) {
                    if (lane.laneId.equals(edgeId)) {
                        return name;
                    }
                }
            }
            return null;} 
            catch (Exception e) {
                e.printStackTrace();
                return null;
            }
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
    private final StackPane loadingOverlay;
    private final Label loadingLabel;
    private Button zoomInButton;
    private Button zoomOutButton;
    private static final int XML_BUFFER_SIZE = 1024 * 1024;

    // Network shapes loaded from SUMO .net.xml
    private final List<List<Point2D>> netPolylines = new ArrayList<>();
    private double netMinX = Double.POSITIVE_INFINITY;
    private double netMinY = Double.POSITIVE_INFINITY;
    private double netMaxX = Double.NEGATIVE_INFINITY;
    private double netMaxY = Double.NEGATIVE_INFINITY;

    // Zoom + panning + rotation
    private double zoomFactor = 6.0;
    private static final double MIN_ZOOM = 3.5;
    private static final double MAX_ZOOM = 60.0;
    private double panX = 0;
    private double panY = 0;
    private double cameraRotation = 0.0; 
    private double dragStartX;
    private double dragStartY;
    private double panStartX;
    private double panStartY;
    
    // Cache for last rendered vehicles (used when panning to maintain filter state)
    private List<SimVehicle> lastRenderedVehicles = new ArrayList<>();

    // Lane geometry
    private static class LaneShape {
        final String laneId;
        final List<Point2D> poly;
        LaneShape(String laneId, List<Point2D> poly) {
            this.laneId = laneId;
            this.poly = poly;
        }
    }

    // Polygon geometry (from .poly.xml)
    private static class PolyShape {
        final double[] xs;
        final double[] ys;
        final int n;
        final Color color;
        final boolean fill;
        final Rectangle2D bounds;
        final double layer;
        int drawToken = 0;

        PolyShape(double[] xs, double[] ys, int n, Color color, boolean fill, Rectangle2D bounds, double layer) {
            this.xs = xs;
            this.ys = ys;
            this.n = n;
            this.color = color;
            this.fill = fill;
            this.bounds = bounds;
            this.layer = layer;
        }
    }

    // Signal drawing information (to be drawn after vehicles)
    private static class SignalDrawInfo {
        final double x;
        final double y;
        final double hitX;
        final double hitY;
        final Color color;
        final String laneId;
        final Point2D mappedPos;

        SignalDrawInfo(double x, double y, double hitX, double hitY, Color color, String laneId, Point2D mappedPos) {
            this.x = x;
            this.y = y;
            this.hitX = hitX;
            this.hitY = hitY;
            this.color = color;
            this.laneId = laneId;
            this.mappedPos = mappedPos;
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

    // Polygons from SUMO .poly.xml additional files
    private final List<PolyShape> polyShapes = new ArrayList<>();
    private final Map<Long, List<PolyShape>> polyTileIndex = new HashMap<>();
    private double polyTileSize = 600.0; // world units per tile for spatial culling
    private int polyDrawToken = 1;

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
        
        edgeHighlightLayer.setManaged(true);
        edgeHighlightLayer.setMouseTransparent(true);
        edgeHighlightLayer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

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
        zoomInButton = new Button("＋");
        zoomOutButton = new Button("−");
        zoomInButton.getStyleClass().add("zoom_button");
        zoomOutButton.getStyleClass().add("zoom_button");

        // Rotation buttons (90°)
        Button rotateLeft = new Button("↶");
        Button rotateRight = new Button("↷");
        rotateLeft.getStyleClass().add("zoom_button");
        rotateRight.getStyleClass().add("zoom_button");

        VBox zoomBox = new VBox(5, zoomInButton, zoomOutButton, rotateLeft, rotateRight);
        zoomBox.setAlignment(Pos.TOP_RIGHT);
        StackPane.setAlignment(zoomBox, Pos.TOP_RIGHT);
        StackPane.setMargin(zoomBox, new Insets(12, 12, 0, 0));
        canvasContainer.getChildren().add(zoomBox);

        // Loading overlay (shown during async map parsing)
        loadingLabel = new Label("Load Map …");
        loadingLabel.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;"
            + "-fx-background-color: rgba(0,0,0,0.6); -fx-padding: 10 16 10 16; -fx-background-radius: 8;");
        loadingOverlay = new StackPane(loadingLabel);
        loadingOverlay.setStyle("-fx-background-color: rgba(0,0,0,0.35);");
        loadingOverlay.setVisible(false);
        loadingOverlay.setManaged(false);
        loadingOverlay.setPickOnBounds(true);
        StackPane.setAlignment(loadingOverlay, Pos.CENTER);
        canvasContainer.getChildren().add(loadingOverlay);

        zoomInButton.setOnAction(e -> setZoomFactor(getZoomFactor() * 1.2));
        zoomOutButton.setOnAction(e -> setZoomFactor(getZoomFactor() / 1.2));
        rotateLeft.setOnAction(e -> rotateCameraLeft());
        rotateRight.setOnAction(e -> rotateCameraRight());

        updateZoomButtonState();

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
            clampPanToMap();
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

    public void showLoadingOverlay(String message) {
        setLoadingOverlay(true, message);
    }

    public void hideLoadingOverlay() {
        setLoadingOverlay(false, null);
    }

    public void updateLoadingMessage(String message) {
        if (message != null && !message.isEmpty()) {
            loadingLabel.setText(message);
        }
    }

    private void setLoadingOverlay(boolean visible, String message) {
        if (message != null && !message.isEmpty()) {
            loadingLabel.setText(message);
        }
        loadingOverlay.setVisible(visible);
        loadingOverlay.setManaged(visible);
    }

    private static class ParsedNetData {
        final List<List<Point2D>> netPolylines;
        final List<LaneShape> laneShapes;
        final List<Rectangle2D> laneBoundsWorld;
        final java.util.Map<String, java.util.List<LaneShape>> streetNameToLanes;
        final double netMinX;
        final double netMinY;
        final double netMaxX;
        final double netMaxY;

        ParsedNetData(List<List<Point2D>> netPolylines,
                      List<LaneShape> laneShapes,
                      List<Rectangle2D> laneBoundsWorld,
                      java.util.Map<String, java.util.List<LaneShape>> streetNameToLanes,
                      double netMinX,
                      double netMinY,
                      double netMaxX,
                      double netMaxY) {
            this.netPolylines = netPolylines;
            this.laneShapes = laneShapes;
            this.laneBoundsWorld = laneBoundsWorld;
            this.streetNameToLanes = streetNameToLanes;
            this.netMinX = netMinX;
            this.netMinY = netMinY;
            this.netMaxX = netMaxX;
            this.netMaxY = netMaxY;
        }
    }

    private static class ParsedPolyData {
        final List<PolyShape> polyShapes;
        final Map<Long, List<PolyShape>> polyTileIndex;

        ParsedPolyData(List<PolyShape> polyShapes, Map<Long, List<PolyShape>> polyTileIndex) {
            this.polyShapes = polyShapes;
            this.polyTileIndex = polyTileIndex;
        }
    }

    private static class ParsedMapData {
        final ParsedNetData netData;
        final List<ParsedPolyData> polyData;

        ParsedMapData(ParsedNetData netData, List<ParsedPolyData> polyData) {
            this.netData = netData;
            this.polyData = polyData;
        }
    }

    public void loadNetAndPolysAsync(String netFilePath,
                                     List<String> polyPaths,
                                     SimConfig config,
                                     Runnable onLoaded,
                                     Consumer<Throwable> onFailed) {
        Task<ParsedMapData> task = new Task<>() {
            @Override
            protected ParsedMapData call() throws Exception {
                ExecutorService pool = Executors.newFixedThreadPool(3);
                try {
                    updateMessage("Parsing net.xml …");
                    try { viewModel.log("Starting net.xml parsing …"); } catch (Exception ignored) {}
                    java.util.concurrent.Callable<ParsedNetData> netTask = () -> {
                        if (netFilePath == null || netFilePath.isEmpty()) return null;
                        return parseNetFileStreaming(netFilePath);
                    };
                    Future<ParsedNetData> netFuture = pool.submit(netTask);

                    updateMessage("Parsing polygons …");
                    try { viewModel.log("Starting polygon parsing …"); } catch (Exception ignored) {}
                    java.util.concurrent.Callable<List<ParsedPolyData>> polyTask = () -> parsePolyFilesStreaming(polyPaths);
                    Future<List<ParsedPolyData>> polyFuture = pool.submit(polyTask);

                    updateMessage("Parsing routes …");
                    try { viewModel.log("Starting routes parsing …"); } catch (Exception ignored) {}
                    java.util.concurrent.Callable<Void> routeTask = () -> {
                        if (config != null) {
                            RandomVehicles.preloadRouteData(config);
                        }
                        return null;
                    };
                    Future<Void> routeFuture = pool.submit(routeTask);

                    ParsedNetData netData = netFuture.get();
                    try { viewModel.log("Net.xml parsing finished."); } catch (Exception ignored) {}

                    List<ParsedPolyData> polys = polyFuture.get();
                    try { viewModel.log("Polygon parsing finished."); } catch (Exception ignored) {}

                    routeFuture.get();
                    try { viewModel.log("Routes parsing finished."); } catch (Exception ignored) {}
                    return new ParsedMapData(netData, polys);
                } finally {
                    pool.shutdown();
                }
            }
        };

        task.messageProperty().addListener((obs, oldMsg, newMsg) -> updateLoadingMessage(newMsg));
        task.setOnSucceeded(e -> {
            ParsedMapData data = task.getValue();
            if (data != null && data.netData != null) {
                applyParsedNet(data.netData);
                centerOnMap();
                clearPolyShapes();
                if (data.polyData != null && !data.polyData.isEmpty()) {
                    applyParsedPoly(data.polyData.get(data.polyData.size() - 1));
                }
                drawNetworkOnce();
            }
            hideLoadingOverlay();
            if (onLoaded != null) onLoaded.run();
        });
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            log.warn("Async map load failed: {}", ex != null ? ex.getMessage() : "unknown");
            hideLoadingOverlay();
            if (onFailed != null) onFailed.accept(ex);
        });

        Thread t = new Thread(task, "map-loader");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Loads a SUMO network file and prepares its geometry for drawing.
     * The network is then drawn once onto the background canvas.
     *
     * @param netFilePath Path to the SUMO .net.xml file.
     */
    public void loadNetFile(String netFilePath) {
        try {
            ParsedNetData data = parseNetFileStreaming(netFilePath);
            applyParsedNet(data);
            centerOnMap();
            clearPolyShapes();
            drawNetworkOnce();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Loads a SUMO polygon (.poly.xml or .poly.xml.gz) file and prepares polygon drawing.
     * Polygons are drawn on the static background for performance.
     *
     * @param polyFilePath Path to the SUMO .poly.xml file.
     */
    public void loadPolyFile(String polyFilePath) {
        if (polyFilePath == null || polyFilePath.isEmpty()) return;
        try {
            File f = new File(polyFilePath);
            if (!f.exists()) {
                log.warn("Poly file not found: {}", polyFilePath);
                return;
            }
            ParsedPolyData data = parsePolyFileStreaming(polyFilePath);
            applyParsedPoly(data);
            drawNetworkOnce();
        } catch (Exception e) {
            log.warn("Failed to load poly file {}: {}", polyFilePath, e.getMessage());
        }
    }

    private void applyParsedNet(ParsedNetData data) {
        if (data == null) return;
        netPolylines.clear();
        netPolylines.addAll(data.netPolylines);
        laneShapes.clear();
        laneShapes.addAll(data.laneShapes);
        laneBoundsWorld.clear();
        laneBoundsWorld.addAll(data.laneBoundsWorld);
        streetNameToLanes.clear();
        streetNameToLanes.putAll(data.streetNameToLanes);
        laneEndPosCanvas.clear();
        netMinX = data.netMinX;
        netMinY = data.netMinY;
        netMaxX = data.netMaxX;
        netMaxY = data.netMaxY;
    }

    private void centerOnMap() {
        if (netMaxX <= netMinX || netMaxY <= netMinY) return;
        double worldCenterX = (netMinX + netMaxX) / 2.0;
        double worldCenterY = (netMinY + netMaxY) / 2.0;

        panX = 0.0;
        panY = 0.0;

        double centerX = canvas.getWidth() / 2.0;
        double centerY = canvas.getHeight() / 2.0;
        Point2D mapped = mapToCanvas(worldCenterX, worldCenterY);
        panX += (centerX - mapped.getX());
        panY += (centerY - mapped.getY());
        clampPanToMap();
    }

    private void clampPanToMap() {
        if (netMaxX <= netMinX || netMaxY <= netMinY) return;
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        Point2D p1 = mapToCanvas(netMinX, netMinY);
        Point2D p2 = mapToCanvas(netMinX, netMaxY);
        Point2D p3 = mapToCanvas(netMaxX, netMinY);
        Point2D p4 = mapToCanvas(netMaxX, netMaxY);

        double minX = Math.min(Math.min(p1.getX(), p2.getX()), Math.min(p3.getX(), p4.getX()));
        double maxX = Math.max(Math.max(p1.getX(), p2.getX()), Math.max(p3.getX(), p4.getX()));
        double minY = Math.min(Math.min(p1.getY(), p2.getY()), Math.min(p3.getY(), p4.getY()));
        double maxY = Math.max(Math.max(p1.getY(), p2.getY()), Math.max(p3.getY(), p4.getY()));

        if (minX > 0) panX -= minX;
        if (maxX < w) panX += (w - maxX);
        if (minY > 0) panY -= minY;
        if (maxY < h) panY += (h - maxY);
    }

    private void clearPolyShapes() {
        polyShapes.clear();
        polyTileIndex.clear();
        polyDrawToken = 1;
    }

    private InputStream openBufferedStream(File file) throws Exception {
        InputStream in = new BufferedInputStream(new FileInputStream(file), XML_BUFFER_SIZE);
        if (file.getName().endsWith(".gz")) {
            return new GZIPInputStream(in, XML_BUFFER_SIZE);
        }
        return in;
    }

    private XMLInputFactory newXmlInputFactory() {
        try {
            return (XMLInputFactory) Class.forName("com.ctc.wstx.stax.WstxInputFactory")
                .getDeclaredConstructor().newInstance();
        } catch (Throwable ignored) {
            try {
                System.setProperty("javax.xml.stream.XMLInputFactory",
                    "com.ctc.wstx.stax.WstxInputFactory");
                return XMLInputFactory.newInstance();
            } catch (Throwable fallback) {
                throw new RuntimeException("No StAX XMLInputFactory available. Ensure woodstox-core is on the classpath.", fallback);
            }
        }
    }

    private ParsedNetData parseNetFileStreaming(String netFilePath) throws Exception {
        if (netFilePath == null || netFilePath.isEmpty()) return null;

        List<List<Point2D>> parsedNetPolylines = new ArrayList<>();
        List<LaneShape> parsedLaneShapes = new ArrayList<>();
        List<Rectangle2D> parsedLaneBounds = new ArrayList<>();
        java.util.Map<String, java.util.List<LaneShape>> parsedStreetNameToLanes = new java.util.HashMap<>();
        java.util.Map<String, String> edgeIdToStreetName = new java.util.HashMap<>();

        double parsedMinX = Double.POSITIVE_INFINITY;
        double parsedMinY = Double.POSITIVE_INFINITY;
        double parsedMaxX = Double.NEGATIVE_INFINITY;
        double parsedMaxY = Double.NEGATIVE_INFINITY;

    XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = new BufferedInputStream(new FileInputStream(netFilePath), XML_BUFFER_SIZE)) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        String name = reader.getLocalName();
                        if ("edge".equals(name)) {
                            String edgeId = reader.getAttributeValue(null, "id");
                            if (edgeId != null && !edgeId.isEmpty() && !edgeId.startsWith(":")) {
                                String streetName = reader.getAttributeValue(null, "name");
                                if (streetName != null && !streetName.isEmpty()) {
                                    edgeIdToStreetName.put(edgeId, streetName);
                                }
                            }
                        } else if ("lane".equals(name)) {
                            String laneId = reader.getAttributeValue(null, "id");
                            String laneShape = reader.getAttributeValue(null, "shape");
                            if (laneId == null || laneId.isEmpty() || laneShape == null || laneShape.isEmpty()) {
                                continue;
                            }
                            ShapeParseResult shape = parseShape(laneShape);
                            if (shape.n < 2) continue;

                            List<Point2D> poly = new ArrayList<>(shape.n);
                            for (int i = 0; i < shape.n; i++) {
                                poly.add(new Point2D(shape.xs[i], shape.ys[i]));
                            }

                            parsedNetPolylines.add(poly);
                            parsedLaneShapes.add(new LaneShape(laneId, poly));
                            if (shape.minX != Double.POSITIVE_INFINITY && shape.minY != Double.POSITIVE_INFINITY
                                    && shape.maxX != Double.NEGATIVE_INFINITY && shape.maxY != Double.NEGATIVE_INFINITY) {
                                parsedLaneBounds.add(new Rectangle2D(shape.minX, shape.minY,
                                        Math.max(0, shape.maxX - shape.minX), Math.max(0, shape.maxY - shape.minY)));
                            } else {
                                parsedLaneBounds.add(new Rectangle2D(0, 0, 0, 0));
                            }

                            if (shape.minX < parsedMinX) parsedMinX = shape.minX;
                            if (shape.minY < parsedMinY) parsedMinY = shape.minY;
                            if (shape.maxX > parsedMaxX) parsedMaxX = shape.maxX;
                            if (shape.maxY > parsedMaxY) parsedMaxY = shape.maxY;

                            String edgeId = laneId;
                            int underscoreIdx = laneId.indexOf('_');
                            if (underscoreIdx > 0) {
                                edgeId = laneId.substring(0, underscoreIdx);
                            }
                            String streetName = edgeIdToStreetName.get(edgeId);
                            if (streetName != null && !streetName.isEmpty()) {
                                parsedStreetNameToLanes.computeIfAbsent(streetName, k -> new ArrayList<>())
                                        .add(new LaneShape(laneId, poly));
                            }
                        }
                    }
                }
            } finally {
                try { reader.close(); } catch (Exception ignored) {}
            }
        }

        System.out.println("[DEBUG] Bounding Box nach Netz-Parsing: netMinX=" + parsedMinX + ", netMaxX=" + parsedMaxX + ", netMinY=" + parsedMinY + ", netMaxY=" + parsedMaxY);
        if (parsedMinX == Double.POSITIVE_INFINITY || parsedMaxX == Double.NEGATIVE_INFINITY || parsedMinY == Double.POSITIVE_INFINITY || parsedMaxY == Double.NEGATIVE_INFINITY) {
            System.out.println("[ERROR] Netz-Parsing: Bounding Box ist ungültig! Es wurden keine gültigen Koordinaten gefunden.");
        }
        if (parsedMinX == parsedMaxX || parsedMinY == parsedMaxY) {
            System.out.println("[WARN] Netz-Parsing: Bounding Box hat keine Ausdehnung! (min==max)");
        }

        return new ParsedNetData(parsedNetPolylines, parsedLaneShapes, parsedLaneBounds,
                parsedStreetNameToLanes, parsedMinX, parsedMinY, parsedMaxX, parsedMaxY);
    }

    private List<ParsedPolyData> parsePolyFilesStreaming(List<String> polyPaths) throws Exception {
        List<ParsedPolyData> polys = new ArrayList<>();
        if (polyPaths == null) return polys;
        List<String> validPaths = new ArrayList<>();
        for (String polyPath : polyPaths) {
            if (polyPath == null || polyPath.isEmpty()) continue;
            File polyFile = new File(polyPath);
            if (!polyFile.exists()) continue;
            validPaths.add(polyPath);
        }
        if (validPaths.isEmpty()) return polys;

        ExecutorService pool = Executors.newFixedThreadPool(validPaths.size());
        try {
            List<Future<ParsedPolyData>> futures = new ArrayList<>();
            for (String polyPath : validPaths) {
                futures.add(pool.submit(() -> parsePolyFileStreaming(polyPath)));
            }
            for (Future<ParsedPolyData> future : futures) {
                ParsedPolyData data = future.get();
                if (data != null) polys.add(data);
            }
        } finally {
            pool.shutdown();
        }
        return polys;
    }

    private ParsedPolyData parsePolyFileStreaming(String polyFilePath) throws Exception {
        if (polyFilePath == null || polyFilePath.isEmpty()) return null;

        List<PolyShape> parsedPolys = new ArrayList<>();
        Map<Long, List<PolyShape>> parsedIndex = new HashMap<>();

    XMLInputFactory factory = newXmlInputFactory();
        try (InputStream in = openBufferedStream(new File(polyFilePath))) {
            XMLStreamReader reader = factory.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT && "poly".equals(reader.getLocalName())) {
                        String shape = reader.getAttributeValue(null, "shape");
                        if (shape == null || shape.isEmpty()) continue;

                        ShapeParseResult parsed = parseShape(shape);
                        if (parsed.n < 2) continue;

                        String colorAttr = reader.getAttributeValue(null, "color");
                        Color baseColor = parsePolyColor(colorAttr);
                        String fillAttr = reader.getAttributeValue(null, "fill");
                        boolean fill = fillAttr == null || !"0".equals(fillAttr);
                        double layer = 0.0;
                        try {
                            String layerAttr = reader.getAttributeValue(null, "layer");
                            if (layerAttr != null && !layerAttr.isEmpty()) {
                                layer = Double.parseDouble(layerAttr);
                            }
                        } catch (Exception ignored) {}

                        Rectangle2D bounds = new Rectangle2D(parsed.minX, parsed.minY,
                                Math.max(0, parsed.maxX - parsed.minX), Math.max(0, parsed.maxY - parsed.minY));
                        PolyShape poly = new PolyShape(parsed.xs, parsed.ys, parsed.n, baseColor, fill, bounds, layer);
                        parsedPolys.add(poly);
                        indexPolyShape(poly, parsedIndex);
                    }
                }
            } finally {
                try { reader.close(); } catch (Exception ignored) {}
            }
        }

        return new ParsedPolyData(parsedPolys, parsedIndex);
    }

    private static class ShapeParseResult {
        final double[] xs;
        final double[] ys;
        final int n;
        final double minX;
        final double minY;
        final double maxX;
        final double maxY;

        ShapeParseResult(double[] xs, double[] ys, int n, double minX, double minY, double maxX, double maxY) {
            this.xs = xs;
            this.ys = ys;
            this.n = n;
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
    }

    private ShapeParseResult parseShape(String shape) {
        int len = shape.length();
        int i = 0;
        double[] xs = new double[64];
        double[] ys = new double[64];
        int n = 0;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        while (i < len) {
            while (i < len && shape.charAt(i) == ' ') i++;
            if (i >= len) break;
            int start = i;
            while (i < len && shape.charAt(i) != ',' && shape.charAt(i) != ' ') i++;
            if (i >= len) break;
            double x = parseDoubleFast(shape, start, i);
            if (i < len && shape.charAt(i) == ',') i++;
            start = i;
            while (i < len && shape.charAt(i) != ' ') i++;
            if (start == i) break;
            double y = parseDoubleFast(shape, start, i);

            if (n == xs.length) {
                xs = java.util.Arrays.copyOf(xs, xs.length * 2);
                ys = java.util.Arrays.copyOf(ys, ys.length * 2);
            }
            xs[n] = x;
            ys[n] = y;
            n++;

            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
        }

        if (n < xs.length) {
            xs = java.util.Arrays.copyOf(xs, n);
            ys = java.util.Arrays.copyOf(ys, n);
        }
        return new ShapeParseResult(xs, ys, n, minX, minY, maxX, maxY);
    }

    // Fast double parser for simple coordinates (no exponent).
    private double parseDoubleFast(String s, int start, int end) {
        if (start >= end) return 0.0;
        int i = start;
        boolean negative = false;
        if (s.charAt(i) == '-') {
            negative = true;
            i++;
        }
        long intPart = 0L;
        while (i < end) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') break;
            intPart = intPart * 10L + (c - '0');
            i++;
        }
        double value = intPart;
        if (i < end && s.charAt(i) == '.') {
            i++;
            double frac = 0.0;
            double div = 1.0;
            while (i < end) {
                char c = s.charAt(i);
                if (c < '0' || c > '9') break;
                frac = frac * 10.0 + (c - '0');
                div *= 10.0;
                i++;
            }
            value += frac / div;
        }
        return negative ? -value : value;
    }

    private void applyParsedPoly(ParsedPolyData data) {
        clearPolyShapes();
        if (data == null) return;
        polyShapes.addAll(data.polyShapes);
        polyTileIndex.putAll(data.polyTileIndex);
        log.info("Loaded {} polygons from .poly.xml", polyShapes.size());
    }

    private void indexPolyShape(PolyShape poly, Map<Long, List<PolyShape>> index) {
        Rectangle2D b = poly.bounds;
        int minTx = worldToTile(b.getMinX());
        int maxTx = worldToTile(b.getMaxX());
        int minTy = worldToTile(b.getMinY());
        int maxTy = worldToTile(b.getMaxY());
        for (int tx = minTx; tx <= maxTx; tx++) {
            for (int ty = minTy; ty <= maxTy; ty++) {
                long key = tileKey(tx, ty);
                index.computeIfAbsent(key, k -> new ArrayList<>()).add(poly);
            }
        }
    }

    private int worldToTile(double v) {
        return (int) Math.floor(v / polyTileSize);
    }

    private long tileKey(int tx, int ty) {
        return (((long) tx) << 32) ^ (ty & 0xffffffffL);
    }

    private Color parsePolyColor(String colorAttr) {
        if (colorAttr == null || colorAttr.isEmpty()) return Color.web("#d7d7d7");
        String c = colorAttr.trim().toLowerCase();
        if ("white".equals(c)) return Color.WHITE;
        if ("black".equals(c)) return Color.BLACK;
        if (c.contains(",")) {
            String[] parts = c.split(",");
            try {
                int r = Integer.parseInt(parts[0].trim());
                int g = Integer.parseInt(parts[1].trim());
                int b = Integer.parseInt(parts[2].trim());
                return Color.rgb(r, g, b);
            } catch (Exception ignored) {}
        }
        try {
            return Color.web(c);
        } catch (Exception ignored) {}
        return Color.web("#d7d7d7");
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
     * @param vehicles Optional list of vehicles; if null, uses the last rendered vehicles
     *                  (to preserve filtered state during panning/zooming).
     */
    public void redraw(List<SimVehicle> vehicles) {
        if (vehicles == null) {
            // Use last rendered vehicles to preserve filter state during panning
            vehicles = lastRenderedVehicles;
        } else {
            // Cache the new vehicle list for future redraws (panning)
            lastRenderedVehicles = new ArrayList<>(vehicles);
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
    double signalHitSize = 14.0;

        // Prepare signal drawing data
        java.util.Map<String, Point2D> tlsLabelPositions = new java.util.HashMap<>();
        java.util.Map<String, Integer> tlsLabelCounts = new java.util.HashMap<>();
        sim.manager.TrafficLightManager tlManager = null;
        try {
            var controller = SimulationGUI.getController();
            if (controller != null) {
                tlManager = controller.getTrafficLightManager();
            }
        } catch (Exception ignored) {}

        // Collect signal drawing info (will be drawn after vehicles for proper Z-order)
        java.util.List<SignalDrawInfo> signalDrawInfos = new java.util.ArrayList<>();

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
                double hitX = mapped.getX() - signalHitSize / 2;
                double hitY = mapped.getY() - signalHitSize / 2;

                signalDrawInfos.add(new SignalDrawInfo(x, y, hitX, hitY, fxCol, laneShape.laneId, mapped));

                drawSignalLaneIds.add(laneShape.laneId);
                drawSignalBounds.add(new Rectangle2D(hitX, hitY, signalHitSize, signalHitSize));

                if (tlManager != null) {
                    try {
                        String tlsId = tlManager.getTlsIdForLane(laneShape.laneId);
                        if (tlsId != null) {
                            Point2D prev = tlsLabelPositions.get(tlsId);
                            int count = tlsLabelCounts.getOrDefault(tlsId, 0);
                            if (prev == null) {
                                tlsLabelPositions.put(tlsId, mapped);
                                tlsLabelCounts.put(tlsId, 1);
                            } else {
                                double nx = (prev.getX() * count + mapped.getX()) / (count + 1);
                                double ny = (prev.getY() * count + mapped.getY()) / (count + 1);
                                tlsLabelPositions.put(tlsId, new Point2D(nx, ny));
                                tlsLabelCounts.put(tlsId, count + 1);
                            }
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        // Draw vehicles (cull by viewport to reduce draw calls on large maps)
        if (vehicles != null) {
            double scale = computeScale();
            double vehicleScale = computeVehicleScale(scale);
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
                            length = 7.0;
                            width = 2.5;
                        } else if (typeLower.contains("truck") || typeLower.contains("trailer")) {
                            length = 8.0;
                            width = 2.5;
                        } else if (typeLower.contains("emergency")) {
                            // Emergency: 
                            length = 5.5;
                            width = 2.3;
                        } else if (typeLower.contains("taxi")) {
                            // Taxi: 
                            length = 4.3;
                            width = 1.8;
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
                    double drawLength = length * vehicleScale;
                    double drawWidth  = width  * vehicleScale;
                    double minVehiclePixels = 12.0;
                    double minVehicleWidthPixels = 6.0;
                    if (drawLength < minVehiclePixels) {
                        double ratio = minVehiclePixels / Math.max(0.001, drawLength);
                        drawLength = minVehiclePixels;
                        drawWidth = drawWidth * ratio;
                    }
                    if (drawWidth < minVehicleWidthPixels) {
                        drawWidth = minVehicleWidthPixels;
                    }

                    gc.save();
                    gc.translate(p0.getX(), p0.getY());
                    gc.rotate(+(angle - 90 + cameraRotation));
                    
                    // Draw detailed vehicle shape based on type
                    drawDetailedVehicle(gc, typeId, drawLength, drawWidth, fxColor);
                    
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

        // Draw signals AFTER vehicles (so they appear on top and are not hidden)
        for (SignalDrawInfo info : signalDrawInfos) {
            gc.setFill(info.color);
            gc.fillRect(info.x, info.y, signalSize, signalSize);
        }

        // Draw phase duration labels near each traffic light
        if (tlManager != null && !tlsLabelPositions.isEmpty()) {
            SimConfig config = SimulationGUI.getConfig();
            double stepSeconds = 1.0;
            if (config != null && config.getStepLengthSeconds() > 0) {
                stepSeconds = config.getStepLengthSeconds();
            }
            gc.setFont(javafx.scene.text.Font.font("System", 10));
            for (var entry : tlsLabelPositions.entrySet()) {
                String tlsId = entry.getKey();
                Point2D pos = entry.getValue();
                long ticks = tlManager.getPhaseDurationTicks(tlsId);
                double seconds = ticks * stepSeconds;
                String label = String.format("⏱ %.1fs", seconds);
                double lx = pos.getX() + signalSize + 4;
                double ly = pos.getY() - signalSize - 2;

                gc.setStroke(Color.BLACK);
                gc.setLineWidth(2.0);
                gc.strokeText(label, lx, ly);
                gc.setFill(Color.WHITE);
                gc.fillText(label, lx, ly);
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
     * Boosts vehicle scale slightly when zoomed out to keep vehicles visible,
     * while preserving relative size when zoomed in.
     */
    private double computeVehicleScale(double baseScale) {
        double z = zoomFactor;
        if (z <= 0) return baseScale;
        double boost = (z < 1.0) ? Math.min(6.0, 1.4 / Math.pow(z, 0.75)) : 1.0;
        return baseScale * boost;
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

                // Draw polygons first (background layers)
                Rectangle2D worldView = computeWorldViewportRect();
                drawPolygons(gc, worldView);

                gc.setStroke(Color.web("#34332fff"));
                gc.setLineWidth(2.7);

                // Compute world-space viewport rectangle and cull lanes outside view
                worldView = computeWorldViewportRect();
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
        Point2D tr = canvasToWorld(w, 0.0, zoomFactor);
        Point2D br = canvasToWorld(w, h, zoomFactor);
        Point2D bl = canvasToWorld(0.0, h, zoomFactor);
        double minX = Math.min(Math.min(tl.getX(), tr.getX()), Math.min(br.getX(), bl.getX()));
        double maxX = Math.max(Math.max(tl.getX(), tr.getX()), Math.max(br.getX(), bl.getX()));
        double minY = Math.min(Math.min(tl.getY(), tr.getY()), Math.min(br.getY(), bl.getY()));
        double maxY = Math.max(Math.max(tl.getY(), tr.getY()), Math.max(br.getY(), bl.getY()));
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

    private void drawPolygons(GraphicsContext gc, Rectangle2D worldView) {
        if (polyShapes.isEmpty() || worldView == null) return;

        double scale = computeScale();
        double minPixelSize = 2.0; // skip tiny polygons when zoomed out
        int minTx = worldToTile(worldView.getMinX());
        int maxTx = worldToTile(worldView.getMaxX());
        int minTy = worldToTile(worldView.getMinY());
        int maxTy = worldToTile(worldView.getMaxY());

        int token = polyDrawToken++;
        if (polyDrawToken == Integer.MAX_VALUE) polyDrawToken = 1;

        for (int tx = minTx; tx <= maxTx; tx++) {
            for (int ty = minTy; ty <= maxTy; ty++) {
                List<PolyShape> bucket = polyTileIndex.get(tileKey(tx, ty));
                if (bucket == null) continue;
                for (PolyShape poly : bucket) {
                    if (poly.drawToken == token) continue;
                    poly.drawToken = token;

                    if (!intersects(poly.bounds, worldView)) continue;

                    double screenW = poly.bounds.getWidth() * scale;
                    double screenH = poly.bounds.getHeight() * scale;
                    if (screenW < minPixelSize && screenH < minPixelSize) continue;

                    double[] xs = new double[poly.n];
                    double[] ys = new double[poly.n];
                    for (int i = 0; i < poly.n; i++) {
                        Point2D mapped = mapToCanvas(poly.xs[i], poly.ys[i]);
                        xs[i] = mapped.getX();
                        ys[i] = mapped.getY();
                    }

                    if (poly.fill) {
                        gc.setFill(withAlpha(poly.color, 0.75));
                        gc.fillPolygon(xs, ys, poly.n);
                    } else {
                        gc.setStroke(withAlpha(poly.color, 0.75));
                        gc.setLineWidth(Math.max(0.6, 1.0 / Math.max(0.5, scale)));
                        gc.strokePolyline(xs, ys, poly.n);
                    }
                }
            }
        }
    }

    private Color withAlpha(Color color, double alpha) {
        if (color == null) return Color.gray(0.7, alpha);
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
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

    // Rotation around canvas center
    if (cameraRotation != 0.0) {
        double centerX = w / 2.0;
        double centerY = h / 2.0;
        double angleRad = Math.toRadians(cameraRotation);
        double dx = cx - centerX;
        double dy = cy - centerY;
        double rotatedX = dx * Math.cos(angleRad) - dy * Math.sin(angleRad);
        double rotatedY = dx * Math.sin(angleRad) + dy * Math.cos(angleRad);
        cx = rotatedX + centerX;
        cy = rotatedY + centerY;
    }

    // Panning (screen-aligned)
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

        // Remove panning (screen-aligned)
        double cxNoPan = cx - panX;
        double cyNoPan = cy - panY;

        // Inverse rotation
        if (cameraRotation != 0.0) {
            double centerX = w / 2.0;
            double centerY = h / 2.0;
            double angleRad = Math.toRadians(-cameraRotation);
            double dx = cxNoPan - centerX;
            double dy = cyNoPan - centerY;
            double rotatedX = dx * Math.cos(angleRad) - dy * Math.sin(angleRad);
            double rotatedY = dx * Math.sin(angleRad) + dy * Math.cos(angleRad);
            cxNoPan = rotatedX + centerX;
            cyNoPan = rotatedY + centerY;
        }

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
                selectedVehicleID = drawVehicleRefs.get(i).getId();
                SimulationFrame.updateSelectedVehicleInfo(selectedVehicleID, drawVehicleRefs.get(i).getTypeID());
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
                        int phaseCount = tlManager.getPhaseCount(tlsId);
                        if (phaseCount <= 1) {
                            gui.addLog("TLS " + tlsId + " has " + phaseCount + " phase(s); cannot switch.");
                        } else {
                            tlManager.switchToNextPhase(tlsId, currentTick);
                        }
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
        double newZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoomFactor));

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
        clampPanToMap();

        updateZoomButtonState();

        drawNetworkOnce();
        redraw(null);
        updateEdgeHighlightOverlay();
    }

    /**
     * Rotates the camera 90 degrees counter-clockwise (left).
     */
    public void rotateCameraLeft() {
        double centerX = canvas.getWidth() / 2.0;
        double centerY = canvas.getHeight() / 2.0;
        Point2D worldCenter = canvasToWorld(centerX, centerY, zoomFactor);

        cameraRotation = (cameraRotation + 90) % 360;

        Point2D mappedNew = mapToCanvas(worldCenter.getX(), worldCenter.getY());
        double dx = centerX - mappedNew.getX();
        double dy = centerY - mappedNew.getY();
        panX += dx;
        panY += dy;
        clampPanToMap();

        drawNetworkOnce();
        redraw(null);
        updateEdgeHighlightOverlay();
    }

    /**
     * Rotates the camera 90 degrees clockwise (right).
     */
    public void rotateCameraRight() {
        double centerX = canvas.getWidth() / 2.0;
        double centerY = canvas.getHeight() / 2.0;
        Point2D worldCenter = canvasToWorld(centerX, centerY, zoomFactor);

        cameraRotation = (cameraRotation - 90) % 360;
        if (cameraRotation < 0) cameraRotation += 360;

        Point2D mappedNew = mapToCanvas(worldCenter.getX(), worldCenter.getY());
        double dx = centerX - mappedNew.getX();
        double dy = centerY - mappedNew.getY();
        panX += dx;
        panY += dy;
        clampPanToMap();

        drawNetworkOnce();
        redraw(null);
        updateEdgeHighlightOverlay();
    }

    /**
     * Returns the current camera rotation in degrees.
     */
    public double getCameraRotation() {
        return cameraRotation;
    }

    private void updateZoomButtonState() {
        if (zoomInButton == null || zoomOutButton == null) return;
        double z = getZoomFactor();
        zoomInButton.setDisable(z >= MAX_ZOOM);
        zoomOutButton.setDisable(z <= MIN_ZOOM);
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

        /**
     * Returns the ID of the last vehicle that was clicked on in the simulation panel.
     *
     * @return ID of the selected vehicle, or null if none is selected.
     */
    static public String getSelectedVehicleID() {
        return selectedVehicleID;}

    /**
     * Draws a detailed vehicle shape based on its type.
     * Coordinates are relative to vehicle center, rotated to match vehicle direction.
     */
    private void drawDetailedVehicle(GraphicsContext gc, String typeId, double length, double width, Color color) {
        if (typeId == null) {
            // Fallback: simple rectangle
            gc.setFill(color);
            gc.fillRect(-length / 2, -width / 2, length, width);
            return;
        }

        String typeLower = typeId.toLowerCase();
        
        if (typeLower.contains("bus")) {
            drawBus(gc, length, width, color);
        } else if (typeLower.contains("truck")) {
            drawTruck(gc, length, width, color);
        } else if (typeLower.contains("emergency")) {
            drawEmergency(gc, length, width, color);
        } else if (typeLower.contains("taxi")) {
            drawTaxi(gc, length, width, color);
        } else {
            drawCar(gc, length, width, color);
        }
    }

    private void drawCar(GraphicsContext gc, double length, double width, Color color) {
        // Main body
        gc.setFill(color);
        gc.fillRect(-length / 2, -width / 2, length, width);
        
        // Hood (front section, slightly darker)
        gc.setFill(color.darker());
        gc.fillRect(length * 0.25, -width / 2, length * 0.25, width);
        
        // Windshield (front window)
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(length * 0.05, -width * 0.35, length * 0.25, width * 0.7);
        
        // Side windows
        gc.setFill(Color.LIGHTBLUE.darker());
        gc.fillRect(-length * 0.15, -width * 0.35, length * 0.15, width * 0.7);
        
        // Rear window
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(-length * 0.35, -width * 0.3, length * 0.15, width * 0.6);
        
        // Headlights (white/yellow)
        gc.setFill(Color.LIGHTYELLOW);
        gc.fillRect(length * 0.42, -width * 0.35, length * 0.08, width * 0.25);
        gc.fillRect(length * 0.42, width * 0.1, length * 0.08, width * 0.25);
        
        // Taillights (red)
        gc.setFill(Color.RED);
        gc.fillRect(-length * 0.48, -width * 0.35, length * 0.05, width * 0.2);
        gc.fillRect(-length * 0.48, width * 0.15, length * 0.05, width * 0.2);
        
        // Side mirrors
        gc.setFill(color.darker());
        gc.fillRect(length * 0.1, -width * 0.55, length * 0.08, width * 0.15);
        gc.fillRect(length * 0.1, width * 0.4, length * 0.08, width * 0.15);
        
        // Main outline
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.35);
        gc.strokeRect(-length / 2, -width / 2, length, width);
        
        // Window frames
        gc.setLineWidth(0.2);
        gc.strokeRect(length * 0.05, -width * 0.35, length * 0.25, width * 0.7);
        gc.strokeRect(-length * 0.15, -width * 0.35, length * 0.15, width * 0.7);
    }

    private void drawBus(GraphicsContext gc, double length, double width, Color color) {
        // Main body
        gc.setFill(color);
        gc.fillRect(-length / 2, -width / 2, length, width);
        
        // Roof section (darker)
        gc.setFill(color.darker());
        gc.fillRect(-length / 2, -width / 2, length, width * 0.2);
        
        // Multiple passenger windows
        gc.setFill(Color.LIGHTBLUE);
        double windowWidth = width * 0.4;
        double windowSpacing = length / 7;
        for (int i = 0; i < 6; i++) {
            double windowX = -length / 2 + windowSpacing * (i + 0.7);
            gc.fillRect(windowX, -windowWidth / 2, windowSpacing * 0.65, windowWidth);
        }
        
        // Front windshield
        gc.setFill(Color.LIGHTBLUE.darker());
        gc.fillRect(length * 0.35, -width * 0.35, length * 0.13, width * 0.7);
        
        // Door (dark)
        gc.setFill(color.darker().darker());
        gc.fillRect(-length * 0.4, -width * 0.45, length * 0.12, width * 0.9);
        
        // Headlights
        gc.setFill(Color.LIGHTYELLOW);
        gc.fillRect(length * 0.45, -width * 0.35, length * 0.05, width * 0.2);
        gc.fillRect(length * 0.45, width * 0.15, length * 0.05, width * 0.2);
        
        // Taillights
        gc.setFill(Color.RED);
        gc.fillRect(-length * 0.48, -width * 0.35, length * 0.04, width * 0.15);
        gc.fillRect(-length * 0.48, width * 0.2, length * 0.04, width * 0.15);
        
        // Main outline
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.4);
        gc.strokeRect(-length / 2, -width / 2, length, width);
        
        // Window frames
        gc.setLineWidth(0.2);
        for (int i = 0; i < 6; i++) {
            double windowX = -length / 2 + windowSpacing * (i + 0.7);
            gc.strokeRect(windowX, -windowWidth / 2, windowSpacing * 0.65, windowWidth);
        }
    }

    private void drawTruck(GraphicsContext gc, double length, double width, Color color) {
        double cargoLength = length * 0.55;
        double cabinLength = length * 0.45;
        
        // Cargo area (back)
        gc.setFill(color.darker());
        gc.fillRect(-length / 2, -width / 2, cargoLength, width);
        
        // Cargo stripes
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.2);
        for (int i = 1; i < 4; i++) {
            double x = -length / 2 + (cargoLength / 4) * i;
            gc.strokeLine(x, -width / 2, x, width / 2);
        }
        
        // Cabin (front)
        gc.setFill(color);
        gc.fillRect(-length / 2 + cargoLength, -width / 2, cabinLength, width);
        
        // Cabin roof (darker)
        gc.setFill(color.darker());
        gc.fillRect(-length / 2 + cargoLength, -width / 2, cabinLength, width * 0.25);
        
        // Windshield
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(-length / 2 + cargoLength + cabinLength * 0.15, -width * 0.35, cabinLength * 0.4, width * 0.7);
        
        // Side windows
        gc.setFill(Color.LIGHTBLUE.darker());
        gc.fillRect(-length / 2 + cargoLength + cabinLength * 0.6, -width * 0.35, cabinLength * 0.2, width * 0.7);
        
        // Headlights
        gc.setFill(Color.LIGHTYELLOW);
        gc.fillRect(length * 0.45, -width * 0.35, length * 0.05, width * 0.25);
        gc.fillRect(length * 0.45, width * 0.1, length * 0.05, width * 0.25);
        
        // Grille
        gc.setFill(Color.DARKGRAY);
        gc.fillRect(length * 0.42, -width * 0.2, length * 0.03, width * 0.4);
        
        // Taillights
        gc.setFill(Color.RED);
        gc.fillRect(-length * 0.48, -width * 0.4, length * 0.03, width * 0.15);
        gc.fillRect(-length * 0.48, width * 0.25, length * 0.03, width * 0.15);
        
        // Outlines
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.4);
        gc.strokeRect(-length / 2, -width / 2, cargoLength, width);
        gc.strokeRect(-length / 2 + cargoLength, -width / 2, cabinLength, width);
    }

    private void drawEmergency(GraphicsContext gc, double length, double width, Color color) {
        // Main body
        gc.setFill(color);
        gc.fillRect(-length / 2, -width / 2, length, width);
        
        // White stripe with reflective border
        gc.setFill(Color.YELLOW);
        gc.fillRect(-length / 2, -width * 0.18, length, width * 0.36);
        gc.setFill(Color.WHITE);
        gc.fillRect(-length / 2, -width * 0.15, length, width * 0.3);
        
        // Medical cross
        gc.setFill(Color.RED.darker());
        double crossSize = width * 0.15;
        gc.fillRect(-crossSize / 2, -width * 0.15, crossSize, width * 0.3);
        gc.fillRect(-length * 0.1, -crossSize / 2, length * 0.2, crossSize);
        
        // Windshield
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(length * 0.1, -width * 0.35, length * 0.2, width * 0.7);
        
        // Side windows
        gc.setFill(Color.LIGHTBLUE.darker());
        gc.fillRect(-length * 0.1, -width * 0.35, length * 0.15, width * 0.7);
        
        // Emergency lights on top (flashing)
        gc.setFill(Color.BLUE.brighter());
        gc.fillRect(-length * 0.25, -width * 0.65, length * 0.15, width * 0.2);
        gc.setFill(Color.RED.brighter());
        gc.fillRect(length * 0.1, -width * 0.65, length * 0.15, width * 0.2);
        
        // Headlights (bright)
        gc.setFill(Color.WHITE);
        gc.fillRect(length * 0.42, -width * 0.35, length * 0.08, width * 0.25);
        gc.fillRect(length * 0.42, width * 0.1, length * 0.08, width * 0.25);
        
        // Taillights
        gc.setFill(Color.RED);
        gc.fillRect(-length * 0.48, -width * 0.35, length * 0.05, width * 0.2);
        gc.fillRect(-length * 0.48, width * 0.15, length * 0.05, width * 0.2);
        
        // Side mirrors
        gc.setFill(color.darker());
        gc.fillRect(length * 0.15, -width * 0.55, length * 0.08, width * 0.15);
        gc.fillRect(length * 0.15, width * 0.4, length * 0.08, width * 0.15);
        
        // Main outline
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.35);
        gc.strokeRect(-length / 2, -width / 2, length, width);
        
        // Light bar outline
        gc.setLineWidth(0.2);
        gc.strokeRect(-length * 0.25, -width * 0.65, length * 0.5, width * 0.2);
    }

    private void drawTaxi(GraphicsContext gc, double length, double width, Color color) {
        // Main body
        gc.setFill(color);
        gc.fillRect(-length / 2, -width / 2, length, width);
        
        // Hood (darker)
        gc.setFill(color.darker());
        gc.fillRect(length * 0.25, -width / 2, length * 0.25, width);
        
        // Windshield
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(length * 0.05, -width * 0.35, length * 0.25, width * 0.7);
        
        // Side windows
        gc.setFill(Color.LIGHTBLUE.darker());
        gc.fillRect(-length * 0.15, -width * 0.35, length * 0.15, width * 0.7);
        
        // Rear window
        gc.setFill(Color.LIGHTBLUE);
        gc.fillRect(-length * 0.35, -width * 0.3, length * 0.15, width * 0.6);
        
        // Taxi sign on roof (illuminated)
        gc.setFill(Color.YELLOW.brighter());
        gc.fillRect(-length * 0.1, -width * 0.75, length * 0.25, width * 0.3);
        gc.setFill(Color.BLACK);
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.15);
        // TAXI text (simplified as stripes)
        gc.strokeLine(-length * 0.05, -width * 0.6, length * 0.1, -width * 0.6);
        
        // Headlights
        gc.setFill(Color.LIGHTYELLOW);
        gc.fillRect(length * 0.42, -width * 0.35, length * 0.08, width * 0.25);
        gc.fillRect(length * 0.42, width * 0.1, length * 0.08, width * 0.25);
        
        // Taillights
        gc.setFill(Color.RED);
        gc.fillRect(-length * 0.48, -width * 0.35, length * 0.05, width * 0.2);
        gc.fillRect(-length * 0.48, width * 0.15, length * 0.05, width * 0.2);
        
        // Side mirrors
        gc.setFill(color.darker());
        gc.fillRect(length * 0.1, -width * 0.55, length * 0.08, width * 0.15);
        gc.fillRect(length * 0.1, width * 0.4, length * 0.08, width * 0.15);
        
        // Checkered pattern on side (taxi marking)
        gc.setFill(Color.BLACK);
        for (int i = 0; i < 3; i++) {
            double x = -length * 0.3 + i * length * 0.12;
            gc.fillRect(x, width * 0.35, length * 0.05, width * 0.1);
        }
        
        // Main outline
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(0.35);
        gc.strokeRect(-length / 2, -width / 2, length, width);
        
        // Window frames
        gc.setLineWidth(0.2);
        gc.strokeRect(length * 0.05, -width * 0.35, length * 0.25, width * 0.7);
        gc.strokeRect(-length * 0.15, -width * 0.35, length * 0.15, width * 0.7);
    }
}

