package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.Spawners;
import java.util.HashMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class NaturalSpawnerBridge
implements Listener {
    private final Spawners plugin;

    public NaturalSpawnerBridge(Spawners spawners) {
        this.plugin = spawners;
    }

    @EventHandler(ignoreCancelled=true)
    public void onNaturalSpawnerInteract(PlayerInteractEvent playerInteractEvent) {
        if (playerInteractEvent.getHand() != EquipmentSlot.HAND || playerInteractEvent.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = playerInteractEvent.getClickedBlock();
        if (block == null || block.getType() != Material.SPAWNER) {
            return;
        }
        if (!this.plugin.getConfig().getBoolean("natural-spawners.enabled", true) || !this.plugin.getConfig().getBoolean("natural-spawners.convert-on-interact", true)) {
            return;
        }
        Location location = block.getLocation();
        if (this.plugin.manager().get(location) != null) {
            return;
        }
        String string = this.naturalType(block);
        if (string == null || this.plugin.manager().type(string) == null) {
            return;
        }
        playerInteractEvent.setCancelled(true);
        this.plugin.manager().create(location, string, 1);
        this.plugin.message(playerInteractEvent.getPlayer(), this.plugin.msg("messages.natural-converted").replace("%type%", string));
        if (this.plugin.getConfig().getBoolean("natural-spawners.open-gui-after-convert", true)) {
            this.plugin.gui().open(playerInteractEvent.getPlayer(), location, 0);
        }
    }

    @EventHandler(ignoreCancelled=true)
    public void onNaturalSpawnerBreak(BlockBreakEvent blockBreakEvent) {
        Block block = blockBreakEvent.getBlock();
        if (block == null || block.getType() != Material.SPAWNER) {
            return;
        }
        if (!this.plugin.getConfig().getBoolean("natural-spawners.enabled", true) || !this.plugin.getConfig().getBoolean("natural-spawners.breaking.enabled", true)) {
            return;
        }
        Location location = block.getLocation();
        if (this.plugin.manager().get(location) != null) {
            return;
        }
        String string = this.naturalType(block);
        if (string == null || this.plugin.manager().type(string) == null) {
            return;
        }
        Player player = blockBreakEvent.getPlayer();
        ItemStack itemStack = player.getInventory().getItemInMainHand();
        if (this.plugin.getConfig().getBoolean("natural-spawners.breaking.require-pickaxe", true) && (itemStack == null || !itemStack.getType().name().endsWith("_PICKAXE"))) {
            blockBreakEvent.setCancelled(true);
            this.plugin.message(player, this.plugin.msg("messages.no-pickaxe"));
            return;
        }
        if (this.plugin.getConfig().getBoolean("natural-spawners.breaking.require-silk-touch", true) && (itemStack == null || !itemStack.containsEnchantment(Enchantment.SILK_TOUCH))) {
            blockBreakEvent.setCancelled(true);
            this.plugin.message(player, this.plugin.msg("messages.no-silk-touch"));
            return;
        }
        blockBreakEvent.setCancelled(true);
        blockBreakEvent.setExpToDrop(0);
        blockBreakEvent.setDropItems(false);
        block.setType(Material.AIR);
        if (!this.plugin.getConfig().getBoolean("natural-spawners.breaking.drop-as-core-spawner", true)) {
            return;
        }
        ItemStack itemStack2 = this.plugin.manager().item(string, 1);
        if (itemStack2 == null) {
            return;
        }
        if (this.plugin.getConfig().getBoolean("breaking.to-inventory", false)) {
            HashMap hashMap = player.getInventory().addItem(new ItemStack[]{itemStack2});
            for (ItemStack itemStack3 : (Iterable<ItemStack>)(Iterable<?>)hashMap.values()) {
                block.getWorld().dropItemNaturally(location, itemStack3);
            }
        } else {
            block.getWorld().dropItemNaturally(location, itemStack2);
        }
    }

    private String naturalType(Block block) {
        BlockState blockState = block.getState();
        if (!(blockState instanceof CreatureSpawner)) {
            return null;
        }
        CreatureSpawner creatureSpawner = (CreatureSpawner)blockState;
        EntityType entityType = creatureSpawner.getSpawnedType();
        return entityType == null ? null : entityType.name();
    }
}

