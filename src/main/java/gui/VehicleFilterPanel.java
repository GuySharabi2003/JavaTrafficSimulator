package gui;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.sumo.libtraci.TraCIColor;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import sim.model.SimVehicle;

/**
 * Filter panel for filtering vehicles by various criteria.
 * Allows filtering by color, speed, vehicle type, and other attributes.
 */
public class VehicleFilterPanel {

    private final VBox root;
    private final SimulationViewModel viewModel;
    private final SimulationPanel simulationPanel;

    // Filter controls
    private final CheckBox redCheckBox = new CheckBox("🔴 Red");
    private final CheckBox yellowCheckBox = new CheckBox("🟡 Yellow");
    private final CheckBox greenCheckBox = new CheckBox("🟢 Green");
    private final CheckBox blueCheckBox = new CheckBox("🔵 Blue");
    private final CheckBox orangeCheckBox = new CheckBox("🟠 Orange");
    private final CheckBox otherColorCheckBox = new CheckBox("⚪ Other");

    private final CheckBox busCheckBox = new CheckBox("🚌 Bus");
    private final CheckBox truckCheckBox = new CheckBox("🚚 Truck");
    private final CheckBox carCheckBox = new CheckBox("🚗 Car");
    private final CheckBox emergencyCheckBox = new CheckBox("🚨 Emergency");
    private final CheckBox taxiCheckBox = new CheckBox("🚕 Taxi");

    private final Slider minSpeedSlider = new Slider(0, 50, 0);
    private final Slider maxSpeedSlider = new Slider(0, 50, 50);
    private final Label speedRangeLabel = new Label("Speed: 0.0 - 50.0 m/s");

    // Filter state
    private boolean filterActive = false;
    private List<SimVehicle> filteredVehicles = new ArrayList<>();

    /**
     * Creates a new vehicle filter panel.
     *
     * @param viewModel The simulation view model.
     * @param simulationPanel The simulation panel to update on filter changes.
     */
    public VehicleFilterPanel(SimulationViewModel viewModel, SimulationPanel simulationPanel) {
        this.viewModel = viewModel;
        this.simulationPanel = simulationPanel;
        this.root = new VBox(10);
        this.root.getStyleClass().add("filter_panel");
        this.root.setPadding(new Insets(12));

        buildFilterUI();
        setupListeners();
    }

    /**
     * Builds the filter UI with all controls.
     */
    private void buildFilterUI() {
        // Title
        Label titleLabel = new Label("🔍 Vehicle Filter");
        titleLabel.getStyleClass().add("filter_title");

        // Color filter section
        Label colorLabel = new Label("Filter by Color:");
        colorLabel.getStyleClass().add("filter_section_title");

        VBox colorBox = new VBox(5);
        colorBox.setPadding(new Insets(5, 0, 5, 0));

        // Set checkbox styles based on color
        setupColorCheckBox(redCheckBox, "#FF0000");
        setupColorCheckBox(yellowCheckBox, "#FFFF00");
        setupColorCheckBox(greenCheckBox, "#00AA00");
        setupColorCheckBox(blueCheckBox, "#0000FF");
        setupColorCheckBox(orangeCheckBox, "#FF8800");
        setupColorCheckBox(otherColorCheckBox, "#CCCCCC");

        colorBox.getChildren().addAll(
                redCheckBox, yellowCheckBox, greenCheckBox,
                blueCheckBox, orangeCheckBox, otherColorCheckBox
        );

        // Vehicle type filter section
        Label typeLabel = new Label("Filter by Vehicle Type:");
        typeLabel.getStyleClass().add("filter_section_title");

        VBox typeBox = new VBox(5);
        typeBox.setPadding(new Insets(5, 0, 5, 0));
        typeBox.getChildren().addAll(
                busCheckBox, truckCheckBox, carCheckBox,
                emergencyCheckBox, taxiCheckBox
        );

        // Speed filter section
        Label speedLabel = new Label("Filter by Speed (m/s):");
        speedLabel.getStyleClass().add("filter_section_title");

        VBox speedBox = new VBox(8);
        speedBox.setPadding(new Insets(5, 0, 5, 0));

        minSpeedSlider.setShowTickLabels(true);
        minSpeedSlider.setShowTickMarks(true);
        minSpeedSlider.setMajorTickUnit(10);
        minSpeedSlider.setBlockIncrement(1);
        minSpeedSlider.setStyle("-fx-font-size: 10;");

        maxSpeedSlider.setShowTickLabels(true);
        maxSpeedSlider.setShowTickMarks(true);
        maxSpeedSlider.setMajorTickUnit(10);
        maxSpeedSlider.setBlockIncrement(1);
        maxSpeedSlider.setStyle("-fx-font-size: 10;");

        Label minSpeedLabel = new Label("Min Speed:");
        Label maxSpeedLabel = new Label("Max Speed:");

        speedBox.getChildren().addAll(
                minSpeedLabel, minSpeedSlider,
                maxSpeedLabel, maxSpeedSlider,
                speedRangeLabel
        );

        // Assemble all sections
        root.getChildren().addAll(
                titleLabel,
                new Separator(),
                colorLabel,
                colorBox,
                new Separator(),
                typeLabel,
                typeBox,
                new Separator(),
                speedLabel,
                speedBox
        );
    }

