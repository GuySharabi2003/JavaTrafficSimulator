package gui;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.animation.AnimationTimer;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import sim.config.SimConfig;
import sim.core.SimulationController;

/**
 * Main frame layout for the simulation view.
 * It arranges the canvas, sidebar, and bottom control bar inside a GridPane.
 */
public class SimulationFrame {

    private static final Logger log = LoggerFactory.getLogger(SimulationFrame.class);

    private final SimulationPanel simulationPanel;
    private final ControlPanel controlPanel;
    private final VehicleFilterPanel filterPanel;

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
     * @param controller Core simulation controller used by the view model and
     *                   panels.
     * @param viewModel  View model that handles simulation and data for the views.
     */
    public SimulationFrame(SimulationController controller, SimulationViewModel viewModel, ControlPanel controlPanel) {
        this.simulationPanel = new SimulationPanel(viewModel);
        // Use the provided control panel instance to ensure shared state and wiring
        this.controlPanel = controlPanel != null ? controlPanel : new ControlPanel(viewModel);
        // Initialize filter panel
        this.filterPanel = new VehicleFilterPanel(viewModel, simulationPanel);

        selectedVehicleIDLabel = new Label("ID: ----");
        selectedVehicleTypeLabel = new Label("Type: ----");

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
        SimulationSidebar sidebar = new SimulationSidebar(
                viewModel,
                simulationPanel,
                filterPanel,
                SimulationGUI.getController().getEdgeManager(),
                SimulationGUI.getController().getVehicleManager(),
                startEdgeCombo,
                destinationEdgeCombo,
                rerouteToEdgeCombo,
                selectedVehicleIDLabel,
                selectedVehicleTypeLabel);

        // Canvas container
        StackPane canvasContainer = simulationPanel.getCanvasContainer();
        canvasContainer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.add(canvasContainer, 0, 0);
        GridPane.setHgrow(canvasContainer, Priority.ALWAYS);
        GridPane.setVgrow(canvasContainer, Priority.ALWAYS);

        // Sidebar inside a ScrollPane
        ScrollPane sidebarScroll = new ScrollPane(sidebar.getRoot());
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

        // Load network and initial drawing based on selected map (async to avoid UI
        // freeze)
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
            java.io.File cfgFile = (cfgPath != null) ? new java.io.File(cfgPath) : null;
            String baseDir = (cfgFile != null && cfgFile.getParent() != null)
                    ? cfgFile.getParent()
                    : sim.util.ResourceExtractor.getBaseDir().resolve("SumoConfig").toString();
            netPath = baseDir + java.io.File.separator + "net.net.xml";
            try {
                viewModel.log("Net-file not found in selected config; falling back to: " + netPath);
            } catch (Exception e) {
                log.debug("Failed to write log entry for net fallback", e);
            }
        }
        List<String> polyPaths = resolvePolyPathsFromConfig(simCfg);

