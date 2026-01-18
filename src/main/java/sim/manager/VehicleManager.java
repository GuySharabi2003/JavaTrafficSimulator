package sim.manager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.Constants;
import org.eclipse.sumo.libtraci.ContextSubscriptionResults;
import org.eclipse.sumo.libtraci.IntVector;
import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.SubscriptionResults;
import org.eclipse.sumo.libtraci.TraCIColor;
import org.eclipse.sumo.libtraci.TraCIDouble;
import org.eclipse.sumo.libtraci.TraCIInt;
import org.eclipse.sumo.libtraci.TraCINextTLSData;
import org.eclipse.sumo.libtraci.TraCINextTLSDataVectorWrapped;
import org.eclipse.sumo.libtraci.TraCINextTLSVector;
import org.eclipse.sumo.libtraci.TraCIPosition;
import org.eclipse.sumo.libtraci.TraCIResult;
import org.eclipse.sumo.libtraci.TraCIResults;
import org.eclipse.sumo.libtraci.TraCIString;
import org.eclipse.sumo.libtraci.Vehicle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.model.SimVehicle;

/**
 * High-level abstraction layer for accessing and controlling vehicles via
 * libtraci.
 * 
 * This manager provides:
 * - A cached snapshot of all vehicles per simulation tick
 * - Lightweight vehicle snapshots for visualization and control
 * - Full vehicle objects with extended statistic data
 * - Filtering and query methods
 * - Live vehicle control (add, remove, speed, routing)
 */
public class VehicleManager {
    private static final Logger log = LoggerFactory.getLogger(VehicleManager.class);
    private static final String SIM_CONTEXT_ID = "sim";
    private static final double CONTEXT_RADIUS = 1.0e9;
    private static final long STALE_TICK_GRACE = 5L;
    private static final int[] CONTEXT_VARS = {
            Constants.VAR_POSITION,
            Constants.VAR_SPEED,
            Constants.VAR_ANGLE,
            Constants.VAR_LANE_ID,
            Constants.VAR_ROAD_ID,
            Constants.VAR_LANE_INDEX,
            Constants.VAR_ROUTE_ID,
            Constants.VAR_TYPE,
            Constants.VAR_COLOR,
            Constants.VAR_LENGTH,
            Constants.VAR_WIDTH,
            Constants.VAR_DISTANCE,
            Constants.VAR_NEXT_TLS
    };
    private final Object contextSubscriptionLock = new Object();
    private volatile boolean contextSubscribed = false;
    private volatile IntVector contextSubscriptionVars = null;

