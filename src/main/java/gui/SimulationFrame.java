package gui;

import java.util.ArrayList;
import java.util.List;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import sim.RandomVehicles;
import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.EdgeManager;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Main frame layout for the simulation view.
 * It arranges the canvas, sidebar, and bottom control bar inside a GridPane.
 */
public class SimulationFrame {

    private final SimulationViewModel viewModel;
    private final SimulationPanel simulationPanel;
    private final ControlPanel controlPanel;
    private final VehicleFilterPanel filterPanel;
    private final EdgeManager edgeManager = SimulationGUI.getController().getEdgeManager();
    private final VehicleManager vehicleManager = SimulationGUI.getController().getVehicleManager();

    // Root layout for the whole GUI (grid-based)
    private final GridPane root;

    // --- Street ComboBoxes (initially empty, filled after net load) ---
    private final ComboBox<String> startEdgeCombo = new ComboBox<>();
    private final ComboBox<String> destinationEdgeCombo = new ComboBox<>();
    private final ComboBox<String> rerouteToEdgeCombo = new ComboBox<>();

    // selected vehicles information
    private static Label selectedVehicleIDLabel;
    private static Label selectedVehicleTypeLabel;

    /**
     * Creates a new simulation frame for the given controller.
     * It builds the main layout, loads the network, and starts a redraw loop.
     *
     * @param controller Core simulation controller used by the view model and panels.
     * @param viewModel  View model that handles simulation and data for the views.
     */
    public SimulationFrame(SimulationController controller, SimulationViewModel viewModel, ControlPanel controlPanel) {
        this.viewModel = viewModel;
        this.simulationPanel = new SimulationPanel(viewModel);
        // Use the provided control panel instance to ensure shared state and wiring
        this.controlPanel = controlPanel != null ? controlPanel : new ControlPanel(viewModel);
        // Initialize filter panel
        this.filterPanel = new VehicleFilterPanel(viewModel, simulationPanel);

        // Root grid
        this.root = new GridPane();
        root.getStyleClass().add("root");

        // Columns: left flexible, right fixed sidebar
        ColumnConstraints canvasCol = new ColumnConstraints();
        canvasCol.setHgrow(Priority.ALWAYS);

        ColumnConstraints sidebarCol = new ColumnConstraints();
        sidebarCol.setMinWidth(320);
        sidebarCol.setPrefWidth(320);
        sidebarCol.setMaxWidth(320);
        sidebarCol.setHgrow(Priority.NEVER);

        root.getColumnConstraints().setAll(canvasCol, sidebarCol);

        // Rows: content area and bottom control panel
        RowConstraints contentRow = new RowConstraints();
        contentRow.setPercentHeight(90);
        contentRow.setVgrow(Priority.ALWAYS);

        RowConstraints controlRow = new RowConstraints();
        controlRow.setPercentHeight(10);
        controlRow.setMinHeight(80);
        controlRow.setVgrow(Priority.NEVER);

        root.getRowConstraints().setAll(contentRow, controlRow);

        // Sidebar
        VBox sidebar = createSidebar(controller.getTrafficLightManager());

        // Canvas container
        StackPane canvasContainer = simulationPanel.getCanvasContainer();
        canvasContainer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.add(canvasContainer, 0, 0);
        GridPane.setHgrow(canvasContainer, Priority.ALWAYS);
        GridPane.setVgrow(canvasContainer, Priority.ALWAYS);

        // Sidebar inside a ScrollPane
        ScrollPane sidebarScroll = new ScrollPane(sidebar);
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sidebarScroll.getStyleClass().add("sidebar_scroll");

        root.add(sidebarScroll, 1, 0);
        GridPane.setVgrow(sidebarScroll, Priority.ALWAYS);

        // Bottom control panel in a ScrollPane
    Region controlRoot = this.controlPanel.getRoot();
        ScrollPane controlScroll = new ScrollPane(controlRoot);
        controlScroll.setFitToHeight(true);
        controlScroll.setFitToWidth(true);
        controlScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        controlScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        controlScroll.getStyleClass().add("control_scroll");

        root.add(controlScroll, 0, 1, 2, 1);
        GridPane.setHgrow(controlScroll, Priority.ALWAYS);

        // Load network and initial drawing based on selected map (async to avoid UI freeze)
        startEdgeCombo.setDisable(true);
        destinationEdgeCombo.setDisable(true);
        rerouteToEdgeCombo.setDisable(true);
        startEdgeCombo.getItems().setAll("⏳ Lade …");
        destinationEdgeCombo.getItems().setAll("⏳ Lade …");
        rerouteToEdgeCombo.getItems().setAll("⏳ Lade …");

        var simCfg = SimulationGUI.getConfig();
        String netPath = resolveNetPathFromConfig(simCfg);
        if (netPath == null) {
            String cfgPath = simCfg != null ? simCfg.getSumoConfigFile() : null;
            String baseDir = (cfgPath != null && cfgPath.lastIndexOf('/') > 0)
                    ? cfgPath.substring(0, cfgPath.lastIndexOf('/'))
                    : "SumoConfig";
            netPath = baseDir + "/net.net.xml";
            try { viewModel.log("Net-file not found in selected config; falling back to: " + netPath); } catch (Exception ignored) {}
        }
        List<String> polyPaths = resolvePolyPathsFromConfig(simCfg);

        final String resolvedNetPath = netPath;
        try { viewModel.log("Loading map data …"); } catch (Exception ignored) {}
        simulationPanel.showLoadingOverlay("Loading map …");
        simulationPanel.loadNetAndPolysAsync(resolvedNetPath, polyPaths, simCfg, () -> {
            startEdgeCombo.getItems().setAll("🎲 Random");
            startEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            destinationEdgeCombo.getItems().setAll("🎲 Random");
            destinationEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            rerouteToEdgeCombo.getItems().setAll("🎲 Random");
            rerouteToEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            startEdgeCombo.setDisable(false);
            destinationEdgeCombo.setDisable(false);
            rerouteToEdgeCombo.setDisable(false);
            simulationPanel.redraw(filterPanel.getFilteredVehicles());
            SimulationGUI.getGUI().notifyMapLoaded();
            try { viewModel.log("Map loaded successfully."); } catch (Exception ignored) {}
            try { viewModel.log("Loaded net file: " + resolvedNetPath); } catch (Exception ignored) {}
            if (polyPaths != null) {
                for (String polyPath : polyPaths) {
                    try { viewModel.log("Loaded poly file: " + polyPath); } catch (Exception ignored) {}
                }
            }
        }, ex -> {
            try { viewModel.log("Map load failed; using fallback net file."); } catch (Exception ignored) {}
            simulationPanel.loadNetFile("SumoConfig/net.net.xml");
            startEdgeCombo.getItems().setAll("🎲 Random");
            startEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            destinationEdgeCombo.getItems().setAll("🎲 Random");
            destinationEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            rerouteToEdgeCombo.getItems().setAll("🎲 Random");
            rerouteToEdgeCombo.getItems().addAll(simulationPanel.getAllStreetNames());
            startEdgeCombo.setDisable(false);
            destinationEdgeCombo.setDisable(false);
            rerouteToEdgeCombo.setDisable(false);
            simulationPanel.redraw(filterPanel.getFilteredVehicles());
            SimulationGUI.getGUI().notifyMapLoaded();
            try { viewModel.log("Error resolving net from selected config; using fallback: SumoConfig/net.net.xml"); } catch (Exception ignored2) {}
        });

        // Animation timer: update only on simulation tick change for performance
        new AnimationTimer() {
            private long lastTick = -1;
            @Override
            public void handle(long now) {
                var controller = SimulationGUI.getController();
                if (controller == null) return;
                long tick = controller.getCurrentTick();
                if (tick != lastTick) {
                    lastTick = tick;
                    SimulationGUI.getGUI().updateLaneSignalColors();
                    // Always use filtered vehicles (if no filter is active, returns all vehicles)
                    simulationPanel.redraw(filterPanel.getFilteredVehicles());
                }
            }
        }.start();
    }

