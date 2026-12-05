package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.AuctionGUI;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.utils.AuctionItem;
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

public class ConfirmPurchaseGUI
implements Listener {
    private static ConfirmPurchaseGUI INSTANCE;
    private final Map<UUID, AuctionItem> pendingPurchases = new HashMap<UUID, AuctionItem>();
    private final Map<UUID, Integer> returnToPage = new HashMap<UUID, Integer>();
    private final Set<UUID> processingPurchases = Collections.synchronizedSet(new HashSet());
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

    public ConfirmPurchaseGUI() {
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
        this.confirmFile = new File(guiFolder, "confirm.purchase.gui.yml");
        if (!this.confirmFile.exists()) {
            if (AuctionHouse.getInstance().getResource("gui/confirm.purchase.gui.yml") != null) {
                AuctionHouse.getInstance().saveResource("gui/confirm.purchase.gui.yml", false);
            } else if (AuctionHouse.getInstance().getResource("confirm.purchase.gui.yml") != null) {
                AuctionHouse.getInstance().saveResource("confirm.purchase.gui.yml", false);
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
        this.cachedGuiTitle = ColorUtils.color(this.confirmConfig.getString("confirm-purchase-gui.title", "&8\u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d \u1d18\u1d1c\u0280\u1d04\u029c\u1d00\ua731\u1d07"));
        this.cachedStrippedGuiTitle = ColorUtils.stripColors((String)this.cachedGuiTitle);
        this.cachedGuiSize = this.confirmConfig.getInt("confirm-purchase-gui.size", 27);
        this.cachedItemSlot = this.confirmConfig.getInt("item.slot", 13);
        this.cachedItemLore = new ArrayList<String>(this.confirmConfig.getStringList("item.lore"));
        this.cachedConfirmItem = this.createConfirmItemFromConfig();
        this.cachedCancelItem = this.createCancelItemFromConfig();
    }

    public void reloadConfig() {
        this.confirmConfig = YamlConfiguration.loadConfiguration((File)this.confirmFile);
        this.loadCaches();
    }

    private static ConfirmPurchaseGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ConfirmPurchaseGUI();
        }
        return INSTANCE;
    }

    public static void openConfirmPurchase(Player player, AuctionItem auctionItem, int returnPage) {
        ConfirmPurchaseGUI guiInstance = ConfirmPurchaseGUI.getInstance();
        guiInstance.openGUI(player, auctionItem, returnPage);
    }

    private void openGUI(Player player, AuctionItem auctionItem, int returnPage) {
        if (!AuctionHouse.getInstance().getAuctionManager().getActiveAuctions().contains(auctionItem)) {
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getAuctionAlreadySold());
            return;
        }
        this.pendingPurchases.put(player.getUniqueId(), auctionItem);
        this.returnToPage.put(player.getUniqueId(), returnPage);
        Inventory gui = Bukkit.createInventory(null, (int)this.cachedGuiSize, (String)this.cachedGuiTitle);
        for (int slot : this.cachedConfirmSlots) {
            if (slot < 0 || slot >= gui.getSize()) continue;
            gui.setItem(slot, this.cachedConfirmItem);
        }
        if (this.cachedItemSlot >= 0 && this.cachedItemSlot < gui.getSize()) {
            gui.setItem(this.cachedItemSlot, this.createAuctionDisplayItem(auctionItem));
        }
        for (int slot : this.cachedCancelSlots) {
            if (slot < 0 || slot >= gui.getSize()) continue;
            gui.setItem(slot, this.cachedCancelItem);
        }
        player.openInventory(gui);
    }

    private ItemStack createAuctionDisplayItem(AuctionItem auction) {
        ItemStack item = auction.getItemStack().clone();
        ItemMeta meta = item.getItemMeta();
        if (!this.cachedItemLore.isEmpty()) {
            ArrayList<String> formattedLore = new ArrayList<String>();
            for (String line : this.cachedItemLore) {
                String formatted = line.replace("%price%", Eco.format(auction.getPrice(), true)).replace("%seller%", auction.getSellerName()).replace("%time_left%", auction.getTimeLeft());
                formattedLore.add(ColorUtils.color(formatted));
            }
            if (meta.hasLore() && !this.cachedItemLore.isEmpty()) {
                meta.setLore(formattedLore);
            } else if (!formattedLore.isEmpty()) {
                meta.setLore(formattedLore);
            }
        }
        item.setItemMeta(meta);
        return item;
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

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isConfirmGUI(event.getView().getTitle())) {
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
            this.handleConfirmPurchase(player);
            return;
        }
        if (this.cachedCancelSlots.contains(clickedSlot)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            this.handleCancelPurchase(player);
            return;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (this.isConfirmGUI(event.getView().getTitle())) {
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
        if (this.isConfirmGUI(inventoryTitle)) {
            this.pendingPurchases.remove(player.getUniqueId());
            this.returnToPage.remove(player.getUniqueId());
            this.processingPurchases.remove(player.getUniqueId());
        }
    }

    private boolean isConfirmGUI(String title) {
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        return stripped.equals(this.cachedStrippedGuiTitle);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void handleConfirmPurchase(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.processingPurchases.contains(playerId)) {
            return;
        }
        if (!this.pendingPurchases.containsKey(playerId)) {
            player.closeInventory();
            return;
        }
        AuctionItem auctionItem = this.pendingPurchases.get(playerId);
        if (!AuctionHouse.getInstance().getAuctionManager().getActiveAuctions().contains(auctionItem)) {
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getAuctionAlreadySold());
            this.pendingPurchases.remove(playerId);
            this.returnToPage.remove(playerId);
            player.closeInventory();
            return;
        }
        this.processingPurchases.add(playerId);
        try {
            boolean success = AuctionHouse.getInstance().getAuctionManager().buyAuction(player, auctionItem);
            if (success) {
                this.pendingPurchases.remove(playerId);
                this.returnToPage.remove(playerId);
                player.closeInventory();
                AuctionHouse.getInstance().playConfiguredSound(player, "sounds.item-bought-sound");
            } else {
                player.closeInventory();
            }
        }
        finally {
            this.processingPurchases.remove(playerId);
        }
    }

    private void handleCancelPurchase(Player player) {
        UUID playerId = player.getUniqueId();
        int returnPage = this.returnToPage.getOrDefault(playerId, 1);
        this.pendingPurchases.remove(playerId);
        this.returnToPage.remove(playerId);
        this.processingPurchases.remove(playerId);
        player.closeInventory();
        AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
        AuctionHouse.getInstance().runForPlayer(player, () -> AuctionGUI.openAuctionHouse(player, returnPage));
    }
}

