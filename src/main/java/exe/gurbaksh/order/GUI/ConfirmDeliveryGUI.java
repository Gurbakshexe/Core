package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.GUI.OrderGUI;
import exe.gurbaksh.order.Manager.ConfirmDeliveryManager;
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
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public class ConfirmDeliveryGUI
implements Listener {
    private final Order plugin;
    private final OrderManager orderManager;
    private final OrderDeliveryManager deliveryManager;
    private final MaterialsManager materialsManager;
    private final ConfirmDeliveryManager confirmDeliveryManager;
    private final OrderGUI orderGUI;
    private final Map<UUID, DeliveryData> deliveryDataMap;
    private final Map<UUID, Inventory> openInventories;
    private final Set<UUID> processedDeliveries;
    private final Map<String, Boolean> correctItemCache = new ConcurrentHashMap<String, Boolean>();
    private final Map<String, PotionEffectType> potionEffectCache = new HashMap<String, PotionEffectType>();
    private static final int CACHE_SIZE = 500;

    public ConfirmDeliveryGUI(Order plugin, OrderManager orderManager, OrderDeliveryManager deliveryManager, MaterialsManager materialsManager, ConfirmDeliveryManager confirmDeliveryManager, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.deliveryManager = deliveryManager;
        this.materialsManager = materialsManager;
        this.confirmDeliveryManager = confirmDeliveryManager;
        this.orderGUI = orderGUI;
        this.deliveryDataMap = new HashMap<UUID, DeliveryData>();
        this.openInventories = new HashMap<UUID, Inventory>();
        this.processedDeliveries = new HashSet<UUID>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openConfirmDeliveryGUI(Player player, OrderItem order, int totalAmount, List<ItemStack> items) {
        this.openConfirmDeliveryGUI(player, order, totalAmount, items, new ArrayList<ItemStack>());
    }

    public void openConfirmDeliveryGUI(Player player, OrderItem order, int totalAmount, List<ItemStack> items, List<ItemStack> shulkerBoxes) {
        UUID playerId = player.getUniqueId();
        this.deliveryDataMap.remove(playerId);
        this.openInventories.remove(playerId);
        this.processedDeliveries.remove(playerId);
        this.deliveryDataMap.put(playerId, new DeliveryData(order, items, shulkerBoxes, totalAmount));
        String title = ColorUtils.color(this.confirmDeliveryManager.getConfirmDeliveryTitle());
        int rows = this.confirmDeliveryManager.getConfirmDeliveryRows();
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.openInventories.put(playerId, gui);
        this.addGuiItems(gui, player, order, totalAmount);
        player.openInventory(gui);
    }

    private void addGuiItems(Inventory gui, Player player, OrderItem order, int totalAmount) {
        List<String> lore;
        String displayName;
        String materialName;
        int slot;
        Map<String, Object> items = this.confirmDeliveryManager.getConfirmDeliveryItems();
        Map<String, Object> sourceItemConfig = this.orderManager.getSourceItemConfig();
        for (int i = 0; i < gui.getSize(); ++i) {
            gui.setItem(i, null);
        }
        if (items.containsKey("cancel")) {
            Map cancelConfig = (Map)items.get("cancel");
            slot = this.getIntFromObject(cancelConfig.get("slot"), 30);
            materialName = (String)cancelConfig.get("material");
            displayName = (String)cancelConfig.get("name");
            lore = (List)cancelConfig.get("lore");
            Material material = Material.getMaterial((String)materialName);
            if (material == null || !material.isItem()) {
                material = Material.RED_STAINED_GLASS_PANE;
            }
            ItemStack cancelItem = this.createItem(material, displayName, lore);
            gui.setItem(slot, cancelItem);
        }
        if (items.containsKey("confirm")) {
            Map confirmConfig = (Map)items.get("confirm");
            slot = this.getIntFromObject(confirmConfig.get("slot"), 32);
            materialName = (String)confirmConfig.get("material");
            displayName = (String)confirmConfig.get("name");
            lore = (List)confirmConfig.get("lore");
            int totalAmountWithShulkers = totalAmount;
            DeliveryData data = null;
            for (Map.Entry<UUID, DeliveryData> entry : this.deliveryDataMap.entrySet()) {
                if (entry.getValue().getOrder() != order) continue;
                data = entry.getValue();
                break;
            }
            if (data != null && data.getShulkerBoxes() != null) {
                for (ItemStack shulkerBox : data.getShulkerBoxes()) {
                    if (shulkerBox == null || shulkerBox.getType() == Material.AIR) continue;
                    totalAmountWithShulkers += this.countCorrectItemsInShulkerBox(shulkerBox, order);
                }
            }
            int remainingAmount = order.getRemainingAmount();
            int acceptedAmount = Math.min(totalAmountWithShulkers, remainingAmount);
            double acceptedReward = order.getPricePerItem() * (double)acceptedAmount;
            String formattedAccepted = this.orderManager.formatCurrency(acceptedReward);
            ArrayList<String> processedLore = new ArrayList<String>();
            for (String line : lore) {
                String processedLine = line.replace("%price_receive%", formattedAccepted).replace("%amount%", String.valueOf(acceptedAmount)).replace("%total%", String.valueOf(totalAmountWithShulkers)).replace("%remaining%", String.valueOf(remainingAmount));
                processedLore.add(processedLine);
            }
            Material material = Material.getMaterial((String)materialName);
            if (material == null || !material.isItem()) {
                material = Material.LIME_STAINED_GLASS_PANE;
            }
            ItemStack confirmItem = this.createItem(material, displayName, processedLore);
            gui.setItem(slot, confirmItem);
        }
        if (items.containsKey("source-item")) {
            Map sourceItem = (Map)items.get("source-item");
            slot = this.getIntFromObject(sourceItem.get("slot"), 31);
            ItemStack orderItem = order.toItemStack(this.orderManager, sourceItemConfig);
            if (orderItem != null) {
                gui.setItem(slot, orderItem);
            }
        }
    }

    private int countCorrectItemsInShulkerBox(ItemStack shulkerBox, OrderItem order) {
        if (!(shulkerBox.getItemMeta() instanceof BlockStateMeta)) {
            return 0;
        }
        BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
        if (!meta.hasBlockState()) {
            return 0;
        }
        BlockState state = meta.getBlockState();
        if (!(state instanceof ShulkerBox)) {
            return 0;
        }
        ShulkerBox shulker = (ShulkerBox)state;
        Inventory shulkerInv = shulker.getInventory();
        int count = 0;
        for (ItemStack boxItem : shulkerInv.getContents()) {
            if (boxItem == null || boxItem.getType() == Material.AIR || !this.isCorrectItemCached(boxItem, order)) continue;
            count += boxItem.getAmount();
        }
        return count;
    }

    private boolean isCorrectItemCached(ItemStack item, OrderItem order) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        String cacheKey = item.getType().name() + "_" + order.getMaterial().name() + "_" + order.isSpecialItem();
        if (this.correctItemCache.containsKey(cacheKey)) {
            return this.correctItemCache.get(cacheKey);
        }
        boolean result = this.isCorrectItem(item, order);
        if (this.correctItemCache.size() > 500) {
            this.correctItemCache.clear();
        }
        this.correctItemCache.put(cacheKey, result);
        return result;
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
        String baseTitle = this.confirmDeliveryManager.getConfirmDeliveryTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals((Object)player.getOpenInventory().getTopInventory())) {
            return;
        }
        event.setCancelled(true);
        DeliveryData data = this.deliveryDataMap.get(player.getUniqueId());
        if (data == null) {
            player.closeInventory();
            return;
        }
        int slot = event.getSlot();
        Map<String, Object> items = this.confirmDeliveryManager.getConfirmDeliveryItems();
        int cancelSlot = -1;
        int confirmSlot = -1;
        if (items.containsKey("cancel")) {
            cancelSlot = this.getIntFromObject(((Map)items.get("cancel")).get("slot"), 30);
        }
        if (items.containsKey("confirm")) {
            confirmSlot = this.getIntFromObject(((Map)items.get("confirm")).get("slot"), 32);
        }
        if (slot == cancelSlot) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.handleCancel(player, data);
        } else if (slot == confirmSlot) {
            this.plugin.getSoundManager().playSound(player, "gui-click");
            this.handleConfirm(player, data);
        } else if (event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR) {
            this.plugin.getSoundManager().playSound(player, "error");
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
        String baseTitle = this.confirmDeliveryManager.getConfirmDeliveryTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        DeliveryData data = this.deliveryDataMap.get(player.getUniqueId());
        if (data == null) {
            return;
        }
        Inventory topInventory = event.getView().getTopInventory();
        Iterator iterator = event.getRawSlots().iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            if (slot >= topInventory.getSize()) continue;
            event.setCancelled(true);
            return;
        }
    }

    private void handleCancel(Player player, DeliveryData data) {
        UUID playerId = player.getUniqueId();
        if (this.processedDeliveries.contains(playerId)) {
            return;
        }
        this.processedDeliveries.add(playerId);
        for (ItemStack item : data.getItems()) {
            player.getInventory().addItem(new ItemStack[]{item});
        }
        for (ItemStack box : data.getShulkerBoxes()) {
            player.getInventory().addItem(new ItemStack[]{box});
        }
        player.closeInventory();
        this.plugin.getLangManager().sendMessage(player, "delivery-cancelled");
        this.deliveryDataMap.remove(playerId);
        this.openInventories.remove(playerId);
        if (this.plugin.getOrderGUI() != null) {
            this.plugin.getOrderGUI().openOrderGUI(player, 1);
        }
        if (this.plugin.isFolia()) {
            player.getScheduler().runDelayed((Plugin)this.plugin, task -> this.processedDeliveries.remove(playerId), null, 20L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processedDeliveries.remove(playerId), 20L);
        }
    }

    private void handleConfirm(Player player, DeliveryData data) {
        UUID playerId = player.getUniqueId();
        if (this.processedDeliveries.contains(playerId)) {
            return;
        }
        this.processedDeliveries.add(playerId);
        OrderItem order = data.getOrder();
        int totalAmount = data.getTotalAmount();
        List<ItemStack> itemsToDeliver = data.getItems();
        List<ItemStack> shulkerBoxesToReturn = data.getShulkerBoxes();
        this.deliveryDataMap.remove(playerId);
        for (ItemStack item : itemsToDeliver) {
            if (this.isCorrectItemCached(item, order)) continue;
            for (ItemStack returnItem : itemsToDeliver) {
                player.getInventory().addItem(new ItemStack[]{returnItem});
            }
            for (ItemStack returnBox : shulkerBoxesToReturn) {
                player.getInventory().addItem(new ItemStack[]{returnBox});
            }
            this.processedDeliveries.remove(playerId);
            player.closeInventory();
            return;
        }
        OrderItem latestOrder = this.orderManager.getOrderItemByUuid(order.getOrderUuid());
        if (latestOrder == null || !latestOrder.isActive() || latestOrder.getRemainingAmount() <= 0) {
            this.plugin.getLangManager().sendMessage(player, "error");
            this.plugin.getSoundManager().playSound(player, "error");
            this.handleCancel(player, data);
            this.processedDeliveries.remove(playerId);
            return;
        }
        int remainingAmount = latestOrder.getRemainingAmount();
        ArrayList<ItemStack> allItemsToDeliver = new ArrayList<ItemStack>(itemsToDeliver);
        ArrayList<ItemStack> itemsToLeaveInShulker = new ArrayList<ItemStack>();
        for (ItemStack itemStack : shulkerBoxesToReturn) {
            BlockState state;
            BlockStateMeta meta;
            if (itemStack == null || itemStack.getType() == Material.AIR || !(itemStack.getItemMeta() instanceof BlockStateMeta) || (meta = (BlockStateMeta)itemStack.getItemMeta()) == null || !meta.hasBlockState() || !((state = meta.getBlockState()) instanceof ShulkerBox)) continue;
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInv = shulker.getInventory();
            for (ItemStack boxItem : shulkerInv.getContents()) {
                if (boxItem == null || boxItem.getType() == Material.AIR) continue;
                if (this.isCorrectItemCached(boxItem, order)) {
                    allItemsToDeliver.add(boxItem.clone());
                    continue;
                }
                itemsToLeaveInShulker.add(boxItem.clone());
            }
            shulkerInv.clear();
            for (ItemStack leaveItem : itemsToLeaveInShulker) {
                shulkerInv.addItem(new ItemStack[]{leaveItem});
            }
            itemsToLeaveInShulker.clear();
            meta.setBlockState((BlockState)shulker);
            itemStack.setItemMeta((ItemMeta)meta);
        }
        int totalAmountAll = 0;
        for (ItemStack item : allItemsToDeliver) {
            totalAmountAll += item.getAmount();
        }
        if (totalAmountAll == 0) {
            this.plugin.getLangManager().sendMessage(player, "no-items-to-deliver");
            this.plugin.getSoundManager().playSound(player, "error");
            for (ItemStack box : shulkerBoxesToReturn) {
                if (box == null || box.getType() == Material.AIR) continue;
                player.getInventory().addItem(new ItemStack[]{box});
            }
            player.closeInventory();
            this.processedDeliveries.remove(playerId);
            return;
        }
        int n = latestOrder.getRemainingAmount();
        if (totalAmountAll > n) {
            ArrayList<ItemStack> itemsToKeep = new ArrayList<ItemStack>();
            ArrayList<ItemStack> itemsToReturn = new ArrayList<ItemStack>();
            int amountNeeded = n;
            for (ItemStack item : allItemsToDeliver) {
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
            if (!shulkerBoxesToReturn.isEmpty() && !itemsToReturn.isEmpty()) {
                BlockState state;
                BlockStateMeta meta;
                ItemStack targetShulker = shulkerBoxesToReturn.get(0);
                ItemStack boxToReturn = targetShulker.clone();
                boxToReturn.setAmount(1);
                if (boxToReturn.getItemMeta() instanceof BlockStateMeta && (meta = (BlockStateMeta)boxToReturn.getItemMeta()) != null && meta.hasBlockState() && (state = meta.getBlockState()) instanceof ShulkerBox) {
                    ShulkerBox shulker = (ShulkerBox)state;
                    Inventory shulkerInv = shulker.getInventory();
                    for (ItemStack returnItem : itemsToReturn) {
                        shulkerInv.addItem(new ItemStack[]{returnItem});
                    }
                    meta.setBlockState((BlockState)shulker);
                    boxToReturn.setItemMeta((ItemMeta)meta);
                    shulkerBoxesToReturn.clear();
                    shulkerBoxesToReturn.add(boxToReturn);
                }
            } else {
                for (ItemStack returnItem : itemsToReturn) {
                    player.getInventory().addItem(new ItemStack[]{returnItem});
                }
            }
            OrderDeliveryManager.DeliveryResult result = this.deliveryManager.deliverItems(player, latestOrder, n, itemsToKeep);
            if (result.isSuccess()) {
                this.plugin.getSoundManager().playSound(player, "delivery-notify");
                OrderItem updatedOrder = this.orderManager.getOrderItemByUuid(order.getOrderUuid());
                if (updatedOrder != null && updatedOrder.getRemainingAmount() <= 0) {
                    this.plugin.getLangManager().sendMessage(player, "order-finished");
                }
            } else {
                player.sendMessage(ColorUtils.color(result.getMessage()));
                this.plugin.getSoundManager().playSound(player, "error");
                for (ItemStack item : itemsToKeep) {
                    player.getInventory().addItem(new ItemStack[]{item});
                }
                for (ItemStack returnItem : itemsToReturn) {
                    player.getInventory().addItem(new ItemStack[]{returnItem});
                }
            }
        } else {
            OrderDeliveryManager.DeliveryResult result = this.deliveryManager.deliverItems(player, latestOrder, totalAmountAll, allItemsToDeliver);
            if (result.isSuccess()) {
                this.plugin.getSoundManager().playSound(player, "delivery-notify");
                OrderItem updatedOrder = this.orderManager.getOrderItemByUuid(order.getOrderUuid());
                if (updatedOrder != null && updatedOrder.getRemainingAmount() <= 0) {
                    this.plugin.getLangManager().sendMessage(player, "order-finished");
                }
            } else {
                player.sendMessage(ColorUtils.color(result.getMessage()));
                this.plugin.getSoundManager().playSound(player, "error");
                for (ItemStack item : allItemsToDeliver) {
                    player.getInventory().addItem(new ItemStack[]{item});
                }
            }
        }
        for (ItemStack box : shulkerBoxesToReturn) {
            if (box == null || box.getType() == Material.AIR) continue;
            player.getInventory().addItem(new ItemStack[]{box});
        }
        player.closeInventory();
        this.deliveryDataMap.remove(playerId);
        this.openInventories.remove(playerId);
        if (this.plugin.getOrderGUI() != null) {
            this.plugin.getOrderGUI().openOrderGUI(player, 1);
        }
        if (this.plugin.isFolia()) {
            player.getScheduler().runDelayed((Plugin)this.plugin, task -> this.processedDeliveries.remove(playerId), null, 20L);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processedDeliveries.remove(playerId), 20L);
        }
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
        if (!this.orderManager.isDeliveringCheckIgnoreLore() && !this.isNameMatching(item, order)) {
            return false;
        }
        if (order.isSpecialItem()) {
            String itemType = order.getItemType();
            String subType = order.getSubType();
            if (itemType == null || subType == null) {
                return false;
            }
            switch (itemType.toUpperCase()) {
                case "ENCHANTED_BOOK": {
                    return this.isCorrectEnchantedBook(item, subType);
                }
                case "POTION": {
                    return this.isCorrectPotion(item, subType);
                }
                case "TIPPED_ARROW": {
                    return this.isCorrectTippedArrow(item, subType);
                }
            }
            return true;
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

    private boolean isCorrectEnchantedBook(ItemStack item, String expectedSubType) {
        String expectedEnchantName;
        if (!(item.getItemMeta() instanceof EnchantmentStorageMeta)) {
            return false;
        }
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta)item.getItemMeta();
        Map storedEnchants = meta.getStoredEnchants();
        if (storedEnchants.isEmpty()) {
            return false;
        }
        String[] parts = expectedSubType.split("_");
        int expectedLevel = 1;
        if (parts.length >= 2) {
            try {
                expectedLevel = Integer.parseInt(parts[parts.length - 1]);
                StringBuilder nameBuilder = new StringBuilder();
                for (int i = 0; i < parts.length - 1; ++i) {
                    if (i > 0) {
                        nameBuilder.append("_");
                    }
                    nameBuilder.append(parts[i]);
                }
                expectedEnchantName = nameBuilder.toString();
            }
            catch (NumberFormatException e) {
                expectedEnchantName = expectedSubType;
            }
        } else {
            expectedEnchantName = expectedSubType;
        }
        for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)storedEnchants.entrySet()) {
            String expectedKey;
            String enchantKey = ((Enchantment)entry.getKey()).getKey().getKey().toLowerCase();
            if (!enchantKey.equals(expectedKey = expectedEnchantName.toLowerCase()) && !enchantKey.replace("_", "").equals(expectedKey.replace("_", ""))) continue;
            return (Integer)entry.getValue() == expectedLevel;
        }
        return false;
    }

    private boolean isCorrectPotion(ItemStack item, String expectedSubType) {
        if (!(item.getItemMeta() instanceof PotionMeta)) {
            return false;
        }
        PotionMeta meta = (PotionMeta)item.getItemMeta();
        String originalSubType = expectedSubType;
        boolean isSplash = item.getType() == Material.SPLASH_POTION;
        boolean isLingering = item.getType() == Material.LINGERING_POTION;
        boolean isNormal = item.getType() == Material.POTION;
        String cleanName = expectedSubType;
        boolean expectedIsSplash = false;
        boolean expectedIsLingering = false;
        int expectedDuration = 3600;
        int expectedAmplifier = 0;
        if (cleanName.startsWith("SPLASH_")) {
            expectedIsSplash = true;
            cleanName = cleanName.substring(7);
        } else if (cleanName.startsWith("LINGERING_")) {
            expectedIsLingering = true;
            cleanName = cleanName.substring(10);
        }
        if (cleanName.startsWith("LONG_")) {
            expectedDuration = 9600;
            cleanName = cleanName.substring(5);
        } else if (cleanName.startsWith("STRONG_")) {
            expectedAmplifier = 1;
            cleanName = cleanName.substring(7);
        }
        if (expectedIsSplash && !isSplash) {
            return false;
        }
        if (expectedIsLingering && !isLingering) {
            return false;
        }
        if (!(expectedIsSplash || expectedIsLingering || isNormal)) {
            return false;
        }
        PotionEffectType expectedEffectType = this.getPotionEffectTypeCached(cleanName);
        if (expectedEffectType == null) {
            return false;
        }
        if (meta.hasCustomEffects()) {
            for (PotionEffect effect : meta.getCustomEffects()) {
                if (!effect.getType().equals(expectedEffectType) || effect.getDuration() != expectedDuration || effect.getAmplifier() != expectedAmplifier) continue;
                return true;
            }
        }
        try {
            PotionType basePotionType;
            if (meta.hasBasePotionType() && (basePotionType = meta.getBasePotionType()) != null && basePotionType.toString().equals(originalSubType)) {
                return true;
            }
        }
        catch (NoSuchMethodError noSuchMethodError) { CoreLog.warn("ConfirmDeliveryGUI", noSuchMethodError); }
        return false;
    }

    private boolean isCorrectTippedArrow(ItemStack item, String expectedSubType) {
        if (!(item.getItemMeta() instanceof PotionMeta)) {
            return false;
        }
        if (item.getType() != Material.TIPPED_ARROW) {
            return false;
        }
        PotionMeta meta = (PotionMeta)item.getItemMeta();
        String cleanName = expectedSubType;
        int expectedDuration = 3600;
        int expectedAmplifier = 0;
        if (cleanName.startsWith("LONG_")) {
            expectedDuration = 9600;
            cleanName = cleanName.substring(5);
        } else if (cleanName.startsWith("STRONG_")) {
            expectedAmplifier = 1;
            cleanName = cleanName.substring(7);
        }
        if (cleanName.startsWith("SPLASH_")) {
            cleanName = cleanName.substring(7);
        } else if (cleanName.startsWith("LINGERING_")) {
            cleanName = cleanName.substring(10);
        }
        PotionEffectType expectedEffectType = this.getPotionEffectTypeCached(cleanName);
        if (expectedEffectType == null) {
            return false;
        }
        if (meta.hasCustomEffects()) {
            for (PotionEffect effect : meta.getCustomEffects()) {
                if (!effect.getType().equals(expectedEffectType) || effect.getDuration() != expectedDuration || effect.getAmplifier() != expectedAmplifier) continue;
                return true;
            }
        }
        try {
            PotionType basePotionType;
            if (meta.hasBasePotionType() && (basePotionType = meta.getBasePotionType()) != null && basePotionType.toString().contains(cleanName)) {
                return true;
            }
        }
        catch (NoSuchMethodError noSuchMethodError) { CoreLog.warn("ConfirmDeliveryGUI", noSuchMethodError); }
        return false;
    }

    private PotionEffectType getPotionEffectTypeCached(String name) {
        String upperName = name.toUpperCase();
        if (this.potionEffectCache.containsKey(upperName)) {
            return this.potionEffectCache.get(upperName);
        }
        PotionEffectType result = this.getPotionEffectType(name);
        this.potionEffectCache.put(upperName, result);
        return result;
    }

    private PotionEffectType getPotionEffectType(String name) {
        String upperName = name.toUpperCase();
        if (upperName.equals("FIRE_RESISTANCE")) {
            return PotionEffectType.FIRE_RESISTANCE;
        }
        if (upperName.equals("STRENGTH")) {
            return PotionEffectType.STRENGTH;
        }
        if (upperName.equals("SPEED") || upperName.equals("SWIFTNESS")) {
            return PotionEffectType.SPEED;
        }
        if (upperName.equals("SLOWNESS")) {
            return PotionEffectType.SLOWNESS;
        }
        if (upperName.equals("POISON")) {
            return PotionEffectType.POISON;
        }
        if (upperName.equals("REGENERATION")) {
            return PotionEffectType.REGENERATION;
        }
        if (upperName.equals("WEAKNESS")) {
            return PotionEffectType.WEAKNESS;
        }
        if (upperName.equals("NIGHT_VISION")) {
            return PotionEffectType.NIGHT_VISION;
        }
        if (upperName.equals("INVISIBILITY")) {
            return PotionEffectType.INVISIBILITY;
        }
        if (upperName.equals("WATER_BREATHING")) {
            return PotionEffectType.WATER_BREATHING;
        }
        if (upperName.equals("HEALING") || upperName.equals("INSTANT_HEALTH")) {
            return PotionEffectType.INSTANT_HEALTH;
        }
        if (upperName.equals("HARMING")) {
            return PotionEffectType.INSTANT_DAMAGE;
        }
        if (upperName.equals("JUMP") || upperName.equals("LEAPING")) {
            return PotionEffectType.JUMP_BOOST;
        }
        if (upperName.equals("LUCK")) {
            return PotionEffectType.LUCK;
        }
        if (upperName.equals("SLOW_FALLING")) {
            return PotionEffectType.SLOW_FALLING;
        }
        if (upperName.equals("TURTLE_MASTER")) {
            return PotionEffectType.getByName((String)"TURTLE_MASTER");
        }
        if (upperName.equals("DOLPHINS_GRACE")) {
            return PotionEffectType.getByName((String)"DOLPHINS_GRACE");
        }
        if (upperName.equals("CONDUIT_POWER")) {
            return PotionEffectType.getByName((String)"CONDUIT_POWER");
        }
        if (upperName.equals("BAD_OMEN")) {
            return PotionEffectType.getByName((String)"BAD_OMEN");
        }
        if (upperName.equals("HERO_OF_THE_VILLAGE")) {
            return PotionEffectType.getByName((String)"HERO_OF_THE_VILLAGE");
        }
        if (upperName.equals("DARKNESS")) {
            return PotionEffectType.getByName((String)"DARKNESS");
        }
        PotionEffectType result = PotionEffectType.getByName((String)upperName);
        if (result != null) {
            return result;
        }
        return null;
    }

    private String stripColors(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\u00a7[0-9a-fk-or]", "").replaceAll("&[0-9a-fk-or]", "");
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
        String baseTitle = this.confirmDeliveryManager.getConfirmDeliveryTitle();
        if (!strippedTitle.contains(baseTitle = ColorUtils.stripColors((String)ColorUtils.color((String)baseTitle)))) {
            return;
        }
        Inventory closedInventory = event.getInventory();
        Inventory trackedInventory = this.openInventories.get(playerId);
        if (trackedInventory != null && trackedInventory.equals((Object)closedInventory)) {
            DeliveryData data;
            if (!this.processedDeliveries.contains(playerId) && (data = this.deliveryDataMap.get(playerId)) != null) {
                for (ItemStack item : data.getItems()) {
                    player.getInventory().addItem(new ItemStack[]{item});
                }
                for (ItemStack box : data.getShulkerBoxes()) {
                    player.getInventory().addItem(new ItemStack[]{box});
                }
                this.plugin.getLangManager().sendMessage(player, "delivery-cancelled");
            }
            this.deliveryDataMap.remove(playerId);
            this.openInventories.remove(playerId);
            this.processedDeliveries.remove(playerId);
        }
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

    private static class DeliveryData {
        private final OrderItem order;
        private final List<ItemStack> items;
        private final List<ItemStack> shulkerBoxes;
        private final int totalAmount;
        private int acceptedAmount;

        public DeliveryData(OrderItem order, List<ItemStack> items, List<ItemStack> shulkerBoxes, int totalAmount) {
            this.order = order;
            this.items = items;
            this.shulkerBoxes = shulkerBoxes;
            this.totalAmount = totalAmount;
            this.acceptedAmount = totalAmount;
        }

        public OrderItem getOrder() {
            return this.order;
        }

        public List<ItemStack> getItems() {
            return this.items;
        }

        public List<ItemStack> getShulkerBoxes() {
            return this.shulkerBoxes;
        }

        public int getTotalAmount() {
            return this.totalAmount;
        }

        public int getAcceptedAmount() {
            return this.acceptedAmount;
        }

        public void setAcceptedAmount(int acceptedAmount) {
            this.acceptedAmount = acceptedAmount;
        }
    }
}

