package sim.core;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.concurrent.atomic.AtomicBoolean;

import sim.config.SimConfig;
import sim.control.InterfaceTrafficLightController;
import sim.control.RandomTrafficLightController;
import sim.control.RoundRobinTrafficLightController;
import sim.control.TrafficLightController;
import sim.filter.VehicleFilter.ColorFilter;
import sim.manager.EdgeManager;
import sim.manager.RouteManager;
import sim.manager.StatisticsManager;
import sim.manager.StatsSnapshot;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Central controller that manages the lifetime of a SUMO/libtraci simulation.
 * It owns all managers, controls the simulation steps and calls the traffic
 * light strategy.
 */
public class SimulationController {
    private static final Logger log = LoggerFactory.getLogger(SimulationController.class);
    private static final int DASHBOARD_UPDATE_PERIOD = 5;

    private final VehicleManager vehicleManager;
    private final TrafficLightManager trafficLightManager;
    private final StatisticsManager statisticsManager;

    private final EdgeManager edgeManager;
    private final RouteManager routeManager;
    private InterfaceTrafficLightController tlController;
    private final SimConfig config;

    private boolean running = false;
    private volatile boolean paused = false;
    private final AtomicBoolean closing = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    // Global tick counter for the simulation
    private long currentTick = 0;
    private long lastDashboardUpdateTick = -1;

    // Live spawn request queue processed on the simulation thread to avoid TraCI
    // concurrency issues
    private static class SpawnRequest {
        final String fromEdge;
        final String toEdge;
        final String typeId;
        final int index;
        final org.eclipse.sumo.libtraci.TraCIColor color; // null = random color

        SpawnRequest(String fromEdge, String toEdge, String typeId, int index,
                org.eclipse.sumo.libtraci.TraCIColor color) {
            this.fromEdge = fromEdge;
            this.toEdge = toEdge;
            this.typeId = typeId;
            this.index = index;
            this.color = color;
        }
    }

    private final java.util.concurrent.ConcurrentLinkedQueue<SpawnRequest> liveSpawnQueue = new java.util.concurrent.ConcurrentLinkedQueue<>();
    private final java.util.concurrent.atomic.AtomicInteger liveSpawnIndex = new java.util.concurrent.atomic.AtomicInteger(
            0);

    // Latest stats snapshot for dashboard consumption (volatile for visibility
    // across threads)
    private volatile StatsSnapshot latestStats = null;
    // Default; may be overridden per tick from config to allow live changes
    private int emissionUpdatePeriod = 30;
    private long lastEmissionUpdateTick = -1;

    /**
     * Enqueues a live vehicle spawn request to be processed on the simulation
     * thread.
     */
    public void enqueueLiveSpawn(String fromEdge, String toEdge, String typeId) {
        enqueueLiveSpawn(fromEdge, toEdge, typeId, null);
    }

    /**
     * Enqueues a live vehicle spawn request with specified color to be processed on
     * the simulation thread.
     * 
     * @param color The color for the vehicle (null = random color)
     */
    public void enqueueLiveSpawn(String fromEdge, String toEdge, String typeId,
            org.eclipse.sumo.libtraci.TraCIColor color) {
        int idx = liveSpawnIndex.incrementAndGet();
        liveSpawnQueue.add(new SpawnRequest(fromEdge, toEdge, typeId, idx, color));
    }

    /** Returns the latest dashboard snapshot or null if not yet available. */
    public StatsSnapshot getLatestStatsSnapshot() {
        return latestStats;
    }

    /**
     * Creates a SimulationController with default managers and a default config.
     * This constructor does not set up a traffic light controller strategy.
     */
    public SimulationController() {
        this.vehicleManager = new VehicleManager();
        // Use default config when constructed without explicit SimConfig
        SimConfig cfg = new SimConfig();
        this.trafficLightManager = new TrafficLightManager(cfg);
        this.statisticsManager = new StatisticsManager(this.vehicleManager, cfg);
        this.edgeManager = new EdgeManager();
        this.routeManager = new RouteManager();
        this.tlController = null;
        this.config = cfg;
    }

