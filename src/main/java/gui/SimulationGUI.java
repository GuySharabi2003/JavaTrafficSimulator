package gui;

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

    private static SimulationController staticController;
    private static SimConfig staticConfig;
    private static SimulationViewModel staticViewModel;

    private Thread simulationThread;

    private VBox logInfo;
    private ScrollPane logScroll;
    private Label statusValueLabel;

    // Frame management
    private SimulationFrame simulationFrame;
    private DashboardFrame dashboardFrame;
    private Scene currentScene;

    // Traffic light / lane visualization data
    private final Map<String, java.awt.geom.Point2D> trafficLightIdToPosition = new java.util.HashMap<>();
    private final Map<String, java.util.List<String>> tlsIdToLanes = new java.util.HashMap<>();
    private final Map<String, java.awt.Color> laneIdToColor = new java.util.HashMap<>();
    private sim.manager.TrafficLightManager trafficLightManager;

    /**
     * Starts the JavaFX application.
     * This method creates the main simulation frame, applies styles and shows the primary stage. 
     *
     * @param stage Primary stage provided by the JavaFX runtime.
     */
    @Override
    public void start(Stage stage) {
        gui = this;

        if (staticController == null) {
            throw new IllegalStateException(
                    "SimulationController must be set via SimulationGUI.setController() before launch.");
        }

        // Initialize the ViewModel if not already set
        if (staticViewModel == null) {
            staticViewModel = new DefaultSimulationViewModel(staticController);
        }

        trafficLightManager = staticController.getTrafficLightManager();
        initTrafficLightLaneMapping();
        updateLaneSignalColors();

        // Create Control panel in separate instances but using same view model so the state is shared 
        ControlPanel simulationControlPanel = new ControlPanel(staticViewModel);
        ControlPanel dashboardControlPanel = new ControlPanel(staticViewModel);

        // Create main frame
        simulationFrame = new SimulationFrame(staticController, staticViewModel, simulationControlPanel);
        dashboardFrame = new DashboardFrame(staticController, staticViewModel, dashboardControlPanel);

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();

        double w = bounds.getWidth() - 40;   // margins left/right
        double h = bounds.getHeight() - 80;  // margins top/bottom

        currentScene = new Scene(simulationFrame.getRoot(), w, h);

        try {
            currentScene.getStylesheets().add(getClass().getResource("/gui-design.css").toExternalForm());
        } catch (Exception ignored) {}

        stage.setTitle("SUMO Traffic Simulation");
        stage.setScene(currentScene);

        // Position window on screen
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());

        // Minimal size relative to screen size
        stage.setMinWidth(bounds.getWidth() * 0.6);
        stage.setMinHeight(bounds.getHeight() * 0.6);

        stage.setOnCloseRequest(event -> System.exit(0));
        stage.show();

        // Initial redraw
        simulationFrame.getSimulationPanel().redraw(null);
    }

    /**
     * Initializes the components used for logging in the sidebar.
     * This should be called by the SimulationFrame after the log UI has been created. 
     *
     * @param logInfo   VBox that holds individual log entries.
     * @param logScroll ScrollPane that wraps the log box.
     */
    void initLogComponents(VBox logInfo, ScrollPane logScroll) {
        this.logInfo = logInfo;
        this.logScroll = logScroll;
    }

    /**
     * Registers the label that shows the current simulation status.
     * The label will be updated when the status changes. 
     *
     * @param statusValueLabel Label that displays texts like "Running" or "Paused".
     */
    void initStatusLabel(Label statusValueLabel) {
        this.statusValueLabel = statusValueLabel;
    }

    /**
     * Sets the simulation controller before the JavaFX application is launched.
     * This method is called from the Main class and allows passing the controller into the GUI. 
     *
     * @param controller SimulationController instance used for the whole application.
     */
    public static void setController(SimulationController controller) {
        staticController = controller;
        if (controller != null && gui != null) {
            gui.trafficLightManager = controller.getTrafficLightManager();
            gui.initTrafficLightLaneMapping();
        }
    }

    /**
     * Sets the global simulation configuration used by the GUI.
     *
     * @param config SimConfig instance that stores global simulation parameters.
     */
    public static void setConfig(SimConfig config) {
        staticConfig = config;
    }

    /**
     * Returns the current global SimulationController.
     *
     * @return SimulationController instance or null if not yet set.
     */
    public static SimulationController getController() {
        return staticController;
    }

    /**
     * Returns the global SimConfig instance.
     *
     * @return SimConfig that holds configuration values, or null if not set.
     */
    public static SimConfig getConfig() {
        return staticConfig;
    }

    /**
     * Starts the simulation loop in a separate daemon thread.
     * The loop itself is executed in the Main.runSimulationLoop method.
     */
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

    /**
     * Returns the current SimulationGUI instance.
     * This can be used by other classes to access shared GUI methods.
     *
     * @return Singleton-like reference to the running GUI, or null if not started yet.
     */
    public static SimulationGUI getGUI() {
        return gui;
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
        if (staticController == null) return new ArrayList<>();
        try {
            return staticController.getVehicleManager().getVehiclesCached();
        } catch (Exception ignored) {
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
     * Updates the color of each lane depending on the current phase of the traffic lights.
     * Colors are stored in an internal map that can be used by the drawing code.
     */
    void updateLaneSignalColors() {
        if (trafficLightManager == null) {
            return;
        }
        laneIdToColor.clear();

        java.util.List<String> tlsIds = trafficLightManager.getAllTrafficLights();
        for (String tlsId : tlsIds) {
            String state = trafficLightManager.getCurrentPhase(tlsId); // RYG string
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

    /**
     * Returns the map from lane IDs to their current display color.
     *
     * @return Map with lane IDs as keys and java.awt.Color as values.
     */
    Map<String, java.awt.Color> getLaneIdToColor() {
        return laneIdToColor;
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
    public static void main(String[] args) {
        launch(args);
    }
}
