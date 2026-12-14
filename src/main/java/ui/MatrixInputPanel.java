package ui;

import core.Matrix;
import core.MatrixException;
import core.NumberFormatter;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

public class MatrixInputPanel extends VBox {
    static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private static final String INVALID_TIP = "Not a number. Use 3, -1.5, 2/3 or 1e-3";
    private static final int MAX_SIZE = 10;

    private final String matrixName;
    private final GridPane grid = new GridPane();
    private TextField[][] cells;
    private Spinner<Integer> rowsSpinner;
    private Spinner<Integer> colsSpinner;
    private Button identityButton;
    private boolean updating = false;

    public MatrixInputPanel(String name) {
        this.matrixName = name;
        initComponents();
    }

    private void initComponents() {
        getStyleClass().add("card");
        setSpacing(10);

        Label title = new Label(matrixName);
        title.getStyleClass().add("card-title");

        rowsSpinner = new Spinner<>(1, MAX_SIZE, 2);
        colsSpinner = new Spinner<>(1, MAX_SIZE, 2);
        configureIntSpinner(rowsSpinner, false);
        configureIntSpinner(colsSpinner, false);
        rowsSpinner.setPrefWidth(75);
        colsSpinner.setPrefWidth(75);

        HBox sizeRow = new HBox(8, new Label("Rows"), rowsSpinner, new Label("Cols"), colsSpinner);
        sizeRow.setAlignment(Pos.CENTER_LEFT);

        Button randomButton = new Button("Random");
        randomButton.getStyleClass().add("ghost");
        randomButton.setOnAction(e -> fillRandom());
        identityButton = new Button("Identity");
        identityButton.getStyleClass().add("ghost");
        identityButton.setOnAction(e -> fillIdentity());
        Button clearButton = new Button("Clear");
        clearButton.getStyleClass().add("ghost");
        clearButton.setOnAction(e -> clearMatrix());
        HBox buttons = new HBox(6, randomButton, identityButton, clearButton);
        buttons.setAlignment(Pos.CENTER_LEFT);

        grid.setHgap(4);
        grid.setVgap(4);
        grid.setAlignment(Pos.CENTER);
        buildGrid(2, 2, null);

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setMinHeight(90);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        rowsSpinner.valueProperty().addListener((o, a, b) -> onSizeChanged());
        colsSpinner.valueProperty().addListener((o, a, b) -> onSizeChanged());

        getChildren().addAll(title, sizeRow, buttons, scroll);
        updateIdentityState();
    }

    /** Makes an integer spinner editable, digit-only (optionally with minus), and safe against bad text. */
    static void configureIntSpinner(Spinner<Integer> spinner, boolean allowMinus) {
        spinner.setEditable(true);
        SpinnerValueFactory.IntegerSpinnerValueFactory vf =
                (SpinnerValueFactory.IntegerSpinnerValueFactory) spinner.getValueFactory();
        vf.setConverter(new StringConverter<>() {
            @Override public String toString(Integer v) { return v == null ? "" : v.toString(); }
            @Override public Integer fromString(String s) {
                int cur = vf.getValue() == null ? vf.getMin() : vf.getValue();
                if (s == null) return cur;
                try {
                    long v = Long.parseLong(s.trim());
                    return (int) Math.max(vf.getMin(), Math.min(vf.getMax(), v));
                } catch (NumberFormatException ex) {
                    return cur;
                }
            }
        });
        String regex = allowMinus ? "-?\\d*" : "\\d*";
        UnaryOperator<TextFormatter.Change> filter =
                ch -> ch.getControlNewText().matches(regex) && ch.getControlNewText().length() <= 4 ? ch : null;
        TextField editor = spinner.getEditor();
        editor.setTextFormatter(new TextFormatter<>(filter));
        editor.focusedProperty().addListener((o, was, now) -> {
            if (!now) {
                vf.setValue(vf.getConverter().fromString(editor.getText()));
                editor.setText(vf.getConverter().toString(vf.getValue()));
            }
        });
    }

    private void onSizeChanged() {
        if (updating) return;
        int r = rowsSpinner.getValue();
        int c = colsSpinner.getValue();
        String[][] old = readTexts();
        buildGrid(r, c, old);
        updateIdentityState();
    }

    private String[][] readTexts() {
        String[][] t = new String[cells.length][cells[0].length];
        for (int i = 0; i < t.length; i++)
            for (int j = 0; j < t[0].length; j++)
                t[i][j] = cells[i][j].getText();
        return t;
    }

