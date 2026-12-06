package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.commands.FastBuyToggleCommand;
import exe.gurbaksh.auction.gui.ConfirmPurchaseGUI;
import exe.gurbaksh.auction.gui.MyAuctionsGUI;
import exe.gurbaksh.auction.gui.ShulkerViewGUI;
import exe.gurbaksh.auction.manager.ChatSignManager;
import exe.gurbaksh.auction.manager.GUIManager;
import exe.gurbaksh.auction.manager.LangManager;
import exe.gurbaksh.auction.utils.AuctionItem;
import exe.gurbaksh.core.utils.GuiPagination;
import java.util.ArrayList;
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
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class AuctionGUI
implements Listener {
    private static AuctionGUI INSTANCE;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();
    private final Set<UUID> openGuiPlayers = new HashSet<UUID>();
    private int globalUpdateTaskId = -1;
    private final Map<UUID, GUIManager.SortType> playerSortTypes = new HashMap<UUID, GUIManager.SortType>();
    private final Map<UUID, String> playerFilters = new HashMap<UUID, String>();
    private final Map<UUID, List<AuctionItem>> playerTemporaryViews = new HashMap<UUID, List<AuctionItem>>();
    private final Map<UUID, String> playerTitleSuffix = new HashMap<UUID, String>();
    private static List<Integer> CACHED_AUCTION_SLOTS;
    private static int CACHED_PREVIOUS_SLOT;
    private static int CACHED_NEXT_SLOT;
    private static int CACHED_REFRESH_SLOT;
    private static int CACHED_SORT_SLOT;
    private static int CACHED_FILTER_SLOT;
    private static int CACHED_SEARCH_SLOT;
    private static int CACHED_MY_AUCTIONS_SLOT;
    private static List<String> CACHED_FILTER_OPTIONS;

    public AuctionGUI() {
        INSTANCE = this;
        this.loadCaches();
    }

    private static AuctionGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new AuctionGUI();
        }
        return INSTANCE;
    }

    private void loadCaches() {
        GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
        CACHED_AUCTION_SLOTS = new ArrayList<Integer>(guiManager.getAuctionSlots());
        CACHED_PREVIOUS_SLOT = guiManager.getPreviousPageSlot();
        CACHED_NEXT_SLOT = guiManager.getNextPageSlot();
        CACHED_REFRESH_SLOT = guiManager.getRefreshSlot();
        CACHED_SORT_SLOT = guiManager.getSortSlot();
        CACHED_FILTER_SLOT = guiManager.getFilterSlot();
        CACHED_SEARCH_SLOT = guiManager.getSearchSlot();
        CACHED_MY_AUCTIONS_SLOT = guiManager.getMyAuctionsSlot();
        CACHED_FILTER_OPTIONS = new ArrayList<String>(guiManager.getFilterOptions());
    }

    private String getBaseTitleForCheck() {
        GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
        String rawTitle = guiManager.getGuiConfig().getString("main-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 (Page %current_page%)");
        String noColor = ColorUtils.stripColors((String)ColorUtils.color((String)rawTitle));
        String baseTitle = noColor.replace("%current_page%", "");
        baseTitle = baseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim();
        baseTitle = baseTitle.replaceAll("\\s*[Pp]age\\s*$", "").trim();
        if ((baseTitle = baseTitle.replaceAll("\\s*[Ss]eite\\s*$", "").trim()).isEmpty()) {
            baseTitle = "Auction";
        }
        return baseTitle;
    }

    public static void reloadCaches() {
        CACHED_AUCTION_SLOTS = null;
        CACHED_FILTER_OPTIONS = null;
        if (INSTANCE != null) {
            INSTANCE.loadCaches();
        }
    }

    public static void openAuctionHouse(Player player) {
        AuctionGUI.openAuctionHouse(player, 1);
    }

    public static void openAuctionHouse(Player player, int page) {
        AuctionGUI guiInstance = AuctionGUI.getInstance();
        guiInstance.openGUI(player, page);
    }

    public static void openAuctionHouseFiltered(Player player, List<AuctionItem> auctions, int page, String titleSuffix) {
        AuctionGUI guiInstance = AuctionGUI.getInstance();
        guiInstance.playerTemporaryViews.put(player.getUniqueId(), new ArrayList<AuctionItem>(auctions));
        if (titleSuffix != null) {
            guiInstance.playerTitleSuffix.put(player.getUniqueId(), titleSuffix);
        }
        guiInstance.openGUI(player, page);
    }

    private void openGUI(Player player, int page) {
        AuctionHouse plugin = AuctionHouse.getInstance();
        GUIManager guiManager = plugin.getGuiManager();
        GUIManager.SortType sortType = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
        List<AuctionItem> allAuctions = this.getFilteredAndSortedAuctions(player, sortType);
        int itemsPerPage = CACHED_AUCTION_SLOTS.size();
        int totalPages = Math.max(1, (int)Math.ceil((double)allAuctions.size() / (double)itemsPerPage));
        page = Math.max(1, Math.min(page, totalPages));
        this.playerPages.put(player.getUniqueId(), page);
        String title = guiManager.getMainGUITitle(page);
        Inventory gui = Bukkit.createInventory(null, (int)guiManager.getMainGUISize(), (String)title);
        int startIndex = (page - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, allAuctions.size());
        for (int i = startIndex; i < endIndex; ++i) {
            int slotIndex = i - startIndex;
            if (slotIndex >= CACHED_AUCTION_SLOTS.size()) continue;
            AuctionItem auction = allAuctions.get(i);
            int targetSlot = CACHED_AUCTION_SLOTS.get(slotIndex);
            if (targetSlot < 0 || targetSlot >= gui.getSize()) continue;
            gui.setItem(targetSlot, guiManager.createAuctionItem(auction));
        }
        gui.setItem(CACHED_PREVIOUS_SLOT, GuiPagination.previous(guiManager.getPreviousPageItem(), page));
        gui.setItem(CACHED_REFRESH_SLOT, guiManager.getRefreshItem(player));
        gui.setItem(CACHED_NEXT_SLOT, GuiPagination.next(guiManager.getNextPageItem(), page, totalPages));
        gui.setItem(CACHED_SORT_SLOT, guiManager.getSortItem(sortType));
        String currentFilter = this.playerFilters.getOrDefault(player.getUniqueId(), "All");
        gui.setItem(CACHED_FILTER_SLOT, guiManager.getFilterItem(currentFilter));
        gui.setItem(CACHED_SEARCH_SLOT, guiManager.getSearchItem());
        gui.setItem(CACHED_MY_AUCTIONS_SLOT, guiManager.getMyAuctionsItem(player));
        player.openInventory(gui);
        this.openGuiPlayers.add(player.getUniqueId());
        this.ensureGlobalAutoUpdateTask();
    }

    private List<AuctionItem> getFilteredAndSortedAuctions(Player player, GUIManager.SortType sortType) {
        List<AuctionItem> auctions = this.playerTemporaryViews.containsKey(player.getUniqueId()) ? new ArrayList(this.playerTemporaryViews.get(player.getUniqueId())) : new ArrayList<AuctionItem>(AuctionHouse.getInstance().getAuctionManager().getActiveAuctions());
        String filter = this.playerFilters.get(player.getUniqueId());
        if (filter != null && !filter.equals("All")) {
            auctions = this.filterAuctions(auctions, filter);
        }
        switch (sortType) {
            case NEWEST: {
                auctions.sort((a1, a2) -> Long.compare(a2.getCreateTime(), a1.getCreateTime()));
                break;
            }
            case OLDEST: {
                auctions.sort((a1, a2) -> Long.compare(a1.getCreateTime(), a2.getCreateTime()));
                break;
            }
            case CHEAPEST: {
                auctions.sort((a1, a2) -> Double.compare(a1.getPrice(), a2.getPrice()));
                break;
            }
            case PRICIEST: {
                auctions.sort((a1, a2) -> Double.compare(a2.getPrice(), a1.getPrice()));
            }
        }
        return auctions;
    }

    private List<AuctionItem> filterAuctions(List<AuctionItem> auctions, String filter) {
        String filterLower;
        switch (filterLower = filter.toLowerCase()) {
            case "blocks": {
                return auctions.stream().filter(auction -> auction.getItemStack().getType().isBlock()).collect(Collectors.toList());
            }
            case "tools": {
                return auctions.stream().filter(auction -> this.isTool(auction.getItemStack().getType())).collect(Collectors.toList());
            }
            case "food": {
                return auctions.stream().filter(auction -> auction.getItemStack().getType().isEdible()).collect(Collectors.toList());
            }
            case "combat": {
                return auctions.stream().filter(auction -> this.isCombatItem(auction.getItemStack().getType())).collect(Collectors.toList());
            }
            case "potions": {
                return auctions.stream().filter(auction -> {
                    Material material = auction.getItemStack().getType();
                    return material == Material.POTION || material == Material.LINGERING_POTION || material == Material.SPLASH_POTION || material.name().contains("TIPPED_ARROW");
                }).collect(Collectors.toList());
            }
            case "books": {
                return auctions.stream().filter(auction -> {
                    Material material = auction.getItemStack().getType();
                    return material == Material.BOOK || material == Material.WRITABLE_BOOK || material == Material.WRITTEN_BOOK || material == Material.ENCHANTED_BOOK;
                }).collect(Collectors.toList());
            }
            case "ingredients": {
                return auctions.stream().filter(auction -> this.isIngredient(auction.getItemStack().getType())).collect(Collectors.toList());
            }
            case "utilities": {
                return auctions.stream().filter(auction -> this.isUtility(auction.getItemStack().getType())).collect(Collectors.toList());
            }
        }
        return auctions;
    }

    private boolean isTool(Material material) {
        String name = material.name();
        return name.contains("PICKAXE") || name.contains("AXE") || name.contains("SHOVEL") || name.contains("HOE") || name.contains("SWORD") || name.contains("SHEARS") || name.contains("FISHING_ROD") || name.contains("FLINT_AND_STEEL");
    }

    private boolean isCombatItem(Material material) {
        String name = material.name();
        return name.contains("SWORD") || name.contains("BOW") || name.contains("CROSSBOW") || name.contains("TRIDENT") || name.contains("SHIELD") || name.contains("ARMOR") || name.contains("HELMET") || name.contains("CHESTPLATE") || name.contains("LEGGINGS") || name.contains("BOOTS");
    }

    private boolean isIngredient(Material material) {
        String name = material.name();
        return name.contains("SUGAR") || name.contains("BLAZE") || name.contains("ENDER") || name.contains("EYE") || name.contains("PEARL") || name.contains("GHAST") || name.contains("GUNPOWDER") || name.contains("REDSTONE") || name.contains("GLOWSTONE") || name.contains("SPIDER_EYE") || name.contains("FERMENTED") || name.contains("MAGMA") || name.contains("SLIME") || name.contains("PRISMARINE");
    }

    private boolean isUtility(Material material) {
        String name = material.name();
        return name.contains("CHEST") || name.contains("BARREL") || name.contains("SHULKER") || name.contains("FURNACE") || name.contains("CRAFTING") || name.contains("WORKBENCH") || name.contains("ANVIL") || name.contains("ENCHANTING") || name.contains("TABLE") || name.contains("BEACON") || name.contains("HOPPER") || name.contains("DROPPER") || name.contains("DISPENSER") || name.contains("RAIL") || name.contains("MINECART") || name.contains("BOAT") || name.contains("BED");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isAuctionGUI(event.getView().getTitle())) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getCurrentItem() == null) {
            return;
        }
        if (!event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
            return;
        }
        this.handleButtonClick(player, event.getSlot(), event.isLeftClick(), event.isRightClick());
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (!this.isAuctionGUI(event.getView().getTitle())) {
            return;
        }
        event.setCancelled(true);
    }

    private boolean isAuctionGUI(String title) {
        String baseTitle;
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        if (stripped.startsWith(baseTitle = this.getBaseTitleForCheck())) {
            return true;
        }
        return stripped.contains(baseTitle);
    }

    private boolean isShulkerBox(Material material) {
        return material.name().contains("SHULKER_BOX");
    }

    private void handleButtonClick(Player player, int clickedSlot, boolean isLeftClick, boolean isRightClick) {
        AuctionHouse plugin = AuctionHouse.getInstance();
        int currentPage = this.playerPages.getOrDefault(player.getUniqueId(), 1);
        if (clickedSlot == CACHED_PREVIOUS_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            int newPage = Math.max(1, currentPage - 1);
            if (newPage != currentPage) {
                this.openGUI(player, newPage);
            }
            return;
        }
        if (clickedSlot == CACHED_NEXT_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            GUIManager.SortType currentSort = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
            List<AuctionItem> allAuctions = this.getFilteredAndSortedAuctions(player, currentSort);
            int totalPages = Math.max(1, (int)Math.ceil((double)allAuctions.size() / (double)CACHED_AUCTION_SLOTS.size()));
            int newPage = Math.min(totalPages, currentPage + 1);
            if (newPage != currentPage) {
                this.openGUI(player, newPage);
            }
            return;
        }
        if (clickedSlot == CACHED_REFRESH_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            this.refreshCurrentGUI(player, currentPage);
            return;
        }
        if (clickedSlot == CACHED_SORT_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            GUIManager.SortType currentSort = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
            this.playerSortTypes.put(player.getUniqueId(), switch (currentSort) {
                case GUIManager.SortType.PRICIEST -> GUIManager.SortType.CHEAPEST;
                case GUIManager.SortType.CHEAPEST -> GUIManager.SortType.OLDEST;
                case GUIManager.SortType.OLDEST -> GUIManager.SortType.NEWEST;
                case GUIManager.SortType.NEWEST -> GUIManager.SortType.PRICIEST;
                default -> GUIManager.SortType.NEWEST;
            });
            this.openGUI(player, 1);
            return;
        }
        if (clickedSlot == CACHED_FILTER_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            String currentFilter = this.playerFilters.getOrDefault(player.getUniqueId(), "All");
            int currentIndex = CACHED_FILTER_OPTIONS.indexOf(currentFilter);
            int nextIndex = (currentIndex + 1) % CACHED_FILTER_OPTIONS.size();
            String nextFilter = CACHED_FILTER_OPTIONS.get(nextIndex);
            if (nextFilter.equals("All")) {
                this.playerFilters.remove(player.getUniqueId());
            } else {
                this.playerFilters.put(player.getUniqueId(), nextFilter);
            }
            if (this.playerTemporaryViews.containsKey(player.getUniqueId())) {
                this.playerTemporaryViews.remove(player.getUniqueId());
                this.playerTitleSuffix.remove(player.getUniqueId());
            }
            this.openGUI(player, 1);
            return;
        }
        if (clickedSlot == CACHED_SEARCH_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            player.closeInventory();
            ChatSignManager chatSignManager = AuctionHouse.getInstance().getChatSignManager();
            chatSignManager.openSearch(player, searchTerm -> AuctionHouse.getInstance().runAsync(() -> {
                List<AuctionItem> results = AuctionHouse.getInstance().getAuctionManager().searchAuctions((String)searchTerm);
                AuctionHouse.getInstance().runForPlayer(player, () -> {
                    if (results == null || results.isEmpty()) {
                        player.sendMessage(AuctionHouse.getInstance().getLangManager().getItemNotFound());
                        AuctionGUI.openAuctionHouse(player, 1);
                    } else {
                        AuctionGUI.openAuctionHouseFiltered(player, results, 1, null);
                    }
                });
            }));
            return;
        }
        if (clickedSlot == CACHED_MY_AUCTIONS_SLOT) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            MyAuctionsGUI.openMyAuctions(player);
            return;
        }
        if (CACHED_AUCTION_SLOTS.contains(clickedSlot)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            GUIManager.SortType currentSort = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
            List<AuctionItem> auctions = this.getFilteredAndSortedAuctions(player, currentSort);
            int itemsPerPage = CACHED_AUCTION_SLOTS.size();
            int startIndex = (currentPage - 1) * itemsPerPage;
            for (int i = 0; i < CACHED_AUCTION_SLOTS.size(); ++i) {
                if (CACHED_AUCTION_SLOTS.get(i) != clickedSlot) continue;
                int auctionIndex = startIndex + i;
                if (auctionIndex < auctions.size()) {
                    AuctionItem auction = auctions.get(auctionIndex);
                    ItemStack auctionItem = auction.getItemStack();
                    if (this.isShulkerBox(auctionItem.getType()) && isRightClick) {
                        ShulkerViewGUI.openShulkerView(player, auctionItem);
                        return;
                    }
                    if (auction.getSellerUUID().equals(player.getUniqueId())) {
                        LangManager lang = AuctionHouse.getInstance().getLangManager();
                        AuctionHouse.getInstance().runForPlayer(player, () -> {
                            HashMap leftover = player.getInventory().addItem(new ItemStack[]{auction.getItemStack()});
                            if (!leftover.isEmpty()) {
                                player.getWorld().dropItem(player.getLocation(), auction.getItemStack());
                                player.sendMessage(lang.getInventoryFull());
                                AuctionHouse.getInstance().playConfiguredSound(player, "sounds.inventory-full-sound");
                            }
                        });
                        AuctionHouse.getInstance().getAuctionManager().removeAuction(auction);
                        player.sendMessage(lang.getAuctionRemoved());
                        player.closeInventory();
                        AuctionHouse.getInstance().runLater(() -> {
                            if (this.playerTemporaryViews.containsKey(player.getUniqueId())) {
                                this.playerTemporaryViews.remove(player.getUniqueId());
                                this.playerTitleSuffix.remove(player.getUniqueId());
                            }
                            this.openGUI(player, currentPage);
                        }, 5L);
                        return;
                    }
                    if (isLeftClick) {
                        player.closeInventory();
                        if (FastBuyToggleCommand.isFastBuyEnabled(player)) {
                            AuctionHouse.getInstance().runLater(() -> AuctionHouse.getInstance().getAuctionManager().buyAuction(player, auction), 2L);
                        } else {
                            AuctionHouse.getInstance().runLater(() -> ConfirmPurchaseGUI.openConfirmPurchase(player, auction, currentPage), 2L);
                        }
                    }
                }
                return;
            }
        }
    }

    private void refreshCurrentGUI(Player player, int currentPage) {
        int i;
        Inventory currentInv = player.getOpenInventory().getTopInventory();
        if (currentInv == null) {
            return;
        }
        GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
        GUIManager.SortType sortType = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
        List<AuctionItem> allAuctions = this.getFilteredAndSortedAuctions(player, sortType);
        int itemsPerPage = CACHED_AUCTION_SLOTS.size();
        int startIndex = (currentPage - 1) * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, allAuctions.size());
        for (i = startIndex; i < endIndex; ++i) {
            int slotIndex = i - startIndex;
            if (slotIndex >= CACHED_AUCTION_SLOTS.size()) continue;
            AuctionItem auction = allAuctions.get(i);
            int targetSlot = CACHED_AUCTION_SLOTS.get(slotIndex);
            if (targetSlot < 0 || targetSlot >= currentInv.getSize()) continue;
            ItemStack newItem = guiManager.createAuctionItem(auction);
            ItemStack oldItem = currentInv.getItem(targetSlot);
            if (this.isSameAuctionDisplay(oldItem, newItem)) continue;
            currentInv.setItem(targetSlot, newItem);
        }
        for (i = endIndex - startIndex; i < CACHED_AUCTION_SLOTS.size(); ++i) {
            int targetSlot = CACHED_AUCTION_SLOTS.get(i);
            if (targetSlot < 0 || targetSlot >= currentInv.getSize() || currentInv.getItem(targetSlot) == null) continue;
            currentInv.setItem(targetSlot, null);
        }
    }

    private boolean isSameAuctionDisplay(ItemStack oldItem, ItemStack newItem) {
        if (oldItem == null || newItem == null) {
            return false;
        }
        if (oldItem.getType() != newItem.getType()) {
            return false;
        }
        return oldItem.getAmount() == newItem.getAmount();
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        String inventoryTitle = event.getView().getTitle();
        if (this.isAuctionGUI(inventoryTitle)) {
            this.openGuiPlayers.remove(player.getUniqueId());
            if (this.openGuiPlayers.isEmpty()) {
                this.cancelGlobalAutoUpdateTask();
            }
            this.playerTemporaryViews.remove(player.getUniqueId());
            this.playerTitleSuffix.remove(player.getUniqueId());
        }
    }

    private void ensureGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            return;
        }
        int updateTicks = AuctionHouse.getInstance().getGuiManager().getAutoUpdateTicks();
        if (updateTicks <= 0) {
            return;
        }
        this.globalUpdateTaskId = AuctionHouse.getInstance().runTimer(() -> {
            if (this.openGuiPlayers.isEmpty()) {
                this.cancelGlobalAutoUpdateTask();
                return;
            }
            ArrayList<UUID> players = new ArrayList<UUID>(this.openGuiPlayers);
            for (UUID uuid : players) {
                Player p = AuctionHouse.getInstance().getServer().getPlayer(uuid);
                if (p == null || !p.isOnline()) {
                    this.openGuiPlayers.remove(uuid);
                    continue;
                }
                if (p.getOpenInventory() == null) continue;
                if (!this.isAuctionGUI(p.getOpenInventory().getTitle())) {
                    this.openGuiPlayers.remove(uuid);
                    continue;
                }
                int currentPage = this.playerPages.getOrDefault(uuid, 1);
                AuctionHouse.getInstance().runForPlayer(p, () -> this.refreshCurrentGUI(p, currentPage));
            }
        }, updateTicks, updateTicks);
    }

    private void cancelGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            AuctionHouse.getInstance().cancelTask(this.globalUpdateTaskId);
            this.globalUpdateTaskId = -1;
        }
    }

    static {
        CACHED_AUCTION_SLOTS = null;
        CACHED_PREVIOUS_SLOT = -1;
        CACHED_NEXT_SLOT = -1;
        CACHED_REFRESH_SLOT = -1;
        CACHED_SORT_SLOT = -1;
        CACHED_FILTER_SLOT = -1;
        CACHED_SEARCH_SLOT = -1;
        CACHED_MY_AUCTIONS_SLOT = -1;
        CACHED_FILTER_OPTIONS = null;
    }
}

