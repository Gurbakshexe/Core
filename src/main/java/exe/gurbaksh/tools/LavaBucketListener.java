package exe.gurbaksh.tools;

import exe.gurbaksh.tools.LavaBucket;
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

public class LavaBucketListener
implements Listener {
    private final Tools plugin;
    private final LavaBucket lavaBucket;
    private WorldGuardService worldGuardService;

    public LavaBucketListener(Tools plugin) {
        this.plugin = plugin;
        this.lavaBucket = plugin.getLavaBucket();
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
        if (this.lavaBucket.isLavaBucket(mainHand)) {
            item = mainHand;
            usedHand = EquipmentSlot.HAND;
        } else if (this.lavaBucket.isLavaBucket(offHand)) {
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
        if (this.lavaBucket.isExpired(meta)) {
            this.lavaBucket.handleExpiredTool(player, item);
            return;
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        LavaBucket.DurabilityMode currentMode = null;
        if (container.has(this.lavaBucket.getModeKey(), PersistentDataType.STRING)) {
            String modeStr = (String)container.get(this.lavaBucket.getModeKey(), PersistentDataType.STRING);
            try {
                currentMode = LavaBucket.DurabilityMode.valueOf(modeStr);
            }
            catch (IllegalArgumentException e) {
                currentMode = this.lavaBucket.getDurabilityMode();
            }
        } else {
            currentMode = this.lavaBucket.getDurabilityMode();
        }
        if (currentMode == LavaBucket.DurabilityMode.USES && (remainingUses = this.lavaBucket.getRemainingUses(meta)) <= 0) {
            this.lavaBucket.handleExpiredTool(player, item);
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
        this.lavaBucket.useBucket(player, item);
        if (usedHand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(item);
        }
    }
}

