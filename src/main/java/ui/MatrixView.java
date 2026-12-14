package ui;

import core.Matrix;
import core.NumberFormatter;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/** Read-only rendering of a matrix with brackets and an optional augmented divider. */
public class MatrixView extends HBox {

    public MatrixView(Matrix m, NumberFormatter.Mode mode, int decimals, int dividerColumn) {
        getStyleClass().add("matrix-view");
        setAlignment(Pos.CENTER_LEFT);

        Region left = new Region();
        left.getStyleClass().add("matrix-bracket");

        GridPane grid = new GridPane();
        for (int r = 0; r < m.getRows(); r++) {
            for (int c = 0; c < m.getCols(); c++) {
                Label l = new Label(NumberFormatter.format(m.get(r, c), mode, decimals));
                l.getStyleClass().add("matrix-view-cell");
                l.setMaxWidth(Double.MAX_VALUE);
                if (c == dividerColumn) {
                    l.getStyleClass().add("augmented-divider");
                }
                grid.add(l, c, r);
            }
        }

        Region right = new Region();
        right.getStyleClass().addAll("matrix-bracket", "matrix-bracket-right");

        getChildren().addAll(left, grid, right);
    }
}
