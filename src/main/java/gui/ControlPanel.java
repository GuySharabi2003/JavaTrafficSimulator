package gui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import sim.config.SimConfig;

/**
 * This class represents the bottom control bar of the simulation GUI.
 * It provides buttons to start, pause, step, or stop the simulation,
 * as well as controls to change the simulation speed and open settings.
 */
public class ControlPanel {

    private final SimulationViewModel viewModel;
    private final HBox root;
    private final Label statusValueLabel;
    private final Button pauseButton;
    private final Button startButton;
    private final Button stepButton;
    private final Button stopButton;
    private final Button speed100m;
    private final Button speed50m;
    private final Button speed100p;
    private final Button speed50p;
    private final TextField speedField;
    private final Button applySpeedBtn;
    private final Button settingsButton;
    private boolean startLocked = false;

    /**
     * Creates a new control panel that manages the given view model.
     * It builds all UI elements such as buttons and labels for controlling the
     * simulation.
     *
     * @param viewModel The view model that handles simulation logic.
     */
    public ControlPanel(SimulationViewModel viewModel) {
        this.viewModel = viewModel;
        this.root = new HBox(20);

        this.statusValueLabel = new Label("Stopped");
        this.pauseButton = new Button("Pause");
        this.stepButton = new Button("Step");
        this.stopButton = new Button("End");
        this.startButton = new Button("Start");
        this.speed100m = new Button("⏩⏩");
        this.speed50m = new Button("⏩");
        this.speed100p = new Button("⏪⏪");
        this.speed50p = new Button("⏪");
        this.speedField = new TextField();
        this.applySpeedBtn = new Button("Apply");
        this.settingsButton = new Button("Settings");

        SimulationGUI gui = SimulationGUI.getGUI();
        if (gui != null) {
            gui.initStatusLabel(statusValueLabel);
        }
        build();

        viewModel.addStateListener(this::updateButtonStates);
        viewModel.addSpeedChangeListener(this::updateSpeedButtonStates);
        updateButtonStates(); // Initial update

    }

    /**
     * Returns the main container of this control panel.
     * This is used to add the control panel to the main GUI layout.
     *
     * @return The root HBox that contains all control elements.
     */
    public HBox getRoot() {
        return root;
    }

    public void setStartLocked(boolean locked) {
        this.startLocked = locked;
        updateButtonStates();
    }

    /**
     * Builds and arranges all buttons, labels, and fields in the control panel.
     * Each button has its own event handler that interacts with the simulation.
     */
    private void build() {
        root.getStyleClass().add("control_bar");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);

        // Creates the main control buttons
        startButton.getStyleClass().add("start_button");
        startButton.setMinWidth(140);
        startButton.setOnAction(e -> {
            viewModel.startSimulationLoop();
            SimulationGUI gui = SimulationGUI.getGUI();
            if (gui != null) {
                gui.startSimulationLoop();
            }
            startButton.setDisable(true);
        });

        stepButton.getStyleClass().add("step_button");
        stepButton.setMinWidth(140);
        stepButton.setOnAction(e -> {
            viewModel.stepSimulation();
            pauseButton.setText("Resume");
        });

        pauseButton.getStyleClass().add("pause_button");
        pauseButton.setMinWidth(140);
        pauseButton.setOnAction(e -> {
            viewModel.pauseSimulation();
        });

        stopButton.getStyleClass().add("stop_button");
        stopButton.setMinWidth(140);
        stopButton.setOnAction(e -> {
            viewModel.stopSimulation();
        });

        HBox controlBtns = new HBox(10, startButton, stepButton, pauseButton, stopButton);
        controlBtns.setAlignment(Pos.CENTER);

        // Status display
        Label statusTextLabel = new Label("Status: ");
        statusTextLabel.getStyleClass().add("status_text");
        statusValueLabel.getStyleClass().add("status_value");
        HBox statusBox = new HBox(0, statusTextLabel, statusValueLabel);
        statusBox.getStyleClass().add("status_box");
        statusBox.setMinWidth(220);
        statusBox.setMaxWidth(220);
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPadding(new Insets(10, 40, 10, 40));

        // Speed control buttons
        speed100m.getStyleClass().add("speed_button");
        speed100m.setMinWidth(90);
        speed100m.setOnAction(e -> {
            viewModel.setSimulationSpeed(false, 100);
            updateSpeedButtonStates();
        });

        speed50m.getStyleClass().add("speed_button");
        speed50m.setMinWidth(90);
        speed50m.setOnAction(e -> {
            viewModel.setSimulationSpeed(false, 50);
            updateSpeedButtonStates();
        });

        speed100p.getStyleClass().add("speed_button");
        speed100p.setMinWidth(90);
        speed100p.setOnAction(e -> {
            viewModel.setSimulationSpeed(true, 100);
            updateSpeedButtonStates();
        });

