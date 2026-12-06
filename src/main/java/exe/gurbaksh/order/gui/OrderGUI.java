package exe.gurbaksh.order.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.order.gui.EditOrderGUI;
import exe.gurbaksh.order.gui.ListMaterialsGUI;
import exe.gurbaksh.order.gui.OrderViewHandler;
import exe.gurbaksh.order.manager.MaterialsManager;
import exe.gurbaksh.order.manager.OrderItem;
import exe.gurbaksh.order.manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class OrderGUI
implements Listener {
    private final Order plugin;
    private final OrderManager orderManager;
    private final MaterialsManager materialsManager;
    private ListMaterialsGUI listMaterialsGUI;
    private EditOrderGUI editOrderGUI;
    private OrderViewHandler orderViewHandler;
    private final Map<UUID, Integer> playerPages;
    private final Map<UUID, Map<String, Object>> newOrderData;

    public OrderGUI(Order plugin, OrderManager orderManager, MaterialsManager materialsManager, EditOrderGUI editOrderGUI) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.materialsManager = materialsManager;
        this.editOrderGUI = editOrderGUI;
        this.playerPages = new HashMap<UUID, Integer>();
        this.newOrderData = new HashMap<UUID, Map<String, Object>>();
        this.orderViewHandler = new OrderViewHandler(plugin, orderManager, this);
        this.listMaterialsGUI = new ListMaterialsGUI(plugin, materialsManager, this);
        plugin.getServer().getPluginManager().registerEvents((Listener)this.listMaterialsGUI, (Plugin)plugin);
    }

    public void openOrderGUI(Player player, int page) {
        this.openOrderGUI(player, page, null);
    }

    public void openOrderGUI(Player player, int page, String search) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        this.orderViewHandler.openOrderGUI(player, page, search);
    }

    public void openYourOrdersGUI(Player player) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        String title = this.orderManager.getYourOrdersTitle();
        title = ColorUtils.color(title);
        int rows = this.orderManager.getYourOrdersRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.addYourOrdersItems(gui, player);
        player.openInventory(gui);
    }

    public void openNewOrderGUI(Player player) {
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (!this.orderManager.canCreateNewOrder(player)) {
            int maxOrders = this.orderManager.getMaxOrdersForPlayer(player);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("%max%", String.valueOf(maxOrders));
            this.plugin.getLangManager().sendMessage(player, "max-orders-reached", placeholders);
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        String title = this.orderManager.getNewOrderTitle();
        title = ColorUtils.color(title);
        int rows = this.orderManager.getNewOrderRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.addNewOrderItems(gui, player);
        player.openInventory(gui);
    }

    public void openListMaterialsGUI(Player player, int page) {
        this.listMaterialsGUI.openListMaterialsGUI(player, page);
    }

    public void setSelectedMaterial(Player player, MaterialsManager.SpecialItemEntry specialItemEntry) {
        Map playerData = this.newOrderData.getOrDefault(player.getUniqueId(), new HashMap());
        playerData.put("specialItemEntry", specialItemEntry);
        playerData.put("material", specialItemEntry.baseMaterial);
        playerData.put("itemType", specialItemEntry.type.name());
        if (specialItemEntry.type != MaterialsManager.ItemType.NORMAL_ITEM) {
            playerData.put("subType", specialItemEntry.subType);
        }
        this.newOrderData.put(player.getUniqueId(), playerData);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%item%", specialItemEntry.displayName);
        this.plugin.getLangManager().sendMessage(player, "item-set", placeholders);
        this.plugin.getSoundManager().playSound(player, "gui-click");
        this.openNewOrderGUI(player);
    }

    public Map<String, Object> getPlayerNewOrderData(Player player) {
        return this.newOrderData.getOrDefault(player.getUniqueId(), new HashMap());
    }

    public Map<UUID, Map<String, Object>> getNewOrderData() {
        return this.newOrderData;
    }

    private void addYourOrdersItems(Inventory gui, Player player) {
        Map newOrderConfig;
        Map<String, Object> items = this.orderManager.getYourOrdersItems();
        List<OrderItem> playerOrders = this.orderManager.getOrderItemsByPlayer(player.getUniqueId());
        List displayOrders = playerOrders.stream().filter(order -> {
            if (!order.isActive()) {
                return false;
            }
            if (order.isExpired()) {
                return false;
            }
            return order.getRemainingAmount() > 0 || order.getAvailableToCollect() > 0;
        }).collect(Collectors.toList());
        Map<String, Object> sourceItemConfig = this.orderManager.getSourceItemConfig();
        if (items.containsKey("new-order") && (newOrderConfig = (Map)items.get("new-order")) != null) {
            ItemStack newOrderItem = this.createNavigationItem(newOrderConfig, "New Order");
            gui.setItem(0, newOrderItem);
        }
        if (displayOrders.isEmpty()) {
            return;
        }
        for (int i = 0; i < displayOrders.size() && i < 26; ++i) {
            OrderItem order2 = (OrderItem)displayOrders.get(i);
            ItemStack orderItem = order2.toItemStack(this.orderManager, sourceItemConfig);
            if (orderItem == null) continue;
            gui.setItem(i + 1, orderItem);
        }
    }

    private void addNewOrderItems(Inventory gui, Player player) {
        Map priceConfig;
        Map amountConfig;
        Map itemConfig;
        Map confirmConfig;
        int slot;
        Map cancelConfig;
        Map<String, Object> items = this.orderManager.getNewOrderItems();
        Map<String, Object> playerData = this.getPlayerNewOrderData(player);
        int amount = (Integer)playerData.getOrDefault("amount", 1);
        double pricePerItem = (Double)playerData.getOrDefault("pricePerItem", 100.0);
        double totalPrice = (double)amount * pricePerItem;
        String formattedAmount = this.formatNumber(amount);
        MaterialsManager.SpecialItemEntry selectedEntry = (exe.gurbaksh.order.manager.MaterialsManager.SpecialItemEntry)playerData.getOrDefault("specialItemEntry", null);
        Material selectedMaterial = Material.STONE;
        String itemName = "Stone";
        String materialDisplayName = "Stone";
        if (selectedEntry != null) {
            selectedMaterial = selectedEntry.baseMaterial;
            itemName = selectedEntry.displayName;
            materialDisplayName = selectedEntry.displayName;
        } else {
            selectedMaterial = (Material)playerData.getOrDefault("material", Material.STONE);
            itemName = this.formatMaterialName(selectedMaterial.name());
            materialDisplayName = this.formatMaterialName(selectedMaterial.name());
        }
        if (items.containsKey("cancel") && (cancelConfig = (Map)items.get("cancel")) != null) {
            slot = this.getIntFromObject(cancelConfig.get("slot"), 10);
            ItemStack cancelItem = this.createNavigationItem(cancelConfig, "Cancel");
            gui.setItem(slot, cancelItem);
        }
        if (items.containsKey("confirm") && (confirmConfig = (Map)items.get("confirm")) != null) {
            slot = this.getIntFromObject(confirmConfig.get("slot"), 16);
            ItemStack confirmItem = this.createNavigationItemWithPlaceholders(confirmConfig, "Confirm", Map.of("%price%", this.orderManager.formatCurrency(totalPrice)));
            gui.setItem(slot, confirmItem);
        }
        if (items.containsKey("item") && (itemConfig = (Map)items.get("item")) != null) {
            ItemStack itemStack;
            slot = this.getIntFromObject(itemConfig.get("slot"), 12);
            if (selectedEntry != null) {
                itemStack = selectedEntry.itemStack.clone();
            } else {
                Material material = selectedMaterial;
                if (itemConfig.containsKey("material")) {
                    String materialName = itemConfig.get("material").toString();
                    if ("%material_selected_item%".equals(materialName)) {
                        material = selectedMaterial;
                    } else {
                        try {
                            Material tmp = Material.valueOf((String)materialName.toUpperCase());
                            if (tmp != null && tmp.isItem()) {
                                material = tmp;
                            }
                        }
                        catch (IllegalArgumentException tmp) { CoreLog.debug("OrderGUI", tmp); }
                    }
                }
                itemStack = new ItemStack(material, 1);
            }
            ItemMeta meta = itemStack.getItemMeta();
            if (meta != null) {
                String displayName = ColorUtils.color((String)itemConfig.get("name"));
                meta.setDisplayName(displayName);
                ArrayList<String> lore = new ArrayList<String>();
                if (itemConfig.containsKey("lore")) {
                    List loreList = (List)itemConfig.get("lore");
                    for (Object line : loreList) {
                        String loreLine = line.toString().replace("%item%", itemName);
                        lore.add(ColorUtils.color(loreLine));
                    }
                }
                meta.setLore(lore);
                itemStack.setItemMeta(meta);
            }
            gui.setItem(slot, itemStack);
        }
        if (items.containsKey("amount") && (amountConfig = (Map)items.get("amount")) != null) {
            slot = this.getIntFromObject(amountConfig.get("slot"), 13);
            HashMap<String, String> amountPlaceholders = new HashMap<String, String>();
            amountPlaceholders.put("%amount%", String.valueOf(amount));
            amountPlaceholders.put("%amount_formatted%", formattedAmount);
            ItemStack amountItem = this.createNavigationItemWithPlaceholders(amountConfig, "Amount", amountPlaceholders);
            gui.setItem(slot, amountItem);
        }
        if (items.containsKey("price") && (priceConfig = (Map)items.get("price")) != null) {
            slot = this.getIntFromObject(priceConfig.get("slot"), 14);
            HashMap<String, String> pricePlaceholders = new HashMap<String, String>();
            pricePlaceholders.put("%price_per_item%", this.orderManager.formatCurrency(pricePerItem));
            pricePlaceholders.put("%price%", this.orderManager.formatCurrency(totalPrice));
            ItemStack priceItem = this.createNavigationItemWithPlaceholders(priceConfig, "Price", pricePlaceholders);
            gui.setItem(slot, priceItem);
        }
    }

    private String formatNumber(long number) {
        if (number >= 1000000000000L) {
            double result = (double)number / 1.0E12;
            return NumberFormatting.stringFormat("%.2fT", new Object[]{result});
        }
        if (number >= 1000000000L) {
            double result = (double)number / 1.0E9;
            return NumberFormatting.stringFormat("%.2fB", new Object[]{result});
        }
        if (number >= 1000000L) {
            double result = (double)number / 1000000.0;
            return NumberFormatting.stringFormat("%.2fM", new Object[]{result});
        }
        if (number >= 1000L) {
            double result = (double)number / 1000.0;
            return NumberFormatting.stringFormat("%.2fK", new Object[]{result});
        }
        return String.valueOf(number);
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
            catch (IllegalArgumentException materialName) { CoreLog.debug("OrderGUI", materialName); }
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

    @EventHandler(priority=EventPriority.LOW)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        InventoryView view = event.getView();
        String title = view.getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String selectItemBaseTitle = this.materialsManager.getListMaterialsTitle(1);
        selectItemBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)selectItemBaseTitle));
        if (strippedTitle.contains(selectItemBaseTitle = selectItemBaseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim())) {
            return;
        }
        String newOrderBaseTitle = this.orderManager.getNewOrderTitle();
        newOrderBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)newOrderBaseTitle));
        boolean isNewOrder = strippedTitle.contains(newOrderBaseTitle);
        String yourOrdersBaseTitle = this.orderManager.getYourOrdersTitle();
        boolean isYourOrders = strippedTitle.contains(yourOrdersBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)yourOrdersBaseTitle))) && !isNewOrder;
        boolean isOrderView = this.orderViewHandler.isOrderViewGUI(title);
        if (!(isOrderView || isYourOrders || isNewOrder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        if (!player.hasPermission("order.use")) {
            player.closeInventory();
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return;
        }
        if (isOrderView) {
            this.orderViewHandler.handleOrderViewClick(event, player);
        } else if (isYourOrders) {
            this.handleYourOrdersClick(event, player);
        } else if (isNewOrder) {
            this.handleNewOrderClick(event, player);
        }
    }

    private void handleYourOrdersClick(InventoryClickEvent event, Player player) {
        List<OrderItem> playerOrders;
        List displayOrders;
        int orderIndex;
        Map<String, Object> items = this.orderManager.getYourOrdersItems();
        int slot = event.getSlot();
        if (slot == 0) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.openNewOrderGUI(player);
            return;
        }
        if (slot >= 1 && slot <= 26 && (orderIndex = slot - 1) < (displayOrders = (playerOrders = this.orderManager.getOrderItemsByPlayer(player.getUniqueId())).stream().filter(order -> {
            if (!order.isActive()) {
                return false;
            }
            if (order.isExpired()) {
                return false;
            }
            return order.getRemainingAmount() > 0 || order.getAvailableToCollect() > 0;
        }).collect(Collectors.toList())).size()) {
            OrderItem clickedOrder = (OrderItem)displayOrders.get(orderIndex);
            if (this.editOrderGUI != null) {
                this.plugin.getSoundManager().playSound(player, "gui-click");
                this.editOrderGUI.openEditOrderGUI(player, clickedOrder);
            }
        }
    }

    private void handleNewOrderClick(InventoryClickEvent event, Player player) {
        Map priceConfig;
        Map amountConfig;
        Map itemConfig;
        Map confirmConfig;
        Map cancelConfig;
        Map<String, Object> items = this.orderManager.getNewOrderItems();
        int slot = event.getSlot();
        if (items.containsKey("cancel") && (cancelConfig = (Map)items.get("cancel")) != null && slot == this.getIntFromObject(cancelConfig.get("slot"), 10)) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.openYourOrdersGUI(player);
            return;
        }
        if (items.containsKey("confirm") && (confirmConfig = (Map)items.get("confirm")) != null && slot == this.getIntFromObject(confirmConfig.get("slot"), 16)) {
            String materialDisplayName;
            String itemId;
            String itemName;
            Material material;
            if (!this.orderManager.canCreateNewOrder(player)) {
                int maxOrders = this.orderManager.getMaxOrdersForPlayer(player);
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%max%", String.valueOf(maxOrders));
                this.plugin.getLangManager().sendMessage(player, "max-orders-reached", placeholders);
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            Map<String, Object> playerData = this.getPlayerNewOrderData(player);
            MaterialsManager.SpecialItemEntry selectedEntry = (exe.gurbaksh.order.manager.MaterialsManager.SpecialItemEntry)playerData.getOrDefault("specialItemEntry", null);
            if (selectedEntry == null && !playerData.containsKey("material")) {
                selectedEntry = this.materialsManager.getNormalItem(Material.STONE);
                if (selectedEntry != null) {
                    playerData.put("specialItemEntry", selectedEntry);
                    playerData.put("material", selectedEntry.baseMaterial);
                    playerData.put("itemType", selectedEntry.type.name());
                } else {
                    playerData.put("material", Material.STONE);
                    playerData.put("itemType", "NORMAL_ITEM");
                }
            }
            if (!playerData.containsKey("amount")) {
                playerData.put("amount", 1);
            }
            if (!playerData.containsKey("pricePerItem")) {
                int defaultPrice = Math.max(1, this.orderManager.getMinPricePerItem());
                playerData.put("pricePerItem", defaultPrice);
            }
            if ((selectedEntry = (MaterialsManager.SpecialItemEntry)playerData.getOrDefault("specialItemEntry", null)) == null && !playerData.containsKey("material")) {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            if (!playerData.containsKey("amount")) {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            if (!playerData.containsKey("pricePerItem")) {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            int amount = (Integer)playerData.get("amount");
            double pricePerItem = (Double)playerData.get("pricePerItem");
            double totalPrice = (double)amount * pricePerItem;
            if (!this.orderManager.isAmountValid(amount)) {
                int max = this.orderManager.getMaxItemPerOrder();
                int min = this.orderManager.getMinItemPerOrder();
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%min%", String.valueOf(min));
                if (max == -1) {
                    this.plugin.getLangManager().sendMessage(player, "amount-too-low", placeholders);
                } else {
                    placeholders.put("%max%", String.valueOf(max));
                    this.plugin.getLangManager().sendMessage(player, "amount-too-high", placeholders);
                }
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            if (!this.orderManager.isPriceValid(pricePerItem)) {
                int max = this.orderManager.getMaxPricePerItem();
                int min = this.orderManager.getMinPricePerItem();
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%min%", String.valueOf(min));
                if (max == -1) {
                    this.plugin.getLangManager().sendMessage(player, "price-too-low", placeholders);
                } else {
                    placeholders.put("%max%", String.valueOf(max));
                    this.plugin.getLangManager().sendMessage(player, "price-too-high", placeholders);
                }
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            if (this.orderManager.hasEconomy()) {
                double balance = this.orderManager.getEconomy().getBalance((OfflinePlayer)player);
                if (balance < totalPrice) {
                    this.plugin.getLangManager().sendMessage(player, "no-money");
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
                if (!this.orderManager.getEconomy().withdrawPlayer((OfflinePlayer)player, totalPrice).transactionSuccess()) {
                    this.plugin.getLangManager().sendMessage(player, "no-money");
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
            }
            if (selectedEntry != null) {
                material = selectedEntry.baseMaterial;
                itemName = selectedEntry.displayName;
                itemId = selectedEntry.getIdentifier();
                materialDisplayName = selectedEntry.displayName;
                HashMap<String, String> orderPlaceholders = new HashMap<String, String>();
                orderPlaceholders.put("%amount%", String.valueOf(amount));
                orderPlaceholders.put("%item%", itemName);
                orderPlaceholders.put("%price%", this.orderManager.formatCurrency(pricePerItem));
                orderPlaceholders.put("%total_price%", this.orderManager.formatCurrency(totalPrice));
                this.plugin.getLangManager().sendMessage(player, "order-created", orderPlaceholders);
            } else {
                material = (Material)playerData.get("material");
                itemName = this.formatMaterialName(material.name());
                itemId = material.name().toLowerCase();
                materialDisplayName = this.formatMaterialName(material.name());
                HashMap<String, String> orderPlaceholders = new HashMap<String, String>();
                orderPlaceholders.put("%amount%", String.valueOf(amount));
                orderPlaceholders.put("%item%", itemName);
                orderPlaceholders.put("%price%", this.orderManager.formatCurrency(pricePerItem));
                orderPlaceholders.put("%total_price%", this.orderManager.formatCurrency(totalPrice));
                this.plugin.getLangManager().sendMessage(player, "order-created", orderPlaceholders);
            }
            OrderItem orderItem = selectedEntry != null ? new OrderItem(itemName, Arrays.asList(""), pricePerItem, material, itemId, Collections.emptyList(), player.getUniqueId(), selectedEntry.type.name(), selectedEntry.subType, amount) : new OrderItem(itemName, Arrays.asList(""), pricePerItem, material, itemId, Collections.emptyList(), player.getUniqueId(), amount);
            this.orderManager.addOrderItem(orderItem);
            if (this.orderManager.isAnnounceOrders()) {
                String announceMessage = this.orderManager.getAnnounceMessage().replace("%owner%", player.getName()).replace("%requested-amount%", String.valueOf(amount)).replace("%requested-material%", materialDisplayName).replace("%price%", this.orderManager.formatCurrency(pricePerItem));
                String coloredMessage = ColorUtils.color(announceMessage);
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (!onlinePlayer.hasPermission("order.use")) continue;
                    onlinePlayer.sendMessage(coloredMessage);
                }
                Bukkit.getConsoleSender().sendMessage(coloredMessage);
            }
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.newOrderData.remove(player.getUniqueId());
            this.openYourOrdersGUI(player);
            return;
        }
        if (items.containsKey("item") && (itemConfig = (Map)items.get("item")) != null && slot == this.getIntFromObject(itemConfig.get("slot"), 12)) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.openListMaterialsGUI(player, 1);
            return;
        }
        if (items.containsKey("amount") && (amountConfig = (Map)items.get("amount")) != null && slot == this.getIntFromObject(amountConfig.get("slot"), 13)) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            boolean useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
            boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
            player.closeInventory();
            if (useSignAPI && this.plugin.getSignManager() != null) {
                this.plugin.getSignManager().openSignEditor(player, "amount", null, (p, input) -> {
                    if (input == null || input.isEmpty()) {
                        this.plugin.getLangManager().sendMessage((Player)p, "chat-input-cancel");
                        this.openNewOrderGUI((Player)p);
                        return;
                    }
                    this.processSignInput((Player)p, (String)input, "amount");
                });
            } else if (useChatAPI) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                int min = this.orderManager.getMinItemPerOrder();
                int max = this.orderManager.getMaxItemPerOrder();
                placeholders.put("%min%", String.valueOf(min));
                placeholders.put("%max%", max == -1 ? "unlimited" : String.valueOf(max));
                placeholders.put("%type%", "amount");
                this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
                this.startChatInput(player, "amount");
            } else {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.openNewOrderGUI(player);
            }
            return;
        }
        if (items.containsKey("price") && (priceConfig = (Map)items.get("price")) != null && slot == this.getIntFromObject(priceConfig.get("slot"), 14)) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            boolean useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
            boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
            player.closeInventory();
            if (useSignAPI && this.plugin.getSignManager() != null) {
                this.plugin.getSignManager().openSignEditor(player, "price", null, (p, input) -> {
                    if (input == null || input.isEmpty()) {
                        this.plugin.getLangManager().sendMessage((Player)p, "chat-input-cancel");
                        this.openNewOrderGUI((Player)p);
                        return;
                    }
                    this.processSignInput((Player)p, (String)input, "price");
                });
            } else if (useChatAPI) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                int min = this.orderManager.getMinPricePerItem();
                int max = this.orderManager.getMaxPricePerItem();
                placeholders.put("%min%", String.valueOf(min));
                placeholders.put("%max%", max == -1 ? "unlimited" : String.valueOf(max));
                placeholders.put("%type%", "price");
                this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
                this.startChatInput(player, "price");
            } else {
                this.plugin.getLangManager().sendMessage(player, "error");
                this.openNewOrderGUI(player);
            }
            return;
        }
    }

    private void processSignInput(Player player, String input, String type) {
        try {
            long value = this.parseAbbreviatedNumber(input);
            if (value < 0L) {
                this.plugin.getLangManager().sendMessage(player, "chat-input", Map.of("%type%", type));
                this.plugin.getSoundManager().playSound(player, "error");
                this.openNewOrderGUI(player);
                return;
            }
            if (type.equals("amount")) {
                int min = this.orderManager.getMinItemPerOrder();
                int max = this.orderManager.getMaxItemPerOrder();
                if (value < (long)min) {
                    this.plugin.getLangManager().sendMessage(player, "amount-too-low", Map.of("%min%", String.valueOf(min)));
                    this.plugin.getSoundManager().playSound(player, "error");
                    this.openNewOrderGUI(player);
                    return;
                }
                if (max != -1 && value > (long)max) {
                    this.plugin.getLangManager().sendMessage(player, "amount-too-high", Map.of("%max%", String.valueOf(max)));
                    this.plugin.getSoundManager().playSound(player, "error");
                    this.openNewOrderGUI(player);
                    return;
                }
                Map<String, Object> playerData = this.getPlayerNewOrderData(player);
                playerData.put("amount", (int)value);
                this.newOrderData.put(player.getUniqueId(), playerData);
                this.plugin.getLangManager().sendMessage(player, "amount-set", Map.of("%amount%", this.formatNumber(value)));
                this.plugin.getSoundManager().playSound(player, "gui-click");
            } else if (type.equals("price")) {
                int min = this.orderManager.getMinPricePerItem();
                int max = this.orderManager.getMaxPricePerItem();
                if (value < (long)min) {
                    this.plugin.getLangManager().sendMessage(player, "price-too-low", Map.of("%min%", String.valueOf(min)));
                    this.plugin.getSoundManager().playSound(player, "error");
                    this.openNewOrderGUI(player);
                    return;
                }
                if (max != -1 && value > (long)max) {
                    this.plugin.getLangManager().sendMessage(player, "price-too-high", Map.of("%max%", String.valueOf(max)));
                    this.plugin.getSoundManager().playSound(player, "error");
                    this.openNewOrderGUI(player);
                    return;
                }
                Map<String, Object> playerData = this.getPlayerNewOrderData(player);
                playerData.put("pricePerItem", value);
                this.newOrderData.put(player.getUniqueId(), playerData);
                this.plugin.getLangManager().sendMessage(player, "price-set", Map.of("%price%", this.formatNumber(value)));
                this.plugin.getSoundManager().playSound(player, "gui-click");
            }
            this.openNewOrderGUI(player);
        }
        catch (NumberFormatException e) {
            this.plugin.getLangManager().sendMessage(player, "chat-input", Map.of("%type%", type));
            this.plugin.getSoundManager().playSound(player, "error");
            this.openNewOrderGUI(player);
        }
    }

    private long parseAbbreviatedNumber(String input) {
        if (input == null || input.isEmpty()) {
            return -1L;
        }
        input = input.trim().toLowerCase();
        char lastChar = (input = input.replace(",", "")).charAt(input.length() - 1);
        if (Character.isLetter(lastChar)) {
            String numberPart = input.substring(0, input.length() - 1);
            try {
                double value = Double.parseDouble(numberPart);
                switch (lastChar) {
                    case 'k': {
                        return (long)(value * 1000.0);
                    }
                    case 'm': {
                        return (long)(value * 1000000.0);
                    }
                    case 'b': {
                        return (long)(value * 1.0E9);
                    }
                    case 't': {
                        return (long)(value * 1.0E12);
                    }
                }
                return -1L;
            }
            catch (NumberFormatException e) {
                return -1L;
            }
        }
        try {
            return Long.parseLong(input);
        }
        catch (NumberFormatException e) {
            return -1L;
        }
    }

    private void startChatInput(Player player, String type) {
        Map<String, Object> playerData = this.getPlayerNewOrderData(player);
        playerData.put("awaiting_input", type);
        this.newOrderData.put(player.getUniqueId(), playerData);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Player player = (Player)event.getPlayer();
        UUID playerId = player.getUniqueId();
        String title = event.getView().getTitle();
        String strippedTitle = ColorUtils.stripColors((String)title);
        String orderViewBaseTitle = this.orderManager.getOrderViewTitle(1);
        orderViewBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)orderViewBaseTitle));
        orderViewBaseTitle = orderViewBaseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim();
        String yourOrdersBaseTitle = this.orderManager.getYourOrdersTitle();
        yourOrdersBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)yourOrdersBaseTitle));
        String newOrderBaseTitle = this.orderManager.getNewOrderTitle();
        newOrderBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)newOrderBaseTitle));
        String selectItemBaseTitle = this.materialsManager.getListMaterialsTitle(1);
        selectItemBaseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)selectItemBaseTitle));
        selectItemBaseTitle = selectItemBaseTitle.replaceAll("\\s*\\([^)]*\\)\\s*$", "").trim();
        if (strippedTitle.contains(orderViewBaseTitle) || strippedTitle.contains(yourOrdersBaseTitle) || strippedTitle.contains(newOrderBaseTitle) || strippedTitle.contains(selectItemBaseTitle)) {
            if (this.orderViewHandler.getIgnoreCloseEvents().contains(playerId)) {
                return;
            }
            this.playerPages.remove(playerId);
            this.orderViewHandler.getSearchQuery().remove(playerId);
            this.orderViewHandler.getSearchMode().remove(playerId);
            this.orderViewHandler.getIgnoreCloseEvents().remove(playerId);
        }
    }

    public OrderViewHandler getOrderViewHandler() {
        return this.orderViewHandler;
    }
}

