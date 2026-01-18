package sim.control;

/**
 * Common interface for all traffic light controllers used in the simulation.
 * Implementations decide how and when traffic light phases should change.
 */
public interface InterfaceTrafficLightController {

    /**
     * Optional initialization hook called before the simulation starts.
     * Implementations can use this to prepare internal data or references.
     */
    default void init() {
        // optional
    }

    /**
     * Called on every simulation step.
     * The controller decides here if traffic light phases should change or stay as
     * they are.
     */
    void update();

    /**
     * Optional shutdown hook called at the end of the simulation.
     * Can be used to release resources or write final statistics.
     */
    default void shutdown() {
        //
    }
}