    /**
     * Creates a SimulationController with given managers and configuration.
     * It also selects a traffic light controller strategy based on the config.
     *
     * @param tlManager      Manager for traffic lights.
     * @param vehicleManager Manager for vehicles.
     * @param config         Global simulation configuration.
     */
    public SimulationController(TrafficLightManager tlManager,
            VehicleManager vehicleManager,
            SimConfig config) {

        this.vehicleManager = vehicleManager;
        this.trafficLightManager = tlManager;
        this.statisticsManager = new StatisticsManager(vehicleManager, config);
        this.edgeManager = new EdgeManager();
        this.routeManager = new RouteManager();

        // Store config first, then initialize traffic light strategy based on it
        this.config = config;
        this.reconfigureTlController();
    }

    /**
     * Reconfigures the traffic light controller strategy according to the current
     * SimConfig value (tlStrategy). Can be called at runtime after changing
     * settings.
     * Thread-safe and lightweight; new strategy takes effect on next step().
     */
    public synchronized void reconfigureTlController() {
        String strategy = config.getTlStrategy();
        log.info("(Re)configuring traffic light strategy: {}", strategy);
        log.info("TLS config: minGreen={}, maxGreen={}, maxRed={}, hysteresis={}, randomP={}, stepLength={}s",
                config.getMinGreenTicks(),
                config.getMaxGreenTicks(),
                config.getMaxRedTicks(),
                config.getHysteresis(),
                config.getRandomTlSwitchProbability(),
                config.getStepLengthSeconds());
        if ("off".equalsIgnoreCase(strategy)) {
            // Manual mode: no automatic traffic light controller
            this.tlController = null;
        } else if ("roundRobin".equalsIgnoreCase(strategy)) {
            this.tlController = new RoundRobinTrafficLightController(trafficLightManager, vehicleManager, config);
        } else if ("random".equalsIgnoreCase(strategy)) {
            this.tlController = new RandomTrafficLightController(trafficLightManager, vehicleManager, config);
        } else { // "adaptive" or unknown -> default: adaptive controller
            this.tlController = new TrafficLightController(trafficLightManager, vehicleManager, config);
        }
    }

    /**
     * Returns the vehicle manager used by this controller.
     *
     * @return VehicleManager instance.
     */
    public VehicleManager getVehicleManager() {
        return vehicleManager;
    }

    /**
     * Returns the traffic light manager.
     *
     * @return TrafficLightManager instance.
     */
    public TrafficLightManager getTrafficLightManager() {
        return trafficLightManager;
    }

    /**
     * Returns the statistics manager.
     *
     * @return StatisticsManager instance.
     */
    public StatisticsManager getStatisticsManager() {
        return statisticsManager;
    }

    /**
     * Returns the edge manager that handles network edges.
     *
     * @return EdgeManager instance.
     */
    public EdgeManager getEdgeManager() {
        return edgeManager;
    }

    /**
     * Returns the route manager.
     *
     * @return RouteManager instance.
     */
    public RouteManager getRouteManager() {
        return routeManager;
    }

    /**
     * Returns the active traffic light controller strategy.
     *
     * @return InterfaceTrafficLightController or null if no strategy is active.
     */
    public InterfaceTrafficLightController getTlController() {
        return tlController;
    }

    /**
     * Returns the current global tick counter.
     * This counter is increased after each successful Simulation.step() call.
     *
     * @return Current simulation tick.
     */
    public long getCurrentTick() {
        return currentTick;
    }

    /**
     * Starts SUMO via libtraci with the given command line arguments.
     * If startup fails, the simulation is marked as not running and the connection
     * is closed.
     *
     * @param cmd Command line arguments for SUMO passed as a StringVector.
     */
    public void start(StringVector cmd) {
        try {
            closing.set(false);
            closed.set(false);
            Simulation.start(cmd);
            running = true;
        } catch (Exception e) {
            log.error("Could not start SUMO (GUI may have been closed or config invalid): {}", e.getMessage());
            running = false;
            safeClose("startup failure");
        }
    }

