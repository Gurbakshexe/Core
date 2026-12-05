package exe.gurbaksh.spawn;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class SpawnData {
    private final String name;
    private final Location location;
    private final int maxPlayers;
    private String permission;
    private int currentPlayers;

    public SpawnData(String name, Location location, int maxPlayers) {
        this(name, location, maxPlayers, null);
    }

    public SpawnData(String name, Location location, int maxPlayers, String permission) {
        this.name = name;
        this.location = location;
        this.maxPlayers = maxPlayers;
        this.permission = permission;
        this.currentPlayers = 0;
    }

    public String getName() {
        return this.name;
    }

    public Location getLocation() {
        return this.location;
    }

    public int getMaxPlayers() {
        return this.maxPlayers;
    }

    public int getCurrentPlayers() {
        return this.currentPlayers;
    }

    public void setCurrentPlayers(int currentPlayers) {
        this.currentPlayers = currentPlayers;
    }

    public boolean isFull() {
        return this.maxPlayers > 0 && this.currentPlayers >= this.maxPlayers;
    }

    public void addPlayer() {
        if (!this.isFull()) {
            ++this.currentPlayers;
        }
    }

    public void removePlayer() {
        if (this.currentPlayers > 0) {
            --this.currentPlayers;
        }
    }

    public String getPermission() {
        return this.permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public boolean hasPermissionRequired() {
        return this.permission != null && !this.permission.isEmpty();
    }

    public boolean canTeleport(Player player) {
        if (!this.hasPermissionRequired()) {
            return true;
        }
        return player.hasPermission(this.permission);
    }
}

