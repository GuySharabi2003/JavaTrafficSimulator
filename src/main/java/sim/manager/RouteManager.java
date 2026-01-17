package sim.manager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.Vehicle;
import org.eclipse.sumo.libtraci.StringVector;

/**
 * Encapsulates routing functions over TraCI (Simulation.findRoute).
 */
public class RouteManager {
    private static final Logger log = LoggerFactory.getLogger(RouteManager.class);
    private static final Object TRACI_LOCK = new Object();

    record RouteKey(String from, String to, String type) {}

    private static final class RouteComputationException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        RouteComputationException(Exception cause) {
            super(cause);
        }

        @Override
        public synchronized Exception getCause() {
            return (Exception) super.getCause();
        }
    }

    private final java.util.concurrent.ConcurrentHashMap<RouteKey, StringVector> routeCache =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Calculates a route between two edges and assigns it to an existing vehicle.
     * <p>
     * If no route can be found, the method prints a warning and returns {@code false}
     * without changing the vehicle's route.
     *
     * @param vehId    vehicle id in SUMO
     * @param fromEdge start edge id
     * @param toEdge   destination edge id
     * @param vType    vehicle type (for example "car")
     * @return {@code true} if a route was found and assigned, otherwise {@code false}
     * @throws Exception if the TraCI call fails
     */
    public boolean assignRouteToVehicle(String vehId,
                                        String fromEdge,
                                        String toEdge,
                                        String vType) throws Exception {
        var edges = getCachedRoute(fromEdge, toEdge, vType);

        if (edges == null || edges.isEmpty()) {
            log.error("No route from {} to {} found.", fromEdge, toEdge);
            return false;
        }

        synchronized (TRACI_LOCK) {
            Vehicle.setRoute(vehId, edges);
        }
        //System.out.println("New route for " + vehId + ": " + edges);
        return true;
    }

    /**
     * Calculates a route between two edges without assigning it to a vehicle.
     * <p>
     * This method can be used when the caller only wants to inspect or store
     * the route. If no route is found, an empty list is returned.
     *
     * @param fromEdge start edge id
     * @param toEdge   destination edge id
     * @param vType    vehicle type (for example "car")
     * @return list of edge ids representing the route (may be empty)
     * @throws Exception if the TraCI call fails
     */
    public StringVector findRoute(String fromEdge,
                                  String toEdge,
                                  String vType) throws Exception {
        return getCachedRoute(fromEdge, toEdge, vType);
    }

    /**
     * Calculates a route segment from the given edge to a new destination and
     * appends it to the current route of the vehicle.
     *
     * @param vehId    vehicle id in SUMO
     * @param fromEdge start edge id (usually the current edge of the vehicle)
     * @param toEdge   new destination edge id
     * @param vType    vehicle type to use for routing
     * @return {@code true} if a route segment was found and appended, else {@code false}
     * @throws Exception if the TraCI call fails
     */
    public boolean appendRouteForVehicle(String vehId,
                                         String fromEdge,
                                         String toEdge,
                                         String vType) throws Exception {
        var segment = findRoute(fromEdge, toEdge, vType);
        if (segment.isEmpty()) {
            log.error("No route segment from {} to {} found.", fromEdge, toEdge);
            return false;
        }

        // read current route, append segment and set new route
        StringVector current;
        synchronized (TRACI_LOCK) {
            current = Vehicle.getRoute(vehId);
            current.addAll(segment);
            Vehicle.setRoute(vehId, current);
        }
        log.info("Appended route for {}: {}", vehId, current);
        return true;
    }

    /**
     * Checks if a route between two edges exists for the given vehicle type.
     *
     * @param fromEdge start edge id
     * @param toEdge   destination edge id
     * @param vType    vehicle type
     * @return {@code true} if at least one route exists, otherwise {@code false}
     * @throws Exception if the TraCI call fails
     */
    public boolean routeExists(String fromEdge,
                               String toEdge,
                               String vType) throws Exception {
        var edges = getCachedRoute(fromEdge, toEdge, vType);
        return edges != null && !edges.isEmpty();
    }

    /**
     * Directly sets a given route on a vehicle.
     * <p>
     * This method is useful when a route has already been calculated or
     * loaded from a configuration and should now be applied.
     *
     * @param vehId vehicle id in SUMO
     * @param edges sequence of edge ids describing the route
     * @throws Exception if the TraCI call fails
     */
    public void setRoute(String vehId, StringVector edges) throws Exception {
        if (edges == null || edges.isEmpty()) {
            log.error("Attempted to set an empty route for {}", vehId);
            return;
        }
        synchronized (TRACI_LOCK) {
            Vehicle.setRoute(vehId, edges);
        }
        log.info("Route set for {}: {}", vehId, edges);
    }

    /**
     * Returns a cached route for the given endpoints and vehicle type, computing it if needed.
     *
     * @param fromEdge start edge
     * @param toEdge destination edge
     * @param vType vehicle type
     * @return edge sequence representing the route
     * @throws Exception if route computation fails
     */
    private StringVector getCachedRoute(String fromEdge, String toEdge, String vType) throws Exception {
        RouteKey key = new RouteKey(fromEdge, toEdge, vType);
        try {
            return routeCache.computeIfAbsent(key, k -> {
                try {
                    return computeRoute(k);
                } catch (Exception e) {
                    throw new RouteComputationException(e);
                }
            });
        } catch (RouteComputationException e) {
            throw e.getCause();
        }
    }

    /**
     * Computes a route using SUMO's route finder for the given key.
     *
     * @param key route key containing endpoints and type
     * @return edge sequence for the computed route
     * @throws Exception if TraCI route finding fails
     */
    private StringVector computeRoute(RouteKey key) throws Exception {
        synchronized (TRACI_LOCK) {
            var result = Simulation.findRoute(key.from(), key.to(), key.type());
            var edges = result.getEdges();
            return (edges != null) ? edges : new StringVector();
        }
    }
}
