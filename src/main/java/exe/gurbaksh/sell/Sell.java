package exe.gurbaksh.sell;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Sched;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.sell.gui.MainGUI;
import exe.gurbaksh.sell.gui.SellHistoryGUI;
import exe.gurbaksh.sell.manager.LangManager;
import exe.gurbaksh.sell.manager.LevelManager;
import exe.gurbaksh.sell.manager.PlayerDataManager;
import exe.gurbaksh.sell.manager.SellAxeManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.manager.SetWorthManager;
import exe.gurbaksh.sell.manager.WorthItemManager;
import exe.gurbaksh.sell.manager.WorthManager;
import exe.gurbaksh.sell.placeholders.DonutPlaceholderExpansion;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public class Sell
extends FeatureModule
implements TabCompleter,
Listener {
    private Economy economy;
    private CurrencyFormatter currencyFormatter;
    private LangManager langManager;
    private SellManager sellManager;
    private SellAxeManager sellAxeManager;
    private WorthManager worthManager;
    private WorthItemManager worthItemManager;
    private PlayerDataManager playerDataManager;
    private SetWorthManager setWorthManager;
    private LevelManager levelManager;
    private boolean isEnabled = false;
    private boolean economyEnabled = false;
    private boolean shulkerSupportEnabled = true;
    private boolean isFolia = false;
    private boolean sellMultiEnabled = true;

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.sellMultiEnabled = this.getConfig().getBoolean("sell-multi", true);
        this.langManager = new LangManager(this);
        this.currencyFormatter = new CurrencyFormatter(this.getConfig());
        this.playerDataManager = new PlayerDataManager(this);
        MainGUI.loadConfig();
        this.registerCommands();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.delayedEnable();
        try {
            if (this.worthManager == null) return;
        }
        catch (Throwable throwable) { CoreLog.warn("Sell", throwable); }
    }

    private void registerCommands() {
        try {
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap)commandMapField.get(Bukkit.getServer());
            PluginCommand sellCommand = this.getCommand("sell");
            if (sellCommand != null) {
                List<String> aliases = this.getConfig().getStringList("command-aliases");
                sellCommand.setAliases(aliases);
                sellCommand.setExecutor((CommandExecutor)this);
                sellCommand.setTabCompleter((TabCompleter)this);
                for (String alias : aliases) {
                    PluginCommand aliasCommand;
                    if (alias.equals("sell") || (aliasCommand = this.createCommand(alias)) == null) continue;
                    aliasCommand.setExecutor((CommandExecutor)this);
                    aliasCommand.setTabCompleter((TabCompleter)this);
                    aliasCommand.setPermission("sell.use");
                    aliasCommand.setUsage("/" + alias);
                    aliasCommand.setLabel(alias);
                    aliasCommand.setAliases(new ArrayList());
                    commandMap.register("", (Command)aliasCommand);
                }
            }
        }
        catch (Exception e) {
            CoreLog.error("Sell", e);
        }
    }

    private PluginCommand createCommand(String name) {
        try {
            Constructor constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            return (PluginCommand)constructor.newInstance(name, this);
        }
        catch (Exception e) {
            CoreLog.error("Sell", e);
            return null;
        }
    }

    private void delayedEnable() {
        this.runTask(() -> {
            try {
                this.economyEnabled = this.setupEconomy();
                if (!this.economyEnabled) {
                    // empty if block
                }
                this.shulkerSupportEnabled = this.getConfig().getBoolean("shulker-support.enabled", true);
                this.sellMultiEnabled = this.getConfig().getBoolean("sell-multi", true);
                this.sellManager = new SellManager(this, this.economy, this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
                if (this.sellManager != null) {
                    try {
                        this.worthManager = new WorthManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.sellManager, this.isFolia);
                        this.getServer().getPluginManager().registerEvents((Listener)this.worthManager, (Plugin)this);
                        this.worthItemManager = new WorthItemManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.sellManager);
                        this.sellAxeManager = new SellAxeManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
                        this.setWorthManager = new SetWorthManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager);
                        this.levelManager = new LevelManager(this, this.currencyFormatter, this.sellManager.getPriceManager());
                    }
                    catch (Throwable t) {
                        CoreLog.error("Sell", t);
                    }
                }
                this.setupPlaceholderAPI();
                if (this.playerDataManager.getMySQLManager().isEnabled() && this.playerDataManager.getMySQLManager().isDatabaseEmpty()) {
                    this.playerDataManager.getMySQLManager().migrateFromFiles(this.playerDataManager);
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    try {
                        this.playerDataManager.loadPlayerConfig(player);
                    }
                    catch (Throwable throwable) { CoreLog.warn("Sell", throwable); }
                }
                this.isEnabled = true;
            }
            catch (Throwable t) {
                this.isEnabled = false;
                CoreLog.error("Sell", t);
            }
        });
    }

    @Override
    public void onDisable() {
        if (this.isEnabled) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.playerDataManager.unloadPlayerConfig(player);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (this.isEnabled) {
            Player player = event.getPlayer();
            this.playerDataManager.loadPlayerConfig(player);
            if (this.sellAxeManager != null) {
                this.runTaskLater(() -> this.sellAxeManager.checkPlayerInventory(player), 20L);
            }
            if (!this.economyEnabled && player.hasPermission("sell.admin")) {
                this.runTaskLater(() -> {
                    if (player.isOnline()) {
                        // empty if block
                    }
                }, 40L);
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (this.isEnabled) {
            Player player = event.getPlayer();
            this.playerDataManager.unloadPlayerConfig(player);
        }
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (this.isEnabled && this.sellAxeManager != null && event.getPlayer() instanceof Player) {
            Player player = (Player)event.getPlayer();
            this.runTask(() -> this.sellAxeManager.checkPlayerInventory(player));
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (this.isEnabled && this.sellAxeManager != null && event.getPlayer() instanceof Player) {
            Player player = (Player)event.getPlayer();
            this.runTask(() -> this.sellAxeManager.checkPlayerInventory(player));
        }
    }

    @EventHandler
    public void onItemPickup(EntityPickupItemEvent event) {
        if (this.isEnabled && this.sellAxeManager != null && event.getEntity() instanceof Player) {
            Player player = (Player)event.getEntity();
            this.runTaskLater(() -> this.sellAxeManager.checkPlayerInventory(player), 2L);
        }
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {
        if (this.isEnabled && this.sellAxeManager != null) {
            Player player = event.getPlayer();
            this.runTask(() -> this.sellAxeManager.checkPlayerInventory(player));
        }
    }

    private boolean setupEconomy() {
        if (CoreBridge.getPlugin(this.getServer().getPluginManager(), "Vault") == null) {
            this.getLogger().warning("\u001b[93mVault not found!\u001b[0m");
            return false;
        }
        RegisteredServiceProvider rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            this.getLogger().warning("\u001b[93mNo economy provider found!\u001b[0m");
            return false;
        }
        this.economy = (Economy)rsp.getProvider();
        if (this.economy == null) {
            return false;
        }
        this.getLogger().info("\u001b[96mEconomy found: " + this.economy.getName() + "\u001b[0m");
        return true;
    }

    private void setupPlaceholderAPI() {
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            new DonutPlaceholderExpansion(this).register();
        }
    }

    private void ensureManagersInitialized() {
        block18: {
            if (this.sellManager == null) {
                try {
                    this.sellManager = new SellManager(this, this.economy, this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
                }
                catch (Throwable t) {
                    CoreLog.error("Sell", t);
                    this.initManagersSync();
                    if (this.sellManager != null) break block18;
                    return;
                }
            }
        }
        if (this.worthManager == null) {
            try {
                this.worthManager = new WorthManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.sellManager, this.isFolia);
                this.getServer().getPluginManager().registerEvents((Listener)this.worthManager, (Plugin)this);
            }
            catch (Throwable t) {
                CoreLog.error("Sell", t);
                this.initManagersSync();
            }
        }
        if (this.worthItemManager == null) {
            try {
                this.worthItemManager = new WorthItemManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.sellManager);
            }
            catch (Throwable t) {
                CoreLog.error("Sell", t);
                this.initManagersSync();
            }
        }
        if (this.sellAxeManager == null) {
            try {
                this.sellAxeManager = new SellAxeManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
            }
            catch (Throwable t) {
                CoreLog.error("Sell", t);
                this.initManagersSync();
            }
        }
        if (this.setWorthManager == null) {
            try {
                this.setWorthManager = new SetWorthManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager);
            }
            catch (Throwable t) {
                CoreLog.error("Sell", t);
                this.initManagersSync();
            }
        }
        if (this.levelManager == null && this.sellManager != null && this.sellManager.getPriceManager() != null) {
            try {
                this.levelManager = new LevelManager(this, this.currencyFormatter, this.sellManager.getPriceManager());
            }
            catch (Throwable t) {
                CoreLog.error("Sell", t);
            }
        }
    }

    private void initManagersSync() {
        try {
            this.economyEnabled = this.setupEconomy();
            this.shulkerSupportEnabled = this.getConfig().getBoolean("shulker-support.enabled", true);
            this.sellMultiEnabled = this.getConfig().getBoolean("sell-multi", true);
            if (this.sellManager == null) {
                this.sellManager = new SellManager(this, this.economy, this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
            }
            if (this.worthManager == null && this.sellManager != null) {
                this.worthManager = new WorthManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.sellManager, this.isFolia);
                this.getServer().getPluginManager().registerEvents((Listener)this.worthManager, (Plugin)this);
            }
            if (this.worthItemManager == null && this.sellManager != null) {
                this.worthItemManager = new WorthItemManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.sellManager);
            }
            if (this.sellAxeManager == null && this.sellManager != null) {
                this.sellAxeManager = new SellAxeManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager, this.playerDataManager, this.isFolia);
            }
            if (this.setWorthManager == null && this.sellManager != null) {
                this.setWorthManager = new SetWorthManager(this, this.sellManager.getPriceManager(), this.currencyFormatter, this.langManager);
            }
            if (this.levelManager == null && this.sellManager != null && this.sellManager.getPriceManager() != null) {
                this.levelManager = new LevelManager(this, this.currencyFormatter, this.sellManager.getPriceManager());
            }
            this.setupPlaceholderAPI();
            for (Player p : Bukkit.getOnlinePlayers()) {
                try {
                    this.playerDataManager.loadPlayerConfig(p);
                }
                catch (Throwable throwable) { CoreLog.warn("Sell", throwable); }
            }
            this.isEnabled = true;
        }
        catch (Throwable t) {
            CoreLog.error("Sell", t);
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String targetCategory;
        boolean isSellCommand;
        this.ensureManagersInitialized();
        List aliases = this.getConfig().getStringList("command-aliases");
        boolean bl = isSellCommand = command.getName().equalsIgnoreCase("sell") || aliases.contains(command.getName().toLowerCase());
        if (isSellCommand) {
            if (args.length >= 1 && args[0].equalsIgnoreCase("reset")) {
                if (!sender.hasPermission("sell.reset")) {
                    sender.sendMessage(this.langManager.getMessage("messages.no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    return true;
                }
                String targetName = args[1];
                Player targetPlayer = Bukkit.getPlayer((String)targetName);
                if (targetPlayer != null && targetPlayer.isOnline()) {
                    this.playerDataManager.resetPlayerData(targetPlayer);
                    sender.sendMessage(this.langManager.getMessage("messages.player-reset"));
                    return true;
                } else if (this.playerDataManager.hasPlayerData(targetName)) {
                    this.playerDataManager.resetOfflinePlayerData(targetName);
                    sender.sendMessage(this.langManager.getMessage("messages.player-reset"));
                    return true;
                } else {
                    sender.sendMessage(this.langManager.getMessage("messages.player-not-found"));
                }
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("sell.reload")) {
                    sender.sendMessage(this.langManager.getMessage("messages.no-permission"));
                    return true;
                }
                this.reloadConfig();
                this.sellMultiEnabled = this.getConfig().getBoolean("sell-multi", true);
                this.currencyFormatter = new CurrencyFormatter(this.getConfig());
                this.langManager.reloadLangConfig();
                MainGUI.reloadConfig();
                if (this.sellManager != null) {
                    this.sellManager.reloadConfig();
                }
                if (this.sellAxeManager != null) {
                    this.sellAxeManager.reloadConfig();
                }
                if (this.worthManager != null) {
                    this.worthManager.reloadConfig();
                }
                if (this.setWorthManager != null) {
                    this.setWorthManager.reloadSounds();
                }
                if (this.levelManager != null) {
                    this.levelManager.reloadConfig();
                }
                SellHistoryGUI.reloadConfig();
                this.shulkerSupportEnabled = this.getConfig().getBoolean("shulker-support.enabled", true);
                this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded level.yml!\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded mysql.yml!\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded sellaxe.yml!\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded GUI.yml!\u001b[0m");
                this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                sender.sendMessage(this.langManager.getMessage("messages.plugin-reloaded"));
                if (!(sender instanceof Player)) return true;
                Player player = (Player)sender;
                player.sendActionBar(this.langManager.getMessage("action-bars.plugin-reloaded"));
                if (this.sellManager == null) return true;
                this.sellManager.playReloadSound(player);
                return true;
            }
            if (!this.isEnabled) {
                this.ensureManagersInitialized();
                return false;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getMessage("messages.player-only"));
                return true;
            }
            if (args.length > 0) {
                if (!args[0].equalsIgnoreCase("help") && !args[0].equalsIgnoreCase("?")) {
                    sender.sendMessage(this.langManager.getMessageWithoutPrefix("command-usage"));
                    return true;
                }
                this.sendHelp(sender);
                return true;
            }
            Player player = (Player)sender;
            if (this.sellManager == null) return true;
            this.sellManager.openSellGUI(player);
            return true;
        }
        if (command.getName().equalsIgnoreCase("worth")) {
            if (!(sender instanceof Player)) {
                return true;
            }
            Player player = (Player)sender;
            if (!player.hasPermission("sell.use")) {
                player.sendMessage(this.langManager.getMessage("messages.no-permission"));
                return true;
            }
            if (args.length == 0) {
                if (this.sellManager == null) return true;
                this.sellManager.openWorthGUI(player);
                return true;
            }
            if (args.length != 1) return true;
            if (args[0].equalsIgnoreCase("hand")) {
                if (this.worthItemManager == null) return true;
                this.worthItemManager.showHeldItemWorth(player);
                return true;
            }
            String itemName = args[0].toUpperCase();
            try {
                Material material = Material.valueOf((String)itemName);
                if (this.worthItemManager == null) return true;
                this.worthItemManager.showItemWorth(player, material);
                return true;
            }
            catch (IllegalArgumentException material) { CoreLog.debug("Sell", material); }
            return true;
        }
        if (command.getName().equalsIgnoreCase("sellaxe")) {
            if (!sender.hasPermission("sell.sellaxe")) {
                sender.sendMessage(this.langManager.getMessage("messages.no-permission"));
                return true;
            }
            if (args.length == 0) {
                sender.sendMessage(this.langManager.getMessageWithoutPrefix("command-usage-admin"));
                return true;
            }
            if (args.length != 1) return false;
            Player target = Bukkit.getPlayer((String)args[0]);
            if (target == null) {
                sender.sendMessage(this.langManager.getMessage("messages.player-not-found"));
                return true;
            }
            ItemStack sellAxe = this.sellAxeManager.createSellAxe();
            target.getInventory().addItem(new ItemStack[]{sellAxe});
            sender.sendMessage(this.langManager.getMessage("messages.sellaxe-give-to-player"));
            target.sendMessage(this.langManager.getMessage("messages.sellaxe-given"));
            return true;
        }
        if (command.getName().equalsIgnoreCase("worthtoggle")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getMessage("messages.player-only"));
                return true;
            }
            Player player = (Player)sender;
            if (!player.hasPermission("sell.use")) {
                player.sendMessage(this.langManager.getMessage("messages.no-permission"));
                return true;
            }
            if (this.worthManager == null) {
                try {
                    this.ensureManagersInitialized();
                }
                catch (Throwable sellAxe) { CoreLog.warn("Sell", sellAxe); }
                if (this.worthManager == null) {
                    try {
                        if (this.sellManager != null && this.sellManager.getPriceManager() != null) {
                            this.worthManager = new WorthManager(this.sellManager.getPriceManager(), this.currencyFormatter, this.sellManager, this.isFolia);
                            this.getServer().getPluginManager().registerEvents((Listener)this.worthManager, (Plugin)this);
                        }
                    }
                    catch (Throwable t) {
                        CoreLog.error("Sell", t);
                    }
                }
            }
            if (this.worthManager == null) return true;
            this.worthManager.togglePlayerWorthLore(player);
            return true;
        }
        if (command.getName().equalsIgnoreCase("sellhistory")) {
            if (args.length >= 1) {
                if (!sender.hasPermission("sell.history.other")) {
                    sender.sendMessage(this.langManager.getMessage("messages.no-permission"));
                    return true;
                }
                String targetName = args[0];
                Player targetPlayer = Bukkit.getPlayer((String)targetName);
                if (targetPlayer != null && targetPlayer.isOnline()) {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(this.langManager.getMessage("messages.player-only"));
                        return true;
                    }
                    Player viewer = (Player)sender;
                    if (this.sellManager == null) return true;
                    this.sellManager.openSellHistoryForPlayer(viewer, targetPlayer);
                    return true;
                } else {
                    if (!this.playerDataManager.hasPlayerData(targetName)) {
                        sender.sendMessage(this.langManager.getMessage("messages.player-not-found"));
                        return true;
                    }
                    if (sender instanceof Player) {
                        Player viewer = (Player)sender;
                        FileConfiguration offlineConfig = this.playerDataManager.getOfflinePlayerConfig(targetName);
                        Map<String, Object> offlineStats = this.playerDataManager.getOfflinePlayerStats(targetName);
                        if (this.sellManager == null) return true;
                        this.sellManager.openOfflineSellHistoryGUI(viewer, targetName, offlineConfig, offlineStats);
                        return true;
                    } else {
                        double totalSold = this.playerDataManager.getOfflineTotalSold(targetName);
                        int offlineStats = this.playerDataManager.getOfflineTotalSoldItems(targetName);
                    }
                }
                return true;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getMessage("messages.player-only"));
                return true;
            }
            Player player = (Player)sender;
            if (!player.hasPermission("sell.use")) {
                player.sendMessage(this.langManager.getMessage("messages.no-permission"));
                return true;
            }
            if (this.sellManager == null) return true;
            this.sellManager.openSellHistoryGUI(player);
            return true;
        }
        if (!command.getName().equalsIgnoreCase("setworth")) return false;
        if (!sender.hasPermission("sell.setworth")) {
            sender.sendMessage(this.langManager.getMessage("messages.no-permission"));
            return true;
        }
        if (args.length < 2) {
            HashMap placeholders = new HashMap();
            sender.sendMessage(this.langManager.getMessageWithoutPrefix("command-usage-admin"));
            return true;
        }
        this.ensureManagersInitialized();
        if (this.setWorthManager == null) {
            return true;
        }
        String subCommand = args[0].toLowerCase();
        if (subCommand.equals("hand")) {
            String targetCategory2;
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getMessage("messages.player-only"));
                return true;
            }
            Player player = (Player)sender;
            ItemStack item = player.getInventory().getItemInMainHand();
            if (item == null || item.getType() == Material.AIR) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                player.sendMessage(this.langManager.getMessage("messages.no-item-in-hand", placeholders));
                return true;
            }
            double price = this.currencyFormatter.parseAbbreviatedAmount(args[1]);
            if (price <= 0.0) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("price", args[1]);
                player.sendMessage(this.langManager.getMessage("messages.invalid-price", placeholders));
                return true;
            }
            String string = targetCategory2 = args.length >= 3 ? args[2] : null;
            if (item.getType() == Material.ENCHANTED_BOOK) {
                String enchantKey = this.setWorthManager.getEnchantedBookKeyFromItem(item);
                if (enchantKey != null) {
                    this.setWorthManager.setEnchantedBookPrice(player, enchantKey, price, targetCategory2);
                    return true;
                } else {
                    player.sendMessage(this.langManager.getMessage("messages.material-not-exists"));
                }
                return true;
            } else if (item.getType().toString().contains("POTION") && item.hasItemMeta() && item.getItemMeta() instanceof PotionMeta) {
                String potionKey = this.setWorthManager.getPotionKeyFromItem(item);
                if (potionKey != null) {
                    this.setWorthManager.setPotionPrice(player, potionKey, price, targetCategory2);
                    return true;
                } else {
                    player.sendMessage(this.langManager.getMessage("messages.material-not-exists"));
                }
                return true;
            } else {
                this.setWorthManager.setMaterialPrice(player, item.getType(), price, targetCategory2);
            }
            return true;
        }
        if (args.length < 2) return false;
        String materialName = args[0].toUpperCase();
        double price = this.currencyFormatter.parseAbbreviatedAmount(args[1]);
        if (price <= 0.0) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("price", args[1]);
            sender.sendMessage(this.langManager.getMessage("messages.invalid-price", placeholders));
            return true;
        }
        String string = targetCategory = args.length >= 3 ? args[2] : null;
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.langManager.getMessage("messages.player-only"));
            return true;
        }
        Player player = (Player)sender;
        if (materialName.startsWith("ENCHANTED_BOOK:")) {
            String enchantKey = materialName.substring(15);
            this.setWorthManager.setEnchantedBookPrice(player, enchantKey, price, targetCategory);
            return true;
        }
        if (materialName.contains("POTION:")) {
            this.setWorthManager.setPotionPrice(player, materialName, price, targetCategory);
            return true;
        }
        try {
            Material material = Material.valueOf((String)materialName);
            this.setWorthManager.setMaterialPrice(player, material, price, targetCategory);
            return true;
        }
        catch (IllegalArgumentException e) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("material", args[0]);
            player.sendMessage(this.langManager.getMessage("messages.material-not-exists", placeholders));
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(this.langManager.getMessageWithoutPrefix("command-usage"));
        if (sender.hasPermission("sell.admin")) {
            sender.sendMessage(this.langManager.getMessageWithoutPrefix("command-usage-admin"));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block19: {
            block23: {
                block22: {
                    block21: {
                        block20: {
                            block18: {
                                completions = new ArrayList<String>();
                                if (!command.getName().equalsIgnoreCase("sell") || args.length != 1) break block18;
                                String input = args[0].toLowerCase();
                                if ("help".startsWith(input)) {
                                    completions.add("help");
                                }
                                if ("reload".startsWith(input) && sender.hasPermission("sell.reload")) {
                                    completions.add("reload");
                                }
                                if (!"reset".startsWith(input) || !sender.hasPermission("sell.reset")) break block19;
                                completions.add("reset");
                                break block19;
                            }
                            if (!command.getName().equalsIgnoreCase("sell") || args.length != 2 || !args[0].equalsIgnoreCase("reset")) break block20;
                            String input = args[1].toLowerCase();
                            if (!sender.hasPermission("sell.reset")) break block19;
                            for (Object player : Bukkit.getOnlinePlayers()) {
                                if (!player.getName().toLowerCase().startsWith(input)) continue;
                                completions.add(player.getName());
                            }
                            List<String> offlinePlayers = this.playerDataManager.getAllPlayerNames();
                            for (String name : offlinePlayers) {
                                if (!name.toLowerCase().startsWith(input) || completions.contains(name)) continue;
                                completions.add(name);
                            }
                            break block19;
                        }
                        if (!command.getName().equalsIgnoreCase("worth")) break block21;
                        if (args.length != 1) break block19;
                        String input = args[0].toLowerCase();
                        if ("hand".startsWith(input)) {
                            completions.add("hand");
                        }
                        if (this.worthItemManager != null) {
                            for (Material material : Material.values()) {
                                if (!material.name().toLowerCase().startsWith(input) || this.worthItemManager.getItemPrice(material) == null) continue;
                                completions.add(material.name().toLowerCase());
                            }
                        }
                        break block19;
                    }
                    if (!command.getName().equalsIgnoreCase("sellaxe")) break block22;
                    if (args.length != 1) break block19;
                    String input = args[0].toLowerCase();
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (!player.getName().toLowerCase().startsWith(input)) continue;
                        completions.add(player.getName());
                    }
                    break block19;
                }
                if (command.getName().equalsIgnoreCase("worthtoggle")) {
                    return completions;
                }
                if (!command.getName().equalsIgnoreCase("sellhistory")) break block23;
                if (args.length != 1 || !sender.hasPermission("sell.history.other")) break block19;
                String input = args[0].toLowerCase();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.getName().toLowerCase().startsWith(input)) continue;
                    completions.add(player.getName());
                }
                List<String> offlinePlayers = this.playerDataManager.getAllPlayerNames();
                Iterator iterator = offlinePlayers.iterator();
                while (iterator.hasNext()) {
                    String name = (String)iterator.next();
                    if (!name.toLowerCase().startsWith(input) || completions.contains(name)) continue;
                    completions.add(name);
                }
                break block19;
            }
            if (command.getName().equalsIgnoreCase("setworth")) {
                if (args.length == 1) {
                    String input = args[0].toLowerCase();
                    if ("hand".startsWith(input)) {
                        completions.add("hand");
                    }
                    for (Material material : Material.values()) {
                        if (!material.name().toLowerCase().startsWith(input)) continue;
                        completions.add(material.name().toLowerCase());
                    }
                } else if (args.length == 3 && this.setWorthManager != null) {
                    for (String category : this.setWorthManager.getCategoryFiles().keySet()) {
                        if (!category.toLowerCase().startsWith(args[2].toLowerCase())) continue;
                        completions.add(category);
                    }
                }
            }
        }
        return completions;
    }

    public boolean isShulkerBox(ItemStack item) {
        if (!this.shulkerSupportEnabled || item == null || !item.hasItemMeta()) {
            return false;
        }
        Material type = item.getType();
        return type == Material.SHULKER_BOX || type == Material.WHITE_SHULKER_BOX || type == Material.ORANGE_SHULKER_BOX || type == Material.MAGENTA_SHULKER_BOX || type == Material.LIGHT_BLUE_SHULKER_BOX || type == Material.YELLOW_SHULKER_BOX || type == Material.LIME_SHULKER_BOX || type == Material.PINK_SHULKER_BOX || type == Material.GRAY_SHULKER_BOX || type == Material.LIGHT_GRAY_SHULKER_BOX || type == Material.CYAN_SHULKER_BOX || type == Material.PURPLE_SHULKER_BOX || type == Material.BLUE_SHULKER_BOX || type == Material.BROWN_SHULKER_BOX || type == Material.GREEN_SHULKER_BOX || type == Material.RED_SHULKER_BOX || type == Material.BLACK_SHULKER_BOX;
    }

    public double calculateShulkerBoxValue(ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0.0;
        }
        double totalValue = 0.0;
        try {
            BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
            if (meta == null) {
                return totalValue;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return totalValue;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                Double price;
                if (item == null || item.getType() == Material.AIR || (price = this.worthItemManager.getItemPrice(item)) == null || !(price > 0.0)) continue;
                totalValue += price * (double)item.getAmount();
            }
        }
        catch (Exception exception) { CoreLog.warn("Sell", exception); }
        return totalValue;
    }

    public int countItemsInShulkerBox(ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0;
        }
        int itemCount = 0;
        try {
            BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
            if (meta == null) {
                return itemCount;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return itemCount;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                if (item == null || item.getType() == Material.AIR) continue;
                itemCount += item.getAmount();
            }
        }
        catch (Exception exception) { CoreLog.warn("Sell", exception); }
        return itemCount;
    }

    public double sellShulkerBoxContents(Player player, ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0.0;
        }
        double totalMoney = 0.0;
        try {
            BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
            if (meta == null) {
                return totalMoney;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return totalMoney;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                Double price;
                if (item == null || item.getType() == Material.AIR || (price = this.worthItemManager.getItemPrice(item)) == null || !(price > 0.0)) continue;
                totalMoney += price * (double)item.getAmount();
                shulkerInventory.removeItem(new ItemStack[]{item});
            }
            meta.setBlockState((BlockState)shulker);
            shulkerBox.setItemMeta((ItemMeta)meta);
            if (totalMoney > 0.0) {
                this.economy.depositPlayer((OfflinePlayer)player, totalMoney);
            }
        }
        catch (Exception exception) { CoreLog.warn("Sell", exception); }
        return totalMoney;
    }

    public void runTask(Runnable task) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().execute((Plugin)this, task);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTaskLater(Runnable task, long delayTicks) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this, t -> task.run(), delayTicks);
        } else {
            Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runTaskTimer(Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this, t -> task.run(), delayTicks, periodTicks);
        } else {
            Bukkit.getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void runAsync(Runnable task) {
        if (this.isFolia) {
            Bukkit.getAsyncScheduler().runNow((Plugin)this, t -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runAsyncTimer(Runnable task, long delayTicks, long periodTicks) {
        Sched.asyncTimer((Plugin)this, task, delayTicks, periodTicks);
    }

    public void runTaskForPlayer(Player player, Runnable task) {
        if (this.isFolia) {
            player.getScheduler().run((Plugin)this, t -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public CurrencyFormatter getCurrencyFormatter() {
        return this.currencyFormatter;
    }

    public SellManager getSellManager() {
        return this.sellManager;
    }

    public SellAxeManager getSellAxeManager() {
        return this.sellAxeManager;
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public PlayerDataManager getPlayerDataManager() {
        return this.playerDataManager;
    }

    public boolean isPluginEnabled() {
        return this.isEnabled;
    }

    public boolean isEconomyEnabled() {
        return this.economyEnabled;
    }

    public WorthManager getWorthManager() {
        return this.worthManager;
    }

    public WorthItemManager getWorthItemManager() {
        return this.worthItemManager;
    }

    public SetWorthManager getSetWorthManager() {
        return this.setWorthManager;
    }

    public LevelManager getLevelManager() {
        return this.levelManager;
    }

    public boolean isShulkerSupportEnabled() {
        return this.shulkerSupportEnabled;
    }

    public boolean isSellMultiEnabled() {
        return this.sellMultiEnabled;
    }

    public boolean isFolia() {
        return this.isFolia;
    }
}

