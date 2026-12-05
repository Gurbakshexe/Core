package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerManager;
import org.bukkit.Location;

public final class SpawnerSellFast {
    private SpawnerSellFast() {
    }

    public static double clear(SpawnerManager spawnerManager, Location location) {
        if (spawnerManager == null || location == null) {
            return 0.0;
        }
        SpawnerData spawnerData = spawnerManager.get(location);
        if (spawnerData == null || spawnerData.storage.isEmpty()) {
            return 0.0;
        }
        spawnerData.storage.clear();
        spawnerManager.markDirty();
        return 0.0;
    }
}

