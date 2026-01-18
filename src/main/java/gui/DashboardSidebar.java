package gui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import csv.CsvExport;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pdf.MarkdownToPdfFop;
import sim.filter.VehicleFilter.ColorFilter;
import sim.filter.VehicleFilter.VehicleTypeFilter;
import sim.manager.StatisticsManager;
import sim.manager.StatsExportBundle;

/**
 * Sidebar panel for the dashboard view.
 * Encapsulates filter controls and export actions.
 */
public class DashboardSidebar {

    private static final Logger log = LoggerFactory.getLogger(DashboardSidebar.class);

    private final VBox root;

    public DashboardSidebar(StatisticsManager statisticsManager, Node owner, Runnable switchToMapAction) {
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
        Button switchButton = new Button("🗺 Map View");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);
        switchButton.setOnAction(e -> switchToMapAction.run());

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

        VBox vehicleTypeBox = new VBox(4, vehicleTypeFilterLabel, allTypes, carsOnly, busesOnly, trucksOnly, taxisOnly,
                emergencyOnly);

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
            int max = (int) maxSlider.getValue();
            if (min > max) {
                minSlider.setValue(max);
                return;
            }
            rangeLabel.setText(min + " - " + max + " km/h");
            statisticsManager.setSpeedRangeFilter(min, max);
        });
        maxSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            int min = (int) minSlider.getValue();
            int max = newVal.intValue();
            if (max < min) {
                maxSlider.setValue(min);
                return;
            }
            rangeLabel.setText(min + " - " + max + " km/h");
            statisticsManager.setSpeedRangeFilter(min, max);
        });

        speedRangeBox.getChildren().addAll(speedRangeTitle, minLabel, minSlider, maxLabel, maxSlider, rangeLabel);

        Button exportCSVButton = new Button("📊 Export Data as CSV");
        exportCSVButton.getStyleClass().addAll("export_button", "csv");
        exportCSVButton.setMaxWidth(Double.MAX_VALUE);

        Button exportPDFButton = new Button("📄 Export Report as PDF");
        exportPDFButton.getStyleClass().addAll("export_button", "pdf");
        exportPDFButton.setMaxWidth(Double.MAX_VALUE);

        exportCSVButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Dashboard Data as CSV");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
            java.io.File file = chooser.showSaveDialog(owner.getScene().getWindow());
            if (file != null) {
                Path outputPath = file.toPath();
                runExportAsync("Dashboard CSV export", exportCSVButton, exportPDFButton, () -> {
                    StatsExportBundle bundle = statisticsManager.buildExportBundle(5);
                    Map<String, Object> filterSettings = new java.util.LinkedHashMap<>();
                    filterSettings.put("Vehicle Type", statisticsManager.getVehicleTypeFilter());
                    filterSettings.put("Color", statisticsManager.getColorFilter());
                    filterSettings.put("Speed Range",
                            String.format("%.0f - %.0f km/h", statisticsManager.getMinSpeedFilter(),
                                    statisticsManager.getMaxSpeedFilter()));
                    bundle.prependSection("Filter Settings", filterSettings);

                    List<String[]> rows = StatisticsExportFormatter.toCsvRows(bundle, "Dashboard Report");
                    String[][] arr = new String[rows.size()][];
                    rows.toArray(arr);
                    new CsvExport().exportToCsv(arr, outputPath.toString());
                });
            }
        });

        exportPDFButton.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Dashboard Report as PDF");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            java.io.File file = chooser.showSaveDialog(owner.getScene().getWindow());
            if (file != null) {
                Path outputPath = ensurePdfExtension(file.toPath());
                runExportAsync("Dashboard PDF export", exportPDFButton, exportCSVButton, () -> {
                    StatsExportBundle bundle = statisticsManager.buildExportBundle(5);
                    Map<String, Object> filterSettings = new java.util.LinkedHashMap<>();
                    filterSettings.put("Vehicle Type", statisticsManager.getVehicleTypeFilter());
                    filterSettings.put("Color", statisticsManager.getColorFilter());
                    filterSettings.put("Speed Range",
                            String.format("%.0f - %.0f km/h", statisticsManager.getMinSpeedFilter(),
                                    statisticsManager.getMaxSpeedFilter()));
                    bundle.prependSection("Filter Settings", filterSettings);

                    String markdown = StatisticsExportFormatter.toMarkdown(bundle, "Dashboard Report");
                    MarkdownToPdfFop.createPdf(markdown, outputPath.toString());
                });
            }
        });

        VBox exportBox = new VBox(10, exportPDFButton, exportCSVButton);

        root.getChildren().addAll(closeBox, switchButton, exportTextLabel, vehicleTypeBox, colorBox, speedRangeBox,
                exportBox);
    }

    public VBox getRoot() {
        return root;
    }

    private static Path ensurePdfExtension(Path path) {
        String name = path.getFileName().toString();
        if (name.toLowerCase().endsWith(".pdf")) {
            return path;
        }
        return path.resolveSibling(name + ".pdf");
    }

    private void showExportError(String title, Exception ex) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("PDF Export Failed");
        alert.setHeaderText("Could not export " + title + " as PDF");
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            message = "Please check the logs for details.";
        }
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void runExportAsync(String label,
            Button primaryButton,
            Button secondaryButton,
            ThrowingRunnable work) {
        String primaryText = primaryButton.getText();
        String secondaryText = secondaryButton.getText();
        Platform.runLater(() -> {
            primaryButton.setDisable(true);
            secondaryButton.setDisable(true);
            primaryButton.setText("⏳ Exporting...");
            secondaryButton.setText("⏳ Exporting...");
        });
        new Thread(() -> {
            try {
                work.run();
            } catch (Exception ex) {
                log.error("{} failed", label, ex);
                Platform.runLater(() -> showExportError(label, ex));
            } finally {
                Platform.runLater(() -> {
                    primaryButton.setDisable(false);
                    secondaryButton.setDisable(false);
                    primaryButton.setText(primaryText);
                    secondaryButton.setText(secondaryText);
                });
            }
        }, label.replace(' ', '-').toLowerCase()).start();
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
