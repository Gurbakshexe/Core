package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.AuctionGUI;
import exe.gurbaksh.auction.manager.ConfigManager;
import exe.gurbaksh.auction.manager.Eco;
import java.io.File;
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
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ConfirmListingGUI
implements Listener {
    private static ConfirmListingGUI INSTANCE;
    private final Map<UUID, ListingData> pendingListings = new HashMap<UUID, ListingData>();
    private final Set<UUID> processingListings = Collections.synchronizedSet(new HashSet());
    private FileConfiguration confirmConfig;
    private File confirmFile;
    private List<Integer> cachedConfirmSlots = null;
    private List<Integer> cachedCancelSlots = null;
    private String cachedGuiTitle = null;
    private String cachedStrippedGuiTitle = null;
    private ItemStack cachedConfirmItem = null;
    private ItemStack cachedCancelItem = null;
    private List<String> cachedItemLore = null;
    private int cachedItemSlot = -1;
    private int cachedGuiSize = -1;

    public ConfirmListingGUI() {
        INSTANCE = this;
        this.setupConfirmConfig();
        this.loadCaches();
    }

    private void setupConfirmConfig() {
        File dataFolder = AuctionHouse.getInstance().getDataFolder();
        File guiFolder = new File(dataFolder, "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.confirmFile = new File(guiFolder, "confirm.listing.gui.yml");
        if (!this.confirmFile.exists()) {
            if (AuctionHouse.getInstance().getResource("gui/confirm.listing.gui.yml") != null) {
                AuctionHouse.getInstance().saveResource("gui/confirm.listing.gui.yml", false);
            } else if (AuctionHouse.getInstance().getResource("confirm.listing.gui.yml") != null) {
                AuctionHouse.getInstance().saveResource("confirm.listing.gui.yml", false);
            }
        }
        this.confirmConfig = YamlConfiguration.loadConfiguration((File)this.confirmFile);
    }

    private void loadCaches() {
        if (this.confirmConfig == null) {
            return;
        }
        this.cachedConfirmSlots = new ArrayList<Integer>(this.confirmConfig.getIntegerList("confirm.slot"));
        this.cachedCancelSlots = new ArrayList<Integer>(this.confirmConfig.getIntegerList("cancel.slot"));
        this.cachedGuiTitle = ColorUtils.color(this.confirmConfig.getString("confirm-listing-gui.title", "&8\u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d \u029f\u026a\ua731\u1d1b\u026a\u0274\u0262"));
        this.cachedStrippedGuiTitle = ColorUtils.stripColors((String)this.cachedGuiTitle);
        this.cachedGuiSize = this.confirmConfig.getInt("confirm-listing-gui.size", 27);
        this.cachedItemSlot = this.confirmConfig.getInt("item.slot", 13);
        this.cachedItemLore = new ArrayList<String>(this.confirmConfig.getStringList("item.lore"));
        this.cachedConfirmItem = this.createConfirmItemFromConfig();
        this.cachedCancelItem = this.createCancelItemFromConfig();
    }

    public void reloadConfig() {
        this.confirmConfig = YamlConfiguration.loadConfiguration((File)this.confirmFile);
        this.loadCaches();
    }

    private static ConfirmListingGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ConfirmListingGUI();
        }
        return INSTANCE;
    }

    public static void openConfirmListing(Player player, ItemStack item, double price) {
        ConfirmListingGUI guiInstance = ConfirmListingGUI.getInstance();
        guiInstance.openGUI(player, item, price);
    }

    private void openGUI(Player player, ItemStack item, double price) {
        this.pendingListings.put(player.getUniqueId(), new ListingData(item, price));
        Inventory gui = Bukkit.createInventory(null, (int)this.cachedGuiSize, (String)this.cachedGuiTitle);
        for (int slot : this.cachedConfirmSlots) {
            if (slot < 0 || slot >= gui.getSize()) continue;
            gui.setItem(slot, this.cachedConfirmItem);
        }
        if (this.cachedItemSlot >= 0 && this.cachedItemSlot < gui.getSize()) {
            gui.setItem(this.cachedItemSlot, this.createItemDisplayItem(item, price));
        }
        for (int slot : this.cachedCancelSlots) {
            if (slot < 0 || slot >= gui.getSize()) continue;
            gui.setItem(slot, this.cachedCancelItem);
        }
        player.openInventory(gui);
    }

    private ItemStack createConfirmItemFromConfig() {
        String materialName;
        Material material;
        if (this.confirmConfig == null) {
            this.setupConfirmConfig();
        }
        if ((material = Material.getMaterial((String)(materialName = this.confirmConfig.getString("confirm.material", "LIME_STAINED_GLASS_PANE")))) == null) {
            material = Material.LIME_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.confirmConfig.getString("confirm.name", "&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.confirmConfig.getStringList("confirm.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCancelItemFromConfig() {
        String materialName;
        Material material;
        if (this.confirmConfig == null) {
            this.setupConfirmConfig();
        }
        if ((material = Material.getMaterial((String)(materialName = this.confirmConfig.getString("cancel.material", "RED_STAINED_GLASS_PANE")))) == null) {
            material = Material.RED_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.confirmConfig.getString("cancel.name", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.confirmConfig.getStringList("cancel.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createItemDisplayItem(ItemStack originalItem, double price) {
        ItemStack displayItem = originalItem.clone();
        ItemMeta meta = displayItem.getItemMeta();
        if (!this.cachedItemLore.isEmpty()) {
            ArrayList<String> formattedLore = new ArrayList<String>();
            if (meta.hasLore()) {
                formattedLore.addAll(meta.getLore());
                if (!this.cachedItemLore.isEmpty()) {
                    formattedLore.add("");
                }
            }
            for (String line : this.cachedItemLore) {
                String formatted = line.replace("%price%", Eco.format(price, true)).replace("%amount%", String.valueOf(displayItem.getAmount()));
                formattedLore.add(ColorUtils.color(formatted));
            }
            meta.setLore(formattedLore);
        }
        displayItem.setItemMeta(meta);
        return displayItem;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isConfirmListingGUI(event.getView().getTitle())) {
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
        if (this.cachedConfirmSlots.contains(clickedSlot)) {
            this.handleConfirmListing(player);
            return;
        }
        if (this.cachedCancelSlots.contains(clickedSlot)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            this.handleCancelListing(player);
            return;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (this.isConfirmListingGUI(event.getView().getTitle())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        if (this.isConfirmListingGUI(event.getView().getTitle())) {
            this.pendingListings.remove(player.getUniqueId());
            this.processingListings.remove(player.getUniqueId());
        }
    }

    private boolean isConfirmListingGUI(String title) {
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        return stripped.equals(this.cachedStrippedGuiTitle);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void handleConfirmListing(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.processingListings.contains(playerId)) {
            return;
        }
        if (!this.pendingListings.containsKey(playerId)) {
            player.closeInventory();
            return;
        }
        ListingData listingData = this.pendingListings.get(playerId);
        this.processingListings.add(playerId);
        try {
            ItemStack currentItem = player.getInventory().getItemInMainHand();
            if (currentItem.getType() == Material.AIR) {
                player.closeInventory();
                return;
            }
            ItemStack savedItem = listingData.getItem();
            if (currentItem.getType() != savedItem.getType()) {
                player.closeInventory();
                return;
            }
            if (currentItem.getAmount() != savedItem.getAmount()) {
                player.closeInventory();
                return;
            }
            ConfigManager configManager = AuctionHouse.getInstance().getConfigManager();
            if (configManager.isBlacklisted(currentItem.getType())) {
                String itemName = AuctionHouse.getInstance().getLangManager().formatItemName(currentItem);
                player.sendMessage(AuctionHouse.getInstance().getLangManager().getBlacklistedItem(itemName));
                AuctionHouse.getInstance().playConfiguredSound(player, "sounds.blacklisted-sound");
                this.pendingListings.remove(playerId);
                player.closeInventory();
                return;
            }
            double minPrice = AuctionHouse.getInstance().getConfigManager().getMinimumPrice();
            double maxPrice = AuctionHouse.getInstance().getConfigManager().getMaximumPrice();
            if (listingData.getPrice() < minPrice) {
                player.sendMessage(AuctionHouse.getInstance().getLangManager().getPriceTooLow(String.valueOf(minPrice)));
                player.closeInventory();
                return;
            }
            if (maxPrice > 0.0 && listingData.getPrice() > maxPrice) {
                player.sendMessage(AuctionHouse.getInstance().getLangManager().getPriceTooHigh(String.valueOf(maxPrice)));
                player.closeInventory();
                return;
            }
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.item-sold-sound");
            AuctionHouse.getInstance().getAuctionManager().createAuction(player, listingData.getPrice());
            this.pendingListings.remove(playerId);
            player.closeInventory();
        }
        finally {
            this.processingListings.remove(playerId);
        }
    }

    private void handleCancelListing(Player player) {
        UUID playerId = player.getUniqueId();
        this.pendingListings.remove(playerId);
        this.processingListings.remove(playerId);
        player.closeInventory();
        AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
        AuctionHouse.getInstance().runForPlayer(player, () -> AuctionGUI.openAuctionHouse(player, 1));
    }

    public boolean hasPendingListing(Player player) {
        return this.pendingListings.containsKey(player.getUniqueId());
    }

    public ListingData getPendingListing(Player player) {
        return this.pendingListings.get(player.getUniqueId());
    }

    private static class ListingData {
        private final ItemStack item;
        private final double price;

        public ListingData(ItemStack item, double price) {
            this.item = item.clone();
            this.price = price;
        }

        public ItemStack getItem() {
            return this.item.clone();
        }

        public double getPrice() {
            return this.price;
        }
    }
}

