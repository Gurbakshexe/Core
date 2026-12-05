package exe.gurbaksh.shop.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final FeatureModule plugin;
    private FileConfiguration langConfig;
    private File langFile;
    private final Map<String, String> messages = new HashMap<String, String>();
    private final Map<String, String> actionBars = new HashMap<String, String>();
    private final Map<String, ModuleMessage> moduleMessages = new HashMap<String, ModuleMessage>();
    private boolean prefixEnabled;
    private String prefix;

    public LangManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.loadLangConfig();
    }

    public void loadLangConfig() {
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.createDefaultLangFile();
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        this.loadPrefixSettings();
        this.addMissingMessages();
        this.addMissingActionBars();
        this.loadMessages();
        this.loadActionBars();
        this.loadModuleMessages();
    }

    private void loadPrefixSettings() {
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enable", true);
        String prefixRaw = this.langConfig.getString("prefix", "&#00fc88\ua731\u029c\u1d0f\u1d18 &7\u00bb ");
        this.prefix = ColorUtils.color(prefixRaw);
    }

    private void loadModuleMessages() {
        this.moduleMessages.clear();
        this.loadModuleMessage("purchase-success");
        this.loadModuleMessage("purchase-shards");
    }

    private void loadModuleMessage(String key) {
        String basePath = key + ".module.";
        boolean chatEnabled = this.langConfig.getBoolean(basePath + "chat.enabled", true);
        ArrayList<String> chatMessages = this.langConfig.getStringList(basePath + "chat.message");
        if (chatMessages.isEmpty()) {
            chatMessages = new ArrayList<String>();
            chatMessages.add("&fYou bought &a{item} &ffor &#00FF00{price}&f!");
        }
        boolean actionBarEnabled = this.langConfig.getBoolean(basePath + "actionbar.enabled", true);
        ArrayList<String> actionBarMessages = this.langConfig.getStringList(basePath + "actionbar.message");
        if (actionBarMessages.isEmpty()) {
            actionBarMessages = new ArrayList<String>();
            actionBarMessages.add("&fYou bought &a{item} &ffor &#00FF00{price}&f!");
        }
        boolean titleEnabled = this.langConfig.getBoolean(basePath + "title.enabled", false);
        List titleMessages = this.langConfig.getStringList(basePath + "title.message");
        boolean subtitleEnabled = this.langConfig.getBoolean(basePath + "subtitle.enabled", false);
        List subtitleMessages = this.langConfig.getStringList(basePath + "subtitle.message");
        ModuleMessage module = new ModuleMessage(chatEnabled, chatMessages, actionBarEnabled, actionBarMessages, titleEnabled, titleMessages, subtitleEnabled, subtitleMessages);
        this.moduleMessages.put(key, module);
    }

    private void createDefaultLangFile() {
        try {
            InputStream inputStream;
            if (!this.plugin.getDataFolder().exists()) {
                this.plugin.getDataFolder().mkdirs();
            }
            if ((inputStream = this.plugin.getResource("lang.yml")) != null) {
                Files.copy(inputStream, this.langFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } else {
                this.createDefaultLangConfig();
            }
        }
        catch (Exception e) {
            this.createDefaultLangConfig();
        }
    }

    private void createDefaultLangConfig() {
        try {
            YamlConfiguration defaultConfig = new YamlConfiguration();
            defaultConfig.set("prefix-enable", (Object)true);
            defaultConfig.set("prefix", (Object)"&#00fc88\ua731\u029c\u1d0f\u1d18 &7\u00bb ");
            this.setDefaultMessages(defaultConfig);
            this.setDefaultActionBars(defaultConfig);
            this.setDefaultModuleMessages(defaultConfig);
            defaultConfig.save(this.langFile);
        }
        catch (Exception exception) {
            CoreLog.error("LangManager", exception);
        }
    }

    private void setDefaultModuleMessages(YamlConfiguration config) {
        config.set("purchase-success.module.chat.enabled", (Object)true);
        config.set("purchase-success.module.chat.message", (Object)new ArrayList<String>(){
            {
                this.add("&fYou bought &a{item} &ffor &#00FF00{price}&f!");
            }
        });
        config.set("purchase-success.module.actionbar.enabled", (Object)true);
        config.set("purchase-success.module.actionbar.message", (Object)new ArrayList<String>(){
            {
                this.add("&fYou bought &a{item} &ffor &#00FF00{price}&f!");
            }
        });
        config.set("purchase-success.module.title.enabled", (Object)false);
        config.set("purchase-success.module.title.message", new ArrayList());
        config.set("purchase-success.module.subtitle.enabled", (Object)false);
        config.set("purchase-success.module.subtitle.message", new ArrayList());
        config.set("purchase-shards.module.chat.enabled", (Object)true);
        config.set("purchase-shards.module.chat.message", (Object)new ArrayList<String>(){
            {
                this.add("&fYou bought a &a{item} &ffor &#00FF00{price} shards&f!");
            }
        });
        config.set("purchase-shards.module.actionbar.enabled", (Object)true);
        config.set("purchase-shards.module.actionbar.message", (Object)new ArrayList<String>(){
            {
                this.add("&fYou bought a &a{item} &ffor &#00FF00{price} shards&f!");
            }
        });
        config.set("purchase-shards.module.title.enabled", (Object)false);
        config.set("purchase-shards.module.title.message", new ArrayList());
        config.set("purchase-shards.module.subtitle.enabled", (Object)false);
        config.set("purchase-shards.module.subtitle.message", new ArrayList());
    }

    private void addMissingMessages() {
        try {
            boolean needsSave = false;
            Map<String, String> defaultMessages = this.getDefaultMessages();
            for (Map.Entry<String, String> entry : defaultMessages.entrySet()) {
                String key = "messages." + entry.getKey();
                if (this.langConfig.contains(key)) continue;
                this.langConfig.set(key, (Object)entry.getValue());
                needsSave = true;
            }
            if (needsSave) {
                this.langConfig.save(this.langFile);
            }
        }
        catch (Exception exception) {
            CoreLog.error("LangManager", exception);
        }
    }

    private void addMissingActionBars() {
        try {
            boolean needsSave = false;
            Map<String, String> defaultActionBars = this.getDefaultActionBars();
            for (Map.Entry<String, String> entry : defaultActionBars.entrySet()) {
                String key = "action-bars." + entry.getKey();
                if (this.langConfig.contains(key)) continue;
                this.langConfig.set(key, (Object)entry.getValue());
                needsSave = true;
            }
            if (needsSave) {
                this.langConfig.save(this.langFile);
            }
        }
        catch (Exception exception) {
            CoreLog.error("LangManager", exception);
        }
    }

    private Map<String, String> getDefaultMessages() {
        HashMap<String, String> defaultMessages = new HashMap<String, String>();
        defaultMessages.put("no-permission", "&cYou have no permission for that!");
        defaultMessages.put("player-only", "Only Players can use this command!");
        defaultMessages.put("reload-success", "&#00FF00DonutShop reloaded success!");
        defaultMessages.put("category-unavailable", "&cThis shop is not available!");
        defaultMessages.put("shop-unavailable", "&cThis shop is not available!");
        defaultMessages.put("not-enough-money", "&cYou don't have enough money!");
        defaultMessages.put("not-enough-shards", "&cYou don't have enough shards!");
        defaultMessages.put("purchase-success", "&fYou bought &a{item} &ffor &#00FF00{price}&f!");
        defaultMessages.put("purchase-shards", "&fYou bought &a{item} &ffor &#A303F9{price}&f!");
        defaultMessages.put("transaction-failed", "&cSend this a Server-Admin!");
        defaultMessages.put("inventory-full", "&cYour Inventory is full!");
        defaultMessages.put("cooldown", "&cBitte warte noch &e{time} &cSekunden bevor du wieder kaufst!");
        defaultMessages.put("addhanditem-usage", "&cUsage: /shop addhanditem <shop> <price> <slot> <page>");
        defaultMessages.put("addhanditem-shop-not-exist", "&cShop category \"{shop}\" does not exist!");
        defaultMessages.put("addhanditem-no-item", "&cYou must hold an item in your main hand!");
        defaultMessages.put("addhanditem-invalid-price", "&cInvalid price! Use numbers like: 100, 1.5k, 2.5m");
        defaultMessages.put("addhanditem-invalid-slot", "&cSlot must be between 0 and {max}!");
        defaultMessages.put("addhanditem-success", "&a\u2713 Item added to \"{shop}\"!");
        defaultMessages.put("addhanditem-failed", "&c\u2717 Failed to add item: {error}");
        defaultMessages.put("no-access", "&fYou cannot use this shop! &7({permission})");
        return defaultMessages;
    }

    private Map<String, String> getDefaultActionBars() {
        HashMap<String, String> defaultActionBars = new HashMap<String, String>();
        defaultActionBars.put("reload-success", "&#00FF00DonutShop reloaded success!");
        defaultActionBars.put("not-enough-money", "&cYou don't have enough money!");
        defaultActionBars.put("not-enough-shards", "&cYou don't have enough shards!");
        defaultActionBars.put("purchase-success", "&fYou bought &a{item} &ffor &#00FF00{price}&f!");
        defaultActionBars.put("purchase-shards", "&fYou bought &a{item} &ffor &#A303F9{price}&f!");
        defaultActionBars.put("transaction-failed", "&cSend this a Server-Admin!");
        return defaultActionBars;
    }

    private void setDefaultMessages(YamlConfiguration config) {
        Map<String, String> defaultMessages = this.getDefaultMessages();
        for (Map.Entry<String, String> entry : defaultMessages.entrySet()) {
            config.set("messages." + entry.getKey(), (Object)entry.getValue());
        }
    }

    private void setDefaultActionBars(YamlConfiguration config) {
        Map<String, String> defaultActionBars = this.getDefaultActionBars();
        for (Map.Entry<String, String> entry : defaultActionBars.entrySet()) {
            config.set("action-bars." + entry.getKey(), (Object)entry.getValue());
        }
    }

    private void loadMessages() {
        this.messages.clear();
        if (this.langConfig.contains("messages")) {
            for (String key : this.langConfig.getConfigurationSection("messages").getKeys(false)) {
                String message = this.langConfig.getString("messages." + key);
                if (message == null) continue;
                this.messages.put(key, ColorUtils.color(message));
            }
        }
        this.addDefaultMessagesToMap();
    }

    private void loadActionBars() {
        this.actionBars.clear();
        if (this.langConfig.contains("action-bars")) {
            for (String key : this.langConfig.getConfigurationSection("action-bars").getKeys(false)) {
                String actionBar = this.langConfig.getString("action-bars." + key);
                if (actionBar == null) continue;
                this.actionBars.put(key, ColorUtils.color(actionBar));
            }
        }
        this.addDefaultActionBarsToMap();
    }

    private void addDefaultMessagesToMap() {
        Map<String, String> defaultMessages = this.getDefaultMessages();
        for (Map.Entry<String, String> entry : defaultMessages.entrySet()) {
            if (this.messages.containsKey(entry.getKey())) continue;
            this.messages.put(entry.getKey(), ColorUtils.color(entry.getValue()));
        }
    }

    private void addDefaultActionBarsToMap() {
        Map<String, String> defaultActionBars = this.getDefaultActionBars();
        for (Map.Entry<String, String> entry : defaultActionBars.entrySet()) {
            if (this.actionBars.containsKey(entry.getKey())) continue;
            this.actionBars.put(entry.getKey(), ColorUtils.color(entry.getValue()));
        }
    }

    public void sendModuleMessage(Player player, String key, Map<String, String> placeholders) {
        ModuleMessage module = this.moduleMessages.get(key);
        if (module == null) {
            String message = this.getMessage(key, placeholders);
            if (message != null && !message.isEmpty()) {
                player.sendMessage(ColorUtils.color(message));
            }
            return;
        }
        if (module.isChatEnabled() && module.getChatMessages() != null && !module.getChatMessages().isEmpty()) {
            for (String line : module.getChatMessages()) {
                String processed = this.replacePlaceholders(line, placeholders);
                if (this.prefixEnabled) {
                    player.sendMessage(ColorUtils.color(this.prefix + processed));
                    continue;
                }
                player.sendMessage(ColorUtils.color(processed));
            }
        }
        if (module.isActionBarEnabled() && module.getActionBarMessages() != null && !module.getActionBarMessages().isEmpty()) {
            String firstLine = module.getActionBarMessages().get(0);
            String processed = this.replacePlaceholders(firstLine, placeholders);
            try {
                player.sendActionBar(ColorUtils.color(processed));
            }
            catch (Exception e) {
                player.sendMessage(ColorUtils.color(processed));
            }
        }
        if (module.isTitleEnabled() && module.getTitleMessages() != null && !module.getTitleMessages().isEmpty()) {
            String title = this.replacePlaceholders(module.getTitleMessages().get(0), placeholders);
            String subtitle = "";
            if (module.getTitleMessages().size() > 1) {
                subtitle = this.replacePlaceholders(module.getTitleMessages().get(1), placeholders);
            }
            try {
                player.sendTitle(ColorUtils.color(title), ColorUtils.color(subtitle), 10, 70, 20);
            }
            catch (Exception e) {
                player.sendMessage(ColorUtils.color(title));
            }
        }
        if (module.isSubtitleEnabled() && module.getSubtitleMessages() != null && !module.getSubtitleMessages().isEmpty()) {
            String subtitle = this.replacePlaceholders(module.getSubtitleMessages().get(0), placeholders);
            try {
                if (!module.isTitleEnabled()) {
                    player.sendMessage(ColorUtils.color(subtitle));
                }
            }
            catch (Exception e) {
                player.sendMessage(ColorUtils.color(subtitle));
            }
        }
    }

    public void sendModuleMessage(Player player, String key) {
        this.sendModuleMessage(player, key, new HashMap<String, String>());
    }

    public ModuleMessage getModuleMessage(String key) {
        return this.moduleMessages.get(key);
    }

    public boolean hasModuleMessage(String key) {
        return this.moduleMessages.containsKey(key);
    }

    private String replacePlaceholders(String text, Map<String, String> placeholders) {
        if (text == null) {
            return "";
        }
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    public String getPrefix() {
        return this.prefixEnabled ? this.prefix : "";
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public String getMessage(String key) {
        String message = this.messages.getOrDefault(key, "Message not found: " + key);
        if (this.prefixEnabled) {
            return this.prefix + message;
        }
        return message;
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        String message = this.messages.getOrDefault(key, "Message not found: " + key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        if (this.prefixEnabled) {
            return this.prefix + message;
        }
        return message;
    }

    public String getActionBar(String key) {
        return this.actionBars.getOrDefault(key, "Message not found: " + key);
    }

    public String getActionBar(String key, Map<String, String> placeholders) {
        String actionBar = this.getActionBar(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            actionBar = actionBar.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return actionBar;
    }

    public Map<String, String> getMessages() {
        return new HashMap<String, String>(this.messages);
    }

    public Map<String, String> getActionBars() {
        return new HashMap<String, String>(this.actionBars);
    }

    public boolean hasMessage(String key) {
        return this.messages.containsKey(key);
    }

    public boolean hasActionBar(String key) {
        return this.actionBars.containsKey(key);
    }

    public void reload() {
        this.loadLangConfig();
    }

    public void setMessage(String key, String value) {
        this.messages.put(key, ColorUtils.color(value));
        this.langConfig.set("messages." + key, (Object)value);
        this.saveToFile();
    }

    public void setActionBar(String key, String value) {
        this.actionBars.put(key, ColorUtils.color(value));
        this.langConfig.set("action-bars." + key, (Object)value);
        this.saveToFile();
    }

    public void saveToFile() {
        try {
            this.langConfig.save(this.langFile);
        }
        catch (Exception exception) {
            CoreLog.error("LangManager", exception);
        }
    }

    public void addMessage(String key, String defaultValue) {
        if (!this.hasMessage(key)) {
            this.setMessage(key, defaultValue);
        }
    }

    public void addActionBar(String key, String defaultValue) {
        if (!this.hasActionBar(key)) {
            this.setActionBar(key, defaultValue);
        }
    }

    public static class ModuleMessage {
        private final boolean chatEnabled;
        private final List<String> chatMessages;
        private final boolean actionBarEnabled;
        private final List<String> actionBarMessages;
        private final boolean titleEnabled;
        private final List<String> titleMessages;
        private final boolean subtitleEnabled;
        private final List<String> subtitleMessages;

        public ModuleMessage(boolean chatEnabled, List<String> chatMessages, boolean actionBarEnabled, List<String> actionBarMessages, boolean titleEnabled, List<String> titleMessages, boolean subtitleEnabled, List<String> subtitleMessages) {
            this.chatEnabled = chatEnabled;
            this.chatMessages = chatMessages != null ? new ArrayList<String>(chatMessages) : new ArrayList();
            this.actionBarEnabled = actionBarEnabled;
            this.actionBarMessages = actionBarMessages != null ? new ArrayList<String>(actionBarMessages) : new ArrayList();
            this.titleEnabled = titleEnabled;
            this.titleMessages = titleMessages != null ? new ArrayList<String>(titleMessages) : new ArrayList();
            this.subtitleEnabled = subtitleEnabled;
            this.subtitleMessages = subtitleMessages != null ? new ArrayList<String>(subtitleMessages) : new ArrayList();
        }

        public boolean isChatEnabled() {
            return this.chatEnabled;
        }

        public List<String> getChatMessages() {
            return new ArrayList<String>(this.chatMessages);
        }

        public boolean isActionBarEnabled() {
            return this.actionBarEnabled;
        }

        public List<String> getActionBarMessages() {
            return new ArrayList<String>(this.actionBarMessages);
        }

        public boolean isTitleEnabled() {
            return this.titleEnabled;
        }

        public List<String> getTitleMessages() {
            return new ArrayList<String>(this.titleMessages);
        }

        public boolean isSubtitleEnabled() {
            return this.subtitleEnabled;
        }

        public List<String> getSubtitleMessages() {
            return new ArrayList<String>(this.subtitleMessages);
        }
    }
}

