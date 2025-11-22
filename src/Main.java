import it.polito.appeal.traci.SumoTraciConnection;
import de.tudresden.sumo.objects.SumoNextTLS;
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

            for (int t = 0; t < 100; t++) {
                try {
                    conn.do_timestep();
                } catch (Exception e) {
                    System.out.println("Tick " + t + " failed: " + e.getMessage());
                    break;
                }

                List<Vehicle> vehicles = manager.getVehicles();
                System.out.println("Tick " + t + " | Vehicles: " + vehicles.size());

                for (Vehicle v : vehicles) {
                    try {
                        String id = v.getId();
                        System.out.println("Vehicle ID: " + id);

                        // Position & Geschwindigkeit
                        System.out.println("  Position: " + v.getPosition());
                        System.out.println("  Geschwindigkeit: " + v.getSpeed());

                        // Road/Lane/Route/Type/Abmessungen/Angle
                        System.out.println("  RoadID: " + v.getRoadId());
                        System.out.println("  LaneID: " + v.getLaneId());
                        System.out.println("  Lane-Index: " + v.getLaneIndex());
                        System.out.println("  RouteID: " + v.getRouteID());
                        System.out.println("  Type: " + v.getTypeID());
                        System.out.println("  Länge: " + v.getLength());
                        System.out.println("  Breite: " + v.getWidth());
                        System.out.println("  Winkel: " + v.getAngle());

                        // NextTLS ausgeben
                    SumoNextTLS next = manager.getNextTLS(id);
                    Object tlsIds = conn.do_job_get(de.tudresden.sumo.cmd.Trafficlight.getIDList());
                    System.out.println("TLS IDs: " + tlsIds);
                    Object ctrl = conn.do_job_get(de.tudresden.sumo.cmd.Trafficlight.getControlledLinks("TL"));
                    System.out.println("ControlledLinks TL: " + ctrl);
                    System.out.println("-------------- Next TLS --------------");
                    System.out.println(next.toString());
                    System.out.println("--------------------------------------");

                    } catch (Exception ex) {
                        System.out.println("  Error for vehicle " + v.getId() + ": " + ex.getMessage());
                    }
                    System.out.println("---");
                }

                // Stoppe alle Fahrzeuge nach Tick 10 (Beispiel)
                if (t == 10) {
                    for (Vehicle v : vehicles) {
                        //v.setSpeed(0);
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
