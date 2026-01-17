package sim.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SimVehicleTest {

    @Test
    void updateRefreshesAllFields() {
        SimVehicle vehicle = new SimVehicle(
                "veh-1",
                0.0,
                0.0,
                1.0,
                "edge-1",
                "lane-1",
                0,
                "route-1",
                "car",
                null,
                4.0,
                1.8,
                0.0,
                null,
                10.0
        );

        vehicle.update(
                5.0,
                6.0,
                2.5,
                "edge-2",
                "lane-2",
                1,
                "route-2",
                "bus",
                null,
                10.0,
                2.5,
                45.0,
                "tls=1",
                0.2,
                0.3,
                0.1,
                2.0,
                42.0,
                3.0,
                4.0,
                1.0,
                2.0,
                3.0,
                4.0,
                5.0,
                6.0,
                7.0,
                8.0,
                99L
        );

        assertEquals("veh-1", vehicle.getId());
        assertEquals(5.0, vehicle.getX());
        assertEquals(6.0, vehicle.getY());
        assertEquals(2.5, vehicle.getSpeed());
        assertEquals("edge-2", vehicle.getRoadId());
        assertEquals("lane-2", vehicle.getLaneId());
        assertEquals(1, vehicle.getLaneIndex());
        assertEquals("route-2", vehicle.getRouteID());
        assertEquals("bus", vehicle.getTypeID());
        assertEquals(10.0, vehicle.getLength());
        assertEquals(2.5, vehicle.getWidth());
        assertEquals(45.0, vehicle.getAngle());
        assertEquals("tls=1", vehicle.getNextTlsInfo());
        assertEquals(42.0, vehicle.getDistance());
        assertEquals(99L, vehicle.getLastSeenTick());
        assertNull(vehicle.getColor());
    }
}
