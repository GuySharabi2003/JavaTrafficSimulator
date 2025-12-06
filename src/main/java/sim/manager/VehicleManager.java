package sim.manager;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.TraCIPosition;
import org.eclipse.sumo.libtraci.Vehicle;
import org.eclipse.sumo.libtraci.TraCINextTLSData;
import org.eclipse.sumo.libtraci.TraCINextTLSVector;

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

                // Optional: information about the next traffic light for this vehicle
                String nextTlsInfo = null;
                try {
                    TraCINextTLSVector tlsVec = Vehicle.getNextTLS(id);
                    if (tlsVec != null && tlsVec.size() > 0) {
                        TraCINextTLSData first = tlsVec.get(0);
                        String tlsId = first.getId();
                        double dist = first.getDist();
                        char state = first.getState();
                        int tlIndex = first.getTlIndex();

                        nextTlsInfo = String.format("tls=%s index=%d dist=%.1f state=%c",
                                tlsId, tlIndex, dist, state);
                    }
                } catch (Exception e) {
                    // If TLS data is not available for this vehicle, just leave nextTlsInfo as null
                }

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
                        angle,
                        nextTlsInfo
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
    public void addLiveVehicle(String vehId, String routeId, String typeId, double depart) {
        String departStr = Double.toString(depart);

        Vehicle.add(vehId, routeId, typeId, departStr);

        System.out.println("Live vehicle added: " + vehId
                + " on route " + routeId + " (depart=" + depart + ", type=" + typeId + ")");
    }

    /**
     * Returns the next TLS information for a given vehicle.
     *
     * @param id the ID of the vehicle
     * @return the next TLS information (e.g., "TLS in 12.3m, state=G")
     */
    public String getNextTLSInfo(String id) {
        String nextTlsInfo = null;
        try {
            TraCINextTLSVector tlsVec = Vehicle.getNextTLS(id);
            if (tlsVec != null && tlsVec.size() > 0) {
                TraCINextTLSData first = tlsVec.get(0);
                String tlsId = first.getId();
                double dist = first.getDist();
                char state = first.getState();
                int tlIndex = first.getTlIndex();

                nextTlsInfo = String.format("tls=%s index=%d dist=%.1f state=%c",
                        tlsId, tlIndex, dist, state);
            }
        } catch (Exception ignore) {
            // wenn TLS-Daten nicht verfügbar sind, geben wir einfach null zurück
        }
        return nextTlsInfo;
    }
}
