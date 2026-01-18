package gui;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Default implementation of the SimulationViewModel interface.
 * This class connects the GUI to the core simulation by using the
 * SimulationController and the VehicleManager.
 */
public class DefaultSimulationViewModel implements SimulationViewModel {

    private static final Logger log = LoggerFactory.getLogger(DefaultSimulationViewModel.class);

    private final SimulationController controller;
    private final VehicleManager vehicleManager;
    private boolean running;
    private boolean stepMode;
    private boolean stopped;
    private boolean notStarted;
    private final List<Runnable> stateListeners = new ArrayList<>();
    private final List<Runnable> speedChangeListeners = new ArrayList<>();

    /**
     * Creates a new DefaultSimulationViewModel.
     * It stores the given controller and uses it to access the VehicleManager.
     *
     * @param controller Simulation controller that manages the simulation flow.
     */
    public DefaultSimulationViewModel(SimulationController controller) {
        this.controller = controller;
        this.vehicleManager = controller.getVehicleManager();
        this.running = false;
        this.stopped = true;
        this.notStarted = true;
    }

    /**
     * Returns the list of vehicles in the current simulation step.
     * It returns the cached list populated by the simulation update loop.
     *
     * @return List of SimVehicle objects, or an empty list if an error occurs.
     */
    @Override
    public List<SimVehicle> getVehicles() {
        if (controller == null || !controller.isRunning()) {
            return new ArrayList<>();
        }
        try {
            return vehicleManager.getVehiclesCached();
        } catch (Exception e) {
            log.warn("Failed to fetch cached vehicles", e);
            return new ArrayList<>();
        }
    }

    /**
     * Starts the continuous simulation loop if it is not already running.
     * It also makes sure the controller is not paused and updates the status in the
     * GUI.
     */
    @Override
    public void startSimulationLoop() {
        if (running) {
            return;
        }
        stepMode = false;
        running = true;
        stopped = false;
        notStarted = false;
        // make sure simulation is not paused
        controller.setPaused(false);

        updateStatus("Running");
        log("▶️ Simulation started");
        notifyStateChange();
    }

    /**
     * Performs a single simulation step.
     * The controller is unpaused for one step and then paused again, and the GUI
     * gets an updated vehicle snapshot.
     */
    @Override
    public void stepSimulation() {
        // Single step: unpause, do one step, then pause again
        stepMode = true;
        controller.setPaused(false);
        controller.step();
        controller.setPaused(true);

        updateStatus("Stepping");
        log("⏭️ Simulation step executed");

        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.currentVehiclesSnapshot();
        }
        notifyStateChange();
    }

    /**
     * Completely stops the simulation.
     * It resets the running flag, unpauses the controller and calls stop on the
     * controller.
     */
    @Override
    public void stopSimulation() {
        running = false;
        stopped = true;
        controller.setPaused(false);
        controller.stop();

        updateStatus("Stopped");
        log("⏹️ Simulation stopped");
        notifyStateChange();
    }

    /**
     * Toggles the paused state of the simulation.
     * If the simulation is paused, it will resume; otherwise it will pause and
     * update the status accordingly.
     */
    @Override
    public void pauseSimulation() {
        if (stepMode && controller.isPaused()) {
            stepMode = false;
            running = true;
            controller.setPaused(false);

            updateStatus("Running");
            log("▶️ Simulation resumed from step mode");
            notifyStateChange();
            return;
        }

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
        notifyStateChange();
    }

    /**
     * Returns whether the simulation is currently running.
     *
     * @return true if the simulation is running, false otherwise.
     */
    @Override
    public boolean isRunning() {
        return running;
    }

    /**
     * Returns whether the simulation is stopped.
     *
     * @return true if the simulation is stopped, false otherwise.
     */
    @Override
    public boolean isStopped() {
        return stopped;
    }

    /**
     * Returns whether the simulation is started yet.
     *
     * @return true if the simulation is started, false otherwise.
     */
    @Override
    public boolean isNotStarted() {
        return notStarted;
    }

    /**
     * Returns whether the simulation is in step mode.
     *
     * @return true if in step mode, false otherwise.
     */
    @Override
    public boolean isSteppingMode() {
        return stepMode;
    }

    /**
     * Sends a log message to the GUI log area if the GUI is available.
     *
     * @param message Text message that should be added to the log view.
     */
    @Override
    public void log(String message) {
        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.addLog(message);
        }
    }

    /**
     * Changes the simulation tick speed by increasing or decreasing the delay in
     * milliseconds.
     * It uses the current SimConfig and writes a log message if the value is
     * invalid or applied.
     *
     * @param increase true to increase the tick delay, false to decrease it.
     * @param ms       Number of milliseconds to add or subtract.
     */
    @Override
    public void setSimulationSpeed(boolean increase, int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success = config.adjustTickSleepMillis(increase, ms);
        if (!success) {
            log("Tickspeed cant be set lower than 300ms.");
        } else {
            if (!increase) {
                log("Tickspeed was decreased by " + ms + " ms.");
            } else {
                log("Tickspeed was increased by " + ms + " ms.");
            }
            notifySpeedChange();
        }
    }

    /**
     * Sets the simulation tick speed to a fixed value in milliseconds.
     * If the value is too low, a warning is logged instead of applying it.
     *
     * @param ms New tick delay in milliseconds.
     */
    @Override
    public void setSimulationSpeedFixed(int ms) {
        SimConfig config = SimulationGUI.getConfig();
        boolean success = config.adjustTickSleepMillisFixed(ms);
        if (!success) {
            log("Tickspeed cant be set lower than 300ms.");
        } else {
            log("Tickspeed was set to " + ms + " ms.");
            notifySpeedChange();
        }
    }

    /**
     * Updates the status text shown in the GUI.
     * If the GUI is not available, the call is ignored.
     *
     * @param status New status text to display, for example "Running" or "Paused".
     */
    @Override
    public void updateStatus(String status) {
        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.updateStatus(status);
        }
    }

    /**
     * Registers a listener for simulation state changes.
     *
     * @param listener callback to invoke when state changes
     */
    @Override
    public void addStateListener(Runnable listener) {
        stateListeners.add(listener);
    }

    /**
     * Removes a previously registered state listener.
     *
     * @param listener listener to remove
     */
    @Override
    public void removeStateListener(Runnable listener) {
        stateListeners.remove(listener);
    }

    /**
     * Notifies all registered state listeners.
     */
    private void notifyStateChange() {
        for (Runnable listener : stateListeners) {
            listener.run();
        }
    }

    /**
     * Registers a listener for speed changes.
     *
     * @param listener callback to invoke when speed changes
     */
    @Override
    public void addSpeedChangeListener(Runnable listener) {
        speedChangeListeners.add(listener);
    }

    /**
     * Removes a previously registered speed listener.
     *
     * @param listener listener to remove
     */
    @Override
    public void removeSpeedChangeListener(Runnable listener) {
        speedChangeListeners.remove(listener);
    }

    /**
     * Notifies all registered speed listeners.
     */
    private void notifySpeedChange() {
        for (Runnable listener : speedChangeListeners) {
            listener.run();
        }
    }

}
