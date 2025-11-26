import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.objects.SumoNextTLS;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        String os = System.getProperty("os.name").toLowerCase();
        String sumoBinary;

        if (os.contains("win")) {
            sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo-gui.exe";
        } else if (os.contains("mac")) {
            sumoBinary = "/opt/homebrew/opt/sumo/bin/sumo-gui";
        } else {
            sumoBinary = "/usr/bin/sumo-gui";
        }

        RandomVehicles.randomVehicles(5); // Generate 5 random vehicles
        //RandomVehicles.randomVehicles(); // Generate random number of vehicles between 10 and 30

        String configFile = "sumo/sumo.sumocfg";
        SumoTraciConnection conn = new SumoTraciConnection(sumoBinary, configFile);
        VehicleManager manager = new VehicleManager(conn);
        TrafficLightManager tlManager = new TrafficLightManager(conn); // TL Manager

        try {
            conn.runServer();

            for (int t = 0; t < 100; t++) {
                try {
                    conn.do_timestep();
                } catch (Exception e) {
                    System.out.println("Tick " + t + " failed: " + e.getMessage());
                    break;
                }

                // --- 1. Traffic Light Manager verwenden ---
                List<String> tlsIds = tlManager.getAllTrafficLights();
                System.out.println("Tick " + t + " | Traffic Lights: " + tlsIds);

                for (String tlsId : tlsIds) {
                    String currentPhase = tlManager.getCurrentPhase(tlsId);
                    System.out.println("  TLS " + tlsId + " current phase: " + currentPhase);
                }

                // --- Fahrzeuge auslesen ---
                List<Vehicle> vehicles = manager.getVehicles();
                System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());

                for (Vehicle v : vehicles) {
                    try {
                        String id = v.getId();
                        /*
                        System.out.println("Vehicle ID: " + id);
                        System.out.println("  Position: " + v.getPosition());
                        System.out.println("  Geschwindigkeit: " + v.getSpeed());
                        System.out.println("  RoadID: " + v.getRoadId());
                        System.out.println("  LaneID: " + v.getLaneId());
                        System.out.println("  Lane-Index: " + v.getLaneIndex());
                        System.out.println("  RouteID: " + v.getRouteID());
                        System.out.println("  Type: " + v.getTypeID());
                        System.out.println("  Länge: " + v.getLength());
                        System.out.println("  Breite: " + v.getWidth());
                        System.out.println("  Winkel: " + v.getAngle());
                        */
                        // NextTLS ausgeben
                        SumoNextTLS next = manager.getNextTLS(id);
                        System.out.println("-------------- Next TLS --------------");
                        Object raw = conn.do_job_get(de.tudresden.sumo.cmd.Vehicle.getNextTLS(id));
                        System.out.println("RAW NextTLS " + id + ": " + raw);

                        if (next == null || next.toString().isEmpty()) {
                            System.out.println("No NextTLS info for vehicle " + id);
                        } else {
                            System.out.println(next);
                        }
                        System.out.println("--------------------------------------");

                    } catch (Exception ex) {
                        System.out.println("  Error for vehicle " + v.getId() + ": " + ex.getMessage());
                    }
                    System.out.println("---");
                }

                // Stoppe alle Fahrzeuge nach Tick 10 (Beispiel)
                if (t == 10) {
                    for (Vehicle v : vehicles) {
                        // v.setSpeed(0);
                    }
                    System.out.println("All vehicles stopped at tick " + t);
                }

                Thread.sleep(100);
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                if (conn != null) {
                    conn.close();
                }
            } catch (Exception e) {
                System.out.println("Error closing connection: " + e.getMessage());
            }
        }
    }
}
