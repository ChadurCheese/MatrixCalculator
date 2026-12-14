package core;

import static core.NumberFormatter.Mode.DECIMAL;
import static core.NumberFormatter.Mode.FRACTION;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NumberFormatterTest {
    @Test
    void formats() {
        assertEquals("1/2", NumberFormatter.format(0.5, FRACTION, 4));
        assertEquals("-1/3", NumberFormatter.format(-1 / 3.0, FRACTION, 4));
        assertEquals("2", NumberFormatter.format(2.0, FRACTION, 4));
        assertEquals("0", NumberFormatter.format(-0.0, DECIMAL, 4));
        assertEquals("0", NumberFormatter.format(1e-13, DECIMAL, 4));
        assertEquals("3.1416", NumberFormatter.format(Math.PI, FRACTION, 4));
        assertEquals("1234567", NumberFormatter.format(1234567.0, DECIMAL, 4));
        assertEquals("1.23e7", NumberFormatter.format(12345678.9, DECIMAL, 2));
        assertEquals("1.234e-5", NumberFormatter.format(0.00001234, DECIMAL, 4));
        assertEquals("1.5", NumberFormatter.format(1.5, DECIMAL, 4));
        assertEquals("-3", NumberFormatter.format(-3.0000000001, DECIMAL, 4));
        assertEquals("NaN", NumberFormatter.format(Double.NaN, DECIMAL, 4));
        assertEquals("∞", NumberFormatter.format(Double.POSITIVE_INFINITY, DECIMAL, 4));
        assertEquals("-∞", NumberFormatter.format(Double.NEGATIVE_INFINITY, DECIMAL, 4));
        assertEquals("0.3333", NumberFormatter.format(1 / 3.0, DECIMAL, 4));
    }

    @Test
    void parsesValid() {
        assertEquals(0.5, NumberFormatter.parse("1/2"), 1e-12);
        assertEquals(-3, NumberFormatter.parse(" -3 "), 1e-12);
        assertEquals(4, NumberFormatter.parse("+4"), 1e-12);
        assertEquals(1e-3, NumberFormatter.parse("1e-3"), 1e-15);
        assertEquals(0.5, NumberFormatter.parse(".5"), 1e-12);
        assertEquals(5, NumberFormatter.parse("5."), 1e-12);
        assertEquals(0, NumberFormatter.parse(""), 0);
    }

    @Test
    void parsesInvalid() {
        for (String s : new String[] {"abc", "1/0", "NaN", "1,5", "--1", "3/-4", "1e999", "1/"}) {
            assertThrows(NumberFormatException.class, () -> NumberFormatter.parse(s), s);
        }
    }
}
