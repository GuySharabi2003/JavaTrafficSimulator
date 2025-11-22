package src;

import it.polito.appeal.traci.SumoTraciConnection;

public class Vehicle {
    private String id;
    private SumoTraciConnection conn;

    public Vehicle(String id, SumoTraciConnection conn) {
        this.id = id;
        this.conn = conn;
    }

    public Object getPosition() throws Exception {
        // Statische Methode von SUMO-Vehicle direkt mit vollem Namen aufrufen
        return conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getPosition(id));
    }

    public Object getSpeed() throws Exception {
        return conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getSpeed(id));
    }

    public String getId() {
        return id;
    }
    
    @Override
    public String toString() {
        return "Vehicle{id='" + id + "'}";
    }
}
