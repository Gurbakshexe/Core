package exe.gurbaksh.tools;

import exe.gurbaksh.core.region.Regions;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class WorldGuardService {
    private final Tools plugin;

    public WorldGuardService(Tools plugin) {
        this.plugin = plugin;
    }

    public boolean canBuild(Player player, Location location) {
        return Regions.canBuild(player, location);
    }

    public boolean isWorldGuardEnabled() {
        return Regions.isAvailable();
    }
}
