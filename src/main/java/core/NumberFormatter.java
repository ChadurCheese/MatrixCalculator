package core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

public final class NumberFormatter {
    public enum Mode { DECIMAL, FRACTION }

    private static final String NUM = "(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?";
    private static final Pattern PATTERN = Pattern.compile("([+-]?)(" + NUM + ")(?:/(" + NUM + "))?");

    private NumberFormatter() {}

    public static String format(double v, Mode mode, int decimals) {
        int dec = Math.max(0, Math.min(10, decimals));
        if (Double.isNaN(v)) return "NaN";
        if (Double.isInfinite(v)) return v > 0 ? "∞" : "-∞";
        double abs = Math.abs(v);
        if (abs < 1e-12) return "0";
        if (Math.abs(v - Math.rint(v)) < 1e-9 && abs < 1e15) {
            return Long.toString((long) Math.rint(v));
        }
        if (mode == Mode.FRACTION) {
            String f = fraction(v);
            if (f != null) return f;
        }
        if (abs >= 1e7 || abs < 1e-4) {
            return scientific(v, dec);
        }
        String s = new BigDecimal(v).setScale(dec, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return s.equals("-0") ? "0" : s;
    }

    private static String fraction(double v) {
        double abs = Math.abs(v);
        if (abs > 1e9) return null;
        double x = abs;
        double h1 = 1, h0 = 0, k1 = 0, k0 = 1;
        double bestP = Double.NaN, bestQ = 1;
        for (int i = 0; i < 40; i++) {
            double a = Math.floor(x);
            double h = a * h1 + h0;
            double k = a * k1 + k0;
            if (k > 1000) break;
            h0 = h1; h1 = h;
            k0 = k1; k1 = k;
            bestP = h; bestQ = k;
            double frac = x - a;
            if (frac < 1e-12) break;
            x = 1.0 / frac;
        }
        if (Double.isNaN(bestP)) return null;
        if (Math.abs(abs - bestP / bestQ) < 1e-9 * Math.max(1, abs)) {
            long p = (long) bestP;
            long q = (long) bestQ;
            String sign = v < 0 ? "-" : "";
            return q == 1 ? sign + p : sign + p + "/" + q;
        }
        return null;
    }

    private static String scientific(double v, int dec) {
        BigDecimal bd = new BigDecimal(v);
        int exp = bd.precision() - bd.scale() - 1;
        BigDecimal mant = bd.movePointLeft(exp).setScale(dec, RoundingMode.HALF_UP);
        if (mant.abs().compareTo(BigDecimal.TEN) >= 0) {
            exp++;
            mant = bd.movePointLeft(exp).setScale(dec, RoundingMode.HALF_UP);
        }
        String m = mant.stripTrailingZeros().toPlainString();
        return m + "e" + exp;
    }

    public static double parse(String text) {
        if (text == null) return 0.0;
        String t = text.trim();
        if (t.isEmpty()) return 0.0;
        var m = PATTERN.matcher(t);
        if (!m.matches()) {
            throw new NumberFormatException("'" + t + "' is not a valid number (use forms like 3, -2.5, 1e-3 or 1/2)");
        }
        double num;
        double result;
        try {
            num = Double.parseDouble(m.group(2));
            if (m.group(3) != null) {
                double den = Double.parseDouble(m.group(3));
                if (den == 0) {
                    throw new NumberFormatException("'" + t + "': the denominator cannot be zero");
                }
                result = num / den;
            } else {
                result = num;
            }
        } catch (NumberFormatException e) {
            if (e.getMessage() != null && e.getMessage().contains("denominator")) throw e;
            throw new NumberFormatException("'" + t + "' is not a valid number");
        }
        if (m.group(1).equals("-")) result = -result;
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new NumberFormatException("'" + t + "' is too large or not a finite number");
        }
        return result == 0 ? 0.0 : result;
    }
}
