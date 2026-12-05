package exe.gurbaksh.teams.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class LangManager {
    private FeatureModule plugin;
    private FileConfiguration langConfig;
    private File langFile;

    public LangManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.setupLangFile();
    }

    private void setupLangFile() {
        if (!this.plugin.getDataFolder().exists()) {
            this.plugin.getDataFolder().mkdir();
        }
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    public void loadMessages() {
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    public void saveMessages() {
        try {
            this.langConfig.save(this.langFile);
        }
        catch (IOException iOException) { CoreLog.warn("LangManager", iOException); }
    }

    public String getMessage(String path) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            this.plugin.getLogger().warning("Message not found: " + path);
        }
        return this.formatMessage(message);
    }

    public String getMessageWithoutPrefix(String path) {
        String message = this.langConfig.getString(path);
        if (message == null) {
            this.plugin.getLogger().warning("Message not found: " + path);
        }
        return ColorUtils.color(message);
    }

    public List<String> getMessages(String path) {
        List messages = this.langConfig.getStringList(path);
        ArrayList<String> coloredMessages = new ArrayList<String>();
        for (Object message : messages) {
            coloredMessages.add(this.formatMessage((String)message));
        }
        return coloredMessages;
    }

    public List<String> getMessagesWithoutPrefix(String path) {
        List messages = this.langConfig.getStringList(path);
        ArrayList<String> coloredMessages = new ArrayList<String>();
        for (Object message : messages) {
            coloredMessages.add(ColorUtils.color((String)message));
        }
        return coloredMessages;
    }

    private String formatMessage(String message) {
        Object formatted = ColorUtils.color(message);
        if (this.isPrefixEnabled()) {
            formatted = this.getPrefix() + " " + (String)formatted;
        }
        return formatted.toString();
    }

    private boolean isPrefixEnabled() {
        return this.langConfig.getBoolean("prefix-enable", true);
    }

    private String getPrefix() {
        return ColorUtils.color(this.langConfig.getString("prefix", "&#FC0000&lTEAM &7\u00bb"));
    }

    public void setMessage(String path, String value) {
        this.langConfig.set(path, (Object)value);
        this.saveMessages();
    }

    public void reloadMessages() {
        this.loadMessages();
    }
}

