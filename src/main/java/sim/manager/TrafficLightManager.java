package sim.manager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCILogic;
import org.eclipse.sumo.libtraci.TraCILogicVector;
import org.eclipse.sumo.libtraci.TraCIPhaseVector;
import org.eclipse.sumo.libtraci.TrafficLight;

import sim.config.SimConfig;
import sim.model.SimTrafficLight;

/**
 * Manages traffic lights in the SUMO simulation.
 *
 * Provides helper methods to list traffic lights, read their state
 * and change their active phase using TraCI.
 */
public class TrafficLightManager {

    // Config for parameters like USER_LOCK_TICKS
    private final SimConfig config;

    // Stores the last phase index set per traffic light (for manual switching)
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();

    // Stores the tick when the current phase started per traffic light
    private final Map<String, Long> phaseStartTick = new HashMap<>();

    // Stores the last observed phase index per traffic light (for auto programs)
    private final Map<String, Integer> lastObservedPhaseIndex = new HashMap<>();

    // Stores a user-forced phase that controllers can react to once
    private final Map<String, Integer> forcedPhaseIndex = new HashMap<>();

    // For each TLS, until which tick user lock is active
    private final Map<String, Long> userLockUntilTick = new HashMap<>();

    // Current global tick (set from SimulationController)
    private long currentTick = 0;

    // Mapping lane ID -> traffic light ID, built on first use
    private Map<String, String> laneToTls = null;

    /**
     * Creates a TrafficLightManager with the given config.
     *
     * @param config simulation configuration
     */
    public TrafficLightManager(SimConfig config) {
        this.config = config;
    }

    /**
     * Updates the current simulation tick.
     *
     * This should be called once per step from the SimulationController.
     *
     * @param tick current global tick counter
     */
    public void setCurrentTick(long tick) {
        this.currentTick = tick;
    }

    /**
     * Returns the current simulation tick.
     *
     * @return current global tick counter
     */
    public long getCurrentTick() {
        return currentTick;
    }

    /**
     * Returns the IDs of all traffic lights in the current SUMO network.
     *
     * @return list of traffic light IDs
     */
    public List<String> getAllTrafficLights() {
        try {
            StringVector ids = TrafficLight.getIDList();
            List<String> result = new ArrayList<>();
            for (int i = 0; i < ids.size(); i++) {
                result.add(ids.get(i));
            }
            return result;
        } catch (Throwable ignored) {
            return new ArrayList<>();
        }
    }

    /**
     * Returns the current red-yellow-green state string of a traffic light.
     *
     * The string contains characters like 'G', 'y' or 'r' for each signal group.
     *
     * @param tlsId traffic light ID in SUMO
     * @return current red-yellow-green state string
     */
    public String getCurrentPhase(String tlsId) {
        if (tlsId == null) return "";
        try {
            return TrafficLight.getRedYellowGreenState(tlsId);
        } catch (Throwable ignored) {
            return "";
        }
    }

