package exe.gurbaksh.tools;

import exe.gurbaksh.tools.Shovel;
import exe.gurbaksh.tools.Tools;
import exe.gurbaksh.tools.WorldGuardService;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ShovelListener
implements Listener {
    private final Tools plugin;
    private final Shovel shovel;
    private WorldGuardService worldGuardService;

    public ShovelListener(Tools plugin) {
        this.plugin = plugin;
        this.shovel = plugin.getShovel();
        try {
            this.worldGuardService = new WorldGuardService(plugin);
        }
        catch (Throwable t) {
            this.worldGuardService = null;
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        int remainingUses;
        Player player = event.getPlayer();
        Block centerBlock = event.getBlock();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!this.shovel.isShovel(item)) {
            return;
        }
        if (!this.shovel.isShovelable(centerBlock.getType())) {
            return;
        }
        if (this.worldGuardService != null && !this.worldGuardService.canBuild(player, centerBlock.getLocation())) {
            event.setCancelled(true);
            return;
        }
        if (this.plugin.getPlotService().isPlotSquaredEnabled() && !this.plugin.getPlotService().canBuild(player, centerBlock.getLocation())) {
            event.setCancelled(true);
            player.sendMessage(this.plugin.getLang("plot-protected"));
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (this.shovel.isExpired(meta)) {
            this.shovel.handleExpiredTool(player, item);
            event.setCancelled(true);
            return;
        }
        if (this.shovel.getDurabilityMode() == Shovel.DurabilityMode.USES && (remainingUses = this.shovel.getRemainingUses(meta)) <= 0) {
            event.setCancelled(true);
            return;
        }
        this.plugin.runAtLocationLater(centerBlock.getLocation(), () -> {
            int blocksBroken = this.shovel.mine3x3(player, centerBlock);
            if (blocksBroken > 0) {
                this.shovel.playEffects(player, centerBlock);
                this.handleDurabilityUpdate(player, item, meta);
            }
        }, 1L);
    }

    private void handleDurabilityUpdate(Player player, ItemStack item, ItemMeta meta) {
        Shovel.DurabilityMode mode;
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String modeStr = (String)container.get(this.shovel.getModeKey(), PersistentDataType.STRING);
        if (modeStr != null && (mode = Shovel.DurabilityMode.valueOf(modeStr)) == Shovel.DurabilityMode.USES) {
            int currentUses = this.shovel.getRemainingUses(meta);
            if (!this.shovel.decreaseUses(meta)) {
                this.shovel.handleExpiredTool(player, item);
                return;
            }
            item.setItemMeta(meta);
            if (currentUses == 1) {
                this.shovel.handleExpiredTool(player, item);
            }
        }
    }
}

