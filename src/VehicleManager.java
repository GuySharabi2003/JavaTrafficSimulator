package src;

import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.cmd.Vehicle;

public class VehicleManager {
    private SumoTraciConnection conn;

    public VehicleManager(SumoTraciConnection conn) {
        this.conn = conn;
    }

    public Object getVehicleList() throws Exception {
        return conn.do_job_get(Vehicle.getIDList());
    }

    public Object getVehiclePosition(String vehicleId) throws Exception {
        return conn.do_job_get(Vehicle.getPosition(vehicleId));
    }
}