import org.eclipse.sumo.libtraci.Simulation;
import org.eclipse.sumo.libtraci.StringVector;
import org.eclipse.sumo.libtraci.Vehicle;

public class Main {
    public static void main(String[] args) {
        // relativer Pfad: basiert auf dem Projekt-Root (working directory)
        String baseDir = System.getProperty("user.dir");
        String libPath = baseDir + "/lib/libtracijni.jnilib";
        System.load(libPath);

        System.out.println("JNI loaded from: " + libPath);
        System.out.println("JNI loaded, starting SUMO...");

        StringVector cmd = new StringVector(new String[] {
                "sumo-gui",
                "-c", "SumoConfig/sumo.sumocfg",
                "--step-length", "1.0"
        });

        try {
            Simulation.start(cmd);
            System.out.println("SUMO started via libtraci.");

            for (int step = 0; step < 20; step++) {
                Simulation.step();
                double t = Simulation.getTime();

                StringVector ids = Vehicle.getIDList();
                System.out.print("Step " + step + " (t=" + t + "s), vehicles: ");
                for (int i = 0; i < ids.size(); i++) {
                    System.out.print(ids.get(i) + " ");
                }
                System.out.println();
            }
        } catch (Exception e) {
            System.err.println("Error while running SUMO via libtraci: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try {
                Simulation.close();
                System.out.println("Simulation closed.");
            } catch (Exception ignore) {}
        }
    }
}