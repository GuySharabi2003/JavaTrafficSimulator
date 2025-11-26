import java.lang.reflect.Array;
import java.util.Arrays;
public class RandomVehicles {

    private static int vehicleCount = 0;

    public static void wrapFinalFile(String rVehicles){
        String finalFile = """
<routes>
    <vType id="car" accel="2.0" decel="4.5" sigma="0.5" length="5.0" width="2.0" maxSpeed="14"/>
    <route id="r1" edges="A-TL TL-B"/>
    <route id="r2" edges="C-TL TL-B"/>
    """ + rVehicles +
                """
</routes>""";
        System.out.println(finalFile);

        try {
            java.nio.file.Path path = java.nio.file.Paths.get("./sumo/routes.rou.gen.xml");
            java.nio.file.Path parent = path.getParent();
            if (parent != null) {
                java.nio.file.Files.createDirectories(parent);
            }
            java.nio.file.Files.write(path, finalFile.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    public static void randomVehicles() {
        randomVehicles(-1);
    }

    public static void randomVehicles(int vehicleCount) {
        // When vehicleCount is -1 (standard value), generate a random number of vehicles between 10 and 30
        if (vehicleCount == -1) {
            RandomVehicles.vehicleCount = (int) (Math.random() * 20) + 10; //random number between 10 and 30
        } else {
            RandomVehicles.vehicleCount = vehicleCount; // Use the provided vehicleCount if given
        }

        // Generate random departure times for each vehicle
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }

        // Sort departure times in ascending order, otherwise no vehicle will be shown until the first departure time in the list
        Arrays.sort(departTime);

        int rRouteId = ((int) (Math.random() *2) +1); // get random route id 1 or 2

        //Build vehicles string
        String vehicles = "";
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            vehicles += "    <vehicle id=\"veh" + i + "\" route=" + "\"r" + rRouteId + "\"" + " type=" + "\"car\" " + "depart=\"" + departTime[i] + "\"/>\n";
        }

        //generate final file with vehicles
        wrapFinalFile(vehicles);
    }
}
