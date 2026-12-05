package exe.gurbaksh.baltop.managers;

import exe.gurbaksh.baltop.Baltop;
import java.io.File;
import java.util.List;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class ConfigManager {
    private final Baltop plugin;
    private FileConfiguration mainConfig;
    private FileConfiguration guiConfig;

    public ConfigManager(Baltop plugin) {
        this.plugin = plugin;
        this.mainConfig = plugin.getConfig();
        this.loadGUIConfig();
    }

    private void loadGUIConfig() {
        File guiFile = new File(this.plugin.getDataFolder(), "gui/main-gui.yml");
        if (guiFile.exists()) {
            this.guiConfig = YamlConfiguration.loadConfiguration((File)guiFile);
        } else {
            this.plugin.saveResource("gui/main-gui.yml", false);
            this.guiConfig = YamlConfiguration.loadConfiguration((File)guiFile);
        }
    }

    public FileConfiguration getMainConfig() {
        return this.mainConfig;
    }

    public FileConfiguration getGUIConfig() {
        return this.guiConfig;
    }

    public void reloadConfigs() {
        this.plugin.reloadConfig();
        this.mainConfig = this.plugin.getConfig();
        File guiFile = new File(this.plugin.getDataFolder(), "gui/main-gui.yml");
        this.guiConfig = YamlConfiguration.loadConfiguration((File)guiFile);
    }

    public String getCurrencyFormat() {
        return this.mainConfig.getString("economy.currency-format", "#,##0.##");
    }

    public boolean isAbbreviationsEnabled() {
        return this.mainConfig.getBoolean("economy.abbreviations.enabled", true);
    }

    public List<String> getAbbreviationFormats() {
        return this.mainConfig.getStringList("economy.abbreviations.formats");
    }

    public boolean useSignAPI() {
        return this.mainConfig.getBoolean("chat-input.SignAPI", true);
    }

    public boolean useChatAPI() {
        return this.mainConfig.getBoolean("chat-input.ChatAPI", false);
    }

    public List<String> getSignGUILines() {
        return this.mainConfig.getStringList("sign-gui");
    }

    public String getClickSound() {
        return this.mainConfig.getString("sounds.click-sound", "UI_BUTTON_CLICK");
    }

    public String getReloadSound() {
        return this.mainConfig.getString("sounds.plugin-reloaded", "ENTITY_PLAYER_LEVELUP");
    }

    public int getMaxPages() {
        return this.mainConfig.getInt("max-pages", 10);
    }

    public int getRefreshLimit() {
        return this.mainConfig.getInt("max-reload-per-second", 50);
    }
}

