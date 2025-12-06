package sim.core;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

import sim.manager.VehicleManager;
import sim.manager.TrafficLightManager;
import sim.manager.StatisticsManager;
import sim.manager.EdgeManager;
import sim.manager.RouteManager;

/**
 * Central controller that manages the lifetime of a SUMO/libtraci simulation.
 * <p>
 * Responsibilities:
 * <ul>
 *   <li>Start/stop the SUMO process via libtraci</li>
 *   <li>Advance the simulation step-by-step</li>
 *   <li>Expose manager instances for vehicles, traffic lights, statistics</li>
 * </ul>
 */
public class SimulationController {

    private final VehicleManager vehicleManager;
    private final TrafficLightManager trafficLightManager;
    private final StatisticsManager statisticsManager;
    private final EdgeManager edgeManager;
    private final RouteManager routeManager;

    private boolean running = false;

    public SimulationController() {
        this.vehicleManager = new VehicleManager();
        this.trafficLightManager = new TrafficLightManager();
        this.statisticsManager = new StatisticsManager(vehicleManager);
        this.edgeManager = new EdgeManager();
        this.routeManager = new RouteManager();
    }

    /**
     * @return shared {@link VehicleManager} instance
     */
    public VehicleManager getVehicleManager() {
        return vehicleManager;
    }

    /**
     * @return shared {@link TrafficLightManager} instance
     */
    public TrafficLightManager getTrafficLightManager() {
        return trafficLightManager;
    }

    /**
     * @return shared {@link StatisticsManager} instance
     */
    public StatisticsManager getStatisticsManager() {
        return statisticsManager;
    }

    /**
     * @return shared {@link EdgeManager} instance
     */
    public EdgeManager getEdgeManager() {
        return edgeManager;
    }

    /**
     * @return shared {@link RouteManager} instance
     */
    public RouteManager getRouteManager() {
        return routeManager;
    }

    /**
     * Starts SUMO via libtraci with the given command-line arguments.
     */
    public void start(StringVector cmd) throws Exception {
        Simulation.start(cmd);
        running = true;
    }

    /**
     * Advances the simulation by one step.
     */
    public void step() throws Exception {
        if (!running) {
            throw new IllegalStateException("Simulation not started");
        }
        Simulation.step();
    }

    /**
     * Closes the libtraci connection and stops the simulation if running.
     */
    public void stop() {
        if (!running) {
            return;
        }
        try {
            Simulation.close();
        } catch (Exception ignore) {
        }
        running = false;
    }

    /**
     * @return true if the simulation has been started and not yet stopped
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Convenience method to access the current simulation time.
     */
    public double getSimTime() throws Exception {
        return Simulation.getTime();
    }
}