    /**
     * Creates simple {@link SimTrafficLight} objects for all traffic lights.
     *
     * Each object stores the traffic light ID and its current state string.
     *
     * @return list of {@link SimTrafficLight} snapshots
     */
    public List<SimTrafficLight> getTrafficLights() {
        List<SimTrafficLight> result = new ArrayList<>();
        try {
            StringVector ids = TrafficLight.getIDList();
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                String state = TrafficLight.getRedYellowGreenState(id);
                result.add(new SimTrafficLight(id, state));
            }
        } catch (Throwable ignored) {
            return result;
        }
        return result;
    }

    /**
     * Returns the number of phases of this traffic light in its main program.
     *
     * If no logic or no phases are found, this method returns 0.
     *
     * @param tlsId traffic light ID in SUMO
     * @return number of phases, or 0 if not available
     * @throws Exception if the TraCI call fails
     */
    public int getPhaseCount(String tlsId) throws Exception {
        TraCILogicVector logics =
                TrafficLight.getCompleteRedYellowGreenDefinition(tlsId);
        if (logics == null || logics.isEmpty()) {
            return 0;
        }
        TraCILogic logic = logics.get(0);
        TraCIPhaseVector phases = logic.getPhases();
        if (phases == null) {
            return 0;
        }
        return phases.size();
    }

    /**
     * Sets the current phase of a traffic light by index.
     *
     * The index refers to the phase list in the active program logic.
     *
     * @param tlsId traffic light ID in SUMO
     * @param phaseIndex index of the phase to activate
     * @throws Exception if the TraCI call fails
     */
    public void setPhase(String tlsId, int phaseIndex) throws Exception {
        Integer prevPhase = currentPhaseIndex.get(tlsId);
        TrafficLight.setPhase(tlsId, phaseIndex);
        currentPhaseIndex.put(tlsId, phaseIndex);
        lastObservedPhaseIndex.put(tlsId, phaseIndex);
        if (prevPhase == null || prevPhase != phaseIndex) {
            phaseStartTick.put(tlsId, currentTick);
        }
    }

    /**
     * Returns how long the current phase has been active (in ticks).
     *
     * @param tlsId traffic light ID
     * @return duration in ticks since the last phase change
     */
    public long getPhaseDurationTicks(String tlsId) {
        if (tlsId == null) return 0;
        int currentIndex = getCurrentPhaseIndex(tlsId);
        Integer lastIndex = lastObservedPhaseIndex.get(tlsId);
        if (lastIndex == null || lastIndex != currentIndex) {
            phaseStartTick.put(tlsId, currentTick);
            lastObservedPhaseIndex.put(tlsId, currentIndex);
            return 0;
        }
        Long start = phaseStartTick.get(tlsId);
        if (start == null) {
            phaseStartTick.put(tlsId, currentTick);
            return 0;
        }
        return Math.max(0, currentTick - start);
    }

    /**
     * Returns the lanes controlled by a traffic light in RYG string order.
     *
     * The order matches the positions in the red-yellow-green state string.
     *
     * @param tlsId traffic light ID in SUMO
     * @return list of lane IDs in the same order as the RYG string
     */
    public List<String> getControlledLanesOrdered(String tlsId) {
        List<String> result = new ArrayList<>();
        try {
            StringVector lanesVec = TrafficLight.getControlledLanes(tlsId);
            for (int i = 0; i < lanesVec.size(); i++) {
                result.add(lanesVec.get(i));
            }
        } catch (Throwable ignored) {
            return result;
        }
        return result;
    }

    /**
     * Builds a mapping from lane ID to traffic light ID.
     *
     * This method queries all traffic lights once and stores which
     * lanes they control.
     *
     * @throws Exception if a TraCI call fails
     */
    private void buildLaneToTlsMapping() throws Exception {
        if (laneToTls != null) {
            return;
        }
        laneToTls = new HashMap<>();

        List<String> tlsIds = getAllTrafficLights();
        for (String tlsId : tlsIds) {
            List<String> lanes = getControlledLanesOrdered(tlsId);
            for (String laneId : lanes) {
                laneToTls.put(laneId, tlsId);
            }
        }
    }

    /**
     * Returns the traffic light ID that controls a given lane.
     *
     * @param laneId lane ID from the SUMO network
     * @return traffic light ID, or null if no traffic light controls this lane
     * @throws Exception if a TraCI call fails
     */
    public String getTlsIdForLane(String laneId) throws Exception {
        buildLaneToTlsMapping();
        return laneToTls.get(laneId);
    }

    /**
     * Switches the given traffic light to its next phase.
     *
     * If the current phase is the last one, it wraps around to phase 0.
     * Also activates a user lock for several ticks and marks
     * the phase as user-forced so controllers can react.
     *
     * @param tlsId traffic light ID in SUMO
     * @param currentTick current global tick (from SimulationController)
     * @throws Exception if the TraCI call fails
     */
    public void switchToNextPhase(String tlsId, long currentTick) throws Exception {
        int phaseCount = getPhaseCount(tlsId);
        if (phaseCount <= 0) {
            return;
        }

        int current = getCurrentPhaseIndex(tlsId);
        int next = (current + 1) % phaseCount;

        setPhase(tlsId, next);
        currentPhaseIndex.put(tlsId, next);
        System.out.println("TLS " + tlsId + " clicked: switch from " + current + " to " + next 
        + " at tick " + currentTick);

        // lock automatic switching for some ticks (configured in SimConfig)
        userLockUntilTick.put(tlsId, currentTick + config.getUserLockTicks());

        // remember that this phase was chosen by the user
        forcePhase(tlsId, next);
    }

    /**
     * Returns the current phase index as reported by SUMO, falling back to cached value.
     *
     * @param tlsId traffic light ID
     * @return current phase index
     */
    public int getCurrentPhaseIndex(String tlsId) {
        if (tlsId == null) return 0;
        try {
            int current = TrafficLight.getPhase(tlsId);
            currentPhaseIndex.put(tlsId, current);
            return current;
        } catch (Throwable ignored) {
            return currentPhaseIndex.getOrDefault(tlsId, 0);
        }
    }

    /**
     * Returns true if this traffic light is still locked by a recent user click.
     *
     * @param tlsId traffic light ID
     * @param currentTick current global tick
     * @return true if automatic switching should be blocked
     */
    public boolean isUserLocked(String tlsId, long currentTick) {
        Long until = userLockUntilTick.get(tlsId);
        return until != null && currentTick < until;
    }

    /**
     * Marks a phase as user-forced for this traffic light.
     * Controllers can read and then clear this value.
     *
     * @param tlsId traffic light ID
     * @param phaseIndex phase index chosen by the user
     */
    public void forcePhase(String tlsId, int phaseIndex) {
        forcedPhaseIndex.put(tlsId, phaseIndex);
    }

    /**
     * Returns and clears the user-forced phase for this TLS, or null if none is set.
     *
     * @param tlsId traffic light ID
     * @return forced phase index, or null if not present
     */
    public Integer pollForcedPhase(String tlsId) {
        return forcedPhaseIndex.remove(tlsId);
    }
}
