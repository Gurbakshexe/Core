package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.Manager.MaterialsManager;
import exe.gurbaksh.order.Manager.OrderDeliveryManager;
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
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;

public class OrderDeliveryGUI
implements Listener {
    private final Order plugin;
    private final OrderManager orderManager;
    private final OrderDeliveryManager deliveryManager;
    private final MaterialsManager materialsManager;
    private final Map<UUID, OrderItem> viewingOrders;
    private final Set<UUID> processingCloses;

    public OrderDeliveryGUI(Order plugin, OrderManager orderManager, OrderDeliveryManager deliveryManager, MaterialsManager materialsManager) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.deliveryManager = deliveryManager;
        this.materialsManager = materialsManager;
        this.viewingOrders = new HashMap<UUID, OrderItem>();
        this.processingCloses = new HashSet<UUID>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openOrderDelivery(Player player, OrderItem order) {
        if (order.getCreator() != null && order.getCreator().equals(player.getUniqueId())) {
            this.plugin.getLangManager().sendMessage(player, "cannot-deliver-own");
            this.plugin.getSoundManager().playSound(player, "error");
            if (this.plugin.getOrderGUI() != null) {
                this.plugin.getOrderGUI().openOrderGUI(player, 1);
            }
            return;
        }
        if (!order.isActive()) {
            this.plugin.getLangManager().sendMessage(player, "order-not-available");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (order.isExpired()) {
            this.plugin.getLangManager().sendMessage(player, "expired");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (order.getRemainingAmount() <= 0) {
            this.plugin.getLangManager().sendMessage(player, "already-delivered");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        this.viewingOrders.put(player.getUniqueId(), order);
        String title = this.plugin.getConfig().getString("gui.order-delivery.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280\ua731 -> Delivery");
        title = ColorUtils.color(title);
        Inventory gui = Bukkit.createInventory(null, (int)36, (String)title);
        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.plugin.getConfig().getString("gui.order-delivery.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280\ua731 -> Delivery");
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        OrderItem order = this.viewingOrders.get(player.getUniqueId());
        if (order == null) {
            return;
        }
        Inventory clickedInventory = event.getClickedInventory();
        ItemStack currentItem = event.getCurrentItem();
        ItemStack cursorItem = event.getCursor();
        if (event.isShiftClick()) {
            ItemStack item;
            if (clickedInventory != null && clickedInventory.equals((Object)player.getOpenInventory().getBottomInventory()) && (item = currentItem) != null && item.getType() != Material.AIR) {
                if (!this.isCorrectItemOrShulker(item, order)) {
                    event.setCancelled(true);
                    return;
                }
                return;
            }
            if (clickedInventory != null && clickedInventory.equals((Object)player.getOpenInventory().getTopInventory())) {
                return;
            }
        }
        if (clickedInventory != null && clickedInventory.equals((Object)player.getOpenInventory().getBottomInventory())) {
            return;
        }
        if (clickedInventory != null && clickedInventory.equals((Object)player.getOpenInventory().getTopInventory())) {
            if (cursorItem != null && cursorItem.getType() != Material.AIR) {
                if (!this.isCorrectItemOrShulker(cursorItem, order)) {
                    event.setCancelled(true);
                    return;
                }
                return;
            }
            if (currentItem != null && currentItem.getType() != Material.AIR) {
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.plugin.getConfig().getString("gui.order-delivery.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280\ua731 -> Delivery");
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        OrderItem order = this.viewingOrders.get(player.getUniqueId());
        if (order == null) {
            return;
        }
        ItemStack draggedItem = event.getOldCursor();
        Inventory topInventory = event.getView().getTopInventory();
        boolean draggingToTop = false;
        Iterator iterator = event.getRawSlots().iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            if (slot >= topInventory.getSize()) continue;
            draggingToTop = true;
            break;
        }
        if (draggingToTop && draggedItem != null && draggedItem.getType() != Material.AIR && !this.isCorrectItemOrShulker(draggedItem, order)) {
            event.setCancelled(true);
        }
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
        String baseTitle = this.plugin.getConfig().getString("gui.order-delivery.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280\ua731 -> Delivery");
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        if (this.processingCloses.contains(playerId)) {
            return;
        }
        OrderItem order = this.viewingOrders.get(playerId);
        if (order == null) {
            return;
        }
        this.processingCloses.add(playerId);
        try {
            Inventory gui = event.getView().getTopInventory();
            ArrayList<ItemStack> itemsToDeliver = new ArrayList<ItemStack>();
            ArrayList<ItemStack> shulkerBoxesToReturn = new ArrayList<ItemStack>();
            int totalAmount = 0;
            for (int slot = 0; slot < 36; ++slot) {
                ItemStack item = gui.getItem(slot);
                if (item == null || item.getType() == Material.AIR) continue;
                if (this.isShulkerBox(item.getType())) {
                    if (!this.doesShulkerBoxContainCorrectItems(item, order)) {
                        shulkerBoxesToReturn.add(item);
                        continue;
                    }
                    shulkerBoxesToReturn.add(item.clone());
                    continue;
                }
                if (!this.isCorrectItem(item, order)) {
                    for (ItemStack returnItem : itemsToDeliver) {
                        player.getInventory().addItem(new ItemStack[]{returnItem});
                    }
                    for (ItemStack returnBox : shulkerBoxesToReturn) {
                        player.getInventory().addItem(new ItemStack[]{returnBox});
                    }
                    for (int j = slot; j < 36; ++j) {
                        ItemStack remainingItem = gui.getItem(j);
                        if (remainingItem == null || remainingItem.getType() == Material.AIR) continue;
                        player.getInventory().addItem(new ItemStack[]{remainingItem});
                    }
                    this.viewingOrders.remove(playerId);
                    this.processingCloses.remove(playerId);
                    if (this.plugin.isFolia()) {
                        Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                            if (player.isOnline() && this.plugin.getOrderGUI() != null) {
                                this.plugin.getOrderGUI().openOrderGUI(player, 1);
                            }
                        }, 2L);
                    } else {
                        Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                            if (player.isOnline() && this.plugin.getOrderGUI() != null) {
                                this.plugin.getOrderGUI().openOrderGUI(player, 1);
                            }
                        }, 2L);
                    }
                    return;
                }
                itemsToDeliver.add(item.clone());
                totalAmount += item.getAmount();
            }
            if (itemsToDeliver.isEmpty() && shulkerBoxesToReturn.isEmpty()) {
                this.viewingOrders.remove(playerId);
                this.processingCloses.remove(playerId);
                return;
            }
            OrderItem finalOrder = order;
            int finalTotalAmount = totalAmount;
            ArrayList<ItemStack> finalItemsToDeliver = new ArrayList<ItemStack>(itemsToDeliver);
            ArrayList finalShulkerBoxesToReturn = new ArrayList(shulkerBoxesToReturn);
            if (this.plugin.getConfirmDeliveryGUI() != null) {
                for (int slot = 0; slot < gui.getSize(); ++slot) {
                    gui.setItem(slot, null);
                }
                if (this.plugin.isFolia()) {
                    Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, task -> {
                        if (player.isOnline()) {
                            this.plugin.getConfirmDeliveryGUI().openConfirmDeliveryGUI(player, finalOrder, finalTotalAmount, finalItemsToDeliver, finalShulkerBoxesToReturn);
                        }
                        this.processingCloses.remove(playerId);
                    }, 1L);
                } else {
                    Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                        if (player.isOnline()) {
                            this.plugin.getConfirmDeliveryGUI().openConfirmDeliveryGUI(player, finalOrder, finalTotalAmount, finalItemsToDeliver, finalShulkerBoxesToReturn);
                        }
                        this.processingCloses.remove(playerId);
                    }, 1L);
                }
            } else {
                this.plugin.getLangManager().sendMessage(player, "order-not-available");
                this.plugin.getSoundManager().playSound(player, "error");
                this.processDirectDelivery(player, finalOrder, finalTotalAmount, finalItemsToDeliver);
                this.processingCloses.remove(playerId);
            }
            this.viewingOrders.remove(playerId);
        }
        catch (Exception e) {
            this.processingCloses.remove(playerId);
            this.viewingOrders.remove(playerId);
            CoreLog.error("OrderDeliveryGUI", e);
        }
    }

    private void processDirectDelivery(Player player, OrderItem order, int totalAmount, List<ItemStack> itemsToDeliver) {
        int remainingAmount = order.getRemainingAmount();
        if (totalAmount > remainingAmount) {
            int excessAmount = totalAmount - remainingAmount;
            ArrayList<ItemStack> itemsToKeep = new ArrayList<ItemStack>();
            ArrayList<ItemStack> itemsToReturn = new ArrayList<ItemStack>();
            int amountNeeded = remainingAmount;
            for (ItemStack item : itemsToDeliver) {
                if (amountNeeded <= 0) {
                    itemsToReturn.add(item);
                    continue;
                }
                int itemAmount = item.getAmount();
                if (itemAmount <= amountNeeded) {
                    itemsToKeep.add(item);
                    amountNeeded -= itemAmount;
                    continue;
                }
                ItemStack keepPart = item.clone();
                keepPart.setAmount(amountNeeded);
                itemsToKeep.add(keepPart);
                ItemStack returnPart = item.clone();
                returnPart.setAmount(itemAmount - amountNeeded);
                itemsToReturn.add(returnPart);
                amountNeeded = 0;
            }
            for (ItemStack returnItem : itemsToReturn) {
                player.getInventory().addItem(new ItemStack[]{returnItem});
            }
            OrderDeliveryManager.DeliveryResult result = this.deliveryManager.deliverItems(player, order, remainingAmount, itemsToKeep);
            if (result.isSuccess()) {
                UUID orderUuid = order.getOrderUuid();
                OrderItem updatedOrder = this.orderManager.getOrderItemByUuid(orderUuid);
                if (updatedOrder == null || updatedOrder.getRemainingAmount() <= 0) {
                    this.plugin.getLangManager().sendMessage(player, "order-finished");
                }
                this.plugin.getSoundManager().playSound(player, "deliver_success");
            } else {
                player.sendMessage(ColorUtils.color(result.getMessage()));
                this.plugin.getSoundManager().playSound(player, "error");
                for (ItemStack item : itemsToDeliver) {
                    player.getInventory().addItem(new ItemStack[]{item});
                }
            }
            return;
        }
        OrderDeliveryManager.DeliveryResult result = this.deliveryManager.deliverItems(player, order, totalAmount, itemsToDeliver);
        if (result.isSuccess()) {
            this.plugin.getSoundManager().playSound(player, "deliver_success");
            UUID orderUuid = order.getOrderUuid();
            OrderItem updatedOrder = this.orderManager.getOrderItemByUuid(orderUuid);
            if (updatedOrder == null || updatedOrder.getRemainingAmount() <= 0) {
                this.plugin.getLangManager().sendMessage(player, "order-finished");
            }
        } else {
            player.sendMessage(ColorUtils.color(result.getMessage()));
            this.plugin.getSoundManager().playSound(player, "error");
            for (ItemStack item : itemsToDeliver) {
                player.getInventory().addItem(new ItemStack[]{item});
            }
        }
    }

    private boolean isShulkerBox(Material material) {
        return material.name().contains("SHULKER_BOX");
    }

    private boolean doesShulkerBoxContainCorrectItems(ItemStack shulkerBox, OrderItem order) {
        if (!(shulkerBox.getItemMeta() instanceof BlockStateMeta)) {
            return false;
        }
        BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
        if (!meta.hasBlockState()) {
            return false;
        }
        BlockState state = meta.getBlockState();
        if (!(state instanceof ShulkerBox)) {
            return false;
        }
        ShulkerBox shulker = (ShulkerBox)state;
        Inventory shulkerInv = shulker.getInventory();
        for (ItemStack boxItem : shulkerInv.getContents()) {
            if (boxItem == null || boxItem.getType() == Material.AIR || !this.isCorrectItem(boxItem, order)) continue;
            return true;
        }
        return false;
    }

    private boolean isCorrectItemOrShulker(ItemStack item, OrderItem order) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (this.isShulkerBox(item.getType())) {
            return this.doesShulkerBoxContainCorrectItems(item, order);
        }
        return this.isCorrectItem(item, order);
    }

    private boolean isCorrectItem(ItemStack item, OrderItem order) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (!item.getType().isItem()) {
            return false;
        }
        if (item.getType() != order.getMaterial()) {
            return false;
        }
        if (!order.isSpecialItem()) {
            return true;
        }
        if (!this.orderManager.isDeliveringCheckIgnoreLore() && !this.isNameMatching(item, order)) {
            return false;
        }
        String itemType = order.getItemType();
        String subType = order.getSubType();
        if (itemType == null || subType == null) {
            return true;
        }
        switch (itemType.toUpperCase()) {
            case "ENCHANTED_BOOK": {
                return item.getItemMeta() instanceof EnchantmentStorageMeta;
            }
            case "POTION": {
                if (!(item.getItemMeta() instanceof PotionMeta)) {
                    return false;
                }
                boolean orderIsSplash = subType.contains("SPLASH_");
                boolean orderIsLingering = subType.contains("LINGERING_");
                if (orderIsSplash && item.getType() != Material.SPLASH_POTION) {
                    return false;
                }
                if (orderIsLingering && item.getType() != Material.LINGERING_POTION) {
                    return false;
                }
                return orderIsSplash || orderIsLingering || item.getType() == Material.POTION;
            }
            case "TIPPED_ARROW": {
                return item.getType() == Material.TIPPED_ARROW && item.getItemMeta() instanceof PotionMeta;
            }
        }
        return true;
    }

    private boolean isNameMatching(ItemStack item, OrderItem order) {
        String orderName = this.stripColors(order.getName());
        if (!item.hasItemMeta()) {
            return true;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return true;
        }
        if (meta.hasDisplayName()) {
            String itemName = this.stripColors(meta.getDisplayName());
            return itemName.equalsIgnoreCase(orderName);
        }
        return true;
    }

    private String stripColors(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\u00a7[0-9a-fk-or]", "").replaceAll("&[0-9a-fk-or]", "");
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
}

