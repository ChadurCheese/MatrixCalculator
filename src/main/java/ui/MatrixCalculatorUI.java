package ui;

import core.Matrix;
import core.MatrixException;
import core.Operation;
import core.OperationResult;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.jpro.webapi.WebAPI;

public class MatrixCalculatorUI extends BorderPane {
    private static final String CSS = "/styles/app.css";

    private MatrixInputPanel matrixAPanel;
    private MatrixInputPanel matrixBPanel;
    private OperationPanel operationPanel;
    private MatrixDisplayPanel resultPanel;
    private Label statusBar;
    private boolean dark = false;

    public MatrixCalculatorUI() {
        initUI();
    }

    private void initUI() {
        setTop(createMenuBar());

        matrixAPanel = new MatrixInputPanel("Matrix A");
        matrixBPanel = new MatrixInputPanel("Matrix B");
        operationPanel = new OperationPanel();
        resultPanel = new MatrixDisplayPanel();

        operationPanel.setListener(new OperationPanel.Listener() {
            @Override public void onCalculate(Operation op) { calculate(op); }
            @Override public void onReset() { clearAll(); }
            @Override public void onOperationChanged(Operation op) { matrixBPanel.setActive(op.needsB()); }
        });
        matrixBPanel.setActive(operationPanel.getSelectedOperation().needsB());

        resultPanel.setOnUseAsA(() -> resultPanel.getResultMatrix().ifPresent(matrixAPanel::setMatrix));
        resultPanel.setOnUseAsB(() -> resultPanel.getResultMatrix().ifPresent(matrixBPanel::setMatrix));

        Button swap = new Button("⇄");
        swap.getStyleClass().add("ghost");
        swap.setTooltip(new Tooltip("Swap A and B"));
        swap.setOnAction(e -> swapMatrices());

        HBox.setHgrow(matrixAPanel, Priority.ALWAYS);
        HBox.setHgrow(matrixBPanel, Priority.ALWAYS);
        HBox inputs = new HBox(12, matrixAPanel, swap, matrixBPanel);
        inputs.setAlignment(Pos.CENTER);
        inputs.setFillHeight(true);
        ScrollPane inputScroll = new ScrollPane(inputs);
        inputScroll.setFitToWidth(true);
        inputScroll.setFitToHeight(true);
        inputScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        SplitPane split = new SplitPane(inputScroll, resultPanel);
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.5);
        HBox.setHgrow(split, Priority.ALWAYS);

        operationPanel.setPrefWidth(300);
        operationPanel.setMinWidth(300);

        VBox right = new VBox(operationPanel);
        HBox center = new HBox(16, split, right);
        center.setPadding(new Insets(16));
        setCenter(center);

