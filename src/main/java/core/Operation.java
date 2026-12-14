package core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum Operation {
    ADD("Addition", "A + B", "Adds two matrices of the same size.", true, Param.NONE),
    SUBTRACT("Subtraction", "A − B", "Subtracts B from A; both must have the same size.", true, Param.NONE),
    MULTIPLY("Multiplication", "A × B", "Multiplies A by B; A's columns must equal B's rows.", true, Param.NONE),
    SCALAR_MULTIPLY("Scalar multiplication", "k·A", "Multiplies every entry of A by a number k.", false, Param.SCALAR),
    POWER("Power", "Aⁿ", "Raises square matrix A to an integer power n (negative n uses the inverse).", false, Param.EXPONENT),
    TRANSPOSE("Transpose", "Aᵀ", "Swaps the rows and columns of A.", false, Param.NONE),
    INVERSE("Inverse", "A⁻¹", "Finds the inverse of square matrix A with Gauss-Jordan elimination.", false, Param.NONE),
    RREF("Reduced row echelon form", "rref(A)", "Reduces A to reduced row echelon form, showing each step.", false, Param.NONE),
    SOLVE("Solve linear system", "A·X = B", "Solves A·X = B; A and B must have the same number of rows.", true, Param.NONE),
    DETERMINANT("Determinant", "det(A)", "Computes the determinant of square matrix A.", false, Param.NONE),
    TRACE("Trace", "tr(A)", "Sums the diagonal of square matrix A.", false, Param.NONE),
    RANK("Rank", "rank(A)", "Counts the pivots of A (any size).", false, Param.NONE),
    DOT_PRODUCT("Dot product", "A · B", "Dot product of two vectors (row or column) of the same length.", true, Param.NONE);

    public enum Param { NONE, SCALAR, EXPONENT }

    private final String displayName;
    private final String symbol;
    private final String description;
    private final boolean needsB;
    private final Param param;

    Operation(String displayName, String symbol, String description, boolean needsB, Param param) {
        this.displayName = displayName;
        this.symbol = symbol;
        this.description = description;
        this.needsB = needsB;
        this.param = param;
    }

    public String displayName() { return displayName; }
    public String symbol() { return symbol; }
    public String description() { return description; }
    public boolean needsB() { return needsB; }
    public Param param() { return param; }

    public OperationResult apply(Matrix a, Matrix b, double scalar, int exponent) {
        if (needsB && b == null) {
            throw new MatrixException("This operation needs matrix B");
        }
        List<Step> steps = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        Matrix m = null;
        Double s = null;
        switch (this) {
            case ADD -> m = MatrixOperations.add(a, b);
            case SUBTRACT -> m = MatrixOperations.subtract(a, b);
            case MULTIPLY -> m = MatrixOperations.multiply(a, b);
            case SCALAR_MULTIPLY -> m = MatrixOperations.scalarMultiply(a, scalar);
            case POWER -> m = MatrixOperations.power(a, exponent);
            case TRANSPOSE -> m = MatrixOperations.transpose(a);
            case INVERSE -> {
                m = MatrixOperations.inverse(a, steps);
                Matrix prod = MatrixOperations.multiply(a, m);
                Matrix id = Matrix.identity(a.getRows());
                double dev = 0;
                for (int i = 0; i < prod.getRows(); i++) {
                    for (int j = 0; j < prod.getCols(); j++) {
                        dev = Math.max(dev, Math.abs(prod.get(i, j) - id.get(i, j)));
                    }
                }
                notes.add("Check: A·A⁻¹ ≈ I (max deviation " + String.format(Locale.ROOT, "%.1e", dev) + ")");
            }
            case RREF -> m = MatrixOperations.rref(a, steps, -1);
            case SOLVE -> {
                MatrixOperations.SolveResult r = MatrixOperations.solve(a, b, steps);
                m = r.solution();
                if (r.unique()) {
                    notes.add("Unique solution.");
                } else {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < r.freeColumns().size(); i++) {
                        if (i > 0) sb.append(", ");
                        sb.append('x').append(r.freeColumns().get(i) + 1);
                    }
                    notes.add("Infinitely many solutions. Free variables: " + sb
                            + " (set to 0 in the particular solution shown).");
                }
            }
            case DETERMINANT -> s = MatrixOperations.determinant(a);
            case TRACE -> s = MatrixOperations.trace(a);
            case RANK -> s = (double) MatrixOperations.rank(a);
            case DOT_PRODUCT -> s = MatrixOperations.dotProduct(a, b);
        }
        return new OperationResult(this, m, s, steps, notes);
    }

    @Override
    public String toString() {
        return displayName() + " (" + symbol() + ")";
    }
}
