package exe.gurbaksh.sell.utils;

import exe.gurbaksh.core.utils.NumberFormatting;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.configuration.file.FileConfiguration;

public class CurrencyFormatter {
    private final DecimalFormat currencyFormat;
    private final boolean abbreviationsEnabled;
    private final String currencySymbol;
    private static final Pattern ABBREVIATION_PATTERN = Pattern.compile("([0-9.]+)([kmbt])", 2);

    public CurrencyFormatter(FileConfiguration config) {
        String format = config.getString("economy.currency-format", "#,##0.##");
        this.currencyFormat = new DecimalFormat(format, new DecimalFormatSymbols(Locale.GERMAN));
        this.abbreviationsEnabled = config.getBoolean("economy.abbreviations.enabled", true);
        this.currencySymbol = "$";
    }

    public String format(double amount) {
        if (!this.abbreviationsEnabled) {
            String var10000 = this.currencySymbol;
            return var10000 + NumberFormatting.format(this.currencyFormat, amount);
        }
        return this.formatWithAbbreviations(amount);
    }

    private String formatWithAbbreviations(double amount) {
        if (this.abbreviationsEnabled && !(amount < 1000.0)) {
            double formattedAmount;
            String[] suffixes = new String[]{"", "K", "M", "B", "T"};
            int suffixIndex = 0;
            for (formattedAmount = amount; formattedAmount >= 1000.0 && suffixIndex < suffixes.length - 1; formattedAmount /= 1000.0, ++suffixIndex) {
            }
            DecimalFormat abbrevFormat = new DecimalFormat("#.##", new DecimalFormatSymbols(Locale.GERMAN));
            String var10000 = this.currencySymbol;
            return var10000 + NumberFormatting.format(abbrevFormat, formattedAmount) + suffixes[suffixIndex];
        }
        String var10000 = this.currencySymbol;
        return var10000 + NumberFormatting.format(this.currencyFormat, amount);
    }

    public double parseAbbreviatedAmount(String input) {
        if (this.abbreviationsEnabled && input != null && !input.isEmpty()) {
            try {
                String cleaned = input.replace(this.currencySymbol, "").trim();
                Matcher matcher = ABBREVIATION_PATTERN.matcher(cleaned);
                if (matcher.matches()) {
                    double number = Double.parseDouble(matcher.group(1));
                    switch (matcher.group(2).toLowerCase()) {
                        case "K": {
                            return number * 1000.0;
                        }
                        case "M": {
                            return number * 1000000.0;
                        }
                        case "B": {
                            return number * 1.0E9;
                        }
                        case "T": {
                            return number * 1.0E12;
                        }
                    }
                    return number;
                }
                return Double.parseDouble(cleaned);
            }
            catch (NumberFormatException var9) {
                return 0.0;
            }
        }
        return 0.0;
    }

    public boolean isAbbreviationsEnabled() {
        return this.abbreviationsEnabled;
    }

    public String getCurrencySymbol() {
        return this.currencySymbol;
    }
}