    private String resolveNetPathFromConfig(SimConfig config) {
        try {
            if (config == null) return null;
            String cfgPath = config.getSumoConfigFile();
            if (cfgPath == null || cfgPath.isEmpty()) return null;
            int idx = cfgPath.lastIndexOf('/');
            String baseDir = (idx > 0) ? cfgPath.substring(0, idx) : ".";

            javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
            org.w3c.dom.Document doc = db.parse(new java.io.File(cfgPath));
            org.w3c.dom.NodeList inputs = doc.getElementsByTagName("input");
            if (inputs.getLength() == 0) return null;
            org.w3c.dom.Element input = (org.w3c.dom.Element) inputs.item(0);
            org.w3c.dom.NodeList nets = input.getElementsByTagName("net-file");
            if (nets.getLength() == 0) return null;
            String netName = ((org.w3c.dom.Element) nets.item(0)).getAttribute("value");
            if (netName == null || netName.isEmpty()) return null;
            return baseDir + "/" + netName;
        } catch (Exception e) {
            return null;
        }
    }

    private List<String> resolvePolyPathsFromConfig(SimConfig config) {
        try {
            if (config == null) return null;
            String cfgPath = config.getSumoConfigFile();
            if (cfgPath == null || cfgPath.isEmpty()) return null;
            int idx = cfgPath.lastIndexOf('/');
            String baseDir = (idx > 0) ? cfgPath.substring(0, idx) : ".";

            javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
            org.w3c.dom.Document doc = db.parse(new java.io.File(cfgPath));
            org.w3c.dom.NodeList inputs = doc.getElementsByTagName("input");
            if (inputs.getLength() == 0) return null;
            org.w3c.dom.Element input = (org.w3c.dom.Element) inputs.item(0);
            org.w3c.dom.NodeList adds = input.getElementsByTagName("additional-files");
            if (adds.getLength() == 0) return null;
            String addValue = ((org.w3c.dom.Element) adds.item(0)).getAttribute("value");
            if (addValue == null || addValue.isEmpty()) return null;

            String[] files = addValue.split(",");
            List<String> polyPaths = new ArrayList<>();
            for (String file : files) {
                String trimmed = file.trim();
                if (trimmed.isEmpty()) continue;
                String lower = trimmed.toLowerCase();
                if (lower.endsWith(".poly.xml") || lower.endsWith(".poly.xml.gz")) {
                    polyPaths.add(baseDir + "/" + trimmed);
                }
            }
            return polyPaths;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Creates the right sidebar with controls for vehicles, filters and logs.
     * This includes live spawning, deletion, simple filters and a log view.
     *
     * @param tlManager Traffic light manager (currently not used directly here).
     * @return A VBox that contains all sidebar controls.
     */
    private VBox createSidebar(TrafficLightManager tlManager) {
        VBox sidebar = new VBox(30);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(12));

        // Close button
        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("close_button");
        closeBtn.setOnAction(e -> System.exit(0));
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.TOP_RIGHT);

        // Optional dashboard switch (not wired yet)
        Button switchButton = new Button("📊 Switch to Dashboard");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);
        switchButton.setOnAction(e -> {
            SimulationGUI.getGUI().switchToDashboardScene();
        });