    /**
     * Advances the simulation by one step.
     * This updates the tick counter, refreshes vehicle caches and calls the traffic
     * light controller.
     */
    public void step() {
        if (!running) {
            return;
        }
        // Pause: backend does nothing while paused
        if (paused) {
            return;
        }
        try {
            long tStart = System.nanoTime();
            Simulation.step();
            long tAfterSimStep = System.nanoTime();
            currentTick++; // advance tick
            trafficLightManager.setCurrentTick(currentTick);

            // Update cached sim time for fallback (based on configured step length)
            double simTimeFromTick = currentTick * config.getStepLengthSeconds();
            statisticsManager.updateCurrentTime(simTimeFromTick);

            // Warm up edge cache on the simulation thread to avoid TraCI calls from UI
            // thread
            try {
                edgeManager.prefetchAllNormalEdgesOnce();
            } catch (Exception e) {
                log.debug("Failed to prefetch edge cache", e);
            }

            long tBeforeCache = System.nanoTime();
            vehicleManager.updateCache(currentTick, this.config);
            long tAfterCache = System.nanoTime();

            // Process any queued live spawn requests on the simulation thread
            SpawnRequest req;
            long liveSpawnCount = 0;
            long tBeforeLiveSpawn = System.nanoTime();
            while ((req = liveSpawnQueue.poll()) != null) {
                try {
                    sim.RandomVehicles.spawnLiveVehicleWithRouting(this, req.fromEdge, req.toEdge, req.index,
                            req.typeId, req.color);
                    liveSpawnCount++;
                } catch (Throwable t) {
                    log.warn("Failed to spawn live vehicle: {}", t.getMessage());
                }
            }
            long tAfterLiveSpawn = System.nanoTime();

            // Build dashboard stats snapshot (using cached vehicles and throttled
            // emissions)
            try {
                // Pull latest emission update period from config (live-tunable)
                this.emissionUpdatePeriod = Math.max(1, this.config.getEmissionUpdatePeriodTicks());
                long tBeforeStats = System.nanoTime();
                long tickSleepMillis = config.getTickSleepMillis();
                double tickSpeed = tickSleepMillis > 0 ? 1000.0 / tickSleepMillis : 0.0;

                boolean doFullStats = latestStats == null
                        || (currentTick - lastDashboardUpdateTick) >= DASHBOARD_UPDATE_PERIOD;

                if (!doFullStats && latestStats != null) {
                    double simTime = statisticsManager.getCurrentTime();
                    StatsSnapshot previous = latestStats;
                    latestStats = new StatsSnapshot(
                            currentTick,
                            simTime,
                            tickSpeed,
                            previous.averageSpeed,
                            previous.averageVehiclesPerEdge,
                            previous.cars,
                            previous.buses,
                            previous.trucks,
                            previous.taxis,
                            previous.emergency,
                            previous.colorCounts,
                            previous.congestionHotspots,
                            previous.topFastestVehicles,
                            previous.totalCO2Emission,
                            previous.totalNoiseEmission,
                            previous.lastCompletedRouteTravelTime,
                            previous.avgTravelTime,
                            previous.maxTravelTime,
                            previous.minTravelTime);
                } else {
                    double simTime = statisticsManager.getCurrentTime();
                    double avgSpeed = statisticsManager.getAverageSpeed();
                    double avgVehPerEdge = statisticsManager.getAverageVehiclesPerEdgeCached();

                    int cars = 0;
                    int buses = 0;
                    int trucks = 0;
                    int taxis = 0;
                    int emergency = 0;
                    for (SimVehicle vehicle : vehicleManager.getVehiclesCached()) {
                        String typeId = vehicle.getTypeID();
                        if (typeId == null) {
                            continue;
                        }
                        switch (typeId) {
                            case "car":
                                cars++;
                                break;
                            case "bus":
                                buses++;
                                break;
                            case "truck":
                                trucks++;
                                break;
                            case "taxi":
                                taxis++;
                                break;
                            case "emergency":
                                emergency++;
                                break;
                            default:
                                break;
                        }
                    }

                    // Calculate color statistics
                    java.util.Map<ColorFilter, Integer> colorCounts = statisticsManager.getVehicleCountByColor();

                    java.util.Map<String, Integer> hotspots = statisticsManager.getCongestionHotspotsCached(0);

                    // Top fastest vehicles map (vehId -> speed)
                    java.util.List<SimVehicle> fastestList = statisticsManager.getNVehiclesWithHighestSpeed(5);
                    java.util.Map<String, Double> fastestMap = new java.util.LinkedHashMap<>();
                    for (SimVehicle v : fastestList) {
                        fastestMap.put(v.getId(), v.getSpeed());
                    }

                    // Travel time update and pop
                    statisticsManager.updateVehicleTravelTimes();
                    double lastTravelTime = statisticsManager.popLastCompletedRouteTravelTime();

                    boolean doEmissionUpdate = (lastEmissionUpdateTick < 0
                            || (currentTick - lastEmissionUpdateTick) >= emissionUpdatePeriod);
                    double co2 = doEmissionUpdate
                            ? statisticsManager.getTotalCO2Aggregated(this.config, this.vehicleManager)
                            : (latestStats != null ? latestStats.totalCO2Emission : 0.0);
                    double noise = doEmissionUpdate
                            ? statisticsManager.getTotalNoiseAggregated(this.config, this.vehicleManager)
                            : (latestStats != null ? latestStats.totalNoiseEmission : 0.0);
                    if (doEmissionUpdate) {
                        lastEmissionUpdateTick = currentTick;
                    }

                    double avgTravelTime = statisticsManager.getAvgTravelTime();
                    double maxTravelTime = statisticsManager.getMaxTravelTime();
                    double minTravelTime = statisticsManager.getMinTravelTime();

                    latestStats = new StatsSnapshot(
                            currentTick,
                            simTime,
                            tickSpeed,
                            avgSpeed,
                            avgVehPerEdge,
                            cars, buses, trucks, taxis, emergency,
                            colorCounts,
                            hotspots,
                            fastestMap,
                            co2,
                            noise,
                            lastTravelTime,
                            avgTravelTime,
                            maxTravelTime,
                            minTravelTime);
                    lastDashboardUpdateTick = currentTick;
                }
                long tAfterStats = System.nanoTime();
                // Per-tick performance trace (DEBUG level). Helps detect periodic stalls.
                if (log.isDebugEnabled()) {
                    long durSimStepMs = (tAfterSimStep - tStart) / 1_000_000;
                    long durCacheMs = (tAfterCache - tBeforeCache) / 1_000_000;
                    long durSpawnMs = (tAfterLiveSpawn - tBeforeLiveSpawn) / 1_000_000;
                    long durStatsMs = (tAfterStats - tBeforeStats) / 1_000_000;
                    log.debug("Tick {} | simStep={}ms, cache={}ms, liveSpawn(count={})={}ms, stats={}ms",
                            currentTick, durSimStepMs, durCacheMs, liveSpawnCount, durSpawnMs, durStatsMs);
                }
            } catch (Throwable e) {
                log.error("Failed to build dashboard stats snapshot", e);
            }
        } catch (Throwable e) {
            if (!closing.get()) {
                log.error("SUMO GUI was closed or TraCI error occurred, stopping simulation: {}", e.getMessage());
            } else {
                log.debug("Simulation step aborted during shutdown: {}", e.getMessage());
            }
            running = false;
            safeClose("simulation error");
        }

        if (tlController != null && running) {
            try {
                long tBeforeTl = System.nanoTime();
                tlController.update();
                long tAfterTl = System.nanoTime();
                if (log.isDebugEnabled()) {
                    long durTlMs = (tAfterTl - tBeforeTl) / 1_000_000;
                    log.debug("Tick {} | tlUpdate={}ms", currentTick, durTlMs);
                }
            } catch (Throwable e) {
                // Gracefully handle TraCI connection closure during UI shutdown
                if (!closing.get()) {
                    log.error("Traffic light controller update failed, stopping simulation: {}", e.getMessage());
                } else {
                    log.debug("Traffic light controller aborted during shutdown: {}", e.getMessage());
                }
                running = false;
                safeClose("traffic light controller error");
            }
        }
    }

