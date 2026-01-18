package gui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.animation.AnimationTimer;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.StatisticsManager;

public class DashboardFrame {

    private static final Logger log = LoggerFactory.getLogger(DashboardFrame.class);


    private final GridPane root;
    private final DashboardTopPanel topPanel;
    private final DashboardMidPanel midPanel;
    private final DashboardBottomPanel bottomPanel; 
    private final StatisticsManager statisticsManager = SimulationGUI.getController().getStatisticsManager();
    private long lastTick = 0; // Tracks last observed tick for stall detection
    private long lastDashboardUiTick = -1;
    private long lastTopUpdateTick = -1;
    private long lastMidUpdateTick = -1;
    private long lastBottomUpdateTick = -1;
    private long lastTickChangeNs = System.nanoTime();
    private boolean reportedStall = false;


    /**
     * Dashboard frame constructor for the simulation GUI.
     *
     * @param controller Core simulation controller used by the view model and panels.
     * @param viewModel  View model that handles simulation and data for the views.
     */
    public DashboardFrame(SimulationController controller, SimulationViewModel viewModel, ControlPanel controlPanel) {
    this.topPanel = new DashboardTopPanel(viewModel, statisticsManager);
        this.midPanel = new DashboardMidPanel(viewModel);
        this.bottomPanel = new DashboardBottomPanel(viewModel);

        // Root grid
        this.root = new GridPane();
        root.getStyleClass().add("root");

        // Define row constraints
        RowConstraints contentRow = new RowConstraints();
        contentRow.setPercentHeight(90);
        contentRow.setVgrow(Priority.ALWAYS);
        root.getRowConstraints().add(contentRow);

        RowConstraints controlRow = new RowConstraints();
        controlRow.setPercentHeight(10);
        controlRow.setMinHeight(80);
        controlRow.setVgrow(Priority.NEVER);
        root.getRowConstraints().add(controlRow);


        // Define column constraints
        ColumnConstraints panelColumn = new ColumnConstraints();
        panelColumn.setHgrow(Priority.ALWAYS);
        root.getColumnConstraints().add(panelColumn);

        ColumnConstraints sideColumn = new ColumnConstraints();
        sideColumn.setMinWidth(320);
        sideColumn.setPrefWidth(320);
        sideColumn.setMaxWidth(320);
        root.getColumnConstraints().add(sideColumn);

        DashboardSidebar sidebar = new DashboardSidebar(
                statisticsManager,
                root,
                () -> SimulationGUI.getGUI().switchToSimulationScene()
        );
        VBox sideBar = sidebar.getRoot();

        // Add panels to grid - panels in a container for the content area
        GridPane panelsContainer = new GridPane();
        panelsContainer.getStyleClass().add("panels_container");

        // Rows for the three panels
        RowConstraints panelRow1 = new RowConstraints();
        panelRow1.setVgrow(Priority.ALWAYS);
        panelRow1.setPercentHeight(25);
        panelsContainer.getRowConstraints().add(panelRow1);

        RowConstraints panelRow2 = new RowConstraints();
        panelRow2.setVgrow(Priority.ALWAYS);
        panelRow2.setPercentHeight(40);
        panelsContainer.getRowConstraints().add(panelRow2);

        RowConstraints panelRow3 = new RowConstraints();
        panelRow3.setVgrow(Priority.ALWAYS);
        panelRow3.setPercentHeight(35);
        panelsContainer.getRowConstraints().add(panelRow3);

        ColumnConstraints panelCol = new ColumnConstraints();
        panelCol.setHgrow(Priority.ALWAYS);
        panelsContainer.getColumnConstraints().add(panelCol);

        panelsContainer.add(topPanel.getRoot(), 0, 0, 1, 1);
        panelsContainer.add(midPanel.getRoot(), 0, 1, 1, 1);
        panelsContainer.add(bottomPanel.getRoot(), 0, 2, 1, 1);

        // Add panels container to main grid
        root.add(panelsContainer, 0, 0, 1, 1);

        // Bottom control panel in a an
        javafx.scene.control.ScrollPane controlScroll = new javafx.scene.control.ScrollPane(controlPanel.getRoot());
        controlScroll.setFitToHeight(true);
        controlScroll.setFitToWidth(true);
        controlScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        controlScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        controlScroll.getStyleClass().add("control_scroll");

        root.add(controlScroll, 0, 1, 2, 1);
        GridPane.setHgrow(controlScroll, Priority.ALWAYS);

        // Sidebar only in content row (not over control panel)
        javafx.scene.control.ScrollPane sideBarScroll = new javafx.scene.control.ScrollPane(sideBar);
        sideBarScroll.setFitToWidth(true);
        sideBarScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        sideBarScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sideBarScroll.getStyleClass().add("sidebar_scroll");

        root.add(sideBarScroll, 1, 0, 1, 1);
        GridPane.setVgrow(sideBarScroll, Priority.ALWAYS);





        new AnimationTimer() {
            /**
             * Periodic UI update loop for dashboard panels.
             *
             * @param now current timestamp in nanoseconds
             */
            @Override
            public void handle(long now) {
                if (viewModel.isRunning()) {                

                    long currentTick = controller.getCurrentTick();
                    if (currentTick != lastTick) { // Track tick changes for stall detection
                        lastTickChangeNs = now;
                        reportedStall = false;
                        lastTick = currentTick;
                    }

                    SimConfig config = SimulationGUI.getConfig();
                    int overallPeriod = (config != null) ? config.getDashboardRefreshPeriodTicks() : 1;
                    int topPeriod = (config != null) ? config.getDashboardTopRefreshPeriodTicks() : 1;
                    int midPeriod = (config != null) ? config.getDashboardMidRefreshPeriodTicks() : 1;
                    int bottomPeriod = (config != null) ? config.getDashboardBottomRefreshPeriodTicks() : 1;

                    boolean doOverallUpdate = lastDashboardUiTick < 0
                            || (currentTick - lastDashboardUiTick) >= overallPeriod;
                    if (doOverallUpdate) {
                        // Read snapshot computed on the simulation thread to avoid heavy UI-thread work
                        var snapshot = controller.getLatestStatsSnapshot();
                        if (snapshot != null) {
                            if (lastTopUpdateTick < 0 || (currentTick - lastTopUpdateTick) >= topPeriod) {
                                topPanel.updateStatistics(
                                    snapshot.averageSpeed,
                                    snapshot.averageVehiclesPerEdge,
                                    snapshot.congestionHotspots,
                                    snapshot.topFastestVehicles,
                                    snapshot.avgTravelTime,
                                    snapshot.maxTravelTime,
                                    snapshot.minTravelTime
                                );
                                lastTopUpdateTick = currentTick;
                            }

                            if (lastMidUpdateTick < 0 || (currentTick - lastMidUpdateTick) >= midPeriod) {
                                midPanel.updateLineChartData(snapshot.simTime, snapshot.averageSpeed * 3.6);
                                midPanel.updatePieChartData(
                                    snapshot.cars,
                                    snapshot.buses,
                                    snapshot.trucks,
                                    snapshot.taxis,
                                    snapshot.emergency
                                );
                                if (snapshot.lastCompletedRouteTravelTime > 0) {
                                    midPanel.updateBarChartData(snapshot.lastCompletedRouteTravelTime);
                                }
                                lastMidUpdateTick = currentTick;
                            }

                            if (lastBottomUpdateTick < 0 || (currentTick - lastBottomUpdateTick) >= bottomPeriod) {
                                bottomPanel.updateEmissionsChart(
                                    snapshot.simTime,
                                    snapshot.totalCO2Emission,
                                    snapshot.totalNoiseEmission
                                );
                                bottomPanel.updateColorPieChart(snapshot.colorCounts);
                                lastBottomUpdateTick = currentTick;
                            }
                        }
                        lastDashboardUiTick = currentTick;
                    }
                    // Simple UI-side stall detector: report if tick hasn't advanced for > 1s
                    long stallThresholdNs = 1_000_000_000L; // 1 second
                    if (!reportedStall && (now - lastTickChangeNs) > stallThresholdNs) {
                        log.warn("No tick advance for >1s at UI time={}ms, lastTick={}", (now / 1_000_000), lastTick);
                        reportedStall = true;
                    }
                }
            }
        }.start();

    }

    public GridPane getRoot() {
        return root;
    }
}
