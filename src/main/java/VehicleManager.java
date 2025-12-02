import it.polito.appeal.traci.SumoTraciConnection;
import java.util.ArrayList;
import java.util.List;
import de.tudresden.sumo.objects.SumoStringList;
import de.tudresden.sumo.objects.SumoPosition2D;
import de.tudresden.sumo.objects.SumoNextTLS;

public class VehicleManager {

    // Shared TraCI connection to SUMO
    private SumoTraciConnection conn;

    public VehicleManager(SumoTraciConnection conn) {
        this.conn = conn;
    }

    // Return all vehicles currently known by SUMO as wrapper objects
    public List<Vehicle> getVehicles() throws Exception {
        List<Vehicle> list = new ArrayList<>();
        Object idsRaw = conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getIDList());
        String[] ids = idsRaw.toString().replaceAll("\\[|\\]|\\s", "").split(",");
        for (String id : ids) {
            if (id.length() > 0) {
                list.add(new Vehicle(id, conn));
            }
        }
        return list;
    }

    // Create a wrapper object for a single vehicle id
    public Vehicle getVehicle(String id) {
        return new Vehicle(id, conn);
    }

    // Convenience wrapper around Vehicle.getPosition()
    public SumoPosition2D getPosition(String id) throws Exception {
        return getVehicle(id).getPosition();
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

    public void setVehicleSpeed(String id, double speed) throws Exception {
        getVehicle(id).setSpeed(speed);
    }

    // Reduce speed by delta but not below zero
    public void slowDownVehicle(String id, double delta) throws Exception {
        Vehicle v = getVehicle(id);
        double currentSpeed = v.getSpeed();
        v.setSpeed(Math.max(0, currentSpeed - delta));
    }

    // Increase speed by delta
    public void accelerateVehicle(String vehicleId, double delta) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        v.setSpeed(v.getSpeed() + delta);
    }

    // Change lane for a given duration
    public void changeVehicleLane(String vehicleId, byte laneIndex, double duration) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        v.changeLane(laneIndex, duration);
    }

    // Move vehicle to absolute XY position
    public void moveVehicleToXY(String vehicleId, String edgeId, int lane,
                                double x, double y, double angle, boolean keepRoute) throws Exception {
        Vehicle v = getVehicle(vehicleId);
        byte kr = (byte) (keepRoute ? 1 : 0);
        v.moveToXY(edgeId, lane, x, y, angle, kr);
    }

    // Replace current route with given edge list
    public void setVehicleRoute(String vehicleId, SumoStringList edgeList) throws Exception {
        getVehicle(vehicleId).setRoute(vehicleId, edgeList);
    }

    // Filter all vehicles that are currently on a given edge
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

    // Filter all vehicles that are on a given edge and lane index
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

    // All vehicles whose current route id matches routeId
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

    // Convenience wrapper around Vehicle.getNextTLS()
    public SumoNextTLS getNextTLS(String vehicleId) throws Exception {
        return getVehicle(vehicleId).getNextTLS();
    }

    // Set speed of all vehicles to zero
    public void stopAllVehicles() throws Exception {
        for (Vehicle v : getVehicles()) {
            v.setSpeed(0);
        }
    }

    // Apply a new route to a single vehicle
    public void rerouteVehicle(String vehicleId, SumoStringList newRoute) throws Exception {
        getVehicle(vehicleId).setRoute(vehicleId, newRoute);
    }
}
