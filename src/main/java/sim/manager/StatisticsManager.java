package sim.manager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.Lane;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

import sim.model.SimVehicle;

/**
 * Aggregates high-level statistics over the current simulation state.
 * Uses {@link VehicleManager} and libtraci {@link Simulation} to compute values.
 */
public class StatisticsManager {

    private final VehicleManager vehicleManager;
    private final List<Double> averageSpeedHistory;
    private final int maxHistorySize;
    
    // Track vehicle departure times to calculate travel time
    private final Map<String, Double> vehicleDepartureTimes = new HashMap<>(); // vehicle ID -> departure time
    private final Stack<Double> completedRouteTravelTimes = new Stack<>(); // Stack of travel times for completed routes

    private double totalSimCO2Emissions = 0.0; // total CO2 emissions in mg
    private double totalSimNoiseEmissions = 0.0; // total Noise emissions

    // Cache edge ids once to avoid repeated Edge.getIDList() calls on large networks
    private volatile org.eclipse.sumo.libtraci.StringVector cachedEdgeIds = null;
    
    // Vehicle Filters
    private VehicleTypeFilter vehicleTypeFilter = VehicleTypeFilter.ALL_TYPES;
    private ColorFilter colorFilter = ColorFilter.NO_FILTER;
    private double minSpeedFilter = 0.0; // km/h
    private double maxSpeedFilter = 200.0; // km/h
    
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
    
    private void ensureEdgeIdsCached() {
        if (cachedEdgeIds == null) {
            synchronized (this) {
                if (cachedEdgeIds == null) {
                    cachedEdgeIds = Edge.getIDList();
                }
            }
        }
    }

    
    /**
     * @param vehicleManager source for per-vehicle data
     */
    public StatisticsManager(VehicleManager vehicleManager) {
        this.vehicleManager = vehicleManager;
        this.averageSpeedHistory = new ArrayList<>();
        this.maxHistorySize = 100;
    }

    // -------- Vehicle Filter Management --------

    /**
     * Sets the vehicle type filter.
     * @param filter vehicle type to filter by
     */
    public void setVehicleTypeFilter(VehicleTypeFilter filter) {
        this.vehicleTypeFilter = filter != null ? filter : VehicleTypeFilter.ALL_TYPES;
    }

    /**
     * Sets the color filter.
     * @param color color to filter by (NO_FILTER for no filter)
     */
    public void setColorFilter(ColorFilter color) {
        this.colorFilter = color != null ? color : ColorFilter.NO_FILTER;
    }

    /**
     * Sets the speed range filter.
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
        this.maxSpeedFilter = 200.0;
    }

    /**
     * Gets the current vehicle type filter.
     * @return current vehicle type filter
     */
    public VehicleTypeFilter getVehicleTypeFilter() {
        return vehicleTypeFilter;
    }

    /**
     * Gets the current color filter.
     * @return current color filter
     */
    public ColorFilter getColorFilter() {
        return colorFilter;
    }

    /**
     * Gets the minimum speed filter.
     * @return minimum speed in km/h
     */
    public double getMinSpeedFilter() {
        return minSpeedFilter;
    }

    /**
     * Gets the maximum speed filter.
     * @return maximum speed in km/h
     */
    public double getMaxSpeedFilter() {
        return maxSpeedFilter;
    }

