package sim.filter;

import org.junit.jupiter.api.Test;

import sim.model.SimVehicle;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class VehicleFilterTest {

    @Test
    void defaultFiltersReturnOriginalList() {
        VehicleFilter filter = new VehicleFilter();
        List<SimVehicle> vehicles = List.of(createVehicle("car", 10.0, null));

        List<SimVehicle> result = filter.filterVehicles(vehicles);
        assertSame(vehicles, result);
    }

    @Test
    void filtersByTypeAndSpeed() {
        VehicleFilter filter = new VehicleFilter();
        filter.setVehicleTypeFilter(VehicleFilter.VehicleTypeFilter.CARS_ONLY);
        filter.setSpeedRangeFilter(0, 36); // km/h

        SimVehicle carFast = createVehicle("car", 20.0, null); // 72 km/h
        SimVehicle carSlow = createVehicle("car", 5.0, null);  // 18 km/h
        SimVehicle busSlow = createVehicle("bus", 5.0, null);

        List<SimVehicle> result = filter.filterVehicles(List.of(carFast, carSlow, busSlow));
        assertEquals(1, result.size());
        assertSame(carSlow, result.get(0));
    }


    private SimVehicle createVehicle(String typeId, double speedMs, Object color) {
        return new SimVehicle(
                "veh-" + typeId,
                0.0,
                0.0,
                speedMs,
                "edge",
                "lane",
                0,
                "route",
                typeId,
                null,
                4.0,
                1.8,
                0.0,
                null,
                0.0
        );
    }
}
