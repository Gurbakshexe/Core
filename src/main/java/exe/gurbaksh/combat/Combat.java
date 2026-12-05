package exe.gurbaksh.combat;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.Sched;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import exe.gurbaksh.combat.PlaceholderManager;
import exe.gurbaksh.combat.SoundManager;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public final class Combat
extends FeatureModule
implements Listener,
TabCompleter {
    private static Combat instance;
    private FileConfiguration langConfig;
    private File langFile;
    private Map<UUID, CombatData> combatPlayers = new HashMap<UUID, CombatData>();
    private Map<UUID, Object> combatTasks = new HashMap<UUID, Object>();
    private SoundManager soundManager;
    private Boolean worldGuardEnabled = null;
    private List<String> blockedRegions;
    private List<String> blacklistRegions;
    private List<String> combatRegions;
    private List<String> blockedItems;
    private Map<UUID, List<Block>> glassBlocks = new HashMap<UUID, List<Block>>();
    private Map<UUID, Sched.Handle> glassCleanupTasks = new HashMap<UUID, Sched.Handle>();

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.createLangFile();
        this.loadLangFile();
        this.soundManager = new SoundManager(this);
        this.loadBlockedConfig();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        Objects.requireNonNull(this.getCommand("combat")).setExecutor((CommandExecutor)this);
        Objects.requireNonNull(this.getCommand("combat")).setTabCompleter((TabCompleter)this);
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            new PlaceholderManager(this).register();
        }
    }

    public CombatData getCombatData(UUID uuid) {
        return this.combatPlayers.get(uuid);
    }

    private void createLangFile() {
        this.langFile = new File(this.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.saveResource("lang.yml", false);
        }
    }

    private void loadLangFile() {
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("combat.reload")) {
                sender.sendMessage(this.getMessage("messages.no-permission"));
                if (sender instanceof Player) {
                    this.soundManager.playCommandBlockedSound((Player)sender);
                }
                return true;
            }
            this.reloadConfig();
            this.loadBlockedConfig();
            this.loadLangFile();
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(this.getMessage("messages.reload-success"));
            if (sender instanceof Player) {
                this.soundManager.playReloadSound((Player)sender);
            }
            return true;
        }
        if (sender.hasPermission("combat.reload")) {
            // empty if block
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("combat.reload")) {
            return new ArrayList<String>();
        }
        if (args.length == 1) {
            ArrayList<String> completions = new ArrayList<String>();
            if ("reload".startsWith(args[0].toLowerCase())) {
                completions.add("reload");
            }
            return completions;
        }
        return new ArrayList<String>();
    }

    @Override
    public void onDisable() {
        for (UUID uuid : this.glassBlocks.keySet()) {
            this.removeGlassBlocks(uuid);
        }
        this.glassBlocks.clear();
        this.glassCleanupTasks.clear();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!this.combatPlayers.containsKey(player.getUniqueId())) continue;
            player.setHealth(0.0);
        }
        this.combatPlayers.clear();
        this.combatTasks.clear();
    }

    private void loadBlockedConfig() {
        this.blockedRegions = this.getConfig().getStringList("block-world-guard");
        this.blacklistRegions = this.getConfig().getStringList("blacklist-world-guard");
        this.combatRegions = this.getConfig().getStringList("combat-world-guard");
        this.blockedItems = this.getConfig().getStringList("blocked-items");
        if (this.blockedItems != null) {
            for (int i = 0; i < this.blockedItems.size(); ++i) {
                this.blockedItems.set(i, this.blockedItems.get(i).toUpperCase());
            }
        }
    }

    public String getMessage(String path) {
        String msg;
        if (this.langConfig == null) {
            this.loadLangFile();
        }
        if ((msg = this.langConfig.getString(path)) == null) {
            return "Message not found: " + path;
        }
        return ColorUtils.color(msg);
    }

    public List<String> getBlockedCommands() {
        return this.getConfig().getStringList("block-commands");
    }

    public int getCombatTime() {
        return this.getConfig().getInt("combat-time", 20);
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public List<String> getBlockedItems() {
        return this.blockedItems;
    }

    private void checkWorldGuard() {
        if (this.worldGuardEnabled != null) {
            return;
        }
        try {
            this.worldGuardEnabled = CoreBridge.getPlugin(Bukkit.getPluginManager(), "WorldGuard") != null;
        }
        catch (Throwable t) {
            this.worldGuardEnabled = false;
        }
    }

    private boolean isInBlockedRegion(Location location) {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        if (!this.worldGuardEnabled.booleanValue()) {
            return false;
        }
        try {
            World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
            BlockVector3 blockVector = BukkitAdapter.asBlockVector((Location)location);
            com.sk89q.worldedit.util.Location weLocation = new com.sk89q.worldedit.util.Location((Extent)world, (double)blockVector.getX(), (double)blockVector.getY(), (double)blockVector.getZ());
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(weLocation);
            for (ProtectedRegion region : regions) {
                if (!this.blockedRegions.contains(region.getId())) continue;
                return true;
            }
        }
        catch (Throwable regionError) {
            CoreLog.debug("Combat", regionError);
        }
        return false;
    }

    private boolean isInBlacklistRegion(Location location) {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        if (!this.worldGuardEnabled.booleanValue()) {
            return false;
        }
        try {
            World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
            BlockVector3 blockVector = BukkitAdapter.asBlockVector((Location)location);
            com.sk89q.worldedit.util.Location weLocation = new com.sk89q.worldedit.util.Location((Extent)world, (double)blockVector.getX(), (double)blockVector.getY(), (double)blockVector.getZ());
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(weLocation);
            if (this.combatRegions != null && !this.combatRegions.isEmpty()) {
                boolean inCombatRegion = false;
                for (ProtectedRegion region : regions) {
                    String regionId = region.getId();
                    if (!this.combatRegions.contains(regionId)) continue;
                    inCombatRegion = true;
                }
                return !inCombatRegion;
            }
            if (this.blacklistRegions == null || this.blacklistRegions.isEmpty()) {
                return false;
            }
            for (ProtectedRegion region : regions) {
                String regionId = region.getId();
                if (!this.blacklistRegions.contains(regionId)) continue;
                return true;
            }
        }
        catch (Throwable regionError) {
            CoreLog.debug("Combat", regionError);
        }
        return false;
    }

    private boolean isLocationInBlockedRegion(Location location) {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        if (!this.worldGuardEnabled.booleanValue()) {
            return false;
        }
        if (this.blockedRegions == null || this.blockedRegions.isEmpty()) {
            return false;
        }
        try {
            World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
            BlockVector3 blockVector = BukkitAdapter.asBlockVector((Location)location);
            com.sk89q.worldedit.util.Location weLocation = new com.sk89q.worldedit.util.Location((Extent)world, (double)blockVector.getX(), (double)blockVector.getY(), (double)blockVector.getZ());
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(weLocation);
            for (ProtectedRegion region : regions) {
                if (!this.blockedRegions.contains(region.getId())) continue;
                return true;
            }
        }
        catch (Throwable regionError) {
            CoreLog.debug("Combat", regionError);
        }
        return false;
    }

    private void showGlassBarrier(Player player, Location location) {
        this.removeGlassBlocks(player.getUniqueId());
        ArrayList<Block> blocks = new ArrayList<Block>();
        float yaw = player.getLocation().getYaw();
        int forwardX = 0;
        int forwardZ = 0;
        float normalizedYaw = (yaw + 45.0f) % 360.0f;
        if (normalizedYaw < 0.0f) {
            normalizedYaw += 360.0f;
        }
        if (normalizedYaw < 90.0f) {
            forwardX = 0;
            forwardZ = 1;
        } else if (normalizedYaw < 180.0f) {
            forwardX = -1;
            forwardZ = 0;
        } else if (normalizedYaw < 270.0f) {
            forwardX = 0;
            forwardZ = -1;
        } else {
            forwardX = 1;
            forwardZ = 0;
        }
        Location playerLoc = player.getLocation();
        int px = playerLoc.getBlockX();
        int py = playerLoc.getBlockY();
        int pz = playerLoc.getBlockZ();
        int distance = 2;
        int centerX = px + forwardX * distance;
        int centerZ = pz + forwardZ * distance;
        int rightX = -forwardZ;
        int rightZ = forwardX;
        for (int y = -1; y <= 1; ++y) {
            for (int x = -1; x <= 1; ++x) {
                int blockX = centerX + rightX * x;
                int blockZ = centerZ + rightZ * x;
                int blockY = py + y;
                Block block = player.getWorld().getBlockAt(blockX, blockY, blockZ);
                if (block.getType() != Material.AIR) continue;
                block.setType(Material.RED_STAINED_GLASS);
                blocks.add(block);
            }
        }
        this.glassBlocks.put(player.getUniqueId(), blocks);
        Sched.Handle cleanup = Sched.entityLater((Plugin)this, player, () -> this.removeGlassBlocks(player.getUniqueId()), 40L);
        this.glassCleanupTasks.put(player.getUniqueId(), cleanup);
    }

    private void removeGlassBlocks(UUID uuid) {
        Sched.Handle task;
        List<Block> blocks = this.glassBlocks.remove(uuid);
        if (blocks != null) {
            for (Block block : blocks) {
                if (block.getType() != Material.RED_STAINED_GLASS) continue;
                block.setType(Material.AIR);
            }
        }
        if ((task = this.glassCleanupTasks.remove(uuid)) != null) {
            task.cancel();
        }
    }

    private boolean hasBypass(Player player) {
        return player.hasPermission("combat.bypass");
    }

    private boolean isItemBlocked(Material material) {
        if (this.blockedItems == null || this.blockedItems.isEmpty()) {
            return false;
        }
        return this.blockedItems.contains(material.name());
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void onDamage(EntityDamageByEntityEvent event) {
        Projectile projectile;
        String damagerName = event.getDamager().getClass().getSimpleName();
        String entityName = event.getEntity().getClass().getSimpleName();
        String cause = event.getCause().toString();
        if (event.getDamager() instanceof EnderPearl) {
            return;
        }
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            return;
        }
        if (event.isCancelled()) {
            return;
        }
        Player damager = null;
        Player damaged = null;
        if (event.getDamager() instanceof Player) {
            damager = (Player)event.getDamager();
        } else if (event.getDamager() instanceof Projectile && (projectile = (Projectile)event.getDamager()).getShooter() instanceof Player) {
            damager = (Player)projectile.getShooter();
        }
        if (event.getEntity() instanceof Player) {
            damaged = (Player)event.getEntity();
        }
        if (damager != null && damaged != null) {
            if (damaged.getUniqueId().equals(damager.getUniqueId())) {
                return;
            }
            if (this.isInBlacklistRegion(damaged.getLocation()) || this.isInBlacklistRegion(damager.getLocation())) {
                return;
            }
            if (!this.hasBypass(damaged)) {
                this.enterCombat(damaged);
            }
            if (!this.hasBypass(damager)) {
                this.enterCombat(damager);
            }
        }
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player p = event.getPlayer();
        if (this.hasBypass(p)) {
            return;
        }
        if (this.combatPlayers.containsKey(p.getUniqueId())) {
            String cmd = event.getMessage().toLowerCase();
            for (String blocked : this.getBlockedCommands()) {
                if (!cmd.startsWith("/" + blocked.toLowerCase())) continue;
                event.setCancelled(true);
                p.sendActionBar(ColorUtils.color(this.getMessage("actionbar.command-blocked")));
                this.soundManager.playCommandBlockedSound(p);
                return;
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!this.combatPlayers.containsKey(player.getUniqueId())) {
            return;
        }
        if (this.hasBypass(player)) {
            return;
        }
        if (event.getItem() != null && this.isItemBlocked(event.getItem().getType())) {
            event.setCancelled(true);
            player.sendActionBar(ColorUtils.color(this.getMessage("actionbar.item-blocked")));
            this.soundManager.playCommandBlockedSound(player);
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof EnderPearl)) {
            return;
        }
        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Player)) {
            return;
        }
        Player player = (Player)projectile.getShooter();
        if (!this.combatPlayers.containsKey(player.getUniqueId())) {
            return;
        }
        if (this.hasBypass(player)) {
            return;
        }
        Vector direction = player.getLocation().getDirection().normalize();
        double speed = 1.5;
        Vector velocity = direction.multiply(speed);
        Location startLoc = player.getLocation().clone();
        for (double t = 0.2; t <= 3.0; t += 0.3) {
            Location checkLoc = startLoc.clone().add(velocity.clone().multiply(t));
            if (!this.isLocationInBlockedRegion(checkLoc)) continue;
            event.setCancelled(true);
            player.sendActionBar(ColorUtils.color(this.getMessage("actionbar.enderpearl-blocked")));
            this.soundManager.playCommandBlockedSound(player);
            return;
        }
    }

    /*
     * WARNING - void declaration
     */
    @EventHandler(priority=EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent playerMoveEvent) {
        PlayerMoveEvent event = playerMoveEvent;
        Player player = playerMoveEvent.getPlayer();
        if (!this.combatPlayers.containsKey(player.getUniqueId())) {
            return;
        }
        if (playerMoveEvent.getTo() == null || playerMoveEvent.getFrom().getBlockX() == playerMoveEvent.getTo().getBlockX() && playerMoveEvent.getFrom().getBlockY() == playerMoveEvent.getTo().getBlockY() && playerMoveEvent.getFrom().getBlockZ() == playerMoveEvent.getTo().getBlockZ()) {
            return;
        }
        Player player2 = event.getPlayer();
        if (!this.combatPlayers.containsKey(player2.getUniqueId())) {
            return;
        }
        if (this.blockedRegions == null || this.blockedRegions.isEmpty()) {
            return;
        }
        if (this.hasBypass(player2)) {
            return;
        }
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        if (this.isInBlockedRegion(to)) {
            event.setCancelled(true);
            this.showGlassBarrier(player2, to);
        }
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        this.removeGlassBlocks(p.getUniqueId());
        if (this.hasBypass(p)) {
            return;
        }
        if (this.combatPlayers.containsKey(p.getUniqueId())) {
            p.setHealth(0.0);
            this.leaveCombat(p);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        UUID victimUuid = victim.getUniqueId();
        if (this.combatPlayers.containsKey(victimUuid)) {
            this.leaveCombat(victim);
        }
        this.removeGlassBlocks(victimUuid);
        Player killer = victim.getKiller();
        if (killer != null) {
            UUID killerUuid = killer.getUniqueId();
            if (this.combatPlayers.containsKey(killerUuid)) {
                this.leaveCombat(killer);
            }
            this.removeGlassBlocks(killerUuid);
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.combatPlayers.containsKey(uuid)) {
            this.leaveCombat(player);
        }
        this.removeGlassBlocks(uuid);
    }

    private void enterCombat(Player player) {
        UUID uuid = player.getUniqueId();
        int combatTime = this.getCombatTime();
        Object oldTask = this.combatTasks.remove(uuid);
        if (oldTask != null && oldTask instanceof ScheduledTask) {
            ((ScheduledTask)oldTask).cancel();
        }
        CombatData data = new CombatData(combatTime);
        this.combatPlayers.put(uuid, data);
        ScheduledTask task = player.getScheduler().runAtFixedRate((Plugin)this, scheduledTask -> {
            int remaining;
            data.remaining = remaining = data.remaining - 1;
            if (remaining <= 0) {
                this.leaveCombat(player);
                scheduledTask.cancel();
            } else {
                String bar = this.getMessage("actionbar.combat").replace("%time%", String.valueOf(remaining));
                player.sendActionBar(ColorUtils.color(bar));
            }
        }, null, 1L, 20L);
        this.combatTasks.put(uuid, task);
    }

    private void leaveCombat(Player player) {
        UUID uuid = player.getUniqueId();
        this.combatPlayers.remove(uuid);
        Object task = this.combatTasks.remove(uuid);
        if (task != null && task instanceof ScheduledTask) {
            ((ScheduledTask)task).cancel();
        }
        player.sendActionBar(ColorUtils.color(this.getMessage("actionbar.combat-end")));
    }

    public static class CombatData {
        int remaining;

        CombatData(int remaining) {
            this.remaining = remaining;
        }

        public int getRemaining() {
            return this.remaining;
        }
    }
}

