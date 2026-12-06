package exe.gurbaksh.core.region;

import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Optional WorldGuard access. This class never references WorldGuard/WorldEdit types, so it loads
 * on servers without them. {@link WorldGuardBackend} is only touched once WorldGuard is enabled.
 */
public final class Regions {
    private Regions() {
    }

    public static boolean isAvailable() {
        Plugin wg = Bukkit.getPluginManager().getPlugin("WorldGuard");
        return wg != null && wg.isEnabled();
    }

    /** Region ids at the location, or null when WorldGuard is missing or the lookup failed. */
    public static List<String> idsAt(Location location) {
        if (location == null || location.getWorld() == null || !Regions.isAvailable()) {
            return null;
        }
        try {
            return WorldGuardBackend.idsAt(location);
        }
        catch (Throwable t) {
            return null;
        }
    }

    /** True when WorldGuard is missing, the lookup failed, or the player may build at the location. */
    public static boolean canBuild(Player player, Location location) {
        if (player == null || location == null || location.getWorld() == null || !Regions.isAvailable()) {
            return true;
        }
        try {
            return WorldGuardBackend.canBuild(player, location);
        }
        catch (Throwable t) {
            return true;
        }
    }
}
