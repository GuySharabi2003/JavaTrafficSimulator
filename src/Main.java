package src;

import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.cmd.Vehicle;

public class Main {
    public static void main(String[] args) {

        // --- Betriebssystem entscheiden (von main) ---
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

                Object vehs = manager.getVehicleList();
                String[] ids = vehs.toString().replaceAll("\\[|\\]|\\s", "").split(",");

                if (ids.length > 0 && !ids[0].isEmpty()) {
                    Object vehPos = manager.getVehiclePosition(ids[0]);
                    System.out.println("Vehicles: " + vehs);
                    System.out.println("Vehicle Position: " + vehPos);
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
