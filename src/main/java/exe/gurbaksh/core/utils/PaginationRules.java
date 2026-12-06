package exe.gurbaksh.core.utils;

import org.bukkit.inventory.Inventory;

public final class PaginationRules {
    private PaginationRules() {
    }

    public static void cleanupBaltop(Inventory inventory, int n, int n2) {
        if (inventory == null) {
            return;
        }
        if (n <= 1) {
            inventory.setItem(45, null);
        }
        if (n2 <= 1 || n >= n2) {
            inventory.setItem(53, null);
        }
    }

    public static void cleanupTeams(Inventory inventory, int n, int n2) {
        if (inventory == null) {
            return;
        }
        if (n <= 0) {
            inventory.setItem(48, null);
        }
        if (n2 <= 1 || n >= n2 - 1) {
            inventory.setItem(50, null);
        }
    }
}

