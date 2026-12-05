package exe.gurbaksh.spawners;

import exe.gurbaksh.core.Sched;

import exe.gurbaksh.spawners.LocationKey;
import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerType;
import exe.gurbaksh.spawners.Spawners;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;

public final class SpawnerVisibility
implements Listener {
    private final Spawners plugin;
    private final Map<UUID, Set<LocationKey>> hidden = new ConcurrentHashMap<UUID, Set<LocationKey>>();
    private final Map<UUID, Long> lastUpdate = new ConcurrentHashMap<UUID, Long>();

    SpawnerVisibility(Spawners spawners) {
        this.plugin = spawners;
    }

    public void join(PlayerJoinEvent playerJoinEvent) {
    }

    public void teleport(PlayerTeleportEvent playerTeleportEvent) {
    }

    public void quit(PlayerQuitEvent playerQuitEvent) {
    }

    public void move(PlayerMoveEvent playerMoveEvent) {
    }

    public void refreshLocation(Location location) {
    }

    private void updateLater(Player player) {
        Sched.entityLater((Plugin)this.plugin, player, () -> this.update(player), 2L);
    }

    private void update(Player player) {
        if (!this.plugin.getConfig().getBoolean("anti-esp.enabled", true)) {
            this.restoreAll(player);
            return;
        }
        for (Map.Entry<LocationKey, SpawnerData> entry : this.plugin.manager().entries()) {
            Location location = this.plugin.manager().location(entry.getKey());
            if (location == null) continue;
            this.updateOne(player, location);
        }
    }

    private void updateOne(Player player, Location location) {
        if (location.getWorld() == null || player.getWorld() == null || !location.getWorld().equals((Object)player.getWorld())) {
            return;
        }
        SpawnerData spawnerData = this.plugin.manager().get(location);
        SpawnerType spawnerType = spawnerData == null ? null : this.plugin.manager().type(spawnerData.type);
        int n = spawnerType == null ? 15 : spawnerType.antiEspRadius;
        boolean bl = spawnerData != null && player.getLocation().distanceSquared(location) > (double)n * (double)n;
        Set set = this.hidden.computeIfAbsent(player.getUniqueId(), uUID -> ConcurrentHashMap.newKeySet());
        LocationKey locationKey = LocationKey.of(location);
        if (bl) {
            if (set.add(locationKey)) {
                player.sendBlockChange(location, Material.AIR.createBlockData());
            }
        } else if (set.remove(locationKey)) {
            player.sendBlockChange(location, location.getBlock().getBlockData());
        }
    }

    private void restoreAll(Player player) {
        Set<LocationKey> set = this.hidden.remove(player.getUniqueId());
        if (set == null) {
            return;
        }
        for (LocationKey locationKey : set) {
            Location location = this.plugin.manager().location(locationKey);
            if (location == null) continue;
            player.sendBlockChange(location, location.getBlock().getBlockData());
        }
    }

    private boolean movedBlock(PlayerMoveEvent playerMoveEvent) {
        Location location = playerMoveEvent.getFrom();
        Location location2 = playerMoveEvent.getTo();
        return location2 != null && (location.getBlockX() != location2.getBlockX() || location.getBlockY() != location2.getBlockY() || location.getBlockZ() != location2.getBlockZ() || location.getWorld() != location2.getWorld());
    }
}

