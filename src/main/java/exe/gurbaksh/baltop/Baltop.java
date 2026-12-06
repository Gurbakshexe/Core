package exe.gurbaksh.baltop;

import exe.gurbaksh.baltop.commands.BaltopCommand;
import exe.gurbaksh.baltop.gui.BaltopGUI;
import exe.gurbaksh.baltop.listeners.GUIListener;
import exe.gurbaksh.baltop.managers.ConfigManager;
import exe.gurbaksh.baltop.managers.EconomyManager;
import exe.gurbaksh.baltop.managers.HeadDatabaseManager;
import exe.gurbaksh.baltop.managers.LangManager;
import exe.gurbaksh.baltop.managers.SearchManager;
import exe.gurbaksh.baltop.managers.SignManager;
import exe.gurbaksh.baltop.managers.SoundManager;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.Entity;
import exe.gurbaksh.core.Sched;

public final class Baltop
extends FeatureModule {
    private static Baltop instance;
    private ConfigManager configManager;
    private LangManager langManager;
    private EconomyManager economyManager;
    private HeadDatabaseManager headDatabaseManager;
    private SearchManager searchManager;
    private SoundManager soundManager;
    private BaltopGUI baltopGUI;
    private GUIListener guiListener;
    private SignManager signManager;

    @Override
    public void onEnable() {
        File langFile;
        instance = this;
        this.saveDefaultConfig();
        File guiFile = new File(this.getDataFolder(), "gui/main-gui.yml");
        if (!guiFile.exists()) {
            this.saveResource("gui/main-gui.yml", false);
        }
        if (!(langFile = new File(this.getDataFolder(), "lang.yml")).exists()) {
            this.saveResource("lang.yml", false);
        }
        this.configManager = new ConfigManager(this);
        this.langManager = new LangManager(this);
        this.soundManager = new SoundManager(this);
        this.langManager.loadMessages();
        this.economyManager = new EconomyManager(this);
        if (!this.economyManager.setupEconomy()) {
            // empty if block
        }
        this.headDatabaseManager = new HeadDatabaseManager(this);
        this.headDatabaseManager.initializeDatabase();
        this.searchManager = new SearchManager(this);
        this.signManager = new SignManager(this);
        this.baltopGUI = new BaltopGUI(this);
        BaltopCommand baltopCommand = new BaltopCommand(this);
        if (this.getCommand("baltop") != null) {
            this.getCommand("baltop").setExecutor((CommandExecutor)baltopCommand);
            this.getCommand("baltop").setTabCompleter((TabCompleter)baltopCommand);
        }
        this.guiListener = new GUIListener(this);
        this.getServer().getPluginManager().registerEvents((Listener)this.guiListener, (Plugin)this);
    }

    @Override
    public void onDisable() {
        if (this.headDatabaseManager != null) {
            this.headDatabaseManager.closeDatabase();
        }
        if (this.searchManager != null) {
            this.searchManager.clearAll();
        }
        if (this.signManager != null) {
            // empty if block
        }
    }

    public void reload() {
        this.configManager.reloadConfigs();
        this.langManager.reloadMessages();
        this.economyManager.clearCache();
    }

    public void refreshBaltop(Player player, int page) {
        this.getEconomyManager().clearRefreshCache();
        this.getEconomyManager().refreshTopPlayers(this.getConfigManager().getRefreshLimit());
        this.runTask(player, () -> this.getBaltopGUI().openWithRefresh(player, page));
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

    public boolean isSignGUIAvailable() {
        try {
            Class.forName("de.rapha149.signgui.SignGUI");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static Baltop getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public EconomyManager getEconomyManager() {
        return this.economyManager;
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

    public BaltopGUI getBaltopGUI() {
        return this.baltopGUI;
    }

    public GUIListener getGUIListener() {
        return this.guiListener;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }
}

