package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import sim.config.SimConfig;

/**
 * A modal dialog window that lets the user edit the simulation configuration.
 * The dialog shows different sections for time control, vehicle spawning,
 * vehicle types, traffic light control and logging options. 
 */
public class SimConfigDialog extends Stage {

    private final SimConfig config;

    // --- 1. Simulation / Time control ---
    private TextField stepLengthField;
    private TextField tickSleepField;
    private TextField maxSimTimeField;
    private TextField initialRandomVehiclesField;

    // --- 3. Live vehicle spawning ---
    private TextField liveSpawnPerTickField;
    private TextField liveSpawnStartField;
    private TextField liveSpawnEndField;
    private TextField liveSpawnEveryTicksField;
    private TextField maxLiveVehiclesField;

    // --- 4. Vehicle type distribution ---
    private TextField probCarField;
    private TextField probBusField;
    private TextField probTruckField;
    private TextField probTaxiField;
    private TextField probEmergencyField;

    // --- 5. Traffic light control ---
    private TextField userLockTicksField;
    private TextField tlStrategyField;
    private TextField minGreenField;
    private TextField maxGreenField;
    private TextField randomTlProbField;
    private TextField maxRedTicksField;
    private TextField hysteresisField;
    private TextField queueSpeedThresholdField;
    private TextField maxQueueDistanceField;
    private CheckBox emergencyPriorityEnabledCheck;
    private TextField emergencyBoostFactorField;
    private TextField minQueueForSwitchField;
    private CheckBox logPhaseLaneMappingCheck;

    // --- 6. Logging / Debug ---
    private CheckBox logTrafficLightDecisionsCheck;
    private CheckBox logTlsStatesPerTickCheck;
    private CheckBox logVehicleCountPerTickCheck;
    private CheckBox logVehicleDetailsCheck;

