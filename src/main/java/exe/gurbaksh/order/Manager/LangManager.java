package exe.gurbaksh.order.Manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.Order;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final Order plugin;
    private File langFile;
    private FileConfiguration langConfig;
    private String prefix;
    private boolean prefixEnabled;

    public LangManager(Order plugin) {
        this.plugin = plugin;
        this.loadConfig();
    }

    private void loadConfig() {
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enable", true);
        this.prefix = this.langConfig.getString("prefix", "&#00fc88\u1d0f\u0280\u1d05\u1d07\u0280 &7\u00bb ");
    }

    public String getMessage(String key) {
        Object message = this.langConfig.getString("messages." + key);
        if (message == null) {
            return "Missing message: " + key;
        }
        if (this.prefixEnabled && !((String)message).isEmpty()) {
            message = this.prefix + (String)message;
        }
        return ColorUtils.color((String)message);
    }

    public String getMessageWithoutPrefix(String key) {
        String message = this.langConfig.getString("messages." + key);
        if (message == null) {
            return "Missing message: " + key;
        }
        return ColorUtils.color(message);
    }

    public String getRawMessage(String key) {
        String message = this.langConfig.getString("messages." + key);
        if (message == null) {
            return "Missing message: " + key;
        }
        return ColorUtils.color(message);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        Object message = this.getRawMessage(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = ((String)message).replace(entry.getKey(), entry.getValue());
        }
        if (this.prefixEnabled && !((String)message).isEmpty()) {
            message = this.prefix + (String)message;
        }
        return ColorUtils.color((String)message);
    }

    public String getMessageWithoutPrefix(String key, Map<String, String> placeholders) {
        String message = this.getRawMessage(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace(entry.getKey(), entry.getValue());
        }
        return ColorUtils.color(message);
    }

    public List<String> getMultilineMessage(String key) {
        String[] split;
        String message = this.langConfig.getString(key);
        ArrayList<String> lines = new ArrayList<String>();
        if (message == null) {
            lines.add("Missing message: " + key);
            return lines;
        }
        for (String line : split = message.split("\n")) {
            if (line.trim().isEmpty()) continue;
            lines.add(ColorUtils.color(line));
        }
        return lines;
    }

    public List<String> getMultilineMessage(String key, Map<String, String> placeholders) {
        List<String> lines = this.getMultilineMessage(key);
        ArrayList<String> processed = new ArrayList<String>();
        Iterator<String> iterator = lines.iterator();
        while (iterator.hasNext()) {
            String line;
            String processedLine = line = iterator.next();
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                processedLine = processedLine.replace(entry.getKey(), entry.getValue());
            }
            processed.add(processedLine);
        }
        return processed;
    }

    public void sendMessage(Player player, String key) {
        player.sendMessage(this.getMessage(key));
    }

    public void sendMessageWithoutPrefix(Player player, String key) {
        player.sendMessage(this.getMessageWithoutPrefix(key));
    }

    public void sendMessage(Player player, String key, Map<String, String> placeholders) {
        player.sendMessage(this.getMessage(key, placeholders));
    }

    public void sendMessageWithoutPrefix(Player player, String key, Map<String, String> placeholders) {
        player.sendMessage(this.getMessageWithoutPrefix(key, placeholders));
    }

    public void sendMultilineMessage(Player player, String key) {
        for (String line : this.getMultilineMessage(key)) {
            player.sendMessage(line);
        }
    }

    public void sendMultilineMessage(Player player, String key, Map<String, String> placeholders) {
        for (String line : this.getMultilineMessage(key, placeholders)) {
            player.sendMessage(line);
        }
    }

    public String getPrefix() {
        return this.prefix;
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public void reload() {
        this.loadConfig();
    }
}

