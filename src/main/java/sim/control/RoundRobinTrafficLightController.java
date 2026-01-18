package sim.control;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.TrafficLight;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

/**
 * Traffic light controller that switches phases in a fixed round-robin order.
 * It respects minimum and maximum green times and supports user locks and
 * forced phases.
 */
public class RoundRobinTrafficLightController implements InterfaceTrafficLightController {

    private static final Logger log = LoggerFactory.getLogger(RoundRobinTrafficLightController.class);

    private final TrafficLightManager trafficLightManager;
    @SuppressWarnings("unused")
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    // Saves how long the current phase has been active for each traffic light
    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();
    private final Map<String, Map<Integer, Integer>> phaseRedTicks = new HashMap<>();

    /**
     * Creates a new round-robin traffic light controller.
     * The controller cycles through all phases of each traffic light in order.
     *
     * @param trafficLightManager Manager that provides access to traffic lights and
     *                            their phases.
     * @param vehicleManager      Manager for vehicles (kept for possible future
     *                            extensions).
     * @param config              Global simulation configuration with timing
     *                            parameters.
     */
    public RoundRobinTrafficLightController(TrafficLightManager trafficLightManager,
            VehicleManager vehicleManager,
            SimConfig config) {
        this.trafficLightManager = trafficLightManager;
        this.vehicleManager = vehicleManager;
        this.config = config;
    }

    /**
     * Updates all traffic lights for the current simulation tick.
     * After the minimum green time, phases are advanced in round-robin order once
     * max green is reached.
     */
    @Override
    public void update() {
        try {
            List<String> tlsIds = trafficLightManager.getAllTrafficLights();

            // Get current tick from manager/controller
            long currentTick = trafficLightManager.getCurrentTick();

            for (String tlsId : tlsIds) {
                int phaseCount = trafficLightManager.getPhaseCount(tlsId);
                if (phaseCount <= 0)
                    continue;

                // Prevent SUMO's internal program from switching early
                double stepSeconds = Math.max(0.01, config.getStepLengthSeconds());
                double holdSeconds = Math.max(1, config.getMaxGreenTicks()) * stepSeconds;
                TrafficLight.setPhaseDuration(tlsId, holdSeconds);

                // 1) If user lock is active, do not switch automatically
                if (trafficLightManager.isUserLocked(tlsId, currentTick)) {
                    int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                    phaseDurationTicks.put(tlsId, duration);
                    int current = currentPhaseIndex.getOrDefault(tlsId,
                            trafficLightManager.getCurrentPhaseIndex(tlsId));
                    currentPhaseIndex.put(tlsId, current);
                    updateRedTicks(tlsId, phaseCount, current);
                    continue;
                }

                // 2) Apply user-forced phase (for example by clicking in the GUI)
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

                if (config.isLogTrafficLightDecisions()) {
                    log.debug("TLS {} phaseCount={} currentIndex={} duration={}", tlsId, phaseCount, current, duration);
                }

                int yellowTicks = trafficLightManager.updateYellowPhaseTicks(tlsId);
                int yellowMaxTicks = Math.max(1, config.getYellowMaxTicks());
                if (yellowTicks >= yellowMaxTicks && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    if (config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} YELLOW switch from {} to {} after {} ticks", tlsId, current, next,
                                yellowTicks);
                    }
                    trafficLightManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, next);
                    continue;
                }

                // Respect minimum green time
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                int maxRed = Math.max(0, config.getMaxRedTicks());
                int forcedPhase = getMostStarvedPhase(tlsId, phaseCount, maxRed);
                if (forcedPhase >= 0 && forcedPhase != current) {
                    if (config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} MAX-RED switch from {} to {}", tlsId, current, forcedPhase);
                    }
                    trafficLightManager.setPhase(tlsId, forcedPhase);
                    currentPhaseIndex.put(tlsId, forcedPhase);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, forcedPhase);
                    continue;
                }

                // After maxGreen, move to the next phase in round-robin order
                if (duration >= config.getMaxGreenTicks() && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    if (next != current && config.isLogTrafficLightDecisions()) {
                        log.debug("TLS {} RR switch from {} to {}", tlsId, current, next);
                    }
                    trafficLightManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                    updateRedTicks(tlsId, phaseCount, next);
                }
            }
        } catch (Exception e) {
            log.error("RoundRobinTrafficLightController.update() failed", e);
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
}
