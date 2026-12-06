package exe.gurbaksh.core;

import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Scheduler helper that works on Paper (Bukkit scheduler) and Folia (region schedulers).
 */
public final class Sched {
    private static final boolean FOLIA = Sched.detect();

    private Sched() {
    }

    private static boolean detect() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static boolean isFolia() {
        return FOLIA;
    }

    /** Cancellable handle for either scheduler type. */
    public static final class Handle {
        private final Runnable canceller;

        Handle(Runnable canceller) {
            this.canceller = canceller;
        }

        public void cancel() {
            this.canceller.run();
        }
    }

    public static Handle global(Plugin plugin, Runnable task) {
        if (FOLIA) {
            Bukkit.getGlobalRegionScheduler().run(plugin, t -> task.run());
            return new Handle(() -> {});
        }
        BukkitTask bt = Bukkit.getScheduler().runTask(plugin, task);
        return new Handle(bt::cancel);
    }

    public static Handle globalLater(Plugin plugin, Runnable task, long delayTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> task.run(), Math.max(1L, delayTicks));
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        return new Handle(bt::cancel);
    }

    public static Handle globalTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> task.run(), Math.max(1L, delayTicks), Math.max(1L, periodTicks));
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        return new Handle(bt::cancel);
    }

    public static Handle async(Plugin plugin, Runnable task) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getAsyncScheduler().runNow(plugin, t -> task.run());
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        return new Handle(bt::cancel);
    }

    public static Handle region(Plugin plugin, Location loc, Runnable task) {
        if (FOLIA) {
            Bukkit.getRegionScheduler().run(plugin, loc, t -> task.run());
            return new Handle(() -> {});
        }
        BukkitTask bt = Bukkit.getScheduler().runTask(plugin, task);
        return new Handle(bt::cancel);
    }

    public static Handle regionLater(Plugin plugin, Location loc, Runnable task, long delayTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getRegionScheduler().runDelayed(plugin, loc, t -> task.run(), Math.max(1L, delayTicks));
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        return new Handle(bt::cancel);
    }

    public static Handle regionTimer(Plugin plugin, Location loc, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getRegionScheduler().runAtFixedRate(plugin, loc, t -> task.run(), Math.max(1L, delayTicks), Math.max(1L, periodTicks));
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        return new Handle(bt::cancel);
    }

    public static Handle entity(Plugin plugin, Entity entity, Runnable task) {
        if (FOLIA) {
            entity.getScheduler().run(plugin, t -> task.run(), null);
            return new Handle(() -> {});
        }
        BukkitTask bt = Bukkit.getScheduler().runTask(plugin, task);
        return new Handle(bt::cancel);
    }

    public static Handle entityLater(Plugin plugin, Entity entity, Runnable task, long delayTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = entity.getScheduler().runDelayed(plugin, t -> task.run(), null, Math.max(1L, delayTicks));
            return st == null ? new Handle(() -> {}) : new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        return new Handle(bt::cancel);
    }

    public static Handle entityTimer(Plugin plugin, Entity entity, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = entity.getScheduler().runAtFixedRate(plugin, t -> task.run(), null, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
            return st == null ? new Handle(() -> {}) : new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        return new Handle(bt::cancel);
    }

    public static Handle asyncTimer(Plugin plugin, Runnable task, long delayTicks, long periodTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> task.run(), Math.max(1L, delayTicks) * 50L, Math.max(1L, periodTicks) * 50L, TimeUnit.MILLISECONDS);
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks);
        return new Handle(bt::cancel);
    }

    public static Handle asyncLater(Plugin plugin, Runnable task, long delayTicks) {
        if (FOLIA) {
            io.papermc.paper.threadedregions.scheduler.ScheduledTask st = Bukkit.getAsyncScheduler().runDelayed(plugin, t -> task.run(), Math.max(1L, delayTicks) * 50L, TimeUnit.MILLISECONDS);
            return new Handle(st::cancel);
        }
        BukkitTask bt = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, delayTicks);
        return new Handle(bt::cancel);
    }

    /** Cancels every global and async task of the plugin (entity and region tasks are cancelled by Folia on disable). */
    public static void cancelAll(Plugin plugin) {
        if (FOLIA) {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
            return;
        }
        Bukkit.getScheduler().cancelTasks(plugin);
    }
}