    /**
     * Creates a new simulation configuration dialog.
     * The dialog is shown as a modal window owned by the given parent window. 
     *
     * @param owner  Parent window that owns this dialog.
     * @param config Simulation configuration instance to read and write values.
     */
    public SimConfigDialog(Window owner, SimConfig config) {
        this.config = config;

        initOwner(owner);
        initModality(Modality.WINDOW_MODAL);
        setTitle("Simulation Settings");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(6);
        grid.setPadding(new Insets(15));

        int row = 0;

        // --- 1. Simulation / Time control ---
        grid.add(sectionLabel("Simulation / Time"), 0, row++, 2, 1);

        grid.add(new Label("Step length (s):"), 0, row);
        stepLengthField = new TextField(String.valueOf(config.getStepLengthSeconds()));
        grid.add(stepLengthField, 1, row++);

        grid.add(new Label("Tick sleep (ms):"), 0, row);
        tickSleepField = new TextField(String.valueOf(config.getTickSleepMillis()));
        grid.add(tickSleepField, 1, row++);

        grid.add(new Label("Max simulation time (s, 0 = unlimited):"), 0, row);
        maxSimTimeField = new TextField(String.valueOf(config.getMaxSimulationTime()));
        grid.add(maxSimTimeField, 1, row++);

        grid.add(new Label("Initial random vehicles:"), 0, row);
        initialRandomVehiclesField = new TextField(String.valueOf(config.getInitialRandomVehicles()));
        grid.add(initialRandomVehiclesField, 1, row++);

        // --- 3. Live vehicle spawning ---
        grid.add(sectionLabel("Live vehicle spawning"), 0, row++, 2, 1);

        grid.add(new Label("Spawns per tick:"), 0, row);
        liveSpawnPerTickField = new TextField(String.valueOf(config.getLiveSpawnPerTick()));
        grid.add(liveSpawnPerTickField, 1, row++);

        grid.add(new Label("Spawn start time (s):"), 0, row);
        liveSpawnStartField = new TextField(String.valueOf(config.getLiveSpawnStartTime()));
        grid.add(liveSpawnStartField, 1, row++);

        grid.add(new Label("Spawn end time (s):"), 0, row);
        liveSpawnEndField = new TextField(String.valueOf(config.getLiveSpawnEndTime()));
        grid.add(liveSpawnEndField, 1, row++);

        grid.add(new Label("Spawn every n ticks:"), 0, row);
        liveSpawnEveryTicksField = new TextField(String.valueOf(config.getLiveSpawnEveryTicks()));
        grid.add(liveSpawnEveryTicksField, 1, row++);

        grid.add(new Label("Max live vehicles (0 = unlimited):"), 0, row);
        maxLiveVehiclesField = new TextField(String.valueOf(config.getMaxLiveVehicles()));
        grid.add(maxLiveVehiclesField, 1, row++);

        // --- 4. Vehicle type distribution ---
        grid.add(sectionLabel("Vehicle type distribution"), 0, row++, 2, 1);

        grid.add(new Label("P(Car):"), 0, row);
        probCarField = new TextField(String.valueOf(config.getProbCar()));
        grid.add(probCarField, 1, row++);

        grid.add(new Label("P(Bus):"), 0, row);
        probBusField = new TextField(String.valueOf(config.getProbBus()));
        grid.add(probBusField, 1, row++);

        grid.add(new Label("P(Truck):"), 0, row);
        probTruckField = new TextField(String.valueOf(config.getProbTruck()));
        grid.add(probTruckField, 1, row++);

        grid.add(new Label("P(Taxi):"), 0, row);
        probTaxiField = new TextField(String.valueOf(config.getProbTaxi()));
        grid.add(probTaxiField, 1, row++);

        grid.add(new Label("P(Emergency):"), 0, row);
        probEmergencyField = new TextField(String.valueOf(config.getProbEmergency()));
        grid.add(probEmergencyField, 1, row++);

        // --- 5. Traffic light control ---
        grid.add(sectionLabel("Traffic light control"), 0, row++, 2, 1);

        grid.add(new Label("User lock ticks:"), 0, row);
        userLockTicksField = new TextField(String.valueOf(config.getUserLockTicks()));
        grid.add(userLockTicksField, 1, row++);

        grid.add(new Label("Strategy:"), 0, row);
        tlStrategyField = new TextField(config.getTlStrategy());
        grid.add(tlStrategyField, 1, row++);

        grid.add(new Label("Min green (ticks):"), 0, row);
        minGreenField = new TextField(String.valueOf(config.getMinGreenTicks()));
        grid.add(minGreenField, 1, row++);

        grid.add(new Label("Max green (ticks):"), 0, row);
        maxGreenField = new TextField(String.valueOf(config.getMaxGreenTicks()));
        grid.add(maxGreenField, 1, row++);

        grid.add(new Label("Random switch p:"), 0, row);
        randomTlProbField = new TextField(String.valueOf(config.getRandomTlSwitchProbability()));
        grid.add(randomTlProbField, 1, row++);

        grid.add(new Label("Max red (ticks):"), 0, row);
        maxRedTicksField = new TextField(String.valueOf(config.getMaxRedTicks()));
        grid.add(maxRedTicksField, 1, row++);

        grid.add(new Label("Hysteresis:"), 0, row);
        hysteresisField = new TextField(String.valueOf(config.getHysteresis()));
        grid.add(hysteresisField, 1, row++);

        grid.add(new Label("Queue speed threshold (m/s):"), 0, row);
        queueSpeedThresholdField = new TextField(String.valueOf(config.getQueueSpeedThreshold()));
        grid.add(queueSpeedThresholdField, 1, row++);

        grid.add(new Label("Max queue distance (m):"), 0, row);
        maxQueueDistanceField = new TextField(String.valueOf(config.getMaxQueueDistance()));
        grid.add(maxQueueDistanceField, 1, row++);

        emergencyPriorityEnabledCheck = new CheckBox("Enable emergency priority");
        emergencyPriorityEnabledCheck.setSelected(config.isEmergencyPriorityEnabled());
        grid.add(emergencyPriorityEnabledCheck, 0, row++, 2, 1);

        grid.add(new Label("Emergency boost factor:"), 0, row);
        emergencyBoostFactorField = new TextField(String.valueOf(config.getEmergencyBoostFactor()));
        grid.add(emergencyBoostFactorField, 1, row++);

        grid.add(new Label("Min queue for switch:"), 0, row);
        minQueueForSwitchField = new TextField(String.valueOf(config.getMinQueueForSwitch()));
        grid.add(minQueueForSwitchField, 1, row++);

        logPhaseLaneMappingCheck = new CheckBox("Log phase-lane mapping");
        logPhaseLaneMappingCheck.setSelected(config.isLogPhaseLaneMapping());
        grid.add(logPhaseLaneMappingCheck, 0, row++, 2, 1);

        // --- 6. Logging / Debug ---
        grid.add(sectionLabel("Logging / Debug"), 0, row++, 2, 1);

        logTrafficLightDecisionsCheck = new CheckBox("Log traffic light decisions");
        logTrafficLightDecisionsCheck.setSelected(config.isLogTrafficLightDecisions());
        grid.add(logTrafficLightDecisionsCheck, 0, row++, 2, 1);

        logTlsStatesPerTickCheck = new CheckBox("Log TLS states per tick");
        logTlsStatesPerTickCheck.setSelected(config.isLogTlsStatesPerTick());
        grid.add(logTlsStatesPerTickCheck, 0, row++, 2, 1);

        logVehicleCountPerTickCheck = new CheckBox("Log vehicle count per tick");
        logVehicleCountPerTickCheck.setSelected(config.isLogVehicleCountPerTick());
        grid.add(logVehicleCountPerTickCheck, 0, row++, 2, 1);

        logVehicleDetailsCheck = new CheckBox("Log vehicle details");
        logVehicleDetailsCheck.setSelected(config.isLogVehicleDetails());
        grid.add(logVehicleDetailsCheck, 0, row++, 2, 1);

        // Buttons
        Button okBtn = new Button("OK");
        Button cancelBtn = new Button("Cancel");

        okBtn.setOnAction(e -> {
            // Capture old strategy to detect if we need to reconfigure controller
            String oldStrategy = config.getTlStrategy();
            if (applyChanges()) {
                String newStrategy = config.getTlStrategy();
                if (!newStrategy.equalsIgnoreCase(oldStrategy)) {
                    // Apply TL strategy change immediately
                    var controller = SimulationGUI.getController();
                    if (controller != null) {
                        controller.reconfigureTlController();
                    }
                }
                close();
            }
        });
        cancelBtn.setOnAction(e -> close());

        HBox buttons = new HBox(10, okBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(10, 0, 0, 0));

        GridPane root = new GridPane();
        root.setPadding(new Insets(10));
        root.setVgap(10);
        root.add(grid, 0, 0);
        root.add(buttons, 0, 1);

        ScrollPane scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        Scene scene = new Scene(scrollPane, 600, 600);
        setScene(scene);
    }

