package sim.config;

/**
 * Central configuration for simulation parameters.
 *
 * In Milestone 2 you can just set the fields here.
 * Later, a GUI can read/write these values at runtime.
 */
public class SimConfig {

    // --- 1. Simulation / Zeitsteuerung ---
    private double stepLengthSeconds = 1.0;   // --step-length
    private long tickSleepMillis = 200;
    private double maxSimulationTime = 0.0;   // [s], 0 = unbegrenzt
    private int initialRandomVehicles = 100;

    // --- 2. SUMO / Pfade & Start ---
    private String sumoConfigFile = "SumoConfig/sumo.sumocfg";
    private String defaultWindowsSumo = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
    private String defaultMacSumo     = "/opt/homebrew/bin/sumo";
    private String defaultLinuxSumo   = "sumo";
    private boolean useGui = true; // sumo-gui vs. sumo

    // --- 3. Live vehicle spawning ---
    private int liveSpawnPerTick = 0;
    private double liveSpawnStartTime = 0.0;   // [s]
    private double liveSpawnEndTime   = 1e9;   // [s]
    private int liveSpawnEveryTicks   = 1;     // alle n Ticks
    private int maxLiveVehicles       = 0;     // 0 = unbegrenzt

    // Edges-Auswahl für Spawns (keine GUI-Unterstützung im aktuellen Milestone)

    // --- 4. Vehicle type distribution ---
    private double probCar       = 0.55;
    private double probBus       = 0.15;
    private double probTruck     = 0.15;
    private double probTaxi      = 0.10;
    private double probEmergency = 0.05;

    // --- 5. Traffic light control ---
    // Strategie-Name für die Ampelsteuerung, z.B. "adaptive" oder "roundRobin"
    private int userLockTicks = 10;
    private String tlStrategy = "adaptive";
    private int minGreenTicks = 10;
    private int maxGreenTicks = 40;
    // Wahrscheinlichkeit für zufälligen Phasenwechsel pro Tick zwischen minGreen und maxGreen
    private double randomTlSwitchProbability = 0.05;
    private int maxRedTicks   = 200;
    private int hysteresis    = 2;
    private double queueSpeedThreshold = 1.0; // [m/s]
    private double maxQueueDistance    = 80.0;   // [m]
    private boolean emergencyPriorityEnabled = true;
    private double emergencyBoostFactor = 2.0; // Emergency zählt wie 2 Fahrzeuge
    private int minQueueForSwitch = 1;
    private boolean logPhaseLaneMapping = false;

    // --- 6. Logging / Debug ---
    private boolean logTrafficLightDecisions = false;
    private boolean logTlsStatesPerTick = false;
    private boolean logVehicleCountPerTick = false;
    private boolean logVehicleDetails = false;

    // danach die Getter/Setter in derselben Reihenfolge ...

    // getters + setters (damit GUI später ändern kann)

    public double getStepLengthSeconds() {
        return stepLengthSeconds;
    }

    public void setStepLengthSeconds(double stepLengthSeconds) {
        this.stepLengthSeconds = stepLengthSeconds;
    }

    public int getInitialRandomVehicles() {
        return initialRandomVehicles;
    }

    public void setInitialRandomVehicles(int initialRandomVehicles) {
        this.initialRandomVehicles = initialRandomVehicles;
    }

    public long getTickSleepMillis() {
        return tickSleepMillis;
    }

    public void setTickSleepMillis(long tickSleepMillis) {
        this.tickSleepMillis = tickSleepMillis;
    }

    public int getLiveSpawnPerTick() {
        return liveSpawnPerTick;
    }

    public void setLiveSpawnPerTick(int liveSpawnPerTick) {
        this.liveSpawnPerTick = liveSpawnPerTick;
    }

    public double getLiveSpawnStartTime() { return liveSpawnStartTime; }
    public void setLiveSpawnStartTime(double liveSpawnStartTime) { this.liveSpawnStartTime = liveSpawnStartTime; }

    public double getLiveSpawnEndTime() { return liveSpawnEndTime; }
    public void setLiveSpawnEndTime(double liveSpawnEndTime) { this.liveSpawnEndTime = liveSpawnEndTime; }

    public int getLiveSpawnEveryTicks() { return liveSpawnEveryTicks; }
    public void setLiveSpawnEveryTicks(int liveSpawnEveryTicks) { this.liveSpawnEveryTicks = liveSpawnEveryTicks; }

    public int getMaxLiveVehicles() {
        return maxLiveVehicles;
    }

    public void setMaxLiveVehicles(int maxLiveVehicles) {
        this.maxLiveVehicles = maxLiveVehicles;
    }

    public double getProbCar() {
        return probCar;
    }

    public void setProbCar(double probCar) {
        this.probCar = probCar;
    }

    public double getProbBus() {
        return probBus;
    }

    public void setProbBus(double probBus) {
        this.probBus = probBus;
    }

    public double getProbTruck() {
        return probTruck;
    }

    public void setProbTruck(double probTruck) {
        this.probTruck = probTruck;
    }

    public double getProbTaxi() {
        return probTaxi;
    }

    public void setProbTaxi(double probTaxi) {
        this.probTaxi = probTaxi;
    }

    public double getProbEmergency() {
        return probEmergency;
    }

    public void setProbEmergency(double probEmergency) {
        this.probEmergency = probEmergency;
    }

