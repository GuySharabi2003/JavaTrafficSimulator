import java.util.Arrays;

public class RandomVehicles {

    // Counter for how many random vehicles to create
    private static int vehicleCount = 0;

    // Read base routes file, append generated vehicles, write final file
    public static void wrapFinalFile(String rVehicles) {
        try {
            var inputPath = java.nio.file.Paths.get("./sumo/routes.rou.xml");
            String content = java.nio.file.Files.readString(inputPath);

            String updatedContent = content.replace("</routes>", "\n" + rVehicles + "</routes>");

            var outputPath = java.nio.file.Paths.get("./sumo/routes.rou.gen.xml");
            java.nio.file.Files.createDirectories(outputPath.getParent());
            java.nio.file.Files.writeString(outputPath, updatedContent);

            System.out.println("Generated file saved as: " + outputPath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Generate a random number of vehicles (10–30)
    public static void randomVehicles() {
        randomVehicles(-1);
    }

    // Generate a fixed or random number of vehicles
    public static void randomVehicles(int vehicleCount) {
        if (vehicleCount == -1) {
            RandomVehicles.vehicleCount = (int) (Math.random() * 20) + 10;
        } else {
            RandomVehicles.vehicleCount = vehicleCount;
        }

        // Random depart times between 0 and 99 seconds
        int[] departTime = new int[RandomVehicles.vehicleCount];
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            departTime[i] = (int) (Math.random() * 100);
        }

        // Ensure vehicles depart in chronological order
        Arrays.sort(departTime);

        StringBuilder vehicles = new StringBuilder();

        // Create <vehicle> entries that use existing routes r1–r99
        for (int i = 0; i < RandomVehicles.vehicleCount; i++) {
            int rRouteId = (int) (Math.random() * 99) + 1;
            vehicles.append("    <vehicle id=\"veh")
                    .append(i)
                    .append("\" route=\"r")
                    .append(rRouteId)
                    .append("\" type=\"car\" depart=\"")
                    .append(departTime[i])
                    .append("\"/>\n");
        }

        wrapFinalFile(vehicles.toString());
    }
}
