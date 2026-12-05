package exe.gurbaksh.tools;

import exe.gurbaksh.tools.Drill;
import exe.gurbaksh.tools.EnderPearl;
import exe.gurbaksh.tools.Hoe;
import exe.gurbaksh.tools.Shovel;
import exe.gurbaksh.tools.Tools;
import exe.gurbaksh.tools.TreeChopper;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class ToolExpiryChecker {
    private final Tools plugin;
    private boolean running = false;
    private static final int DEFAULT_CHECK_INTERVAL = 10;
    private Object taskId = null;

    public ToolExpiryChecker(Tools plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (this.running) {
            return;
        }
        this.running = true;
        int checkInterval = 200;
        if (this.plugin.isFolia()) {
            this.plugin.getServer().getGlobalRegionScheduler().runAtFixedRate((Plugin)this.plugin, scheduledTask -> {
                if (this.running) {
                    this.checkAllOnlinePlayers();
                } else {
                    scheduledTask.cancel();
                }
            }, 100L, (long)checkInterval);
        } else {
            int taskIdInt = this.plugin.getServer().getScheduler().scheduleSyncRepeatingTask((Plugin)this.plugin, () -> {
                if (this.running) {
                    this.checkAllOnlinePlayers();
                }
            }, 100L, (long)checkInterval);
            this.taskId = taskIdInt;
        }
    }

    public void stop() {
        this.running = false;
        if (!this.plugin.isFolia() && this.taskId instanceof Integer) {
            this.plugin.getServer().getScheduler().cancelTask(((Integer)this.taskId).intValue());
        }
    }

    private void checkAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.checkPlayerInventory(player);
        }
    }

    private void checkPlayerInventory(Player player) {
        ItemStack[] itemStackArray = player.getInventory().getContents();
        for (int i = 0; i < itemStackArray.length; ++i) {
            ItemStack itemStack = itemStackArray[i];
            if (itemStack == null) continue;
            this.checkItemExpiry(player, itemStack);
        }
    }

    /*
     * WARNING - void declaration
     */
    private void checkItemExpiry(Player player, ItemStack itemStack) {
        ItemStack item = itemStack;
        if (!itemStack.hasItemMeta()) {
            return;
        }
        if (this.plugin.getDrill().isDrill((ItemStack)item)) {
            this.checkToolExpiry((Player)player, (ItemStack)item, this.plugin.getDrill());
        } else if (this.plugin.getTreeChopper().isTreeChopper((ItemStack)item)) {
            this.checkToolExpiry((Player)player, (ItemStack)item, this.plugin.getTreeChopper());
        } else if (this.plugin.getShovel().isShovel((ItemStack)item)) {
            this.checkToolExpiry((Player)player, (ItemStack)item, this.plugin.getShovel());
        } else if (this.plugin.getHoe().isHoe((ItemStack)item)) {
            this.checkToolExpiry((Player)player, (ItemStack)item, this.plugin.getHoe());
        } else if (this.plugin.getEnderPearl().isEnderPearl((ItemStack)item)) {
            this.checkToolExpiry((Player)player, (ItemStack)item, this.plugin.getEnderPearl());
        }
    }

    private void checkToolExpiry(Player player, ItemStack item, Object tool) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }
        if (tool instanceof Drill) {
            Drill drill = (Drill)tool;
            if (drill.isExpired(meta)) {
                this.plugin.runEntity((Entity)player, () -> drill.handleExpiredTool(player, item));
                return;
            }
            if (drill.getDurabilityMode() == Drill.DurabilityMode.TIME) {
                drill.updateLore(meta);
                item.setItemMeta(meta);
            }
        } else if (tool instanceof TreeChopper) {
            TreeChopper treeChopper = (TreeChopper)tool;
            if (treeChopper.isExpired(meta)) {
                this.plugin.runEntity((Entity)player, () -> treeChopper.handleExpiredTool(player, item));
                return;
            }
            if (treeChopper.getDurabilityMode() == TreeChopper.DurabilityMode.TIME) {
                treeChopper.updateLore(meta);
                item.setItemMeta(meta);
            }
        } else if (tool instanceof Shovel) {
            Shovel shovel = (Shovel)tool;
            if (shovel.isExpired(meta)) {
                this.plugin.runEntity((Entity)player, () -> shovel.handleExpiredTool(player, item));
                return;
            }
            if (shovel.getDurabilityMode() == Shovel.DurabilityMode.TIME) {
                shovel.updateLore(meta);
                item.setItemMeta(meta);
            }
        } else if (tool instanceof Hoe) {
            Hoe hoe = (Hoe)tool;
            if (hoe.isExpired(meta)) {
                this.plugin.runEntity((Entity)player, () -> hoe.handleExpiredTool(player, item));
                return;
            }
            if (hoe.getDurabilityMode() == Hoe.DurabilityMode.TIME) {
                hoe.updateLore(meta);
                item.setItemMeta(meta);
            }
        } else if (tool instanceof EnderPearl) {
            EnderPearl enderPearl = (EnderPearl)tool;
            if (enderPearl.isExpired(meta)) {
                this.plugin.runEntity((Entity)player, () -> enderPearl.handleExpiredTool(player, item));
                return;
            }
            if (enderPearl.getDurabilityMode() == EnderPearl.DurabilityMode.TIME) {
                enderPearl.updateLore(meta);
                item.setItemMeta(meta);
            }
        }
    }
}

