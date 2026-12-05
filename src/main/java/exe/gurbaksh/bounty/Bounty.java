package exe.gurbaksh.bounty;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.bounty.commands.BountyCommand;
import exe.gurbaksh.bounty.listeners.KillListener;
import exe.gurbaksh.bounty.manager.BountyManager;
import exe.gurbaksh.bounty.manager.ConfigManager;
import exe.gurbaksh.bounty.manager.HeadCacheManager;
import exe.gurbaksh.bounty.manager.SignManager;
import exe.gurbaksh.bounty.manager.SoundManager;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class Bounty
extends FeatureModule {
    private static Bounty instance;
    private Economy economy;
    private BountyManager bountyManager;
    private ConfigManager configManager;
    private SoundManager soundManager;
    private SignManager signManager;
    private HeadCacheManager headCacheManager;
    private Connection databaseConnection;
    private Connection headDatabaseConnection;

    @Override
    public void onEnable() {
        instance = this;
        if (!this.setupEconomy()) {
            CoreBridge.disablePlugin(this.getServer().getPluginManager(), this);
            return;
        }
        this.saveDefaultConfig();
        this.configManager = new ConfigManager(this);
        this.soundManager = new SoundManager(this);
        this.signManager = new SignManager(this);
        this.setupDatabase();
        this.setupHeadDatabase();
        this.bountyManager = new BountyManager(this);
        this.headCacheManager = new HeadCacheManager(this);
        BountyCommand bountyCommand = new BountyCommand(this);
        bountyCommand.setSignManager(this.signManager);
        this.getCommand("bounty").setExecutor((CommandExecutor)bountyCommand);
        this.getServer().getPluginManager().registerEvents((Listener)new KillListener(this), (Plugin)this);
    }

    @Override
    public void onDisable() {
        if (this.databaseConnection != null) {
            try {
                this.databaseConnection.close();
            }
            catch (SQLException e) {
                CoreLog.error("Bounty", e);
            }
        }
        if (this.headDatabaseConnection != null) {
            try {
                this.headDatabaseConnection.close();
            }
            catch (SQLException e) {
                CoreLog.error("Bounty", e);
            }
        }
    }

    private boolean setupEconomy() {
        if (CoreBridge.getPlugin(this.getServer().getPluginManager(), "Vault") == null) {
            return false;
        }
        RegisteredServiceProvider rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = (Economy)rsp.getProvider();
        return this.economy != null;
    }

    private void setupDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            this.databaseConnection = DriverManager.getConnection("jdbc:sqlite:" + String.valueOf(this.getDataFolder()) + "/Data/bounties.db");
            try (Statement stmt = this.databaseConnection.createStatement();){
                stmt.execute("    CREATE TABLE IF NOT EXISTS bounties (\n        id INTEGER PRIMARY KEY AUTOINCREMENT,\n        target_uuid VARCHAR(36) NOT NULL,\n        target_name VARCHAR(16) NOT NULL,\n        amount DOUBLE NOT NULL,\n        added_by VARCHAR(36),\n        timestamp BIGINT NOT NULL,\n        claimed BOOLEAN DEFAULT 0\n    )\n");
            }
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("Bounty", e);
        }
    }

    private void setupHeadDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            this.headDatabaseConnection = DriverManager.getConnection("jdbc:sqlite:" + String.valueOf(this.getDataFolder()) + "/Data/heads.db");
            try (Statement stmt = this.headDatabaseConnection.createStatement();){
                stmt.execute("    CREATE TABLE IF NOT EXISTS player_heads (\n        uuid VARCHAR(36) PRIMARY KEY,\n        name VARCHAR(16) NOT NULL,\n        head_base64 TEXT,\n        last_updated BIGINT NOT NULL\n    )\n");
            }
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("Bounty", e);
        }
    }

    public static Bounty getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public BountyManager getBountyManager() {
        return this.bountyManager;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }

    public HeadCacheManager getHeadCacheManager() {
        return this.headCacheManager;
    }

    public Connection getDatabaseConnection() {
        return this.databaseConnection;
    }

    public Connection getHeadDatabaseConnection() {
        return this.headDatabaseConnection;
    }
}

