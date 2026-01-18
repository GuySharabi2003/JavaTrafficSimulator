package gui;

import java.util.List;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

/**
 * Overlay layer for highlighting one or more polylines (e.g. all lanes of a
 * selected edge) in purple.
 */
public class EdgeHighlightLayer extends Pane {
    private String selectedEdgeId;
    private List<List<Point2D>> selectedEdgePolylines;
    private final Canvas overlayCanvas;

    public EdgeHighlightLayer(double width, double height) {
        this.overlayCanvas = new Canvas(width, height);
        getChildren().add(overlayCanvas);
        setPickOnBounds(false);
        overlayCanvas.setMouseTransparent(true);
        widthProperty().addListener((obs, oldW, newW) -> overlayCanvas.setWidth(newW.doubleValue()));
        heightProperty().addListener((obs, oldH, newH) -> overlayCanvas.setHeight(newH.doubleValue()));
    }

    /**
     * Set the highlighted edge and its polylines (all lanes of the edge).
     */
    public void setSelectedEdge(String edgeId, List<List<Point2D>> polylines) {
        this.selectedEdgeId = edgeId;
        this.selectedEdgePolylines = polylines;
        redraw();
    }

    /**
     * Clears the current edge selection and removes the highlight.
     */
    public void clearSelection() {
        this.selectedEdgeId = null;
        this.selectedEdgePolylines = null;
        redraw();
    }

    /**
     * Redraws the highlight overlay based on the current selection.
     */
    public void redraw() {
        GraphicsContext gc = overlayCanvas.getGraphicsContext2D();
        double w = overlayCanvas.getWidth();
        double h = overlayCanvas.getHeight();
        gc.clearRect(0, 0, w, h);
        if (selectedEdgePolylines != null) {
            gc.setStroke(Color.web("#800080", 0.7)); // Lila, halbtransparent
            gc.setLineWidth(7.0);
            for (List<Point2D> polyline : selectedEdgePolylines) {
                if (polyline != null && polyline.size() > 1) {
                    for (int i = 0; i < polyline.size() - 1; i++) {
                        Point2D p1 = polyline.get(i);
                        Point2D p2 = polyline.get(i + 1);
                        gc.strokeLine(p1.getX(), p1.getY(), p2.getX(), p2.getY());
                    }
                }
            }
        }
    }
}
