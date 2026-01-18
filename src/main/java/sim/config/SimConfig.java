package sim.config;

/**
 * Central configuration class for all simulation parameters.
 * These values control timing, vehicle spawning, traffic lights and logging
 * behavior.
 */
public class SimConfig {

    // --- 1. Simulation / Time control ---
    private double stepLengthSeconds = 1.0; // --step-length
    private long tickSleepMillis = 1000;
    private double maxSimulationTime = 0.0; // [s], 0 = unlimited
    private int initialRandomVehicles = 100;

    // --- 2. SUMO / Paths & startup ---
        private String sumoConfigFile = sim.util.ResourceExtractor.getBaseDir()
            .resolve("SumoConfig")
            .resolve("sumo.sumocfg")
            .toString();

    /**
     * CConstructor that takes the path to the .sumocfg file.
     */
    public SimConfig(String sumoConfigFile) {
        this.sumoConfigFile = sumoConfigFile;
    }

    /**
     * Standard constructor (uses default path).
     */
    public SimConfig() {
        // Default bleibt erhalten
    }

    private String defaultWindowsSumo = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
    private String defaultMacSumo = "/opt/homebrew/bin/sumo";
    private String defaultLinuxSumo = "sumo";
    private boolean useGui = false; // sumo-gui vs. sumo (default: no external SUMO GUI)

    // --- Optimization flags (backend performance) ---
    // Cache mostly static vehicle properties (length/width/color) per vehicle to
    // avoid repeated TraCI calls
    private boolean cacheVehicleStaticProps = true;
    // Update period for nextTLS info in ticks (>=1). Higher values reduce TraCI
    // calls.
    private int nextTlsInfoUpdatePeriod = 20;
    // Update period for vehicle color (TraCIColor) in ticks (>=1). Allows
    // occasional refresh when colors change.
    private int vehicleColorUpdatePeriod = 5;

    // --- 3. Live vehicle spawning ---
    private int liveSpawnPerTick = 0;
    private double liveSpawnStartTime = 0.0; // [s]
    private double liveSpawnEndTime = 1e9; // [s]
    private int liveSpawnEveryTicks = 1; // every n ticks
    private int maxLiveVehicles = 0; // 0 = unlimited

    // --- 4. Vehicle type distribution ---
    private double probCar = 0.55;
    private double probBus = 0.15;
    private double probTruck = 0.15;
    private double probTaxi = 0.10;
    private double probEmergency = 0.05;

    // --- 5. Traffic light control ---
    // Strategy name for traffic light control, e.g. "adaptive" or "roundRobin"
    private int userLockTicks = 10;
    private String tlStrategy = "adaptive";
    private int minGreenTicks = 10;
    private int maxGreenTicks = 40;
    // Probability for random phase switch per tick between minGreen and maxGreen
    private double randomTlSwitchProbability = 0.05;
    private int maxRedTicks = 200;
    private int yellowMaxTicks = 3;
    private int hysteresis = 2;
    private double queueSpeedThreshold = 1.0; // [m/s]
    private double maxQueueDistance = 80.0; // [m]
    private boolean emergencyPriorityEnabled = true;
    private double emergencyBoostFactor = 2.0; // Emergency counts as 2 vehicles
    private int minQueueForSwitch = 1;
    private boolean logPhaseLaneMapping = true;

    // --- 6. Logging / Debug ---
    private boolean logTrafficLightDecisions = true;
    private boolean logTlsStatesPerTick = true;
    private boolean logVehicleCountPerTick = true;
    private boolean logVehicleDetails = true;
    private boolean logLiveSpawning = true;
    private boolean logConfigChanges = true;

    // --- 7. Dashboard emissions aggregation ---
    // How often to refresh aggregated emissions (in ticks); higher = less overhead
    private int emissionUpdatePeriodTicks = 30; // default ~ every 30 ticks
    // Use vehicle-based aggregation (fewer TraCI calls) instead of summing all
    // edges
    private boolean aggregateEmissionsByVehicles = true;

    // --- 8. Dashboard refresh intervals ---
    // Overall UI refresh period for the dashboard (in ticks)
    private int dashboardRefreshPeriodTicks = 1;
    // Per-section UI refresh periods (in ticks)
    private int dashboardTopRefreshPeriodTicks = 1;
    private int dashboardMidRefreshPeriodTicks = 1;
    private int dashboardBottomRefreshPeriodTicks = 1;

    // getters + setters
    public boolean isCacheVehicleStaticProps() {
        return cacheVehicleStaticProps;
    }

