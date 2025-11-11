import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.cmd.Vehicle;

public class Main {
    public static void main(String[] args) {
        String sumoBinary = "/opt/homebrew/opt/sumo/bin/sumo";
        String configFile = "/Users/andrepacholak/Uni/Java/test/sumo.sumocfg";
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