    /**
     * Creates a bold section label for the form.
     * This helps visually separate the different configuration groups. 
     *
     * @param text Text to display as the section title.
     * @return A label node with bold styling applied.
     */
    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold;");
        return l;
    }

    /**
     * Reads all input fields and writes the values back into the SimConfig object.
     * If any value cannot be parsed, no changes are applied and false is returned. 
     *
     * @return true if all values were parsed and stored successfully, false otherwise.
     */
    private boolean applyChanges() {
        try {
            // 1. Simulation / Time control
            config.setStepLengthSeconds(Double.parseDouble(stepLengthField.getText().trim()));
            config.adjustTickSleepMillisFixed(Integer.parseInt(tickSleepField.getText().trim()));
            config.setMaxSimulationTime(Double.parseDouble(maxSimTimeField.getText().trim()));
            config.setInitialRandomVehicles(Integer.parseInt(initialRandomVehiclesField.getText().trim()));

            // 3. Live vehicle spawning
            config.setLiveSpawnPerTick(Integer.parseInt(liveSpawnPerTickField.getText().trim()));
            config.setLiveSpawnStartTime(Double.parseDouble(liveSpawnStartField.getText().trim()));
            config.setLiveSpawnEndTime(Double.parseDouble(liveSpawnEndField.getText().trim()));
            config.setLiveSpawnEveryTicks(Integer.parseInt(liveSpawnEveryTicksField.getText().trim()));
            config.setMaxLiveVehicles(Integer.parseInt(maxLiveVehiclesField.getText().trim()));

            // 4. Vehicle type distribution
            config.setProbCar(Double.parseDouble(probCarField.getText().trim()));
            config.setProbBus(Double.parseDouble(probBusField.getText().trim()));
            config.setProbTruck(Double.parseDouble(probTruckField.getText().trim()));
            config.setProbTaxi(Double.parseDouble(probTaxiField.getText().trim()));
            config.setProbEmergency(Double.parseDouble(probEmergencyField.getText().trim()));

            // 5. Traffic light control
            config.setUserLockTicks(Integer.parseInt(userLockTicksField.getText().trim()));
            config.setTlStrategy(tlStrategyField.getText().trim());
            config.setMinGreenTicks(Integer.parseInt(minGreenField.getText().trim()));
            config.setMaxGreenTicks(Integer.parseInt(maxGreenField.getText().trim()));
            config.setRandomTlSwitchProbability(Double.parseDouble(randomTlProbField.getText().trim()));
            config.setMaxRedTicks(Integer.parseInt(maxRedTicksField.getText().trim()));
            config.setHysteresis(Integer.parseInt(hysteresisField.getText().trim()));
            config.setQueueSpeedThreshold(Double.parseDouble(queueSpeedThresholdField.getText().trim()));
            config.setMaxQueueDistance(Double.parseDouble(maxQueueDistanceField.getText().trim()));
            config.setEmergencyPriorityEnabled(emergencyPriorityEnabledCheck.isSelected());
            config.setEmergencyBoostFactor(Double.parseDouble(emergencyBoostFactorField.getText().trim()));
            config.setMinQueueForSwitch(Integer.parseInt(minQueueForSwitchField.getText().trim()));
            config.setLogPhaseLaneMapping(logPhaseLaneMappingCheck.isSelected());

            // 6. Logging / Debug
            config.setLogTrafficLightDecisions(logTrafficLightDecisionsCheck.isSelected());
            config.setLogTlsStatesPerTick(logTlsStatesPerTickCheck.isSelected());
            config.setLogVehicleCountPerTick(logVehicleCountPerTickCheck.isSelected());
            config.setLogVehicleDetails(logVehicleDetailsCheck.isSelected());

            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