    public void setCacheVehicleStaticProps(boolean cacheVehicleStaticProps) {
        this.cacheVehicleStaticProps = cacheVehicleStaticProps;
    }

    public int getNextTlsInfoUpdatePeriod() {
        return nextTlsInfoUpdatePeriod;
    }

    public void setNextTlsInfoUpdatePeriod(int nextTlsInfoUpdatePeriod) {
        this.nextTlsInfoUpdatePeriod = Math.max(1, nextTlsInfoUpdatePeriod);
    }

    public int getVehicleColorUpdatePeriod() {
        return vehicleColorUpdatePeriod;
    }

    public void setVehicleColorUpdatePeriod(int vehicleColorUpdatePeriod) {
        this.vehicleColorUpdatePeriod = Math.max(1, vehicleColorUpdatePeriod);
    }

    /**
     * Returns the simulation step length in seconds.
     *
     * @return Step length in seconds for each SUMO simulation step.
     */
    public double getStepLengthSeconds() {
        return stepLengthSeconds;
    }

    /**
     * Sets the simulation step length in seconds.
     *
     * @param stepLengthSeconds New step length in seconds.
     */
    public void setStepLengthSeconds(double stepLengthSeconds) {
        this.stepLengthSeconds = stepLengthSeconds;
    }

    /**
     * Returns the number of random vehicles spawned at simulation start.
     *
     * @return Initial number of random vehicles.
     */
    public int getInitialRandomVehicles() {
        return initialRandomVehicles;
    }

    /**
     * Sets how many random vehicles should be created at the beginning.
     *
     * @param initialRandomVehicles Number of initial random vehicles.
     */
    public void setInitialRandomVehicles(int initialRandomVehicles) {
        this.initialRandomVehicles = initialRandomVehicles;
    }

    /**
     * Returns the sleep time between ticks in milliseconds.
     *
     * @return Tick sleep in milliseconds.
     */
    public long getTickSleepMillis() {
        return tickSleepMillis;
    }

    /**
     * Sets the sleep time between ticks in milliseconds.
     *
     * @param tickSleepMillis New tick sleep value in milliseconds.
     */
    public void setTickSleepMillis(long tickSleepMillis) {
        this.tickSleepMillis = tickSleepMillis;
    }

    /**
     * Returns how many vehicles are spawned on each live spawn tick.
     *
     * @return Number of vehicles spawned per tick.
     */
    public int getLiveSpawnPerTick() {
        return liveSpawnPerTick;
    }

    /**
     * Sets how many vehicles should be spawned per live spawn tick.
     *
     * @param liveSpawnPerTick Vehicles spawned per tick.
     */
    public void setLiveSpawnPerTick(int liveSpawnPerTick) {
        this.liveSpawnPerTick = liveSpawnPerTick;
    }

    public double getLiveSpawnStartTime() {
        return liveSpawnStartTime;
    }

    public void setLiveSpawnStartTime(double liveSpawnStartTime) {
        this.liveSpawnStartTime = liveSpawnStartTime;
    }

    public double getLiveSpawnEndTime() {
        return liveSpawnEndTime;
    }

    public void setLiveSpawnEndTime(double liveSpawnEndTime) {
        this.liveSpawnEndTime = liveSpawnEndTime;
    }

    public int getLiveSpawnEveryTicks() {
        return liveSpawnEveryTicks;
    }

    public void setLiveSpawnEveryTicks(int liveSpawnEveryTicks) {
        this.liveSpawnEveryTicks = liveSpawnEveryTicks;
    }

    /**
     * Returns the maximum number of live spawned vehicles.
     *
     * @return Maximum live vehicle count, or 0 for unlimited.
     */
    public int getMaxLiveVehicles() {
        return maxLiveVehicles;
    }

    /**
     * Sets the maximum number of live spawned vehicles.
     *
     * @param maxLiveVehicles Maximum number of live vehicles, 0 for unlimited.
     */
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

    public int getYellowMaxTicks() {
        return yellowMaxTicks;
    }

