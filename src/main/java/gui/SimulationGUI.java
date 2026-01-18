package gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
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
 * It sets up the main window, connects to the simulation controller
 * and manages shared GUI components like logs and status. 
 */
public class SimulationGUI extends Application {
    private static final Logger log = LoggerFactory.getLogger(SimulationGUI.class);
    private static SimulationGUI gui;

    // Instance-owned controller/config like before (selection box flow)
    private SimulationController controller;
    private SimConfig config;
    private Thread simulationThread;
    private VBox logInfo;
    private ScrollPane logScroll;
    private Label statusValueLabel;

    private ControlPanel simulationControlPanel;
    private ControlPanel dashboardControlPanel;

    // Frame management
    private SimulationFrame simulationFrame;
    private DashboardFrame dashboardFrame;
    private Scene currentScene;

    // Traffic light / lane visualization data
    private final Map<String, java.awt.geom.Point2D> trafficLightIdToPosition = new java.util.HashMap<>();
    private final Map<String, java.util.List<String>> tlsIdToLanes = new java.util.HashMap<>();
    private final Map<String, java.awt.Color> laneIdToColor = new java.util.HashMap<>();
    private sim.manager.TrafficLightManager trafficLightManager;
    private final java.util.Map<String, javafx.scene.paint.Color> laneIdToFxColor = new java.util.HashMap<>();
    private volatile boolean mapLoaded = false;
    private volatile boolean tlsInitialized = false;
    /**
     * Initializes the GUI, loads configuration, and starts the simulation bootstrap.
     *
     * @param stage primary JavaFX stage
     */
    @Override
    public void start(Stage stage) {
        gui = this;

        // Always show selection dialog and start SUMO here
            final String[] result = new String[1];
            final int[] initialVehicles = new int[1];
            Stage dialogStage = new Stage();
            File configDir;
            try {
                configDir = sim.config.SumoConfigLocator.ensureConfigDir();
            } catch (Exception e) {
                Label errorLabel = new Label("No .sumocfg-file found!");
                VBox errorBox = new VBox(errorLabel);
                Scene errorScene = new Scene(errorBox, 300, 100);
                dialogStage.setScene(errorScene);
                dialogStage.setTitle("Error");
                dialogStage.showAndWait();
                Platform.exit();
                System.exit(0);
                return;
            }
            File[] configs = configDir.listFiles((dir, name) -> name.endsWith(".sumocfg"));
            List<String> configNames = new ArrayList<>();
            if (configs != null) {
                for (File f : configs) {
                    configNames.add(f.getName());
                }
            }
            if (configNames.isEmpty()) {
                Label errorLabel = new Label("No .sumocfg-file found!");
                VBox errorBox = new VBox(errorLabel);
                Scene errorScene = new Scene(errorBox, 300, 100);
                dialogStage.setScene(errorScene);
                dialogStage.setTitle("Error");
                dialogStage.showAndWait();
                Platform.exit();
                System.exit(0);
                return;
            }
            Label label = new Label("Choose a map:");
            javafx.scene.control.ChoiceBox<String> choiceBox = new javafx.scene.control.ChoiceBox<>();
            choiceBox.getItems().addAll(configNames);
            choiceBox.getSelectionModel().selectFirst();
            Label vehicleLabel = new Label("initialvehicles:");
            javafx.scene.control.TextField vehicleField = new javafx.scene.control.TextField("100");
            javafx.scene.control.Button okButton = new javafx.scene.control.Button("OK");
            okButton.setOnAction(e -> {
                result[0] = new File(configDir, choiceBox.getValue()).getAbsolutePath();
                try {
                    initialVehicles[0] = Integer.parseInt(vehicleField.getText().trim());
                } catch (Exception ex) {
                    initialVehicles[0] = 100;
                }
                dialogStage.close();
            });
            VBox vbox = new VBox(10, label, choiceBox, vehicleLabel, vehicleField, okButton);
            vbox.setStyle("-fx-padding: 20;");
            Scene dialogScene = new Scene(vbox, 300, 200);
            dialogStage.setScene(dialogScene);
            dialogStage.setTitle("Choose-Map");
            dialogStage.showAndWait();

            String selectedConfig = result[0];
            int initialVehicleCount = initialVehicles[0];
            if (selectedConfig == null) {
                Platform.exit();
                System.exit(0);
                return;
            }
            try {
                config = new SimConfig(selectedConfig);
                config.setInitialRandomVehicles(initialVehicleCount);
                controller = new SimulationController(
                    new sim.manager.TrafficLightManager(config),
                    new sim.manager.VehicleManager(),
                    config
                );
            } catch (Throwable t) {
                log.error("Failed to initialize simulation controller", t);
                Platform.exit();
                System.exit(1);
                return;
            }

        SimulationViewModel viewModel = new DefaultSimulationViewModel(controller);

        trafficLightManager = controller.getTrafficLightManager();

        // Create Control panel in separate instances but using same view model so the state is shared 
    simulationControlPanel = new ControlPanel(viewModel);
    dashboardControlPanel = new ControlPanel(viewModel);
    simulationControlPanel.setStartLocked(true);
    dashboardControlPanel.setStartLocked(true);

        // Create main frame
        simulationFrame = new SimulationFrame(controller, viewModel, simulationControlPanel);
        dashboardFrame = new DashboardFrame(controller, viewModel, dashboardControlPanel);

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

        double w = bounds.getWidth() - 40;   // margins left/right
        double h = bounds.getHeight() - 80;  // margins top/bottom

        currentScene = new Scene(simulationFrame.getRoot(), w, h);

        try {
            currentScene.getStylesheets().add(getClass().getResource("/gui-design.css").toExternalForm());
        } catch (Exception e) {
            log.debug("Failed to load gui-design.css", e);
        }

        stage.setTitle("SUMO Traffic Simulation");
        stage.setScene(currentScene);

        // Position window on screen
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());

