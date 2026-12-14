package core;

import java.util.ArrayList;
import java.util.List;

public class MatrixOperations {
    
    // Matrix addition
    public static Matrix add(Matrix A, Matrix B) {
        if (A.getRows() != B.getRows() || A.getCols() != B.getCols()) {
            throw new MatrixException("Addition needs matrices of the same size (" + sizes(A, B) + ")");
        }
        
        Matrix result = new Matrix(A.getRows(), A.getCols());
        for (int i = 0; i < A.getRows(); i++) {
            for (int j = 0; j < A.getCols(); j++) {
                result.set(i, j, A.get(i, j) + B.get(i, j));
            }
        }
        return result;
    }
    
    // Matrix subtraction
    public static Matrix subtract(Matrix A, Matrix B) {
        if (A.getRows() != B.getRows() || A.getCols() != B.getCols()) {
            throw new MatrixException("Subtraction needs matrices of the same size (" + sizes(A, B) + ")");
        }
        
        Matrix result = new Matrix(A.getRows(), A.getCols());
        for (int i = 0; i < A.getRows(); i++) {
            for (int j = 0; j < A.getCols(); j++) {
                result.set(i, j, A.get(i, j) - B.get(i, j));
            }
        }
        return result;
    }
    
    // Matrix multiplication
    public static Matrix multiply(Matrix A, Matrix B) {
        if (A.getCols() != B.getRows()) {
            throw new MatrixException("Columns of A must equal rows of B to multiply (" + sizes(A, B) + ")");
        }

        Matrix result = new Matrix(A.getRows(), B.getCols());
        for (int i = 0; i < A.getRows(); i++) {
            for (int j = 0; j < B.getCols(); j++) {
                double sum = 0;
                for (int k = 0; k < A.getCols(); k++) {
                    sum += A.get(i, k) * B.get(k, j);
                }
                result.set(i, j, sum);
            }
        }
        return result;
    }
    
    // Scalar multiplication
    public static Matrix scalarMultiply(Matrix A, double scalar) {
        Matrix result = new Matrix(A.getRows(), A.getCols());
        for (int i = 0; i < A.getRows(); i++) {
            for (int j = 0; j < A.getCols(); j++) {
                result.set(i, j, A.get(i, j) * scalar);
            }
        }
        return result;
    }
    
    // Matrix transpose
    public static Matrix transpose(Matrix A) {
        Matrix result = new Matrix(A.getCols(), A.getRows());
        for (int i = 0; i < A.getRows(); i++) {
            for (int j = 0; j < A.getCols(); j++) {
                result.set(j, i, A.get(i, j));
            }
        }
        return result;
    }
    
    // Dot product (for vectors)
    public static double dotProduct(Matrix A, Matrix B) {
        if (!(A.getRows() == 1 && B.getRows() == 1 && A.getCols() == B.getCols()) &&
            !(A.getCols() == 1 && B.getCols() == 1 && A.getRows() == B.getRows())) {
            throw new MatrixException("Both matrices must be vectors of the same dimension (" + sizes(A, B) + ")");
        }
        
        double sum = 0;
        int n = Math.max(A.getRows(), A.getCols());
        for (int i = 0; i < n; i++) {
            double aVal = (A.getRows() == 1) ? A.get(0, i) : A.get(i, 0);
            double bVal = (B.getRows() == 1) ? B.get(0, i) : B.get(i, 0);
            sum += aVal * bVal;
        }
        return sum;
    }
    
    // Matrix determinant
    public static double determinant(Matrix A) {
        if (!A.isSquare()) {
            throw new MatrixException("Matrix must be square to calculate the determinant (A is " + size(A) + ")");
        }
        
        int n = A.getRows();
        double tol = tolerance(A);
        double[][] m = A.getData();
        double det = 1.0;
        for (int c = 0; c < n; c++) {
            int p = c;
            for (int r = c + 1; r < n; r++) {
                if (Math.abs(m[r][c]) > Math.abs(m[p][c])) p = r;
            }
            if (Math.abs(m[p][c]) <= tol) return 0.0;
            if (p != c) {
                double[] t = m[p]; m[p] = m[c]; m[c] = t;
                det = -det;
            }
            det *= m[c][c];
            for (int r = c + 1; r < n; r++) {
                double f = m[r][c] / m[c][c];
                if (f == 0) continue;
                for (int k = c; k < n; k++) m[r][k] -= f * m[c][k];
            }
        }
        return det;
    }

