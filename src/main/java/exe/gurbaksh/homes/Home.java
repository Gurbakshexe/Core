package exe.gurbaksh.homes;

import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.HomeSetCommand;
import exe.gurbaksh.homes.Command.HomeCommand;
import exe.gurbaksh.homes.GUI.MainGUI;
import exe.gurbaksh.homes.Listener.PlayerJoinListener;
import exe.gurbaksh.homes.Manager.ChatManager;
import exe.gurbaksh.homes.Manager.DataManager;
import exe.gurbaksh.homes.Manager.GUIManager;
import exe.gurbaksh.homes.Manager.LangManager;
import exe.gurbaksh.homes.Manager.SignManager;
import exe.gurbaksh.homes.Manager.SoundManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public class Home
extends FeatureModule {
    private static Home instance;
    private MainGUI mainGUI;
    private LangManager langManager;
    private SoundManager soundManager;
    private GUIManager guiManager;
    private DataManager dataManager;
    private ChatManager chatManager;
    private SignManager signManager;
    private boolean isFolia;

    @Override
    public void onEnable() {
        PluginCommand delhomeCmd;
        PluginCommand sethomeCmd;
        instance = this;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.saveDefaultConfig();
        this.langManager = new LangManager(this);
        this.soundManager = new SoundManager(this);
        this.guiManager = new GUIManager(this);
        this.dataManager = new DataManager(this);
        this.chatManager = new ChatManager(this);
        this.signManager = new SignManager(this, this.chatManager);
        this.mainGUI = new MainGUI(this, this.langManager, this.soundManager, this.guiManager, this.dataManager);
        HomeCommand homeCommand = new HomeCommand(this, this.langManager, this.soundManager, this.guiManager);
        PluginCommand homeCmd = this.getCommand("home");
        if (homeCmd != null) {
            homeCmd.setExecutor((CommandExecutor)homeCommand);
            homeCmd.setTabCompleter((TabCompleter)homeCommand);
        }
        if ((sethomeCmd = this.getCommand("sethome")) != null) {
            sethomeCmd.setExecutor((CommandExecutor)homeCommand);
            sethomeCmd.setTabCompleter((TabCompleter)homeCommand);
            HomeSetCommand.bind(sethomeCmd, this);
        }
        if ((delhomeCmd = this.getCommand("delhome")) != null) {
            delhomeCmd.setExecutor((CommandExecutor)homeCommand);
            delhomeCmd.setTabCompleter((TabCompleter)homeCommand);
        }
        Bukkit.getPluginManager().registerEvents((Listener)this.mainGUI, (Plugin)this);
        Bukkit.getPluginManager().registerEvents((Listener)this.chatManager, (Plugin)this);
        Bukkit.getPluginManager().registerEvents((Listener)this.signManager, (Plugin)this);
        Bukkit.getPluginManager().registerEvents((Listener)new PlayerJoinListener(this), (Plugin)this);
        this.runGlobalLater(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.mainGUI.loadPlayerData(player);
            }
        }, 20L);
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "WorldGuard") != null) {
            // empty if block
        }
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.mainGUI.savePlayerData(player);
        }
    }

    public static Home getInstance() {
        return instance;
    }

    public MainGUI getMainGUI() {
        return this.mainGUI;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public GUIManager getGuiManager() {
        return this.guiManager;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public ChatManager getChatManager() {
        return this.chatManager;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    public void runAsync(Runnable task) {
        if (this.isFolia) {
            Bukkit.getAsyncScheduler().runNow((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runAsyncLater(Runnable task, long delayTicks) {
        if (this.isFolia) {
            long delayMillis = delayTicks * 50L;
            Bukkit.getAsyncScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delayMillis, TimeUnit.MILLISECONDS);
        } else {
            Bukkit.getScheduler().runTaskLaterAsynchronously((Plugin)this, task, delayTicks);
        }
    }

    public void runGlobal(Runnable task) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runGlobalLater(Runnable task, long delayTicks) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runAtLocation(Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            this.runGlobal(task);
            return;
        }
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runAtPlayer(Player player, Runnable task) {
        if (player == null) {
            this.runGlobal(task);
            return;
        }
        if (this.isFolia) {
            player.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runAtPlayerLater(Player player, Runnable task, long delayTicks) {
        if (player == null) {
            this.runGlobalLater(task, delayTicks);
            return;
        }
        if (this.isFolia) {
            player.getScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), null, delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runAtLocationLater(Location location, Runnable task, long delayTicks) {
        if (location == null || location.getWorld() == null) {
            this.runGlobalLater(task, delayTicks);
            return;
        }
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public Object runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            if (delayTicks <= 0L) {
                delayTicks = 1L;
            }
            return Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delayTicks, periodTicks);
        }
        return Bukkit.getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
    }

    public void cancelTask(Object task) {
        if (task == null) {
            return;
        }
        if (this.isFolia) {
            if (task instanceof ScheduledTask) {
                ((ScheduledTask)task).cancel();
            }
        } else if (task instanceof Integer) {
            Bukkit.getScheduler().cancelTask(((Integer)task).intValue());
        }
    }
}

