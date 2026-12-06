package exe.gurbaksh.sell.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.LangManager;
import exe.gurbaksh.sell.manager.LevelManager;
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

public class MainGUI
implements InventoryHolder {
    private Inventory inventory;
    private static String guiTitle = "&8\ua731\u1d07\u029f\u029f\u0262\u1d1c\u026a";
    private static int guiRows = 5;
    private static Map<String, CategoryButton> categoryButtons = new HashMap<String, CategoryButton>();
    private static String progressBarLoadingColor = "&f";
    private static String progressBarCompleteColor = "&#20f706";
    private static int progressBarLength = 21;
    private static String progressBarSymbol = "&m ";
    private final Player player;
    private final Sell plugin;

    public MainGUI(LangManager langManager) {
        this.player = null;
        this.plugin = null;
        this.createGUI();
    }

    public MainGUI(Player player, Sell plugin) {
        this.player = player;
        this.plugin = plugin;
        this.createGUI();
        this.addCategoryButtons();
    }

    private void createGUI() {
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)(guiRows * 9), (String)ColorUtils.color(guiTitle));
    }

    private void addCategoryButtons() {
        if (this.player == null || this.plugin == null) {
            return;
        }
        boolean sellMultiEnabled = this.plugin.isSellMultiEnabled();
        if (!sellMultiEnabled) {
            return;
        }
        LevelManager levelManager = this.plugin.getLevelManager();
        if (levelManager == null) {
            return;
        }
        CurrencyFormatter currencyFormatter = this.plugin.getCurrencyFormatter();
        for (Map.Entry<String, CategoryButton> entry : categoryButtons.entrySet()) {
            CategoryButton btn = entry.getValue();
            int level = levelManager.getLevel(this.player, btn.category);
            double multiplier = levelManager.getMultiplier(this.player, btn.category);
            double totalEarned = levelManager.getTotalEarned(this.player, btn.category);
            int progress = levelManager.getProgress(this.player, btn.category);
            double nextCost = levelManager.getNextLevelCost(this.player, btn.category);
            double nextMulti = levelManager.getNextMultiplier(this.player, btn.category);
            String progressBar = this.createProgressBar(progress);
            ItemStack item = new ItemStack(btn.material);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.color(btn.name));
                ArrayList<String> lore = new ArrayList<String>();
                for (String line : btn.lore) {
                    String processed = line.replace("%level%", String.valueOf(level)).replace("%multiplier%", NumberFormatting.stringFormat("%.1f", new Object[]{multiplier})).replace("%next_multiplier%", nextMulti > 0.0 ? NumberFormatting.stringFormat("%.1f", new Object[]{nextMulti}) : "Max").replace("%total_earned%", currencyFormatter.format(totalEarned)).replace("%next_cost%", nextCost > 0.0 ? currencyFormatter.format(nextCost) : "Max").replace("%progress%", String.valueOf(progress)).replace("%progress-bar%", progressBar);
                    lore.add(ColorUtils.color(processed));
                }
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            this.inventory.setItem(btn.slot, item);
        }
    }

    private String createProgressBar(int progress) {
        int i;
        int filledLength = (int)Math.round((double)progress / 100.0 * (double)progressBarLength);
        int emptyLength = progressBarLength - filledLength;
        StringBuilder bar = new StringBuilder();
        for (i = 0; i < filledLength; ++i) {
            bar.append(ColorUtils.color(progressBarCompleteColor + progressBarSymbol));
        }
        for (i = 0; i < emptyLength; ++i) {
            bar.append(ColorUtils.color(progressBarLoadingColor + progressBarSymbol));
        }
        return bar.toString();
    }

    public static void loadConfig() {
        File configFile = new File("plugins/Core/Sell/gui/sell.gui.yml");
        try {
            YamlConfiguration config;
            if (!configFile.exists()) {
                configFile.getParentFile().mkdirs();
                config = new YamlConfiguration();
                config.set("inventory.title", (Object)"&8\ua731\u1d07\u029f\u029f\u0262\u1d1c\u026a");
                config.set("inventory.rows", (Object)5);
                config.set("buttons.crops.name", (Object)"&#00f986\u1d04\u0280\u1d0f\u1d18\ua731");
                config.set("buttons.crops.slot", (Object)36);
                config.set("buttons.crops.material", (Object)"WHEAT");
                config.set("buttons.crops.lore", Arrays.asList("&fSell crops and farming materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.ores.name", (Object)"&#00f986\u1d0f\u0280\u1d07\u0455");
                config.set("buttons.ores.slot", (Object)37);
                config.set("buttons.ores.material", (Object)"DIAMOND");
                config.set("buttons.ores.lore", Arrays.asList("&fSell ores and mining materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.mobs.name", (Object)"&#00f986\u1d0d\u1d0f\u0299 \u1d05\u0280\u1d0f\u1d18\u0455");
                config.set("buttons.mobs.slot", (Object)38);
                config.set("buttons.mobs.material", (Object)"BONE");
                config.set("buttons.mobs.lore", Arrays.asList("&fSell mob drops and loot materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.natural.name", (Object)"&#00f986\u0274\u1d00\u1d1b\u0280\u1d1c\u1d00\u029f \u026a\u1d1b\u1d07\u1d0d\u0455");
                config.set("buttons.natural.slot", (Object)39);
                config.set("buttons.natural.material", (Object)"OAK_LEAVES");
                config.set("buttons.natural.lore", Arrays.asList("&fSell natural materials and trees materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.tools.name", (Object)"&#00f986\u1d00\u0280\u1d0d\u1d0f\u0280 \u1d00\u0274\u1d05 \u1d1b\u1d0f\u1d0f\u029f\u0455");
                config.set("buttons.tools.slot", (Object)40);
                config.set("buttons.tools.material", (Object)"NETHERITE_HELMET");
                config.set("buttons.tools.lore", Arrays.asList("&fSell armor and tools materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.fish.name", (Object)"&#00f986\ua730\u026a\u0455\u029c");
                config.set("buttons.fish.slot", (Object)41);
                config.set("buttons.fish.material", (Object)"TROPICAL_FISH");
                config.set("buttons.fish.lore", Arrays.asList("&fSell fish and sea drops to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.books.name", (Object)"&#00f986\u1d07\u0274\u1d04\u029c\u1d00\u0274\u1d1b\u1d07\u1d05 \u0299\u1d0f\u1d0f\u1d0b\u0455");
                config.set("buttons.books.slot", (Object)42);
                config.set("buttons.books.material", (Object)"ENCHANTED_BOOK");
                config.set("buttons.books.lore", Arrays.asList("&fSell books and enchanted books to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.potions.name", (Object)"&#00f986\u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\u0455");
                config.set("buttons.potions.slot", (Object)43);
                config.set("buttons.potions.material", (Object)"POTION");
                config.set("buttons.potions.lore", Arrays.asList("&fSell potions and brewing materials to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.set("buttons.blocks.name", (Object)"&#00f986\u0299\u029f\u1d0f\u1d04\u1d0b\u0455");
                config.set("buttons.blocks.slot", (Object)44);
                config.set("buttons.blocks.material", (Object)"BRICK");
                config.set("buttons.blocks.lore", Arrays.asList("&fSell blocks and placeable items to", "&fupgrade ur sell multiplier!", "", "&7Progress to &f%next_multiplier%x", "&8%progress-bar%&r &#00f986%progress%%"));
                config.save(configFile);
            }
            config = YamlConfiguration.loadConfiguration((File)configFile);
            guiTitle = config.getString("inventory.title", "&8\ua731\u1d07\u029f\u029f\u0262\u1d1c\u026a");
            guiRows = config.getInt("inventory.rows", 5);
            guiRows = Math.max(1, Math.min(6, guiRows));
            File mainConfig = new File("plugins/Core/Sell/config.yml");
            if (mainConfig.exists()) {
                YamlConfiguration mainCfg = YamlConfiguration.loadConfiguration((File)mainConfig);
                progressBarLoadingColor = mainCfg.getString("progress-bar.loading-color", "&f");
                progressBarCompleteColor = mainCfg.getString("progress-bar.complete-loading-color", "&#20f706");
                progressBarLength = mainCfg.getInt("progress-bar.bar-length", 21);
                progressBarSymbol = mainCfg.getString("progress-bar.bar-symbol", "&m ");
            }
            categoryButtons.clear();
            if (config.contains("buttons")) {
                for (String category : config.getConfigurationSection("buttons").getKeys(false)) {
                    String path = "buttons." + category;
                    String name = config.getString(path + ".name", category);
                    int slot = config.getInt(path + ".slot", -1);
                    String materialName = config.getString(path + ".material", "STONE");
                    List lore = config.getStringList(path + ".lore");
                    Material material = Material.getMaterial((String)materialName);
                    if (material == null) {
                        material = Material.STONE;
                    }
                    if (slot < 0 || slot >= guiRows * 9) continue;
                    categoryButtons.put(category, new CategoryButton(category, name, slot, material, lore));
                }
            }
        }
        catch (Exception var2) {
            guiTitle = "&8\ua731\u1d07\u029f\u029f\u0262\u1d1c\u026a";
            guiRows = 5;
        }
    }

    public static void reloadConfig() {
        MainGUI.loadConfig();
    }

    public boolean isSellSlot(int slot) {
        for (CategoryButton btn : categoryButtons.values()) {
            if (btn.slot != slot) continue;
            return false;
        }
        return slot >= 0 && slot < guiRows * 9;
    }

    public boolean isBorderSlot(int slot) {
        return false;
    }

    public boolean isInfoSlot(int slot) {
        return this.getCategoryAtSlot(slot) != null;
    }

    public String getCategoryAtSlot(int slot) {
        if (this.plugin != null && !this.plugin.isSellMultiEnabled()) {
            return null;
        }
        for (Map.Entry<String, CategoryButton> entry : categoryButtons.entrySet()) {
            if (entry.getValue().slot != slot) continue;
            return entry.getKey();
        }
        return null;
    }

    public void updateCategoryButtons() {
        if (this.player != null && this.plugin != null) {
            for (CategoryButton btn : categoryButtons.values()) {
                this.inventory.setItem(btn.slot, null);
            }
            this.addCategoryButtons();
        }
    }

    @NotNull
    public Inventory getInventory() {
        return this.inventory;
    }

    public static String createItemsSoldString(ItemStack[] items) {
        HashMap<String, Integer> itemCounts = new HashMap<String, Integer>();
        ItemStack[] var2 = items;
        int var3 = items.length;
        for (int var4 = 0; var4 < var3; ++var4) {
            ItemStack item = var2[var4];
            if (item == null || item.getType().isAir()) continue;
            String itemName = item.getType().name();
            int amount = item.getAmount();
            itemCounts.put(itemName, itemCounts.getOrDefault(itemName, 0) + amount);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry entry : itemCounts.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append((String)entry.getKey()).append(":").append(entry.getValue());
        }
        return sb.toString();
    }

    private static class CategoryButton {
        final String category;
        final String name;
        final int slot;
        final Material material;
        final List<String> lore;

        CategoryButton(String category, String name, int slot, Material material, List<String> lore) {
            this.category = category;
            this.name = name;
            this.slot = slot;
            this.material = material;
            this.lore = lore;
        }
    }
}

