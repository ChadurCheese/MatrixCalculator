package core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OperationTest {
    private static Matrix m(double[]... d) { return new Matrix(d); }

    @Test
    void needsBMatchesTable() {
        for (Operation op : Operation.values()) {
            boolean expected = switch (op) {
                case ADD, SUBTRACT, MULTIPLY, SOLVE, DOT_PRODUCT -> true;
                default -> false;
            };
            assertEquals(expected, op.needsB(), op.name());
        }
        assertEquals(13, Operation.values().length);
    }

    @Test
    void unaryOpsAcceptNullB() {
        Matrix a = m(new double[] {2, 1}, new double[] {1, 3});
        for (Operation op : Operation.values()) {
            if (!op.needsB()) {
                assertNotNull(op.apply(a, null, 2, 2), op.name());
            }
        }
    }

    @Test
    void binaryOpWithoutBThrows() {
        Matrix a = m(new double[] {1});
        assertThrows(MatrixException.class, () -> Operation.ADD.apply(a, null, 0, 0));
    }

    @Test
    void mismatchedAddThrows() {
        Matrix a = new Matrix(2, 3);
        Matrix b = new Matrix(3, 3);
        MatrixException e = assertThrows(MatrixException.class, () -> Operation.ADD.apply(a, b, 0, 0));
        assertTrue(e.getMessage().contains("2×3") && e.getMessage().contains("3×3"));
    }

    @Test
    void toStringFormat() {
        assertEquals("Addition (A + B)", Operation.ADD.toString());
        assertEquals("Inverse (A⁻¹)", Operation.INVERSE.toString());
    }

    @Test
    void inverseResultHasStepsAndNote() {
        Matrix a = m(new double[] {4, 7}, new double[] {2, 6});
        OperationResult r = Operation.INVERSE.apply(a, null, 0, 0);
        assertFalse(r.isScalar());
        assertFalse(r.steps().isEmpty());
        assertEquals(2, r.steps().get(0).dividerColumn());
        assertEquals(1, r.notes().size());
    }

    @Test
    void solveNotes() {
        OperationResult r = Operation.SOLVE.apply(m(new double[] {1, 1}), m(new double[] {2}), 0, 0);
        assertEquals(1, r.notes().size());
        assertTrue(r.notes().get(0).contains("x2"));
        OperationResult u = Operation.SOLVE.apply(m(new double[] {2, 1}, new double[] {1, 2}),
                m(new double[] {5}, new double[] {4}), 0, 0);
        assertEquals("Unique solution.", u.notes().get(0));
    }

    @Test
    void scalarResults() {
        Matrix a = m(new double[] {1, 2}, new double[] {3, 4});
        assertEquals(-2, Operation.DETERMINANT.apply(a, null, 0, 0).scalar(), 1e-9);
        assertEquals(5, Operation.TRACE.apply(a, null, 0, 0).scalar(), 1e-9);
        assertEquals(2, Operation.RANK.apply(a, null, 0, 0).scalar(), 1e-9);
        assertTrue(Operation.RANK.apply(a, null, 0, 0).isScalar());
    }

    @Test
    void resultRequiresExactlyOne() {
        assertThrows(IllegalArgumentException.class,
                () -> new OperationResult(Operation.ADD, null, null, null, null));
    }
}
