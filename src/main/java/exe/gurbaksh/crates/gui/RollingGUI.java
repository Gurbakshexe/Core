package exe.gurbaksh.crates.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.manager.CrateManager;
import exe.gurbaksh.crates.manager.EffectManager;
import exe.gurbaksh.crates.utils.SoundUtil;
import exe.gurbaksh.crates.utils.ToolRewardFix;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class RollingGUI
implements Listener {
    private final Crates plugin;
    private final CrateManager.CrateData crateData;
    private final Player player;
    private final EffectManager.RollingData rollingData;
    private Inventory inventory;
    private ScheduledTask rollingTask;
    private int currentIndex = 0;
    private int frameCounter = 0;
    private boolean isRolling = true;
    private final List<Integer> rewardSlots;
    private CrateManager.Reward selectedReward;
    private boolean rewardGiven = false;
    private boolean keyConsumed = false;
    private boolean rewardProcessing = false;
    private List<ItemStack> rollingRewards = new ArrayList<ItemStack>();
    private List<Material> glassColors;
    private String rollingSound;
    private String rewardGetSound;

    public RollingGUI(Crates plugin, CrateManager.CrateData crateData, Player player) {
        this.plugin = plugin;
        this.crateData = crateData;
        this.player = player;
        this.rollingData = plugin.getEffectManager().getRollingData("rolling");
        this.rewardSlots = this.rollingData != null ? this.rollingData.rewardItemSlots : new ArrayList();
        this.glassColors = this.rollingData != null ? this.rollingData.rollingItems : new ArrayList();
        if (this.rollingData != null) {
            this.rollingSound = this.rollingData.rollingSound;
            this.rewardGetSound = this.rollingData.rewardGetSound;
        }
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
        for (CrateManager.Reward reward : crateData.rewards) {
            this.rollingRewards.add(reward.icon.clone());
        }
    }

    public void open() {
        if (this.rollingData == null) {
            return;
        }
        this.selectedReward = this.selectRandomReward();
        if (this.selectedReward == null) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.no-rewards", new Object[0]);
            return;
        }
        if (!this.hasEnoughInventorySpace(this.selectedReward.icon, this.selectedReward.icon.getAmount())) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.inventory-full", new Object[0]);
            return;
        }
        if (!this.consumeKey()) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.no-key", new Object[0]);
            return;
        }
        this.keyConsumed = true;
        int size = this.rollingData.rows * 9;
        String title = ColorUtils.color(this.rollingData.name);
        this.inventory = Bukkit.createInventory(null, (int)size, (String)title);
        this.fillInventory();
        this.player.openInventory(this.inventory);
        this.startRolling();
    }

    private void fillInventory() {
        Material aboveBelowMaterial;
        for (int slot = 0; slot < this.inventory.getSize(); ++slot) {
            this.updateSlotItem(slot);
        }
        if (this.rollingData.aboveBelowItemReward != null && !this.rollingData.aboveBelowItemReward.isEmpty() && (aboveBelowMaterial = Material.getMaterial((String)this.rollingData.aboveBelowItemReward.toUpperCase())) != null) {
            ItemStack aboveBelowItem = new ItemStack(aboveBelowMaterial);
            ItemMeta meta = aboveBelowItem.getItemMeta();
            meta.setDisplayName(" ");
            aboveBelowItem.setItemMeta(meta);
            int centerSlot = 13;
            int aboveSlot = centerSlot - 9;
            int belowSlot = centerSlot + 9;
            if (aboveSlot >= 0 && aboveSlot < this.inventory.getSize()) {
                this.inventory.setItem(aboveSlot, aboveBelowItem.clone());
            }
            if (belowSlot >= 0 && belowSlot < this.inventory.getSize()) {
                this.inventory.setItem(belowSlot, aboveBelowItem.clone());
            }
        }
    }

    private void updateSlotItem(int slot) {
        boolean isCenterAboveBelowSlot;
        boolean isRewardSlot = this.rewardSlots.contains(slot);
        int centerSlot = 13;
        boolean bl = isCenterAboveBelowSlot = slot == centerSlot - 9 || slot == centerSlot + 9;
        if (isRewardSlot && !this.rollingRewards.isEmpty() && this.isRolling) {
            int rewardIndex = (this.currentIndex + slot) % this.rollingRewards.size();
            ItemStack rewardItem = this.rollingRewards.get(rewardIndex).clone();
            this.inventory.setItem(slot, rewardItem);
        } else if (!isCenterAboveBelowSlot && !isRewardSlot) {
            if (this.glassColors.isEmpty()) {
                return;
            }
            int glassIndex = (this.currentIndex + slot * 7) % this.glassColors.size();
            Material material = this.glassColors.get(glassIndex);
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
            this.inventory.setItem(slot, item);
        }
    }

    private void updateRollingAnimation() {
        for (int slot = 0; slot < this.inventory.getSize(); ++slot) {
            this.updateSlotItem(slot);
        }
        if (this.rollingSound != null && !this.rollingSound.isEmpty()) {
            SoundUtil.playSound(this.player, this.rollingSound, 0.5f, 1.0f);
        }
    }

    private void startRolling() {
        int paperFrames;
        int targetSpeedMs = this.rollingData.rollingSpeed;
        int targetDurationMs = this.rollingData.rollingDuration;
        int maxFrames = paperFrames = targetDurationMs / targetSpeedMs;
        this.currentIndex = 0;
        this.frameCounter = 0;
        this.rollingTask = this.player.getScheduler().runAtFixedRate((Plugin)this.plugin, scheduledTask -> {
            if (!this.isRolling) {
                return;
            }
            ++this.currentIndex;
            this.updateRollingAnimation();
            ++this.frameCounter;
            if (this.frameCounter >= maxFrames && this.isRolling) {
                this.stopRollingAndGiveReward();
            }
        }, null, 1L, 1L);
    }

    private void stopRollingAndGiveReward() {
        if (this.rewardProcessing) {
            return;
        }
        this.rewardProcessing = true;
        if (this.rollingTask != null && !this.rollingTask.isCancelled()) {
            this.rollingTask.cancel();
        }
        this.isRolling = false;
        if (this.rewardGetSound != null && !this.rewardGetSound.isEmpty()) {
            SoundUtil.playSound(this.player, this.rewardGetSound, 0.5f, 1.0f);
        }
        int centerSlot = 13;
        this.inventory.setItem(centerSlot, this.selectedReward.icon.clone());
        Random random = new Random();
        for (int slot = 0; slot < this.inventory.getSize(); ++slot) {
            boolean isCenterAboveBelowSlot;
            if (slot == centerSlot) continue;
            boolean bl = isCenterAboveBelowSlot = slot == centerSlot - 9 || slot == centerSlot + 9;
            if (isCenterAboveBelowSlot || this.glassColors.isEmpty()) continue;
            Material material = this.glassColors.get(random.nextInt(this.glassColors.size()));
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
            this.inventory.setItem(slot, item);
        }
        this.player.getScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> {
            this.giveReward();
            this.rewardGiven = true;
            this.player.closeInventory();
        }, null, 20L);
    }

    private boolean consumeKey() {
        for (ItemStack item : this.player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || this.plugin.getKeyManager().getCrateFromKey(item) == null || (keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)) == null || !keyCrate.equalsIgnoreCase(this.crateData.name)) continue;
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                item.setAmount(0);
            }
            return true;
        }
        if (this.plugin.getKeyManager().getVirtualKeyCount(this.player, this.crateData.name) > 0) {
            this.plugin.getKeyManager().useVirtualKey(this.player, this.crateData.name);
            return true;
        }
        return false;
    }

    private void giveReward() {
        boolean hasItem;
        if (this.rewardGiven) {
            return;
        }
        if (this.selectedReward == null) {
            return;
        }
        this.rewardGiven = true;
        boolean hasCommands = this.selectedReward.commands != null && !this.selectedReward.commands.isEmpty();
        boolean bl = hasItem = this.selectedReward.icon != null && this.selectedReward.icon.getType() != Material.AIR;
        if (hasCommands) {
            for (String command : this.selectedReward.commands) {
                String cmd = command.replace("%player%", this.player.getName());
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd));
            }
        }
        if (hasItem && !hasCommands) {
            ToolRewardFix.addPrepared(this.player.getInventory(), new ItemStack[]{this.selectedReward.icon.clone()});
        }
        if (this.selectedReward.broadcast) {
            this.sendBroadcast();
        }
        this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {
            if (hasCommands) {
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", this.getRewardDisplayName());
            } else if (hasItem) {
                String itemName = this.selectedReward.icon.hasItemMeta() && this.selectedReward.icon.getItemMeta().hasDisplayName() ? this.selectedReward.icon.getItemMeta().getDisplayName() : this.formatMaterialName(this.selectedReward.icon.getType().name());
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", itemName);
            } else {
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", "a Reward");
            }
        }, null);
    }

    private void sendBroadcast() {
        String finalFormatted;
        String formatted;
        List<String> messages;
        String rewardName = this.getRewardDisplayName();
        if (this.plugin.getConfig().getBoolean("broadcast.module.chat.enabled", true)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.chat.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crateData.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.broadcastMessage((String)finalFormatted));
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.actionbar.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.actionbar.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crateData.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendActionBar(finalFormatted);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.title.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.title.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crateData.name).replace("%reward%", rewardName);
                String title = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle(title, "", 10, 40, 10);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.subtitle.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.subtitle.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crateData.name).replace("%reward%", rewardName);
                String subtitle = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle("", subtitle, 10, 40, 10);
                }
            }
        }
    }

    private String getRewardDisplayName() {
        if (this.selectedReward.icon != null && this.selectedReward.icon.hasItemMeta() && this.selectedReward.icon.getItemMeta().hasDisplayName()) {
            return this.selectedReward.icon.getItemMeta().getDisplayName();
        }
        if (this.selectedReward.commands != null && !this.selectedReward.commands.isEmpty()) {
            String firstCommand = this.selectedReward.commands.get(0);
            if (firstCommand.contains(" ")) {
                return firstCommand.substring(0, firstCommand.indexOf(" "));
            }
            return firstCommand;
        }
        if (this.selectedReward.icon != null) {
            return this.formatMaterialName(this.selectedReward.icon.getType().name());
        }
        return "Reward";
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

    private CrateManager.Reward selectRandomReward() {
        if (this.crateData.rewards.isEmpty()) {
            return null;
        }
        double totalChance = 0.0;
        for (CrateManager.Reward reward : this.crateData.rewards) {
            totalChance += reward.chance;
        }
        Random random = new Random();
        double randomValue = random.nextDouble() * totalChance;
        double currentSum = 0.0;
        for (CrateManager.Reward reward : this.crateData.rewards) {
            if (!(randomValue <= (currentSum += reward.chance))) continue;
            return reward;
        }
        return this.crateData.rewards.get(0);
    }

    private boolean hasEnoughInventorySpace(ItemStack rewardItem, int amount) {
        if (rewardItem == null || rewardItem.getType() == Material.AIR) {
            return true;
        }
        int freeSlots = 0;
        for (int i = 0; i <= 35; ++i) {
            ItemStack item = this.player.getInventory().getItem(i);
            if (item != null && item.getType() != Material.AIR) continue;
            ++freeSlots;
        }
        return freeSlots > 0;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent inventoryCloseEvent) {
        HumanEntity humanEntity;
        if (inventoryCloseEvent.getInventory().equals((Object)this.inventory) && (humanEntity = inventoryCloseEvent.getPlayer()) instanceof Player && (humanEntity = (Player)humanEntity).equals((Object)this.player) && (!this.isRolling || this.rewardGiven)) {
            if (this.rollingTask != null && !this.rollingTask.isCancelled()) {
                this.rollingTask.cancel();
            }
            InventoryClickEvent.getHandlerList().unregister((Listener)this);
            InventoryDragEvent.getHandlerList().unregister((Listener)this);
            InventoryCloseEvent.getHandlerList().unregister((Listener)this);
        }
    }

    private /* synthetic */ void lambda$onInventoryClose$0(ScheduledTask scheduledTask) {
        this.giveReward();
        this.rewardGiven = true;
    }
}

