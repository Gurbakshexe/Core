package exe.gurbaksh.spawn.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.spawn.Spawn;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final Spawn plugin;
    private final File langFile;
    private YamlConfiguration langConfig;
    private boolean prefixEnabled;
    private String prefix;
    private final Map<String, String> messages = new HashMap<String, String>();
    private final Map<String, String> actionBars = new HashMap<String, String>();
    private String commandUsage;
    private String commandUsageAdmin;

    public LangManager(Spawn plugin) {
        this.plugin = plugin;
        this.langFile = new File(plugin.getDataFolder(), "lang.yml");
        this.loadLang();
    }

    public void loadLang() {
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enable", true);
        this.prefix = ColorUtils.color(this.langConfig.getString("prefix", "&#00A0FC\ua731\u1d18\u1d00\u1d21\u0274 &7\u00bb"));
        if (this.langConfig.contains("messages")) {
            for (String key : this.langConfig.getConfigurationSection("messages").getKeys(false)) {
                String message = this.langConfig.getString("messages." + key);
                if (message == null) continue;
                this.messages.put(key, ColorUtils.color(message));
            }
        }
        if (this.langConfig.contains("action-bars")) {
            for (String key : this.langConfig.getConfigurationSection("action-bars").getKeys(false)) {
                String actionBar = this.langConfig.getString("action-bars." + key);
                if (actionBar == null) continue;
                this.actionBars.put(key, ColorUtils.color(actionBar));
            }
        }
        this.commandUsage = ColorUtils.color(this.langConfig.getString("command-usage", "&#00A0FC\ua731\u1d18\u1d00\u1d21\u0274\n&#00A0FC\u27a4 &f/spawn <name>\n&#00A0FC\u27a4 &f/spawns"));
        this.commandUsageAdmin = ColorUtils.color(this.langConfig.getString("command-usage-admin", "&#00A0FC\ua731\u1d18\u1d00\u1d21\u0274 Admin\n&#00A0FC\u27a4 &f/setspawn <name> <Players>\n&#00A0FC\u27a4 &f/delspawn <name>\n&#00A0FC\u27a4 &f/spawnreload"));
    }

    public String getMessage(String key) {
        return this.messages.getOrDefault(key, "&cMissing message: " + key);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        String message = this.getMessage(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return ColorUtils.color(message);
    }

    public String getActionBar(String key) {
        return this.actionBars.getOrDefault(key, "&cMissing action bar: " + key);
    }

    public String getActionBar(String key, Map<String, String> placeholders) {
        String message = this.getActionBar(key);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            message = message.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return ColorUtils.color(message);
    }

    public String getPrefixedMessage(String key) {
        if (this.prefixEnabled) {
            return this.prefix + " " + this.getMessage(key);
        }
        return this.getMessage(key);
    }

    public String getPrefixedMessage(String key, Map<String, String> placeholders) {
        if (this.prefixEnabled) {
            return this.prefix + " " + this.getMessage(key, placeholders);
        }
        return this.getMessage(key, placeholders);
    }

    public void sendMessage(Player player, String key) {
        player.sendMessage(this.getPrefixedMessage(key));
    }

    public void sendMessage(Player player, String key, Map<String, String> placeholders) {
        player.sendMessage(this.getPrefixedMessage(key, placeholders));
    }

    public void sendRawMessage(Player player, String key) {
        player.sendMessage(this.getMessage(key));
    }

    public void sendRawMessage(Player player, String key, Map<String, String> placeholders) {
        player.sendMessage(this.getMessage(key, placeholders));
    }

    public void sendActionBar(Player player, String key) {
        player.sendActionBar((Component)Component.text((String)this.getActionBar(key)));
    }

    public void sendActionBar(Player player, String key, Map<String, String> placeholders) {
        player.sendActionBar((Component)Component.text((String)this.getActionBar(key, placeholders)));
    }

    public void sendCommandUsage(Player player, boolean isAdmin) {
        if (isAdmin) {
            player.sendMessage(this.commandUsageAdmin);
        } else {
            player.sendMessage(this.commandUsage);
        }
    }

    public void reload() {
        this.loadLang();
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public String getPrefix() {
        return this.prefix;
    }
}

