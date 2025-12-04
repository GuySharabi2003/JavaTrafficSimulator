import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;

public class Main {
    public static void main(String[] args) {
        // 1) Native JNI-Lib explizit laden (aus deinem lib/-Ordner)
        String baseDir = System.getProperty("user.dir");
        String libPath = baseDir + "/lib/libtracijni.jnilib";
        System.out.println("Loading libtracijni from: " + libPath);
        System.load(libPath);

        // 2) SUMO-Binary je nach OS wählen
        String os = System.getProperty("os.name").toLowerCase();
        String sumoBinary;
        if (os.contains("win")) {
            sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo-gui.exe";
        } else if (os.contains("mac")) {
            // Homebrew-Standardpfad
            sumoBinary = "/opt/homebrew/bin/sumo-gui";
        } else {
            sumoBinary = "sumo-gui"; // Linux: aus PATH
        }

        // 3) Zufällige Fahrzeuge und routes.rou.gen.xml erzeugen
        RandomVehicles.randomVehicles(100);

        // 4) SUMO-Konfiguration (nutzt routes.rou.gen.xml, siehe SumoConfig/sumo.sumocfg)
        String configFile = "SumoConfig/sumo.sumocfg";

        // 5) Libtraci-Command als StringVector (WICHTIG: kein String hier)
        StringVector cmd = new StringVector();
        cmd.add(sumoBinary);
        cmd.add("-c");
        cmd.add(configFile);
        cmd.add("--step-length");
        cmd.add("1.0");

        // 6) Eigene Manager (nutzen intern org.eclipse.sumo.libtraci.*)
        VehicleManager vehicleManager = new VehicleManager();
        TrafficLightManager tlManager = new TrafficLightManager();

        try {
            // 7) SUMO per libtraci starten
            Simulation.start(cmd);
            System.out.println("SUMO started via libtraci.");

            // 8) Haupt-Simulationsloop (ähnlich deiner alten TraaS-Variante)
            for (int t = 0; t < 100; t++) {
                Simulation.step(); // ein Zeitschritt
                double simTime = Simulation.getTime();

                // Traffic Lights
                var tlsIds = tlManager.getAllTrafficLights();
                System.out.println("Tick " + t + " (t=" + simTime + "s) | Traffic Lights: " + tlsIds);

                for (String tlsId : tlsIds) {
                    String currentPhase = tlManager.getCurrentPhase(tlsId);
                    System.out.println("  TLS " + tlsId + " current phase: " + currentPhase);
                }

                // Vehicles über deinen Wrapper holen
                var vehicles = vehicleManager.getVehicles();
                System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());

                for (SimVehicle v : vehicles) {
                    try {
                        String id = v.getId();
                        System.out.println("Vehicle ID: " + id);
                        System.out.println("  Position: " + v.getPosition());
                        System.out.println("  Speed: " + v.getSpeed());
                        System.out.println("  RoadID: " + v.getRoadId());
                        System.out.println("  LaneID: " + v.getLaneId());
                        System.out.println("  Lane index: " + v.getLaneIndex());
                        System.out.println("  RouteID: " + v.getRouteID());
                        System.out.println("  Type: " + v.getTypeID());
                        System.out.println("  Length: " + v.getLength());
                        System.out.println("  Width: " + v.getWidth());
                        System.out.println("  Angle: " + v.getAngle());
                    } catch (Exception ex) {
                        System.out.println("  Error for vehicle " + v.getId() + ": " + ex.getMessage());
                    }
                    System.out.println("---");
                }

                // Beispiel: alle Fahrzeuge bei Tick 10 stoppen
                if (t == 10) {
                    for (SimVehicle v : vehicles) {
                        try {
                            //v.setSpeed(0.0);
                        } catch (Exception ex) {
                            System.out.println("  Could not stop vehicle " + v.getId() + ": " + ex.getMessage());
                        }
                    }
                    System.out.println("All vehicles stopped at tick " + t);
                }

                // kleine Pause für Visualisierung
                Thread.sleep(100);
            }
        } catch (Exception e) {
            System.err.println("Error while running SUMO via libtraci: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                Simulation.close();
                System.out.println("Simulation closed.");
            } catch (Exception ignore) {
            }
        }
    }
}