package exe.gurbaksh.tools;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.tools.Tools;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class WorldGuardService {
    private final Tools plugin;
    private Boolean worldGuardEnabled = null;

    public WorldGuardService(Tools plugin) {
        this.plugin = plugin;
    }

    public boolean canBuild(Player player, Location location) {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        if (!this.worldGuardEnabled.booleanValue()) {
            return true;
        }
        try {
            return this.checkWorldGuardBuild(player, location);
        }
        catch (Throwable t) {
            this.worldGuardEnabled = false;
            return true;
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private void checkWorldGuard() {
        try {
            this.worldGuardEnabled = CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "WorldGuard") != null;
            if (!this.worldGuardEnabled.booleanValue()) return;
        }
        catch (Throwable t) {
            this.worldGuardEnabled = false;
        }
    }

    private boolean checkWorldGuardBuild(Player player, Location location) {
        World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        ApplicableRegionSet set = query.getApplicableRegions(BukkitAdapter.adapt((Location)location));
        if (WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(WorldGuardPlugin.inst().wrapPlayer(player), world)) {
            return true;
        }
        return set.testState((RegionAssociable)WorldGuardPlugin.inst().wrapPlayer(player), new StateFlag[]{Flags.BUILD});
    }

    public boolean isWorldGuardEnabled() {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        return this.worldGuardEnabled;
    }
}

