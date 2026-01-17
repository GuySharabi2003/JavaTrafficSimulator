package sim;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.xml.parsers.DocumentBuilderFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import sim.core.SimulationController;
import sim.manager.RouteManager;
import sim.manager.VehicleManager;

public class RandomVehicles {
    private static final Logger log = LoggerFactory.getLogger(RandomVehicles.class);
    // Global unique sequence for live vehicle IDs to avoid collisions across threads
    private static final java.util.concurrent.atomic.AtomicLong LIVE_SEQ =
            new java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis());


    // Number of random vehicles to create
    private static int vehicleCount = 0;

    //Amount of vehicles that have been spawned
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
    // Edge -> allowed vehicle classes (union of lane permissions). If empty, assume all permitted.
    private static Map<String, java.util.Set<String>> edgeAllowedClasses = new HashMap<>();
    private static final java.util.Set<String> permittedClasses = new java.util.HashSet<>(java.util.Arrays.asList(
        "passenger", "private", "taxi", "bus", "truck", "emergency"
    ));

    // Load all route ids from <baseDir>/routes.rou.xml
    private static void loadRouteIds(sim.config.SimConfig cfg) {
        if (!routeIds.isEmpty()) {
            return;
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            // Basisverzeichnis aus der aktuell verwendeten .sumocfg ableiten
            String baseDir = getBaseDirFromConfig(cfg);
            log.info("[RV] Base dir for routes: {} (cfg={})", baseDir, cfg != null ? cfg.getSumoConfigFile() : "null");
            var doc = builder.parse(baseDir + "/routes.rou.xml");

            // Lade Edge-IDs aus dem zum .sumocfg gehörigen .net.xml und filtere inkompatible Routen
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
                if (id == null || id.isEmpty() || edgesAttr == null || edgesAttr.isEmpty()) continue;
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
                    baseRoutesCompatible = false; // mindestens eine Route passt nicht
                }
            }
            if (!routeIds.isEmpty()) {
                log.info("Loaded {} compatible route ids from routes.rou.xml", routeIds.size());
            } else {
                log.warn("No compatible routes found for selected net; initial generation will create empty routes file.");
                baseRoutesCompatible = false;
            }
        } catch (Exception e) {
            log.error("Failed to load route ids from routes.rou.xml", e);
            baseRoutesCompatible = false;
        }
    }

    private static void loadVehicleTypeAttributes(sim.config.SimConfig cfg) {
        if (!vehicleTypeAttributes.isEmpty()) return;
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            String baseDir = getBaseDirFromConfig(cfg);
            var doc = builder.parse(baseDir + "/vehicleTypes.add.xml");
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
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // Build edgeAllowedClasses map from the active net's lanes
    private static void ensureNetPermissionsLoaded(sim.config.SimConfig cfg) {
        if (!edgeAllowedClasses.isEmpty()) return;
        try {
            String cfgPath = cfg != null ? cfg.getSumoConfigFile() : null;
            if (cfgPath == null || cfgPath.isEmpty()) return;
            int idx = cfgPath.lastIndexOf('/');
            String baseDir = idx > 0 ? cfgPath.substring(0, idx) : ".";

            // parse .sumocfg to get net-file
            var dbf = DocumentBuilderFactory.newInstance();
            var db = dbf.newDocumentBuilder();
            var cfgDoc = db.parse(new java.io.File(cfgPath));
            var inputNodes = cfgDoc.getElementsByTagName("input");
            if (inputNodes.getLength() == 0) return;
            var input = (Element) inputNodes.item(0);
            var netFileNodes = input.getElementsByTagName("net-file");
            if (netFileNodes.getLength() == 0) return;
            String netFileName = ((Element) netFileNodes.item(0)).getAttribute("value");
            if (netFileName == null || netFileName.isEmpty()) return;
            String netPath = baseDir + "/" + netFileName;

            var netDoc = db.parse(new java.io.File(netPath));
            NodeList edgeList = netDoc.getElementsByTagName("edge");
            for (int i = 0; i < edgeList.getLength(); i++) {
                Element edge = (Element) edgeList.item(i);
                String idAttr = edge.getAttribute("id");
                String func = edge.getAttribute("function");
                if (idAttr == null || idAttr.isEmpty()) continue;
                if (idAttr.startsWith(":")) continue; // internal edges
                if (func != null && !func.isEmpty() && func.equals("internal")) continue;

                java.util.Set<String> allowed = new java.util.HashSet<>();
                NodeList lanes = edge.getElementsByTagName("lane");
                boolean hasExplicit = false;
                for (int j = 0; j < lanes.getLength(); j++) {
                    Element lane = (Element) lanes.item(j);
                    String allow = lane.getAttribute("allow");
                    String disallow = lane.getAttribute("disallow");
                    if (allow != null && !allow.isEmpty()) {
                        hasExplicit = true;
                        for (String a : allow.split("\\s+")) {
                            if (permittedClasses.contains(a)) allowed.add(a);
                        }
                    } else if (disallow != null && !disallow.isEmpty()) {
                        hasExplicit = true;
                        java.util.Set<String> laneAllowed = new java.util.HashSet<>(permittedClasses);
                        for (String d : disallow.split("\\s+")) {
                            laneAllowed.remove(d);
                        }
                        allowed.addAll(laneAllowed);
                    }
                }
                if (!hasExplicit) {
                    // No lane-level rules: assume all permitted classes allowed
                    allowed.addAll(permittedClasses);
                }
                edgeAllowedClasses.put(idAttr, allowed);
            }
        } catch (Exception e) {
            // On failure, keep map empty (treated as permissive later)
        }
    }

    private static String getVClassForType(String typeId) {
        Map<String, String> attrs = vehicleTypeAttributes.get(typeId);
        if (attrs != null) {
            String v = attrs.get("vClass");
            if (v != null && !v.isEmpty()) return v;
        }
        // Default fallback
        return "passenger";
    }

    private static boolean isRouteCompatibleForVClass(String routeId, String vClass) {
        String edgesAttr = routeIdToEdges.get(routeId);
        if (edgesAttr == null || edgesAttr.isEmpty()) return false;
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

    // Build final routes file
    // - If baseRoutesCompatible: append vehicles to existing routes.rou.xml
    // - Otherwise: write standalone file containing generated <route> entries and vehicles
    public static void wrapFinalFile(String rRoutes, String rVehicles, sim.config.SimConfig cfg) {
        try {
            String baseDir = getBaseDirFromConfig(cfg);
            var path = java.nio.file.Paths.get(baseDir + "/routes.rou.gen.xml");
            java.nio.file.Path parent = path.getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
            log.info("[RV] Writing generated routes to: {} (baseRoutesCompatible={})", path.toString(), baseRoutesCompatible);
            String content;
            if (baseRoutesCompatible) {
                // read base routes (with <route id="rX"...>) from routes.rou.xml and append vehicles
                var basePath = java.nio.file.Paths.get(baseDir + "/routes.rou.xml");
                String base = java.nio.file.Files.readString(basePath);
                // If we have generated routes, merge them into the base before appending vehicles
                String extraRoutes = (rRoutes != null && !rRoutes.isEmpty()) ? (rRoutes + "\n") : "";
                content = base.replace("</routes>", extraRoutes + rVehicles + "\n</routes>\n");
            } else {
                // standalone minimal routes file (include generated <route> definitions if provided)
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

    private static String getBaseDirFromConfig(sim.config.SimConfig cfg) {
        // Basisverzeichnis aus cfg.getSumoConfigFile() ableiten
        String sumoConfigPath = (cfg != null) ? cfg.getSumoConfigFile() : null;
        if (sumoConfigPath == null || sumoConfigPath.isEmpty()) {
            return "SumoConfig";
        }
        int idx = sumoConfigPath.lastIndexOf('/');
        return (idx > 0) ? sumoConfigPath.substring(0, idx) : "SumoConfig";
    }

    // Generate a random number of vehicles (10–30)
    public static void randomVehicles(sim.config.SimConfig config) {
        randomVehicles(-1, config);
    }

    // Generate a fixed or random number of vehicles
    public static void randomVehicles(int vehicleCount, sim.config.SimConfig config) {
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
            // Try to generate routes directly from the selected net.xml (from the chosen .sumocfg)
            int desired = Math.max(1, RandomVehicles.vehicleCount); // align routes count with requested initial vehicles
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
                log.info("Base has {} routes; generating additional {} to match {} vehicles.", routeIds.size(), need, RandomVehicles.vehicleCount);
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

        // Lade die Fahrzeugtypen-Attribute (inkl. color aus vehicleTypes.add.xml)
        loadVehicleTypeAttributes(config);
    ensureNetPermissionsLoaded(config);

        // Random depart times between 0 und 99
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }
        Arrays.sort(departTime);

        StringBuilder vehicles = new StringBuilder();
        Random rnd = new Random();


        // Restore simple vehicle generation loop (no static reachability check)
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            String typeId = pickRandomType(config);
            String vClass = getVClassForType(typeId);

            // try to pick a route compatible with the vehicle class
            String routeId = null;
            if (!routeIds.isEmpty()) {
                int startIdx = rnd.nextInt(routeIds.size());
                for (int k = 0; k < routeIds.size(); k++) {
                    String candidate = routeIds.get((startIdx + k) % routeIds.size());
                    if (isRouteCompatibleForVClass(candidate, vClass)) {
                        routeId = candidate;
                        break;
                    }
                }
                if (routeId == null) {
                    routeId = routeIds.get(startIdx);
                }
            } else {
                routeId = "r0";
            }

            // Attribute aus vType (für Kommentar + color)
            Map<String, String> attrs = vehicleTypeAttributes.get(typeId);

            // Optional: Attribute als Kommentar einfügen (für Debugging)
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

            // Random colors options (Blue, Red, Green, Yellow, Orange)
            String[] randomColors = {
                "0,0,1",      // Blue
                "1,0,0",      // Red
                "0,1,0",      // Green
                "1,1,0",      // Yellow
                "1,0.5,0"     // Orange
            };
            
            String colorAttr = randomColors[rnd.nextInt(randomColors.length)];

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
        }

        // For generated routes include them in the file, for compatible base routes only vehicles are appended
        String routesXmlOut = generatedRoutesXml; // pass generated routes if present; wrapFinalFile will merge appropriately
        wrapFinalFile(routesXmlOut, vehicles.toString(), config);
    }

    private static void ensureNetEdgesLoaded(sim.config.SimConfig cfg) {
        if (netEdgeIds != null) return;
        try {
            String cfgPath = cfg != null ? cfg.getSumoConfigFile() : null;
            if (cfgPath == null || cfgPath.isEmpty()) return;
            int idx = cfgPath.lastIndexOf('/');
            String baseDir = idx > 0 ? cfgPath.substring(0, idx) : ".";

            // parse .sumocfg to get net-file
            var dbf = DocumentBuilderFactory.newInstance();
            var db = dbf.newDocumentBuilder();
            var cfgDoc = db.parse(new java.io.File(cfgPath));
            var inputNodes = cfgDoc.getElementsByTagName("input");
            if (inputNodes.getLength() == 0) return;
            var input = (Element) inputNodes.item(0);
            var netFileNodes = input.getElementsByTagName("net-file");
            if (netFileNodes.getLength() == 0) return;
            String netFileName = ((Element) netFileNodes.item(0)).getAttribute("value");
            if (netFileName == null || netFileName.isEmpty()) return;
            String netPath = baseDir + "/" + netFileName;

            // parse .net.xml and collect edge ids
            var netDoc = db.parse(new java.io.File(netPath));
            NodeList edgeList = netDoc.getElementsByTagName("edge");
            java.util.HashSet<String> ids = new java.util.HashSet<>();
            for (int i = 0; i < edgeList.getLength(); i++) {
                Element edge = (Element) edgeList.item(i);
                String idAttr = edge.getAttribute("id");
                if (idAttr != null && !idAttr.isEmpty()) ids.add(idAttr);
            }
            netEdgeIds = ids;
        } catch (Exception ignore) {
            netEdgeIds = null;
        }
    }


    /**
     * Erzeugt zur Laufzeit ein neues Fahrzeug.
     *
     * @param controller   SimulationController für Zugriff auf SimTime
     * @param vehicleManager VehicleManager, der das Fahrzeug in SUMO anlegt
     * @param routeId      Route-ID (wird später aus GUI kommen)
     * @param index        Nummer (für eindeutige ID)
     */
    public static void spawnLiveVehicle(SimulationController controller,
                                        VehicleManager vehicleManager,
                                        String routeId,
                                        int index) {
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1;   // minimal in der Zukunft

        String typeId = "car";   // oder randomTypeId();
        String vehId = typeId + "_" + vehicleAmount++;

        // Wähle eine existierende, kompatible Route (statt hartkodiert "r0")
        String initialRouteId = pickCompatibleRouteId(typeId);
        if (initialRouteId == null) {
            log.warn("Keine kompatible Route verfügbar für Live-Spawning (type={})", typeId);
            return;
        }
        vehicleManager.addLiveVehicle(vehId, initialRouteId, typeId, depart);
    }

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
        } catch (Exception e) { //Deutsche Fehler !
            log.error("Fehler bei der Routenprüfung für {}: {}", typeId, e.getMessage(), e);
        }
        if (!routeExists) {
            log.warn("Kein gültiger Pfad zwischen {} und {} für Fahrzeugtyp {}. Fahrzeug wird nicht erzeugt.", fromEdge, toEdge, typeId);
            return;
        }

        String vehId = typeId + "_" + vehicleAmount++;
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1;

        // Für das initiale Anlegen braucht SUMO eine existierende Route-ID.
        // Wähle eine kompatible vorhandene Route statt des Platzhalters "r0".
        String initialRouteId = pickCompatibleRouteId(typeId);
        if (initialRouteId == null) {
            log.warn("Keine kompatible Route verfügbar für Live-Spawning (type={})", typeId);
            return;
        }
        vehicleManager.addLiveVehicle(vehId, initialRouteId, typeId, depart);

        try {
            boolean ok = routeManager.assignRouteToVehicle(vehId, fromEdge, toEdge, typeId);
            if (!ok) {
                log.warn("No route assigned for {} from {} to {}. Vehicle will be removed to prevent simulation crash.", vehId, fromEdge, toEdge);
                vehicleManager.removeVehicle(vehId);
                return;
            }
        } catch (Exception e) {
            log.error("Failed to assign route for {}: {}. Vehicle will be removed to prevent simulation crash.", vehId, e.getMessage(), e);
            vehicleManager.removeVehicle(vehId);
            return;
        }

        // Setting the color 
        if (color != null) {
            vehicleManager.setVehicleColor(vehId, color.getR() / 255.0, color.getG() / 255.0, color.getB() / 255.0, 1.0);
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
     * Wählt eine kompatible Route-ID für den gegebenen Fahrzeugtyp.
     * Berücksichtigt vClass und Lane-Permissions des aktuell gewählten Netzes.
     *
     * @param typeId Fahrzeugtyp (z.B. "car", "bus")
     * @return eine vorhandene Route-ID oder null, wenn keine gefunden wurde
     */
    private static String pickCompatibleRouteId(String typeId) {
        try {
            sim.config.SimConfig cfg = gui.SimulationGUI.getConfig();
            // stelle sicher, dass Lane-Permissions und Vehicle-Type-Attribute geladen sind
            loadVehicleTypeAttributes(cfg);
            ensureNetPermissionsLoaded(cfg);

            // stelle sicher, dass bekannte Route-IDs geladen sind
            loadRouteIds(cfg);
            if (routeIds.isEmpty() && !generatedRouteIds.isEmpty()) {
                routeIds.addAll(generatedRouteIds);
            }
            if (routeIds.isEmpty()) return null;

            String vClass = getVClassForType(typeId);
            int startIdx = new java.util.Random().nextInt(routeIds.size());
            for (int k = 0; k < routeIds.size(); k++) {
                String candidate = routeIds.get((startIdx + k) % routeIds.size());
                if (isRouteCompatibleForVClass(candidate, vClass)) {
                    return candidate;
                }
            }
            // Fallback: nimm irgendeine Route, falls keine explizit kompatibel gefunden wurde
            return routeIds.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Chooses a random vehicle type based on the probabilities from {@link sim.config.SimConfig}.
     *
     * @param config simulation configuration that defines type probabilities
     * @return one of "car", "bus", "truck", "taxi" or "emergency"
     */
    public static String pickRandomType(sim.config.SimConfig config) {
        double r = Math.random();
        if (r < config.getProbCar()) return "car";
        if (r < config.getProbCar() + config.getProbBus()) return "bus";
        if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck()) return "truck";
        if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck() + config.getProbTaxi()) {
            return "taxi";
        }
        return "emergency";
    }

    // ---- Route generation from net.xml ----
    private static void generateRoutesFromNet(sim.config.SimConfig cfg, int desiredCount) throws Exception {
        // Resolve net.xml from selected .sumocfg
        String cfgPath = cfg != null ? cfg.getSumoConfigFile() : null;
        if (cfgPath == null || cfgPath.isEmpty()) {
            throw new exceptdif.Exceptions.MissingSumoConfigFileException();
        }
        int idx = cfgPath.lastIndexOf('/');
        String baseDir = idx > 0 ? cfgPath.substring(0, idx) : ".";

        var dbf = DocumentBuilderFactory.newInstance();
        var db = dbf.newDocumentBuilder();
        var cfgDoc = db.parse(new java.io.File(cfgPath));
        var inputNodes = cfgDoc.getElementsByTagName("input");
        if (inputNodes.getLength() == 0) throw new exceptdif.Exceptions.InvalidSumoConfigException("sumocfg has no <input>");
        var input = (Element) inputNodes.item(0);
        var netFileNodes = input.getElementsByTagName("net-file");
        if (netFileNodes.getLength() == 0) throw new exceptdif.Exceptions.InvalidSumoConfigException("sumocfg has no <net-file>");
        String netFileName = ((Element) netFileNodes.item(0)).getAttribute("value");
        if (netFileName == null || netFileName.isEmpty()) throw new exceptdif.Exceptions.InvalidSumoConfigException("<net-file> without value");
        String netPath = baseDir + "/" + netFileName;

        // Parse net.xml and build adjacency from explicit <connection from= to=> entries
        var netDoc = db.parse(new java.io.File(netPath));
        NodeList edgeList = netDoc.getElementsByTagName("edge");
        java.util.Set<String> validEdges = new java.util.HashSet<>();
        for (int i = 0; i < edgeList.getLength(); i++) {
            Element edge = (Element) edgeList.item(i);
            String idAttr = edge.getAttribute("id");
            String func = edge.getAttribute("function");
            if (idAttr == null || idAttr.isEmpty()) continue;
            if (idAttr.startsWith(":")) continue; // internal
            if (func != null && !func.isEmpty() && func.equals("internal")) continue;
            validEdges.add(idAttr);
        }

        java.util.Map<String, java.util.Set<String>> adjacencySet = new java.util.HashMap<>();
        NodeList connList = netDoc.getElementsByTagName("connection");
        java.util.Set<String> permitted = new java.util.HashSet<>(java.util.Arrays.asList(
                "passenger", "private", "taxi", "bus", "truck", "emergency"
        ));
        for (int i = 0; i < connList.getLength(); i++) {
            Element c = (Element) connList.item(i);
            String fromE = c.getAttribute("from");
            String toE = c.getAttribute("to");
            if (fromE == null || toE == null || fromE.isEmpty() || toE.isEmpty()) continue;
            if (!validEdges.contains(fromE) || !validEdges.contains(toE)) continue;
            String allow = c.getAttribute("allow");
            String disallow = c.getAttribute("disallow");
            boolean ok = true;
            if (allow != null && !allow.isEmpty()) {
                ok = false;
                for (String a : allow.split("\\s+")) {
                    if (permitted.contains(a)) { ok = true; break; }
                }
            } else if (disallow != null && !disallow.isEmpty()) {
                for (String d : disallow.split("\\s+")) {
                    if (permitted.contains(d)) { ok = false; break; }
                }
            }
            if (!ok) continue;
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
        if (candidateStarts.isEmpty()) throw exceptdif.Exceptions.NoStartEdgesException.noConnectedEdges();
        if (candidateStarts.isEmpty()) throw exceptdif.Exceptions.NoStartEdgesException.noNonDeadendEdges();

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
                if (nexts.isEmpty()) break;
                String nxt = nexts.get(rnd.nextInt(nexts.size()));
                seq.add(nxt);
                current = nxt;
            }
            if (seq.size() < minLen) continue;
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