package sim.config;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MapSelectionDialog extends Application {
    private static String selectedConfig = null;

    public static String getSelectedConfig() {
        return selectedConfig;
    }

    @Override
    public void start(Stage primaryStage) {
        File configDir = new File("SumoConfig");
        File[] configs = configDir.listFiles((dir, name) -> name.endsWith(".sumocfg"));
        List<String> configNames = new ArrayList<>();
        if (configs != null) {
            for (File f : configs) {
                configNames.add(f.getName());
            }
        }
        if (configNames.isEmpty()) {
            Label errorLabel = new Label("Keine .sumocfg-Dateien gefunden!");
            VBox errorBox = new VBox(errorLabel);
            Scene errorScene = new Scene(errorBox, 300, 100);
            primaryStage.setScene(errorScene);
            primaryStage.setTitle("Fehler");
            primaryStage.show();
            primaryStage.setOnCloseRequest(e -> System.exit(1));
            return;
        }
        Label label = new Label("Wähle eine Karte:");
        ChoiceBox<String> choiceBox = new ChoiceBox<>();
        choiceBox.getItems().addAll(configNames);
        choiceBox.getSelectionModel().selectFirst();
        Button okButton = new Button("OK");
        okButton.setOnAction(e -> {
            selectedConfig = "SumoConfig/" + choiceBox.getValue();
            SelectedMapConfig.setSelectedConfigPath(selectedConfig);
            primaryStage.close();
        });
        VBox vbox = new VBox(10, label, choiceBox, okButton);
        vbox.setStyle("-fx-padding: 20;");
        Scene scene = new Scene(vbox, 300, 150);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Karten-Auswahl");
        primaryStage.show();
        primaryStage.setOnCloseRequest(e -> System.exit(0));
    }

    public static void showAndSelectConfig() {
        Application.launch(MapSelectionDialog.class);
    }
}
