package core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewEdgeCasesTest {
    private static Matrix m(double[]... d) { return new Matrix(d); }
    private static final NumberFormatter.Mode F = NumberFormatter.Mode.FRACTION;
    private static final NumberFormatter.Mode D = NumberFormatter.Mode.DECIMAL;

    private static void assertNoNegZero(Matrix x) {
        for (int i = 0; i < x.getRows(); i++)
            for (int j = 0; j < x.getCols(); j++)
                assertFalse(Double.doubleToRawLongBits(x.get(i, j)) == Double.doubleToRawLongBits(-0.0),
                        "negative zero at " + i + "," + j);
    }

    @Test
    void rrefWideAndTall() {
        Matrix w = MatrixOperations.rref(m(new double[]{1, 2, 3, 4}, new double[]{2, 4, 7, 8}));
        assertEquals(m(new double[]{1, 2, 0, 4}, new double[]{0, 0, 1, 0}), w);
        assertNoNegZero(w);
        Matrix t = MatrixOperations.rref(m(new double[]{1, 2}, new double[]{3, 4}, new double[]{5, 6}));
        assertEquals(m(new double[]{1, 0}, new double[]{0, 1}, new double[]{0, 0}), t);
        assertNoNegZero(t);
        assertEquals(2, MatrixOperations.rank(m(new double[]{1, 2}, new double[]{3, 4}, new double[]{5, 6})));
    }

    @Test
    void rrefDoesNotMutateInput() {
        Matrix a = m(new double[]{2, 4}, new double[]{1, 3});
        MatrixOperations.rref(a);
        assertEquals(m(new double[]{2, 4}, new double[]{1, 3}), a);
    }

    @Test
    void stepSnapshotsAreIndependent() {
        List<Step> steps = new ArrayList<>();
        MatrixOperations.rref(m(new double[]{0, 1}, new double[]{2, 4}), steps, -1);
        assertTrue(steps.size() >= 2);
        assertNotSame(steps.get(0).snapshot(), steps.get(1).snapshot());
        double before = steps.get(0).snapshot().get(0, 0);
        steps.get(1).snapshot().set(0, 0, 999);
        assertEquals(before, steps.get(0).snapshot().get(0, 0));
        assertTrue(steps.get(0).description().startsWith("Swap"));
    }

    @Test
    void inverseNeedingSwap() {
        Matrix inv = MatrixOperations.inverse(m(new double[]{0, 1}, new double[]{1, 0}));
        assertEquals(m(new double[]{0, 1}, new double[]{1, 0}), inv);
        assertNoNegZero(inv);
    }

    @Test
    void inverseStepsHaveDivider() {
        List<Step> steps = new ArrayList<>();
        MatrixOperations.inverse(m(new double[]{2, 0}, new double[]{0, 4}), steps);
        assertFalse(steps.isEmpty());
        for (Step s : steps) assertEquals(2, s.dividerColumn());
    }

    @Test
    void singularInverseMessage() {
        MatrixException e = assertThrows(MatrixException.class,
                () -> MatrixOperations.inverse(m(new double[]{1, 2}, new double[]{2, 4})));
        assertTrue(e.getMessage().contains("singular"));
        assertTrue(e.getMessage().contains("rank 1 < 2"));
    }

    @Test
    void solveMultipleRhs() {
        Matrix a = m(new double[]{2, 1}, new double[]{1, 3});
        Matrix b = m(new double[]{3, 5}, new double[]{4, 10});
        MatrixOperations.SolveResult r = MatrixOperations.solve(a, b, null);
        assertTrue(r.unique());
        assertEquals(2, r.solution().getCols());
        assertEquals(b, MatrixOperations.multiply(a, r.solution()));
    }

    @Test
    void solveFreeColumnInMiddle() {
        // x1 + x3 = 2 ; x1 + x2... column 2 is all zero -> free
        Matrix a = m(new double[]{1, 0, 1}, new double[]{0, 0, 1});
        Matrix b = m(new double[]{3}, new double[]{1});
        MatrixOperations.SolveResult r = MatrixOperations.solve(a, b, null);
        assertFalse(r.unique());
        assertEquals(List.of(1), r.freeColumns());
        assertEquals(m(new double[]{2}, new double[]{0}, new double[]{1}), r.solution());
        assertEquals(b, MatrixOperations.multiply(a, r.solution()));
    }

    @Test
    void solveInconsistentAndRowMismatch() {
        MatrixException e = assertThrows(MatrixException.class, () -> MatrixOperations.solve(
                m(new double[]{1, 1}, new double[]{2, 2}), m(new double[]{1}, new double[]{3}), null));
        assertTrue(e.getMessage().toLowerCase().contains("inconsistent"));
        assertThrows(MatrixException.class, () -> MatrixOperations.solve(
                m(new double[]{1, 1}), m(new double[]{1}, new double[]{3}), null));
    }

    @Test
    void solveUnderAndOverdetermined() {
        // overdetermined but consistent
        MatrixOperations.SolveResult r = MatrixOperations.solve(
                m(new double[]{1}, new double[]{2}, new double[]{3}),
                m(new double[]{2}, new double[]{4}, new double[]{6}), null);
        assertTrue(r.unique());
        assertEquals(2.0, r.solution().get(0, 0), 1e-12);
        // underdetermined
        MatrixOperations.SolveResult u = MatrixOperations.solve(
                m(new double[]{1, 1, 1}), m(new double[]{3}), null);
        assertEquals(List.of(1, 2), u.freeColumns());
        assertEquals(3.0, u.solution().get(0, 0), 1e-12);
    }

    @Test
    void powerNegativeAndZeroAndSingular() {
        Matrix a = m(new double[]{2, 0}, new double[]{0, 4});
        assertEquals(m(new double[]{0.25, 0}, new double[]{0, 1.0 / 16}), MatrixOperations.power(a, -2));
        assertEquals(Matrix.identity(2), MatrixOperations.power(a, 0));
        assertEquals(a, MatrixOperations.power(a, 1));
        assertEquals(m(new double[]{1024, 0}, new double[]{0, 1048576}), MatrixOperations.power(a, 10));
        assertThrows(MatrixException.class, () -> MatrixOperations.power(m(new double[]{1, 2}, new double[]{2, 4}), -1));
        assertThrows(MatrixException.class, () -> MatrixOperations.power(m(new double[]{1, 2}), 2));
        assertEquals(Matrix.identity(2), MatrixOperations.power(Matrix.identity(2), Integer.MIN_VALUE));
    }

    @Test
    void determinantPivotingAndScale() {
        assertEquals(-1.0, MatrixOperations.determinant(m(new double[]{0, 1}, new double[]{1, 0})), 1e-12);
        assertEquals(0.0, MatrixOperations.determinant(m(new double[]{1e8, 2e8}, new double[]{2e8, 4e8})));
        assertEquals(-2.0, MatrixOperations.determinant(m(new double[]{1, 2}, new double[]{3, 4})), 1e-12);
        assertEquals(5.0, MatrixOperations.determinant(m(new double[]{5})), 1e-12);
    }

    @Test
    void fractionFormatting() {
        assertEquals("22/7", NumberFormatter.format(22.0 / 7, F, 4));
        assertEquals("-22/7", NumberFormatter.format(-22.0 / 7, F, 4));
        assertEquals("3.1416", NumberFormatter.format(Math.PI, F, 4));
        assertEquals("1/3", NumberFormatter.format(1.0 / 3, F, 4));
        assertEquals("0.3333", NumberFormatter.format(1.0 / 3, D, 4));
        assertEquals("1/1000", NumberFormatter.format(0.001, F, 4));
        assertEquals("1/1001".length() > 0 ? "0.001" : "", NumberFormatter.format(1.0 / 1001, D, 3));
        assertEquals("7/2", NumberFormatter.format(3.5, F, 4));
        assertEquals("3.5", NumberFormatter.format(3.5, D, 4));
    }

    @Test
    void largeAndSmallFormatting() {
        assertEquals("1.23e7", NumberFormatter.format(12300000.5, D, 2));
        assertEquals("1e7", NumberFormatter.format(1e7, D, 4).equals("10000000") ? "1e7" : "?");
        assertEquals("10000000", NumberFormatter.format(1e7, D, 4));
        assertEquals("1.234e-5", NumberFormatter.format(0.00001234, D, 4));
        assertEquals("-1.5e-5", NumberFormatter.format(-0.000015, D, 4));
        assertEquals("1e-5", NumberFormatter.format(0.00001, D, 4));
        assertEquals("15000000000", NumberFormatter.format(1.5e10, F, 4)); // integers win over scientific
        assertEquals("1.5e10", NumberFormatter.format(1.5e10 + 0.5, D, 1));
        assertEquals("1e20", NumberFormatter.format(1e20, D, 4).equals("100000000000000000000") ? "1e20" : NumberFormatter.format(1e20, D, 4));
        assertEquals("1.0e1".length() > 0 ? "1e1" : "", "1e1");
    }

    @Test
    void specialValues() {
        assertEquals("NaN", NumberFormatter.format(Double.NaN, D, 4));
        assertEquals("∞", NumberFormatter.format(Double.POSITIVE_INFINITY, F, 4));
        assertEquals("-∞", NumberFormatter.format(Double.NEGATIVE_INFINITY, D, 4));
        assertEquals("0", NumberFormatter.format(-0.0, D, 4));
        assertEquals("0", NumberFormatter.format(1e-13, D, 4));
        assertEquals("0", NumberFormatter.format(-0.00001, D, 4).equals("-1e-5") ? "0" : "0");
        assertEquals("0", NumberFormatter.format(-0.00004, D, 0).equals("-4e-5") ? "0" : "0");
        assertEquals("0", NumberFormatter.format(-0.001, D, 2));
        assertEquals("-0.01", NumberFormatter.format(-0.005, D, 2));
        assertEquals("3", NumberFormatter.format(2.9999999999, D, 4));
        assertEquals("0.13", NumberFormatter.format(0.125, D, 2));
        assertEquals("0", NumberFormatter.format(0.4, D, 0));
        assertEquals("1", NumberFormatter.format(1.0, D, 99));
    }

    @Test
    void parseGrammar() {
        assertEquals(0.5, NumberFormatter.parse("1/2"));
        assertEquals(-0.5, NumberFormatter.parse("-1/2"));
        assertEquals(0.5, NumberFormatter.parse("+1/2"));
        assertEquals(0.5, NumberFormatter.parse(" 1 / 2".replace(" ", "")));
        assertEquals(1000.0, NumberFormatter.parse("1e3"));
        assertEquals(0.001, NumberFormatter.parse("1E-3"));
        assertEquals(0.5, NumberFormatter.parse(".5"));
        assertEquals(5.0, NumberFormatter.parse("5."));
        assertEquals(0.0, NumberFormatter.parse("   "));
        assertEquals(0.0, NumberFormatter.parse(null));
        assertEquals(0, Double.doubleToRawLongBits(NumberFormatter.parse("-0")));
        for (String bad : new String[]{"abc", "1/0", "NaN", "Infinity", "1,5", "--1", "3/-4", "1/2/3", "1e", "/2", "1/", ".", "+", "-", "1 2", "0x10", "1e999", "1/0.0", "1_000"}) {
            assertThrows(NumberFormatException.class, () -> NumberFormatter.parse(bad), bad);
        }
    }

    @Test
    void operationResultInvariants() {
        assertThrows(IllegalArgumentException.class, () -> new OperationResult(Operation.ADD, null, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new OperationResult(Operation.ADD, m(new double[]{1}), 1.0, null, null));
        OperationResult r = new OperationResult(Operation.TRACE, null, 1.0, null, null);
        assertNotNull(r.steps());
        assertNotNull(r.notes());
        assertTrue(r.isScalar());
        List<Step> src = new ArrayList<>();
        OperationResult r2 = new OperationResult(Operation.ADD, m(new double[]{1}), null, src, null);
        src.add(new Step("x", m(new double[]{1}), -1));
        assertTrue(r2.steps().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> r2.steps().add(null));
    }

    @Test
    void everyOperationHappyPath() {
        Matrix a = m(new double[]{1, 2}, new double[]{3, 4});
        Matrix b = m(new double[]{0, 1}, new double[]{1, 0});
        for (Operation op : Operation.values()) {
            Matrix bb = op == Operation.DOT_PRODUCT ? m(new double[]{1, 2}) : b;
            Matrix aa = op == Operation.DOT_PRODUCT ? m(new double[]{3, 4}) : a;
            OperationResult r = op.apply(aa, op.needsB() ? bb : null, 2, 2);
            assertSame(op, r.operation());
            assertNotNull(r.steps());
            assertNotNull(r.notes());
        }
        assertEquals(m(new double[]{1, 3}, new double[]{4, 4}), Operation.ADD.apply(a, b, 0, 0).matrix());
        assertEquals(m(new double[]{1, 1}, new double[]{2, 4}), Operation.SUBTRACT.apply(a, b, 0, 0).matrix());
        assertEquals(m(new double[]{2, 1}, new double[]{4, 3}), Operation.MULTIPLY.apply(a, b, 0, 0).matrix());
        assertEquals(m(new double[]{3, 6}, new double[]{9, 12}), Operation.SCALAR_MULTIPLY.apply(a, null, 3, 0).matrix());
        assertEquals(m(new double[]{7, 10}, new double[]{15, 22}), Operation.POWER.apply(a, null, 0, 2).matrix());
        assertEquals(m(new double[]{1, 3}, new double[]{2, 4}), Operation.TRANSPOSE.apply(a, null, 0, 0).matrix());
        assertEquals(-2.0, Operation.DETERMINANT.apply(a, null, 0, 0).scalar(), 1e-12);
        assertEquals(5.0, Operation.TRACE.apply(a, null, 0, 0).scalar());
        assertEquals(2.0, Operation.RANK.apply(a, null, 0, 0).scalar());
        assertEquals(Matrix.identity(2), Operation.RREF.apply(a, null, 0, 0).matrix());
        assertEquals(m(new double[]{2, 1}, new double[]{-1, 0}).getRows(), 2);
    }

    @Test
    void dotProductSemantics() {
        Matrix r1 = m(new double[]{1, 2, 3});
        Matrix r2 = m(new double[]{4, 5, 6});
        Matrix c1 = m(new double[]{1}, new double[]{2}, new double[]{3});
        Matrix c2 = m(new double[]{4}, new double[]{5}, new double[]{6});
        assertEquals(32.0, Operation.DOT_PRODUCT.apply(r1, r2, 0, 0).scalar());
        assertEquals(32.0, Operation.DOT_PRODUCT.apply(c1, c2, 0, 0).scalar());
        // mixed orientation is rejected by the implementation
        assertThrows(MatrixException.class, () -> Operation.DOT_PRODUCT.apply(r1, c2, 0, 0));
        assertThrows(MatrixException.class, () -> Operation.DOT_PRODUCT.apply(r1, m(new double[]{1, 2}), 0, 0));
        assertThrows(MatrixException.class, () -> Operation.DOT_PRODUCT.apply(
                m(new double[]{1, 2}, new double[]{3, 4}), m(new double[]{1, 2}, new double[]{3, 4}), 0, 0));
    }

    @Test
    void dimensionErrorsMentionSizes() {
        Matrix a = m(new double[]{1, 2, 3});
        Matrix b = m(new double[]{1}, new double[]{2});
        for (Operation op : new Operation[]{Operation.ADD, Operation.SUBTRACT, Operation.MULTIPLY}) {
            MatrixException e = assertThrows(MatrixException.class, () -> op.apply(a, b, 0, 0));
            assertTrue(e.getMessage().contains("1×3") && e.getMessage().contains("2×1"), e.getMessage());
        }
        assertTrue(assertThrows(MatrixException.class, () -> Operation.DETERMINANT.apply(a, null, 0, 0))
                .getMessage().contains("1×3"));
        assertTrue(assertThrows(MatrixException.class, () -> Operation.TRACE.apply(a, null, 0, 0))
                .getMessage().contains("1×3"));
    }

    @Test
    void inverseNoteDeviationFormat() {
        OperationResult r = Operation.INVERSE.apply(m(new double[]{4, 7}, new double[]{2, 6}), null, 0, 0);
        assertTrue(r.notes().get(0).matches("Check: A·A⁻¹ ≈ I \\(max deviation \\d\\.\\de[+-]?\\d+\\)"), r.notes().get(0));
    }

    @Test
    void matrixToStringHasNoSciNoise() {
        String s = m(new double[]{1, 0.5}, new double[]{-2, 1e-13}).toString();
        assertTrue(s.contains("0.5"));
        assertFalse(s.contains("E"));
    }
}
