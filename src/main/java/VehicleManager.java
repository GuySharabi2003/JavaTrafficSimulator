import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.Vehicle;

import java.util.ArrayList;
import java.util.List;

public class VehicleManager {

    public VehicleManager() {
    }

    public List<SimVehicle> getVehicles() {
        StringVector ids = Vehicle.getIDList();
        List<SimVehicle> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            result.add(new SimVehicle(ids.get(i)));
        }
        return result;
    }
}