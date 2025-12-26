package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
public class DashboardBottomPanel {
    
    private final HBox root;



    DashboardBottomPanel() {
        this.root = new HBox(20);
        // Set styles and padding for the root HBox
        root.getStyleClass().add("control_bar");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);
        
    }



    public HBox getRoot() {
        return root;
    }




}
