package sim.model;

/**
 * Immutable snapshot of a vehicle in the current SUMO simulation step.
 * Values are taken from libtraci at the moment the object is created.
 */
public class SimVehicle {
    private final String id;
    private final double x;
    private final double y;
    private final double speed;
    private final String roadId;
    private final String laneId;
    private final int laneIndex;
    private final String routeId;
    private final String typeId;
    private final double length;
    private final double width;
    private final double angle;

    /**
     * Creates a new immutable snapshot of a vehicle.
     *
     * @param id        vehicle id in SUMO
     * @param x         x position in world coordinates
     * @param y         y position in world coordinates
     * @param speed     current speed [m/s]
     * @param roadId    current edge/road id
     * @param laneId    current lane id
     * @param laneIndex lane index on the edge (0 = rightmost)
     * @param routeId   current route id
     * @param typeId    vehicle type id
     * @param length    vehicle length [m]
     * @param width     vehicle width [m]
     * @param angle     heading angle [deg]
     */
    public SimVehicle(String id,
                      double x,
                      double y,
                      double speed,
                      String roadId,
                      String laneId,
                      int laneIndex,
                      String routeId,
                      String typeId,
                      double length,
                      double width,
                      double angle) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.roadId = roadId;
        this.laneId = laneId;
        this.laneIndex = laneIndex;
        this.routeId = routeId;
        this.typeId = typeId;
        this.length = length;
        this.width = width;
        this.angle = angle;
    }

    public String getId()      { return id; }
    public double getX()       { return x; }
    public double getY()       { return y; }
    public double getSpeed()   { return speed; }
    public String getRoadId()  { return roadId; }
    public String getLaneId()  { return laneId; }
    public int getLaneIndex()  { return laneIndex; }
    public String getRouteID() { return routeId; }
    public String getTypeID()  { return typeId; }
    public double getLength()  { return length; }
    public double getWidth()   { return width; }
    public double getAngle()   { return angle; }
}