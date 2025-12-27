package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * This Class represents the top panel of the simulation's dashboard GUI 
 * 
 * it provides an overview of key statistics such as average speed, vehicle density,
 * congestion hot spots, and travel time distribution.
 */

public class DashboardTopPanel {
    

    private final SimulationViewModel viewModel;
    private final HBox root;
 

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
        root.getStyleClass().add("control_bar");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);


        // average speed label
        Label averageSpeedTextLabel = new Label("Average Speed:");
        Label averageSpeedLabel = new Label("0 km/h");
        averageSpeedTextLabel.getStyleClass().add("dashboard_top_label");
        averageSpeedLabel.getStyleClass().add("dashboard_top_label");
        //Box for average speed
        VBox averageSpeedBox = new VBox(0);
        averageSpeedBox.getStyleClass().add("dashboard_top_panel");
        averageSpeedBox.setMinWidth(100);
        averageSpeedBox.setMaxWidth(100);
        averageSpeedBox.setMinHeight(150);
        averageSpeedBox.setMaxHeight(150);
        averageSpeedBox.setAlignment(Pos.CENTER);
        averageSpeedBox.setPadding(new Insets(10, 10, 10, 40));
        averageSpeedBox.getChildren().addAll(averageSpeedTextLabel, averageSpeedLabel);
    
        // street vehicle density label
        Label vehicleDensityTextLabel = new Label("Vehicle Density:");
        Label vehicleDensityLabel = new Label("0 vehicles/km");
        vehicleDensityTextLabel.getStyleClass().add("dashboard_top_label");
        vehicleDensityLabel.getStyleClass().add("dashboard_top_label");
        //Box for vehicle density
        VBox vehicleDensityBox = new VBox(0);  
        vehicleDensityBox.getStyleClass().add("dashboard_top_panel");
        vehicleDensityBox.setMinWidth(100);
        vehicleDensityBox.setMaxWidth(100);
        vehicleDensityBox.setMinHeight(150);
        vehicleDensityBox.setMaxHeight(150);
        vehicleDensityBox.setAlignment(Pos.CENTER);
        vehicleDensityBox.setPadding(new Insets(10, 40, 10, 40));
        vehicleDensityBox.getChildren().addAll(vehicleDensityTextLabel, vehicleDensityLabel);

        // congestion hot spots label
        Label congestionHotSpotsTextLabel = new Label("Congestion Hot Spots:");
        congestionHotSpotsTextLabel.getStyleClass().add("dashboard_top_label");
        Label congestionHotSpotsLabel_1 = new Label("---------------");
        Label congestionHotSpotsLabel_2 = new Label("---------------");
        Label congestionHotSpotsLabel_3 = new Label("---------------");
        congestionHotSpotsLabel_1.getStyleClass().add("dashboard_top_label");
        congestionHotSpotsLabel_2.getStyleClass().add("dashboard_top_label");
        congestionHotSpotsLabel_3.getStyleClass().add("dashboard_top_label");
        //Box for congestion hot spots
        VBox congestionHotSpotsBox = new VBox(0);
        congestionHotSpotsBox.getStyleClass().add("dashboard_top_panel");
        congestionHotSpotsBox.setMinWidth(100);
        congestionHotSpotsBox.setMaxWidth(100);
        congestionHotSpotsBox.setMinHeight(150);
        congestionHotSpotsBox.setMaxHeight(150);
        congestionHotSpotsBox.setAlignment(Pos.CENTER);
        congestionHotSpotsBox.setPadding(new Insets(10, 40, 10, 40));
        congestionHotSpotsBox.getChildren().addAll(congestionHotSpotsTextLabel, congestionHotSpotsLabel_1, congestionHotSpotsLabel_2, congestionHotSpotsLabel_3);

        //Travel time distribution label
        Label travelTimeDistributionTextLabel = new Label("Travel Time Distribution:");
        travelTimeDistributionTextLabel.getStyleClass().add("dashboard_top_label");
        Label averageTravelTimeLabel = new Label("Average Travel time:");
        Label maxTravelTimeLabel = new Label("Max Travel time:");
        Label minTravelTimeLabel = new Label("Min Travel time:");
        averageTravelTimeLabel.getStyleClass().add("dashboard_top_label");
        maxTravelTimeLabel.getStyleClass().add("dashboard_top_label");
        minTravelTimeLabel.getStyleClass().add("dashboard_top_label");
        //Box for travel time distribution
        VBox travelTimeDistributionBox = new VBox(0);
        travelTimeDistributionBox.getStyleClass().add("dashboard_top_panel");
        travelTimeDistributionBox.setMinWidth(100);
        travelTimeDistributionBox.setMaxWidth(100);
        travelTimeDistributionBox.setMinHeight(150);
        travelTimeDistributionBox.setMaxHeight(150);
        travelTimeDistributionBox.setAlignment(Pos.CENTER);
        travelTimeDistributionBox.setPadding(new Insets(10, 40, 10, 40));
        travelTimeDistributionBox.getChildren().addAll(travelTimeDistributionTextLabel, averageTravelTimeLabel, maxTravelTimeLabel, minTravelTimeLabel);

        // Add all boxes to the root HBox
        root.getChildren().addAll(averageSpeedBox, vehicleDensityBox, congestionHotSpotsBox, travelTimeDistributionBox);
    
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