        // Search fields (placeholders for future features)
        TextField findStreetField = new TextField();
        findStreetField.setPromptText("🔍 Search for Streetname");
        findStreetField.getStyleClass().add("textfield");

        Button findVehiclesOnStreetBtn = new Button("Find");
        findVehiclesOnStreetBtn.getStyleClass().add("standard_button");
        findVehiclesOnStreetBtn.setMaxWidth(Double.MAX_VALUE);
        findVehiclesOnStreetBtn.setOnAction(e -> { 
            String input = findStreetField.getText().trim();
            if (input.isEmpty()) {
                viewModel.log("No street name entered.");
                return;
            }
            String streetName = null;
            for (String name : simulationPanel.getAllStreetNames()) {
                if (name != null && name.equalsIgnoreCase(input)) {
                    streetName = name;
                    break;
                }
            }
            if (streetName == null) {
                streetName = input;
            }

            boolean found = simulationPanel.highlightEdgeById(streetName);
            if (!found) {
                viewModel.log("No edge found for street name: " + streetName);
            }

            String edgeId = simulationPanel.getFirstEdgeIdForStreet(streetName);
            if (edgeId == null || edgeId.isEmpty()) {
                edgeId = input;
            }
            var vehicles = vehicleManager.getVehiclesOnEdge(edgeId);
            if (vehicles == null || vehicles.isEmpty()) {
                viewModel.log("No vehicles found on lane: " + edgeId + ". (Cache may not be initialized yet)");
                return;
            }
            List<String> ids = new ArrayList<>();
            for (var v : vehicles) {
                ids.add(v.getId());
            }
            viewModel.log("Vehicles on lane '" + edgeId + "': " + String.join(", ", ids));
        });

