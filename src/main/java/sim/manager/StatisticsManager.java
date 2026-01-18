package sim.manager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.Edge;
import org.eclipse.sumo.libtraci.Lane;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.NetXmlCache;
import sim.config.SimConfig;
import sim.filter.VehicleFilter;
import sim.filter.VehicleFilter.ColorFilter;
import sim.filter.VehicleFilter.VehicleTypeFilter;
import sim.model.SimVehicle;

/**
 * Aggregates high-level statistics over the current simulation state.
 * Uses {@link VehicleManager} and libtraci {@link Simulation} to compute
 * values.
 */
public class StatisticsManager {
    private static final Logger log = LoggerFactory.getLogger(StatisticsManager.class);

    private final VehicleManager vehicleManager;
    private final List<Double> averageSpeedHistory;
    private final int maxHistorySize;
    private final VehicleFilter vehicleFilter;
    private final SimConfig config;

    // Helper class to store vehicle data when it's first seen
    private static class VehicleStartData {
        double distance;
        double avgSpeed;

        VehicleStartData(double distance, double avgSpeed) {
            this.distance = distance;
            this.avgSpeed = avgSpeed;
        }
    }

    // Track vehicle data to calculate travel time based on distance/speed
    private final Map<String, Double> vehicleDepartureTimes = new HashMap<>(); // vehicle ID -> departure time
    private final Map<String, VehicleStartData> vehicleStartData = new HashMap<>(); // vehicle ID -> start data
    private final Deque<Double> completedRouteTravelTimes = new ArrayDeque<>(); // LIFO travel times for completed
                                                                                // routes
    private final List<Double> allTravelTimes = new ArrayList<>(); // List of all completed travel times

    private double totalSimCO2Emissions = 0.0; // total CO2 emissions in mg
    private double totalSimNoiseEmissions = 0.0; // total Noise emissions

    // Cached simulation time (fallback when TraCI time is unavailable)
    private volatile double cachedSimTimeSeconds = 0.0;

    // Cache edge ids once to avoid repeated Edge.getIDList() calls on large
    // networks
    private volatile org.eclipse.sumo.libtraci.StringVector cachedEdgeIds = null;
    private final Map<String, String> edgeIdToNameCache = new HashMap<>();
    private volatile Map<String, String> edgeNameMap = null;

    /**
     * Loads and caches the edge ID list once to avoid repeated TraCI calls.
     */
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
     * Lazily loads the edge name map from the configured net if available.
     * Falls back to an empty map on errors or missing config.
     */
    private void ensureEdgeNamesLoaded() {
        if (edgeNameMap != null)
            return;
        if (config == null) {
            edgeNameMap = java.util.Collections.emptyMap();
            return;
        }
        try {
            edgeNameMap = NetXmlCache.getEdgeNamesForConfig(config);
        } catch (Exception e) {
            log.debug("Failed to load the edge names from net.xml", e);
            edgeNameMap = java.util.Collections.emptyMap();
        }
    }

    /**
     * Resolves a user-friendly display name for an edge, falling back to the ID.
     *
     * @param edgeId edge ID to resolve
     * @return display name or the original ID if no name exists
     */
    private String getEdgeDisplayName(String edgeId) {
        if (edgeId == null)
            return null;
        String cached = edgeIdToNameCache.get(edgeId);
        if (cached != null)
            return cached;
        ensureEdgeNamesLoaded();
        String name = edgeNameMap != null ? edgeNameMap.get(edgeId) : null;
        if (name == null || name.isBlank() || name.startsWith(":")) {
            name = edgeId;
        }
        edgeIdToNameCache.put(edgeId, name);
        return name;
    }

    /**
     * Builds a set of currently active vehicle IDs via TraCI.
     *
     * @return set of active vehicle IDs (empty on error)
     */
    private java.util.Set<String> getActiveVehicleIdSet() {
        try {
            StringVector ids = Vehicle.getIDList();
            java.util.Set<String> result = new java.util.HashSet<>(Math.max(16, ids.size() * 2));
            for (int i = 0; i < ids.size(); i++) {
                result.add(ids.get(i));
            }
            return result;
        } catch (Exception e) {
            log.debug("Failed to read the active vehicle IDs", e);
            return java.util.Collections.emptySet();
        }
    }

    /**
     * Helper method that delegates color matching to VehicleFilter.
     * 
     * @param color TraCIColor to match
     * @return matched ColorFilter enum value
     */
    private ColorFilter matchColorToFilter(org.eclipse.sumo.libtraci.TraCIColor color) {
        return VehicleFilter.matchColorToFilter(color);
    }

    /**
     * @param vehicleManager source for per-vehicle data
     */
    public StatisticsManager(VehicleManager vehicleManager) {
        this(vehicleManager, null);
    }

    /**
     * Creates a statistics manager with an optional simulation config.
     *
     * @param vehicleManager source for per-vehicle data
     * @param config         simulation configuration (may be null)
     */
    public StatisticsManager(VehicleManager vehicleManager, SimConfig config) {
        this.vehicleManager = vehicleManager;
        this.averageSpeedHistory = new ArrayList<>();
        this.maxHistorySize = 100;
        this.vehicleFilter = new VehicleFilter();
        this.config = config;
    }

    // -------- Vehicle Filter Management --------

