package exe.gurbaksh.auction.manager;

import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.manager.Eco;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    private FileConfiguration config;

    public void setupConfig() {
        AuctionHouse.getInstance().saveDefaultConfig();
        this.config = AuctionHouse.getInstance().getConfig();
        this.config.addDefault("auction.duration-hours", (Object)24);
        this.config.addDefault("auction.fee-percentage", (Object)0);
        this.config.addDefault("auction.minimum-price", (Object)1.0);
        this.config.addDefault("auction.maximum-price", (Object)1000000.0);
        this.config.addDefault("auction.expire-check-interval", (Object)60);
        this.config.addDefault("blacklist-items", Arrays.asList("BEDROCK", "BARRIER", "COMMAND_BLOCK"));
        this.config.addDefault("economy.provider", (Object)"VAULT");
        this.config.addDefault("economy.currency-format", (Object)"#,##0.##");
        this.config.addDefault("economy.abbreviations.enabled", (Object)true);
        this.config.addDefault("economy.abbreviations.formats", Arrays.asList("k", "m", "b", "t"));
        this.config.options().copyDefaults(true);
        AuctionHouse.getInstance().saveConfig();
    }

    public int getAuctionDurationHours() {
        return this.config.getInt("auction.duration-hours", 24);
    }

    public double getFeePercentage() {
        return this.config.getDouble("auction.fee-percentage", 0.0);
    }

    public double getMinimumPrice() {
        return this.config.getDouble("auction.minimum-price", 1.0);
    }

    public double getMaximumPrice() {
        return this.config.getDouble("auction.maximum-price", 1000000.0);
    }

    public String getFormattedMaximumPrice() {
        double maxPrice = this.getMaximumPrice();
        return Eco.format(maxPrice, true);
    }

    public String getFormattedMinimumPrice() {
        double minPrice = this.getMinimumPrice();
        return Eco.format(minPrice, true);
    }

    public int getExpireCheckInterval() {
        return this.config.getInt("auction.expire-check-interval", 60);
    }

    public List<String> getBlacklistItems() {
        return this.config.getStringList("blacklist-items");
    }

    public boolean isBlacklisted(Material material) {
        if (material == null) {
            return false;
        }
        List<String> blacklist = this.getBlacklistItems();
        for (String item : blacklist) {
            if (!item.equalsIgnoreCase(material.name())) continue;
            return true;
        }
        return false;
    }

    public String getEconomyProvider() {
        return this.config.getString("economy.provider", "VAULT");
    }

    public String getCurrencyFormat() {
        return this.config.getString("economy.currency-format", "#,##0.##");
    }

    public boolean isAbbreviationsEnabled() {
        return this.config.getBoolean("economy.abbreviations.enabled", true);
    }

    public List<String> getAbbreviationFormats() {
        return this.config.getStringList("economy.abbreviations.formats");
    }
}

