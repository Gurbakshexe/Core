package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.io.File;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

public class LangManager {
    private FileConfiguration langConfig;
    private File langFile;

    public LangManager() {
        this.setupLangConfig();
    }

    private void setupLangConfig() {
        this.langFile = new File(AuctionHouse.getInstance().getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            AuctionHouse.getInstance().saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    public void reloadLangConfig() {
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    public String formatItemName(ItemStack item) {
        if (item == null) {
            return "Unknown";
        }
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        String materialName = item.getType().toString();
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    public String formatItemName(String materialName) {
        if (materialName == null) {
            return "Unknown";
        }
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    public String getMessage(String path) {
        return ColorUtils.color(this.langConfig.getString(path, "&cMessage not found: " + path));
    }

    public String getMessage(String path, String ... replacements) {
        String message = this.getMessage(path);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 >= replacements.length) continue;
            message = message.replace(replacements[i], replacements[i + 1]);
        }
        return message;
    }

    public List<String> getMessageList(String path) {
        List<String> messages = this.langConfig.getStringList(path);
        messages.replaceAll(ColorUtils::color);
        return messages;
    }

    public String getString(String path, String defaultValue) {
        return ColorUtils.color(this.langConfig.getString(path, defaultValue));
    }

    public String getPrefix() {
        if (this.langConfig.getBoolean("prefix-enable", true)) {
            return this.getString("prefix", "&#00fc88\u1d00\u1d1c\u1d04\u1d1b\u026a\u1d0f\u0274 &7\u00bb ");
        }
        return "";
    }

    public String getChatBroadcast(String player, String amount, String item, String price) {
        String broadcastMessage = null;
        boolean broadcastEnabled = this.langConfig.getBoolean("chat-broadcast.enable", true);
        if (!broadcastEnabled) {
            return null;
        }
        if (this.langConfig.contains("chat-broadcast")) {
            if (this.langConfig.isString("chat-broadcast")) {
                broadcastMessage = this.langConfig.getString("chat-broadcast");
            } else if (this.langConfig.isConfigurationSection("chat-broadcast")) {
                broadcastMessage = this.langConfig.getString("chat-broadcast.message");
            }
        }
        if (broadcastMessage == null) {
            broadcastMessage = this.langConfig.getString("messages.chat-broadcast");
        }
        if (broadcastMessage == null) {
            broadcastMessage = "&#00fc88%player% &fhas listed &a%amount% %item% &ffor &#00fc88%price% &fon the auction house &7(/ah)";
        }
        String message = ColorUtils.color(broadcastMessage);
        message = message.replace("%player%", player).replace("%amount%", amount).replace("%item%", item).replace("%price%", price);
        boolean usePrefix = this.langConfig.getBoolean("chat-broadcast.prefix", false);
        if (usePrefix) {
            return this.getPrefix() + message;
        }
        return message;
    }

    public String getAuctionCreated(String price) {
        return this.getPrefix() + this.getMessage("messages.auction-created", "%price%", price);
    }

    public String getItemBought(String amount, String item, String price) {
        return this.getPrefix() + this.getMessage("messages.item-bought", "%amount%", amount, "%item%", item, "%price%", price);
    }

    public String getItemSold(String player, String amount, String item, String price) {
        return this.getPrefix() + this.getMessage("messages.item-sold", "%player%", player, "%amount%", amount, "%item%", item, "%price%", price);
    }

    public String getConfigReloaded() {
        return this.getPrefix() + this.getMessage("messages.config-reloaded");
    }

    public String getAuctionRemoved() {
        return this.getPrefix() + this.getMessage("messages.auction-removed");
    }

    public String getItemReturned(String item) {
        return this.getPrefix() + this.getMessage("messages.item-returned", "%item%", item);
    }

    public String getAuctionAlreadySold() {
        return this.getPrefix() + this.getMessage("messages.auction-already-sold");
    }

    public String getPriceTooLow(String amount) {
        String formattedAmount = this.formatLargeNumber(amount);
        return this.getPrefix() + this.getMessage("messages.price-too-low", "%amount%", formattedAmount);
    }

    public String getPriceTooHigh(String amount) {
        String formattedAmount = this.formatLargeNumber(amount);
        return this.getPrefix() + this.getMessage("messages.price-too-high", "%amount%", formattedAmount);
    }

    private String formatLargeNumber(String amount) {
        if (amount == null || amount.isEmpty()) {
            return "0";
        }
        try {
            double value = Double.parseDouble(amount);
            if (value >= 1.0E9) {
                long billions = (long)(value / 1.0E9);
                double remainder = value % 1.0E9;
                if (remainder > 0.0) {
                    return NumberFormatting.stringFormat("%.1f", new Object[]{value / 1.0E9}) + "b";
                }
                return billions + "B";
            }
            if (value >= 1000000.0) {
                long millions = (long)(value / 1000000.0);
                double remainder = value % 1000000.0;
                if (remainder > 0.0) {
                    return NumberFormatting.stringFormat("%.1f", new Object[]{value / 1000000.0}) + "m";
                }
                return millions + "M";
            }
            if (value >= 1000.0) {
                long thousands = (long)(value / 1000.0);
                double remainder = value % 1000.0;
                if (remainder > 0.0) {
                    return NumberFormatting.stringFormat("%.1f", new Object[]{value / 1000.0}) + "k";
                }
                return thousands + "K";
            }
            if (value == (double)((long)value)) {
                return String.valueOf((long)value);
            }
            return String.valueOf(value);
        }
        catch (NumberFormatException e) {
            return amount;
        }
    }

    public String getInvalidPrice() {
        return this.getPrefix() + this.getMessage("messages.invalid-price");
    }

    public String getNotEnoughMoney() {
        return this.getPrefix() + this.getMessage("messages.not-enough-money");
    }

    public String getItemNotFound() {
        return this.getPrefix() + this.getMessage("messages.item-not-found");
    }

    public String getInventoryFull() {
        return this.getPrefix() + this.getMessage("messages.inventory-full");
    }

    public String getLimitReached(String current, String limit) {
        return this.getPrefix() + this.getMessage("messages.limit-reached", "%current%", current, "%limit%", limit);
    }

    public String getNoPermission() {
        return this.getPrefix() + this.getMessage("messages.no-permission");
    }

    public String getPlayerOnly() {
        return this.getPrefix() + this.getMessage("messages.player-only");
    }

    public String getNoItemInHand() {
        return this.getPrefix() + this.getMessage("messages.no-item-in-hand");
    }

    public String getOwnAuction() {
        return this.getPrefix() + this.getMessage("messages.own-auction");
    }

    public String getExpired(String amount, String item, String date) {
        return this.getPrefix() + this.getMessage("messages.expired", "%amount%", amount, "%item%", item, "%date%", date);
    }

    public String getNoTransactionsFound() {
        return this.getPrefix() + this.getMessage("messages.no-transactions-found");
    }

    public String getOfflineAuctionSold(String amount, String item, String price) {
        return this.getPrefix() + this.getMessage("messages.offline-auction-sold", "%amount%", amount, "%item%", item, "%price%", price);
    }

    public String getBlacklistedItem(String itemName) {
        return this.getPrefix() + this.getMessage("messages.blacklisted-item", "%item%", itemName);
    }

    public String getFastSellOn() {
        return this.getPrefix() + this.getMessage("messages.fast-sell-on");
    }

    public String getFastSellOff() {
        return this.getPrefix() + this.getMessage("messages.fast-sell-off");
    }

    public String getFastBuyOn() {
        return this.getPrefix() + this.getMessage("messages.fast-buy-on");
    }

    public String getFastBuyOff() {
        return this.getPrefix() + this.getMessage("messages.fast-buy-off");
    }

    public String getSearchPrompt() {
        return this.getMessage("messages.search");
    }

    public String getSearchCancelled() {
        return this.getMessage("messages.search-cancelled");
    }

    public String getAdminCancelled(String staff, String amount, String item, String date) {
        return this.getPrefix() + "&cAdmin " + staff + " hat deine Auktion storniert: " + amount + "x " + item;
    }

    public String getAdminRemoved(String staff, String amount, String item, String date) {
        return this.getPrefix() + "&cAdmin " + staff + " hat deine Auktion entfernt: " + amount + "x " + item;
    }

    public String getAdminCancelledInfo() {
        return this.getPrefix() + "&aAlle Auktionen wurden storniert!";
    }

    public String getAdminRemovedInfo() {
        return this.getPrefix() + "&aAuktion wurde entfernt!";
    }

    public List<String> getHelp() {
        return this.getMessageList("help");
    }

    public List<String> getAdminHelp() {
        return this.getMessageList("admin-help");
    }
}

