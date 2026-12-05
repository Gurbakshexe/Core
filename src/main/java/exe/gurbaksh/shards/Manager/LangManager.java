package exe.gurbaksh.shards.Manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shards.Manager.PlaceholderManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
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

    public LangManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.loadLangConfig();
    }

    public void loadLangConfig() {
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    public boolean isPrefixEnabled() {
        return this.langConfig.getBoolean("prefix-enable", true);
    }

    public String getPrefix() {
        return ColorUtils.color(this.langConfig.getString("prefix", "&#A303F9\ua731\u029c\u1d00\u0280\u1d05\ua731 &7\u00bb "));
    }

    private String formatMessage(String message) {
        if (this.isPrefixEnabled() && !message.startsWith(this.getPrefix())) {
            return this.getPrefix() + message;
        }
        return message;
    }

    public String getMessage(String path) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            return "Message not found: " + path;
        }
        return this.formatMessage(ColorUtils.color(message));
    }

    public String getMessage(String path, Object ... replacements) {
        String message = this.getMessage(path);
        for (int i = 0; i < replacements.length; ++i) {
            message = message.replace("{" + i + "}", String.valueOf(replacements[i]));
        }
        return message;
    }

    public String getMessage(String path, Player player, int gems) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            return "Message not found: " + path;
        }
        String processedMessage = ColorUtils.color(PlaceholderManager.replacePlaceholders(message, player, gems));
        return this.formatMessage(processedMessage);
    }

    public String getMessageWithLevel(String path, Player player) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            return "Message not found: " + path;
        }
        int gems = 0;
        int level = 1;
        if (this.plugin instanceof ShardsPlugin) {
            ShardsPlugin gemsPlugin = (ShardsPlugin)this.plugin;
            gems = gemsPlugin.getDatabaseManager().getShards(player.getUniqueId());
            level = gemsPlugin.getDatabaseManager().getShardLevel(player.getUniqueId());
        }
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player", player.getName());
        placeholders.put("shards", String.valueOf(gems));
        placeholders.put("shards_level", String.valueOf(level));
        placeholders.put("shards_added", String.valueOf(Math.max(1, level)));
        for (Map.Entry entry : placeholders.entrySet()) {
            message = message.replace("{" + (String)entry.getKey() + "}", (CharSequence)entry.getValue());
            message = message.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
        }
        return this.formatMessage(ColorUtils.color(message));
    }

    public String getMessage(String path, Player player, int gems, String targetPlayer, int gemsSend, int gemsReceived, int gemsTaken, int gemsGiven, int gemsSet) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            return "Message not found: " + path;
        }
        String processedMessage = ColorUtils.color(PlaceholderManager.replaceGemPlaceholders(message, player, gems, targetPlayer, gemsSend, gemsReceived, gemsTaken, gemsGiven, gemsSet));
        return this.formatMessage(processedMessage);
    }

    public String getMessage(String path, Player player, int gems, String targetPlayer, int gemsSend, int gemsReceived) {
        return this.getMessage(path, player, gems, targetPlayer, gemsSend, gemsReceived, 0, 0, 0);
    }

    public String getMessage(String path, Player player, int gems, String targetPlayer, int gemsSend, int gemsReceived, int gemsTaken) {
        return this.getMessage(path, player, gems, targetPlayer, gemsSend, gemsReceived, gemsTaken, 0, 0);
    }

    public String getMessage(String path, Player player, int gems, String targetPlayer, int gemsSend, int gemsReceived, int gemsTaken, int gemsGiven) {
        return this.getMessage(path, player, gems, targetPlayer, gemsSend, gemsReceived, gemsTaken, gemsGiven, 0);
    }

    public String getMessage(String path, Player player, int gems, Object ... replacements) {
        String message = this.getMessage(path, player, gems);
        for (int i = 0; i < replacements.length; ++i) {
            message = message.replace("{" + i + "}", String.valueOf(replacements[i]));
        }
        return message;
    }

    public String getMessageWithoutPrefix(String path) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            return "Message not found: " + path;
        }
        return ColorUtils.color(message);
    }

    public List<String> getLore(String path, Player player, int gems) {
        String singleLine;
        List<String> lore = this.langConfig.getStringList(path);
        if (lore.isEmpty() && (singleLine = this.langConfig.getString(path)) != null) {
            lore = Arrays.asList(singleLine.split("\\\\n"));
        }
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            formattedLore.add(ColorUtils.color(PlaceholderManager.replacePlaceholders(line, player, gems)));
        }
        return formattedLore;
    }

    public List<String> getLoreWithLevel(String path, Player player) {
        String singleLine;
        List<String> lore = this.langConfig.getStringList(path);
        if (lore.isEmpty() && (singleLine = this.langConfig.getString(path)) != null) {
            lore = Arrays.asList(singleLine.split("\\\\n"));
        }
        int gems = 0;
        int level = 1;
        if (this.plugin instanceof ShardsPlugin) {
            ShardsPlugin gemsPlugin = (ShardsPlugin)this.plugin;
            gems = gemsPlugin.getDatabaseManager().getShards(player.getUniqueId());
            level = gemsPlugin.getDatabaseManager().getShardLevel(player.getUniqueId());
        }
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("player", player.getName());
            placeholders.put("shards", String.valueOf(gems));
            placeholders.put("shards_level", String.valueOf(level));
            placeholders.put("shards_added", String.valueOf(Math.max(1, level)));
            for (Map.Entry entry : placeholders.entrySet()) {
                line = line.replace("{" + (String)entry.getKey() + "}", (CharSequence)entry.getValue());
                line = line.replace("%" + (String)entry.getKey() + "%", (CharSequence)entry.getValue());
            }
            formattedLore.add(ColorUtils.color(line));
        }
        return formattedLore;
    }

    public List<String> getLore(String path, Map<String, String> customPlaceholders) {
        List<String> lore = this.langConfig.getStringList(path);
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            formattedLore.add(ColorUtils.color(PlaceholderManager.replacePlaceholders(line, customPlaceholders)));
        }
        return formattedLore;
    }

    public void reloadLangConfig() {
        this.loadLangConfig();
    }
}

