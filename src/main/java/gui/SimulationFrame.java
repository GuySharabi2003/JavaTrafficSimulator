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
import javafx.scene.control.TextField;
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

/**
 * Main frame layout for the simulation view.
 * It arranges the canvas, sidebar, and bottom control bar inside a GridPane.
 */
public class SimulationFrame {

    private final SimulationViewModel viewModel;
    private final SimulationPanel simulationPanel;
    private final ControlPanel controlPanel;
    private final EdgeManager edgeManager = SimulationGUI.getController().getEdgeManager();
    private final VehicleManager vehicleManager = SimulationGUI.getController().getVehicleManager();

    // Root layout for the whole GUI (grid-based)
    private final GridPane root;

    /**
     * Creates a new simulation frame for the given controller.
     * It builds the main layout, loads the network, and starts a redraw loop.
     *
     * @param controller Core simulation controller used by the view model and panels.
     */
    public SimulationFrame(SimulationController controller) {
        this.viewModel = new DefaultSimulationViewModel(controller);
        this.simulationPanel = new SimulationPanel(viewModel);
        this.controlPanel = new ControlPanel(viewModel);

        // Root grid
        this.root = new GridPane();
        root.getStyleClass().add("root");
        root.setHgap(5);
        root.setVgap(5);
        root.setPadding(new Insets(5));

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
        Region controlRoot = controlPanel.getRoot();
        ScrollPane controlScroll = new ScrollPane(controlRoot);
        controlScroll.setFitToHeight(true);
        controlScroll.setFitToWidth(true);
        controlScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        controlScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        controlScroll.getStyleClass().add("control_scroll");

        root.add(controlScroll, 0, 1, 2, 1);
        GridPane.setHgrow(controlScroll, Priority.ALWAYS);

        // Load network and initial drawing based on selected map
        try {
            String cfg = sim.config.SelectedMapConfig.getSelectedConfigPath();
            String baseDir = (cfg != null && cfg.lastIndexOf('/') > 0) ? cfg.substring(0, cfg.lastIndexOf('/')) : "SumoConfig";
            simulationPanel.loadNetFile(baseDir + "/net.net.xml");
        } catch (Exception ignored) {
            simulationPanel.loadNetFile("SumoConfig/net.net.xml");
        }
        simulationPanel.redraw(null);

        // Animation timer to update drawing while simulation is running
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (viewModel.isRunning()) {
                    SimulationGUI.getGUI().updateLaneSignalColors();
                    simulationPanel.redraw(null);
                }
            }
        }.start();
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
        Button switchButton = new Button("🗺 Switch to Dashboard");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);

        // Search fields (placeholders for future features)
        TextField findStreetField = new TextField();
        findStreetField.setPromptText("🔍 Search for Streetname");
        findStreetField.getStyleClass().add("textfield");

        Button findVehiclesOnStreetBtn = new Button("Find");
        findVehiclesOnStreetBtn.getStyleClass().add("standard_button");
        findVehiclesOnStreetBtn.setMaxWidth(Double.MAX_VALUE);
        findVehiclesOnStreetBtn.setOnAction(e -> { 
            String streetName = findStreetField.getText().trim();
            if (streetName.isEmpty()) {
                viewModel.log("No street name entered.");
                return;
            }
            
            var vehicles = vehicleManager.getVehiclesOnEdge(streetName);
            if (vehicles.isEmpty()) {
                viewModel.log("No vehicles found on lane: " + streetName);
                return;
            }

            List<String> ids = new ArrayList<>();
            for (var v : vehicles) {
                ids.add(v.getId());
            }
            viewModel.log("Vehicles on lane '" + streetName + "': " + String.join(", ", ids));
        });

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
            }
            var veh = vehicleManager.getVehicleById(vehicleId);
            if (veh == null){
                viewModel.log("Vehicle with ID " + vehicleId + " wasnt found.");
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

        ComboBox<String> startEdgeCombo = new ComboBox<>();
        startEdgeCombo.getItems().addAll(edgeManager.getAllNormalEdgesCached());
        startEdgeCombo.setPromptText("🛤 Start Edge:");
        startEdgeCombo.getStyleClass().add("param_field");
        startEdgeCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> destinationEdgeCombo = new ComboBox<>();
        destinationEdgeCombo.getItems().addAll(edgeManager.getAllNormalEdgesCached());
        destinationEdgeCombo.setPromptText("🏁 Destination Edge:");
        destinationEdgeCombo.getStyleClass().add("param_field");
        destinationEdgeCombo.setMaxWidth(Double.MAX_VALUE);

        // Spawn vehicles when button is pressed
        addVehicleBtn.setOnAction(e -> {
            var controller = SimulationGUI.getController();
            SimConfig config = SimulationGUI.getConfig();
            if (controller == null || config == null) {
                viewModel.log("❌ Controller or config not available for live spawning.");
                return;
            }
            String fromEdge = startEdgeCombo.getValue();
            if (fromEdge == null || fromEdge.isEmpty()) {
                fromEdge = edgeManager.getRandomNormalEdge();
            }
            String toEdge = destinationEdgeCombo.getValue();
            if (toEdge == null || toEdge.isEmpty()) {
                toEdge = edgeManager.getRandomNormalEdge();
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

            for (int i = 0; i < amount; i++) {
                String typeId = RandomVehicles.pickRandomType(config);
                RandomVehicles.spawnLiveVehicleWithRouting(
                        controller,
                        fromEdge,
                        toEdge,
                        i,
                        typeId
                );
            }

            viewModel.log("🚗 Spawned " + amount + " vehicle(s) from edge " + fromEdge + " to edge " + toEdge + ".");
        });

        VBox vehicleParameters = new VBox(4, addVehicleRow, startEdgeCombo, destinationEdgeCombo);


        // Delete vehicle by ID
        TextField vehicleToDelete = new TextField();
        vehicleToDelete.setPromptText("🚗 Vehicle ID to delete");
        vehicleToDelete.getStyleClass().add("param_field");

        Button deleteVehicleButton = new Button("🗑 Delete Vehicle");
        deleteVehicleButton.getStyleClass().add("standard_button");
        deleteVehicleButton.setMaxWidth(Double.MAX_VALUE);
        deleteVehicleButton.setOnAction(e -> {
            String vehicleId = vehicleToDelete.getText().trim();
            if (vehicleId.isEmpty()) {
                viewModel.log("Please enter a valid Vehicle ID to delete.");
                return;
            }
            vehicleManager.removeVehicle(vehicleId);
        });

        VBox vehicleDeleteBox = new VBox(4, vehicleToDelete, deleteVehicleButton);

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

        sidebar.getChildren().addAll(
                closeBox,
                findStreetBox,
                findVehicleBox,
                vehicleParameters,
                vehicleDeleteBox,
                filterFields,
                logsLabel,
                logScroll
        );
        return sidebar;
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
