package gui;

import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.stage.FileChooser;
import csv.CsvExport;
import pdf.MarkdownToPdfFop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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
import sim.core.SimulationController;
import sim.manager.StatisticsManager;

public class DashboardFrame {


    private final GridPane root;
    private final DashboardTopPanel topPanel;
    private final DashboardMidPanel midPanel;
    private final DashboardBottomPanel bottomPanel; 
    private final ControlPanel controlPanel;
    private final StatisticsManager statisticsManager = SimulationGUI.getController().getStatisticsManager();
    private double elapsedSimulationTime = 0; // Elapsed time in seconds
    private long lastTick = 0; // Counter to track last tick when chart updates occured
    // Throttle very expensive emissions updates to avoid UI stutter on large maps
    private final int emissionUpdatePeriod = 5; // update emissions every N ticks
    private long lastEmissionUpdateTick = -1;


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
        this.controlPanel = controlPanel;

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
    
        VBox colorBox = new VBox(8, colorFilterLabel, noFilter, blue, red, green);
        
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
        Slider minSlider = new Slider(0, 200, 0);
        minSlider.getStyleClass().add("speed-range-slider");
        minSlider.setShowTickLabels(false);
        minSlider.setMaxWidth(Double.MAX_VALUE);

        Label maxLabel = new Label("📈 Maximum (200km/h)");
        maxLabel.getStyleClass().add("standard-label");
        maxLabel.setMaxWidth(Double.MAX_VALUE);
        Slider maxSlider = new Slider(0, 200, 200);
        maxSlider.getStyleClass().add("speed-range-slider");
        maxSlider.setShowTickLabels(false);
        maxSlider.setMaxWidth(Double.MAX_VALUE);

        Label rangeLabel = new Label("0 - 200 km/h");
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
        });
        maxSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int min = (int)minSlider.getValue();
            int max = newVal.intValue();
            if (max < min) {
                maxSlider.setValue(min);
                return;
            }
            rangeLabel.setText(min + " - " + max + " km/h");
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
                    StringBuilder md = new StringBuilder();
                    md.append("# Dashboard Report\n\n");
                    md.append("- **Average Speed**: ").append(String.format("%.2f km/h", statisticsManager.getAverageSpeed()*3.6)).append("\n");
                    md.append("- **Vehicle Density**: ").append(String.format("%.2f vehicles/edge", statisticsManager.getAverageVehiclesPerEdge())).append("\n");
                    md.append("\n## Top Congestion Hotspots\n");
                    statisticsManager.getCongestionHotspots(0).forEach((k,v) -> md.append("- ").append(k).append(": ").append(v).append("\n"));
                    md.append("\n## Top Fastest Vehicles\n");
                    statisticsManager.getTopNVehiclesWithHighestSpeedMap(5).forEach((k,v) -> md.append("- ").append(k).append(": ").append(String.format("%.2f km/h", v*3.6)).append("\n"));

                    MarkdownToPdfFop.createPdf(md.toString(), Path.of(file.getAbsolutePath()).toString());
                } catch (Exception ex) {
                    ex.printStackTrace();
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
            if (file != null) {
                try {
                    List<String[]> rows = new ArrayList<>();
                    String congestionHotspots =
                        statisticsManager.getCongestionHotspots(0).keySet()
                            .stream()
                            .map(String::valueOf)
                            .collect(Collectors.joining("| "));

                    String fastestVehicles =
                        statisticsManager.getTopNVehiclesWithHighestSpeedMap(5).entrySet()
                            .stream()
                            .map(String::valueOf)
                            .collect(Collectors.joining("| "));

                    rows.add(new String[]{"Average Speed (km/h)", "Vehicle Density", "Top Congestion Hotspots", "Top Fastest Vehicles"});
                    rows.add(new String[]{String.format("%.2f", statisticsManager.getAverageSpeed()*3.6), String.format("%.2f", statisticsManager.getAverageVehiclesPerEdge()), congestionHotspots, fastestVehicles});

                    String[][] arr = new String[rows.size()][];
                    rows.toArray(arr);
                    new CsvExport().exportToCsv(arr, file.getAbsolutePath());
                } catch (Exception ex) {
                    ex.printStackTrace();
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

                    if (controller.getCurrentTick() != lastTick) { // Update only on tick change

                        // Update Average Speed Line Chart
                        double elapsedSimulationTime = statisticsManager.getCurrentTime();
                        // controller.getCurrentTick() used below for throttling; no local needed


                        midPanel.updateLineChartData(elapsedSimulationTime, statisticsManager.getAverageSpeed() * 3.6);

                        // Update Vehicle Type Pie Chart
                        midPanel.updatePieChartData(
                            controller.getVehicleManager().getVehiclesByType("car").size(),
                            controller.getVehicleManager().getVehiclesByType("bus").size(),
                            controller.getVehicleManager().getVehiclesByType("truck").size(),
                            controller.getVehicleManager().getVehiclesByType("taxi").size(),
                            controller.getVehicleManager().getVehiclesByType("emergency").size()
                        );
                        // Update Top Panel Statistics (use cache-based computations to avoid heavy Edge API calls)
                        topPanel.updateStatistics(
                            statisticsManager.getAverageSpeed(),
                            statisticsManager.getAverageVehiclesPerEdgeCached(),
                            statisticsManager.getCongestionHotspotsCached(0),
                            statisticsManager.getTopNVehiclesWithHighestSpeedMap(5)
                        );

                        // Update Travel Time Distribution Bar Chart
                        statisticsManager.updateVehicleTravelTimes();
                        double lastTravelTime = statisticsManager.popLastCompletedRouteTravelTime();
                        if (lastTravelTime > 0) {
                            midPanel.updateBarChartData(lastTravelTime);
                        }

                        // Update Emissions Line Charts (throttled)
                        if (lastEmissionUpdateTick < 0 || (controller.getCurrentTick() - lastEmissionUpdateTick) >= emissionUpdatePeriod) {
                            bottomPanel.updateEmissionsChart(
                                elapsedSimulationTime,
                                statisticsManager.getTotalCO2Emission(),
                                statisticsManager.getTotalNoiseEmission()
                            );
                            lastEmissionUpdateTick = controller.getCurrentTick();
                        }
                        System.out.println(statisticsManager.getTotalDistanceTraveled());
                    

                        // Update last tick
                        lastTick = controller.getCurrentTick();
                    }
                }
            }
        }.start();

    }

    public GridPane getRoot() {
        return root;
    }
    }