        speed50p.getStyleClass().add("speed_button");
        speed50p.setMinWidth(90);
        speed50p.setOnAction(e -> {
            viewModel.setSimulationSpeed(true, 50);
            updateSpeedButtonStates();
        });

        // Text field for custom speed input
        speedField.setPromptText("Tickspeed (ms)");
        speedField.getStyleClass().add("speed_field");
        speedField.setMinWidth(140);
        speedField.setPrefWidth(180);

        applySpeedBtn.getStyleClass().add("speed_button");
        applySpeedBtn.setMinWidth(90);
        applySpeedBtn.setOnAction(e -> {
            String text = speedField.getText();
            try {
                int ms = Integer.parseInt(text);
                viewModel.setSimulationSpeedFixed(ms);
                updateSpeedButtonStates();
            } catch (NumberFormatException ex) {
                viewModel.log("Invalid tickspeed value: " + text);
            }
        });

        HBox speedBox = new HBox(8, speed100p, speed50p, speedField, applySpeedBtn, speed50m, speed100m);
        speedBox.setAlignment(Pos.CENTER);

        // Layout fillers to make elements centered
        HBox spacer1 = new HBox();
        HBox spacer2 = new HBox();
        HBox.setHgrow(spacer1, Priority.ALWAYS);
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        // Settings button
        settingsButton.getStyleClass().add("settings_button");
        settingsButton.setMinWidth(120);
        settingsButton.setOnAction(e -> {
            SimConfig config = SimulationGUI.getConfig();
            if (config == null) {
                viewModel.log("No SimConfig available.");
                return;
            }
            if (root.getScene() == null) {
                return;
            }
            javafx.stage.Window owner = root.getScene().getWindow();
            SimConfigDialog dialog = new SimConfigDialog(owner, config);
            dialog.showAndWait();
        });

        root.getChildren().addAll(controlBtns, spacer1, statusBox, speedBox, settingsButton, spacer2);
    }

    /**
     * Updates speed control button enabled states based on current tick delay.
     */
    private void updateSpeedButtonStates() {
        Platform.runLater(() -> {
            SimConfig config = SimulationGUI.getConfig();
            if (config != null) {
                long currentTickSleep = config.getTickSleepMillis();
                // Disable 100ms decrease button if tickSleep < 400ms (300ms minimum + 100ms)
                speed100m.setDisable(currentTickSleep < 400);
                // Disable 50ms decrease button if tickSleep < 350ms (300ms minimum + 50ms)
                speed50m.setDisable(currentTickSleep < 350);
            }
        });
    }

    /**
     * Updates control button states and status label based on view model state.
     */
    private void updateButtonStates() {
        Platform.runLater(() -> {
            boolean running = viewModel.isRunning();
            boolean stopped = viewModel.isStopped();
            boolean notStarted = viewModel.isNotStarted();
            boolean stepping = viewModel.isSteppingMode();

            // Update speed button states
            if (!stopped) {
                updateSpeedButtonStates();
            }

            // Remove all status style classes
            statusValueLabel.getStyleClass().removeAll("status_running", "status_paused", "status_stopped",
                    "status_stepping");

            if (notStarted) {
                startButton.setDisable(startLocked);
                pauseButton.setDisable(true);
                stepButton.setDisable(true);
                stopButton.setDisable(true);
                statusValueLabel.setText(startLocked ? "Preparing" : "Not Started");
                statusValueLabel.getStyleClass().add("status_stopped");
            } else if (stopped) {
                startButton.setDisable(true);
                pauseButton.setDisable(true);
                stepButton.setDisable(true);
                stopButton.setDisable(true);
                speed100m.setDisable(true);
                speed50m.setDisable(true);
                speed100p.setDisable(true);
                speed50p.setDisable(true);
                speedField.setDisable(true);
                applySpeedBtn.setDisable(true);
                settingsButton.setDisable(true);
                statusValueLabel.setText("Ended");
                statusValueLabel.getStyleClass().add("status_stopped");
            } else if (stepping) {
                startButton.setDisable(true);
                pauseButton.setDisable(false);
                pauseButton.setText("Resume");
                stepButton.setDisable(false);
                stopButton.setDisable(false);
                statusValueLabel.setText("Stepping");
                statusValueLabel.getStyleClass().add("status_stepping");
            } else if (running) {
                startButton.setDisable(true);
                pauseButton.setDisable(false);
                stepButton.setDisable(false);
                stopButton.setDisable(false);
                pauseButton.setText("Pause");
                statusValueLabel.setText("Running");
                statusValueLabel.getStyleClass().add("status_running");
            } else {
                pauseButton.setText("Resume");
                stepButton.setDisable(false);
                stopButton.setDisable(false);
                statusValueLabel.setText("Paused");
                statusValueLabel.getStyleClass().add("status_paused");
            }
        });
    }

}
