package sim.control;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TrafficLight;
import org.eclipse.sumo.libtraci.TraCILogic;
import org.eclipse.sumo.libtraci.TraCILogicVector;
import org.eclipse.sumo.libtraci.TraCIPhase;
import org.eclipse.sumo.libtraci.TraCIPhaseVector;

import sim.config.SimConfig;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

public class TrafficLightController implements InterfaceTrafficLightController {

    private final TrafficLightManager trafficLightManager;
    private final VehicleManager vehicleManager;
    private final SimConfig config;

    private final Map<String, Integer> phaseDurationTicks = new HashMap<>();
    private final Map<String, Integer> currentPhaseIndex = new HashMap<>();

    public TrafficLightController(TrafficLightManager trafficLightManager,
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
            List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();

            // aktuellen Tick vom Manager/Controller holen
            long currentTick = trafficLightManager.getCurrentTick();

            for (String tlsId : tlsIds) {
                int phaseCount = trafficLightManager.getPhaseCount(tlsId);
                if (phaseCount <= 0) continue;

                // 1) User-Lock: wenn gerade vom Benutzer gesetzt, nicht automatisch umschalten
                if (trafficLightManager.isUserLocked(tlsId, currentTick)) {
                    int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                    phaseDurationTicks.put(tlsId, duration);
                    continue;
                }

                // 2) User-erzwungene Phase übernehmen (z.B. durch Klick)
                Integer forced = trafficLightManager.pollForcedPhase(tlsId);
                if (forced != null) {
                    currentPhaseIndex.put(tlsId, forced);
                    phaseDurationTicks.put(tlsId, 0);
                    // do NOT switch again this tick
                    continue;
                }

                int current = currentPhaseIndex.getOrDefault(tlsId, 0);
                int duration = phaseDurationTicks.getOrDefault(tlsId, 0) + 1;
                phaseDurationTicks.put(tlsId, duration);

                // Warteschlangen pro Phase bestimmen
                Map<Integer, Integer> phaseQueues = new HashMap<>();
                int bestPhase = current;
                int bestQueue = -1;

                // Merker für Notfall-Priorität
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

                // Debug-Ausgabe pro Tick für diese TLS
                System.out.println("TLS " + tlsId
                        + " duration=" + duration
                        + " current=" + current
                        + " bestPhase=" + bestPhase
                        + " queues=" + phaseQueues);

                // 0. Notfall: wenn ein Emergency-Fahrzeug zu einer Phase gehört -> dahin wechseln
                if (config.isEmergencyPriorityEnabled()
                        && emergencyPresent
                        && emergencyPhase != current
                        && duration >= config.getMinGreenTicks()) {
                    trafficLightManager.setPhase(tlsId, emergencyPhase);
                    currentPhaseIndex.put(tlsId, emergencyPhase);
                    phaseDurationTicks.put(tlsId, 0);
                    System.out.println("TLS " + tlsId + " EMERGENCY switch from phase "
                            + current + " to " + emergencyPhase
                            + " | queues=" + phaseQueues);
                    continue;
                }

                // 1. Mindestgrün einhalten
                if (duration < config.getMinGreenTicks()) {
                    continue;
                }

                // 2. MaxRot-Schutz
                if (duration >= config.getMaxRedTicks()) {
                    int forcedPhase = bestPhase;
                    trafficLightManager.setPhase(tlsId, forcedPhase);
                    currentPhaseIndex.put(tlsId, forcedPhase);
                    phaseDurationTicks.put(tlsId, 0);
                    System.out.println("TLS " + tlsId + " MAX-RED switch from phase "
                            + current + " to " + forcedPhase
                            + " | queues=" + phaseQueues);
                    continue;
                }

                // 3. Wenn aktuelle Phase die größte Queue hat und noch unter maxGreen -> bleiben
                if (current == bestPhase && duration < config.getMaxGreenTicks()) {
                    continue;
                }

                // 4. Hysterese: nur wechseln, wenn Bestphase deutlich mehr Queue hat
                if (bestQueue >= currentQueue + config.getHysteresis()
                        || duration >= config.getMaxGreenTicks()) {
                    if (bestPhase != current) {
                        trafficLightManager.setPhase(tlsId, bestPhase);
                        currentPhaseIndex.put(tlsId, bestPhase);
                        phaseDurationTicks.put(tlsId, 0);

                        System.out.println("TLS " + tlsId + " switched from phase "
                                + current + " to " + bestPhase
                                + " | queues=" + phaseQueues);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("TrafficLightController.update() failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Struktur, damit wir Queue-Länge + Emergency-Info gemeinsam zurückgeben können
    private static class QueueInfo {
        int queueLength;
        boolean hasEmergency;
    }

    // Cache: tlsId -> (phaseIndex -> lanesWithGreen)
    private final Map<String, Map<Integer, List<String>>> tlsPhaseToLanes = new HashMap<>();

    private Map<Integer, List<String>> getOrBuildPhaseMapping(String tlsId) {
        Map<Integer, List<String>> mapping = tlsPhaseToLanes.get(tlsId);
        if (mapping != null) {
            return mapping;
        }
        mapping = buildPhaseMappingFromSumo(tlsId);
        tlsPhaseToLanes.put(tlsId, mapping);
        return mapping;
    }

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
            String state = phase.getState(); // RYG-String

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

        return phaseToLanes;
    }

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

        for (SimVehicle v : vehicles) {
            String laneId = v.getLaneId();
            if (laneId == null) continue;

            // Nur Fahrzeuge auf Lanes dieser Phase
            if (!greenLanes.contains(laneId)) continue;

            // Distanz nur grob über nextTlsInfo filtern (optional)
            String tlsInfo = v.getNextTlsInfo();
            double dist = extractDistance(tlsInfo);
            if (dist >= 0 && dist > config.getMaxQueueDistance()) {
                continue;
            }

            // Fahrzeug ist langsam/stehend -> Teil der Queue
            if (v.getSpeed() < config.getQueueSpeedThreshold()) {
                info.queueLength++;
            }

            if ("emergency".equals(v.getTypeID())) {
                info.hasEmergency = true;
            }
        }
        return info;
    }

    private double extractDistance(String info) {
        if (info == null) return -1.0;
        try {
            String[] parts = info.split("\\s+");
            for (String p : parts) {
                if (p.startsWith("dist=")) {
                    String value = p.substring("dist=".length());
                    return Double.parseDouble(value);
                }
            }
        } catch (Exception ignore) {}
        return -1.0;
    }
}
