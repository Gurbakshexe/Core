package exe.gurbaksh.sell.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.manager.PlayerDataManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionType;
import org.jetbrains.annotations.NotNull;

public class SellHistoryGUI
implements InventoryHolder {
    private Inventory inventory;
    private final PlayerDataManager playerDataManager;
    private final CurrencyFormatter currencyFormatter;
    private final Player targetPlayer;
    private final Player viewerPlayer;
    private final SellManager sellManager;
    private final boolean shulkerSupportEnabled;
    private final boolean isOffline;
    private final String offlinePlayerName;
    private final FileConfiguration offlineConfig;
    private final Map<String, Object> offlineStats;
    private String guiTitle;
    private int guiRows;
    private List<Integer> historyItemSlots;
    private String historyItemDisplayName;
    private List<String> historyItemLore;
    private int previousPageSlot;
    private Material previousPageMaterial;
    private String previousPageName;
    private List<String> previousPageLore;
    private int nextPageSlot;
    private Material nextPageMaterial;
    private String nextPageName;
    private List<String> nextPageLore;
    private int statisticsSlot;
    private Material statisticsMaterial;
    private String statisticsName;
    private List<String> statisticsLore;
    private int refreshButtonSlot;
    private Material refreshButtonMaterial;
    private String refreshButtonName;
    private List<String> refreshButtonLore;
    private int sortButtonSlot;
    private Material sortButtonMaterial;
    private String sortButtonName;
    private List<String> sortButtonLoreInactive;
    private List<String> sortButtonLoreActive;
    private int currentPage = 0;
    private SortType currentSort = SortType.PRICE_HIGHEST;
    private List<SellHistoryEntry> allHistoryEntries = new ArrayList<SellHistoryEntry>();
    private List<SellHistoryEntry> sortedEntries = new ArrayList<SellHistoryEntry>();
    private final Map<Integer, Material> slotToMaterialMap = new HashMap<Integer, Material>();

    public SellHistoryGUI(PlayerDataManager playerDataManager, CurrencyFormatter currencyFormatter, Player player, SellManager sellManager) {
        this(playerDataManager, currencyFormatter, player, player, sellManager);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    public SellHistoryGUI(PlayerDataManager playerDataManager, CurrencyFormatter currencyFormatter, Player targetPlayer, Player viewerPlayer, SellManager sellManager) {
        this.playerDataManager = playerDataManager;
        this.currencyFormatter = currencyFormatter;
        this.targetPlayer = targetPlayer;
        this.viewerPlayer = viewerPlayer;
        this.sellManager = sellManager;
        this.shulkerSupportEnabled = sellManager.isShulkerSupportEnabled();
        this.isOffline = false;
        this.offlinePlayerName = null;
        this.offlineConfig = null;
        this.offlineStats = null;
        if (ConfigCache.instance == null) {
            Class<ConfigCache> clazz = ConfigCache.class;
            // MONITORENTER : exe.gurbaksh.sell.gui.SellHistoryGUI$ConfigCache.class
            if (ConfigCache.instance == null) {
                ConfigCache.instance = ConfigCache.load();
            }
            // MONITOREXIT : clazz
        }
        this.applyConfigCache(ConfigCache.instance);
        this.loadHistoryEntries();
        this.sortEntries();
        this.createGUI();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    public SellHistoryGUI(PlayerDataManager playerDataManager, CurrencyFormatter currencyFormatter, String offlinePlayerName, FileConfiguration offlineConfig, Map<String, Object> offlineStats, Player viewerPlayer, SellManager sellManager) {
        this.playerDataManager = playerDataManager;
        this.currencyFormatter = currencyFormatter;
        this.targetPlayer = null;
        this.viewerPlayer = viewerPlayer;
        this.sellManager = sellManager;
        this.shulkerSupportEnabled = sellManager.isShulkerSupportEnabled();
        this.isOffline = true;
        this.offlinePlayerName = offlinePlayerName;
        this.offlineConfig = offlineConfig;
        this.offlineStats = offlineStats;
        if (ConfigCache.instance == null) {
            Class<ConfigCache> clazz = ConfigCache.class;
            // MONITORENTER : exe.gurbaksh.sell.gui.SellHistoryGUI$ConfigCache.class
            if (ConfigCache.instance == null) {
                ConfigCache.instance = ConfigCache.load();
            }
            // MONITOREXIT : clazz
        }
        this.applyConfigCache(ConfigCache.instance);
        this.loadOfflineHistoryEntries();
        this.sortEntries();
        this.createGUI();
    }

    private void applyConfigCache(ConfigCache c) {
        this.guiTitle = c.guiTitle;
        this.guiRows = c.guiRows;
        this.historyItemSlots = c.historyItemSlots;
        this.historyItemDisplayName = c.historyItemDisplayName;
        this.historyItemLore = c.historyItemLore;
        this.previousPageSlot = c.previousPageSlot;
        this.previousPageMaterial = c.previousPageMaterial;
        this.previousPageName = c.previousPageName;
        this.previousPageLore = c.previousPageLore;
        this.nextPageSlot = c.nextPageSlot;
        this.nextPageMaterial = c.nextPageMaterial;
        this.nextPageName = c.nextPageName;
        this.nextPageLore = c.nextPageLore;
        this.statisticsSlot = c.statisticsSlot;
        this.statisticsMaterial = c.statisticsMaterial;
        this.statisticsName = c.statisticsName;
        this.statisticsLore = c.statisticsLore;
        this.refreshButtonSlot = c.refreshButtonSlot;
        this.refreshButtonMaterial = c.refreshButtonMaterial;
        this.refreshButtonName = c.refreshButtonName;
        this.refreshButtonLore = c.refreshButtonLore;
        this.sortButtonSlot = c.sortButtonSlot;
        this.sortButtonMaterial = c.sortButtonMaterial;
        this.sortButtonName = c.sortButtonName;
        this.sortButtonLoreInactive = c.sortButtonLoreInactive;
        this.sortButtonLoreActive = c.sortButtonLoreActive;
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

    private void loadHistoryEntries() {
        this.allHistoryEntries.clear();
        Map<String, Object> logs = this.playerDataManager.getPlayerLogs(this.targetPlayer);
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
        HashMap<String, CombinedItemData> combinedMap = new HashMap<String, CombinedItemData>();
        for (Map.Entry<String, Object> entry : logs.entrySet()) {
            try {
                String[] soldItems;
                String logKey = entry.getKey();
                ConfigurationSection section = this.playerDataManager.getPlayerConfig(this.targetPlayer).getConfigurationSection("logs." + logKey);
                if (section == null) continue;
                String timestamp = section.getString("timestamp", "");
                String itemsSold = section.getString("itemsSold", "");
                long timeMillis = 0L;
                try {
                    Date date = sdf.parse(timestamp);
                    timeMillis = date.getTime();
                }
                catch (Exception e) {
                    timeMillis = Long.parseLong(logKey);
                }
                for (String itemData : soldItems = itemsSold.split(", ")) {
                    String[] parts = itemData.split(":");
                    if (parts.length != 2) continue;
                    String materialName = parts[0];
                    int amount = Integer.parseInt(parts[1]);
                    this.processNormalItem(materialName, amount, timeMillis, timestamp, combinedMap);
                }
            }
            catch (Exception e) {
                CoreLog.error("SellHistoryGUI", e);
            }
        }
        for (CombinedItemData data : combinedMap.values()) {
            this.allHistoryEntries.add(new SellHistoryEntry(data.material, data.itemStack, data.displayName, data.lastTimestamp, data.lastFormattedDate, data.totalAmount, data.totalPrice));
        }
    }

    private void loadOfflineHistoryEntries() {
        this.allHistoryEntries.clear();
        if (this.offlineConfig == null) {
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
        Map logs = new HashMap();
        if (this.offlineConfig.contains("logs")) {
            logs = this.offlineConfig.getConfigurationSection("logs").getValues(false);
        }
        HashMap<String, CombinedItemData> combinedMap = new HashMap<String, CombinedItemData>();
        for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)logs.entrySet()) {
            try {
                String[] soldItems;
                String logKey = (String)entry.getKey();
                ConfigurationSection section = this.offlineConfig.getConfigurationSection("logs." + logKey);
                if (section == null) continue;
                String timestamp = section.getString("timestamp", "");
                String itemsSold = section.getString("itemsSold", "");
                long timeMillis = 0L;
                try {
                    Date date = sdf.parse(timestamp);
                    timeMillis = date.getTime();
                }
                catch (Exception e) {
                    timeMillis = Long.parseLong(logKey);
                }
                for (String itemData : soldItems = itemsSold.split(", ")) {
                    String[] parts = itemData.split(":");
                    if (parts.length != 2) continue;
                    String materialName = parts[0];
                    int amount = Integer.parseInt(parts[1]);
                    this.processNormalItem(materialName, amount, timeMillis, timestamp, combinedMap);
                }
            }
            catch (Exception e) {
                CoreLog.error("SellHistoryGUI", e);
            }
        }
        for (CombinedItemData data : combinedMap.values()) {
            this.allHistoryEntries.add(new SellHistoryEntry(data.material, data.itemStack, data.displayName, data.lastTimestamp, data.lastFormattedDate, data.totalAmount, data.totalPrice));
        }
    }

    private void processNormalItem(String materialName, int amount, long timestamp, String formattedDate, Map<String, CombinedItemData> combinedMap) {
        Double price = null;
        ItemStack displayItem = null;
        String displayName = "";
        if (materialName.equals("ENCHANTED_BOOK")) {
            displayItem = new ItemStack(Material.ENCHANTED_BOOK);
            displayName = "Enchanted Book";
            Map<String, Double> enchPrices = this.sellManager.getPriceManager().getEnchantedBookPrices();
            if (enchPrices != null && !enchPrices.isEmpty()) {
                price = enchPrices.values().iterator().next();
            }
        } else if (materialName.contains("POTION")) {
            Material mat = Material.getMaterial((String)materialName);
            if (mat != null) {
                displayItem = new ItemStack(mat);
                PotionMeta pm = (PotionMeta)displayItem.getItemMeta();
                if (pm != null) {
                    pm.setBasePotionType(PotionType.WATER);
                    displayItem.setItemMeta((ItemMeta)pm);
                }
                displayName = this.formatPotionName(mat);
                Map<String, Double> potPrices = this.sellManager.getPriceManager().getPotionPrices();
                if (potPrices != null && !potPrices.isEmpty()) {
                    price = potPrices.values().iterator().next();
                }
            }
        } else {
            Material material = Material.getMaterial((String)materialName);
            if (material != null) {
                displayItem = new ItemStack(material);
                displayName = this.formatMaterialName(material);
                price = this.sellManager.getPriceManager().getPrice(material);
            }
        }
        if (displayItem == null || price == null) {
            return;
        }
        double totalPrice = price * (double)amount;
        CombinedItemData existing = combinedMap.get(materialName);
        if (existing != null) {
            existing.totalAmount += amount;
            existing.totalPrice += totalPrice;
            if (timestamp > existing.lastTimestamp) {
                existing.lastTimestamp = timestamp;
                existing.lastFormattedDate = formattedDate;
            }
        } else {
            combinedMap.put(materialName, new CombinedItemData(displayItem.getType(), displayItem, displayName, timestamp, formattedDate, amount, totalPrice));
        }
    }

    private void sortEntries() {
        this.sortedEntries = new ArrayList<SellHistoryEntry>(this.allHistoryEntries);
        switch (this.currentSort.ordinal()) {
            case 0: {
                this.sortedEntries.sort((a, b) -> Double.compare(b.getTotalPrice(), a.getTotalPrice()));
                break;
            }
            case 1: {
                this.sortedEntries.sort(Comparator.comparingDouble(SellHistoryEntry::getTotalPrice));
                break;
            }
            case 2: {
                this.sortedEntries.sort(Comparator.comparing(a -> a.getDisplayName().toLowerCase()));
                break;
            }
            case 3: {
                this.sortedEntries.sort(Comparator.comparing((SellHistoryEntry a) -> a.getDisplayName().toLowerCase()).reversed());
            }
        }
    }

    private void createGUI() {
        String title = ColorUtils.color(this.guiTitle);
        this.inventory = Bukkit.createInventory((InventoryHolder)this, (int)(this.guiRows * 9), (String)title);
        this.updateGUI();
    }

    private void updateHistoryItems() {
        this.slotToMaterialMap.clear();
        if (this.sortedEntries == null || this.sortedEntries.isEmpty()) {
            return;
        }
        int perPage = Math.max(1, this.historyItemSlots.size());
        int start = this.currentPage * perPage;
        int end = Math.min(start + perPage, this.sortedEntries.size());
        for (int i = start; i < end; ++i) {
            int idx = i - start;
            int slot = this.historyItemSlots.get(idx);
            SellHistoryEntry entry = this.sortedEntries.get(i);
            ItemStack item = this.createHistoryItem(entry);
            this.inventory.setItem(slot, item);
            this.slotToMaterialMap.put(slot, entry.getMaterial());
        }
    }

    private ItemStack createHistoryItem(SellHistoryEntry entry) {
        ItemStack item = entry.getItemStack().clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String displayName = this.historyItemDisplayName.replace("%item_name%", "&f" + entry.getDisplayName());
            meta.setDisplayName(ColorUtils.color(displayName));
            ArrayList<String> configLore = new ArrayList<String>();
            for (String line : this.historyItemLore) {
                String processed = line.replace("%item_lore%", meta.hasLore() ? String.join((CharSequence)"\n", meta.getLore()) : "").replace("%total_price%", this.currencyFormatter.format(entry.getTotalPrice())).replace("%total_amount%", String.valueOf(entry.getTotalAmount()));
                configLore.add(processed);
            }
            ArrayList<String> finalLore = new ArrayList<String>();
            for (String line : configLore) {
                String[] lines;
                for (String l : lines = line.split("\n")) {
                    if (l.isEmpty()) continue;
                    finalLore.add(ColorUtils.color(l));
                }
            }
            meta.setLore(finalLore);
            item.setItemMeta(meta);
        }
        return item;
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

    private String formatPotionName(Material material) {
        if (material == Material.POTION) {
            return "Potion";
        }
        if (material == Material.SPLASH_POTION) {
            return "Splash Potion";
        }
        if (material == Material.LINGERING_POTION) {
            return "Lingering Potion";
        }
        return "Potion";
    }

    private String getPlayerName() {
        if (!this.isOffline && this.targetPlayer != null) {
            return this.targetPlayer.getName();
        }
        return this.offlinePlayerName != null ? this.offlinePlayerName : "Unknown";
    }

    private double getTotalSold() {
        if (!this.isOffline && this.targetPlayer != null) {
            return this.playerDataManager.getTotalSold(this.targetPlayer);
        }
        if (this.offlineStats != null && this.offlineStats.containsKey("totalSold")) {
            return (Double)this.offlineStats.get("totalSold");
        }
        return 0.0;
    }

    private int getTotalItemsSold() {
        if (!this.isOffline && this.targetPlayer != null) {
            return this.playerDataManager.getTotalSoldItems(this.targetPlayer);
        }
        if (this.offlineStats != null && this.offlineStats.containsKey("totalItems")) {
            return (Integer)this.offlineStats.get("totalItems");
        }
        return 0;
    }

    private ItemStack createNavigationItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String playerName = this.getPlayerName();
            String processedName = name.replace("%player%", playerName);
            meta.setDisplayName(ColorUtils.color(processedName));
            if (material == Material.PLAYER_HEAD && meta instanceof SkullMeta && !this.isOffline && this.targetPlayer != null) {
                SkullMeta skullMeta = (SkullMeta)meta;
                skullMeta.setOwningPlayer((OfflinePlayer)this.targetPlayer);
            }
            ArrayList<String> translatedLore = new ArrayList<String>();
            if (lore != null) {
                for (String line : lore) {
                    String processed = line.replace("%donutsell_total_items%", String.valueOf(this.getTotalItemsSold())).replace("%donutsell_formatted_total%", this.currencyFormatter.format(this.getTotalSold())).replace("%player%", playerName);
                    translatedLore.add(ColorUtils.color(processed));
                }
            }
            meta.setLore(translatedLore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void addNavigationButtons() {
        this.inventory.setItem(this.previousPageSlot, this.createNavigationItem(this.previousPageMaterial, this.previousPageName, this.previousPageLore));
        this.inventory.setItem(this.nextPageSlot, this.createNavigationItem(this.nextPageMaterial, this.nextPageName, this.nextPageLore));
        this.inventory.setItem(this.statisticsSlot, this.createNavigationItem(this.statisticsMaterial, this.statisticsName, this.statisticsLore));
        this.inventory.setItem(this.refreshButtonSlot, this.createNavigationItem(this.refreshButtonMaterial, this.refreshButtonName, this.refreshButtonLore));
        this.inventory.setItem(this.sortButtonSlot, this.createNavigationItem(this.sortButtonMaterial, this.sortButtonName, this.createActiveSortLore()));
    }

    private List<String> createActiveSortLore() {
        ArrayList<String> out = new ArrayList<String>();
        for (int i = 0; i < this.sortButtonLoreInactive.size(); ++i) {
            String base = this.sortButtonLoreInactive.get(i);
            String active = this.sortButtonLoreActive.size() > i ? this.sortButtonLoreActive.get(i) : base;
            String chosen = base;
            String lower = base.toLowerCase();
            if ((lower.contains("highest") || lower.contains("\u029c\u026a\u0262\u029c\u1d07s\u1d1b")) && this.currentSort == SortType.PRICE_HIGHEST) {
                chosen = active;
            } else if ((lower.contains("lowest") || lower.contains("\u029f\u1d0f\u1d21\u1d07s\u1d1b")) && this.currentSort == SortType.PRICE_LOWEST) {
                chosen = active;
            } else if ((lower.contains("a-z") || lower.contains("\u1d00-\u1d22")) && this.currentSort == SortType.NAME_A_Z) {
                chosen = active;
            } else if ((lower.contains("z-a") || lower.contains("\u1d22-\u1d00")) && this.currentSort == SortType.NAME_Z_A) {
                chosen = active;
            }
            out.add(ColorUtils.color(chosen));
        }
        return out;
    }

    public void updateGUI() {
        if (this.inventory == null) {
            this.createGUI();
        }
        this.inventory.clear();
        this.updateHistoryItems();
        this.addNavigationButtons();
    }

    public void refreshHistory() {
        if (!this.isOffline && this.targetPlayer != null) {
            this.loadHistoryEntries();
        } else {
            this.loadOfflineHistoryEntries();
        }
        this.sortEntries();
        this.currentPage = 0;
        this.updateGUI();
        if (this.viewerPlayer != null) {
            this.viewerPlayer.playSound(this.viewerPlayer.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
        }
    }

    public void nextPage() {
        int perPage;
        int pages = (int)Math.ceil((double)(this.sortedEntries != null ? this.sortedEntries.size() : 0) / (double)(perPage = Math.max(1, this.historyItemSlots.size())));
        if (this.currentPage < pages - 1) {
            ++this.currentPage;
            this.updateGUI();
            if (this.viewerPlayer != null) {
                this.viewerPlayer.playSound(this.viewerPlayer.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
            }
        }
    }

    public void previousPage() {
        if (this.currentPage > 0) {
            --this.currentPage;
            this.updateGUI();
            if (this.viewerPlayer != null) {
                this.viewerPlayer.playSound(this.viewerPlayer.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
            }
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
        this.sortEntries();
        this.updateGUI();
        if (this.viewerPlayer != null) {
            this.viewerPlayer.playSound(this.viewerPlayer.getLocation(), this.sellManager.getClickSound(), 1.0f, 1.0f);
        }
    }

    public boolean isPreviousPageSlot(int slot) {
        return slot == this.previousPageSlot;
    }

    public boolean isNextPageSlot(int slot) {
        return slot == this.nextPageSlot;
    }

    public boolean isStatisticsSlot(int slot) {
        return slot == this.statisticsSlot;
    }

    public boolean isRefreshButtonSlot(int slot) {
        return slot == this.refreshButtonSlot;
    }

    public boolean isSortButtonSlot(int slot) {
        return slot == this.sortButtonSlot;
    }

    public boolean isNavigationSlot(int slot) {
        return slot == this.previousPageSlot || slot == this.nextPageSlot || slot == this.statisticsSlot || slot == this.refreshButtonSlot || slot == this.sortButtonSlot;
    }

    public Material getMaterialInSlot(int slot) {
        return this.slotToMaterialMap.get(slot);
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

    private static class ConfigCache {
        static volatile ConfigCache instance;
        String guiTitle;
        int guiRows;
        List<Integer> historyItemSlots;
        String historyItemDisplayName;
        List<String> historyItemLore;
        int previousPageSlot;
        Material previousPageMaterial;
        String previousPageName;
        List<String> previousPageLore;
        int nextPageSlot;
        Material nextPageMaterial;
        String nextPageName;
        List<String> nextPageLore;
        int statisticsSlot;
        Material statisticsMaterial;
        String statisticsName;
        List<String> statisticsLore;
        int refreshButtonSlot;
        Material refreshButtonMaterial;
        String refreshButtonName;
        List<String> refreshButtonLore;
        int sortButtonSlot;
        Material sortButtonMaterial;
        String sortButtonName;
        List<String> sortButtonLoreInactive;
        List<String> sortButtonLoreActive;

        private ConfigCache() {
        }

        static ConfigCache load() {
            ConfigCache c = new ConfigCache();
            File configFile = new File("plugins/Core/Sell/gui/sellhistory.yml");
            try {
                YamlConfiguration cfg;
                if (!configFile.exists()) {
                    configFile.getParentFile().mkdirs();
                    cfg = new YamlConfiguration();
                    cfg.set("sellhistory.title", (Object)"&8\ua731\u1d07\u029f\u029f \u029c\u026a\ua731\u1d1b\u1d0f\u0280\u028f");
                    cfg.set("sellhistory.rows", (Object)6);
                    cfg.set("sellhistory.source-item.slots", (Object)"0-44");
                    cfg.set("sellhistory.source-item.displayname", (Object)"%item_name%");
                    cfg.set("sellhistory.source-item.lore", Arrays.asList("%item_lore%", "", "&fTotal price: &#04fc84%total_price%", "&fTotal amount: &#04fc84%total_amount%"));
                    cfg.set("sellhistory.navigation.previous-page-slot", (Object)45);
                    cfg.set("sellhistory.navigation.previous-page.material", (Object)"ARROW");
                    cfg.set("sellhistory.navigation.previous-page.displayname", (Object)"&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                    cfg.set("sellhistory.navigation.previous-page.lore", Arrays.asList("&fClick to go to the previous page"));
                    cfg.set("sellhistory.navigation.next-page-slot", (Object)53);
                    cfg.set("sellhistory.navigation.next-page.material", (Object)"ARROW");
                    cfg.set("sellhistory.navigation.next-page.displayname", (Object)"&#04fc84\u0274\u1d07x\u1d1b");
                    cfg.set("sellhistory.navigation.next-page.lore", Arrays.asList("&fClick to go to the next page"));
                    cfg.set("sellhistory.navigation.statistics.slot", (Object)48);
                    cfg.set("sellhistory.navigation.statistics.material", (Object)"PLAYER_HEAD");
                    cfg.set("sellhistory.navigation.statistics.displayname", (Object)"&#04fc84\ua731\u1d1b\u1d00\u1d1b\u026a\ua731\u1d1b\u026a\u1d04\ua731");
                    cfg.set("sellhistory.navigation.statistics.lore", Arrays.asList("&fTotal Items Sold: &#04fc84%donutsell_total_items%", "&fTotal Money Earned: &#04fc84%donutsell_formatted_total%"));
                    cfg.set("sellhistory.navigation.refresh.slot", (Object)49);
                    cfg.set("sellhistory.navigation.refresh.material", (Object)"ANVIL");
                    cfg.set("sellhistory.navigation.refresh.displayname", (Object)"&#04fc84\u0280\u1d07\ua730\u0280\u1d07\ua731\u029c");
                    cfg.set("sellhistory.navigation.refresh.lore", Arrays.asList("&fClick to refresh"));
                    cfg.set("sellhistory.navigation.sort-button.slot", (Object)50);
                    cfg.set("sellhistory.navigation.sort-button.material", (Object)"CAULDRON");
                    cfg.set("sellhistory.navigation.sort-button.displayname", (Object)"&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262");
                    cfg.set("sellhistory.navigation.sort-button.lore-inactive", Arrays.asList("&f\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&f\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
                    cfg.set("sellhistory.navigation.sort-button.lore-active", Arrays.asList("&#04fc84\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&#04fc84\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
                    cfg.save(configFile);
                }
                cfg = YamlConfiguration.loadConfiguration((File)configFile);
                c.guiTitle = cfg.getString("sellhistory.title", "&8\ua731\u1d07\u029f\u029f \u029c\u026a\ua731\u1d1b\u1d0f\u0280\u028f");
                c.guiRows = cfg.getInt("sellhistory.rows", 6);
                c.historyItemSlots = SellHistoryGUI.parseSlotRangeStatic(cfg.getString("sellhistory.source-item.slots", "0-44"));
                c.historyItemDisplayName = cfg.getString("sellhistory.source-item.displayname", "%item_name%");
                c.historyItemLore = cfg.getStringList("sellhistory.source-item.lore");
                c.previousPageSlot = cfg.getInt("sellhistory.navigation.previous-page-slot", 45);
                c.previousPageMaterial = Material.valueOf((String)cfg.getString("sellhistory.navigation.previous-page.material", "ARROW"));
                c.previousPageName = cfg.getString("sellhistory.navigation.previous-page.displayname", "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                c.previousPageLore = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.previous-page.lore"));
                c.nextPageSlot = cfg.getInt("sellhistory.navigation.next-page-slot", 53);
                c.nextPageMaterial = Material.valueOf((String)cfg.getString("sellhistory.navigation.next-page.material", "ARROW"));
                c.nextPageName = cfg.getString("sellhistory.navigation.next-page.displayname", "&#04fc84\u0274\u1d07x\u1d1b");
                c.nextPageLore = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.next-page.lore"));
                c.statisticsSlot = cfg.getInt("sellhistory.navigation.statistics.slot", 48);
                c.statisticsMaterial = Material.valueOf((String)cfg.getString("sellhistory.navigation.statistics.material", "PLAYER_HEAD"));
                c.statisticsName = cfg.getString("sellhistory.navigation.statistics.displayname", "&#04fc84\ua731\u1d1b\u1d00\u1d1b\u026a\ua731\u1d1b\u026a\u1d04\ua731");
                c.statisticsLore = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.statistics.lore"));
                c.refreshButtonSlot = cfg.getInt("sellhistory.navigation.refresh.slot", 49);
                c.refreshButtonMaterial = Material.valueOf((String)cfg.getString("sellhistory.navigation.refresh.material", "ANVIL"));
                c.refreshButtonName = cfg.getString("sellhistory.navigation.refresh.displayname", "&#04fc84\u0280\u1d07\ua730\u0280\u1d07\ua731\u029c");
                c.refreshButtonLore = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.refresh.lore"));
                c.sortButtonSlot = cfg.getInt("sellhistory.navigation.sort-button.slot", 50);
                c.sortButtonMaterial = Material.valueOf((String)cfg.getString("sellhistory.navigation.sort-button.material", "CAULDRON"));
                c.sortButtonName = cfg.getString("sellhistory.navigation.sort-button.displayname", "&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262");
                c.sortButtonLoreInactive = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.sort-button.lore-inactive"));
                c.sortButtonLoreActive = ConfigCache.translateList(cfg.getStringList("sellhistory.navigation.sort-button.lore-active"));
            }
            catch (Exception e) {
                c = ConfigCache.defaultCache();
            }
            return c;
        }

        private static ConfigCache defaultCache() {
            ConfigCache c = new ConfigCache();
            c.guiTitle = "&8\ua731\u1d07\u029f\u029f \u029c\u026a\ua731\u1d1b\u1d0f\u0280\u028f";
            c.guiRows = 6;
            c.historyItemSlots = SellHistoryGUI.parseSlotRangeStatic("0-44");
            c.historyItemDisplayName = "%item_name%";
            c.historyItemLore = Arrays.asList("%item_lore%", "", "&fTotal price: &#04fc84%total_price%", "&fTotal amount: &#04fc84%total_amount%");
            c.previousPageSlot = 45;
            c.previousPageMaterial = Material.ARROW;
            c.previousPageName = "&#04fc84\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731";
            c.previousPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the previous page"));
            c.nextPageSlot = 53;
            c.nextPageMaterial = Material.ARROW;
            c.nextPageName = "&#04fc84\u0274\u1d07x\u1d1b";
            c.nextPageLore = ConfigCache.translateList(Arrays.asList("&fClick to go to the next page"));
            c.statisticsSlot = 48;
            c.statisticsMaterial = Material.PLAYER_HEAD;
            c.statisticsName = "&#04fc84\ua731\u1d1b\u1d00\u1d1b\u026a\ua731\u1d1b\u026a\u1d04\ua731";
            c.statisticsLore = ConfigCache.translateList(Arrays.asList("&fTotal Items Sold: &#04fc84%donutsell_total_items%", "&fTotal Money Earned: &#04fc84%donutsell_formatted_total%"));
            c.refreshButtonSlot = 49;
            c.refreshButtonMaterial = Material.ANVIL;
            c.refreshButtonName = "&#04fc84\u0280\u1d07\ua730\u0280\u1d07\ua731\u029c";
            c.refreshButtonLore = ConfigCache.translateList(Arrays.asList("&fClick to refresh"));
            c.sortButtonSlot = 50;
            c.sortButtonMaterial = Material.CAULDRON;
            c.sortButtonName = "&#04fc84\ua731\u1d0f\u0280\u1d1b\u026a\u0274\u0262";
            c.sortButtonLoreInactive = ConfigCache.translateList(Arrays.asList("&f\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&f\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&f\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
            c.sortButtonLoreActive = ConfigCache.translateList(Arrays.asList("&#04fc84\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029c\u026a\u0262\u029c\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u2022 \u1d18\u0280\u026a\u1d04\u1d07: \u029f\u1d0f\u1d21\u1d07s\u1d1b \u0493\u026a\u0280s\u1d1b", "&#04fc84\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d00-\u1d22", "&#04fc84\u2022 \u0274\u1d00\u1d0d\u1d07: \u1d22-\u1d00"));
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

    private static class CombinedItemData {
        Material material;
        ItemStack itemStack;
        String displayName;
        long lastTimestamp;
        String lastFormattedDate;
        int totalAmount;
        double totalPrice;

        CombinedItemData(Material material, ItemStack itemStack, String displayName, long lastTimestamp, String lastFormattedDate, int totalAmount, double totalPrice) {
            this.material = material;
            this.itemStack = itemStack;
            this.displayName = displayName;
            this.lastTimestamp = lastTimestamp;
            this.lastFormattedDate = lastFormattedDate;
            this.totalAmount = totalAmount;
            this.totalPrice = totalPrice;
        }
    }

    private static class SellHistoryEntry {
        final Material material;
        final ItemStack itemStack;
        final String displayName;
        final long timestamp;
        final String formattedDate;
        final int totalAmount;
        final double totalPrice;

        SellHistoryEntry(Material material, ItemStack itemStack, String displayName, long timestamp, String formattedDate, int totalAmount, double totalPrice) {
            this.material = material;
            this.itemStack = itemStack;
            this.displayName = displayName;
            this.timestamp = timestamp;
            this.formattedDate = formattedDate;
            this.totalAmount = totalAmount;
            this.totalPrice = totalPrice;
        }

        Material getMaterial() {
            return this.material;
        }

        ItemStack getItemStack() {
            return this.itemStack;
        }

        String getDisplayName() {
            return this.displayName;
        }

        long getTimestamp() {
            return this.timestamp;
        }

        String getFormattedDate() {
            return this.formattedDate;
        }

        int getTotalAmount() {
            return this.totalAmount;
        }

        double getTotalPrice() {
            return this.totalPrice;
        }
    }
}

