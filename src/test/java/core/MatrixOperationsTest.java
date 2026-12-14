package core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MatrixOperationsTest {
    private static Matrix m(double[]... d) { return new Matrix(d); }

    private static void assertMatrix(Matrix expected, Matrix actual) {
        assertEquals(expected.getRows(), actual.getRows());
        assertEquals(expected.getCols(), actual.getCols());
        for (int i = 0; i < expected.getRows(); i++) {
            for (int j = 0; j < expected.getCols(); j++) {
                assertEquals(expected.get(i, j), actual.get(i, j), 1e-9);
            }
        }
    }

    @Test
    void determinants() {
        assertEquals(-2, MatrixOperations.determinant(m(new double[] {1, 2}, new double[] {3, 4})), 1e-9);
        assertEquals(-306, MatrixOperations.determinant(
                m(new double[] {6, 1, 1}, new double[] {4, -2, 5}, new double[] {2, 8, 7})), 1e-9);
        assertEquals(-1, MatrixOperations.determinant(m(new double[] {0, 1}, new double[] {1, 0})), 1e-9);
        assertEquals(0, MatrixOperations.determinant(
                m(new double[] {1, 2, 3}, new double[] {4, 5, 6}, new double[] {7, 8, 9})), 1e-9);
        assertEquals(7, MatrixOperations.determinant(m(new double[] {7})), 1e-9);
    }

    @Test
    void determinantFast() {
        Matrix big = Matrix.random(10, 10, -5, 5);
        MatrixOperations.determinant(big);
        long t = System.nanoTime();
        MatrixOperations.determinant(big);
        assertTrue((System.nanoTime() - t) / 1_000_000 < 200);
    }

    @Test
    void inverses() {
        assertMatrix(m(new double[] {0.6, -0.7}, new double[] {-0.2, 0.4}),
                MatrixOperations.inverse(m(new double[] {4, 7}, new double[] {2, 6})));
        Matrix small = MatrixOperations.scalarMultiply(Matrix.identity(4), 0.001);
        assertMatrix(MatrixOperations.scalarMultiply(Matrix.identity(4), 1000), MatrixOperations.inverse(small));
        assertThrows(MatrixException.class,
                () -> MatrixOperations.inverse(m(new double[] {1, 2}, new double[] {2, 4})));
        Matrix r = Matrix.random(6, 6, -3, 3);
        assertMatrix(Matrix.identity(6), MatrixOperations.multiply(r, MatrixOperations.inverse(r)));
        assertThrows(MatrixException.class, () -> MatrixOperations.inverse(new Matrix(2, 3)));
    }

    @Test
    void ranks() {
        assertEquals(1, MatrixOperations.rank(m(new double[] {1, 2}, new double[] {2, 4})));
        assertEquals(0, MatrixOperations.rank(new Matrix(3, 3)));
        assertEquals(3, MatrixOperations.rank(m(new double[] {1, 0, 0, 2, 3},
                new double[] {0, 1, 0, 4, 5}, new double[] {0, 0, 1, 6, 7})));
    }

    @Test
    void rrefExactZerosAndSteps() {
        List<Step> steps = new ArrayList<>();
        Matrix a = m(new double[] {1, 2, 3}, new double[] {4, 5, 6}, new double[] {7, 8, 9});
        Matrix r = MatrixOperations.rref(a, steps, -1);
        assertMatrix(m(new double[] {1, 0, -1}, new double[] {0, 1, 2}, new double[] {0, 0, 0}), r);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (Math.abs(r.get(i, j)) < 1e-9) {
                    assertEquals(0L, Double.doubleToRawLongBits(r.get(i, j)), "cell " + i + "," + j);
                }
            }
        }
        assertFalse(steps.isEmpty());
        assertEquals(r, steps.get(steps.size() - 1).snapshot());
        assertEquals(-1, steps.get(0).dividerColumn());
    }

    @Test
    void solves() {
        MatrixOperations.SolveResult r = MatrixOperations.solve(
                m(new double[] {2, 1}, new double[] {1, 2}), m(new double[] {5}, new double[] {4}), null);
        assertMatrix(m(new double[] {2}, new double[] {1}), r.solution());
        assertTrue(r.unique());

        assertThrows(MatrixException.class, () -> MatrixOperations.solve(
                m(new double[] {1, 1}, new double[] {1, 1}), m(new double[] {1}, new double[] {2}), null));

        MatrixOperations.SolveResult f = MatrixOperations.solve(m(new double[] {1, 1}), m(new double[] {2}), null);
        assertMatrix(m(new double[] {2}, new double[] {0}), f.solution());
        assertFalse(f.unique());
        assertEquals(List.of(1), f.freeColumns());

        assertThrows(MatrixException.class,
                () -> MatrixOperations.solve(new Matrix(2, 2), new Matrix(3, 1), null));
    }

    @Test
    void powers() {
        Matrix a = m(new double[] {1, 1}, new double[] {1, 0});
        assertMatrix(Matrix.identity(2), MatrixOperations.power(a, 0));
        Matrix rep = a;
        for (int i = 1; i < 5; i++) rep = MatrixOperations.multiply(rep, a);
        assertMatrix(rep, MatrixOperations.power(a, 5));
        assertMatrix(MatrixOperations.inverse(a), MatrixOperations.power(a, -1));
        assertThrows(MatrixException.class, () -> MatrixOperations.power(new Matrix(2, 3), 2));
    }

    @Test
    void dotProduct() {
        assertEquals(32, MatrixOperations.dotProduct(m(new double[] {1, 2, 3}), m(new double[] {4, 5, 6})), 1e-9);
        assertThrows(MatrixException.class,
                () -> MatrixOperations.dotProduct(m(new double[] {1, 2}), m(new double[] {1, 2, 3})));
    }
}
