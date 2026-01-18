package sim.filter;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.TraCIColor;

import sim.model.SimVehicle;

/**
 * Filter for vehicles based on type, color, and speed range.
 */
public class VehicleFilter {

    private VehicleTypeFilter vehicleTypeFilter = VehicleTypeFilter.ALL_TYPES;
    private ColorFilter colorFilter = ColorFilter.NO_FILTER;
    private double minSpeedFilter = 0.0; // km/h
    private double maxSpeedFilter = 100.0; // km/h

    public enum VehicleTypeFilter {
        ALL_TYPES,
        CARS_ONLY,
        BUSES_ONLY,
        TRUCKS_ONLY,
        TAXIS_ONLY,
        EMERGENCY_ONLY
    }

    public enum ColorFilter {
        NO_FILTER,
        BLUE,
        RED,
        GREEN,
        YELLOW,
        ORANGE
    }

    // -------- Filter Management --------

    /**
     * Sets the vehicle type filter.
     * 
     * @param filter vehicle type to filter by
     */
    public void setVehicleTypeFilter(VehicleTypeFilter filter) {
        this.vehicleTypeFilter = filter != null ? filter : VehicleTypeFilter.ALL_TYPES;
    }

    /**
     * Sets the color filter.
     * 
     * @param color color to filter by (NO_FILTER for no filter)
     */
    public void setColorFilter(ColorFilter color) {
        this.colorFilter = color != null ? color : ColorFilter.NO_FILTER;
    }

    /**
     * Sets the speed range filter.
     * 
     * @param minSpeed minimum speed in km/h
     * @param maxSpeed maximum speed in km/h
     */
    public void setSpeedRangeFilter(double minSpeed, double maxSpeed) {
        this.minSpeedFilter = Math.max(0, minSpeed);
        this.maxSpeedFilter = Math.max(minSpeed, maxSpeed);
    }

    /**
     * Clears all filters.
     */
    public void clearAllFilters() {
        this.vehicleTypeFilter = VehicleTypeFilter.ALL_TYPES;
        this.colorFilter = ColorFilter.NO_FILTER;
        this.minSpeedFilter = 0.0;
        this.maxSpeedFilter = 100.0;
    }

    /**
     * Gets the current vehicle type filter.
     * 
     * @return current vehicle type filter
     */
    public VehicleTypeFilter getVehicleTypeFilter() {
        return vehicleTypeFilter;
    }

    /**
     * Gets the current color filter.
     * 
     * @return current color filter
     */
    public ColorFilter getColorFilter() {
        return colorFilter;
    }

    /**
     * Gets the minimum speed filter.
     * 
     * @return minimum speed in km/h
     */
    public double getMinSpeedFilter() {
        return minSpeedFilter;
    }

    /**
     * Gets the maximum speed filter.
     * 
     * @return maximum speed in km/h
     */
    public double getMaxSpeedFilter() {
        return maxSpeedFilter;
    }

    // -------- Filter Matching --------

    /**
     * Checks if a vehicle matches the current filters.
     * 
     * @param vehicle vehicle to check
     * @return true if vehicle passes all filters
     */
    public boolean matchesFilters(SimVehicle vehicle) {
        // Type filter
        if (!matchesTypeFilter(vehicle)) {
            return false;
        }

        // Color filter
        if (colorFilter != ColorFilter.NO_FILTER) {
            TraCIColor vColor = vehicle.getColor();
            if (vColor == null) {
                return false;
            }
            ColorFilter vehicleColor = matchColorToFilter(vColor);
            if (vehicleColor != colorFilter) {
                return false;
            }
        }

        // Speed filter (convert m/s to km/h)
        double speedKmh = vehicle.getSpeed() * 3.6;
        if (speedKmh < minSpeedFilter || speedKmh > maxSpeedFilter) {
            return false;
        }

        return true;
    }

    /**
     * Filters a list of vehicles based on current filter settings.
     * 
     * @param vehicles list of vehicles to filter
     * @return filtered list of vehicles
     */
    public List<SimVehicle> filterVehicles(List<SimVehicle> vehicles) {
        // If all filters are in default state, return all vehicles
        if (vehicleTypeFilter == VehicleTypeFilter.ALL_TYPES
                && colorFilter == ColorFilter.NO_FILTER
                && minSpeedFilter == 0.0
                && maxSpeedFilter >= 100.0) {
            return vehicles;
        }

        List<SimVehicle> filtered = new ArrayList<>(vehicles.size());
        for (SimVehicle v : vehicles) {
            if (matchesFilters(v)) {
                filtered.add(v);
            }
        }
        return filtered;
    }

    /**
     * Checks if vehicle matches the type filter.
     */
    private boolean matchesTypeFilter(SimVehicle vehicle) {
        if (vehicleTypeFilter == VehicleTypeFilter.ALL_TYPES) {
            return true;
        }

        String typeId = vehicle.getTypeID();
        if (typeId == null || typeId.isBlank()) {
            return false;
        }
        String typeLower = typeId.toLowerCase();

        return switch (vehicleTypeFilter) {
            case CARS_ONLY -> typeLower.contains("car") || typeLower.contains("passenger");
            case BUSES_ONLY -> typeLower.contains("bus");
            case TRUCKS_ONLY -> typeLower.contains("truck") || typeLower.contains("trailer");
            case TAXIS_ONLY -> typeLower.contains("taxi");
            case EMERGENCY_ONLY -> typeLower.contains("emergency") || typeLower.contains("ambulance")
                    || typeLower.contains("police") || typeLower.contains("firebrigade");
            default -> true;
        };
    }

    /**
     * Matches a TraCIColor to one of the predefined ColorFilter values.
     * Maps XML color definitions:
     * - Blue (0,0,1)
     * - Red (1,0,0)
     * - Green (0,1,0)
     * - Yellow (1,1,0)
     * - Orange (1,0.6,0)
     */
    public static ColorFilter matchColorToFilter(TraCIColor color) {
        int r = color.getR();
        int g = color.getG();
        int b = color.getB();

        // Match to predefined vehicle type colors (with tolerance for rounding)
        // Blue: bus (0,0,255)
        if (r < 50 && g < 50 && b > 200)
            return ColorFilter.BLUE;

        // Red: emergency (255,0,0)
        if (r > 200 && g < 50 && b < 50)
            return ColorFilter.RED;

        // Green: truck (0,255,0)
        if (r < 50 && g > 200 && b < 50)
            return ColorFilter.GREEN;

        // Orange: taxi (255,153,0) - check before yellow!
        if (r > 200 && g > 100 && g < 180 && b < 50)
            return ColorFilter.ORANGE;

        // Yellow: car (255,255,0)
        if (r > 200 && g > 200 && b < 50)
            return ColorFilter.YELLOW;

        return ColorFilter.NO_FILTER;
    }
}
