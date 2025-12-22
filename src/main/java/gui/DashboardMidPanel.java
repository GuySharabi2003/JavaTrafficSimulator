package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.HBox;

/**
 *  This Class represents the middle panel of the simulation's dashboard GUI
 * 
 * 
 * 
 * 
 */


public class DashboardMidPanel {

    private final SimulationViewModel viewModel;
    private final HBox root;
    private final NumberAxis xTimeAxis = new NumberAxis(); // X-Axis for Time
    private final NumberAxis ySpeedAxis = new NumberAxis(); // Y-Axis for Avg Speed
    private final XYChart.Series<Number, Number> avgSpeedSeries = new XYChart.Series<>(); // Series of Avg speed Data
    private final LineChart<Number, Number> avgSpeedLineChart = new LineChart<>(new NumberAxis(), new NumberAxis()); // Graph for Avg Speed
    private final int maxDataPoints = 50; // Maximum data points to display on the chart at once

    /**
     * Creates a new middle dashboard panel that shows statistics of the running simulation.
     * 
     *
     * @param viewModel The view model that handles simulation logic.
     */
    public DashboardMidPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);
        build(); }

    private void build() {
        // Set styles and padding for the root HBox
        root.getStyleClass().add("control_bar");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);


        // Setup Line Chart for Average Speed Over Time
        setupLineChart();
        root.getChildren().add(avgSpeedLineChart);

    }

    /**
     * Sets up the line chart for average speed over time.
     * 
     * Adds axis labels, names the data series and adds graph title
     * 
     * connects the series to the line chart
     */
    public void setupLineChart() {

        // Axes
        xTimeAxis.setLabel("Time (s)");
        ySpeedAxis.setLabel("Average Speed (km/h)");

        //Series
        avgSpeedSeries.setName("Average Speed");

        // Create the Line Chart
        avgSpeedLineChart.setTitle("Average Speed Over Time");

        avgSpeedLineChart.getData().add(avgSpeedSeries);

    }

    /**
     * Update the line chart with new data points for average speed over time.
     *
     * @param time     Current simulation time in seconds.
     * @param avgSpeed Current average speed of vehicles in km/h.
     */
    public void updateLineChartData(double time, double avgSpeed ) {

        avgSpeedSeries.getData().add(new XYChart.Data<>(time, avgSpeed)); // Add new Avg speed

        if (avgSpeedSeries.getData().size() > maxDataPoints) { // remove oldest data point to keep the chart clean
            avgSpeedSeries.getData().remove(0);
        }
        
    }


}