    static double tolerance(Matrix m) {
        double max = 0;
        for (int i = 0; i < m.getRows(); i++) {
            for (int j = 0; j < m.getCols(); j++) max = Math.max(max, Math.abs(m.get(i, j)));
        }
        return 1e-10 * Math.max(1, max) * Math.max(m.getRows(), m.getCols());
    }

    private static String size(Matrix m) {
        return m.getRows() + "×" + m.getCols();
    }

    private static String sizes(Matrix a, Matrix b) {
        return "A is " + size(a) + ", B is " + size(b);
    }

    private static String fmt(double v) {
        return NumberFormatter.format(v, NumberFormatter.Mode.FRACTION, 4);
    }

    private record RrefOut(Matrix matrix, List<Integer> pivots) {}

    public static Matrix rref(Matrix a) {
        return rref(a, null, -1);
    }

    public static Matrix rref(Matrix a, List<Step> stepsOut, int dividerColumn) {
        return rrefInternal(a, stepsOut, dividerColumn).matrix();
    }

    private static void snap(Matrix m, int row, double tol) {
        for (int j = 0; j < m.getCols(); j++) {
            double v = m.get(row, j);
            if (Math.abs(v) < tol || v == 0.0) m.set(row, j, 0.0);
        }
    }

    private static RrefOut rrefInternal(Matrix a, List<Step> steps, int divider) {
        Matrix m = a.copy();
        int rows = m.getRows();
        int cols = m.getCols();
        int limit = divider < 0 ? cols : Math.min(divider, cols);
        double tol = tolerance(m);
        List<Integer> pivots = new ArrayList<>();
        int row = 0;
        for (int c = 0; c < limit && row < rows; c++) {
            int p = row;
            for (int r = row + 1; r < rows; r++) {
                if (Math.abs(m.get(r, c)) > Math.abs(m.get(p, c))) p = r;
            }
            if (Math.abs(m.get(p, c)) <= tol) {
                for (int r = row; r < rows; r++) m.set(r, c, 0.0);
                continue;
            }
            if (p != row) {
                for (int k = 0; k < cols; k++) {
                    double t = m.get(row, k);
                    m.set(row, k, m.get(p, k));
                    m.set(p, k, t);
                }
                addStep(steps, "Swap R" + (row + 1) + " ↔ R" + (p + 1), m, divider);
            }
            double pv = m.get(row, c);
            if (pv != 1.0) {
                for (int k = 0; k < cols; k++) m.set(row, k, m.get(row, k) / pv);
                m.set(row, c, 1.0);
                snap(m, row, tol);
                addStep(steps, "R" + (row + 1) + " → R" + (row + 1) + " ÷ " + fmt(pv), m, divider);
            }
            List<String> ops = new ArrayList<>();
            for (int r = 0; r < rows; r++) {
                if (r == row) continue;
                double f = m.get(r, c);
                if (f == 0.0) continue;
                for (int k = 0; k < cols; k++) m.set(r, k, m.get(r, k) - f * m.get(row, k));
                m.set(r, c, 0.0);
                snap(m, r, tol);
                ops.add("R" + (r + 1) + " → R" + (r + 1) + (f > 0 ? " − " : " + ")
                        + fmt(Math.abs(f)) + "·R" + (row + 1));
            }
            if (!ops.isEmpty()) {
                addStep(steps, String.join("; ", ops), m, divider);
            }
            pivots.add(c);
            row++;
        }
        for (int i = 0; i < rows; i++) snap(m, i, tol);
        return new RrefOut(m, pivots);
    }