        statusBar = new Label("Ready");
        statusBar.getStyleClass().add("status-bar");
        statusBar.setMaxWidth(Double.MAX_VALUE);
        setBottom(statusBar);

        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if ((e.isControlDown() || e.isMetaDown()) && e.getCode() == KeyCode.ENTER) {
                calculate(operationPanel.getSelectedOperation());
                e.consume();
            }
        });
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();

        Menu fileMenu = new Menu("File");
        MenuItem newItem = new MenuItem("New");
        newItem.setOnAction(e -> clearAll());
        fileMenu.getItems().add(newItem);
        if (!WebAPI.isBrowser()) {
            MenuItem exitItem = new MenuItem("Exit");
            exitItem.setOnAction(e -> Platform.exit());
            fileMenu.getItems().addAll(new SeparatorMenuItem(), exitItem);
        }

        Menu examplesMenu = new Menu("Examples");
        MenuItem identity2x2 = new MenuItem("2x2 Identity Matrix");
        identity2x2.setOnAction(e -> loadExample("identity2x2"));
        MenuItem random3x3 = new MenuItem("Random 3x3 Matrix");
        random3x3.setOnAction(e -> loadExample("random3x3"));
        MenuItem systemEq = new MenuItem("System of Equations");
        systemEq.setOnAction(e -> loadExample("system"));
        examplesMenu.getItems().addAll(identity2x2, random3x3, systemEq);

        Menu viewMenu = new Menu("View");
        CheckMenuItem darkItem = new CheckMenuItem("Dark mode");
        darkItem.selectedProperty().addListener((o, a, on) -> setDark(on));
        viewMenu.getItems().add(darkItem);

        Menu helpMenu = new Menu("Help");
        MenuItem helpItem = new MenuItem("Help Contents");
        helpItem.setOnAction(e -> showHelpDialog());
        MenuItem aboutItem = new MenuItem("About");
        aboutItem.setOnAction(e -> showAboutDialog());
        helpMenu.getItems().addAll(helpItem, new SeparatorMenuItem(), aboutItem);

        menuBar.getMenus().addAll(fileMenu, examplesMenu, viewMenu, helpMenu);
        return menuBar;
    }

    private void setDark(boolean on) {
        dark = on;
        Parent root = getScene() != null ? getScene().getRoot() : this;
        if (on) {
            if (!root.getStyleClass().contains("dark")) root.getStyleClass().add("dark");
        } else {
            root.getStyleClass().remove("dark");
        }
    }

    private void calculate(Operation op) {
        try {
            Matrix a = matrixAPanel.getMatrix();
            Matrix b = op.needsB() ? matrixBPanel.getMatrix() : null;
            double scalar = op.param() == Operation.Param.SCALAR ? operationPanel.getScalar() : 0;
            int exponent = op.param() == Operation.Param.EXPONENT ? operationPanel.getExponent() : 0;

            long start = System.nanoTime();
            OperationResult result = op.apply(a, b, scalar, exponent);
            long ms = (System.nanoTime() - start) / 1_000_000;

            resultPanel.showResult(result);
            statusBar.setText("Computed " + op.displayName() + " in " + ms + " ms");
        } catch (MatrixException | NumberFormatException e) {
            resultPanel.showError(op, e.getMessage());
            statusBar.setText("Error: " + e.getMessage());
        } catch (Exception e) {
            resultPanel.showError(op, "Unexpected error: " + e.getMessage());
            statusBar.setText("Error: Unexpected error: " + e.getMessage());
        }
    }

    private void swapMatrices() {
        try {
            Matrix a = matrixAPanel.getMatrix();
            Matrix b = matrixBPanel.getMatrix();
            matrixAPanel.setMatrix(b);
            matrixBPanel.setMatrix(a);
            statusBar.setText("Swapped A and B");
        } catch (MatrixException e) {
            statusBar.setText("Error: " + e.getMessage());
        }
    }

    private void clearAll() {
        Matrix zero = new Matrix(2, 2);
        matrixAPanel.setMatrix(zero);
        matrixBPanel.setMatrix(zero);
        operationPanel.reset();
        resultPanel.clear();
        statusBar.setText("Ready");
    }

    private void loadExample(String example) {
        switch (example) {
            case "identity2x2" -> {
                matrixAPanel.setMatrix(new Matrix(new double[][]{{1, 0}, {0, 1}}));
                matrixBPanel.setMatrix(new Matrix(new double[][]{{2, 1}, {1, 2}}));
            }
            case "random3x3" -> {
                matrixAPanel.setMatrix(randomInts(3));
                matrixBPanel.setMatrix(randomInts(3));
            }
            case "system" -> {
                matrixAPanel.setMatrix(new Matrix(new double[][]{{2, 1}, {1, 2}}));
                matrixBPanel.setMatrix(new Matrix(new double[][]{{5}, {4}}));
                operationPanel.setSelectedOperation(Operation.SOLVE);
            }
            default -> { }
        }
    }

    private static Matrix randomInts(int n) {
        Matrix m = Matrix.random(n, n, -5, 5);
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                m.set(i, j, Math.round(m.get(i, j)));
        return m;
    }

    private void styleDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().add(getClass().getResource(CSS).toExternalForm());
        if (dark) {
            pane.getStyleClass().add("dark");
            // The class must apply to the scene root once the dialog scene exists.
            pane.sceneProperty().addListener((o, a, scene) -> {
                if (scene != null && !scene.getRoot().getStyleClass().contains("dark")) {
                    scene.getRoot().getStyleClass().add("dark");
                }
            });
            if (pane.getScene() != null) pane.getScene().getRoot().getStyleClass().add("dark");
        }
    }

    private void showAboutDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About Matrix Calculator");
        alert.setHeaderText(null);
        alert.setContentText(
            "Matrix Calculator\n" +
            "Version 1.0\n\n" +
            "A comprehensive matrix operations calculator\n" +
            "with step-by-step solutions.\n\n" +
            "Created with JavaFX"
        );
        styleDialog(alert);
        alert.showAndWait();
    }

    private void showHelpDialog() {
        StringBuilder sb = new StringBuilder("Operations\n\n");
        for (Operation op : Operation.values()) {
            sb.append(op.displayName()).append("  [").append(op.symbol()).append("]\n")
              .append("    ").append(op.description()).append("\n");
        }
        sb.append("\nKeyboard shortcuts\n\n")
          .append("  Arrow keys / Enter   move between matrix cells\n")
          .append("  Ctrl/Cmd + Enter     calculate\n");

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefSize(560, 460);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Help");
        alert.setHeaderText(null);
        alert.getDialogPane().setContent(textArea);
        styleDialog(alert);
        alert.showAndWait();
    }
}
