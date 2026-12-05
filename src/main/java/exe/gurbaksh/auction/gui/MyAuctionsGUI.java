package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.TransactionsGUI;
import exe.gurbaksh.auction.manager.GUIManager;
import exe.gurbaksh.auction.manager.LangManager;
import exe.gurbaksh.auction.utils.AuctionItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class MyAuctionsGUI
implements Listener {
    private static MyAuctionsGUI INSTANCE;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();
    private final Set<UUID> openGuiPlayers = new HashSet<UUID>();
    private final Map<UUID, GUIManager.SortType> playerSortTypes = new HashMap<UUID, GUIManager.SortType>();
    private int globalUpdateTaskId = -1;
    private final NamespacedKey auctionIdKey;

    public MyAuctionsGUI() {
        INSTANCE = this;
        this.auctionIdKey = new NamespacedKey((Plugin)AuctionHouse.getInstance(), "auction_id");
    }

    private static MyAuctionsGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new MyAuctionsGUI();
        }
        return INSTANCE;
    }

    public static void openMyAuctions(Player player) {
        MyAuctionsGUI.openMyAuctions(player, 1);
    }

    public static void openMyAuctions(Player player, int page) {
        MyAuctionsGUI guiInstance = MyAuctionsGUI.getInstance();
        guiInstance.openGUI(player, page);
    }

    private void openGUI(Player player, int page) {
        ItemStack transactionsItem;
        GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
        FileConfiguration myItemsConfig = guiManager.getMyItemsGuiConfig();
        List<AuctionItem> myAuctions = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(player.getUniqueId());
        List<Integer> auctionSlots = this.getMyItemsSlotsFromConfig();
        int itemsPerPage = auctionSlots.size();
        int totalPages = Math.max(1, (int)Math.ceil((double)myAuctions.size() / (double)itemsPerPage));
        page = Math.max(1, Math.min(page, totalPages));
        this.playerPages.put(player.getUniqueId(), page);
        String title = myItemsConfig.getString("my-items-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 -> Your Items");
        title = title.replace("%current_page%", String.valueOf(page)).replace("%total_pages%", String.valueOf(totalPages));
        int size = myItemsConfig.getInt("my-items-gui.size", 27);
        Inventory gui = Bukkit.createInventory(null, (int)size, (String)ColorUtils.color(title));
        GUIManager.SortType sortType = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
        myAuctions = this.getSortedAuctions(myAuctions, sortType);
        int startIndex = (page - 1) * itemsPerPage;
        for (int i = 0; i < auctionSlots.size(); ++i) {
            int targetSlot;
            int auctionIndex = startIndex + i;
            if (auctionIndex >= myAuctions.size() || (targetSlot = auctionSlots.get(i).intValue()) < 0 || targetSlot >= gui.getSize()) continue;
            AuctionItem auction = myAuctions.get(auctionIndex);
            ItemStack displayItem = guiManager.createAuctionItem(auction);
            ItemMeta meta = displayItem.getItemMeta();
            meta.getPersistentDataContainer().set(this.auctionIdKey, PersistentDataType.STRING, (Object)auction.getAuctionId().toString());
            displayItem.setItemMeta(meta);
            gui.setItem(targetSlot, displayItem);
        }
        ItemStack infoItem = this.createInfoItem(myItemsConfig);
        if (infoItem != null) {
            gui.setItem(myItemsConfig.getInt("items.info.slot", 0), infoItem);
        }
        if ((transactionsItem = this.createTransactionsItem(myItemsConfig)) != null) {
            gui.setItem(myItemsConfig.getInt("items.transactions.slot", 26), transactionsItem);
        }
        player.openInventory(gui);
        this.openGuiPlayers.add(player.getUniqueId());
        this.ensureGlobalAutoUpdateTask();
    }

    private List<Integer> getMyItemsSlotsFromConfig() {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        FileConfiguration config = AuctionHouse.getInstance().getGuiManager().getMyItemsGuiConfig();
        List slotsList = config.getList("my-items-gui.my-items-slots");
        if (slotsList != null) {
            for (Object obj : slotsList) {
                String slotStr;
                if (obj instanceof Integer) {
                    slots.add((Integer)obj);
                    continue;
                }
                if (!(obj instanceof String) || !(slotStr = (String)obj).contains("-")) continue;
                String[] range = slotStr.split("-");
                try {
                    int start = Integer.parseInt(range[0].trim());
                    int end = Integer.parseInt(range[1].trim());
                    for (int i = start; i <= end; ++i) {
                        slots.add(i);
                    }
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("MyAuctionsGUI", numberFormatException); }
            }
        }
        Collections.sort(slots);
        return slots;
    }

    private ItemStack createInfoItem(FileConfiguration config) {
        String path = "items.info";
        String materialName = config.getString(path + ".material", "PAPER");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.PAPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = config.getString(path + ".name", "&#00fc88Sell Item");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : config.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createTransactionsItem(FileConfiguration config) {
        String path = "items.transactions";
        String materialName = config.getString(path + ".material", "WRITABLE_BOOK");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.WRITABLE_BOOK;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = config.getString(path + ".name", "&#00fc88\u1d1b\u0280\u1d00\u0274\ua731\u1d00\u1d04\u1d1b\u026a\u1d0f\u0274\ua731");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : config.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isMyAuctionsGUI(String title) {
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        String baseTitle = ColorUtils.stripColors((String)ColorUtils.color(AuctionHouse.getInstance().getGuiManager().getMyItemsGuiConfig().getString("my-items-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 -> Your Items")));
        return stripped.startsWith(baseTitle);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        ItemMeta meta;
        String auctionIdStr;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isMyAuctionsGUI(event.getView().getTitle())) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getCurrentItem() == null) {
            return;
        }
        if (!event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
            return;
        }
        int clickedSlot = event.getSlot();
        ItemStack clickedItem = event.getCurrentItem();
        FileConfiguration config = AuctionHouse.getInstance().getGuiManager().getMyItemsGuiConfig();
        if (clickedSlot == config.getInt("items.transactions.slot", 26)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            player.closeInventory();
            AuctionHouse.getInstance().runLater(() -> TransactionsGUI.openTransactions(player), 2L);
            return;
        }
        if (clickedSlot == config.getInt("items.info.slot", 0)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            return;
        }
        if (clickedItem.hasItemMeta() && (auctionIdStr = (String)(meta = clickedItem.getItemMeta()).getPersistentDataContainer().get(this.auctionIdKey, PersistentDataType.STRING)) != null) {
            try {
                UUID auctionId = UUID.fromString(auctionIdStr);
                AuctionItem auction = AuctionHouse.getInstance().getAuctionManager().getAuctionById(auctionId);
                if (auction == null) {
                    auction = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctionById(player.getUniqueId(), auctionId);
                }
                if (auction != null && event.isLeftClick()) {
                    int currentPage = this.playerPages.getOrDefault(player.getUniqueId(), 1);
                    this.removeAuction(player, auction, currentPage, event.getView().getTopInventory());
                } else if (auction == null) {
                    player.closeInventory();
                    AuctionHouse.getInstance().runLater(() -> this.openGUI(player, 1), 5L);
                }
            }
            catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("MyAuctionsGUI", illegalArgumentException); }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (this.isMyAuctionsGUI(event.getView().getTitle())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        String inventoryTitle = event.getView().getTitle();
        if (this.isMyAuctionsGUI(inventoryTitle)) {
            this.openGuiPlayers.remove(player.getUniqueId());
            if (this.openGuiPlayers.isEmpty()) {
                this.cancelGlobalAutoUpdateTask();
            }
            this.playerPages.remove(player.getUniqueId());
        }
    }

    private void removeAuction(Player player, AuctionItem auction, int currentPage, Inventory currentInventory) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        String itemDisplayName = lang.formatItemName(auction.getItemStack());
        AuctionHouse.getInstance().runForPlayer(player, () -> {
            HashMap leftover = player.getInventory().addItem(new ItemStack[]{auction.getItemStack()});
            if (!leftover.isEmpty()) {
                player.getWorld().dropItem(player.getLocation(), auction.getItemStack());
                player.sendMessage(lang.getInventoryFull());
                AuctionHouse.getInstance().playConfiguredSound(player, "sounds.inventory-full-sound");
            } else {
                player.sendMessage(lang.getItemReturned(itemDisplayName));
            }
        });
        AuctionHouse.getInstance().getAuctionManager().removeAuction(auction);
        this.refreshGUI(player, currentPage, currentInventory);
    }

    private void refreshGUI(Player player, int page, Inventory currentInventory) {
        GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
        FileConfiguration myItemsConfig = guiManager.getMyItemsGuiConfig();
        List<AuctionItem> myAuctions = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(player.getUniqueId());
        List<Integer> auctionSlots = this.getMyItemsSlotsFromConfig();
        int itemsPerPage = auctionSlots.size();
        int totalPages = Math.max(1, (int)Math.ceil((double)myAuctions.size() / (double)itemsPerPage));
        if (page > totalPages && totalPages > 0) {
            page = totalPages;
            this.playerPages.put(player.getUniqueId(), page);
        }
        GUIManager.SortType sortType = this.playerSortTypes.getOrDefault(player.getUniqueId(), GUIManager.SortType.NEWEST);
        myAuctions = this.getSortedAuctions(myAuctions, sortType);
        for (int slot : auctionSlots) {
            if (slot < 0 || slot >= currentInventory.getSize()) continue;
            currentInventory.setItem(slot, null);
        }
        int startIndex = (page - 1) * itemsPerPage;
        for (int i = 0; i < auctionSlots.size(); ++i) {
            int targetSlot;
            int auctionIndex = startIndex + i;
            if (auctionIndex >= myAuctions.size() || (targetSlot = auctionSlots.get(i).intValue()) < 0 || targetSlot >= currentInventory.getSize()) continue;
            AuctionItem auction = myAuctions.get(auctionIndex);
            ItemStack displayItem = guiManager.createAuctionItem(auction);
            ItemMeta meta = displayItem.getItemMeta();
            meta.getPersistentDataContainer().set(this.auctionIdKey, PersistentDataType.STRING, (Object)auction.getAuctionId().toString());
            displayItem.setItemMeta(meta);
            currentInventory.setItem(targetSlot, displayItem);
        }
        String newTitle = myItemsConfig.getString("my-items-gui.title", "&8\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 -> Your Items");
        newTitle = newTitle.replace("%current_page%", String.valueOf(page)).replace("%total_pages%", String.valueOf(totalPages));
        try {
            currentInventory.getViewers().forEach(viewer -> {
                if (!(viewer instanceof Player) || viewer.equals((Object)player)) {
                    // empty if block
                }
            });
        }
        catch (Exception exception) { CoreLog.warn("MyAuctionsGUI", exception); }
    }

    private void ensureGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            return;
        }
        int updateTicks = AuctionHouse.getInstance().getGuiManager().getMyItemsAutoUpdateTicks();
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
                if (!this.isMyAuctionsGUI(p.getOpenInventory().getTitle())) {
                    this.openGuiPlayers.remove(uuid);
                    continue;
                }
                int currentPage = this.playerPages.getOrDefault(uuid, 1);
                Inventory currentInv = p.getOpenInventory().getTopInventory();
                AuctionHouse.getInstance().runForPlayer(p, () -> this.refreshGUI(p, currentPage, currentInv));
            }
        }, updateTicks, updateTicks);
    }

    private void cancelGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            AuctionHouse.getInstance().cancelTask(this.globalUpdateTaskId);
            this.globalUpdateTaskId = -1;
        }
    }

    private List<AuctionItem> getSortedAuctions(List<AuctionItem> auctions, GUIManager.SortType sortType) {
        ArrayList<AuctionItem> result = new ArrayList<AuctionItem>(auctions);
        switch (sortType) {
            case NEWEST: {
                result.sort((a1, a2) -> Long.compare(a2.getCreateTime(), a1.getCreateTime()));
                break;
            }
            case OLDEST: {
                result.sort((a1, a2) -> Long.compare(a1.getCreateTime(), a2.getCreateTime()));
                break;
            }
            case CHEAPEST: {
                result.sort((a1, a2) -> Double.compare(a1.getPrice(), a2.getPrice()));
                break;
            }
            case PRICIEST: {
                result.sort((a1, a2) -> Double.compare(a2.getPrice(), a1.getPrice()));
            }
        }
        return result;
    }
}

