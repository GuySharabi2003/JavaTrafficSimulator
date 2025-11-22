

import it.polito.appeal.traci.SumoTraciConnection;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String os = System.getProperty("os.name").toLowerCase();
        String sumoBinary;
        if (os.contains("win")) {
            sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
        } else if (os.contains("mac")) {
            sumoBinary = "/opt/homebrew/opt/sumo/bin/sumo-gui";
        } else {
            sumoBinary = "/usr/bin/sumo-gui";
        }
        String configFile = "sumo/sumo.sumocfg";
        SumoTraciConnection conn = new SumoTraciConnection(sumoBinary, configFile);
        VehicleManager manager = new VehicleManager(conn);

        try {
            conn.runServer();
            for (int i = 0; i < 1000; i++) {
                conn.do_timestep();
                List<Vehicle> vehs = manager.getVehicles();
                if (!vehs.isEmpty()) {
                    Object vehPos = vehs.get(0).getPosition();
                    System.out.println("Vehicles: " + vehs);
                    System.out.println("Vehicle Position: " + vehPos);
                    System.out.println("Total Vehicles: " + vehs.size());
                }
            }
            conn.close();
        } catch (java.io.EOFException eof) {
            System.out.println("Simulation ended.");
        } catch (java.net.SocketException se) {
            System.out.println("SUMO connection closed (Broken pipe).");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
