package exe.gurbaksh.crates.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.gui.CrateGUI$OpenConfirmTask;
import exe.gurbaksh.crates.manager.CrateManager;
import java.io.File;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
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

public class CrateGUI
implements Listener {
    private final Crates plugin;
    private final CrateManager.CrateData crateData;
    private final Player player;
    private Inventory inventory;
    private boolean hasBackButton = false;
    private int backButtonSlot = -1;

    public CrateGUI(Crates plugin, CrateManager.CrateData crateData, Player player) {
        this.plugin = plugin;
        this.crateData = crateData;
        this.player = player;
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void open() {
        ItemStack backButton;
        int size = this.crateData.rows * 9;
        this.loadBackButtonConfig();
        this.inventory = Bukkit.createInventory(null, (int)size, (String)this.crateData.inventoryName);
        if (this.crateData.fillerItem != null) {
            for (int i = 0; i < size; ++i) {
                if (this.isRewardSlot(i) || this.backButtonSlot != -1 && i == this.backButtonSlot) continue;
                this.inventory.setItem(i, this.crateData.fillerItem.clone());
            }
        }
        for (CrateManager.Reward reward : this.crateData.rewards) {
            if (reward.slot >= size) continue;
            this.inventory.setItem(reward.slot, reward.icon.clone());
        }
        if (this.hasBackButton && this.backButtonSlot >= 0 && this.backButtonSlot < size && (backButton = this.createBackButton()) != null) {
            this.inventory.setItem(this.backButtonSlot, backButton);
        }
        this.player.openInventory(this.inventory);
    }

    private void loadBackButtonConfig() {
        File file = new File(this.plugin.getDataFolder(), "crates/" + this.crateData.name + ".yml");
        if (!file.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        String rootKey = this.findRootKey(config);
        if (rootKey == null) {
            return;
        }
        ConfigurationSection backButtonSection = config.getConfigurationSection(rootKey + ".back-button");
        if (backButtonSection == null) {
            return;
        }
        this.hasBackButton = backButtonSection.getBoolean("enable", false);
        if (this.hasBackButton) {
            this.backButtonSlot = backButtonSection.getInt("slot", -1);
            if (this.backButtonSlot < 0 || this.backButtonSlot >= this.crateData.rows * 9) {
                this.hasBackButton = false;
            }
        }
    }

    private String findRootKey(YamlConfiguration config) {
        Set<String> rootKeys = config.getKeys(false);
        for (String key : rootKeys) {
            if (!config.contains(key + ".inventory")) continue;
            return key;
        }
        return this.crateData.name + "-crate";
    }

    private ItemStack createBackButton() {
        File file = new File(this.plugin.getDataFolder(), "crates/" + this.crateData.name + ".yml");
        if (!file.exists()) {
            return null;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        String rootKey = this.findRootKey(config);
        if (rootKey == null) {
            return null;
        }
        ConfigurationSection backButtonSection = config.getConfigurationSection(rootKey + ".back-button");
        if (backButtonSection == null) {
            return null;
        }
        String materialName = backButtonSection.getString("material", "RED_STAINED_GLASS_PANE");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.RED_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String displayName = backButtonSection.getString("displayname", "&cClose");
        meta.setDisplayName(ColorUtils.color(displayName));
        if (backButtonSection.contains("lore")) {
            List lore = backButtonSection.getStringList("lore").stream().map(ColorUtils::color).collect(Collectors.toList());
            meta.setLore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private boolean isRewardSlot(int slot) {
        return this.crateData.rewards.stream().anyMatch(r -> r.slot == slot);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent inventoryClickEvent) {
        HumanEntity humanEntity;
        if (inventoryClickEvent.getInventory().equals((Object)this.inventory) && (humanEntity = inventoryClickEvent.getWhoClicked()) instanceof Player && (humanEntity = (Player)humanEntity).equals((Object)this.player)) {
            inventoryClickEvent.setCancelled(true);
            int n = inventoryClickEvent.getSlot();
            if (this.hasBackButton && n == this.backButtonSlot) {
                this.player.closeInventory();
            } else if (this.crateData.effect != null && this.crateData.effect.equalsIgnoreCase("CHOOSE")) {
                for (CrateManager.Reward reward : this.crateData.rewards) {
                    if (reward.slot != n) continue;
                    this.player.getScheduler().run((Plugin)this.plugin, (Consumer)new CrateGUI$OpenConfirmTask(this.plugin, this.crateData, reward, this.player), null);
                    break;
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
}

