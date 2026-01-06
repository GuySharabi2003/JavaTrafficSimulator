package sim.model;

import org.eclipse.sumo.libtraci.TraCIColor;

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
    private final String nextTlsInfo;
    private final TraCIColor color;

    // Statistik-Felder (für "light" optional leer)
    private final Double lateralSpeed;
    private final Double acceleration;
    private final Double slope;
    private final Double waitingTime;
    private final Double distance;
    private final Double accumulatedWaitingTime;
    private final Double timeLoss;
    private final Double emissionsCO2;
    private final Double emissionsHC;
    private final Double emissionsPMx;
    private final Double emissionsNOx;
    private final Double emissionCO;
    private final Double noiseEmission;
    private final Double fuelConsumption;
    private final Double electricityConsumption;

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
                      Double distance,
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

    public Double getLateralSpeed()          { return lateralSpeed; }
    public Double getAcceleration()          { return acceleration; }
    public Double getSlope()                 { return slope; }
    public Double getWaitingTime()           { return waitingTime; }
    public Double getDistance()              { return distance; }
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