    private void buildGrid(int rows, int cols, String[][] old) {
        grid.getChildren().clear();
        cells = new TextField[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                String text = "0";
                if (old != null && i < old.length && j < old[0].length) text = old[i][j];
                TextField tf = createCell(text, i, j);
                cells[i][j] = tf;
                grid.add(tf, j, i);
            }
        }
        for (TextField[] row : cells)
            for (TextField tf : row) validate(tf);
    }

    private TextField createCell(String text, int r, int c) {
        TextField tf = new TextField(text);
        tf.getStyleClass().add("matrix-cell");
        tf.setPrefWidth(64);
        tf.setAlignment(Pos.CENTER_RIGHT);
        tf.focusedProperty().addListener((o, was, now) -> {
            if (now) {
                javafx.application.Platform.runLater(tf::selectAll);
            } else {
                if (tf.getText() == null || tf.getText().trim().isEmpty()) tf.setText("0");
                validate(tf);
            }
        });
        tf.textProperty().addListener((o, a, b) -> {
            if (tf.getPseudoClassStates().contains(INVALID)) validate(tf);
        });
        tf.addEventFilter(KeyEvent.KEY_PRESSED, e -> handleKey(e, tf, r, c));
        return tf;
    }

    private boolean validate(TextField tf) {
        boolean ok = true;
        try {
            NumberFormatter.parse(tf.getText());
        } catch (NumberFormatException ex) {
            ok = false;
        }
        tf.pseudoClassStateChanged(INVALID, !ok);
        tf.setTooltip(ok ? null : new Tooltip(INVALID_TIP));
        return ok;
    }

    /** True when the whole (non-empty) text is selected, as it is right after a cell gains focus. */
    private static boolean allSelected(TextField tf) {
        int len = tf.getText() == null ? 0 : tf.getText().length();
        return len > 0 && tf.getSelection().getLength() == len;
    }

    private void handleKey(KeyEvent e, TextField tf, int r, int c) {
        if (e.getCode() == KeyCode.ENTER && (e.isControlDown() || e.isMetaDown())) return;
        int rows = cells.length, cols = cells[0].length;
        switch (e.getCode()) {
            case UP -> { if (r > 0) { focus(r - 1, c); e.consume(); } }
            case DOWN -> { if (r < rows - 1) { focus(r + 1, c); e.consume(); } }
            case LEFT -> {
                if (c > 0 && (allSelected(tf) || (tf.getCaretPosition() == 0 && tf.getSelection().getLength() == 0))) {
                    focus(r, c - 1); e.consume();
                }
            }
            case RIGHT -> {
                if (c < cols - 1 && (allSelected(tf) || (tf.getCaretPosition() == tf.getText().length() && tf.getSelection().getLength() == 0))) {
                    focus(r, c + 1); e.consume();
                }
            }
            case ENTER -> {
                int nr = r + 1, nc = c;
                if (nr >= rows) { nr = 0; nc = (c + 1) % cols; }
                focus(nr, nc);
                e.consume();
            }
            default -> { }
        }
    }

    private void focus(int r, int c) {
        cells[r][c].requestFocus();
    }

    private void updateIdentityState() {
        identityButton.setDisable(rowsSpinner.getValue().intValue() != colsSpinner.getValue().intValue());
    }

    private void fillRandom() {
        Matrix m = Matrix.random(cells.length, cells[0].length, -9, 9);
        for (int i = 0; i < cells.length; i++)
            for (int j = 0; j < cells[0].length; j++) {
                cells[i][j].setText(String.valueOf((int) Math.round(m.get(i, j))));
                validate(cells[i][j]);
            }
    }

    private void fillIdentity() {
        if (cells.length != cells[0].length) return;
        for (int i = 0; i < cells.length; i++)
            for (int j = 0; j < cells[0].length; j++) {
                cells[i][j].setText(i == j ? "1" : "0");
                validate(cells[i][j]);
            }
    }

    private void clearMatrix() {
        for (TextField[] row : cells)
            for (TextField tf : row) {
                tf.setText("0");
                validate(tf);
            }
    }

    public Matrix getMatrix() {
        int rows = cells.length, cols = cells[0].length;
        double[][] data = new double[rows][cols];
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                try {
                    data[i][j] = NumberFormatter.parse(cells[i][j].getText());
                    cells[i][j].pseudoClassStateChanged(INVALID, false);
                } catch (NumberFormatException ex) {
                    validate(cells[i][j]);
                    bad.add("(" + (i + 1) + "," + (j + 1) + ")");
                }
            }
        }
        if (!bad.isEmpty()) {
            throw new MatrixException(matrixName + " has invalid entries at " + String.join(", ", bad));
        }
        return new Matrix(data);
    }

    public void setMatrix(Matrix m) {
        updating = true;
        try {
            rowsSpinner.getValueFactory().setValue(m.getRows());
            colsSpinner.getValueFactory().setValue(m.getCols());
        } finally {
            updating = false;
        }
        buildGrid(m.getRows(), m.getCols(), null);
        for (int i = 0; i < m.getRows(); i++)
            for (int j = 0; j < m.getCols(); j++) {
                cells[i][j].setText(NumberFormatter.format(m.get(i, j), NumberFormatter.Mode.FRACTION, 10));
                validate(cells[i][j]);
            }
        updateIdentityState();
    }

    public void setActive(boolean active) {
        if (active) getStyleClass().remove("inactive");
        else if (!getStyleClass().contains("inactive")) getStyleClass().add("inactive");
    }

    public String getMatrixName() {
        return matrixName;
    }
}
