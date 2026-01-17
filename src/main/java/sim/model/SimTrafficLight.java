package sim.model;

/**
 * Immutable snapshot of a traffic light in the current SUMO step.
 * Holds the id and the current phase/state string.
 */
public class SimTrafficLight {
    private final String id;
    private final String currentPhase;

    /**
     * @param id           traffic light id in SUMO
     * @param currentPhase phase/state string, e.g. "GrGr" (R/Y/G per lane)
     */
    public SimTrafficLight(String id, String currentPhase) {
        this.id = id;
        this.currentPhase = currentPhase;
    }

    public String getId() {
        return id;
    }

    public String getCurrentPhase() {
        return currentPhase;
    }

    /**
     * Returns a compact string representation with id and phase.
     *
     * @return formatted traffic light snapshot
     */
    @Override
    public String toString() {
        return "SimTrafficLight{id='%s', phase='%s'}".formatted(id, currentPhase);
    }
}
