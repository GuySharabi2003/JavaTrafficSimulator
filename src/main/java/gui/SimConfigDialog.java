package gui;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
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
    private Slider probCarSlider;
    private Slider probBusSlider;
    private Slider probTruckSlider;
    private Slider probTaxiSlider;
    private Slider probEmergencySlider;
    private Label probCarValueLabel;
    private Label probBusValueLabel;
    private Label probTruckValueLabel;
    private Label probTaxiValueLabel;
    private Label probEmergencyValueLabel;
    private boolean updatingProbSliders = false;

    // --- 5. Traffic light control ---
    private TextField userLockTicksField;
    private ComboBox<String> tlStrategyCombo;
    private TextField minGreenField;
    private TextField maxGreenField;
    private TextField randomTlProbField;
    private TextField maxRedTicksField;
    private TextField yellowMaxTicksField;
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

    // --- 9. Dashboard refresh ---
    private TextField dashboardRefreshPeriodField;
    private TextField dashboardTopRefreshPeriodField;
    private TextField dashboardMidRefreshPeriodField;
    private TextField dashboardBottomRefreshPeriodField;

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

        var timeSection = SimConfigDialogSections.buildTimeSection(grid, row, config);
        stepLengthField = timeSection.stepLengthField();
        tickSleepField = timeSection.tickSleepField();
        maxSimTimeField = timeSection.maxSimTimeField();
        initialRandomVehiclesField = timeSection.initialRandomVehiclesField();
        row = timeSection.nextRow();

        var liveSpawnSection = SimConfigDialogSections.buildLiveSpawnSection(grid, row, config);
        liveSpawnPerTickField = liveSpawnSection.liveSpawnPerTickField();
        liveSpawnStartField = liveSpawnSection.liveSpawnStartField();
        liveSpawnEndField = liveSpawnSection.liveSpawnEndField();
        liveSpawnEveryTicksField = liveSpawnSection.liveSpawnEveryTicksField();
        maxLiveVehiclesField = liveSpawnSection.maxLiveVehiclesField();
        row = liveSpawnSection.nextRow();

        var vehicleTypeSection = SimConfigDialogSections.buildVehicleTypeSection(grid, row, config);
        probCarSlider = vehicleTypeSection.probCarSlider();
        probBusSlider = vehicleTypeSection.probBusSlider();
        probTruckSlider = vehicleTypeSection.probTruckSlider();
        probTaxiSlider = vehicleTypeSection.probTaxiSlider();
        probEmergencySlider = vehicleTypeSection.probEmergencySlider();
        probCarValueLabel = vehicleTypeSection.probCarValueLabel();
        probBusValueLabel = vehicleTypeSection.probBusValueLabel();
        probTruckValueLabel = vehicleTypeSection.probTruckValueLabel();
        probTaxiValueLabel = vehicleTypeSection.probTaxiValueLabel();
        probEmergencyValueLabel = vehicleTypeSection.probEmergencyValueLabel();
        row = vehicleTypeSection.nextRow();

        attachProbabilityListener(probCarSlider);
        attachProbabilityListener(probBusSlider);
        attachProbabilityListener(probTruckSlider);
        attachProbabilityListener(probTaxiSlider);
        attachProbabilityListener(probEmergencySlider);
        normalizeProbabilitySliders(probCarSlider);

        var trafficLightSection = SimConfigDialogSections.buildTrafficLightSection(grid, row, config);
        userLockTicksField = trafficLightSection.userLockTicksField();
        tlStrategyCombo = trafficLightSection.tlStrategyCombo();
        minGreenField = trafficLightSection.minGreenField();
        maxGreenField = trafficLightSection.maxGreenField();
        randomTlProbField = trafficLightSection.randomTlProbField();
        maxRedTicksField = trafficLightSection.maxRedTicksField();
        yellowMaxTicksField = trafficLightSection.yellowMaxTicksField();
        hysteresisField = trafficLightSection.hysteresisField();
        queueSpeedThresholdField = trafficLightSection.queueSpeedThresholdField();
        maxQueueDistanceField = trafficLightSection.maxQueueDistanceField();
        emergencyPriorityEnabledCheck = trafficLightSection.emergencyPriorityEnabledCheck();
        emergencyBoostFactorField = trafficLightSection.emergencyBoostFactorField();
        minQueueForSwitchField = trafficLightSection.minQueueForSwitchField();
        logPhaseLaneMappingCheck = trafficLightSection.logPhaseLaneMappingCheck();
        row = trafficLightSection.nextRow();

        var loggingSection = SimConfigDialogSections.buildLoggingSection(grid, row, config);
        logTrafficLightDecisionsCheck = loggingSection.logTrafficLightDecisionsCheck();
        logTlsStatesPerTickCheck = loggingSection.logTlsStatesPerTickCheck();
        logVehicleCountPerTickCheck = loggingSection.logVehicleCountPerTickCheck();
        logVehicleDetailsCheck = loggingSection.logVehicleDetailsCheck();
        logLiveSpawningCheck = loggingSection.logLiveSpawningCheck();
        logConfigChangesCheck = loggingSection.logConfigChangesCheck();
        row = loggingSection.nextRow();

        var performanceSection = SimConfigDialogSections.buildPerformanceSection(grid, row, config);
        cacheVehicleStaticPropsCheck = performanceSection.cacheVehicleStaticPropsCheck();
        nextTlsInfoUpdatePeriodField = performanceSection.nextTlsInfoUpdatePeriodField();
        vehicleColorUpdatePeriodField = performanceSection.vehicleColorUpdatePeriodField();
        row = performanceSection.nextRow();

        var emissionsSection = SimConfigDialogSections.buildEmissionsSection(grid, row, config);
        emissionUpdatePeriodField = emissionsSection.emissionUpdatePeriodField();
        aggregateEmissionsByVehiclesCheck = emissionsSection.aggregateEmissionsByVehiclesCheck();
        row = emissionsSection.nextRow();

        var dashboardRefreshSection = SimConfigDialogSections.buildDashboardRefreshSection(grid, row, config);
        dashboardRefreshPeriodField = dashboardRefreshSection.dashboardRefreshPeriodField();
        dashboardTopRefreshPeriodField = dashboardRefreshSection.dashboardTopRefreshPeriodField();
        dashboardMidRefreshPeriodField = dashboardRefreshSection.dashboardMidRefreshPeriodField();
        dashboardBottomRefreshPeriodField = dashboardRefreshSection.dashboardBottomRefreshPeriodField();
        row = dashboardRefreshSection.nextRow();

        // Buttons
        Button okBtn = new Button("OK");
        Button cancelBtn = new Button("Cancel");

        okBtn.setOnAction(e -> {
            if (applyChanges()) {
                // Always reconfigure to ensure the selected strategy is applied
                var controller = SimulationGUI.getController();
                if (controller != null) {
                    controller.reconfigureTlController();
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
     * Attaches a listener to normalize probability sliders when one changes.
     *
     * @param slider slider to observe
     */
    private void attachProbabilityListener(Slider slider) {
        slider.valueProperty().addListener((obs, oldV, newV) -> normalizeProbabilitySliders(slider));
    }

    /**
     * Normalizes all probability sliders so their sum remains 1.0.
     *
     * @param changed slider that triggered the update
     */
    private void normalizeProbabilitySliders(Slider changed) {
        if (updatingProbSliders) {
            return;
        }
        updatingProbSliders = true;
        try {
            List<Slider> sliders = List.of(
                    probCarSlider,
                    probBusSlider,
                    probTruckSlider,
                    probTaxiSlider,
                    probEmergencySlider);
            double changedValue = clamp01(changed.getValue());
            changed.setValue(changedValue);

            double remaining = Math.max(0.0, 1.0 - changedValue);
            double othersSum = 0.0;
            for (Slider slider : sliders) {
                if (slider != changed) {
                    othersSum += slider.getValue();
                }
            }

            int othersCount = sliders.size() - 1;
            if (othersCount > 0) {
                if (othersSum <= 0.0) {
                    double even = remaining / othersCount;
                    for (Slider slider : sliders) {
                        if (slider != changed) {
                            slider.setValue(even);
                        }
                    }
                } else {
                    double scale = remaining / othersSum;
                    for (Slider slider : sliders) {
                        if (slider != changed) {
                            slider.setValue(clamp01(slider.getValue() * scale));
                        }
                    }
                }
            }

            updateProbabilityLabels();
        } finally {
            updatingProbSliders = false;
        }
    }

    /**
     * Updates the displayed probability labels next to the sliders.
     */
    private void updateProbabilityLabels() {
        probCarValueLabel.setText(String.format("%.2f", probCarSlider.getValue()));
        probBusValueLabel.setText(String.format("%.2f", probBusSlider.getValue()));
        probTruckValueLabel.setText(String.format("%.2f", probTruckSlider.getValue()));
        probTaxiValueLabel.setText(String.format("%.2f", probTaxiSlider.getValue()));
        probEmergencyValueLabel.setText(String.format("%.2f", probEmergencySlider.getValue()));
    }

    /**
     * Clamps a value into the [0,1] range.
     *
     * @param value input value
     * @return clamped value
     */
    private double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * Reads all input fields and writes the values back into the SimConfig object.
     * If any value cannot be parsed, no changes are applied and false is returned.
     *
     * @return true if all values were parsed and stored successfully, false
     *         otherwise.
     */
    private boolean applyChanges() {
        List<String> errors = new ArrayList<>();

        // Capture old values for change tracking
        double oldStepLength = config.getStepLengthSeconds();
        long oldTickSleep = config.getTickSleepMillis();
        double oldMaxSimTime = config.getMaxSimulationTime();
        int oldInitialVehicles = config.getInitialRandomVehicles();

        int oldLiveSpawnPerTick = config.getLiveSpawnPerTick();
        double oldLiveSpawnStart = config.getLiveSpawnStartTime();
        double oldLiveSpawnEnd = config.getLiveSpawnEndTime();
        int oldLiveSpawnEvery = config.getLiveSpawnEveryTicks();
        int oldMaxLiveVehicles = config.getMaxLiveVehicles();

        double oldProbCar = config.getProbCar();
        double oldProbBus = config.getProbBus();
        double oldProbTruck = config.getProbTruck();
        double oldProbTaxi = config.getProbTaxi();
        double oldProbEmergency = config.getProbEmergency();

        int oldUserLockTicks = config.getUserLockTicks();
        String oldTlStrategy = config.getTlStrategy();
        int oldMinGreen = config.getMinGreenTicks();
        int oldMaxGreen = config.getMaxGreenTicks();
        double oldRandomTlProb = config.getRandomTlSwitchProbability();
        int oldMaxRed = config.getMaxRedTicks();
        int oldYellowMax = config.getYellowMaxTicks();
        int oldHysteresis = config.getHysteresis();
        double oldQueueSpeedThreshold = config.getQueueSpeedThreshold();
        double oldMaxQueueDistance = config.getMaxQueueDistance();
        boolean oldEmergencyEnabled = config.isEmergencyPriorityEnabled();
        double oldEmergencyBoost = config.getEmergencyBoostFactor();
        int oldMinQueueForSwitch = config.getMinQueueForSwitch();
        boolean oldLogPhaseLaneMapping = config.isLogPhaseLaneMapping();

        boolean oldLogTrafficLightDecisions = config.isLogTrafficLightDecisions();
        boolean oldLogTlsStatesPerTick = config.isLogTlsStatesPerTick();
        boolean oldLogVehicleCountPerTick = config.isLogVehicleCountPerTick();
        boolean oldLogVehicleDetails = config.isLogVehicleDetails();
        boolean oldLogLiveSpawning = config.isLogLiveSpawning();
        boolean oldLogConfigChanges = config.isLogConfigChanges();

        boolean oldCacheVehicleStaticProps = config.isCacheVehicleStaticProps();
        int oldNextTlsInfoPeriod = config.getNextTlsInfoUpdatePeriod();
        int oldVehicleColorPeriod = config.getVehicleColorUpdatePeriod();
        int oldEmissionUpdatePeriod = config.getEmissionUpdatePeriodTicks();
        boolean oldAggregateEmissions = config.isAggregateEmissionsByVehicles();

        int oldDashboardRefresh = config.getDashboardRefreshPeriodTicks();
        int oldDashboardTopRefresh = config.getDashboardTopRefreshPeriodTicks();
        int oldDashboardMidRefresh = config.getDashboardMidRefreshPeriodTicks();
        int oldDashboardBottomRefresh = config.getDashboardBottomRefreshPeriodTicks();

        // 1. Simulation / Time control
        Double stepLength = parseDoubleField(stepLengthField, "Step length (s)", config.getStepLengthSeconds(), errors);
        Integer tickSleep = parseIntField(tickSleepField, "Tick sleep (ms)", (int) config.getTickSleepMillis(), errors);
        Double maxSimTime = parseDoubleField(maxSimTimeField, "Max simulation time (s)", config.getMaxSimulationTime(),
                errors);
        Integer initialVehicles = parseIntField(initialRandomVehiclesField, "Initial random vehicles",
                config.getInitialRandomVehicles(), errors);

        // 3. Live vehicle spawning
        Integer liveSpawnPerTick = parseIntField(liveSpawnPerTickField, "Spawns per tick", config.getLiveSpawnPerTick(),
                errors);
        Double liveSpawnStart = parseDoubleField(liveSpawnStartField, "Spawn start time (s)",
                config.getLiveSpawnStartTime(), errors);
        Double liveSpawnEnd = parseDoubleField(liveSpawnEndField, "Spawn end time (s)", config.getLiveSpawnEndTime(),
                errors);
        Integer liveSpawnEveryTicks = parseIntField(liveSpawnEveryTicksField, "Spawn every n ticks",
                config.getLiveSpawnEveryTicks(), errors);
        Integer maxLiveVehicles = parseIntField(maxLiveVehiclesField, "Max live vehicles", config.getMaxLiveVehicles(),
                errors);

        // 4. Vehicle type distribution
        Double probCar = probCarSlider.getValue();
        Double probBus = probBusSlider.getValue();
        Double probTruck = probTruckSlider.getValue();
        Double probTaxi = probTaxiSlider.getValue();
        Double probEmergency = probEmergencySlider.getValue();

        // 5. Traffic light control
        Integer userLockTicks = parseIntField(userLockTicksField, "User lock ticks", config.getUserLockTicks(), errors);
        String tlStrategy = tlStrategyCombo.getValue() != null
                ? tlStrategyCombo.getValue().trim()
                : config.getTlStrategy();
        Integer minGreen = parseIntField(minGreenField, "Min green (ticks)", config.getMinGreenTicks(), errors);
        Integer maxGreen = parseIntField(maxGreenField, "Max green (ticks)", config.getMaxGreenTicks(), errors);
        Double randomTlProb = parseDoubleField(randomTlProbField, "Random switch p",
                config.getRandomTlSwitchProbability(), errors);
        Integer maxRed = parseIntField(maxRedTicksField, "Max red (ticks)", config.getMaxRedTicks(), errors);
        Integer yellowMax = parseIntField(yellowMaxTicksField, "Yellow max (ticks)", config.getYellowMaxTicks(),
                errors);
        Integer hysteresis = parseIntField(hysteresisField, "Hysteresis", config.getHysteresis(), errors);
        Double queueSpeedThreshold = parseDoubleField(queueSpeedThresholdField, "Queue speed threshold (m/s)",
                config.getQueueSpeedThreshold(), errors);
        Double maxQueueDistance = parseDoubleField(maxQueueDistanceField, "Max queue distance (m)",
                config.getMaxQueueDistance(), errors);
        Double emergencyBoostFactor = parseDoubleField(emergencyBoostFactorField, "Emergency boost factor",
                config.getEmergencyBoostFactor(), errors);
        Integer minQueueForSwitch = parseIntField(minQueueForSwitchField, "Min queue for switch",
                config.getMinQueueForSwitch(), errors);

        Integer nextTlsInfoPeriod = parseIntField(nextTlsInfoUpdatePeriodField, "Next TLS update period",
                config.getNextTlsInfoUpdatePeriod(), errors);
        Integer vehicleColorPeriod = parseIntField(vehicleColorUpdatePeriodField, "Vehicle color update period",
                config.getVehicleColorUpdatePeriod(), errors);
        Integer emissionUpdatePeriod = parseIntField(emissionUpdatePeriodField, "Emissions update period",
                config.getEmissionUpdatePeriodTicks(), errors);
        Integer dashboardRefreshPeriod = parseIntField(dashboardRefreshPeriodField, "Dashboard overall refresh",
                config.getDashboardRefreshPeriodTicks(), errors);
        Integer dashboardTopRefreshPeriod = parseIntField(dashboardTopRefreshPeriodField, "Dashboard top refresh",
                config.getDashboardTopRefreshPeriodTicks(), errors);
        Integer dashboardMidRefreshPeriod = parseIntField(dashboardMidRefreshPeriodField, "Dashboard mid refresh",
                config.getDashboardMidRefreshPeriodTicks(), errors);
        Integer dashboardBottomRefreshPeriod = parseIntField(dashboardBottomRefreshPeriodField,
                "Dashboard bottom refresh", config.getDashboardBottomRefreshPeriodTicks(), errors);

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
        config.setYellowMaxTicks(yellowMax);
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
        config.setDashboardRefreshPeriodTicks(dashboardRefreshPeriod);
        config.setDashboardTopRefreshPeriodTicks(dashboardTopRefreshPeriod);
        config.setDashboardMidRefreshPeriodTicks(dashboardMidRefreshPeriod);
        config.setDashboardBottomRefreshPeriodTicks(dashboardBottomRefreshPeriod);

        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            List<String> changes = new ArrayList<>();

            addChange(changes, "Step length (s)", oldStepLength, config.getStepLengthSeconds());
            addChange(changes, "Tick sleep (ms)", oldTickSleep, config.getTickSleepMillis());
            addChange(changes, "Max sim time (s)", oldMaxSimTime, config.getMaxSimulationTime());
            addChange(changes, "Initial vehicles", oldInitialVehicles, config.getInitialRandomVehicles());

            addChange(changes, "Live spawn per tick", oldLiveSpawnPerTick, config.getLiveSpawnPerTick());
            addChange(changes, "Live spawn start (s)", oldLiveSpawnStart, config.getLiveSpawnStartTime());
            addChange(changes, "Live spawn end (s)", oldLiveSpawnEnd, config.getLiveSpawnEndTime());
            addChange(changes, "Live spawn every (ticks)", oldLiveSpawnEvery, config.getLiveSpawnEveryTicks());
            addChange(changes, "Max live vehicles", oldMaxLiveVehicles, config.getMaxLiveVehicles());

            addChange(changes, "P(Car)", oldProbCar, config.getProbCar());
            addChange(changes, "P(Bus)", oldProbBus, config.getProbBus());
            addChange(changes, "P(Truck)", oldProbTruck, config.getProbTruck());
            addChange(changes, "P(Taxi)", oldProbTaxi, config.getProbTaxi());
            addChange(changes, "P(Emergency)", oldProbEmergency, config.getProbEmergency());

            addChange(changes, "User lock ticks", oldUserLockTicks, config.getUserLockTicks());
            addChange(changes, "TL strategy", oldTlStrategy, config.getTlStrategy());
            addChange(changes, "Min green (ticks)", oldMinGreen, config.getMinGreenTicks());
            addChange(changes, "Max green (ticks)", oldMaxGreen, config.getMaxGreenTicks());
            addChange(changes, "Random switch p", oldRandomTlProb, config.getRandomTlSwitchProbability());
            addChange(changes, "Max red (ticks)", oldMaxRed, config.getMaxRedTicks());
            addChange(changes, "Yellow max (ticks)", oldYellowMax, config.getYellowMaxTicks());
            addChange(changes, "Hysteresis", oldHysteresis, config.getHysteresis());
            addChange(changes, "Queue speed threshold", oldQueueSpeedThreshold, config.getQueueSpeedThreshold());
            addChange(changes, "Max queue distance", oldMaxQueueDistance, config.getMaxQueueDistance());
            addChange(changes, "Emergency priority", oldEmergencyEnabled, config.isEmergencyPriorityEnabled());
            addChange(changes, "Emergency boost factor", oldEmergencyBoost, config.getEmergencyBoostFactor());
            addChange(changes, "Min queue for switch", oldMinQueueForSwitch, config.getMinQueueForSwitch());
            addChange(changes, "Log phase-lane mapping", oldLogPhaseLaneMapping, config.isLogPhaseLaneMapping());

            addChange(changes, "Log TL decisions", oldLogTrafficLightDecisions, config.isLogTrafficLightDecisions());
            addChange(changes, "Log TLS states/tick", oldLogTlsStatesPerTick, config.isLogTlsStatesPerTick());
            addChange(changes, "Log vehicle count/tick", oldLogVehicleCountPerTick, config.isLogVehicleCountPerTick());
            addChange(changes, "Log vehicle details", oldLogVehicleDetails, config.isLogVehicleDetails());
            addChange(changes, "Log live spawning", oldLogLiveSpawning, config.isLogLiveSpawning());
            addChange(changes, "Log config changes", oldLogConfigChanges, config.isLogConfigChanges());

            addChange(changes, "Cache vehicle static props", oldCacheVehicleStaticProps,
                    config.isCacheVehicleStaticProps());
            addChange(changes, "Next TLS update period", oldNextTlsInfoPeriod, config.getNextTlsInfoUpdatePeriod());
            addChange(changes, "Vehicle color period", oldVehicleColorPeriod, config.getVehicleColorUpdatePeriod());
            addChange(changes, "Emissions update period", oldEmissionUpdatePeriod,
                    config.getEmissionUpdatePeriodTicks());
            addChange(changes, "Aggregate emissions by vehicles", oldAggregateEmissions,
                    config.isAggregateEmissionsByVehicles());

            addChange(changes, "Dashboard refresh (overall)", oldDashboardRefresh,
                    config.getDashboardRefreshPeriodTicks());
            addChange(changes, "Dashboard refresh (top)", oldDashboardTopRefresh,
                    config.getDashboardTopRefreshPeriodTicks());
            addChange(changes, "Dashboard refresh (mid)", oldDashboardMidRefresh,
                    config.getDashboardMidRefreshPeriodTicks());
            addChange(changes, "Dashboard refresh (bottom)", oldDashboardBottomRefresh,
                    config.getDashboardBottomRefreshPeriodTicks());

            if (changes.isEmpty()) {
                gui.addLog("✅ Settings updated (no changes).");
            } else {
                gui.addLog("✅ Settings updated: " + String.join(" | ", changes));
            }
        }

        return true;
    }

    /**
     * Parses an integer field and collects validation errors.
     *
     * @param field    input field
     * @param label    field label for error messages
     * @param fallback fallback value when empty
     * @param errors   error list to append to
     * @return parsed integer or null when invalid
     */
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

    /**
     * Parses a double field and collects validation errors.
     *
     * @param field    input field
     * @param label    field label for error messages
     * @param fallback fallback value when empty
     * @param errors   error list to append to
     * @return parsed value or null when invalid
     */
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

    /**
     * Shows a modal dialog containing validation errors.
     *
     * @param errors validation errors to display
     */
    private void showValidationErrors(List<String> errors) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(getOwner());
        alert.setTitle("Invalid settings");
        alert.setHeaderText("Please fix the highlighted values");
        alert.setContentText(String.join("\n", errors));
        alert.showAndWait();
    }

    /**
     * Adds a formatted change entry if the value changed.
     *
     * @param changes  list of change descriptions
     * @param label    change label
     * @param oldValue previous value
     * @param newValue new value
     */
    private void addChange(List<String> changes, String label, Object oldValue, Object newValue) {
        if (!java.util.Objects.equals(oldValue, newValue)) {
            changes.add(label + ": " + oldValue + " → " + newValue);
        }
    }
}
