package exe.gurbaksh.core;

import exe.gurbaksh.core.CoreBridge;
import io.papermc.paper.plugin.configuration.PluginMeta;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.PluginLoader;

public abstract class FeatureModule
implements Plugin,
CommandExecutor,
TabCompleter {
    private final String featureName = CoreBridge.nameFor(this.getClass());
    private final Logger featureLogger = new FeatureLogger(this.featureName);
    private volatile boolean enabled;
    private FileConfiguration config;

    protected FeatureModule() {
    }

    public void onLoad() {
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        return false;
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (command != null && "eco".equalsIgnoreCase(command.getName())) {
            String string2;
            ArrayList<String> arrayList = new ArrayList<String>();
            if (commandSender == null || !commandSender.hasPermission("paycore.admin")) {
                return arrayList;
            }
            String string3 = string2 = stringArray.length == 0 ? "" : stringArray[stringArray.length - 1].toLowerCase(Locale.ROOT);
            if (stringArray.length <= 1) {
                for (String string4 : new String[]{"give", "take", "set", "clear"}) {
                    if (!string4.startsWith(string2)) continue;
                    arrayList.add(string4);
                }
                return arrayList;
            }
            if (stringArray.length == 2) {
                if ("clear".equalsIgnoreCase(stringArray[0])) {
                    if ("all-players".startsWith(string2)) {
                        arrayList.add("all-players");
                    }
                    return arrayList;
                }
                if ("all".startsWith(string2)) {
                    arrayList.add("all");
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    String string5 = player.getName();
                    if (string5 == null || !string5.toLowerCase(Locale.ROOT).startsWith(string2) || arrayList.contains(string5)) continue;
                    arrayList.add(string5);
                }
                return arrayList;
            }
            if (stringArray.length == 3 && !"clear".equalsIgnoreCase(stringArray[0])) {
                for (String string6 : new String[]{"100", "1k", "10k", "100k", "1m", "10m", "100m", "1b"}) {
                    if (!string6.startsWith(string2)) continue;
                    arrayList.add(string6);
                }
                return arrayList;
            }
            return arrayList;
        }
        return null;
    }

    final void setFeatureEnabled(boolean bl) {
        this.enabled = bl;
    }

    final String getFeatureName() {
        return this.featureName;
    }

    public boolean isEnabled() {
        return this.enabled && CoreBridge.CORE != null && CoreBridge.CORE.isEnabled();
    }

    public String getName() {
        return "Core";
    }

    public String namespace() {
        return this.featureName.toLowerCase(Locale.ROOT);
    }

    public File getDataFolder() {
        File file = new File(CoreBridge.CORE.getDataFolder(), this.featureName);
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    public PluginDescriptionFile getDescription() {
        return CoreBridge.CORE.getDescription();
    }

    public PluginLoader getPluginLoader() {
        return CoreBridge.CORE.getPluginLoader();
    }

    public Server getServer() {
        return CoreBridge.CORE.getServer();
    }

    public Logger getLogger() {
        return this.featureLogger;
    }

    public PluginCommand getCommand(String string) {
        return CoreBridge.CORE.getCommand(string);
    }

    public synchronized FileConfiguration getConfig() {
        if (this.config == null) {
            this.reloadConfig();
        }
        return this.config;
    }

    public synchronized void reloadConfig() {
        this.config = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "config.yml"));
    }

    public synchronized void saveConfig() {
        if (this.config == null) {
            return;
        }
        try {
            this.config.save(new File(this.getDataFolder(), "config.yml"));
        }
        catch (IOException iOException) {
            this.getLogger().log(Level.SEVERE, "Could not save config.yml", iOException);
        }
    }

    public void saveDefaultConfig() {
        File file = new File(this.getDataFolder(), "config.yml");
        if (!file.exists()) {
            this.saveResource("config.yml", false);
        }
        this.reloadConfig();
    }

    public InputStream getResource(String string) {
        if (string == null) {
            throw new IllegalArgumentException("filename cannot be null");
        }
        String string2 = this.featureName + "/" + string.replace('\\', '/');
        return CoreBridge.CORE.getResource(string2);
    }

    public void saveResource(String string, boolean bl) {
        if (string == null || string.isEmpty()) {
            throw new IllegalArgumentException("ResourcePath cannot be null or empty");
        }
        String string2 = string.replace('\\', '/');
        try (InputStream inputStream = this.getResource(string2);){
            if (inputStream == null) {
                this.getLogger().warning("Resource '" + string2 + "' was not found inside Core.");
                return;
            }
            File file = new File(this.getDataFolder(), string2);
            File file2 = file.getParentFile();
            if (file2 != null) {
                file2.mkdirs();
            }
            if (!file.exists() || bl) {
                Files.copy(inputStream, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (IOException iOException) {
            this.getLogger().log(Level.SEVERE, "Could not save resource " + string2, iOException);
        }
    }

    public static <T extends FeatureModule> T getPlugin(Class<T> clazz) {
        T t = CoreBridge.featureByClass(clazz);
        if (t == null) {
            throw new IllegalStateException("Core feature is not loaded: " + clazz.getName());
        }
        return t;
    }

    public io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager<org.bukkit.plugin.Plugin> getLifecycleManager() {
        return CoreBridge.CORE.getLifecycleManager();
    }

    public boolean isNaggable() {
        return false;
    }

    public void setNaggable(boolean canNag) {
    }

    public org.bukkit.generator.ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return null;
    }

    public org.bukkit.generator.BiomeProvider getDefaultBiomeProvider(String worldName, String id) {
        return null;
    }

    public PluginMeta getPluginMeta() {
        return CoreBridge.CORE.getPluginMeta();
    }

    static final class FeatureLogger
    extends Logger {
        private final String feature;

        FeatureLogger(String string) {
            super("Core/" + string, null);
            this.feature = string;
            this.setLevel(Level.ALL);
        }

        @Override
        public void log(LogRecord logRecord) {
            if (logRecord == null || CoreBridge.CORE == null) {
                return;
            }
            String string = logRecord.getMessage();
            if (string != null && string.contains("Economy found: Paycore")) {
                return;
            }
            if (CoreBridge.STARTING && logRecord.getLevel().intValue() < Level.WARNING.intValue()) {
                return;
            }
            LogRecord logRecord2 = new LogRecord(logRecord.getLevel(), logRecord.getMessage());
            logRecord2.setThrown(logRecord.getThrown());
            logRecord2.setParameters(logRecord.getParameters());
            logRecord2.setLoggerName("Core");
            CoreBridge.CORE.getLogger().log(logRecord2);
        }
    }
}

