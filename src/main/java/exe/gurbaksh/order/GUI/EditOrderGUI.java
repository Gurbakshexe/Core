package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.GUI.OrderDeliveryGUI;
import exe.gurbaksh.order.Manager.EditOrderManager;
import exe.gurbaksh.order.Manager.MaterialsManager;
import exe.gurbaksh.order.Manager.OrderItem;
import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class EditOrderGUI
implements Listener {
    private final Order plugin;
    private final EditOrderManager editOrderManager;
    private final OrderManager orderManager;
    private final MaterialsManager materialsManager;
    private final OrderDeliveryGUI deliveryGUI;
    private final Map<UUID, OrderItem> editingOrders;

    public EditOrderGUI(Order plugin, EditOrderManager editOrderManager, OrderManager orderManager, MaterialsManager materialsManager, OrderDeliveryGUI deliveryGUI) {
        this.plugin = plugin;
        this.editOrderManager = editOrderManager;
        this.orderManager = orderManager;
        this.materialsManager = materialsManager;
        this.deliveryGUI = deliveryGUI;
        this.editingOrders = new HashMap<UUID, OrderItem>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openEditOrderGUI(Player player, OrderItem order) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (!player.getUniqueId().equals(order.getCreator())) {
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (!order.isActive()) {
            this.plugin.getLangManager().sendMessage(player, "no-orders");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (order.isExpired()) {
            this.plugin.getLangManager().sendMessage(player, "order-not-available");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        this.editingOrders.put(player.getUniqueId(), order);
        String title = ColorUtils.color(this.editOrderManager.getEditOrderTitle());
        int rows = this.editOrderManager.getEditOrderRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.addEditOrderItems(gui, player, order);
        player.openInventory(gui);
    }

    private void addEditOrderItems(Inventory gui, Player player, OrderItem order) {
        Object material;
        Object loreObj;
        String displayName;
        String materialName;
        String collectConfigKey;
        int collectedAmount;
        int deliveredAmount;
        int availableToCollect;
        Object material2;
        Map<String, Object> items = this.editOrderManager.getEditOrderItems();
        Map<String, Object> sourceItemConfig = this.orderManager.getSourceItemConfig();
        if (items.containsKey("background")) {
            Map background = (Map)items.get("background");
            String materialName2 = (String)background.get("material");
            String displayName2 = (String)background.get("name");
            ArrayList<String> lore = new ArrayList<String>();
            Object loreObj2 = background.get("lore");
            if (loreObj2 instanceof List) {
                for (Object line : (List)loreObj2) {
                    lore.add(ColorUtils.color(line.toString()));
                }
            }
            List slots = (List)background.get("slots");
            material2 = Material.getMaterial((String)materialName2);
            if (material2 == null) {
                material2 = Material.BLACK_STAINED_GLASS_PANE;
            }
            ItemStack bgItem = this.createItem((Material)material2, displayName2, lore);
            Iterator iterator = slots.iterator();
            while (iterator.hasNext()) {
                int slot = (Integer)iterator.next();
                if (slot < 0 || slot >= gui.getSize()) continue;
                gui.setItem(slot, bgItem);
            }
        }
        if (items.containsKey("source-item")) {
            Map sourceItem = (Map)items.get("source-item");
            int slot = (Integer)sourceItem.get("slot");
            ItemStack orderItem = order.toItemStack(this.orderManager, sourceItemConfig);
            if (orderItem != null) {
                gui.setItem(slot, orderItem);
            }
        }
        if (items.containsKey("cancel-order")) {
            Map cancelConfig = (Map)items.get("cancel-order");
            int slot = (Integer)cancelConfig.get("slot");
            String materialName3 = (String)cancelConfig.get("material");
            String displayName3 = (String)cancelConfig.get("name");
            ArrayList<String> lore = new ArrayList<String>();
            Object loreObj3 = cancelConfig.get("lore");
            if (loreObj3 instanceof List) {
                java.util.Iterator<?> loreIt2 = ((List<?>)loreObj3).iterator();
                while (loreIt2.hasNext()) {
                    Object line = loreIt2.next();
                    lore.add(ColorUtils.color(line.toString()));
                }
            }
            if ((material2 = Material.getMaterial((String)materialName3)) == null) {
                material2 = Material.RED_TERRACOTTA;
            }
            ItemStack cancelItem = this.createItem((Material)material2, displayName3, lore);
            gui.setItem(slot, cancelItem);
        }
        boolean hasItemsToCollect = (availableToCollect = (deliveredAmount = order.getDeliveredAmount()) - (collectedAmount = order.getCollectedAmount())) > 0;
        String string = collectConfigKey = hasItemsToCollect ? "collect-items" : "no-collect-items";
        if (items.containsKey(collectConfigKey)) {
            Map collectConfig = (Map)items.get(collectConfigKey);
            int slot = (Integer)collectConfig.get("slot");
            materialName = (String)collectConfig.get("material");
            displayName = (String)collectConfig.get("name");
            ArrayList<String> lore = new ArrayList<String>();
            loreObj = collectConfig.get("lore");
            if (loreObj instanceof List) {
                for (Object line : (List)loreObj) {
                    String loreLine = line.toString();
                    if (hasItemsToCollect) {
                        loreLine = loreLine.replace("%delivered%", String.valueOf(order.getDeliveredAmount())).replace("%remaining%", String.valueOf(order.getRemainingAmount())).replace("%total%", String.valueOf(order.getRequestedAmount())).replace("%price%", this.orderManager.formatCurrency(order.getPricePerItem())).replace("%totalprice%", this.orderManager.formatCurrency(order.getTotalPrice()));
                    }
                    lore.add(ColorUtils.color(loreLine));
                }
            }
            if ((material = Material.getMaterial((String)materialName)) == null) {
                material = Material.CHEST;
            }
            ItemStack collectItem = this.createItem((Material)material, displayName, lore);
            gui.setItem(slot, collectItem);
        }
        if (items.containsKey("back")) {
            Map backConfig = (Map)items.get("back");
            int slot = (Integer)backConfig.get("slot");
            materialName = (String)backConfig.get("material");
            displayName = (String)backConfig.get("name");
            ArrayList<String> lore = new ArrayList<String>();
            loreObj = backConfig.get("lore");
            if (loreObj instanceof List) {
                java.util.Iterator<?> loreIt = ((List<?>)loreObj).iterator();
                while (loreIt.hasNext()) {
                    Object line;
                    line = loreIt.next();
                    lore.add(ColorUtils.color(line.toString()));
                }
            }
            if ((material = Material.getMaterial((String)materialName)) == null) {
                material = Material.RED_STAINED_GLASS_PANE;
            }
            ItemStack backItem = this.createItem((Material)material, displayName, lore);
            gui.setItem(slot, backItem);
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
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Map sourceItem;
        int sourceSlot;
        Map backConfig;
        int backSlot;
        Map cancelConfig;
        int cancelSlot;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String baseTitle = this.editOrderManager.getEditOrderTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        OrderItem order = this.editingOrders.get(player.getUniqueId());
        if (order == null) {
            player.closeInventory();
            return;
        }
        UUID orderUuid = order.getOrderUuid();
        OrderItem latestOrder = this.orderManager.getOrderItemByUuid(orderUuid);
        if (latestOrder == null || !latestOrder.isActive()) {
            player.closeInventory();
            this.editingOrders.remove(player.getUniqueId());
            return;
        }
        int slot = event.getSlot();
        Map<String, Object> items = this.editOrderManager.getEditOrderItems();
        if (items.containsKey("cancel-order") && slot == (cancelSlot = ((Integer)(cancelConfig = (Map)items.get("cancel-order")).get("slot")).intValue())) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            if (this.plugin.isFolia()) {
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> this.handleCancelOrder(player, latestOrder));
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.handleCancelOrder(player, latestOrder));
            }
            return;
        }
        if (items.containsKey("collect-items")) {
            Map collectConfig = (Map)items.get("collect-items");
            int collectSlot = (Integer)collectConfig.get("slot");
            int noCollectSlot = -1;
            if (items.containsKey("no-collect-items")) {
                Map noCollectConfig = (Map)items.get("no-collect-items");
                noCollectSlot = (Integer)noCollectConfig.get("slot");
            }
            if (slot == collectSlot || slot == noCollectSlot) {
                int collectedAmount;
                int deliveredAmount = latestOrder.getDeliveredAmount();
                int availableToCollect = deliveredAmount - (collectedAmount = latestOrder.getCollectedAmount());
                if (availableToCollect > 0) {
                    this.plugin.getSoundManager().playSound(player, "gui-click");
                    this.handleCollectItems(player, latestOrder);
                } else {
                    this.plugin.getSoundManager().playSound(player, "gui-click");
                }
                return;
            }
        }
        if (items.containsKey("back") && slot == (backSlot = ((Integer)(backConfig = (Map)items.get("back")).get("slot")).intValue())) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.handleBack(player, order);
            return;
        }
        if (items.containsKey("source-item") && slot == (sourceSlot = ((Integer)(sourceItem = (Map)items.get("source-item")).get("slot")).intValue())) {
            if (player.getUniqueId().equals(order.getCreator())) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                return;
            }
            this.plugin.getSoundManager().playSound(player, "gui-click");
            player.closeInventory();
            this.deliveryGUI.openOrderDelivery(player, order);
            return;
        }
    }

    private void handleCancelOrder(Player player, OrderItem order) {
        if (!player.getUniqueId().equals(order.getCreator())) {
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (!order.isActive()) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        player.closeInventory();
        if (this.plugin.getConfirmCancelGUI() != null) {
            this.plugin.getConfirmCancelGUI().openConfirmCancelGUI(player, order);
        } else {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
        }
    }

    private void handleCollectItems(Player player, OrderItem order) {
        int collectedAmount;
        if (!player.getUniqueId().equals(order.getCreator())) {
            this.plugin.getLangManager().sendMessage(player, "cannot-deliver-own");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        int deliveredAmount = order.getDeliveredAmount();
        int availableToCollect = deliveredAmount - (collectedAmount = order.getCollectedAmount());
        if (availableToCollect <= 0) {
            this.plugin.getLangManager().sendMessage(player, "no-items");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        player.closeInventory();
        if (this.plugin.getCollectItemsGUI() != null) {
            this.plugin.getCollectItemsGUI().openCollectItemsGUI(player, order, 1);
        } else {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
        }
    }

    private void handleBack(Player player, OrderItem order) {
        player.closeInventory();
        if (this.plugin.getOrderGUI() != null) {
            this.plugin.getOrderGUI().openYourOrdersGUI(player);
        }
    }
}

