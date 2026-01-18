package sim.config;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MapSelectionDialog extends Application {
    private static String selectedConfig = null;
    private static int initialVehicleCount = 100;

    public static String getSelectedConfig() {
        return selectedConfig;
    }

    /**
     * Shows a modal dialog for selecting a map and initial vehicle count.
     *
     * @param primaryStage JavaFX stage to render the dialog
     */
    @Override
    public void start(Stage primaryStage) {
        File configDir;
        try {
            configDir = SumoConfigLocator.ensureConfigDir();
        } catch (Exception e) {
            Label errorLabel = new Label("No .sumocfg-file found!");
            VBox errorBox = new VBox(errorLabel);
            Scene errorScene = new Scene(errorBox, 300, 100);
            primaryStage.setScene(errorScene);
            primaryStage.setTitle("Error");
            primaryStage.show();
            primaryStage.setOnCloseRequest(ev -> System.exit(1));
            return;
        }
        File[] configs = configDir.listFiles((dir, name) -> name.endsWith(".sumocfg"));
        List<String> configNames = new ArrayList<>();
        if (configs != null) {
            for (File f : configs) {
                configNames.add(f.getName());
            }
        }
        if (configNames.isEmpty()) {
            Label errorLabel = new Label("No .sumocfg-file found!");
            VBox errorBox = new VBox(errorLabel);
            Scene errorScene = new Scene(errorBox, 300, 100);
            primaryStage.setScene(errorScene);
            primaryStage.setTitle("Error");
            primaryStage.show();
            primaryStage.setOnCloseRequest(e -> System.exit(1));
            return;
        }
        Label label = new Label("Choose a map:");
        ChoiceBox<String> choiceBox = new ChoiceBox<>();
        choiceBox.getItems().addAll(configNames);
        choiceBox.getSelectionModel().selectFirst();
        Label vehicleLabel = new Label("initialvehicles:");
        javafx.scene.control.TextField vehicleField = new javafx.scene.control.TextField(String.valueOf(initialVehicleCount));
        Button okButton = new Button("OK");
        okButton.setOnAction(e -> {
            selectedConfig = new File(configDir, choiceBox.getValue()).getAbsolutePath();
            try {
                initialVehicleCount = Integer.parseInt(vehicleField.getText().trim());
            } catch (Exception ex) {
                initialVehicleCount = 100;
            }
            SelectedMapConfig.setSelectedConfigPath(selectedConfig);
            SelectedMapConfig.setInitialVehicleCount(initialVehicleCount);
            primaryStage.close();
        });
        VBox vbox = new VBox(10, label, choiceBox, vehicleLabel, vehicleField, okButton);
        vbox.setStyle("-fx-padding: 20;");
        Scene scene = new Scene(vbox, 300, 200);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Choose-Map");
        primaryStage.show();
        primaryStage.setOnCloseRequest(e -> System.exit(0));
    }

    /**
     * Launches the map selection dialog as a standalone JavaFX application.
     */
    public static void showAndSelectConfig() {
        Application.launch(MapSelectionDialog.class);

    }
}
