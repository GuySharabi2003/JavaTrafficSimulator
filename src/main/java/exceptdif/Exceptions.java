package exceptdif;

/**
 * Collection of domain-specific exceptions for the project.
 *
 * Kept minimal:
 * - Setup/initialization (e.g., FOP/Markdown)
 * - SUMO/sumocfg configuration and parsing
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
        /**
         * Creates a project exception with a message.
         *
         * @param message error description
         */
        public ProjectException(String message) {
            super(message);
        }

        /**
         * Creates a project exception with a message and root cause.
         *
         * @param message error description
         * @param cause   root cause
         */
        public ProjectException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Error during setup/initialization of components (parser, renderer, etc.). */
    public static class InitializationException extends ProjectException {
        /**
         * Creates an initialization exception with a message and root cause.
         *
         * @param message error description
         * @param cause   root cause
         */
        public InitializationException(String message, Throwable cause) {
            super(message, cause);
        }

        /**
         * Creates an initialization exception with a message.
         *
         * @param message error description
         */
        public InitializationException(String message) {
            super(message);
        }
    }

    /**
     * Error related to SUMO configuration (missing file, invalid structure, missing
     * tags).
     */
    public static class SumoConfigException extends ProjectException {
        /**
         * Creates a SUMO config exception with a message.
         *
         * @param message error description
         */
        public SumoConfigException(String message) {
            super(message);
        }

        /**
         * Creates a SUMO config exception with a message and root cause.
         *
         * @param message error description
         * @param cause   root cause
         */
        public SumoConfigException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /** Concrete case: SUMO config file is missing or was not set. */
    public static class MissingSumoConfigFileException extends SumoConfigException {
        /**
         * Creates a missing-config exception with the default message.
         */
        public MissingSumoConfigFileException() {
            super("SimConfig without sumo config file");
        }

        /**
         * Creates a missing-config exception with a custom message.
         *
         * @param message error description
         */
        public MissingSumoConfigFileException(String message) {
            super(message);
        }
    }

    /**
     * Concrete case: sumocfg is syntactically/structurally invalid (missing
     * tags/values).
     */
    public static class InvalidSumoConfigException extends SumoConfigException {
        /**
         * Creates an invalid-config exception with a message.
         *
         * @param message error description
         */
        public InvalidSumoConfigException(String message) {
            super(message);
        }

        /**
         * Creates an invalid-config exception with a message and root cause.
         *
         * @param message error description
         * @param cause   root cause
         */
        public InvalidSumoConfigException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Error during route generation (e.g., network unsuitable or routing fails).
     */
    public static class RouteGenerationException extends ProjectException {
        /**
         * Creates a route generation exception with a message.
         *
         * @param message error description
         */
        public RouteGenerationException(String message) {
            super(message);
        }

        /**
         * Creates a route generation exception with a message and root cause.
         *
         * @param message error description
         * @param cause   root cause
         */
        public RouteGenerationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Concrete case: No suitable start edges could be determined from the network.
     */
    public static class NoStartEdgesException extends RouteGenerationException {
        /**
         * Creates a no-start-edges exception with a message.
         *
         * @param message error description
         */
        public NoStartEdgesException(String message) {
            super(message);
        }

        /**
         * Factory for the "no connected edges" case.
         *
         * @return exception instance with a standard message
         */
        public static NoStartEdgesException noConnectedEdges() {
            return new NoStartEdgesException("No connected edges to start routes");
        }

        /**
         * Factory for the "no non-deadend edges" case.
         *
         * @return exception instance with a standard message
         */
        public static NoStartEdgesException noNonDeadendEdges() {
            return new NoStartEdgesException("No non-deadend edges to start routes");
        }
    }
}