        findStreetField.setOnAction(e -> findVehiclesOnStreetBtn.fire());

        VBox findStreetBox = new VBox(4, findStreetField, findVehiclesOnStreetBtn);

        TextField findVehicleField = new TextField();
        findVehicleField.setPromptText("🚗 Search for Vehicle");
        findVehicleField.getStyleClass().add("textfield");

        Button findVehicleBtn = new Button("Find");
        findVehicleBtn.getStyleClass().add("standard_button");
        findVehicleBtn.setMaxWidth(Double.MAX_VALUE);
        findVehicleBtn.setOnAction(e -> {
            String vehicleId = findVehicleField.getText().trim();
            if (vehicleId.isEmpty()) {
                viewModel.log("No Vehicle ID enetered.");
                return;
            }
            var veh = vehicleManager.getVehicleById(vehicleId);
            if (veh == null){
                viewModel.log("Vehicle with ID " + vehicleId + " wasnt found. (Cache evtl. noch nicht initialisiert)");
            } else {
                viewModel.log("Vehicle with ID " + vehicleId + " was found on Edge " + veh.getRoadId() + ".");
            }
        });

        VBox findVehicleBox = new VBox(4, findVehicleField, findVehicleBtn);

        // Live vehicle spawning controls
        Button addVehicleBtn = new Button("🚗 Add Vehicle(s)");
        addVehicleBtn.getStyleClass().add("standard_button");
        HBox.setHgrow(addVehicleBtn, Priority.ALWAYS);
        addVehicleBtn.setMaxWidth(Double.MAX_VALUE);
        TextField amountField = new TextField();
        amountField.setPromptText("Amount");
        amountField.getStyleClass().add("amount_field");
        amountField.setPrefWidth(120);

        HBox addVehicleRow = new HBox(8, addVehicleBtn, amountField);

        // --- ComboBoxes (Color, Startstreet, Destination Street) ---
        ComboBox<String> colorBox = new ComboBox<>();
        colorBox.setPromptText("🎨 Color (Random if empty)");
        colorBox.getStyleClass().add("param_field");
        colorBox.setMaxWidth(Double.MAX_VALUE);
        colorBox.getItems().addAll("🔴 Red", "🟡 Yellow", "🟢 Green", "🔵 Blue", "🟠 Orange");

        startEdgeCombo.setPromptText("🛤 Start Street:");
        startEdgeCombo.getStyleClass().add("param_field");
        startEdgeCombo.setMaxWidth(Double.MAX_VALUE);
        startEdgeCombo.setOnAction(e -> {
            String streetName = startEdgeCombo.getValue();
            if (streetName != null) {
                simulationPanel.highlightEdgeById(streetName);
            } else {
                simulationPanel.clearEdgeHighlight();
            }
        });

        destinationEdgeCombo.setPromptText("🏁 Destination Street:");
        destinationEdgeCombo.getStyleClass().add("param_field");
        destinationEdgeCombo.setMaxWidth(Double.MAX_VALUE);
        destinationEdgeCombo.setOnAction(e -> {
            String streetName = destinationEdgeCombo.getValue();
            if (streetName != null) {
                simulationPanel.highlightEdgeById(streetName);
            } else {
                simulationPanel.clearEdgeHighlight();
            }
        });

