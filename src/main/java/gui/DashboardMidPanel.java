package gui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.HBox;

/**
 *  This Class represents the middle panel of the simulation's dashboard GUI
 * 
 * it provides a dynamic line chart displaying the average speed of vehicles over time.
 * 
 * 
 */


public class DashboardMidPanel {

    private final SimulationViewModel viewModel;
    private final HBox root;

    private final NumberAxis xTimeAxis = new NumberAxis(); // X-Axis for Time
    private final NumberAxis ySpeedAxis = new NumberAxis(); // Y-Axis for Avg Speed
    private final XYChart.Series<Number, Number> avgSpeedSeries = new XYChart.Series<>(); // Series of Avg speed Data
    private final LineChart<Number, Number> avgSpeedLineChart = new LineChart<>(xTimeAxis, ySpeedAxis); // Graph for Avg Speed
    private final int maxDataPoints = 50; // Maximum data points to display on the chart at once

    private final BarChart<String, Number> travelTimeBarChart = new BarChart<>(new CategoryAxis(), new NumberAxis()); // Bar Chart for Travel Time Distribution


    private final PieChart vehicleTypePieChart = new PieChart(); // Pie Chart for Vehicle Color Distribution
    private final ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();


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
        HBox lineChartBox = new HBox(avgSpeedLineChart);
        lineChartBox.setAlignment(Pos.CENTER);
        lineChartBox.getStyleClass().add("graph");
        root.getChildren().add(lineChartBox);

        // Setup Pie Chart for Vehicle Color Distribution
        setupPieChart();
        HBox pieChartBox = new HBox(vehicleTypePieChart);
        pieChartBox.setAlignment(Pos.CENTER);
        pieChartBox.getStyleClass().add("graph");
        root.getChildren().add(pieChartBox);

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
        xTimeAxis.getStyleClass().add("line_chart");
        ySpeedAxis.setLabel("Average Speed (km/h)");
        ySpeedAxis.getStyleClass().add("line_chart");

        //Series
        avgSpeedSeries.setName("Average Speed");

        // Create the Line Chart
        avgSpeedLineChart.setTitle("Average Speed Over Time");
        avgSpeedLineChart.getData().add(avgSpeedSeries);
        avgSpeedLineChart.getStyleClass().add("line_chart");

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


    public void setupPieChart() {
        vehicleTypePieChart.setTitle("Vehicle Color Distribution");
        pieChartData.addAll(
            new PieChart.Data("Cars", 0),
            new PieChart.Data("Buses", 0),
            new PieChart.Data("Trucks", 0),
            new PieChart.Data("Taxis", 0),
            new PieChart.Data("Emergency Vehicles", 0)

        );
        vehicleTypePieChart.setData(pieChartData);
        vehicleTypePieChart.getStyleClass().add("line_chart");
    }

    public void updatePieChartData(int carCount, int busCount, int truckCount, int taxiCount, int emergencyCount) {
        //update pie chart data based on simulation state
        pieChartData.get(0).setPieValue(carCount);
        pieChartData.get(1).setPieValue(busCount);
        pieChartData.get(2).setPieValue(truckCount);
        pieChartData.get(3).setPieValue(taxiCount);
        pieChartData.get(4).setPieValue(emergencyCount);


    }

    public HBox getRoot() {
        return root;
    }
}
