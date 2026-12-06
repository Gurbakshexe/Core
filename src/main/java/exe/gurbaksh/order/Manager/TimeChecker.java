package exe.gurbaksh.order.Manager;

import exe.gurbaksh.core.Sched;
import exe.gurbaksh.order.Manager.OrderManager;
import exe.gurbaksh.order.Order;
import org.bukkit.plugin.Plugin;

public class TimeChecker {
    private final Order plugin;
    private final OrderManager orderManager;
    private Sched.Handle task = null;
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
        this.task = Sched.globalTimer((Plugin)this.plugin, this::checkExpiredOrders, 1200L, 1200L);
    }

    public void stop() {
        if (!this.running) {
            return;
        }
        this.running = false;
        if (this.task != null) {
            this.task.cancel();
        }
        this.task = null;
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

