package exe.gurbaksh.crates.listeners;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.gui.ConfirmGUI;
import exe.gurbaksh.crates.gui.CrateGUI;
import exe.gurbaksh.crates.gui.RollingGUI;
import exe.gurbaksh.crates.manager.CrateManager;
import exe.gurbaksh.crates.utils.SoundUtil;
import exe.gurbaksh.crates.utils.ToolRewardFix;
import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class CrateListener
implements Listener {
    private final Crates plugin;

    public CrateListener(Crates plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        Location loc = block.getLocation();
        String crateName = this.plugin.getDataManager().getCrateAtLocation(loc);
        if (crateName == null) {
            return;
        }
        event.setCancelled(true);
        this.plugin.getLangManager().sendMessage(player, "messages.no-crate-bind", new Object[0]);
    }

    @EventHandler
    public void onCrateInteract(PlayerInteractEvent playerInteractEvent) {
        block7: {
            String string;
            CrateManager.CrateData crateData;
            Player player;
            block10: {
                block9: {
                    block8: {
                        String string2;
                        if (playerInteractEvent.getHand() != EquipmentSlot.HAND) {
                            return;
                        }
                        player = playerInteractEvent.getPlayer();
                        Block block = playerInteractEvent.getClickedBlock();
                        if (block == null || block.getType() == Material.AIR || (string2 = this.plugin.getDataManager().getCrateAtLocation(block.getLocation())) == null) break block7;
                        playerInteractEvent.setCancelled(true);
                        if (player.isSneaking() && player.hasPermission("crates.admin")) break block7;
                        crateData = this.plugin.getCrateManager().getCrate(string2);
                        if (crateData != null) break block8;
                        this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", string2);
                        break block7;
                    }
                    string = crateData.effect == null ? "CHOOSE" : crateData.effect.toUpperCase();
                    if (playerInteractEvent.getAction() == Action.LEFT_CLICK_BLOCK) break block9;
                    if (playerInteractEvent.getAction() == Action.RIGHT_CLICK_BLOCK) break block10;
                    break block7;
                }
                new CrateGUI(this.plugin, crateData, player).open();
                break block7;
            }
            if (string.equals("NOWAIT")) {
                this.handleLeftClick(player, crateData);
            } else if (string.equals("ROLLING")) {
                this.handleRollingClick(player, crateData);
            } else if (string.equals("CHOOSE")) {
                new CrateGUI(this.plugin, crateData, player).open();
            } else {
                SoundUtil.playSound(player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            }
        }
    }

    private void handleRollingClick(Player player, CrateManager.CrateData crateData) {
        int virtualCount;
        boolean hasVirtualKey;
        boolean hasPhysicalKey = false;
        for (ItemStack item : player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || (keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)) == null || !keyCrate.equalsIgnoreCase(crateData.name)) continue;
            hasPhysicalKey = true;
            break;
        }
        boolean bl = hasVirtualKey = (virtualCount = this.plugin.getKeyManager().getVirtualKeyCount(player, crateData.name)) > 0;
        if (!hasPhysicalKey && !hasVirtualKey) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-key", new Object[0]);
            SoundUtil.playSound(player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            return;
        }
        boolean hasFreeSlot = false;
        for (int i = 0; i <= 35; ++i) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() != Material.AIR) continue;
            hasFreeSlot = true;
            break;
        }
        if (!hasFreeSlot) {
            this.plugin.getLangManager().sendMessage(player, "messages.inventory-full", new Object[0]);
            SoundUtil.playSound(player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            return;
        }
        new RollingGUI(this.plugin, crateData, player).open();
    }

    private void handleLeftClick(Player player, CrateManager.CrateData crateData) {
        boolean hasItem;
        boolean hasVirtualKey;
        boolean hasPhysicalKey = false;
        int physicalCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || (keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)) == null || !keyCrate.equalsIgnoreCase(crateData.name)) continue;
            hasPhysicalKey = true;
            physicalCount += item.getAmount();
        }
        int virtualCount = this.plugin.getKeyManager().getVirtualKeyCount(player, crateData.name);
        boolean bl = hasVirtualKey = virtualCount > 0;
        if (!hasPhysicalKey && !hasVirtualKey) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-key", new Object[0]);
            SoundUtil.playSound(player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            return;
        }
        boolean hasFreeSlot = false;
        for (int i = 0; i <= 35; ++i) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() != Material.AIR) continue;
            hasFreeSlot = true;
            break;
        }
        if (!hasFreeSlot) {
            this.plugin.getLangManager().sendMessage(player, "messages.inventory-full", new Object[0]);
            SoundUtil.playSound(player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            return;
        }
        CrateManager.Reward selected = this.selectRewardByChance(crateData.rewards);
        if (selected == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-rewards", new Object[0]);
            return;
        }
        boolean hasCommands = selected.commands != null && !selected.commands.isEmpty();
        this.plugin.getEffectManager().playEffect("nowait", player, player.getLocation());
        boolean keyUsed = false;
        for (ItemStack item : player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || this.plugin.getKeyManager().getCrateFromKey(item) == null || !(keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)).equalsIgnoreCase(crateData.name)) continue;
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                item.setAmount(0);
            }
            keyUsed = true;
            break;
        }
        if (!keyUsed && hasVirtualKey) {
            this.plugin.getKeyManager().useVirtualKey(player, crateData.name);
            keyUsed = true;
        }
        if (!keyUsed) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-key", new Object[0]);
            return;
        }
        if (hasCommands) {
            for (String command : selected.commands) {
                String cmd = command.replace("%player%", player.getName());
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd));
            }
        }
        boolean bl2 = hasItem = selected.icon != null && selected.icon.getType() != Material.AIR;
        if (hasItem && !hasCommands) {
            player.getScheduler().run((Plugin)this.plugin, scheduledTask -> ToolRewardFix.addPrepared(player.getInventory(), new ItemStack[]{selected.icon.clone()}), null);
        }
        if (selected.broadcast) {
            this.sendBroadcast(player, crateData, selected);
        }
        player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {
            if (hasCommands) {
                this.plugin.getLangManager().sendMessage(player, "messages.reward-received", "reward", this.getRewardName(selected));
            } else if (hasItem) {
                String itemName = selected.icon.hasItemMeta() && selected.icon.getItemMeta().hasDisplayName() ? selected.icon.getItemMeta().getDisplayName() : this.formatMaterialName(selected.icon.getType().name());
                this.plugin.getLangManager().sendMessage(player, "messages.reward-received", "reward", itemName);
            } else {
                this.plugin.getLangManager().sendMessage(player, "messages.reward-received", "reward", "a Reward");
            }
            SoundUtil.playSound(player, this.plugin.getConfirmSound(), 0.5f, 1.0f);
        }, null);
    }

    private void sendBroadcast(Player player, CrateManager.CrateData crateData, CrateManager.Reward reward) {
        String finalFormatted;
        String formatted;
        List<String> messages;
        String rewardName = this.getRewardName(reward);
        if (this.plugin.getConfig().getBoolean("broadcast.module.chat.enabled", true)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.chat.message");
            for (String message : messages) {
                formatted = message.replace("%player%", player.getName()).replace("%crate%", crateData.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.broadcastMessage((String)finalFormatted));
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.actionbar.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.actionbar.message");
            for (String message : messages) {
                formatted = message.replace("%player%", player.getName()).replace("%crate%", crateData.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendActionBar(finalFormatted);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.title.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.title.message");
            for (String message : messages) {
                formatted = message.replace("%player%", player.getName()).replace("%crate%", crateData.name).replace("%reward%", rewardName);
                String title = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle(title, "", 10, 40, 10);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.subtitle.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.subtitle.message");
            for (String message : messages) {
                formatted = message.replace("%player%", player.getName()).replace("%crate%", crateData.name).replace("%reward%", rewardName);
                String subtitle = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle("", subtitle, 10, 40, 10);
                }
            }
        }
    }

    private String getRewardName(CrateManager.Reward reward) {
        if (reward.icon != null && reward.icon.hasItemMeta() && reward.icon.getItemMeta().hasDisplayName()) {
            return reward.icon.getItemMeta().getDisplayName();
        }
        if (reward.commands != null && !reward.commands.isEmpty()) {
            String firstCommand = reward.commands.get(0);
            if (firstCommand.contains(" ")) {
                return firstCommand.substring(0, firstCommand.indexOf(" "));
            }
            return firstCommand;
        }
        if (reward.icon != null) {
            return this.formatMaterialName(reward.icon.getType().name());
        }
        return "Belohnung";
    }

    private String formatMaterialName(String materialName) {
        String formatted = materialName.toLowerCase().replace("_", " ");
        String[] words = formatted.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            result.append(word.substring(0, 1).toUpperCase()).append(word.substring(1).toLowerCase()).append(" ");
        }
        return result.toString().trim();
    }

    @EventHandler
    public void onKeyUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }
        String crateName = this.plugin.getKeyManager().getCrateFromKey(item);
        if (crateName == null) {
            return;
        }
        event.setCancelled(true);
        this.plugin.getLangManager().sendMessage(player, "messages.no-crate-bind", new Object[0]);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Inventory inv = event.getInventory();
        if (inv == null) {
            return;
        }
        String title = event.getView().getTitle();
        boolean isCrateGUI = false;
        for (CrateManager.CrateData crate : this.plugin.getCrateManager().getAllCrates().values()) {
            if (!title.equals(crate.inventoryName)) continue;
            isCrateGUI = true;
            break;
        }
        if (isCrateGUI) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCrateGUIClick(InventoryClickEvent event) {
        String effect;
        String displayName;
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        Inventory inv = event.getInventory();
        String title = event.getView().getTitle();
        boolean isCrateGUI = false;
        String foundCrateName = null;
        for (CrateManager.CrateData crate : this.plugin.getCrateManager().getAllCrates().values()) {
            if (!title.equals(crate.inventoryName)) continue;
            isCrateGUI = true;
            foundCrateName = crate.name;
            break;
        }
        if (!isCrateGUI) {
            return;
        }
        event.setCancelled(true);
        SoundUtil.playSound(player, this.plugin.getClickSound(), 0.5f, 1.0f);
        if (event.getSlot() == inv.getSize() - 1) {
            return;
        }
        if (event.getCurrentItem() == null) {
            return;
        }
        String crateName = null;
        ItemStack hiddenItem = inv.getItem(inv.getSize() - 1);
        if (hiddenItem != null && hiddenItem.hasItemMeta() && hiddenItem.getItemMeta().hasDisplayName() && (displayName = hiddenItem.getItemMeta().getDisplayName()).startsWith("\u00a70\u00a70\u00a70")) {
            crateName = displayName.substring(6);
        }
        if (crateName == null) {
            crateName = foundCrateName;
        }
        if (crateName == null) {
            return;
        }
        CrateManager.CrateData crate = this.plugin.getCrateManager().getCrate(crateName);
        if (crate == null) {
            return;
        }
        String string = effect = crate.effect != null ? crate.effect.toUpperCase() : "CHOOSE";
        if (effect.equals("NOWAIT") || effect.equals("ROLLING")) {
            return;
        }
        if (effect.equals("CHOOSE")) {
            boolean hasVirtualKey;
            boolean hasPhysicalKey = false;
            int physicalCount = 0;
            for (ItemStack item : player.getInventory().getContents()) {
                String keyCrate;
                if (item == null || (keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)) == null || !keyCrate.equalsIgnoreCase(crate.name)) continue;
                hasPhysicalKey = true;
                physicalCount += item.getAmount();
            }
            int virtualCount = this.plugin.getKeyManager().getVirtualKeyCount(player, crate.name);
            boolean bl = hasVirtualKey = virtualCount > 0;
            if (!hasPhysicalKey && !hasVirtualKey) {
                this.plugin.getLangManager().sendMessage(player, "messages.no-key", new Object[0]);
                player.closeInventory();
                return;
            }
            for (CrateManager.Reward reward : crate.rewards) {
                if (reward.slot != event.getSlot()) continue;
                new ConfirmGUI(this.plugin, crate, reward, player).open();
                break;
            }
        }
    }

    private void giveReward(Player player, CrateManager.CrateData crate, CrateManager.Reward reward) {
        boolean keyUsed = false;
        for (ItemStack item : player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || this.plugin.getKeyManager().getCrateFromKey(item) == null || !(keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)).equalsIgnoreCase(crate.name)) continue;
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                item.setAmount(0);
            }
            keyUsed = true;
            break;
        }
        if (!keyUsed && this.plugin.getKeyManager().hasVirtualKey(player, crate.name)) {
            this.plugin.getKeyManager().useVirtualKey(player, crate.name);
            keyUsed = true;
        }
        if (!keyUsed) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-key", new Object[0]);
            return;
        }
        for (String command : reward.commands) {
            String cmd = command.replace("%player%", player.getName());
            Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd);
        }
        if (reward.icon != null) {
            ToolRewardFix.addPrepared(player.getInventory(), new ItemStack[]{reward.icon.clone()});
        }
        String itemName = reward.icon.hasItemMeta() && reward.icon.getItemMeta().hasDisplayName() ? reward.icon.getItemMeta().getDisplayName() : this.formatMaterialName(reward.icon.getType().name());
        this.plugin.getLangManager().sendMessage(player, "messages.reward-received", "reward", itemName);
        SoundUtil.playSound(player, this.plugin.getConfirmSound(), 0.5f, 1.0f);
        player.closeInventory();
    }

    private CrateManager.Reward selectRewardByChance(List<CrateManager.Reward> rewards) {
        double totalChance = 0.0;
        for (CrateManager.Reward reward : rewards) {
            totalChance += reward.chance;
        }
        if (totalChance <= 0.0) {
            return null;
        }
        Random random = new Random();
        double randomValue = random.nextDouble() * totalChance;
        double currentSum = 0.0;
        for (CrateManager.Reward reward : rewards) {
            if (!(randomValue <= (currentSum += reward.chance))) continue;
            return reward;
        }
        return rewards.isEmpty() ? null : rewards.get(0);
    }
}

