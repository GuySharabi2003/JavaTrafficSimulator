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

    /**
     * Start SUMO via libtraci.
     */
    public void start(StringVector cmd) {
        try {
            Simulation.start(cmd);
            running = true;
        } catch (Exception e) {
            System.err.println("Failed to start SUMO/TraCI: " + e.getMessage());
            e.printStackTrace();
            running = false;
        }
    }

    /**
     * Advance simulation by one step.
     */
    public void step() {
        if (!running) {
            return;
        }
        try {
            Simulation.step();
        } catch (Exception e) {
            System.err.println("Simulation step failed (TraCI connection?): " + e.getMessage());
            e.printStackTrace();
            running = false;
            try {
                Simulation.close();
            } catch (Exception ignore) {}
        }
    }

    /**
     * Stop simulation and close TraCI connection.
     */
    public void stop() {
        if (!running) return;
        try {
            Simulation.close();
        } catch (Exception e) {
            System.err.println("Simulation.close failed: " + e.getMessage());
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
}