package exe.gurbaksh.shards;

import exe.gurbaksh.shards.ShardsPlugin;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

final class RegionCheckTask
implements Runnable {
    private static final long MIN_INTERVAL_NANOS = 100000000L;
    private static final Map<Player, State> STATES = Collections.synchronizedMap(new WeakHashMap());
    private final ShardsPlugin plugin;
    private final Player player;

    RegionCheckTask(ShardsPlugin shardsPlugin, Player player) {
        this.plugin = shardsPlugin;
        this.player = player;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public void run() {
        long l = System.nanoTime();
        boolean bl = false;
        boolean bl2 = false;
        Map<Player, State> map = STATES;
        synchronized (map) {
            State state = STATES.computeIfAbsent(this.player, player -> new State());
            if (state.lastCheckNanos == 0L || l - state.lastCheckNanos >= 150000000L) {
                state.lastCheckNanos = l;
                state.trailingScheduled = false;
                bl = true;
            } else if (!state.trailingScheduled) {
                state.trailingScheduled = true;
                bl2 = true;
            }
        }
        if (bl) {
            this.plugin.checkRegionChange(this.player);
        } else if (bl2) {
            this.plugin.runForEntityLater((Entity)this.player, this::runTrailing, 3L);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void runTrailing() {
        Map<Player, State> map = STATES;
        synchronized (map) {
            State state = STATES.computeIfAbsent(this.player, player -> new State());
            state.lastCheckNanos = System.nanoTime();
            state.trailingScheduled = false;
        }
        this.plugin.checkRegionChange(this.player);
    }

    private static final class State {
        long lastCheckNanos;
        boolean trailingScheduled;

        private State() {
        }
    }
}

