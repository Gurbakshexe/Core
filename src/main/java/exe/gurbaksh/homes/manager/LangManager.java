package exe.gurbaksh.homes.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.homes.Home;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final Home plugin;
    private FileConfiguration langConfig;
    private File langFile;
    private final Map<String, String> messages;

    public LangManager(Home plugin) {
        this.plugin = plugin;
        this.messages = new HashMap<String, String>();
        this.loadLangConfig();
    }

    public void loadLangConfig() {
        if (this.langFile == null) {
            this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        }
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        InputStream defaultStream = this.plugin.getResource("lang.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration((Reader)new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            this.langConfig.setDefaults((Configuration)defaultConfig);
        }
        this.loadMessages();
    }

    private void loadMessages() {
        this.messages.clear();
        for (String key : this.langConfig.getKeys(true)) {
            if (this.langConfig.isConfigurationSection(key)) continue;
            this.messages.put(key, this.langConfig.getString(key));
        }
    }

    public void reloadLangConfig() {
        this.loadLangConfig();
    }

    public String getMessage(String path) {
        return this.getMessage(path, null);
    }

    public String getMessage(String path, Map<String, String> placeholders) {
        Object message = this.messages.getOrDefault(path, "Message not found: " + path);
        boolean isActionBar = path.startsWith("action-bars.");
        boolean isCommandUsage = path.startsWith("command-usage");
        boolean isPrefixEnabled = this.langConfig.getBoolean("prefix-enable", false);
        String prefix = this.messages.getOrDefault("prefix", "&x&2&4&F&1&0&4&lHOMES &7\u00bb");
        if (!isActionBar && !isCommandUsage && isPrefixEnabled && !prefix.isEmpty()) {
            message = prefix + " " + (String)message;
        }
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                message = ((String)message).replace("%" + entry.getKey() + "%", entry.getValue());
            }
        }
        return ColorUtils.color((String)message);
    }

    public List<String> getMessageList(String path) {
        List<String> list = this.langConfig.getStringList(path);
        list.replaceAll(ColorUtils::color);
        return list;
    }

    public String getRawMessage(String path) {
        String message = this.messages.getOrDefault(path, "");
        return ColorUtils.color(message);
    }

    public void sendMessage(Player player, String path) {
        this.sendMessage(player, path, null);
    }

    public void sendMessage(Player player, String path, Map<String, String> placeholders) {
        String message = this.getMessage(path, placeholders);
        if (!message.isEmpty()) {
            player.sendMessage(message);
        }
    }

    public void sendActionBar(Player player, String path) {
        this.sendActionBar(player, path, null);
    }

    public void sendActionBar(Player player, String path, Map<String, String> placeholders) {
        String message = this.getMessage(path, placeholders);
        if (!message.isEmpty()) {
            player.sendActionBar(message);
        }
    }

    public void sendTitle(Player player, String titlePath, String subtitlePath, int fadeIn, int stay, int fadeOut) {
        this.sendTitle(player, titlePath, subtitlePath, null, fadeIn, stay, fadeOut);
    }

    public void sendTitle(Player player, String titlePath, String subtitlePath, Map<String, String> placeholders, int fadeIn, int stay, int fadeOut) {
        String title = "";
        String subtitle = "";
        if (titlePath != null && !titlePath.isEmpty()) {
            title = this.getMessage(titlePath, placeholders);
        }
        if (subtitlePath != null && !subtitlePath.isEmpty()) {
            subtitle = this.getMessage(subtitlePath, placeholders);
        }
        if (!title.isEmpty() || !subtitle.isEmpty()) {
            player.sendTitle(title, subtitle, fadeIn, stay, fadeOut);
        }
    }

    public void sendTeleportCountdown(Player player, int count) {
        boolean titleEnabled;
        List actionBarMessages;
        boolean actionBarEnabled;
        String translated;
        List<String> chatMessages;
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("count", String.valueOf(count));
        boolean chatEnabled = this.langConfig.getBoolean("cooldown.module.chat.enabled", true);
        if (chatEnabled && (chatMessages = this.langConfig.getStringList("cooldown.module.chat.message")) != null && !chatMessages.isEmpty()) {
            for (String message : chatMessages) {
                translated = ColorUtils.color(message.replace("%count%", String.valueOf(count)));
                player.sendMessage(translated);
            }
        }
        if ((actionBarEnabled = this.langConfig.getBoolean("cooldown.module.actionbar.enabled", true)) && (actionBarMessages = this.langConfig.getStringList("cooldown.module.actionbar.message")) != null && !actionBarMessages.isEmpty()) {
            String message;
            message = (String)actionBarMessages.get(0);
            translated = ColorUtils.color(message.replace("%count%", String.valueOf(count)));
            player.sendActionBar(translated);
        }
        if (titleEnabled = this.langConfig.getBoolean("cooldown.module.title.enabled", false)) {
            List titleMessages = this.langConfig.getStringList("cooldown.module.title.message");
            String title = titleMessages != null && !titleMessages.isEmpty() ? (String)titleMessages.get(0) : "";
            title = ColorUtils.color(title.replace("%count%", String.valueOf(count)));
            boolean subtitleEnabled = this.langConfig.getBoolean("cooldown.module.subtitle.enabled", false);
            String subtitle = "";
            if (subtitleEnabled) {
                List subtitleMessages = this.langConfig.getStringList("cooldown.module.subtitle.message");
                subtitle = subtitleMessages != null && !subtitleMessages.isEmpty() ? (String)subtitleMessages.get(0) : "";
                subtitle = ColorUtils.color(subtitle.replace("%count%", String.valueOf(count)));
            }
            if (!title.isEmpty() || !subtitle.isEmpty()) {
                player.sendTitle(title, subtitle, 10, 20, 10);
            }
        }
    }

    public void sendNoPermission(Player player) {
        this.sendMessage(player, "messages.no-permission");
    }

    public void sendHomeSet(Player player, int homeNumber, String customName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        String displayName = customName != null && !customName.isEmpty() ? customName : String.valueOf(homeNumber);
        placeholders.put("home", displayName);
        this.sendMessage(player, "messages.home-set", placeholders);
    }

    public void sendHomeSet(Player player, int homeNumber) {
        this.sendHomeSet(player, homeNumber, null);
    }

    public void sendHomeDeleted(Player player, int homeNumber, String customName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        String displayName = customName != null && !customName.isEmpty() ? customName : String.valueOf(homeNumber);
        placeholders.put("home", displayName);
        this.sendMessage(player, "messages.home-deleted", placeholders);
    }

    public void sendHomeDeleted(Player player, int homeNumber) {
        this.sendHomeDeleted(player, homeNumber, null);
    }

    public void sendTeleportStarted(Player player, int count) {
        this.sendTeleportCountdown(player, count);
    }

    public void sendTeleportCancelledMovement(Player player) {
        this.sendMessage(player, "messages.teleport-cancelled");
        this.sendActionBar(player, "action-bars.teleport-cancelled");
    }

    public void sendTeleportCompleted(Player player, int homeNumber, String customName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        String displayName = customName != null && !customName.isEmpty() ? customName : String.valueOf(homeNumber);
        placeholders.put("home", displayName);
        this.sendMessage(player, "messages.teleport-completed", placeholders);
        this.sendActionBar(player, "action-bars.teleport-completed", placeholders);
    }

    public void sendTeleportCompleted(Player player, int homeNumber) {
        this.sendTeleportCompleted(player, homeNumber, null);
    }

    public void sendPremiumRequired(Player player, String permission) {
        this.sendMessage(player, "messages.premium-locked");
    }

    public void sendDeleteConfirmation(Player player, int homeNumber) {
    }

    public void sendDeleteCancelled(Player player) {
        this.sendMessage(player, "messages.teleport-cancelled");
        this.sendActionBar(player, "action-bars.teleport-cancelled");
    }

    public void sendAlreadyTeleporting(Player player) {
        this.sendMessage(player, "messages.already-teleporting");
        this.sendActionBar(player, "action-bars.already-teleporting");
    }

    public void sendReloadSuccess(Player player) {
        this.sendMessage(player, "messages.reload-success");
        this.sendActionBar(player, "action-bars.reload-success");
    }

    public void sendMaxHomes(Player player, int maxHomes) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("max_homes", String.valueOf(maxHomes));
        this.sendMessage(player, "messages.max-homes", placeholders);
    }

    public void sendPlayerOnly(Player player) {
        this.sendMessage(player, "messages.player-only");
    }

    public void sendCommandUsage(Player player, String path) {
        String message = this.messages.getOrDefault(path, "Message not found: " + path);
        if (!(message = ColorUtils.color(message)).isEmpty()) {
            player.sendMessage(message);
        }
    }

    public void sendAllCommandUsages(Player player) {
        this.sendCommandUsage(player, "command-usage");
        if (player.hasPermission("home.reload")) {
            this.sendCommandUsage(player, "command-usage-admin");
        }
    }

    public void sendWorldBlocked(Player player, String world) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("world", world);
        this.sendMessage(player, "messages.world-blocked", placeholders);
    }

    public void sendRegionBlocked(Player player, String region) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("region", region);
        this.sendMessage(player, "messages.region-blocked", placeholders);
    }

    public void sendRenamePrompt(Player player) {
        this.sendMessage(player, "messages.rename-prompt");
    }

    public void sendRenameCancelled(Player player) {
        this.sendMessage(player, "messages.rename-cancelled");
    }

    public void sendRenameSuccess(Player player, int homeNumber, String newName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("home", String.valueOf(homeNumber));
        placeholders.put("name", newName);
        this.sendMessage(player, "messages.rename-success", placeholders);
    }

    public void sendRenameTooLong(Player player) {
        this.sendMessage(player, "messages.rename-too-long");
    }

    public void sendRenameInvalidChars(Player player) {
        this.sendMessage(player, "messages.rename-invalid-chars");
    }
}

