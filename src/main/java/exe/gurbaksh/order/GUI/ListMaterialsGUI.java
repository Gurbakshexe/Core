package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.GUI.OrderGUI;
import exe.gurbaksh.order.Manager.MaterialsManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.Arrays;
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
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class ListMaterialsGUI
implements Listener {
    private final Order plugin;
    private final MaterialsManager materialsManager;
    private final OrderGUI orderGUI;
    private final Map<UUID, Integer> playerPages;
    private final Set<UUID> processingClicks;
    private final Set<UUID> ignoreCloseEvents;
    private final Map<UUID, Boolean> searchMode;
    private final Map<UUID, String> searchQuery;
    private final Map<UUID, String> sortMode;
    private final Map<UUID, String> filterMode;
    private final int ITEMS_PER_PAGE = 45;
    private final Set<Material> BLOCK_MATERIALS = new HashSet<Material>(Arrays.asList(Material.STONE, Material.GRANITE, Material.DIORITE, Material.ANDESITE, Material.COBBLESTONE, Material.BEDROCK, Material.SAND, Material.GRAVEL, Material.DIRT, Material.GRASS_BLOCK, Material.OAK_LOG, Material.SPRUCE_LOG, Material.BIRCH_LOG, Material.JUNGLE_LOG, Material.ACACIA_LOG, Material.DARK_OAK_LOG, Material.OAK_PLANKS, Material.SPRUCE_PLANKS, Material.BIRCH_PLANKS, Material.JUNGLE_PLANKS, Material.ACACIA_PLANKS, Material.DARK_OAK_PLANKS, Material.OAK_LEAVES, Material.SPRUCE_LEAVES, Material.BIRCH_LEAVES, Material.JUNGLE_LEAVES, Material.ACACIA_LEAVES, Material.DARK_OAK_LEAVES));
    private final Set<Material> TOOL_MATERIALS = new HashSet<Material>(Arrays.asList(Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE, Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE, Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE, Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE, Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL, Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL, Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE, Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE, Material.FISHING_ROD, Material.SHEARS, Material.FLINT_AND_STEEL, Material.COMPASS, Material.CLOCK, Material.LEAD, Material.NAME_TAG));
    private final Set<Material> FOOD_MATERIALS = new HashSet<Material>(Arrays.asList(Material.APPLE, Material.GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE, Material.BREAD, Material.PORKCHOP, Material.COOKED_PORKCHOP, Material.BEEF, Material.COOKED_BEEF, Material.CHICKEN, Material.COOKED_CHICKEN, Material.RABBIT, Material.COOKED_RABBIT, Material.MUTTON, Material.COOKED_MUTTON, Material.COD, Material.COOKED_COD, Material.SALMON, Material.COOKED_SALMON, Material.TROPICAL_FISH, Material.PUFFERFISH, Material.CAKE, Material.COOKIE, Material.MELON_SLICE, Material.PUMPKIN_PIE, Material.CARROT, Material.POTATO, Material.BAKED_POTATO, Material.BEETROOT, Material.BEETROOT_SOUP, Material.MUSHROOM_STEW, Material.RABBIT_STEW, Material.SUSPICIOUS_STEW, Material.HONEY_BOTTLE));
    private final Set<Material> COMBAT_MATERIALS = new HashSet<Material>(Arrays.asList(Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD, Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.SHIELD, Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, Material.CHAINMAIL_HELMET, Material.CHAINMAIL_CHESTPLATE, Material.CHAINMAIL_LEGGINGS, Material.CHAINMAIL_BOOTS, Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS, Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE, Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS, Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS, Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS, Material.TOTEM_OF_UNDYING, Material.ENDER_PEARL, Material.ENDER_EYE));
    private final Set<Material> INGREDIENT_MATERIALS = new HashSet<Material>(Arrays.asList(Material.COAL, Material.CHARCOAL, Material.RAW_IRON, Material.RAW_COPPER, Material.RAW_GOLD, Material.IRON_INGOT, Material.COPPER_INGOT, Material.GOLD_INGOT, Material.NETHERITE_INGOT, Material.DIAMOND, Material.EMERALD, Material.LAPIS_LAZULI, Material.REDSTONE, Material.QUARTZ, Material.AMETHYST_SHARD, Material.PRISMARINE_SHARD, Material.PRISMARINE_CRYSTALS, Material.LEATHER, Material.FEATHER, Material.FLINT, Material.GUNPOWDER, Material.STRING, Material.SLIME_BALL, Material.CLAY_BALL, Material.BRICK, Material.NETHER_BRICK, Material.PAPER, Material.BOOK, Material.SUGAR, Material.STICK, Material.BLAZE_ROD, Material.BLAZE_POWDER, Material.GHAST_TEAR, Material.MAGMA_CREAM, Material.ENDER_PEARL, Material.SHULKER_SHELL, Material.POPPED_CHORUS_FRUIT, Material.PHANTOM_MEMBRANE));
    private final Set<Material> UTILITY_MATERIALS = new HashSet<Material>(Arrays.asList(Material.CHEST, Material.TRAPPED_CHEST, Material.BARREL, Material.SHULKER_BOX, Material.FURNACE, Material.BLAST_FURNACE, Material.SMOKER, Material.CRAFTING_TABLE, Material.ANVIL, Material.GRINDSTONE, Material.ENCHANTING_TABLE, Material.BREWING_STAND, Material.CAULDRON, Material.BEACON, Material.CONDUIT, Material.END_CRYSTAL, Material.RESPAWN_ANCHOR, Material.HOPPER, Material.DISPENSER, Material.DROPPER, Material.OBSERVER, Material.PISTON, Material.RAIL, Material.POWERED_RAIL, Material.DETECTOR_RAIL, Material.MINECART, Material.CHEST_MINECART, Material.FURNACE_MINECART, Material.TNT_MINECART, Material.HOPPER_MINECART));

    public ListMaterialsGUI(Order plugin, MaterialsManager materialsManager, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.materialsManager = materialsManager;
        this.orderGUI = orderGUI;
        this.playerPages = new HashMap<UUID, Integer>();
        this.processingClicks = new HashSet<UUID>();
        this.ignoreCloseEvents = new HashSet<UUID>();
        this.searchMode = new HashMap<UUID, Boolean>();
        this.searchQuery = new HashMap<UUID, String>();
        this.sortMode = new HashMap<UUID, String>();
        this.filterMode = new HashMap<UUID, String>();
    }

    public void openListMaterialsGUI(Player player, int page) {
        this.openListMaterialsGUI(player, page, null);
    }

    public void openListMaterialsGUI(Player player, int page, String search) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        UUID playerId = player.getUniqueId();
        if (!this.sortMode.containsKey(playerId)) {
            this.sortMode.put(playerId, "alphabetical_az");
        }
        if (!this.filterMode.containsKey(playerId)) {
            this.filterMode.put(playerId, "all");
        }
        this.playerPages.put(playerId, page);
        if (search != null) {
            this.searchQuery.put(playerId, search);
        }
        String title = this.materialsManager.getListMaterialsTitle(page);
        title = ColorUtils.color(title);
        int rows = this.materialsManager.getListMaterialsRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.addNavigationItems(gui, player);
        this.addMaterialItems(gui, player, page, search);
        this.ignoreCloseEvents.add(playerId);
        player.openInventory(gui);
        if (this.plugin.isFolia()) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> this.ignoreCloseEvents.remove(playerId), 5L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.ignoreCloseEvents.remove(playerId), 5L);
        }
    }

    private void addNavigationItems(Inventory gui, Player player) {
        Map searchConfig;
        Map filterConfig;
        Map sortConfig;
        Map<String, Object> items = this.materialsManager.getListMaterialsItems();
        UUID playerId = player.getUniqueId();
        if (this.playerPages.getOrDefault(player.getUniqueId(), 1) > 1 && items.containsKey("previous-page")) {
            Object prevSlotObj = items.get("previous-page-slot");
            int prevSlot = this.getIntFromObject(prevSlotObj, 45);
            Map prevConfig = (Map)items.get("previous-page");
            if (prevConfig != null) {
                ItemStack prevItem = this.createNavigationItem(prevConfig, "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                gui.setItem(prevSlot, prevItem);
            }
        }
        if (items.containsKey("sort") && (sortConfig = (Map)items.get("sort")) != null) {
            int sortSlot = this.getIntFromObject(sortConfig.get("slot"), 48);
            String currentSort = this.sortMode.get(playerId);
            ItemStack sortItem = this.createSortFilterItem(sortConfig, "Sort", currentSort);
            gui.setItem(sortSlot, sortItem);
        }
        if (items.containsKey("filter") && (filterConfig = (Map)items.get("filter")) != null) {
            int filterSlot = this.getIntFromObject(filterConfig.get("slot"), 49);
            String currentFilter = this.filterMode.get(playerId);
            ItemStack filterItem = this.createSortFilterItem(filterConfig, "Filter", currentFilter);
            gui.setItem(filterSlot, filterItem);
        }
        if (items.containsKey("search") && (searchConfig = (Map)items.get("search")) != null) {
            int searchSlot = this.getIntFromObject(searchConfig.get("slot"), 50);
            ItemStack searchItem = this.createNavigationItem(searchConfig, "Search");
            gui.setItem(searchSlot, searchItem);
        }
        if (this.playerPages.getOrDefault(player.getUniqueId(), 1) * this.ITEMS_PER_PAGE < this.getFilteredAndSortedItems(player.getUniqueId(), this.searchQuery.get(player.getUniqueId())).size() && items.containsKey("next-page")) {
            Object nextSlotObj = items.get("next-page-slot");
            int nextSlot = this.getIntFromObject(nextSlotObj, 53);
            Map nextConfig = (Map)items.get("next-page");
            if (nextConfig != null) {
                ItemStack nextItem = this.createNavigationItem(nextConfig, "&#00fc88\u0274\u1d07x\u1d1b");
                gui.setItem(nextSlot, nextItem);
            }
        }
    }

    private ItemStack createSortFilterItem(Map<?, ?> config, String defaultName, String currentValue) {
        ItemStack item;
        ItemMeta meta;
        Object loreObj;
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
            catch (IllegalArgumentException materialName) { CoreLog.debug("ListMaterialsGUI", materialName); }
        }
        if (config.containsKey("name")) {
            displayName = config.get("name").toString();
        }
        if (config.containsKey("lore") && (loreObj = config.get("lore")) instanceof List) {
            for (Object line : (List)loreObj) {
                lore.add(line.toString());
            }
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

    private void addMaterialItems(Inventory gui, Player player, int page, String search) {
        String currentSort;
        String currentFilter;
        List<MaterialsManager.SpecialItemEntry> allItems = this.materialsManager.getAllItems();
        UUID playerId = player.getUniqueId();
        List<MaterialsManager.SpecialItemEntry> filteredItems = allItems;
        if (search != null && !search.isEmpty()) {
            String searchLower = search.toLowerCase();
            filteredItems = filteredItems.stream().filter(item -> item.displayName.toLowerCase().contains(searchLower) || item.baseMaterial.name().toLowerCase().contains(searchLower) || item.subType != null && item.subType.toLowerCase().contains(searchLower)).collect(Collectors.toList());
        }
        if ((currentFilter = this.filterMode.get(playerId)) != null && !currentFilter.equals("all")) {
            filteredItems = filteredItems.stream().filter(item -> this.passesFilter((MaterialsManager.SpecialItemEntry)item, currentFilter)).collect(Collectors.toList());
        }
        if ((currentSort = this.sortMode.get(playerId)) != null) {
            switch (currentSort) {
                case "alphabetical_az": {
                    filteredItems.sort((a, b) -> a.displayName.compareToIgnoreCase(b.displayName));
                    break;
                }
                case "alphabetical_za": {
                    filteredItems.sort((a, b) -> b.displayName.compareToIgnoreCase(a.displayName));
                }
            }
        }
        int start = (page - 1) * 45;
        int end = Math.min(start + 45, filteredItems.size());
        if (start >= filteredItems.size() || start < 0) {
            return;
        }
        List<MaterialsManager.SpecialItemEntry> pageItems = filteredItems.subList(start, end);
        for (int i = 0; i < pageItems.size() && i < 45; ++i) {
            MaterialsManager.SpecialItemEntry entry = pageItems.get(i);
            ItemStack item2 = this.createSpecialItemDisplay(entry);
            gui.setItem(i, item2);
        }
    }

    private boolean passesFilter(MaterialsManager.SpecialItemEntry item, String filter) {
        Material material = item.baseMaterial;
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
                return item.type == MaterialsManager.ItemType.POTION || item.type == MaterialsManager.ItemType.TIPPED_ARROW || material == Material.POTION || material == Material.LINGERING_POTION || material == Material.SPLASH_POTION || material == Material.GLASS_BOTTLE;
            }
            case "books": {
                return item.type == MaterialsManager.ItemType.ENCHANTED_BOOK || material == Material.BOOK || material == Material.WRITABLE_BOOK || material == Material.WRITTEN_BOOK || material == Material.ENCHANTED_BOOK || material == Material.KNOWLEDGE_BOOK;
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

    private ItemStack createSpecialItemDisplay(MaterialsManager.SpecialItemEntry entry) {
        ItemStack item = entry.itemStack.clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String displayName = ColorUtils.color("&f" + entry.displayName);
            meta.setDisplayName(displayName);
            ArrayList<String> lore = new ArrayList<String>();
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("%id%", entry.getIdentifier());
            placeholders.put("%price%", String.valueOf(this.materialsManager.getItemPrice(entry)));
            lore.add(this.plugin.getLangManager().getMessageWithoutPrefix("select-material", placeholders));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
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
            catch (IllegalArgumentException materialName) { CoreLog.debug("ListMaterialsGUI", materialName); }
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
    @EventHandler(priority=EventPriority.LOWEST)
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack clickedItem;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        UUID playerId = player.getUniqueId();
        if (this.processingClicks.contains(playerId)) {
            event.setCancelled(true);
            return;
        }
        InventoryView view = event.getView();
        String title = view.getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.materialsManager.getListMaterialsTitle(1);
        baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle));
        if (!strippedTitle.contains(baseTitle = baseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim())) {
            return;
        }
        if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)view.getTopInventory())) {
            event.setCancelled(true);
        }
        if ((clickedItem = event.getCurrentItem()) == null || clickedItem.getType() == Material.AIR) {
            return;
        }
        if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)view.getBottomInventory())) {
            event.setCancelled(true);
            return;
        }
        this.processingClicks.add(playerId);
        try {
            int index;
            List<MaterialsManager.SpecialItemEntry> allItems;
            int start;
            int slot = event.getSlot();
            int currentPage = this.playerPages.getOrDefault(playerId, 1);
            String currentSearch = this.searchQuery.get(playerId);
            Map<String, Object> items = this.materialsManager.getListMaterialsItems();
            int prevSlot = this.getIntFromObject(items.get("previous-page-slot"), 45);
            int sortSlot = this.getIntFromObject(items.get("sort") != null ? ((Map)items.get("sort")).get("slot") : null, 48);
            int filterSlot = this.getIntFromObject(items.get("filter") != null ? ((Map)items.get("filter")).get("slot") : null, 49);
            int searchSlot = this.getIntFromObject(items.get("search") != null ? ((Map)items.get("search")).get("slot") : null, 50);
            int nextSlot = this.getIntFromObject(items.get("next-page-slot"), 53);
            if (slot == prevSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                if (currentPage > 1) {
                    this.openListMaterialsGUI(player, currentPage - 1, currentSearch);
                } else {
                    player.closeInventory();
                    if (this.plugin.isFolia()) {
                        Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> this.orderGUI.openNewOrderGUI(player), 2L);
                    } else {
                        Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.orderGUI.openNewOrderGUI(player), 2L);
                    }
                }
                return;
            }
            if (slot == sortSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                Map sortConfig = (Map)items.get("sort");
                if (sortConfig != null && sortConfig.containsKey("keys")) {
                    String newSort;
                    List keys = (List)sortConfig.get("keys");
                    String currentSort = this.sortMode.get(playerId);
                    int nextIndex = 0;
                    if (currentSort != null) {
                        for (int i = 0; i < keys.size(); ++i) {
                            if (!keys.get(i).toString().equals(currentSort)) continue;
                            nextIndex = (i + 1) % keys.size();
                            break;
                        }
                    }
                    if ((newSort = keys.get(nextIndex).toString()).equals("alphabetical_az") || newSort.equals("alphabetical_za")) {
                        this.sortMode.put(playerId, newSort);
                    } else {
                        this.sortMode.remove(playerId);
                    }
                    this.openListMaterialsGUI(player, 1, currentSearch);
                }
                return;
            }
            if (slot == filterSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                Map filterConfig = (Map)items.get("filter");
                if (filterConfig != null && filterConfig.containsKey("keys")) {
                    List keys = (List)filterConfig.get("keys");
                    String currentFilter = this.filterMode.get(playerId);
                    int nextIndex = 0;
                    if (currentFilter != null) {
                        for (int i = 0; i < keys.size(); ++i) {
                            if (!keys.get(i).toString().equals(currentFilter)) continue;
                            nextIndex = (i + 1) % keys.size();
                            break;
                        }
                    }
                    String newFilter = keys.get(nextIndex).toString();
                    this.filterMode.put(playerId, newFilter);
                    this.openListMaterialsGUI(player, 1, currentSearch);
                }
                return;
            }
            if (slot == searchSlot) {
                boolean useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
                boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
                this.plugin.getSoundManager().playSound(player, "gui-click");
                player.closeInventory();
                if (useSignAPI && this.plugin.getSignManager() != null) {
                    String currentSearchText = this.searchQuery.get(playerId);
                    this.plugin.getSignManager().openSignEditor(player, "item", currentSearchText, (p, input) -> {
                        if (input == null || input.isEmpty()) {
                            this.plugin.getLangManager().sendMessage((Player)p, "chat-input-cancel");
                            this.openListMaterialsGUI((Player)p, 1, null);
                            return;
                        }
                        this.openListMaterialsGUI((Player)p, 1, (String)input);
                    });
                } else if (useChatAPI) {
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("%type%", "search");
                    this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
                    this.searchQuery.remove(playerId);
                    this.searchMode.put(playerId, true);
                } else {
                    this.plugin.getLangManager().sendMessage(player, "error");
                    this.openListMaterialsGUI(player, 1, currentSearch);
                }
                return;
            }
            if (slot == nextSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                List<MaterialsManager.SpecialItemEntry> allItems2 = this.getFilteredAndSortedItems(playerId, currentSearch);
                int totalPages = (int)Math.ceil((double)allItems2.size() / 45.0);
                if (totalPages == 0) {
                    totalPages = 1;
                }
                if (currentPage < totalPages) {
                    this.openListMaterialsGUI(player, currentPage + 1, currentSearch);
                } else {
                    this.plugin.getSoundManager().playSound(player, "error");
                }
                return;
            }
            if (slot >= 0 && slot < 45 && (start = (currentPage - 1) * 45) < (allItems = this.getFilteredAndSortedItems(playerId, currentSearch)).size() && (index = start + slot) < allItems.size()) {
                MaterialsManager.SpecialItemEntry selectedEntry = allItems.get(index);
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.orderGUI.setSelectedMaterial(player, selectedEntry);
                this.searchQuery.remove(playerId);
                this.searchMode.remove(playerId);
                player.closeInventory();
                if (this.plugin.isFolia()) {
                    Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> this.orderGUI.openNewOrderGUI(player), 2L);
                } else {
                    Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.orderGUI.openNewOrderGUI(player), 2L);
                }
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

    private List<MaterialsManager.SpecialItemEntry> getFilteredAndSortedItems(UUID playerId, String search) {
        String currentSort;
        String currentFilter;
        List<MaterialsManager.SpecialItemEntry> allItems = this.materialsManager.getAllItems();
        if (search != null && !search.isEmpty()) {
            String searchLower = search.toLowerCase();
            allItems = allItems.stream().filter(item -> item.displayName.toLowerCase().contains(searchLower) || item.baseMaterial.name().toLowerCase().contains(searchLower) || item.subType != null && item.subType.toLowerCase().contains(searchLower)).collect(Collectors.toList());
        }
        if ((currentFilter = this.filterMode.get(playerId)) != null && !currentFilter.equals("all")) {
            allItems = allItems.stream().filter(item -> this.passesFilter((MaterialsManager.SpecialItemEntry)item, currentFilter)).collect(Collectors.toList());
        }
        if ((currentSort = this.sortMode.get(playerId)) != null) {
            switch (currentSort) {
                case "alphabetical_az": {
                    allItems.sort((a, b) -> a.displayName.compareToIgnoreCase(b.displayName));
                    break;
                }
                case "alphabetical_za": {
                    allItems.sort((a, b) -> b.displayName.compareToIgnoreCase(a.displayName));
                }
            }
        }
        return allItems;
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (!this.searchMode.getOrDefault(playerId, false).booleanValue()) {
            return;
        }
        boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
        if (!useChatAPI) {
            return;
        }
        event.setCancelled(true);
        String message = event.getMessage();
        if (message.equalsIgnoreCase("cancel")) {
            this.searchMode.remove(playerId);
            this.searchQuery.remove(playerId);
            this.plugin.getLangManager().sendMessage(player, "chat-input-cancel");
            this.plugin.getSoundManager().playSound(player, "error");
            if (this.plugin.isFolia()) {
                player.getScheduler().run((Plugin)this.plugin, task -> this.openListMaterialsGUI(player, 1, null), null);
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.openListMaterialsGUI(player, 1, null));
            }
            return;
        }
        String search = message.trim();
        this.searchMode.remove(playerId);
        this.searchQuery.put(playerId, search);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%search%", search);
        this.plugin.getSoundManager().playSound(player, "gui-click");
        if (this.plugin.isFolia()) {
            player.getScheduler().run((Plugin)this.plugin, task -> this.openListMaterialsGUI(player, 1, search), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.openListMaterialsGUI(player, 1, search));
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player)event.getPlayer();
        UUID playerId = player.getUniqueId();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.materialsManager.getListMaterialsTitle(1);
        baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle));
        if (strippedTitle.contains(baseTitle = baseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim()) || strippedTitle.contains("Search:")) {
            if (this.ignoreCloseEvents.contains(playerId)) {
                return;
            }
            this.playerPages.remove(playerId);
            this.processingClicks.remove(playerId);
            this.ignoreCloseEvents.remove(playerId);
            this.searchQuery.remove(playerId);
            this.searchMode.remove(playerId);
        }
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

