package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.GUI.OrderGUI;
import exe.gurbaksh.order.Manager.CollectItemsManager;
import exe.gurbaksh.order.Manager.MaterialsManager;
import exe.gurbaksh.order.Manager.OrderItem;
import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public class CollectItemsGUI
implements Listener {
    private final Order plugin;
    private final CollectItemsManager collectItemsManager;
    private final OrderManager orderManager;
    private final MaterialsManager materialsManager;
    private final OrderGUI orderGUI;
    private final Map<UUID, OrderItem> collectingOrders;
    private final Map<UUID, Integer> playerPages;
    private final Map<UUID, Inventory> openInventories;
    private final Set<UUID> processingClicks;
    private final int ITEMS_PER_PAGE = 45;
    private final Map<String, ItemStack> itemStackCache = new ConcurrentHashMap<String, ItemStack>();
    private final Map<String, Integer> maxStackSizeCache = new ConcurrentHashMap<String, Integer>();
    private final Map<String, String> formattedNameCache = new ConcurrentHashMap<String, String>();
    private static final int CACHE_SIZE = 200;

    public CollectItemsGUI(Order plugin, CollectItemsManager collectItemsManager, OrderManager orderManager, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.collectItemsManager = collectItemsManager;
        this.orderManager = orderManager;
        this.materialsManager = plugin.getMaterialsManager();
        this.orderGUI = orderGUI;
        this.collectingOrders = new HashMap<UUID, OrderItem>();
        this.playerPages = new HashMap<UUID, Integer>();
        this.openInventories = new HashMap<UUID, Inventory>();
        this.processingClicks = new HashSet<UUID>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openCollectItemsGUI(Player player, OrderItem order, int page) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (!player.getUniqueId().equals(order.getCreator())) {
            this.plugin.getLangManager().sendMessage(player, "cannot-deliver-own");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (order.getAvailableToCollect() <= 0) {
            this.plugin.getLangManager().sendMessage(player, "no-items");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        this.collectingOrders.put(player.getUniqueId(), order);
        this.playerPages.put(player.getUniqueId(), page);
        String title = ColorUtils.color(this.collectItemsManager.getCollectItemsTitle());
        int rows = this.collectItemsManager.getCollectItemsRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.openInventories.put(player.getUniqueId(), gui);
        this.updateCollectItems(gui, player, order, page);
        player.openInventory(gui);
    }

    private void updateCollectItems(Inventory gui, Player player, OrderItem order, int page) {
        Map<String, Object> items = this.collectItemsManager.getCollectItemsItems();
        this.updateNavigationItems(gui, items, page, order);
        this.updateLootItems(gui, order, page);
    }

    private void updateNavigationItems(Inventory gui, Map<String, Object> items, int page, OrderItem order) {
        Map dropConfig;
        int totalItems = order.getAvailableToCollect();
        int maxStackSize = this.getMaxStackSizeCached(order);
        int totalStacks = (int)Math.ceil((double)totalItems / (double)maxStackSize);
        int totalPages = (int)Math.ceil((double)totalStacks / 45.0);
        if (items.containsKey("previous-page")) {
            int prevSlot = this.getIntFromObject(items.get("previous-page-slot"), 45);
            Map prevConfig = (Map)items.get("previous-page");
            if (prevConfig != null) {
                ItemStack prevItem = this.createNavigationItem(prevConfig, "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                gui.setItem(prevSlot, prevItem);
            }
        }
        if (items.containsKey("next-page")) {
            int nextSlot = this.getIntFromObject(items.get("next-page-slot"), 53);
            Map nextConfig = (Map)items.get("next-page");
            if (nextConfig != null) {
                ItemStack nextItem = this.createNavigationItem(nextConfig, "&#00fc88\u0274\u1d07x\u1d1b");
                gui.setItem(nextSlot, nextItem);
            }
        }
        if (items.containsKey("drop-loot") && (dropConfig = (Map)items.get("drop-loot")) != null) {
            int dropSlot = this.getIntFromObject(dropConfig.get("slot"), 49);
            ItemStack dropItem = this.createNavigationItem(dropConfig, "&#00fc88\u1d05\u0280\u1d0f\u1d18 \u029f\u1d0f\u1d0f\u1d1b");
            gui.setItem(dropSlot, dropItem);
        }
    }

    private void updateLootItems(Inventory gui, OrderItem order, int page) {
        int totalItems = order.getAvailableToCollect();
        int maxStackSize = this.getMaxStackSizeCached(order);
        int totalStacks = (int)Math.ceil((double)totalItems / (double)maxStackSize);
        int stacksPerPage = 45;
        int startStackIndex = (page - 1) * stacksPerPage;
        int endStackIndex = Math.min(startStackIndex + stacksPerPage, totalStacks);
        for (int slot = 0; slot < stacksPerPage; ++slot) {
            ItemStack current = gui.getItem(slot);
            if (current == null || current.getType() == Material.AIR) continue;
            gui.setItem(slot, new ItemStack(Material.AIR));
        }
        for (int stackIndex = startStackIndex; stackIndex < endStackIndex; ++stackIndex) {
            int remainingItems;
            int guiSlot = stackIndex - startStackIndex;
            int itemsInThisStack = stackIndex == totalStacks - 1 ? ((remainingItems = totalItems % maxStackSize) == 0 ? maxStackSize : remainingItems) : maxStackSize;
            ItemStack itemStack = this.getCachedItemStack(order, itemsInThisStack);
            gui.setItem(guiSlot, itemStack);
        }
    }

    private int getMaxStackSizeCached(OrderItem order) {
        String cacheKey = order.getMaterial().name() + "_" + order.isSpecialItem() + "_" + order.getItemType();
        if (this.maxStackSizeCache.containsKey(cacheKey)) {
            return this.maxStackSizeCache.get(cacheKey);
        }
        int result = this.getMaxStackSize(order);
        if (this.maxStackSizeCache.size() > 200) {
            this.maxStackSizeCache.clear();
        }
        this.maxStackSizeCache.put(cacheKey, result);
        return result;
    }

    private ItemStack getCachedItemStack(OrderItem order, int amount) {
        String cacheKey = order.getMaterial().name() + "_" + order.isSpecialItem() + "_" + order.getItemType() + "_" + order.getSubType() + "_" + amount;
        if (this.itemStackCache.containsKey(cacheKey)) {
            ItemStack cached = this.itemStackCache.get(cacheKey).clone();
            cached.setAmount(amount);
            return cached;
        }
        ItemStack result = this.createItemStack(order, amount);
        if (this.itemStackCache.size() > 200) {
            this.itemStackCache.clear();
        }
        this.itemStackCache.put(cacheKey, result.clone());
        return result;
    }

    private String getCachedFormatMaterialName(String materialName) {
        if (this.formattedNameCache.containsKey(materialName)) {
            return this.formattedNameCache.get(materialName);
        }
        String result = this.formatMaterialName(materialName);
        if (this.formattedNameCache.size() > 200) {
            this.formattedNameCache.clear();
        }
        this.formattedNameCache.put(materialName, result);
        return result;
    }

    private int getMaxStackSize(OrderItem order) {
        String itemType;
        if (order.isSpecialItem() && (itemType = order.getItemType()) != null) {
            switch (itemType.toUpperCase()) {
                case "ENCHANTED_BOOK": 
                case "POTION": {
                    return 1;
                }
                case "TIPPED_ARROW": {
                    return 64;
                }
                case "NORMAL_ITEM": {
                    return order.getMaterial().getMaxStackSize();
                }
            }
            return 64;
        }
        return order.getMaterial().getMaxStackSize();
    }

    private ItemStack createItemStack(OrderItem order, int amount) {
        if (order.isSpecialItem()) {
            String itemType = order.getItemType();
            String subType = order.getSubType();
            if ("ENCHANTED_BOOK".equalsIgnoreCase(itemType)) {
                return this.createEnchantedBook(subType, amount);
            }
            if ("POTION".equalsIgnoreCase(itemType)) {
                return this.createPotion(subType, amount);
            }
            if ("TIPPED_ARROW".equalsIgnoreCase(itemType)) {
                return this.createTippedArrow(subType, amount);
            }
            if ("NORMAL_ITEM".equalsIgnoreCase(itemType)) {
                return new ItemStack(order.getMaterial(), amount);
            }
            return new ItemStack(order.getMaterial(), amount);
        }
        return new ItemStack(order.getMaterial(), amount);
    }

    private ItemStack createEnchantedBook(String subType, int amount) {
        String enchantName;
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK, amount);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta)book.getItemMeta();
        if (meta == null) {
            return book;
        }
        String[] parts = subType.split("_");
        int level = 1;
        if (parts.length >= 2) {
            try {
                level = Integer.parseInt(parts[parts.length - 1]);
                StringBuilder nameBuilder = new StringBuilder();
                for (int i = 0; i < parts.length - 1; ++i) {
                    if (i > 0) {
                        nameBuilder.append("_");
                    }
                    nameBuilder.append(parts[i]);
                }
                enchantName = nameBuilder.toString();
            }
            catch (NumberFormatException e) {
                enchantName = subType;
            }
        } else {
            enchantName = subType;
        }
        for (Enchantment enchant : Enchantment.values()) {
            String compareName;
            String keyName = enchant.getKey().getKey().toLowerCase();
            if (!keyName.equals(compareName = enchantName.toLowerCase()) && !keyName.replace("_", "").equals(compareName.replace("_", ""))) continue;
            meta.addStoredEnchant(enchant, level, true);
            break;
        }
        book.setItemMeta((ItemMeta)meta);
        return book;
    }

    private ItemStack createPotion(String subType, int amount) {
        ItemStack potion = new ItemStack(Material.POTION, amount);
        PotionMeta meta = (PotionMeta)potion.getItemMeta();
        if (meta == null) {
            return potion;
        }
        String cleanName = subType;
        int duration = 3600;
        int amplifier = 0;
        if (cleanName.startsWith("LONG_")) {
            duration = 9600;
            cleanName = cleanName.substring(5);
        } else if (cleanName.startsWith("STRONG_")) {
            amplifier = 1;
            cleanName = cleanName.substring(7);
        }
        PotionEffectType effectType = PotionEffectType.getByName((String)cleanName);
        if (effectType != null) {
            PotionEffect effect = new PotionEffect(effectType, duration, amplifier, true, true, true);
            meta.addCustomEffect(effect, true);
        }
        potion.setItemMeta((ItemMeta)meta);
        return potion;
    }

    private ItemStack createTippedArrow(String subType, int amount) {
        ItemStack arrow = new ItemStack(Material.TIPPED_ARROW, amount);
        PotionMeta meta = (PotionMeta)arrow.getItemMeta();
        if (meta == null) {
            return arrow;
        }
        String cleanName = subType;
        int duration = 3600;
        int amplifier = 0;
        if (cleanName.startsWith("LONG_")) {
            duration = 9600;
            cleanName = cleanName.substring(5);
        } else if (cleanName.startsWith("STRONG_")) {
            amplifier = 1;
            cleanName = cleanName.substring(7);
        }
        PotionEffectType effectType = PotionEffectType.getByName((String)cleanName);
        if (effectType != null) {
            PotionEffect effect = new PotionEffect(effectType, duration, amplifier, true, true, true);
            meta.addCustomEffect(effect, true);
        }
        arrow.setItemMeta((ItemMeta)meta);
        return arrow;
    }

    private ItemStack createNavigationItem(Map<?, ?> config, String defaultName) {
        ItemStack item;
        ItemMeta meta;
        Object loreObj;
        Material material = Material.ARROW;
        String displayName = defaultName;
        ArrayList<String> lore = new ArrayList<String>();
        if (config.containsKey("material")) {
            try {
                String materialName = config.get("material").toString().toUpperCase();
                Material tmp = Material.valueOf((String)materialName);
                if (tmp != null && tmp.isItem()) {
                    material = tmp;
                }
            }
            catch (IllegalArgumentException materialName) { CoreLog.debug("CollectItemsGUI", materialName); }
        }
        if (config.containsKey("displayname")) {
            displayName = config.get("displayname").toString();
        } else if (config.containsKey("name")) {
            displayName = config.get("name").toString();
        }
        if (config.containsKey("lore") && (loreObj = config.get("lore")) instanceof List) {
            for (Object line : (List)loreObj) {
                lore.add(line.toString());
            }
        }
        if ((meta = (item = new ItemStack(material)).getItemMeta()) != null) {
            meta.setDisplayName(ColorUtils.color(displayName));
            if (!lore.isEmpty()) {
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : lore) {
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @EventHandler(priority=EventPriority.LOW)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        UUID playerId = player.getUniqueId();
        if (this.processingClicks.contains(playerId)) {
            event.setCancelled(true);
            return;
        }
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.collectItemsManager.getCollectItemsTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        OrderItem order = this.collectingOrders.get(playerId);
        if (order == null) {
            player.closeInventory();
            return;
        }
        this.processingClicks.add(playerId);
        try {
            int slot = event.getSlot();
            int currentPage = this.playerPages.getOrDefault(playerId, 1);
            Map<String, Object> items = this.collectItemsManager.getCollectItemsItems();
            int prevSlot = this.getIntFromObject(items.get("previous-page-slot"), 45);
            int nextSlot = this.getIntFromObject(items.get("next-page-slot"), 53);
            int dropSlot = this.getIntFromObject(items.get("drop-loot") != null ? ((Map)items.get("drop-loot")).get("slot") : null, 49);
            if (slot == prevSlot) {
                int totalItems = order.getAvailableToCollect();
                int maxStackSize = this.getMaxStackSizeCached(order);
                int totalStacks = (int)Math.ceil((double)totalItems / (double)maxStackSize);
                int totalPages = (int)Math.ceil((double)totalStacks / 45.0);
                if (currentPage > 1) {
                    this.plugin.getSoundManager().playSound(player, "gui-click");
                    this.playerPages.put(playerId, currentPage - 1);
                    Inventory gui = this.openInventories.get(playerId);
                    if (gui != null) {
                        this.updateCollectItems(gui, player, order, currentPage - 1);
                    }
                } else {
                    this.plugin.getSoundManager().playSound(player, "error");
                }
                return;
            }
            if (slot == nextSlot) {
                int maxStackSize;
                int totalItems = order.getAvailableToCollect();
                int totalStacks = (int)Math.ceil((double)totalItems / (double)(maxStackSize = this.getMaxStackSizeCached(order)));
                int totalPages = (int)Math.ceil((double)totalStacks / 45.0);
                if (currentPage < totalPages) {
                    this.plugin.getSoundManager().playSound(player, "gui-click");
                    this.playerPages.put(playerId, currentPage + 1);
                    Inventory gui = this.openInventories.get(playerId);
                    if (gui != null) {
                        this.updateCollectItems(gui, player, order, currentPage + 1);
                    }
                } else {
                    this.plugin.getSoundManager().playSound(player, "error");
                }
                return;
            }
            if (slot == dropSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.dropPageStacks(player, order, currentPage);
                return;
            }
            if (slot >= 0 && slot < 45) {
                this.plugin.getSoundManager().playSound(player, "deliver_success");
                this.collectStack(player, order, currentPage, slot);
            }
        }
        finally {
            if (this.plugin.isFolia()) {
                Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> this.processingClicks.remove(playerId), 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processingClicks.remove(playerId), 2L);
            }
        }
    }

    private void collectStack(Player player, OrderItem order, int page, int slot) {
        int remainingItems;
        int maxStackSize;
        int stacksPerPage = 45;
        int stackIndex = (page - 1) * stacksPerPage + slot;
        int totalItems = order.getAvailableToCollect();
        int totalStacks = (int)Math.ceil((double)totalItems / (double)(maxStackSize = this.getMaxStackSizeCached(order)));
        if (stackIndex >= totalStacks) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        int itemsInStack = stackIndex == totalStacks - 1 ? ((remainingItems = totalItems % maxStackSize) == 0 ? maxStackSize : remainingItems) : maxStackSize;
        boolean hasSpace = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) continue;
            hasSpace = true;
            break;
        }
        if (!hasSpace) {
            this.plugin.getLangManager().sendMessage(player, "inventory-full");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        ItemStack itemToGive = this.getCachedItemStack(order, itemsInStack);
        player.getInventory().addItem(new ItemStack[]{itemToGive});
        order.addCollectedAmount(itemsInStack);
        this.orderManager.updateOrderItem(order);
        String itemName = this.getCachedFormatMaterialName(order.getMaterial().name());
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%amount%", String.valueOf(itemsInStack));
        placeholders.put("%item%", itemName);
        this.plugin.getLangManager().sendMessage(player, "items-collected", placeholders);
        if (order.getAvailableToCollect() <= 0) {
            player.closeInventory();
            if (order.getRemainingAmount() == 0) {
                order.setActive(false);
                this.orderManager.updateOrderItem(order);
            }
            if (this.plugin.isFolia()) {
                Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                    if (player.isOnline() && this.orderGUI != null) {
                        this.orderGUI.openYourOrdersGUI(player);
                    }
                }, 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                    if (player.isOnline() && this.orderGUI != null) {
                        this.orderGUI.openYourOrdersGUI(player);
                    }
                }, 2L);
            }
        } else {
            Inventory gui;
            int newPage = page;
            int startStackThisPage = (page - 1) * stacksPerPage;
            int remainingStacks = (int)Math.ceil((double)order.getAvailableToCollect() / (double)maxStackSize);
            if (startStackThisPage >= remainingStacks && page > 1) {
                newPage = page - 1;
            }
            if (newPage != page) {
                this.playerPages.put(player.getUniqueId(), newPage);
            }
            if ((gui = this.openInventories.get(player.getUniqueId())) != null) {
                this.updateCollectItems(gui, player, order, newPage);
            }
        }
    }

    private void dropPageStacks(Player player, OrderItem order, int page) {
        int maxStackSize;
        int stacksPerPage = 45;
        int startStackIndex = (page - 1) * stacksPerPage;
        int totalItems = order.getAvailableToCollect();
        int totalStacks = (int)Math.ceil((double)totalItems / (double)(maxStackSize = this.getMaxStackSizeCached(order)));
        int endStackIndex = Math.min(startStackIndex + stacksPerPage, totalStacks);
        int stacksOnPage = endStackIndex - startStackIndex;
        if (stacksOnPage <= 0) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        int itemsOnPage = 0;
        for (int i = startStackIndex; i < endStackIndex; ++i) {
            if (i == totalStacks - 1) {
                int remainingItems = totalItems % maxStackSize;
                itemsOnPage += remainingItems == 0 ? maxStackSize : remainingItems;
                continue;
            }
            itemsOnPage += maxStackSize;
        }
        Location dropLocation = player.getLocation();
        Vector smallPush = player.getLocation().getDirection().normalize().multiply(0.3);
        smallPush.setY(0.1);
        for (int i = startStackIndex; i < endStackIndex; ++i) {
            int remainingItems;
            int itemsInStack = i == totalStacks - 1 ? ((remainingItems = totalItems % maxStackSize) == 0 ? maxStackSize : remainingItems) : maxStackSize;
            ItemStack dropStack = this.getCachedItemStack(order, itemsInStack);
            player.getWorld().dropItem(dropLocation, dropStack).setVelocity(smallPush);
        }
        order.addCollectedAmount(itemsOnPage);
        this.orderManager.updateOrderItem(order);
        String itemName = this.getCachedFormatMaterialName(order.getMaterial().name());
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%amount%", String.valueOf(itemsOnPage));
        placeholders.put("%item%", itemName);
        this.plugin.getLangManager().sendMessage(player, "items-collected", placeholders);
        if (order.getAvailableToCollect() <= 0) {
            player.closeInventory();
            if (order.getRemainingAmount() == 0) {
                order.setActive(false);
                this.orderManager.updateOrderItem(order);
            }
            if (this.plugin.isFolia()) {
                Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                    if (player.isOnline() && this.orderGUI != null) {
                        this.orderGUI.openYourOrdersGUI(player);
                    }
                }, 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                    if (player.isOnline() && this.orderGUI != null) {
                        this.orderGUI.openYourOrdersGUI(player);
                    }
                }, 2L);
            }
        } else {
            Inventory gui;
            int newPage = page;
            int startStackThisPage = (page - 1) * stacksPerPage;
            int remainingStacks = (int)Math.ceil((double)order.getAvailableToCollect() / (double)maxStackSize);
            if (startStackThisPage >= remainingStacks && page > 1) {
                newPage = page - 1;
            }
            if (newPage != page) {
                this.playerPages.put(player.getUniqueId(), newPage);
            }
            if ((gui = this.openInventories.get(player.getUniqueId())) != null) {
                this.updateCollectItems(gui, player, order, newPage);
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player)event.getPlayer();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.collectItemsManager.getCollectItemsTitle();
        if (strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            this.collectingOrders.remove(player.getUniqueId());
            this.playerPages.remove(player.getUniqueId());
            this.openInventories.remove(player.getUniqueId());
            this.processingClicks.remove(player.getUniqueId());
            if (this.collectingOrders.isEmpty()) {
                this.itemStackCache.clear();
                this.maxStackSizeCache.clear();
            }
        }
    }

    private String formatMaterialName(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    private int getIntFromObject(Object obj, int defaultValue) {
        if (obj == null) {
            return defaultValue;
        }
        try {
            if (obj instanceof Integer) {
                return (Integer)obj;
            }
            if (obj instanceof String) {
                return Integer.parseInt((String)obj);
            }
            return Integer.parseInt(obj.toString());
        }
        catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}

