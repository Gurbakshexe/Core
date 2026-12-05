package exe.gurbaksh.crates.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.gui.CrateGUI;
import exe.gurbaksh.crates.manager.CrateManager;
import exe.gurbaksh.crates.utils.SoundUtil;
import exe.gurbaksh.crates.utils.ToolRewardFix;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class ConfirmGUI
implements Listener {
    private final Crates plugin;
    private final CrateManager.CrateData crate;
    private final CrateManager.Reward reward;
    private final Player player;
    private Inventory inventory;
    private final Map<Integer, String> slotActions = new HashMap<Integer, String>();

    public ConfirmGUI(Crates plugin, CrateManager.CrateData crate, CrateManager.Reward reward, Player player) {
        this.plugin = plugin;
        this.crate = crate;
        this.reward = reward;
        this.player = player;
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void open() {
        File guiFile = new File(this.plugin.getDataFolder(), "gui/confirm-gui.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)guiFile);
        ConfigurationSection invSection = config.getConfigurationSection("inventory");
        int rows = invSection != null ? invSection.getInt("rows", 3) : 3;
        String title = invSection != null ? ColorUtils.color(invSection.getString("name", "&8\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d")) : "&8\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d";
        this.inventory = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.slotActions.clear();
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ItemStack item;
                ConfigurationSection iconSection;
                int slot;
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection == null || (slot = itemSection.getInt("slot", -1)) < 0 || slot >= rows * 9 || (iconSection = itemSection.getConfigurationSection("icon")) == null || (item = this.createItemFromConfig(iconSection)) == null) continue;
                this.inventory.setItem(slot, item);
                String action = itemSection.getString("action", key);
                this.slotActions.put(slot, action);
            }
        }
        if (this.slotActions.isEmpty()) {
            this.setDefaultItems();
        }
        if (this.reward.icon != null) {
            this.inventory.setItem(13, this.reward.icon.clone());
        }
        this.player.openInventory(this.inventory);
    }

    private ItemStack createItemFromConfig(ConfigurationSection section) {
        String name;
        Material material;
        String materialName = section.getString("material", "STONE");
        if (materialName.equals("%item%")) {
            if (this.reward.icon != null) {
                return this.reward.icon.clone();
            }
            materialName = "STONE";
        }
        if ((material = Material.getMaterial((String)materialName)) == null) {
            material = Material.STONE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (section.contains("name") && (name = section.getString("name")) != null) {
            name = name.replace("%item_name%", this.getItemDisplayName());
            meta.setDisplayName(ColorUtils.color(name));
        }
        if (section.contains("lore")) {
            List lore = section.getStringList("lore").stream().map(line -> line.replace("%item_name%", this.getItemDisplayName())).map(ColorUtils::color).collect(Collectors.toList());
            meta.setLore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private String getItemDisplayName() {
        if (this.reward.icon == null) {
            return "Item";
        }
        if (this.reward.icon.hasItemMeta() && this.reward.icon.getItemMeta().hasDisplayName()) {
            return this.reward.icon.getItemMeta().getDisplayName();
        }
        return this.formatMaterialName(this.reward.icon.getType().name());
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

    private void setDefaultItems() {
        ItemStack confirm = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
        ItemMeta confirmMeta = confirm.getItemMeta();
        confirmMeta.setDisplayName(ColorUtils.color("&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d"));
        confirm.setItemMeta(confirmMeta);
        this.inventory.setItem(15, confirm);
        this.slotActions.put(15, "confirm");
        ItemStack deny = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta denyMeta = deny.getItemMeta();
        denyMeta.setDisplayName(ColorUtils.color("&#fc0404\u1d05\u1d07\u0274\u028f"));
        deny.setItemMeta(denyMeta);
        this.inventory.setItem(11, deny);
        this.slotActions.put(11, "deny");
    }

    @EventHandler
    public void onConfirmClick(InventoryClickEvent event) {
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
        int slot = event.getSlot();
        String action = this.slotActions.get(slot);
        if (action != null) {
            switch (action.toLowerCase()) {
                case "confirm": {
                    this.giveReward();
                    break;
                }
                case "deny": {
                    SoundUtil.playSound(this.player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
                    this.player.closeInventory();
                    this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> new CrateGUI(this.plugin, this.crate, this.player).open(), null);
                    break;
                }
                default: {
                    SoundUtil.playSound(this.player, this.plugin.getClickSound(), 0.5f, 1.0f);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getPlayer();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        InventoryClickEvent.getHandlerList().unregister((Listener)this);
        InventoryCloseEvent.getHandlerList().unregister((Listener)this);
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

    private void giveReward() {
        boolean hasItem;
        boolean hasCommands = this.reward.commands != null && !this.reward.commands.isEmpty();
        boolean bl = hasItem = this.reward.icon != null && this.reward.icon.getType() != Material.AIR && !hasCommands;
        if (!this.hasEnoughInventorySpace(this.reward.icon, this.reward.icon.getAmount())) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.inventory-full", new Object[0]);
            SoundUtil.playSound(this.player, this.plugin.getDeniedSound(), 0.5f, 1.0f);
            return;
        }
        boolean keyUsed = false;
        for (ItemStack item : this.player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || this.plugin.getKeyManager().getCrateFromKey(item) == null || !(keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)).equalsIgnoreCase(this.crate.name)) continue;
            if (item.getAmount() > 1) {
                item.setAmount(item.getAmount() - 1);
            } else {
                item.setAmount(0);
            }
            keyUsed = true;
            break;
        }
        if (!keyUsed && this.plugin.getKeyManager().hasVirtualKey(this.player, this.crate.name)) {
            keyUsed = this.plugin.getKeyManager().useVirtualKey(this.player, this.crate.name);
        }
        if (!keyUsed) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.no-key", new Object[0]);
            this.player.closeInventory();
            return;
        }
        if (hasCommands) {
            for (String command : this.reward.commands) {
                String cmd = command.replace("%player%", this.player.getName());
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd));
            }
        }
        if (hasItem) {
            this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> ToolRewardFix.addPrepared(this.player.getInventory(), new ItemStack[]{this.reward.icon.clone()}), null);
        }
        if (this.reward.broadcast) {
            this.sendBroadcast();
        }
        this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {
            if (hasCommands) {
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", this.getRewardName());
            } else if (hasItem) {
                String itemName = this.reward.icon.hasItemMeta() && this.reward.icon.getItemMeta().hasDisplayName() ? this.reward.icon.getItemMeta().getDisplayName() : this.formatMaterialName(this.reward.icon.getType().name());
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", itemName);
            } else {
                this.plugin.getLangManager().sendMessage(this.player, "messages.reward-received", "reward", "a reward");
            }
            SoundUtil.playSound(this.player, this.plugin.getConfirmSound(), 0.5f, 1.0f);
            this.player.closeInventory();
        }, null);
    }

    private void sendBroadcast() {
        String finalFormatted;
        String formatted;
        List<String> messages;
        String rewardName = this.getRewardName();
        if (this.plugin.getConfig().getBoolean("broadcast.module.chat.enabled", true)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.chat.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crate.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, task -> Bukkit.broadcastMessage((String)finalFormatted));
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.actionbar.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.actionbar.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crate.name).replace("%reward%", rewardName);
                finalFormatted = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendActionBar(finalFormatted);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.title.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.title.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crate.name).replace("%reward%", rewardName);
                String title = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle(title, "", 10, 40, 10);
                }
            }
        }
        if (this.plugin.getConfig().getBoolean("broadcast.module.subtitle.enabled", false)) {
            messages = this.plugin.getConfig().getStringList("broadcast.module.subtitle.message");
            for (String message : messages) {
                formatted = message.replace("%player%", this.player.getName()).replace("%crate%", this.crate.name).replace("%reward%", rewardName);
                String subtitle = ColorUtils.color(formatted);
                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendTitle("", subtitle, 10, 40, 10);
                }
            }
        }
    }

    private String getRewardName() {
        if (this.reward.icon != null && this.reward.icon.hasItemMeta() && this.reward.icon.getItemMeta().hasDisplayName()) {
            return this.reward.icon.getItemMeta().getDisplayName();
        }
        if (this.reward.commands != null && !this.reward.commands.isEmpty()) {
            String firstCommand = this.reward.commands.get(0);
            if (firstCommand.contains(" ")) {
                return firstCommand.substring(0, firstCommand.indexOf(" "));
            }
            return firstCommand;
        }
        if (this.reward.icon != null) {
            return this.formatMaterialName(this.reward.icon.getType().name());
        }
        return "Reward";
    }
}

