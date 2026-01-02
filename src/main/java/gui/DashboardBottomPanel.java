package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.chart.XYChart.Series;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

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

    public DashboardBottomPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);
        build();
    }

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


        // Add both chart boxes to the root HBox
        root.getChildren().addAll(emissionsChartBox1, emissionsChartBox2);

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
