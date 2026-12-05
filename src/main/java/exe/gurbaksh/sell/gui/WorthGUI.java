package exe.gurbaksh.sell.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.models.PriceModel;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;

public class WorthGUI
implements InventoryHolder {
    private Inventory inventory;
    private final PriceManager priceManager;
    private final CurrencyFormatter currencyFormatter;
    private final Player player;
    private final SellManager sellManager;
    private String guiTitle;
    private int guiRows;
    private List<Integer> worthItemSlots;
    private int previousPageSlot;
    private Material previousPageMaterial;
    private String previousPageName;
    private List<String> previousPageLore;
    private int nextPageSlot;
    private Material nextPageMaterial;
    private String nextPageName;
    private List<String> nextPageLore;
    private int sortButtonSlot;
    private Material sortButtonMaterial;
    private String sortButtonName;
    private List<String> sortButtonLoreInactive;
    private List<String> sortButtonLoreActive;
    private int refreshButtonSlot;
    private Material refreshButtonMaterial;
    private String refreshButtonName;
    private List<String> refreshButtonLore;
    private int filterButtonSlot;
    private Material filterButtonMaterial;
    private String filterButtonName;
    private List<String> filterButtonLoreInactive;
    private List<String> filterButtonLoreActive;
    private int closeButtonSlot;
    private Material closeButtonMaterial;
    private String closeButtonName;
    private List<String> closeButtonLore;
    private String itemDisplayName;
    private List<String> itemLore;
    private int currentPage = 0;
    private SortType currentSort = SortType.PRICE_HIGHEST;
    private FilterType currentFilter = FilterType.ALL;
    private List<WorthItem> allWorthItems = Collections.emptyList();
    private List<WorthItem> filteredItems = Collections.emptyList();
    private final Map<Integer, Material> slotToMaterialMap = new HashMap<Integer, Material>();
    private final Map<FilterType, List<WorthItem>> categoryItems = new EnumMap<FilterType, List<WorthItem>>(FilterType.class);

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    public WorthGUI(PriceManager priceManager, CurrencyFormatter currencyFormatter, Player player, SellManager sellManager) {
        this.priceManager = priceManager;
        this.currencyFormatter = currencyFormatter;
        this.player = player;
        this.sellManager = sellManager;
        if (ConfigCache.instance == null) {
            Class<ConfigCache> clazz = ConfigCache.class;
            // MONITORENTER : exe.gurbaksh.sell.gui.WorthGUI$ConfigCache.class
            if (ConfigCache.instance == null) {
                ConfigCache.instance = ConfigCache.load();
            }
            // MONITOREXIT : clazz
        }
        this.applyConfigCache(ConfigCache.instance);
        this.loadSellableItems(false);
        this.categorizeItems();
        this.applyFilter();
        this.createGUI();
    }

    private void applyConfigCache(ConfigCache c) {
        this.guiTitle = c.guiTitle;
        this.guiRows = c.guiRows;
        this.worthItemSlots = c.worthItemSlots;
        this.previousPageSlot = c.previousPageSlot;
        this.previousPageMaterial = c.previousPageMaterial;
        this.previousPageName = c.previousPageName;
        this.previousPageLore = c.previousPageLore;
        this.nextPageSlot = c.nextPageSlot;
        this.nextPageMaterial = c.nextPageMaterial;
        this.nextPageName = c.nextPageName;
        this.nextPageLore = c.nextPageLore;
        this.sortButtonSlot = c.sortButtonSlot;
        this.sortButtonMaterial = c.sortButtonMaterial;
        this.sortButtonName = c.sortButtonName;
        this.sortButtonLoreInactive = c.sortButtonLoreInactive;
        this.sortButtonLoreActive = c.sortButtonLoreActive;
        this.refreshButtonSlot = c.refreshButtonSlot;
        this.refreshButtonMaterial = c.refreshButtonMaterial;
        this.refreshButtonName = c.refreshButtonName;
        this.refreshButtonLore = c.refreshButtonLore;
        this.filterButtonSlot = c.filterButtonSlot;
        this.filterButtonMaterial = c.filterButtonMaterial;
        this.filterButtonName = c.filterButtonName;
        this.filterButtonLoreInactive = c.filterButtonLoreInactive;
        this.filterButtonLoreActive = c.filterButtonLoreActive;
        this.closeButtonSlot = c.closeButtonSlot;
        if (this.closeButtonSlot != -1) {
            this.closeButtonMaterial = c.closeButtonMaterial;
            this.closeButtonName = c.closeButtonName;
            this.closeButtonLore = c.closeButtonLore;
        }
        this.itemDisplayName = c.itemDisplayName;
        this.itemLore = c.itemLore;
    }

    private static List<Integer> parseSlotRangeStatic(String range) {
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

    private void loadSellableItems(boolean force) {
        ArrayList<WorthItem> items;
        block18: {
            String[] parts;
            String key;
            Double price2;
            block17: {
                if (!force && this.allWorthItems != null && !this.allWorthItems.isEmpty()) {
                    return;
                }
                items = new ArrayList<WorthItem>();
                for (Material m : Material.values()) {
                    try {
                        ItemStack is;
                        price2 = this.priceManager.getPrice(m);
                        if (price2 == null || price2 <= 0.0 || (is = new ItemStack(m)).getType() != m) continue;
                        String dn = this.formatMaterialName(m);
                        String cat = this.findMaterialCategory(m);
                        items.add(new WorthItem(m, is, dn, price2, cat));
                    }
                    catch (Throwable priceError) { CoreLog.warn("WorthGUI", priceError); }
                }
                try {
                    Map<String, Double> ench = this.priceManager.getEnchantedBookPrices();
                    if (ench == null) break block17;
                    for (Map.Entry<String, Double> e : ench.entrySet()) {
                        ItemStack book;
                        EnchantmentStorageMeta meta;
                        int lvl;
                        key = e.getKey();
                        price2 = e.getValue();
                        if (price2 == null || price2 <= 0.0 || (parts = key.split("_")).length < 2) continue;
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
                        items.add(new WorthItem(Material.ENCHANTED_BOOK, book, "Enchanted Book (" + disp + ")", price2, "books"));
                    }
                }
                catch (Throwable ench) { CoreLog.warn("WorthGUI", ench); }
            }
            try {
                Map<String, Double> pot = this.priceManager.getPotionPrices();
                if (pot == null) break block18;
                for (Map.Entry<String, Double> en : pot.entrySet()) {
                    ItemStack potion;
                    PotionMeta pm;
                    key = en.getKey();
                    price2 = en.getValue();
                    if (price2 == null || price2 <= 0.0 || (parts = key.split(":")).length < 2) continue;
                    String matStr = parts[0];
                    String eff = parts[1];
                    Material mat = Material.getMaterial((String)matStr);
                    if (mat == null || mat != Material.POTION && mat != Material.SPLASH_POTION && mat != Material.LINGERING_POTION || (pm = (PotionMeta)(potion = new ItemStack(mat)).getItemMeta()) == null) continue;
                    try {
                        PotionType pt = PotionType.valueOf((String)eff);
                        pm.setBasePotionType(pt);
                    }
                    catch (IllegalArgumentException ex) {
                        PotionEffectType pet = PotionEffectType.getByName((String)eff);
                        if (pet != null) {
                            pm.addCustomEffect(new PotionEffect(pet, 3600, 0), true);
                        }
                        pm.setBasePotionType(PotionType.WATER);
                    }
                    String pn = this.getPotionDisplayName(mat, eff);
                    pm.setDisplayName(ColorUtils.color("&f" + pn));
                    potion.setItemMeta((ItemMeta)pm);
                    items.add(new WorthItem(mat, potion, pn, price2, "potions"));
                }
            }
            catch (Throwable throwable) { CoreLog.warn("WorthGUI", throwable); }
        }
        this.allWorthItems = items;
        this.sortItems();
    }

    private void categorizeItems() {
        this.categoryItems.clear();
        for (FilterType f : FilterType.values()) {
            this.categoryItems.put(f, new ArrayList());
        }
        for (WorthItem wi : this.allWorthItems) {
            FilterType ft = this.mapCategoryToFilter(wi.getCategory());
            if (ft == null) {
                ft = FilterType.ALL;
            }
            this.categoryItems.get((Object)ft).add(wi);
            this.categoryItems.get((Object)FilterType.ALL).add(wi);
        }
    }

    private FilterType mapCategoryToFilter(String category) {
        if (category == null) {
            return FilterType.ALL;
        }
        switch (category.toLowerCase()) {
            case "blocks": {
                return FilterType.BLOCKS;
            }
            case "books": {
                return FilterType.BOOKS;
            }
            case "crops": {
                return FilterType.CROPS;
            }
            case "fish": {
                return FilterType.FISH;
            }
            case "mobs": {
                return FilterType.MOBS;
            }
            case "natural": {
                return FilterType.NATURAL;
            }
            case "ores": {
                return FilterType.ORES;
            }
            case "potions": {
                return FilterType.POTIONS;
            }
            case "tools": {
                return FilterType.TOOLS;
            }
        }
        return FilterType.ALL;
    }

    private void applyFilter() {
        List<WorthItem> src = this.categoryItems.get((Object)this.currentFilter);
        this.filteredItems = src == null ? Collections.emptyList() : src;
        this.sortItems();
    }

    private void sortItems() {
        List<WorthItem> list;
        List<WorthItem> list2 = list = this.filteredItems != null && !this.filteredItems.isEmpty() ? this.filteredItems : this.allWorthItems;
        if (list == null) {
            return;
        }
        switch (this.currentSort.ordinal()) {
            case 0: {
                list.sort((a, b) -> Double.compare(b.getPrice() != null ? b.getPrice() : 0.0, a.getPrice() != null ? a.getPrice() : 0.0));
                break;
            }
            case 1: {
                list.sort(Comparator.comparingDouble(a -> a.getPrice() != null ? a.getPrice() : 0.0));
                break;
            }
            case 2: {
                list.sort(Comparator.comparing(a -> a.getDisplayName().toLowerCase()));
                break;
            }
            case 3: {
                list.sort(Comparator.comparing((WorthItem a) -> a.getDisplayName().toLowerCase()).reversed());
            }
        }
    }

    private void createGUI() {
        String title = ColorUtils.color(this.guiTitle);
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)(this.guiRows * 9), (String)title);
        this.updateGUI();
    }

    private void updateItems() {
        this.slotToMaterialMap.clear();
        if (this.filteredItems == null) {
            return;
        }
        List<WorthItem> itemsToDisplay = this.filteredItems;
        int perPage = Math.max(1, this.worthItemSlots.size());
        int start = this.currentPage * perPage;
        int end = Math.min(start + perPage, itemsToDisplay.size());
        for (int i = start; i < end; ++i) {
            int idx = i - start;
            int slot = this.worthItemSlots.get(idx);
            WorthItem wi = itemsToDisplay.get(i);
            try {
                ItemStack it = this.createWorthItem(wi);
                this.inventory.setItem(slot, it);
                this.slotToMaterialMap.put(slot, wi.getMaterial());
                continue;
            }
            catch (Exception exception) { CoreLog.warn("WorthGUI", exception); }
        }
    }

    private ItemStack createWorthItem(WorthItem wi) {
        ItemStack item = wi.getItemStack().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List existing;
            String name = wi.getDisplayName();
            if (!meta.hasDisplayName()) {
                meta.setDisplayName(ColorUtils.color(this.itemDisplayName.replace("%item-name%", name)));
            }
            ArrayList<String> lore = new ArrayList<String>();
            if (meta.hasLore() && (existing = meta.getLore()) != null && !existing.isEmpty()) {
                lore.addAll(existing);
                lore.add("");
            }
            String formattedPrice = wi.getPrice() != null ? this.currencyFormatter.format(wi.getPrice()) : "0";
            for (String line : this.itemLore) {
                lore.add(ColorUtils.color(line.replace("%price%", formattedPrice).replace("%item-name%", name)));
            }
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createNavigationItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(name));
            ArrayList<String> l = new ArrayList<String>();
            if (lore != null) {
                for (String s : lore) {
                    l.add(s);
                }
            }
            meta.setLore(l);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void addNavigationButtons() {
        int total = this.filteredItems != null ? this.filteredItems.size() : 0;
        int perPage = Math.max(1, this.worthItemSlots.size());
        int pages = (int)Math.ceil((double)total / (double)perPage);
        if (this.currentPage > 0) {
            this.inventory.setItem(this.previousPageSlot, this.createNavigationItem(this.previousPageMaterial, this.previousPageName, this.previousPageLore));
        }
        if (this.currentPage < pages - 1) {
            this.inventory.setItem(this.nextPageSlot, this.createNavigationItem(this.nextPageMaterial, this.nextPageName, this.nextPageLore));
        }
        this.inventory.setItem(this.sortButtonSlot, this.createNavigationItem(this.sortButtonMaterial, this.sortButtonName, this.createActiveSortLore()));
        this.inventory.setItem(this.refreshButtonSlot, this.createNavigationItem(this.refreshButtonMaterial, this.refreshButtonName, this.refreshButtonLore));
        this.inventory.setItem(this.filterButtonSlot, this.createNavigationItem(this.filterButtonMaterial, this.filterButtonName, this.createActiveFilterLore()));
        if (this.closeButtonSlot != -1) {
            this.inventory.setItem(this.closeButtonSlot, this.createNavigationItem(this.closeButtonMaterial, this.closeButtonName, this.closeButtonLore));
        }
    }

    private List<String> createActiveSortLore() {
        ArrayList<String> out = new ArrayList<String>();
        for (int i = 0; i < this.sortButtonLoreInactive.size(); ++i) {
            String base = this.sortButtonLoreInactive.get(i);
            String active = this.sortButtonLoreActive.size() > i ? this.sortButtonLoreActive.get(i) : base;
            String chosen = base;
            if ((base.toLowerCase().contains("highest") || base.contains("\u029c\u026a\u0262\u029c\u1d07s\u1d1b")) && this.currentSort == SortType.PRICE_HIGHEST) {
                chosen = active;
            } else if ((base.toLowerCase().contains("lowest") || base.contains("\u029f\u1d0f\u1d21\u1d07s\u1d1b")) && this.currentSort == SortType.PRICE_LOWEST) {
                chosen = active;
            } else if ((base.toLowerCase().contains("a-z") || base.contains("\u1d00-\u1d22")) && this.currentSort == SortType.NAME_A_Z) {
                chosen = active;
            } else if ((base.toLowerCase().contains("z-a") || base.contains("\u1d22-\u1d00")) && this.currentSort == SortType.NAME_Z_A) {
                chosen = active;
            }
            out.add(ColorUtils.color(chosen));
        }
        return out;
    }

    private List<String> createActiveFilterLore() {
        ArrayList<String> out = new ArrayList<String>();
        if (this.filterButtonLoreInactive == null || this.filterButtonLoreInactive.isEmpty()) {
            return out;
        }
        FilterType[] filterOrder = new FilterType[]{FilterType.ALL, FilterType.BLOCKS, FilterType.BOOKS, FilterType.CROPS, FilterType.FISH, FilterType.MOBS, FilterType.NATURAL, FilterType.ORES, FilterType.POTIONS, FilterType.TOOLS};
        ArrayList<Integer> filterLineIndices = new ArrayList<Integer>();
        for (int i = 0; i < this.filterButtonLoreInactive.size(); ++i) {
            String line = this.filterButtonLoreInactive.get(i);
            if (line == null || !line.contains("\u23fa")) continue;
            filterLineIndices.add(i);
        }
        if (filterLineIndices.isEmpty()) {
            for (String line : this.filterButtonLoreInactive) {
                out.add(ColorUtils.color(line));
            }
            return out;
        }
        int filterIndex = 0;
        for (int i = 0; i < this.filterButtonLoreInactive.size(); ++i) {
            String chosen;
            String active;
            String base = this.filterButtonLoreInactive.get(i);
            String string = active = this.filterButtonLoreActive != null && this.filterButtonLoreActive.size() > i ? this.filterButtonLoreActive.get(i) : base;
            if (base != null && base.contains("\u23fa") && filterIndex < filterOrder.length) {
                chosen = filterOrder[filterIndex] == this.currentFilter ? active : base;
                ++filterIndex;
            } else {
                chosen = base;
            }
            out.add(ColorUtils.color(chosen));
        }
        return out;
    }

    public void nextPage() {
        int perPage;
        int pages = (int)Math.ceil((double)(this.filteredItems != null ? this.filteredItems.size() : 0) / (double)(perPage = Math.max(1, this.worthItemSlots.size())));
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

    public void switchSort() {
        switch (this.currentSort.ordinal()) {
            case 0: {
                this.currentSort = SortType.PRICE_LOWEST;
                break;
            }
            case 1: {
                this.currentSort = SortType.NAME_A_Z;
                break;
            }
            case 2: {
                this.currentSort = SortType.NAME_Z_A;
                break;
            }
            case 3: {
                this.currentSort = SortType.PRICE_HIGHEST;
            }
        }
        this.currentPage = 0;
        this.sortItems();
        this.updateGUI();
        this.player.playSound(this.player.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
    }

    public void switchFilter() {
        FilterType[] arr = FilterType.values();
        int idx = (this.currentFilter.ordinal() + 1) % arr.length;
        this.currentFilter = arr[idx];
        this.currentPage = 0;
        this.applyFilter();
        this.updateGUI();
        this.player.playSound(this.player.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
    }

    public void refreshGUI() {
        this.loadSellableItems(true);
        this.categorizeItems();
        this.applyFilter();
        this.currentPage = 0;
        this.updateGUI();
        this.player.playSound(this.player.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
    }

    public void updateGUI() {
        if (this.inventory == null) {
            this.createGUI();
        }
        this.inventory.clear();
        this.updateItems();
        this.addNavigationButtons();
    }

    public Material getMaterialInSlot(int slot) {
        return this.slotToMaterialMap.get(slot);
    }

    public boolean isNavigationSlot(int slot) {
        boolean close = this.closeButtonSlot != -1 && slot == this.closeButtonSlot;
        return slot == this.previousPageSlot || slot == this.nextPageSlot || slot == this.sortButtonSlot || slot == this.refreshButtonSlot || slot == this.filterButtonSlot || close;
    }

    public boolean isPreviousPageSlot(int slot) {
        return slot == this.previousPageSlot;
    }

    public boolean isNextPageSlot(int slot) {
        return slot == this.nextPageSlot;
    }

    public boolean isSortButtonSlot(int slot) {
        return slot == this.sortButtonSlot;
    }

    public boolean isRefreshButtonSlot(int slot) {
        return slot == this.refreshButtonSlot;
    }

    public boolean isFilterButtonSlot(int slot) {
        return slot == this.filterButtonSlot;
    }

    public boolean isCloseButtonSlot(int slot) {
        return this.closeButtonSlot != -1 && slot == this.closeButtonSlot;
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

    private String findMaterialCategory(Material material) {
        if (material == null) {
            return "natural";
        }
        if (material == Material.ENCHANTED_BOOK) {
            return "books";
        }
        if (material == Material.POTION || material == Material.SPLASH_POTION || material == Material.LINGERING_POTION) {
            return "potions";
        }
        Map<String, PriceModel> cats = this.priceManager.getPriceCategories();
        if (cats != null) {
            for (Map.Entry<String, PriceModel> e : cats.entrySet()) {
                try {
                    if (!e.getValue().hasPrice(material)) continue;
                    return e.getKey();
                }
                catch (Throwable throwable) { CoreLog.warn("WorthGUI", throwable); }
            }
        }
        if (material.isBlock()) {
            return "blocks";
        }
        String name = material.name().toLowerCase();
        if (name.contains("ore")) {
            return "ores";
        }
        if (name.contains("fish") || name.contains("salmon") || name.contains("cod")) {
            return "fish";
        }
        if (name.contains("sword") || name.contains("pickaxe") || name.contains("axe") || name.contains("shovel") || name.contains("hoe")) {
            return "tools";
        }
        return "natural";
    }

    @NotNull
    public Inventory getInventory() {
        return this.inventory;
    }

    public static void reloadConfig() {
        ConfigCache.instance = null;
    }

    public static enum SortType {
        PRICE_HIGHEST,
        PRICE_LOWEST,
        NAME_A_Z,
        NAME_Z_A;

    }

    public static enum FilterType {
        ALL("all"),
        BLOCKS("blocks"),
        BOOKS("books"),
        CROPS("crops"),
        FISH("fish"),
        MOBS("mobs"),
        NATURAL("natural"),
        ORES("ores"),
        POTIONS("potions"),
        TOOLS("tools");

        private final String configName;

        private FilterType(String configName) {
            this.configName = configName;
        }

        public String getConfigName() {
            return this.configName;
        }
    }

    private static class ConfigCache {
        static volatile ConfigCache instance;
        String guiTitle;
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
        int sortButtonSlot;
        Material sortButtonMaterial;
        String sortButtonName;
        List<String> sortButtonLoreInactive;
        List<String> sortButtonLoreActive;
        int refreshButtonSlot;
        Material refreshButtonMaterial;
        String refreshButtonName;
        List<String> refreshButtonLore;
        int filterButtonSlot;
        Material filterButtonMaterial;
        String filterButtonName;
        List<String> filterButtonLoreInactive;
        List<String> filterButtonLoreActive;
        int closeButtonSlot;
        Material closeButtonMaterial;
        String closeButtonName;
        List<String> closeButtonLore;
        String itemDisplayName;
        List<String> itemLore;

        private ConfigCache() {
        }

        static ConfigCache load() {
            ConfigCache c = new ConfigCache();
            File configFile = new File("plugins/Core/Sell/gui/worth.yml");
            try {
                YamlConfiguration cfg;
                if (!configFile.exists()) {
                    configFile.getParentFile().mkdirs();
                    cfg = new YamlConfiguration();
                    cfg.set("worth.title", (Object)"&8\u1d21\u1d0f\u0280\u1d1b\u029c");
                    cfg.set("worth.rows", (Object)6);
                    cfg.set("worth.worth-items", (Object)"0-44");
                    cfg.set("worth.navigation.previous-page-slot", (Object)45);
                    cfg.set("worth.navigation.previous-page.material", (Object)"ARROW");
                    cfg.set("worth.navigation.previous-page.displayname", (Object)"&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                    cfg.set("worth.navigation.previous-page.lore", Arrays.asList("&fClick to go to the previous page"));
                    cfg.set("worth.navigation.next-page-slot", (Object)53);
                    cfg.set("worth.navigation.next-page.material", (Object)"ARROW");
                    cfg.set("worth.navigation.next-page.displayname", (Object)"&#04fc84\u0274\u1d07x\u1d1b");
                    cfg.set("worth.navigation.next-page.lore", Arrays.asList("&fClick to go to the next page"));
                    cfg.set("worth.navigation.sort-button.slot", (Object)48);
                    cfg.set("worth.navigation.sort-button.material", (Object)"CAULDRON");
                    cfg.set("worth.navigation.sort-button.displayname", (Object)"&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262");
                    cfg.set("worth.navigation.sort-button.lore-inactive", Arrays.asList("&f\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&f\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
                    cfg.set("worth.navigation.sort-button.lore-active", Arrays.asList("&#04fc84\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&#04fc84\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
                    cfg.set("worth.navigation.refresh.slot", (Object)49);
                    cfg.set("worth.navigation.refresh.material", (Object)"ANVIL");
                    cfg.set("worth.navigation.refresh.displayname", (Object)"&#04fc84\u026a\u1d1b\u1d07\u1d0d \u1d18\u0280\u026a\u1d04\u1d07\ua731");
                    cfg.set("worth.navigation.refresh.lore", Arrays.asList("&fClick to refresh"));
                    cfg.set("worth.navigation.filter.slot", (Object)50);
                    cfg.set("worth.navigation.filter.material", (Object)"HOPPER");
                    cfg.set("worth.navigation.filter.displayname", (Object)"&#04fc84\ua730\u026a\u029f\u1d1b\u1d07\u0280");
                    cfg.set("worth.navigation.filter.lore-inactive", Arrays.asList("&f\u23fa \u1d00\u029f\u029f", "&f\u23fa \u0299\u029f\u1d0f\u1d04\u1d0b\ua731", "&f\u23fa \u0299\u1d0f\u1d0f\u1d0b\ua731", "&f\u23fa \u1d04\u0280\u1d0f\u1d18\ua731", "&f\u23fa \ua730\u026a\ua731\u029c", "&f\u23fa \u1d0d\u1d0f\u0299\ua731", "&f\u23fa \u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f", "&f\u23fa \u1d0f\u0280\u1d07\ua731", "&f\u23fa \u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\ua731", "&f\u23fa \u1d1b\u1d0f\u1d0f\u029f\ua731"));
                    cfg.set("worth.navigation.filter.lore-active", Arrays.asList("&#04fc84\u23fa \u1d00\u029f\u029f", "&#04fc84\u23fa \u0299\u029f\u1d0f\u1d04\u1d0b\ua731", "&#04fc84\u23fa \u0299\u1d0f\u1d0f\u1d0b\ua731", "&#04fc84\u23fa \u1d04\u0280\u1d0f\u1d18\ua731", "&#04fc84\u23fa \ua730\u026a\ua731\u029c", "&#04fc84\u23fa \u1d0d\u1d0f\u0299\ua731", "&#04fc84\u23fa \u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f", "&#04fc84\u23fa \u1d0f\u0280\u1d07\ua731", "&#04fc84\u23fa \u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\ua731", "&#04fc84\u23fa \u1d1b\u1d0f\u1d0f\u029f\ua731"));
                    cfg.set("worth.navigation.close-button.slot", (Object)Integer.valueOf(-1));
                    cfg.set("worth.item.displayname", (Object)"&f%item-name%");
                    cfg.set("worth.item.lore", Arrays.asList("&fPrice: &#0bf52b%price%"));
                    cfg.save(configFile);
                }
                cfg = YamlConfiguration.loadConfiguration((File)configFile);
                c.guiTitle = cfg.getString("worth.title", "&8\u1d21\u1d0f\u0280\u1d1b\u029c");
                c.guiRows = cfg.getInt("worth.rows", 6);
                c.worthItemSlots = WorthGUI.parseSlotRangeStatic(cfg.getString("worth.worth-items", "0-44"));
                c.previousPageSlot = cfg.getInt("worth.navigation.previous-page-slot", 45);
                c.previousPageMaterial = Material.valueOf((String)cfg.getString("worth.navigation.previous-page.material", "ARROW"));
                c.previousPageName = cfg.getString("worth.navigation.previous-page.displayname", "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                c.previousPageLore = ConfigCache.translateList(cfg.getStringList("worth.navigation.previous-page.lore"));
                c.nextPageSlot = cfg.getInt("worth.navigation.next-page-slot", 53);
                c.nextPageMaterial = Material.valueOf((String)cfg.getString("worth.navigation.next-page.material", "ARROW"));
                c.nextPageName = cfg.getString("worth.navigation.next-page.displayname", "&#04fc84\u0274\u1d07x\u1d1b");
                c.nextPageLore = ConfigCache.translateList(cfg.getStringList("worth.navigation.next-page.lore"));
                c.sortButtonSlot = cfg.getInt("worth.navigation.sort-button.slot", 48);
                c.sortButtonMaterial = Material.valueOf((String)cfg.getString("worth.navigation.sort-button.material", "CAULDRON"));
                c.sortButtonName = cfg.getString("worth.navigation.sort-button.displayname", "&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262");
                c.sortButtonLoreInactive = ConfigCache.translateList(cfg.getStringList("worth.navigation.sort-button.lore-inactive"));
                c.sortButtonLoreActive = ConfigCache.translateList(cfg.getStringList("worth.navigation.sort-button.lore-active"));
                c.refreshButtonSlot = cfg.getInt("worth.navigation.refresh.slot", 49);
                c.refreshButtonMaterial = Material.valueOf((String)cfg.getString("worth.navigation.refresh.material", "ANVIL"));
                c.refreshButtonName = cfg.getString("worth.navigation.refresh.displayname", "&#04fc84\u026a\u1d1b\u1d07\u1d0d \u1d18\u0280\u026a\u1d04\u1d07\ua731");
                c.refreshButtonLore = ConfigCache.translateList(cfg.getStringList("worth.navigation.refresh.lore"));
                c.filterButtonSlot = cfg.getInt("worth.navigation.filter.slot", 50);
                c.filterButtonMaterial = Material.valueOf((String)cfg.getString("worth.navigation.filter.material", "HOPPER"));
                c.filterButtonName = cfg.getString("worth.navigation.filter.displayname", "&#04fc84\ua730\u026a\u029f\u1d1b\u1d07\u0280");
                c.filterButtonLoreInactive = ConfigCache.translateList(cfg.getStringList("worth.navigation.filter.lore-inactive"));
                c.filterButtonLoreActive = ConfigCache.translateList(cfg.getStringList("worth.navigation.filter.lore-active"));
                c.closeButtonSlot = cfg.getInt("worth.navigation.close-button.slot", -1);
                if (c.closeButtonSlot != -1) {
                    c.closeButtonMaterial = Material.valueOf((String)cfg.getString("worth.navigation.close-button.material", "RED_DYE"));
                    c.closeButtonName = cfg.getString("worth.navigation.close-button.displayname", "&#FC0000\u1d04\u029f\u1d0f\ua731\u1d07");
                    c.closeButtonLore = ConfigCache.translateList(cfg.getStringList("worth.navigation.close-button.lore"));
                }
                c.itemDisplayName = cfg.getString("worth.item.displayname", "&f%item-name%");
                c.itemLore = ConfigCache.translateList(cfg.getStringList("worth.item.lore"));
            }
            catch (Exception e) {
                c = ConfigCache.defaultCache();
            }
            return c;
        }

        private static ConfigCache defaultCache() {
            ConfigCache c = new ConfigCache();
            c.guiTitle = "&8\u1d21\u1d0f\u0280\u1d1b\u029c";
            c.guiRows = 6;
            c.worthItemSlots = WorthGUI.parseSlotRangeStatic("0-44");
            c.previousPageSlot = 45;
            c.previousPageMaterial = Material.ARROW;
            c.previousPageName = "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731";
            c.previousPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the previous page"));
            c.nextPageSlot = 53;
            c.nextPageMaterial = Material.ARROW;
            c.nextPageName = "&#04fc84\u0274\u1d07x\u1d1b";
            c.nextPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the next page"));
            c.sortButtonSlot = 48;
            c.sortButtonMaterial = Material.CAULDRON;
            c.sortButtonName = "&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262";
            c.sortButtonLoreInactive = ConfigCache.translateList(Arrays.asList("&f\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&f\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
            c.sortButtonLoreActive = ConfigCache.translateList(Arrays.asList("&#04fc84\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u25cf \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&#04fc84\u25cf \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
            c.refreshButtonSlot = 49;
            c.refreshButtonMaterial = Material.ANVIL;
            c.refreshButtonName = "&#04fc84\u026a\u1d1b\u1d07\u1d0d \u1d18\u0280\u026a\u1d04\u1d07\ua731";
            c.refreshButtonLore = ConfigCache.translateList(Arrays.asList("&fClick to refresh"));
            c.filterButtonSlot = 50;
            c.filterButtonMaterial = Material.HOPPER;
            c.filterButtonName = "&#04fc84\ua730\u026a\u029f\u1d1b\u1d07\u0280";
            c.filterButtonLoreInactive = ConfigCache.translateList(Arrays.asList("&f\u25cf \u1d00\u029f\u029f", "&f\u25cf \u0299\u029f\u1d0f\u1d04\u1d0b\ua731", "&f\u25cf \u0299\u1d0f\u1d0f\u1d0b\ua731", "&f\u25cf \u1d04\u0280\u1d0f\u1d18\ua731", "&f\u25cf \ua730\u026a\ua731\u029c", "&f\u25cf \u1d0d\u1d0f\u0299\ua731", "&f\u25cf \u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f", "&f\u25cf \u1d0f\u0280\u1d07\ua731", "&f\u25cf \u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\ua731", "&f\u25cf \u1d1b\u1d0f\u1d0f\u029f\ua731"));
            c.filterButtonLoreActive = ConfigCache.translateList(Arrays.asList("&#04fc84\u25cf \u1d00\u029f\u029f", "&#04fc84\u25cf \u0299\u029f\u1d0f\u1d04\u1d0b\ua731", "&#04fc84\u25cf \u0299\u1d0f\u1d0f\u1d0b\ua731", "&#04fc84\u25cf \u1d04\u0280\u1d0f\u1d18\ua731", "&#04fc84\u25cf \ua730\u026a\ua731\u029c", "&#04fc84\u25cf \u1d0d\u1d0f\u0299\ua731", "&#04fc84\u25cf \u0274\u1d00\u1d1b\u1d1c\u0280\u1d00\u029f", "&#04fc84\u25cf \u1d0f\u0280\u1d07\ua731", "&#04fc84\u25cf \u1d18\u1d0f\u1d1b\u026a\u1d0f\u0274\ua731", "&#04fc84\u25cf \u1d1b\u1d0f\u1d0f\u029f\ua731"));
            c.closeButtonSlot = -1;
            c.itemDisplayName = "&f%item-name%";
            c.itemLore = ConfigCache.translateList(Arrays.asList("&fPrice: &#0bf52b%price%"));
            return c;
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

    public static class WorthItem {
        private final Material material;
        private final ItemStack itemStack;
        private final String displayName;
        private final Double price;
        private final String category;

        public WorthItem(Material material, ItemStack itemStack, String displayName, Double price, String category) {
            this.material = material;
            this.itemStack = itemStack;
            this.displayName = displayName;
            this.price = price;
            this.category = category;
        }

        public Material getMaterial() {
            return this.material;
        }

        public ItemStack getItemStack() {
            return this.itemStack;
        }

        public String getDisplayName() {
            return this.displayName;
        }

        public Double getPrice() {
            return this.price;
        }

        public String getCategory() {
            return this.category;
        }
    }
}

