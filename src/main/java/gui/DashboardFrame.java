package gui;

import javafx.geometry.Insets;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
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
    panelColumn.setPercentWidth(85);
    root.getColumnConstraints().add(panelColumn);

    ColumnConstraints sideColumn = new ColumnConstraints();
    sideColumn.setHgrow(Priority.NEVER);
    sideColumn.setPercentWidth(15);
    root.getColumnConstraints().add(sideColumn);


    // Add panels to grid
    root.add(topPanel.getRoot(), 0, 0, 1, 1);
    root.add(midPanel.getRoot(), 0, 1, 1, 1);
    root.add(bottomPanel.getRoot(), 0, 2, 1, 1);
}

public GridPane getRoot() {
    return root;
}
}
