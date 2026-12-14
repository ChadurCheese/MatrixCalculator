package ui;

import core.Matrix;
import core.NumberFormatter;
import core.Operation;
import core.OperationResult;
import core.Step;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Optional;

public class MatrixDisplayPanel extends VBox {
    private final ToggleButton decimalToggle = new ToggleButton("Decimal");
    private final ToggleButton fractionToggle = new ToggleButton("Fraction");
    private final Spinner<Integer> decimalsSpinner = new Spinner<>(0, 10, 4);
    private final VBox body = new VBox(10);
    private final Button useAsA = new Button("Use as A");
    private final Button useAsB = new Button("Use as B");

    private OperationResult lastResult;
    private Runnable onUseAsA;
    private Runnable onUseAsB;

    public MatrixDisplayPanel() {
        getStyleClass().add("card");
        setSpacing(10);

        Label title = new Label("Result");
        title.getStyleClass().add("card-title");

        ToggleGroup group = new ToggleGroup();
        decimalToggle.setToggleGroup(group);
        fractionToggle.setToggleGroup(group);
        decimalToggle.getStyleClass().addAll("segment", "first");
        fractionToggle.getStyleClass().addAll("segment", "last");
        decimalToggle.setSelected(true);
        group.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null && old != null) old.setSelected(true);
        });
        group.selectedToggleProperty().addListener((o, old, now) -> {
            if (now != null) {
                decimalsSpinner.setDisable(now == fractionToggle);
                rerender();
            }
        });
        HBox segments = new HBox(decimalToggle, fractionToggle);

        MatrixInputPanel.configureIntSpinner(decimalsSpinner, false);
        decimalsSpinner.setPrefWidth(70);
        decimalsSpinner.valueProperty().addListener((o, a, b) -> rerender());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, segments, new Label("Decimals"), decimalsSpinner);
        header.setAlignment(Pos.CENTER_LEFT);

        body.setFillWidth(true);
        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        useAsA.setOnAction(e -> { if (onUseAsA != null) onUseAsA.run(); });
        useAsB.setOnAction(e -> { if (onUseAsB != null) onUseAsB.run(); });
        useAsA.getStyleClass().add("ghost");
        useAsB.getStyleClass().add("ghost");
        HBox footer = new HBox(8, useAsA, useAsB);
        footer.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(header, scroll, footer);
        clear();
    }

    private NumberFormatter.Mode mode() {
        return fractionToggle.isSelected() ? NumberFormatter.Mode.FRACTION : NumberFormatter.Mode.DECIMAL;
    }

    private int decimals() {
        Integer v = decimalsSpinner.getValue();
        return v == null ? 4 : v;
    }

    private void rerender() {
        if (lastResult != null) render(lastResult);
    }

    public void showResult(OperationResult r) {
        lastResult = r;
        render(r);
    }

    private void render(OperationResult r) {
        body.getChildren().clear();
        Operation op = r.operation();
        NumberFormatter.Mode mode = mode();
        int dec = decimals();

        Label headline;
        if (r.isScalar()) {
            headline = new Label(op.symbol() + " =");
        } else {
            Matrix m = r.matrix();
            headline = new Label(op.symbol() + " =   (" + m.getRows() + " × " + m.getCols() + ")");
        }
        headline.getStyleClass().add("card-title");
        body.getChildren().add(headline);

        if (r.isScalar()) {
            Label v = new Label(NumberFormatter.format(r.scalar(), mode, dec));
            v.getStyleClass().add("result-scalar");
            body.getChildren().add(v);
        } else {
            body.getChildren().add(new MatrixView(r.matrix(), mode, dec, -1));
        }

        for (String note : r.notes()) {
            Label n = new Label(note);
            n.getStyleClass().add("hint");
            n.setWrapText(true);
            body.getChildren().add(n);
        }

        if (!r.steps().isEmpty()) {
            TitledPane steps = new TitledPane("Steps (" + r.steps().size() + ")", null);
            steps.setExpanded(false);
            boolean[] built = {false};
            steps.expandedProperty().addListener((o, was, now) -> {
                if (now && !built[0]) {
                    built[0] = true;
                    steps.setContent(buildSteps(r));
                }
            });
            body.getChildren().add(steps);
        }

        useAsA.setDisable(r.isScalar());
        useAsB.setDisable(r.isScalar());
    }

    private Node buildSteps(OperationResult r) {
        VBox box = new VBox(4);
        NumberFormatter.Mode mode = mode();
        int dec = decimals();
        int k = 1;
        for (Step s : r.steps()) {
            Label d = new Label(k + ". " + s.description());
            d.setWrapText(true);
            VBox row = new VBox(4, d);
            if (s.snapshot() != null) {
                row.getChildren().add(new MatrixView(s.snapshot(), mode, dec, s.dividerColumn()));
            }
            row.getStyleClass().add("step-row");
            box.getChildren().add(row);
            k++;
        }
        return box;
    }

    public void showError(Operation op, String message) {
        lastResult = null;
        body.getChildren().clear();
        Label l = new Label((op != null ? op.displayName() + ": " : "") + message);
        l.setWrapText(true);
        VBox box = new VBox(l);
        box.getStyleClass().add("result-error");
        body.getChildren().add(box);
        useAsA.setDisable(true);
        useAsB.setDisable(true);
    }

    public void clear() {
        lastResult = null;
        body.getChildren().clear();
        Label hint = new Label("Choose an operation and press Calculate.");
        hint.getStyleClass().add("hint");
        body.getChildren().add(hint);
        useAsA.setDisable(true);
        useAsB.setDisable(true);
    }

    public Optional<Matrix> getResultMatrix() {
        if (lastResult == null || lastResult.isScalar()) return Optional.empty();
        return Optional.of(lastResult.matrix());
    }

    public void setOnUseAsA(Runnable r) { this.onUseAsA = r; }

    public void setOnUseAsB(Runnable r) { this.onUseAsB = r; }
}
