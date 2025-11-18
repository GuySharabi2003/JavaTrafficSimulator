import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.cmd.Vehicle;

public class Main {
    public static void main(String[] args) {
        String os = System.getProperty("os.name").toLowerCase();

        String sumoBinary = "";

        if (os.contains("win")) {
            // Windows
            sumoBinary = "C:\\Program Files (x86)\\Eclipse\\Sumo\\bin\\sumo.exe";
        } 
        else if (os.contains("mac")) {
            // macOS (Homebrew-Pfad)
            sumoBinary = "/opt/homebrew/opt/sumo/bin/sumo";
        } 
        else {
            // Linux (Standardpfad)
            sumoBinary = "/usr/bin/sumo";
        }
        String configFile = "sumo/sumo.sumocfg";
        SumoTraciConnection conn = new SumoTraciConnection(sumoBinary, configFile);

        try {
            conn.runServer();
            for (int i = 0; i < 1000; i++) {
                conn.do_timestep();
                Object vehs = conn.do_job_get(Vehicle.getIDList());
                System.out.println("Fahrzeuge: " + vehs);
            }
            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