        // Spawn vehicles when button is pressed
        addVehicleBtn.setOnAction(e -> {
            var controller = SimulationGUI.getController();
            SimConfig config = SimulationGUI.getConfig();
            if (controller == null || config == null) {
                viewModel.log("❌ Controller or config not available for live spawning.");
                return;
            }
            String fromStreet = startEdgeCombo.getValue();
            String fromEdge = null;
            if (fromStreet != null && !fromStreet.isEmpty() && !fromStreet.equals("🎲 Random")) {
                fromEdge = simulationPanel.getFirstEdgeIdForStreet(fromStreet);
            }
            if (fromEdge == null || fromEdge.isEmpty() || fromStreet.equals("🎲 Random")) {
                var cachedEdges = edgeManager.getAllNormalEdgesCached();
                if (cachedEdges.isEmpty()) {
                    viewModel.log("❌ Edge list not yet initialized. Please try again after the simulation start.");
                    return;
                }
                int idx = (int) (Math.random() * cachedEdges.size());
                fromEdge = cachedEdges.get(idx);
            }
            String toStreet = destinationEdgeCombo.getValue();
            String toEdge = null;
            if (toStreet != null && !toStreet.isEmpty() && !toStreet.equals("🎲 Random")) {
                toEdge = simulationPanel.getFirstEdgeIdForStreet(toStreet);
            }
            if (toEdge == null || toEdge.isEmpty() || toStreet.equals("🎲 Random")) {
                var cachedEdges = edgeManager.getAllNormalEdgesCached();
                if (cachedEdges.isEmpty()) {
                    viewModel.log("❌ Edge list not yet initialized. Please try again after the simulation start.");
                    return;
                }
                int idx = (int) (Math.random() * cachedEdges.size());
                toEdge = cachedEdges.get(idx);
            }
            String amountText = amountField.getText().trim();
            int amount = 1;
            if (!amountText.isEmpty()) {
                try {
                    amount = Integer.parseInt(amountText);
                } catch (NumberFormatException ex) {
                    viewModel.log("❌ Invalid amount: " + amountText + ". Adding 1 vehicle.");
                }
            }

            // Enqueue live spawn requests to be processed on the simulation thread (avoids TraCI calls on UI threads)
            for (int i = 0; i < amount; i++) {
                String typeId = RandomVehicles.pickRandomType(config);
                
                // Parse selected color from colorBox (matching vehicleTypes.add.xml definitions)
                org.eclipse.sumo.libtraci.TraCIColor color = null;
                String selectedColor = colorBox.getValue();
                if (selectedColor != null && !selectedColor.isEmpty()) {
                    if (selectedColor.contains("Red")) {
                        // Red = emergency (1,0,0)
                        color = new org.eclipse.sumo.libtraci.TraCIColor(255, 0, 0, 255);
                    } else if (selectedColor.contains("Yellow")) {
                        // Yellow = car (1,1,0)
                        color = new org.eclipse.sumo.libtraci.TraCIColor(255, 255, 0, 255);
                    } else if (selectedColor.contains("Green")) {
                        // Green = truck (0,1,0)
                        color = new org.eclipse.sumo.libtraci.TraCIColor(0, 255, 0, 255);
                    } else if (selectedColor.contains("Blue")) {
                        // Blue = bus (0,0,1)
                        color = new org.eclipse.sumo.libtraci.TraCIColor(0, 0, 255, 255);
                    } else if (selectedColor.contains("Orange")) {
                        // Orange = taxi (1,0.6,0)
                        color = new org.eclipse.sumo.libtraci.TraCIColor(255, 153, 0, 255);
                    }
                }
                
                controller.enqueueLiveSpawn(fromEdge, toEdge, typeId, color);
            }
            viewModel.log("🚗 Requested spawn of " + amount + " vehicle(s) from edge " + fromEdge + " to edge " + toEdge + ".");
        });

        VBox vehicleParameters = new VBox(4, addVehicleRow, colorBox, startEdgeCombo, destinationEdgeCombo);


        // Selected vehicle controls

        Label selectedVehicleLabel = new Label("🚗👆 Selected Vehicle");
        selectedVehicleLabel.getStyleClass().add("section_label");
        selectedVehicleLabel.setMaxWidth(Double.MAX_VALUE);

        selectedVehicleIDLabel =new Label("ID: ----");
        selectedVehicleIDLabel.getStyleClass().add("standard-label");
        selectedVehicleIDLabel.setMaxWidth(Double.MAX_VALUE);

