package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Sched;

import exe.gurbaksh.spawners.SpawnerManager;
import exe.gurbaksh.spawners.Spawners;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;

public final class SpawnerPlacementFix {
    private SpawnerPlacementFix() {
    }

    public static void reconcile(Object object, Object object2) {
        BlockPlaceEvent blockPlaceEvent;
        block10: {
            block9: {
                if (!(object instanceof BlockPlaceEvent)) break block9;
                blockPlaceEvent = (BlockPlaceEvent)object;
                if (object2 instanceof Spawners) break block10;
            }
            return;
        }
        Spawners spawners = (Spawners)object2;
        try {
            ItemStack itemStack = blockPlaceEvent.getItemInHand();
            if (itemStack == null) {
                return;
            }
            int n = itemStack.getAmount();
            if (n <= 0) {
                return;
            }
            SpawnerManager spawnerManager = spawners.manager();
            if (spawnerManager == null) {
                return;
            }
            String string = spawnerManager.itemType(itemStack);
            if (string == null || string.isBlank()) {
                return;
            }
            Player player = blockPlaceEvent.getPlayer();
            PlayerInventory playerInventory = player.getInventory();
            boolean bl = blockPlaceEvent.getHand() == EquipmentSlot.OFF_HAND;
            int n2 = bl ? -1 : playerInventory.getHeldItemSlot();
            Sched.entity((Plugin)spawners, player, () -> SpawnerPlacementFix.reconcileNextTick(player, bl, n2, spawnerManager, string, n));
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerPlacementFix", throwable); }
    }

    private static void reconcileNextTick(Player player, boolean bl, int n, SpawnerManager spawnerManager, String string, int n2) {
        try {
            ItemStack itemStack;
            PlayerInventory playerInventory = player.getInventory();
            ItemStack itemStack2 = itemStack = bl ? playerInventory.getItemInOffHand() : playerInventory.getItem(n);
            if (itemStack == null) {
                return;
            }
            String string2 = spawnerManager.itemType(itemStack);
            if (string2 == null || !string.equalsIgnoreCase(string2)) {
                return;
            }
            int n3 = itemStack.getAmount();
            if (n3 < n2) {
                return;
            }
            int n4 = n3 - 1;
            if (n4 <= 0) {
                ItemStack itemStack3 = new ItemStack(Material.AIR);
                if (bl) {
                    playerInventory.setItemInOffHand(itemStack3);
                } else {
                    playerInventory.setItem(n, itemStack3);
                }
            } else {
                itemStack.setAmount(n4);
            }
            try {
                player.updateInventory();
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerPlacementFix", throwable); }
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerPlacementFix", throwable); }
    }
}