    /**
     * Sets all supported attributes for a vehicle type via TraCI, if they are
     * present in the map.
     * 
     * @param typeId Vehicle type ID
     * @param attrs  Map with attribute names and values (e.g. from
     *               vehicleTypes.add.xml)
     */
    public void setVehicleTypeAttributesFromMap(String typeId, java.util.Map<String, String> attrs) {
        if (attrs == null)
            return;
        try {
            if (attrs.containsKey("length")) {
                double length = Double.parseDouble(attrs.get("length"));
                org.eclipse.sumo.libtraci.Vehicle.setLength(typeId, length);
            }
            if (attrs.containsKey("width")) {
                double width = Double.parseDouble(attrs.get("width"));
                org.eclipse.sumo.libtraci.Vehicle.setWidth(typeId, width);
            }
            if (attrs.containsKey("maxSpeed")) {
                double maxSpeed = Double.parseDouble(attrs.get("maxSpeed"));
                org.eclipse.sumo.libtraci.Vehicle.setMaxSpeed(typeId, maxSpeed);
            }
            if (attrs.containsKey("accel")) {
                double accel = Double.parseDouble(attrs.get("accel"));
                org.eclipse.sumo.libtraci.Vehicle.setAccel(typeId, accel);
            }
            if (attrs.containsKey("decel")) {
                double decel = Double.parseDouble(attrs.get("decel"));
                org.eclipse.sumo.libtraci.Vehicle.setDecel(typeId, decel);
            }
            if (attrs.containsKey("minGap")) {
                double minGap = Double.parseDouble(attrs.get("minGap"));
                org.eclipse.sumo.libtraci.Vehicle.setMinGap(typeId, minGap);
            }
            if (attrs.containsKey("emergencyDecel")) {
                double emergencyDecel = Double.parseDouble(attrs.get("emergencyDecel"));
                org.eclipse.sumo.libtraci.Vehicle.setEmergencyDecel(typeId, emergencyDecel);
            }
            if (attrs.containsKey("tau")) {
                double tau = Double.parseDouble(attrs.get("tau"));
                org.eclipse.sumo.libtraci.Vehicle.setTau(typeId, tau);
            }
            if (attrs.containsKey("imperfection")) {
                double imperfection = Double.parseDouble(attrs.get("imperfection"));
                org.eclipse.sumo.libtraci.Vehicle.setImperfection(typeId, imperfection);
            }
            if (attrs.containsKey("vehicleClass")) {
                org.eclipse.sumo.libtraci.Vehicle.setVehicleClass(typeId, attrs.get("vehicleClass"));
            }
            if (attrs.containsKey("emissionClass")) {
                org.eclipse.sumo.libtraci.Vehicle.setEmissionClass(typeId, attrs.get("emissionClass"));
            }
            if (attrs.containsKey("shape")) {
                org.eclipse.sumo.libtraci.Vehicle.setShapeClass(typeId, attrs.get("shape"));
            }
            // Weitere Attribute können nach Bedarf ergänzt werden
        } catch (Exception e) {
            log.error("Could not set attributes for type {}: {}", typeId, e.getMessage());
        }
    }

    // =====================================================
    // =============== VEHICLE SNAPSHOT CACHE ==============
    // =====================================================

    /**
     * Cached list of vehicles for the current simulation tick.
     * This avoids expensive repeated libtraci calls.
     */
    private volatile List<SimVehicle> cachedVehiclesView = Collections.emptyList();

    private final Map<String, SimVehicle> vehiclePool = new java.util.HashMap<>(16384);
    private long updateSequence = 0L;

    // Caches to reduce repeated TraCI calls for mostly-static properties
    private final java.util.Map<String, org.eclipse.sumo.libtraci.TraCIColor> vehicleColorCache = new java.util.HashMap<>();
    private final java.util.Map<String, Long> vehicleColorLastTick = new java.util.HashMap<>();
    private final java.util.Map<String, Double> vehicleLengthCache = new java.util.HashMap<>();
    private final java.util.Map<String, Double> vehicleWidthCache = new java.util.HashMap<>();
    private final java.util.Map<String, String> vehicleTypeCache = new java.util.HashMap<>();
    private final java.util.Map<String, String> nextTlsInfoCache = new java.util.HashMap<>();
    private final java.util.Map<String, Long> nextTlsInfoLastTick = new java.util.HashMap<>();

    /**
     * Updates the internal vehicle cache.
     * This method must be called exactly once per simulation step.
     */
    public synchronized void updateCache() {
        getVehiclesFromContextResults(-1L, null);
    }

    /**
     * Optimized cache update using tick and configuration.
     * Reduces repeated TraCI calls for static properties and throttles nextTLS
     * queries.
     *
     * @param currentTick current global tick from controller
     * @param config      simulation configuration with optimization parameters
     */
    public synchronized void updateCache(long currentTick, sim.config.SimConfig config) {
        getVehiclesOptimized(currentTick, config);
    }

    /**
     * Returns the cached vehicle list of the current simulation step.
     *
     * @return snapshot list of vehicles (never null)
     */
    public List<SimVehicle> getVehiclesCached() {
        return cachedVehiclesView;
    }

    /**
     * Clears the internal cache.
     * Can be used when restarting or resetting the simulation.
     */
    public synchronized void clearCache() {
        cachedVehiclesView = Collections.emptyList();
        vehiclePool.clear();
        vehicleColorCache.clear();
        vehicleColorLastTick.clear();
        vehicleLengthCache.clear();
        vehicleWidthCache.clear();
        vehicleTypeCache.clear();
        nextTlsInfoCache.clear();
        nextTlsInfoLastTick.clear();
        contextSubscribed = false;
        updateSequence = 0L;
    }

