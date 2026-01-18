package sim.config;

public class SelectedMapConfig {
    private static String selectedConfigPath;
    private static int initialVehicleCount = 100;

    public static void setSelectedConfigPath(String path) {
        selectedConfigPath = path;
    }

    public static String getSelectedConfigPath() {
        return selectedConfigPath;
    }

    public static void setInitialVehicleCount(int count) {
        initialVehicleCount = count;
    }

    public static int getInitialVehicleCount() {
        return initialVehicleCount;
    }
}
