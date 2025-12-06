package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TrafficLight;

import sim.model.SimTrafficLight;

public class TrafficLightManager {

    public List<String> getAllTrafficLights() {
        StringVector ids = TrafficLight.getIDList();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            result.add(ids.get(i));
        }
        return result;
    }

    public String getCurrentPhase(String tlsId) {
        return TrafficLight.getRedYellowGreenState(tlsId);
    }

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

    public int getPhaseCount(String tlsId) throws Exception {
        // Anzahl Phasen aus kompletter Definition
        return TrafficLight.getCompleteRedYellowGreenDefinition(tlsId).size();
    }

    public void setPhase(String tlsId, int phaseIndex) throws Exception {
        TrafficLight.setPhase(tlsId, phaseIndex);
    }
}
