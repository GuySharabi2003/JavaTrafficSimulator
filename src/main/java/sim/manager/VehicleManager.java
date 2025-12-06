package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCIPosition;
import org.eclipse.sumo.libtraci.Vehicle;

import sim.model.SimVehicle;

/**
 * High-level abstraction over libtraci's Vehicle API.
 * Converts the raw libtraci data into {@link SimVehicle} model objects.
 */
public class VehicleManager {

    /**
     * Returns a snapshot list of all vehicles in the current simulation step.
     * <p>
     * Each call queries libtraci and creates new {@link SimVehicle} instances.
     *
     * @return list of vehicles for the current SUMO step (may be empty, never null)
     */
    public List<SimVehicle> getVehicles() {
        List<SimVehicle> result = new ArrayList<>();

        StringVector ids = Vehicle.getIDList();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            try {
                TraCIPosition pos = Vehicle.getPosition(id);
                double x = pos.getX();
                double y = pos.getY();
                double speed = Vehicle.getSpeed(id);
                String roadId = Vehicle.getRoadID(id);
                String laneId = Vehicle.getLaneID(id);
                int laneIndex = Vehicle.getLaneIndex(id);
                String routeId = Vehicle.getRouteID(id);
                String typeId = Vehicle.getTypeID(id);
                double length = Vehicle.getLength(id);
                double width = Vehicle.getWidth(id);
                double angle = Vehicle.getAngle(id);

                SimVehicle v = new SimVehicle(
                        id,
                        x,
                        y,
                        speed,
                        roadId,
                        laneId,
                        laneIndex,
                        routeId,
                        typeId,
                        length,
                        width,
                        angle
                );
                result.add(v);
            } catch (Exception e) {
                // Skip this vehicle if any libtraci call failed
            }
        }
        return result;
    }

    /**
     * Fügt zur Laufzeit ein neues Fahrzeug hinzu.
     *
     * @param vehId   eindeutige Fahrzeug-ID
     * @param routeId Route-ID, die im SUMO-Szenario existiert
     * @param depart  Abfahrtszeit in Sekunden (aktuelle SimTime oder später)
     */
    public void addLiveVehicle(String vehId, String routeId, double depart) {
        // PSEUDOCODE – AN DEINEN WRAPPER ANPASSEN!
        // Beispiel, wenn du direkt TraCI verwendest:
        // traci.vehicle.add(vehId, routeId, depart, "car"); // type = "car" oder dein Typ
        String typeId = "car";
        String departStr = Double.toString(depart);  // oder String.valueOf(depart)

        Vehicle.add(vehId, routeId, typeId, departStr);

        System.out.println("Live-Fahrzeug angelegt: " + vehId
                + " auf Route " + routeId + " (depart=" + depart + ")");
        }
}
