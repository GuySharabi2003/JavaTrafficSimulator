package gui;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import sim.core.SimulationController;
import sim.manager.TrafficLightManager;

public class SimulationFrame {

    private final SimulationViewModel viewModel;
    private final SimulationPanel simulationPanel;
    private final ControlPanel controlPanel;

    public SimulationFrame(Stage stage, SimulationController controller) {
        this.viewModel = new DefaultSimulationViewModel(controller);
        this.simulationPanel = new SimulationPanel(viewModel);
        this.controlPanel = new ControlPanel(viewModel);

        GridPane root = new GridPane();
        root.getStyleClass().add("root");

        ColumnConstraints canvasCol = new ColumnConstraints();
        canvasCol.setPercentWidth(80);
        canvasCol.setHgrow(Priority.ALWAYS);

        ColumnConstraints sidebarCol = new ColumnConstraints();
        sidebarCol.setPercentWidth(20);
        sidebarCol.setHgrow(Priority.NEVER);

        root.getColumnConstraints().addAll(canvasCol, sidebarCol);

        RowConstraints contentRow = new RowConstraints();
        contentRow.setPercentHeight(90);
        contentRow.setVgrow(Priority.ALWAYS);

        RowConstraints controlRow = new RowConstraints();
        controlRow.setPercentHeight(10);
        controlRow.setVgrow(Priority.NEVER);

        root.getRowConstraints().addAll(contentRow, controlRow);

        VBox sidebar = createSidebar(controller.getTrafficLightManager());

        root.add(simulationPanel.getCanvasContainer(), 0, 0);
        root.add(sidebar, 1, 0, 1, 2);
        root.add(controlPanel.getRoot(), 0, 1);

        Scene scene = new Scene(root);
        try {
            scene.getStylesheets().add(getClass().getResource("/gui-design.css").toExternalForm());
        } catch (Exception ignored) {}

        stage.setTitle("SUMO Traffic Simulation - Map");
        stage.setScene(scene);
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("");
        stage.setOnCloseRequest(event -> System.exit(0));
        stage.show();

        // Netz laden
        simulationPanel.loadNetFile("SumoConfig/net.net.xml");
        // einmal initial zeichnen
        simulationPanel.redraw(null);

        // AnimationTimer für regelmäßiges Redraw, solange Simulation läuft
        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (viewModel.isRunning()) {
                    // Lane-Ampelfarben aktualisieren
                    SimulationGUI.getGUI().updateLaneSignalColors();
                    // Fahrzeuge + ggf. Ampeln zeichnen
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

        Button changeTLSBtn = new Button("🚦 Change TLS");
        changeTLSBtn.getStyleClass().add("standard_button");
        changeTLSBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(changeTLSBtn, Priority.ALWAYS);
        TextField tlsIdField = new TextField();
        tlsIdField.setPromptText("Traffic Light ID");
        tlsIdField.getStyleClass().add("amount_field");
        tlsIdField.setPrefWidth(120);
        changeTLSBtn.setOnAction(e -> {
            String tlsId = tlsIdField.getText().trim();
            if (!tlsId.isEmpty()) {
                try {
                    int phaseCount = tlManager.getPhaseCount(tlsId);
                    tlManager.setPhase(tlsId, (phaseCount > 0) ? (phaseCount - 1) : 0);
                    viewModel.log("🚦 Changed traffic light state for TLS ID: " + tlsId);
                } catch (Exception ex) {
                    viewModel.log("❌ Error changing traffic light for TLS ID: " + tlsId + " - " + ex.getMessage());
                }
            }
        });
        HBox changeTLSRow = new HBox(8, changeTLSBtn, tlsIdField);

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

        Button deleteVehicleButton = new Button("🗑 Delete Vehicle");
        deleteVehicleButton.getStyleClass().add("standard_button");
        deleteVehicleButton.setMaxWidth(Double.MAX_VALUE);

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
        return sidebar;
    }
    public SimulationPanel getSimulationPanel() {
        return simulationPanel;
    }

}
