package gui;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.eclipse.sumo.libtraci.TraCIColor;

import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.layout.VBox;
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
    private final ComboBox<String> colorCombo = new ComboBox<>();
    private final ComboBox<String> typeCombo = new ComboBox<>();

    private final Slider minSpeedSlider = new Slider(0, 100, 0);
    private final Slider maxSpeedSlider = new Slider(0, 100, 100);
    private final Label speedRangeLabel = new Label("Speed: 0 - 100 km/h");

    // Filter state
    private boolean filterActive = false;

    /**
     * Creates a new vehicle filter panel.
     *
     * @param viewModel       The simulation view model.
     * @param simulationPanel The simulation panel to update on filter changes.
     */
    public VehicleFilterPanel(SimulationViewModel viewModel, SimulationPanel simulationPanel) {
        this.viewModel = viewModel;
        this.simulationPanel = simulationPanel;
        this.root = new VBox(10);
        this.root.setPadding(new Insets(12));

        buildFilterUI();
        setupListeners();
    }

    /**
     * Builds the filter UI with all controls.
     */
    private void buildFilterUI() {
        // Color filter section
        Label colorLabel = new Label("Filter by Color:");
        colorLabel.getStyleClass().add("section_label");

        VBox colorBox = new VBox(5);
        colorBox.setPadding(new Insets(5, 0, 5, 0));

        colorCombo.getItems().setAll(
                "No Filter",
                "Red",
                "Yellow",
                "Green",
                "Blue",
                "Orange",
                "Other");
        colorCombo.getSelectionModel().selectFirst();
        colorCombo.getStyleClass().add("dropdown");
        colorCombo.setMaxWidth(Double.MAX_VALUE);

        colorBox.getChildren().add(colorCombo);

        // Vehicle type filter section
        Label typeLabel = new Label("Filter by Vehicle Type:");
        typeLabel.getStyleClass().add("section_label");

        VBox typeBox = new VBox(5);
        typeBox.setPadding(new Insets(5, 0, 5, 0));
        typeCombo.getItems().setAll(
                "All Types",
                "Bus",
                "Truck",
                "Car",
                "Emergency",
                "Taxi");
        typeCombo.getSelectionModel().selectFirst();
        typeCombo.getStyleClass().add("dropdown");
        typeCombo.setMaxWidth(Double.MAX_VALUE);

        typeBox.getChildren().add(typeCombo);

        // Speed filter section
        Label speedLabel = new Label("Filter by Speed (km/h):");
        speedLabel.getStyleClass().add("section_label");

        VBox speedBox = new VBox(8);
        speedBox.setPadding(new Insets(5, 0, 5, 0));

        minSpeedSlider.setShowTickLabels(true);
        minSpeedSlider.setShowTickMarks(true);
        minSpeedSlider.setMajorTickUnit(20);
        minSpeedSlider.setBlockIncrement(1);
        minSpeedSlider.setStyle("-fx-font-size: 10;");

        maxSpeedSlider.setShowTickLabels(true);
        maxSpeedSlider.setShowTickMarks(true);
        maxSpeedSlider.setMajorTickUnit(20);
        maxSpeedSlider.setBlockIncrement(1);
        maxSpeedSlider.setStyle("-fx-font-size: 10;");

        Label minSpeedLabel = new Label("Min Speed:");
        Label maxSpeedLabel = new Label("Max Speed:");
        minSpeedLabel.getStyleClass().add("standard-label");
        maxSpeedLabel.getStyleClass().add("standard-label");
        speedRangeLabel.getStyleClass().add("standard-label");

        speedBox.getChildren().addAll(
                minSpeedLabel, minSpeedSlider,
                maxSpeedLabel, maxSpeedSlider,
                speedRangeLabel);

        // Assemble all sections
        root.getChildren().addAll(
                colorLabel,
                colorBox,
                new Separator(),
                typeLabel,
                typeBox,
                new Separator(),
                speedLabel,
                speedBox);
    }

    /**
     * Sets up listeners for filter changes.
     */
    private void setupListeners() {
        colorCombo.setOnAction(e -> applyFilters());
        typeCombo.setOnAction(e -> applyFilters());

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
        speedRangeLabel.setText(String.format("Speed: %.0f - %.0f km/h", min, max));
    }

    /**
     * Applies all active filters to the vehicle list.
     * Just triggers a redraw with the current filter state.
     */
    private void applyFilters() {
        updateFilterStatus();
        List<SimVehicle> allVehicles = viewModel.getVehicles();
        List<SimVehicle> filtered = getFilteredVehicles();
        simulationPanel.redraw(filtered);
        viewModel.log("Filter applied: " + filtered.size() + " of " + allVehicles.size() + " vehicles shown");
    }

    /**
     * Determines the current filter criteria and returns whether any filter is
     * active.
     */
    private void updateFilterStatus() {
        boolean anyColorSelected = !"No Filter".equals(colorCombo.getValue());

        boolean anyTypeSelected = !"All Types".equals(typeCombo.getValue());

        boolean speedFilterActive = minSpeedSlider.getValue() > 0 || maxSpeedSlider.getValue() < 100;

        filterActive = anyColorSelected || anyTypeSelected || speedFilterActive;
    }

    /**
     * Checks if a vehicle matches the color filter.
     */
    private boolean matchesColorFilter(SimVehicle vehicle) {
        String selected = colorCombo.getValue();
        if ("No Filter".equals(selected))
            return true;

        TraCIColor color = vehicle.getColor();
        if (color == null)
            return "Other".equals(selected);

        double r = color.getR();
        double g = color.getG();
        double b = color.getB();

        // Normalize colors if they are > 1 (0-255 range)
        if (r > 1)
            r /= 255;
        if (g > 1)
            g /= 255;
        if (b > 1)
            b /= 255;

        // Check color matches
        if ("Red".equals(selected) && isRed(r, g, b))
            return true;
        if ("Yellow".equals(selected) && isYellow(r, g, b))
            return true;
        if ("Green".equals(selected) && isGreen(r, g, b))
            return true;
        if ("Blue".equals(selected) && isBlue(r, g, b))
            return true;
        if ("Orange".equals(selected) && isOrange(r, g, b))
            return true;
        if ("Other".equals(selected) && !isRed(r, g, b) && !isYellow(r, g, b) && !isGreen(r, g, b) &&
                !isBlue(r, g, b) && !isOrange(r, g, b)) {
            return true;
        }

        return false;
    }

    /**
     * Checks if a vehicle matches the vehicle type filter.
     */
    private boolean matchesTypeFilter(SimVehicle vehicle) {
        String selected = typeCombo.getValue();
        if ("All Types".equals(selected))
            return true;

        String typeId = vehicle.getTypeID();
        if (typeId == null)
            return "Car".equals(selected);

        String typeLower = typeId.toLowerCase();

        if ("Bus".equals(selected) && typeLower.contains("bus"))
            return true;
        if ("Truck".equals(selected) && (typeLower.contains("truck") || typeLower.contains("trailer")))
            return true;
        if ("Car".equals(selected) && typeLower.contains("car"))
            return true;
        if ("Emergency".equals(selected) && typeLower.contains("emergency"))
            return true;
        if ("Taxi".equals(selected) && typeLower.contains("taxi"))
            return true;

        // Default type mappings
        if (!typeLower.contains("bus") && !typeLower.contains("truck") &&
                !typeLower.contains("trailer") && !typeLower.contains("emergency") &&
                !typeLower.contains("taxi") && "Car".equals(selected)) {
            return true;
        }

        return false;
    }

    /**
     * Checks if a vehicle matches the speed filter.
     */
    private boolean matchesSpeedFilter(SimVehicle vehicle) {
        double speed = vehicle.getSpeed();
        double minSpeed = minSpeedSlider.getValue() / 3.6;
        double maxSpeed = maxSpeedSlider.getValue() / 3.6;
        return speed >= minSpeed && speed <= maxSpeed;
    }

    /**
     * Checks whether an RGB color is considered red.
     */
    private boolean isRed(double r, double g, double b) {
        return r > 0.8 && g < 0.2 && b < 0.2;
    }

    /**
     * Checks whether an RGB color is considered yellow.
     */
    private boolean isYellow(double r, double g, double b) {
        return r > 0.8 && g > 0.8 && b < 0.2;
    }

    /**
     * Checks whether an RGB color is considered green.
     */
    private boolean isGreen(double r, double g, double b) {
        return r < 0.2 && g > 0.6 && b < 0.2;
    }

    /**
     * Checks whether an RGB color is considered blue.
     */
    private boolean isBlue(double r, double g, double b) {
        return r < 0.2 && g < 0.2 && b > 0.8;
    }

    /**
     * Checks whether an RGB color is considered orange.
     */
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
     * ensuring new vehicles are filtered correctly and filters persist across
     * ticks.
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
        boolean anyColorSelected = !"No Filter".equals(colorCombo.getValue());

        boolean anyTypeSelected = !"All Types".equals(typeCombo.getValue());

        boolean speedFilterActive = minSpeedSlider.getValue() > 0 || maxSpeedSlider.getValue() < 100;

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
        colorCombo.getSelectionModel().select("No Filter");
        typeCombo.getSelectionModel().select("All Types");

        minSpeedSlider.setValue(0);
        maxSpeedSlider.setValue(100);

        applyFilters();
    }
}
