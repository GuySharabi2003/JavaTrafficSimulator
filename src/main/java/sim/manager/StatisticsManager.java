package sim.manager;

import java.util.List;

import org.eclipse.sumo.libtraci.Simulation;

import sim.model.SimVehicle;

/**
 * Aggregates high-level statistics over the current simulation state.
 * Uses {@link VehicleManager} and libtraci {@link Simulation} to compute values.
 */
public class StatisticsManager {

    private final VehicleManager vehicleManager;

    /**
     * @param vehicleManager source for per-vehicle data
     */
    public StatisticsManager(VehicleManager vehicleManager) {
        this.vehicleManager = vehicleManager;
    }

    /**
     * @return current simulation time from SUMO (in seconds)
     */
    public double getCurrentTime() {
        return Simulation.getTime();
    }

    /**
     * @return number of vehicles in the current simulation step
     */
    public int getVehicleCount() {
        return vehicleManager.getVehiclesCached().size();
    }

    /**
     * Computes the average speed over all vehicles in the current step.
     *
     * @return average speed [m/s], or 0.0 if there are no vehicles
     */
    public double getAverageSpeed() {
        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();
        if (vehicles.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (SimVehicle v : vehicles) {
            sum += v.getSpeed();
        }
        return sum / vehicles.size();
    }
}
