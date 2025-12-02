import de.tudresden.sumo.objects.SumoStringList;
import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.objects.SumoPosition2D;
import de.tudresden.sumo.objects.SumoNextTLS;

/** Wrapper for a single SUMO vehicle using TraaS. */
public class Vehicle {

    private String id;
    private SumoTraciConnection conn;

    public Vehicle(String id, SumoTraciConnection conn) {
        this.id = id;
        this.conn = conn;
    }

    /** Vehicle id as used in SUMO. */
    public String getId() {
        return id;
    }

    /** Current 2D position (x,y). */
    public SumoPosition2D getPosition() throws Exception {
        return (SumoPosition2D) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getPosition(id));
    }

    /** Current speed. */
    public double getSpeed() throws Exception {
        return (Double) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getSpeed(id));
    }

    /** Current heading angle. */
    public double getAngle() throws Exception {
        return (Double) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getAngle(id));
    }

    /** Current edge id. */
    public String getRoadId() throws Exception {
        return (String) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getRoadID(id));
    }

    /** Current lane id. */
    public String getLaneId() throws Exception {
        return (String) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getLaneID(id));
    }

    /** Current lane index. */
    public int getLaneIndex() throws Exception {
        return (Integer) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getLaneIndex(id));
    }

    /** Current route id. */
    public String getRouteID() throws Exception {
        return (String) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getRouteID(id));
    }

    /** Vehicle type id. */
    public String getTypeID() throws Exception {
        return (String) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getTypeID(id));
    }

    /** Upcoming traffic light information (currently empty with TraaS + SUMO 1.20). */
    public SumoNextTLS getNextTLS() throws Exception {
        return (SumoNextTLS) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getNextTLS(id));
    }

    /** Vehicle length. */
    public double getLength() throws Exception {
        return (Double) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getLength(id));
    }

    /** Vehicle width. */
    public double getWidth() throws Exception {
        return (Double) conn.do_job_get(
                de.tudresden.sumo.cmd.Vehicle.getWidth(id));
    }

    /** Set absolute speed. */
    public void setSpeed(double speed) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Vehicle.setSpeed(id, speed));
    }

    /** Replace current route with given edge list. */
    public void setRoute(String vehID, SumoStringList edgeList) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Vehicle.setRoute(vehID, edgeList));
    }

    /** Gradually slow down until given simulation time. */
    public void slowDown(double decel, double until) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Vehicle.slowDown(id, decel, until));
    }

    /** Change lane for a given duration. */
    public void changeLane(byte laneIndex, double duration) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Vehicle.changeLane(id, laneIndex, duration));
    }

    /**
     * Move vehicle to an (x,y) position on a specific edge/lane.
     */
    public void moveToXY(String edgeID, int lane,
                         double x, double y, double angle, byte keepRoute) throws Exception {
        conn.do_job_set(
                de.tudresden.sumo.cmd.Vehicle.moveToXY(id, edgeID, lane, x, y, angle, keepRoute));
    }

    @Override
    public String toString() {
        return "Vehicle{id='" + id + "'}";
    }
}
