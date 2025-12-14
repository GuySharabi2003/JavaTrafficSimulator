package sim.control;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

public class RoundRobinTrafficLightController implements InterfaceTrafficLightController {

    private static final Logger log = LoggerFactory.getLogger(RoundRobinTrafficLightController.class);

    private final TrafficLightManager tlManager;
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    // saves how long the current phase has been active
    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();

    public RoundRobinTrafficLightController(TrafficLightManager tlManager,
                                            VehicleManager vehicleManager,
                                            SimConfig config) {
        this.tlManager = tlManager;
        this.vehicleManager = vehicleManager;
        this.config = config;
    }

    @Override
    public void update() {
        try {
            List<String> tlsIds = tlManager.getAllTrafficLights();

            for (String tlsId : tlsIds) {
                int phaseCount = tlManager.getPhaseCount(tlsId);
                if (phaseCount <= 0) continue;

                int current = currentPhaseIndex.getOrDefault(tlsId, 0);
                int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                phaseDurationTicks.put(tlsId, duration);

                log.info("TLS {} phaseCount={} currentIndex={} duration={}", tlsId, phaseCount, current, duration);

                // Mindestgrün einhalten
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // Nach maxGreen einfach zur nächsten Phase wechseln
                if (duration >= config.getMaxGreenTicks() && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    if (next != current) {
                        log.info("TLS {} RR switch from {} to {}", tlsId, current, next);
                    }
                    tlManager.setPhase(tlsId, next);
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
