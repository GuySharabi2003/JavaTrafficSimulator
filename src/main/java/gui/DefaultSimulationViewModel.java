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
        // make sure simulation is not paused
        controller.setPaused(false);

        // DO NOT start the GUI loop here.
        // The ControlPanel start button calls SimulationGUI.startSimulationLoop().

        updateStatus("Running");
        log("▶️ Simulation started");
    }

    @Override
    public void stepSimulation() {
        // Single step: unpause, do one step, then pause again
        controller.setPaused(false);
        controller.step();
        controller.setPaused(true);

        updateStatus("Stepping");
        log("⏭️ Simulation step executed");

        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.currentVehiclesSnapshot();
        }
    }

    @Override
    public void stopSimulation() {
        running = false;
        controller.setPaused(false);
        controller.stop();

        updateStatus("Stopped");
        log("⏹️ Simulation stopped");
    }

    @Override
    public void pauseSimulation() {
        // Toggle pause state in controller
        boolean newPaused = !controller.isPaused();
        controller.setPaused(newPaused);
        if (newPaused) {
            running = false;
            updateStatus("Paused");
            log("⏸️ Simulation paused");
        } else {
            running = true;
            updateStatus("Running");
            log("▶️ Simulation resumed");
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void log(String message) {
        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.addLog(message);
        }
    }

    @Override
    public void setSimulationSpeed(boolean increase, int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success = config.adjustTickSleepMillis(increase, ms);
        if (!success) {
            log("Tickspeed cant be set lower than 100ms.");
        } else {
            if (!increase) {
                log("Tickspeed was decreased by " + ms + " ms.");
            } else {
                log("Tickspeed was increased by " + ms + " ms.");
            }
        }
    }

    @Override
    public void setSimulationSpeedFixed(int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success = config.adjustTickSleepMillisFixed(ms);
        if (!success) {
            log("Tickspeed cant be set lower than 100ms.");
        } else {
            log("Tickspeed was set to " + ms + " ms.");
        }
    }

    @Override
    public void updateStatus(String status) {
        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.updateStatus(status);
        }
    }
}
