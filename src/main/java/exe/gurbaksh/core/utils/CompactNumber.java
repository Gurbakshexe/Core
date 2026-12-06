package exe.gurbaksh.core.utils;

public final class CompactNumber {
    private CompactNumber() {
    }

    public static String format(double d) {
        int n;
        if (!Double.isFinite(d)) {
            return Double.toString(d);
        }
        double d2 = Math.abs(d);
        if (d2 < 1000.0) {
            return CompactNumber.trim(d, 2);
        }
        String[] stringArray = new String[]{"k", "m", "b", "t", "q"};
        double d3 = d;
        for (n = -1; Math.abs(d3) >= 1000.0 && n < stringArray.length - 1; ++n) {
            d3 /= 1000.0;
        }
        return CompactNumber.trim(d3, 1) + stringArray[n];
    }

    private static String trim(double d, int n) {
        long l;
        double d2 = n == 1 ? 10.0 : 100.0;
        double d3 = (double)Math.round(d * d2) / d2;
        if (d3 == (double)(l = (long)d3)) {
            return Long.toString(l);
        }
        if (n == 1) {
            return Double.toString(d3);
        }
        double d4 = (double)Math.round(d3 * 10.0) / 10.0;
        if (d3 == d4) {
            return Double.toString(d4);
        }
        return Double.toString(d3);
    }
}