    public void setYellowMaxTicks(int yellowMaxTicks) {
        this.yellowMaxTicks = yellowMaxTicks;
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

    public String getSumoConfigFile() {
        return sumoConfigFile;
    }

    public void setSumoConfigFile(String sumoConfigFile) {
        this.sumoConfigFile = sumoConfigFile;
    }

    public String getDefaultWindowsSumo() {
        return defaultWindowsSumo;
    }

    public void setDefaultWindowsSumo(String v) {
        this.defaultWindowsSumo = v;
    }

    public String getDefaultMacSumo() {
        return defaultMacSumo;
    }

    public void setDefaultMacSumo(String v) {
        this.defaultMacSumo = v;
    }

    public String getDefaultLinuxSumo() {
        return defaultLinuxSumo;
    }

    public void setDefaultLinuxSumo(String v) {
        this.defaultLinuxSumo = v;
    }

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

    public boolean isLogTlsStatesPerTick() {
        return logTlsStatesPerTick;
    }

    public void setLogTlsStatesPerTick(boolean v) {
        this.logTlsStatesPerTick = v;
    }

    public boolean isLogVehicleCountPerTick() {
        return logVehicleCountPerTick;
    }

    public void setLogVehicleCountPerTick(boolean v) {
        this.logVehicleCountPerTick = v;
    }

    public boolean isLogVehicleDetails() {
        return logVehicleDetails;
    }

    public void setLogVehicleDetails(boolean v) {
        this.logVehicleDetails = v;
    }

    public boolean isLogLiveSpawning() {
        return logLiveSpawning;
    }

    public void setLogLiveSpawning(boolean v) {
        this.logLiveSpawning = v;
    }

    public boolean isLogConfigChanges() {
        return logConfigChanges;
    }

    public void setLogConfigChanges(boolean v) {
        this.logConfigChanges = v;
    }

    public int getEmissionUpdatePeriodTicks() {
        return Math.max(1, emissionUpdatePeriodTicks);
    }

    public void setEmissionUpdatePeriodTicks(int v) {
        this.emissionUpdatePeriodTicks = Math.max(1, v);
    }

    public boolean isAggregateEmissionsByVehicles() {
        return aggregateEmissionsByVehicles;
    }

    public void setAggregateEmissionsByVehicles(boolean v) {
        this.aggregateEmissionsByVehicles = v;
    }

    public int getDashboardRefreshPeriodTicks() {
        return Math.max(1, dashboardRefreshPeriodTicks);
    }

    public void setDashboardRefreshPeriodTicks(int v) {
        this.dashboardRefreshPeriodTicks = Math.max(1, v);
    }

    public int getDashboardTopRefreshPeriodTicks() {
        return Math.max(1, dashboardTopRefreshPeriodTicks);
    }

    public void setDashboardTopRefreshPeriodTicks(int v) {
        this.dashboardTopRefreshPeriodTicks = Math.max(1, v);
    }

    public int getDashboardMidRefreshPeriodTicks() {
        return Math.max(1, dashboardMidRefreshPeriodTicks);
    }

    public void setDashboardMidRefreshPeriodTicks(int v) {
        this.dashboardMidRefreshPeriodTicks = Math.max(1, v);
    }

    public int getDashboardBottomRefreshPeriodTicks() {
        return Math.max(1, dashboardBottomRefreshPeriodTicks);
    }

    public void setDashboardBottomRefreshPeriodTicks(int v) {
        this.dashboardBottomRefreshPeriodTicks = Math.max(1, v);
    }

    /**
     * Adjusts the tick sleep time by adding or subtracting a given amount.
     * The value is clamped to a minimum of 100 ms; returns false if that limit was
     * hit.
     *
     * @param increase true to increase the delay, false to decrease it.
     * @param amount   Milliseconds to add or subtract.
     * @return true if the new value was applied without hitting the minimum, false
     *         otherwise.
     */
    public boolean adjustTickSleepMillis(boolean increase, int amount) {
        long current = getTickSleepMillis();
        long newMillis;
        if (increase) {
            newMillis = current + amount;
        } else {
            newMillis = current - amount;
        }
        long minTickSpeed = 300;
        if (newMillis < minTickSpeed) {
            setTickSleepMillis(minTickSpeed);
            return false;
        }
        setTickSleepMillis(newMillis);
        return true;
    }

    /**
     * Sets the tick sleep time directly to a fixed value.
     * Values below 300 ms are not allowed and will be corrected to the minimum.
     *
     * @param newMillis Desired tick sleep in milliseconds.
     * @return true if the requested value was valid, false if it was corrected to
     *         the minimum.
     */
    public boolean adjustTickSleepMillisFixed(int newMillis) {
        int minTickSpeed = 300;
        if (newMillis < minTickSpeed) {
            setTickSleepMillis(minTickSpeed);
            return false;
        }
        setTickSleepMillis(newMillis);
        return true;
    }
}
