package gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import csv.CsvExport;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pdf.MarkdownToPdfFop;
import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.filter.VehicleFilter.ColorFilter;
import sim.filter.VehicleFilter.VehicleTypeFilter;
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
        this.topPanel = new DashboardTopPanel(viewModel);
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

        //sidebar
        VBox sideBar = new VBox(30);
        sideBar.getStyleClass().add("sidebar");
        sideBar.setPadding(new Insets(12));

        // Close button
        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("close_button");
        closeBtn.setOnAction(e -> System.exit(0));
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.TOP_RIGHT);

        // Optional dashboard switch (not wired yet)
        Button switchButton = new Button("🗺 Switch to Map View");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);
        switchButton.setOnAction(e -> {
            SimulationGUI.getGUI().switchToSimulationScene();
        });

        Label exportTextLabel = new Label("📤 Export Settings:");
        exportTextLabel.getStyleClass().add("standard-label");

        Label vehicleTypeFilterLabel = new Label("🚗 Filter by Vehicle Type");
        vehicleTypeFilterLabel.getStyleClass().add("standard-label");
        ToggleGroup vehicleTypeGroup = new ToggleGroup();
        
        RadioButton allTypes = new RadioButton("All Types");
        allTypes.getStyleClass().add("radio-nofilter");
        allTypes.setToggleGroup(vehicleTypeGroup);
        allTypes.setSelected(true);

        RadioButton carsOnly = new RadioButton("🚗 Cars Only");
        carsOnly.getStyleClass().add("radio-car");
        carsOnly.setToggleGroup(vehicleTypeGroup);

        RadioButton busesOnly = new RadioButton("🚌 Buses Only");
        busesOnly.getStyleClass().add("radio-bus");
        busesOnly.setToggleGroup(vehicleTypeGroup);

        RadioButton trucksOnly = new RadioButton("🚚 Trucks Only");
        trucksOnly.getStyleClass().add("radio-truck");
        trucksOnly.setToggleGroup(vehicleTypeGroup);

        RadioButton taxisOnly = new RadioButton("🚕 Taxis Only");
        taxisOnly.getStyleClass().add("radio-taxi");
        taxisOnly.setToggleGroup(vehicleTypeGroup);

        RadioButton emergencyOnly = new RadioButton("🚑 Emergency Vehicles Only");
        emergencyOnly.getStyleClass().add("radio-emergency");
        emergencyOnly.setToggleGroup(vehicleTypeGroup);

        // Add listeners to update StatisticsManager filter
        allTypes.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.ALL_TYPES));
        carsOnly.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.CARS_ONLY));
        busesOnly.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.BUSES_ONLY));
        trucksOnly.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.TRUCKS_ONLY));
        taxisOnly.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.TAXIS_ONLY));
        emergencyOnly.setOnAction(e -> statisticsManager.setVehicleTypeFilter(VehicleTypeFilter.EMERGENCY_ONLY));

        VBox vehicleTypeBox = new VBox(4, vehicleTypeFilterLabel, allTypes, carsOnly, busesOnly, trucksOnly, taxisOnly, emergencyOnly);

        Label colorFilterLabel = new Label("🎨 Filter by Color");
        colorFilterLabel.getStyleClass().add("standard-label");

        ToggleGroup colorGroup = new ToggleGroup();
        RadioButton noFilter = new RadioButton("No Filter");
        noFilter.getStyleClass().add("radio-nofilter");
        noFilter.setToggleGroup(colorGroup);
        noFilter.setSelected(true);

        RadioButton blue = new RadioButton("Blue");
        blue.getStyleClass().add("radio-blue");
        blue.setToggleGroup(colorGroup);

        RadioButton red = new RadioButton("Red");
        red.getStyleClass().add("radio-red");
        red.setToggleGroup(colorGroup);

        RadioButton green = new RadioButton("Green");
        green.getStyleClass().add("radio-green");
        green.setToggleGroup(colorGroup);

        RadioButton yellow = new RadioButton("Yellow");
        yellow.getStyleClass().add("radio-yellow");
        yellow.setToggleGroup(colorGroup);

        RadioButton orange = new RadioButton("Orange");
        orange.getStyleClass().add("radio-orange");
        orange.setToggleGroup(colorGroup);
    
        // Add listeners to update StatisticsManager color filter
        noFilter.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.NO_FILTER));
        blue.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.BLUE));
        red.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.RED));
        green.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.GREEN));
        yellow.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.YELLOW));
        orange.setOnAction(e -> statisticsManager.setColorFilter(ColorFilter.ORANGE));

        VBox colorBox = new VBox(8, colorFilterLabel, noFilter, blue, red, green, yellow, orange);
        
        VBox speedRangeBox = new VBox(8);
        speedRangeBox.setPadding(new Insets(8));
        speedRangeBox.setMaxWidth(Double.MAX_VALUE);

        Label speedRangeTitle = new Label("📊 Speed Range");
        speedRangeTitle.getStyleClass().add("speed-range-title");
        speedRangeTitle.setPadding(new Insets(0, 0, 6, 0));
        speedRangeTitle.setMaxWidth(Double.MAX_VALUE);

        Label minLabel = new Label("📉 Minimum (0km/h)");
        minLabel.getStyleClass().add("standard-label");
        minLabel.setMaxWidth(Double.MAX_VALUE);
        Slider minSlider = new Slider(0, 100, 0);
        minSlider.getStyleClass().add("speed-range-slider");
        minSlider.setShowTickLabels(false);
        minSlider.setMaxWidth(Double.MAX_VALUE);

        Label maxLabel = new Label("📈 Maximum (100km/h)");
        maxLabel.getStyleClass().add("standard-label");
        maxLabel.setMaxWidth(Double.MAX_VALUE);
        Slider maxSlider = new Slider(0, 100, 100);
        maxSlider.getStyleClass().add("speed-range-slider");
        maxSlider.setShowTickLabels(false);
        maxSlider.setMaxWidth(Double.MAX_VALUE);

        Label rangeLabel = new Label("0 - 100 km/h");
        rangeLabel.getStyleClass().add("speed-range-value");
        rangeLabel.setPadding(new Insets(6, 0, 6, 0));
        rangeLabel.setMaxWidth(Double.MAX_VALUE);

        minSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int min = newVal.intValue();
            int max = (int)maxSlider.getValue();
            if (min > max) {
                minSlider.setValue(max);
                return;
            }
            rangeLabel.setText(min + " - " + max + " km/h");
            statisticsManager.setSpeedRangeFilter(min, max);
        });
        maxSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int min = (int)minSlider.getValue();
            int max = newVal.intValue();
            if (max < min) {
                maxSlider.setValue(min);
                return;
            }
            rangeLabel.setText(min + " - " + max + " km/h");
            statisticsManager.setSpeedRangeFilter(min, max);
        });

        speedRangeBox.getChildren().addAll(speedRangeTitle, minLabel, minSlider, maxLabel, maxSlider, rangeLabel);

        Button exportPDFButton = new Button("📄 Export Report as PDF");
        exportPDFButton.getStyleClass().addAll("export_button", "pdf");
        exportPDFButton.setMaxWidth(Double.MAX_VALUE);
        exportPDFButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Dashboard Report as PDF");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            java.io.File file = chooser.showSaveDialog(root.getScene().getWindow());
            if (file != null) {
                try {
                    // Get filtered statistics
                    var filteredStats = statisticsManager.generateFilteredStatistics();
                    
                    StringBuilder md = new StringBuilder();
                    md.append("# Dashboard Report\n\n");
                    
                    // Add filter information
                    md.append("## Filter Settings\n");
                    md.append("- **Vehicle Type**: ").append(statisticsManager.getVehicleTypeFilter()).append("\n");
                    md.append("- **Color**: ").append(statisticsManager.getColorFilter()).append("\n");
                    md.append("- **Speed Range**: ").append(String.format("%.0f - %.0f km/h", statisticsManager.getMinSpeedFilter(), statisticsManager.getMaxSpeedFilter())).append("\n\n");
                    
                    // Add filtered statistics
                    md.append("## Statistics (Filtered)\n");
                    md.append("- **Vehicle Count**: ").append(filteredStats.get("vehicleCount")).append("\n");
                    md.append("- **Average Speed**: ").append(String.format("%.2f km/h", ((Number)filteredStats.get("averageSpeed_kmh")).doubleValue())).append("\n");
                    md.append("- **Max Speed**: ").append(String.format("%.2f km/h", ((Number)filteredStats.get("maxSpeed_ms")).doubleValue() * 3.6)).append("\n");
                    md.append("- **Min Speed**: ").append(String.format("%.2f km/h", ((Number)filteredStats.get("minSpeed_ms")).doubleValue() * 3.6)).append("\n");
                    md.append("- **Total Distance**: ").append(String.format("%.2f km", ((Number)filteredStats.get("totalDistance_m")).doubleValue() / 1000.0)).append("\n");
                    md.append("- **Average Distance**: ").append(String.format("%.2f km", ((Number)filteredStats.get("averageDistance_m")).doubleValue() / 1000.0)).append("\n");
                    md.append("- **Stopped Vehicles**: ").append(filteredStats.get("stoppedVehicles")).append("\n");
                    md.append("\n## Top 5 Fastest Vehicles (Filtered)\n");
                    @SuppressWarnings("unchecked")
                    Map<String, Double> fastestVehicles = (Map<String, Double>) filteredStats.get("fastestVehicles");
                    fastestVehicles.forEach((k,v) -> md.append("- ").append(k).append(": ").append(String.format("%.2f km/h", v)).append("\n"));
                    md.append("\n## Top 5 Vehicles by Distance (Filtered)\n");
                    @SuppressWarnings("unchecked")
                    Map<String, Double> highestDistance = (Map<String, Double>) filteredStats.get("highestDistanceVehicles");
                    highestDistance.forEach((k,v) -> md.append("- ").append(k).append(": ").append(String.format("%.2f km", v)).append("\n"));

                    MarkdownToPdfFop.createPdf(md.toString(), Path.of(file.getAbsolutePath()).toString());
                } catch (Exception ex) {
                    log.error("Failed to export dashboard report as PDF", ex);
                }
            }
        });

        Button exportCSVButton = new Button("📊 Export Data as CSV"); 
        exportCSVButton.getStyleClass().addAll("export_button", "csv");
        exportCSVButton.setMaxWidth(Double.MAX_VALUE);
        exportCSVButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Dashboard Data as CSV");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
            java.io.File file = chooser.showSaveDialog(root.getScene().getWindow());
            // Get filtered statistics
            var filteredStats = statisticsManager.generateFilteredStatistics();
                    
            if (file != null) {
                try { 
                    List<String[]> rows = new ArrayList<>();
                    
                    // Create header row with all section titles
                    rows.add(new String[]{"Filter Settings", "", "", "Filtered Statistics", "", "", "Top 5 Fastest Vehicles", "Speed (km/h)", "", "Top 5 Vehicles by Distance", "Distance (km)"});
                    
                    // Get data
                    @SuppressWarnings("unchecked")
                    Map<String, Double> fastestVehicles = (Map<String, Double>) filteredStats.get("fastestVehicles");
                    @SuppressWarnings("unchecked")
                    Map<String, Double> highestDistance = (Map<String, Double>) filteredStats.get("highestDistanceVehicles");
                    
                    // Convert maps to lists for indexing
                    List<String> fastestIds = new ArrayList<>(fastestVehicles.keySet());
                    List<Double> fastestSpeeds = new ArrayList<>(fastestVehicles.values());
                    List<String> distanceIds = new ArrayList<>(highestDistance.keySet());
                    List<Double> distanceValues = new ArrayList<>(highestDistance.values());
                    
                    // Row 1: Filter Settings + Statistics + First vehicles
                    rows.add(new String[]{
                        "Vehicle Type", statisticsManager.getVehicleTypeFilter().toString(), "",
                        "Vehicle Count", filteredStats.get("vehicleCount").toString(), "",
                        fastestIds.size() > 0 ? fastestIds.get(0) : "", fastestIds.size() > 0 ? String.format("%.2f", fastestSpeeds.get(0)) : "", "",
                        distanceIds.size() > 0 ? distanceIds.get(0) : "", distanceIds.size() > 0 ? String.format("%.2f", distanceValues.get(0)) : ""
                    });
                    
                    // Row 2
                    rows.add(new String[]{
                        "Color", statisticsManager.getColorFilter().toString(), "",
                        "Average Speed (km/h)", String.format("%.2f", ((Number)filteredStats.get("averageSpeed_kmh")).doubleValue()), "",
                        fastestIds.size() > 1 ? fastestIds.get(1) : "", fastestIds.size() > 1 ? String.format("%.2f", fastestSpeeds.get(1)) : "", "",
                        distanceIds.size() > 1 ? distanceIds.get(1) : "", distanceIds.size() > 1 ? String.format("%.2f", distanceValues.get(1)) : ""
                    });
                    
                    // Row 3
                    rows.add(new String[]{
                        "Speed Range", String.format("%.0f - %.0f km/h", statisticsManager.getMinSpeedFilter(), statisticsManager.getMaxSpeedFilter()), "",
                        "Max Speed (km/h)", String.format("%.2f", ((Number)filteredStats.get("maxSpeed_ms")).doubleValue() * 3.6), "",
                        fastestIds.size() > 2 ? fastestIds.get(2) : "", fastestIds.size() > 2 ? String.format("%.2f", fastestSpeeds.get(2)) : "", "",
                        distanceIds.size() > 2 ? distanceIds.get(2) : "", distanceIds.size() > 2 ? String.format("%.2f", distanceValues.get(2)) : ""
                    });
                    
                    // Row 4
                    rows.add(new String[]{
                        "", "", "",
                        "Min Speed (km/h)", String.format("%.2f", ((Number)filteredStats.get("minSpeed_ms")).doubleValue() * 3.6), "",
                        fastestIds.size() > 3 ? fastestIds.get(3) : "", fastestIds.size() > 3 ? String.format("%.2f", fastestSpeeds.get(3)) : "", "",
                        distanceIds.size() > 3 ? distanceIds.get(3) : "", distanceIds.size() > 3 ? String.format("%.2f", distanceValues.get(3)) : ""
                    });
                    
                    // Row 5
                    rows.add(new String[]{
                        "", "", "",
                        "Total Distance (km)", String.format("%.2f", ((Number)filteredStats.get("totalDistance_m")).doubleValue() / 1000.0), "",
                        fastestIds.size() > 4 ? fastestIds.get(4) : "", fastestIds.size() > 4 ? String.format("%.2f", fastestSpeeds.get(4)) : "", "",
                        distanceIds.size() > 4 ? distanceIds.get(4) : "", distanceIds.size() > 4 ? String.format("%.2f", distanceValues.get(4)) : ""
                    });
                    
                    // Row 6
                    rows.add(new String[]{
                        "", "", "",
                        "Average Distance (km)", String.format("%.2f", ((Number)filteredStats.get("averageDistance_m")).doubleValue() / 1000.0), "",
                        "", "", "",
                        "", ""
                    });
                    
                    // Row 7
                    rows.add(new String[]{
                        "", "", "",
                        "Stopped Vehicles", filteredStats.get("stoppedVehicles").toString(), "",
                        "", "", "",
                        "", ""
                    });

                    String[][] arr = new String[rows.size()][];
                    rows.toArray(arr);
                    new CsvExport().exportToCsv(arr, file.getAbsolutePath());
                } catch (Exception ex) {
                    log.error("Failed to export dashboard data as CSV", ex);
                }
            }
        });

        VBox exportBox = new VBox(10,exportPDFButton, exportCSVButton);

        sideBar.getChildren().addAll(closeBox, switchButton, exportTextLabel, vehicleTypeBox, colorBox, speedRangeBox, exportBox);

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
