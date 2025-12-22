package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class DashboardTopPanel {
    

    private final SimulationViewModel viewModel;
    private final HBox root;
 

    /**
     * Creates a new top dashboard panel that shows statistics of the running simulation.
     * 
     *
     * @param viewModel The view model that handles simulation logic.
     */
    public TopDashboardPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);
        build(); }




    private void build() {
        // Set styles and padding for the root HBox
        root.getStyleClass().add("control_bar");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);


        // average speed label
        Label averageSpeedTextLabel = new Label("Average Speed:");
        Label averageSpeedLabel = new Label("0 km/h");
        averageSpeedTextLabel.getStyleClass().add("dashboard_label");
        averageSpeedLabel.getStyleClass().add("dashboard_label");
        //Box for average speed
        VBox averageSpeedBox = new VBox(0);
        averageSpeedBox.getStyleClass().add("status_box");
        averageSpeedBox.setMinWidth(150);
        averageSpeedBox.setMaxWidth(150);
        averageSpeedBox.setMinHeight(150);
        averageSpeedBox.setMaxHeight(150);
        averageSpeedBox.setAlignment(Pos.CENTER);
        averageSpeedBox.setPadding(new Insets(10, 40, 10, 40));
        averageSpeedBox.getChildren().addAll(averageSpeedTextLabel, averageSpeedLabel);
    
        // street vehicle density label
        Label vehicleDensityTextLabel = new Label("Vehicle Density:");
        Label vehicleDensityLabel = new Label("0 vehicles/km");
        vehicleDensityTextLabel.getStyleClass().add("dashboard_label");
        vehicleDensityLabel.getStyleClass().add("dashboard_label");
        //Box for vehicle density
        VBox vehicleDensityBox = new VBox(0);  
        vehicleDensityBox.getStyleClass().add("status_box");
        vehicleDensityBox.setMinWidth(150);
        vehicleDensityBox.setMaxWidth(150);
        vehicleDensityBox.setMinHeight(150);
        vehicleDensityBox.setMaxHeight(150);
        vehicleDensityBox.setAlignment(Pos.CENTER);
        vehicleDensityBox.setPadding(new Insets(10, 40, 10, 40));
        vehicleDensityBox.getChildren().addAll(vehicleDensityTextLabel, vehicleDensityLabel);

        // congestion hot spots label
        Label congestionHotSpotsTextLabel = new Label("Congestion Hot Spots:");
        congestionHotSpotsTextLabel.getStyleClass().add("dashboard_label");
        Label congestionHotSpotsLabel_1 = new Label("---------------");
        Label congestionHotSpotsLabel_2 = new Label("---------------");
        Label congestionHotSpotsLabel_3 = new Label("---------------");
        congestionHotSpotsLabel_1.getStyleClass().add("dashboard_label");
        congestionHotSpotsLabel_2.getStyleClass().add("dashboard_label");
        congestionHotSpotsLabel_3.getStyleClass().add("dashboard_label");
        //Box for congestion hot spots
        VBox congestionHotSpotsBox = new VBox(0);
        congestionHotSpotsBox.getStyleClass().add("status_box");
        congestionHotSpotsBox.setMinWidth(150);
        congestionHotSpotsBox.setMaxWidth(150);
        congestionHotSpotsBox.setMinHeight(150);
        congestionHotSpotsBox.setMaxHeight(150);
        congestionHotSpotsBox.setAlignment(Pos.CENTER);
        congestionHotSpotsBox.setPadding(new Insets(10, 40, 10, 40));
        congestionHotSpotsBox.getChildren().addAll(congestionHotSpotsTextLabel, congestionHotSpotsLabel_1, congestionHotSpotsLabel_2, congestionHotSpotsLabel_3);

        //Travel time distribution label
        Label travelTimeDistributionTextLabel = new Label("Travel Time Distribution:");
        travelTimeDistributionTextLabel.getStyleClass().add("dashboard_label");
        Label averageTravelTimeLabel = new Label("Average Travel time:");
        Label maxTravelTimeLabel = new Label("Max Travel time:");
        Label minTravelTimeLabel = new Label("Min Travel time:");
        averageTravelTimeLabel.getStyleClass().add("dashboard_label");
        maxTravelTimeLabel.getStyleClass().add("dashboard_label");
        minTravelTimeLabel.getStyleClass().add("dashboard_label");
        //Box for travel time distribution
        VBox travelTimeDistributionBox = new VBox(0);
        travelTimeDistributionBox.getStyleClass().add("status_box");
        travelTimeDistributionBox.setMinWidth(150);
        travelTimeDistributionBox.setMaxWidth(150);
        travelTimeDistributionBox.setMinHeight(150);
        travelTimeDistributionBox.setMaxHeight(150);
        travelTimeDistributionBox.setAlignment(Pos.CENTER);
        travelTimeDistributionBox.setPadding(new Insets(10, 40, 10, 40));
        travelTimeDistributionBox.getChildren().addAll(travelTimeDistributionTextLabel, averageTravelTimeLabel, maxTravelTimeLabel, minTravelTimeLabel);

        // Add all boxes to the root HBox
        root.getChildren().addAll(averageSpeedBox, vehicleDensityBox, congestionHotSpotsBox, travelTimeDistributionBox);
    
    }



}
