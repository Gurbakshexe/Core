package exe.gurbaksh.shop.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.io.File;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class EconomyManager {
    private final FeatureModule plugin;
    private FileConfiguration config;
    private String currencyFormat;
    private boolean abbreviationsEnabled;
    private List<String> abbreviationFormats;
    private String provider;

    public EconomyManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.reload();
    }

    public void reload() {
        try {
            File configFile = new File(this.plugin.getDataFolder(), "config.yml");
            if (!configFile.exists()) {
                this.plugin.saveResource("config.yml", false);
            }
            this.config = YamlConfiguration.loadConfiguration((File)configFile);
            this.loadEconomyConfig();
        }
        catch (Exception e) {
            this.setDefaultValues();
        }
    }

    private void loadEconomyConfig() {
        ConfigurationSection economySection = this.config.getConfigurationSection("economy");
        if (economySection != null) {
            this.provider = economySection.getString("provider", "VAULT");
            this.currencyFormat = economySection.getString("currency-format", "#,##0.##");
            ConfigurationSection abbreviationsSection = economySection.getConfigurationSection("abbreviations");
            if (abbreviationsSection != null) {
                this.abbreviationsEnabled = abbreviationsSection.getBoolean("enabled", true);
                this.abbreviationFormats = abbreviationsSection.getStringList("formats");
                if (this.abbreviationFormats == null || this.abbreviationFormats.isEmpty()) {
                    this.abbreviationFormats = this.getDefaultAbbreviations();
                }
            } else {
                this.abbreviationsEnabled = true;
                this.abbreviationFormats = this.getDefaultAbbreviations();
            }
        } else {
            this.setDefaultValues();
        }
    }

    private List<String> getDefaultAbbreviations() {
        ArrayList<String> list = new ArrayList<String>();
        list.add("K");
        list.add("M");
        list.add("B");
        list.add("T");
        return list;
    }

    private void setDefaultValues() {
        this.provider = "VAULT";
        this.currencyFormat = "#,##0.##";
        this.abbreviationsEnabled = true;
        this.abbreviationFormats = this.getDefaultAbbreviations();
    }

    public double parsePrice(Object priceObject) {
        if (priceObject == null) {
            return 0.0;
        }
        if (priceObject instanceof Number) {
            return ((Number)priceObject).doubleValue();
        }
        String priceString = priceObject.toString().trim();
        if (priceString.isEmpty()) {
            return 0.0;
        }
        try {
            return Double.parseDouble(priceString);
        }
        catch (NumberFormatException e) {
            String lowerCase = priceString.toLowerCase().trim();
            try {
                if (lowerCase.endsWith("k")) {
                    String numberPart = lowerCase.substring(0, lowerCase.length() - 1).trim();
                    double number = this.parseNumberWithComma(numberPart);
                    return number * 1000.0;
                }
                if (lowerCase.endsWith("m")) {
                    String numberPart = lowerCase.substring(0, lowerCase.length() - 1).trim();
                    double number = this.parseNumberWithComma(numberPart);
                    return number * 1000000.0;
                }
                if (lowerCase.endsWith("b")) {
                    String numberPart = lowerCase.substring(0, lowerCase.length() - 1).trim();
                    double number = this.parseNumberWithComma(numberPart);
                    return number * 1.0E9;
                }
                if (lowerCase.endsWith("t")) {
                    String numberPart = lowerCase.substring(0, lowerCase.length() - 1).trim();
                    double number = this.parseNumberWithComma(numberPart);
                    return number * 1.0E12;
                }
                return this.parseNumberWithComma(lowerCase);
            }
            catch (NumberFormatException ex) {
                return 0.0;
            }
        }
    }

    private double parseNumberWithComma(String numberString) {
        String normalized = numberString.replace(',', '.');
        if ((normalized = normalized.replaceAll("[^\\d.-]", "")).isEmpty()) {
            throw new NumberFormatException("Empty string after cleaning");
        }
        return Double.parseDouble(normalized);
    }

    public double parsePriceFromString(String priceString) {
        if (priceString == null || priceString.trim().isEmpty()) {
            return 0.0;
        }
        priceString = priceString.trim().toUpperCase();
        priceString = priceString.replace("$", "").replace("\u20ac", "").replace("\u00a3", "");
        double multiplier = 1.0;
        String numberPart = priceString;
        if (priceString.endsWith("K")) {
            multiplier = 1000.0;
            numberPart = priceString.substring(0, priceString.length() - 1);
        } else if (priceString.endsWith("M")) {
            multiplier = 1000000.0;
            numberPart = priceString.substring(0, priceString.length() - 1);
        } else if (priceString.endsWith("B")) {
            multiplier = 1.0E9;
            numberPart = priceString.substring(0, priceString.length() - 1);
        } else if (priceString.endsWith("T")) {
            multiplier = 1.0E12;
            numberPart = priceString.substring(0, priceString.length() - 1);
        }
        numberPart = numberPart.replace(',', '.');
        try {
            double number = Double.parseDouble(numberPart);
            return number * multiplier;
        }
        catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public String formatMoney(double amount) {
        if (amount < 0.0) {
            return "0";
        }
        if (this.abbreviationsEnabled && amount >= 1000.0) {
            return this.formatWithAbbreviations(amount);
        }
        return this.formatWithoutAbbreviations(amount);
    }

    private String formatWithAbbreviations(double amount) {
        try {
            String[] suffixes = this.abbreviationFormats.toArray(new String[0]);
            if (amount >= 1.0E12 && suffixes.length >= 4) {
                double value = amount / 1.0E12;
                DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
                return NumberFormatting.format(df, value) + suffixes[3];
            }
            if (amount >= 1.0E9 && suffixes.length >= 3) {
                double value = amount / 1.0E9;
                DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
                return NumberFormatting.format(df, value) + suffixes[2];
            }
            if (amount >= 1000000.0 && suffixes.length >= 2) {
                double value = amount / 1000000.0;
                DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
                return NumberFormatting.format(df, value) + suffixes[1];
            }
            if (amount >= 1000.0 && suffixes.length >= 1) {
                double value = amount / 1000.0;
                DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
                return NumberFormatting.format(df, value) + suffixes[0];
            }
            DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
            return NumberFormatting.format(df, amount);
        }
        catch (Exception e) {
            return String.valueOf(amount);
        }
    }

    private String formatWithoutAbbreviations(double amount) {
        try {
            DecimalFormat df = new DecimalFormat(this.currencyFormat, new DecimalFormatSymbols(Locale.GERMAN));
            return NumberFormatting.format(df, amount);
        }
        catch (Exception e) {
            return String.valueOf(amount);
        }
    }

    public String formatMoneyWithCurrency(double amount, String currencyName) {
        String formattedAmount = this.formatMoney(amount);
        return "$" + formattedAmount;
    }

    public void testPriceParsing() {
        String[] testCases = new String[]{"2.5k", "1.2m", "3b", "1.5t", "1500", "25.50", "25,50", "1.000,50", "2,5k", "1,2m", "1000", "0.5"};
        for (String testCase : testCases) {
            try {
                double d = this.parsePriceFromString(testCase);
            }
            catch (Exception exception) { CoreLog.warn("EconomyManager", exception); }
        }
    }

    public void testFormatting() {
        double[] testAmounts = new double[]{500.0, 1500.0, 25000.0, 1000000.0, 2.5E7, 1.0E9, 3.5E10, 1.0E12, 5.0E12};
        for (double amount : testAmounts) {
            try {
                String string = this.formatMoneyWithCurrency(amount, "");
            }
            catch (Exception exception) { CoreLog.warn("EconomyManager", exception); }
        }
    }

    public String getProvider() {
        return this.provider;
    }

    public String getCurrencyFormat() {
        return this.currencyFormat;
    }

    public boolean isAbbreviationsEnabled() {
        return this.abbreviationsEnabled;
    }

    public List<String> getAbbreviationFormats() {
        return new ArrayList<String>(this.abbreviationFormats);
    }

    public void setAbbreviationsEnabled(boolean enabled) {
        this.abbreviationsEnabled = enabled;
    }

    public void setCurrencyFormat(String format) {
        this.currencyFormat = format;
    }

    public void setAbbreviationFormats(List<String> formats) {
        this.abbreviationFormats = new ArrayList<String>(formats);
    }

    public void saveToConfig() {
        ConfigurationSection economySection = this.config.createSection("economy");
        economySection.set("provider", (Object)this.provider);
        economySection.set("currency-format", (Object)this.currencyFormat);
        ConfigurationSection abbreviationsSection = economySection.createSection("abbreviations");
        abbreviationsSection.set("enabled", (Object)this.abbreviationsEnabled);
        abbreviationsSection.set("formats", this.abbreviationFormats);
        try {
            this.config.save(new File(this.plugin.getDataFolder(), "config.yml"));
        }
        catch (Exception exception) { CoreLog.warn("EconomyManager", exception); }
    }
}

