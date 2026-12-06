package exe.gurbaksh.paycore;

import exe.gurbaksh.core.utils.CoreLog;
import java.util.logging.Level;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.Sched;
import exe.gurbaksh.paycore.Manager.ConfigManager;
import exe.gurbaksh.paycore.Manager.DataManager;
import exe.gurbaksh.paycore.Manager.LangManager;
import exe.gurbaksh.paycore.Manager.MoneyManager;
import exe.gurbaksh.paycore.Manager.PayGuiToggleManager;
import exe.gurbaksh.paycore.Manager.PayToggleManager;
import exe.gurbaksh.paycore.Manager.SoundManager;
import exe.gurbaksh.paycore.commands.EcoCommand;
import exe.gurbaksh.paycore.commands.MoneyCommand;
import exe.gurbaksh.paycore.commands.PayCommand;
import exe.gurbaksh.paycore.commands.PayGuiToggleCommand;
import exe.gurbaksh.paycore.commands.PayToggleCommand;
import exe.gurbaksh.paycore.gui.PayConfirmGUI;
import java.io.File;
import java.util.logging.Logger;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

public class Paycore
extends FeatureModule {
    private static final Logger log = Logger.getLogger("Minecraft");
    private MoneyManager moneyManager;
    private ConfigManager configManager;
    private DataManager dataManager;
    private LangManager langManager;
    private PayToggleManager payToggleManager;
    private PayGuiToggleManager payGuiToggleManager;
    private PayConfirmGUI payConfirmGUI;
    private SoundManager soundManager;

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();
        try {
            this.configManager = new ConfigManager(this);
            this.configManager.loadConfig();
            this.langManager = new LangManager(this);
            File dataFolder = new File(this.getDataFolder(), "Data/players");
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            this.dataManager = new DataManager(dataFolder, this.configManager.getDefaultBalance());
            this.moneyManager = new MoneyManager(this, this.configManager, this.dataManager, this.langManager);
            this.payToggleManager = new PayToggleManager(this, this.dataManager);
            this.payGuiToggleManager = new PayGuiToggleManager(this, this.dataManager);
            this.soundManager = new SoundManager(this);
            this.payConfirmGUI = new PayConfirmGUI(this, this.moneyManager, this.langManager, this.soundManager);
            org.bukkit.plugin.Plugin externalVault = org.bukkit.Bukkit.getPluginManager().getPlugin("Vault");
            if (externalVault != null && externalVault != CoreBridge.owner()) {
                CoreBridge.owner().getLogger().warning("A separate Vault plugin is installed. Core already includes Vault's economy API; remove Vault.jar, otherwise plugins that use Vault may not see Core's economy.");
            }
            this.getServer().getServicesManager().register(Economy.class, (Economy)this.moneyManager, CoreBridge.owner(), ServicePriority.Highest);
            this.registerCommands();
            this.startPerformanceTasks();
            long l = System.currentTimeMillis() - startTime;
        }
        catch (Exception e) {
            CoreLog.error("Paycore", e);
            CoreBridge.disablePlugin(this.getServer().getPluginManager(), this);
        }
    }

    @Override
    public void onDisable() {
        long startTime = System.currentTimeMillis();
        try {
            if (this.moneyManager != null) {
                this.getServer().getServicesManager().unregister(Economy.class, (Object)this.moneyManager);
            }
            if (this.dataManager != null) {
                this.dataManager.saveAllData();
            }
            if (this.moneyManager != null) {
                this.moneyManager.cleanup();
            }
            long l = System.currentTimeMillis() - startTime;
        }
        catch (Exception e) {
            CoreLog.error("Paycore", e);
        }
    }

    public void runAsync(Runnable task) {
        Sched.async(this, task);
    }

    public void runAsyncLater(Runnable task, long delayTicks) {
        Sched.asyncLater(this, task, delayTicks);
    }

    public void runAsyncTimer(Runnable task, long delayTicks, long periodTicks) {
        Sched.asyncTimer(this, task, delayTicks, periodTicks);
    }

    public void runGlobal(Runnable task) {
        Sched.global(this, task);
    }

    public void runGlobalLater(Runnable task, long delayTicks) {
        Sched.globalLater(this, task, delayTicks);
    }

    public void runEntity(Entity entity, Runnable task) {
        Sched.entity(this, entity, task);
    }

    public void runEntityLater(Entity entity, Runnable task, long delayTicks) {
        Sched.entityLater(this, entity, task, delayTicks);
    }

    public void cancelAllTasks() {
        Sched.cancelAll(this);
    }

    public boolean isFolia() {
        return Sched.isFolia();
    }

    private void registerCommands() {
        try {
            PluginCommand payGuiToggleCommand;
            PluginCommand payToggleCommand;
            PluginCommand ecoCommand;
            PluginCommand moneyCommand;
            PluginCommand payCommand;
            if (this.configManager.isPayCommandEnabled() && (payCommand = this.getCommand("pay")) != null) {
                payCommand.setExecutor((CommandExecutor)new PayCommand(this, this.moneyManager, this.configManager, this.langManager, this.payToggleManager, this.payConfirmGUI, this.payGuiToggleManager, this.soundManager));
            }
            if (this.configManager.isMoneyCommandEnabled() && (moneyCommand = this.getCommand("money")) != null) {
                moneyCommand.setExecutor((CommandExecutor)new MoneyCommand(this.moneyManager, this.configManager, this.langManager));
            }
            if (this.configManager.isEcoCommandEnabled() && (ecoCommand = this.getCommand("eco")) != null) {
                ecoCommand.setExecutor((CommandExecutor)new EcoCommand(this.moneyManager, this.configManager, this.langManager));
            }
            if ((payToggleCommand = this.getCommand("paytoggle")) != null) {
                payToggleCommand.setExecutor((CommandExecutor)new PayToggleCommand(this.moneyManager, this.configManager, this.langManager, this.payToggleManager));
            }
            if ((payGuiToggleCommand = this.getCommand("payguitoggle")) != null) {
                payGuiToggleCommand.setExecutor((CommandExecutor)new PayGuiToggleCommand(this.moneyManager, this.configManager, this.langManager, this.payGuiToggleManager));
            }
        }
        catch (Exception e) {
            CoreLog.error("Paycore", e);
        }
    }

    private void startPerformanceTasks() {
        int saveInterval = this.configManager.getSaveInterval();
        if (saveInterval > 0) {
            long interval = (long)Math.max(saveInterval, 300) * 20L;
            Sched.asyncTimer(this, () -> this.runGuarded("periodic data save", this.dataManager::saveAllData), interval, interval);
        }
        long cleanupInterval = 18000L;
        Sched.globalTimer(this, () -> this.runGuarded("data cache cleanup", this.dataManager::unloadAllData), cleanupInterval, cleanupInterval);
    }

    /** Runs a periodic task so that one failure is logged and does not cancel the repeating task. */
    private void runGuarded(String description, Runnable task) {
        try {
            task.run();
        }
        catch (RuntimeException ex) {
            this.getLogger().log(Level.WARNING, "Paycore " + description + " failed", ex);
        }
    }

    public MoneyManager getMoneyManager() {
        return this.moneyManager;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public PayToggleManager getPayToggleManager() {
        return this.payToggleManager;
    }

    public PayGuiToggleManager getPayGuiToggleManager() {
        return this.payGuiToggleManager;
    }

    public PayConfirmGUI getPayConfirmGUI() {
        return this.payConfirmGUI;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public void logPerformance(String operation, long startTime) {
        if (this.configManager.isDebugEnabled()) {
            long l = System.currentTimeMillis() - startTime;
        }
    }
}

