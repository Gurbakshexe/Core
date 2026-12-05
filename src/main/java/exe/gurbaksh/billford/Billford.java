package exe.gurbaksh.billford;

import exe.gurbaksh.billford.commands.BillfordCommand;
import exe.gurbaksh.billford.manager.CooldownManager;
import exe.gurbaksh.billford.manager.PresetManager;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.util.concurrent.TimeUnit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public class Billford
extends FeatureModule {
    private static Billford instance;
    private PresetManager presetManager;
    private CooldownManager cooldownManager;
    private FileConfiguration guiConfig;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.loadGuiConfig();
        this.presetManager = new PresetManager(this);
        int cooldownSeconds = this.getConfig().getInt("cooldown", 300);
        this.cooldownManager = new CooldownManager(cooldownSeconds);
        this.startPresetRotation();
        BillfordCommand billfordCommand = new BillfordCommand(this);
        if (this.getCommand("billford") != null) {
            this.getCommand("billford").setExecutor((CommandExecutor)billfordCommand);
            this.getCommand("billford").setTabCompleter((TabCompleter)billfordCommand);
        }
    }

    private void loadGuiConfig() {
        File guiFile = new File(this.getDataFolder(), "billford-gui.yml");
        if (!guiFile.exists()) {
            this.saveResource("billford-gui.yml", false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration((File)guiFile);
    }

    private void startPresetRotation() {
        String intervalStr = this.getConfig().getString("preset-change-interval", "1h");
        long intervalSeconds = this.parseTimeString(intervalStr);
        this.getServer().getAsyncScheduler().runAtFixedRate((Plugin)this, task -> {
            if (this.presetManager != null) {
                this.presetManager.rotatePreset();
            }
        }, 0L, intervalSeconds, TimeUnit.SECONDS);
    }

    private long parseTimeString(String time) {
        if ((time = time.toLowerCase()).endsWith("h")) {
            return Long.parseLong(time.replace("h", "")) * 60L * 60L;
        }
        if (time.endsWith("m")) {
            return Long.parseLong(time.replace("m", "")) * 60L;
        }
        if (time.endsWith("s")) {
            return Long.parseLong(time.replace("s", ""));
        }
        return 3600L;
    }

    @Override
    public void onDisable() {
        if (this.cooldownManager != null) {
            this.cooldownManager.clearAllCooldowns();
        }
    }

    public static Billford getInstance() {
        return instance;
    }

    public PresetManager getPresetManager() {
        return this.presetManager;
    }

    public CooldownManager getCooldownManager() {
        return this.cooldownManager;
    }

    public FileConfiguration getGuiConfig() {
        return this.guiConfig;
    }
}

