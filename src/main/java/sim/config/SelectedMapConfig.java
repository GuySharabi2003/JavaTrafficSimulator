package sim.config;

public class SelectedMapConfig {
    private static String selectedConfigPath;

    public static void setSelectedConfigPath(String path) {
        selectedConfigPath = path;
    }

    public static String getSelectedConfigPath() {
        return selectedConfigPath;
    }
}
