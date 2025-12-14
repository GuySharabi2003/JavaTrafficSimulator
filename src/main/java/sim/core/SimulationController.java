package sim.core;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.control.InterfaceTrafficLightController;
import sim.control.RandomTrafficLightController;
import sim.control.RoundRobinTrafficLightController;
import sim.control.TrafficLightController;
import sim.manager.EdgeManager;
import sim.manager.RouteManager;
import sim.manager.StatisticsManager;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

/**
 * Central controller that manages the lifetime of a SUMO/libtraci simulation.
 */
public class SimulationController {
    private static final Logger log = LoggerFactory.getLogger(SimulationController.class);

    private final VehicleManager vehicleManager;
    private final TrafficLightManager trafficLightManager;
    private final StatisticsManager statisticsManager;
    private final EdgeManager edgeManager;
    private final RouteManager routeManager;
    private final InterfaceTrafficLightController tlController;

    private boolean running = false;
    private volatile boolean paused = false;


    // Global tick counter for the simulation
    private long currentTick = 0;

    public SimulationController() {
        this.vehicleManager = new VehicleManager();
        this.trafficLightManager = new TrafficLightManager(new SimConfig());
        this.statisticsManager = new StatisticsManager(this.vehicleManager);
        this.edgeManager = new EdgeManager();
        this.routeManager = new RouteManager();
        this.tlController = null;
    }

    public SimulationController(TrafficLightManager tlManager,
                                VehicleManager vehicleManager,
                                SimConfig config) {

        this.vehicleManager = vehicleManager;
        this.trafficLightManager = tlManager;
        this.statisticsManager = new StatisticsManager(vehicleManager);
        this.edgeManager = new EdgeManager();
        this.routeManager = new RouteManager();

        // Choose traffic light strategy based on config
        String strategy = config.getTlStrategy();
        System.out.println("TL strategy = " + config.getTlStrategy());

        if ("off".equalsIgnoreCase(strategy)) {
            // Manual mode: no automatic traffic light controller
            this.tlController = null;
        } else if ("roundRobin".equalsIgnoreCase(strategy)) {
            this.tlController =
                    new RoundRobinTrafficLightController(tlManager, vehicleManager, config);
        } else if ("random".equalsIgnoreCase(strategy)) {
            this.tlController =
                    new RandomTrafficLightController(tlManager, vehicleManager, config);
        } else { // "adaptive" or unknown -> default: adaptive controller
            this.tlController =
                    new TrafficLightController(tlManager, vehicleManager, config);
        }
    }

    public VehicleManager getVehicleManager() {
        return vehicleManager;
    }

    public TrafficLightManager getTrafficLightManager() {
        return trafficLightManager;
    }

    public StatisticsManager getStatisticsManager() {
        return statisticsManager;
    }

    public EdgeManager getEdgeManager() {
        return edgeManager;
    }

    public RouteManager getRouteManager() {
        return routeManager;
    }

    public InterfaceTrafficLightController getTlController() {
        return tlController;
    }

    /**
     * Returns the current global tick counter.
     *
     * @return current tick
     */
    public long getCurrentTick() {
        return currentTick;
    }

    /**
     * Start SUMO via libtraci.
     */
    public void start(StringVector cmd) {
        try {
            Simulation.start(cmd);
            running = true;
        } catch (Exception e) {
            log.error("Could not start SUMO (GUI may have been closed or config invalid): {}", e.getMessage());
            running = false;
            try {
                Simulation.close();
            } catch (Exception ignore) {}
        }
    }

    /**
     * Advance simulation by one step.
     */
    public void step() {
        if (!running) {
            return;
        }
        // Pause: Backend macht nichts
        if (paused) {
            return;
        }
        try {
            Simulation.step();
            currentTick++; // advance tick
            trafficLightManager.setCurrentTick(currentTick);

            vehicleManager.updateCache();
        } catch (Exception e) {
            log.error("SUMO GUI was closed, stopping simulation: {}", e.getMessage());
            running = false;
            try {
                Simulation.close();
            } catch (Exception ignore) {}
        }

        if (tlController != null && running) {
            tlController.update();
        }
    }

    /**
     * Stop simulation and close TraCI connection.
     */
    public void stop() {
        if (!running) return;
        try {
            Simulation.close();
        } catch (Throwable t) {
            log.error("Simulation.close failed: {}", t.getMessage());
        } finally {
            running = false;
        }
    }

    public boolean isRunning() {
        return running;
    }

    public double getSimTime() throws Exception {
        return Simulation.getTime();
    }
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean isPaused() {
        return paused;
    }
}
