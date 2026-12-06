package exe.gurbaksh.core.utils;

import org.bukkit.inventory.ItemStack;

public final class GuiPagination {
    private GuiPagination() {
    }

    public static ItemStack previous(ItemStack itemStack, int n) {
        return n > 1 ? itemStack : null;
    }

    public static ItemStack next(ItemStack itemStack, int n, int n2) {
        return n < n2 ? itemStack : null;
    }
}

