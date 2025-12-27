package gui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
public class DashboardBottomPanel {
    
    private final HBox root;



    DashboardBottomPanel() {
        this.root = new HBox(20);
        // Set styles and padding for the root HBox
        root.getStyleClass().add("dashboard-background");
        root.setPadding(new Insets(10, 10, 10, 10));
        root.setAlignment(Pos.CENTER);
        
    }


    /**
     * Returns the root HBox containing the bottom panel components.
     * 
     * @return The root HBox.
     */
    public HBox getRoot() {
        return root;
    }




}
