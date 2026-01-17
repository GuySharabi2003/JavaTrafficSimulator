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
 * It respects minimum and maximum green times and supports user locks and forced phases.
 */
public class RoundRobinTrafficLightController implements InterfaceTrafficLightController {

    private static final Logger log = LoggerFactory.getLogger(RoundRobinTrafficLightController.class);

    private final TrafficLightManager trafficLightManager;
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    // Saves how long the current phase has been active for each traffic light
    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();

    /**
     * Creates a new round-robin traffic light controller.
     * The controller cycles through all phases of each traffic light in order.
     *
     * @param trafficLightManager Manager that provides access to traffic lights and their phases.
     * @param vehicleManager      Manager for vehicles (kept for possible future extensions).
     * @param config              Global simulation configuration with timing parameters.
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
     * After the minimum green time, phases are advanced in round-robin order once max green is reached.
     */
    @Override
    public void update() {
        try {
            List<String> tlsIds = trafficLightManager.getAllTrafficLights();

            // Get current tick from manager/controller
            long currentTick = trafficLightManager.getCurrentTick();

            for (String tlsId : tlsIds) {
                int phaseCount = trafficLightManager.getPhaseCount(tlsId);
                if (phaseCount <= 0) continue;

                // Prevent SUMO's internal program from switching early
                double stepSeconds = Math.max(0.01, config.getStepLengthSeconds());
                double holdSeconds = Math.max(1, config.getMaxGreenTicks()) * stepSeconds;
                TrafficLight.setPhaseDuration(tlsId, holdSeconds);

                // 1) If user lock is active, do not switch automatically
                if (trafficLightManager.isUserLocked(tlsId, currentTick)) {
                    int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                    phaseDurationTicks.put(tlsId, duration);
                    continue;
                }

                // 2) Apply user-forced phase (for example by clicking in the GUI)
                Integer forced = trafficLightManager.pollForcedPhase(tlsId);
                if (forced != null) {
                    currentPhaseIndex.put(tlsId, forced);
                    phaseDurationTicks.put(tlsId, 0);
                    // Do not switch again in this tick
                    continue;
                }

                int current = currentPhaseIndex.getOrDefault(tlsId, trafficLightManager.getCurrentPhaseIndex(tlsId));
                currentPhaseIndex.put(tlsId, current);
                int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                phaseDurationTicks.put(tlsId, duration);

                log.info("TLS {} phaseCount={} currentIndex={} duration={}", tlsId, phaseCount, current, duration);

                // Respect minimum green time
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // After maxGreen, move to the next phase in round-robin order
                if (duration >= config.getMaxGreenTicks() && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    if (next != current) {
                        log.info("TLS {} RR switch from {} to {}", tlsId, current, next);
                    }
                    trafficLightManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                }
            }
        } catch (Exception e) {
            log.error("RoundRobinTrafficLightController.update() failed: {}", e.getMessage());
            e.printStackTrace();
        }
    }
}