    // =====================================================
    // =============== BASIC VEHICLE SNAPSHOT ===============
    // =====================================================

    /**
     * Returns the cached vehicle list of the current simulation step.
     * The cache is refreshed exclusively via {@link #updateCache()}.
     *
     * @return list of vehicles for the current simulation step
     */
    public List<SimVehicle> getVehicles() {
        return cachedVehiclesView;
    }

    /**
     * Optimized snapshot builder that caches mostly-static properties and throttles
     * nextTLS queries.
     */
    private java.util.List<SimVehicle> getVehiclesOptimized(long currentTick, sim.config.SimConfig config) {
        return getVehiclesFromContextResults(currentTick, config);
    }

    // =====================================================
    // =============== FULL VEHICLE WITH STATISTICS =========
    // =====================================================

    /**
     * Returns a full {@link SimVehicle} object including extended
     * statistical and emission data.
     *
     * This method executes multiple TraCI calls and should only be used
     * when detailed data is explicitly required.
     *
     * @param id the vehicle ID
     * @return full vehicle object or null if an error occurred
     */
    public SimVehicle getFullVehicleById(String id) {
        TraCIResults results = getVehicleResultsFromContext(id);
        if (results == null) {
            return null;
        }
        TraCIPosition pos = getPositionResult(results);
        if (pos == null) {
            return null;
        }

        double speed = getDoubleResult(results, Constants.VAR_SPEED, 0.0);
        String roadId = getStringResult(results, Constants.VAR_ROAD_ID, null);
        String laneId = getStringResult(results, Constants.VAR_LANE_ID, null);
        int laneIdx = getIntResult(results, Constants.VAR_LANE_INDEX, 0);
        String routeId = getStringResult(results, Constants.VAR_ROUTE_ID, null);
        String typeId = getStringResult(results, Constants.VAR_TYPE, null);
        TraCIColor color = getColorResult(results, Constants.VAR_COLOR);
        double length = getDoubleResult(results, Constants.VAR_LENGTH, 0.0);
        double width = getDoubleResult(results, Constants.VAR_WIDTH, 0.0);
        double angle = getDoubleResult(results, Constants.VAR_ANGLE, 0.0);
        String tlsInfo = formatNextTlsInfo(getResult(results, Constants.VAR_NEXT_TLS));
        double distance = getDoubleResult(results, Constants.VAR_DISTANCE, 0.0);

        return new SimVehicle(
                id,
                pos.getX(),
                pos.getY(),
                speed,
                roadId,
                laneId,
                laneIdx,
                routeId,
                typeId,
                color,
                length,
                width,
                angle,
                tlsInfo,
                distance);
    }

    // =====================================================
    // =============== TRAFFIC LIGHT INFORMATION ============
    // =====================================================

    /**
     * Formats the next traffic light info result into a readable string.
     *
     * @param result TraCI result for next TLS
     * @return formatted summary or null
     */
    private String formatNextTlsInfo(TraCIResult result) {
        if (result instanceof TraCINextTLSDataVectorWrapped wrapped) {
            TraCINextTLSVector tlsVec = wrapped.getValue();
            if (tlsVec != null && !tlsVec.isEmpty()) {
                TraCINextTLSData first = tlsVec.get(0);
                return String.format(
                        "tls=%s index=%d dist=%.1f state=%c",
                        first.getId(),
                        first.getTlIndex(),
                        first.getDist(),
                        first.getState());
            }
        }
        return null;
    }

    // =====================================================
    // ===================== FILTER METHODS =================
    // =====================================================

    /**
     * Returns a vehicle with the given ID from the current cache.
     */
    public SimVehicle getVehicleById(String id) {
        for (SimVehicle v : getVehiclesCached()) {
            if (v.getId().equals(id))
                return v;
        }
        return null;
    }

