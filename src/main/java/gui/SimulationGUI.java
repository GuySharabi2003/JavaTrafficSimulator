package gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.application.Application;
import javafx.application.Platform;
<<<<<<< HEAD
=======
import javafx.geometry.Insets;
import javafx.geometry.Rectangle2D;
>>>>>>> 38ce30d (added Gui scaling, zooming, dragging)
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import sim.Main;
import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.model.SimVehicle;

/**
 * Main JavaFX entry point for the SUMO traffic simulation GUI.
 */
public class SimulationGUI extends Application {
    private static final Logger log = LoggerFactory.getLogger(SimulationGUI.class);

    private static SimulationGUI gui;

    private static SimulationController staticController;
    private static SimConfig staticConfig;

    private Thread simulationThread;

    private VBox logInfo;
    private ScrollPane logScroll;
    private Label statusValueLabel;

    // Traffic light / lane visualization data
    private final Map<String, java.awt.geom.Point2D> trafficLightIdToPosition = new java.util.HashMap<>();
    private final Map<String, java.util.List<String>> tlsIdToLanes = new java.util.HashMap<>();
    private final Map<String, java.awt.Color> laneIdToColor = new java.util.HashMap<>();
    private sim.manager.TrafficLightManager trafficLightManager;

    @Override
    public void start(Stage stage) {
        gui = this;

        if (staticController == null) {
            throw new IllegalStateException(
                    "SimulationController must be set via SimulationGUI.setController() before launch.");
        }

        trafficLightManager = staticController.getTrafficLightManager();
        initTrafficLightLaneMapping();
        updateLaneSignalColors();

        // SimulationFrame erzeugen
        SimulationFrame frame = new SimulationFrame(staticController);

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

        double w = bounds.getWidth() - 40;   // 20px Rand links/rechts
        double h = bounds.getHeight() - 80;  // oben/unten

        Scene scene = new Scene(frame.getRoot(), w, h);

        try {
            scene.getStylesheets().add(getClass().getResource("/gui-design.css").toExternalForm());
        } catch (Exception ignored) {}

        stage.setTitle("SUMO Traffic Simulation - Map");
        stage.setScene(scene);

        // Fenster an Bildschirm anpassen
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());

        // minimale Größe relativ zur Bildschirmgröße
        stage.setMinWidth(bounds.getWidth() * 0.6);
        stage.setMinHeight(bounds.getHeight() * 0.6);

        stage.setOnCloseRequest(event -> System.exit(0));
        stage.show();

        // initiales Redraw
        frame.getSimulationPanel().redraw(null);
    }

    void initLogComponents(VBox logInfo, ScrollPane logScroll) {
        this.logInfo = logInfo;
        this.logScroll = logScroll;
    }

    void initStatusLabel(Label statusValueLabel) {
        this.statusValueLabel = statusValueLabel;
    }

    /**
     * Wird vor launch(...) aus Main aufgerufen.
     */
    public static void setController(SimulationController controller) {
        staticController = controller;
        if (controller != null && gui != null) {
            gui.trafficLightManager = controller.getTrafficLightManager();
            gui.initTrafficLightLaneMapping();
        }
    }

    public static void setConfig(SimConfig config) {
        staticConfig = config;
    }

    public static SimulationController getController() {
        return staticController;
    }

    public static SimConfig getConfig() {
        return staticConfig;
    }

    void startSimulationLoop() {
        if (staticController == null) {
            log.error("No controller set - cannot start simulation loop");
            return;
        }

        simulationThread = new Thread(() -> {
            try {
                Main.runSimulationLoop(staticController);
            } catch (Exception e) {
                log.error("Simulation loop error: {}", e.getMessage());
                e.printStackTrace();
            }
        });
        simulationThread.setDaemon(true);
        simulationThread.start();
    }

    public static SimulationGUI getGUI() {
        return gui;
    }

    void addLog(String message) {
        if (logInfo == null || logScroll == null) {
            return;
        }
        Platform.runLater(() -> {
            String timestamp = java.time.LocalTime.now().format(
                    java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")
            );
            Label logEntry = new Label("[" + timestamp + "] " + message);
            logEntry.getStyleClass().add("log_entry");
            logEntry.setWrapText(true);
            logInfo.getChildren().add(0, logEntry);

            logScroll.setVvalue(0.0);

            if (logInfo.getChildren().size() > 100) {
                logInfo.getChildren().remove(logInfo.getChildren().size() - 1);
            }
        });
    }

    void updateStatus(String status) {
        if (statusValueLabel == null) {
            return;
        }
        Platform.runLater(() -> {
            statusValueLabel.setText(status);
            statusValueLabel.getStyleClass().removeAll(
                    "status_running", "status_paused", "status_stopped", "status_stepping"
            );
            switch (status) {
                case "Running":
                    statusValueLabel.getStyleClass().add("status_running");
                    break;
                case "Paused":
                    statusValueLabel.getStyleClass().add("status_paused");
                    break;
                case "Stopped":
                    statusValueLabel.getStyleClass().add("status_stopped");
                    break;
                case "Stepping":
                    statusValueLabel.getStyleClass().add("status_stepping");
                    break;
                default:
                    break;
            }
        });
    }

    List<SimVehicle> currentVehiclesSnapshot() {
        if (staticController == null) return new ArrayList<>();
        try {
            return staticController.getVehicleManager().getVehiclesCached();
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    // ===== Ampel / Lane Mapping =====

    private void initTrafficLightLaneMapping() {
        if (trafficLightManager == null) {
            return;
        }
        java.util.List<String> tlsIds = trafficLightManager.getAllTrafficLights();
        for (String tlsId : tlsIds) {
            java.util.List<String> lanes = trafficLightManager.getControlledLanesOrdered(tlsId);
            tlsIdToLanes.put(tlsId, lanes);
        }
    }

    void updateLaneSignalColors() {
        if (trafficLightManager == null) {
            return;
        }
        laneIdToColor.clear();

        java.util.List<String> tlsIds = trafficLightManager.getAllTrafficLights();
        for (String tlsId : tlsIds) {
            String state = trafficLightManager.getCurrentPhase(tlsId); // RYG-String
            if (state == null) {
                continue;
            }
            java.util.List<String> lanes = tlsIdToLanes.get(tlsId);
            if (lanes == null) {
                continue;
            }

            int len = Math.min(state.length(), lanes.size());
            for (int i = 0; i < len; i++) {
                char c = state.charAt(i);
                String laneId = lanes.get(i);

                java.awt.Color color;
                switch (c) {
                    case 'G':
                        color = java.awt.Color.GREEN;
                        break;
                    case 'y':
                    case 'Y':
                        color = java.awt.Color.YELLOW;
                        break;
                    case 'r':
                    case 'R':
                        color = java.awt.Color.RED;
                        break;
                    default:
                        color = java.awt.Color.GRAY;
                        break;
                }
                laneIdToColor.put(laneId, color);
            }
        }
    }

    Map<String, java.awt.Color> getLaneIdToColor() {
        return laneIdToColor;
    }

    Map<String, java.awt.geom.Point2D> getTrafficLightIdToPosition() {
        return trafficLightIdToPosition;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
