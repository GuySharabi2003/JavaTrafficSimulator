package gui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.chart.XYChart.Series;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import sim.filter.VehicleFilter.ColorFilter;

public class DashboardBottomPanel {

    private final SimulationViewModel viewModel;
    private final HBox root;

    private final NumberAxis xCO2EmissionsAxis = new NumberAxis();
    private final NumberAxis yCO2EmissionsAxis = new NumberAxis();
    private final Series<Number, Number> co2EmissionsSeries = new Series<>();
    private final LineChart<Number, Number> co2EmissionsChart = new LineChart<>(xCO2EmissionsAxis, yCO2EmissionsAxis);

    private final NumberAxis xNoiseEmissionsAxis = new NumberAxis();
    private final NumberAxis yNoiseEmissionsAxis = new NumberAxis();
    private final Series<Number, Number> noiseEmissionsSeries = new Series<>();
    private final LineChart<Number, Number> noiseEmissionsChart = new LineChart<>(xNoiseEmissionsAxis, yNoiseEmissionsAxis);

    private final PieChart vehicleColorPieChart = new PieChart(); // Pie Chart for Vehicle Color Distribution
    private final ObservableList<PieChart.Data> colorPieChartData = FXCollections.observableArrayList();

    public DashboardBottomPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);
        build();
    }

    /**
     * Builds the dashboard bottom panel UI and initializes charts.
     */
    private void build() {
        // Set styles and padding for the root HBox
        root.getStyleClass().add("dashboard-background");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);

        // Set up CO2 emissions chart
        setupEmissionsChart("CO2", xCO2EmissionsAxis, yCO2EmissionsAxis, co2EmissionsSeries, co2EmissionsChart);
        HBox emissionsChartBox1 = new HBox(co2EmissionsChart);
        HBox.setHgrow(emissionsChartBox1, Priority.ALWAYS);
        emissionsChartBox1.setMaxWidth(Double.MAX_VALUE);
        emissionsChartBox1.setMaxHeight(Double.MAX_VALUE);
        co2EmissionsChart.setMaxWidth(Double.MAX_VALUE);
        co2EmissionsChart.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(co2EmissionsChart, Priority.ALWAYS);
        emissionsChartBox1.setAlignment(Pos.CENTER);
        emissionsChartBox1.getStyleClass().add("dashboard-panel");

        // Set up Noise emissions chart
        setupEmissionsChart("Noise", xNoiseEmissionsAxis, yNoiseEmissionsAxis, noiseEmissionsSeries,
                noiseEmissionsChart);
        HBox emissionsChartBox2 = new HBox(noiseEmissionsChart);
        HBox.setHgrow(emissionsChartBox2, Priority.ALWAYS);
        emissionsChartBox2.setMaxWidth(Double.MAX_VALUE);
        emissionsChartBox2.setMaxHeight(Double.MAX_VALUE);
        noiseEmissionsChart.setMaxWidth(Double.MAX_VALUE);
        noiseEmissionsChart.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(noiseEmissionsChart, Priority.ALWAYS);
        emissionsChartBox2.setAlignment(Pos.CENTER);
        emissionsChartBox2.getStyleClass().add("dashboard-panel");


        // Setup Pie Chart for Vehicle Color Distribution
        setupColorPieChart();
        HBox pieChartBox = new HBox(vehicleColorPieChart);
        HBox.setHgrow(pieChartBox, Priority.ALWAYS);
        pieChartBox.setMaxWidth(Double.MAX_VALUE);
        pieChartBox.setMaxHeight(Double.MAX_VALUE);
        vehicleColorPieChart.setMaxWidth(Double.MAX_VALUE);
        vehicleColorPieChart.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(vehicleColorPieChart, Priority.ALWAYS);
        pieChartBox.setAlignment(Pos.CENTER);
        pieChartBox.getStyleClass().add("dashboard-panel");


        // Add all chart boxes to the root HBox
        root.getChildren().addAll(emissionsChartBox1, pieChartBox, emissionsChartBox2);

    }

    /**
     * Sets up the line chart for emissions over time.
     * 
     * Adds axis labels, names the data series and adds graph title
     * 
     * connects the series to the line chart
     */
    public void setupEmissionsChart(String emissionType, NumberAxis xAxis, NumberAxis yAxis,
            Series<Number, Number> emissionsSeries, LineChart<Number, Number> emissionsChart) {

        //decide unit based on emission type
        String unit;
        if (emissionType.equals("CO2")) {
            unit = "(g)";
        } else if (emissionType.equals("Noise")) {
            unit = "(dB(A))";
        } else {
            unit = "Invalid Unit";}

        // Axes
        xAxis.setLabel("Time (s)");
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(0);
        xAxis.setUpperBound(100);
        xAxis.setTickUnit(10);
        xAxis.setAnimated(false);
        xAxis.getStyleClass().add("chart");
        yAxis.setLabel(emissionType + " Emissions " + unit);
        yAxis.setAutoRanging(true);
        yAxis.setAnimated(false);
        yAxis.getStyleClass().add("chart");

        //Series
        emissionsSeries.setName("Emissions");

        // Create the Line Chart
        emissionsChart.setTitle("Current " + emissionType + " Emissions Over Time ");
        emissionsChart.getData().add(emissionsSeries);
        emissionsChart.setCreateSymbols(false);
        emissionsChart.setAnimated(true);
        emissionsChart.getStyleClass().add("chart");
        
        // Add specific style class for emission type
        if (emissionType.equals("CO2")) {
            emissionsChart.getStyleClass().add("co2-line-chart");
        } else if (emissionType.equals("Noise")) {
            emissionsChart.getStyleClass().add("noise-line-chart");
        }

    }

    /**
     * Sets up the pie chart for vehicle color distribution.
     * Adds data categories for vehicle colors and connects data to the pie chart
     */
    public void setupColorPieChart() {
 
            // Pie Chart Data
            vehicleColorPieChart.setTitle("Vehicle Color Distribution");
            PieChart.Data blueData = new PieChart.Data("Blue", 0);
            PieChart.Data redData = new PieChart.Data("Red", 0);
            PieChart.Data greenData = new PieChart.Data("Green", 0);
            PieChart.Data yellowData = new PieChart.Data("Yellow", 0);
            PieChart.Data orangeData = new PieChart.Data("Orange", 0);


            // Add data to Pie Chart
            colorPieChartData.addAll(
                blueData,
                redData,
                greenData,
                yellowData,
                orangeData
            );

            vehicleColorPieChart.setData(colorPieChartData);
            vehicleColorPieChart.getStyleClass().add("chart");
            
            // Set actual colors for each slice
            javafx.application.Platform.runLater(() -> {
                applyColorsToPieChart();
            });
        

    }

    /**
     * Applies actual vehicle colors to the pie chart slices and legend
     */
    private void applyColorsToPieChart() {
        for (int i = 0; i < colorPieChartData.size(); i++) {
            PieChart.Data data = colorPieChartData.get(i);
            javafx.scene.Node node = data.getNode();
            
            String color = switch (i) {
                case 0 -> "#0000FF"; // Blue
                case 1 -> "#FF0000"; // Red
                case 2 -> "#00FF00"; // Green
                case 3 -> "#FFFF00"; // Yellow
                case 4 -> "#FF9900"; // Orange
                default -> "#808080"; // Gray fallback
            };
            
            // Apply color to pie slice
            if (node != null) {
                node.setStyle("-fx-pie-color: " + color + ";");
            }
        }
        
        // Apply colors to legend symbols
        javafx.application.Platform.runLater(() -> {
            for (javafx.scene.Node n : vehicleColorPieChart.lookupAll(".chart-legend-item")) {
                if (n instanceof javafx.scene.control.Label) {
                    javafx.scene.control.Label label = (javafx.scene.control.Label) n;
                    String text = label.getText();
                    String color = switch (text) {
                        case "Blue" -> "#0000FF";
                        case "Red" -> "#FF0000";
                        case "Green" -> "#00FF00";
                        case "Yellow" -> "#FFFF00";
                        case "Orange" -> "#FF9900";
                        default -> "#808080";
                    };
                    
                    // Find the legend symbol (usually a Region node)
                    if (label.getGraphic() != null && label.getGraphic() instanceof javafx.scene.layout.Region) {
                        javafx.scene.layout.Region symbol = (javafx.scene.layout.Region) label.getGraphic();
                        symbol.setStyle("-fx-background-color: " + color + ";");
                    }
                }
            }
        });
    }

    /**
     * Update the pie chart with current data for vehicle color distribution
     * run at each simulation tick
     *
     * @param colorCounts Map of color filters to counts
     */
    public void updateColorPieChart(java.util.Map<ColorFilter, Integer> colorCounts) {
        if (colorCounts == null) return;

        int blueCount = colorCounts.getOrDefault(ColorFilter.BLUE, 0);
        int redCount = colorCounts.getOrDefault(ColorFilter.RED, 0);
        int greenCount = colorCounts.getOrDefault(ColorFilter.GREEN, 0);
        int yellowCount = colorCounts.getOrDefault(ColorFilter.YELLOW, 0);
        int orangeCount = colorCounts.getOrDefault(ColorFilter.ORANGE, 0);

        // Update each slice with current counts
        colorPieChartData.get(0).setPieValue(blueCount);
        colorPieChartData.get(1).setPieValue(redCount);
        colorPieChartData.get(2).setPieValue(greenCount);
        colorPieChartData.get(3).setPieValue(yellowCount);
        colorPieChartData.get(4).setPieValue(orangeCount);
        
        // Reapply colors after data update
        applyColorsToPieChart();
    }
 
    /**
     * Appends a new emissions data point and keeps the chart window bounded.
     *
     * @param time simulation time in seconds
     * @param co2EmissionValue CO2 emission value
     * @param noiseEmissionValue noise emission value
     */
    public void updateEmissionsChart(double time, double co2EmissionValue, double noiseEmissionValue) {
        
        co2EmissionsSeries.getData().add(new XYChart.Data<>(time, co2EmissionValue)); // Add new emission data point
        noiseEmissionsSeries.getData().add(new XYChart.Data<>(time, noiseEmissionValue)); // Add new emission data point

        // Keep only the latest 100 data points for both emissions
        if (time > 100) { // remove oldest data point to keep the chart clean
            co2EmissionsSeries.getData().remove(0);
            noiseEmissionsSeries.getData().remove(0);

            xCO2EmissionsAxis.setLowerBound(Math.max(0, time - 100));
            xCO2EmissionsAxis.setUpperBound(time);
        
            xNoiseEmissionsAxis.setLowerBound(Math.max(0, time - 100));
            xNoiseEmissionsAxis.setUpperBound(time);
        }

    }

    /**
     * 
     * Returns the root HBox containing the bottom panel components.
     * 
     * @return The root HBox.
     */
    public HBox getRoot() {
        return root;
    }




}