        selectedVehicleTypeLabel = new Label("Type: ----");
        selectedVehicleTypeLabel.getStyleClass().add("standard-label");
        selectedVehicleTypeLabel.setMaxWidth(Double.MAX_VALUE);


        Button deleteVehicleButton = new Button("🗑 Delete Vehicle");
        deleteVehicleButton.getStyleClass().add("standard_button");
        deleteVehicleButton.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(deleteVehicleButton, new Insets(20, 0, 0, 0));
        HBox.setHgrow(deleteVehicleButton, Priority.ALWAYS);
        deleteVehicleButton.setOnAction(e -> {
            vehicleManager.removeVehicle(SimulationPanel.getSelectedVehicleID());
            viewModel.log("🗑 Deleted vehicle: " + SimulationPanel.getSelectedVehicleID());
            selectedVehicleIDLabel.setText("ID: ----");
            selectedVehicleTypeLabel.setText("Type: ----");
        });

        // Reroute vehicle controls
        rerouteToEdgeCombo.setPromptText("🏁 to Street:");
        rerouteToEdgeCombo.getStyleClass().add("param_field");
        rerouteToEdgeCombo.setMaxWidth(Double.MAX_VALUE);
        rerouteToEdgeCombo.setOnAction(e -> {
            String rerouteToStreetName = rerouteToEdgeCombo.getValue();
            if (rerouteToStreetName != null) {
                simulationPanel.highlightEdgeById(rerouteToStreetName);
            } else {
                simulationPanel.clearEdgeHighlight();
            }
        });

        Button rerouteVehicleButton = new Button("🔀 Reroute Vehicle");
        rerouteVehicleButton.getStyleClass().add("standard_button");
        rerouteVehicleButton.setMaxWidth(Double.MAX_VALUE);
        rerouteVehicleButton.setOnAction(e -> {
            try {
                SimVehicle vehicle = vehicleManager.getVehicleById(SimulationPanel.getSelectedVehicleID());

                // Street to Edge ID
                String rerouteToStreetName = rerouteToEdgeCombo.getValue();
                String rerouteToEdge = null;

                if (rerouteToStreetName != null && !rerouteToStreetName.isEmpty() && !rerouteToStreetName.equals("🎲 Random")) {
                rerouteToEdge = simulationPanel.getFirstEdgeIdForStreet(rerouteToStreetName);
            }
                if (rerouteToEdge == null || rerouteToEdge.isEmpty() || rerouteToStreetName.equals("🎲 Random")) {
                    var cachedEdges = edgeManager.getAllNormalEdgesCached();
                    if (cachedEdges.isEmpty()) {
                        viewModel.log("❌ Edge list not yet initialized. Please try again after the simulation start.");
                        return;
                    }
                    int idx = (int) (Math.random() * cachedEdges.size());
                    rerouteToEdge = cachedEdges.get(idx);
                }

                if (vehicle == null) {
                    viewModel.log("❌ Reroute failed. No vehicle selected or vehicle not found.");
                }
                else if (rerouteToEdgeCombo.getValue() == null) {
                    viewModel.log("❌ Reroute failed. Please enter a valid Street name");
                }
                
                else {
                    String input = rerouteToEdgeCombo.getValue().trim();
                    String toEdge = simulationPanel.getFirstEdgeIdForStreet(input);
                    if (toEdge == null) {
                        // case-insensitive match against known street names
                        for (String name : simulationPanel.getAllStreetNames()) {
                            if (name != null && name.equalsIgnoreCase(input)) {
                                toEdge = simulationPanel.getFirstEdgeIdForStreet(name);
                                break;
                            }
                        }
                    }
                    if (toEdge == null) {
                        // fallback: assume input is already an edge id
                        toEdge = input;
                    }

                    SimulationGUI.getController().getRouteManager().assignRouteToVehicle(
                            vehicle.getId(),
                            vehicle.getRoadId(), 
                            rerouteToEdge,
                            vehicle.getTypeID()
                    );
                    viewModel.log("Vehicle rerouted: " + vehicle.getId() + " to " + rerouteToEdgeCombo.getValue());
            }
            } catch (Exception ex) {
                viewModel.log("❌ Failed to reroute, error:" + ex.getMessage());
            }
        });


