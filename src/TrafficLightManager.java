import java.util.ArrayList;
import java.util.List;

import it.polito.appeal.traci.SumoTraciConnection;

public class TrafficLightManager {

    // Shared TraCI connection to SUMO
    private SumoTraciConnection conn;

    public TrafficLightManager(SumoTraciConnection conn) {
        this.conn = conn;
    }

    // Return all traffic light ids
    public List<String> getAllTrafficLights() throws Exception {
        Object idsRaw = conn.do_job_get(de.tudresden.sumo.cmd.Trafficlight.getIDList());
        String[] ids = idsRaw.toString().replaceAll("\\[|\\]|\\s", "").split(",");
        List<String> tlsList = new ArrayList<>();
        for (String id : ids) {
            if (!id.isEmpty()) {
                tlsList.add(id);
            }
        }
        return tlsList;
    }

    // Current RYG state string for one traffic light
    public String getCurrentPhase(String tlsId) throws Exception {
        return (String) conn.do_job_get(
                de.tudresden.sumo.cmd.Trafficlight.getRedYellowGreenState(tlsId));
    }

    // Set active phase index
    public void setPhase(String tlsId, int phaseIndex) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Trafficlight.setPhase(tlsId, phaseIndex));
    }

    // Set duration of the current phase
    public void setPhaseDuration(String tlsId, double duration) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Trafficlight.setPhaseDuration(tlsId, duration));
    }
}
