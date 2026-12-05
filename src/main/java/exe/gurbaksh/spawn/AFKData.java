package exe.gurbaksh.spawn;

import org.bukkit.Location;

public class AFKData {
    private final String name;
    private final Location location;
    private final int maxPlayers;
    private int currentPlayers;

    public AFKData(String name, Location location, int maxPlayers) {
        this.name = name;
        this.location = location;
        this.maxPlayers = maxPlayers;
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
}

