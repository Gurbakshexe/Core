package exe.gurbaksh.sell.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.gui.ProgressGUI;
import exe.gurbaksh.sell.gui.WorthGUI;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.models.PriceModel;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;

public class ProgressItemListGUI
implements InventoryHolder {
    private Inventory inventory;
    private final Player player;
    private final Sell plugin;
    private final SellManager sellManager;
    private final PriceManager priceManager;
    private final CurrencyFormatter currencyFormatter;
    private final String category;
    private final String categoryKey;
    private final Material categoryMaterial;
    private static ConfigCache configCache;
    private int currentPage = 0;
    private List<WorthGUI.WorthItem> categoryItems = new ArrayList<WorthGUI.WorthItem>();
    private final Map<Integer, Material> slotToMaterialMap = new HashMap<Integer, Material>();

    public ProgressItemListGUI(Player player, Sell plugin, SellManager sellManager, String category, String categoryKey, Material categoryMaterial) {
        this.player = player;
        this.plugin = plugin;
        this.sellManager = sellManager;
        this.priceManager = sellManager.getPriceManager();
        this.currencyFormatter = plugin.getCurrencyFormatter();
        this.category = category;
        this.categoryKey = categoryKey;
        this.categoryMaterial = categoryMaterial;
        if (configCache == null) {
            configCache = ConfigCache.load();
        }
        this.loadCategoryItems();
        this.createGUI();
        this.updateGUI();
    }

    private void loadCategoryItems() {
        block21: {
            String[] parts;
            Double price;
            String key;
            block20: {
                this.categoryItems.clear();
                Map<String, PriceModel> priceCategories = this.priceManager.getPriceCategories();
                PriceModel targetModel = null;
                for (Map.Entry<String, PriceModel> entry : priceCategories.entrySet()) {
                    String normalizedCategory;
                    String catName = entry.getKey().toLowerCase();
                    if (!this.matchesCategory(catName, normalizedCategory = this.categoryKey.toLowerCase())) continue;
                    targetModel = entry.getValue();
                    break;
                }
                if (targetModel != null) {
                    for (Map.Entry<Material, Double> entry : targetModel.getAllPrices().entrySet()) {
                        Material material = (Material)entry.getKey();
                        Double price2 = (Double)entry.getValue();
                        if (price2 == null || !(price2 > 0.0) || !material.isItem() || material.name().startsWith("POTTED_")) continue;
                        try {
                            ItemStack itemStack = new ItemStack(material);
                            if (itemStack.getType() == Material.AIR) continue;
                            String displayName = this.formatMaterialName(material);
                            this.categoryItems.add(new WorthGUI.WorthItem(material, itemStack, displayName, price2, this.category));
                        }
                        catch (IllegalArgumentException e) { CoreLog.debug("ProgressItemListGUI", e); }
                    }
                }
                if (this.matchesCategory(this.categoryKey, "books") || this.matchesCategory(this.categoryKey, "enchanted-books")) {
                    try {
                        Map<String, Double> enchantedBookPrices = this.priceManager.getEnchantedBookPrices();
                        if (enchantedBookPrices == null) break block20;
                        for (Map.Entry<String, Double> entry : enchantedBookPrices.entrySet()) {
                            ItemStack book;
                            EnchantmentStorageMeta meta;
                            int lvl;
                            key = entry.getKey();
                            price = entry.getValue();
                            if (price == null || price <= 0.0 || (parts = key.split("_")).length < 2) continue;
                            try {
                                lvl = Integer.parseInt(parts[parts.length - 1]);
                            }
                            catch (NumberFormatException nfe) {
                                continue;
                            }
                            StringBuilder nameBuilder = new StringBuilder();
                            for (int i = 0; i < parts.length - 1; ++i) {
                                if (i > 0) {
                                    nameBuilder.append('_');
                                }
                                nameBuilder.append(parts[i]);
                            }
                            String enchName = nameBuilder.toString();
                            Enchantment enchant = Enchantment.getByName((String)enchName);
                            if (enchant == null || (meta = (EnchantmentStorageMeta)(book = new ItemStack(Material.ENCHANTED_BOOK)).getItemMeta()) == null) continue;
                            meta.addStoredEnchant(enchant, lvl, true);
                            String disp = this.formatEnchantmentName(enchant, lvl);
                            book.setItemMeta((ItemMeta)meta);
                            this.categoryItems.add(new WorthGUI.WorthItem(Material.ENCHANTED_BOOK, book, "Enchanted Book (" + disp + ")", price, this.category));
                        }
                    }
                    catch (Throwable enchantedBookPrices) { CoreLog.warn("ProgressItemListGUI", enchantedBookPrices); }
                }
            }
            if (this.matchesCategory(this.categoryKey, "potions")) {
                try {
                    Map<String, Double> potionPrices = this.priceManager.getPotionPrices();
                    if (potionPrices == null) break block21;
                    for (Map.Entry<String, Double> entry : potionPrices.entrySet()) {
                        ItemStack potion;
                        PotionMeta pm;
                        key = entry.getKey();
                        price = entry.getValue();
                        if (price == null || price <= 0.0 || (parts = key.split(":")).length < 2) continue;
                        String matStr = parts[0];
                        String effectStr = parts[1];
                        Material mat = Material.getMaterial((String)matStr);
                        if (mat == null || mat != Material.POTION && mat != Material.SPLASH_POTION && mat != Material.LINGERING_POTION || (pm = (PotionMeta)(potion = new ItemStack(mat)).getItemMeta()) == null) continue;
                        try {
                            PotionType pt = PotionType.valueOf((String)effectStr);
                            pm.setBasePotionType(pt);
                        }
                        catch (IllegalArgumentException ex) {
                            PotionEffectType pet = PotionEffectType.getByName((String)effectStr);
                            if (pet != null) {
                                pm.addCustomEffect(new PotionEffect(pet, 3600, 0), true);
                            }
                            pm.setBasePotionType(PotionType.WATER);
                        }
                        String pn = this.getPotionDisplayName(mat, effectStr);
                        pm.setDisplayName(ColorUtils.color("&f" + pn));
                        potion.setItemMeta((ItemMeta)pm);
                        this.categoryItems.add(new WorthGUI.WorthItem(mat, potion, pn, price, this.category));
                    }
                }
                catch (Throwable throwable) { CoreLog.warn("ProgressItemListGUI", throwable); }
            }
        }
        this.categoryItems.sort((a, b) -> Double.compare(b.getPrice() != null ? b.getPrice() : 0.0, a.getPrice() != null ? a.getPrice() : 0.0));
    }

    private String formatEnchantmentName(Enchantment enchantment, int level) {
        if (enchantment == null) {
            return "Unknown";
        }
        String key = enchantment.getKey().getKey();
        String friendly = key.replace('_', ' ');
        String[] parts = friendly.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        return sb.toString().trim() + " " + this.convertToRoman(level);
    }

    private String convertToRoman(int n) {
        switch (n) {
            case 1: {
                return "I";
            }
            case 2: {
                return "II";
            }
            case 3: {
                return "III";
            }
            case 4: {
                return "IV";
            }
            case 5: {
                return "V";
            }
        }
        return String.valueOf(n);
    }

    private String getPotionDisplayName(Material material, String effectStr) {
        if (effectStr == null) {
            return material.name();
        }
        String friendly = effectStr.replace('_', ' ').toLowerCase();
        String[] parts = friendly.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        String base = sb.toString().trim();
        if (material == Material.POTION) {
            return base.equalsIgnoreCase("water") ? "Water Bottle" : base + " Potion";
        }
        if (material == Material.SPLASH_POTION) {
            return base.equalsIgnoreCase("water") ? "Splash Water Bottle" : "Splash Potion of " + base;
        }
        if (material == Material.LINGERING_POTION) {
            return base.equalsIgnoreCase("water") ? "Lingering Water Bottle" : "Lingering Potion of " + base;
        }
        return base;
    }

    private boolean matchesCategory(String catName, String targetCategory) {
        if (catName.equalsIgnoreCase(targetCategory)) {
            return true;
        }
        switch (targetCategory) {
            case "crops": {
                return catName.equalsIgnoreCase("crops") || catName.equalsIgnoreCase("cropprices");
            }
            case "mobs": {
                return catName.equalsIgnoreCase("mobs") || catName.equalsIgnoreCase("mobdrops") || catName.equalsIgnoreCase("mob-drops");
            }
            case "ores": {
                return catName.equalsIgnoreCase("ores") || catName.equalsIgnoreCase("oreprices");
            }
            case "natural": {
                return catName.equalsIgnoreCase("natural") || catName.equalsIgnoreCase("naturalitems") || catName.equalsIgnoreCase("natural-items");
            }
            case "tools": {
                return catName.equalsIgnoreCase("tools") || catName.equalsIgnoreCase("armortools") || catName.equalsIgnoreCase("armor-tools");
            }
            case "fish": {
                return catName.equalsIgnoreCase("fish") || catName.equalsIgnoreCase("fishprices");
            }
            case "books": {
                return catName.equalsIgnoreCase("books") || catName.equalsIgnoreCase("enchantedbooks") || catName.equalsIgnoreCase("enchanted-books");
            }
            case "potions": {
                return catName.equalsIgnoreCase("potions") || catName.equalsIgnoreCase("potionprices");
            }
            case "blocks": {
                return catName.equalsIgnoreCase("blocks") || catName.equalsIgnoreCase("blockprices");
            }
        }
        return false;
    }

    private void createGUI() {
        String title = ProgressItemListGUI.configCache.titles.getOrDefault(this.categoryKey, "&8Items");
        title = ColorUtils.color(title);
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)(ProgressItemListGUI.configCache.guiRows * 9), (String)title);
    }

    private void updateGUI() {
        this.inventory.clear();
        this.slotToMaterialMap.clear();
        this.updateItems();
        this.addNavigationButtons();
    }

    private void updateItems() {
        int idx;
        if (this.categoryItems.isEmpty()) {
            return;
        }
        int perPage = ProgressItemListGUI.configCache.worthItemSlots.size();
        int start = this.currentPage * perPage;
        int end = Math.min(start + perPage, this.categoryItems.size());
        for (int i = start; i < end && (idx = i - start) < ProgressItemListGUI.configCache.worthItemSlots.size(); ++i) {
            int slot = ProgressItemListGUI.configCache.worthItemSlots.get(idx);
            WorthGUI.WorthItem wi = this.categoryItems.get(i);
            try {
                ItemStack item = this.createDisplayItem(wi);
                this.inventory.setItem(slot, item);
                this.slotToMaterialMap.put(slot, wi.getMaterial());
                continue;
            }
            catch (Exception exception) { CoreLog.warn("ProgressItemListGUI", exception); }
        }
    }

    private ItemStack createDisplayItem(WorthGUI.WorthItem wi) {
        ItemStack item = wi.getItemStack().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String name = wi.getDisplayName();
            meta.setDisplayName(ColorUtils.color(ProgressItemListGUI.configCache.itemDisplayName.replace("%item-name%", name)));
            ArrayList<String> lore = new ArrayList<String>();
            String formattedPrice = wi.getPrice() != null ? this.currencyFormatter.format(wi.getPrice()) : "0";
            for (String line : ProgressItemListGUI.configCache.itemLore) {
                lore.add(ColorUtils.color(line.replace("%price%", formattedPrice).replace("%item-name%", name)));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void addNavigationButtons() {
        int total = this.categoryItems.size();
        int perPage = ProgressItemListGUI.configCache.worthItemSlots.size();
        int pages = (int)Math.ceil((double)total / (double)perPage);
        if (this.currentPage > 0) {
            this.inventory.setItem(ProgressItemListGUI.configCache.previousPageSlot, this.createNavigationItem(ProgressItemListGUI.configCache.previousPageMaterial, ProgressItemListGUI.configCache.previousPageName, ProgressItemListGUI.configCache.previousPageLore));
        }
        if (this.currentPage < pages - 1) {
            this.inventory.setItem(ProgressItemListGUI.configCache.nextPageSlot, this.createNavigationItem(ProgressItemListGUI.configCache.nextPageMaterial, ProgressItemListGUI.configCache.nextPageName, ProgressItemListGUI.configCache.nextPageLore));
        }
        if (ProgressItemListGUI.configCache.closeButtonSlot != -1) {
            this.inventory.setItem(ProgressItemListGUI.configCache.closeButtonSlot, this.createNavigationItem(ProgressItemListGUI.configCache.closeButtonMaterial, ProgressItemListGUI.configCache.closeButtonName, ProgressItemListGUI.configCache.closeButtonLore));
        }
    }

    private ItemStack createNavigationItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(name));
            if (lore != null && !lore.isEmpty()) {
                ArrayList<String> translatedLore = new ArrayList<String>();
                for (String line : lore) {
                    translatedLore.add(ColorUtils.color(line));
                }
                meta.setLore(translatedLore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public void nextPage() {
        int perPage = ProgressItemListGUI.configCache.worthItemSlots.size();
        int pages = (int)Math.ceil((double)this.categoryItems.size() / (double)perPage);
        if (this.currentPage < pages - 1) {
            ++this.currentPage;
            this.updateGUI();
            this.player.playSound(this.player.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
        }
    }

    public void previousPage() {
        if (this.currentPage > 0) {
            --this.currentPage;
            this.updateGUI();
            this.player.playSound(this.player.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
        }
    }

    public void close() {
        this.sellManager.unregisterProgressItemListGUI(this.player);
        ProgressGUI progressGUI = new ProgressGUI(this.player, this.plugin, this.sellManager, this.category, this.categoryKey, this.categoryMaterial);
        this.sellManager.registerProgressGUI(this.player, progressGUI);
        if (this.sellManager.isFolia()) {
            this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> this.player.openInventory(progressGUI.getInventory()), null);
        } else {
            this.player.openInventory(progressGUI.getInventory());
        }
    }

    public boolean isPreviousPageSlot(int slot) {
        return slot == ProgressItemListGUI.configCache.previousPageSlot;
    }

    public boolean isNextPageSlot(int slot) {
        return slot == ProgressItemListGUI.configCache.nextPageSlot;
    }

    public boolean isCloseButtonSlot(int slot) {
        return ProgressItemListGUI.configCache.closeButtonSlot != -1 && slot == ProgressItemListGUI.configCache.closeButtonSlot;
    }

    public boolean isNavigationSlot(int slot) {
        return slot == ProgressItemListGUI.configCache.previousPageSlot || slot == ProgressItemListGUI.configCache.nextPageSlot || ProgressItemListGUI.configCache.closeButtonSlot != -1 && slot == ProgressItemListGUI.configCache.closeButtonSlot;
    }

    public Material getMaterialInSlot(int slot) {
        return this.slotToMaterialMap.get(slot);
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

    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace('_', ' ');
        String[] parts = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }

    public static void reloadConfig() {
        configCache = ConfigCache.load();
    }

    @NotNull
    public Inventory getInventory() {
        return this.inventory;
    }

    private static class ConfigCache {
        int guiRows;
        List<Integer> worthItemSlots;
        int previousPageSlot;
        Material previousPageMaterial;
        String previousPageName;
        List<String> previousPageLore;
        int nextPageSlot;
        Material nextPageMaterial;
        String nextPageName;
        List<String> nextPageLore;
        int closeButtonSlot;
        Material closeButtonMaterial;
        String closeButtonName;
        List<String> closeButtonLore;
        String itemDisplayName;
        List<String> itemLore;
        Map<String, String> titles = new HashMap<String, String>();

        private ConfigCache() {
        }

        static ConfigCache load() {
            ConfigCache c = new ConfigCache();
            File configFile = new File("plugins/Core/Sell/gui/progress.item.list.yml");
            try {
                YamlConfiguration cfg;
                if (!configFile.exists()) {
                    configFile.getParentFile().mkdirs();
                    cfg = new YamlConfiguration();
                    cfg.set("category-item-worth-list.rows", (Object)6);
                    cfg.set("category-item-worth-list.worth-items", (Object)"0-44");
                    cfg.set("category-item-worth-list.titles.crops", (Object)"&8\ua730\u1d00\u0280\u1d0d \u026a\u1d1b\u1d07\u1d0d\u0455");
                    cfg.set("category-item-worth-list.titles.mobs", (Object)"&8\u1d0d\u1d0f\u0299 \u1d05\u0280\u1d0f\u1d18\u0455");
                    cfg.set("category-item-worth-list.titles.ores", (Object)"&8\u1d0f\u0280\u1d07\u0455");
                    cfg.set("category-item-worth-list.titles.natural", (Object)"&8\u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f \u026a\u1d1b\u1d07\u1d0d\u0455");
                    cfg.set("category-item-worth-list.titles.tools", (Object)"&8\u1d00\u0280\u1d0d\u1d0f\u0280 \u1d00\u0274\u1d05 \u1d1b\u1d0f\u1d0f\u029f\u0455");
                    cfg.set("category-item-worth-list.titles.fish", (Object)"&8\u0493\u026as\u029c");
                    cfg.set("category-item-worth-list.titles.books", (Object)"&8\u0299\u1d0f\u1d0f\u1d0b\u0455");
                    cfg.set("category-item-worth-list.titles.potions", (Object)"&8\u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\u0455");
                    cfg.set("category-item-worth-list.titles.blocks", (Object)"&8\u0299\u029f\u1d0f\u1d04\u1d0b\u0455");
                    cfg.set("category-item-worth-list.navigation.previous-page-slot", (Object)48);
                    cfg.set("category-item-worth-list.navigation.previous-page.material", (Object)"ARROW");
                    cfg.set("category-item-worth-list.navigation.previous-page.displayname", (Object)"&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                    cfg.set("category-item-worth-list.navigation.previous-page.lore", Arrays.asList("&fClick to go to the previous page"));
                    cfg.set("category-item-worth-list.navigation.next-page-slot", (Object)50);
                    cfg.set("category-item-worth-list.navigation.next-page.material", (Object)"ARROW");
                    cfg.set("category-item-worth-list.navigation.next-page.displayname", (Object)"&#04fc84\u0274\u1d07x\u1d1b");
                    cfg.set("category-item-worth-list.navigation.next-page.lore", Arrays.asList("&fClick to go to the next page"));
                    cfg.set("category-item-worth-list.navigation.close-button.slot", (Object)45);
                    cfg.set("category-item-worth-list.navigation.close-button.material", (Object)"RED_STAINED_GLASS_PANE");
                    cfg.set("category-item-worth-list.navigation.close-button.displayname", (Object)"&#FC0000\u1d04\u029f\u1d0f\ua731\u1d07");
                    cfg.set("category-item-worth-list.navigation.close-button.lore", Arrays.asList("&fClick to close the menu"));
                    cfg.set("category-item-worth-list.item.displayname", (Object)"&f%item-name%");
                    cfg.set("category-item-worth-list.item.lore", Arrays.asList("&fPrice: &#0bf52b%price%"));
                    cfg.save(configFile);
                }
                cfg = YamlConfiguration.loadConfiguration((File)configFile);
                String basePath = "category-item-worth-list.";
                c.guiRows = cfg.getInt(basePath + "rows", 6);
                c.worthItemSlots = ConfigCache.parseSlotRange(cfg.getString(basePath + "worth-items", "0-44"));
                if (cfg.contains(basePath + "titles")) {
                    for (String key : cfg.getConfigurationSection(basePath + "titles").getKeys(false)) {
                        c.titles.put(key, cfg.getString(basePath + "titles." + key, "&8Items"));
                    }
                }
                c.previousPageSlot = cfg.getInt(basePath + "navigation.previous-page-slot", 48);
                c.previousPageMaterial = Material.valueOf((String)cfg.getString(basePath + "navigation.previous-page.material", "ARROW"));
                c.previousPageName = cfg.getString(basePath + "navigation.previous-page.displayname", "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                c.previousPageLore = ConfigCache.translateList(cfg.getStringList(basePath + "navigation.previous-page.lore"));
                c.nextPageSlot = cfg.getInt(basePath + "navigation.next-page-slot", 50);
                c.nextPageMaterial = Material.valueOf((String)cfg.getString(basePath + "navigation.next-page.material", "ARROW"));
                c.nextPageName = cfg.getString(basePath + "navigation.next-page.displayname", "&#04fc84\u0274\u1d07x\u1d1b");
                c.nextPageLore = ConfigCache.translateList(cfg.getStringList(basePath + "navigation.next-page.lore"));
                c.closeButtonSlot = cfg.getInt(basePath + "navigation.close-button.slot", 45);
                if (c.closeButtonSlot != -1) {
                    c.closeButtonMaterial = Material.valueOf((String)cfg.getString(basePath + "navigation.close-button.material", "RED_STAINED_GLASS_PANE"));
                    c.closeButtonName = cfg.getString(basePath + "navigation.close-button.displayname", "&#FC0000\u1d04\u029f\u1d0f\ua731\u1d07");
                    c.closeButtonLore = ConfigCache.translateList(cfg.getStringList(basePath + "navigation.close-button.lore"));
                }
                c.itemDisplayName = cfg.getString(basePath + "item.displayname", "&f%item-name%");
                c.itemLore = ConfigCache.translateList(cfg.getStringList(basePath + "item.lore"));
            }
            catch (Exception e) {
                CoreLog.error("ProgressItemListGUI", e);
                c = ConfigCache.getDefaultCache();
            }
            return c;
        }

        private static ConfigCache getDefaultCache() {
            ConfigCache c = new ConfigCache();
            c.guiRows = 6;
            c.worthItemSlots = ConfigCache.parseSlotRange("0-44");
            c.previousPageSlot = 48;
            c.previousPageMaterial = Material.ARROW;
            c.previousPageName = "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731";
            c.previousPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the previous page"));
            c.nextPageSlot = 50;
            c.nextPageMaterial = Material.ARROW;
            c.nextPageName = "&#04fc84\u0274\u1d07x\u1d1b";
            c.nextPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the next page"));
            c.closeButtonSlot = 45;
            c.closeButtonMaterial = Material.RED_STAINED_GLASS_PANE;
            c.closeButtonName = "&#FC0000\u1d04\u029f\u1d0f\ua731\u1d07";
            c.closeButtonLore = ConfigCache.translateList(Arrays.asList("&fClick to close the menu"));
            c.itemDisplayName = "&f%item-name%";
            c.itemLore = ConfigCache.translateList(Arrays.asList("&fPrice: &#0bf52b%price%"));
            c.titles.put("crops", "&8\ua730\u1d00\u0280\u1d0d \u026a\u1d1b\u1d07\u1d0d\u0455");
            c.titles.put("mobs", "&8\u1d0d\u1d0f\u0299 \u1d05\u0280\u1d0f\u1d18\u0455");
            c.titles.put("ores", "&8\u1d0f\u0280\u1d07\u0455");
            c.titles.put("natural", "&8\u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f \u026a\u1d1b\u1d07\u1d0d\u0455");
            c.titles.put("tools", "&8\u1d00\u0280\u1d0d\u1d0f\u0280 \u1d00\u0274\u1d05 \u1d1b\u1d0f\u1d0f\u029f\u0455");
            c.titles.put("fish", "&8\u0493\u026as\u029c");
            c.titles.put("books", "&8\u0299\u1d0f\u1d0f\u1d0b\u0455");
            c.titles.put("potions", "&8\u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\u0455");
            c.titles.put("blocks", "&8\u0299\u029f\u1d0f\u1d04\u1d0b\u0455");
            return c;
        }

        private static List<Integer> parseSlotRange(String range) {
            ArrayList<Integer> slots = new ArrayList<Integer>();
            try {
                if (range.contains("-")) {
                    String[] p = range.split("-");
                    int s = Integer.parseInt(p[0]);
                    int e = Integer.parseInt(p[1]);
                    for (int i = s; i <= e; ++i) {
                        slots.add(i);
                    }
                } else {
                    slots.add(Integer.parseInt(range));
                }
            }
            catch (Exception ex) {
                for (int i = 0; i <= 44; ++i) {
                    slots.add(i);
                }
            }
            return slots;
        }

        private static List<String> translateList(List<String> input) {
            if (input == null) {
                return Collections.emptyList();
            }
            ArrayList<String> out = new ArrayList<String>(input.size());
            for (String s : input) {
                out.add(ColorUtils.color(s));
            }
            return out;
        }
    }
}