    /**
     * Checks if a vehicle matches the current filters.
     * @param vehicle vehicle to check
     * @return true if vehicle passes all filters
     */
    private boolean matchesFilters(SimVehicle vehicle) {
        // Type filter
        if (!matchesTypeFilter(vehicle)) {
            return false;
        }
        
        // Color filter
        if (colorFilter != ColorFilter.NO_FILTER && vehicle.getColor() != null) {
            org.eclipse.sumo.libtraci.TraCIColor vColor = vehicle.getColor();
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
     * Checks if vehicle matches the type filter.
     */
    private boolean matchesTypeFilter(SimVehicle vehicle) {
        if (vehicleTypeFilter == VehicleTypeFilter.ALL_TYPES) {
            return true;
        }
        
        String typeId = vehicle.getTypeID();
        if (typeId == null) return false;
        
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
    private ColorFilter matchColorToFilter(org.eclipse.sumo.libtraci.TraCIColor color) {
        int r = color.getR();
        int g = color.getG();
        int b = color.getB();
        
        // Match to predefined vehicle type colors (with tolerance for rounding)
        // Blue: bus (0,0,255)
        if (r < 50 && g < 50 && b > 200) return ColorFilter.BLUE;
        
        // Red: emergency (255,0,0)
        if (r > 200 && g < 50 && b < 50) return ColorFilter.RED;
        
        // Green: truck (0,255,0)
        if (r < 50 && g > 200 && b < 50) return ColorFilter.GREEN;
        
        // Orange: taxi (255,153,0) - check before yellow!
        if (r > 200 && g > 100 && g < 180 && b < 50) return ColorFilter.ORANGE;
        
        // Yellow: car (255,255,0)
        if (r > 200 && g > 200 && b < 50) return ColorFilter.YELLOW;
        
        return ColorFilter.NO_FILTER;
    }

    /**
     * Returns the filtered list of vehicles based on all active filters.
     * @return filtered list of vehicles
     */
    private List<SimVehicle> getFilteredVehicles() {
        List<SimVehicle> allVehicles = vehicleManager.getVehiclesCached();
        
        // If all filters are in default state, return all vehicles
        if (vehicleTypeFilter == VehicleTypeFilter.ALL_TYPES 
            && colorFilter == ColorFilter.NO_FILTER 
            && minSpeedFilter == 0.0 
            && maxSpeedFilter >= 200.0) {
            return allVehicles;
        }
        
        List<SimVehicle> filtered = new ArrayList<>();
        for (SimVehicle v : allVehicles) {
            if (matchesFilters(v)) {
                filtered.add(v);
            }
        }
        return filtered;
    }


    /**
     * @return current simulation time from SUMO (in seconds)
     */
    public double getCurrentTime() {
        return Simulation.getTime();
    }


    /**
     * @return number of vehicles in the current simulation step (respects filters)
     */
    public int getVehicleCount() {
        return getFilteredVehicles().size();
    }

    /**
     * Returns a map of vehicle counts grouped by color.
     * Uses the same color matching logic as the color filter.
     * @return Map of ColorFilter to count of vehicles with that color
     */
    public Map<ColorFilter, Integer> getVehicleCountByColor() {
        Map<ColorFilter, Integer> colorCounts = new LinkedHashMap<>();
        // Initialize all colors with 0
        colorCounts.put(ColorFilter.BLUE, 0);
        colorCounts.put(ColorFilter.RED, 0);
        colorCounts.put(ColorFilter.GREEN, 0);
        colorCounts.put(ColorFilter.YELLOW, 0);
        colorCounts.put(ColorFilter.ORANGE, 0);
        colorCounts.put(ColorFilter.NO_FILTER, 0); // For "other" colors
        
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        for (SimVehicle vehicle : vehicles) {
            org.eclipse.sumo.libtraci.TraCIColor vColor = vehicle.getColor();
            if (vColor != null) {
                ColorFilter matchedColor = matchColorToFilter(vColor);
                colorCounts.put(matchedColor, colorCounts.get(matchedColor) + 1);
            }
        }
        
        return colorCounts;
    }

    
    /**
     * Times travel time of all vehicles
     * Should be called once every simulation tick/step
     */
    public void updateVehicleTravelTimes() {
        double currentTime = getCurrentTime();
        List<SimVehicle> currentVehicles = vehicleManager.getVehiclesCached();
        // Speed up membership checks by using a set of current vehicle IDs
        java.util.Set<String> currentIds = new java.util.HashSet<>();
        for (SimVehicle v : currentVehicles) currentIds.add(v.getId());
        
        // Track new vehicles by recording their start time
        for (SimVehicle vehicle : currentVehicles) {
            String vid = vehicle.getId();
            if (!vehicleDepartureTimes.containsKey(vid)) {
                vehicleDepartureTimes.put(vid, currentTime);
            }
        }

        
        // Check for vehicles no longer in simulation
        List<String> departedVehicles = new ArrayList<>();
        for (String vehicleId : vehicleDepartureTimes.keySet()) {
            // Fast membership check via set
            if (!currentIds.contains(vehicleId)) {
                departedVehicles.add(vehicleId);
            }
        }
        
        // Calculate travel times for departed vehicles
        for (String vehicleId : departedVehicles) {
            double departureTime = vehicleDepartureTimes.remove(vehicleId); // remove from departure times map and get departure time
            double travelTime = currentTime - departureTime; // calculate travel time
            completedRouteTravelTimes.push(travelTime); // add travel time to completed list
        }
    }
    
    /**
     * Returns the list of completed route travel times.
     * Each element represents the time taken for a vehicle to complete its route.
     * 
     * @return list of travel times in seconds
     */
    public Stack<Double> getCompletedRouteTravelTimes() {
        return completedRouteTravelTimes;
    }
    
    /**
     * Gets the most recently completed route travel time.
     * 
     * @return travel time in seconds, or -1 if no routes have been completed
     */
    public double getLastCompletedRouteTravelTime() {
        if (!completedRouteTravelTimes.isEmpty()) {
            return completedRouteTravelTimes.peek();
        }
        return -1.0;
    }
    
    /**
     * Gets and removes the most recently completed route travel time.
     * This prevents the same travel time from being added to charts multiple times.
     * 
     * @return travel time in seconds, or -1 if no routes have been completed
     */
    public double popLastCompletedRouteTravelTime() {
        if (completedRouteTravelTimes.isEmpty()) {
            return -1.0;
        }
        return completedRouteTravelTimes.pop();
    }
    

    
    // ------ Speed Statistics --------

    /**
     * Computes the average speed over all vehicles in the current step.
     *
     * @return average speed [m/s], or 0.0 if there are no vehicles
     */
    public double getAverageSpeed() {
        if (vehicleManager == null) {
            throw new IllegalStateException("VehicleManager must be initialized!");
        }
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        if (vehicles.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (SimVehicle v : vehicles) {
            sum += v.getSpeed();
        }
        return sum / vehicles.size();
    }


    /** 
     * Records the current average speed into the averageSpeedHistory List  
     */
    public void recordAverageSpeed(){
        if (vehicleManager == null) {
            throw new IllegalStateException("VehicleManager must be initialized!");
        }
        double currentAverageSpeed = getAverageSpeed();
        averageSpeedHistory.add(currentAverageSpeed);
        if (averageSpeedHistory.size() > maxHistorySize) {
            averageSpeedHistory.remove(0);
        }
    }


    /**
     * Computes the average speed for the last simulation steps.
     * 
     * @param steps int number of steps to be considered
     * @return average speed in [m/s] over the last 'steps' simulation steps
     */
    public double getAverageSpeedOverTime(int steps) {
        if (steps <= 0) {
            throw new IllegalArgumentException("Steps must be an integer > 0");
        }

        if (averageSpeedHistory.isEmpty()) {
            return 0.0;
        }
        
        int startIndex = Math.max(0, averageSpeedHistory.size() - steps);
        double time_sum = 0.0;

        for (int i = startIndex; i < averageSpeedHistory.size(); i++) {
            time_sum += averageSpeedHistory.get(i);
        }
        return time_sum / (averageSpeedHistory.size() - startIndex);
    }


    /**
     * Returns a list of vehicles that have a speed between minSpeed and maxSpeed.
     * 
     * @param minSpeed minimum speed
     * @param maxSpeed maximum speed
     * @return list of vehicles that have a speed between minSpeed and maxSpeed
     */
    public List<SimVehicle> getVehicleBetweenSpeed(double minSpeed, double maxSpeed) {
        if (vehicleManager == null) {
            throw new IllegalStateException("VehicleManager must be initialized!");
        }
        if (minSpeed <0 || maxSpeed < 0) {
            throw new IllegalArgumentException("Speeds must be an intetger >= 0");
        }
        if (minSpeed > maxSpeed) {
            throw new IllegalArgumentException("minSpeed must be <= maxSpeed");
        }
        List<SimVehicle> betweenVehicles = new ArrayList<>();
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        for (SimVehicle v : vehicles) {
            if (v.getSpeed() >= minSpeed && v.getSpeed() <= maxSpeed) {
                betweenVehicles.add(v);
            }
        }
        return betweenVehicles;
    }


    /**
     * Returns a list of vehicles that exceed the given speed.
     * 
     * @param speed speed threshold
     * @return list of vehicles that have a speed exceeding the given speed
     */
    public List<SimVehicle> getVehiclesExceedingSpeed(double speed) {
        if (speed < 0){
            throw new IllegalArgumentException("Speed must be an integer >= 0");
        }
        return getVehicleBetweenSpeed(speed, Double.MAX_VALUE);
    }


    /**
     * Returns a list of vehicles that are below the given speed.
     * 
     * @param speed speed threshold
     * @return list of the vehicles that have a speed below the given speed
     */
    public List<SimVehicle> getVehiclesBelowSpeed(double speed) {
        if (speed < 0){
            throw new IllegalArgumentException("Speed must be an integer >= 0");
        }
        return getVehicleBetweenSpeed(0.0, speed);
    }


    /**
     * Returns a list of the n fastest vehicles.
     * 
     * @param n number of vehicles to return
     * @return list of the n vehicles with the highest speed
     */
    public List<SimVehicle> getNVehiclesWithHighestSpeed(int n) {
        if (n < 0){
            throw new IllegalArgumentException("Number of vehicles must be an integer >= 0");
        }
        if (vehicleManager == null) {
            throw new IllegalStateException("VehicleManager must be initialized!");
        }

        List<SimVehicle> vehicles = new ArrayList<>(vehicleManager.getVehiclesCached());
        vehicles.sort((a, b) -> Double.compare(b.getSpeed(), a.getSpeed()));
        return vehicles.subList(0, Math.min(n, vehicles.size()));
    }

    
    /**
     * Returns a map of the n fastest vehicles (vehicleId -> speed).
     *
     * @param n number of vehicles to return
     * @return map of vehicleId to speed
     */
    public Map<String, Double> getTopNVehiclesWithHighestSpeedMap(int n) {
        List<SimVehicle> fastest = getNVehiclesWithHighestSpeed(n);
        Map<String, Double> result = new HashMap<>();
        for (SimVehicle v : fastest) {
            result.put(v.getId(), v.getSpeed());
        }
        return result;
    }


    // Total Statistics 

    /**
     * Computes the total distance traveled by all vehicles up to the current simulation step.
     *
     * @return total distance [m]
     */
    public double getTotalDistanceTraveled() {
        if (vehicleManager == null) {
            throw new IllegalStateException("VehicleManager must be initialized!");
        }
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        double totalDistance = 0.0;
        for (SimVehicle v : vehicles) {
            Double distance = v.getDistance();
            if (distance != null) {
                totalDistance += distance;
            }
        }
        return totalDistance;
    }

    // needs to be reworked to include distance of vehicles that already left the simulation

    /**
     * Returns the total travel time of all lanes combined
     * 
     * @return total travel time of all lanes 
     */
    public double getTotalTravelAllLanes() {
        double totalTravelTime = 0.0;
        
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            totalTravelTime += Lane.getTraveltime(laneIds.get(i));
        }
        
        return totalTravelTime;
    }

    // ------- Lane Statistics ----------

    /**
     * Returns the travel time for a specified lane.
     * 
     * @param laneId
     * @return
     */
    public double travelTimePerLane(String laneId) {
        if (laneId == null || laneId.isEmpty()) {
            throw new IllegalArgumentException("laneId must not be null or emptty");
        }
        return Lane.getTraveltime(laneId);
    }


    /**
     * Returns a map of lanes and their vehicle counts in the last simulation step.
     * 
     * @return map of lane IDs to vehicle counts
     */
    public Map<String, Integer> getVehicleCountsPerLane() {
        Map<String, Integer> vehicleCounts = new HashMap<>();
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            String laneId = laneIds.get(i);
            int count = Lane.getLastStepVehicleNumber(laneId);
            if (count > 0) {
                vehicleCounts.put(laneId, count);
            }
        }
    
        return vehicleCounts;
    }


    /**
     * Returns a map of the top N lanes by vehicle count in the last simulation step.
     * 
     * @param N number of the n most crowded lanes to return
     * @return map of n most crowded lanes to vehicle counts
     */
    public Map<String, Integer> getTopNLanesByVehicleCount(int n) {
        if (n < 0){
            throw new IllegalArgumentException("Number of lanes must be an integer >= 0");
        }
        Map<String, Integer> vehicleCounts = getVehicleCountsPerLane();
        
        List<Map.Entry<String, Integer>> list = new ArrayList<>(vehicleCounts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        
        Map<String, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < n && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }


    // ------- Edge Statistics ----------

    /**
     * Returns the average number of vehicles per every edge for the last simulation step.
     * 
     * @return average number of vehicles per edge
     */

    public double getAverageVehiclesPerEdge() {
        Map<String, Integer> vehicleCounts = getVehicleCountsPerEdge();
        if (vehicleCounts.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (int count : vehicleCounts.values()) {
            sum += count;
        }
        return sum / vehicleCounts.size();
    }

    /**
     * Faster variant using the cached vehicle snapshot instead of querying all edges.
     * Computes counts per edge by iterating over {@link VehicleManager#getVehiclesCached()}.
     * This avoids expensive Edge.getIDList() and Edge.getLastStepVehicleNumber() calls
     * on large maps and is suitable for per-tick dashboard updates.
     *
     * @return map of edge IDs to vehicle counts based on the current cache
     */
    public Map<String, Integer> getVehicleCountsPerEdgeFromCache() {
        Map<String, Integer> counts = new HashMap<>();
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        for (SimVehicle v : vehicles) {
            String edgeId = v.getRoadId();
            if (edgeId == null) continue;
            counts.put(edgeId, counts.getOrDefault(edgeId, 0) + 1);
        }
        return counts;
    }

    /**
     * Computes the average number of vehicles per edge using the cached vehicle snapshot.
     * Only edges that have at least one vehicle in the current tick are considered.
     *
     * @return average number of vehicles per edge (cache-based)
     */
    public double getAverageVehiclesPerEdgeCached() {
        Map<String, Integer> counts = getVehicleCountsPerEdgeFromCache();
        if (counts.isEmpty()) return 0.0;
        double sum = 0.0;
        for (int c : counts.values()) sum += c;
        return sum / counts.size();
    }

    /**
     * Returns the travel time for a specified edge.
     * 
     * @param edgeId
     * @return
     */
    public double getTravelTimePerEdge(String edgeId) {
        if (edgeId == null || edgeId.isEmpty()) {
            throw new IllegalArgumentException("edgeId must not be null or empty");
        }
        return Edge.getTraveltime(edgeId);
    }


    /**
     * Returns a map of edges and the vehicle Count for the last simulation Step on each edge.
     * 
     * @return map of edge IDs to vehicle counts
     */
    public Map<String, Integer> getVehicleCountsPerEdge() {
        Map<String, Integer> vehicleCounts = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            if (count > 0) {
                vehicleCounts.put(edgeId, count);
            }
        }
    
        return vehicleCounts;
    }


    /**
     * Returns a map of edges that have a vehicle count that exceed a given threshold.
     * 
     * @param threshold vehicle count threshold
     * @return map of edgeIds and their vehicle Counts that have vehicle counts exceeding the given threshold
     */
    public Map<String, Integer> getCongestionHotspots(int threshold) {
        if (threshold < 0){
            throw new IllegalArgumentException("Threshold must be an integer >= 0");
        }
        Map<String, Integer> congestionSpots = new HashMap<>();
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            if (count > threshold) {
                congestionSpots.put(edgeId, count);
            }
        }
        
        return congestionSpots;
    }

    /**
     * Faster variant computing congestion hotspots from the cached vehicle snapshot.
     * This avoids iterating over all edges and is better suited for frequent UI updates.
     *
     * @param threshold vehicle count threshold
     * @return map of edgeIds to counts where count > threshold
     */
    public Map<String, Integer> getCongestionHotspotsCached(int threshold) {
        if (threshold < 0){
            throw new IllegalArgumentException("Threshold must be an integer >= 0");
        }
        Map<String, Integer> counts = getVehicleCountsPerEdgeFromCache();
        Map<String, Integer> result = new LinkedHashMap<>();
        // Sort by count descending for stable UI lists (optional)
        java.util.List<Map.Entry<String, Integer>> entries = new java.util.ArrayList<>(counts.entrySet());
        entries.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Integer> e : entries) {
            if (e.getValue() > threshold) {
                result.put(e.getKey(), e.getValue());
            }
        }
        return result;
    }


    /**
     * Returns a map of edges and their average speed foor the last simulation step.
     * 
     * @return map of edge IDs to their average speeds
     */
    public Map<String, Integer> getAverageSpeedByEdge(){
        Map<String, Integer> vehicleCounts = new HashMap<>();
        Map<String, Integer> speedSums = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            double speedSum = Edge.getLastStepMeanSpeed(edgeId) * count;
            if (count > 0) {
                vehicleCounts.put(edgeId, count);
                speedSums.put(edgeId, (int)speedSum);
            }
        }
        
        Map<String, Integer> averageSpeeds = new HashMap<>();
        for (String edgeId : vehicleCounts.keySet()) {
            int count = vehicleCounts.get(edgeId);
            int speedSum = speedSums.get(edgeId);
            averageSpeeds.put(edgeId, speedSum / count);
        }
        
        return averageSpeeds;
    }

