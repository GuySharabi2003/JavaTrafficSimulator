package sim.manager;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCIPosition;
import org.eclipse.sumo.libtraci.Vehicle;
import org.eclipse.sumo.libtraci.TraCINextTLSData;
import org.eclipse.sumo.libtraci.TraCINextTLSVector;

import sim.model.SimVehicle;

/**
 * High-level abstraction layer for accessing and controlling vehicles via libtraci.
 * 
 * This manager provides:
 * - A cached snapshot of all vehicles per simulation tick
 * - Lightweight vehicle snapshots for visualization and control
 * - Full vehicle objects with extended statistic data
 * - Filtering and query methods
 * - Live vehicle control (add, remove, speed, routing)
 */
public class VehicleManager {

    // =====================================================
    // =============== VEHICLE SNAPSHOT CACHE ==============
    // =====================================================

    /**
     * Cached list of vehicles for the current simulation tick.
     * This avoids expensive repeated libtraci calls.
     */
    private volatile List<SimVehicle> cachedVehicles = null;

    /**
     * Updates the internal vehicle cache.
     * This method must be called exactly once per simulation step.
     */
    public synchronized void updateCache() {
        cachedVehicles = Collections.unmodifiableList(getVehicles());
    }

    /**
     * Returns the cached vehicle list of the current simulation step.
     * If the cache was not initialized yet, a direct query is performed.
     *
     * @return snapshot list of vehicles (never null)
     */
    public List<SimVehicle> getVehiclesCached() {
        List<SimVehicle> snapshot = cachedVehicles;
        if (snapshot == null) {
            throw new IllegalStateException(
                "Vehicle cache not initialized. Call updateCache() once per simulation step.");
        }
        return snapshot;
    }

    /**
     * Clears the internal cache.
     * Can be used when restarting or resetting the simulation.
     */
    public synchronized void clearCache() {
        cachedVehicles = null;
    }

    // =====================================================
    // =============== BASIC VEHICLE SNAPSHOT ===============
    // =====================================================

    /**
     * Queries libtraci for all currently active vehicles and returns
     * lightweight {@link SimVehicle} objects.
     * 
     * This method performs direct TraCI access and should therefore
     * not be called repeatedly within a single simulation tick.
     *
     * @return list of vehicles for the current simulation step
     */
    public List<SimVehicle> getVehicles() {
        List<SimVehicle> result = new ArrayList<>();

        StringVector ids = Vehicle.getIDList();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            try {
                TraCIPosition pos = Vehicle.getPosition(id);

                SimVehicle v = new SimVehicle(
                        id,
                        pos.getX(),
                        pos.getY(),
                        Vehicle.getSpeed(id),
                        Vehicle.getRoadID(id),
                        Vehicle.getLaneID(id),
                        Vehicle.getLaneIndex(id),
                        Vehicle.getRouteID(id),
                        Vehicle.getTypeID(id),
                        Vehicle.getLength(id),
                        Vehicle.getWidth(id),
                        Vehicle.getAngle(id),
                        getNextTLSInfo(id)
                );

                result.add(v);
            } catch (Exception ignore) {
                // If a TraCI call fails for a single vehicle,
                // the remaining vehicles are still processed.
            }
        }
        return result;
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
        try {
            TraCIPosition pos = Vehicle.getPosition(id);

            return new SimVehicle(
                    id,
                    pos.getX(),
                    pos.getY(),
                    Vehicle.getSpeed(id),
                    Vehicle.getRoadID(id),
                    Vehicle.getLaneID(id),
                    Vehicle.getLaneIndex(id),
                    Vehicle.getRouteID(id),
                    Vehicle.getTypeID(id),
                    Vehicle.getLength(id),
                    Vehicle.getWidth(id),
                    Vehicle.getAngle(id),
                    getNextTLSInfo(id),

                    Vehicle.getLateralSpeed(id),
                    Vehicle.getAcceleration(id),
                    Vehicle.getSlope(id),
                    Vehicle.getWaitingTime(id),
                    Vehicle.getDistance(id),
                    Vehicle.getAccumulatedWaitingTime(id),
                    Vehicle.getTimeLoss(id),
                    Vehicle.getCO2Emission(id),
                    Vehicle.getHCEmission(id),
                    Vehicle.getPMxEmission(id),
                    Vehicle.getNOxEmission(id),
                    Vehicle.getCOEmission(id),
                    Vehicle.getNoiseEmission(id),
                    Vehicle.getFuelConsumption(id),
                    Vehicle.getElectricityConsumption(id)
            );
        } catch (Exception e) {
            return null;
        }
    }

    // =====================================================
    // =============== TRAFFIC LIGHT INFORMATION ============
    // =====================================================

    /**
     * Returns information about the next traffic light the vehicle will pass.
     *
     * @param id vehicle ID
     * @return formatted string with TLS data or null if no TLS is available
     */
    public String getNextTLSInfo(String id) {
        try {
            TraCINextTLSVector tlsVec = Vehicle.getNextTLS(id);
            if (tlsVec != null && tlsVec.size() > 0) {
                TraCINextTLSData first = tlsVec.get(0);
                return String.format(
                        "tls=%s index=%d dist=%.1f state=%c",
                        first.getId(),
                        first.getTlIndex(),
                        first.getDist(),
                        first.getState()
                );
            }
        } catch (Exception ignore) {}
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
            if (v.getId().equals(id)) return v;
        }
        return null;
    }

    /**
     * Returns all vehicles currently on a given edge.
     */
    public List<SimVehicle> getVehiclesOnEdge(String edgeId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (edgeId.equals(v.getRoadId())) result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles on a specific lane.
     */
    public List<SimVehicle> getVehiclesOnLane(String laneId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (laneId.equals(v.getLaneId())) result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles of a specific type.
     */
    public List<SimVehicle> getVehiclesByType(String typeId) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (typeId.equals(v.getTypeID())) result.add(v);
        }
        return result;
    }

    /**
     * Returns all vehicles driving slower than a given speed threshold.
     */
    public List<SimVehicle> getSlowVehicles(double speedThreshold) {
        List<SimVehicle> result = new ArrayList<>();
        for (SimVehicle v : getVehiclesCached()) {
            if (v.getSpeed() < speedThreshold) result.add(v);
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
        try { Vehicle.remove(vehId); } catch (Exception ignore) {}
    }

    /**
     * Sets a fixed speed for a vehicle.
     */
    public void setVehicleSpeed(String vehId, double speed) {
        try { Vehicle.setSpeed(vehId, speed); } catch (Exception ignore) {}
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
        try { Vehicle.setRouteID(vehId, newRouteId); } catch (Exception ignore) {}
    }

    // =====================================================
    // ===================== VEHICLE IDS ====================
    // =====================================================

    /**
     * Returns the IDs of all vehicles currently present in the simulation.
     */
    public List<String> getAllVehicleIds() {
        List<String> vehicleIds = new ArrayList<>();
        StringVector ids = Vehicle.getIDList();
        for (int i = 0; i < ids.size(); i++) {
            vehicleIds.add(ids.get(i));
        }
        return vehicleIds;
    }
}
