package sim.model;

import org.eclipse.sumo.libtraci.TraCIColor;

/**
 * Mutable reusable snapshot of a vehicle in the current SUMO simulation step.
 * Values are refreshed by the VehicleManager to avoid per-tick allocations.
 */
public class SimVehicle {
    private final String id;
    private double x;
    private double y;
    private double speed;
    private String roadId;
    private String laneId;
    private int laneIndex;
    private String routeId;
    private String typeId;
    private double length;
    private double width;
    private double angle;
    private String nextTlsInfo;
    private TraCIColor color;

    // Statistik-Felder (für "light" optional leer)
    private Double lateralSpeed;
    private Double acceleration;
    private Double slope;
    private Double waitingTime;
    private double distance;
    private Double accumulatedWaitingTime;
    private Double timeLoss;
    private Double emissionsCO2;
    private Double emissionsHC;
    private Double emissionsPMx;
    private Double emissionsNOx;
    private Double emissionCO;
    private Double noiseEmission;
    private Double fuelConsumption;
    private Double electricityConsumption;

    private long lastSeenTick = -1L;

    // Standard/light-Konstruktor: nur Basisdaten
    public SimVehicle(String id,
                      double x,
                      double y,
                      double speed,
                      String roadId,
                      String laneId,
                      int laneIndex,
                      String routeId,
                      String typeId,
                      TraCIColor color,
                      double length,
                      double width,
                      double angle,
                      String nextTlsInfo,
                      double distance
                    ) {
       this(id, x, y, speed, roadId, laneId, laneIndex, routeId, typeId,
           color, length, width, angle, nextTlsInfo,
           null, null, null, null, distance, null, null,
           null, null, null, null, null, null, null, null);
    }

    // Full-Konstruktor: inkl. Statistik-Felder
    public SimVehicle(String id,
                      double x,
                      double y,
                      double speed,
                      String roadId,
                      String laneId,
                      int laneIndex,
                      String routeId,
                      String typeId,
                      TraCIColor color,
                      double length,
                      double width,
                      double angle,
                      String nextTlsInfo,
                      Double lateralSpeed,
                      Double acceleration,
                      Double slope,
                      Double waitingTime,
                      double distance,
                      Double accumulatedWaitingTime,
                      Double timeLoss,
                      Double emissionsCO2,
                      Double emissionsHC,
                      Double emissionsPMx,
                      Double emissionsNOx,
                      Double emissionCO,
                      Double noiseEmission,
                      Double fuelConsumption,
                      Double electricityConsumption) {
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
        this.nextTlsInfo = nextTlsInfo;

        this.lateralSpeed = lateralSpeed;
        this.acceleration = acceleration;
        this.slope = slope;
        this.waitingTime = waitingTime;
        this.distance = distance;
        this.accumulatedWaitingTime = accumulatedWaitingTime;
        this.timeLoss = timeLoss;
        this.emissionsCO2 = emissionsCO2;
        this.emissionsHC = emissionsHC;
        this.emissionsPMx = emissionsPMx;
        this.emissionsNOx = emissionsNOx;
        this.emissionCO = emissionCO;
        this.noiseEmission = noiseEmission;
        this.fuelConsumption = fuelConsumption;
        this.electricityConsumption = electricityConsumption;
        this.color = color;
    }

    public void update(double x,
                       double y,
                       double speed,
                       String roadId,
                       String laneId,
                       int laneIndex,
                       String routeId,
                       String typeId,
                       TraCIColor color,
                       double length,
                       double width,
                       double angle,
                       String nextTlsInfo,
                       Double lateralSpeed,
                       Double acceleration,
                       Double slope,
                       Double waitingTime,
                       double distance,
                       Double accumulatedWaitingTime,
                       Double timeLoss,
                       Double emissionsCO2,
                       Double emissionsHC,
                       Double emissionsPMx,
                       Double emissionsNOx,
                       Double emissionCO,
                       Double noiseEmission,
                       Double fuelConsumption,
                       Double electricityConsumption,
                       long seenTick) {
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.roadId = roadId;
        this.laneId = laneId;
        this.laneIndex = laneIndex;
        this.routeId = routeId;
        this.typeId = typeId;
        this.color = color;
        this.length = length;
        this.width = width;
        this.angle = angle;
        this.nextTlsInfo = nextTlsInfo;
        this.lateralSpeed = lateralSpeed;
        this.acceleration = acceleration;
        this.slope = slope;
        this.waitingTime = waitingTime;
        this.distance = distance;
        this.accumulatedWaitingTime = accumulatedWaitingTime;
        this.timeLoss = timeLoss;
        this.emissionsCO2 = emissionsCO2;
        this.emissionsHC = emissionsHC;
        this.emissionsPMx = emissionsPMx;
        this.emissionsNOx = emissionsNOx;
        this.emissionCO = emissionCO;
        this.noiseEmission = noiseEmission;
        this.fuelConsumption = fuelConsumption;
        this.electricityConsumption = electricityConsumption;
        this.lastSeenTick = seenTick;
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
    public String getNextTlsInfo() { return nextTlsInfo; }
    public TraCIColor getColor()   { return color; }

    public long getLastSeenTick() { return lastSeenTick; }

    public Double getLateralSpeed()          { return lateralSpeed; }
    public Double getAcceleration()          { return acceleration; }
    public Double getSlope()                 { return slope; }
    public Double getWaitingTime()           { return waitingTime; }
    public double getDistance()              { return distance; }
    public Double getAccumulatedWaitingTime(){ return accumulatedWaitingTime; }
    public Double getTimeLoss()              { return timeLoss; }
    public Double getEmissionsCO2()          { return emissionsCO2; }
    public Double getEmissionsHC()           { return emissionsHC; }
    public Double getEmissionsPMx()          { return emissionsPMx; }
    public Double getEmissionsNOx()          { return emissionsNOx; }
    public Double getEmissionCO()            { return emissionCO; }
    public Double getNoiseEmission()         { return noiseEmission; }
    public Double getFuelConsumption()       { return fuelConsumption; }
    public Double getElectricityConsumption(){ return electricityConsumption; }
}