    /**
     * Returns a map of n edges with the highest vehicle counts for the last simulation step.
     * 
     * @param n number of the n edges with the highest vehicle counts to return
     * @return map of nedges that have the highest vehicle counts, to vehicle counts
     */
    public Map<String, Integer> getTopNEdgesByVehicleCount(int n) {
        if (n < 0){
            throw new IllegalArgumentException("Number of edges must be an integer >= 0");
        }
        Map<String, Integer> vehicleCounts = getVehicleCountsPerEdge();
        
        List<Map.Entry<String, Integer>> list = new ArrayList<>(vehicleCounts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());

        Map<String, Integer> result = new HashMap<>();
        for (int i = 0; i < n && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
        }

    /**
     * Returns the average amount of cars per edge for the last simulation step.
     * 
     * @return average amount of cars per edge
     */
    public double averageAmountOfCarsPerEdge() {
        Map<String, Integer> vehicleCounts = getVehicleCountsPerEdge();
        if (vehicleCounts.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (int count : vehicleCounts.values()) {
            sum += count;
        }
        return sum / vehicleCounts.size();
    }



    // ---- Emission Statistics ----
    /**
     * Returns the total CO2 emission for all edges combined up to the current simulation step
     * 
     * @return total CO2 emission in mg/s
     */
    public double getTotalCO2Emission() {
        // Backward-compatible default: edge-based
        ensureEdgeIdsCached();
        double totalCO2 = 0.0;
        for (int i = 0; i < cachedEdgeIds.size(); i++) {
            totalCO2 += Edge.getCO2Emission(cachedEdgeIds.get(i));
        }
        return totalCO2;
    }

    /**
     * Updates and Returns the cumulative CO2 emissions over the full simulation run.
     * @return total simulation CO2 emissions in mg
     */
    public double getNewTotalSimCO2Emissions() {
        totalSimCO2Emissions += getTotalCO2Emission();
        return totalSimCO2Emissions;
    }

    /**
     * Returns the total Noise emission for all edges combined 
     * 
     * @return total Noise emission 
     */
    public double getTotalNoiseEmission() {
        // Backward-compatible default: edge-based
        ensureEdgeIdsCached();
        double totalNoise = 0.0;
        for (int i = 0; i < cachedEdgeIds.size(); i++) {
            totalNoise += Edge.getNoiseEmission(cachedEdgeIds.get(i));
        }
        return totalNoise;
    }

    // Faster alternative using vehicles (fewer TraCI calls than all edges on big maps)
    public double getTotalCO2EmissionByVehicles(VehicleManager vm) {
        double sum = 0.0;
        for (SimVehicle v : vm.getVehiclesCached()) {
            try {
                sum += org.eclipse.sumo.libtraci.Vehicle.getCO2Emission(v.getId());
            } catch (Exception ignore) {}
        }
        return sum;
    }

    public double getTotalNoiseEmissionByVehicles(VehicleManager vm) {
        double sum = 0.0;
        for (SimVehicle v : vm.getVehiclesCached()) {
            try {
                sum += org.eclipse.sumo.libtraci.Vehicle.getNoiseEmission(v.getId());
            } catch (Exception ignore) {}
        }
        return sum;
    }

    /**
     * Aggregated emissions with strategy selection.
     * If aggregateByVehicles=true, sum over vehicles; otherwise sum over all edges.
     */
    public double getTotalCO2Aggregated(sim.config.SimConfig cfg, VehicleManager vm) {
        if (cfg != null && cfg.isAggregateEmissionsByVehicles()) {
            return getTotalCO2EmissionByVehicles(vm);
        }
        return getTotalCO2Emission();
    }

    public double getTotalNoiseAggregated(sim.config.SimConfig cfg, VehicleManager vm) {
        if (cfg != null && cfg.isAggregateEmissionsByVehicles()) {
            return getTotalNoiseEmissionByVehicles(vm);
        }
        return getTotalNoiseEmission();
    }

    /**
     * Updates and returns the cumulative noise emissions over the full simulation run.
     * @return total simulation noise emissions
     */
    public double getNewTotalSimNoiseEmissions() {
        totalSimNoiseEmissions += getTotalNoiseEmission();
        return totalSimNoiseEmissions;
    }

    /**
     * Returns a map of edges and their CO2 emission for the last simulation step.
     * 
     * @return map of edge IDs to their CO2 emissions
     */
    public Map<String, Double> getCO2EmissionPerEdge() {
        Map<String, Double> co2Emissions = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            double co2 = Edge.getCO2Emission(edgeId);
            co2Emissions.put(edgeId, co2);
        }
        
        return co2Emissions;
    }

    /**
     * Returns a map of edges and their Noise emission for the last simulation step.
     * 
     * @return map of edge IDs to their Noise emissions
     */
    public Map<String, Double> getNoiseEmissionPerEdge() {
        Map<String, Double> noiseEmissions = new HashMap<>();
        
        StringVector edgeIds = Edge.getIDList();     
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            double noise = Edge.getNoiseEmission(edgeId);
            noiseEmissions.put(edgeId, noise);
        }
        
        return noiseEmissions;
    }