    /**
     * Gets the vehicle filter instance.
     * 
     * @return the vehicle filter
     */
    public VehicleFilter getVehicleFilter() {
        return vehicleFilter;
    }

    /**
     * Sets the vehicle type filter.
     * 
     * @param filter vehicle type to filter by
     */
    public void setVehicleTypeFilter(VehicleTypeFilter filter) {
        vehicleFilter.setVehicleTypeFilter(filter);
    }

    /**
     * Sets the color filter.
     * 
     * @param color color to filter by (NO_FILTER for no filter)
     */
    public void setColorFilter(ColorFilter color) {
        vehicleFilter.setColorFilter(color);
    }

    /**
     * Sets the speed range filter.
     * 
     * @param minSpeed minimum speed in km/h
     * @param maxSpeed maximum speed in km/h
     */
    public void setSpeedRangeFilter(double minSpeed, double maxSpeed) {
        vehicleFilter.setSpeedRangeFilter(minSpeed, maxSpeed);
    }

    /**
     * Clears all filters.
     */
    public void clearAllFilters() {
        vehicleFilter.clearAllFilters();
    }

    /**
     * Gets the current vehicle type filter.
     * 
     * @return current vehicle type filter
     */
    public VehicleTypeFilter getVehicleTypeFilter() {
        return vehicleFilter.getVehicleTypeFilter();
    }

    /**
     * Gets the current color filter.
     * 
     * @return current color filter
     */
    public ColorFilter getColorFilter() {
        return vehicleFilter.getColorFilter();
    }

    /**
     * Gets the minimum speed filter.
     * 
     * @return minimum speed in km/h
     */
    public double getMinSpeedFilter() {
        return vehicleFilter.getMinSpeedFilter();
    }

    /**
     * Gets the maximum speed filter.
     * 
     * @return maximum speed in km/h
     */
    public double getMaxSpeedFilter() {
        return vehicleFilter.getMaxSpeedFilter();
    }

    /**
     * Returns the filtered list of vehicles based on all active filters.
     * 
     * @return filtered list of vehicles
     */
    /**
     * Returns vehicles filtered by the currently configured filter state.
     *
     * @return filtered vehicle list
     */
    private List<SimVehicle> getFilteredVehicles() {
        List<SimVehicle> allVehicles = vehicleManager.getVehiclesCached();
        return vehicleFilter.filterVehicles(allVehicles);
    }

    /**
     * @return current simulation time from SUMO (in seconds)
     */
    public double getCurrentTime() {
        try {
            double t = Simulation.getTime();
            if (Double.isFinite(t) && t >= 0) {
                cachedSimTimeSeconds = t;
                return t;
            }
        } catch (Exception e) {
            log.debug("Failed to read the simulation time; using cached value", e);
            // Fallback below
        }
        return cachedSimTimeSeconds;
    }

    /**
     * Updates the cached simulation time (used as a fallback if TraCI time is
     * unavailable).
     *
     * @param simTimeSeconds simulation time in seconds
     */
    public void updateCurrentTime(double simTimeSeconds) {
        if (Double.isFinite(simTimeSeconds) && simTimeSeconds >= 0) {
            cachedSimTimeSeconds = simTimeSeconds;
        }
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
     * 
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
     * Times travel time of all vehicles based on distance / speed
     * Should be called once every simulation tick/step
     */
    public void updateVehicleTravelTimes() {
        double currentTime = getCurrentTime();
        List<SimVehicle> currentVehicles = vehicleManager.getVehiclesCached();
        // Speed up membership checks by using a set of current vehicle IDs
        java.util.Set<String> currentIds = new java.util.HashSet<>(Math.max(16, currentVehicles.size() * 2));
        for (SimVehicle v : currentVehicles)
            currentIds.add(v.getId());

        // Track new vehicles by recording their start time
        for (SimVehicle vehicle : currentVehicles) {
            String vid = vehicle.getId();
            if (!vehicleDepartureTimes.containsKey(vid)) {
                vehicleDepartureTimes.put(vid, currentTime);
            }
        }

        // Check for vehicles no longer in simulation and remove in one pass
        java.util.Iterator<Map.Entry<String, Double>> it = vehicleDepartureTimes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Double> entry = it.next();
            if (!currentIds.contains(entry.getKey())) {
                double travelTime = currentTime - entry.getValue();
                completedRouteTravelTimes.push(travelTime);
                allTravelTimes.add(travelTime);
                it.remove();
            }
        }
    }

    /**
     * Returns the list of completed route travel times.
     * Each element represents the time taken for a vehicle to complete its route.
     * 
     * @return list of travel times in seconds
     */
    public List<Double> getCompletedRouteTravelTimes() {
        return List.copyOf(completedRouteTravelTimes);
    }

    /**
     * Gets the most recently completed route travel time.
     * 
     * @return travel time in seconds, or -1 if no routes have been completed
     */
    public double getLastCompletedRouteTravelTime() {
        Double value = completedRouteTravelTimes.peekLast();
        return value != null ? value : -1.0;
    }

