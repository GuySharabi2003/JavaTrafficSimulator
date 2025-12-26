package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import sim.core.SimulationController;

public class DashboardFrame {


    private final GridPane root;
    private final DashboardTopPanel topPanel;
    private final DashboardMidPanel midPanel;
    private final DashboardBottomPanel bottomPanel; 
    private final SimulationViewModel viewModel;

    public DashboardFrame(SimulationController controller) {
        this.viewModel = new DefaultSimulationViewModel(controller);
        this.topPanel = new DashboardTopPanel(viewModel);
        this.midPanel = new DashboardMidPanel(viewModel);
        this.bottomPanel = new DashboardBottomPanel();

        // Root grid
        this.root = new GridPane();
        root.getStyleClass().add("root");
        root.setHgap(5);
        root.setVgap(5);
        root.setPadding(new Insets(5));

        // Define row constraints

        RowConstraints row1 = new RowConstraints();
        row1.setVgrow(Priority.ALWAYS);
        row1.setPercentHeight(30);
        root.getRowConstraints().add(row1);

        RowConstraints row2 = new RowConstraints();
        row2.setVgrow(Priority.ALWAYS);
        row2.setPercentHeight(40);
        root.getRowConstraints().add(row2);

        RowConstraints row3 = new RowConstraints();
        row3.setVgrow(Priority.ALWAYS);
        row3.setPercentHeight(30);
        root.getRowConstraints().add(row3);


        // Define column constraints
        ColumnConstraints panelColumn = new ColumnConstraints();
        panelColumn.setHgrow(Priority.ALWAYS);
        panelColumn.setPercentWidth(78.5);
        root.getColumnConstraints().add(panelColumn);

        ColumnConstraints sideColumn = new ColumnConstraints();
        sideColumn.setHgrow(Priority.NEVER);
        sideColumn.setPercentWidth(21.5);
        root.getColumnConstraints().add(sideColumn);



        //sidebar
        VBox sideBar = new VBox(30);
        sideBar.getStyleClass().add("sidebar");
        sideBar.setPadding(new Insets(12));

        // Close button
        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("close_button");
        closeBtn.setOnAction(e -> System.exit(0));
        HBox closeBox = new HBox(closeBtn);
        closeBox.setAlignment(Pos.TOP_RIGHT);

        // Optional dashboard switch (not wired yet)
        Button switchButton = new Button("🗺 Switch to Map View");
        switchButton.getStyleClass().add("switch_button");
        switchButton.setMaxWidth(Double.MAX_VALUE);
        switchButton.setOnAction(e -> {
            SimulationGUI.getGUI().switchToSimulationScene();
        });

        Button exportPDFButton = new Button("📄 Export Report as PDF");
        exportPDFButton.getStyleClass().add("export_button");
        exportPDFButton.setMaxWidth(Double.MAX_VALUE);
        exportPDFButton.setOnAction(e -> {
            
        });

        Button exportCSVButton = new Button("📊 Export Data as CSV"); 
        exportCSVButton.getStyleClass().add("export_button");
        exportCSVButton.setMaxWidth(Double.MAX_VALUE);
        exportCSVButton.setOnAction(e -> {
            
        });



        sideBar.getChildren().addAll(closeBox, switchButton, exportPDFButton, exportCSVButton);


        // Add panels to grid
        root.add(topPanel.getRoot(), 0, 0, 1, 1);
        root.add(midPanel.getRoot(), 0, 1, 1, 1);
        root.add(bottomPanel.getRoot(), 0, 2, 1, 1);
        root.add(sideBar, 1, 0, 1, 3);
    }

    public GridPane getRoot() {
        return root;
    }
    }
