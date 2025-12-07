package sim.control;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

public class RoundRobinTrafficLightController implements InterfaceTrafficLightController {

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

                System.out.println("TLS " + tlsId + " phaseCount=" + phaseCount
                    + " currentIndex=" + current + " duration=" + duration);

                // Mindestgrün einhalten
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // Nach maxGreen einfach zur nächsten Phase wechseln
                if (duration >= config.getMaxGreenTicks() && phaseCount > 1) {
                    int next = (current + 1) % phaseCount;
                    if (next != current) {
                        System.out.println("TLS " + tlsId + " RR switch from "
                            + current + " to " + next);
                    }
                    tlManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                }
            }
        } catch (Exception e) {
            System.err.println("RoundRobinTrafficLightController.update() failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
