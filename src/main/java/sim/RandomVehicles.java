package sim;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import javax.xml.parsers.DocumentBuilderFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import sim.config.NetXmlCache;
import sim.core.SimulationController;
import sim.manager.RouteManager;
import sim.manager.VehicleManager;

public class RandomVehicles {
    private static final Logger log = LoggerFactory.getLogger(RandomVehicles.class);
    private static final int XML_BUFFER_SIZE = 1024 * 1024;
    private static final String[] RANDOM_COLORS = {
            "0,0,1", // Blue
            "1,0,0", // Red
            "0,1,0", // Green
            "1,1,0", // Yellow
            "1,0.5,0" // Orange
    };
    // Number of random vehicles to create
    private static int vehicleCount = 0;

    // Amount of vehicles that have been spawned
    private static int vehicleAmount = 0;

    // Cache for route ids found in routes.rou.xml
    private static List<String> routeIds = new ArrayList<>();
    private static final Map<String, String> routeIdToEdges = new HashMap<>();
    private static boolean baseRoutesCompatible = true;
    private static java.util.Set<String> netEdgeIds = null;
    // Generated routes when base routes are missing/incompatible
    private static final List<String> generatedRouteIds = new ArrayList<>();
    private static String generatedRoutesXml = null;

    private static Map<String, Map<String, String>> vehicleTypeAttributes = new HashMap<>();
    // Edge -> allowed vehicle classes (union of lane permissions). If empty, assume
    // all permitted.
    private static Map<String, java.util.Set<String>> edgeAllowedClasses = new HashMap<>();
    private static final java.util.Set<String> permittedClasses = new java.util.HashSet<>(java.util.Arrays.asList(
            "passenger", "private", "taxi", "bus", "truck", "emergency"));

    /**
     * Loads all route IDs from the selected routes.rou.xml file and caches them.
     * Also validates compatibility with the selected net when available.
     *
     * @param cfg active simulation configuration
     */
    private static synchronized void loadRouteIds(sim.config.SimConfig cfg) {
        if (!routeIds.isEmpty()) {
            return;
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            // Basedirectory from the active .sumocfg
            String baseDir = getBaseDirFromConfig(cfg);
            log.info("[RV] Base dir for routes: {} (cfg={})", baseDir, cfg != null ? cfg.getSumoConfigFile() : "null");
            String routesPath = baseDir + "/routes.rou.xml";
            try (InputStream in = new BufferedInputStream(new FileInputStream(routesPath), XML_BUFFER_SIZE)) {
                var doc = builder.parse(in);

                // Load Edge-IDs from the .net.xml file associated with the .sumocfg and filter
                // incompatible routes
                ensureNetEdgesLoaded(cfg);
                if (netEdgeIds != null) {
                    log.info("[RV] Loaded {} net edges from selected net-file", netEdgeIds.size());
                } else {
                    log.warn("[RV] Net edges could not be loaded; skipping route compatibility filtering");
                }

                NodeList routes = doc.getElementsByTagName("route");
                for (int i = 0; i < routes.getLength(); i++) {
                    Element r = (Element) routes.item(i);
                    String id = r.getAttribute("id");
                    String edgesAttr = r.getAttribute("edges");
                    if (id == null || id.isEmpty() || edgesAttr == null || edgesAttr.isEmpty())
                        continue;
                    boolean allKnown = true;
                    for (String e : edgesAttr.split("\\s+")) {
                        if (netEdgeIds != null && !netEdgeIds.contains(e)) {
                            allKnown = false;
                            break;
                        }
                    }
                    if (allKnown) {
                        routeIds.add(id);
                        routeIdToEdges.put(id, edgesAttr);
                    } else {
                        baseRoutesCompatible = false; // at least one route does not match
                    }
                }
                if (!routeIds.isEmpty()) {
                    log.info("Loaded {} compatible route ids from routes.rou.xml", routeIds.size());
                } else {
                    log.warn(
                            "No compatible routes found for selected net; initial generation will create empty routes file.");
                    baseRoutesCompatible = false;
                }
            }
        } catch (Exception e) {
            log.error("Failed to load route ids from routes.rou.xml", e);
            baseRoutesCompatible = false;
        }
    }

