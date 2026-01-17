package sim.core;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import sim.config.SimConfig;
import sim.control.RandomTrafficLightController;
import sim.control.RoundRobinTrafficLightController;
import sim.control.TrafficLightController;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;

class SimulationControllerTest {

    @Test
    void usesAdaptiveControllerByDefault() {
        SimConfig config = new SimConfig();
        TrafficLightManager tlManager = new TrafficLightManager(config);
        VehicleManager vehicleManager = new VehicleManager();

        SimulationController controller = new SimulationController(tlManager, vehicleManager, config);
        assertTrue(controller.getTlController() instanceof TrafficLightController);
    }

    @Test
    void usesRoundRobinControllerWhenSelected() {
        SimConfig config = new SimConfig();
        config.setTlStrategy("roundRobin");
        TrafficLightManager tlManager = new TrafficLightManager(config);
        VehicleManager vehicleManager = new VehicleManager();

        SimulationController controller = new SimulationController(tlManager, vehicleManager, config);
        assertTrue(controller.getTlController() instanceof RoundRobinTrafficLightController);
    }

    @Test
    void usesRandomControllerWhenSelected() {
        SimConfig config = new SimConfig();
        config.setTlStrategy("random");
        TrafficLightManager tlManager = new TrafficLightManager(config);
        VehicleManager vehicleManager = new VehicleManager();

        SimulationController controller = new SimulationController(tlManager, vehicleManager, config);
        assertTrue(controller.getTlController() instanceof RandomTrafficLightController);
    }

    @Test
    void disablesControllerWhenOff() {
        SimConfig config = new SimConfig();
        config.setTlStrategy("off");
        TrafficLightManager tlManager = new TrafficLightManager(config);
        VehicleManager vehicleManager = new VehicleManager();

        SimulationController controller = new SimulationController(tlManager, vehicleManager, config);
        assertNull(controller.getTlController());
    }
}
