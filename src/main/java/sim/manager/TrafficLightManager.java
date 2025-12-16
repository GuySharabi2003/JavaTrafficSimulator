package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TrafficLight;

import sim.model.SimTrafficLight;

/**
 * High-level abstraction over libtraci's TrafficLight API.
 * Provides simple access to traffic light ids and states.
 */
public class TrafficLightManager {

    /**
     * Returns all traffic light ids from the current SUMO simulation.
     *
     * @return list of traffic light ids (may be empty, never null)
     */
    public List<String> getAllTrafficLights() {
        StringVector ids = TrafficLight.getIDList();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            result.add(ids.get(i));
        }
        return result;
    }

    /**
     * Returns the current phase/state string of the given traffic light.
     * <p>
     * Example: "GrGr" (each character encodes the state for one signal).
     *
     * @param tlsId traffic light id
     * @return current RYG-state string from SUMO
     */
    public String getCurrentPhase(String tlsId) {
        // You could also use TrafficLight.getPhase(...) depending on your needs.
        return TrafficLight.getRedYellowGreenState(tlsId);
    }

    /**
     * Returns full model objects for GUI/logic code.
     * Each {@link SimTrafficLight} contains id and current phase string.
     *
     * @return list of traffic light models (may be empty, never null)
     */
    public List<SimTrafficLight> getTrafficLights() {
        List<SimTrafficLight> result = new ArrayList<>();
        StringVector ids = TrafficLight.getIDList();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            String state = TrafficLight.getRedYellowGreenState(id);
            result.add(new SimTrafficLight(id, state));
        }
        return result;
    }
}
