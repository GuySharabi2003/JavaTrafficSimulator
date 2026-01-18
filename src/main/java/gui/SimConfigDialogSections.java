package gui;

import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import sim.config.SimConfig;

/**
 * Helper builders for sections inside {@link SimConfigDialog}.
 */
public final class SimConfigDialogSections {

        private SimConfigDialogSections() {
        }

        record TimeSection(TextField stepLengthField,
                        TextField tickSleepField,
                        TextField maxSimTimeField,
                        TextField initialRandomVehiclesField,
                        int nextRow) {
        }

        record LiveSpawnSection(TextField liveSpawnPerTickField,
                        TextField liveSpawnStartField,
                        TextField liveSpawnEndField,
                        TextField liveSpawnEveryTicksField,
                        TextField maxLiveVehiclesField,
                        int nextRow) {
        }

        record VehicleTypeSection(Slider probCarSlider,
                        Slider probBusSlider,
                        Slider probTruckSlider,
                        Slider probTaxiSlider,
                        Slider probEmergencySlider,
                        Label probCarValueLabel,
                        Label probBusValueLabel,
                        Label probTruckValueLabel,
                        Label probTaxiValueLabel,
                        Label probEmergencyValueLabel,
                        int nextRow) {
        }

        record TrafficLightSection(TextField userLockTicksField,
                        ComboBox<String> tlStrategyCombo,
                        TextField minGreenField,
                        TextField maxGreenField,
                        TextField randomTlProbField,
                        TextField maxRedTicksField,
                        TextField yellowMaxTicksField,
                        TextField hysteresisField,
                        TextField queueSpeedThresholdField,
                        TextField maxQueueDistanceField,
                        CheckBox emergencyPriorityEnabledCheck,
                        TextField emergencyBoostFactorField,
                        TextField minQueueForSwitchField,
                        CheckBox logPhaseLaneMappingCheck,
                        int nextRow) {
        }

        record LoggingSection(CheckBox logTrafficLightDecisionsCheck,
                        CheckBox logTlsStatesPerTickCheck,
                        CheckBox logVehicleCountPerTickCheck,
                        CheckBox logVehicleDetailsCheck,
                        CheckBox logLiveSpawningCheck,
                        CheckBox logConfigChangesCheck,
                        int nextRow) {
        }

        record PerformanceSection(CheckBox cacheVehicleStaticPropsCheck,
                        TextField nextTlsInfoUpdatePeriodField,
                        TextField vehicleColorUpdatePeriodField,
                        int nextRow) {
        }

        record EmissionsSection(TextField emissionUpdatePeriodField,
                        CheckBox aggregateEmissionsByVehiclesCheck,
                        int nextRow) {
        }

        record DashboardRefreshSection(TextField dashboardRefreshPeriodField,
                        TextField dashboardTopRefreshPeriodField,
                        TextField dashboardMidRefreshPeriodField,
                        TextField dashboardBottomRefreshPeriodField,
                        int nextRow) {
        }

        static TimeSection buildTimeSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Simulation / Time"), 0, row++, 2, 1);

                grid.add(new Label("Step length (s):"), 0, row);
                TextField stepLengthField = new TextField(String.valueOf(config.getStepLengthSeconds()));
                stepLengthField.setEditable(false);
                grid.add(stepLengthField, 1, row++);

                grid.add(new Label("Tick sleep (ms):"), 0, row);
                TextField tickSleepField = new TextField(String.valueOf(config.getTickSleepMillis()));
                tickSleepField.setEditable(false);
                grid.add(tickSleepField, 1, row++);

                grid.add(new Label("Max simulation time (s, 0 = unlimited):"), 0, row);
                TextField maxSimTimeField = new TextField(String.valueOf(config.getMaxSimulationTime()));
                maxSimTimeField.setEditable(false);
                grid.add(maxSimTimeField, 1, row++);

                grid.add(new Label("Initial random vehicles:"), 0, row);
                TextField initialRandomVehiclesField = new TextField(String.valueOf(config.getInitialRandomVehicles()));
                initialRandomVehiclesField.setEditable(false);
                grid.add(initialRandomVehiclesField, 1, row++);

