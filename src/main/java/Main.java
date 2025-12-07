import java.util.List;

import org.eclipse.sumo.libtraci.StringVector;

import sim.config.SimConfig;
import sim.control.TrafficLightController;
import sim.core.SimulationController;
import sim.manager.EdgeManager;
import sim.manager.RouteManager;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;

public class Main {
    public static void main(String[] args) {
        SimulationController controller = null;
        try {
            SimConfig config = new SimConfig(); // zentrale Konfiguration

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
                sumoBinary = config.getDefaultWindowsSumo();
            } else if (os.contains("mac")) {
                sumoBinary = config.getDefaultMacSumo();
            } else {
                sumoBinary = config.getDefaultLinuxSumo();
            }

            String configFile = config.getSumoConfigFile();

            // Zufällige Startfahrzeuge erzeugen
            RandomVehicles.randomVehicles(config.getInitialRandomVehicles());

            StringVector cmd = new StringVector();
            cmd.add("\"" + sumoBinary + "\"");
            cmd.add("-c");
            cmd.add(configFile);
            cmd.add("--step-length");
            cmd.add(Double.toString(config.getStepLengthSeconds()));

            // SimulationController mit Strategie-Auswahl über Config initialisieren
            controller = new SimulationController(
                    new TrafficLightManager(),
                    new VehicleManager(),
                    config
            );

            VehicleManager vehicleManager = controller.getVehicleManager();
            TrafficLightManager tlManager = controller.getTrafficLightManager();
            RouteManager routeManager = controller.getRouteManager();
            EdgeManager edgeManager = controller.getEdgeManager();

            controller.start(cmd);

            long t = 0;

            while (controller.isRunning()) {
                controller.step();
                double simTime = controller.getStatisticsManager().getCurrentTime();

                // TLS-Zustände loggen
                if (config.isLogTlsStatesPerTick()) {
                    List<String> tlsIds = tlManager.getAllTrafficLights();
                    System.out.println("Tick " + t + " (t=" + simTime + "s) | TLS: " + tlsIds);
                    for (String tlsId : tlsIds) {
                        String currentPhase = tlManager.getCurrentPhase(tlsId);
                        System.out.println("  TLS " + tlsId + " current phase: " + currentPhase);
                    }
                }

                // Vehicle-Infos loggen
                if (config.isLogVehicleDetails() || config.isLogVehicleCountPerTick()) {
                    List<SimVehicle> vehicles = vehicleManager.getVehiclesCached();

                    if (config.isLogVehicleCountPerTick()) {
                        System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());
                    }

                    if (config.isLogVehicleDetails()) {
                        for (SimVehicle v : vehicles) {
                            try {
                                System.out.println("Vehicle ID: " + v.getId());
                                System.out.println("  Position: x=" + v.getX() + ", y=" + v.getY());
                                System.out.println("  Speed: " + v.getSpeed());
                                System.out.println("  RoadID: " + v.getRoadId());
                                System.out.println("  LaneID: " + v.getLaneId());
                                System.out.println("  Lane index: " + v.getLaneIndex());
                                System.out.println("  RouteID: " + v.getRouteID());
                                System.out.println("  Type: " + v.getTypeID());
                                System.out.println("  Length: " + v.getLength());
                                System.out.println("  Width: " + v.getWidth());
                                System.out.println("  Angle: " + v.getAngle());

                                System.out.println("-------------- Next TLS --------------");
                                String next = v.getNextTlsInfo();
                                if (next == null || next.isEmpty()) {
                                    System.out.println("No NextTLS info for vehicle " + v.getId());
                                } else {
                                    System.out.println(next);
                                }
                                System.out.println("--------------------------------------");

                            } catch (Exception ex) {
                                System.out.println("  Error for vehicle " + v.getId() + ": " + ex.getMessage());
                            }
                            System.out.println("---");
                        }
                    }
                }

                // Zusätzliche Auswertung: stehende und langsame Fahrzeuge (optional)
                if (config.isLogVehicleDetails()) {
                    // Beispiel: alle stehenden Fahrzeuge (Speed ~ 0)
                    List<SimVehicle> stopped = vehicleManager.getStoppedVehicles();
                    if (!stopped.isEmpty()) {
                        System.out.println("Stopped vehicles this tick: " + stopped.size());
                    }

                    // Beispiel: alle sehr langsamen Fahrzeuge (< 3 m/s)
                    List<SimVehicle> slow = vehicleManager.getSlowVehicles(3.0);
                    if (!slow.isEmpty()) {
                        System.out.println("Slow vehicles (<3 m/s) this tick: " + slow.size());
                    }
                    List<SimVehicle> vehiclesByType = vehicleManager.getVehiclesByType( "car");
                    if (!vehiclesByType.isEmpty()) {
                        System.out.println("Vehicles of type " + "car" + " this tick: " + vehiclesByType.size());
                    }
                }

                // Live-Injection mit Timing aus Config
                if (t % config.getLiveSpawnEveryTicks() == 0
                        && simTime >= config.getLiveSpawnStartTime()
                        && simTime <= config.getLiveSpawnEndTime()) {

                    List<String> edges;
                    if (config.isUseRandomEdgesForSpawn() || config.getSpawnEdgeWhitelist().isEmpty()) {
                        edges = edgeManager.getAllNormalEdges();
                    } else {
                        edges = config.getSpawnEdgeWhitelist();
                    }
                    String fromEdge = edges.get((int) (Math.random() * edges.size()));
                    String toEdge   = edges.get((int) (Math.random() * edges.size()));

                    for (int i = 0; i < config.getLiveSpawnPerTick(); i++) {
                        double r = Math.random();
                        String typeId;
                        if (r < config.getProbCar()) {
                            typeId = "car";
                        } else if (r < config.getProbCar() + config.getProbBus()) {
                            typeId = "bus";
                        } else if (r < config.getProbCar() + config.getProbBus() + config.getProbTruck()) {
                            typeId = "truck";
                        } else if (r < config.getProbCar() + config.getProbBus()
                                + config.getProbTruck() + config.getProbTaxi()) {
                            typeId = "taxi";
                        } else {
                            typeId = "emergency";
                        }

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
                }

                t++;
                Thread.sleep(config.getTickSleepMillis());

                if (config.getMaxSimulationTime() > 0
                        && simTime >= config.getMaxSimulationTime()) {
                    break;
                }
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
