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
import sim.model.SimVehicle;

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

    // selected vehicles information
    private static Label selectedVehicleIDLabel;
    private static Label selectedVehicleTypeLabel;

    // Root layout for the whole GUI (grid-based)
    private final GridPane root;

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
        this.controlPanel = new ControlPanel(viewModel);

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
        Region controlRoot = controlPanel.getRoot();
        ScrollPane controlScroll = new ScrollPane(controlRoot);
        controlScroll.setFitToHeight(true);
        controlScroll.setFitToWidth(true);
        controlScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        controlScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        controlScroll.getStyleClass().add("control_scroll");

        root.add(controlScroll, 0, 1, 2, 1);
        GridPane.setHgrow(controlScroll, Priority.ALWAYS);

        // Load network and initial drawing
        simulationPanel.loadNetFile("SumoConfig/net.net.xml");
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
        Button closeBtn = new Button("Ô£ò");
        closeBtn.getStyleClass().add("close_button");
        closeBtn.setOnAction(e -> System.exit(0));
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.TOP_RIGHT);

        // Optional dashboard switch (not wired yet)
        Button switchButton = new Button("­ƒôè Switch to Dashboard");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);
        switchButton.setOnAction(e -> {
            SimulationGUI.getGUI().switchToDashboardScene();
        });

        // Search fields (placeholders for future features)
        TextField findStreetField = new TextField();
        findStreetField.setPromptText("­ƒöì Search for Streetname");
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
        findVehicleField.setPromptText("­ƒÜù Search for Vehicle");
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
        Button addVehicleBtn = new Button("­ƒÜù Add Vehicle(s)");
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
        startEdgeCombo.setPromptText("­ƒøñ Start Edge:");
        startEdgeCombo.getStyleClass().add("param_field");
        startEdgeCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> destinationEdgeCombo = new ComboBox<>();
        destinationEdgeCombo.getItems().addAll(edgeManager.getAllNormalEdgesCached());
        destinationEdgeCombo.setPromptText("­ƒÅü Destination Edge:");
        destinationEdgeCombo.getStyleClass().add("param_field");
        destinationEdgeCombo.setMaxWidth(Double.MAX_VALUE);

        // Spawn vehicles when button is pressed
        addVehicleBtn.setOnAction(e -> {
            var controller = SimulationGUI.getController();
            SimConfig config = SimulationGUI.getConfig();
            if (controller == null || config == null) {
                viewModel.log("ÔØî Controller or config not available for live spawning.");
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
                    viewModel.log("ÔØî Invalid amount: " + amountText + ". Adding 1 vehicle.");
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

            viewModel.log("­ƒÜù Spawned " + amount + " vehicle(s) from edge " + fromEdge + " to edge " + toEdge + ".");
        });

        VBox vehicleParameters = new VBox(4, addVehicleRow, startEdgeCombo, destinationEdgeCombo);

        // Selected vehicle controls

        Label selectedVehicleLabel = new Label("Selected Vehicle");
        selectedVehicleLabel.getStyleClass().add("section_label");
        selectedVehicleLabel.setMaxWidth(Double.MAX_VALUE);

        selectedVehicleIDLabel =new Label("ID: ----");
        selectedVehicleIDLabel.getStyleClass().add("standard-label");
        selectedVehicleIDLabel.setMaxWidth(Double.MAX_VALUE);

        selectedVehicleTypeLabel = new Label("Type: ----");
        selectedVehicleTypeLabel.getStyleClass().add("standard-label");
        selectedVehicleTypeLabel.setMaxWidth(Double.MAX_VALUE);


        Button deleteVehicleButton = new Button("­ƒùæ Delete Vehicle");
        deleteVehicleButton.getStyleClass().add("standard_button");
        deleteVehicleButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(deleteVehicleButton, Priority.ALWAYS);
        deleteVehicleButton.setOnAction(e -> {
            vehicleManager.removeVehicle(SimulationPanel.getSelectedVehicleID());
            viewModel.log("­ƒùæ Deleted vehicle: " + SimulationPanel.getSelectedVehicleID());
        });

        // Reroute vehicle controls
       TextField rerouteToEdgeField = new TextField();
        rerouteToEdgeField.setPromptText("To Edge");    
        rerouteToEdgeField.getStyleClass().add("amount_field");
        rerouteToEdgeField.setPrefWidth(120);

        Button rerouteVehicleButton = new Button("­ƒöÇ Reroute Vehicle");
        rerouteVehicleButton.getStyleClass().add("standard_button");
        rerouteVehicleButton.setMaxWidth(Double.MAX_VALUE);
        rerouteVehicleButton.setOnAction(e -> {
            try {
                SimVehicle vehicle = vehicleManager.getVehicleById(SimulationPanel.getSelectedVehicleID());

                if (vehicle == null) {
                    viewModel.log("ÔØî Reroute failed. No vehicle selected or vehicle not found.");
                }
                else if (rerouteToEdgeField.getText().trim().isEmpty()) {
                    viewModel.log("ÔØî Reroute failed. Please enter a valid Edge ID");
                }
                
                else {
                    SimulationGUI.getController().getRouteManager().assignRouteToVehicle(
                            vehicle.getId(),
                            vehicle.getRoadId(), 
                            rerouteToEdgeField.getText().trim(),
                            vehicle.getTypeID()
                    );
                    viewModel.log("Vehicle rerouted: " + vehicle.getId() + " to " + rerouteToEdgeField.getText().trim());
            }
            } catch (Exception ex) {
                viewModel.log("ÔØî Failed to reroute, error:" + ex.getMessage());
            }
        });


        HBox rerouteBox = new HBox(4, rerouteVehicleButton, rerouteToEdgeField);

        VBox vehicleSelectBox = new VBox(4, selectedVehicleLabel, selectedVehicleIDLabel, selectedVehicleTypeLabel, rerouteBox, deleteVehicleButton);

        Label filterVehiclesLabel = new Label("­ƒöì Delete Vehicles on Edge");
        filterVehiclesLabel.getStyleClass().add("section_label");
        filterVehiclesLabel.setMaxWidth(Double.MAX_VALUE);

        TextField filterLocationField = new TextField();
        filterLocationField.setPromptText("­ƒôì Edge: ");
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
        Label logsLabel = new Label("­ƒôï Logs");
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
                switchButton,
                findStreetBox,
                findVehicleBox,
                vehicleParameters,
                vehicleSelectBox,
                filterFields,
                logsLabel,
                logScroll
        );
        return sidebar;
    }

    public static void updateSelectedVehicleInfo(String id, String type) {
        selectedVehicleIDLabel.setText("ID: " + id);
        selectedVehicleTypeLabel.setText("Type: " + type);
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
