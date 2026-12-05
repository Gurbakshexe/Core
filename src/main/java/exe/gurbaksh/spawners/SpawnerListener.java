package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerPlacementFix;
import exe.gurbaksh.spawners.Spawners;
import java.util.HashMap;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class SpawnerListener
implements Listener {
    private final Spawners plugin;

    SpawnerListener(Spawners spawners) {
        this.plugin = spawners;
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.HIGH)
    public void place(BlockPlaceEvent blockPlaceEvent) {
        String string = this.plugin.manager().itemType(blockPlaceEvent.getItemInHand());
        if (string == null) {
            return;
        }
        this.plugin.manager().create(blockPlaceEvent.getBlockPlaced().getLocation(), string, 1);
        SpawnerPlacementFix.reconcile(blockPlaceEvent, this.plugin);
    }

    @EventHandler(ignoreCancelled=true)
    public void click(PlayerInteractEvent playerInteractEvent) {
        if (playerInteractEvent.getHand() != EquipmentSlot.HAND || playerInteractEvent.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = playerInteractEvent.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) {
            return;
        }
        SpawnerData spawnerData = this.plugin.manager().get(block.getLocation());
        if (spawnerData == null) {
            return;
        }
        String string = this.plugin.manager().itemType(playerInteractEvent.getItem());
        if (string != null && string.equalsIgnoreCase(spawnerData.type)) {
            playerInteractEvent.setCancelled(true);
            ItemStack itemStack = playerInteractEvent.getItem();
            int n = playerInteractEvent.getPlayer().isSneaking() ? itemStack.getAmount() : 1;
            spawnerData.amount += Math.max(1, n);
            if (n >= itemStack.getAmount()) {
                playerInteractEvent.getPlayer().getInventory().setItemInMainHand(new ItemStack(Material.AIR));
            } else {
                itemStack.setAmount(itemStack.getAmount() - n);
            }
            this.plugin.manager().markDirty();
            this.plugin.message(playerInteractEvent.getPlayer(), this.plugin.msg("messages.spawner-stacked").replace("%amount%", String.valueOf(spawnerData.amount)));
            return;
        }
        playerInteractEvent.setCancelled(true);
        this.plugin.gui().open(playerInteractEvent.getPlayer(), block.getLocation(), 0);
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.HIGH)
    public void breakSpawner(BlockBreakEvent blockBreakEvent) {
        int n;
        Block block = blockBreakEvent.getBlock();
        SpawnerData spawnerData = this.plugin.manager().get(block.getLocation());
        if (spawnerData == null) {
            return;
        }
        Player player = blockBreakEvent.getPlayer();
        ItemStack itemStack = player.getInventory().getItemInMainHand();
        if (itemStack == null || !itemStack.getType().name().endsWith("_PICKAXE")) {
            blockBreakEvent.setCancelled(true);
            this.plugin.message(player, this.plugin.msg("messages.no-pickaxe"));
            return;
        }
        if (this.plugin.getConfig().getBoolean("breaking.require-silk-touch", true) && !itemStack.containsEnchantment(Enchantment.SILK_TOUCH)) {
            blockBreakEvent.setCancelled(true);
            this.plugin.message(player, this.plugin.msg("messages.no-silk-touch"));
            return;
        }
        blockBreakEvent.setCancelled(true);
        block.setType(Material.AIR);
        this.plugin.manager().remove(block.getLocation());
        boolean bl = this.plugin.getConfig().getBoolean("breaking.to-inventory", false);
        for (int i = spawnerData.amount; i > 0; i -= n) {
            n = Math.min(64, i);
            ItemStack itemStack2 = this.plugin.manager().item(spawnerData.type, n);
            if (bl) {
                HashMap hashMap = player.getInventory().addItem(new ItemStack[]{itemStack2});
                for (ItemStack itemStack3 : (Iterable<ItemStack>)(Iterable<?>)hashMap.values()) {
                    block.getWorld().dropItemNaturally(block.getLocation(), itemStack3);
                }
                continue;
            }
            block.getWorld().dropItemNaturally(block.getLocation(), itemStack2);
        }
    }
}

