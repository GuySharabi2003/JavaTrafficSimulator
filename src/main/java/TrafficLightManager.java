import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TrafficLight;

import java.util.ArrayList;
import java.util.List;

public class TrafficLightManager {

    public TrafficLightManager() {
        // keine Connection mehr nötig
    }

    public List<String> getAllTrafficLights() {
        StringVector ids = TrafficLight.getIDList();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            result.add(ids.get(i));
        }
        return result;
    }

    public String getCurrentPhase(String tlsId) {
        // Rückgabetyp in deiner libtraci-Version ist offenbar int
        int phaseIndex = TrafficLight.getPhase(tlsId);
        return String.valueOf(phaseIndex);
    }

    // nach Bedarf weitere Methoden: setPhase, getProgram, setProgram, etc.
}