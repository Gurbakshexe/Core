package exe.gurbaksh.spawners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record LocationKey(String world, int x, int y, int z) {
    public static LocationKey of(Location location) {
        return new LocationKey(location.getWorld().getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public Location location() {
        World world = Bukkit.getWorld((String)this.world);
        return world == null ? null : new Location(world, (double)this.x, (double)this.y, (double)this.z);
    }
}

