package exe.gurbaksh.order.Manager;

import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public class TimeChecker {
    private final Order plugin;
    private final OrderManager orderManager;
    private int taskId = -1;
    private boolean running = false;
    private static final long CHECK_INTERVAL = 1200L;

    public TimeChecker(Order plugin, OrderManager orderManager) {
        this.plugin = plugin;
        this.orderManager = orderManager;
    }

    public void start() {
        if (this.running) {
            return;
        }
        this.running = true;
        if (this.plugin.isFolia()) {
            Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this.plugin, task -> this.checkExpiredOrders(), 1200L, 1200L);
            this.taskId = -2;
        } else {
            this.taskId = Bukkit.getScheduler().scheduleSyncRepeatingTask((Plugin)this.plugin, this::checkExpiredOrders, 1200L, 1200L);
        }
    }

    public void stop() {
        if (!this.running) {
            return;
        }
        this.running = false;
        if (!this.plugin.isFolia() && this.taskId != -1) {
            Bukkit.getScheduler().cancelTask(this.taskId);
        }
        this.taskId = -1;
    }

    private void checkExpiredOrders() {
        this.orderManager.checkExpiredOrders();
        if (this.plugin.getConfig().getBoolean("debug", false)) {
            // empty if block
        }
    }

    public boolean isRunning() {
        return this.running;
    }
}