                return new TimeSection(stepLengthField, tickSleepField, maxSimTimeField, initialRandomVehiclesField,
                                row);
        }

        static LiveSpawnSection buildLiveSpawnSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Live vehicle spawning"), 0, row++, 2, 1);

                grid.add(new Label("Spawns per tick:"), 0, row);
                TextField liveSpawnPerTickField = new TextField(String.valueOf(config.getLiveSpawnPerTick()));
                grid.add(liveSpawnPerTickField, 1, row++);

                grid.add(new Label("Spawn start time (s):"), 0, row);
                TextField liveSpawnStartField = new TextField(String.valueOf(config.getLiveSpawnStartTime()));
                grid.add(liveSpawnStartField, 1, row++);

                grid.add(new Label("Spawn end time (s):"), 0, row);
                TextField liveSpawnEndField = new TextField(String.valueOf(config.getLiveSpawnEndTime()));
                grid.add(liveSpawnEndField, 1, row++);

                grid.add(new Label("Spawn every n ticks:"), 0, row);
                TextField liveSpawnEveryTicksField = new TextField(String.valueOf(config.getLiveSpawnEveryTicks()));
                grid.add(liveSpawnEveryTicksField, 1, row++);

                grid.add(new Label("Max live vehicles (0 = unlimited):"), 0, row);
                TextField maxLiveVehiclesField = new TextField(String.valueOf(config.getMaxLiveVehicles()));
                grid.add(maxLiveVehiclesField, 1, row++);

                return new LiveSpawnSection(liveSpawnPerTickField,
                                liveSpawnStartField,
                                liveSpawnEndField,
                                liveSpawnEveryTicksField,
                                maxLiveVehiclesField,
                                row);
        }

        static VehicleTypeSection buildVehicleTypeSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Vehicle type distribution"), 0, row++, 2, 1);

                grid.add(new Label("P(Car):"), 0, row);
                Slider probCarSlider = createProbabilitySlider(config.getProbCar());
                Label probCarValueLabel = new Label();
                grid.add(probabilityRow(probCarSlider, probCarValueLabel), 1, row++);

                grid.add(new Label("P(Bus):"), 0, row);
                Slider probBusSlider = createProbabilitySlider(config.getProbBus());
                Label probBusValueLabel = new Label();
                grid.add(probabilityRow(probBusSlider, probBusValueLabel), 1, row++);

                grid.add(new Label("P(Truck):"), 0, row);
                Slider probTruckSlider = createProbabilitySlider(config.getProbTruck());
                Label probTruckValueLabel = new Label();
                grid.add(probabilityRow(probTruckSlider, probTruckValueLabel), 1, row++);

                grid.add(new Label("P(Taxi):"), 0, row);
                Slider probTaxiSlider = createProbabilitySlider(config.getProbTaxi());
                Label probTaxiValueLabel = new Label();
                grid.add(probabilityRow(probTaxiSlider, probTaxiValueLabel), 1, row++);

                grid.add(new Label("P(Emergency):"), 0, row);
                Slider probEmergencySlider = createProbabilitySlider(config.getProbEmergency());
                Label probEmergencyValueLabel = new Label();
                grid.add(probabilityRow(probEmergencySlider, probEmergencyValueLabel), 1, row++);

                return new VehicleTypeSection(probCarSlider,
                                probBusSlider,
                                probTruckSlider,
                                probTaxiSlider,
                                probEmergencySlider,
                                probCarValueLabel,
                                probBusValueLabel,
                                probTruckValueLabel,
                                probTaxiValueLabel,
                                probEmergencyValueLabel,
                                row);
        }

        static TrafficLightSection buildTrafficLightSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Traffic light control"), 0, row++, 2, 1);

                grid.add(new Label("User lock ticks:"), 0, row);
                TextField userLockTicksField = new TextField(String.valueOf(config.getUserLockTicks()));
                grid.add(userLockTicksField, 1, row++);

                grid.add(new Label("Strategy:"), 0, row);
                ComboBox<String> tlStrategyCombo = new ComboBox<>();
                tlStrategyCombo.getItems().addAll("adaptive", "roundRobin", "random", "off");
                tlStrategyCombo.setValue(config.getTlStrategy());
                tlStrategyCombo.setMaxWidth(Double.MAX_VALUE);
                grid.add(tlStrategyCombo, 1, row++);

                grid.add(new Label("Min green (ticks):"), 0, row);
                TextField minGreenField = new TextField(String.valueOf(config.getMinGreenTicks()));
                grid.add(minGreenField, 1, row++);

                grid.add(new Label("Max green (ticks):"), 0, row);
                TextField maxGreenField = new TextField(String.valueOf(config.getMaxGreenTicks()));
                grid.add(maxGreenField, 1, row++);

                grid.add(new Label("Random switch p:"), 0, row);
                TextField randomTlProbField = new TextField(String.valueOf(config.getRandomTlSwitchProbability()));
                grid.add(randomTlProbField, 1, row++);

                grid.add(new Label("Max red (ticks):"), 0, row);
                TextField maxRedTicksField = new TextField(String.valueOf(config.getMaxRedTicks()));
                grid.add(maxRedTicksField, 1, row++);

                grid.add(new Label("Yellow max (ticks):"), 0, row);
                TextField yellowMaxTicksField = new TextField(String.valueOf(config.getYellowMaxTicks()));
                grid.add(yellowMaxTicksField, 1, row++);

                grid.add(new Label("Hysteresis:"), 0, row);
                TextField hysteresisField = new TextField(String.valueOf(config.getHysteresis()));
                grid.add(hysteresisField, 1, row++);

                grid.add(new Label("Queue speed threshold (m/s):"), 0, row);
                TextField queueSpeedThresholdField = new TextField(String.valueOf(config.getQueueSpeedThreshold()));
                grid.add(queueSpeedThresholdField, 1, row++);

                grid.add(new Label("Max queue distance (m):"), 0, row);
                TextField maxQueueDistanceField = new TextField(String.valueOf(config.getMaxQueueDistance()));
                grid.add(maxQueueDistanceField, 1, row++);

                CheckBox emergencyPriorityEnabledCheck = new CheckBox("Enable emergency priority");
                emergencyPriorityEnabledCheck.setSelected(config.isEmergencyPriorityEnabled());
                grid.add(emergencyPriorityEnabledCheck, 0, row++, 2, 1);

                grid.add(new Label("Emergency boost factor:"), 0, row);
                TextField emergencyBoostFactorField = new TextField(String.valueOf(config.getEmergencyBoostFactor()));
                grid.add(emergencyBoostFactorField, 1, row++);

                grid.add(new Label("Min queue for switch:"), 0, row);
                TextField minQueueForSwitchField = new TextField(String.valueOf(config.getMinQueueForSwitch()));
                grid.add(minQueueForSwitchField, 1, row++);

                CheckBox logPhaseLaneMappingCheck = new CheckBox("Log phase-lane mapping");
                logPhaseLaneMappingCheck.setSelected(config.isLogPhaseLaneMapping());
                grid.add(logPhaseLaneMappingCheck, 0, row++, 2, 1);

                return new TrafficLightSection(userLockTicksField,
                                tlStrategyCombo,
                                minGreenField,
                                maxGreenField,
                                randomTlProbField,
                                maxRedTicksField,
                                yellowMaxTicksField,
                                hysteresisField,
                                queueSpeedThresholdField,
                                maxQueueDistanceField,
                                emergencyPriorityEnabledCheck,
                                emergencyBoostFactorField,
                                minQueueForSwitchField,
                                logPhaseLaneMappingCheck,
                                row);
        }

        static LoggingSection buildLoggingSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Logging / Debug"), 0, row++, 2, 1);

                CheckBox logTrafficLightDecisionsCheck = new CheckBox("Log traffic light decisions");
                logTrafficLightDecisionsCheck.setSelected(config.isLogTrafficLightDecisions());
                grid.add(logTrafficLightDecisionsCheck, 0, row++, 2, 1);

                CheckBox logTlsStatesPerTickCheck = new CheckBox("Log TLS states per tick");
                logTlsStatesPerTickCheck.setSelected(config.isLogTlsStatesPerTick());
                grid.add(logTlsStatesPerTickCheck, 0, row++, 2, 1);

                CheckBox logVehicleCountPerTickCheck = new CheckBox("Log vehicle count per tick");
                logVehicleCountPerTickCheck.setSelected(config.isLogVehicleCountPerTick());
                grid.add(logVehicleCountPerTickCheck, 0, row++, 2, 1);

                CheckBox logVehicleDetailsCheck = new CheckBox("Log vehicle details");
                logVehicleDetailsCheck.setSelected(config.isLogVehicleDetails());
                grid.add(logVehicleDetailsCheck, 0, row++, 2, 1);

                CheckBox logLiveSpawningCheck = new CheckBox("Log live spawning");
                logLiveSpawningCheck.setSelected(config.isLogLiveSpawning());
                grid.add(logLiveSpawningCheck, 0, row++, 2, 1);

                CheckBox logConfigChangesCheck = new CheckBox("Log settings changes");
                logConfigChangesCheck.setSelected(config.isLogConfigChanges());
                grid.add(logConfigChangesCheck, 0, row++, 2, 1);

                return new LoggingSection(logTrafficLightDecisionsCheck,
                                logTlsStatesPerTickCheck,
                                logVehicleCountPerTickCheck,
                                logVehicleDetailsCheck,
                                logLiveSpawningCheck,
                                logConfigChangesCheck,
                                row);
        }

        static PerformanceSection buildPerformanceSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Performance / Caching"), 0, row++, 2, 1);

                CheckBox cacheVehicleStaticPropsCheck = new CheckBox("Cache vehicle static properties");
                cacheVehicleStaticPropsCheck.setSelected(config.isCacheVehicleStaticProps());
                grid.add(cacheVehicleStaticPropsCheck, 0, row++, 2, 1);

                grid.add(new Label("Next TLS update period (ticks):"), 0, row);
                TextField nextTlsInfoUpdatePeriodField = new TextField(
                                String.valueOf(config.getNextTlsInfoUpdatePeriod()));
                grid.add(nextTlsInfoUpdatePeriodField, 1, row++);

                grid.add(new Label("Vehicle color update period (ticks):"), 0, row);
                TextField vehicleColorUpdatePeriodField = new TextField(
                                String.valueOf(config.getVehicleColorUpdatePeriod()));
                grid.add(vehicleColorUpdatePeriodField, 1, row++);

                return new PerformanceSection(cacheVehicleStaticPropsCheck,
                                nextTlsInfoUpdatePeriodField,
                                vehicleColorUpdatePeriodField,
                                row);
        }

        static EmissionsSection buildEmissionsSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Emissions aggregation"), 0, row++, 2, 1);

                grid.add(new Label("Emissions update period (ticks):"), 0, row);
                TextField emissionUpdatePeriodField = new TextField(
                                String.valueOf(config.getEmissionUpdatePeriodTicks()));
                grid.add(emissionUpdatePeriodField, 1, row++);

                CheckBox aggregateEmissionsByVehiclesCheck = new CheckBox("Aggregate emissions by vehicles");
                aggregateEmissionsByVehiclesCheck.setSelected(config.isAggregateEmissionsByVehicles());
                grid.add(aggregateEmissionsByVehiclesCheck, 0, row++, 2, 1);

                return new EmissionsSection(emissionUpdatePeriodField, aggregateEmissionsByVehiclesCheck, row);
        }

        static DashboardRefreshSection buildDashboardRefreshSection(GridPane grid, int row, SimConfig config) {
                grid.add(sectionLabel("Dashboard refresh"), 0, row++, 2, 1);

                grid.add(new Label("Overall refresh period (ticks):"), 0, row);
                TextField dashboardRefreshPeriodField = new TextField(
                                String.valueOf(config.getDashboardRefreshPeriodTicks()));
                grid.add(dashboardRefreshPeriodField, 1, row++);

                grid.add(new Label("Top panel refresh (ticks):"), 0, row);
                TextField dashboardTopRefreshPeriodField = new TextField(
                                String.valueOf(config.getDashboardTopRefreshPeriodTicks()));
                grid.add(dashboardTopRefreshPeriodField, 1, row++);

                grid.add(new Label("Mid panel refresh (ticks):"), 0, row);
                TextField dashboardMidRefreshPeriodField = new TextField(
                                String.valueOf(config.getDashboardMidRefreshPeriodTicks()));
                grid.add(dashboardMidRefreshPeriodField, 1, row++);

                grid.add(new Label("Bottom panel refresh (ticks):"), 0, row);
                TextField dashboardBottomRefreshPeriodField = new TextField(
                                String.valueOf(config.getDashboardBottomRefreshPeriodTicks()));
                grid.add(dashboardBottomRefreshPeriodField, 1, row++);

                return new DashboardRefreshSection(dashboardRefreshPeriodField,
                                dashboardTopRefreshPeriodField,
                                dashboardMidRefreshPeriodField,
                                dashboardBottomRefreshPeriodField,
                                row);
        }

        /**
         * Creates a bold section label for the config dialog.
         *
         * @param text label text
         * @return configured label
         */
        private static Label sectionLabel(String text) {
                Label l = new Label(text);
                l.setStyle("-fx-font-weight: bold;");
                return l;
        }

        /**
         * Creates a probability slider in the [0,1] range.
         *
         * @param value initial value
         * @return configured slider
         */
        private static Slider createProbabilitySlider(double value) {
                Slider slider = new Slider(0.0, 1.0, clamp01(value));
                slider.setBlockIncrement(0.01);
                slider.setMajorTickUnit(0.25);
                slider.setShowTickMarks(false);
                slider.setShowTickLabels(false);
                slider.setMaxWidth(Double.MAX_VALUE);
                return slider;
        }

        /**
         * Creates a row for a probability slider and its numeric label.
         *
         * @param slider     probability slider
         * @param valueLabel label showing the numeric value
         * @return composed row
         */
        private static HBox probabilityRow(Slider slider, Label valueLabel) {
                valueLabel.setMinWidth(50);
                HBox box = new HBox(8, slider, valueLabel);
                box.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(slider, Priority.ALWAYS);
                return box;
        }

        /**
         * Clamps a value into the [0,1] range.
         *
         * @param value input value
         * @return clamped value
         */
        private static double clamp01(double value) {
                return Math.max(0.0, Math.min(1.0, value));
        }
}
