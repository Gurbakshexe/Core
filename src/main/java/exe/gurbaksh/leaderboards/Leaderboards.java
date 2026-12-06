package exe.gurbaksh.leaderboards;

import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.leaderboards.commands.LeaderboardCommand;
import exe.gurbaksh.leaderboards.gui.LeaderboardGUI;
import exe.gurbaksh.leaderboards.listeners.GUIListener;
import exe.gurbaksh.leaderboards.listeners.StatListener;
import exe.gurbaksh.leaderboards.managers.ConfigManager;
import exe.gurbaksh.leaderboards.managers.DataManager;
import exe.gurbaksh.leaderboards.managers.GUIProvider;
import exe.gurbaksh.leaderboards.managers.HeadDatabaseManager;
import exe.gurbaksh.leaderboards.managers.LangManager;
import exe.gurbaksh.leaderboards.managers.SearchManager;
import exe.gurbaksh.leaderboards.managers.SignManager;
import exe.gurbaksh.leaderboards.managers.SoundManager;
import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.Entity;
import exe.gurbaksh.core.Sched;

public final class Leaderboards
extends FeatureModule {
    private static Leaderboards instance;
    private ConfigManager configManager;
    private LangManager langManager;
    private DataManager dataManager;
    private HeadDatabaseManager headDatabaseManager;
    private SearchManager searchManager;
    private SoundManager soundManager;
    private LeaderboardGUI leaderboardGUI;
    private GUIListener guiListener;
    private SignManager signManager;
    private GUIProvider guiProvider;
    private StatListener statListener;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.saveResourceIfNotExists("lang.yml");
        this.saveResourceIfNotExists("gui/main-gui.yml");
        this.saveResourceIfNotExists("gui/blocks-broken.yml");
        this.saveResourceIfNotExists("gui/blocks-placed.yml");
        this.saveResourceIfNotExists("gui/deaths.yml");
        this.saveResourceIfNotExists("gui/mobs-killed.yml");
        this.saveResourceIfNotExists("gui/money.yml");
        this.saveResourceIfNotExists("gui/player-kills.yml");
        this.saveResourceIfNotExists("gui/playtime.yml");
        this.configManager = new ConfigManager(this);
        this.langManager = new LangManager(this);
        this.soundManager = new SoundManager(this);
        this.dataManager = new DataManager(this);
        this.headDatabaseManager = new HeadDatabaseManager(this);
        this.searchManager = new SearchManager(this);
        this.signManager = new SignManager(this);
        this.guiProvider = new GUIProvider(this);
        this.langManager.loadMessages();
        this.dataManager.initializeDatabase();
        this.headDatabaseManager.initializeDatabase();
        this.leaderboardGUI = new LeaderboardGUI(this);
        LeaderboardCommand leaderboardCommand = new LeaderboardCommand(this);
        if (this.getCommand("leaderboards") != null) {
            this.getCommand("leaderboards").setExecutor((CommandExecutor)leaderboardCommand);
            this.getCommand("leaderboards").setTabCompleter((TabCompleter)leaderboardCommand);
        }
        this.guiListener = new GUIListener(this);
        this.getServer().getPluginManager().registerEvents((Listener)this.guiListener, (Plugin)this);
        this.statListener = new StatListener(this);
        this.getServer().getPluginManager().registerEvents((Listener)this.statListener, (Plugin)this);
    }

    private void saveResourceIfNotExists(String path) {
        File file = new File(this.getDataFolder(), path);
        if (!file.exists()) {
            this.saveResource(path, false);
        }
    }

    @Override
    public void onDisable() {
        if (this.statListener != null) {
            this.statListener.stopAutoUpdater();
        }
        if (this.dataManager != null) {
            this.dataManager.shutdown();
            this.dataManager.closeDatabase();
        }
        if (this.headDatabaseManager != null) {
            this.headDatabaseManager.closeDatabase();
        }
        if (this.searchManager != null) {
            this.searchManager.clearAll();
        }
    }

    public void reload() {
        this.configManager.reloadConfigs();
        this.langManager.reloadMessages();
        this.dataManager.clearCache();
        this.guiProvider.clearCache();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.hasPermission("leaderboards.reload")) continue;
            this.soundManager.playSound(player, "reload-sound");
        }
    }

    public void runTask(Player player, Runnable runnable) {
        if (this.isFolia()) {
            player.getScheduler().run((Plugin)this, scheduledTask -> runnable.run(), null);
        } else {
            Sched.entity((Plugin)this, (Entity)player, runnable);
        }
    }

    public void runTaskLater(Player player, Runnable runnable, long delay) {
        if (this.isFolia()) {
            player.getScheduler().runDelayed((Plugin)this, scheduledTask -> runnable.run(), null, delay);
        } else {
            Sched.entityLater((Plugin)this, (Entity)player, runnable, delay);
        }
    }

    public boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static Leaderboards getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public HeadDatabaseManager getHeadDatabaseManager() {
        return this.headDatabaseManager;
    }

    public SearchManager getSearchManager() {
        return this.searchManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public LeaderboardGUI getLeaderboardGUI() {
        return this.leaderboardGUI;
    }

    public GUIListener getGUIListener() {
        return this.guiListener;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }

    public GUIProvider getGUIProvider() {
        return this.guiProvider;
    }

    public StatListener getStatListener() {
        return this.statListener;
    }
}

