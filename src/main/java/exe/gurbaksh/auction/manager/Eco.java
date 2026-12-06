package exe.gurbaksh.auction.manager;

import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.manager.ConfigManager;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

public class Eco {
    private Eco() {
    }

    public static Double parsePrice(String input) {
        if (input == null) {
            return null;
        }
        String raw = input.trim().toLowerCase(Locale.ROOT);
        if (raw.isEmpty()) {
            return null;
        }
        raw = raw.replace(" ", "");
        raw = raw.replace(",", "");
        ConfigManager cfg = AuctionHouse.getInstance().getConfigManager();
        boolean abbrevEnabled = cfg.isAbbreviationsEnabled();
        List<String> formats = cfg.getAbbreviationFormats();
        try {
            if (abbrevEnabled && formats != null && !formats.isEmpty()) {
                for (int i = formats.size() - 1; i >= 0; --i) {
                    String suffix = formats.get(i).toLowerCase(Locale.ROOT);
                    if (suffix.isEmpty() || !raw.endsWith(suffix)) continue;
                    String numberPart = raw.substring(0, raw.length() - suffix.length());
                    if (numberPart.isEmpty()) {
                        return null;
                    }
                    double base = Double.parseDouble(numberPart);
                    double multiplier = Math.pow(1000.0, i + 1);
                    return base * multiplier;
                }
            }
            return Double.parseDouble(raw);
        }
        catch (NumberFormatException ex) {
            return null;
        }
    }

    public static String formatCurrency(double amount) {
        ConfigManager cfg = AuctionHouse.getInstance().getConfigManager();
        String pattern = cfg.getCurrencyFormat();
        if (pattern == null || pattern.isEmpty()) {
            pattern = "#,##0.##";
        }
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
        DecimalFormat df = new DecimalFormat(pattern, symbols);
        df.setGroupingUsed(true);
        df.setMinimumFractionDigits(0);
        df.setMaximumFractionDigits(2);
        return NumberFormatting.format(df, amount);
    }

    public static String format(double amount, boolean preferAbbreviated) {
        ConfigManager cfg = AuctionHouse.getInstance().getConfigManager();
        boolean useAbbrev = preferAbbreviated && cfg.isAbbreviationsEnabled();
        List<String> formats = cfg.getAbbreviationFormats();
        if (useAbbrev && formats != null && !formats.isEmpty()) {
            double abs = Math.abs(amount);
            for (int i = formats.size() - 1; i >= 0; --i) {
                double divisor = Math.pow(1000.0, i + 1);
                if (!(abs >= divisor)) continue;
                double val = amount / divisor;
                String basePattern = cfg.getCurrencyFormat();
                if (basePattern == null || basePattern.isEmpty()) {
                    basePattern = "#,##0.##";
                }
                DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
                DecimalFormat df = new DecimalFormat(basePattern, symbols);
                df.setGroupingUsed(true);
                df.setMinimumFractionDigits(0);
                df.setMaximumFractionDigits(2);
                String formatted = NumberFormatting.format(df, val);
                return formatted + formats.get(i);
            }
        }
        if (Math.abs(amount) >= 1.0E7) {
            DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
            DecimalFormat df = new DecimalFormat("#,###", symbols);
            df.setGroupingUsed(true);
            return NumberFormatting.format(df, amount);
        }
        return Eco.formatCurrency(amount);
    }
}

