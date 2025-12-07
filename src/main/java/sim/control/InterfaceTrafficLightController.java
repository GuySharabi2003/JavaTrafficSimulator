package sim.control;

public interface InterfaceTrafficLightController {

    default void init() {
        // optional
    }

    /**
     * Wird in jedem Simulationsschritt aufgerufen.
     * Der Controller entscheidet hier, ob Phasen gewechselt werden etc.
     */
    void update();

    /**
     * Wird am Ende der Simulation aufgerufen (optional).
     */
    default void shutdown() {
        // optional
    }
    
}
