package exceptdif;
/**
 * Collection of domain-specific exceptions for the project.
 *
 * Kept minimal:
 * - Setup/initialization (e.g., FOP/Markdown)
 * - SUMO/sumocfg configuration & parsing
 * - Route generation (network unsuitable, no start edges, etc.)
 *
 * All are checked (extends Exception), so you can catch and handle them
 * strategically at a recovery/main level.
 */
public final class Exceptions {

    private Exceptions() {
        // utility container
    }

    /** Base class for all project-specific, expected runtime errors. */
    public static class ProjectException extends Exception {
        public ProjectException(String message) { super(message); }
        public ProjectException(String message, Throwable cause) { super(message, cause); }
    }

    /** Error during setup/initialization of components (parser, renderer, etc.). */
    public static class InitializationException extends ProjectException {
        public InitializationException(String message, Throwable cause) { super(message, cause); }
        public InitializationException(String message) { super(message); }
    }

    /** Error related to SUMO configuration (missing file, invalid structure, missing tags). */
    public static class SumoConfigException extends ProjectException {
        public SumoConfigException(String message) { super(message); }
        public SumoConfigException(String message, Throwable cause) { super(message, cause); }
    }

    /** Concrete case: SUMO config file is missing or was not set. */
    public static class MissingSumoConfigFileException extends SumoConfigException {
        public MissingSumoConfigFileException() {
            super("SimConfig without sumo config file");
        }
        public MissingSumoConfigFileException(String message) {
            super(message);
        }
    }

    /** Concrete case: sumocfg is syntactically/structurally invalid (missing tags/values). */
    public static class InvalidSumoConfigException extends SumoConfigException {
        public InvalidSumoConfigException(String message) { super(message); }
        public InvalidSumoConfigException(String message, Throwable cause) { super(message, cause); }
    }

    /** Error during route generation (e.g., network unsuitable or routing fails). */
    public static class RouteGenerationException extends ProjectException {
        public RouteGenerationException(String message) { super(message); }
        public RouteGenerationException(String message, Throwable cause) { super(message, cause); }
    }

    /** Concrete case: No suitable start edges could be determined from the network. */
    public static class NoStartEdgesException extends RouteGenerationException {
        public NoStartEdgesException(String message) { super(message); }

        public static NoStartEdgesException noConnectedEdges() {
            return new NoStartEdgesException("No connected edges to start routes");
        }

        public static NoStartEdgesException noNonDeadendEdges() {
            return new NoStartEdgesException("No non-deadend edges to start routes");
        }
    }
}