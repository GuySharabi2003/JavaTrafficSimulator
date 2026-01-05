package sim;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sim.core.SimulationController;
import sim.manager.RouteManager;
import sim.manager.VehicleManager;

public class RandomVehicles {
    private static final Logger log = LoggerFactory.getLogger(RandomVehicles.class);

    // Number of random vehicles to create
    private static int vehicleCount = 0;

    // Cache for route ids found in routes.rou.xml
    private static List<String> routeIds = new ArrayList<>();

    private static Map<String, Map<String, String>> vehicleTypeAttributes = new HashMap<>();

    // Load all route ids from SumoConfig/routes.rou.xml
    private static void loadRouteIds() {
        if (!routeIds.isEmpty()) {
            return;
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            // Hole Basisverzeichnis aus gewählter sumoConfig
            String baseDir = getBaseDirFromConfig();
            var doc = builder.parse(baseDir + "/routes.rou.xml");
            NodeList routes = doc.getElementsByTagName("route");
            for (int i = 0; i < routes.getLength(); i++) {
                Element r = (Element) routes.item(i);
                String id = r.getAttribute("id");
                if (id != null && !id.isEmpty()) {
                    routeIds.add(id);
                }
            }
            log.info("Loaded {} route ids from routes.rou.xml", routeIds.size());
        } catch (Exception e) {
            log.error("Failed to load route ids from routes.rou.xml", e);
        }
    }

    private static void loadVehicleTypeAttributes() {
        if (!vehicleTypeAttributes.isEmpty()) return;
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            String baseDir = getBaseDirFromConfig();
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

    // Build final routes file: base routes.rou.xml + vType + generated vehicles
    public static void wrapFinalFile(String rVehicles) {
        try {
            String baseDir = getBaseDirFromConfig();
            // read base routes (with <route id="rX"...>) from routes.rou.xml
            var basePath = java.nio.file.Paths.get(baseDir + "/routes.rou.xml");
            String base = java.nio.file.Files.readString(basePath);

            // insert vType + generated vehicles before closing </routes>
            String insert = rVehicles;

            String finalFile = base.replace("</routes>", insert + "\n</routes>\n");

            var path = java.nio.file.Paths.get(baseDir + "/routes.rou.gen.xml");
            java.nio.file.Path parent = path.getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
            java.nio.file.Files.write(path, finalFile.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("Failed to write generated routes file", e);
        }

    }

    private static String getBaseDirFromConfig() {
        // Hole die .sumocfg aus SelectedMapConfig
        String sumoConfigPath = sim.config.SelectedMapConfig.getSelectedConfigPath();
        // Basisverzeichnis ist alles vor dem letzten '/'
        int idx = sumoConfigPath.lastIndexOf('/');
        if (idx > 0) {
            return sumoConfigPath.substring(0, idx);
        }
        return "SumoConfig";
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

        // load route ids once
        loadRouteIds();
        if (routeIds.isEmpty()) {
            log.error("No route ids found in routes.rou.xml");
            return;
        }

        // Lade die Fahrzeugtypen-Attribute (inkl. color aus vehicleTypes.add.xml)
        loadVehicleTypeAttributes();

        // Random depart times between 0 und 99
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }
        Arrays.sort(departTime);

        StringBuilder vehicles = new StringBuilder();
        Random rnd = new Random();

        // Create <vehicle> elements with random route and random type
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            String routeId = routeIds.get(rnd.nextInt(routeIds.size()));
            String typeId = pickRandomType(config);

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

            // color-Attribut aus vType übernehmen (falls vorhanden)
            String colorAttr = null;
            if (attrs != null) {
                colorAttr = attrs.get("color"); // z.B. "1,1,0"
            }

            vehicles.append("    <vehicle id=\"veh")
                    .append(i)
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

        wrapFinalFile(vehicles.toString());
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
        String vehId = "liveVeh_" + System.currentTimeMillis() + "_" + index;
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1;   // minimal in der Zukunft

        String typeId = "car";   // oder randomTypeId();

        vehicleManager.addLiveVehicle(vehId, "r0", typeId, depart);
    }

    public static void spawnLiveVehicleWithRouting(SimulationController controller,
                                               String fromEdge,
                                               String toEdge,
                                               int index,
                                               String typeId) {

        VehicleManager vehicleManager = controller.getVehicleManager();
        RouteManager routeManager = controller.getRouteManager();

        String vehId = "live_" + typeId + "_" + System.currentTimeMillis() + "_" + index;
        double currentTime = controller.getStatisticsManager().getCurrentTime();
        double depart = currentTime + 0.1;

        String routeId = "r0";

        vehicleManager.addLiveVehicle(vehId, routeId, typeId, depart);

                try {
            boolean ok = routeManager.assignRouteToVehicle(vehId, fromEdge, toEdge, typeId);
            if (!ok) {
                log.warn("No route assigned for {} from {} to {}", vehId, fromEdge, toEdge);
                return;
            }
        } catch (Exception e) {
            log.error("Failed to assign route for {}: {}", vehId, e.getMessage(), e);
            return;
        }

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
}