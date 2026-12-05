package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.Spawners;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

public final class SpawnerExplosionListener
implements Listener {
    private final Spawners plugin;

    SpawnerExplosionListener(Spawners spawners) {
        this.plugin = spawners;
    }

    @EventHandler(ignoreCancelled=true)
    public void entity(EntityExplodeEvent entityExplodeEvent) {
        entityExplodeEvent.blockList().removeIf(block -> this.plugin.manager().get(block.getLocation()) != null);
    }

    @EventHandler(ignoreCancelled=true)
    public void block(BlockExplodeEvent blockExplodeEvent) {
        blockExplodeEvent.blockList().removeIf(block -> this.plugin.manager().get(block.getLocation()) != null);
    }
}

