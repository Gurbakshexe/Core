package exe.gurbaksh.shards.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Sched;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shards.manager.ShardManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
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
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;

public class UpgradeGUI
implements Listener {
    private final FeatureModule plugin;
    private FileConfiguration upgradeConfig;
    private final Map<Player, Inventory> openUpgradeGUIs = new ConcurrentHashMap<Player, Inventory>();
    private Economy economy;
    private ShardManager shardManager;
    private final Map<UUID, Long> lastMessageTime = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Long> lastUpgradeTime = new ConcurrentHashMap<UUID, Long>();

    public UpgradeGUI(FeatureModule plugin) {
        this.plugin = plugin;
        this.setupEconomy();
        this.setupGemManager();
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        this.loadUpgradeConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private void setupEconomy() {
        if (CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "Vault") == null) {
            return;
        }
        ServicesManager servicesManager = this.plugin.getServer().getServicesManager();
        RegisteredServiceProvider<Economy> registration = servicesManager.getRegistration(Economy.class);
        this.economy = registration != null ? (Economy)registration.getProvider() : null;
    }

    private void setupGemManager() {
        if (this.plugin instanceof ShardsPlugin) {
            this.shardManager = ((ShardsPlugin)this.plugin).getShardManager();
        }
    }

    public void loadUpgradeConfig() {
        File upgradeFile;
        File guiFolder = new File(this.plugin.getDataFolder(), "GUI");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        if (!(upgradeFile = new File(guiFolder, "gui.upgrade.yml")).exists()) {
            this.copyFromResources();
        }
        this.upgradeConfig = YamlConfiguration.loadConfiguration((File)upgradeFile);
        if (this.upgradeConfig.getKeys(false).isEmpty()) {
            // empty if block
        }
    }

    private void copyFromResources() {
        String resourcePath = "GUI/gui.upgrade.yml";
        try (InputStream in = this.plugin.getResource(resourcePath);){
            if (in == null) {
                return;
            }
            File guiFolder = new File(this.plugin.getDataFolder(), "GUI");
            File upgradeFile = new File(guiFolder, "gui.upgrade.yml");
            Files.copy(in, upgradeFile.toPath(), new CopyOption[0]);
        }
        catch (IOException e) {
            CoreLog.error("UpgradeGUI", e);
        }
    }

    public void openUpgradeGUI(Player player) {
        if (this.shardManager != null && !this.shardManager.isLevelSystemEnabled()) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin) {
            Player finalPlayer = player;
            ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> {
                try {
                    ShardsPlugin gemsPlugin;
                    String currency;
                    double balance = 0.0;
                    int currentLevel = 1;
                    int gemsPerMinute = 1;
                    double upgradeCost = 0.0;
                    String string = currency = this.shardManager != null ? this.shardManager.getUpgradeCurrency() : "VAULT";
                    if (currency.equalsIgnoreCase("VAULT") && this.economy != null) {
                        balance = this.economy.getBalance((OfflinePlayer)finalPlayer);
                    } else if (currency.equalsIgnoreCase("DonutShards") && this.plugin instanceof ShardsPlugin) {
                        gemsPlugin = (ShardsPlugin)this.plugin;
                        balance = gemsPlugin.getDatabaseManager().getShards(finalPlayer.getUniqueId());
                    }
                    if (this.plugin instanceof ShardsPlugin && this.shardManager != null) {
                        gemsPlugin = (ShardsPlugin)this.plugin;
                        UUID playerId = finalPlayer.getUniqueId();
                        currentLevel = gemsPlugin.getDatabaseManager().getShardLevel(playerId);
                        gemsPerMinute = this.shardManager.getShardsPerMinute(finalPlayer);
                        upgradeCost = this.shardManager.getUpgradeCost(currentLevel);
                    }
                    Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)this.getGUITitle());
                    if (this.isBackgroundFillEnabled()) {
                        ItemStack background = this.getBackgroundItem();
                        for (int slot : this.getBackgroundSlots()) {
                            if (slot < 0 || slot >= gui.getSize()) continue;
                            gui.setItem(slot, background);
                        }
                    }
                    this.setConfiguredItem(gui, "close", finalPlayer, balance, currentLevel, gemsPerMinute, upgradeCost);
                    this.setConfiguredItem(gui, "info", finalPlayer, balance, currentLevel, gemsPerMinute, upgradeCost);
                    this.setConfiguredItem(gui, "upgrade", finalPlayer, balance, currentLevel, gemsPerMinute, upgradeCost);
                    finalPlayer.openInventory(gui);
                    this.openUpgradeGUIs.put(finalPlayer, gui);
                }
                catch (Exception e) {
                    CoreLog.error("UpgradeGUI", e);
                }
            });
        } else {
            try {
                ShardsPlugin gemsPlugin;
                String currency;
                double balance = 0.0;
                int currentLevel = 1;
                int gemsPerMinute = 1;
                double upgradeCost = 0.0;
                String string = currency = this.shardManager != null ? this.shardManager.getUpgradeCurrency() : "VAULT";
                if (currency.equalsIgnoreCase("VAULT") && this.economy != null) {
                    balance = this.economy.getBalance((OfflinePlayer)player);
                } else if (currency.equalsIgnoreCase("DonutShards") && this.plugin instanceof ShardsPlugin) {
                    gemsPlugin = (ShardsPlugin)this.plugin;
                    balance = gemsPlugin.getDatabaseManager().getShards(player.getUniqueId());
                }
                if (this.plugin instanceof ShardsPlugin && this.shardManager != null) {
                    gemsPlugin = (ShardsPlugin)this.plugin;
                    UUID playerId = player.getUniqueId();
                    currentLevel = gemsPlugin.getDatabaseManager().getShardLevel(playerId);
                    gemsPerMinute = this.shardManager.getShardsPerMinute(player);
                    upgradeCost = this.shardManager.getUpgradeCost(currentLevel);
                }
                Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)this.getGUITitle());
                if (this.isBackgroundFillEnabled()) {
                    ItemStack background = this.getBackgroundItem();
                    for (int slot : this.getBackgroundSlots()) {
                        if (slot < 0 || slot >= gui.getSize()) continue;
                        gui.setItem(slot, background);
                    }
                }
                this.setConfiguredItem(gui, "close", player, balance, currentLevel, gemsPerMinute, upgradeCost);
                this.setConfiguredItem(gui, "info", player, balance, currentLevel, gemsPerMinute, upgradeCost);
                this.setConfiguredItem(gui, "upgrade", player, balance, currentLevel, gemsPerMinute, upgradeCost);
                player.openInventory(gui);
                this.openUpgradeGUIs.put(player, gui);
            }
            catch (Exception e) {
                CoreLog.error("UpgradeGUI", e);
            }
        }
    }

    public String getGUITitle() {
        return ColorUtils.color(this.upgradeConfig.getString("gui.title", "&8\ua731\u029c\u1d00\u0280\u1d05\ua731\u029f\u1d07\u1d20\u1d07\u029f"));
    }

    public int getGUISize() {
        int rows = this.upgradeConfig.getInt("gui.rows", 3);
        return rows * 9;
    }

    public boolean isBackgroundFillEnabled() {
        return this.upgradeConfig.getBoolean("background.fill", false);
    }

    public ItemStack getBackgroundItem() {
        Material material;
        String materialName = this.upgradeConfig.getString("background.material", "BLACK_STAINED_GLASS_PANE");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.BLACK_STAINED_GLASS_PANE;
        }
        String name = ColorUtils.color(this.upgradeConfig.getString("background.name", ""));
        List<String> lore = this.upgradeConfig.getStringList("background.lore");
        ArrayList<String> coloredLore = new ArrayList<String>();
        for (String line : lore) {
            coloredLore.add(ColorUtils.color(line));
        }
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!coloredLore.isEmpty()) {
                meta.setLore(coloredLore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public List<Integer> getBackgroundSlots() {
        if (!this.isBackgroundFillEnabled()) {
            return new ArrayList<Integer>();
        }
        if (this.upgradeConfig.isString("background.slots")) {
            return this.parseSlotRanges(this.upgradeConfig.getString("background.slots", ""));
        }
        return this.upgradeConfig.getIntegerList("background.slots");
    }

    private List<Integer> parseSlotRanges(String slotRanges) {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        if (slotRanges == null || slotRanges.isEmpty()) {
            return slots;
        }
        try {
            String[] ranges;
            for (String range : ranges = slotRanges.split(",")) {
                if ((range = range.trim()).contains("-")) {
                    String[] parts = range.split("-");
                    if (parts.length != 2) continue;
                    int start = Integer.parseInt(parts[0].trim());
                    int end = Integer.parseInt(parts[1].trim());
                    for (int i = start; i <= end; ++i) {
                        slots.add(i);
                    }
                    continue;
                }
                slots.add(Integer.parseInt(range.trim()));
            }
        }
        catch (NumberFormatException numberFormatException) { CoreLog.debug("UpgradeGUI", numberFormatException); }
        return slots;
    }

    public ItemStack getItem(String itemKey, Player player, double balance, int currentLevel, int currentGemsPerMinute, double upgradeCost) {
        Material material;
        String path = "items." + itemKey;
        if (!this.upgradeConfig.contains(path)) {
            return null;
        }
        String materialName = this.upgradeConfig.getString(path + ".material", "STONE");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.STONE;
        }
        String name = this.upgradeConfig.getString(path + ".name", " ");
        List<String> lore = this.upgradeConfig.getStringList(path + ".lore");
        int nextLevel = currentLevel + 1;
        int nextGemsPerMinute = this.shardManager != null ? this.shardManager.getShardsPerMinuteForLevel(nextLevel) : currentGemsPerMinute + 1;
        double nextUpgradeCost = this.shardManager != null ? this.shardManager.getUpgradeCost(nextLevel) : upgradeCost * 1.25;
        int gemsAdded = currentGemsPerMinute;
        int gemsAddedDifference = nextGemsPerMinute - currentGemsPerMinute;
        String currency = this.shardManager != null ? this.shardManager.getUpgradeCurrency() : "VAULT";
        Object formattedCost = currency.equalsIgnoreCase("VAULT") && this.economy != null ? this.economy.format(upgradeCost) : NumberFormatting.stringFormat("%,.0f", new Object[]{upgradeCost}) + " \u2726";
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player", player.getName());
        placeholders.put("balance", (String)(currency.equalsIgnoreCase("VAULT") && this.economy != null ? this.economy.format(balance) : NumberFormatting.stringFormat("%,.0f", new Object[]{balance}) + " \u2726"));
        placeholders.put("current_level", String.valueOf(currentLevel));
        placeholders.put("next_level", String.valueOf(nextLevel));
        placeholders.put("upgrade_cost", (String)formattedCost);
        placeholders.put("next_upgrade_cost", (String)(currency.equalsIgnoreCase("VAULT") && this.economy != null ? this.economy.format(nextUpgradeCost) : NumberFormatting.stringFormat("%,.0f", new Object[]{nextUpgradeCost}) + " \u2726"));
        placeholders.put("current_gems_per_minute", String.valueOf(currentGemsPerMinute));
        placeholders.put("next_shards_per_minute", String.valueOf(nextGemsPerMinute));
        placeholders.put("shards_level", String.valueOf(currentLevel));
        placeholders.put("shards_added", String.valueOf(gemsAdded));
        placeholders.put("shards_added_difference", String.valueOf(gemsAddedDifference));
        placeholders.put("price", (String)formattedCost);
        placeholders.put("Xshards_addedX", String.valueOf(gemsAdded));
        placeholders.put("XphosX", (String)formattedCost);
        name = this.replacePercentPlaceholders(name, placeholders);
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            line = this.replacePercentPlaceholders(line, placeholders);
            formattedLore.add(ColorUtils.color(line));
        }
        name = ColorUtils.color(name);
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(formattedLore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String replacePercentPlaceholders(String text, Map<String, String> placeholders) {
        if (text == null) {
            return "";
        }
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return result;
    }

    public int getItemSlot(String itemKey) {
        return this.upgradeConfig.getInt("items." + itemKey + ".slot", -1);
    }

    public boolean hasItem(String itemKey) {
        return this.upgradeConfig.contains("items." + itemKey);
    }

    private void setConfiguredItem(Inventory gui, String itemKey, Player player, double balance, int currentLevel, int currentGemsPerMinute, double upgradeCost) {
        if (this.hasItem(itemKey)) {
            int slot = this.getItemSlot(itemKey);
            ItemStack item = this.getItem(itemKey, player, balance, currentLevel, currentGemsPerMinute, upgradeCost);
            if (slot >= 0 && slot < gui.getSize() && item != null) {
                gui.setItem(slot, item);
            }
        }
    }

    public void closeUpgradeGUI(Player player) {
        this.openUpgradeGUIs.remove(player);
    }

    public boolean isUpgradeGUI(Inventory inventory) {
        return this.openUpgradeGUIs.containsValue(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null) {
            return;
        }
        if (this.isUpgradeGUI(event.getInventory())) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player) {
                Player player = (Player)event.getWhoClicked();
                if (event.getCurrentItem() != null && event.getClickedInventory().equals((Object)event.getInventory())) {
                    if (this.plugin instanceof ShardsPlugin) {
                        ((ShardsPlugin)this.plugin).getSoundManager().playClickSound(player);
                    }
                    this.handleButtonClick(player, event.getSlot(), event.getCurrentItem());
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (this.isUpgradeGUI(event.getInventory())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            this.closeUpgradeGUI((Player)event.getPlayer());
        }
    }

    private void handleButtonClick(Player player, int slot, ItemStack item) {
        if (this.shardManager != null && !this.shardManager.isLevelSystemEnabled()) {
            player.closeInventory();
            return;
        }
        if (slot == this.getItemSlot("close")) {
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)finalPlayer).closeInventory());
            } else {
                player.closeInventory();
            }
            return;
        }
        if (slot == this.getItemSlot("upgrade")) {
            this.handleUpgrade(player);
            return;
        }
        if (slot == this.getItemSlot("info")) {
            return;
        }
    }

    private void handleUpgrade(Player player) {
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        Long lastUpgrade = this.lastUpgradeTime.get(playerId);
        if (lastUpgrade != null && currentTime - lastUpgrade < 1000L) {
            return;
        }
        if (!(this.plugin instanceof ShardsPlugin)) {
            return;
        }
        if (this.shardManager == null) {
            return;
        }
        ShardsPlugin gemsPlugin = (ShardsPlugin)this.plugin;
        String currency = this.shardManager.getUpgradeCurrency();
        int currentLevel = gemsPlugin.getDatabaseManager().getShardLevel(playerId);
        double upgradeCost = this.shardManager.getUpgradeCost(currentLevel);
        int maxLevel = this.shardManager.getMaxLevel();
        int upgradeCostInt = (int)Math.round(upgradeCost);
        boolean canAfford = false;
        double currentBalance;
        if (currency.equalsIgnoreCase("VAULT")) {
            if (this.economy == null) {
                this.sendMessageOnce(player, "economy-not-available");
                return;
            }
            currentBalance = this.economy.getBalance((OfflinePlayer)player);
            canAfford = currentBalance >= upgradeCost;
        } else if (currency.equalsIgnoreCase("DonutShards")) {
            int currentGems = gemsPlugin.getDatabaseManager().getShards(playerId);
            canAfford = currentGems >= upgradeCostInt;
        } else {
            if (this.economy == null) {
                this.sendMessageOnce(player, "economy-not-available");
                return;
            }
            currentBalance = this.economy.getBalance((OfflinePlayer)player);
            boolean bl = canAfford = currentBalance >= upgradeCost;
        }
        if (!canAfford) {
            if (currency.equalsIgnoreCase("DonutShards")) {
                this.sendMessageOnce(player, "not-enough-shards");
            } else {
                this.sendMessageOnce(player, "not-enough-money");
            }
            return;
        }
        if (currentLevel >= maxLevel) {
            this.sendMessageOnce(player, "max-level-reached");
            return;
        }
        try {
            int levelBeforeUpgrade;
            if (currency.equalsIgnoreCase("VAULT")) {
                if (!this.economy.withdrawPlayer((OfflinePlayer)player, upgradeCost).transactionSuccess()) {
                    this.sendMessageOnce(player, "not-enough-money");
                    return;
                }
            } else if (currency.equalsIgnoreCase("DonutShards")) {
                boolean success = gemsPlugin.getDatabaseManager().removeGems(playerId, upgradeCostInt);
                if (!success) {
                    this.sendMessageOnce(player, "not-enough-shards");
                    return;
                }
            } else if (this.economy != null && !this.economy.withdrawPlayer((OfflinePlayer)player, upgradeCost).transactionSuccess()) {
                this.sendMessageOnce(player, "not-enough-money");
                return;
            }
            if ((levelBeforeUpgrade = gemsPlugin.getDatabaseManager().getShardLevel(playerId)) != currentLevel) {
                if (currency.equalsIgnoreCase("VAULT")) {
                    if (this.economy != null) {
                        this.economy.depositPlayer((OfflinePlayer)player, upgradeCost);
                    }
                } else if (currency.equalsIgnoreCase("DonutShards")) {
                    gemsPlugin.getDatabaseManager().addShards(playerId, upgradeCostInt);
                } else if (this.economy != null) {
                    this.economy.depositPlayer((OfflinePlayer)player, upgradeCost);
                }
                this.sendMessageOnce(player, "level-already-upgraded");
                this.refreshGUI(player);
                return;
            }
            int newLevel = levelBeforeUpgrade + 1;
            this.shardManager.setShardLevel(player, newLevel);
            int verifyLevel = gemsPlugin.getDatabaseManager().getShardLevel(playerId);
            if (verifyLevel != newLevel) {
                gemsPlugin.getDatabaseManager().setShardLevel(playerId, newLevel);
            }
            if (this.plugin instanceof ShardsPlugin) {
                ((ShardsPlugin)this.plugin).getSoundManager().playSound(player, "level-up");
            }
            this.lastUpgradeTime.put(playerId, currentTime);
            this.refreshGUI(player);
        }
        catch (Exception e) {
            CoreLog.error("UpgradeGUI", e);
            try {
                if (currency.equalsIgnoreCase("VAULT")) {
                    if (this.economy != null) {
                        this.economy.depositPlayer((OfflinePlayer)player, upgradeCost);
                    }
                } else if (currency.equalsIgnoreCase("DonutShards")) {
                    gemsPlugin.getDatabaseManager().addShards(playerId, upgradeCostInt);
                } else if (this.economy != null) {
                    this.economy.depositPlayer((OfflinePlayer)player, upgradeCost);
                }
            }
            catch (Exception ex) {
                CoreLog.error("UpgradeGUI", ex);
            }
        }
    }

    private void refreshGUI(Player player) {
        if (this.plugin instanceof ShardsPlugin) {
            Player finalPlayer = player;
            ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> {
                finalPlayer.closeInventory();
                ((ShardsPlugin)this.plugin).runTaskLater(() -> {
                    if (finalPlayer.isOnline()) {
                        this.openUpgradeGUI(finalPlayer);
                    }
                }, 5L);
            });
        } else {
            player.closeInventory();
            Sched.entityLater((Plugin)this.plugin, (Entity)player, () -> {
                if (player.isOnline()) {
                    this.openUpgradeGUI(player);
                }
            }, 5L);
        }
    }

    private void sendMessageOnce(Player player, String messageKey) {
        ShardsPlugin gemsPlugin;
        Object message;
        long lastTime;
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (this.lastMessageTime.containsKey(playerId) && currentTime - (lastTime = this.lastMessageTime.get(playerId).longValue()) < 500L) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin && (message = (gemsPlugin = (ShardsPlugin)this.plugin).getLangManager().getMessage(messageKey)) != null && !((String)message).trim().isEmpty()) {
            String prefix;
            if (gemsPlugin.getLangManager().isPrefixEnabled() && !((String)message).startsWith(prefix = gemsPlugin.getLangManager().getPrefix())) {
                message = prefix + (String)message;
            }
            player.sendMessage(ColorUtils.color((String)message));
            this.lastMessageTime.put(playerId, currentTime);
        }
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public boolean isEconomyEnabled() {
        return this.economy != null;
    }

    public void reloadUpgradeConfig() {
        this.closeAllOpenGUIs();
        this.loadUpgradeConfig();
        if (this.shardManager != null) {
            this.shardManager.reloadLevelConfig();
        }
    }

    private void closeAllOpenGUIs() {
        for (Player player : new ArrayList<Player>(this.openUpgradeGUIs.keySet())) {
            if (!player.isOnline() || player.getOpenInventory() == null) continue;
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)finalPlayer).closeInventory());
                continue;
            }
            player.closeInventory();
        }
        this.openUpgradeGUIs.clear();
        this.lastMessageTime.clear();
        this.lastUpgradeTime.clear();
    }

    public void debugPlaceholders(Player player) {
        if (this.shardManager == null) {
            return;
        }
        int currentLevel = this.shardManager.getShardLevel(player);
        int currentGemsPerMinute = this.shardManager.getShardsPerMinute(player);
        int nextGemsPerMinute = this.shardManager.getShardsPerMinuteForLevel(currentLevel + 1);
        double upgradeCost = this.shardManager.getUpgradeCost(player);
    }
}

