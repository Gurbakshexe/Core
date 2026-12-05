package exe.gurbaksh.shards;

import exe.gurbaksh.core.utils.CoreLog;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shards.Command.ShardsCommand;
import exe.gurbaksh.shards.GUI.Main;
import exe.gurbaksh.shards.GUI.PayGUI;
import exe.gurbaksh.shards.GUI.UpgradeGUI;
import exe.gurbaksh.shards.Manager.DatabaseManager;
import exe.gurbaksh.shards.Manager.LangManager;
import exe.gurbaksh.shards.Manager.ShardBoosterManager;
import exe.gurbaksh.shards.Manager.ShardManager;
import exe.gurbaksh.shards.Manager.SoundManager;
import exe.gurbaksh.shards.RegionCheckTask;
import exe.gurbaksh.shards.Utlis.papi1;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public class ShardsPlugin
extends FeatureModule
implements Listener {
    private DatabaseManager databaseManager;
    private UpgradeGUI upgradeGUI;
    private LangManager langManager;
    private ShardManager shardManager;
    private Main viewManager;
    private PayGUI payGUI;
    private SoundManager soundManager;
    private ShardBoosterManager shardBoosterManager;
    private FileConfiguration config;
    private papi1 papiExpansion;
    private List<String> enabledWorlds;
    private List<String> enabledRegions;
    private Economy economy;
    private boolean isFolia = false;
    private boolean worldGuardEnabled = false;
    private RegionContainer regionContainer;
    private final Map<UUID, Boolean> lastRegionStatus = new ConcurrentHashMap<UUID, Boolean>();

    @Override
    public void onEnable() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.runTaskLater(this::initializeAfterPluginsLoaded, 1L);
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    public void runAsync(Runnable task) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().execute((Plugin)this, task);
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runSync(Runnable task) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().execute((Plugin)this, task);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTaskLater(Runnable task, long delayTicks) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runTaskTimer(Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delayTicks, periodTicks);
        } else {
            Bukkit.getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void runForEntity(Entity entity, Runnable task) {
        if (this.isFolia) {
            entity.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            this.runSync(task);
        }
    }

    public void runForEntityLater(Entity entity, Runnable task, long delayTicks) {
        if (this.isFolia) {
            entity.getScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), null, delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runForEntityTimer(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            entity.getScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), null, delayTicks, periodTicks);
        } else {
            Bukkit.getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void runAtLocation(Location location, Runnable task) {
        if (this.isFolia) {
            Bukkit.getRegionScheduler().execute((Plugin)this, location, task);
        } else {
            this.runSync(task);
        }
    }

    public void runAtLocationLater(Location location, Runnable task, long delayTicks) {
        if (this.isFolia) {
            Bukkit.getRegionScheduler().runDelayed((Plugin)this, location, scheduledTask -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    private void initializeAfterPluginsLoaded() {
        try {
            this.saveDefaultConfig();
            this.config = this.getConfig();
            this.enabledWorlds = this.config.getStringList("enabled-worlds");
            this.enabledRegions = this.config.getStringList("enabled-regions");
            this.setupWorldGuard();
            this.setupEconomy();
            this.langManager = new LangManager(this);
            this.databaseManager = new DatabaseManager(this);
            this.runAsync(() -> {
                this.databaseManager.initializeDatabase();
                this.runTaskLater(() -> this.databaseManager.cleanupOldBackups(7), 100L);
            });
            this.shardManager = new ShardManager(this);
            this.soundManager = new SoundManager(this);
            this.shardBoosterManager = new ShardBoosterManager(this);
            this.runAsync(() -> this.shardBoosterManager.loadAllBoosters());
            this.runSync(this::registerCommands);
            this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
            if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
                this.papiExpansion = new papi1(this);
                if (this.papiExpansion.register()) {
                    // empty if block
                }
            }
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.runForEntity((Entity)player, () -> {
                    if (this.shardManager != null) {
                        this.shardManager.resetCooldownOnQuit(player);
                    }
                    this.checkRegionChange(player);
                });
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardsPlugin", e);
            CoreBridge.disablePlugin(Bukkit.getPluginManager(), this);
        }
    }

    private void registerCommands() {
        try {
            List<String> aliases;
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap)commandMapField.get(Bukkit.getServer());
            try {
                Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
                knownCommandsField.setAccessible(true);
                Map knownCommands = (Map)knownCommandsField.get(commandMap);
                knownCommands.remove("shards");
                knownCommands.remove("shards:shards");
                aliases = this.getConfig().getStringList("command-aliases");
                for (String alias : aliases) {
                    knownCommands.remove(alias);
                    knownCommands.remove("shards:" + alias);
                }
            }
            catch (Exception knownCommandsField) { CoreLog.warn("ShardsPlugin", knownCommandsField); }
            ShardsCommand executor = new ShardsCommand(this);
            PluginCommand mainCommand = this.createCommand("shards");
            if (mainCommand != null) {
                mainCommand.setExecutor((CommandExecutor)executor);
                mainCommand.setPermission("shards.use");
                mainCommand.setUsage("/shards");
                mainCommand.setLabel("shards");
                mainCommand.setAliases(new ArrayList());
                commandMap.register("", (Command)mainCommand);
            }
            aliases = this.getConfig().getStringList("command-aliases");
            for (String alias : aliases) {
                PluginCommand aliasCommand;
                if (alias.equals("shards") || (aliasCommand = this.createCommand(alias)) == null) continue;
                aliasCommand.setExecutor((CommandExecutor)executor);
                aliasCommand.setPermission("shards.use");
                aliasCommand.setUsage("/" + alias);
                aliasCommand.setLabel(alias);
                aliasCommand.setAliases(new ArrayList());
                commandMap.register("", (Command)aliasCommand);
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardsPlugin", e);
        }
    }

    private PluginCommand createCommand(String name) {
        try {
            Constructor constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            return (PluginCommand)constructor.newInstance(name, this);
        }
        catch (Exception e) {
            return null;
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private void setupWorldGuard() {
        Plugin wgPlugin = CoreBridge.getPlugin(this.getServer().getPluginManager(), "WorldGuard");
        if (wgPlugin == null || !wgPlugin.isEnabled()) return;
        try {
            this.regionContainer = WorldGuard.getInstance().getPlatform().getRegionContainer();
            this.worldGuardEnabled = true;
            if (!this.enabledRegions.isEmpty()) return;
        }
        catch (Exception e) {
            this.worldGuardEnabled = false;
        }
    }

    public boolean isInAllowedRegion(Player player) {
        if (!this.worldGuardEnabled || this.enabledRegions.isEmpty()) {
            return true;
        }
        try {
            Location loc = player.getLocation();
            RegionQuery query = this.regionContainer.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(BukkitAdapter.adapt((Location)loc));
            if (regions.size() == 0) {
                return false;
            }
            for (ProtectedRegion region : regions) {
                if (!this.enabledRegions.contains(region.getId())) continue;
                return true;
            }
            return false;
        }
        catch (Exception e) {
            return true;
        }
    }

    public List<String> getPlayerRegions(Player player) {
        ArrayList<String> playerRegions = new ArrayList<String>();
        if (!this.worldGuardEnabled) {
            return playerRegions;
        }
        try {
            Location loc = player.getLocation();
            RegionQuery query = this.regionContainer.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(BukkitAdapter.adapt((Location)loc));
            for (ProtectedRegion region : regions) {
                playerRegions.add(region.getId());
            }
        }
        catch (Exception exception) { CoreLog.warn("ShardsPlugin", exception); }
        return playerRegions;
    }

    public boolean canEarnShardsAtLocation(Player player) {
        if (!this.enabledRegions.isEmpty()) {
            if (this.worldGuardEnabled) {
                return this.isInAllowedRegion(player);
            }
            return false;
        }
        return this.canEarnShardsInWorld(player.getWorld().getName());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.runForEntity((Entity)player, () -> {
            if (this.shardManager != null) {
                this.shardManager.resetCooldownOnQuit(player);
            }
            if (this.shardBoosterManager != null) {
                this.shardBoosterManager.loadBoosterData(player);
            }
            this.checkRegionChange(player);
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        this.lastRegionStatus.remove(playerId);
        if (this.shardManager != null) {
            this.shardManager.resetCooldownOnQuit(player);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent playerMoveEvent) {
        Player player = playerMoveEvent.getPlayer();
        Location location = playerMoveEvent.getFrom();
        Location location2 = playerMoveEvent.getTo();
        if (location2 != null && (location.getBlockX() != location2.getBlockX() || location.getBlockY() != location2.getBlockY() || location.getBlockZ() != location2.getBlockZ())) {
            this.runForEntityLater((Entity)player, new RegionCheckTask(this, player), 1L);
        }
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent playerTeleportEvent) {
        Player player = playerTeleportEvent.getPlayer();
        this.runForEntityLater((Entity)player, new RegionCheckTask(this, player), 1L);
    }

    public void checkRegionChange(Player player) {
        if (this.shardManager == null) {
            return;
        }
        boolean canEarn = this.canEarnShardsAtLocation(player);
        UUID playerId = player.getUniqueId();
        Boolean lastStatus = this.lastRegionStatus.get(playerId);
        if (lastStatus == null || lastStatus != canEarn) {
            this.lastRegionStatus.put(playerId, canEarn);
            if (canEarn) {
                this.shardManager.onPlayerEnterArea(player);
            } else {
                this.shardManager.onPlayerLeaveArea(player);
            }
        }
    }

    @Override
    public void onDisable() {
        try {
            if (this.databaseManager != null) {
                this.runAsync(() -> {
                    this.databaseManager.createBackup("shutdown");
                    this.databaseManager.closeConnection();
                });
            }
            if (this.papiExpansion != null) {
                this.papiExpansion.unregister();
            }
        }
        catch (Exception exception) { CoreLog.warn("ShardsPlugin", exception); }
    }

    public boolean createBackup() {
        return this.databaseManager.createManualBackup();
    }

    public List<String> getBackupList() {
        return this.databaseManager.getBackupList();
    }

    public boolean restoreBackup(String backupName) {
        return this.databaseManager.restoreBackup(backupName);
    }

    private void setupEconomy() {
        if (CoreBridge.getPlugin(this.getServer().getPluginManager(), "Vault") == null) {
            this.getLogger().warning("Vault not found - Economy features disabled!");
            return;
        }
        RegisteredServiceProvider rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return;
        }
        this.economy = (Economy)rsp.getProvider();
        if (this.economy != null) {
            // empty if block
        }
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public boolean canEarnShardsInWorld(String worldName) {
        return this.enabledWorlds.contains(worldName);
    }

    public boolean teleportToWorld(Player player, String worldName) {
        World world = Bukkit.getWorld((String)worldName);
        if (world != null) {
            if (exe.gurbaksh.core.Sched.isFolia()) {
                player.teleportAsync(world.getSpawnLocation());
            } else {
                player.teleport(world.getSpawnLocation());
            }
            return true;
        }
        return false;
    }

    public List<String> getAvailableWorlds() {
        ArrayList<String> worlds = new ArrayList<String>();
        for (World world : Bukkit.getWorlds()) {
            worlds.add(world.getName());
        }
        return worlds;
    }

    public boolean isWorldExists(String worldName) {
        return Bukkit.getWorld((String)worldName) != null;
    }

    public boolean takeShards(UUID playerUUID, int amount) {
        try {
            int currentGems = this.getDatabaseManager().getShards(playerUUID);
            if (currentGems >= amount) {
                this.getDatabaseManager().removeGems(playerUUID, amount);
                return true;
            }
            return false;
        }
        catch (Exception e) {
            return false;
        }
    }

    public int getShards(UUID playerUUID) {
        try {
            return this.getDatabaseManager().getShards(playerUUID);
        }
        catch (Exception e) {
            return 0;
        }
    }

    public boolean addShards(UUID playerUUID, int amount) {
        try {
            this.getDatabaseManager().addShards(playerUUID, amount);
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    public int getVIPShardsPerMinute() {
        return this.config.getInt("vip-perm.shards-per-minute", 1);
    }

    public boolean isVIPEnabled() {
        return this.config.getBoolean("vip-perm.enabled", true);
    }

    public DatabaseManager getDatabaseManager() {
        return this.databaseManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public ShardManager getShardManager() {
        return this.shardManager;
    }

    public Main getViewManager() {
        return this.viewManager;
    }

    public PayGUI getPayGUI() {
        return this.payGUI;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public UpgradeGUI getUpgradeGUI() {
        return this.upgradeGUI;
    }

    public ShardBoosterManager getShardBoosterManager() {
        return this.shardBoosterManager;
    }

    public FileConfiguration getPluginConfig() {
        return this.config;
    }

    public List<String> getEnabledWorlds() {
        return this.enabledWorlds;
    }

    public List<String> getEnabledRegions() {
        return this.enabledRegions;
    }

    public boolean isWorldGuardEnabled() {
        return this.worldGuardEnabled;
    }

    public void reloadPluginConfig() {
        this.reloadConfig();
        this.config = this.getConfig();
        this.enabledWorlds = this.config.getStringList("enabled-worlds");
        this.enabledRegions = this.config.getStringList("enabled-regions");
        if (this.shardBoosterManager != null) {
            this.runAsync(() -> this.shardBoosterManager.reloadBoosterConfig());
        }
    }

    public static ShardsPlugin getInstance() {
        return ShardsPlugin.getPlugin(ShardsPlugin.class);
    }

    private /* synthetic */ void lambda$onPlayerTeleport$0(Player player) {
        this.checkRegionChange(player);
    }

    private /* synthetic */ void lambda$onPlayerMove$0(Player player) {
        this.checkRegionChange(player);
    }

    public boolean isCachedEarningArea(Player player) {
        Boolean bl = this.lastRegionStatus.get(player.getUniqueId());
        if (bl != null) {
            return bl;
        }
        return this.canEarnShardsAtLocation(player);
    }
}