    /**
     * Returns all vehicles currently on a given edge.
     */
    public List<SimVehicle> getVehiclesOnEdge(String edgeId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (edgeId.equals(v.getRoadId()))
                result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles on a specific lane.
     */
    public List<SimVehicle> getVehiclesOnLane(String laneId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (laneId.equals(v.getLaneId()))
                result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles of a specific type.
     */
    public List<SimVehicle> getVehiclesByType(String typeId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (typeId.equals(v.getTypeID()))
                result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles driving slower than a given speed threshold.
     */
    public List<SimVehicle> getSlowVehicles(double speedThreshold) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (v.getSpeed() < speedThreshold)
                result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles that are currently stopped.
     */
    public List<SimVehicle> getStoppedVehicles() {
        return getSlowVehicles(0.01);
    }

    /**
     * Returns all vehicles inside a rectangular area.
     */
    public List<SimVehicle> getVehiclesInArea(double minX, double minY, double maxX, double maxY) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (v.getX() >= minX && v.getX() <= maxX
                    && v.getY() >= minY && v.getY() <= maxY) {
                result.add(v);
            }
        }
        return result;
    }

    // =====================================================
    // ===================== LIVE CONTROL ===================
    // =====================================================

    /**
     * Adds a new vehicle dynamically during the simulation.
     */
    public void addLiveVehicle(String vehId, String routeId, String typeId, double depart) {
        Vehicle.add(vehId, routeId, typeId, Double.toString(depart));
    }

    /**
     * Removes a vehicle from the simulation.
     */
    public void removeVehicle(String vehId) {
        try {
            Vehicle.remove(vehId);
        } catch (Exception e) {
            log.debug("Failed to remove vehicle {}", vehId, e);
        }
    }

    /**
     * Sets a fixed speed for a vehicle.
     */
    public void setVehicleSpeed(String vehId, double speed) {
        try {
            Vehicle.setSpeed(vehId, speed);
        } catch (Exception e) {
            log.debug("Failed to set speed for vehicle {} to {}", vehId, speed, e);
        }
    }

    /**
     * Stops a vehicle by setting its speed to zero.
     */
    public void stopVehicle(String vehId) {
        setVehicleSpeed(vehId, 0.0);
    }

    /**
     * Releases a previously stopped vehicle.
     */
    public void resumeVehicle(String vehId) {
        setVehicleSpeed(vehId, -1.0);
    }

    /**
     * Changes the route of a vehicle during runtime.
     */
    public void changeVehicleRoute(String vehId, String newRouteId) {
        try {
            Vehicle.setRouteID(vehId, newRouteId);
        } catch (Exception e) {
            log.debug("Failed to change route for vehicle {} to {}", vehId, newRouteId, e);
        }
    }

    public void setVehicleColor(String vehId, double r, double g, double b, double a) {
        try {
            // r,g,b,a kommen 0–1 rein → auf 0–255 skalieren und in int casten
            int ri = (int) Math.round(r * 255.0);
            int gi = (int) Math.round(g * 255.0);
            int bi = (int) Math.round(b * 255.0);
            int ai = (int) Math.round(a * 255.0);

            org.eclipse.sumo.libtraci.TraCIColor color = new org.eclipse.sumo.libtraci.TraCIColor(ri, gi, bi, ai);
            org.eclipse.sumo.libtraci.Vehicle.setColor(vehId, color);
        } catch (Exception e) {
            log.debug("Failed to set color for vehicle {}", vehId, e);
        }
    }

    // =====================================================
    // ===================== VEHICLE IDS ====================
    // =====================================================

    /**
     * Returns the IDs of all vehicles currently present in the simulation.
     */
    public List<String> getAllVehicleIds() {
        List<String> vehicleIds = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            vehicleIds.add(v.getId());
        }
        return vehicleIds;
    }