    /**
     * Sets up styling for a color checkbox.
     */
    private void setupColorCheckBox(CheckBox checkBox, String hexColor) {
        checkBox.getStyleClass().add("color_checkbox");
    }

    /**
     * Sets up listeners for filter changes.
     */
    private void setupListeners() {
        // Add listeners to all checkboxes
        redCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        yellowCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        greenCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        blueCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        orangeCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        otherColorCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());

        busCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        truckCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        carCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        emergencyCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());
        taxiCheckBox.selectedProperty().addListener((obs, old, val) -> applyFilters());

        // Add listeners to sliders
        minSpeedSlider.valueProperty().addListener((obs, old, val) -> {
            if (minSpeedSlider.getValue() > maxSpeedSlider.getValue()) {
                minSpeedSlider.setValue(maxSpeedSlider.getValue());
            } else {
                updateSpeedLabel();
                applyFilters();
            }
        });

        maxSpeedSlider.valueProperty().addListener((obs, old, val) -> {
            if (maxSpeedSlider.getValue() < minSpeedSlider.getValue()) {
                maxSpeedSlider.setValue(minSpeedSlider.getValue());
            } else {
                updateSpeedLabel();
                applyFilters();
            }
        });
    }

    /**
     * Updates the speed range label.
     */
    private void updateSpeedLabel() {
        double min = minSpeedSlider.getValue();
        double max = maxSpeedSlider.getValue();
        speedRangeLabel.setText(String.format("Speed: %.1f - %.1f m/s", min, max));
    }

    /**
     * Applies all active filters to the vehicle list.
     * Just triggers a redraw with the current filter state.
     */
    private void applyFilters() {
        updateFilterStatus();
        simulationPanel.redraw(getFilteredVehicles());
        List<SimVehicle> allVehicles = viewModel.getVehicles();
        List<SimVehicle> filtered = getFilteredVehicles();
        viewModel.log("Filter applied: " + filtered.size() + " of " + allVehicles.size() + " vehicles shown");
    }

    /**
     * Determines the current filter criteria and returns whether any filter is active.
     */
    private void updateFilterStatus() {
        boolean anyColorSelected = redCheckBox.isSelected() || yellowCheckBox.isSelected() ||
                greenCheckBox.isSelected() || blueCheckBox.isSelected() ||
                orangeCheckBox.isSelected() || otherColorCheckBox.isSelected();

        boolean anyTypeSelected = busCheckBox.isSelected() || truckCheckBox.isSelected() ||
                carCheckBox.isSelected() || emergencyCheckBox.isSelected() ||
                taxiCheckBox.isSelected();

        boolean speedFilterActive = minSpeedSlider.getValue() > 0 || maxSpeedSlider.getValue() < 50;

        filterActive = anyColorSelected || anyTypeSelected || speedFilterActive;
    }

    /**
     * Checks if a vehicle matches the color filter.
     */
    private boolean matchesColorFilter(SimVehicle vehicle) {
        TraCIColor color = vehicle.getColor();
        if (color == null) return otherColorCheckBox.isSelected();

        double r = color.getR();
        double g = color.getG();
        double b = color.getB();

        // Normalize colors if they are > 1 (0-255 range)
        if (r > 1) r /= 255;
        if (g > 1) g /= 255;
        if (b > 1) b /= 255;

        // Check color matches
        if (isRed(r, g, b) && redCheckBox.isSelected()) return true;
        if (isYellow(r, g, b) && yellowCheckBox.isSelected()) return true;
        if (isGreen(r, g, b) && greenCheckBox.isSelected()) return true;
        if (isBlue(r, g, b) && blueCheckBox.isSelected()) return true;
        if (isOrange(r, g, b) && orangeCheckBox.isSelected()) return true;
        if (!isRed(r, g, b) && !isYellow(r, g, b) && !isGreen(r, g, b) &&
            !isBlue(r, g, b) && !isOrange(r, g, b) && otherColorCheckBox.isSelected()) {
            return true;
        }

        return false;
    }

    /**
     * Checks if a vehicle matches the vehicle type filter.
     */
    private boolean matchesTypeFilter(SimVehicle vehicle) {
        String typeId = vehicle.getTypeID();
        if (typeId == null) return carCheckBox.isSelected();

        String typeLower = typeId.toLowerCase();

        if (typeLower.contains("bus") && busCheckBox.isSelected()) return true;
        if ((typeLower.contains("truck") || typeLower.contains("trailer")) && truckCheckBox.isSelected()) return true;
        if (typeLower.contains("car") && carCheckBox.isSelected()) return true;
        if (typeLower.contains("emergency") && emergencyCheckBox.isSelected()) return true;
        if (typeLower.contains("taxi") && taxiCheckBox.isSelected()) return true;

        // Default type mappings
        if (!typeLower.contains("bus") && !typeLower.contains("truck") &&
            !typeLower.contains("trailer") && !typeLower.contains("emergency") &&
            !typeLower.contains("taxi") && carCheckBox.isSelected()) {
            return true;
        }

        return false;
    }

    /**
     * Checks if a vehicle matches the speed filter.
     */
    private boolean matchesSpeedFilter(SimVehicle vehicle) {
        double speed = vehicle.getSpeed();
        double minSpeed = minSpeedSlider.getValue();
        double maxSpeed = maxSpeedSlider.getValue();
        return speed >= minSpeed && speed <= maxSpeed;
    }

    // Color detection helper methods
    private boolean isRed(double r, double g, double b) {
        return r > 0.8 && g < 0.2 && b < 0.2;
    }

    private boolean isYellow(double r, double g, double b) {
        return r > 0.8 && g > 0.8 && b < 0.2;
    }

    private boolean isGreen(double r, double g, double b) {
        return r < 0.2 && g > 0.6 && b < 0.2;
    }

    private boolean isBlue(double r, double g, double b) {
        return r < 0.2 && g < 0.2 && b > 0.8;
    }

    private boolean isOrange(double r, double g, double b) {
        return r > 0.8 && g > 0.4 && g < 0.9 && b < 0.2;
    }

    /**
     * Returns the root VBox containing all filter controls.
     */
    public VBox getRoot() {
        return root;
    }

    /**
     * Returns the currently filtered list of vehicles.
     * This dynamically applies filters to the current vehicle list,
     * ensuring new vehicles are filtered correctly and filters persist across ticks.
     */
    public List<SimVehicle> getFilteredVehicles() {
        List<SimVehicle> allVehicles = viewModel.getVehicles();
        
        // Update filter status
        updateFilterStatus();
        
        if (!filterActive) {
            // No filters active, return all vehicles
            return new ArrayList<>(allVehicles);
        }
        
        // Get current filter criteria
        boolean anyColorSelected = redCheckBox.isSelected() || yellowCheckBox.isSelected() ||
                greenCheckBox.isSelected() || blueCheckBox.isSelected() ||
                orangeCheckBox.isSelected() || otherColorCheckBox.isSelected();

        boolean anyTypeSelected = busCheckBox.isSelected() || truckCheckBox.isSelected() ||
                carCheckBox.isSelected() || emergencyCheckBox.isSelected() ||
                taxiCheckBox.isSelected();

        boolean speedFilterActive = minSpeedSlider.getValue() > 0 || maxSpeedSlider.getValue() < 50;
        
        // Apply filters dynamically
        return allVehicles.stream()
                .filter(vehicle -> {
                    if (anyColorSelected && !matchesColorFilter(vehicle)) {
                        return false;
                    }
                    if (anyTypeSelected && !matchesTypeFilter(vehicle)) {
                        return false;
                    }
                    if (speedFilterActive && !matchesSpeedFilter(vehicle)) {
                        return false;
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }

    /**
     * Returns whether any filter is currently active.
     */
    public boolean isFilterActive() {
        return filterActive;
    }

    /**
     * Clears all filters and shows all vehicles.
     */
    public void clearFilters() {
        redCheckBox.setSelected(false);
        yellowCheckBox.setSelected(false);
        greenCheckBox.setSelected(false);
        blueCheckBox.setSelected(false);
        orangeCheckBox.setSelected(false);
        otherColorCheckBox.setSelected(false);

        busCheckBox.setSelected(false);
        truckCheckBox.setSelected(false);
        carCheckBox.setSelected(false);
        emergencyCheckBox.setSelected(false);
        taxiCheckBox.setSelected(false);

        minSpeedSlider.setValue(0);
        maxSpeedSlider.setValue(50);

        applyFilters();
    }
}
