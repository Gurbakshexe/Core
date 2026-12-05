package exe.gurbaksh.tools;

import exe.gurbaksh.tools.Jump;
import exe.gurbaksh.tools.Tools;
import exe.gurbaksh.tools.WorldGuardService;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class JumpListener
implements Listener {
    private final Tools plugin;
    private final Jump jump;
    private WorldGuardService worldGuardService;

    public JumpListener(Tools plugin) {
        this.plugin = plugin;
        this.jump = plugin.getJump();
        try {
            this.worldGuardService = new WorldGuardService(plugin);
        }
        catch (Throwable t) {
            this.worldGuardService = null;
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        int remainingUses;
        Player player = event.getPlayer();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        ItemStack item = null;
        EquipmentSlot usedHand = null;
        if (this.jump.isJump(mainHand)) {
            item = mainHand;
            usedHand = EquipmentSlot.HAND;
        } else if (this.jump.isJump(offHand)) {
            item = offHand;
            usedHand = EquipmentSlot.OFF_HAND;
        }
        if (item == null) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (this.jump.isExpired(meta)) {
            this.jump.handleExpiredTool(player, item);
            return;
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Jump.DurabilityMode currentMode = null;
        if (container.has(this.jump.getModeKey(), PersistentDataType.STRING)) {
            String modeStr = (String)container.get(this.jump.getModeKey(), PersistentDataType.STRING);
            try {
                currentMode = Jump.DurabilityMode.valueOf(modeStr);
            }
            catch (IllegalArgumentException e) {
                currentMode = this.jump.getDurabilityMode();
            }
        } else {
            currentMode = this.jump.getDurabilityMode();
        }
        if (currentMode == Jump.DurabilityMode.USES && (remainingUses = this.jump.getRemainingUses(meta)) <= 0) {
            this.jump.handleExpiredTool(player, item);
            return;
        }
        if (this.worldGuardService != null && !this.worldGuardService.canBuild(player, player.getLocation())) {
            player.sendMessage(this.plugin.getLang("region-protected"));
            return;
        }
        if (this.plugin.getPlotService().isPlotSquaredEnabled() && !this.plugin.getPlotService().canBuild(player, player.getLocation())) {
            player.sendMessage(this.plugin.getLang("plot-protected"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        this.jump.useJump(player, item);
        if (usedHand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(item);
        }
    }
}

