package exe.gurbaksh.leaderboards.manager;

import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.leaderboards.Leaderboards;
import java.io.File;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class ConfigManager {
    private final Leaderboards plugin;
    private FileConfiguration mainConfig;
    private final Map<String, FileConfiguration> guiConfigs = new HashMap<String, FileConfiguration>();
    private final DecimalFormat decimalFormat;

    public ConfigManager(Leaderboards plugin) {
        this.plugin = plugin;
        this.mainConfig = plugin.getConfig();
        this.decimalFormat = new DecimalFormat(this.mainConfig.getString("economy.currency-format", "#,##0.##"));
        this.loadGUIConfigs();
    }

    private void loadGUIConfigs() {
        String[] leaderboardFiles;
        File mainGuiFile;
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        if ((mainGuiFile = new File(guiFolder, "main-gui.yml")).exists()) {
            this.guiConfigs.put("main-gui", (FileConfiguration)YamlConfiguration.loadConfiguration((File)mainGuiFile));
        }
        for (String fileName : leaderboardFiles = new String[]{"money", "deaths", "playtime", "blocks-placed", "blocks-broken", "mobs-killed", "player-kills"}) {
            File file = new File(guiFolder, fileName + ".yml");
            if (!file.exists()) continue;
            this.guiConfigs.put(fileName, (FileConfiguration)YamlConfiguration.loadConfiguration((File)file));
        }
    }

    public FileConfiguration getMainGUI() {
        FileConfiguration config = this.guiConfigs.get("main-gui");
        if (config == null) {
            config = this.createDefaultMainGUI();
            this.guiConfigs.put("main-gui", config);
        }
        return config;
    }

    private FileConfiguration createDefaultMainGUI() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)new File(this.plugin.getDataFolder(), "gui/main-gui.yml"));
        config.set("main.title", (Object)"&8\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05\ua731");
        config.set("main.rows", (Object)3);
        config.set("main.items.money.enabled", (Object)true);
        config.set("main.items.money.slot", (Object)10);
        config.set("main.items.money.material", (Object)"EMERALD");
        config.set("main.items.money.display-name", (Object)"&#04fc84\u1d0d\u1d0f\u0274\u1d07\u028f \u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05");
        config.set("main.items.money.lore", List.of("&fClick to view the \u1d0d\u1d0f\u0274\u1d07\u028f leaderboard"));
        return config;
    }

    public FileConfiguration getLeaderboardGUI(String name) {
        FileConfiguration config = this.guiConfigs.get(name);
        if (config == null) {
            return this.createDefaultLeaderboardGUI(name);
        }
        return config;
    }

    private FileConfiguration createDefaultLeaderboardGUI(String name) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)new File(this.plugin.getDataFolder(), "gui/" + name + ".yml"));
        config.set("title", (Object)("&8" + name.toUpperCase() + " (Page %page%/%total%)"));
        config.set("row", (Object)6);
        config.set("players", (Object)"0-44");
        config.set("items.player.display-name", (Object)"&#04fc84%name%");
        config.set("items.player.material", (Object)"PLAYER_HEAD");
        config.set("items.player.command", (Object)"stats %player%");
        config.set("items.player.lore", List.of("&fValue: &7%value% &#04fc84(%rank%)"));
        config.set("items.self.slot", (Object)48);
        config.set("items.self.material", (Object)"PLAYER_HEAD");
        config.set("items.self.display-name", (Object)"&#04fc84%name%");
        config.set("items.self.lore", List.of("&fValue: &7%value% &#04fc84(%rank%)"));
        config.set("items.back.slot", (Object)45);
        config.set("items.back.material", (Object)"ARROW");
        config.set("items.back.display-name", (Object)"&#04fc84\u0299\u1d00\u1d04\u1d0b");
        config.set("items.refresh.slot", (Object)49);
        config.set("items.refresh.material", (Object)"STONE");
        config.set("items.refresh.display-name", (Object)"&#04fc84\u0280\u1d07\ua730\u0280\u1d07\ua731\u029c");
        config.set("items.search.slot", (Object)50);
        config.set("items.search.material", (Object)"OAK_SIGN");
        config.set("items.search.display-name", (Object)"&#04fc84\u0455\u1d07\u1d00\u0280\u1d04\u029c");
        config.set("items.next.slot", (Object)53);
        config.set("items.next.material", (Object)"ARROW");
        config.set("items.next.display-name", (Object)"&#04fc84\u0274\u1d07x\u1d1b");
        return config;
    }

    public void reloadConfigs() {
        this.plugin.reloadConfig();
        this.mainConfig = this.plugin.getConfig();
        this.guiConfigs.clear();
        this.loadGUIConfigs();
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

    public String formatMoney(double amount) {
        double formattedAmount;
        if (!this.isAbbreviationsEnabled() || amount < 1000.0) {
            return NumberFormatting.format(this.decimalFormat, amount);
        }
        String[] units = new String[]{"", "K", "M", "B", "T"};
        List<String> customUnits = this.getAbbreviationFormats();
        int unitIndex = 0;
        for (formattedAmount = amount; formattedAmount >= 1000.0 && unitIndex < units.length - 1; formattedAmount /= 1000.0, ++unitIndex) {
        }
        String unit = unitIndex > 0 && unitIndex <= customUnits.size() ? customUnits.get(unitIndex - 1) : units[unitIndex];
        return NumberFormatting.format(this.decimalFormat, formattedAmount) + unit;
    }
}

