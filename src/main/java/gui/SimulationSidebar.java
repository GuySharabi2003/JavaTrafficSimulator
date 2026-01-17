package gui;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sim.RandomVehicles;
import sim.config.SimConfig;
import sim.manager.EdgeManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Sidebar panel for the simulation view.
 * Encapsulates vehicle search, spawning, selection, filtering, and logs.
 */
public class SimulationSidebar {

    private final VBox root;

    public SimulationSidebar(SimulationViewModel viewModel,
                             SimulationPanel simulationPanel,
                             VehicleFilterPanel filterPanel,
                             EdgeManager edgeManager,
                             VehicleManager vehicleManager,
                             ComboBox<String> startEdgeCombo,
                             ComboBox<String> destinationEdgeCombo,
                             ComboBox<String> rerouteToEdgeCombo,
                             Label selectedVehicleIdLabel,
                             Label selectedVehicleTypeLabel) {
        this.root = new VBox(30);
        root.getStyleClass().add("sidebar");
        root.setPadding(new Insets(12));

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
        switchButton.setOnAction(e -> SimulationGUI.getGUI().switchToDashboardScene());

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

        selectedVehicleIdLabel.setText("ID: ----");
        selectedVehicleIdLabel.getStyleClass().add("standard-label");
        selectedVehicleIdLabel.setMaxWidth(Double.MAX_VALUE);

        selectedVehicleTypeLabel.setText("Type: ----");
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
            selectedVehicleIdLabel.setText("ID: ----");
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

        VBox vehicleSelectBox = new VBox(4, selectedVehicleLabel, selectedVehicleIdLabel, selectedVehicleTypeLabel,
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

        root.getChildren().addAll(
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
    }

    public VBox getRoot() {
        return root;
    }
}
