package exe.gurbaksh.leaderboards.managers;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.leaderboards.Leaderboards;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class LangManager {
    private final Leaderboards plugin;
    private FileConfiguration langConfig;
    private final Map<String, String> messages = new HashMap<String, String>();

    public LangManager(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public void loadMessages() {
        File langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)langFile);
        this.messages.clear();
        if (this.langConfig.contains("messages")) {
            for (String key : this.langConfig.getConfigurationSection("messages").getKeys(false)) {
                String message = this.langConfig.getString("messages." + key, "");
                this.messages.put(key, ColorUtils.color(message));
            }
        }
    }

    public String getMessage(String key) {
        return this.messages.getOrDefault(key, ColorUtils.color("&cMessage not found: " + key));
    }

    public void reloadMessages() {
        this.loadMessages();
    }
}