    /**
     * Returns a map of the n edges with the highest CO2 emissions for the last simulation step
     * 
     * @param n number of the n edges with the highest CO2 emissions to return
     * @return map of the n edges with the highest CO2 emissions, to their CO2 emissions
     */
    public Map<String, Double> getTopNEdgesByCO2Emission(int n) {
        if (n < 0){
            throw new IllegalArgumentException("Number of edges must be an integer >= 0");
        }
        Map<String, Double> co2Emissions = getCO2EmissionPerEdge();
        
        List<Map.Entry<String, Double>> list = new ArrayList<>(co2Emissions.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        
        Map<String, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < n && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }

    /**
    * Returns a map of the n edges with the highest Noise emissions for the last simulation step
     * 
     * @param n number of the n edges with the highest Noise emissions to return
     * @return map of the n edges with the highest Noise emissions, to their Noise emissions
     */
    public Map<String, Double> getTopNEdgesByNoiseEmission(int n) {
        if (n < 0){
            throw new IllegalArgumentException("Number of edges must be an integer >= 0");
        }
        Map<String, Double> noiseEmissions = getNoiseEmissionPerEdge();
        
        List<Map.Entry<String, Double>> list = new ArrayList<>(noiseEmissions.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        
        Map<String, Double> result = new LinkedHashMap<>();
        for (int i = 0; i < n && i < list.size(); i++) {
            var entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        
        return result;
    }


    // ----------Waiting Statistics ---------

    /**
     * Returns the total waiting time for all the lanes combined, so the total waiting time in general
     * 
     * @return total waiting time 
     */
    public double getTotalWaitingTime() {
        double totalWaitingTime = 0.0;
        
        StringVector laneIds = Lane.getIDList();
        for (int i = 0; i < laneIds.size(); i++) {
            totalWaitingTime += Lane.getWaitingTime(laneIds.get(i));
        }
        
        return totalWaitingTime;
    }

    /**
     * Returns the average waiting time per vehicle
     * 
     * @return average waiting time per vehicle
     */
    public double getAverageWaitingTimePerVehicle() {
        double totalWaitingTime = getTotalWaitingTime();
        int vehicleCount = getVehicleCount();
        if (vehicleCount == 0) {
            return 0.0;
        }
        return totalWaitingTime / vehicleCount;
    }

    

    // Statistics Wrapper

    public double getStatistic(String statisticName) {
        if (statisticName == null || statisticName.isEmpty()) {
            throw new IllegalArgumentException("statisticName must not be null or empty");
        }
        return switch (statisticName.toLowerCase()) {
            case "average_speed" -> getAverageSpeed();
            case "total_distance_traveled" -> getTotalDistanceTraveled();
            case "total_co2_emission" -> getTotalCO2Emission();
            case "total_noise_emission" -> getTotalNoiseEmission();
            case "total_waiting_time" -> getTotalWaitingTime();
            case "average_waiting_time_per_vehicle" -> getAverageWaitingTimePerVehicle();
            default -> throw new IllegalArgumentException("Unknown statistic: " + statisticName);
        };
    }

    public double printAllStatistics() {
        System.out.println("Current Time: " + getCurrentTime());
        System.out.println("Vehicle Count: " + getVehicleCount());
        System.out.println("Average Speed: " + getAverageSpeed());
        System.out.println("Total Distance Traveled: " + getTotalDistanceTraveled());
        System.out.println("Total CO2 Emission: " + getTotalCO2Emission());
        System.out.println("Total Noise Emission: " + getTotalNoiseEmission());
        System.out.println("Total Waiting Time: " + getTotalWaitingTime());
        System.out.println("Average Waiting Time per Vehicle: " + getAverageWaitingTimePerVehicle());
        System.out.println("Leaderboard Statistics:");
        System.out.println("5 Fastest Vehicles : " + getNVehiclesWithHighestSpeed(5));
        System.out.println("5 Most Crowded Lanes: " + getTopNLanesByVehicleCount(5));
        System.out.println("5 Edges with Highest CO2 Emission: " + getTopNEdgesByCO2Emission(5));
        System.out.println("5 Edges with Highest Noise Emission: " + getTopNEdgesByNoiseEmission(5));
        System.out.println("5 Edges with Highest Vehicle Count: " + getTopNEdgesByVehicleCount(5));
        return 0.0;
    }

    /**
     * Generates comprehensive statistics for the currently filtered vehicles.
     * Uses the active filter state (vehicle type, color, speed range) to compute statistics
     * only for vehicles that match the current filters.
     * 
     * @return Map containing all important statistics for filtered vehicles:
     *         - vehicleCount: number of vehicles matching filters
     *         - filteredVehicleIds: List of all vehicle IDs matching filters
     *         - averageSpeed_ms: average speed in m/s (logic from getAverageSpeed())
     *         - averageSpeed_kmh: average speed in km/h
     *         - totalDistance_m: total distance traveled in meters (logic from getTotalDistanceTraveled())
     *         - averageDistance_m: average distance per vehicle in meters
     *         - maxSpeed_ms: maximum speed in m/s
     *         - minSpeed_ms: minimum speed in m/s
     *         - stoppedVehicles: number of vehicles with speed < 0.1 m/s
     *         - fastestVehicles: Map of top 5 fastest vehicle IDs with their speeds in km/h
     *         - highestDistanceVehicles: Map of top 5 vehicles by distance with their distances in km
     */
    public Map<String, Object> generateFilteredStatistics() {
        Map<String, Object> stats = new LinkedHashMap<>();
        
        // Get filtered vehicles based on current filter settings
        List<SimVehicle> filteredVehicles = getFilteredVehicles();
        int count = filteredVehicles.size();
        
        // Collect all filtered vehicle IDs
        List<String> filteredVehicleIds = new ArrayList<>();
        for (SimVehicle v : filteredVehicles) {
            filteredVehicleIds.add(v.getId());
        }
        
        stats.put("vehicleCount", count);
        stats.put("filteredVehicleIds", filteredVehicleIds);
        
        if (count == 0) {
            // Return zeros for empty result set
            stats.put("averageSpeed_ms", 0.0);
            stats.put("averageSpeed_kmh", 0.0);
            stats.put("totalDistance_m", 0.0);
            stats.put("averageDistance_m", 0.0);
            stats.put("maxSpeed_ms", 0.0);
            stats.put("minSpeed_ms", 0.0);
            stats.put("stoppedVehicles", 0);
            stats.put("fastestVehicles", new LinkedHashMap<String, Double>());
            stats.put("highestDistanceVehicles", new LinkedHashMap<String, Double>());
            return stats;
        }
        
        // Calculate average speed (same logic as getAverageSpeed())
        double speedSum = 0.0;
        for (SimVehicle v : filteredVehicles) {
            speedSum += v.getSpeed();
        }
        double avgSpeed = speedSum / count;
        stats.put("averageSpeed_ms", avgSpeed);
        stats.put("averageSpeed_kmh", avgSpeed * 3.6);
        
        // Calculate max and min speed + stopped vehicles
        double maxSpeed = Double.MIN_VALUE;
        double minSpeed = Double.MAX_VALUE;
        int stoppedVehicles = 0;
        for (SimVehicle v : filteredVehicles) {
            double speed = v.getSpeed();
            maxSpeed = Math.max(maxSpeed, speed);
            minSpeed = Math.min(minSpeed, speed);
            if (speed < 0.1) { // Consider stopped if speed < 0.1 m/s
                stoppedVehicles++;
            }
        }
        stats.put("maxSpeed_ms", maxSpeed);
        stats.put("minSpeed_ms", minSpeed);
        stats.put("stoppedVehicles", stoppedVehicles);
        
        // Calculate total distance (same logic as getTotalDistanceTraveled())
        double totalDistance = 0.0;
        for (SimVehicle v : filteredVehicles) {
            Double distance = v.getDistance();
            if (distance != null) {
                totalDistance += distance;
            }
        }
        stats.put("totalDistance_m", totalDistance);
        stats.put("averageDistance_m", totalDistance / count);
        
        // Get fastest vehicles with their speeds (same logic as getNVehiclesWithHighestSpeed())
        List<SimVehicle> sortedBySpeed = new ArrayList<>(filteredVehicles);
        sortedBySpeed.sort((a, b) -> Double.compare(b.getSpeed(), a.getSpeed()));
        Map<String, Double> fastestVehiclesMap = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(5, sortedBySpeed.size()); i++) {
            SimVehicle v = sortedBySpeed.get(i);
            fastestVehiclesMap.put(v.getId(), v.getSpeed() * 3.6); // Convert to km/h
        }
        stats.put("fastestVehicles", fastestVehiclesMap);
        
        // Get vehicles with highest distance traveled
        List<SimVehicle> sortedByDistance = new ArrayList<>(filteredVehicles);
        sortedByDistance.sort((a, b) -> {
            Double distA = a.getDistance() != null ? a.getDistance() : 0.0;
            Double distB = b.getDistance() != null ? b.getDistance() : 0.0;
            return Double.compare(distB, distA);
        });
        Map<String, Double> highestDistanceVehiclesMap = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(5, sortedByDistance.size()); i++) {
            SimVehicle v = sortedByDistance.get(i);
            Double distance = v.getDistance() != null ? v.getDistance() : 0.0;
            highestDistanceVehiclesMap.put(v.getId(), distance / 1000.0); // Convert to km
        }
        stats.put("highestDistanceVehicles", highestDistanceVehiclesMap);
        
        return stats;
    }



}