    public int getUserLockTicks() {
        return userLockTicks;
    }

    public void setUserLockTicks(int userLockTicks) {
        this.userLockTicks = userLockTicks;
    }

    public String getTlStrategy() {
        return tlStrategy;
    }

    public void setTlStrategy(String tlStrategy) {
        this.tlStrategy = tlStrategy;
    }

    public int getMinGreenTicks() {
        return minGreenTicks;
    }

    public void setMinGreenTicks(int minGreenTicks) {
        this.minGreenTicks = minGreenTicks;
    }

    public int getMaxGreenTicks() {
        return maxGreenTicks;
    }

    public void setMaxGreenTicks(int maxGreenTicks) {
        this.maxGreenTicks = maxGreenTicks;
    }

    public double getRandomTlSwitchProbability() {
        return randomTlSwitchProbability;
    }

    public void setRandomTlSwitchProbability(double randomTlSwitchProbability) {
        this.randomTlSwitchProbability = randomTlSwitchProbability;
    }

    public int getMaxRedTicks() {
        return maxRedTicks;
    }

    public void setMaxRedTicks(int maxRedTicks) {
        this.maxRedTicks = maxRedTicks;
    }

    public int getHysteresis() {
        return hysteresis;
    }

    public void setHysteresis(int hysteresis) {
        this.hysteresis = hysteresis;
    }

    public double getQueueSpeedThreshold() {
        return queueSpeedThreshold;
    }

    public void setQueueSpeedThreshold(double queueSpeedThreshold) {
        this.queueSpeedThreshold = queueSpeedThreshold;
    }

    public double getMaxQueueDistance() {
        return maxQueueDistance;
    }

    public void setMaxQueueDistance(double maxQueueDistance) {
        this.maxQueueDistance = maxQueueDistance;
    }

    public String getSumoConfigFile() { return sumoConfigFile; }
    public void setSumoConfigFile(String sumoConfigFile) { this.sumoConfigFile = sumoConfigFile; }

    public String getDefaultWindowsSumo() { return defaultWindowsSumo; }
    public void setDefaultWindowsSumo(String v) { this.defaultWindowsSumo = v; }

    public String getDefaultMacSumo() { return defaultMacSumo; }
    public void setDefaultMacSumo(String v) { this.defaultMacSumo = v; }

    public String getDefaultLinuxSumo() { return defaultLinuxSumo; }
    public void setDefaultLinuxSumo(String v) { this.defaultLinuxSumo = v; }

    public boolean isEmergencyPriorityEnabled() {
        return emergencyPriorityEnabled;
    }

    public void setEmergencyPriorityEnabled(boolean emergencyPriorityEnabled) {
        this.emergencyPriorityEnabled = emergencyPriorityEnabled;
    }

    public boolean isUseGui() {
        return useGui;
    }

    public void setUseGui(boolean useGui) {
        this.useGui = useGui;
    }

    public double getMaxSimulationTime() {
        return maxSimulationTime;
    }

    public void setMaxSimulationTime(double maxSimulationTime) {
        this.maxSimulationTime = maxSimulationTime;
    }

    public double getEmergencyBoostFactor() {
        return emergencyBoostFactor;
    }

    public void setEmergencyBoostFactor(double emergencyBoostFactor) {
        this.emergencyBoostFactor = emergencyBoostFactor;
    }

    public boolean isLogTrafficLightDecisions() {
        return logTrafficLightDecisions;
    }

    public void setLogTrafficLightDecisions(boolean logTrafficLightDecisions) {
        this.logTrafficLightDecisions = logTrafficLightDecisions;
    }

    public int getMinQueueForSwitch() {
        return minQueueForSwitch;
    }

    public void setMinQueueForSwitch(int minQueueForSwitch) {
        this.minQueueForSwitch = minQueueForSwitch;
    }

    public boolean isLogPhaseLaneMapping() {
        return logPhaseLaneMapping;
    }

    public void setLogPhaseLaneMapping(boolean logPhaseLaneMapping) {
        this.logPhaseLaneMapping = logPhaseLaneMapping;
    }

    public boolean isLogTlsStatesPerTick() { return logTlsStatesPerTick; }
    public void setLogTlsStatesPerTick(boolean v) { this.logTlsStatesPerTick = v; }

    public boolean isLogVehicleCountPerTick() { return logVehicleCountPerTick; }
    public void setLogVehicleCountPerTick(boolean v) { this.logVehicleCountPerTick = v; }

    public boolean isLogVehicleDetails() { return logVehicleDetails; }
    public void setLogVehicleDetails(boolean v) { this.logVehicleDetails = v; }

    public boolean adjustTickSleepMillis(boolean increase, int amount) {
        long current = getTickSleepMillis();
        long newMillis;
        if (increase) {
            newMillis = current + amount;
        } else {
            newMillis = current - amount;
        }
        long minTickSpeed = 100;
        if (newMillis < minTickSpeed) {
            setTickSleepMillis(minTickSpeed);
            return false;
        }
        setTickSleepMillis(newMillis);
        return true;
    }

    public boolean adjustTickSleepMillisFixed(int newMillis) {
        int minTickSpeed = 100;
        if (newMillis < minTickSpeed) {
            setTickSleepMillis(minTickSpeed);
            return false;
        }
        setTickSleepMillis(newMillis);
        return true;
    }

}