        VBox rerouteBox = new VBox(4, rerouteVehicleButton, rerouteToEdgeCombo);

        VBox vehicleSelectBox = new VBox(4, selectedVehicleLabel, selectedVehicleIDLabel, selectedVehicleTypeLabel,
                rerouteBox, deleteVehicleButton);

        Label filterVehiclesLabel = new Label("🔍 Delete Vehicles on Edge");
        filterVehiclesLabel.getStyleClass().add("section_label");
        filterVehiclesLabel.setMaxWidth(Double.MAX_VALUE);

        TextField filterLocationField = new TextField();
        filterLocationField.setPromptText("📍 Edge: ");
        filterLocationField.getStyleClass().add("param_field");
        Button filterLocationBtn = new Button("Delete Vehicles");
        filterLocationBtn.getStyleClass().add("standard_button");
        filterLocationBtn.setMaxWidth(Double.MAX_VALUE);
        filterLocationBtn.setOnAction(e -> {
            String edgeId = filterLocationField.getText().trim();
            if (edgeId.isEmpty()) {
                viewModel.log("Please enter a valid Edge ID to filter.");
                return;
            }
            var vehiclesOnEdge = vehicleManager.getVehiclesOnEdge(edgeId);
            if (vehiclesOnEdge == null || vehiclesOnEdge.isEmpty()) {
                viewModel.log("No vehicles found on edge: " + edgeId + ". (Cache evtl. noch nicht initialisiert)");
                return;
            }
            viewModel.log("Found " + vehiclesOnEdge.size() + " vehicle(s) on edge " + edgeId + ".");
            for (var veh : vehiclesOnEdge) {
                vehicleManager.removeVehicle(veh.getId());
            }
        });


        VBox filterFields = new VBox(4, filterVehiclesLabel, filterLocationField, filterLocationBtn);

        // Log area
        Label logsLabel = new Label("📋 Logs");
        logsLabel.getStyleClass().add("logs_label");

        VBox logInfo = new VBox(5);
        logInfo.getStyleClass().add("log_box");
        ScrollPane logScroll = new ScrollPane(logInfo);
        logScroll.getStyleClass().add("log_scroll");
        logScroll.setFitToWidth(true);
        VBox.setVgrow(logScroll, Priority.ALWAYS);

        SimulationGUI.getGUI().initLogComponents(logInfo, logScroll);

        // Create collapsible filter panel
        TitledPane filterTitledPane = new TitledPane("🔍 Vehicle Filter", filterPanel.getRoot());
        filterTitledPane.setCollapsible(true);
        filterTitledPane.setExpanded(false);
        filterTitledPane.getStyleClass().add("titled_pane");

        sidebar.getChildren().addAll(
                closeBox,
                switchButton,
                findStreetBox,
                findVehicleBox,
                vehicleParameters,
                vehicleSelectBox,
                filterFields,
                new Separator(),
                filterTitledPane,
                logsLabel,
                logScroll
        );
        return sidebar;
    }

    /**
     * Updates the selected vehicle information displayed in the sidebar.
     *
     * @param vehicleId   ID of the selected vehicle.
     * @param vehicleType Type of the selected vehicle.
     */
    public static void updateSelectedVehicleInfo(String vehicleId, String vehicleType) {
        if (selectedVehicleIDLabel != null) {
            selectedVehicleIDLabel.setText("ID: " + vehicleId);
        }
        if (selectedVehicleTypeLabel != null) {
            selectedVehicleTypeLabel.setText("Type: " + vehicleType);
        }
    }


    /**
     * Returns the root GridPane of this frame.
     * This can be used to set the scene root in the main application.
     *
     * @return Root GridPane containing the whole simulation layout.
     */
    public GridPane getRoot() {
        return root;
    }

    /**
     * Returns the SimulationPanel used to draw the network and vehicles.
     *
     * @return The SimulationPanel instance of this frame.
     */
    public SimulationPanel getSimulationPanel() {
        return simulationPanel;
    }



}
