package gui;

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

public class SimulationFrame {

    private final SimulationViewModel viewModel;
    private final SimulationPanel simulationPanel;
    private final ControlPanel controlPanel;
    private final EdgeManager edgeManager = SimulationGUI.getController().getEdgeManager();
    private final VehicleManager vehicleManager = SimulationGUI.getController().getVehicleManager();

    // Root-Layout für die GUI (alles im Grid)
    private final GridPane root;

    public SimulationFrame(SimulationController controller) {
        this.viewModel = new DefaultSimulationViewModel(controller);
        this.simulationPanel = new SimulationPanel(viewModel);
        this.controlPanel = new ControlPanel(viewModel);

        // Root-Grid anlegen
        this.root = new GridPane();
        root.getStyleClass().add("root");
        root.setHgap(5);
        root.setVgap(5);
        root.setPadding(new Insets(5));

        // Spalten: links flexibel, rechts feste Sidebar
        ColumnConstraints canvasCol = new ColumnConstraints();
        canvasCol.setHgrow(Priority.ALWAYS); // nimmt den ganzen übrigen Platz

        ColumnConstraints sidebarCol = new ColumnConstraints();
        sidebarCol.setMinWidth(320);
        sidebarCol.setPrefWidth(320);
        sidebarCol.setMaxWidth(320);
        sidebarCol.setHgrow(Priority.NEVER);

        root.getColumnConstraints().setAll(canvasCol, sidebarCol);

        // Zeilen: 90% Inhalt, 10% ControlPanel
        RowConstraints contentRow = new RowConstraints();
        contentRow.setPercentHeight(90);
        contentRow.setVgrow(Priority.ALWAYS);

        RowConstraints controlRow = new RowConstraints();
        controlRow.setPercentHeight(10);
        controlRow.setMinHeight(80);          // nicht zu hoch, ControlPanel ist ja scrollbar
        controlRow.setVgrow(Priority.NEVER);

        root.getRowConstraints().setAll(contentRow, controlRow);

        // Sidebar einmal erstellen
        VBox sidebar = createSidebar(controller.getTrafficLightManager());

        // Canvas-Container holen und im Grid wachsen lassen
        StackPane canvasContainer = simulationPanel.getCanvasContainer();
        canvasContainer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.add(canvasContainer, 0, 0);
        GridPane.setHgrow(canvasContainer, Priority.ALWAYS);
        GridPane.setVgrow(canvasContainer, Priority.ALWAYS);

        // Sidebar in ScrollPane packen, damit nichts abgeschnitten wird
        ScrollPane sidebarScroll = new ScrollPane(sidebar);
        sidebarScroll.setFitToWidth(true);
        sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sidebarScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sidebarScroll.getStyleClass().add("sidebar_scroll");

        // Sidebar nur in der oberen Zeile rechts
        root.add(sidebarScroll, 1, 0);
        GridPane.setVgrow(sidebarScroll, Priority.ALWAYS);

        // ControlPanel unten: in ScrollPane, damit es horizontal scrollen kann
        Region controlRoot = controlPanel.getRoot();
        ScrollPane controlScroll = new ScrollPane(controlRoot);
        controlScroll.setFitToHeight(true);
        controlScroll.setFitToWidth(false); // Breite darf größer sein, dann erscheint H-Scrollbar
        controlScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        controlScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        controlScroll.getStyleClass().add("control_scroll");

        // ScrollPane über die gesamte untere Zeile spannen
        root.add(controlScroll, 0, 1, 2, 1);
        GridPane.setHgrow(controlScroll, Priority.ALWAYS);

        // Netz laden und initial zeichnen
        simulationPanel.loadNetFile("SumoConfig/net.net.xml");
        simulationPanel.redraw(null);

        // AnimationTimer für regelmäßiges Redraw, solange die Simulation läuft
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

    private VBox createSidebar(TrafficLightManager tlManager) {
        VBox sidebar = new VBox(20);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(12));

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("close_button");
        closeBtn.setOnAction(e -> System.exit(0));
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.TOP_RIGHT);

        Button switchButton = new Button("🗺 Switch to Dashboard");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);

        TextField findStreetField = new TextField();
        findStreetField.setPromptText("🔍 Search for Streetname");
        findStreetField.getStyleClass().add("textfield");

        TextField findVehicleField = new TextField();
        findVehicleField.setPromptText("🚗 Search for Vehicle");
        findVehicleField.getStyleClass().add("textfield");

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

        Label vehicleParamsLabel = new Label("⚙ Vehicle Parameters");
        vehicleParamsLabel.getStyleClass().add("section_label");
        vehicleParamsLabel.setMaxWidth(Double.MAX_VALUE);

        TextField speedParamField = new TextField();
        speedParamField.setPromptText("💨 Speed:");
        speedParamField.getStyleClass().add("param_field");
        TextField colorParamField = new TextField();
        colorParamField.setPromptText("🎨 Color:");
        colorParamField.getStyleClass().add("param_field");
        TextField routeParamField = new TextField();
        routeParamField.setPromptText("🛤 Route:");
        routeParamField.getStyleClass().add("param_field");
        VBox paramFields = new VBox(6, speedParamField, colorParamField, routeParamField);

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

        Label filterVehiclesLabel = new Label("🔍 Filter Vehicles by");
        filterVehiclesLabel.getStyleClass().add("section_label");
        filterVehiclesLabel.setMaxWidth(Double.MAX_VALUE);

        TextField filterMaxSpeedField = new TextField();
        filterMaxSpeedField.setPromptText("⏱ Speed:");
        filterMaxSpeedField.getStyleClass().add("param_field");
        TextField filterColorField = new TextField();
        filterColorField.setPromptText("🎨 Color:");
        filterColorField.getStyleClass().add("param_field");
        TextField filterLocationField = new TextField();
        filterLocationField.setPromptText("📍 Location:");
        filterLocationField.getStyleClass().add("param_field");
        VBox filterFields = new VBox(6, filterMaxSpeedField, filterColorField, filterLocationField);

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
                findStreetField,
                findVehicleField,
                addVehicleRow,
                startEdgeCombo,
                destinationEdgeCombo,
                vehicleParamsLabel,
                paramFields,
                vehicleToDelete,
                deleteVehicleButton,
                filterVehiclesLabel,
                filterFields,
                logsLabel,
                logScroll
        );
        return sidebar;
    }

    public GridPane getRoot() {
        return root;
    }

    public SimulationPanel getSimulationPanel() {
        return simulationPanel;
    }
}
