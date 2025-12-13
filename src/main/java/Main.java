package sim;

import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;

import sim.config.SimConfig;
import sim.core.SimulationController;
import sim.manager.EdgeManager;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

/**
 * Entry point for the SUMO/libtraci traffic simulation.
 * <p>
 * This class prepares the configuration, starts SUMO via TraCI and
 * runs the main simulation loop. Logging and live vehicle spawning
 * are also coordinated from here.
 */
public class Main {

    /**
     * Starts the simulation.
     * <p>
     * This method creates the configuration, loads the native TraCI library,
     * resolves the SUMO binary, spawns initial vehicles and then starts
     * the {@link SimulationController}. After that, the main simulation loop
     * is executed until the simulation is finished or an error occurs.
     *
     * @param args command line arguments (not used at the moment)
     */
    public static void main(String[] args) {
        SimulationController controller = null;

        try {
            SimConfig config = new SimConfig();

            loadNativeLib();
            String sumoBinary = resolveSumoBinary(config);

            RandomVehicles.randomVehicles(config.getInitialRandomVehicles());

            StringVector cmd = buildSumoCommand(config, sumoBinary);

            controller = new SimulationController(
                    new TrafficLightManager(),
                    new VehicleManager(),
                    config
            );

            controller.start(cmd);

            if (!controller.isRunning()) {
                System.out.println("SUMO did not start or was closed. Exiting.");
                return;
            }

            // Pass the controller and config to the GUI and launch it
            SimulationGUI.setController(controller);
            SimulationGUI.setConfig(config);
            javafx.application.Application.launch(SimulationGUI.class, args);
            
            // Simulation loop runs in GUI's background thread
            System.out.println("GUI closed, stopping simulation.");

        } catch (Throwable t) {
            System.out.println("Simulation terminated: " + t.getMessage());
        } finally {
            shutdown(controller);
        }
    }

    // ---------------------------------------------------------
    // Simulation Loop
    // ---------------------------------------------------------

    /**
     * Runs the main simulation loop.
     * <p>
     * In each tick this method advances the simulation, logs selected
     * information about traffic lights and vehicles, and optionally
     * spawns new live vehicles. The loop stops when the controller is no
     * longer running or when the maximum simulation time from the config
     * is reached.
     *
     * @param controller central simulation controller
     * @throws InterruptedException if the thread sleep between ticks is interrupted
     */
    public static void runSimulationLoop(SimulationController controller)
            throws InterruptedException {
        SimConfig config = SimulationGUI.getConfig();

        VehicleManager vehicleManager = controller.getVehicleManager();
        TrafficLightManager tlManager = controller.getTrafficLightManager();
        EdgeManager edgeManager = controller.getEdgeManager();

        long t = 0;

        while (controller.isRunning()) {
            try {
                controller.step();

                // Falls die Verbindung in step() abgebrochen wurde
                if (!controller.isRunning()) {
                    System.out.println("Simulation stopped due to TraCI connection loss.");
                    break;
                }

                double simTime = controller.getStatisticsManager().getCurrentTime();

                logTrafficLights(tlManager, config, t, simTime);
                logVehicles(vehicleManager, config, t);

                handleLiveSpawning(controller, edgeManager, config, t, simTime);
                SimulationGUI.requestRedrawMapPreview(vehicleManager.getVehiclesCached());

                if (config.getMaxSimulationTime() > 0
                        && simTime >= config.getMaxSimulationTime()) {
                    System.out.println("Max simulation time reached.");
                    break;
                }

                t++;
                Thread.sleep(config.getTickSleepMillis());

            } catch (Exception e) {
                System.err.println("Simulation loop aborted due to TraCI error:");
                System.err.println(e.getMessage());
                break;
            }
        }
    }


    // ---------------------------------------------------------
    // Logging
    // ---------------------------------------------------------

    /**
     * Logs the current state of all traffic lights if enabled in the config.
     *
     * @param tlManager traffic light manager used to query TLS data
     * @param config    simulation configuration (controls logging flags)
     * @param t         current simulation tick counter
     * @param simTime   current simulation time in seconds
     */
    private static void logTrafficLights(TrafficLightManager tlManager, SimConfig config,
                                         long t, double simTime) {

        if (!config.isLogTlsStatesPerTick()) return;

        List<String> tlsIds = tlManager.getAllTrafficLights();
        System.out.println("Tick " + t + " (t=" + simTime + "s) | TLS: " + tlsIds);

        for (String tlsId : tlsIds) {
            String currentPhase = tlManager.getCurrentPhase(tlsId);
            System.out.println("  TLS " + tlsId + " current phase: " + currentPhase);
        }
    }

    /**
     * Logs information about vehicles if enabled in the config.
     * <p>
     * Depending on the flags in {@link SimConfig}, this method prints the
     * total number of vehicles and/or basic details for each vehicle
     * (ID, speed and road ID). It also reports how many vehicles are
     * currently stopped or very slow.
     *
     * @param vehicleManager vehicle manager that provides cached vehicle data
     * @param config         simulation configuration with logging options
     * @param t              current simulation tick counter
     */
    private static void logVehicles(VehicleManager vehicleManager, SimConfig config, long t) {

        if (!config.isLogVehicleDetails() && !config.isLogVehicleCountPerTick()) return;

        List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();

        if (config.isLogVehicleCountPerTick()) {
            System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());
        }

