package exe.gurbaksh.sell.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.LevelManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public class ProgressGUI
implements InventoryHolder {
    private Inventory inventory;
    private final Player player;
    private final Sell plugin;
    private final SellManager sellManager;
    private final String category;
    private final String categoryKey;
    private final Material categoryMaterial;
    private static boolean configLoaded = false;
    private static Map<String, String> titles = new HashMap<String, String>();
    private static boolean fillerEnabled = true;
    private static Material fillerMaterial = Material.GRAY_STAINED_GLASS_PANE;
    private static String fillerDisplayName = "&7 ";
    private static List<String> fillerLore = new ArrayList<String>();
    private static List<Integer> progressSlots = new ArrayList<Integer>();
    private static Material incompleteMaterial = Material.WHITE_STAINED_GLASS_PANE;
    private static String incompleteDisplayName = "&f\u026a\u0274\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07";
    private static List<String> incompleteLore = new ArrayList<String>();
    private static Material workingMaterial = Material.YELLOW_STAINED_GLASS_PANE;
    private static String workingDisplayName = "&#eee70a\u1d21\u1d0f\u0280\u1d0b\u026a\u0274\u0262";
    private static List<String> workingLore = new ArrayList<String>();
    private static Material completeMaterial = Material.LIME_STAINED_GLASS_PANE;
    private static String completeDisplayName = "&#20f706\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07";
    private static List<String> completeLore = new ArrayList<String>();
    private static boolean backButtonEnabled = true;
    private static int backButtonSlot = 45;
    private static Material backButtonMaterial = Material.RED_STAINED_GLASS_PANE;
    private static String backButtonDisplayName = "&#ee300a\u0299\u1d00\u1d04\u1d0b";
    private static List<String> backButtonLore = new ArrayList<String>();
    private static Map<String, CategoryIconConfig> categoryIcons = new HashMap<String, CategoryIconConfig>();
    private static String progressBarLoadingColor = "&f";
    private static String progressBarCompleteColor = "&#20f706";
    private static String progressBarWorkingColor = "&#eee70a";
    private static int progressBarLength = 21;
    private static String progressBarSymbol = "&m ";
    private static int guiRows = 6;

    public ProgressGUI(Player player, Sell plugin, SellManager sellManager, String category, String categoryKey, Material categoryMaterial) {
        this.player = player;
        this.plugin = plugin;
        this.sellManager = sellManager;
        this.category = category;
        this.categoryKey = categoryKey;
        this.categoryMaterial = categoryMaterial;
        this.createGUI();
        this.fillGUI();
    }

    private void createGUI() {
        String titleKey = this.categoryMaterial.name();
        String title = titles.getOrDefault(titleKey, "&8Progress");
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)(guiRows * 9), (String)ColorUtils.color(title));
    }

    private void fillGUI() {
        LevelManager levelManager = this.plugin.getLevelManager();
        CurrencyFormatter currencyFormatter = this.plugin.getCurrencyFormatter();
        if (levelManager == null) {
            return;
        }
        this.addCategoryIcon();
        int currentLevel = levelManager.getLevel(this.player, this.category);
        double totalEarned = levelManager.getTotalEarned(this.player, this.category);
        double requiredForNext = levelManager.getRequiredForNextLevel(this.player, this.category);
        int progressPercent = levelManager.getProgress(this.player, this.category);
        boolean isMaxLevel = levelManager.isMaxLevel(this.player, this.category);
        for (int i = 0; i < progressSlots.size(); ++i) {
            ItemStack displayItem;
            int slot = progressSlots.get(i);
            int level = i + 1;
            boolean levelReached = level <= currentLevel;
            boolean isWorkingLevel = level == currentLevel + 1 && !isMaxLevel;
            boolean isCompleteLevel = levelReached;
            if (isWorkingLevel) {
                double nextMultiplier = levelManager.getMultiplierForLevel(this.category, level);
                displayItem = this.createWorkingItem(level, nextMultiplier, totalEarned, requiredForNext, progressPercent, currencyFormatter);
            } else if (isCompleteLevel) {
                double levelMultiplier = levelManager.getMultiplierForLevel(this.category, level);
                displayItem = this.createCompleteItem(level, levelMultiplier, currencyFormatter);
            } else {
                double levelRequired = levelManager.getRequiredForLevel(this.category, level);
                double levelMultiplier = levelManager.getMultiplierForLevel(this.category, level);
                displayItem = this.createIncompleteItem(level, levelRequired, levelMultiplier, currencyFormatter);
            }
            if (slot >= this.inventory.getSize()) continue;
            this.inventory.setItem(slot, displayItem);
        }
        if (fillerEnabled && fillerMaterial != null && fillerMaterial != Material.AIR) {
            for (int slot = 0; slot < this.inventory.getSize(); ++slot) {
                if (this.inventory.getItem(slot) != null && this.inventory.getItem(slot).getType() != Material.AIR) continue;
                this.inventory.setItem(slot, this.createFillerItem());
            }
        }
        if (backButtonEnabled && backButtonSlot < this.inventory.getSize()) {
            this.inventory.setItem(backButtonSlot, this.createBackButton());
        }
    }

    private void addCategoryIcon() {
        int iconSlot;
        CategoryIconConfig iconConfig = categoryIcons.get(this.categoryKey);
        int n = iconSlot = iconConfig != null ? iconConfig.slot : 4;
        if (iconSlot >= this.inventory.getSize()) {
            return;
        }
        if (iconConfig == null) {
            ItemStack defaultIcon = new ItemStack(this.categoryMaterial);
            ItemMeta meta = defaultIcon.getItemMeta();
            if (meta != null) {
                String displayName = "&#34ee80" + this.category.substring(0, 1).toUpperCase() + this.category.substring(1);
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> lore = new ArrayList<String>(Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                ArrayList<String> translatedLore = new ArrayList<String>();
                for (String line : lore) {
                    translatedLore.add(ColorUtils.color(line));
                }
                meta.setLore(translatedLore);
                defaultIcon.setItemMeta(meta);
            }
            this.inventory.setItem(iconSlot, defaultIcon);
            return;
        }
        ItemStack icon = new ItemStack(iconConfig.material);
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(iconConfig.displayName));
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : iconConfig.lore) {
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            icon.setItemMeta(meta);
        }
        this.inventory.setItem(iconConfig.slot, icon);
    }

    private ItemStack createFillerItem() {
        ItemStack item = new ItemStack(fillerMaterial);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(fillerDisplayName));
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : fillerLore) {
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createIncompleteItem(int level, double required, double multiplier, CurrencyFormatter currencyFormatter) {
        ItemStack item = new ItemStack(incompleteMaterial);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(incompleteDisplayName.replace("%level%", String.valueOf(level))));
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : incompleteLore) {
                String processed = line.replace("%level%", String.valueOf(level)).replace("%multiplier%", NumberFormatting.stringFormat("%.1f", new Object[]{multiplier})).replace("%progress%", "0").replace("%amount-have%", "0").replace("%amount-needed%", currencyFormatter.format(required)).replace("%loading-bar%", this.createEmptyProgressBar());
                lore.add(ColorUtils.color(processed));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createWorkingItem(int level, double multiplier, double totalEarned, double required, int progressPercent, CurrencyFormatter currencyFormatter) {
        ItemStack item = new ItemStack(workingMaterial);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(workingDisplayName.replace("%level%", String.valueOf(level))));
            String progressBar = this.createProgressBar(progressPercent);
            String remaining = required > 0.0 ? currencyFormatter.format(required - totalEarned) : "0";
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : workingLore) {
                String processed = line.replace("%level%", String.valueOf(level)).replace("%multiplier%", NumberFormatting.stringFormat("%.1f", new Object[]{multiplier})).replace("%progress%", String.valueOf(progressPercent)).replace("%amount-have%", currencyFormatter.format(totalEarned)).replace("%amount-needed%", currencyFormatter.format(required)).replace("%remaining%", remaining).replace("%loading-bar%", progressBar);
                lore.add(ColorUtils.color(processed));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createCompleteItem(int level, double multiplier, CurrencyFormatter currencyFormatter) {
        ItemStack item = new ItemStack(completeMaterial);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(completeDisplayName.replace("%level%", String.valueOf(level))));
            String fullProgressBar = this.createFullProgressBar();
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : completeLore) {
                String processed = line.replace("%level%", String.valueOf(level)).replace("%multiplier%", NumberFormatting.stringFormat("%.1f", new Object[]{multiplier})).replace("%progress%", "100").replace("%amount-have%", "Complete").replace("%amount-needed%", "Complete").replace("%loading-bar%", fullProgressBar);
                lore.add(ColorUtils.color(processed));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createBackButton() {
        ItemStack item = new ItemStack(backButtonMaterial);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(backButtonDisplayName));
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : backButtonLore) {
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String createProgressBar(int progress) {
        int i;
        int filledLength = (int)Math.round((double)progress / 100.0 * (double)progressBarLength);
        int emptyLength = progressBarLength - filledLength;
        StringBuilder bar = new StringBuilder();
        for (i = 0; i < filledLength; ++i) {
            bar.append(ColorUtils.color(progressBarWorkingColor + progressBarSymbol));
        }
        for (i = 0; i < emptyLength; ++i) {
            bar.append(ColorUtils.color(progressBarLoadingColor + progressBarSymbol));
        }
        return bar.toString();
    }

    private String createEmptyProgressBar() {
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < progressBarLength; ++i) {
            bar.append(ColorUtils.color(progressBarLoadingColor + progressBarSymbol));
        }
        return bar.toString();
    }

    private String createFullProgressBar() {
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < progressBarLength; ++i) {
            bar.append(ColorUtils.color(progressBarCompleteColor + progressBarSymbol));
        }
        return bar.toString();
    }

    public static void loadConfig() {
        File configFile = new File("plugins/Core/Sell/gui/progress.gui.yml");
        try {
            File mainConfig;
            YamlConfiguration config;
            if (!configFile.exists()) {
                configFile.getParentFile().mkdirs();
                config = new YamlConfiguration();
                config.set("rows", (Object)6);
                config.set("titles-progress-gui.WHEAT", (Object)"&8\u1d04\u0280\u1d0f\u1d18\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.BONE", (Object)"&8\u1d0d\u1d0f\u0299 \u1d05\u0280\u1d0f\u1d18\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.DIAMOND", (Object)"&8\u1d0f\u0280\u1d07 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.OAK_LEAVES", (Object)"&8\u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f \u026a\u1d1b\u1d07\u1d0d\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.NETHERITE_HELMET", (Object)"&8\u1d00\u0280\u1d0d\u1d0f\u0280 \u1d00\u0274\u1d05 \u1d1b\u1d0f\u1d0f\u029f\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.TROPICAL_FISH", (Object)"&8\ua730\u026a\u0455\u029c \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.ENCHANTED_BOOK", (Object)"&8\u1d07\u0274\u1d04\u029c\u1d00\u0274\u1d1b\u1d07\u1d05 \u0299\u1d0f\u1d0f\u1d0b\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.POTION", (Object)"&8\u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("titles-progress-gui.BRICK", (Object)"&8\u0299\u029f\u1d0f\u1d04\u1d0b\u0455 \u1d18\u0280\u1d0f\u0262\u0280\u1d07\u0455\u0455");
                config.set("filler.enabled", (Object)true);
                config.set("filler.material", (Object)"GRAY_STAINED_GLASS_PANE");
                config.set("filler.displayname", (Object)"&7 ");
                config.set("filler.lore", new ArrayList());
                config.set("progress-slots", Arrays.asList(10, 19, 28, 37, 38, 39, 30, 21, 12, 13, 14, 23, 32, 41, 42, 43, 34, 25, 16, 7));
                config.set("incomplete.material", (Object)"WHITE_STAINED_GLASS_PANE");
                config.set("incomplete.displayname", (Object)"&f\u026a\u0274\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07");
                config.set("incomplete.lore", Arrays.asList("&f%loading-bar% &r &f%multiplier%x &f%progress%%", "&7$%amount-have%/%amount-needed%"));
                config.set("working.material", (Object)"YELLOW_STAINED_GLASS_PANE");
                config.set("working.displayname", (Object)"&#eee70a\u1d21\u1d0f\u0280\u1d0b\u026a\u0274\u0262");
                config.set("working.lore", Arrays.asList("&#eee70a%loading-bar% &r &f%multiplier%x &f%progress%%", "&7%amount-have%/%amount-needed%"));
                config.set("complete.material", (Object)"LIME_STAINED_GLASS_PANE");
                config.set("complete.displayname", (Object)"&#20f706\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07");
                config.set("complete.lore", Arrays.asList("&#20f706%loading-bar% &r &#20f706%multiplier%x %progress%%", "&7%amount-have%/%amount-needed%"));
                config.set("back-button.enabled", (Object)true);
                config.set("back-button.slot", (Object)45);
                config.set("back-button.material", (Object)"RED_STAINED_GLASS_PANE");
                config.set("back-button.displayname", (Object)"&#ee300a\u0299\u1d00\u1d04\u1d0b");
                config.set("back-button.lore", Arrays.asList("&fClick to go back"));
                config.set("categories.crops.icon.material", (Object)"WHEAT");
                config.set("categories.crops.icon.slot", (Object)1);
                config.set("categories.crops.icon.displayname", (Object)"&#34ee80\u1d04\u0280\u1d0f\u1d18\u0455");
                config.set("categories.crops.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.ores.icon.material", (Object)"DIAMOND");
                config.set("categories.ores.icon.slot", (Object)1);
                config.set("categories.ores.icon.displayname", (Object)"&#34ee80\u1d0f\u0280\u1d07s");
                config.set("categories.ores.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.mobs.icon.material", (Object)"BONE");
                config.set("categories.mobs.icon.slot", (Object)1);
                config.set("categories.mobs.icon.displayname", (Object)"&#34ee80\u1d0d\u1d0f\u0299 \u1d05\u0280\u1d0f\u1d18\u0455");
                config.set("categories.mobs.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.natural.icon.material", (Object)"OAK_LEAVES");
                config.set("categories.natural.icon.slot", (Object)1);
                config.set("categories.natural.icon.displayname", (Object)"&#34ee80\u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f \u026a\u1d1b\u1d07\u1d0d\u0455");
                config.set("categories.natural.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.tools.icon.material", (Object)"NETHERITE_HELMET");
                config.set("categories.tools.icon.slot", (Object)1);
                config.set("categories.tools.icon.displayname", (Object)"&#34ee80\u1d00\u0280\u1d0d\u1d0f\u0280 \u1d00\u0274\u1d05 \u1d1b\u1d0f\u1d0f\u029f\u0455");
                config.set("categories.tools.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.fish.icon.material", (Object)"TROPICAL_FISH");
                config.set("categories.fish.icon.slot", (Object)1);
                config.set("categories.fish.icon.displayname", (Object)"&#34ee80\ua730\u026a\u0455\u029c");
                config.set("categories.fish.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.books.icon.material", (Object)"ENCHANTED_BOOK");
                config.set("categories.books.icon.slot", (Object)1);
                config.set("categories.books.icon.displayname", (Object)"&#34ee80\u1d07\u0274\u1d04\u029c\u1d00\u0274\u1d1b\u1d07\u1d05 \u0299\u1d0f\u1d0f\u1d0b\u0455");
                config.set("categories.books.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.potions.icon.material", (Object)"POTION");
                config.set("categories.potions.icon.slot", (Object)1);
                config.set("categories.potions.icon.displayname", (Object)"&#34ee80\u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\u0455");
                config.set("categories.potions.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.set("categories.blocks.icon.material", (Object)"BRICK");
                config.set("categories.blocks.icon.slot", (Object)1);
                config.set("categories.blocks.icon.displayname", (Object)"&#34ee80\u0299\u029f\u1d0f\u1d04\u1d0b\u0455");
                config.set("categories.blocks.icon.lore", Arrays.asList("&7Sell items to upgrade", "&7your sell multiplier!", "", "&fView your progress below"));
                config.save(configFile);
            }
            config = YamlConfiguration.loadConfiguration((File)configFile);
            guiRows = config.getInt("rows", 6);
            guiRows = Math.max(1, Math.min(6, guiRows));
            titles.clear();
            if (config.contains("titles-progress-gui")) {
                for (String key : config.getConfigurationSection("titles-progress-gui").getKeys(false)) {
                    titles.put(key, config.getString("titles-progress-gui." + key, "&8Progress"));
                }
            }
            fillerEnabled = config.getBoolean("filler.enabled", true);
            String fillerMat = config.getString("filler.material", "GRAY_STAINED_GLASS_PANE");
            fillerMaterial = Material.getMaterial((String)fillerMat);
            if (fillerMaterial == null) {
                fillerMaterial = Material.GRAY_STAINED_GLASS_PANE;
            }
            fillerDisplayName = config.getString("filler.displayname", "&7 ");
            fillerLore = config.getStringList("filler.lore");
            progressSlots = config.getIntegerList("progress-slots");
            String incompleteMat = config.getString("incomplete.material", "WHITE_STAINED_GLASS_PANE");
            incompleteMaterial = Material.getMaterial((String)incompleteMat);
            if (incompleteMaterial == null) {
                incompleteMaterial = Material.WHITE_STAINED_GLASS_PANE;
            }
            incompleteDisplayName = config.getString("incomplete.displayname", "&f\u026a\u0274\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07");
            incompleteLore = config.getStringList("incomplete.lore");
            String workingMat = config.getString("working.material", "YELLOW_STAINED_GLASS_PANE");
            workingMaterial = Material.getMaterial((String)workingMat);
            if (workingMaterial == null) {
                workingMaterial = Material.YELLOW_STAINED_GLASS_PANE;
            }
            workingDisplayName = config.getString("working.displayname", "&#eee70a\u1d21\u1d0f\u0280\u1d0b\u026a\u0274\u0262");
            workingLore = config.getStringList("working.lore");
            String completeMat = config.getString("complete.material", "LIME_STAINED_GLASS_PANE");
            completeMaterial = Material.getMaterial((String)completeMat);
            if (completeMaterial == null) {
                completeMaterial = Material.LIME_STAINED_GLASS_PANE;
            }
            completeDisplayName = config.getString("complete.displayname", "&#20f706\u1d04\u1d0f\u1d0d\u1d18\u029f\u1d07\u1d1b\u1d07");
            completeLore = config.getStringList("complete.lore");
            backButtonEnabled = config.getBoolean("back-button.enabled", true);
            backButtonSlot = config.getInt("back-button.slot", 45);
            String backMat = config.getString("back-button.material", "RED_STAINED_GLASS_PANE");
            backButtonMaterial = Material.getMaterial((String)backMat);
            if (backButtonMaterial == null) {
                backButtonMaterial = Material.RED_STAINED_GLASS_PANE;
            }
            backButtonDisplayName = config.getString("back-button.displayname", "&#ee300a\u0299\u1d00\u1d04\u1d0b");
            backButtonLore = config.getStringList("back-button.lore");
            categoryIcons.clear();
            if (config.contains("categories")) {
                for (String catKey : config.getConfigurationSection("categories").getKeys(false)) {
                    String path = "categories." + catKey + ".icon";
                    if (!config.contains(path)) continue;
                    String materialName = config.getString(path + ".material", "STONE");
                    int slot = config.getInt(path + ".slot", 4);
                    String displayName = config.getString(path + ".displayname", catKey);
                    List lore = config.getStringList(path + ".lore");
                    Material material = Material.getMaterial((String)materialName);
                    if (material == null) {
                        material = Material.STONE;
                    }
                    categoryIcons.put(catKey, new CategoryIconConfig(material, slot, displayName, lore));
                }
            }
            if ((mainConfig = new File("plugins/Core/Sell/config.yml")).exists()) {
                YamlConfiguration mainCfg = YamlConfiguration.loadConfiguration((File)mainConfig);
                progressBarLoadingColor = mainCfg.getString("progress-bar.loading-color", "&f");
                progressBarCompleteColor = mainCfg.getString("progress-bar.complete-loading-color", "&#20f706");
                progressBarLength = mainCfg.getInt("progress-bar.bar-length", 21);
                progressBarSymbol = mainCfg.getString("progress-bar.bar-symbol", "&m ");
                progressBarWorkingColor = mainCfg.getString("progress-bar.working-color", "&#eee70a");
            }
            configLoaded = true;
        }
        catch (Exception e) {
            CoreLog.error("ProgressGUI", e);
            System.out.println("");
        }
    }

    public static void reloadConfig() {
        ProgressGUI.loadConfig();
    }

    public boolean isBackButtonSlot(int slot) {
        return backButtonEnabled && slot == backButtonSlot;
    }

    public boolean isCategoryIconSlot(int slot) {
        CategoryIconConfig iconConfig = categoryIcons.get(this.categoryKey);
        int iconSlot = iconConfig != null ? iconConfig.slot : 4;
        return slot == iconSlot;
    }

    public String getCategory() {
        return this.category;
    }

    public String getCategoryKey() {
        return this.categoryKey;
    }

    public Material getCategoryMaterial() {
        return this.categoryMaterial;
    }

    @NotNull
    public Inventory getInventory() {
        return this.inventory;
    }

    static {
        ProgressGUI.loadConfig();
    }

    private static class CategoryIconConfig {
        final Material material;
        final int slot;
        final String displayName;
        final List<String> lore;

        CategoryIconConfig(Material material, int slot, String displayName, List<String> lore) {
            this.material = material;
            this.slot = slot;
            this.displayName = displayName;
            this.lore = lore;
        }
    }
}

