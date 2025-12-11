import org.eclipse.sumo.libtraci.StringVector;

import sim.core.SimulationController;
import sim.manager.TrafficLightManager;
import sim.manager.VehicleManager;
import sim.model.SimVehicle;


/**
 * Console entry point for the SUMO + libtraci demo.
 * Sets up SUMO, starts the simulation, and prints basic statistics each step.
 */
public class Main {
    public static void main(String[] args) {
        try {
            String baseDir = System.getProperty("user.dir");
            String os = System.getProperty("os.name").toLowerCase();

            // Native library auswählen
            String libPath;
            if (os.contains("win")) {
                libPath = baseDir + "\\lib\\libtracijni.dll"; // Windows DLL
            } else if (os.contains("mac")) {
                libPath = baseDir + "/lib/libtracijni.jnilib"; // macOS
            } else { // Linux
                libPath = baseDir + "/lib/libtracijni.so"; 
            }

            System.load(libPath); // Native Library laden

            // SUMO Binary auswählen
            String envBinary = System.getenv("SUMO_BINARY");
            String sumoBinary;
            if (envBinary != null && !envBinary.isBlank()) {
                sumoBinary = envBinary;
            } else if (os.contains("win")) {
                sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
            } else if (os.contains("mac")) {
                sumoBinary = "/opt/homebrew/bin/sumo-gui";
            } else {
                sumoBinary = "sumo-gui";
            }

            // Zufällige Fahrzeuge erzeugen
            RandomVehicles.randomVehicles(100);
            String configFile = "SumoConfig/sumo.sumocfg";

            StringVector cmd = new StringVector();
            cmd.add(sumoBinary);
            cmd.add("-c");
            cmd.add(configFile);
            cmd.add("--step-length");
            cmd.add("1.0");

            SimulationController controller = new SimulationController();
            VehicleManager vehicleManager = controller.getVehicleManager();
            TrafficLightManager tlManager = controller.getTrafficLightManager();
            javafx.application.Application.launch(SimulationGUI.class, args);
            controller.start(cmd);

            for (int t = 0; t < 100; t++) {
                controller.step();
                double simTime = controller.getStatisticsManager().getCurrentTime();

                var tlsIds = tlManager.getAllTrafficLights();
                System.out.println("Tick " + t + " (t=" + simTime + "s) | TLS: " + tlsIds);

                for (String tlsId : tlsIds) {
                    System.out.println("TLS " + tlsId + " phase: " + tlManager.getCurrentPhase(tlsId));
                }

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
                }

                Thread.sleep(100);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // Stopp der Simulation, falls gestartet
            try {
                SimulationController controller = new SimulationController();
                controller.stop();
            } catch (Exception ignored) {}
        }
    

    }
}