    private java.util.List<SimVehicle> getVehiclesFromContextResults(long currentTick,
            sim.config.SimConfig config) {
        ContextSubscriptionResults contextResults = fetchContextResults();
        if (contextResults == null || contextResults.isEmpty()) {
            return cachedVehiclesView;
        }

        SubscriptionResults vehicleResults = extractVehicleResults(contextResults);
        if (vehicleResults == null || vehicleResults.isEmpty()) {
            return cachedVehiclesView;
        }

        ArrayList<SimVehicle> vehicleBuffer = new ArrayList<>(vehicleResults.size());
        updateSequence = (currentTick >= 0) ? currentTick : (updateSequence + 1);
        boolean cacheStatics = config != null && config.isCacheVehicleStaticProps();
        int tlsPeriod = config != null ? config.getNextTlsInfoUpdatePeriod() : 1;
        int colorPeriod = config != null ? config.getVehicleColorUpdatePeriod() : 1;
        long tick = Math.max(0L, updateSequence);
        java.util.Set<String> seenIds = new java.util.HashSet<>(Math.max(16, vehicleResults.size() * 2));

        for (Map.Entry<String, TraCIResults> entry : vehicleResults.entrySet()) {
            String id = entry.getKey();
            TraCIResults results = entry.getValue();
            if (results == null) {
                continue;
            }
            seenIds.add(id);

            TraCIPosition pos = getPositionResult(results);
            if (pos == null) {
                continue;
            }

            double speed = getDoubleResult(results, Constants.VAR_SPEED, 0.0);
            String roadId = getStringResult(results, Constants.VAR_ROAD_ID, null);
            String laneId = getStringResult(results, Constants.VAR_LANE_ID, null);
            int laneIdx = getIntResult(results, Constants.VAR_LANE_INDEX, 0);
            String routeId = getStringResult(results, Constants.VAR_ROUTE_ID, null);

            String typeId = vehicleTypeCache.get(id);
            if (!cacheStatics || typeId == null) {
                typeId = getStringResult(results, Constants.VAR_TYPE, null);
                if (cacheStatics && typeId != null) {
                    vehicleTypeCache.put(id, typeId);
                }
            }

            double length;
            Double cachedLen = vehicleLengthCache.get(id);
            if (cacheStatics && cachedLen != null) {
                length = cachedLen;
            } else {
                length = getDoubleResult(results, Constants.VAR_LENGTH, 0.0);
                if (cacheStatics) {
                    vehicleLengthCache.put(id, length);
                }
            }

            double width;
            Double cachedWid = vehicleWidthCache.get(id);
            if (cacheStatics && cachedWid != null) {
                width = cachedWid;
            } else {
                width = getDoubleResult(results, Constants.VAR_WIDTH, 0.0);
                if (cacheStatics) {
                    vehicleWidthCache.put(id, width);
                }
            }

            double angle = getDoubleResult(results, Constants.VAR_ANGLE, 0.0);

            TraCIColor colorObj = vehicleColorCache.get(id);
            Long lastColorTick = vehicleColorLastTick.get(id);
            boolean refreshColor = (!cacheStatics) || (colorObj == null) || (lastColorTick == null)
                    || (tick - lastColorTick >= Math.max(1, colorPeriod));
            if (refreshColor) {
                colorObj = getColorResult(results, Constants.VAR_COLOR);
                vehicleColorCache.put(id, colorObj);
                vehicleColorLastTick.put(id, tick);
            }

            String tlsInfo = nextTlsInfoCache.get(id);
            Long lastTick = nextTlsInfoLastTick.get(id);
            boolean refreshTls = (lastTick == null) || (tick - lastTick >= Math.max(1, tlsPeriod));
            if (refreshTls) {
                tlsInfo = formatNextTlsInfo(getResult(results, Constants.VAR_NEXT_TLS));
                nextTlsInfoCache.put(id, tlsInfo);
                nextTlsInfoLastTick.put(id, tick);
            }

            double distance = getDoubleResult(results, Constants.VAR_DISTANCE, 0.0);

            SimVehicle v = vehiclePool.get(id);
            if (v == null) {
                v = new SimVehicle(
                        id,
                        pos.getX(),
                        pos.getY(),
                        speed,
                        roadId,
                        laneId,
                        laneIdx,
                        routeId,
                        typeId,
                        colorObj,
                        length,
                        width,
                        angle,
                        tlsInfo,
                        distance);
                vehiclePool.put(id, v);
            }

            v.update(
                    pos.getX(),
                    pos.getY(),
                    speed,
                    roadId,
                    laneId,
                    laneIdx,
                    routeId,
                    typeId,
                    colorObj,
                    length,
                    width,
                    angle,
                    tlsInfo,
                    null,
                    null,
                    null,
                    null,
                    distance,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    updateSequence);

            vehicleBuffer.add(v);
        }

        if (STALE_TICK_GRACE > 0) {
            for (Map.Entry<String, SimVehicle> entry : vehiclePool.entrySet()) {
                String id = entry.getKey();
                SimVehicle v = entry.getValue();
                if (!seenIds.contains(id) && (updateSequence - v.getLastSeenTick()) <= STALE_TICK_GRACE) {
                    vehicleBuffer.add(v);
                }
            }
        }

        removeStaleVehicles(updateSequence);
        cachedVehiclesView = Collections.unmodifiableList(vehicleBuffer);
        return cachedVehiclesView;
    }