    /**
     * Loads vehicle type attributes (including color/vClass) into a cache.
     *
     * @param cfg active simulation configuration
     */
    private static synchronized void loadVehicleTypeAttributes(sim.config.SimConfig cfg) {
        if (!vehicleTypeAttributes.isEmpty())
            return;
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            String baseDir = getBaseDirFromConfig(cfg);
            String typesPath = baseDir + "/vehicleTypes.add.xml";
            try (InputStream in = new BufferedInputStream(new FileInputStream(typesPath), XML_BUFFER_SIZE)) {
                var doc = builder.parse(in);
                NodeList vTypes = doc.getElementsByTagName("vType");
                for (int i = 0; i < vTypes.getLength(); i++) {
                    Element vType = (Element) vTypes.item(i);
                    String id = vType.getAttribute("id");
                    Map<String, String> attrs = new HashMap<>();
                    NamedNodeMap attrMap = vType.getAttributes();
                    for (int j = 0; j < attrMap.getLength(); j++) {
                        Node attr = attrMap.item(j);
                        attrs.put(attr.getNodeName(), attr.getNodeValue());
                    }
                    vehicleTypeAttributes.put(id, attrs);
                }
            }
        } catch (Exception e) {
            log.error("Failed to load vehicle type attributes", e);
        }
    }

    /**
     * Loads lane permission data and builds edge-to-allowed-class mapping.
     *
     * @param cfg active simulation configuration
     */
    private static synchronized void ensureNetPermissionsLoaded(sim.config.SimConfig cfg) {
        if (!edgeAllowedClasses.isEmpty())
            return;
        try {
            edgeAllowedClasses.putAll(NetXmlCache.getEdgePermissionsForConfig(cfg, permittedClasses));
        } catch (Exception e) {
            // On failure, keep map empty (treated as permissive later)
        }
    }

    /**
     * Preloads route-related data (routes, vehicle types, permissions) so that
     * later vehicle generation starts faster. Safe to call from a background
     * thread.
     */
    public static synchronized void preloadRouteData(sim.config.SimConfig cfg) {
        if (cfg == null)
            return;
        loadVehicleTypeAttributes(cfg);
        ensureNetPermissionsLoaded(cfg);
        loadRouteIds(cfg);
    }

    /**
     * Resolves SUMO vClass for a given vehicle type ID.
     *
     * @param typeId vehicle type ID
     * @return vClass value or "passenger" as fallback
     */
    private static String getVClassForType(String typeId) {
        Map<String, String> attrs = vehicleTypeAttributes.get(typeId);
        if (attrs != null) {
            String v = attrs.get("vClass");
            if (v != null && !v.isEmpty())
                return v;
        }
        // Default fallback
        return "passenger";
    }

    /**
     * Checks whether a route is compatible with a given vClass.
     *
     * @param routeId route ID
     * @param vClass  vehicle class
     * @return true if all edges allow the class
     */
    private static boolean isRouteCompatibleForVClass(String routeId, String vClass) {
        String edgesAttr = routeIdToEdges.get(routeId);
        if (edgesAttr == null || edgesAttr.isEmpty())
            return false;
        String[] edges = edgesAttr.split("\\s+");
        for (String e : edges) {
            java.util.Set<String> allowed = edgeAllowedClasses.get(e);
            if (allowed == null || allowed.isEmpty()) {
                // unknown -> assume allowed
                continue;
            }
            if (!allowed.contains(vClass)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Writes the final routes file with generated routes and vehicles.
     * If base routes are compatible, vehicles are appended to routes.rou.xml.
     *
     * @param rRoutes   generated {@code <route>} entries (may be empty)
     * @param rVehicles generated {@code <vehicle>} entries
     * @param cfg       active simulation configuration
     */
    public static void wrapFinalFile(String rRoutes, String rVehicles, sim.config.SimConfig cfg) {
        try {
            String baseDir = getBaseDirFromConfig(cfg);
            var path = java.nio.file.Paths.get(baseDir + "/routes.rou.gen.xml");
            java.nio.file.Path parent = path.getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
            log.info("[RV] Writing generated routes to: {} (baseRoutesCompatible={})", path.toString(),
                    baseRoutesCompatible);
            String content;
            if (baseRoutesCompatible) {
                // read base routes (with <route id="rX"...>) from routes.rou.xml and append
                // vehicles
                var basePath = java.nio.file.Paths.get(baseDir + "/routes.rou.xml");
                String base = java.nio.file.Files.readString(basePath);
                // If we have generated routes, merge them into the base before appending
                // vehicles
                String extraRoutes = (rRoutes != null && !rRoutes.isEmpty()) ? (rRoutes + "\n") : "";
                content = base.replace("</routes>", extraRoutes + rVehicles + "\n</routes>\n");
            } else {
                // standalone minimal routes file (include generated <route> definitions if
                // provided)
                StringBuilder sb = new StringBuilder();
                sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
                sb.append("<routes xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ");
                sb.append("xsi:noNamespaceSchemaLocation=\"http://sumo.dlr.de/xsd/routes_file.xsd\">\n");
                if (rRoutes != null && !rRoutes.isEmpty()) {
                    sb.append(rRoutes);
                }
                sb.append(rVehicles);
                sb.append("</routes>\n");
                content = sb.toString();
            }
            java.nio.file.Files.write(path, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            boolean exists = java.nio.file.Files.exists(path);
            log.info("[RV] routes.rou.gen.xml write {}", exists ? "SUCCESS" : "FAILED");
        } catch (Exception e) {
            log.error("Failed to write generated routes file", e);
        }

    }

    /**
     * Resolves the base directory from the configured .sumocfg path.
     *
     * @param cfg active simulation configuration
     * @return base directory path
     */
    private static String getBaseDirFromConfig(sim.config.SimConfig cfg) {
        // Basisverzeichnis aus cfg.getSumoConfigFile() ableiten
        String sumoConfigPath = (cfg != null) ? cfg.getSumoConfigFile() : null;
        if (sumoConfigPath == null || sumoConfigPath.isEmpty()) {
            return sim.util.ResourceExtractor.getBaseDir().resolve("SumoConfig").toString();
        }
        java.io.File cfgFile = new java.io.File(sumoConfigPath);
        String parent = cfgFile.getParent();
        if (parent != null && !parent.isEmpty()) {
            return parent;
        }
        return sim.util.ResourceExtractor.getBaseDir().resolve("SumoConfig").toString();
    }

    /**
     * Generates a random number of vehicles (10–30) for the given config.
     *
     * @param config active simulation configuration
     */
    public static void randomVehicles(sim.config.SimConfig config) {
        randomVehicles(-1, config);
    }

    /**
     * Generates a fixed or random number of vehicles and writes routes.rou.gen.xml.
     *
     * @param vehicleCount number of vehicles to create (-1 = random)
     * @param config       active simulation configuration
     */
    public static void randomVehicles(int vehicleCount, sim.config.SimConfig config) {
        long initStartNanos = System.nanoTime();
        if (vehicleCount == -1) {
            RandomVehicles.vehicleCount = (int) (Math.random() * 20) + 10; // 10–30
        } else {
            RandomVehicles.vehicleCount = vehicleCount;
        }

        log.info("[RV] Generating {} initial vehicles for cfg: {}", RandomVehicles.vehicleCount,
                (config != null ? config.getSumoConfigFile() : "null"));

        // reset compatibility on new run
        baseRoutesCompatible = true;
        routeIds.clear();
        generatedRouteIds.clear();
        generatedRoutesXml = null;
        // load route ids once (based on selected config and current net)
        loadRouteIds(config);
        if (routeIds.isEmpty()) {
            // Try to generate routes directly from the selected net.xml (from the chosen
            // .sumocfg)
            int desired = Math.max(1, RandomVehicles.vehicleCount); // align routes count with requested initial
                                                                    // vehicles
            log.warn("No usable base routes found; generating {} routes from net graph.", desired);
            try {
                generateRoutesFromNet(config, desired);
            } catch (Exception e) {
                log.error("Route generation from net failed", e);
            }
            if (generatedRouteIds.isEmpty()) {
                log.error("Failed to generate routes; writing empty routes file as fallback.");
                wrapFinalFile("", "", config);
                return;
            }
            // Use generated route ids for vehicle assignment and write standalone file
            routeIds.addAll(generatedRouteIds);
            baseRoutesCompatible = false;
        } else {
            // Base routes exist; ensure we have at least as many routes as vehicles
            int need = Math.max(0, RandomVehicles.vehicleCount - routeIds.size());
            if (need > 0) {
                log.info("Base has {} routes; generating additional {} to match {} vehicles.", routeIds.size(), need,
                        RandomVehicles.vehicleCount);
                try {
                    generateRoutesFromNet(config, need);
                    if (!generatedRouteIds.isEmpty()) {
                        // augment available route ids
                        routeIds.addAll(generatedRouteIds);
                    }
                } catch (Exception e) {
                    log.error("Additional route generation failed", e);
                }
            }
        }

        // Load the vehicle type attributes (including color from vehicleTypes.add.xml)
        loadVehicleTypeAttributes(config);
        ensureNetPermissionsLoaded(config);

        // Random depart times between 0 und 99
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }
        Arrays.sort(departTime);

        StringBuilder vehicles = new StringBuilder();
        String[] routeIdArray = routeIds.toArray(new String[0]);
        String[] typeByIndex = new String[RandomVehicles.vehicleCount];
        String[] routeByIndex = new String[RandomVehicles.vehicleCount];
        String[] colorByIndex = new String[RandomVehicles.vehicleCount];

        int threads = Math.max(1, Runtime.getRuntime().availableProcessors());
        ExecutorService executor = Executors.newFixedThreadPool(threads, r -> {
            Thread t = new Thread(r, "rv-route-worker");
            t.setDaemon(true);
            return t;
        });
        List<Future<?>> futures = new ArrayList<>(RandomVehicles.vehicleCount);

        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                String typeId = pickRandomType(config);
                String vClass = getVClassForType(typeId);
                String routeId = pickCompatibleRouteId(routeIdArray, vClass, ThreadLocalRandom.current());
                if (routeId == null || routeId.isEmpty()) {
                    return;
                }
                String colorAttr = RANDOM_COLORS[ThreadLocalRandom.current().nextInt(RANDOM_COLORS.length)];
                typeByIndex[idx] = typeId;
                routeByIndex[idx] = routeId;
                colorByIndex[idx] = colorAttr;
            }));
        }

        for (int i = 0; i < futures.size(); i++) {
            try {
                futures.get(i).get();
            } catch (Exception e) {
                log.warn("[RV] Route task failed for index {}", i, e);
            }
        }
        executor.shutdown();
        try {
            executor.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        int created = 0;
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            String typeId = typeByIndex[i];
            String routeId = routeByIndex[i];
            if (typeId == null || routeId == null || routeId.isEmpty()) {
                continue;
            }

            // Attribute from vType (for comment + color)
            Map<String, String> attrs = vehicleTypeAttributes.get(typeId);

            // Optional: add atributes as comment (for Debugging)
            if (attrs != null) {
                vehicles.append("    <!-- vType: ");
                for (Map.Entry<String, String> entry : attrs.entrySet()) {
                    vehicles.append(entry.getKey())
                            .append("=")
                            .append(entry.getValue())
                            .append(" ");
                }
                vehicles.append("-->\n");
            }

            String colorAttr = colorByIndex[i];

            vehicles.append("    <vehicle id=\"")
                    .append(typeId)
                    .append("_")
                    .append(vehicleAmount++)
                    .append("\" route=\"")
                    .append(routeId)
                    .append("\" type=\"")
                    .append(typeId)
                    .append("\" depart=\"")
                    .append(departTime[i])
                    .append("\"");

            if (colorAttr != null && !colorAttr.isEmpty()) {
                vehicles.append(" color=\"")
                        .append(colorAttr)
                        .append("\"");
            }

            vehicles.append("/>\n");
            created++;
        }

        // For generated routes include them in the file, for compatible base routes
        // only vehicles are appended
        String routesXmlOut = generatedRoutesXml; // pass generated routes if present; wrapFinalFile will merge
                                                  // appropriately
        wrapFinalFile(routesXmlOut, vehicles.toString(), config);

        long totalNanos = System.nanoTime() - initStartNanos;
        double totalMs = totalNanos / 1_000_000.0;
        double avgMs = created > 0 ? totalMs / created : 0.0;
        log.info("[RV] Initial vehicles prepared in {} ms (avg {} ms/vehicle, created {}/{})",
                String.format(java.util.Locale.US, "%.2f", totalMs),
                String.format(java.util.Locale.US, "%.2f", avgMs),
                created,
                RandomVehicles.vehicleCount);
    }

    /**
     * Loads and caches edge IDs from the selected net file.
     *
     * @param cfg active simulation configuration
     */
    private static void ensureNetEdgesLoaded(sim.config.SimConfig cfg) {
        if (netEdgeIds != null)
            return;
        try {
            netEdgeIds = new java.util.HashSet<>(NetXmlCache.getEdgeIdsForConfig(cfg));
        } catch (Exception e) {
            log.warn("Failed to load net edge IDs for the route validation", e);
            netEdgeIds = null;
        }
    }

    /**
     * Creates a new vehicle at runtime.
     *
     * @param controller     SimulationController for accessing SimTime
     * @param vehicleManager VehicleManager that creates the vehicle in SUMO
     * @param routeId        Route-ID (will come from GUI later)
     * @param index          Number (for unique ID)
     */
    public static void spawnLiveVehicle(SimulationController controller,
            VehicleManager vehicleManager,
            String routeId,
            int index) {
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1; // minimal in the future

        String typeId = "car"; // or randomTypeId();
        String vehId = typeId + "_" + vehicleAmount++;

        // Choose an existing, compatible route (instead of hardcoded "r0")
        String initialRouteId = pickCompatibleRouteId(typeId);
        if (initialRouteId == null) {
            log.warn("No compatible route available for Live-Spawning (type={})", typeId);
            return;
        }
        vehicleManager.addLiveVehicle(vehId, initialRouteId, typeId, depart);
    }

    /**
     * Spawns a live vehicle and assigns a dynamic route between two edges.
     *
     * @param controller simulation controller
     * @param fromEdge   start edge
     * @param toEdge     destination edge
     * @param index      unique index for IDs
     * @param typeId     vehicle type ID
     * @param color      optional color override
     */
    public static void spawnLiveVehicleWithRouting(SimulationController controller,
            String fromEdge,
            String toEdge,
            int index,
            String typeId,
            org.eclipse.sumo.libtraci.TraCIColor color) {

        VehicleManager vehicleManager = controller.getVehicleManager();
        RouteManager routeManager = controller.getRouteManager();

        // Prüfe, ob eine Route zwischen fromEdge und toEdge existiert
        boolean routeExists = false;
        try {
            routeExists = routeManager.routeExists(fromEdge, toEdge, typeId);
        } catch (Exception e) {
            log.error("Error trying to generate the routes {}: {}", typeId, e.getMessage(), e);
        }
        if (!routeExists) {
            log.warn("No valid path between {} and {} for vehicle type {}. Vehicle will not be created.", fromEdge,
                    toEdge, typeId);
            return;
        }

        String vehId = typeId + "_" + vehicleAmount++;
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1;

        // For the initial creation, SUMO needs an existing route-ID.
        // Choose a compatible existing route instead of the placeholder "r0".
        String initialRouteId = pickCompatibleRouteId(typeId);
        if (initialRouteId == null) {
            log.warn("No compatible route available for Live-Spawning (type={})", typeId);
            return;
        }
        vehicleManager.addLiveVehicle(vehId, initialRouteId, typeId, depart);

        try {
            boolean ok = routeManager.assignRouteToVehicle(vehId, fromEdge, toEdge, typeId);
            if (!ok) {
                log.warn("No route assigned for {} from {} to {}. Vehicle will be removed to prevent simulation crash.",
                        vehId, fromEdge, toEdge);
                vehicleManager.removeVehicle(vehId);
                return;
            }
        } catch (Exception e) {
            log.error("Failed to assign route for {}: {}. Vehicle will be removed to prevent simulation crash.", vehId,
                    e.getMessage(), e);
            vehicleManager.removeVehicle(vehId);
            return;
        }

        // Setting the color
        if (color != null) {
            vehicleManager.setVehicleColor(vehId, color.getR() / 255.0, color.getG() / 255.0, color.getB() / 255.0,
                    1.0);
        } else {
            // Farbwerte aus vehicleTypeAttributes lesen, falls vorhanden
            double r = 1.0, g = 1.0, b = 0.0; // Default: car = gelb
            Map<String, String> attrs = vehicleTypeAttributes.get(typeId);
            if (attrs != null && attrs.containsKey("color")) {
                String[] colorParts = attrs.get("color").split(",");
                try {
                    if (colorParts.length == 3) {
                        r = Double.parseDouble(colorParts[0]);
                        g = Double.parseDouble(colorParts[1]);
                        b = Double.parseDouble(colorParts[2]);
                    }
                } catch (Exception e) {
                    // Fallback
                }
            }
            vehicleManager.setVehicleColor(vehId, r, g, b, 1.0);
        }

    }

    /**
     * Chooses a compatible route-ID for the given vehicle type.
     * Considers vClass and Lane-Permissions of the currently selected network.
     *
     * @param typeId Vehicle type (e.g. "car", "bus")
     * @return an existing route-ID or null if none found
     */
    private static String pickCompatibleRouteId(String typeId) {
        try {
            sim.config.SimConfig cfg = gui.SimulationGUI.getConfig();
            // ensure that Lane-Permissions and Vehicle-Type-Attributes are loaded
            loadVehicleTypeAttributes(cfg);
            ensureNetPermissionsLoaded(cfg);

            // ensure that known Route-IDs are loaded
            loadRouteIds(cfg);
            if (routeIds.isEmpty() && !generatedRouteIds.isEmpty()) {
                routeIds.addAll(generatedRouteIds);
            }
            if (routeIds.isEmpty())
                return null;

            String vClass = getVClassForType(typeId);
            int startIdx = new java.util.Random().nextInt(routeIds.size());
            for (int k = 0; k < routeIds.size(); k++) {
                String candidate = routeIds.get((startIdx + k) % routeIds.size());
                if (isRouteCompatibleForVClass(candidate, vClass)) {
                    return candidate;
                }
            }
            // Fallback: take any route, if no explicitly compatible one was found
            return routeIds.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Picks a compatible route ID from an array using vClass filtering.
     *
     * @param routeIdArray list of route IDs
     * @param vClass       vehicle class
     * @param rnd          random source
     * @return compatible route ID or a fallback
     */
    private static String pickCompatibleRouteId(String[] routeIdArray,
            String vClass,
            ThreadLocalRandom rnd) {
        if (routeIdArray == null || routeIdArray.length == 0)
            return null;
        int startIdx = rnd.nextInt(routeIdArray.length);
        for (int k = 0; k < routeIdArray.length; k++) {
            String candidate = routeIdArray[(startIdx + k) % routeIdArray.length];
            if (isRouteCompatibleForVClass(candidate, vClass)) {
                return candidate;
            }
        }
        return routeIdArray[startIdx];
    }

    /**
     * Chooses a random vehicle type based on the probabilities from
     * {@link sim.config.SimConfig}.
     *
     * @param config simulation configuration that defines type probabilities
     * @return one of "car", "bus", "truck", "taxi" or "emergency"
     */
    public static String pickRandomType(sim.config.SimConfig config) {
        double r = Math.random();
        if (r < config.getProbCar())
            return "car";
        if (r < config.getProbCar() + config.getProbBus())
            return "bus";
        if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck())
            return "truck";
        if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck() + config.getProbTaxi()) {
            return "taxi";
        }
        return "emergency";
    }

    /**
     * Generates random routes from the net.xml connectivity graph.
     *
     * @param cfg          active simulation configuration
     * @param desiredCount number of routes to create
     * @throws Exception if config or net parsing fails
     */
    private static void generateRoutesFromNet(sim.config.SimConfig cfg, int desiredCount) throws Exception {
        // Resolve net.xml from selected .sumocfg
        String cfgPath = cfg != null ? cfg.getSumoConfigFile() : null;
        if (cfgPath == null || cfgPath.isEmpty()) {
            throw new exceptdif.Exceptions.MissingSumoConfigFileException();
        }
        java.io.File cfgFile = new java.io.File(cfgPath);
        String baseDir = (cfgFile.getParent() != null) ? cfgFile.getParent() : ".";

        var dbf = DocumentBuilderFactory.newInstance();
        var db = dbf.newDocumentBuilder();
        var cfgDoc = db.parse(new java.io.File(cfgPath));
        var inputNodes = cfgDoc.getElementsByTagName("input");
        if (inputNodes.getLength() == 0)
            throw new exceptdif.Exceptions.InvalidSumoConfigException("sumocfg has no <input>");
        var input = (Element) inputNodes.item(0);
        var netFileNodes = input.getElementsByTagName("net-file");
        if (netFileNodes.getLength() == 0)
            throw new exceptdif.Exceptions.InvalidSumoConfigException("sumocfg has no <net-file>");
        String netFileName = ((Element) netFileNodes.item(0)).getAttribute("value");
        if (netFileName == null || netFileName.isEmpty())
            throw new exceptdif.Exceptions.InvalidSumoConfigException("<net-file> without value");
        String netPath = baseDir + java.io.File.separator + netFileName;

        // Parse net.xml and build adjacency from explicit <connection from= to=>
        // entries
        var netDoc = db.parse(new java.io.File(netPath));
        NodeList edgeList = netDoc.getElementsByTagName("edge");
        java.util.Set<String> validEdges = new java.util.HashSet<>();
        for (int i = 0; i < edgeList.getLength(); i++) {
            Element edge = (Element) edgeList.item(i);
            String idAttr = edge.getAttribute("id");
            String func = edge.getAttribute("function");
            if (idAttr == null || idAttr.isEmpty())
                continue;
            if (idAttr.startsWith(":"))
                continue; // internal
            if (func != null && !func.isEmpty() && func.equals("internal"))
                continue;
            validEdges.add(idAttr);
        }

        java.util.Map<String, java.util.Set<String>> adjacencySet = new java.util.HashMap<>();
        NodeList connList = netDoc.getElementsByTagName("connection");
        java.util.Set<String> permitted = new java.util.HashSet<>(java.util.Arrays.asList(
                "passenger", "private", "taxi", "bus", "truck", "emergency"));
        for (int i = 0; i < connList.getLength(); i++) {
            Element c = (Element) connList.item(i);
            String fromE = c.getAttribute("from");
            String toE = c.getAttribute("to");
            if (fromE == null || toE == null || fromE.isEmpty() || toE.isEmpty())
                continue;
            if (!validEdges.contains(fromE) || !validEdges.contains(toE))
                continue;
            String allow = c.getAttribute("allow");
            String disallow = c.getAttribute("disallow");
            boolean ok = true;
            if (allow != null && !allow.isEmpty()) {
                ok = false;
                for (String a : allow.split("\\s+")) {
                    if (permitted.contains(a)) {
                        ok = true;
                        break;
                    }
                }
            } else if (disallow != null && !disallow.isEmpty()) {
                for (String d : disallow.split("\\s+")) {
                    if (permitted.contains(d)) {
                        ok = false;
                        break;
                    }
                }
            }
            if (!ok)
                continue;
            adjacencySet.computeIfAbsent(fromE, k -> new java.util.HashSet<>()).add(toE);
        }

        // Convert to list adjacency for faster random access
        java.util.Map<String, java.util.List<String>> adjacency = new java.util.HashMap<>();
        java.util.List<String> candidateStarts = new ArrayList<>();
        for (Map.Entry<String, java.util.Set<String>> e : adjacencySet.entrySet()) {
            java.util.List<String> nexts = new ArrayList<>(e.getValue());
            if (!nexts.isEmpty()) {
                adjacency.put(e.getKey(), nexts);
                candidateStarts.add(e.getKey());
            }
        }
        if (candidateStarts.isEmpty())
            throw exceptdif.Exceptions.NoStartEdgesException.noConnectedEdges();
        if (candidateStarts.isEmpty())
            throw exceptdif.Exceptions.NoStartEdgesException.noNonDeadendEdges();

        // Random walks to generate routes
        java.util.Random rnd = new java.util.Random();
        int minLen = 5;
        int maxLen = 25;
        java.util.Set<String> seenRoutes = new java.util.HashSet<>();
        StringBuilder routesXmlBuilder = new StringBuilder();
        int attempts = 0;
        int maxAttempts = desiredCount * 10; // avoid infinite loops
        int created = 0;

        while (created < desiredCount && attempts < maxAttempts) {
            attempts++;
            String start = candidateStarts.get(rnd.nextInt(candidateStarts.size()));
            java.util.List<String> seq = new ArrayList<>();
            seq.add(start);
            int targetLen = minLen + rnd.nextInt(Math.max(1, maxLen - minLen + 1));
            String current = start;
            for (int step = 1; step < targetLen; step++) {
                java.util.List<String> nexts = adjacency.getOrDefault(current, java.util.Collections.emptyList());
                if (nexts.isEmpty())
                    break;
                String nxt = nexts.get(rnd.nextInt(nexts.size()));
                seq.add(nxt);
                current = nxt;
            }
            if (seq.size() < minLen)
                continue;
            String edgesAttr = String.join(" ", seq);
            if (seenRoutes.add(edgesAttr)) {
                String rid = "gen_r" + created;
                routesXmlBuilder.append("    <route id=\"")
                        .append(rid)
                        .append("\" edges=\"")
                        .append(edgesAttr)
                        .append("\"/>\n");
                generatedRouteIds.add(rid);
                routeIdToEdges.put(rid, edgesAttr);
                created++;
            }
        }

        if (generatedRouteIds.isEmpty()) {
            log.warn("Generated 0 routes from net (attempts={})", attempts);
        } else {
            generatedRoutesXml = routesXmlBuilder.toString();
            log.info("Generated {} routes from net for {}", generatedRouteIds.size(), cfg.getSumoConfigFile());
        }
    }
}