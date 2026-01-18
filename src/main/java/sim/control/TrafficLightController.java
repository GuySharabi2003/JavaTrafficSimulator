package sim.control;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCILogic;
import org.eclipse.sumo.libtraci.TraCILogicVector;
import org.eclipse.sumo.libtraci.TraCIPhase;
import org.eclipse.sumo.libtraci.TraCIPhaseVector;
import org.eclipse.sumo.libtraci.TrafficLight;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Adaptive traffic light controller that tries to reduce queues at
 * intersections.
 * It uses queue lengths and emergency vehicles to decide which phase should be
 * active.
 */
public class TrafficLightController implements InterfaceTrafficLightController {
    private static final Logger log = LoggerFactory.getLogger(TrafficLightController.class);

    private final TrafficLightManager trafficLightManager;
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    // Stores how long the current phase has been active per TLS
    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();
    private final Map<String, Map<Integer, Integer>> phaseRedTicks = new HashMap<>();

    /**
     * Creates a new adaptive traffic light controller.
     * The controller uses both traffic light and vehicle data to pick good phases.
     *
     * @param trafficLightManager Manager used to query and set traffic light
     *                            phases.
     * @param vehicleManager      Manager providing access to all simulated
     *                            vehicles.
     * @param config              Global configuration with thresholds and
     *                            priorities.
     */
    public TrafficLightController(TrafficLightManager trafficLightManager,
            VehicleManager vehicleManager,
            SimConfig config) {
        this.trafficLightManager = trafficLightManager;
        this.vehicleManager = vehicleManager;
        this.config = config;
    }