        if (config.isLogVehicleDetails()) {
            for (SimVehicle v : vehicles) {
                try {
                    System.out.println("Vehicle ID: " + v.getId());
                    System.out.println("  Speed: " + v.getSpeed());
                    System.out.println("  RoadID: " + v.getRoadId());
                } catch (Exception ex) {
                    System.out.println("  Error for vehicle " + v.getId() + ": " + ex.getMessage());
                }
                System.out.println("---");
            }

            int stopped = vehicleManager.getStoppedVehicles().size();
            int slow = vehicleManager.getSlowVehicles(3.0).size();

            if (stopped > 0) {
                System.out.println("Stopped vehicles this tick: " + stopped);
            }

            if (slow > 0) {
                System.out.println("Slow vehicles (<3 m/s) this tick: " + slow);
            }
        }
    }

    // ---------------------------------------------------------
    // Live Spawning
    // ---------------------------------------------------------

    /**
     * Spawns new live vehicles during the simulation if the current time
     * is within the configured spawn window.
     * <p>
     * The method checks the spawn interval, start and end times. For each
     * spawn, a random start edge, a random destination edge and a vehicle
     * type are chosen. The actual creation and routing of the vehicle is
     * delegated to {@link RandomVehicles#spawnLiveVehicleWithRouting}.
     *
     * @param controller simulation controller that provides access to managers
     * @param edgeManager manager for SUMO edges
     * @param config     simulation configuration (spawn rate and timing)
     * @param t          current simulation tick counter
     * @param simTime    current simulation time in seconds
     */
    private static void handleLiveSpawning(SimulationController controller,
                                           EdgeManager edgeManager,
                                           SimConfig config,
                                           long t,
                                           double simTime) {

        if (t % config.getLiveSpawnEveryTicks() != 0) return;
        if (simTime < config.getLiveSpawnStartTime()) return;
        if (simTime > config.getLiveSpawnEndTime()) return;

        edgeManager.getAllNormalEdgesCached();

        for (int i = 0; i < config.getLiveSpawnPerTick(); i++) {
            String fromEdge = edgeManager.getRandomNormalEdge();
            String toEdge   = edgeManager.getRandomNormalEdge();
            String typeId   = pickRandomType(config);

            RandomVehicles.spawnLiveVehicleWithRouting(
                    controller,
                    fromEdge,
                    toEdge,
                    i,
                    typeId
            );
        }
    }

    // ---------------------------------------------------------
    // Setup Helpers
    // ---------------------------------------------------------

    /**
     * Loads the native TraCI JNI library depending on the current OS.
     * <p>
     * The library is expected in the {@code lib/} folder of the project
     * directory, with an OS-specific file extension.
     *
     * @throws UnsatisfiedLinkError if the library cannot be loaded
     */
    private static void loadNativeLib() {
        String baseDir = System.getProperty("user.dir");
        String os = System.getProperty("os.name").toLowerCase();

        String libPath;
        if (os.contains("win")) {
            libPath = baseDir + "\\lib\\libtracijni.dll";
        } else if (os.contains("mac")) {
            libPath = baseDir + "/lib/libtracijni.jnilib";
        } else {
            libPath = baseDir + "/lib/libtracijni.so";
        }

        System.load(libPath);
    }

    /**
     * Resolves the SUMO binary to use for starting the simulation.
     * <p>
     * If the environment variable {@code SUMO_BINARY} is set and not blank,
     * its value is used. Otherwise, a platform-specific default from
     * {@link SimConfig} is returned.
     *
     * @param config simulation configuration with default paths
     * @return path to the SUMO or SUMO-GUI executable
     */
    private static String resolveSumoBinary(SimConfig config) {
        String os = System.getProperty("os.name").toLowerCase();
        String envBinary = System.getenv("SUMO_BINARY");

        if (envBinary != null && !envBinary.isBlank()) {
            return envBinary;
        }

        if (os.contains("win")) return config.getDefaultWindowsSumo();
        if (os.contains("mac")) return config.getDefaultMacSumo();

        return config.getDefaultLinuxSumo();
    }

    /**
     * Builds the command line arguments for starting SUMO via TraCI.
     *
     * @param config     simulation configuration for config file and step length
     * @param sumoBinary path to the SUMO executable
     * @return a {@link StringVector} containing the full command
     */
    private static StringVector buildSumoCommand(SimConfig config, String sumoBinary) {
        StringVector cmd = new StringVector();
        cmd.add("\"" + sumoBinary + "\"");
        cmd.add("-c");
        cmd.add(config.getSumoConfigFile());
        cmd.add("--step-length");
        cmd.add(Double.toString(config.getStepLengthSeconds()));
        return cmd;
    }

    /**
     * Stops the simulation controller if it is still running.
     * <p>
     * This method is intended to be called in a {@code finally} block
     * to ensure that the TraCI connection is cleaned up correctly.
     *
     * @param controller simulation controller instance, may be {@code null}
     */
    private static void shutdown(SimulationController controller) {
        try {
            if (controller != null && controller.isRunning()) {
                controller.stop();
            }
        } catch (Throwable ignored) {}
    }

    // ---------------------------------------------------------
    // Vehicle Type Selection
    // ---------------------------------------------------------

    /**
     * Chooses a random vehicle type based on the probabilities from {@link SimConfig}.
     *
     * @param config simulation configuration that defines type probabilities
     * @return one of {@code "car"}, {@code "bus"}, {@code "truck"},
     *         {@code "taxi"} or {@code "emergency"}
     */
    private static String pickRandomType(SimConfig config) {
        double r = Math.random();

        if (r < config.getProbCar()) return "car";
        if (r < config.getProbCar() + config.getProbBus()) return "bus";
        if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck()) return "truck";
        if (r < config.getProbCar() + config.getProbBus()
                + config.getProbTruck() + config.getProbTaxi()) {
            return "taxi";
        }
        return "emergency";
    }
}
