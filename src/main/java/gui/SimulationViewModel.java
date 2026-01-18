package gui;

import java.util.List;

import sim.model.SimVehicle;

/**
 * Simple view model interface used by the GUI.
 * It exposes only the data and actions that the views need,
 * without leaking any TraCI or low-level simulation details.
 */
public interface SimulationViewModel {

    /**
     * Returns a snapshot list of all vehicles in the current simulation step.
     *
     * @return list of SimVehicle objects (never null)
     */
    List<SimVehicle> getVehicles();

    /**
     * Starts the long-running simulation loop in the background.
     * The loop itself is implemented in the core layer.
     */
    void startSimulationLoop();

    /**
     * Executes exactly one simulation step.
     */
    void stepSimulation();

    /**
     * Stops the simulation loop and resets the running flag.
     */
    void stopSimulation();

    /**
     * Pauses the simulation without resetting the simulation state.
     */
    void pauseSimulation();

    /**
     * Returns true if the simulation is currently running.
     *
     * @return running flag
     */
    boolean isRunning();

    /**
     * Returns true if the simulation is stopped.
     *
     * @return stopped flag
     */
    boolean isStopped();

    /**
     * Returns true if the simulation has not been started yet.
     *
     * @return not started flag
     */
    boolean isNotStarted();

    /**
     * Returns true if the simulation is in step mode.
     *
     * @return step mode flag
     */
    boolean isSteppingMode();

    /**
     * Adds a log message to the GUI log area.
     *
     * @param message human readable message to be logged
     */
    void log(String message);

    /**
     * Adjusts the simulation speed by changing the tick sleep.
     *
     * @param increase true to increase speed (decrease sleep), false to decrease
     *                 speed (increase sleep)
     * @param ms       amount in milliseconds to adjust the sleep duration
     */
    void setSimulationSpeed(boolean increase, int ms);

    /**
     * Sets a fixed simulation tick sleep.
     *
     * @param ms sleep duration in milliseconds
     */
    void setSimulationSpeedFixed(int ms);

    /**
     * Updates the GUI status label with the given text.
     *
     * @param status new status, e.g. "Running" or "Stopped"
     */
    void updateStatus(String status);

    void addStateListener(Runnable listener);

    void removeStateListener(Runnable listener);

    /**
     * Adds a listener that will be notified when the simulation speed changes.
     *
     * @param listener The listener to be notified on speed changes
     */
    void addSpeedChangeListener(Runnable listener);

    /**
     * Removes a speed change listener.
     *
     * @param listener The listener to be removed
     */
    void removeSpeedChangeListener(Runnable listener);

}
