package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.GuiPagination;
import exe.gurbaksh.order.GUI.OrderGUI;
import exe.gurbaksh.order.Manager.OrderItem;
import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class OrderViewHandler
implements Listener {
    private final Order plugin;
    private final OrderManager orderManager;
    private final OrderGUI orderGUI;
    private final Map<UUID, String> orderViewSortMode;
    private final Map<UUID, String> orderViewFilterMode;
    private final Map<UUID, String> orderViewSearchQuery;
    private final Map<UUID, Boolean> orderViewSearchMode;
    private final Set<UUID> orderViewIgnoreCloseEvents;
    private final Map<UUID, Integer> orderViewCurrentPage;
    private String cachedBaseTitle = null;
    private final Set<Material> BLOCK_MATERIALS = new HashSet<Material>(Arrays.asList(Material.STONE, Material.GRANITE, Material.DIORITE, Material.ANDESITE, Material.COBBLESTONE, Material.BEDROCK, Material.SAND, Material.GRAVEL, Material.DIRT, Material.GRASS_BLOCK, Material.OAK_LOG, Material.SPRUCE_LOG, Material.BIRCH_LOG, Material.JUNGLE_LOG, Material.ACACIA_LOG, Material.DARK_OAK_LOG, Material.OAK_PLANKS, Material.SPRUCE_PLANKS, Material.BIRCH_PLANKS, Material.JUNGLE_PLANKS, Material.ACACIA_PLANKS, Material.DARK_OAK_PLANKS, Material.OAK_LEAVES, Material.SPRUCE_LEAVES, Material.BIRCH_LEAVES, Material.JUNGLE_LEAVES, Material.ACACIA_LEAVES, Material.DARK_OAK_LEAVES));
    private final Set<Material> TOOL_MATERIALS = new HashSet<Material>(Arrays.asList(Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE, Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE, Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL, Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL, Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE, Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE, Material.FISHING_ROD, Material.SHEARS, Material.FLINT_AND_STEEL, Material.COMPASS, Material.CLOCK, Material.LEAD, Material.NAME_TAG));
    private final Set<Material> FOOD_MATERIALS = new HashSet<Material>(Arrays.asList(Material.APPLE, Material.GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE, Material.BREAD, Material.PORKCHOP, Material.COOKED_PORKCHOP, Material.BEEF, Material.COOKED_BEEF, Material.CHICKEN, Material.COOKED_CHICKEN, Material.RABBIT, Material.COOKED_RABBIT, Material.MUTTON, Material.COOKED_MUTTON, Material.COD, Material.COOKED_COD, Material.SALMON, Material.COOKED_SALMON, Material.TROPICAL_FISH, Material.PUFFERFISH, Material.CAKE, Material.COOKIE, Material.MELON_SLICE, Material.PUMPKIN_PIE, Material.CARROT, Material.POTATO, Material.BAKED_POTATO, Material.BEETROOT, Material.BEETROOT_SOUP, Material.MUSHROOM_STEW, Material.RABBIT_STEW, Material.SUSPICIOUS_STEW, Material.HONEY_BOTTLE));
    private final Set<Material> COMBAT_MATERIALS = new HashSet<Material>(Arrays.asList(Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD, Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.SHIELD, Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS, Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS, Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE, Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS, Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS, Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS, Material.TOTEM_OF_UNDYING, Material.ENDER_PEARL, Material.ENDER_EYE));
    private final Set<Material> POTION_MATERIALS = new HashSet<Material>(Arrays.asList(Material.POTION, Material.SPLASH_POTION, Material.LINGERING_POTION, Material.GLASS_BOTTLE, Material.BREWING_STAND));
    private final Set<Material> BOOK_MATERIALS = new HashSet<Material>(Arrays.asList(Material.BOOK, Material.WRITABLE_BOOK, Material.WRITTEN_BOOK, Material.ENCHANTED_BOOK, Material.KNOWLEDGE_BOOK));
    private final Set<Material> INGREDIENT_MATERIALS = new HashSet<Material>(Arrays.asList(Material.COAL, Material.CHARCOAL, Material.RAW_IRON, Material.RAW_COPPER, Material.RAW_GOLD, Material.IRON_INGOT, Material.COPPER_INGOT, Material.GOLD_INGOT, Material.NETHERITE_INGOT, Material.DIAMOND, Material.EMERALD, Material.LAPIS_LAZULI, Material.REDSTONE, Material.QUARTZ, Material.AMETHYST_SHARD, Material.PRISMARINE_SHARD, Material.PRISMARINE_CRYSTALS, Material.LEATHER, Material.FEATHER, Material.FLINT, Material.GUNPOWDER, Material.STRING, Material.SLIME_BALL, Material.CLAY_BALL, Material.BRICK, Material.NETHER_BRICK, Material.PAPER, Material.SUGAR, Material.STICK, Material.BLAZE_ROD, Material.BLAZE_POWDER, Material.GHAST_TEAR, Material.MAGMA_CREAM, Material.ENDER_PEARL, Material.SHULKER_SHELL, Material.POPPED_CHORUS_FRUIT, Material.PHANTOM_MEMBRANE));
    private final Set<Material> UTILITY_MATERIALS = new HashSet<Material>(Arrays.asList(Material.CHEST, Material.TRAPPED_CHEST, Material.BARREL, Material.SHULKER_BOX, Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER, Material.CRAFTING_TABLE, Material.ANVIL, Material.GRINDSTONE, Material.ENCHANTING_TABLE, Material.CAULDRON, Material.BEACON, Material.CONDUIT, Material.END_CRYSTAL, Material.RESPAWN_ANCHOR, Material.HOPPER, Material.DISPENSER, Material.DROPPER, Material.OBSERVER, Material.PISTON, Material.RAIL, Material.POWERED_RAIL, Material.DETECTOR_RAIL, Material.MINECART, Material.CHEST_MINECART, Material.FURNACE_MINECART, Material.TNT_MINECART, Material.HOPPER_MINECART));

    public OrderViewHandler(Order plugin, OrderManager orderManager, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.orderGUI = orderGUI;
        this.orderViewSortMode = new HashMap<UUID, String>();
        this.orderViewFilterMode = new HashMap<UUID, String>();
        this.orderViewSearchQuery = new HashMap<UUID, String>();
        this.orderViewSearchMode = new HashMap<UUID, Boolean>();
        this.orderViewIgnoreCloseEvents = new HashSet<UUID>();
        this.orderViewCurrentPage = new HashMap<UUID, Integer>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private String getBaseTitleForCheck() {
        if (this.cachedBaseTitle != null) {
            return this.cachedBaseTitle;
        }
        String rawTitle = this.orderManager.getOrderViewTitle(1);
        String noColor = ColorUtils.stripColors((String)ColorUtils.color((String)(rawTitle = rawTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim())));
        if (noColor.isEmpty()) {
            noColor = "Orders";
        }
        this.cachedBaseTitle = noColor;
        return this.cachedBaseTitle;
    }

    public boolean isOrderViewGUI(String title) {
        String baseTitle;
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        if (stripped.startsWith(baseTitle = this.getBaseTitleForCheck())) {
            String lowerTitle = stripped.toLowerCase();
            return !lowerTitle.contains("edit") && !lowerTitle.contains("cancel") && !lowerTitle.contains("your") && !lowerTitle.contains("collect") && !lowerTitle.contains("confirm") && !lowerTitle.contains("delivery") && !lowerTitle.contains("select") && !lowerTitle.contains("new");
        }
        return false;
    }

    public void openOrderGUI(Player player, int page, String search) {
        UUID playerId = player.getUniqueId();
        if (!this.orderViewSortMode.containsKey(playerId)) {
            this.orderViewSortMode.put(playerId, "most_recent");
        }
        if (!this.orderViewFilterMode.containsKey(playerId)) {
            this.orderViewFilterMode.put(playerId, "all");
        }
        this.orderViewCurrentPage.put(playerId, page);
        if (search != null) {
            this.orderViewSearchQuery.put(playerId, search);
        }
        String title = this.orderManager.getOrderViewTitle(page);
        title = ColorUtils.color(title);
        int rows = this.orderManager.getOrderViewRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.addOrderViewItems(gui, player, page, search);
        this.orderViewIgnoreCloseEvents.add(playerId);
        player.openInventory(gui);
        if (this.plugin.isFolia()) {
            player.getScheduler().runDelayed((Plugin)this.plugin, task -> this.orderViewIgnoreCloseEvents.remove(playerId), null, 5L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.orderViewIgnoreCloseEvents.remove(playerId), 5L);
        }
    }

    private void addOrderViewItems(Inventory gui, Player player, int currentPage, String search) {
        int i;
        String currentSort;
        String currentFilter;
        List<OrderItem> activeOrders;
        Map<String, Object> configItems = this.orderManager.getOrderViewItems();
        UUID playerId = player.getUniqueId();
        List<OrderItem> allOrders = this.orderManager.getOrderItems();
        List<OrderItem> filteredOrders = activeOrders = allOrders.stream().filter(order -> {
            if (!order.isActive()) {
                return false;
            }
            if (order.isExpired()) {
                return false;
            }
            return order.getRemainingAmount() > 0;
        }).collect(Collectors.toList());
        if (search != null && !search.isEmpty()) {
            String searchLower = search.toLowerCase();
            filteredOrders = filteredOrders.stream().filter(order -> order.getName().toLowerCase().contains(searchLower) || order.getMaterial().name().toLowerCase().contains(searchLower) || order.isSpecialItem() && order.getSubType() != null && order.getSubType().toLowerCase().contains(searchLower)).collect(Collectors.toList());
        }
        if ((currentFilter = this.orderViewFilterMode.get(playerId)) != null && !currentFilter.equals("all")) {
            filteredOrders = filteredOrders.stream().filter(order -> this.passesFilter((OrderItem)order, currentFilter)).collect(Collectors.toList());
        }
        if ((currentSort = this.orderViewSortMode.get(playerId)) != null) {
            switch (currentSort) {
                case "most_money": {
                    filteredOrders.sort((a, b) -> Double.compare(b.getPricePerItem() * (double)b.getRequestedAmount(), a.getPricePerItem() * (double)a.getRequestedAmount()));
                    break;
                }
                case "most_delivered": {
                    filteredOrders.sort((a, b) -> Integer.compare(b.getDeliveredAmount(), a.getDeliveredAmount()));
                    break;
                }
                case "most_recent": {
                    filteredOrders.sort((a, b) -> b.getCreationDate().compareTo(a.getCreationDate()));
                    break;
                }
                case "most_paid_per_item": {
                    filteredOrders.sort((a, b) -> Double.compare(b.getPricePerItem(), a.getPricePerItem()));
                    break;
                }
                default: {
                    filteredOrders.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                }
            }
        }
        int itemsPerPage = 45;
        int totalPages = (int)Math.ceil((double)filteredOrders.size() / (double)itemsPerPage);
        if (totalPages == 0) {
            totalPages = 1;
        }
        currentPage = Math.max(1, Math.min(currentPage, totalPages));
        this.orderViewCurrentPage.put(playerId, currentPage);
        int startIndex = (currentPage - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, filteredOrders.size());
        List pageOrders = filteredOrders.subList(startIndex, endIndex);
        this.addOrderViewNavigationItems(gui, player, currentPage, totalPages);
        Map<String, Object> sourceItemConfig = this.orderManager.getSourceItemConfig();
        for (i = 0; i < pageOrders.size() && i < 45; ++i) {
            OrderItem order2 = (OrderItem)pageOrders.get(i);
            ItemStack orderItem = order2.toItemStack(this.orderManager, sourceItemConfig);
            if (orderItem == null) continue;
            gui.setItem(i, orderItem);
        }
        for (i = pageOrders.size(); i < 45; ++i) {
            gui.setItem(i, new ItemStack(Material.AIR));
        }
    }

    private void addOrderViewNavigationItems(Inventory gui, Player player, int currentPage, int totalPages) {
        Map searchConfig;
        Map filterConfig;
        Map sortConfig;
        Map yourOrdersConfig;
        Map refreshConfig;
        Map<String, Object> items = this.orderManager.getOrderViewItems();
        UUID playerId = player.getUniqueId();
        if (items.containsKey("previous-page")) {
            int prevSlot = this.getIntFromObject(items.get("previous-page-slot"), 45);
            Map prevConfig = (Map)items.get("previous-page");
            if (prevConfig != null) {
                ItemStack prevItem = GuiPagination.previous(this.createNavigationItem(prevConfig, "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731"), currentPage);
                gui.setItem(prevSlot, prevItem);
            }
        }
        if (items.containsKey("next-page")) {
            int nextSlot = this.getIntFromObject(items.get("next-page-slot"), 53);
            Map nextConfig = (Map)items.get("next-page");
            if (nextConfig != null) {
                ItemStack nextItem = GuiPagination.next(this.createNavigationItem(nextConfig, "&#00fc88\u0274\u1d07x\u1d1b"), currentPage, totalPages);
                gui.setItem(nextSlot, nextItem);
            }
        }
        if (items.containsKey("refresh") && (refreshConfig = (Map)items.get("refresh")) != null) {
            int refreshSlot = this.getIntFromObject(refreshConfig.get("slot"), 49);
            ItemStack refreshItem = this.createNavigationItem(refreshConfig, "Refresh");
            gui.setItem(refreshSlot, refreshItem);
        }
        if (items.containsKey("your-orders") && (yourOrdersConfig = (Map)items.get("your-orders")) != null) {
            int yourOrdersSlot = this.getIntFromObject(yourOrdersConfig.get("slot"), 51);
            ItemStack yourOrdersItem = this.createNavigationItem(yourOrdersConfig, "Your Orders");
            gui.setItem(yourOrdersSlot, yourOrdersItem);
        }
        if (items.containsKey("sort") && (sortConfig = (Map)items.get("sort")) != null) {
            int sortSlot = this.getIntFromObject(sortConfig.get("slot"), 47);
            String currentSort = this.orderViewSortMode.get(playerId);
            ItemStack sortItem = this.createSortFilterItem(sortConfig, "Sort", currentSort);
            gui.setItem(sortSlot, sortItem);
        }
        if (items.containsKey("filter") && (filterConfig = (Map)items.get("filter")) != null) {
            int filterSlot = this.getIntFromObject(filterConfig.get("slot"), 48);
            String currentFilter = this.orderViewFilterMode.get(playerId);
            ItemStack filterItem = this.createSortFilterItem(filterConfig, "Filter", currentFilter);
            gui.setItem(filterSlot, filterItem);
        }
        if (items.containsKey("search") && (searchConfig = (Map)items.get("search")) != null) {
            int searchSlot = this.getIntFromObject(searchConfig.get("slot"), 50);
            ItemStack searchItem = this.createNavigationItem(searchConfig, "Search");
            gui.setItem(searchSlot, searchItem);
        }
    }

    public void handleOrderViewClick(InventoryClickEvent event, Player player) {
        Map yourOrdersConfig;
        Map refreshConfig;
        String currentSearch;
        Map searchConfig;
        Map filterConfig;
        Map sortConfig;
        UUID playerId = player.getUniqueId();
        int currentPage = this.orderViewCurrentPage.getOrDefault(playerId, 1);
        int slot = event.getSlot();
        Map<String, Object> items = this.orderManager.getOrderViewItems();
        if (slot >= 0 && slot < 45) {
            OrderItem clickedOrder = this.getOrderItemAtSlot(player, currentPage, slot);
            if (clickedOrder != null) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                if (player.getUniqueId().equals(clickedOrder.getCreator())) {
                    if (this.plugin.getEditOrderGUI() != null) {
                        this.plugin.getEditOrderGUI().openEditOrderGUI(player, clickedOrder);
                    }
                } else if (this.plugin.getDeliveryGUI() != null) {
                    this.plugin.getDeliveryGUI().openOrderDelivery(player, clickedOrder);
                } else {
                    this.plugin.getSoundManager().playSound(player, "gui-click");
                }
            }
            return;
        }
        if (items == null || items.isEmpty()) {
            return;
        }
        if (items.containsKey("sort") && (sortConfig = (Map)items.get("sort")) != null && slot == this.getIntFromObject(sortConfig.get("slot"), 47)) {
            List keys;
            if (sortConfig.containsKey("keys") && (keys = (List)sortConfig.get("keys")) != null && !keys.isEmpty()) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                String currentSort = this.orderViewSortMode.get(playerId);
                int nextIndex = 0;
                if (currentSort != null) {
                    for (int i = 0; i < keys.size(); ++i) {
                        if (!keys.get(i).toString().equals(currentSort)) continue;
                        nextIndex = (i + 1) % keys.size();
                        break;
                    }
                }
                String newSort = keys.get(nextIndex).toString();
                this.orderViewSortMode.put(playerId, newSort);
                String currentSearch2 = this.orderViewSearchQuery.get(playerId);
                this.openOrderGUI(player, 1, currentSearch2);
            }
            return;
        }
        if (items.containsKey("filter") && (filterConfig = (Map)items.get("filter")) != null && slot == this.getIntFromObject(filterConfig.get("slot"), 48)) {
            List keys;
            if (filterConfig.containsKey("keys") && (keys = (List)filterConfig.get("keys")) != null && !keys.isEmpty()) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                String currentFilter = this.orderViewFilterMode.get(playerId);
                int nextIndex = 0;
                if (currentFilter != null) {
                    for (int i = 0; i < keys.size(); ++i) {
                        if (!keys.get(i).toString().equals(currentFilter)) continue;
                        nextIndex = (i + 1) % keys.size();
                        break;
                    }
                }
                String newFilter = keys.get(nextIndex).toString();
                this.orderViewFilterMode.put(playerId, newFilter);
                String currentSearch3 = this.orderViewSearchQuery.get(playerId);
                this.openOrderGUI(player, 1, currentSearch3);
            }
            return;
        }
        if (items.containsKey("search") && (searchConfig = (Map)items.get("search")) != null && slot == this.getIntFromObject(searchConfig.get("slot"), 50)) {
            boolean useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
            boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
            this.plugin.getSoundManager().playSound(player, "gui-click");
            player.closeInventory();
            if (useSignAPI && this.plugin.getSignManager() != null) {
                String currentSearch4 = this.orderViewSearchQuery.get(playerId);
                this.plugin.getSignManager().openSignEditor(player, "item", currentSearch4, (p, input) -> {
                    if (input == null || input.isEmpty()) {
                        this.plugin.getLangManager().sendMessage((Player)p, "chat-input-cancel");
                        this.openOrderGUI((Player)p, 1, null);
                        return;
                    }
                    this.openOrderGUI((Player)p, 1, (String)input);
                });
            } else if (useChatAPI) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%type%", "search");
                this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
                this.orderViewSearchMode.put(playerId, true);
            } else {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.openOrderGUI(player, 1, null);
            }
            return;
        }
        if (items.containsKey("previous-page") && slot == this.getIntFromObject(items.get("previous-page-slot"), 45)) {
            if (currentPage > 1) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                currentSearch = this.orderViewSearchQuery.get(playerId);
                this.openOrderGUI(player, currentPage - 1, currentSearch);
            } else {
                this.plugin.getSoundManager().playSound(player, "gui-click");
            }
            return;
        }
        if (items.containsKey("next-page") && slot == this.getIntFromObject(items.get("next-page-slot"), 53)) {
            String currentFilter;
            List<OrderItem> activeOrders;
            currentSearch = this.orderViewSearchQuery.get(playerId);
            List<OrderItem> allOrders = this.orderManager.getOrderItems();
            List<OrderItem> filteredOrders = activeOrders = allOrders.stream().filter(order -> {
                if (!order.isActive()) {
                    return false;
                }
                if (order.isExpired()) {
                    return false;
                }
                return order.getRemainingAmount() > 0;
            }).collect(Collectors.toList());
            if (currentSearch != null && !currentSearch.isEmpty()) {
                String searchLower = currentSearch.toLowerCase();
                filteredOrders = filteredOrders.stream().filter(order -> order.getName().toLowerCase().contains(searchLower) || order.getMaterial().name().toLowerCase().contains(searchLower)).collect(Collectors.toList());
            }
            if ((currentFilter = this.orderViewFilterMode.get(playerId)) != null && !currentFilter.equals("all")) {
                filteredOrders = filteredOrders.stream().filter(order -> this.passesFilter((OrderItem)order, currentFilter)).collect(Collectors.toList());
            }
            int itemsPerPage = 45;
            int totalPages = (int)Math.ceil((double)filteredOrders.size() / (double)itemsPerPage);
            if (totalPages == 0) {
                totalPages = 1;
            }
            if (currentPage < totalPages) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.openOrderGUI(player, currentPage + 1, currentSearch);
            } else {
                this.plugin.getSoundManager().playSound(player, "gui-click");
            }
            return;
        }
        if (items.containsKey("refresh") && (refreshConfig = (Map)items.get("refresh")) != null && slot == this.getIntFromObject(refreshConfig.get("slot"), 49)) {
            this.plugin.getSoundManager().playSound(player, "refresh-gui");
            String currentSearch5 = this.orderViewSearchQuery.get(playerId);
            this.openOrderGUI(player, 1, currentSearch5);
            return;
        }
        if (items.containsKey("your-orders") && (yourOrdersConfig = (Map)items.get("your-orders")) != null && slot == this.getIntFromObject(yourOrdersConfig.get("slot"), 51)) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.orderGUI.openYourOrdersGUI(player);
            return;
        }
    }

    private OrderItem getOrderItemAtSlot(Player player, int currentPage, int slot) {
        int itemsPerPage;
        int index;
        String currentSort;
        List<OrderItem> activeOrders;
        UUID playerId = player.getUniqueId();
        String currentSearch = this.orderViewSearchQuery.get(playerId);
        String currentFilter = this.orderViewFilterMode.get(playerId);
        List<OrderItem> allOrders = this.orderManager.getOrderItems();
        List<OrderItem> filteredOrders = activeOrders = allOrders.stream().filter(order -> {
            if (!order.isActive()) {
                return false;
            }
            if (order.isExpired()) {
                return false;
            }
            return order.getRemainingAmount() > 0;
        }).collect(Collectors.toList());
        if (currentSearch != null && !currentSearch.isEmpty()) {
            String searchLower = currentSearch.toLowerCase();
            filteredOrders = filteredOrders.stream().filter(order -> order.getName().toLowerCase().contains(searchLower) || order.getMaterial().name().toLowerCase().contains(searchLower) || order.isSpecialItem() && order.getSubType() != null && order.getSubType().toLowerCase().contains(searchLower)).collect(Collectors.toList());
        }
        if (currentFilter != null && !currentFilter.equals("all")) {
            filteredOrders = filteredOrders.stream().filter(order -> this.passesFilter((OrderItem)order, currentFilter)).collect(Collectors.toList());
        }
        if ((currentSort = this.orderViewSortMode.get(playerId)) != null) {
            switch (currentSort) {
                case "most_money": {
                    filteredOrders.sort((a, b) -> Double.compare(b.getPricePerItem() * (double)b.getRequestedAmount(), a.getPricePerItem() * (double)a.getRequestedAmount()));
                    break;
                }
                case "most_delivered": {
                    filteredOrders.sort((a, b) -> Integer.compare(b.getDeliveredAmount(), a.getDeliveredAmount()));
                    break;
                }
                case "most_recent": {
                    filteredOrders.sort((a, b) -> b.getCreationDate().compareTo(a.getCreationDate()));
                    break;
                }
                case "most_paid_per_item": {
                    filteredOrders.sort((a, b) -> Double.compare(b.getPricePerItem(), a.getPricePerItem()));
                    break;
                }
                default: {
                    filteredOrders.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                }
            }
        }
        if ((index = (currentPage - 1) * (itemsPerPage = 45) + slot) >= 0 && index < filteredOrders.size()) {
            return (OrderItem)filteredOrders.get(index);
        }
        return null;
    }

    private boolean passesFilter(OrderItem order, String filter) {
        Material material = order.getMaterial();
        switch (filter) {
            case "blocks": {
                return this.BLOCK_MATERIALS.contains(material) || material.name().endsWith("_BLOCK") || material.name().endsWith("_ORE") || material.name().contains("STONE");
            }
            case "tools": {
                return this.TOOL_MATERIALS.contains(material) || material.name().contains("PICKAXE") || material.name().contains("AXE") || material.name().contains("SHOVEL") || material.name().contains("HOE");
            }
            case "food": {
                return this.FOOD_MATERIALS.contains(material) || material.name().contains("COOKED") || material.name().endsWith("_STEW") || material == Material.APPLE || material == Material.BREAD;
            }
            case "combat": {
                return this.COMBAT_MATERIALS.contains(material) || material.name().contains("SWORD") || material.name().contains("HELMET") || material.name().contains("CHESTPLATE") || material.name().contains("LEGGINGS") || material.name().contains("BOOTS") || material == Material.BOW || material == Material.CROSSBOW || material == Material.TRIDENT || material == Material.SHIELD;
            }
            case "potions": {
                return this.POTION_MATERIALS.contains(material) || order.isSpecialItem() && "POTION".equals(order.getItemType()) || "TIPPED_ARROW".equals(order.getItemType());
            }
            case "books": {
                return this.BOOK_MATERIALS.contains(material) || order.isSpecialItem() && "ENCHANTED_BOOK".equals(order.getItemType());
            }
            case "ingredients": {
                return this.INGREDIENT_MATERIALS.contains(material) || material.name().endsWith("_INGOT") || material.name().endsWith("_DUST") || material.name().endsWith("_POWDER");
            }
            case "utilities": {
                return this.UTILITY_MATERIALS.contains(material) || material.name().endsWith("_CHEST") || material.name().endsWith("_FURNACE") || material.name().endsWith("_TABLE") || material.name().endsWith("_ANVIL");
            }
        }
        return true;
    }

    private ItemStack createSortFilterItem(Map<?, ?> config, String defaultName, String currentValue) {
        ItemStack item;
        ItemMeta meta;
        Material material = Material.HOPPER;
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
            catch (IllegalArgumentException materialName) { CoreLog.debug("OrderViewHandler", materialName); }
        }
        if (config.containsKey("name")) {
            displayName = config.get("name").toString();
        }
        if (config.containsKey("options") && config.containsKey("keys")) {
            List options = (List)config.get("options");
            List keys = (List)config.get("keys");
            String activePrefix = config.containsKey("active_prefix") ? config.get("active_prefix").toString() : "&#00fc88\u25cf ";
            String inactivePrefix = config.containsKey("inactive_prefix") ? config.get("inactive_prefix").toString() : "&f\u25cf ";
            for (int i = 0; i < options.size() && i < keys.size(); ++i) {
                String option = options.get(i).toString();
                String key = keys.get(i).toString();
                if (key.equals(currentValue)) {
                    lore.add(ColorUtils.color(activePrefix + option));
                    continue;
                }
                lore.add(ColorUtils.color(inactivePrefix + option));
            }
        }
        if ((meta = (item = new ItemStack(material)).getItemMeta()) != null) {
            meta.setDisplayName(ColorUtils.color(displayName));
            if (!lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createNavigationItem(Map<?, ?> config, String defaultName) {
        return this.createNavigationItemWithPlaceholders(config, defaultName, Collections.emptyMap());
    }

    private ItemStack createNavigationItemWithPlaceholders(Map<?, ?> config, String defaultName, Map<String, String> placeholders) {
        Object loreObj;
        Material material = Material.ARROW;
        String displayName = defaultName;
        ArrayList<String> lore = new ArrayList<String>();
        if (config.containsKey("material")) {
            try {
                String materialName = config.get("material").toString().toUpperCase();
                Material material2 = Material.valueOf((String)materialName);
                if (material2 != null && material2.isItem()) {
                    material = material2;
                }
            }
            catch (IllegalArgumentException materialName) { CoreLog.debug("OrderViewHandler", materialName); }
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
        for (Map.Entry entry : placeholders.entrySet()) {
            displayName = displayName.replace((CharSequence)entry.getKey(), (CharSequence)entry.getValue());
            ArrayList<String> newLore = new ArrayList<String>();
            for (String line : lore) {
                newLore.add(line.replace((CharSequence)entry.getKey(), (CharSequence)entry.getValue()));
            }
            lore = newLore;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta itemMeta = item.getItemMeta();
        if (itemMeta != null) {
            itemMeta.setDisplayName(ColorUtils.color(displayName));
            if (!lore.isEmpty()) {
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : lore) {
                    coloredLore.add(ColorUtils.color(line));
                }
                itemMeta.setLore(coloredLore);
            }
            item.setItemMeta(itemMeta);
        }
        return item;
    }

    private int getIntFromObject(Object obj, int defaultValue) {
        if (obj instanceof Integer) {
            return (Integer)obj;
        }
        if (obj instanceof String) {
            try {
                return Integer.parseInt((String)obj);
            }
            catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (!this.orderViewSearchMode.getOrDefault(playerId, false).booleanValue()) {
            return;
        }
        boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
        if (!useChatAPI) {
            return;
        }
        event.setCancelled(true);
        String message = event.getMessage();
        if (message.equalsIgnoreCase("cancel")) {
            this.orderViewSearchMode.remove(playerId);
            this.orderViewSearchQuery.remove(playerId);
            this.plugin.getLangManager().sendMessage(player, "chat-input-cancel");
            this.plugin.getSoundManager().playSound(player, "error");
            if (this.plugin.isFolia()) {
                player.getScheduler().run((Plugin)this.plugin, task -> this.openOrderGUI(player, 1, null), null);
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.openOrderGUI(player, 1, null));
            }
            return;
        }
        String search = message.trim();
        this.orderViewSearchMode.remove(playerId);
        this.orderViewSearchQuery.put(playerId, search);
        this.plugin.getSoundManager().playSound(player, "gui-click");
        if (this.plugin.isFolia()) {
            player.getScheduler().run((Plugin)this.plugin, task -> this.openOrderGUI(player, 1, search), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.openOrderGUI(player, 1, search));
        }
    }

    public Map<UUID, String> getSearchQuery() {
        return this.orderViewSearchQuery;
    }

    public Map<UUID, Boolean> getSearchMode() {
        return this.orderViewSearchMode;
    }

    public Set<UUID> getIgnoreCloseEvents() {
        return this.orderViewIgnoreCloseEvents;
    }

    public Map<UUID, Integer> getCurrentPage() {
        return this.orderViewCurrentPage;
    }

    public void reload() {
        this.cachedBaseTitle = null;
    }
}

