package core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MatrixTest {
    @Test
    void getDataReturnsCopy() {
        Matrix m = new Matrix(new double[][] {{1, 2}, {3, 4}});
        m.getData()[0][0] = 99;
        assertEquals(1.0, m.get(0, 0), 1e-9);
    }

    @Test
    void constructorCopiesInput() {
        double[][] d = {{1, 2}};
        Matrix m = new Matrix(d);
        d[0][0] = 7;
        assertEquals(1.0, m.get(0, 0), 1e-9);
    }

    @Test
    void constructorRejectsBadInput() {
        assertThrows(MatrixException.class, () -> new Matrix((double[][]) null));
        assertThrows(MatrixException.class, () -> new Matrix(new double[0][]));
        assertThrows(MatrixException.class, () -> new Matrix(new double[][] {{1, 2}, {3}}));
        assertThrows(MatrixException.class, () -> new Matrix(new double[][] {{}}));
        assertThrows(MatrixException.class, () -> new Matrix(new double[][] {{1}, null}));
        assertThrows(MatrixException.class, () -> new Matrix(0, 3));
        assertThrows(MatrixException.class, () -> new Matrix(3, -1));
    }

    @Test
    void equalMatricesHaveEqualHashCodes() {
        Matrix a = new Matrix(new double[][] {{1, 2}, {3, 4}});
        Matrix b = new Matrix(new double[][] {{1, 2}, {3, 4 + 1e-12}});
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toStringUsesFormatter() {
        Matrix a = new Matrix(new double[][] {{1, 2.5}});
        assertEquals("[  1, 2.5]\n", a.toString());
    }
}
