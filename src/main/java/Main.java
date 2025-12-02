import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.objects.SumoNextTLS;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        // Select SUMO binary depending on OS
        String os = System.getProperty("os.name").toLowerCase();
        String sumoBinary;

        if (os.contains("win")) {
            sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo-gui.exe";
        } else if (os.contains("mac")) {
            sumoBinary = "/opt/homebrew/opt/sumo/bin/sumo-gui";
        } else {
            sumoBinary = "/usr/bin/sumo-gui";
        }

        // Generate random vehicle routes
        RandomVehicles.randomVehicles(100);
        // RandomVehicles.randomVehicles(); // random number of vehicles between 10 and 30

        String configFile = "SumoConfig/sumo.sumocfg";

        // Create TraCI connection and managers
        SumoTraciConnection conn = new SumoTraciConnection(sumoBinary, configFile);
        VehicleManager manager = new VehicleManager(conn);
        TrafficLightManager tlManager = new TrafficLightManager(conn);

        try {
            // Start SUMO as server
            conn.runServer();

            // Main simulation loop
            for (int t = 0; t < 100; t++) {
                try {
                    conn.do_timestep();
                } catch (Exception e) {
                    System.out.println("Tick " + t + " failed: " + e.getMessage());
                    break;
                }

                // Traffic light states
                List<String> tlsIds = tlManager.getAllTrafficLights();
                System.out.println("Tick " + t + " | Traffic Lights: " + tlsIds);

                for (String tlsId : tlsIds) {
                    String currentPhase = tlManager.getCurrentPhase(tlsId);
                    System.out.println("  TLS " + tlsId + " current phase: " + currentPhase);
                }

                // Vehicles and their state
                List<Vehicle> vehicles = manager.getVehicles();
                System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());

                for (Vehicle v : vehicles) {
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

                        // Try to read upcoming traffic light info (known to be empty with current TraaS setup)
                        SumoNextTLS next = manager.getNextTLS(id);
                        System.out.println("-------------- Next TLS --------------");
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

                // Example hook to stop all vehicles at a given tick
                if (t == 10) {
                    for (Vehicle v : vehicles) {
                        // v.setSpeed(0);
                    }
                    System.out.println("All vehicles stopped at tick " + t);
                }

                // Slow down the loop for visualization
                Thread.sleep(100);
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // Always close TraCI connection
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