    /**
     * Stops the simulation and closes the TraCI connection.
     * After this call, the controller is no longer running.
     */
    public void stop() {
        if (closing.getAndSet(true)) {
            running = false;
            return;
        }
        running = false;
        safeClose("stop");
    }

    private void safeClose(String reason) {
        closing.set(true);
        if (closed.getAndSet(true)) {
            return;
        }
        closeTraCI(reason);
    }

    private void closeTraCI(String reason) {
        try {
            Simulation.close();
            log.info("TraCI connection closed ({})", reason);
        } catch (Throwable t) {
            log.debug("Simulation.close failed during {}: {}", reason, t.getMessage());
        }
    }

    /**
     * Returns whether the simulation is currently running.
     *
     * @return true if running, false otherwise.
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Returns the current simulation time from SUMO.
     *
     * @return Simulation time in seconds.
     * @throws Exception if the SUMO simulation is not available.
     */
    public double getSimTime() throws Exception {
        return Simulation.getTime();
    }

    /**
     * Sets the paused flag.
     * When paused is true, calls to step() do not advance the SUMO simulation.
     *
     * @param paused true to pause the simulation, false to resume.
     */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /**
     * Returns whether the simulation is paused.
     *
     * @return true if paused, false otherwise.
     */
    public boolean isPaused() {
        return paused;
    }
}
