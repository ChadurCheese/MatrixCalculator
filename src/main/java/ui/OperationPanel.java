package ui;

import core.MatrixException;
import core.NumberFormatter;
import core.Operation;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class OperationPanel extends VBox {
    public interface Listener {
        void onCalculate(Operation op);
        void onReset();
        void onOperationChanged(Operation op);
    }

    private final ComboBox<Operation> combo = new ComboBox<>();
    private final Label description = new Label();
    private final Label uses = new Label();
    private final TextField scalarField = new TextField("1");
    private final HBox scalarRow;
    private final Spinner<Integer> exponentSpinner = new Spinner<>(-20, 20, 2);
    private final HBox exponentRow;
    private Listener listener;

    public OperationPanel() {
        getStyleClass().add("card");
        setSpacing(10);

        Label title = new Label("Operation");
        title.getStyleClass().add("card-title");

        combo.getItems().addAll(Operation.values());
        combo.setMaxWidth(Double.MAX_VALUE);

        description.getStyleClass().add("hint");
        description.setWrapText(true);
        uses.getStyleClass().add("hint");

        scalarField.setPrefWidth(100);
        scalarField.textProperty().addListener((o, a, b) -> validateScalar());
        scalarRow = new HBox(8, new Label("Scalar k"), scalarField);
        scalarRow.setAlignment(Pos.CENTER_LEFT);

        MatrixInputPanel.configureIntSpinner(exponentSpinner, true);
        exponentSpinner.setPrefWidth(100);
        exponentRow = new HBox(8, new Label("Exponent n"), exponentSpinner);
        exponentRow.setAlignment(Pos.CENTER_LEFT);

        Button calculate = new Button("Calculate");
        calculate.getStyleClass().add("primary");
        calculate.setMaxWidth(Double.MAX_VALUE);
        calculate.setDefaultButton(false);
        calculate.setOnAction(e -> {
            if (listener != null) listener.onCalculate(getSelectedOperation());
        });

        Button reset = new Button("Reset");
        reset.getStyleClass().add("danger");
        reset.setMaxWidth(Double.MAX_VALUE);
        reset.setOnAction(e -> {
            if (listener != null) listener.onReset();
        });

        VBox.setVgrow(reset, Priority.NEVER);
        getChildren().addAll(title, combo, description, uses, scalarRow, exponentRow, calculate, reset);

        combo.valueProperty().addListener((o, a, op) -> updateForOperation(op));
        combo.getSelectionModel().selectFirst();
        updateForOperation(combo.getValue());
    }

    private void updateForOperation(Operation op) {
        if (op == null) return;
        description.setText(op.description());
        uses.setText(op.needsB() ? "Uses: A and B" : "Uses: A");
        setShown(scalarRow, op.param() == Operation.Param.SCALAR);
        setShown(exponentRow, op.param() == Operation.Param.EXPONENT);
        if (listener != null) listener.onOperationChanged(op);
    }

    private static void setShown(javafx.scene.Node n, boolean shown) {
        n.setManaged(shown);
        n.setVisible(shown);
    }

    private boolean validateScalar() {
        boolean ok = true;
        try {
            NumberFormatter.parse(scalarField.getText());
        } catch (NumberFormatException e) {
            ok = false;
        }
        scalarField.pseudoClassStateChanged(MatrixInputPanel.INVALID, !ok);
        return ok;
    }

    public void setListener(Listener l) {
        this.listener = l;
        if (l != null && getSelectedOperation() != null) l.onOperationChanged(getSelectedOperation());
    }

    public void setSelectedOperation(Operation op) {
        combo.setValue(op);
    }

    public void reset() {
        combo.getSelectionModel().selectFirst();
        scalarField.setText("1");
        exponentSpinner.getValueFactory().setValue(2);
    }

    public Operation getSelectedOperation() {
        return combo.getValue();
    }

    public double getScalar() {
        try {
            return NumberFormatter.parse(scalarField.getText());
        } catch (NumberFormatException e) {
            scalarField.pseudoClassStateChanged(MatrixInputPanel.INVALID, true);
            throw new MatrixException("Scalar k is not a valid number");
        }
    }

    public int getExponent() {
        exponentSpinner.getValueFactory().setValue(
                exponentSpinner.getValueFactory().getConverter().fromString(exponentSpinner.getEditor().getText()));
        return exponentSpinner.getValue();
    }
}
