package sim.manager;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.Vehicle;

/**
 * Encapsulates routing functions over TraCI (Simulation.findRoute).
 */
public class RouteManager {

    /**
     * Calculates a route between two edges and assigns it to an existing vehicle.
     *
     * @param vehId    Vehicle ID in SUMO
     * @param fromEdge Start edge ID
     * @param toEdge   Destination edge ID
     * @param vType    Vehicle type (e.g., "car")
     */
    public void assignRouteToVehicle(String vehId,
                                     String fromEdge,
                                     String toEdge,
                                     String vType) throws Exception {
        // Calculate route via TraCI
        var result = Simulation.findRoute(fromEdge, toEdge, vType);
        var edges = result.getEdges();

        if (edges == null || edges.isEmpty()) {
            System.err.println("No route from " + fromEdge + " to " + toEdge + " found.");
            return;
        }

        // Apply calculated route directly to the vehicle
        Vehicle.setRoute(vehId, edges);
        System.out.println("New route for " + vehId + ": " + edges);
    }
}
