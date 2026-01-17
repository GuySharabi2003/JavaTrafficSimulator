package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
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
    private ComboBox<String> tlStrategyCombo;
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
    private CheckBox logLiveSpawningCheck;
    private CheckBox logConfigChangesCheck;

    // --- 7. Performance / caching ---
    private CheckBox cacheVehicleStaticPropsCheck;
    private TextField nextTlsInfoUpdatePeriodField;
    private TextField vehicleColorUpdatePeriodField;

    // --- 8. Emissions aggregation ---
    private TextField emissionUpdatePeriodField;
    private CheckBox aggregateEmissionsByVehiclesCheck;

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
    tlStrategyCombo = new ComboBox<>();
    tlStrategyCombo.getItems().addAll("adaptive", "roundRobin", "random", "off");
    tlStrategyCombo.setValue(config.getTlStrategy());
    tlStrategyCombo.setMaxWidth(Double.MAX_VALUE);
    grid.add(tlStrategyCombo, 1, row++);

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

    logLiveSpawningCheck = new CheckBox("Log live spawning");
    logLiveSpawningCheck.setSelected(config.isLogLiveSpawning());
    grid.add(logLiveSpawningCheck, 0, row++, 2, 1);

    logConfigChangesCheck = new CheckBox("Log settings changes");
    logConfigChangesCheck.setSelected(config.isLogConfigChanges());
    grid.add(logConfigChangesCheck, 0, row++, 2, 1);

    // --- 7. Performance / caching ---
    grid.add(sectionLabel("Performance / Caching"), 0, row++, 2, 1);

    cacheVehicleStaticPropsCheck = new CheckBox("Cache vehicle static properties");
    cacheVehicleStaticPropsCheck.setSelected(config.isCacheVehicleStaticProps());
    grid.add(cacheVehicleStaticPropsCheck, 0, row++, 2, 1);

    grid.add(new Label("Next TLS update period (ticks):"), 0, row);
    nextTlsInfoUpdatePeriodField = new TextField(String.valueOf(config.getNextTlsInfoUpdatePeriod()));
    grid.add(nextTlsInfoUpdatePeriodField, 1, row++);

    grid.add(new Label("Vehicle color update period (ticks):"), 0, row);
    vehicleColorUpdatePeriodField = new TextField(String.valueOf(config.getVehicleColorUpdatePeriod()));
    grid.add(vehicleColorUpdatePeriodField, 1, row++);

    // --- 8. Emissions aggregation ---
    grid.add(sectionLabel("Emissions aggregation"), 0, row++, 2, 1);

    grid.add(new Label("Emissions update period (ticks):"), 0, row);
    emissionUpdatePeriodField = new TextField(String.valueOf(config.getEmissionUpdatePeriodTicks()));
    grid.add(emissionUpdatePeriodField, 1, row++);

    aggregateEmissionsByVehiclesCheck = new CheckBox("Aggregate emissions by vehicles");
    aggregateEmissionsByVehiclesCheck.setSelected(config.isAggregateEmissionsByVehicles());
    grid.add(aggregateEmissionsByVehiclesCheck, 0, row++, 2, 1);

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
        List<String> errors = new ArrayList<>();

        // 1. Simulation / Time control
        Double stepLength = parseDoubleField(stepLengthField, "Step length (s)", config.getStepLengthSeconds(), errors);
        Integer tickSleep = parseIntField(tickSleepField, "Tick sleep (ms)", (int) config.getTickSleepMillis(), errors);
        Double maxSimTime = parseDoubleField(maxSimTimeField, "Max simulation time (s)", config.getMaxSimulationTime(), errors);
        Integer initialVehicles = parseIntField(initialRandomVehiclesField, "Initial random vehicles", config.getInitialRandomVehicles(), errors);

        // 3. Live vehicle spawning
        Integer liveSpawnPerTick = parseIntField(liveSpawnPerTickField, "Spawns per tick", config.getLiveSpawnPerTick(), errors);
        Double liveSpawnStart = parseDoubleField(liveSpawnStartField, "Spawn start time (s)", config.getLiveSpawnStartTime(), errors);
        Double liveSpawnEnd = parseDoubleField(liveSpawnEndField, "Spawn end time (s)", config.getLiveSpawnEndTime(), errors);
        Integer liveSpawnEveryTicks = parseIntField(liveSpawnEveryTicksField, "Spawn every n ticks", config.getLiveSpawnEveryTicks(), errors);
        Integer maxLiveVehicles = parseIntField(maxLiveVehiclesField, "Max live vehicles", config.getMaxLiveVehicles(), errors);

        // 4. Vehicle type distribution
        Double probCar = parseDoubleField(probCarField, "P(Car)", config.getProbCar(), errors);
        Double probBus = parseDoubleField(probBusField, "P(Bus)", config.getProbBus(), errors);
        Double probTruck = parseDoubleField(probTruckField, "P(Truck)", config.getProbTruck(), errors);
        Double probTaxi = parseDoubleField(probTaxiField, "P(Taxi)", config.getProbTaxi(), errors);
        Double probEmergency = parseDoubleField(probEmergencyField, "P(Emergency)", config.getProbEmergency(), errors);

        // 5. Traffic light control
        Integer userLockTicks = parseIntField(userLockTicksField, "User lock ticks", config.getUserLockTicks(), errors);
    String tlStrategy = tlStrategyCombo.getValue() != null
        ? tlStrategyCombo.getValue().trim()
        : config.getTlStrategy();
        Integer minGreen = parseIntField(minGreenField, "Min green (ticks)", config.getMinGreenTicks(), errors);
        Integer maxGreen = parseIntField(maxGreenField, "Max green (ticks)", config.getMaxGreenTicks(), errors);
        Double randomTlProb = parseDoubleField(randomTlProbField, "Random switch p", config.getRandomTlSwitchProbability(), errors);
        Integer maxRed = parseIntField(maxRedTicksField, "Max red (ticks)", config.getMaxRedTicks(), errors);
        Integer hysteresis = parseIntField(hysteresisField, "Hysteresis", config.getHysteresis(), errors);
        Double queueSpeedThreshold = parseDoubleField(queueSpeedThresholdField, "Queue speed threshold (m/s)", config.getQueueSpeedThreshold(), errors);
        Double maxQueueDistance = parseDoubleField(maxQueueDistanceField, "Max queue distance (m)", config.getMaxQueueDistance(), errors);
        Double emergencyBoostFactor = parseDoubleField(emergencyBoostFactorField, "Emergency boost factor", config.getEmergencyBoostFactor(), errors);
        Integer minQueueForSwitch = parseIntField(minQueueForSwitchField, "Min queue for switch", config.getMinQueueForSwitch(), errors);

    Integer nextTlsInfoPeriod = parseIntField(nextTlsInfoUpdatePeriodField, "Next TLS update period", config.getNextTlsInfoUpdatePeriod(), errors);
    Integer vehicleColorPeriod = parseIntField(vehicleColorUpdatePeriodField, "Vehicle color update period", config.getVehicleColorUpdatePeriod(), errors);
    Integer emissionUpdatePeriod = parseIntField(emissionUpdatePeriodField, "Emissions update period", config.getEmissionUpdatePeriodTicks(), errors);

        if (!errors.isEmpty()) {
            showValidationErrors(errors);
            return false;
        }

        config.setStepLengthSeconds(stepLength);
        config.adjustTickSleepMillisFixed(tickSleep);
        config.setMaxSimulationTime(maxSimTime);
        config.setInitialRandomVehicles(initialVehicles);

        config.setLiveSpawnPerTick(liveSpawnPerTick);
        config.setLiveSpawnStartTime(liveSpawnStart);
        config.setLiveSpawnEndTime(liveSpawnEnd);
        config.setLiveSpawnEveryTicks(liveSpawnEveryTicks);
        config.setMaxLiveVehicles(maxLiveVehicles);

        config.setProbCar(probCar);
        config.setProbBus(probBus);
        config.setProbTruck(probTruck);
        config.setProbTaxi(probTaxi);
        config.setProbEmergency(probEmergency);

        config.setUserLockTicks(userLockTicks);
        config.setTlStrategy(tlStrategy);
        config.setMinGreenTicks(minGreen);
        config.setMaxGreenTicks(maxGreen);
        config.setRandomTlSwitchProbability(randomTlProb);
        config.setMaxRedTicks(maxRed);
        config.setHysteresis(hysteresis);
        config.setQueueSpeedThreshold(queueSpeedThreshold);
        config.setMaxQueueDistance(maxQueueDistance);
        config.setEmergencyPriorityEnabled(emergencyPriorityEnabledCheck.isSelected());
        config.setEmergencyBoostFactor(emergencyBoostFactor);
        config.setMinQueueForSwitch(minQueueForSwitch);
        config.setLogPhaseLaneMapping(logPhaseLaneMappingCheck.isSelected());

        // 6. Logging / Debug
        config.setLogTrafficLightDecisions(logTrafficLightDecisionsCheck.isSelected());
        config.setLogTlsStatesPerTick(logTlsStatesPerTickCheck.isSelected());
        config.setLogVehicleCountPerTick(logVehicleCountPerTickCheck.isSelected());
        config.setLogVehicleDetails(logVehicleDetailsCheck.isSelected());
        config.setLogLiveSpawning(logLiveSpawningCheck.isSelected());
        config.setLogConfigChanges(logConfigChangesCheck.isSelected());

    config.setCacheVehicleStaticProps(cacheVehicleStaticPropsCheck.isSelected());
    config.setNextTlsInfoUpdatePeriod(nextTlsInfoPeriod);
    config.setVehicleColorUpdatePeriod(vehicleColorPeriod);
    config.setEmissionUpdatePeriodTicks(emissionUpdatePeriod);
    config.setAggregateEmissionsByVehicles(aggregateEmissionsByVehiclesCheck.isSelected());

        if (config.isLogConfigChanges()) {
            SimulationGUI gui = SimulationGUI.getGUI();
            if (gui != null) {
                gui.addLog("✅ Settings updated from Simulation Settings.");
            }
        }

        return true;
    }

    private Integer parseIntField(TextField field, String label, int fallback, List<String> errors) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            errors.add(label + " must be an integer.");
            return null;
        }
    }

    private Double parseDoubleField(TextField field, String label, double fallback, List<String> errors) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        text = text.replace(',', '.');
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            errors.add(label + " must be a number.");
            return null;
        }
    }

    private void showValidationErrors(List<String> errors) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(getOwner());
        alert.setTitle("Invalid settings");
        alert.setHeaderText("Please fix the highlighted values");
        alert.setContentText(String.join("\n", errors));
        alert.showAndWait();
    }
}
