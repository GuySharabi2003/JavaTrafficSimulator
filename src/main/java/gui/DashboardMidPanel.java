package gui;

import java.util.LinkedList;
import java.util.Queue;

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
import javafx.scene.layout.Priority;

/**
 * This Class represents the middle panel of the simulation's dashboard GUI
 * 
 * it provides a dynamic line chart displaying the average speed of vehicles
 * over time.
 * 
 * 
 */

public class DashboardMidPanel {

    private final SimulationViewModel viewModel;
    private final HBox root;

    private final NumberAxis xTimeAxis = new NumberAxis(); // X-Axis for Time
    private final NumberAxis ySpeedAxis = new NumberAxis(); // Y-Axis for Avg Speed
    private final XYChart.Series<Number, Number> avgSpeedSeries = new XYChart.Series<>(); // Series of Avg speed Data
    private final LineChart<Number, Number> avgSpeedLineChart = new LineChart<>(xTimeAxis, ySpeedAxis); // Graph for Avg
                                                                                                        // Speed

    private final XYChart.Series<String, Number> travelTimeSeries = new XYChart.Series<>(); // Series for Travel Time
                                                                                            // Data
    private final CategoryAxis xTravelTimeAxis = new CategoryAxis(); // X-Axis for Travel Time
    private final NumberAxis yTravelTimeAxis = new NumberAxis(); // Y-Axis for
    private final BarChart<String, Number> travelTimeHistogram = new BarChart<>(xTravelTimeAxis, yTravelTimeAxis); // Bar
                                                                                                                   // Chart
                                                                                                                   // for
                                                                                                                   // Travel
                                                                                                                   // Time
                                                                                                                   // Distribution
    private final Queue<Double> travelTimesQueue = new LinkedList<>(); // Queue to store recent travel times

    private final PieChart vehicleTypePieChart = new PieChart(); // Pie Chart for Vehicle Color Distribution
    private final ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();