    /**
     * Removes vehicles from the pool that have not been seen within the grace
     * period.
     *
     * @param seenTick current tick used for staleness comparison
     */
    private void removeStaleVehicles(long seenTick) {
        if (vehiclePool.isEmpty()) {
            return;
        }
        java.util.Iterator<Map.Entry<String, SimVehicle>> iterator = vehiclePool.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, SimVehicle> entry = iterator.next();
            if (seenTick - entry.getValue().getLastSeenTick() > STALE_TICK_GRACE) {
                iterator.remove();
                vehicleColorCache.remove(entry.getKey());
                vehicleColorLastTick.remove(entry.getKey());
                vehicleLengthCache.remove(entry.getKey());
                vehicleWidthCache.remove(entry.getKey());
                vehicleTypeCache.remove(entry.getKey());
                nextTlsInfoCache.remove(entry.getKey());
                nextTlsInfoLastTick.remove(entry.getKey());
            }
        }
    }

    /**
     * Ensures a context subscription is registered for vehicle data.
     */
    private void ensureContextSubscription() {
        if (contextSubscribed) {
            return;
        }
        synchronized (contextSubscriptionLock) {
            if (contextSubscribed) {
                return;
            }
            try {
                if (contextSubscriptionVars == null) {
                    contextSubscriptionVars = buildContextSubscriptionVars();
                }
                Simulation.subscribeContext(SIM_CONTEXT_ID, Vehicle.getDOMAIN_ID(), CONTEXT_RADIUS,
                        contextSubscriptionVars);
                contextSubscribed = true;
            } catch (Exception first) {
                try {
                    if (contextSubscriptionVars == null) {
                        contextSubscriptionVars = buildContextSubscriptionVars();
                    }
                    Simulation.subscribeContext("", Vehicle.getDOMAIN_ID(), CONTEXT_RADIUS, contextSubscriptionVars);
                    contextSubscribed = true;
                } catch (Exception second) {
                    log.warn("Failed to subscribe to vehicle context results", second);
                }
            }
        }
    }

    /**
     * Fetches context subscription results from TraCI.
     *
     * @return context subscription results (empty on error)
     */
    private ContextSubscriptionResults fetchContextResults() {
        ensureContextSubscription();
        try {
            return Simulation.getAllContextSubscriptionResults();
        } catch (Exception e) {
            log.debug("Context subscription results unavailable", e);
            return new ContextSubscriptionResults();
        }
    }

    /**
     * Extracts vehicle subscription results from the context map.
     *
     * @param contextResults context subscription results
     * @return vehicle results or null if absent
     */
    private SubscriptionResults extractVehicleResults(ContextSubscriptionResults contextResults) {
        SubscriptionResults results = contextResults.get(SIM_CONTEXT_ID);
        if (results != null) {
            return results;
        }
        if (!contextResults.isEmpty()) {
            return contextResults.entrySet().iterator().next().getValue();
        }
        return null;
    }

    /**
     * Returns TraCI results for a given vehicle ID from context results.
     *
     * @param id vehicle ID
     * @return TraCI results or null
     */
    private TraCIResults getVehicleResultsFromContext(String id) {
        ContextSubscriptionResults contextResults = fetchContextResults();
        SubscriptionResults vehicleResults = extractVehicleResults(contextResults);
        if (vehicleResults == null) {
            return null;
        }
        return vehicleResults.get(id);
    }

    /**
     * Gets a specific TraCI variable result by ID.
     *
     * @param results TraCI result set
     * @param varId   variable ID
     * @return TraCI result or null
     */
    private TraCIResult getResult(TraCIResults results, int varId) {
        return (results != null) ? results.get(varId) : null;
    }

    /**
     * Extracts a position result from TraCI results.
     *
     * @param results TraCI results
     * @return TraCI position or null
     */
    private TraCIPosition getPositionResult(TraCIResults results) {
        TraCIResult result = getResult(results, Constants.VAR_POSITION);
        if (result == null) {
            return null;
        }
        if (result instanceof TraCIPosition position) {
            return position;
        }
        try {
            return TraCIPosition.cast(result);
        } catch (Exception e) {
            log.debug("Failed to cast TraCI position result", e);
            return null;
        }
    }

    /**
     * Extracts a double value from TraCI results with fallback.
     *
     * @param results  TraCI results
     * @param varId    variable ID
     * @param fallback fallback value
     * @return resolved double value
     */
    private double getDoubleResult(TraCIResults results, int varId, double fallback) {
        TraCIResult result = getResult(results, varId);
        if (result == null) {
            return fallback;
        }
        if (result instanceof TraCIDouble doubleResult) {
            return doubleResult.getValue();
        }
        if (result instanceof TraCIInt intResult) {
            return intResult.getValue();
        }
        try {
            return TraCIDouble.cast(result).getValue();
        } catch (Exception e) {
            log.debug("Failed to cast double result for varId {}", varId, e);
            try {
                return Double.parseDouble(result.getString());
            } catch (Exception e2) {
                log.debug("Failed to parse double result for varId {}", varId, e2);
                return fallback;
            }
        }
    }

    /**
     * Extracts an integer value from TraCI results with fallback.
     *
     * @param results  TraCI results
     * @param varId    variable ID
     * @param fallback fallback value
     * @return resolved integer value
     */
    private int getIntResult(TraCIResults results, int varId, int fallback) {
        TraCIResult result = getResult(results, varId);
        if (result == null) {
            return fallback;
        }
        if (result instanceof TraCIInt intResult) {
            return intResult.getValue();
        }
        try {
            return TraCIInt.cast(result).getValue();
        } catch (Exception e) {
            log.debug("Failed to cast int result for varId {}", varId, e);
            try {
                return Integer.parseInt(result.getString());
            } catch (Exception e2) {
                log.debug("Failed to parse int result for varId {}", varId, e2);
                return fallback;
            }
        }
    }

    /**
     * Extracts a string value from TraCI results with fallback.
     *
     * @param results  TraCI results
     * @param varId    variable ID
     * @param fallback fallback value
     * @return resolved string value
     */
    private String getStringResult(TraCIResults results, int varId, String fallback) {
        TraCIResult result = getResult(results, varId);
        if (result == null) {
            return fallback;
        }
        if (result instanceof TraCIString stringResult) {
            return stringResult.getValue();
        }
        return result.getString();
    }

    /**
     * Extracts a color value from TraCI results.
     *
     * @param results TraCI results
     * @param varId   variable ID
     * @return TraCI color or null
     */
    private TraCIColor getColorResult(TraCIResults results, int varId) {
        TraCIResult result = getResult(results, varId);
        if (result == null) {
            return null;
        }
        if (result instanceof TraCIColor color) {
            return color;
        }
        try {
            return TraCIColor.cast(result);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Builds the list of TraCI variables for context subscriptions.
     *
     * @return vector of variable IDs
     */
    private static IntVector buildContextSubscriptionVars() {
        IntVector vars = new IntVector();
        for (int varId : CONTEXT_VARS) {
            vars.add(varId);
        }
        return vars;
    }
}