        final String resolvedNetPath = netPath;
        try {
            viewModel.log("Loading map data …");
        } catch (Exception e) {
            log.debug("Failed to write log entry for map load start", e);
        }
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
            try {
                viewModel.log("Map loaded successfully.");
            } catch (Exception e) {
                log.debug("Failed to write log entry for map load success", e);
            }
            try {
                viewModel.log("Loaded net file: " + resolvedNetPath);
            } catch (Exception e) {
                log.debug("Failed to write log entry for net file", e);
            }
            if (polyPaths != null) {
                for (String polyPath : polyPaths) {
                    try {
                        viewModel.log("Loaded poly file: " + polyPath);
                    } catch (Exception e) {
                        log.debug("Failed to write log entry for poly file {}", polyPath, e);
                    }
                }
            }
        }, ex -> {
            try {
                viewModel.log("Map load failed; using fallback net file.");
            } catch (Exception e) {
                log.debug("Failed to write log entry for map load failure", e);
            }
            String fallbackNet = sim.util.ResourceExtractor.getBaseDir()
                    .resolve("SumoConfig")
                    .resolve("net.net.xml")
                    .toString();
            simulationPanel.loadNetFile(fallbackNet);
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
            try {
                viewModel.log("Error resolving net from selected config; using fallback: " + fallbackNet);
            } catch (Exception e) {
                log.debug("Failed to write log entry for net resolve failure", e);
            }
        });

        // Animation timer: update only on simulation tick change for performance
        new AnimationTimer() {
            private long lastTick = -1;

            /**
             * Periodic UI update loop triggered by JavaFX animation timer.
             *
             * @param now current timestamp in nanoseconds
             */
            @Override
            public void handle(long now) {
                var controller = SimulationGUI.getController();
                if (controller == null)
                    return;
                long tick = controller.getCurrentTick();
                if (tick != lastTick) {
                    lastTick = tick;
                    SimulationGUI.getGUI().updateLaneSignalColors();

                    // If the selected vehicle disappeared (arrived/removed), clear selection.
                    String selectedVehId = SimulationPanel.getSelectedVehicleID();
                    if (selectedVehId != null && controller.getVehicleManager().getVehicleById(selectedVehId) == null) {
                        SimulationPanel.clearSelectedVehicleID();
                        updateSelectedVehicleInfo("----", "----");
                    }

                    // Always use filtered vehicles (if no filter is active, returns all vehicles)
                    simulationPanel.redraw(filterPanel.getFilteredVehicles());
                }
            }
        }.start();
    }

    /**
     * Resolves the net.xml path from a sumocfg configuration.
     *
     * @param config simulation configuration
     * @return net.xml path or null if unavailable
     */
    private String resolveNetPathFromConfig(SimConfig config) {
        try {
            if (config == null)
                return null;
            String cfgPath = config.getSumoConfigFile();
            if (cfgPath == null || cfgPath.isEmpty())
                return null;
            java.io.File cfgFile = new java.io.File(cfgPath);
            String baseDir = (cfgFile.getParent() != null) ? cfgFile.getParent() : ".";

            javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
            org.w3c.dom.Document doc = db.parse(new java.io.File(cfgPath));
            org.w3c.dom.NodeList inputs = doc.getElementsByTagName("input");
            if (inputs.getLength() == 0)
                return null;
            org.w3c.dom.Element input = (org.w3c.dom.Element) inputs.item(0);
            org.w3c.dom.NodeList nets = input.getElementsByTagName("net-file");
            if (nets.getLength() == 0)
                return null;
            String netName = ((org.w3c.dom.Element) nets.item(0)).getAttribute("value");
            if (netName == null || netName.isEmpty())
                return null;
            return baseDir + java.io.File.separator + netName;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Resolves additional polygon file paths from a sumocfg configuration.
     *
     * @param config simulation configuration
     * @return list of polygon file paths or null if unavailable
     */
    private List<String> resolvePolyPathsFromConfig(SimConfig config) {
        try {
            if (config == null)
                return null;
            String cfgPath = config.getSumoConfigFile();
            if (cfgPath == null || cfgPath.isEmpty())
                return null;
            java.io.File cfgFile = new java.io.File(cfgPath);
            String baseDir = (cfgFile.getParent() != null) ? cfgFile.getParent() : ".";

            javax.xml.parsers.DocumentBuilderFactory dbf = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            javax.xml.parsers.DocumentBuilder db = dbf.newDocumentBuilder();
            org.w3c.dom.Document doc = db.parse(new java.io.File(cfgPath));
            org.w3c.dom.NodeList inputs = doc.getElementsByTagName("input");
            if (inputs.getLength() == 0)
                return null;
            org.w3c.dom.Element input = (org.w3c.dom.Element) inputs.item(0);
            org.w3c.dom.NodeList adds = input.getElementsByTagName("additional-files");
            if (adds.getLength() == 0)
                return null;
            String addValue = ((org.w3c.dom.Element) adds.item(0)).getAttribute("value");
            if (addValue == null || addValue.isEmpty())
                return null;

            String[] files = addValue.split(",");
            List<String> polyPaths = new ArrayList<>();
            for (String file : files) {
                String trimmed = file.trim();
                if (trimmed.isEmpty())
                    continue;
                String lower = trimmed.toLowerCase();
                if (lower.endsWith(".poly.xml") || lower.endsWith(".poly.xml.gz")) {
                    polyPaths.add(baseDir + java.io.File.separator + trimmed);
                }
            }
            return polyPaths;
        } catch (Exception e) {
            return null;
        }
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
