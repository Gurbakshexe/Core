package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.GUI.EditOrderGUI;
import exe.gurbaksh.order.Manager.ConfirmCancelManager;
import exe.gurbaksh.order.Manager.OrderItem;
import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class ConfirmCancelGUI
implements Listener {
    private final Order plugin;
    private final OrderManager orderManager;
    private final ConfirmCancelManager confirmCancelManager;
    private final EditOrderGUI editOrderGUI;
    private final Map<UUID, OrderItem> cancellingOrders;
    private final Map<UUID, Inventory> openInventories;
    private final Set<UUID> processedCancels;

    public ConfirmCancelGUI(Order plugin, OrderManager orderManager, ConfirmCancelManager confirmCancelManager, EditOrderGUI editOrderGUI) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.confirmCancelManager = confirmCancelManager;
        this.editOrderGUI = editOrderGUI;
        this.cancellingOrders = new HashMap<UUID, OrderItem>();
        this.openInventories = new HashMap<UUID, Inventory>();
        this.processedCancels = new HashSet<UUID>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openConfirmCancelGUI(Player player, OrderItem order) {
        UUID playerId = player.getUniqueId();
        this.cancellingOrders.remove(playerId);
        this.openInventories.remove(playerId);
        this.processedCancels.remove(playerId);
        this.cancellingOrders.put(playerId, order);
        String title = ColorUtils.color(this.confirmCancelManager.getConfirmCancelTitle());
        int rows = this.confirmCancelManager.getConfirmCancelRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.openInventories.put(playerId, gui);
        this.addGuiItems(gui, player, order);
        player.openInventory(gui);
    }

    private void addGuiItems(Inventory gui, Player player, OrderItem order) {
        Material material;
        List lore;
        String displayName;
        String materialName;
        int slot;
        Map<String, Object> items = this.confirmCancelManager.getConfirmCancelItems();
        Map<String, Object> sourceItemConfig = this.orderManager.getSourceItemConfig();
        for (int i = 0; i < gui.getSize(); ++i) {
            gui.setItem(i, null);
        }
        if (items.containsKey("cancel")) {
            Map cancelConfig = (Map)items.get("cancel");
            slot = this.getIntFromObject(cancelConfig.get("slot"), 11);
            materialName = (String)cancelConfig.get("material");
            displayName = (String)cancelConfig.get("name");
            lore = (List)cancelConfig.get("lore");
            material = Material.getMaterial((String)materialName);
            if (material == null || !material.isItem()) {
                material = Material.RED_STAINED_GLASS_PANE;
            }
            ItemStack cancelItem = this.createItem(material, displayName, lore);
            gui.setItem(slot, cancelItem);
        }
        if (items.containsKey("confirm")) {
            Map confirmConfig = (Map)items.get("confirm");
            slot = this.getIntFromObject(confirmConfig.get("slot"), 15);
            materialName = (String)confirmConfig.get("material");
            displayName = (String)confirmConfig.get("name");
            lore = (List)confirmConfig.get("lore");
            material = Material.getMaterial((String)materialName);
            if (material == null || !material.isItem()) {
                material = Material.LIME_STAINED_GLASS_PANE;
            }
            ItemStack confirmItem = this.createItem(material, displayName, lore);
            gui.setItem(slot, confirmItem);
        }
        if (items.containsKey("source-item")) {
            Map sourceItem = (Map)items.get("source-item");
            slot = this.getIntFromObject(sourceItem.get("slot"), 13);
            ItemStack orderItem = order.toItemStack(this.orderManager, sourceItemConfig);
            if (orderItem != null) {
                gui.setItem(slot, orderItem);
            }
        }
    }

    private ItemStack createItem(Material material, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (displayName != null && !displayName.isEmpty()) {
                meta.setDisplayName(ColorUtils.color(displayName));
            }
            if (lore != null && !lore.isEmpty()) {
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

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.confirmCancelManager.getConfirmCancelTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        OrderItem order = this.cancellingOrders.get(player.getUniqueId());
        if (order == null) {
            player.closeInventory();
            return;
        }
        int slot = event.getSlot();
        Map<String, Object> items = this.confirmCancelManager.getConfirmCancelItems();
        int cancelSlot = -1;
        int confirmSlot = -1;
        if (items.containsKey("cancel")) {
            cancelSlot = this.getIntFromObject(((Map)items.get("cancel")).get("slot"), 11);
        }
        if (items.containsKey("confirm")) {
            confirmSlot = this.getIntFromObject(((Map)items.get("confirm")).get("slot"), 15);
        }
        if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)player.getOpenInventory().getTopInventory())) {
            event.setCancelled(true);
            if (slot == cancelSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.handleCancel(player, order);
                return;
            }
            if (slot == confirmSlot) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.handleConfirm(player, order);
                return;
            }
            if (event.getCurrentItem() == null || event.getCurrentItem().getType() != Material.AIR) {
                // empty if block
            }
            return;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.confirmCancelManager.getConfirmCancelTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        OrderItem order = this.cancellingOrders.get(player.getUniqueId());
        if (order == null) {
            return;
        }
        Inventory topInventory = event.getView().getTopInventory();
        Iterator iterator = event.getRawSlots().iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            if (slot >= topInventory.getSize()) continue;
            event.setCancelled(true);
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
    }

    private void handleCancel(Player player, OrderItem order) {
        UUID playerId = player.getUniqueId();
        if (this.processedCancels.contains(playerId)) {
            return;
        }
        this.processedCancels.add(playerId);
        player.closeInventory();
        if (this.plugin.isFolia()) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                if (player.isOnline() && this.editOrderGUI != null) {
                    this.editOrderGUI.openEditOrderGUI(player, order);
                }
                this.processedCancels.remove(playerId);
            }, 2L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                if (player.isOnline() && this.editOrderGUI != null) {
                    this.editOrderGUI.openEditOrderGUI(player, order);
                }
                this.processedCancels.remove(playerId);
            }, 2L);
        }
        this.cancellingOrders.remove(playerId);
        this.openInventories.remove(playerId);
    }

    private void handleConfirm(Player player, OrderItem order) {
        double pricePerItem;
        UUID playerId = player.getUniqueId();
        if (this.processedCancels.contains(playerId)) {
            return;
        }
        this.processedCancels.add(playerId);
        if (!player.getUniqueId().equals(order.getCreator())) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            player.closeInventory();
            this.processedCancels.remove(playerId);
            this.cancellingOrders.remove(playerId);
            return;
        }
        UUID orderUuid = order.getOrderUuid();
        OrderItem latestOrder = this.orderManager.getOrderItemByUuid(orderUuid);
        if (latestOrder == null) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            player.closeInventory();
            this.processedCancels.remove(playerId);
            this.cancellingOrders.remove(playerId);
            return;
        }
        if (!latestOrder.isActive()) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            player.closeInventory();
            this.processedCancels.remove(playerId);
            this.cancellingOrders.remove(playerId);
            return;
        }
        int availableToCollect = latestOrder.getAvailableToCollect();
        if (availableToCollect > 0) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("%amount%", String.valueOf(availableToCollect));
            this.plugin.getLangManager().sendMessage(player, "cannot-cancel-items-to-collect", placeholders);
            this.plugin.getSoundManager().playSound(player, "error");
            player.closeInventory();
            if (this.plugin.isFolia()) {
                Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                    if (player.isOnline() && this.editOrderGUI != null) {
                        this.editOrderGUI.openEditOrderGUI(player, latestOrder);
                    }
                    this.processedCancels.remove(playerId);
                }, 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                    if (player.isOnline() && this.editOrderGUI != null) {
                        this.editOrderGUI.openEditOrderGUI(player, latestOrder);
                    }
                    this.processedCancels.remove(playerId);
                }, 2L);
            }
            this.cancellingOrders.remove(playerId);
            return;
        }
        int deliveredAmount = latestOrder.getDeliveredAmount();
        int requestedAmount = latestOrder.getRequestedAmount();
        int remainingAmount = requestedAmount - deliveredAmount;
        double refundAmount = (double)remainingAmount * (pricePerItem = latestOrder.getPricePerItem());
        if (refundAmount > 0.0 && this.orderManager.hasEconomy()) {
            this.orderManager.getEconomy().depositPlayer((OfflinePlayer)player, refundAmount);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("%amount%", this.orderManager.formatCurrency(refundAmount));
            this.plugin.getLangManager().sendMessage(player, "refund-success", placeholders);
            this.plugin.getSoundManager().playSound(player, "gui-click");
        }
        latestOrder.setActive(false);
        this.orderManager.updateOrderItem(latestOrder);
        player.closeInventory();
        if (this.plugin.isFolia()) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                if (player.isOnline() && this.plugin.getOrderGUI() != null) {
                    this.plugin.getOrderGUI().openYourOrdersGUI(player);
                }
                this.processedCancels.remove(playerId);
            }, 2L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                if (player.isOnline() && this.plugin.getOrderGUI() != null) {
                    this.plugin.getOrderGUI().openYourOrdersGUI(player);
                }
                this.processedCancels.remove(playerId);
            }, 2L);
        }
        this.cancellingOrders.remove(playerId);
        this.openInventories.remove(playerId);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        UUID playerId = player.getUniqueId();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.confirmCancelManager.getConfirmCancelTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        Inventory closedInventory = event.getInventory();
        Inventory trackedInventory = this.openInventories.get(playerId);
        if (trackedInventory != null && trackedInventory.equals((Object)closedInventory)) {
            OrderItem order;
            if (this.processedCancels.contains(playerId) || (order = this.cancellingOrders.get(playerId)) != null) {
                // empty if block
            }
            this.cancellingOrders.remove(playerId);
            this.openInventories.remove(playerId);
            this.processedCancels.remove(playerId);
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

