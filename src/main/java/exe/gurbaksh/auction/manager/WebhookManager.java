package exe.gurbaksh.auction.manager;

import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.utils.AuctionItem;
import exe.gurbaksh.auction.utils.Transaction;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

public class WebhookManager {
    private final AuctionHouse plugin;
    private FileConfiguration webhookConfig;
    private File webhookFile;
    private boolean enabled;

    public WebhookManager(AuctionHouse plugin) {
        this.plugin = plugin;
        this.setupWebhookConfig();
        this.enabled = this.webhookConfig.getBoolean("enabled", false);
    }

    private void setupWebhookConfig() {
        File dataFolder = this.plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.webhookFile = new File(dataFolder, "webhook.yml");
        if (!this.webhookFile.exists()) {
            this.plugin.saveResource("webhook.yml", false);
        }
        this.webhookConfig = YamlConfiguration.loadConfiguration((File)this.webhookFile);
    }

    public void reloadConfig() {
        this.webhookConfig = YamlConfiguration.loadConfiguration((File)this.webhookFile);
        this.enabled = this.webhookConfig.getBoolean("enabled", false);
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void sendListingWebhook(AuctionItem auction) {
        if (!this.enabled) {
            return;
        }
        if (!this.webhookConfig.getBoolean("events.item-listed", true)) {
            return;
        }
        String url = this.webhookConfig.getString("url");
        if (url == null || url.isEmpty()) {
            return;
        }
        String username = this.webhookConfig.getString("username", "AuctionHouse");
        String avatarUrl = this.webhookConfig.getString("avatar-url", "");
        int color = this.webhookConfig.getInt("message.listing-color", 5814783);
        String title = this.webhookConfig.getString("message.embed-title-listing", "New Auction Listing");
        List descriptionLines = this.webhookConfig.getStringList("message.webhook-sell");
        String description = this.formatListingDescription(descriptionLines, auction);
        boolean uppercaseItem = this.webhookConfig.getBoolean("message.item-format.show-item-name-uppercase", true);
        boolean showLore = this.webhookConfig.getBoolean("message.item-format.show-item-lore", true);
        this.sendWebhook(url, username, avatarUrl, color, title, description, auction, null, true, uppercaseItem, showLore);
    }

    public void sendPurchaseWebhook(Transaction transaction, AuctionItem auction) {
        if (!this.enabled) {
            return;
        }
        if (!this.webhookConfig.getBoolean("events.item-bought", true)) {
            return;
        }
        String url = this.webhookConfig.getString("url");
        if (url == null || url.isEmpty()) {
            return;
        }
        String username = this.webhookConfig.getString("username", "AuctionHouse");
        String avatarUrl = this.webhookConfig.getString("avatar-url", "");
        int color = this.webhookConfig.getInt("message.purchase-color", 0xFFAA00);
        String title = this.webhookConfig.getString("message.embed-title-purchase", "Item Purchased");
        List descriptionLines = this.webhookConfig.getStringList("message.webhook-buy");
        String description = this.formatPurchaseDescription(descriptionLines, transaction, auction);
        boolean uppercaseItem = this.webhookConfig.getBoolean("message.item-format.show-item-name-uppercase", true);
        boolean showLore = this.webhookConfig.getBoolean("message.item-format.show-item-lore", true);
        this.sendWebhook(url, username, avatarUrl, color, title, description, auction, transaction, false, uppercaseItem, showLore);
    }

    public void sendRemoveItemWebhook(AuctionItem auction) {
        if (!this.enabled) {
            return;
        }
        if (!this.webhookConfig.getBoolean("events.item-removed", true)) {
            return;
        }
        String url = this.webhookConfig.getString("url");
        if (url == null || url.isEmpty()) {
            return;
        }
        String username = this.webhookConfig.getString("username", "AuctionHouse");
        String avatarUrl = this.webhookConfig.getString("avatar-url", "");
        int color = this.webhookConfig.getInt("message.remove-color", 0xFF0000);
        String title = this.webhookConfig.getString("message.embed-title-remove", "Item Removed");
        List descriptionLines = this.webhookConfig.getStringList("message.webhook-remove-item");
        String description = this.formatRemoveDescription(descriptionLines, auction);
        boolean uppercaseItem = this.webhookConfig.getBoolean("message.item-format.show-item-name-uppercase", true);
        boolean showLore = this.webhookConfig.getBoolean("message.item-format.show-item-lore", true);
        this.sendWebhook(url, username, avatarUrl, color, title, description, auction, null, false, uppercaseItem, showLore);
    }

    private String formatListingDescription(List<String> lines, AuctionItem auction) {
        StringBuilder sb = new StringBuilder();
        String itemName = this.getItemDisplayName(auction.getItemStack());
        String lore = this.getItemLore(auction.getItemStack());
        String amount = auction.getItemStack().getAmount() > 1 ? auction.getItemStack().getAmount() + "x " : "";
        for (String line : lines) {
            String formatted = line.replace("%seller%", auction.getSellerName()).replace("%item%", itemName).replace("%amount%", amount).replace("%price%", Eco.format(auction.getPrice(), true)).replace("%lore%", lore != null ? lore : "None");
            sb.append(formatted).append("\n");
        }
        return sb.toString();
    }

    private String formatPurchaseDescription(List<String> lines, Transaction transaction, AuctionItem auction) {
        StringBuilder sb = new StringBuilder();
        String itemName = this.getItemDisplayName(auction.getItemStack());
        String lore = this.getItemLore(auction.getItemStack());
        String amount = auction.getItemStack().getAmount() > 1 ? auction.getItemStack().getAmount() + "x " : "";
        for (String line : lines) {
            String formatted = line.replace("%buyer%", transaction.getBuyerName()).replace("%seller%", transaction.getSellerName()).replace("%item%", itemName).replace("%amount%", amount).replace("%price%", Eco.format(transaction.getPrice(), true)).replace("%lore%", lore != null ? lore : "None");
            sb.append(formatted).append("\n");
        }
        return sb.toString();
    }

    private String formatRemoveDescription(List<String> lines, AuctionItem auction) {
        StringBuilder sb = new StringBuilder();
        String itemName = this.getItemDisplayName(auction.getItemStack());
        String lore = this.getItemLore(auction.getItemStack());
        String amount = auction.getItemStack().getAmount() > 1 ? auction.getItemStack().getAmount() + "x " : "";
        for (String line : lines) {
            String formatted = line.replace("%seller%", auction.getSellerName()).replace("%item%", itemName).replace("%amount%", amount).replace("%price%", Eco.format(auction.getPrice(), true)).replace("%lore%", lore != null ? lore : "None");
            sb.append(formatted).append("\n");
        }
        return sb.toString();
    }

    private String getItemDisplayName(ItemStack item) {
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

    private String getItemLore(ItemStack item) {
        if (!this.webhookConfig.getBoolean("message.item-format.show-item-lore", true)) {
            return null;
        }
        if (item.hasItemMeta() && item.getItemMeta().hasLore()) {
            List lore = item.getItemMeta().getLore();
            return String.join((CharSequence)"\n", lore);
        }
        return null;
    }

    private void sendWebhook(String urlString, String username, String avatarUrl, int color, String title, String description, AuctionItem auction, Transaction transaction, boolean isListing, boolean uppercaseItem, boolean showLore) {
        String itemName = this.getItemDisplayName(auction.getItemStack());
        if (uppercaseItem) {
            itemName = itemName.toUpperCase();
        }
        String finalDescription = description.replace("%item_uppercase%", itemName).replace("%item%", this.getItemDisplayName(auction.getItemStack()));
        String json = this.buildJsonPayload(username, avatarUrl, color, title, finalDescription);
        this.plugin.runAsync(() -> {
            try {
                URL url = new URL(urlString);
                HttpURLConnection connection = (HttpURLConnection)url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                try (OutputStream os = connection.getOutputStream();){
                    byte[] input = json.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }
                int responseCode = connection.getResponseCode();
                if (responseCode >= 400) {
                    this.plugin.getLogger().warning("Webhook error: " + responseCode);
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8));){
                        String line;
                        StringBuilder response = new StringBuilder();
                        while ((line = br.readLine()) != null) {
                            response.append(line);
                        }
                        this.plugin.getLogger().warning("Response: " + response.toString());
                    }
                }
                connection.disconnect();
            }
            catch (Exception e) {
                this.plugin.getLogger().warning("Failed to send webhook: " + e.getMessage());
            }
        });
    }

    private String buildJsonPayload(String username, String avatarUrl, int color, String title, String description) {
        return NumberFormatting.stringFormat("{\"username\":\"%s\",\"avatar_url\":\"%s\",\"embeds\":[{\"title\":\"%s\",\"description\":\"%s\",\"color\":%d,\"footer\":{\"text\":\"Auction House Plugin\"},\"timestamp\":\"%s\"}]}", new Object[]{this.escapeJson(username), this.escapeJson(avatarUrl), this.escapeJson(title), this.escapeJson(description), color, Instant.now().toString()});
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}

