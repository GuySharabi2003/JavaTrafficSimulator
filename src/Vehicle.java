import java.util.List;

import de.tudresden.sumo.objects.SumoStringList;
import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.objects.SumoPosition2D;


/**
 * Wrapper class for a SUMO Vehicle using TraaS API
 */
public class Vehicle {
    private String id;
    private SumoTraciConnection conn;

    public Vehicle(String id, SumoTraciConnection conn) {
        this.id = id;
        this.conn = conn;
    }

    /** Returns the current position as [x, y] */
    public SumoPosition2D getPosition() throws Exception {
        return (SumoPosition2D) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getPosition(id));
    }

    /** Returns the current speed of the vehicle */
    public double getSpeed() throws Exception {
        return (Double) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getSpeed(id));
    }

    /** Returns the vehicle ID */
    public String getId() {
        return id;
    }

    /** Returns the angle of the vehicle on the road */
    public double getAngle() throws Exception {
        return (Double) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getAngle(id));
    }

    /** Returns the current road ID */
    public String getRoadId() throws Exception {
        return (String) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getRoadID(id));
    }

    /** Returns the current lane ID */
    public String getLaneId() throws Exception {
        return (String) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getLaneID(id));
    }

    /** Returns the current lane index */
    public int getLaneIndex() throws Exception {
        return (Integer) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getLaneIndex(id));
    }

    /** Returns the route ID */
    public String getRouteID() throws Exception {
        return (String) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getRouteID(id));
    }

    /** Returns the vehicle type ID */
    public String getTypeID() throws Exception {
        return (String) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getTypeID(id));
    }

    /**
     * Returns the next traffic lights along the route
     * List of Object[]{TLS-ID, distance, phase}
     */
    public List<Object[]> getNextTLS() throws Exception {
        return (List<Object[]>) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getNextTLS(id));
    }

    /** Returns the vehicle length */
    public double getLength() throws Exception {
        return (Double) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getLength(id));
    }

    /** Returns the vehicle width */
    public double getWidth() throws Exception {
        return (Double) conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getWidth(id));
    }

    /** Sets the vehicle speed */
    public void setSpeed(double speed) throws Exception {
        conn.do_job_set(de.tudresden.sumo.cmd.Vehicle.setSpeed(id, speed));
    }

    /** Sets the vehicle route */
    public void setRoute(String vehID, SumoStringList edgeList) throws Exception {
        conn.do_job_set(de.tudresden.sumo.cmd.Vehicle.setRoute(vehID, edgeList));
    }


    /** Slows down the vehicle by a given deceleration until a certain time */
    public void slowDown(double decel, double until) throws Exception {
        conn.do_job_set(de.tudresden.sumo.cmd.Vehicle.slowDown(id, decel, until));
    }

    /** Changes the vehicle lane */
    public void changeLane(byte laneIndex, double duration) throws Exception {
        conn.do_job_set(de.tudresden.sumo.cmd.Vehicle.changeLane(id, laneIndex, duration));
    }

    /**
     * Moves the vehicle to a specific position on a given edge/lane
     * @param edgeID Target edge ID
     * @param lane Target lane index
     * @param x X-coordinate
     * @param y Y-coordinate
     * @param angle Angle of the vehicle
     * @param keepRoute Whether to keep the original route
     */
    public void moveToXY(String edgeID, int lane, double x, double y, double angle, byte keepRoute) throws Exception {
        conn.do_job_set(de.tudresden.sumo.cmd.Vehicle.moveToXY(id, edgeID, lane, x, y, angle, keepRoute));
    }

    @Override
    public String toString() {
        return "Vehicle{id='" + id + "'}";
    }
}