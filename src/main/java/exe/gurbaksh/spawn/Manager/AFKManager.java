package exe.gurbaksh.spawn.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.spawn.AFKData;
import exe.gurbaksh.spawn.Manager.DataManager;
import exe.gurbaksh.spawn.Manager.LangManager;
import exe.gurbaksh.spawn.Manager.SoundManager;
import exe.gurbaksh.spawn.Spawn;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

public class AFKManager
implements Listener {
    private final Spawn plugin;
    private final DataManager dataManager;
    private final LangManager langManager;
    private final SoundManager soundManager;
    private final Map<String, AFKData> afkAreas = new ConcurrentHashMap<String, AFKData>();
    private final Map<UUID, String> playerAFKAreas = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, Long> teleportDelays = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Location> teleportLocations = new ConcurrentHashMap<UUID, Location>();
    private final Map<UUID, String> pendingTeleports = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, Integer> lastCountdown = new ConcurrentHashMap<UUID, Integer>();

    public AFKManager(Spawn plugin, DataManager dataManager, LangManager langManager, SoundManager soundManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.langManager = langManager;
        this.soundManager = soundManager;
        this.loadAFKAreas();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void loadAFKAreas() {
        this.afkAreas.clear();
        File afkFile = new File(this.plugin.getDataFolder(), "afk.yml");
        if (!afkFile.exists()) {
            try {
                afkFile.createNewFile();
            }
            catch (IOException iOException) { CoreLog.warn("AFKManager", iOException); }
            return;
        }
        YamlConfiguration afkConfig = YamlConfiguration.loadConfiguration((File)afkFile);
        if (afkConfig.contains("afk-areas")) {
            for (String key : afkConfig.getConfigurationSection("afk-areas").getKeys(false)) {
                World world;
                String path = "afk-areas." + key + ".";
                String worldName = afkConfig.getString(path + "world");
                if (worldName == null || (world = this.plugin.getServer().getWorld(worldName)) == null) continue;
                double x = afkConfig.getDouble(path + "x");
                double y = afkConfig.getDouble(path + "y");
                double z = afkConfig.getDouble(path + "z");
                float yaw = (float)afkConfig.getDouble(path + "yaw");
                float pitch = (float)afkConfig.getDouble(path + "pitch");
                int maxPlayers = afkConfig.getInt(path + "maxPlayers", -1);
                Location loc = new Location(world, x, y, z, yaw, pitch);
                AFKData afkData = new AFKData(key, loc, maxPlayers);
                this.afkAreas.put(key, afkData);
            }
        }
    }

    public void saveAFKArea(String name, Location loc, int maxPlayers) {
        AFKData afkData = new AFKData(name, loc, maxPlayers);
        this.afkAreas.put(name, afkData);
        File afkFile = new File(this.plugin.getDataFolder(), "afk.yml");
        YamlConfiguration afkConfig = YamlConfiguration.loadConfiguration((File)afkFile);
        String path = "afk-areas." + name + ".";
        afkConfig.set(path + "world", (Object)loc.getWorld().getName());
        afkConfig.set(path + "x", (Object)loc.getX());
        afkConfig.set(path + "y", (Object)loc.getY());
        afkConfig.set(path + "z", (Object)loc.getZ());
        afkConfig.set(path + "yaw", (Object)Float.valueOf(loc.getYaw()));
        afkConfig.set(path + "pitch", (Object)Float.valueOf(loc.getPitch()));
        afkConfig.set(path + "maxPlayers", (Object)maxPlayers);
        try {
            afkConfig.save(afkFile);
        }
        catch (IOException iOException) { CoreLog.warn("AFKManager", iOException); }
    }

    public void removeAFKArea(String name) {
        this.afkAreas.remove(name);
        File afkFile = new File(this.plugin.getDataFolder(), "afk.yml");
        YamlConfiguration afkConfig = YamlConfiguration.loadConfiguration((File)afkFile);
        afkConfig.set("afk-areas." + name, null);
        try {
            afkConfig.save(afkFile);
        }
        catch (IOException iOException) { CoreLog.warn("AFKManager", iOException); }
    }

    public boolean afkAreaExists(String name) {
        return this.afkAreas.containsKey(name);
    }

    public AFKData getAFKArea(String name) {
        return this.afkAreas.get(name);
    }

    public Map<String, AFKData> getAllAFKAreas() {
        return new HashMap<String, AFKData>(this.afkAreas);
    }

    public void teleportToAFK(Player player, String afkName) {
        if (this.hasTeleportDelay(player)) {
            this.langManager.sendMessage(player, "already-teleporting");
            this.langManager.sendActionBar(player, "already-teleporting");
            this.soundManager.playTeleportCancel(player);
            return;
        }
        AFKData afkData = this.getAFKArea(afkName);
        if (afkData == null) {
            this.langManager.sendMessage(player, "afk-not-found");
            return;
        }
        if (afkData.isFull()) {
            this.langManager.sendMessage(player, "afk-full");
            this.langManager.sendActionBar(player, "afk-full");
            this.soundManager.playNoPermission(player);
            return;
        }
        Location loc = afkData.getLocation();
        if (player.hasPermission("afk.bypass")) {
            this.performTeleport(player, afkName, loc);
            return;
        }
        int delay = this.plugin.getConfig().getInt("afk-delay", 3);
        if (delay <= 0) {
            this.performTeleport(player, afkName, loc);
            return;
        }
        UUID uuid = player.getUniqueId();
        long targetTime = System.currentTimeMillis() + (long)delay * 1000L;
        this.teleportDelays.put(uuid, targetTime);
        this.teleportLocations.put(uuid, player.getLocation());
        this.pendingTeleports.put(uuid, afkName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("count", String.valueOf(delay));
        this.langManager.sendActionBar(player, "teleport-started", placeholders);
        this.soundManager.playTeleportCooldown(player);
        this.startCountdownTimer(player, uuid, targetTime, afkName, loc);
    }

    private void startCountdownTimer(Player player, UUID uuid, long targetTime, String afkName, Location loc) {
        player.getScheduler().runAtFixedRate((Plugin)this.plugin, task -> {
            if (!player.isOnline() || !this.teleportDelays.containsKey(uuid)) {
                this.cleanupTeleportData(uuid);
                task.cancel();
                return;
            }
            long currentTime = System.currentTimeMillis();
            long remainingSeconds = (targetTime - currentTime + 999L) / 1000L;
            if (remainingSeconds <= 0L) {
                this.performTeleport(player, afkName, loc);
                this.cleanupTeleportData(uuid);
                player.sendActionBar((Component)Component.text((String)""));
                task.cancel();
                return;
            }
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("count", String.valueOf(remainingSeconds));
            this.langManager.sendActionBar(player, "teleport-started", placeholders);
            Integer lastCount = this.lastCountdown.get(uuid);
            if (lastCount == null || (long)lastCount.intValue() != remainingSeconds) {
                this.soundManager.playTeleportCooldown(player);
                this.lastCountdown.put(uuid, (int)remainingSeconds);
            }
        }, () -> this.cleanupTeleportData(uuid), 1L, 1L);
    }

    private void performTeleport(Player player, String afkName, Location loc) {
        this.removePlayerFromCurrentAFK(player);
        AFKData afkData = this.getAFKArea(afkName);
        if (afkData != null) {
            afkData.addPlayer();
            this.playerAFKAreas.put(player.getUniqueId(), afkName);
        }
        player.teleportAsync(loc);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", afkName);
        this.langManager.sendMessage(player, "afk-teleport-completed", placeholders);
        this.langManager.sendActionBar(player, "afk-teleport-completed", placeholders);
        this.soundManager.playTeleportComplete(player);
    }

    private void removePlayerFromCurrentAFK(Player player) {
        AFKData afkData;
        String currentAFK = this.playerAFKAreas.remove(player.getUniqueId());
        if (currentAFK != null && (afkData = this.getAFKArea(currentAFK)) != null) {
            afkData.removePlayer();
        }
    }

    private void cleanupTeleportData(UUID uuid) {
        this.teleportDelays.remove(uuid);
        this.teleportLocations.remove(uuid);
        this.pendingTeleports.remove(uuid);
        this.lastCountdown.remove(uuid);
    }

    private boolean hasTeleportDelay(Player player) {
        return this.teleportDelays.containsKey(player.getUniqueId());
    }

    public void cancelTeleport(Player player) {
        this.cleanupTeleportData(player.getUniqueId());
        player.sendActionBar((Component)Component.text((String)""));
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!this.plugin.getConfig().getBoolean("afk-cancel-on-move", true)) {
            return;
        }
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.teleportDelays.containsKey(uuid)) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (from.getBlockX() != to.getBlockX() || from.getBlockY() != to.getBlockY() || from.getBlockZ() != to.getBlockZ()) {
                this.cleanupTeleportData(uuid);
                this.langManager.sendMessage(player, "teleport-cancelled");
                this.langManager.sendActionBar(player, "teleport-cancelled");
                this.soundManager.playTeleportCancel(player);
                player.sendActionBar((Component)Component.text((String)""));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        this.removePlayerFromCurrentAFK(player);
        this.cleanupTeleportData(player.getUniqueId());
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        String currentAFK = this.playerAFKAreas.get(event.getPlayer().getUniqueId());
        if (currentAFK != null) {
            boolean isTeleportingToAFK = false;
            for (AFKData afkData : this.getAllAFKAreas().values()) {
                if (!afkData.getLocation().getWorld().equals((Object)event.getTo().getWorld()) || !(afkData.getLocation().distance(event.getTo()) < 5.0)) continue;
                isTeleportingToAFK = true;
                break;
            }
            if (!isTeleportingToAFK) {
                this.removePlayerFromCurrentAFK(event.getPlayer());
            }
        }
    }

    public int getCurrentPlayersInAFK(String afkName) {
        AFKData afkData = this.getAFKArea(afkName);
        return afkData != null ? afkData.getCurrentPlayers() : 0;
    }
}