    /**
     * Gets and removes the most recently completed route travel time.
     * This prevents the same travel time from being added to charts multiple times.
     * 
     * @return travel time in seconds, or -1 if no routes have been completed
     */
    public double popLastCompletedRouteTravelTime() {
        Double value = completedRouteTravelTimes.pollLast();
        return value != null ? value : -1.0;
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
    public void recordAverageSpeed() {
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
        if (minSpeed < 0 || maxSpeed < 0) {
            throw new IllegalArgumentException("Speeds must be an integer >= 0");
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
        if (speed < 0) {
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
        if (speed < 0) {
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
        if (n < 0) {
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

    // ---Travel Time Distribtution Statistics---

    /**
     * Computes the total distance traveled by all vehicles up to the current
     * simulation step.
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
            totalDistance += v.getDistance();
        }
        return totalDistance;
    }

    // needs to be reworked to include distance of vehicles that already left the
    // simulation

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

    /**
     * Gets the highest travel time of all completed routes.
     * 
     * @return max travel time in seconds, or 0.0 if none
     */
    public double getMaxTravelTime() {
        if (allTravelTimes.isEmpty())
            return 0.0;
        return java.util.Collections.max(allTravelTimes);
    }

    /**
     * Gets the lowest travel time of all completed routes.
     * 
     * @return min travel time in seconds, 0.0 if none
     */
    public double getMinTravelTime() {
        if (allTravelTimes.isEmpty())
            return 0.0;
        return java.util.Collections.min(allTravelTimes);
    }

    /**
     * Gets the average travel time of all completed routes.
     * 
     * @return average travel time in seconds, 0.0 if none
     */
    public double getAvgTravelTime() {
        if (allTravelTimes.isEmpty())
            return 0.0;
        return allTravelTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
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
     * Returns a map of the top N lanes by vehicle count in the last simulation
     * step.
     * 
     * @param n number of the n most crowded lanes to return
     * @return map of n most crowded lanes to vehicle counts
     */
    public Map<String, Integer> getTopNLanesByVehicleCount(int n) {
        if (n < 0) {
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
     * Returns the average number of vehicles per every edge for the last simulation
     * step.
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
     * Faster variant using the cached vehicle snapshot instead of querying all
     * edges.
     * Computes counts per edge by iterating over
     * {@link VehicleManager#getVehiclesCached()}.
     * This avoids expensive Edge.getIDList() and Edge.getLastStepVehicleNumber()
     * calls
     * on large maps and is suitable for per-tick dashboard updates.
     *
     * @return map of edge IDs to vehicle counts based on the current cache
     */
    public Map<String, Integer> getVehicleCountsPerEdgeFromCache() {
        Map<String, Integer> counts = new HashMap<>();
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        for (SimVehicle v : vehicles) {
            String edgeId = v.getRoadId();
            if (edgeId == null)
                continue;
            counts.put(edgeId, counts.getOrDefault(edgeId, 0) + 1);
        }
        return counts;
    }

    /**
     * Computes the average number of vehicles per edge using the cached vehicle
     * snapshot.
     * Only edges that have at least one vehicle in the current tick are considered.
     *
     * @return average number of vehicles per edge (cache-based)
     */
    public double getAverageVehiclesPerEdgeCached() {
        Map<String, Integer> counts = getVehicleCountsPerEdgeFromCache();
        if (counts.isEmpty())
            return 0.0;
        double sum = 0.0;
        for (int c : counts.values())
            sum += c;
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
     * Returns a map of edges and the vehicle Count for the last simulation Step on
     * each edge.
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
     * Returns a map of edges that have a vehicle count that exceed a given
     * threshold.
     * 
     * @param threshold vehicle count threshold
     * @return map of edgeIds and their vehicle Counts that have vehicle counts
     *         exceeding the given threshold
     */
    public Map<String, Integer> getCongestionHotspots(int threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException("Threshold must be an integer >= 0");
        }
        Map<String, Integer> congestionSpots = new HashMap<>();
        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            if (count > threshold) {
                String displayName = getEdgeDisplayName(edgeId);
                congestionSpots.put(displayName, congestionSpots.getOrDefault(displayName, 0) + count);
            }
        }

        return congestionSpots;
    }

    /**
     * Faster variant computing congestion hotspots from the cached vehicle
     * snapshot.
     * This avoids iterating over all edges and is better suited for frequent UI
     * updates.
     *
     * @param threshold vehicle count threshold
     * @return map of edgeIds to counts where count > threshold
     */
    public Map<String, Integer> getCongestionHotspotsCached(int threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException("Threshold must be an integer >= 0");
        }
        Map<String, Integer> counts = getVehicleCountsPerEdgeFromCache();
        Map<String, Integer> aggregated = new HashMap<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            String displayName = getEdgeDisplayName(e.getKey());
            aggregated.put(displayName, aggregated.getOrDefault(displayName, 0) + e.getValue());
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        // Sort by count descending for stable UI lists (optional)
        java.util.List<Map.Entry<String, Integer>> entries = new java.util.ArrayList<>(aggregated.entrySet());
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
    public Map<String, Integer> getAverageSpeedByEdge() {
        Map<String, Integer> vehicleCounts = new HashMap<>();
        Map<String, Integer> speedSums = new HashMap<>();

        StringVector edgeIds = Edge.getIDList();
        for (int i = 0; i < edgeIds.size(); i++) {
            String edgeId = edgeIds.get(i);
            int count = Edge.getLastStepVehicleNumber(edgeId);
            double speedSum = Edge.getLastStepMeanSpeed(edgeId) * count;
            if (count > 0) {
                vehicleCounts.put(edgeId, count);
                speedSums.put(edgeId, (int) speedSum);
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
     * Returns a map of n edges with the highest vehicle counts for the last
     * simulation step.
     * 
     * @param n number of the n edges with the highest vehicle counts to return
     * @return map of nedges that have the highest vehicle counts, to vehicle counts
     */
    public Map<String, Integer> getTopNEdgesByVehicleCount(int n) {
        if (n < 0) {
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
     * Returns the total CO2 emission for all edges combined up to the current
     * simulation step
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
     * Updates and Returns the cumulative CO2 emissions over the full simulation
     * run.
     * 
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

    /**
     * Faster CO2 aggregation that sums over active vehicles instead of all edges.
     *
     * @param vm vehicle manager providing cached vehicles
     * @return total CO2 emission in mg/s for active vehicles
     */
    public double getTotalCO2EmissionByVehicles(VehicleManager vm) {
        double sum = 0.0;
        java.util.Set<String> activeIds = getActiveVehicleIdSet();
        if (activeIds.isEmpty()) {
            return 0.0;
        }
        for (SimVehicle v : vm.getVehiclesCached()) {
            if (!activeIds.contains(v.getId())) {
                continue;
            }
            try {
                sum += org.eclipse.sumo.libtraci.Vehicle.getCO2Emission(v.getId());
            } catch (Exception e) {
                log.debug("Failed to read the CO2 emission for vehicle {}", v.getId(), e);
            }
        }
        return sum;
    }

    /**
     * Faster noise aggregation that sums over active vehicles instead of all edges.
     *
     * @param vm vehicle manager providing cached vehicles
     * @return total noise emission for active vehicles
     */
    public double getTotalNoiseEmissionByVehicles(VehicleManager vm) {
        double sum = 0.0;
        java.util.Set<String> activeIds = getActiveVehicleIdSet();
        if (activeIds.isEmpty()) {
            return 0.0;
        }
        for (SimVehicle v : vm.getVehiclesCached()) {
            if (!activeIds.contains(v.getId())) {
                continue;
            }
            try {
                sum += org.eclipse.sumo.libtraci.Vehicle.getNoiseEmission(v.getId());
            } catch (Exception e) {
                log.debug("Failed to read the noise emission for vehicle {}", v.getId(), e);
            }
        }
        return sum;
    }

    /**
     * Aggregated emissions with strategy selection.
     * If aggregateByVehicles=true, sum over vehicles; otherwise sum over all edges.
     *
     * @param cfg simulation configuration
     * @param vm  vehicle manager providing cached vehicles
     * @return total CO2 emission based on configured strategy
     */
    public double getTotalCO2Aggregated(sim.config.SimConfig cfg, VehicleManager vm) {
        if (cfg != null && cfg.isAggregateEmissionsByVehicles()) {
            return getTotalCO2EmissionByVehicles(vm);
        }
        return getTotalCO2Emission();
    }

    /**
     * Aggregated noise emissions with strategy selection.
     * If aggregateByVehicles=true, sum over vehicles; otherwise sum over all edges.
     *
     * @param cfg simulation configuration
     * @param vm  vehicle manager providing cached vehicles
     * @return total noise emission based on configured strategy
     */
    public double getTotalNoiseAggregated(sim.config.SimConfig cfg, VehicleManager vm) {
        if (cfg != null && cfg.isAggregateEmissionsByVehicles()) {
            return getTotalNoiseEmissionByVehicles(vm);
        }
        return getTotalNoiseEmission();
    }

    /**
     * Updates and returns the cumulative noise emissions over the full simulation
     * run.
     * 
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
     * Returns a map of the n edges with the highest CO2 emissions for the last
     * simulation step
     * 
     * @param n number of the n edges with the highest CO2 emissions to return
     * @return map of the n edges with the highest CO2 emissions, to their CO2
     *         emissions
     */
    public Map<String, Double> getTopNEdgesByCO2Emission(int n) {
        if (n < 0) {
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
     * Returns a map of the n edges with the highest Noise emissions for the last
     * simulation step
     * 
     * @param n number of the n edges with the highest Noise emissions to return
     * @return map of the n edges with the highest Noise emissions, to their Noise
     *         emissions
     */
    public Map<String, Double> getTopNEdgesByNoiseEmission(int n) {
        if (n < 0) {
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
     * Returns the total waiting time for all the lanes combined, so the total
     * waiting time in general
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

    /**
     * Returns a statistic by name using a small built-in dispatcher.
     *
     * @param statisticName name of the statistic (e.g. "average_speed")
     * @return computed statistic value
     */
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

    /**
     * Prints a standard set of statistics to stdout.
     *
     * @return reserved return value (currently always 0.0)
     */
    public double printAllStatistics() {
        log.info("Current Time: {}", getCurrentTime());
        log.info("Vehicle Count: {}", getVehicleCount());
        log.info("Average Speed: {}", getAverageSpeed());
        log.info("Total Distance Traveled: {}", getTotalDistanceTraveled());
        log.info("Total CO2 Emission: {}", getTotalCO2Emission());
        log.info("Total Noise Emission: {}", getTotalNoiseEmission());
        log.info("Total Waiting Time: {}", getTotalWaitingTime());
        log.info("Average Waiting Time per Vehicle: {}", getAverageWaitingTimePerVehicle());
        log.info("Leaderboard Statistics:");
        log.info("5 Fastest Vehicles : {}", getNVehiclesWithHighestSpeed(5));
        log.info("5 Most Crowded Lanes: {}", getTopNLanesByVehicleCount(5));
        log.info("5 Edges with Highest CO2 Emission: {}", getTopNEdgesByCO2Emission(5));
        log.info("5 Edges with Highest Noise Emission: {}", getTopNEdgesByNoiseEmission(5));
        log.info("5 Edges with Highest Vehicle Count: {}", getTopNEdgesByVehicleCount(5));
        return 0.0;
    }

    /**
     * Builds an export bundle that includes all available statistics in a single
     * pass.
     * Expensive edge/lane loops are shared to keep the export fast.
     *
     * @param topN how many items to include in "top" sections (>=1)
     * @return export bundle with sections ready for formatting
     */
    public StatsExportBundle buildExportBundle(int topN) {
        int safeTopN = Math.max(1, topN);
        StatsExportBundle bundle = new StatsExportBundle();

        List<SimVehicle> vehicles = getFilteredVehicles();
        int vehicleCount = vehicles.size();

        double totalSpeed = 0.0;
        double maxSpeed = 0.0;
        double minSpeed = Double.MAX_VALUE;
        int stoppedVehicles = 0;
        double totalDistance = 0.0;

        double minSpeedFilterMs = getMinSpeedFilter() / 3.6;
        double maxSpeedFilterMs = getMaxSpeedFilter() / 3.6;
        int vehiclesBetweenSpeed = 0;
        int vehiclesBelowSpeed = 0;
        int vehiclesExceedingSpeed = 0;

        Map<ColorFilter, Integer> colorCounts = new LinkedHashMap<>();
        colorCounts.put(ColorFilter.BLUE, 0);
        colorCounts.put(ColorFilter.RED, 0);
        colorCounts.put(ColorFilter.GREEN, 0);
        colorCounts.put(ColorFilter.YELLOW, 0);
        colorCounts.put(ColorFilter.ORANGE, 0);
        colorCounts.put(ColorFilter.NO_FILTER, 0);

        for (SimVehicle v : vehicles) {
            double speed = v.getSpeed();
            totalSpeed += speed;
            maxSpeed = Math.max(maxSpeed, speed);
            minSpeed = Math.min(minSpeed, speed);
            totalDistance += v.getDistance();
            if (speed < 0.1) {
                stoppedVehicles++;
            }
            if (speed >= minSpeedFilterMs && speed <= maxSpeedFilterMs) {
                vehiclesBetweenSpeed++;
            } else if (speed < minSpeedFilterMs) {
                vehiclesBelowSpeed++;
            } else if (speed > maxSpeedFilterMs) {
                vehiclesExceedingSpeed++;
            }

            org.eclipse.sumo.libtraci.TraCIColor vColor = v.getColor();
            if (vColor != null) {
                ColorFilter matched = matchColorToFilter(vColor);
                colorCounts.put(matched, colorCounts.get(matched) + 1);
            }
        }

        boolean filtersActive = getVehicleTypeFilter() != VehicleTypeFilter.ALL_TYPES
                || getColorFilter() != ColorFilter.NO_FILTER
                || getMinSpeedFilter() > 0
                || getMaxSpeedFilter() < 100;

        double averageSpeed = vehicleCount == 0 ? 0.0 : totalSpeed / vehicleCount;
        double averageDistance = vehicleCount == 0 ? 0.0 : totalDistance / vehicleCount;
        double averageSpeedOverTime = filtersActive
                ? averageSpeed
                : (averageSpeedHistory.isEmpty()
                        ? 0.0
                        : getAverageSpeedOverTime(Math.min(10, averageSpeedHistory.size())));

        if (vehicleCount == 0) {
            minSpeed = 0.0;
        }

        List<Double> speedValuesKmh = new ArrayList<>(vehicles.size());
        for (SimVehicle v : vehicles) {
            speedValuesKmh.add(v.getSpeed() * 3.6);
        }

        List<SimVehicle> sortedBySpeed = new ArrayList<>(vehicles);
        sortedBySpeed.sort((a, b) -> Double.compare(b.getSpeed(), a.getSpeed()));
        Map<String, Double> topFastestVehicles = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(safeTopN, sortedBySpeed.size()); i++) {
            SimVehicle v = sortedBySpeed.get(i);
            topFastestVehicles.put(v.getId(), v.getSpeed() * 3.6);
        }

        List<SimVehicle> sortedByDistance = new ArrayList<>(vehicles);
        sortedByDistance.sort((a, b) -> Double.compare(b.getDistance(), a.getDistance()));
        Map<String, Double> topDistanceVehicles = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(safeTopN, sortedByDistance.size()); i++) {
            SimVehicle v = sortedByDistance.get(i);
            topDistanceVehicles.put(v.getId(), v.getDistance() / 1000.0);
        }

        // Edge-based stats derived from filtered vehicles
        Map<String, Integer> vehicleCountsPerEdge = new HashMap<>();
        Map<String, Double> edgeSpeedSum = new HashMap<>();
        Map<String, Integer> edgeSpeedCount = new HashMap<>();
        Map<String, Double> travelTimePerEdge = new HashMap<>();
        Map<String, Double> co2EmissionPerEdge = new HashMap<>();
        Map<String, Double> noiseEmissionPerEdge = new HashMap<>();
        Map<String, Integer> congestionHotspots = new HashMap<>();
        double totalCO2 = 0.0;
        double totalNoise = 0.0;

        for (SimVehicle v : vehicles) {
            String edgeId = v.getRoadId();
            if (edgeId == null || edgeId.isBlank()) {
                continue;
            }
            vehicleCountsPerEdge.put(edgeId, vehicleCountsPerEdge.getOrDefault(edgeId, 0) + 1);
            edgeSpeedSum.put(edgeId, edgeSpeedSum.getOrDefault(edgeId, 0.0) + v.getSpeed());
            edgeSpeedCount.put(edgeId, edgeSpeedCount.getOrDefault(edgeId, 0) + 1);
            String displayName = getEdgeDisplayName(edgeId);
            congestionHotspots.put(displayName, congestionHotspots.getOrDefault(displayName, 0) + 1);
        }

        Map<String, Integer> averageSpeedByEdge = new HashMap<>();
        for (Map.Entry<String, Integer> entry : edgeSpeedCount.entrySet()) {
            String edgeId = entry.getKey();
            int count = entry.getValue();
            if (count == 0) {
                continue;
            }
            double avgSpeed = edgeSpeedSum.getOrDefault(edgeId, 0.0) / count;
            averageSpeedByEdge.put(edgeId, (int) avgSpeed);
        }

        for (String edgeId : vehicleCountsPerEdge.keySet()) {
            try {
                travelTimePerEdge.put(edgeId, Edge.getTraveltime(edgeId));
                co2EmissionPerEdge.put(edgeId, Edge.getCO2Emission(edgeId));
                noiseEmissionPerEdge.put(edgeId, Edge.getNoiseEmission(edgeId));
            } catch (Exception e) {
                log.debug("Failed to read edge stats for {}", edgeId, e);
            }
        }

        for (SimVehicle v : vehicles) {
            try {
                totalCO2 += org.eclipse.sumo.libtraci.Vehicle.getCO2Emission(v.getId());
                totalNoise += org.eclipse.sumo.libtraci.Vehicle.getNoiseEmission(v.getId());
            } catch (Exception e) {
                log.debug("Failed to read emissions for vehicle {}", v.getId(), e);
            }
        }

        double averageVehiclesPerEdge = vehicleCountsPerEdge.isEmpty()
                ? 0.0
                : vehicleCountsPerEdge.values().stream().mapToInt(Integer::intValue).average().orElse(0.0);
        double averageCarsPerEdge = averageVehiclesPerEdge;

        Map<String, Integer> vehicleCountsPerEdgeCached = new HashMap<>(vehicleCountsPerEdge);
        double averageVehiclesPerEdgeCached = averageVehiclesPerEdge;

        Map<String, Integer> congestionHotspotsCached = new LinkedHashMap<>(congestionHotspots);

        Map<String, Integer> vehicleCountsPerEdgeNamed = mapEdgeKeys(vehicleCountsPerEdge);
        Map<String, Integer> vehicleCountsPerEdgeCachedNamed = mapEdgeKeys(vehicleCountsPerEdgeCached);
        Map<String, Integer> averageSpeedByEdgeNamed = mapEdgeKeys(averageSpeedByEdge);
        Map<String, Double> travelTimePerEdgeNamed = mapEdgeKeys(travelTimePerEdge);
        Map<String, Double> co2EmissionPerEdgeNamed = mapEdgeKeys(co2EmissionPerEdge);
        Map<String, Double> noiseEmissionPerEdgeNamed = mapEdgeKeys(noiseEmissionPerEdge);

        Map<String, Integer> topEdgesByVehicleCount = topNByValue(vehicleCountsPerEdgeNamed, safeTopN);
        Map<String, Double> topEdgesByCO2 = topNByValue(co2EmissionPerEdgeNamed, safeTopN);
        Map<String, Double> topEdgesByNoise = topNByValue(noiseEmissionPerEdgeNamed, safeTopN);

        // Lane-based stats derived from filtered vehicles
        Map<String, Integer> vehicleCountsPerLane = new HashMap<>();
        Map<String, Double> travelTimePerLane = new HashMap<>();
        double totalWaitingTime = 0.0;
        boolean hasWaitingTime = false;
        for (SimVehicle v : vehicles) {
            String laneId = v.getLaneId();
            if (laneId == null || laneId.isBlank()) {
                continue;
            }
            vehicleCountsPerLane.put(laneId, vehicleCountsPerLane.getOrDefault(laneId, 0) + 1);
            if (v.getWaitingTime() != null) {
                totalWaitingTime += v.getWaitingTime();
                hasWaitingTime = true;
            }
        }
        double totalTravelTimeAllLanes = 0.0;
        for (String laneId : vehicleCountsPerLane.keySet()) {
            try {
                double laneTravelTime = Lane.getTraveltime(laneId);
                travelTimePerLane.put(laneId, laneTravelTime);
                totalTravelTimeAllLanes += laneTravelTime;
                if (!hasWaitingTime) {
                    totalWaitingTime += Lane.getWaitingTime(laneId);
                }
            } catch (Exception e) {
                log.debug("Failed to read lane stats for {}", laneId, e);
            }
        }
        Map<String, Integer> vehicleCountsPerLaneNamed = mapLaneKeys(vehicleCountsPerLane);
        Map<String, Double> travelTimePerLaneNamed = mapLaneKeys(travelTimePerLane);
        Map<String, Integer> topLanesByVehicleCount = topNByValue(vehicleCountsPerLaneNamed, safeTopN);

        double averageWaitingTime = vehicleCount == 0 ? 0.0 : totalWaitingTime / vehicleCount;

        double avgTravelTime = getAvgTravelTime();
        double maxTravelTime = getMaxTravelTime();
        double minTravelTime = getMinTravelTime();
        double lastTravelTime = getLastCompletedRouteTravelTime();

        double totalCO2ByVehicles = totalCO2;
        double totalNoiseByVehicles = totalNoise;
        double totalCO2Aggregated = filtersActive ? totalCO2 : getTotalCO2Aggregated(config, vehicleManager);
        double totalNoiseAggregated = filtersActive ? totalNoise : getTotalNoiseAggregated(config, vehicleManager);

        Map<String, Object> coreStats = new LinkedHashMap<>();
        coreStats.put("simTime_s", getCurrentTime());
        coreStats.put("vehicleCount", vehicleCount);
        coreStats.put("averageSpeed_ms", averageSpeed);
        coreStats.put("averageSpeed_kmh", averageSpeed * 3.6);
        coreStats.put("averageSpeedOverLastSteps_ms", averageSpeedOverTime);
        coreStats.put("minSpeed_ms", minSpeed);
        coreStats.put("maxSpeed_ms", maxSpeed);
        coreStats.put("stoppedVehicles", stoppedVehicles);
        coreStats.put("stoppedVehiclesPercent", vehicleCount == 0 ? 0.0 : (stoppedVehicles * 100.0) / vehicleCount);
        coreStats.put("totalDistance_m", totalDistance);
        coreStats.put("averageDistance_m", averageDistance);
        coreStats.put("averageVehiclesPerEdge", averageVehiclesPerEdge);
        coreStats.put("averageVehiclesPerEdgeCached", averageVehiclesPerEdgeCached);
        coreStats.put("averageCarsPerEdge", averageCarsPerEdge);

        Map<String, Object> speedRangeStats = new LinkedHashMap<>();
        speedRangeStats.put("minSpeedFilter_kmh", getMinSpeedFilter());
        speedRangeStats.put("maxSpeedFilter_kmh", getMaxSpeedFilter());
        speedRangeStats.put("vehiclesBetweenSpeedFilter", vehiclesBetweenSpeed);
        speedRangeStats.put("vehiclesBetweenSpeedFilterPercent",
                vehicleCount == 0 ? 0.0 : (vehiclesBetweenSpeed * 100.0) / vehicleCount);
        speedRangeStats.put("vehiclesBelowMinSpeedFilter", vehiclesBelowSpeed);
        speedRangeStats.put("vehiclesBelowMinSpeedFilterPercent",
                vehicleCount == 0 ? 0.0 : (vehiclesBelowSpeed * 100.0) / vehicleCount);
        speedRangeStats.put("vehiclesExceedingMaxSpeedFilter", vehiclesExceedingSpeed);
        speedRangeStats.put("vehiclesExceedingMaxSpeedFilterPercent",
                vehicleCount == 0 ? 0.0 : (vehiclesExceedingSpeed * 100.0) / vehicleCount);

        Map<String, Object> travelStats = new LinkedHashMap<>();
        travelStats.put("totalTravelTimeAllLanes_s", totalTravelTimeAllLanes);
        travelStats.put("avgTravelTime_s", avgTravelTime);
        travelStats.put("maxTravelTime_s", maxTravelTime);
        travelStats.put("minTravelTime_s", minTravelTime);
        travelStats.put("lastCompletedRouteTravelTime_s", lastTravelTime);

        Map<String, Object> waitingStats = new LinkedHashMap<>();
        waitingStats.put("totalWaitingTime_s", totalWaitingTime);
        waitingStats.put("averageWaitingTimePerVehicle_s", averageWaitingTime);

        Map<String, Object> emissionsStats = new LinkedHashMap<>();
        emissionsStats.put("totalCO2Emission_mg_s", totalCO2);
        emissionsStats.put("totalCO2EmissionByVehicles_mg_s", totalCO2ByVehicles);
        emissionsStats.put("totalCO2Aggregated_mg_s", totalCO2Aggregated);
        emissionsStats.put("totalNoiseEmission", totalNoise);
        emissionsStats.put("totalNoiseEmissionByVehicles", totalNoiseByVehicles);
        emissionsStats.put("totalNoiseAggregated", totalNoiseAggregated);

        bundle.addSection("Core Statistics", coreStats);
        bundle.addSection("Speed Filter Breakdown", speedRangeStats);
        bundle.addSection("Vehicle Color Counts", colorCounts);
        bundle.addSection("Top Fastest Vehicles (km/h)", topFastestVehicles);
        bundle.addSection("Top Vehicles by Distance (km)", topDistanceVehicles);
        bundle.addSection("Travel Time Statistics", travelStats);
        bundle.addSection("Waiting Time Statistics", waitingStats);

        bundle.addSection("Vehicle Counts Per Lane", vehicleCountsPerLaneNamed);
        bundle.addSection("Travel Time Per Lane", travelTimePerLaneNamed);
        bundle.addSection("Top Lanes by Vehicle Count", topLanesByVehicleCount);

        bundle.addSection("Vehicle Counts Per Edge", vehicleCountsPerEdgeNamed);
        bundle.addSection("Vehicle Counts Per Edge (Cached)", vehicleCountsPerEdgeCachedNamed);
        bundle.addSection("Congestion Hotspots", congestionHotspots);
        bundle.addSection("Congestion Hotspots (Cached)", congestionHotspotsCached);
        bundle.addSection("Average Speed by Edge (m/s)", averageSpeedByEdgeNamed);
        bundle.addSection("Travel Time Per Edge", travelTimePerEdgeNamed);
        bundle.addSection("Top Edges by Vehicle Count", topEdgesByVehicleCount);

        bundle.addSection("Emissions Summary", emissionsStats);
        bundle.addSection("CO2 Emission Per Edge", co2EmissionPerEdgeNamed);
        bundle.addSection("Noise Emission Per Edge", noiseEmissionPerEdgeNamed);
        bundle.addSection("Top Edges by CO2 Emission", topEdgesByCO2);
        bundle.addSection("Top Edges by Noise Emission", topEdgesByNoise);

        bundle.addSection("Filtered Statistics", generateFilteredStatistics());

        return bundle;
    }

    private static <T extends Number> Map<String, T> topNByValue(Map<String, T> source, int n) {
        List<Map.Entry<String, T>> list = new ArrayList<>(source.entrySet());
        list.sort((a, b) -> Double.compare(b.getValue().doubleValue(), a.getValue().doubleValue()));
        Map<String, T> result = new LinkedHashMap<>();
        for (int i = 0; i < n && i < list.size(); i++) {
            Map.Entry<String, T> entry = list.get(i);
            result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private <T> Map<String, T> mapEdgeKeys(Map<String, T> source) {
        Map<String, T> result = new LinkedHashMap<>();
        for (Map.Entry<String, T> entry : source.entrySet()) {
            String displayName = getEdgeDisplayName(entry.getKey());
            result.put(displayName, entry.getValue());
        }
        return result;
    }

    private <T> Map<String, T> mapLaneKeys(Map<String, T> source) {
        Map<String, T> result = new LinkedHashMap<>();
        for (Map.Entry<String, T> entry : source.entrySet()) {
            String laneId = entry.getKey();
            String displayName = resolveLaneDisplayName(laneId);
            result.put(displayName, entry.getValue());
        }
        return result;
    }

    private String resolveLaneDisplayName(String laneId) {
        if (laneId == null)
            return null;
        String edgeId = null;
        try {
            edgeId = Lane.getEdgeID(laneId);
        } catch (Exception ignore) {
            // fallback below
        }
        if (edgeId == null || edgeId.isBlank()) {
            int underscore = laneId.lastIndexOf('_');
            if (underscore > 0) {
                edgeId = laneId.substring(0, underscore);
            } else {
                edgeId = laneId;
            }
        }
        String edgeName = getEdgeDisplayName(edgeId);
        return edgeName + " [" + laneId + "]";
    }

    /**
     * Generates comprehensive statistics for the currently filtered vehicles.
     * Uses the active filter state (vehicle type, color, speed range) to compute
     * statistics
     * only for vehicles that match the current filters.
     * 
     * @return Map containing all important statistics for filtered vehicles:
     *         - vehicleCount: number of vehicles matching filters
     *         - averageSpeed_ms: average speed in m/s (logic from
     *         getAverageSpeed())
     *         - averageSpeed_kmh: average speed in km/h
     *         - totalDistance_m: total distance traveled in meters (logic from
     *         getTotalDistanceTraveled())
     *         - averageDistance_m: average distance per vehicle in meters
     *         - maxSpeed_ms: maximum speed in m/s
     *         - minSpeed_ms: minimum speed in m/s
     *         - stoppedVehicles: number of vehicles with speed {@code < 0.1 m/s}
     *         - fastestVehicles: Map of top 5 fastest vehicle IDs with their speeds
     *         in km/h
     *         - highestDistanceVehicles: Map of top 5 vehicles by distance with
     *         their distances in km
     */
    public Map<String, Object> generateFilteredStatistics() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // Get filtered vehicles based on current filter settings
        List<SimVehicle> filteredVehicles = getFilteredVehicles();
        int count = filteredVehicles.size();

        stats.put("vehicleCount", count);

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
            totalDistance += v.getDistance();
        }
        stats.put("totalDistance_m", totalDistance);
        stats.put("averageDistance_m", totalDistance / count);

        // Get fastest vehicles with their speeds (same logic as
        // getNVehiclesWithHighestSpeed())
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
            return Double.compare(b.getDistance(), a.getDistance());
        });
        Map<String, Double> highestDistanceVehiclesMap = new LinkedHashMap<>();
        for (int i = 0; i < Math.min(5, sortedByDistance.size()); i++) {
            SimVehicle v = sortedByDistance.get(i);
            highestDistanceVehiclesMap.put(v.getId(), v.getDistance() / 1000.0); // Convert to km
        }
        stats.put("highestDistanceVehicles", highestDistanceVehiclesMap);

        return stats;
    }

}
