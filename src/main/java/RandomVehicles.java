package sim;
import java.util.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;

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

    // Load all route ids from SumoConfig/routes.rou.xml
    private static void loadRouteIds() {
        if (!routeIds.isEmpty()) {
            return;
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            var doc = builder.parse("./SumoConfig/routes.rou.xml");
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

    // Build final routes file: base routes.rou.xml + vType + generated vehicles
    public static void wrapFinalFile(String rVehicles) {
        try {
            // read base routes (with <route id="rX"...>) from routes.rou.xml
            var basePath = java.nio.file.Paths.get("./SumoConfig/routes.rou.xml");
            String base = java.nio.file.Files.readString(basePath);

            // insert vType + generated vehicles before closing </routes>
            String insert = rVehicles;

            String finalFile = base.replace("</routes>", insert + "\n</routes>\n");

            var path = java.nio.file.Paths.get("./SumoConfig/routes.rou.gen.xml");
            java.nio.file.Path parent = path.getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
            java.nio.file.Files.write(path, finalFile.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.error("Failed to write generated routes file", e);
        }
    }

    // Generate a random number of vehicles (10–30)
    public static void randomVehicles() {
        randomVehicles(-1);
    }

    // Generate a fixed or random number of vehicles
    public static void randomVehicles(int vehicleCount) {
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

        // Random depart times between 0 and 99
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }
        Arrays.sort(departTime);

        StringBuilder vehicles = new StringBuilder();
        Random rnd = new Random();

        // Create <vehicle> elements with random route from list
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            String routeId = routeIds.get(rnd.nextInt(routeIds.size()));
            vehicles.append("    <vehicle id=\"veh")
                    .append(i)
                    .append("\" route=\"")
                    .append(routeId)
                    .append("\" type=\"car\" depart=\"")
                    .append(departTime[i])
                    .append("\"/>\n");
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

        String routeId = "r0"; // Start-Route, wird gleich überschrieben

        vehicleManager.addLiveVehicle(vehId, routeId, typeId, depart);

        try {
            boolean ok = routeManager.assignRouteToVehicle(vehId, fromEdge, toEdge, typeId);
            if (!ok) {
                log.warn("No route assigned for {} from {} to {}", vehId, fromEdge, toEdge);
            }
        } catch (Exception e) {
            log.error("Failed to assign route for {}: {}", vehId, e.getMessage(), e);
        }
    }

}