    /**
     * Constructor for the middle dashboard panel that shows statistics of the
     * running simulation.
     * Adds charts to the panel
     * 
     * @param viewModel The view model that handles simulation logic.
     */
    public DashboardMidPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(10);
        build();
    }

    /**
     * Builds the middle dashboard UI and initializes charts.
     */
    private void build() {
        // Set styles and padding for the root HBox
        root.getStyleClass().add("dashboard-background");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);
        this.root.setMaxHeight(Double.MAX_VALUE);

        // Setup Line Chart for Average Speed Over Time
        setupLineChart();
        HBox lineChartBox = new HBox(avgSpeedLineChart);
        HBox.setHgrow(lineChartBox, Priority.ALWAYS);
        lineChartBox.setMaxWidth(Double.MAX_VALUE);
        lineChartBox.setMaxHeight(Double.MAX_VALUE);
        avgSpeedLineChart.setMaxWidth(Double.MAX_VALUE);
        avgSpeedLineChart.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(avgSpeedLineChart, Priority.ALWAYS);
        lineChartBox.setAlignment(Pos.CENTER);
        lineChartBox.getStyleClass().add("dashboard-panel");
        root.getChildren().add(lineChartBox);

        // Setup Pie Chart for Vehicle Color Distribution
        setupPieChart();
        HBox pieChartBox = new HBox(vehicleTypePieChart);
        HBox.setHgrow(pieChartBox, Priority.ALWAYS);
        pieChartBox.setMaxWidth(Double.MAX_VALUE);
        pieChartBox.setMaxHeight(Double.MAX_VALUE);
        vehicleTypePieChart.setMaxWidth(Double.MAX_VALUE);
        vehicleTypePieChart.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(vehicleTypePieChart, Priority.ALWAYS);
        pieChartBox.setAlignment(Pos.CENTER);
        pieChartBox.getStyleClass().add("dashboard-panel");
        root.getChildren().add(pieChartBox);

        // Setup Bar Chart for Travel Time Distribution
        setupBarChart();
        HBox barChartBox = new HBox(travelTimeHistogram);
        HBox.setHgrow(barChartBox, Priority.ALWAYS);
        barChartBox.setMaxWidth(Double.MAX_VALUE);
        barChartBox.setMaxHeight(Double.MAX_VALUE);
        travelTimeHistogram.setMaxWidth(Double.MAX_VALUE);
        travelTimeHistogram.setMaxHeight(Double.MAX_VALUE);
        HBox.setHgrow(travelTimeHistogram, Priority.ALWAYS);
        barChartBox.setAlignment(Pos.CENTER);
        barChartBox.getStyleClass().add("dashboard-panel");
        root.getChildren().add(barChartBox);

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
        xTimeAxis.setAutoRanging(false);
        xTimeAxis.setLowerBound(0);
        xTimeAxis.setUpperBound(100);
        xTimeAxis.setTickUnit(10);
        xTimeAxis.setAnimated(false);
        xTimeAxis.getStyleClass().add("chart");

        ySpeedAxis.setLabel("Average Speed (km/h)");
        ySpeedAxis.setAutoRanging(true);
        ySpeedAxis.setAnimated(false);
        ySpeedAxis.getStyleClass().add("chart");

        // Series
        avgSpeedSeries.setName("Average Speed");

        // Create the Line Chart
        avgSpeedLineChart.setTitle("Average Speed Over Time");
        avgSpeedLineChart.getData().add(avgSpeedSeries);
        avgSpeedLineChart.setCreateSymbols(false);
        avgSpeedLineChart.setAnimated(true);
        avgSpeedLineChart.getStyleClass().addAll("chart", "speed-line-chart");

    }

    /**
     * Update the line chart with new data points for average speed over time.
     * run at each simulation tick.
     *
     * @param time     Current simulation time in seconds. (currently in ticks)
     * @param avgSpeed Current average speed of vehicles in km/h.
     */
    public void updateLineChartData(double time, double avgSpeed) {

        avgSpeedSeries.getData().add(new XYChart.Data<>(time, avgSpeed)); // Add new Avg speed

        if (time > 100) { // remove oldest data point to keep the chart clean
            avgSpeedSeries.getData().remove(0);
            xTimeAxis.setLowerBound(Math.max(0, time - 100));
            xTimeAxis.setUpperBound(time);
        }

    }

    /**
     * Sets up the pie chart for vehicle type distribution.
     * Adds data categories for vehicle types and connects data to the pie chart
     */
    public void setupPieChart() {

        // Pie Chart Data
        vehicleTypePieChart.setTitle("Vehicle Type Distribution");
        PieChart.Data carsData = new PieChart.Data("Cars", 0);
        PieChart.Data busesData = new PieChart.Data("Buses", 0);
        PieChart.Data trucksData = new PieChart.Data("Trucks", 0);
        PieChart.Data taxisData = new PieChart.Data("Taxis", 0);
        PieChart.Data emergencyData = new PieChart.Data("Emergency Vehicles", 0);

        // Add data to Pie Chart
        pieChartData.addAll(
                carsData,
                busesData,
                trucksData,
                taxisData,
                emergencyData);

        vehicleTypePieChart.setData(pieChartData);
        vehicleTypePieChart.getStyleClass().add("chart");

    }

    /**
     * Update the pie chart with current data for vehicle type distribution
     * run at each simulation tick
     *
     * @param carCount       Number of cars in the simulation.
     * @param busCount       Number of buses in the simulation.
     * @param truckCount     Number of trucks in the simulation.
     * @param taxiCount      Number of taxis in the simulation.
     * @param emergencyCount Number of emergency vehicles in the simulation.
     */
    public void updatePieChartData(int carCount, int busCount, int truckCount, int taxiCount, int emergencyCount) {
        // update pie chart data based on simulation state
        pieChartData.get(0).setPieValue(carCount);
        pieChartData.get(1).setPieValue(busCount);
        pieChartData.get(2).setPieValue(truckCount);
        pieChartData.get(3).setPieValue(taxiCount);
        pieChartData.get(4).setPieValue(emergencyCount);

    }

    /**
     * Sets up the bar chart for travel time distribution.
     * 
     * Adds axis labels, names the data series and adds graph title
     * 
     * connects the series to the bar chart
     */
    public void setupBarChart() {
        // Axes
        xTravelTimeAxis.setLabel("Travel Time (s)");
        xTravelTimeAxis.setAnimated(false);
        xTravelTimeAxis.getStyleClass().add("chart");

        yTravelTimeAxis.setLabel("Number of Vehicles");
        yTravelTimeAxis.setAnimated(false);
        yTravelTimeAxis.getStyleClass().add("chart");

        // Series
        travelTimeSeries.setName("Travel Time Distribution");

        travelTimeSeries.getData().add(new XYChart.Data<>("0-50", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("51-100", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("101-150", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("151-200", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("201-250", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("251-300", 0));
        travelTimeSeries.getData().add(new XYChart.Data<>("301+", 0));

        // Create the Bar Chart
        travelTimeHistogram.setTitle("Travel Time Distribution (Last 300 routes)");
        travelTimeHistogram.getData().add(travelTimeSeries);
        travelTimeHistogram.getStyleClass().addAll("chart", "travel-time-bar-chart");
        travelTimeHistogram.setAnimated(true);
    }

    /**
     * Update the bar chart with new data points for travel time distribution.
     * run at each simulation tick.
     *
     * @param travelTime Travel time of the last completed route in seconds.
     */
    public void updateBarChartData(double travelTime) {

        // Add new travel time to the queue
        travelTimesQueue.add(travelTime);

        // Update based on new route travel time
        if (travelTime <= 50) {
            travelTimeSeries.getData().get(0).setYValue((Integer) travelTimeSeries.getData().get(0).getYValue() + 1);
        } else if (travelTime <= 100) {
            travelTimeSeries.getData().get(1).setYValue((Integer) travelTimeSeries.getData().get(1).getYValue() + 1);
        } else if (travelTime <= 150) {
            travelTimeSeries.getData().get(2).setYValue((Integer) travelTimeSeries.getData().get(2).getYValue() + 1);
        } else if (travelTime <= 200) {
            travelTimeSeries.getData().get(3).setYValue((Integer) travelTimeSeries.getData().get(3).getYValue() + 1);
        } else if (travelTime <= 250) {
            travelTimeSeries.getData().get(4).setYValue((Integer) travelTimeSeries.getData().get(4).getYValue() + 1);
        } else if (travelTime <= 300) {
            travelTimeSeries.getData().get(5).setYValue((Integer) travelTimeSeries.getData().get(5).getYValue() + 1);
        } else if (travelTime > 350) {
            travelTimeSeries.getData().get(6).setYValue((Integer) travelTimeSeries.getData().get(6).getYValue() + 1);
        }

        if (travelTimesQueue.size() > 300) {
            // remove oldest data point to keep chart more recent
            double oldestTravelTime = travelTimesQueue.poll();

            if (oldestTravelTime <= 50) {
                travelTimeSeries.getData().get(0)
                        .setYValue((Integer) travelTimeSeries.getData().get(0).getYValue() - 1);
            } else if (oldestTravelTime <= 100) {
                travelTimeSeries.getData().get(1)
                        .setYValue((Integer) travelTimeSeries.getData().get(1).getYValue() - 1);
            } else if (oldestTravelTime <= 150) {
                travelTimeSeries.getData().get(2)
                        .setYValue((Integer) travelTimeSeries.getData().get(2).getYValue() - 1);
            } else if (oldestTravelTime <= 200) {
                travelTimeSeries.getData().get(3)
                        .setYValue((Integer) travelTimeSeries.getData().get(3).getYValue() - 1);
            } else if (oldestTravelTime <= 250) {
                travelTimeSeries.getData().get(4)
                        .setYValue((Integer) travelTimeSeries.getData().get(4).getYValue() - 1);
            } else if (oldestTravelTime <= 300) {
                travelTimeSeries.getData().get(5)
                        .setYValue((Integer) travelTimeSeries.getData().get(5).getYValue() - 1);
            } else {
                travelTimeSeries.getData().get(6)
                        .setYValue((Integer) travelTimeSeries.getData().get(6).getYValue() - 1);
            }
        }
    }

    /**
     * Returns the root HBox containing the mid panel components.
     * 
     * @return The root HBox.
     */
    public HBox getRoot() {
        return root;
    }
}