    private static void addStep(List<Step> steps, String desc, Matrix m, int divider) {
        if (steps != null) steps.add(new Step(desc, m.copy(), divider));
    }

    public static int rank(Matrix a) {
        return rrefInternal(a, null, -1).pivots().size();
    }

    public record SolveResult(Matrix solution, boolean unique, List<Integer> freeColumns) {}

    public static SolveResult solve(Matrix a, Matrix b, List<Step> stepsOut) {
        if (a.getRows() != b.getRows()) {
            throw new MatrixException("A and B must have the same number of rows (" + sizes(a, b) + ")");
        }
        int n = a.getCols();
        int rows = a.getRows();
        int bc = b.getCols();
        Matrix aug = new Matrix(rows, n + bc);
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < n; j++) aug.set(i, j, a.get(i, j));
            for (int j = 0; j < bc; j++) aug.set(i, n + j, b.get(i, j));
        }
        RrefOut out = rrefInternal(aug, stepsOut, n);
        Matrix r = out.matrix();
        List<Integer> pivots = out.pivots();
        double tol = tolerance(aug);
        for (int i = pivots.size(); i < rows; i++) {
            for (int j = 0; j < bc; j++) {
                double v = r.get(i, n + j);
                if (Math.abs(v) > tol) {
                    throw new MatrixException("The system is inconsistent (row " + (i + 1)
                            + " reduces to 0 = " + fmt(v) + "): no solution");
                }
            }
        }
        Matrix x = new Matrix(n, bc);
        for (int i = 0; i < pivots.size(); i++) {
            for (int j = 0; j < bc; j++) x.set(pivots.get(i), j, r.get(i, n + j));
        }
        List<Integer> free = new ArrayList<>();
        for (int c = 0; c < n; c++) {
            if (!pivots.contains(c)) free.add(c);
        }
        return new SolveResult(x, free.isEmpty(), List.copyOf(free));
    }

    // Matrix inverse using Gauss-Jordan elimination on [A|I]
    public static Matrix inverse(Matrix A) {
        return inverse(A, null);
    }

    public static Matrix inverse(Matrix A, List<Step> stepsOut) {
        if (!A.isSquare()) {
            throw new MatrixException("Matrix must be square to calculate the inverse (A is " + size(A) + ")");
        }
        int n = A.getRows();
        Matrix aug = new Matrix(n, 2 * n);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                aug.set(i, j, A.get(i, j));
                aug.set(i, j + n, (i == j) ? 1.0 : 0.0);
            }
        }
        RrefOut out = rrefInternal(aug, stepsOut, n);
        if (out.pivots().size() < n) {
            throw new MatrixException("Matrix is singular (rank " + out.pivots().size() + " < " + n
                    + "), so it has no inverse");
        }
        Matrix inv = new Matrix(n, n);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) inv.set(i, j, out.matrix().get(i, j + n));
        }
        return inv;
    }

    // Matrix power (exponentiation by squaring; negative exponents use the inverse)
    public static Matrix power(Matrix A, int exponent) {
        if (!A.isSquare()) {
            throw new MatrixException("Matrix must be square for exponentiation (A is " + size(A) + ")");
        }
        if (exponent == 0) {
            return Matrix.identity(A.getRows());
        }
        Matrix base = exponent < 0 ? inverse(A) : A.copy();
        long e = Math.abs((long) exponent);
        Matrix result = Matrix.identity(A.getRows());
        while (e > 0) {
            if ((e & 1) == 1) result = multiply(result, base);
            e >>= 1;
            if (e > 0) base = multiply(base, base);
        }
        return result;
    }

    // Trace of matrix
    public static double trace(Matrix A) {
        if (!A.isSquare()) {
            throw new MatrixException("Matrix must be square to calculate the trace (A is " + size(A) + ")");
        }
        
        double trace = 0;
        for (int i = 0; i < A.getRows(); i++) {
            trace += A.get(i, i);
        }
        return trace;
    }
}