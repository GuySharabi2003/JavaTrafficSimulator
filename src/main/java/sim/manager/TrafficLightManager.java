package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCILogic;
import org.eclipse.sumo.libtraci.TraCILogicVector;
import org.eclipse.sumo.libtraci.TraCIPhaseVector;
import org.eclipse.sumo.libtraci.TrafficLight;

import sim.model.SimTrafficLight;

/**
 * Manager class for accessing traffic light information via TraCI.
 *
 * This class provides simple helper methods to list all traffic lights,
 * read their current state and change the active phase if needed.
 */
public class TrafficLightManager {

    /**
     * Returns the IDs of all traffic lights in the current SUMO network.
     *
     * @return list of traffic light IDs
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
     * Returns the current red-yellow-green state string of a traffic light.
     *
     * The state is a sequence of characters such as "GrGr" where each
     * position corresponds to one signal group.
     *
     * @param tlsId traffic light ID in SUMO
     * @return current red-yellow-green state string
     */
    public String getCurrentPhase(String tlsId) {
        return TrafficLight.getRedYellowGreenState(tlsId);
    }

    /**
     * Creates simple {@link SimTrafficLight} objects for all traffic lights.
     *
     * Each object contains the traffic light ID and its current state string.
     *
     * @return list of {@link SimTrafficLight} snapshots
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

    /**
     * Returns the number of phases in the first program logic of this traffic light.
     *
     * If no logic is found or if the logic has no phases, the method returns 0.
     *
     * @param tlsId traffic light ID in SUMO
     * @return number of phases in the main program logic, or 0 if unknown
     * @throws Exception if the TraCI call fails
     */
    public int getPhaseCount(String tlsId) throws Exception {
        TraCILogicVector logics = TrafficLight.getCompleteRedYellowGreenDefinition(tlsId);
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
        TrafficLight.setPhase(tlsId, phaseIndex);
    }

    /**
     * Gibt die kontrollierten Lanes einer Ampel in der Reihenfolge des
     * RYG-Strings zurück.
     *
     * @param tlsId traffic light ID in SUMO
     * @return Liste der Lane-IDs in der gleichen Reihenfolge wie im RYG-String
     */
    public List<String> getControlledLanesOrdered(String tlsId) {
        List<String> result = new ArrayList<>();
        StringVector lanesVec = TrafficLight.getControlledLanes(tlsId);
        for (int i = 0; i < lanesVec.size(); i++) {
            result.add(lanesVec.get(i));
        }
        return result;
    }
}
