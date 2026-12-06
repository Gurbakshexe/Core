package exe.gurbaksh.order.manager;

import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.order.manager.DataManager;
import exe.gurbaksh.order.manager.OrderItem;
import exe.gurbaksh.order.manager.TimeChecker;
import exe.gurbaksh.order.Order;
import java.io.File;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class OrderManager {
    private final Order plugin;
    private final DataManager dataManager;
    private final Map<UUID, OrderItem> orderItemsMap;
    private final Map<String, List<UUID>> ordersByItemId;
    private Economy economy = null;
    private boolean vaultEnabled = false;
    private String currencyFormat = "#,##0.##";
    private boolean abbreviationsEnabled = true;
    private List<String> abbreviationFormats = Arrays.asList("k", "m", "b", "t");
    private int minPricePerItem = 1;
    private int maxPricePerItem = -1;
    private int minItemPerOrder = 1;
    private int maxItemPerOrder = -1;
    private boolean deliveringCheckIgnoreLore = false;
    private boolean announceOrders = true;
    private String announceMessage = "&#00fc88Orders &7\u00bb &a%owner% &7 has created an order for &6%requested-amount% %requested-material%&7 at &#00fc88%price%&7 each!";
    private TimeChecker timeChecker;
    private FileConfiguration orderViewConfig;
    private FileConfiguration yourOrdersConfig;
    private FileConfiguration newOrderConfig;
    private File orderViewFile;
    private File yourOrdersFile;
    private File newOrderFile;

    public OrderManager(Order plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.orderItemsMap = new ConcurrentHashMap<UUID, OrderItem>();
        this.ordersByItemId = new HashMap<String, List<UUID>>();
        this.loadConfig();
        this.loadEconomy();
        this.loadGUIConfigs();
        this.loadOrdersFromDatabase();
        this.timeChecker = new TimeChecker(plugin, this);
        this.timeChecker.start();
    }

    public int getMaxOrdersForPlayer(Player player) {
        int maxOrders = 1;
        for (int i = 44; i >= 1; --i) {
            if (!player.hasPermission("order.limit." + i)) continue;
            maxOrders = i;
            break;
        }
        return maxOrders;
    }

    public boolean canCreateNewOrder(Player player) {
        int maxOrders;
        List<OrderItem> playerOrders = this.getOrderItemsByPlayer(player.getUniqueId());
        long activeOrders = playerOrders.stream().filter(order -> order.isActive() && !order.isExpired()).count();
        return activeOrders < (long)(maxOrders = this.getMaxOrdersForPlayer(player));
    }

    private void loadOrdersFromDatabase() {
        this.orderItemsMap.clear();
        this.ordersByItemId.clear();
        List<OrderItem> loadedOrders = this.dataManager.loadAllOrders();
        for (OrderItem order : loadedOrders) {
            UUID orderUuid = order.getOrderUuid();
            if (orderUuid == null) continue;
            this.orderItemsMap.put(orderUuid, order);
            String itemId = order.getItemId();
            this.ordersByItemId.computeIfAbsent(itemId, k -> new ArrayList()).add(orderUuid);
        }
    }

    private void loadConfig() {
        ConfigurationSection abbrevSection;
        FileConfiguration config = this.plugin.getConfig();
        this.currencyFormat = config.getString("economy.currency-format", "#,##0.##");
        this.minPricePerItem = config.getInt("minimum-price-per-item", 1);
        this.maxPricePerItem = config.getInt("maximum-price-per-item", -1);
        this.minItemPerOrder = config.getInt("minimum-item-per-order", 1);
        this.maxItemPerOrder = config.getInt("maximum-item-per-order", -1);
        this.deliveringCheckIgnoreLore = config.getBoolean("delivering-check-ignore-lore", false);
        this.announceOrders = config.getBoolean("announce-orders", true);
        this.announceMessage = config.getString("announce-message", "&#00fc88Orders &7\u00bb &a%owner% &7 has created an order for &6%requested-amount% %requested-material%&7 at &#00fc88%price%&7 each!");
        if (config.contains("economy.abbreviations") && (abbrevSection = config.getConfigurationSection("economy.abbreviations")) != null) {
            this.abbreviationsEnabled = abbrevSection.getBoolean("enabled", true);
            this.abbreviationFormats = abbrevSection.getStringList("formats");
            if (this.abbreviationFormats.isEmpty()) {
                this.abbreviationFormats = Arrays.asList("k", "m", "b", "t");
            }
        }
    }

    private void loadEconomy() {
        if (CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "Vault") == null) {
            this.vaultEnabled = false;
            this.plugin.getLogger().info("Vault not found, economy features will be disabled.");
            return;
        }
        RegisteredServiceProvider rsp = this.plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            this.vaultEnabled = false;
            return;
        }
        this.economy = (Economy)rsp.getProvider();
        this.vaultEnabled = true;
    }

    private void loadGUIConfigs() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.orderViewFile = new File(guiFolder, "order-view.yml");
        if (!this.orderViewFile.exists()) {
            this.plugin.saveResource("gui/order-view.yml", false);
        }
        this.orderViewConfig = YamlConfiguration.loadConfiguration((File)this.orderViewFile);
        this.yourOrdersFile = new File(guiFolder, "your-orders.yml");
        if (!this.yourOrdersFile.exists()) {
            this.plugin.saveResource("gui/your-orders.yml", false);
        }
        this.yourOrdersConfig = YamlConfiguration.loadConfiguration((File)this.yourOrdersFile);
        this.newOrderFile = new File(guiFolder, "new-order.yml");
        if (!this.newOrderFile.exists()) {
            this.plugin.saveResource("gui/new-order.yml", false);
        }
        this.newOrderConfig = YamlConfiguration.loadConfiguration((File)this.newOrderFile);
    }

    public boolean hasEconomy() {
        return this.vaultEnabled && this.economy != null;
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public String formatCurrency(double amount) {
        try {
            String formatted;
            if (this.abbreviationsEnabled && Math.abs(amount) >= 1000.0 && (formatted = this.formatWithAbbreviations(amount)) != null) {
                return formatted;
            }
            DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMANY);
            symbols.setDecimalSeparator(',');
            symbols.setGroupingSeparator('.');
            DecimalFormat formatter = new DecimalFormat(this.currencyFormat, symbols);
            return NumberFormatting.format(formatter, amount);
        }
        catch (Exception e) {
            return String.valueOf(amount);
        }
    }

    private String formatWithAbbreviations(double amount) {
        boolean negative = amount < 0.0;
        double absAmount = Math.abs(amount);
        String[] suffixes = this.abbreviationFormats.toArray(new String[0]);
        double[] values = new double[]{1000.0, 1000000.0, 1.0E9, 1.0E12};
        for (int i = 0; i < Math.min(suffixes.length, 4); ++i) {
            if (!(absAmount < values[i] * 1000.0) && i != suffixes.length - 1) continue;
            double formatted = absAmount / values[i];
            return NumberFormatting.stringFormat("%.2f%s", new Object[]{negative ? -formatted : formatted, suffixes[i]});
        }
        return null;
    }

    public int getMinPricePerItem() {
        return this.minPricePerItem;
    }

    public int getMaxPricePerItem() {
        return this.maxPricePerItem;
    }

    public int getMinItemPerOrder() {
        return this.minItemPerOrder;
    }

    public int getMaxItemPerOrder() {
        return this.maxItemPerOrder;
    }

    public boolean isDeliveringCheckIgnoreLore() {
        return this.deliveringCheckIgnoreLore;
    }

    public boolean isAnnounceOrders() {
        return this.announceOrders;
    }

    public String getAnnounceMessage() {
        return this.announceMessage;
    }

    public boolean isPriceValid(double price) {
        if (price < (double)this.minPricePerItem) {
            return false;
        }
        return this.maxPricePerItem == -1 || !(price > (double)this.maxPricePerItem);
    }

    public boolean isAmountValid(int amount) {
        if (amount < this.minItemPerOrder) {
            return false;
        }
        return this.maxItemPerOrder == -1 || amount <= this.maxItemPerOrder;
    }

    public List<OrderItem> getOrderItems() {
        return new ArrayList<OrderItem>(this.orderItemsMap.values());
    }

    public void addOrderItem(OrderItem item) {
        this.dataManager.saveOrder(item);
        UUID orderUuid = item.getOrderUuid();
        if (orderUuid == null) {
            return;
        }
        this.orderItemsMap.put(orderUuid, item);
        this.ordersByItemId.computeIfAbsent(item.getItemId(), k -> new ArrayList()).add(orderUuid);
    }

    public void updateOrderItem(OrderItem item) {
        UUID orderUuid = item.getOrderUuid();
        if (orderUuid == null || !this.orderItemsMap.containsKey(orderUuid)) {
            return;
        }
        this.dataManager.updateOrder(item);
        this.orderItemsMap.put(orderUuid, item);
    }

    public boolean removeOrderItem(UUID orderUuid) {
        if (!this.orderItemsMap.containsKey(orderUuid)) {
            return false;
        }
        OrderItem item = this.orderItemsMap.get(orderUuid);
        String itemId = item.getItemId();
        this.dataManager.deleteOrderByUuid(orderUuid);
        this.orderItemsMap.remove(orderUuid);
        List<UUID> idsForItem = this.ordersByItemId.get(itemId);
        if (idsForItem != null) {
            idsForItem.remove(orderUuid);
            if (idsForItem.isEmpty()) {
                this.ordersByItemId.remove(itemId);
            }
        }
        return true;
    }

    public OrderItem getOrderItemByUuid(UUID orderUuid) {
        return this.orderItemsMap.get(orderUuid);
    }

    public List<OrderItem> getOrderItemsByItemId(String itemId) {
        List<UUID> uuids = this.ordersByItemId.get(itemId);
        if (uuids == null || uuids.isEmpty()) {
            return new ArrayList<OrderItem>();
        }
        ArrayList<OrderItem> result = new ArrayList<OrderItem>();
        for (UUID uuid : uuids) {
            OrderItem item = this.orderItemsMap.get(uuid);
            if (item == null) continue;
            result.add(item);
        }
        return result;
    }

    public OrderItem getLatestOrderByItemId(String itemId) {
        List<UUID> uuids = this.ordersByItemId.get(itemId);
        if (uuids == null || uuids.isEmpty()) {
            return null;
        }
        OrderItem latest = null;
        for (UUID uuid : uuids) {
            OrderItem item = this.orderItemsMap.get(uuid);
            if (item == null || latest != null && !item.getCreationDate().after(latest.getCreationDate())) continue;
            latest = item;
        }
        return latest;
    }

    public List<OrderItem> getOrderItemsByPlayer(UUID playerId) {
        ArrayList<OrderItem> playerItems = new ArrayList<OrderItem>();
        for (OrderItem item : this.orderItemsMap.values()) {
            if (item.getCreator() == null || !item.getCreator().equals(playerId) || !item.isActive() || item.isExpired() || item.getRemainingAmount() <= 0 && item.getAvailableToCollect() <= 0) continue;
            playerItems.add(item);
        }
        playerItems.sort((a, b) -> b.getCreationDate().compareTo(a.getCreationDate()));
        return playerItems;
    }

    public String getOrderViewTitle(int page) {
        String title = this.orderViewConfig.getString("order-items.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s (Page %page%)");
        return title.replace("%page%", String.valueOf(page));
    }

    public String getYourOrdersTitle() {
        return this.yourOrdersConfig.getString("your-orders.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Your Orders");
    }

    public String getNewOrderTitle() {
        return this.newOrderConfig.getString("order-news.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> New Order");
    }

    public int getOrderViewRows() {
        return this.orderViewConfig.getInt("order-items.rows", 6);
    }

    public int getYourOrdersRows() {
        return this.yourOrdersConfig.getInt("your-orders.rows", 3);
    }

    public int getNewOrderRows() {
        return this.newOrderConfig.getInt("order-news.rows", 3);
    }

    public Map<String, Object> getOrderViewItems() {
        Map<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.orderViewConfig.getConfigurationSection("order-items.items");
        if (itemsSection != null) {
            ConfigurationSection searchSection;
            ConfigurationSection filterSection;
            ConfigurationSection sortSection;
            ConfigurationSection yourOrdersSection;
            ConfigurationSection refreshSection;
            ConfigurationSection nextSection;
            ConfigurationSection prevSection;
            items.put("previous-page-slot", itemsSection.getInt("previous-page-slot", 45));
            items.put("next-page-slot", itemsSection.getInt("next-page-slot", 53));
            if (itemsSection.contains("previous-page") && (prevSection = itemsSection.getConfigurationSection("previous-page")) != null) {
                HashMap<String, Object> prevPage = new HashMap<String, Object>();
                prevPage.put("material", prevSection.getString("material", "ARROW"));
                prevPage.put("displayname", prevSection.getString("displayname", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731"));
                prevPage.put("lore", prevSection.getStringList("lore"));
                items.put("previous-page", prevPage);
            }
            if (itemsSection.contains("next-page") && (nextSection = itemsSection.getConfigurationSection("next-page")) != null) {
                HashMap<String, Object> nextPage = new HashMap<String, Object>();
                nextPage.put("material", nextSection.getString("material", "ARROW"));
                nextPage.put("displayname", nextSection.getString("displayname", "&#00fc88\u0274\u1d07x\u1d1b"));
                nextPage.put("lore", nextSection.getStringList("lore"));
                items.put("next-page", nextPage);
            }
            if (itemsSection.contains("refresh") && (refreshSection = itemsSection.getConfigurationSection("refresh")) != null) {
                HashMap<String, Object> refresh = new HashMap<String, Object>();
                refresh.put("material", refreshSection.getString("material", "PAPER"));
                refresh.put("slot", refreshSection.getInt("slot", 49));
                refresh.put("name", refreshSection.getString("name", "&#00fc88\u1d0f\u0280\u1d05\u1d07\u0280s"));
                refresh.put("lore", refreshSection.getStringList("lore"));
                items.put("refresh", refresh);
            }
            if (itemsSection.contains("your-orders") && (yourOrdersSection = itemsSection.getConfigurationSection("your-orders")) != null) {
                HashMap<String, Object> yourOrders = new HashMap<String, Object>();
                yourOrders.put("material", yourOrdersSection.getString("material", "CHEST"));
                yourOrders.put("slot", yourOrdersSection.getInt("slot", 51));
                yourOrders.put("name", yourOrdersSection.getString("name", "&#00fc88\u028f\u1d0f\u1d1c\u0280 \u1d0f\u0280\u1d05\u1d07\u0280s"));
                yourOrders.put("lore", yourOrdersSection.getStringList("lore"));
                items.put("your-orders", yourOrders);
            }
            if (itemsSection.contains("sort") && (sortSection = itemsSection.getConfigurationSection("sort")) != null) {
                HashMap<String, Object> sort = new HashMap<String, Object>();
                sort.put("material", sortSection.getString("material", "CAULDRON"));
                sort.put("slot", sortSection.getInt("slot", 47));
                sort.put("name", sortSection.getString("name", "&#00fc88\ua731\u1d0f\u0280\u1d1b"));
                sort.put("active_prefix", sortSection.getString("active_prefix", "&#00fc88\u25cf "));
                sort.put("inactive_prefix", sortSection.getString("inactive_prefix", "&f\u25cf "));
                sort.put("keys", sortSection.getStringList("keys"));
                sort.put("options", sortSection.getStringList("options"));
                items.put("sort", sort);
            }
            if (itemsSection.contains("filter") && (filterSection = itemsSection.getConfigurationSection("filter")) != null) {
                HashMap<String, Object> filter = new HashMap<String, Object>();
                filter.put("material", filterSection.getString("material", "HOPPER"));
                filter.put("slot", filterSection.getInt("slot", 48));
                filter.put("name", filterSection.getString("name", "&#00fc88\ua730\u026a\u029f\u1d1b\u1d07\u0280"));
                filter.put("active_prefix", filterSection.getString("active_prefix", "&#00fc88\u25cf "));
                filter.put("inactive_prefix", filterSection.getString("inactive_prefix", "&f\u25cf "));
                filter.put("keys", filterSection.getStringList("keys"));
                filter.put("options", filterSection.getStringList("options"));
                items.put("filter", filter);
            }
            if (itemsSection.contains("search") && (searchSection = itemsSection.getConfigurationSection("search")) != null) {
                HashMap<String, Object> search = new HashMap<String, Object>();
                search.put("material", searchSection.getString("material", "OAK_SIGN"));
                search.put("slot", searchSection.getInt("slot", 50));
                search.put("name", searchSection.getString("name", "&#00fc88s\u1d07\u1d00\u0280\u1d04\u029c"));
                search.put("lore", searchSection.getStringList("lore"));
                items.put("search", search);
            }
        } else {
            items = this.getDefaultOrderViewItems();
        }
        return items.isEmpty() ? this.getDefaultOrderViewItems() : items;
    }

    public Map<String, Object> getSourceItemConfig() {
        ConfigurationSection sourceItemSection;
        HashMap<String, Object> sourceItem = new HashMap<String, Object>();
        FileConfiguration config = this.plugin.getConfig();
        if (config.contains("source-item") && (sourceItemSection = config.getConfigurationSection("source-item")) != null) {
            sourceItem.put("material", sourceItemSection.getString("material", "%material_selected_item%"));
            sourceItem.put("name", sourceItemSection.getString("name", "&#00fc88%owner%''s Order"));
            if (sourceItemSection.contains("lore")) {
                sourceItem.put("lore", sourceItemSection.getStringList("lore"));
            }
            return sourceItem;
        }
        return this.getDefaultSourceItem();
    }

    public Map<String, Object> getYourOrdersItems() {
        ConfigurationSection newOrderSection;
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.yourOrdersConfig.getConfigurationSection("items");
        if (itemsSection != null && itemsSection.contains("new-order") && (newOrderSection = itemsSection.getConfigurationSection("new-order")) != null) {
            HashMap<String, Object> newOrder = new HashMap<String, Object>();
            newOrder.put("material", newOrderSection.getString("material", "MAP"));
            newOrder.put("slot", newOrderSection.getInt("slot", 0));
            newOrder.put("name", newOrderSection.getString("name", "&#00fc88\u0274\u1d07\u1d21 \u1d0f\u0280\u1d05\u1d07\u0280"));
            newOrder.put("lore", newOrderSection.getStringList("lore"));
            items.put("new-order", newOrder);
            return items;
        }
        return this.getDefaultYourOrdersItems();
    }

    public Map<String, Object> getNewOrderItems() {
        HashMap items = new HashMap();
        ConfigurationSection itemsSection = this.newOrderConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection;
                if (!itemsSection.isConfigurationSection(key) || (itemSection = itemsSection.getConfigurationSection(key)) == null) continue;
                HashMap<String, Object> itemData = new HashMap<String, Object>();
                itemData.put("material", itemSection.getString("material"));
                itemData.put("slot", itemSection.getInt("slot"));
                if (itemSection.contains("name")) {
                    itemData.put("name", itemSection.getString("name"));
                } else if (itemSection.contains("displayname")) {
                    itemData.put("name", itemSection.getString("displayname"));
                }
                if (itemSection.contains("lore")) {
                    itemData.put("lore", itemSection.getStringList("lore"));
                }
                items.put(key, itemData);
            }
        }
        return items.isEmpty() ? this.getDefaultNewOrderItems() : items;
    }

    private Map<String, Object> getDefaultOrderViewItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        HashMap<String, Object> prevPage = new HashMap<String, Object>();
        prevPage.put("material", "ARROW");
        prevPage.put("displayname", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
        prevPage.put("lore", Arrays.asList("&fClick to go to the previous page"));
        HashMap<String, Object> nextPage = new HashMap<String, Object>();
        nextPage.put("material", "ARROW");
        nextPage.put("displayname", "&#00fc88\u0274\u1d07x\u1d1b");
        nextPage.put("lore", Arrays.asList("&fClick to go to the next page"));
        HashMap<String, Object> refresh = new HashMap<String, Object>();
        refresh.put("material", "PAPER");
        refresh.put("slot", 49);
        refresh.put("name", "&#00fc88\u1d0f\u0280\u1d05\u1d07\u0280s");
        refresh.put("lore", Arrays.asList("&fClick to refresh"));
        HashMap<String, Object> yourOrders = new HashMap<String, Object>();
        yourOrders.put("material", "CHEST");
        yourOrders.put("slot", 51);
        yourOrders.put("name", "&#00fc88\u028f\u1d0f\u1d1c\u0280 \u1d0f\u0280\u1d05\u1d07\u0280s");
        yourOrders.put("lore", Arrays.asList("&fClick to view your orders"));
        items.put("previous-page-slot", 45);
        items.put("previous-page", prevPage);
        items.put("next-page-slot", 53);
        items.put("next-page", nextPage);
        items.put("refresh", refresh);
        items.put("your-orders", yourOrders);
        return items;
    }

    private Map<String, Object> getDefaultSourceItem() {
        HashMap<String, Object> sourceItem = new HashMap<String, Object>();
        sourceItem.put("material", "%material_selected_item%");
        sourceItem.put("name", "&#00fc88%owner%''s Order");
        sourceItem.put("lore", Arrays.asList("&#00fc88%requested-amount% &f%requested-material%", "&#00fc88%price% &feach", "", "&#80802a%delivered-amount%/&#008f4d%required-amount% &7Delivered", "&#80802a%paid-amount%/&#008f4d%total-paid-amount% &7Paid", "", "&fClick to deliver &#00fc88%owner% &f%requested-material%", "&8%expire-time% Until Order expires"));
        return sourceItem;
    }

    private Map<String, Object> getDefaultYourOrdersItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        HashMap<String, Object> newOrder = new HashMap<String, Object>();
        newOrder.put("material", "MAP");
        newOrder.put("slot", 0);
        newOrder.put("name", "&#00fc88\u0274\u1d07\u1d21 \u1d0f\u0280\u1d05\u1d07\u0280");
        newOrder.put("lore", Arrays.asList("&fClick to create a new order"));
        items.put("new-order", newOrder);
        return items;
    }

    private Map<String, Object> getDefaultNewOrderItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        HashMap<String, Object> cancel = new HashMap<String, Object>();
        cancel.put("material", "RED_STAINED_GLASS_PANE");
        cancel.put("slot", 10);
        cancel.put("name", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f");
        cancel.put("lore", Arrays.asList("&fClick to return"));
        HashMap<String, Object> confirm = new HashMap<String, Object>();
        confirm.put("material", "LIME_STAINED_GLASS_PANE");
        confirm.put("slot", 16);
        confirm.put("name", "&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
        confirm.put("lore", Arrays.asList("&fClick to confirm order", "&7(Total: %price%&7)"));
        HashMap<String, Object> item = new HashMap<String, Object>();
        item.put("material", "STONE");
        item.put("slot", 12);
        item.put("name", "&#04fc04\u026a\u1d1b\u1d07\u1d0d");
        item.put("lore", Arrays.asList("&7(%item%)"));
        HashMap<String, Object> amount = new HashMap<String, Object>();
        amount.put("material", "CHEST");
        amount.put("slot", 13);
        amount.put("name", "&#04fc04\u1d00\u1d0d\u1d0f\u1d1c\u0274\u1d1b");
        amount.put("lore", Arrays.asList("&fClick to type amount of items", "&7(%amount%)"));
        HashMap<String, Object> price = new HashMap<String, Object>();
        price.put("material", "EMERALD");
        price.put("slot", 14);
        price.put("name", "&#04fc04\u1d18\u0280\u026a\u1d04\u1d07");
        price.put("lore", Arrays.asList("&fClick to type the price per item", "&7(Total: %price%&7)"));
        items.put("cancel", cancel);
        items.put("confirm", confirm);
        items.put("item", item);
        items.put("amount", amount);
        items.put("price", price);
        return items;
    }

    public int getTotalOrderPages(int itemsPerPage) {
        return Math.max(1, (int)Math.ceil((double)this.orderItemsMap.size() / (double)itemsPerPage));
    }

    public List<OrderItem> getOrderItemsPage(int page, int itemsPerPage) {
        ArrayList<OrderItem> allItems = new ArrayList<OrderItem>(this.orderItemsMap.values());
        allItems.sort((a, b) -> b.getCreationDate().compareTo(a.getCreationDate()));
        int start = (page - 1) * itemsPerPage;
        int end = Math.min(start + itemsPerPage, allItems.size());
        return start >= allItems.size() || start < 0 ? new ArrayList<OrderItem>() : allItems.subList(start, end);
    }

    public void reloadConfigs() {
        this.plugin.reloadConfig();
        this.loadConfig();
        this.loadGUIConfigs();
        this.loadOrdersFromDatabase();
    }

    public void onDisable() {
        if (this.timeChecker != null) {
            this.timeChecker.stop();
        }
    }

    public int getDatabaseOrderCount() {
        return this.dataManager.getTotalOrderCount();
    }

    public double getDatabaseTotalValue() {
        return this.dataManager.getTotalOrderValue();
    }

    public List<OrderItem> getActiveOrders() {
        ArrayList<OrderItem> activeOrders = new ArrayList<OrderItem>();
        for (OrderItem item : this.orderItemsMap.values()) {
            if (!item.isActive() || item.isExpired() || item.getRemainingAmount() <= 0) continue;
            activeOrders.add(item);
        }
        activeOrders.sort((a, b) -> b.getCreationDate().compareTo(a.getCreationDate()));
        return activeOrders;
    }

    public int getExpireTimeSeconds() {
        return this.plugin.getConfig().getInt("expire-time-seconds", 604800);
    }

    public int getDeletionTimeSeconds() {
        return this.plugin.getConfig().getInt("deletion-time-seconds", 604800);
    }

    public void checkExpiredOrders() {
        ArrayList<OrderItem> toUpdate = new ArrayList<OrderItem>();
        ArrayList<OrderItem> toDelete = new ArrayList<OrderItem>();
        for (OrderItem order : this.orderItemsMap.values()) {
            if (!order.isActive() || !order.isExpired()) continue;
            if (order.shouldNotifyExpired()) {
                order.setExpiredNotified(true);
                this.notifyOrderExpired(order);
                toUpdate.add(order);
            }
            if (!order.shouldBeDeleted()) continue;
            toDelete.add(order);
        }
        for (OrderItem order : toUpdate) {
            this.updateOrderItem(order);
        }
        for (OrderItem order : toDelete) {
            this.removeOrderItem(order.getOrderUuid());
        }
    }

    private void notifyOrderExpired(OrderItem order) {
        Player creator;
        if (order.getCreator() == null || (creator = Bukkit.getPlayer((UUID)order.getCreator())) == null || creator.isOnline()) {
            // empty if block
        }
    }
}

