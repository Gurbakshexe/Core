package exe.gurbaksh.paycore.Manager;

import exe.gurbaksh.paycore.Paycore;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    private final Paycore plugin;
    private FileConfiguration config;
    private String currencyFormat;
    private boolean abbreviationsEnabled;
    private List<String> abbreviationFormats;
    private double defaultBalance;
    private String economyProvider;
    private final boolean enablePayCommand = true;
    private final boolean enableMoneyCommand = true;
    private final boolean enableEcoCommand = true;
    private final boolean savePaymentHistory = false;
    private final int saveInterval = 300;

    public ConfigManager(Paycore plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        this.plugin.saveDefaultConfig();
        this.config = this.plugin.getConfig();
        this.economyProvider = this.config.getString("economy.provider", "VAULT");
        this.currencyFormat = this.config.getString("economy.currency-format", "#,##0.##");
        this.abbreviationsEnabled = this.config.getBoolean("economy.abbreviations.enabled", true);
        this.abbreviationFormats = this.config.getStringList("economy.abbreviations.formats");
        Object defaultObj = this.config.get("default-balance");
        if (defaultObj instanceof Number) {
            this.defaultBalance = ((Number)defaultObj).doubleValue();
        } else if (defaultObj instanceof String) {
            String raw = ((String)defaultObj).trim();
            this.defaultBalance = this.parseAbbreviatedNumber(raw);
            this.config.set("default-balance", (Object)this.defaultBalance);
            this.plugin.saveConfig();
        } else {
            this.defaultBalance = this.config.getDouble("default-balance", 0.0);
        }
        if (this.abbreviationFormats.isEmpty()) {
            this.abbreviationFormats = Arrays.asList("k", "m", "b", "t");
        }
        this.validateConfig();
    }

    public void reloadConfig() {
        this.plugin.reloadConfig();
        this.loadConfig();
    }

    public String getCurrencyFormat() {
        return this.currencyFormat;
    }

    public boolean isAbbreviationsEnabled() {
        return this.abbreviationsEnabled;
    }

    public List<String> getAbbreviationFormats() {
        return this.abbreviationFormats;
    }

    public double getDefaultBalance() {
        return this.defaultBalance;
    }

    public String getEconomyProvider() {
        return this.economyProvider;
    }

    public String getCurrencySingular() {
        return "$";
    }

    public String getCurrencyPlural() {
        return "$";
    }

    public int getSaveInterval() {
        return 300;
    }

    public boolean isSavePaymentHistoryEnabled() {
        return false;
    }

    public boolean isPayCommandEnabled() {
        return true;
    }

    public boolean isMoneyCommandEnabled() {
        return true;
    }

    public boolean isEcoCommandEnabled() {
        return true;
    }

    public DecimalFormat getDecimalFormat() {
        try {
            return new DecimalFormat(this.currencyFormat);
        }
        catch (IllegalArgumentException e) {
            return new DecimalFormat("#,##0.##");
        }
    }

    private void validateConfig() {
        if (this.defaultBalance < 0.0) {
            this.setDefaultBalance(0.0);
        }
        try {
            new DecimalFormat(this.currencyFormat);
        }
        catch (IllegalArgumentException e) {
            this.setCurrencyFormat("#,##0.##");
        }
    }

    public void setDefaultBalance(double defaultBalance) {
        this.defaultBalance = defaultBalance;
        this.config.set("default-balance", (Object)defaultBalance);
        this.plugin.saveConfig();
    }

    public void setCurrencyFormat(String format) {
        this.currencyFormat = format;
        this.config.set("economy.currency-format", (Object)format);
        this.plugin.saveConfig();
    }

    public void setAbbreviationsEnabled(boolean enabled) {
        this.abbreviationsEnabled = enabled;
        this.config.set("economy.abbreviations.enabled", (Object)enabled);
        this.plugin.saveConfig();
    }

    public void setEconomyProvider(String provider) {
        this.economyProvider = provider;
        this.config.set("economy.provider", (Object)provider);
        this.plugin.saveConfig();
    }

    private double parseAbbreviatedNumber(String input) {
        if (input == null || input.trim().isEmpty()) {
            return 0.0;
        }
        String s = input.trim().replace(',', '.');
        try {
            return Double.parseDouble(s);
        }
        catch (NumberFormatException numberFormatException) {
            String lower = s.toLowerCase();
            double multiplier = 1.0;
            if (lower.endsWith("k")) {
                multiplier = 1000.0;
            } else if (lower.endsWith("m")) {
                multiplier = 1000000.0;
            } else if (lower.endsWith("b")) {
                multiplier = 1.0E9;
            } else if (lower.endsWith("t")) {
                multiplier = 1.0E12;
            } else {
                return 0.0;
            }
            String numberPart = lower.substring(0, lower.length() - 1).trim();
            if (numberPart.isEmpty()) {
                return 0.0;
            }
            try {
                double base = Double.parseDouble(numberPart);
                return base * multiplier;
            }
            catch (NumberFormatException e) {
                return 0.0;
            }
        }
    }

    public boolean isDebugEnabled() {
        return false;
    }
}

