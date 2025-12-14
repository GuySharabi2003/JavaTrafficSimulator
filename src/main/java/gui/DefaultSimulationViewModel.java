package gui;

import java.util.ArrayList;
import java.util.List;

import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Default implementation of SimulationViewModel.
 * It connects the GUI with the core simulation by using the
 * SimulationController and the VehicleManager.
 */
public class DefaultSimulationViewModel implements SimulationViewModel {

    private final SimulationController controller;
    private final VehicleManager vehicleManager;
    private boolean running;

    public DefaultSimulationViewModel(SimulationController controller) {
        this.controller = controller;
        this.vehicleManager = controller.getVehicleManager();
        this.running = false;
    }

    @Override
    public List<SimVehicle> getVehicles() {
        try {
            // try cached list first (valid after first simulation step)
            return vehicleManager.getVehiclesCached();
        } catch (IllegalStateException e) {
            // fallback: direct TraCI access before the first cache update
            return vehicleManager.getVehicles();
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public void startSimulationLoop() {
        if (running) {
            return;
        }
        running = true;
        SimulationGUI.getGUI().startSimulationLoop();
        updateStatus("Running");
        log("▶️ Simulation started");
    }

    @Override
    public void stepSimulation() {
        controller.step();
        updateStatus("Stepping");
        log("⏭️ Simulation step executed");
        SimulationGUI.getGUI().currentVehiclesSnapshot();
    }

    @Override
    public void stopSimulation() {
        running = false;
        controller.stop();
        updateStatus("Stopped");
        log("⏹️ Simulation stopped");
    }

    @Override
    public void pauseSimulation() {
        running = false;
        updateStatus("Paused");
        log("⏸️ Simulation paused");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void log(String message) {
        SimulationGUI.getGUI().addLog(message);
    }

    @Override
    public void setSimulationSpeed(boolean increase, int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success =config.adjustTickSleepMillis(increase, ms);
        if (!success) {
            log("Tickspeed cant be set lower than 100ms.");
        }
        else {
            log("Tickspeed was increased by " + ms + " ms.");
        }
    }

    @Override
    public void setSimulationSpeedFixed(int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success = config.adjustTickSleepMillisFixed(ms);
        if (!success) {
            log("Tickspeed cant be set lower than 100ms.");
        }
        else{
            log("Tickspeed was set to " + ms + " ms.");
        }
    }

    @Override
    public void updateStatus(String status) {
        SimulationGUI.getGUI().updateStatus(status);
    }
}
