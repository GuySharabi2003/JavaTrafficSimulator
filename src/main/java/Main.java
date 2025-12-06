import org.eclipse.sumo.libtraci.StringVector;

import sim.control.TrafficLightController;
import sim.core.SimulationController;
import sim.manager.TrafficLightManager;
import sim.manager.RouteManager;
import sim.manager.VehicleManager;
import sim.manager.EdgeManager;
import sim.model.SimVehicle;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        SimulationController controller = null;
        try {
            String baseDir = System.getProperty("user.dir");
            String os = System.getProperty("os.name").toLowerCase();

            // Native libtraci-JNI laden
            String libPath;
            if (os.contains("win")) {
                libPath = baseDir + "\\lib\\libtracijni.dll";
            } else if (os.contains("mac")) {
                libPath = baseDir + "/lib/libtracijni.jnilib";
            } else {
                libPath = baseDir + "/lib/libtracijni.so";
            }
            System.load(libPath);

            // SUMO-Binary bestimmen
            String envBinary = System.getenv("SUMO_BINARY");
            String sumoBinary;
            if (envBinary != null && !envBinary.isBlank()) {
                sumoBinary = envBinary;
            } else if (os.contains("win")) {
                sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo-gui.exe";
            } else if (os.contains("mac")) {
                sumoBinary = "/opt/homebrew/bin/sumo-gui";
            } else {
                sumoBinary = "sumo-gui";
            }

            // Zufällige Startfahrzeuge erzeugen
            RandomVehicles.randomVehicles(100);

            String configFile = "SumoConfig/sumo.sumocfg";

            StringVector cmd = new StringVector();
            cmd.add(sumoBinary);
            cmd.add("-c");
            cmd.add(configFile);
            cmd.add("--step-length");
            cmd.add("1.0");

            controller = new SimulationController();
            VehicleManager vehicleManager = controller.getVehicleManager();
            TrafficLightManager tlManager = controller.getTrafficLightManager();
            RouteManager routeManager = controller.getRouteManager();
            EdgeManager edgeManager = controller.getEdgeManager();

            // Neuer Ampel-Controller
            TrafficLightController tlController =
                    new TrafficLightController(tlManager, vehicleManager);

            controller.start(cmd);

            long t = 0;

            while (controller.isRunning()) {
                controller.step();
                double simTime = controller.getStatisticsManager().getCurrentTime();

                // Live-Injection mit Routing + Fahrzeugtypen
                List<String> edges = edgeManager.getAllNormalEdges();
                String fromEdge = edges.get((int) (Math.random() * edges.size()));
                String toEdge = edges.get((int) (Math.random() * edges.size()));

                double r = Math.random();
                String typeId;
                if (r < 0.55) {
                    typeId = "car";        // 55 %
                } else if (r < 0.70) {
                    typeId = "bus";        // 15 %
                } else if (r < 0.85) {
                    typeId = "truck";      // 15 %
                } else if (r < 0.95) {
                    typeId = "taxi";       // 10 %
                } else {
                    typeId = "emergency";  // 5 %
                }

                int count = 5;
                for (int i = 0; i < count; i++) {
                    RandomVehicles.spawnLiveVehicleWithRouting(
                            controller,
                            vehicleManager,
                            routeManager,
                            fromEdge,
                            toEdge,
                            i,
                            typeId
                    );
                }

                // Ampelsteuerung pro Tick
                tlController.update();

                // Logging TLS
                var tlsIds = tlManager.getAllTrafficLights();
                System.out.println("Tick " + t + " (t=" + simTime + "s) | TLS: " + tlsIds);
                for (String tlsId : tlsIds) {
                    System.out.println("TLS " + tlsId + " phase: " + tlManager.getCurrentPhase(tlsId));
                }
                /*
                // Logging Fahrzeuge
                var vehicles = vehicleManager.getVehicles();
                System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());
                for (SimVehicle v : vehicles) {
                    System.out.println("Vehicle ID: " + v.getId());
                    System.out.println("  Speed: " + v.getSpeed());
                    System.out.println("  RoadID: " + v.getRoadId());
                    System.out.println("  LaneID: " + v.getLaneId());
                    System.out.println("  Position: (" + v.getX() + ", " + v.getY() + ")");
                    System.out.println("  Length: " + v.getLength());
                    System.out.println("  Width: " + v.getWidth());
                    System.out.println("  Angle: " + v.getAngle());
                    System.out.println("  RouteID: " + v.getRouteID());
                    System.out.println("  NextTLS: " + v.getNextTlsInfo());
                } */
                t++;
                Thread.sleep(200);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                if (controller != null && controller.isRunning()) {
                    controller.stop();
                }
            } catch (Exception ignored) {}
        }
    }
}
