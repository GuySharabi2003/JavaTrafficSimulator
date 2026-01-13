package gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import csv.CsvExport;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import pdf.MarkdownToPdfFop;

/**
 * This Class represents the top panel of the simulation's dashboard GUI 
 * 
 * it provides an overview of key statistics such as average speed, vehicle density,
 * congestion hot spots, and travel time distribution.
 */

public class DashboardTopPanel {
    

    private final SimulationViewModel viewModel;
    private final HBox root;
    private Label averageSpeedLabel;
    private Label vehicleDensityLabel;
    private Label congestionHotSpotsLabel;
    private Label fastestVehiclesLabel;
    private Label vehicleColorStatsLabel;



    /**
     * Constructor for top dashboard panel that shows statistics of the running simulation.
     * 
     *
     * @param viewModel The view model that handles simulation logic.
     */
    public DashboardTopPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);
        build(); }




    private void build() {
        // Set styles and padding for the root HBox
        root.getStyleClass().add("dashboard-background");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);


        // average speed label
        Label averageSpeedTextLabel = new Label("Average Speed:");
        averageSpeedLabel = new Label("0 km/h");
        averageSpeedTextLabel.getStyleClass().add("dashboard_top_label");
        averageSpeedLabel.getStyleClass().add("dashboard_top_content");

        //Box for average speed
        VBox averageSpeedBox = new VBox(0);
        averageSpeedBox.getStyleClass().add("dashboard-panel");
        averageSpeedBox.setAlignment(Pos.CENTER);
        averageSpeedBox.setPadding(new Insets(10, 10, 10, 40));
        averageSpeedBox.getChildren().addAll(averageSpeedTextLabel, averageSpeedLabel);
        HBox.setHgrow(averageSpeedBox, Priority.ALWAYS);
    

        // street vehicle density label
        Label vehicleDensityTextLabel = new Label("Vehicle Density:");
        vehicleDensityLabel = new Label("0 vehicles/edge"); 
        vehicleDensityTextLabel.getStyleClass().add("dashboard_top_label");
        vehicleDensityLabel.getStyleClass().add("dashboard_top_content");

        //Box for vehicle density
        VBox vehicleDensityBox = new VBox(0);  
        vehicleDensityBox.getStyleClass().add("dashboard-panel");
        vehicleDensityBox.setAlignment(Pos.CENTER);
        vehicleDensityBox.setPadding(new Insets(10, 40, 10, 40));
        vehicleDensityBox.getChildren().addAll(vehicleDensityTextLabel, vehicleDensityLabel);
        HBox.setHgrow(vehicleDensityBox, Priority.ALWAYS);

        
        // congestion hot spots label
        Label congestionHotSpotsTextLabel = new Label("Congestion Hot Spots:");
        congestionHotSpotsTextLabel.getStyleClass().add("dashboard_top_label");
        congestionHotSpotsLabel = new Label();
        congestionHotSpotsLabel.getStyleClass().add("dashboard_top_content");
        
        //Box for congestion hot spots
        VBox congestionHotSpotsBox = new VBox(0);
        congestionHotSpotsBox.getStyleClass().add("dashboard-panel");
        congestionHotSpotsBox.setAlignment(Pos.CENTER);
        congestionHotSpotsBox.setPadding(new Insets(10, 40, 10, 40));
        congestionHotSpotsBox.getChildren().addAll(congestionHotSpotsTextLabel, congestionHotSpotsLabel);
        HBox.setHgrow(congestionHotSpotsBox, Priority.ALWAYS);


        // 5 fastest vehicles label
        Label fastestVehiclesTextLabel = new Label("5 Fastest Vehicles:");
        fastestVehiclesTextLabel.getStyleClass().add("dashboard_top_label");
        fastestVehiclesLabel = new Label();
        fastestVehiclesLabel.getStyleClass().add("dashboard_top_content");

        //Box for 5 fastest vehicles
        VBox fastestVehiclesBox = new VBox(0);
        fastestVehiclesBox.getStyleClass().add("dashboard-panel");
        fastestVehiclesBox.setAlignment(Pos.CENTER);
        fastestVehiclesBox.setPadding(new Insets(10, 40, 10, 40));
        fastestVehiclesBox.getChildren().addAll(fastestVehiclesTextLabel, fastestVehiclesLabel);
        HBox.setHgrow(fastestVehiclesBox, Priority.ALWAYS);


        // Vehicle Color Statistics label
        Label vehicleColorStatsTextLabel = new Label("🎨 Vehicles by Color:");
        vehicleColorStatsTextLabel.getStyleClass().add("dashboard_top_label");
        vehicleColorStatsLabel = new Label();
        vehicleColorStatsLabel.getStyleClass().add("dashboard_top_content");
        vehicleColorStatsLabel.setWrapText(true);

        //Box for vehicle color stats
        VBox vehicleColorStatsBox = new VBox(0);
        vehicleColorStatsBox.getStyleClass().add("dashboard-panel");
        vehicleColorStatsBox.setAlignment(Pos.CENTER);
        vehicleColorStatsBox.setPadding(new Insets(10, 40, 10, 40));
        vehicleColorStatsBox.getChildren().addAll(vehicleColorStatsTextLabel, vehicleColorStatsLabel);
        HBox.setHgrow(vehicleColorStatsBox, Priority.ALWAYS);


        //Travel time distribution label
        Label travelTimeDistributionTextLabel = new Label("Travel Time Distribution:");
        travelTimeDistributionTextLabel.getStyleClass().add("dashboard_top_label");
        Label averageTravelTimeLabel = new Label("Average Travel time:");
        Label maxTravelTimeLabel = new Label("Max Travel time:");
        Label minTravelTimeLabel = new Label("Min Travel time:");
        averageTravelTimeLabel.getStyleClass().add("dashboard_top_content");
        maxTravelTimeLabel.getStyleClass().add("dashboard_top_content");
        minTravelTimeLabel.getStyleClass().add("dashboard_top_content");

        //Box for travel time distribution
        VBox travelTimeDistributionBox = new VBox(0);
        travelTimeDistributionBox.getStyleClass().add("dashboard-panel");
        travelTimeDistributionBox.setAlignment(Pos.CENTER);
        travelTimeDistributionBox.setPadding(new Insets(10, 40, 10, 40));
        travelTimeDistributionBox.getChildren().addAll(travelTimeDistributionTextLabel, averageTravelTimeLabel, maxTravelTimeLabel, minTravelTimeLabel);
        HBox.setHgrow(travelTimeDistributionBox, Priority.ALWAYS);

        // Add all boxes to the root HBox
        root.getChildren().addAll(averageSpeedBox, vehicleDensityBox, congestionHotSpotsBox, fastestVehiclesBox, vehicleColorStatsBox, travelTimeDistributionBox);

        // Add context menus to export data from each box
        addExportContextMenu(averageSpeedBox, "Average Speed", () -> List.of(new String[][]{{"Average Speed", averageSpeedLabel.getText()}}));
        addExportContextMenu(vehicleDensityBox, "Vehicle Density", () -> List.of(new String[][]{{"Vehicle Density", vehicleDensityLabel.getText()}}));
        addExportContextMenu(congestionHotSpotsBox, "Congestion Hot Spots", () -> parseMultiLine(congestionHotSpotsLabel.getText()));
        addExportContextMenu(fastestVehiclesBox, "Fastest Vehicles", () -> parseMultiLine(fastestVehiclesLabel.getText()));
        addExportContextMenu(vehicleColorStatsBox, "Vehicle Color Statistics", () -> parseMultiLine(vehicleColorStatsLabel.getText()));
        addExportContextMenu(travelTimeDistributionBox, "Travel Time Distribution", () -> {
            ArrayList<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"Average Travel Time", averageTravelTimeLabel.getText()});
            rows.add(new String[]{"Max Travel Time", maxTravelTimeLabel.getText()});
            rows.add(new String[]{"Min Travel Time", minTravelTimeLabel.getText()});
            return rows;
        });
        // end of build()
    }

    private interface RowsProvider { java.util.List<String[]> get(); }

    private java.util.List<String[]> parseMultiLine(String text) {
        java.util.List<String[]> rows = new ArrayList<>();
        if (text == null || text.isBlank()) return rows;
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String[] parts = line.split(":\\s*", 2);
            if (parts.length == 2) rows.add(new String[]{parts[0].trim(), parts[1].trim()});
            else rows.add(new String[]{line.trim(), ""});
        }
        return rows;
    }

    private void addExportContextMenu(javafx.scene.Node node, String title, RowsProvider rowsProvider) {
        ContextMenu menu = new ContextMenu();
        MenuItem csvItem = new MenuItem("Export as CSV");
        MenuItem pdfItem = new MenuItem("Export as PDF");

        csvItem.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save CSV - " + title);
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
            java.io.File file = chooser.showSaveDialog(root.getScene().getWindow());
            if (file != null) {
                try {
                    java.util.List<String[]> rows = rowsProvider.get();
                    if (rows == null || rows.isEmpty()) return;

                    int cols = rows.get(0).length;
                    String[] header;
                    if (cols == 2) {
                        header = new String[]{"Field", "Value"};
                    } else {
                        header = new String[cols];
                        for (int i = 0; i < cols; i++) header[i] = "Col" + (i + 1);
                    }

                    java.util.List<String[]> full = new ArrayList<>();
                    full.add(header);
                    full.addAll(rows);

                    String[][] arr = new String[full.size()][];
                    full.toArray(arr);
                    new CsvExport().exportToCsv(arr, file.getAbsolutePath());
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        pdfItem.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save PDF - " + title);
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            java.io.File file = chooser.showSaveDialog(root.getScene().getWindow());
            if (file != null) {
                try {
                    StringBuilder md = new StringBuilder();
                    md.append("# ").append(title).append("\n\n");
                    for (String[] r : rowsProvider.get()) {
                        md.append("- **").append(r[0]).append("**: ").append(r.length>1? r[1] : "").append("\n");
                    }
                    new MarkdownToPdfFop().generatePdf(md.toString(), Path.of(file.getAbsolutePath()));
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        });

        menu.getItems().addAll(csvItem, pdfItem);
        node.setOnContextMenuRequested(e -> menu.show(node, e.getScreenX(), e.getScreenY()));
    }


    public void updateStatistics(double avgSpeed, double vehicleDensity, Map<String, Integer> congestionHotSpots, Map<String, Double> fastestVehicles, Map<sim.manager.StatisticsManager.ColorFilter, Integer> colorCounts) {
        // Update average speed
        averageSpeedLabel.setText(String.format("%.2f km/h", avgSpeed*3.6));
        // Update vehicle density
        vehicleDensityLabel.setText(String.format("%.2f vehicles/edge", vehicleDensity));
        // Update congestion hot spots (Top 3);
        List<Map.Entry<String, Integer>> top3 = congestionHotSpots.entrySet().stream()
            .sorted((e1, e2) -> Integer.compare(e2.getValue(), e1.getValue()))
            .limit(3)
            .toList();

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            if (i < top3.size()) {
                Map.Entry<String, Integer> entry = top3.get(i);
                sb.append(entry.getKey()).append(": ").append(entry.getValue());
            } else {
            }
            if (i < 2) sb.append("\n");
        }
        congestionHotSpotsLabel.setText(sb.toString());

        // Update fastest vehicles (Top 5)
        List<Map.Entry<String, Double>> top5Fastest = fastestVehicles.entrySet().stream()
            .sorted((e1, e2) -> Double.compare(e2.getValue(), e1.getValue()))
            .limit(5)
            .toList();

        StringBuilder fastestSb = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            if (i < top5Fastest.size()) {
                Map.Entry<String, Double> entry = top5Fastest.get(i);
                fastestSb.append(entry.getKey()).append(": ").append(String.format("%.2f km/h", entry.getValue()*3.6));
            } else {
            }
            if (i < 4) fastestSb.append("\n");
        }
        fastestVehiclesLabel.setText(fastestSb.toString());
        
        // Update vehicle color statistics
        if (colorCounts != null && vehicleColorStatsLabel != null) {
            StringBuilder colorSb = new StringBuilder();
            colorSb.append("🔵 Blue: ").append(colorCounts.getOrDefault(sim.manager.StatisticsManager.ColorFilter.BLUE, 0)).append("\n");
            colorSb.append("🔴 Red: ").append(colorCounts.getOrDefault(sim.manager.StatisticsManager.ColorFilter.RED, 0)).append("\n");
            colorSb.append("🟢 Green: ").append(colorCounts.getOrDefault(sim.manager.StatisticsManager.ColorFilter.GREEN, 0)).append("\n");
            colorSb.append("🟡 Yellow: ").append(colorCounts.getOrDefault(sim.manager.StatisticsManager.ColorFilter.YELLOW, 0)).append("\n");
            colorSb.append("🟠 Orange: ").append(colorCounts.getOrDefault(sim.manager.StatisticsManager.ColorFilter.ORANGE, 0));
            vehicleColorStatsLabel.setText(colorSb.toString());
        }
    }





    /**
     * Returns the root HBox containing the top panel components.
     * 
     * @return The root HBox.
     */
    public HBox getRoot() {
        return root;
    }

}
