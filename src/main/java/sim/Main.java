package sim;
import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import gui.SimulationGUI;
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

    private static final Logger log = LoggerFactory.getLogger(Main.class);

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
        log.info("Starting SUMO simulation");
        // let the GUI ask for sumocfg and start SUMO
        javafx.application.Application.launch(gui.SimulationGUI.class, args);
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
                if (!controller.isPaused()) {
                    controller.step();

                    if (!controller.isRunning()) {
                        log.info("Simulation stopped due to TraCI connection loss.");
                        break;
                    }

                    double simTime = controller.getStatisticsManager().getCurrentTime();

                    logTrafficLights(tlManager, config, t, simTime);
                    logVehicles(vehicleManager, config, t);
                    // Optional live vehicle spawning controlled by config
                    if (config.getLiveSpawnPerTick() > 0) {
                        handleLiveSpawning(controller, edgeManager, config, t, simTime);
                    }

                    if (config.getMaxSimulationTime() > 0
                            && simTime >= config.getMaxSimulationTime()) {
                        log.info("Max simulation time reached.");
                        break;
                    }

                    t++;
                }

                Thread.sleep(config.getTickSleepMillis());

            } catch (Exception e) {
                log.error("Simulation loop aborted due to TraCI error: " + e.getMessage(), e);
                break;
            } catch (Throwable err) {
                log.error("Simulation loop aborted due to unexpected error: " + err.getMessage(), err);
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
        log.debug("Tick {} (t={}s) | TLS: {}", t, simTime, tlsIds);

        for (String tlsId : tlsIds) {
            String currentPhase = tlManager.getCurrentPhase(tlsId);
            log.debug("  TLS {} current phase: {}", tlsId, currentPhase);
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
            log.debug("Tick {} | Vehicles: {}", t, vehicles.size());
        }

        if (config.isLogVehicleDetails()) {
            for (SimVehicle v : vehicles) {
                try {
                    log.debug("Vehicle ID: {}", v.getId());
                    log.debug("  Speed: {}", v.getSpeed());
                    log.debug("  RoadID: {}", v.getRoadId());
                } catch (Exception ex) {
                    log.debug("  Error for vehicle {}: {}", v.getId(), ex.getMessage());
                    log.debug("  Stack:", ex);
                }
                log.debug("---");
            }

            int stopped = vehicleManager.getStoppedVehicles().size();
            int slow = vehicleManager.getSlowVehicles(3.0).size();

            if (stopped > 0) {
                log.debug("Stopped vehicles this tick: {}", stopped);
            }

            if (slow > 0) {
                log.debug("Slow vehicles (<3 m/s) this tick: {}", slow);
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

    // Warm up normal edges on simulation thread to avoid UI-thread TraCI calls
    edgeManager.prefetchAllNormalEdgesOnce();

        for (int i = 0; i < config.getLiveSpawnPerTick(); i++) {
            String fromEdge = edgeManager.getRandomNormalEdge();
            String toEdge   = edgeManager.getRandomNormalEdge();
            String typeId   = RandomVehicles.pickRandomType(config);

            RandomVehicles.spawnLiveVehicleWithRouting(
                    controller,
                    fromEdge,
                    toEdge,
                    i,
                    typeId,
                    null
            );
            if (config.isLogLiveSpawning()) {
                log.debug("Spawned live vehicle attempt {} from {} to {} (type={})", i, fromEdge, toEdge, typeId);
            }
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
    public static void loadNativeLib() {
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

        java.io.File libFile = new java.io.File(libPath);
        if (!libFile.exists()) {
            libPath = extractBundledNativeLib(os);
            libFile = new java.io.File(libPath);
        }

        log.debug("Loading native library from {}", libPath);
        System.load(libPath);
    }

    private static String extractBundledNativeLib(String os) {
        String resourceName;
        if (os.contains("win")) {
            resourceName = "lib/libtracijni.dll";
        } else if (os.contains("mac")) {
            resourceName = "lib/libtracijni.jnilib";
        } else {
            resourceName = "lib/libtracijni.so";
        }

        try (java.io.InputStream in = Main.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new java.io.IOException("Bundled native library not found: " + resourceName);
            }
            java.nio.file.Path targetDir = java.nio.file.Path.of(
                System.getProperty("user.home"),
                ".sumo-traci-demo",
                "native"
            );
            java.nio.file.Files.createDirectories(targetDir);
            java.nio.file.Path targetFile = targetDir.resolve(new java.io.File(resourceName).getName());
            java.nio.file.Files.copy(in, targetFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return targetFile.toString();
        } catch (Exception e) {
            log.error("Failed to extract bundled native library", e);
            throw new UnsatisfiedLinkError("Could not load bundled native library: " + e.getMessage());
        }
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
    public static String resolveSumoBinary(SimConfig config) {
        String os = System.getProperty("os.name").toLowerCase();
        String envBinary = System.getenv("SUMO_BINARY");
        String sumoHome = System.getenv("SUMO_HOME");

        if (envBinary != null && !envBinary.isBlank()) {
            if (config != null && !config.isUseGui() && envBinary.toLowerCase().contains("sumo-gui")) {
                java.io.File envFile = new java.io.File(envBinary);
                String dir = envFile.getParent();
                String binName = os.contains("win") ? "sumo.exe" : "sumo";
                return (dir != null) ? new java.io.File(dir, binName).getPath() : binName;
            }
            return envBinary;
        }

        if (sumoHome != null && !sumoHome.isBlank()) {
            String binName = (config != null && config.isUseGui()) ? "sumo-gui" : "sumo";
            if (os.contains("win")) {
                binName += ".exe";
            }
            return new java.io.File(new java.io.File(sumoHome, "bin"), binName).getPath();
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
    public static org.eclipse.sumo.libtraci.StringVector buildSumoCommand(SimConfig config, String sumoBinary) {
        StringVector cmd = new StringVector();
        String sumoExec = normalizePathForCmd(sumoBinary);
        cmd.add(quoteIfNeeded(sumoExec));
        cmd.add("-c");
        String cfgPath = normalizePathForCmd(config.getSumoConfigFile());
        cmd.add(quoteIfNeeded(cfgPath));

        // Ensure the generated routes file for the selected sumocfg is loaded
        try {
            java.io.File cfgFile = (cfgPath != null) ? new java.io.File(cfgPath) : null;
            String baseDir = (cfgFile != null && cfgFile.getParent() != null) ? cfgFile.getParent() : "SumoConfig";
            String routesGen = new java.io.File(baseDir, "routes.rou.gen.xml").getPath();
            routesGen = normalizePathForCmd(routesGen);
            cmd.add("--route-files");
            cmd.add(quoteIfNeeded(routesGen));
            log.debug("Adding route file override: {}", routesGen);
        } catch (Exception e) {
            log.warn("Could not add route-files override: {}", e.getMessage());
        }

        // Add flag to ignore route errors (prevents SUMO crash on invalid routes)
        cmd.add("--ignore-route-errors=true");

        cmd.add("--step-length");
        cmd.add(Double.toString(config.getStepLengthSeconds()));
        log.debug("Built SUMO command: {}", cmd);
        return cmd;
    }

    private static String quoteIfNeeded(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed;
        }
        if (trimmed.contains(" ") || trimmed.contains("\t")) {
            return "\"" + trimmed + "\"";
        }
        return trimmed;
    }

    private static String normalizePathForCmd(String path) {
        if (path == null) {
            return null;
        }
        String os = System.getProperty("os.name").toLowerCase();
        if (!os.contains("win")) {
            return path;
        }
        if (!path.contains(" ")) {
            return path;
        }
        try {
            java.lang.Process process = new ProcessBuilder(
                "cmd",
                "/c",
                "for %I in (\"" + path + "\") do @echo %~sI"
            ).redirectErrorStream(true).start();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(process.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line != null && !line.trim().isEmpty()) {
                    return line.trim();
                }
            }
        } catch (Exception e) {
            log.debug("Failed to resolve short path for {}", path, e);
        }
        log.warn("Windows path contains spaces and no short path is available: {}", path);
        return path;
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
                log.info("SimulationController stopped");
            }
        } catch (Throwable t) {
            log.warn("Failed to shut down SimulationController properlly", t);
        }
    }
}
