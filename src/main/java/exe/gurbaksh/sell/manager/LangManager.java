package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.Sell;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final Sell plugin;
    private FileConfiguration langConfig;
    private File langFile;
    private final Map<String, String> messages;
    private boolean prefixEnabled;
    private boolean sellSuccessChatEnabled;
    private List<String> sellSuccessChatMessages;
    private boolean sellSuccessActionbarEnabled;
    private List<String> sellSuccessActionbarMessages;
    private boolean sellSuccessTitleEnabled;
    private List<String> sellSuccessTitleMessages;
    private boolean sellSuccessSubtitleEnabled;
    private List<String> sellSuccessSubtitleMessages;

    public LangManager(Sell plugin) {
        this.plugin = plugin;
        this.messages = new HashMap<String, String>();
        this.prefixEnabled = true;
        this.loadLangConfig();
    }

    public void loadLangConfig() {
        if (!this.plugin.getDataFolder().exists()) {
            this.plugin.getDataFolder().mkdirs();
        }
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            try {
                InputStream inputStream = this.plugin.getResource("lang.yml");
                if (inputStream != null) {
                    Files.copy(inputStream, this.langFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                } else {
                    this.createDefaultLangFile();
                }
            }
            catch (Exception var2) {
                this.createDefaultLangFile();
            }
        }
        this.reloadLangConfig();
    }

    private void createDefaultLangFile() {
        try {
            this.langFile.createNewFile();
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
            defaultConfig.set("prefix-enabled", (Object)false);
            defaultConfig.set("prefix", (Object)"&#E0E319&lSELL &7\u00bb ");
            defaultConfig.set("sell-success.module.chat.enabled", (Object)false);
            defaultConfig.set("sell-success.module.chat.message", Arrays.asList(""));
            defaultConfig.set("sell-success.module.actionbar.enabled", (Object)true);
            defaultConfig.set("sell-success.module.actionbar.message", Arrays.asList("&#00fc88+%price%"));
            defaultConfig.set("sell-success.module.title.enabled", (Object)true);
            defaultConfig.set("sell-success.module.title.message", Arrays.asList("&#00fc88+%price%"));
            defaultConfig.set("sell-success.module.subtitle.enabled", (Object)false);
            defaultConfig.set("sell-success.module.subtitle.message", Arrays.asList(""));
            defaultConfig.set("messages.no-permission", (Object)"&#FF0000You do not have permission for this!");
            defaultConfig.set("messages.plugin-reloaded", (Object)"&#0bf52bPlugin has been reloaded!");
            defaultConfig.set("messages.sellaxe-given", (Object)"&#0bf52bYou have received a Sell Axe!");
            defaultConfig.set("messages.sellaxe-give-to-player", (Object)"&#0bf52bSuccess!");
            defaultConfig.set("messages.sellaxe-broken", (Object)"&#FF0000Your Sell Axe has broken!");
            defaultConfig.set("messages.player-not-found", (Object)"&#FF0000Player not found!");
            defaultConfig.set("messages.player-only", (Object)"You must be a player to use this command!");
            defaultConfig.set("messages.sell-success", (Object)"&fYou sold &a%amount% items &ffor &#0bf52b%price% &f!");
            defaultConfig.set("messages.no-sellable-items", (Object)"&#FF0000You have no sellable items!");
            defaultConfig.set("messages.worth-toggle-enabled", (Object)"&#0bf52bWorth-Lore has been enabled!");
            defaultConfig.set("messages.worth-toggle-disabled", (Object)"&#FF0000Worth-Lore has been disabled!");
            defaultConfig.set("messages.material-not-exists", (Object)"&#FF0000The material does not exist!");
            defaultConfig.set("messages.available-categories", (Object)"&#0bf52bAvailable categories:");
            defaultConfig.set("messages.category-list", (Object)"&#0bf52b- &f%category%");
            defaultConfig.set("messages.material-created", (Object)"&#0bf52bMaterial %material% has been created in category %category% with price %price%!");
            defaultConfig.set("messages.material-updated", (Object)"&#0bf52bMaterial %material% has been updated in category %category% with price %price%!");
            defaultConfig.set("messages.enchantedbook-created", (Object)"&#0bf52bEnchanted Book with enchantment %enchantment% as been created in category %category% with price %price%!");
            defaultConfig.set("messages.enchantedbook-updated", (Object)"&#0bf52bEnchanted Book with enchantment %enchantment% as been updated in category %category% with price %price%!");
            defaultConfig.set("messages.potion-created", (Object)"&#0bf52bPotion %potion% has been created in category %category% with price %price%!");
            defaultConfig.set("messages.potion-updated", (Object)"&#0bf52bPotion %potion% has been updated in category %category% with price %price%!");
            defaultConfig.set("messages.no-item-in-hand", (Object)"&#FF0000You have no item in your hand!");
            defaultConfig.set("messages.invalid-price", (Object)"&#FF0000Invalid price!");
            defaultConfig.set("messages.player-reset", (Object)"&#0bf52bPlayer has been reset!");
            defaultConfig.set("action-bars.plugin-reloaded", (Object)"&#0bf52bPlugin has been reloaded!");
            defaultConfig.set("action-bars.no-sellable-items", (Object)"&#FF0000You have no sellable items!");
            defaultConfig.set("action-bars.item-worth", (Object)"&f%item% is &#0bf52b%price% &fworth");
            defaultConfig.set("action-bars.stack-worth", (Object)"&f%item% &7(x%amount%) is &#0bf52b%total% &fworth &7(%single% each)");
            defaultConfig.set("action-bars.shulker-worth", (Object)"&f%item% is &#0bf52b%price% &fworth &7(%count% items)");
            defaultConfig.set("action-bars.shulker-empty", (Object)"&f%item% is &#0bf52b%price% &fworth &7(empty)");
            defaultConfig.set("action-bars.item-not-sellable", (Object)"&#FF0000%item% this Item can\u00b4t sell");
            defaultConfig.set("action-bars.no-item-in-hand", (Object)"&#FF0000You have no Item in your hand");
            defaultConfig.set("action-bars.invalid-item", (Object)"&#FF0000Invalid item!");
            defaultConfig.set("action-bars.worth-toggle-on", (Object)"&#0bf52b\u2713 Worth-Lore is now visible");
            defaultConfig.set("action-bars.worth-toggle-off", (Object)"&#FF0000\u2717 Worth-Lore is now hidden");
            defaultConfig.set("command-usage", (Object)"&#E0E319&lSELL\n&#E0E319\u27a4 &f/sell\n&#E0E319\u27a4 &f/sell help - &#E0E319show this message\n&#E0E319\u27a4 &f/worth - &#E0E319Worth GUI\n&#E0E319\u27a4 &f/worth <item> - &#E0E319It shows you the price of the selected item\n&#E0E319\u27a4 &f/worth hand - &#E0E319Shows you the price of the selected item\n&#E0E319\u27a4 &f/worthtoggle - &#E0E319Toggle worth lore on/off\n&#E0E319\u27a4 &f/sellhistory - &#E0E319Shows your sell history");
            defaultConfig.set("command-usage-admin", (Object)"&#FF0000&lSELL ADMIN\n&#FF0000\u27a4 &f/sell reload\n&#FF0000\u27a4 &f/sellaxe <player> - &#FF0000Gives a Sell Axe\n&#FF0000\u27a4 &f/setworth <item> <price> - &#FF0000Sets the worth of an item\n&#FF0000\u27a4 &f/setworth <item> <price> <category> - &#FF0000Sets the worth of an item with category\n&#FF0000\u27a4 &f/setworth hand <price> - &#FF0000Sets the worth of the item in your hand\n&#FF0000\u27a4 &f/setworth hand <price> <category> - &#FF0000Sets the worth of the item in your hand with category");
            defaultConfig.save(this.langFile);
        }
        catch (Exception var2) {
            CoreLog.error("LangManager", var2);
        }
    }

    public void reloadLangConfig() {
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        this.messages.clear();
        for (String key : this.langConfig.getKeys(true)) {
            if (!this.langConfig.isString(key) || key.startsWith("#")) continue;
            this.messages.put(key, this.langConfig.getString(key));
        }
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enabled", false);
        this.loadSellSuccessModules();
    }

    private void loadSellSuccessModules() {
        String basePath = "sell-success.module.";
        this.sellSuccessChatEnabled = this.langConfig.getBoolean(basePath + "chat.enabled", false);
        this.sellSuccessChatMessages = this.langConfig.getStringList(basePath + "chat.message");
        this.sellSuccessActionbarEnabled = this.langConfig.getBoolean(basePath + "actionbar.enabled", true);
        this.sellSuccessActionbarMessages = this.langConfig.getStringList(basePath + "actionbar.message");
        this.sellSuccessTitleEnabled = this.langConfig.getBoolean(basePath + "title.enabled", true);
        this.sellSuccessTitleMessages = this.langConfig.getStringList(basePath + "title.message");
        this.sellSuccessSubtitleEnabled = this.langConfig.getBoolean(basePath + "subtitle.enabled", false);
        this.sellSuccessSubtitleMessages = this.langConfig.getStringList(basePath + "subtitle.message");
    }

    public String getMessage(String key) {
        return this.getMessage(key, null, true);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        return this.getMessage(key, placeholders, true);
    }

    public String getMessage(String key, Map<String, String> placeholders, boolean withPrefix) {
        Object message = this.messages.getOrDefault(key, "Message not found: " + key);
        if (!(!withPrefix || !this.prefixEnabled || key.startsWith("title-") || key.startsWith("subtitle-") || key.startsWith("action-bars.") || key.startsWith("command-usage") || key.equals("command-usage") || key.equals("command-usage-admin") || !this.messages.containsKey("prefix"))) {
            String var10000 = this.messages.get("prefix");
            message = var10000 + (String)message;
        }
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                String placeholderName = entry.getKey();
                String value = entry.getValue();
                message = ((String)message).replace("{" + placeholderName + "}", value);
                message = ((String)message).replace("%" + placeholderName + "%", value);
            }
        }
        return ColorUtils.color((String)message);
    }

    public String getMessageWithoutPrefix(String key) {
        return this.getMessage(key, null, false);
    }

    public String getMessageWithoutPrefix(String key, Map<String, String> placeholders) {
        return this.getMessage(key, placeholders, false);
    }

    public List<String> getMessageList(String key) {
        return this.getMessageList(key, true);
    }

    public List<String> getMessageList(String key, boolean withPrefix) {
        if (this.langConfig.contains(key) && this.langConfig.isList(key)) {
            List<String> list = this.langConfig.getStringList(key);
            if (!(!withPrefix || !this.prefixEnabled || key.startsWith("title-") || key.startsWith("subtitle-") || key.startsWith("action-bars.") || key.startsWith("command-usage") || key.equals("command-usage") || key.equals("command-usage-admin") || !this.messages.containsKey("prefix"))) {
                String prefix = this.messages.get("prefix");
                list.replaceAll(line -> prefix + line);
            }
            list.replaceAll(ColorUtils::color);
            return list;
        }
        return List.of();
    }

    public String getPrefix() {
        String prefix = this.messages.getOrDefault("prefix", "&#E0E319&lSELL &7\u00bb ");
        return ColorUtils.color(prefix);
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public void setPrefixEnabled(boolean enabled) {
        this.prefixEnabled = enabled;
        this.langConfig.set("prefix-enabled", (Object)enabled);
        this.saveLangConfig();
    }

    public void sendTitle(Player player, String titleKey, String subtitleKey, Map<String, String> placeholders, int fadeIn, int stay, int fadeOut) {
        String title = "";
        String subtitle = "";
        if (titleKey != null) {
            title = this.getMessageWithoutPrefix(titleKey, placeholders);
        }
        if (subtitleKey != null) {
            subtitle = this.getMessageWithoutPrefix(subtitleKey, placeholders);
        }
        player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
    }

    public void sendTitle(Player player, String titleKey, String subtitleKey, Map<String, String> placeholders) {
        this.sendTitle(player, titleKey, subtitleKey, placeholders, 10, 70, 20);
    }

    public void sendTitle(Player player, String titleKey, Map<String, String> placeholders) {
        this.sendTitle(player, titleKey, null, placeholders);
    }

    public void sendTitle(Player player, String titleKey, String subtitleKey) {
        this.sendTitle(player, titleKey, subtitleKey, null);
    }

    public void sendTitle(Player player, String titleKey) {
        this.sendTitle(player, titleKey, null, null);
    }

    /*
     * WARNING - void declaration
     */
    public void sendSellSuccess(Player player, int amount, String formattedPrice, Map<String, String> extraPlaceholders) {
        void var7_15;
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", String.valueOf(amount));
        placeholders.put("price", formattedPrice);
        if (extraPlaceholders != null) {
            placeholders.putAll(extraPlaceholders);
        }
        if (this.sellSuccessChatEnabled && this.sellSuccessChatMessages != null && !this.sellSuccessChatMessages.isEmpty()) {
            Iterator<String> iterator = this.sellSuccessChatMessages.iterator();
            while (iterator.hasNext()) {
                void var8_16;
                String string;
                String string2 = string = iterator.next();
                for (Map.Entry entry : placeholders.entrySet()) {
                    String string3 = var8_16.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
                }
                player.sendMessage(ColorUtils.color((String)var8_16));
            }
        }
        if (this.sellSuccessActionbarEnabled && this.sellSuccessActionbarMessages != null && !this.sellSuccessActionbarMessages.isEmpty()) {
            String actionbarMessage = this.sellSuccessActionbarMessages.get(0);
            for (Map.Entry entry : placeholders.entrySet()) {
                actionbarMessage = actionbarMessage.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
            }
            player.sendActionBar(ColorUtils.color(actionbarMessage));
        }
        String titleMessage = null;
        Object var7_10 = null;
        if (this.sellSuccessTitleEnabled && this.sellSuccessTitleMessages != null && !this.sellSuccessTitleMessages.isEmpty()) {
            titleMessage = this.sellSuccessTitleMessages.get(0);
            for (Map.Entry entry : placeholders.entrySet()) {
                titleMessage = titleMessage.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
            }
            titleMessage = ColorUtils.color(titleMessage);
        }
        if (this.sellSuccessSubtitleEnabled && this.sellSuccessSubtitleMessages != null && !this.sellSuccessSubtitleMessages.isEmpty()) {
            void var7_12;
            String string = this.sellSuccessSubtitleMessages.get(0);
            for (Map.Entry entry : placeholders.entrySet()) {
                String string4 = var7_12.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
            }
            String string5 = ColorUtils.color((String)var7_12);
        }
        if (titleMessage != null || var7_15 != null) {
            player.sendTitle(titleMessage != null ? titleMessage : "", (String)(var7_15 != null ? var7_15 : ""), 10, 70, 20);
        }
    }

    public void sendSellSuccess(Player player, int amount, double price) {
        this.sendSellSuccess(player, amount, this.plugin.getCurrencyFormatter().format(price), null);
    }

    public void saveLangConfig() {
        try {
            this.langConfig.save(this.langFile);
        }
        catch (Exception var2) {
            CoreLog.error("LangManager", var2);
        }
    }

    public FileConfiguration getLangConfig() {
        return this.langConfig;
    }

    public void setMessage(String key, String value) {
        this.langConfig.set(key, (Object)value);
        this.messages.put(key, value);
        this.saveLangConfig();
    }

    public void debugPlaceholders(String key, Map<String, String> placeholders) {
        if (placeholders != null) {
            for (Map.Entry<String, String> var5 : placeholders.entrySet()) {
            }
        }
        this.getMessage(key, placeholders);
    }

    public boolean isSellSuccessChatEnabled() {
        return this.sellSuccessChatEnabled;
    }

    public List<String> getSellSuccessChatMessages() {
        return this.sellSuccessChatMessages;
    }

    public boolean isSellSuccessActionbarEnabled() {
        return this.sellSuccessActionbarEnabled;
    }

    public List<String> getSellSuccessActionbarMessages() {
        return this.sellSuccessActionbarMessages;
    }

    public boolean isSellSuccessTitleEnabled() {
        return this.sellSuccessTitleEnabled;
    }

    public List<String> getSellSuccessTitleMessages() {
        return this.sellSuccessTitleMessages;
    }

    public boolean isSellSuccessSubtitleEnabled() {
        return this.sellSuccessSubtitleEnabled;
    }

    public List<String> getSellSuccessSubtitleMessages() {
        return this.sellSuccessSubtitleMessages;
    }
}

