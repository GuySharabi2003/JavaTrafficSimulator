
import it.polito.appeal.traci.SumoTraciConnection;
import java.util.ArrayList;
import java.util.List;
import de.tudresden.sumo.objects.SumoStringList;
import de.tudresden.sumo.objects.SumoPosition2D;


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

    public SumoPosition2D getPosition(String id) throws Exception {
        return (SumoPosition2D) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getPosition(id));
    }

    public double getVehicleSpeed(String id) throws Exception {
        return getVehicle(id).getSpeed();
    }

    public String getVehicleRoad(String id) throws Exception {
        return getVehicle(id).getRoadId();
    }

    public String getVehicleLane(String id) throws Exception {
        return getVehicle(id).getLaneId();
    }

    public int getVehicleLaneIndex(String id) throws Exception {
        return getVehicle(id).getLaneIndex();
    }

    public String getVehicleRoute(String id) throws Exception {
        return getVehicle(id).getRouteID();
    }

    public String getVehicleType(String id) throws Exception {
        return getVehicle(id).getTypeID();
    }

    public double getVehicleLength(String id) throws Exception {
        return getVehicle(id).getLength();
    }

    public double getVehicleWidth(String id) throws Exception {
        return getVehicle(id).getWidth();
    }

    public double getVehicleAngle(String id) throws Exception {
        return getVehicle(id).getAngle();
    }

    List<Object[]> getVehicleNextTLS(String id) throws Exception {
        return getVehicle(id).getNextTLS();
    }

    public void setVehicleSpeed(String id, double speed) throws Exception {
        getVehicle(id).setSpeed(speed);
    }

    public void slowDownVehicle(String id, double delta) throws Exception {
        Vehicle v = getVehicle(id);
        double currentSpeed = v.getSpeed();
        v.setSpeed(Math.max(0, currentSpeed - delta));
    }

    public void accelerateVehicle(String vehicleId, double delta) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        v.setSpeed(v.getSpeed() + delta);
    }

    public void changeVehicleLane(String vehicleId, byte laneIndex, double duration) throws Exception {
        Vehicle v = getVehicle(vehicleId);  // Vehicle-Objekt erzeugen
        v.changeLane(laneIndex, duration);  // Methode in Vehicle aufrufen
    }

    public void moveVehicleToXY(String vehicleId, String edgeId, int lane, double x, double y, double angle, boolean keepRoute) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        byte kr = (byte) (keepRoute ? 1 : 0);
        v.moveToXY(edgeId, lane, x, y, angle, kr);
    }

    public void setVehicleRoute(String vehicleId, SumoStringList edgeList) throws Exception {
        getVehicle(vehicleId).setRoute(vehicleId, edgeList);
    }

    public List<Vehicle> getVehiclesOnRoad(String roadId) throws Exception {
        List<Vehicle> allVehicles = getVehicles();
        List<Vehicle> vehiclesOnRoad = new ArrayList<>();
        for (Vehicle v : allVehicles) {
            if (v.getRoadId().equals(roadId)) {
                vehiclesOnRoad.add(v);
            }
        }
        return vehiclesOnRoad;
    }

    public List<Vehicle> getVehiclesOnLane(String roadId, int laneIndex) throws Exception {
        List<Vehicle> allVehicles = getVehicles();
        List<Vehicle> vehiclesOnLane = new ArrayList<>();
        for (Vehicle v : allVehicles) {
            if (v.getRoadId().equals(roadId) && v.getLaneIndex() == laneIndex) {
                vehiclesOnLane.add(v);
            }
        }
        return vehiclesOnLane;
    }
    
    public boolean isVehicleOnRoad(String vehicleId, String roadId) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        String currentRoad = v.getRoadId();
        return roadId != null && roadId.equals(currentRoad);
    }

    public boolean isVehicleOnLane(String vehicleId, String roadId, int laneIndex) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        return roadId.equals(v.getRoadId()) && v.getLaneIndex() == laneIndex;
    }
    public List<Vehicle> getVehiclesOnRoute(String routeId) throws Exception {
        List<Vehicle> allVehicles = getVehicles();
        List<Vehicle> vehiclesOnRoute = new ArrayList<>();
        for (Vehicle v : allVehicles) {
            if (routeId.equals(v.getRouteID())) {
                vehiclesOnRoute.add(v);
            }
        }
        return vehiclesOnRoute;
    }

    public List<Object[]> getNextTLSForVehicle(String vehicleId) throws Exception {
        return getVehicle(vehicleId).getNextTLS();
    }

    public void stopAllVehicles() throws Exception {
    for (Vehicle v : getVehicles()) {
        v.setSpeed(0);
        }
    }
    public void rerouteVehicle(String vehicleId, SumoStringList newRoute) throws Exception {
        getVehicle(vehicleId).setRoute(vehicleId, newRoute);
    }


}
