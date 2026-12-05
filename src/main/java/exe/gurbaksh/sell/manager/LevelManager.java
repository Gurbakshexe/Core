package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.models.PriceModel;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class LevelManager {
    private final Sell plugin;
    private final CurrencyFormatter currencyFormatter;
    private final PriceManager priceManager;
    private double baseMultiplier = 1.0;
    private double baseVipMultiplier = 1.0;
    private final Map<String, CategoryLevelConfig> categoryConfigs = new HashMap<String, CategoryLevelConfig>();
    private final Map<String, Set<String>> categoryMaterials = new HashMap<String, Set<String>>();
    private final Set<String> availableCategories = new HashSet<String>();

    public LevelManager(Sell plugin, CurrencyFormatter currencyFormatter, PriceManager priceManager) {
        this.plugin = plugin;
        this.currencyFormatter = currencyFormatter;
        this.priceManager = priceManager;
        this.loadCategoriesFromPriceManager();
        this.loadLevelConfig();
    }

    private void loadCategoriesFromPriceManager() {
        String[] defaultCategories;
        this.categoryMaterials.clear();
        this.availableCategories.clear();
        Map<String, PriceModel> priceCategories = this.priceManager.getPriceCategories();
        for (Map.Entry<String, PriceModel> entry : priceCategories.entrySet()) {
            String categoryName = entry.getKey().toLowerCase();
            PriceModel priceModel = entry.getValue();
            HashSet<String> materials = new HashSet<String>();
            for (Material material : priceModel.getAllPrices().keySet()) {
                materials.add(material.name());
            }
            this.categoryMaterials.put(categoryName, materials);
            this.availableCategories.add(categoryName);
        }
        for (String cat : defaultCategories = new String[]{"ores", "blocks", "mobs", "books", "crops", "fish", "natural", "potions", "tools"}) {
            if (this.categoryMaterials.containsKey(cat)) continue;
            this.categoryMaterials.put(cat, new HashSet());
            this.availableCategories.add(cat);
        }
    }

    private void loadLevelConfig() {
        File levelFile = new File(this.plugin.getDataFolder(), "level.yml");
        if (!levelFile.exists()) {
            this.createDefaultLevelConfig(levelFile);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)levelFile);
        this.baseMultiplier = config.getDouble("base-multiplier", 1.0);
        this.baseVipMultiplier = config.getDouble("base-vip-multiplier", 1.0);
        this.categoryConfigs.clear();
        for (String category : this.availableCategories) {
            CategoryLevelConfig catConfig = new CategoryLevelConfig(category, this.baseMultiplier);
            if (config.contains(category)) {
                for (String levelKey : config.getConfigurationSection(category).getKeys(false)) {
                    try {
                        int level = Integer.parseInt(levelKey);
                        double amountNeeded = config.getDouble(category + "." + levelKey + ".amountNeeded");
                        double multiplier = config.getDouble(category + "." + levelKey + ".multi");
                        catConfig.addLevel(level, amountNeeded, multiplier);
                    }
                    catch (NumberFormatException numberFormatException) { CoreLog.debug("LevelManager", numberFormatException); }
                }
            }
            if (catConfig.getMaxLevel() == 0) {
                this.createDefaultLevels(catConfig);
            }
            this.categoryConfigs.put(category, catConfig);
        }
    }

    private void createDefaultLevelConfig(File levelFile) {
        try {
            levelFile.getParentFile().mkdirs();
            YamlConfiguration config = new YamlConfiguration();
            config.set("base-multiplier", (Object)1.0);
            config.set("base-vip-multiplier", (Object)1.1);
            for (String category : this.availableCategories) {
                for (int i = 1; i <= 20; ++i) {
                    double multiplier;
                    double amountNeeded;
                    if (i == 1) {
                        amountNeeded = 25000.0;
                        multiplier = 1.1;
                    } else if (i == 2) {
                        amountNeeded = 150000.0;
                        multiplier = 1.2;
                    } else if (i == 3) {
                        amountNeeded = 500000.0;
                        multiplier = 1.3;
                    } else if (i == 4) {
                        amountNeeded = 1000000.0;
                        multiplier = 1.4;
                    } else if (i == 5) {
                        amountNeeded = 5000000.0;
                        multiplier = 1.5;
                    } else if (i == 6) {
                        amountNeeded = 2.5E7;
                        multiplier = 1.6;
                    } else if (i == 7) {
                        amountNeeded = 2.5E8;
                        multiplier = 1.7;
                    } else if (i == 8) {
                        amountNeeded = 5.5E8;
                        multiplier = 1.8;
                    } else if (i == 9) {
                        amountNeeded = 8.5E8;
                        multiplier = 1.9;
                    } else if (i == 10) {
                        amountNeeded = 1.0E9;
                        multiplier = 2.0;
                    } else if (i == 11) {
                        amountNeeded = 2.0E9;
                        multiplier = 2.1;
                    } else if (i == 12) {
                        amountNeeded = 4.0E9;
                        multiplier = 2.2;
                    } else if (i == 13) {
                        amountNeeded = 8.0E9;
                        multiplier = 2.3;
                    } else if (i == 14) {
                        amountNeeded = 1.0E10;
                        multiplier = 2.4;
                    } else if (i == 15) {
                        amountNeeded = 2.0E10;
                        multiplier = 2.5;
                    } else if (i == 16) {
                        amountNeeded = 4.0E10;
                        multiplier = 2.6;
                    } else if (i == 17) {
                        amountNeeded = 8.0E10;
                        multiplier = 2.7;
                    } else if (i == 18) {
                        amountNeeded = 1.6E11;
                        multiplier = 2.8;
                    } else if (i == 19) {
                        amountNeeded = 3.2E11;
                        multiplier = 2.9;
                    } else {
                        amountNeeded = 6.4E11;
                        multiplier = 3.0;
                    }
                    config.set(category + "." + i + ".amountNeeded", (Object)amountNeeded);
                    config.set(category + "." + i + ".multi", (Object)multiplier);
                }
            }
            config.save(levelFile);
        }
        catch (Exception exception) { CoreLog.warn("LevelManager", exception); }
    }

    private void createDefaultLevels(CategoryLevelConfig catConfig) {
        catConfig.addLevel(1, 25000.0, 1.1);
        catConfig.addLevel(2, 150000.0, 1.2);
        catConfig.addLevel(3, 500000.0, 1.3);
        catConfig.addLevel(4, 1000000.0, 1.4);
        catConfig.addLevel(5, 5000000.0, 1.5);
        catConfig.addLevel(6, 2.5E7, 1.6);
        catConfig.addLevel(7, 2.5E8, 1.7);
        catConfig.addLevel(8, 5.5E8, 1.8);
        catConfig.addLevel(9, 8.5E8, 1.9);
        catConfig.addLevel(10, 1.0E9, 2.0);
        catConfig.addLevel(11, 2.0E9, 2.1);
        catConfig.addLevel(12, 4.0E9, 2.2);
        catConfig.addLevel(13, 8.0E9, 2.3);
        catConfig.addLevel(14, 1.0E10, 2.4);
        catConfig.addLevel(15, 2.0E10, 2.5);
        catConfig.addLevel(16, 4.0E10, 2.6);
        catConfig.addLevel(17, 8.0E10, 2.7);
        catConfig.addLevel(18, 1.6E11, 2.8);
        catConfig.addLevel(19, 3.2E11, 2.9);
        catConfig.addLevel(20, 6.4E11, 3.0);
    }

    public String getCategory(Material material) {
        if (material == null) {
            return "natural";
        }
        Map<String, PriceModel> priceCategories = this.priceManager.getPriceCategories();
        for (Map.Entry<String, PriceModel> entry : priceCategories.entrySet()) {
            if (!entry.getValue().hasPrice(material)) continue;
            return entry.getKey().toLowerCase();
        }
        for (Map.Entry<String, Set<String>> entry : this.categoryMaterials.entrySet()) {
            if (!((Set)entry.getValue()).contains(material.name())) continue;
            return entry.getKey();
        }
        return "natural";
    }

    public String getCategoryForItem(ItemStack item) {
        if (item == null) {
            return "natural";
        }
        if (item.getType() == Material.ENCHANTED_BOOK) {
            return "books";
        }
        if (item.getType().toString().contains("POTION")) {
            return "potions";
        }
        if (this.isShulkerBox(item)) {
            return "blocks";
        }
        return this.getCategory(item.getType());
    }

    private boolean isShulkerBox(ItemStack item) {
        if (item == null) {
            return false;
        }
        String name = item.getType().name();
        return name.contains("SHULKER_BOX");
    }

    private CategoryPlayerData getPlayerCategoryData(Player player, String category) {
        FileConfiguration config = this.plugin.getPlayerDataManager().getPlayerConfig(player);
        return new CategoryPlayerData(config, category);
    }

    private void savePlayerCategoryData(Player player, String category, CategoryPlayerData data) {
        FileConfiguration config = this.plugin.getPlayerDataManager().getPlayerConfig(player);
        data.save(config, category);
        this.plugin.getPlayerDataManager().savePlayerConfig(player);
    }

    public int getLevel(Player player, String category) {
        CategoryPlayerData data = this.getPlayerCategoryData(player, category);
        return data.getLevel();
    }

    public double getMultiplier(Player player, String category) {
        CategoryPlayerData data = this.getPlayerCategoryData(player, category);
        return data.getCurrentMultiplier();
    }

    public double getTotalEarned(Player player, String category) {
        CategoryPlayerData data = this.getPlayerCategoryData(player, category);
        return data.getTotalEarned();
    }

    public int getProgress(Player player, String category) {
        CategoryPlayerData data = this.getPlayerCategoryData(player, category);
        double totalEarned = data.getTotalEarned();
        int currentLevel = data.getLevel();
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return 0;
        }
        Double currentNeeded = config.getAmountNeededForLevel(currentLevel);
        Double nextNeeded = config.getAmountNeededForLevel(currentLevel + 1);
        if (currentLevel == 0) {
            currentNeeded = 0.0;
        }
        if (currentNeeded == null || nextNeeded == null) {
            return 100;
        }
        double needed = nextNeeded - currentNeeded;
        double earned = totalEarned - currentNeeded;
        if (needed <= 0.0) {
            return 100;
        }
        return (int)Math.min(100.0, earned / needed * 100.0);
    }

    public double getNextLevelCost(Player player, String category) {
        int currentLevel = this.getLevel(player, category);
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return -1.0;
        }
        Double nextNeeded = config.getAmountNeededForLevel(currentLevel + 1);
        if (nextNeeded == null) {
            return -1.0;
        }
        double totalEarned = this.getTotalEarned(player, category);
        return Math.max(0.0, nextNeeded - totalEarned);
    }

    public double getNextMultiplier(Player player, String category) {
        int currentLevel = this.getLevel(player, category);
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return -1.0;
        }
        Double nextMulti = config.getMultiplierForLevel(currentLevel + 1);
        return nextMulti != null ? nextMulti : -1.0;
    }

    public double getRequiredForLevel(String category, int level) {
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return -1.0;
        }
        Double needed = config.getAmountNeededForLevel(level);
        return needed != null ? needed : -1.0;
    }

    public double getRequiredForNextLevel(Player player, String category) {
        int currentLevel = this.getLevel(player, category);
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return -1.0;
        }
        Double needed = config.getAmountNeededForLevel(currentLevel + 1);
        return needed != null ? needed : -1.0;
    }

    public double getMultiplierForLevel(String category, int level) {
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return this.baseMultiplier;
        }
        Double multiplier = config.getMultiplierForLevel(level);
        return multiplier != null ? multiplier : this.baseMultiplier;
    }

    public boolean isMaxLevel(Player player, String category) {
        int currentLevel = this.getLevel(player, category);
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config == null) {
            return true;
        }
        return currentLevel >= config.getMaxLevel();
    }

    public void addEarnings(Player player, String category, double amount) {
        if (category == null) {
            return;
        }
        CategoryPlayerData data = this.getPlayerCategoryData(player, category);
        double oldTotal = data.getTotalEarned();
        double newTotal = oldTotal + amount;
        data.setTotalEarned(newTotal);
        CategoryLevelConfig config = this.categoryConfigs.get(category);
        if (config != null) {
            int currentLevel = data.getLevel();
            int newLevel = config.getLevelForAmount(newTotal);
            double newMultiplier = config.getMultiplierForLevel(newLevel);
            if (newLevel > currentLevel) {
                data.setLevel(newLevel);
                data.setCurrentMultiplier(newMultiplier);
                this.onLevelUp(player, category, currentLevel, newLevel, newMultiplier);
            }
        }
        this.savePlayerCategoryData(player, category, data);
    }

    public double calculatePriceWithMultiplier(Player player, String category, double basePrice) {
        if (!this.plugin.isSellMultiEnabled()) {
            return basePrice;
        }
        double multiplier = this.getMultiplier(player, category);
        if (player.hasPermission("sell.vip") && this.baseVipMultiplier > 1.0) {
            multiplier *= this.baseVipMultiplier;
        }
        return basePrice * multiplier;
    }

    public double getVipMultiplier() {
        return this.baseVipMultiplier;
    }

    public boolean isVip(Player player) {
        return player.hasPermission("sell.vip");
    }

    private void onLevelUp(Player player, String category, int oldLevel, int newLevel, double newMultiplier) {
    }

    public String getCategoryDisplayName(String category) {
        switch (category.toLowerCase()) {
            case "ores": {
                return "Ores";
            }
            case "mobs": {
                return "Mobs";
            }
            case "blocks": {
                return "Blocks";
            }
            case "books": {
                return "Books";
            }
            case "crops": {
                return "Crops";
            }
            case "fish": {
                return "Fish";
            }
            case "natural": {
                return "Natural";
            }
            case "potions": {
                return "Potions";
            }
            case "tools": {
                return "Tools";
            }
        }
        return category.substring(0, 1).toUpperCase() + category.substring(1);
    }

    public Set<String> getCategories() {
        return this.availableCategories;
    }

    public void reloadConfig() {
        this.categoryConfigs.clear();
        this.loadCategoriesFromPriceManager();
        this.loadLevelConfig();
    }

    private static class CategoryLevelConfig {
        private final String category;
        private final double baseMultiplier;
        private final TreeMap<Integer, LevelData> levels = new TreeMap();

        public CategoryLevelConfig(String category, double baseMultiplier) {
            this.category = category;
            this.baseMultiplier = baseMultiplier;
        }

        public void addLevel(int level, double amountNeeded, double multiplier) {
            this.levels.put(level, new LevelData(amountNeeded, multiplier));
        }

        public int getLevelForAmount(double amount) {
            int highestLevel = 0;
            for (Map.Entry<Integer, LevelData> entry : this.levels.entrySet()) {
                if (!(amount >= entry.getValue().amountNeeded)) break;
                highestLevel = entry.getKey();
            }
            return highestLevel;
        }

        public double getMultiplierForLevel(int level) {
            LevelData data = this.levels.get(level);
            if (data != null) {
                return data.multiplier;
            }
            return this.baseMultiplier;
        }

        public Double getAmountNeededForLevel(int level) {
            LevelData data = this.levels.get(level);
            return data != null ? Double.valueOf(data.amountNeeded) : null;
        }

        public int getMaxLevel() {
            return this.levels.isEmpty() ? 0 : this.levels.lastKey();
        }

        private static class LevelData {
            final double amountNeeded;
            final double multiplier;

            LevelData(double amountNeeded, double multiplier) {
                this.amountNeeded = amountNeeded;
                this.multiplier = multiplier;
            }
        }
    }

    private static class CategoryPlayerData {
        private final FileConfiguration config;
        private double totalEarned;
        private int level;
        private double currentMultiplier;

        public CategoryPlayerData(FileConfiguration config, String category) {
            this.config = config;
            String path = "levels." + category;
            this.totalEarned = config.getDouble(path + ".totalEarned", 0.0);
            this.level = config.getInt(path + ".level", 0);
            this.currentMultiplier = config.getDouble(path + ".multiplier", 1.0);
        }

        public void save(FileConfiguration cfg, String category) {
            String path = "levels." + category;
            cfg.set(path + ".totalEarned", (Object)this.totalEarned);
            cfg.set(path + ".level", (Object)this.level);
            cfg.set(path + ".multiplier", (Object)this.currentMultiplier);
        }

        public double getTotalEarned() {
            return this.totalEarned;
        }

        public void setTotalEarned(double totalEarned) {
            this.totalEarned = totalEarned;
        }

        public int getLevel() {
            return this.level;
        }

        public void setLevel(int level) {
            this.level = level;
        }

        public double getCurrentMultiplier() {
            return this.currentMultiplier;
        }

        public void setCurrentMultiplier(double currentMultiplier) {
            this.currentMultiplier = currentMultiplier;
        }
    }
}

