package src;

import it.polito.appeal.traci.SumoTraciConnection;
import java.util.ArrayList;
import java.util.List;

public class VehicleManager {
    private SumoTraciConnection conn;

    public VehicleManager(SumoTraciConnection conn) {
        this.conn = conn;
    }

    public List<Vehicle> getVehicles() throws Exception {
        List<Vehicle> list = new ArrayList<>();
        Object idsRaw = conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getIDList());
        String[] ids = idsRaw.toString().replaceAll("\\[|\\]|\\s", "").split(",");
        for (String id : ids) {
            if (id.length() > 0) {
                list.add(new Vehicle(id, conn)); // Deine eigene Klasse!
            }
        }
        return list;
    }

    // Neue Methode: gib das Vehicle-Objekt zurück
    public Vehicle getVehicle(String id) {
        return new Vehicle(id, conn);
    }

    // Delegation an Vehicle (besser: möglichst konkrete Rückgabetypen verwenden)
    public Object getVehiclePosition(String id) throws Exception {
        return getVehicle(id).getPosition();
    }

    public Object getVehicleSpeed(String id) throws Exception {
        return getVehicle(id).getSpeed();
    }
}
