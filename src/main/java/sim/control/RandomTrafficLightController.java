package sim.control;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

public class RandomTrafficLightController implements InterfaceTrafficLightController {
    private static final Logger log = LoggerFactory.getLogger(RandomTrafficLightController.class);

    private final TrafficLightManager trafficLightManager;
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();

    public RandomTrafficLightController(TrafficLightManager trafficLightManager,
                                        VehicleManager vehicleManager,
                                        SimConfig config) {
        this.trafficLightManager = trafficLightManager;
        this.vehicleManager = vehicleManager;
        this.config = config;
    }

    @Override
    public void update() {
        try {
            List<String> tlsIds = trafficLightManager.getAllTrafficLights();

            // Aktuellen Tick holen (z.B. über StatisticsManager oder SimulationController)
            long currentTick = trafficLightManager.getCurrentTick();

            for (String tlsId : tlsIds) {
                int phaseCount = trafficLightManager.getPhaseCount(tlsId);
                if (phaseCount <= 0) continue;

                // 1) User-Lock: wenn gerade vom Benutzer gesetzt, erstmal nichts machen
                if (trafficLightManager.isUserLocked(tlsId, currentTick)) {
                    int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                    phaseDurationTicks.put(tlsId, duration);
                    continue;
                }

                // 2) User-forced Phase übernehmen (falls vorhanden)
                Integer forced = trafficLightManager.pollForcedPhase(tlsId);
                if (forced != null) {
                    currentPhaseIndex.put(tlsId, forced);
                    phaseDurationTicks.put(tlsId, 0);
                    continue;
                }

                int current = currentPhaseIndex.getOrDefault(tlsId, 0);
                int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                phaseDurationTicks.put(tlsId, duration);

                // 3) Mindestgrün einhalten
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // 4) Entscheiden, ob wir JETZT wechseln sollen
                boolean shouldSwitch = false;

                if (duration >= config.getMaxGreenTicks()) {
                    // Spätestens hier MUSS gewechselt werden
                    shouldSwitch = true;
                } else {
                    // Zwischen minGreen und maxGreen: mit gewisser Wahrscheinlichkeit wechseln
                    double p = config.getRandomTlSwitchProbability();
                    if (Math.random() < p) {
                        shouldSwitch = true;
                    }
                }

                // 5) Zufällig auf eine andere Phase wechseln
                if (shouldSwitch && phaseCount > 1) {
                    int next = current;
                    while (next == current) {
                        next = (int) (Math.random() * phaseCount);
                    }

                    //log.debug("TLS {} RANDOM switch from {} to {} (duration={})", tlsId, current, next, duration);

                    trafficLightManager.setPhase(tlsId, next);
                    currentPhaseIndex.put(tlsId, next);
                    phaseDurationTicks.put(tlsId, 0);
                }
            }
        } catch (Exception e) {
            log.error("Error in RandomTrafficLightController update: {}", e.getMessage(), e);
        }
    }
}