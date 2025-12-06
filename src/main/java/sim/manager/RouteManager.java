package sim.manager;

import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.Vehicle;

/**
 * Kapselt Routing-Funktionen über TraCI (Simulation.findRoute).
 */
public class RouteManager {

    /**
     * Berechnet eine Route zwischen zwei Edges und setzt sie für ein bestehendes Fahrzeug.
     *
     * @param vehId    Fahrzeug-ID in SUMO
     * @param fromEdge Start-Edge-ID
     * @param toEdge   Ziel-Edge-ID
     * @param vType    Fahrzeugtyp (z.B. "car")
     */
    public void assignRouteToVehicle(String vehId,
                                     String fromEdge,
                                     String toEdge,
                                     String vType) throws Exception {
        // Route über TraCI berechnen
        var result = Simulation.findRoute(fromEdge, toEdge, vType);
        var edges = result.getEdges();

        if (edges == null || edges.isEmpty()) {
            System.err.println("Keine Route von " + fromEdge + " nach " + toEdge + " gefunden.");
            return;
        }

        // Berechnete Route direkt auf das Fahrzeug anwenden
        Vehicle.setRoute(vehId, edges);
        System.out.println("Neue Route für " + vehId + ": " + edges);
    }
}
