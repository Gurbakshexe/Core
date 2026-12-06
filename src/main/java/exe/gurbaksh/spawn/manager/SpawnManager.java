package exe.gurbaksh.spawn.manager;

import exe.gurbaksh.spawn.manager.DataManager;
import exe.gurbaksh.spawn.manager.LangManager;
import exe.gurbaksh.spawn.manager.SoundManager;
import exe.gurbaksh.spawn.Spawn;
import exe.gurbaksh.spawn.SpawnData;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

public class SpawnManager
implements Listener {
    private final Spawn plugin;
    private final DataManager dataManager;
    private final LangManager langManager;
    private final SoundManager soundManager;
    private final Map<UUID, Long> teleportDelays = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, String> playerSpawns = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, Location> teleportLocations = new ConcurrentHashMap<UUID, Location>();
    private final Map<UUID, String> pendingTeleports = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, Integer> lastChatCountdown = new ConcurrentHashMap<UUID, Integer>();
    private final Map<UUID, Long> lastSoundTime = new ConcurrentHashMap<UUID, Long>();
    private final Set<UUID> deadPlayers = new HashSet<UUID>();
    private final Map<UUID, Integer> respawnCheckTasks = new ConcurrentHashMap<UUID, Integer>();

    public SpawnManager(Spawn plugin) {
        this.plugin = plugin;
        this.dataManager = new DataManager(plugin);
        this.langManager = new LangManager(plugin);
        this.soundManager = new SoundManager(plugin);
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public void saveSpawn(String name, Location loc, int maxPlayers) {
        this.dataManager.saveSpawn(name, loc, maxPlayers);
    }

    public void saveSpawn(String name, Location loc, int maxPlayers, String permission) {
        this.dataManager.saveSpawn(name, loc, maxPlayers, permission);
    }

    public void removeSpawn(String name) {
        Iterator<Map.Entry<UUID, String>> iterator = this.playerSpawns.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, String> entry = iterator.next();
            if (!entry.getValue().equals(name)) continue;
            iterator.remove();
        }
        this.dataManager.removeSpawn(name);
    }

    public Location getSpawnLocation(String name) {
        SpawnData spawnData = this.dataManager.getSpawn(name);
        return spawnData != null ? spawnData.getLocation() : null;
    }

    public SpawnData getSpawnData(String name) {
        return this.dataManager.getSpawn(name);
    }

    public Map<String, SpawnData> getAllSpawns() {
        return this.dataManager.getAllSpawns();
    }

    public boolean spawnExists(String name) {
        return this.dataManager.spawnExists(name);
    }

    public void reloadSpawns() {
        this.dataManager.reload();
        this.langManager.reload();
    }

    public boolean canPlayerUseSpawn(Player player, SpawnData spawnData) {
        return spawnData.canTeleport(player);
    }

    public void teleportToSpawnNoDelay(Player player, String spawnName) {
        SpawnData spawnData = this.getSpawnData(spawnName);
        if (spawnData == null) {
            return;
        }
        if (!this.canPlayerUseSpawn(player, spawnData)) {
            this.langManager.sendMessage(player, "no-permission-spawn");
            this.langManager.sendActionBar(player, "no-permission-spawn");
            this.soundManager.playNoPermission(player);
            return;
        }
        if (spawnData.isFull()) {
            this.langManager.sendMessage(player, "spawn-full");
            this.soundManager.playNoPermission(player);
            return;
        }
        Location loc = spawnData.getLocation();
        this.performTeleport(player, spawnName, loc);
    }

    public void teleportToSpawn(Player player, String spawnName) {
        if (this.hasTeleportDelay(player)) {
            this.langManager.sendMessage(player, "already-teleporting");
            this.langManager.sendActionBar(player, "already-teleporting");
            this.soundManager.playTeleportCancel(player);
            return;
        }
        SpawnData spawnData = this.getSpawnData(spawnName);
        if (spawnData == null) {
            return;
        }
        if (!this.canPlayerUseSpawn(player, spawnData)) {
            this.langManager.sendMessage(player, "no-permission-spawn");
            this.langManager.sendActionBar(player, "no-permission-spawn");
            this.soundManager.playNoPermission(player);
            return;
        }
        if (spawnData.isFull()) {
            this.langManager.sendMessage(player, "spawn-full");
            this.langManager.sendActionBar(player, "spawn-full");
            this.soundManager.playNoPermission(player);
            return;
        }
        Location loc = spawnData.getLocation();
        if (player.hasPermission("spawn.bypass")) {
            this.performTeleport(player, spawnName, loc);
            return;
        }
        int delay = this.plugin.getConfig().getInt("spawn-delay", 3);
        if (delay <= 0) {
            this.performTeleport(player, spawnName, loc);
            return;
        }
        UUID uuid = player.getUniqueId();
        long targetTime = System.currentTimeMillis() + (long)delay * 1000L;
        this.teleportDelays.put(uuid, targetTime);
        this.teleportLocations.put(uuid, player.getLocation());
        this.pendingTeleports.put(uuid, spawnName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("count", String.valueOf(delay));
        this.langManager.sendActionBar(player, "teleport-started", placeholders);
        this.soundManager.playTeleportCooldown(player);
        this.startCountdownTimer(player, uuid, targetTime, spawnName, loc);
    }

    private void startCountdownTimer(Player player, UUID uuid, long targetTime, String spawnName, Location loc) {
        this.soundManager.playTeleportCooldown(player);
        player.getScheduler().runAtFixedRate((Plugin)this.plugin, task -> {
            if (!player.isOnline() || !this.teleportDelays.containsKey(uuid)) {
                this.teleportLocations.remove(uuid);
                this.pendingTeleports.remove(uuid);
                this.lastChatCountdown.remove(uuid);
                task.cancel();
                return;
            }
            long currentTime = System.currentTimeMillis();
            long remainingSeconds = (targetTime - currentTime + 999L) / 1000L;
            if (remainingSeconds <= 0L) {
                this.performTeleport(player, spawnName, loc);
                this.teleportDelays.remove(uuid);
                this.teleportLocations.remove(uuid);
                this.pendingTeleports.remove(uuid);
                this.lastChatCountdown.remove(uuid);
                player.sendActionBar((Component)Component.text((String)""));
                task.cancel();
                return;
            }
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("count", String.valueOf(remainingSeconds));
            this.langManager.sendActionBar(player, "teleport-started", placeholders);
            Integer lastCountdown = this.lastChatCountdown.get(uuid);
            if (lastCountdown == null) {
                this.lastChatCountdown.put(uuid, (int)remainingSeconds);
            } else if ((long)lastCountdown.intValue() != remainingSeconds) {
                this.soundManager.playTeleportCooldown(player);
                this.lastChatCountdown.put(uuid, (int)remainingSeconds);
            }
        }, () -> {
            this.teleportLocations.remove(uuid);
            this.pendingTeleports.remove(uuid);
            this.lastChatCountdown.remove(uuid);
            this.teleportDelays.remove(uuid);
        }, 1L, 1L);
    }

    private void performTeleport(Player player, String spawnName, Location loc) {
        this.removePlayerFromCurrentSpawn(player);
        SpawnData spawnData = this.getSpawnData(spawnName);
        if (spawnData != null) {
            spawnData.addPlayer();
            this.playerSpawns.put(player.getUniqueId(), spawnName);
        }
        player.teleportAsync(loc);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", spawnName);
        this.langManager.sendMessage(player, "teleport-completed", placeholders);
        this.langManager.sendActionBar(player, "teleport-completed", placeholders);
        player.getScheduler().runDelayed((Plugin)this.plugin, task -> this.soundManager.playTeleportComplete(player), null, 2L);
    }

    private void removePlayerFromCurrentSpawn(Player player) {
        SpawnData spawnData;
        String currentSpawn = this.playerSpawns.remove(player.getUniqueId());
        if (currentSpawn != null && (spawnData = this.getSpawnData(currentSpawn)) != null) {
            spawnData.removePlayer();
        }
    }

    public void removeTeleportDelay(Player player) {
        UUID uuid = player.getUniqueId();
        this.teleportDelays.remove(uuid);
        this.teleportLocations.remove(uuid);
        this.pendingTeleports.remove(uuid);
        this.lastChatCountdown.remove(uuid);
        this.lastSoundTime.remove(uuid);
        player.sendActionBar((Component)Component.text((String)""));
    }

    public boolean hasTeleportDelay(Player player) {
        return this.teleportDelays.containsKey(player.getUniqueId());
    }

    public int getCurrentPlayersInSpawn(String spawnName) {
        SpawnData spawnData = this.getSpawnData(spawnName);
        return spawnData != null ? spawnData.getCurrentPlayers() : 0;
    }

    /*
     * WARNING - void declaration
     */
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent playerMoveEvent) {
        Player player = playerMoveEvent.getPlayer();
        UUID uUID = player.getUniqueId();
        if (this.teleportDelays.containsKey(uUID)) {
            PlayerMoveEvent event = playerMoveEvent;
            if (!this.plugin.getConfig().getBoolean("cancel-on-move", true)) {
                return;
            }
            Player player2 = event.getPlayer();
            UUID uuid = player2.getUniqueId();
            if (this.teleportDelays.containsKey(uuid)) {
                Location from = event.getFrom();
                Location to = event.getTo();
                if (from.getBlockX() != to.getBlockX() || from.getBlockY() != to.getBlockY() || from.getBlockZ() != to.getBlockZ()) {
                    this.teleportDelays.remove(uuid);
                    this.teleportLocations.remove(uuid);
                    this.pendingTeleports.remove(uuid);
                    this.lastChatCountdown.remove(uuid);
                    this.lastSoundTime.remove(uuid);
                    this.langManager.sendMessage(player2, "teleport-cancelled");
                    this.langManager.sendActionBar(player2, "teleport-cancelled");
                    this.soundManager.playTeleportCancel(player2);
                    player2.sendActionBar((Component)Component.text((String)""));
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        this.removePlayerFromCurrentSpawn(player);
        this.teleportDelays.remove(uuid);
        this.teleportLocations.remove(uuid);
        this.pendingTeleports.remove(uuid);
        this.lastChatCountdown.remove(uuid);
        this.lastSoundTime.remove(uuid);
        this.deadPlayers.remove(uuid);
        this.respawnCheckTasks.remove(uuid);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.deadPlayers.contains(uuid)) {
            SpawnData spawnData;
            String defaultSpawn = this.plugin.getConfig().getString("default-spawn", "spawn1");
            if (this.spawnExists(defaultSpawn) && (spawnData = this.getSpawnData(defaultSpawn)) != null && this.canPlayerUseSpawn(player, spawnData)) {
                this.teleportToSpawnNoDelay(player, defaultSpawn);
            }
            this.deadPlayers.remove(uuid);
        }
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        String currentSpawn;
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.PLUGIN && (currentSpawn = this.playerSpawns.get(event.getPlayer().getUniqueId())) != null) {
            boolean isTeleportingToSpawn = false;
            for (SpawnData spawnData : this.getAllSpawns().values()) {
                if (!spawnData.getLocation().getWorld().equals((Object)event.getTo().getWorld()) || !(spawnData.getLocation().distance(event.getTo()) < 5.0)) continue;
                isTeleportingToSpawn = true;
                break;
            }
            if (!isTeleportingToSpawn) {
                this.removePlayerFromCurrentSpawn(event.getPlayer());
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        this.deadPlayers.add(uuid);
        this.startRespawnMonitoring(player);
    }

    private void startRespawnMonitoring(Player player) {
        UUID uuid = player.getUniqueId();
        player.getScheduler().runAtFixedRate((Plugin)this.plugin, task -> {
            if (!player.isOnline()) {
                task.cancel();
                return;
            }
            if (!player.isDead()) {
                if (!this.plugin.getConfig().getBoolean("teleport-on-respawn", true)) {
                    this.deadPlayers.remove(uuid);
                    task.cancel();
                    return;
                }
                String defaultSpawn = this.plugin.getConfig().getString("default-spawn", "spawn1");
                if (!this.spawnExists(defaultSpawn)) {
                    this.deadPlayers.remove(uuid);
                    task.cancel();
                    return;
                }
                SpawnData spawnData = this.getSpawnData(defaultSpawn);
                if (spawnData == null) {
                    this.deadPlayers.remove(uuid);
                    task.cancel();
                    return;
                }
                if (!this.canPlayerUseSpawn(player, spawnData)) {
                    this.deadPlayers.remove(uuid);
                    task.cancel();
                    return;
                }
                if (spawnData.isFull()) {
                    this.langManager.sendMessage(player, "spawn-full");
                    this.langManager.sendActionBar(player, "spawn-full");
                    this.deadPlayers.remove(uuid);
                    task.cancel();
                    return;
                }
                this.teleportToSpawnNoDelay(player, defaultSpawn);
                this.deadPlayers.remove(uuid);
                task.cancel();
            }
        }, () -> this.deadPlayers.remove(uuid), 20L, 20L);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.deadPlayers.contains(uuid)) {
            SpawnData spawnData;
            String defaultSpawn = this.plugin.getConfig().getString("default-spawn", "spawn1");
            if (this.spawnExists(defaultSpawn) && (spawnData = this.getSpawnData(defaultSpawn)) != null && !spawnData.isFull() && this.canPlayerUseSpawn(player, spawnData)) {
                event.setRespawnLocation(spawnData.getLocation());
            }
            this.deadPlayers.remove(uuid);
        }
    }
}

