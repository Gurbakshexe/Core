package exe.gurbaksh.sell.manager;

import exe.gurbaksh.sell.manager.LangManager;
import exe.gurbaksh.sell.manager.LevelManager;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.manager.WorthManager;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.util.HashMap;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

public class WorthItemManager {
    private final PriceManager priceManager;
    private final CurrencyFormatter currencyFormatter;
    private final LangManager langManager;
    private final SellManager sellManager;
    private final WorthManager worthManager;
    private boolean shulkerSupportEnabled;

    public WorthItemManager(PriceManager priceManager, CurrencyFormatter currencyFormatter, LangManager langManager, SellManager sellManager) {
        this.priceManager = priceManager;
        this.currencyFormatter = currencyFormatter;
        this.langManager = langManager;
        this.sellManager = sellManager;
        this.shulkerSupportEnabled = sellManager.isShulkerSupportEnabled();
        this.worthManager = sellManager.getPlugin().getWorthManager();
    }

    public void showItemWorth(Player player, Material material) {
        Double basePrice = this.priceManager.getPrice(material);
        if (basePrice != null && basePrice > 0.0) {
            String category;
            double finalPrice = basePrice;
            LevelManager levelManager = this.sellManager.getPlugin().getLevelManager();
            if (levelManager != null && (category = levelManager.getCategory(material)) != null) {
                finalPrice = this.sellManager.getPlugin().isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
            }
            String formattedPrice = this.currencyFormatter.format(finalPrice);
            String itemName = this.formatMaterialName(material);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("item", itemName);
            placeholders.put("price", formattedPrice);
            String message = this.langManager.getMessageWithoutPrefix("action-bars.item-worth", placeholders);
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getSellSuccessSound(), 1.0f, 1.0f);
        } else {
            String itemName = this.formatMaterialName(material);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("item", itemName);
            String message = this.langManager.getMessageWithoutPrefix("action-bars.item-not-sellable", placeholders);
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
        }
    }

    public void showHeldItemWorth(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item == null || item.getType() == Material.AIR) {
            String message = this.langManager.getMessageWithoutPrefix("action-bars.no-item-in-hand");
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
            return;
        }
        this.updateItemWorthLoreInstant(player, item);
        if (this.shulkerSupportEnabled && this.isShulkerBox(item)) {
            this.showShulkerBoxWorth(player, item);
            return;
        }
        this.showItemStackWorth(player, item);
    }

    private void updateItemWorthLoreInstant(Player player, ItemStack item) {
        if (this.worthManager != null && this.worthManager.isEnabled()) {
            this.worthManager.forceUpdatePlayer(player);
        }
    }

    public void showShulkerBoxWorth(Player player, ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            String message = this.langManager.getMessageWithoutPrefix("action-bars.invalid-item");
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
            return;
        }
        double totalValue = this.calculateTotalShulkerBoxValue(player, shulkerBox);
        int itemCount = this.countItemsInShulkerBox(shulkerBox);
        String shulkerName = this.getItemDisplayName(shulkerBox);
        if (totalValue > 0.0) {
            Object message;
            String formattedValue = this.currencyFormatter.format(totalValue);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("item", shulkerName);
            placeholders.put("price", formattedValue);
            placeholders.put("count", String.valueOf(itemCount));
            if (itemCount > 0) {
                message = this.langManager.getMessageWithoutPrefix("action-bars.shulker-worth", placeholders);
                if (message == null || ((String)message).isEmpty()) {
                    message = "&f" + shulkerName + " is &#0bf52b" + formattedValue + " &fworth &7(" + itemCount + " items)";
                }
            } else {
                message = this.langManager.getMessageWithoutPrefix("action-bars.shulker-empty", placeholders);
                if (message == null || ((String)message).isEmpty()) {
                    message = "&f" + shulkerName + " is &#0bf52b" + formattedValue + " &fworth &7(empty)";
                }
            }
            player.sendActionBar((String)message);
            player.playSound(player.getLocation(), this.sellManager.getSellSuccessSound(), 1.0f, 1.0f);
        } else {
            this.sendEmptyShulkerMessage(player, shulkerName);
        }
    }

    public double calculateTotalShulkerBoxValue(Player player, ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0.0;
        }
        double totalValue = 0.0;
        LevelManager levelManager = this.sellManager.getPlugin().getLevelManager();
        boolean sellMultiEnabled = this.sellManager.getPlugin().isSellMultiEnabled();
        try {
            BlockStateMeta meta;
            Double shulkerBoxBasePrice = this.getItemPrice(shulkerBox);
            if (shulkerBoxBasePrice != null && shulkerBoxBasePrice > 0.0) {
                String category;
                double finalPrice = shulkerBoxBasePrice;
                if (levelManager != null && (category = levelManager.getCategoryForItem(shulkerBox)) != null) {
                    finalPrice = sellMultiEnabled ? levelManager.calculatePriceWithMultiplier(player, category, shulkerBoxBasePrice) : shulkerBoxBasePrice.doubleValue();
                }
                totalValue += finalPrice;
            }
            if ((meta = (BlockStateMeta)shulkerBox.getItemMeta()) == null) {
                return totalValue;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return totalValue;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                String category;
                Double basePrice;
                if (item == null || item.getType() == Material.AIR || (basePrice = this.getItemPrice(item)) == null || !(basePrice > 0.0)) continue;
                double finalPrice = basePrice;
                if (levelManager != null && (category = levelManager.getCategoryForItem(item)) != null) {
                    finalPrice = sellMultiEnabled ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
                }
                totalValue += finalPrice * (double)item.getAmount();
            }
        }
        catch (Exception e) {
            return totalValue;
        }
        return totalValue;
    }

    public void showItemStackWorth(Player player, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            String message = this.langManager.getMessageWithoutPrefix("action-bars.invalid-item");
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
            return;
        }
        Double basePrice = this.getItemPrice(item);
        if (basePrice != null && basePrice > 0.0) {
            Object message;
            String category;
            double finalPrice = basePrice;
            LevelManager levelManager = this.sellManager.getPlugin().getLevelManager();
            if (levelManager != null && (category = levelManager.getCategoryForItem(item)) != null) {
                finalPrice = this.sellManager.getPlugin().isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
            }
            String formattedSinglePrice = this.currencyFormatter.format(finalPrice);
            String itemName = this.getItemDisplayName(item);
            double totalValue = finalPrice * (double)item.getAmount();
            String totalFormatted = this.currencyFormatter.format(totalValue);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("item", itemName);
            placeholders.put("price", formattedSinglePrice);
            if (item.getAmount() > 1) {
                HashMap<String, String> stackPlaceholders = new HashMap<String, String>();
                stackPlaceholders.put("item", itemName);
                stackPlaceholders.put("amount", String.valueOf(item.getAmount()));
                stackPlaceholders.put("total", totalFormatted);
                stackPlaceholders.put("single", formattedSinglePrice);
                message = this.langManager.getMessageWithoutPrefix("action-bars.stack-worth", stackPlaceholders);
                if (message == null || ((String)message).isEmpty()) {
                    message = "&f" + itemName + " &7(x" + item.getAmount() + ") is &#0bf52b" + totalFormatted + " &fworth &7(" + formattedSinglePrice + " each)";
                }
            } else {
                message = this.langManager.getMessageWithoutPrefix("action-bars.item-worth", placeholders);
                if (message == null || ((String)message).isEmpty()) {
                    message = "&f" + itemName + " is &#0bf52b" + formattedSinglePrice + " &fworth";
                }
            }
            player.sendActionBar((String)message);
            player.playSound(player.getLocation(), this.sellManager.getSellSuccessSound(), 1.0f, 1.0f);
        } else {
            String itemName = this.getItemDisplayName(item);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("item", itemName);
            String message = this.langManager.getMessageWithoutPrefix("action-bars.item-not-sellable", placeholders);
            player.sendActionBar(message);
            player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
        }
    }

    public double calculateStackValue(Player player, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return 0.0;
        }
        Double basePrice = this.getItemPrice(item);
        if (basePrice != null && basePrice > 0.0) {
            String category;
            double finalPrice = basePrice;
            LevelManager levelManager = this.sellManager.getPlugin().getLevelManager();
            if (levelManager != null && (category = levelManager.getCategoryForItem(item)) != null) {
                finalPrice = this.sellManager.getPlugin().isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
            }
            return finalPrice * (double)item.getAmount();
        }
        return 0.0;
    }

    public Double getSingleItemPrice(Player player, ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        Double basePrice = this.getItemPrice(item);
        if (basePrice != null && basePrice > 0.0) {
            String category;
            double finalPrice = basePrice;
            LevelManager levelManager = this.sellManager.getPlugin().getLevelManager();
            if (levelManager != null && (category = levelManager.getCategoryForItem(item)) != null) {
                finalPrice = this.sellManager.getPlugin().isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
            }
            return finalPrice;
        }
        return null;
    }

    public Double getSingleItemPrice(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        return this.getItemPrice(item);
    }

    public Double getTotalItemPrice(Player player, ItemStack item) {
        Double singlePrice = this.getSingleItemPrice(player, item);
        if (singlePrice != null && singlePrice > 0.0) {
            return singlePrice * (double)item.getAmount();
        }
        return null;
    }

    public int countItemsInShulkerBox(ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0;
        }
        int itemCount = 0;
        try {
            BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
            if (meta == null) {
                return itemCount;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return itemCount;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                if (item == null || item.getType() == Material.AIR) continue;
                itemCount += item.getAmount();
            }
        }
        catch (Exception e) {
            return itemCount;
        }
        return itemCount;
    }

    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    private String getItemDisplayName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        return this.formatMaterialName(item.getType());
    }

    private boolean isShulkerBox(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        Material type = item.getType();
        return type == Material.SHULKER_BOX || type == Material.WHITE_SHULKER_BOX || type == Material.ORANGE_SHULKER_BOX || type == Material.MAGENTA_SHULKER_BOX || type == Material.LIGHT_BLUE_SHULKER_BOX || type == Material.YELLOW_SHULKER_BOX || type == Material.LIME_SHULKER_BOX || type == Material.PINK_SHULKER_BOX || type == Material.GRAY_SHULKER_BOX || type == Material.LIGHT_GRAY_SHULKER_BOX || type == Material.CYAN_SHULKER_BOX || type == Material.PURPLE_SHULKER_BOX || type == Material.BLUE_SHULKER_BOX || type == Material.BROWN_SHULKER_BOX || type == Material.GREEN_SHULKER_BOX || type == Material.RED_SHULKER_BOX || type == Material.BLACK_SHULKER_BOX;
    }

    private void sendEmptyShulkerMessage(Player player, String shulkerName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("item", shulkerName);
        Object message = this.langManager.getMessageWithoutPrefix("action-bars.item-not-sellable", placeholders);
        if (message == null || ((String)message).isEmpty()) {
            message = "&#FF0000" + shulkerName + " this Item can't sell";
        }
        player.sendActionBar((String)message);
        player.playSound(player.getLocation(), this.sellManager.getNoSellableItemsSound(), 1.0f, 1.0f);
    }

    public Double getItemPrice(Material material) {
        return this.priceManager.getPrice(material);
    }

    public Double getItemPrice(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        return this.priceManager.getPriceWithDurability(item);
    }

    public boolean isShulkerSupportEnabled() {
        return this.shulkerSupportEnabled;
    }

    public void onInventoryItemsChanged(Player player) {
        if (this.worthManager != null) {
            this.worthManager.onInventoryChanged(player);
        }
    }
}

