package exe.gurbaksh.core.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class NumberFormatting {
    private NumberFormatting() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static String format(DecimalFormat decimalFormat, double d) {
        DecimalFormat decimalFormat2 = decimalFormat;
        synchronized (decimalFormat2) {
            DecimalFormatSymbols decimalFormatSymbols = decimalFormat.getDecimalFormatSymbols();
            if (decimalFormatSymbols.getDecimalSeparator() != '.' || decimalFormatSymbols.getGroupingSeparator() != ',') {
                decimalFormat.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.ROOT));
            }
            return decimalFormat.format(d);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static String format(DecimalFormat decimalFormat, long l) {
        DecimalFormat decimalFormat2 = decimalFormat;
        synchronized (decimalFormat2) {
            DecimalFormatSymbols decimalFormatSymbols = decimalFormat.getDecimalFormatSymbols();
            if (decimalFormatSymbols.getDecimalSeparator() != '.' || decimalFormatSymbols.getGroupingSeparator() != ',') {
                decimalFormat.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.ROOT));
            }
            return decimalFormat.format(l);
        }
    }

    public static String stringFormat(String string, Object[] objectArray) {
        return String.format(Locale.ROOT, string, objectArray);
    }
}