        // Minimal size relative to screen size
        stage.setMinWidth(bounds.getWidth() * 0.6);
        stage.setMinHeight(bounds.getHeight() * 0.6);

        stage.setOnCloseRequest(event -> {
            // Graceful shutdown to avoid TraCI 'Connection already closed' errors in background threads
            try {
                if (controller != null) {
                    controller.stop();
                }
                if (simulationThread != null && simulationThread.isAlive()) {
                    try { simulationThread.join(500); } catch (InterruptedException e) {
                        log.debug("Interrupted while waiting for simulation thread", e);
                    }
                }
            } catch (Throwable t) {
                log.warn("Error during shutdown", t);
            }
            Platform.exit();
            System.exit(0);
        });
        stage.show();

    addLog("GUI started.");

        // Initial redraw
        simulationFrame.getSimulationPanel().redraw(null);

        // Generate vehicles + start SUMO in background, then unlock Start
        Thread prepareThread = new Thread(() -> {
            try {
                Platform.runLater(() -> addLog("Preparing vehicles …"));
                sim.RandomVehicles.randomVehicles(config.getInitialRandomVehicles(), config);
            } catch (Throwable t) {
                log.error("Failed to prepare vehicles", t);
            }

            try {
                Platform.runLater(() -> addLog("Starting SUMO …"));
                Main.loadNativeLib();
                String sumoBinary = Main.resolveSumoBinary(config);
                org.eclipse.sumo.libtraci.StringVector cmd = Main.buildSumoCommand(config, sumoBinary);
                controller.start(cmd);
                if (!controller.isRunning()) {
                    Platform.runLater(() -> {
                        addLog("SUMO failed to start.");
                        Platform.exit();
                        System.exit(0);
                    });
                    return;
                }
                // Initialize vehicle cache once to avoid GUI timers accessing an empty cache before the first step
                try {
                    controller.getVehicleManager().updateCache(0L, config);
                } catch (Exception e) {
                    log.debug("Failed to initialize vehicle cache", e);
                }

                Platform.runLater(() -> {
                    maybeInitTrafficLightVisualization();
                    simulationControlPanel.setStartLocked(false);
                    dashboardControlPanel.setStartLocked(false);
                    addLog("Vehicles ready. Simulation can start.");
                });
            } catch (Throwable t) {
                log.error("Failed to start SUMO", t);
                Platform.runLater(() -> {
                    addLog("SUMO could not be started.");
                    Platform.exit();
                    System.exit(1);
                });
            }
        }, "prepare-vehicles");
        prepareThread.setDaemon(true);
        prepareThread.start();
    }


    /**
     * Registers log UI components so log messages can be appended to the panel.
     *
     * @param logInfo VBox that contains log entries
     * @param logScroll scroll container for the log panel
     */
    public void initLogComponents(VBox logInfo, ScrollPane logScroll) {
        this.logInfo = logInfo;
        this.logScroll = logScroll;
    }

    /**
     * Registers the status label used to reflect simulation state.
     *
     * @param statusValueLabel label instance to update
     */
    public void initStatusLabel(Label statusValueLabel) {
        this.statusValueLabel = statusValueLabel;
    }

    // Static accessors for compatibility with existing code
    public static SimulationGUI getGUI() { return gui; }
    public static SimulationController getController() { return gui != null ? gui.controller : null; }
    public static SimConfig getConfig() { return gui != null ? gui.config : null; }

    /**
     * Starts the simulation loop in a background thread if not already running.
     */
    public void startSimulationLoop() {
    SimulationController controller = this.controller;
        if (controller == null) return;
        if (simulationThread != null && simulationThread.isAlive()) return;
        simulationThread = new Thread(() -> {
            try {
                Main.runSimulationLoop(controller);
            } catch (Exception e) {
                log.error("Simulation loop failed", e);
            }
        });
        simulationThread.setDaemon(true);
        simulationThread.start();
    }

    /**
     * Adds a log entry to the log panel on the JavaFX application thread.
     * If log components are not initialized, the call is ignored. 
     *
     * @param message Text message that will be shown with a timestamp in the log view.
     */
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

            // Scroll to top (newest at top)
            logScroll.setVvalue(0.0);

            // Limit number of log entries
            if (logInfo.getChildren().size() > 100) {
                logInfo.getChildren().remove(logInfo.getChildren().size() - 1);
            }
        });
    }

    /**
     * Updates the status label text and CSS style classes on the JavaFX thread.
     * The style class depends on the given status string.
     *
     * @param status New status text, e.g., "Running", "Paused", "Stopped" or "Stepping".
     */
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

    /**
     * Returns a snapshot of the currently known vehicles from the controller.
     * If the controller is missing or an error occurs, an empty list is returned.
     *
     * @return List of SimVehicle objects representing the current simulation state.
     */
    List<SimVehicle> currentVehiclesSnapshot() {
        SimulationController controller = this.controller;
        if (controller == null) return new ArrayList<>();
        try {
            return controller.getVehicleManager().getVehiclesCached();
        } catch (Exception e) {
            log.debug("Failed to read cached vehicles", e);
            return new ArrayList<>();
        }
    }

    // ===== Traffic light / lane mapping =====

    /**
     * Initializes the mapping from traffic light IDs to their controlled lanes.
     * The mapping is used later to color lanes according to the current signal state. 
     */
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

    /**
     * Notifies the GUI that the map finished loading and initializes TLS visuals.
     */
    void notifyMapLoaded() {
        mapLoaded = true;
        maybeInitTrafficLightVisualization();
    }

    /**
     * Initializes traffic light visualization when map and controller are ready.
     */
    private void maybeInitTrafficLightVisualization() {
        if (tlsInitialized) {
            return;
        }
        if (!mapLoaded) {
            return;
        }
        if (controller == null || !controller.isRunning()) {
            return;
        }
        if (trafficLightManager == null) {
            return;
        }

        Runnable init = () -> {
            if (tlsInitialized) {
                return;
            }
            initTrafficLightLaneMapping();
            updateLaneSignalColors();
            tlsInitialized = true;
            if (simulationFrame != null) {
                try {
                    simulationFrame.getSimulationPanel().redraw(null);
                } catch (Exception e) {
                    log.debug("Failed to redraw simulation panel", e);
                }
            }
        };

        if (Platform.isFxApplicationThread()) {
            init.run();
        } else {
            Platform.runLater(init);
        }
    }

    /**
     * Updates the color of each lane depending on the current phase of the traffic lights.
     * Colors are stored in an internal map that can be used by the drawing code.
     */
    // Cache last TLS RYG state to enable incremental lane color updates
    private final java.util.Map<String, String> lastTlsState = new java.util.HashMap<>();

    /**
     * Updates lane colors based on current traffic light phases.
     */
    void updateLaneSignalColors() {
        if (controller == null || !controller.isRunning()) {
            return;
        }
        if (trafficLightManager == null) {
            return;
        }

        java.util.List<String> tlsIds = trafficLightManager.getAllTrafficLights();
        boolean initialFill = lastTlsState.isEmpty();

        for (String tlsId : tlsIds) {
            String state = trafficLightManager.getCurrentPhase(tlsId); // RYG string
            if (state == null) {
                continue;
            }

            String prev = lastTlsState.get(tlsId);
            if (!initialFill && state.equals(prev)) {
                // No change for this TLS, skip updating its lanes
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
                laneIdToFxColor.put(laneId, javafx.scene.paint.Color.rgb(color.getRed(), color.getGreen(), color.getBlue()));
            }

            // Remember last state for incremental updates
            lastTlsState.put(tlsId, state);
        }
    }

    /**
     * Returns the map from lane IDs to their current display color.
     *
     * @return Map with lane IDs as keys and java.awt.Color as values.
     */
    Map<String, java.awt.Color> getLaneIdToColor() {
        return laneIdToColor;
    }

    public java.util.Map<String, javafx.scene.paint.Color> getLaneIdToFxColor() {
        return laneIdToFxColor;
    }

    /**
     * Returns the map from traffic light IDs to their positions.
     * Positions can be used by the rendering code to draw icons on the map. 
     *
     * @return Map with traffic light IDs as keys and 2D positions as values.
     */
    Map<String, java.awt.geom.Point2D> getTrafficLightIdToPosition() {
        return trafficLightIdToPosition;
    }


    /**
     * Switches the GUI view from SimulationFrame to DashboardFrame.
     * Updates the scene's root node to display the dashboard.
     */
    public void switchToDashboardScene() {
        if (currentScene != null && dashboardFrame != null) {
            currentScene.setRoot(dashboardFrame.getRoot());
        }
    }

    /**
     * Switches the GUI view from DashboardFrame back to SimulationFrame.
     * Updates the scene's root node to display the simulation map.
     */
    public void switchToSimulationScene() {
        if (currentScene != null && simulationFrame != null) {
            currentScene.setRoot(simulationFrame.getRoot());
        }
    }


    /**
     * Launches the JavaFX application.
     * Delegates to Application.launch with the given command-line arguments. 
     *
     * @param args Command-line arguments passed to the application.
     */
    public static void main(String[] args) { launch(args); }
}
