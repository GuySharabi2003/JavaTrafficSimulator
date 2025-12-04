// filepath: /Users/andrepacholak/Uni/java%20project/src/main/java/SimVehicle.java
import org.eclipse.sumo.libtraci.Vehicle;

public class SimVehicle {

    private final String id;

    public SimVehicle(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public double getSpeed() throws Exception {
        return Vehicle.getSpeed(id);
    }

    public String getRoadId() throws Exception {
        return Vehicle.getRoadID(id);
    }

    public String getLaneId() throws Exception {
        return Vehicle.getLaneID(id);
    }

    public int getLaneIndex() throws Exception {
        return Vehicle.getLaneIndex(id);
    }

    public String getRouteID() throws Exception {
        return Vehicle.getRouteID(id);
    }

    public String getTypeID() throws Exception {
        return Vehicle.getTypeID(id);
    }

    public double getLength() throws Exception {
        return Vehicle.getLength(id);
    }

    public double getWidth() throws Exception {
        return Vehicle.getWidth(id);
    }

    public double getAngle() throws Exception {
        return Vehicle.getAngle(id);
    }

    public String getPosition() throws Exception {
        // TODO: echte Position über libtraci holen
        return "(pos not implemented yet)";
    }

    public void setSpeed(double speed) throws Exception {
        Vehicle.setSpeed(id, speed);
    }

    @Override
    public String toString() {
        return "SimVehicle[" + id + "]";
    }
}