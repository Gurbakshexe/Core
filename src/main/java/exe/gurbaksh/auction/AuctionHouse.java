package exe.gurbaksh.auction;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.commands.AuctionCommand;
import exe.gurbaksh.auction.commands.FastBuyToggleCommand;
import exe.gurbaksh.auction.commands.FastSellToggleCommand;
import exe.gurbaksh.auction.gui.AuctionGUI;
import exe.gurbaksh.auction.gui.ConfirmListingGUI;
import exe.gurbaksh.auction.gui.ConfirmPurchaseGUI;
import exe.gurbaksh.auction.gui.MyAuctionsGUI;
import exe.gurbaksh.auction.gui.ShulkerViewGUI;
import exe.gurbaksh.auction.gui.TransactionsGUI;
import exe.gurbaksh.auction.manager.AuctionManager;
import exe.gurbaksh.auction.manager.ChatSignManager;
import exe.gurbaksh.auction.manager.ConfigManager;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.manager.GUIManager;
import exe.gurbaksh.auction.manager.LangManager;
import exe.gurbaksh.auction.manager.PlayerDataManager;
import exe.gurbaksh.auction.manager.WebhookManager;
import exe.gurbaksh.auction.utils.PendingPayment;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class AuctionHouse
extends FeatureModule
implements Listener {
    private static AuctionHouse instance;
    private Economy economy;
    private AuctionManager auctionManager;
    private ConfigManager configManager;
    private GUIManager guiManager;
    private LangManager langManager;
    private TransactionsGUI transactionsGUI;
    private ConfirmListingGUI confirmListingGUI;
    private ChatSignManager chatSignManager;
    private PlayerDataManager playerDataManager;
    private WebhookManager webhookManager;
    private boolean isFolia;
    private final Map<Integer, Object> taskMap = new ConcurrentHashMap<Integer, Object>();
    private int taskIdCounter = 0;

    @Override
    public void onEnable() {
        String[] shulkerViewCandidates;
        String[] transactionsCandidates;
        String[] confirmListingCandidates;
        String[] confirmCandidates;
        String[] myItemsCandidates;
        String[] guiCandidates;
        File guiFolder;
        File webhookFile;
        File langFile;
        instance = this;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.configManager = new ConfigManager();
        this.guiManager = new GUIManager();
        this.langManager = new LangManager();
        this.configManager.setupConfig();
        this.playerDataManager = new PlayerDataManager();
        this.chatSignManager = new ChatSignManager(this);
        this.chatSignManager.startCleanupTask();
        this.webhookManager = new WebhookManager(this);
        File dataFolder = this.getDataFolder();
        if (dataFolder.exists() || !dataFolder.mkdirs()) {
            // empty if block
        }
        if (!(langFile = new File(dataFolder, "lang.yml")).exists() && this.getResource("lang.yml") != null) {
            this.saveResource("lang.yml", false);
        }
        if (!(webhookFile = new File(dataFolder, "webhook.yml")).exists() && this.getResource("webhook.yml") != null) {
            this.saveResource("webhook.yml", false);
        }
        if ((guiFolder = new File(dataFolder, "gui")).exists() || !guiFolder.mkdirs()) {
            // empty if block
        }
        for (String candidate : guiCandidates = new String[]{"gui/main.gui.yml", "main.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        for (String candidate : myItemsCandidates = new String[]{"gui/my-items.gui.yml", "gui/my.items.gui.yml", "my-items.gui.yml", "my.items.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        for (String candidate : confirmCandidates = new String[]{"gui/confirm.purchase.gui.yml", "confirm.purchase.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        for (String candidate : confirmListingCandidates = new String[]{"gui/confirm.listing.gui.yml", "confirm.listing.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        for (String candidate : transactionsCandidates = new String[]{"gui/transactions.gui.yml", "transactions.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        for (String candidate : shulkerViewCandidates = new String[]{"gui/shulker.view.gui.yml", "shulker.view.gui.yml"}) {
            String nameInData = candidate.startsWith("gui/") ? candidate.substring("gui/".length()) : candidate;
            File f = new File(guiFolder, nameInData);
            if (f.exists() || this.getResource(candidate) == null) continue;
            this.saveResource(candidate, false);
        }
        if (!this.setupEconomy()) {
            this.getLogger().severe("Vault not found!");
            CoreBridge.disablePlugin(this.getServer().getPluginManager(), this);
            return;
        }
        this.auctionManager = new AuctionManager();
        this.transactionsGUI = new TransactionsGUI();
        this.confirmListingGUI = new ConfirmListingGUI();
        AuctionCommand auctionCommand = new AuctionCommand();
        if (this.getCommand("ah") != null) {
            this.getCommand("ah").setExecutor((CommandExecutor)auctionCommand);
            this.getCommand("ah").setTabCompleter((TabCompleter)auctionCommand);
        }
        if (this.getCommand("ahfastbuytoggle") != null) {
            this.getCommand("ahfastbuytoggle").setExecutor((CommandExecutor)new FastBuyToggleCommand());
        }
        if (this.getCommand("ahfastselltoggle") != null) {
            this.getCommand("ahfastselltoggle").setExecutor((CommandExecutor)new FastSellToggleCommand());
        }
        this.getServer().getPluginManager().registerEvents((Listener)new MyAuctionsGUI(), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new AuctionGUI(), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new ConfirmPurchaseGUI(), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.confirmListingGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.transactionsGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new ShulkerViewGUI(), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.chatSignManager, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
        if (this.auctionManager != null) {
            this.auctionManager.saveAllAuctions();
        }
        if (this.transactionsGUI != null) {
            this.transactionsGUI.closeDatabase();
        }
        if (this.playerDataManager != null) {
            this.playerDataManager.closeConnection();
        }
        this.cancelAllTasks();
    }

    private boolean setupEconomy() {
        if (CoreBridge.getPlugin(this.getServer().getPluginManager(), "Vault") == null) {
            return false;
        }
        RegisteredServiceProvider rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = (Economy)rsp.getProvider();
        return this.economy != null;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        List<PendingPayment> payments = this.getAuctionManager().getPendingPaymentsForPlayer(player.getUniqueId());
        if (!payments.isEmpty()) {
            double total = 0.0;
            for (PendingPayment payment : payments) {
                total += payment.getAmount();
                player.sendMessage(this.getLangManager().getOfflineAuctionSold(String.valueOf(payment.getItemAmount()), payment.getItemName(), Eco.format(payment.getAmount(), true)));
            }
            this.getEconomy().depositPlayer((OfflinePlayer)player, total);
        }
    }

    public static AuctionHouse getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public AuctionManager getAuctionManager() {
        return this.auctionManager;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public GUIManager getGuiManager() {
        return this.guiManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public TransactionsGUI getTransactionsGUI() {
        return this.transactionsGUI;
    }

    public ConfirmListingGUI getConfirmListingGUI() {
        return this.confirmListingGUI;
    }

    public ChatSignManager getChatSignManager() {
        return this.chatSignManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return this.playerDataManager;
    }

    public WebhookManager getWebhookManager() {
        return this.webhookManager;
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    public void runAsync(Runnable task) {
        if (task == null) {
            return;
        }
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runGlobal(Runnable task) {
        if (task == null) {
            return;
        }
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runForPlayer(Player player, Runnable task) {
        if (player == null || task == null) {
            return;
        }
        if (this.isFolia) {
            player.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runAtLocation(Location location, Runnable task) {
        if (location == null || task == null) {
            return;
        }
        if (this.isFolia) {
            this.getServer().getRegionScheduler().run((Plugin)this, location, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runForEntity(Entity entity, Runnable task) {
        if (entity == null || task == null) {
            return;
        }
        if (this.isFolia) {
            entity.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public int runLater(Runnable task, long delayTicks) {
        if (task == null) {
            return -1;
        }
        if (this.isFolia) {
            int taskId = ++this.taskIdCounter;
            this.getServer().getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> {
                try {
                    task.run();
                }
                finally {
                    this.taskMap.remove(taskId);
                }
            }, delayTicks);
            this.taskMap.put(taskId, new Object());
            return taskId;
        }
        return Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks).getTaskId();
    }

    public int runLaterForPlayer(Player player, Runnable task, long delayTicks) {
        if (player == null || task == null) {
            return -1;
        }
        if (this.isFolia) {
            int taskId = ++this.taskIdCounter;
            player.getScheduler().runDelayed((Plugin)this, scheduledTask -> {
                try {
                    task.run();
                }
                finally {
                    this.taskMap.remove(taskId);
                }
            }, null, delayTicks);
            this.taskMap.put(taskId, new Object());
            return taskId;
        }
        return Bukkit.getScheduler().runTaskLater((Plugin)this, task, delayTicks).getTaskId();
    }

    public int runTimer(Runnable task, long delayTicks, long periodTicks) {
        if (task == null) {
            return -1;
        }
        if (this.isFolia) {
            int taskId = ++this.taskIdCounter;
            Object marker = new Object();
            this.taskMap.put(taskId, marker);
            this.getServer().getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> {
                if (!this.taskMap.containsKey(taskId) || this.taskMap.get(taskId) != marker) {
                    scheduledTask.cancel();
                    return;
                }
                try {
                    task.run();
                }
                catch (Exception e) {
                    CoreLog.error("AuctionHouse", e);
                }
            }, delayTicks, periodTicks);
            return taskId;
        }
        return Bukkit.getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks).getTaskId();
    }

    public void cancelTask(int taskId) {
        if (taskId == -1) {
            return;
        }
        if (this.isFolia) {
            this.taskMap.remove(taskId);
        } else {
            Bukkit.getScheduler().cancelTask(taskId);
        }
    }

    public void cancelAllTasks() {
        if (this.isFolia) {
            this.taskMap.clear();
        } else {
            Bukkit.getScheduler().cancelTasks((Plugin)this);
        }
    }

    public void playConfiguredSound(Player player, String configPath) {
        if (player == null || !player.isOnline()) {
            return;
        }
        try {
            String soundStr = this.getConfig().getString(configPath, "");
            if (soundStr == null || soundStr.isEmpty()) {
                return;
            }
            String key = soundStr.toLowerCase();
            Sound sound = null;
            switch (key) {
                case "ui.button.click": {
                    sound = Sound.UI_BUTTON_CLICK;
                    break;
                }
                case "entity.villager.no": {
                    sound = Sound.ENTITY_VILLAGER_NO;
                    break;
                }
                case "entity.player.levelup": {
                    sound = Sound.ENTITY_PLAYER_LEVELUP;
                    break;
                }
                case "block.anvil.destroy": {
                    sound = Sound.BLOCK_ANVIL_DESTROY;
                    break;
                }
                case "entity.villager.trade": {
                    sound = Sound.ENTITY_VILLAGER_TRADE;
                    break;
                }
                default: {
                    return;
                }
            }
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
        }
        catch (Exception exception) { CoreLog.warn("AuctionHouse", exception); }
    }
}