    /**
     * Updates all traffic lights for the current simulation tick.
     * It respects user locks and forced phases, then chooses phases based on queue
     * lengths and emergency vehicles.
     */
    @Override
    public void update() {
        try {
            List<String> tlsIds = trafficLightManager.getAllTrafficLights();
            List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();

            long currentTick = trafficLightManager.getCurrentTick();

            for (String tlsId : tlsIds) {
                int phaseCount = trafficLightManager.getPhaseCount(tlsId);
                if (phaseCount <= 0)
                    continue;

                // Prevent SUMO's internal program from switching early
                double stepSeconds = Math.max(0.01, config.getStepLengthSeconds());
                double holdSeconds = Math.max(1, config.getMaxGreenTicks()) * stepSeconds;
                TrafficLight.setPhaseDuration(tlsId, holdSeconds);

                // 1) User lock: if set, only count duration and skip automatic switching
                if (trafficLightManager.isUserLocked(tlsId, currentTick)) {
                    int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                    phaseDurationTicks.put(tlsId, duration);
                    int current = currentPhaseIndex.getOrDefault(tlsId,
                            trafficLightManager.getCurrentPhaseIndex(tlsId));
                    currentPhaseIndex.put(tlsId, current);
                    updateRedTicks(tlsId, phaseCount, current);
                    continue;
                }

                // 2) Apply user-forced phase (e.g. by click in GUI)
                Integer forced = trafficLightManager.pollForcedPhase(tlsId);
                if (forced != null) {
                    currentPhaseIndex.put(tlsId, forced);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, forced);
                    // Do not switch again in this tick
                    continue;
                }

                int current = currentPhaseIndex.getOrDefault(tlsId, trafficLightManager.getCurrentPhaseIndex(tlsId));
                currentPhaseIndex.put(tlsId, current);
                int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                phaseDurationTicks.put(tlsId, duration);
                updateRedTicks(tlsId, phaseCount, current);

                int yellowTicks = trafficLightManager.updateYellowPhaseTicks(tlsId);
                int yellowMaxTicks = Math.max(1, config.getYellowMaxTicks());
                if (yellowTicks >= yellowMaxTicks && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    trafficLightManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, next);
                    if (config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} YELLOW switch from {} to {} after {} ticks", tlsId, current, next,
                                yellowTicks);
                    }
                    continue;
                }

                // Compute queue length for each phase
                Map<Integer, Integer> phaseQueues = new HashMap<>();
                int bestPhase = current;
                int bestQueue = -1;

                // Marker for emergency priority
                boolean emergencyPresent = false;
                int emergencyPhase = current;

                for (int p = 0; p < phaseCount; p++) {
                    QueueInfo qi = computeQueueForPhase(tlsId, p, vehicles);
                    phaseQueues.put(p, qi.queueLength);

                    if (qi.hasEmergency) {
                        emergencyPresent = true;
                        emergencyPhase = p;
                    }

                    if (qi.queueLength > bestQueue) {
                        bestQueue = qi.queueLength;
                        bestPhase = p;
                    }
                }

                int currentQueue = phaseQueues.getOrDefault(current, 0);

                // Reduce per-tick logging noise on large networks; only log if explicitly
                // enabled
                if (config.isLogTrafficLightDecisions()) {
                    log.debug("TLS {} duration={} current={} bestPhase={} queues={}",
                            tlsId, duration, current, bestPhase, phaseQueues);
                }

                // 0. Emergency handling: switch to phase with emergency vehicle if allowed
                if (config.isEmergencyPriorityEnabled()
                        && emergencyPresent
                        && emergencyPhase != current
                        && duration >= config.getMinGreenTicks()) {
                    trafficLightManager.setPhase(tlsId, emergencyPhase);
                    currentPhaseIndex.put(tlsId, emergencyPhase);
                    phaseDurationTicks.put(tlsId, 0);
                    if (config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} EMERGENCY switch from phase {} to {} | queues={}",
                                tlsId, current, emergencyPhase, phaseQueues);
                    }
                    continue;
                }

                // 1. Respect minimum green time
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // 2. Max red protection: force switch to the most starved phase
                int maxRed = Math.max(0, config.getMaxRedTicks());
                int forcedPhase = getMostStarvedPhase(tlsId, phaseCount, maxRed);
                if (forcedPhase >= 0 && forcedPhase != current) {
                    trafficLightManager.setPhase(tlsId, forcedPhase);
                    currentPhaseIndex.put(tlsId, forcedPhase);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, forcedPhase);
                    if (config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} MAX-RED switch from phase {} to {} | queues={}",
                                tlsId, current, forcedPhase, phaseQueues);
                    }
                    continue;
                }

                // 3. If current phase already has the largest queue and is under maxGreen, stay
                if (current == bestPhase && duration < config.getMaxGreenTicks()) {
                    continue;
                }

                int minQueueForSwitch = Math.max(0, config.getMinQueueForSwitch());
                boolean maxGreenReached = duration >= config.getMaxGreenTicks();
                boolean queueStrongEnough = bestQueue >= minQueueForSwitch;

                // 4. Hysteresis: only switch if best phase is clearly better or maxGreen is
                // reached
                if ((queueStrongEnough && bestQueue >= currentQueue + config.getHysteresis())
                        || maxGreenReached) {
                    if (bestPhase != current) {
                        trafficLightManager.setPhase(tlsId, bestPhase);
                        currentPhaseIndex.put(tlsId, bestPhase);
                        phaseDurationTicks.put(tlsId, 0);

                        if (config.isLogTrafficLightDecisions()) {
                            log.debug("TLS {} switched from phase {} to {} | queues={}",
                                    tlsId, current, bestPhase, phaseQueues);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("TrafficLightController.update() failed", e);
        }
    }

    private void updateRedTicks(String tlsId, int phaseCount, int currentPhase) {
        Map<Integer, Integer> redTicks = phaseRedTicks.computeIfAbsent(tlsId, key -> new HashMap<>());
        if (redTicks.size() != phaseCount) {
            redTicks.clear();
            for (int p = 0; p < phaseCount; p++) {
                redTicks.put(p, 0);
            }
        }
        for (int p = 0; p < phaseCount; p++) {
            if (p == currentPhase) {
                redTicks.put(p, 0);
            } else {
                redTicks.put(p, redTicks.getOrDefault(p, 0) + 1);
            }
        }
    }

    private int getMostStarvedPhase(String tlsId, int phaseCount, int maxRedTicks) {
        if (maxRedTicks <= 0) {
            return -1;
        }
        Map<Integer, Integer> redTicks = phaseRedTicks.get(tlsId);
        if (redTicks == null || redTicks.size() != phaseCount) {
            return -1;
        }
        int bestPhase = -1;
        int bestTicks = maxRedTicks - 1;
        for (int p = 0; p < phaseCount; p++) {
            int ticks = redTicks.getOrDefault(p, 0);
            if (ticks >= maxRedTicks && ticks > bestTicks) {
                bestTicks = ticks;
                bestPhase = p;
            }
        }
        return bestPhase;
    }

    /**
     * Small helper structure that stores queue length and emergency information.
     * Used as return type for queue calculation per phase.
     */
    private static class QueueInfo {
        int queueLength;
        boolean hasEmergency;
    }

    // Cache: tlsId -> (phaseIndex -> lanesWithGreen)
    private final Map<String, Map<Integer, List<String>>> tlsPhaseToLanes = new HashMap<>();

    /**
     * Returns a cached mapping from phases to lanes for a given traffic light.
     * If no mapping exists yet, it is built from the SUMO traffic light definition.
     *
     * @param tlsId Traffic light ID.
     * @return Map from phase index to list of lane IDs with green in that phase.
     */
    private Map<Integer, List<String>> getOrBuildPhaseMapping(String tlsId) {
        Map<Integer, List<String>> mapping = tlsPhaseToLanes.get(tlsId);
        if (mapping != null) {
            return mapping;
        }
        mapping = buildPhaseMappingFromSumo(tlsId);
        tlsPhaseToLanes.put(tlsId, mapping);
        return mapping;
    }

    /**
     * Builds the mapping from phase indices to green lanes using SUMO logic
     * definitions.
     * Each phase is associated with a list of lanes that show green in that phase.
     *
     * @param tlsId Traffic light ID.
     * @return Map from phase index to list of green lane IDs.
     */
    private Map<Integer, List<String>> buildPhaseMappingFromSumo(String tlsId) {
        Map<Integer, List<String>> phaseToLanes = new HashMap<>();

        StringVector lanesVec = TrafficLight.getControlledLanes(tlsId);
        int laneCount = lanesVec.size();

        TraCILogicVector logics = TrafficLight.getCompleteRedYellowGreenDefinition(tlsId);
        if (logics == null || logics.isEmpty()) {
            return phaseToLanes;
        }

        TraCILogic logic = logics.get(0);
        TraCIPhaseVector phases = logic.getPhases();
        if (phases == null) {
            return phaseToLanes;
        }

        int phaseCount = phases.size();

        for (int p = 0; p < phaseCount; p++) {
            TraCIPhase phase = phases.get(p);
            String state = phase.getState(); // RYG string

            List<String> greenLanes = new ArrayList<>();

            int len = Math.min(state.length(), laneCount);
            for (int i = 0; i < len; i++) {
                char c = state.charAt(i);
                if (c == 'G' || c == 'g') {
                    String laneId = lanesVec.get(i);
                    greenLanes.add(laneId);
                }
            }

            phaseToLanes.put(p, greenLanes);
        }

        if (config.isLogPhaseLaneMapping()) {
            log.debug("TLS {} phase-lane mapping: {}", tlsId, phaseToLanes);
        }

        return phaseToLanes;
    }

    /**
     * Computes the queue length and emergency presence for a given phase.
     * Only vehicles on lanes of that phase and within a certain distance are
     * counted.
     *
     * @param tlsId      Traffic light ID.
     * @param phaseIndex Index of the phase to evaluate.
     * @param vehicles   List of all current vehicles.
     * @return QueueInfo with queue length and emergency flag.
     */
    private QueueInfo computeQueueForPhase(String tlsId,
            int phaseIndex,
            List<SimVehicle> vehicles) {
        QueueInfo info = new QueueInfo();
        info.queueLength = 0;
        info.hasEmergency = false;

        Map<Integer, List<String>> mapping = getOrBuildPhaseMapping(tlsId);
        List<String> greenLanes = mapping.get(phaseIndex);
        if (greenLanes == null || greenLanes.isEmpty()) {
            return info;
        }

        int emergencyBoost = Math.max(1, (int) Math.round(config.getEmergencyBoostFactor()));

        for (SimVehicle v : vehicles) {
            String laneId = v.getLaneId();
            if (laneId == null)
                continue;

            // Only vehicles on lanes controlled by this phase
            if (!greenLanes.contains(laneId))
                continue;

            // Optional distance filter using nextTlsInfo
            String tlsInfo = v.getNextTlsInfo();
            double dist = extractDistance(tlsInfo);
            if (dist >= 0 && dist > config.getMaxQueueDistance()) {
                continue;
            }

            boolean isEmergency = "emergency".equals(v.getTypeID());
            if (isEmergency) {
                info.hasEmergency = true;
            }

            // Slow or standing vehicles are counted as part of the queue
            if (v.getSpeed() < config.getQueueSpeedThreshold()) {
                info.queueLength += isEmergency ? emergencyBoost : 1;
            }
        }
        return info;
    }

    /**
     * Extracts the distance value from the textual nextTlsInfo string.
     * If no valid distance is found, -1 is returned.
     *
     * @param info Raw nextTlsInfo string from the vehicle.
     * @return Parsed distance in meters, or -1 if not available.
     */
    private double extractDistance(String info) {
        if (info == null)
            return -1.0;
        try {
            String[] parts = info.split("\\s+");
            for (String p : parts) {
                if (p.startsWith("dist=")) {
                    String value = p.substring("dist=".length());
                    return Double.parseDouble(value);
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse the distance from nextTlsInfo: {}", info, e);
        }
        return -1.0;
    }
}
