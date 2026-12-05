package exe.gurbaksh.tpa.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tpa.TPA;
import java.io.File;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class LanguageManager {
    private final TPA plugin;
    private FileConfiguration messages;
    private File messagesFile;
    private boolean prefixEnabled;
    private String prefix;

    public LanguageManager(TPA plugin) {
        this.plugin = plugin;
        this.messagesFile = new File(plugin.getDataFolder(), "lang.yml");
    }

    public void loadMessages() {
        if (!this.messagesFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration((File)this.messagesFile);
        try {
            InputStreamReader defaultStream = new InputStreamReader(this.plugin.getResource("lang.yml"), StandardCharsets.UTF_8);
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration((Reader)defaultStream);
            this.messages.setDefaults((Configuration)defaultConfig);
        }
        catch (Exception exception) { CoreLog.warn("LanguageManager", exception); }
        this.prefixEnabled = this.messages.getBoolean("prefix-enable", true);
        this.prefix = ColorUtils.color(this.messages.getString("prefix", "&#FC0000TPA &7\u00bb"));
    }

    public String getMessage(String key) {
        String message = this.messages.getString("messages." + key);
        if (message == null) {
            this.plugin.getLogger().warning("Missing message: " + key);
            return null;
        }
        String formattedMessage = ColorUtils.color(message);
        return this.prefixEnabled ? this.prefix + " " + formattedMessage : formattedMessage;
    }

    public String getMessageWithoutPrefix(String key) {
        String message = this.messages.getString("messages." + key);
        if (message == null) {
            this.plugin.getLogger().warning("Missing message: " + key);
            return null;
        }
        return ColorUtils.color(message);
    }

    public String getActionBar(String key) {
        String actionBar = this.messages.getString("action-bars." + key);
        if (actionBar == null) {
            this.plugin.getLogger().warning("Missing actionbar: " + key);
            return null;
        }
        return ColorUtils.color(actionBar);
    }

    public String getCommandUsage() {
        String usage = this.messages.getString("command-usage");
        return usage == null ? "&#FC0000&lTPA\n&#FC0000\u27a4 &f/tpa <Spieler>\n&#FC0000\u27a4 &f/tpahere <Spieler>\n&#FC0000\u27a4 &f/tpaccept\n&#FC0000\u27a4 &f/tpadeny\n&#FC0000\u27a4 &f/tpacanel\n&#FC0000\u27a4 &f/tpatoggle" : ColorUtils.color(usage);
    }

    public String getAdminCommandUsage() {
        String usage = this.messages.getString("admin-command-usage");
        return usage == null ? "&#FF0000&lTPA ADMIN\n&#FF0000\u27a4 &f/tpareload" : ColorUtils.color(usage);
    }

    public FileConfiguration getMessages() {
        return this.messages;
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public String getPrefix() {
        return this.prefix;
    }
}

