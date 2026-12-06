package exe.gurbaksh.shop;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shop.ShardShopInPlace;
import exe.gurbaksh.shop.models.CategoryInventory;
import exe.gurbaksh.shop.models.ConfirmMenu;
import exe.gurbaksh.shop.models.ShardConfirmMenu;
import exe.gurbaksh.shop.models.ShopCategory;
import exe.gurbaksh.shop.models.ShopItem;
import exe.gurbaksh.shop.shards.ShardsManager;
import exe.gurbaksh.shop.utils.EconomyManager;
import exe.gurbaksh.shop.utils.LangManager;
import exe.gurbaksh.shop.utils.PlayerDataManager;
import exe.gurbaksh.shop.utils.ShopPlaceholders;
import exe.gurbaksh.shop.utils.ShopTabCompleter;
import exe.gurbaksh.shop.utils.SoundManager;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;
import exe.gurbaksh.core.Sched;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class Shop
extends FeatureModule
implements Listener {
    private HashMap<String, ShopCategory> categories = new HashMap();
    private HashMap<String, CategoryInventory> categoryInventories = new HashMap();
    private File configFile;
    private FileConfiguration config;
    private File mainguiFile;
    private FileConfiguration mainguiConfig;
    private String mainMenuTitle;
    private int mainMenuRows;
    private Economy economy;
    private EconomyManager economyManager;
    private File shopsFolder;
    private LangManager langManager;
    private SoundManager soundManager;
    private ConfirmMenu confirmMenu;
    private ShardConfirmMenu shardConfirmMenu;
    private ShardsManager shardsManager;
    private ItemStack backButton;
    private boolean economyEnabled = false;
    private boolean pluginEnabled = false;
    private HashMap<UUID, PurchaseData> pendingPurchases = new HashMap();
    private HashMap<UUID, ShardPurchaseData> pendingShardPurchases = new HashMap();
    private String priceLoreFormat;
    private int priceLoreLine;
    private Object gemsPlugin;
    private boolean gemsIntegrationEnabled = false;
    private PlayerDataManager playerDataManager;
    private boolean fillEnabled = false;
    private ItemStack fillItem = null;
    private String[] fillSlots = new String[0];
    private int buyCooldown = 3;
    private HashMap<UUID, Long> cooldownMap = new HashMap();
    private boolean isFolia = false;
    private HashMap<String, HashMap<UUID, Integer>> categoryPages = new HashMap();

    public LangManager getLangManager() {
        return this.langManager;
    }

    @Override
    public void onEnable() {
        try {
            try {
                Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
                this.isFolia = true;
            }
            catch (ClassNotFoundException e) {
                this.isFolia = false;
            }
            if (!this.getDataFolder().exists()) {
                this.getDataFolder().mkdirs();
            }
            this.playerDataManager = new PlayerDataManager(this);
            this.ensureAllResources();
            this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
            Objects.requireNonNull(this.getCommand("shop")).setExecutor((CommandExecutor)this);
            Objects.requireNonNull(this.getCommand("shop")).setTabCompleter((TabCompleter)new ShopTabCompleter(this));
            this.langManager = new LangManager(this);
            this.soundManager = new SoundManager(this);
            this.economyManager = new EconomyManager(this);
            this.confirmMenu = new ConfirmMenu(this);
            this.shardConfirmMenu = new ShardConfirmMenu(this);
            this.shardsManager = new ShardsManager(this);
            this.setupGemsIntegration();
            this.loadConfigurations();
            this.setupPlaceholderAPI();
            if (this.isFolia) {
                this.getServer().getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> {
                    this.economyEnabled = this.setupEconomy();
                    this.pluginEnabled = true;
                }, 40L);
            } else {
                Sched.globalLater((Plugin)this, () -> {
                    this.economyEnabled = this.setupEconomy();
                    this.pluginEnabled = true;
                }, 40L);
            }
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            this.pluginEnabled = true;
            this.economyEnabled = false;
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private void setupPlaceholderAPI() {
        if (CoreBridge.getPlugin(this.getServer().getPluginManager(), "PlaceholderAPI") == null) return;
        try {
            ShopPlaceholders shopPlaceholders = new ShopPlaceholders(this);
            if (!shopPlaceholders.register()) return;
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void debugAvailablePlugins() {
        for (Plugin plugin : CoreBridge.getPlugins(this.getServer().getPluginManager())) {
        }
    }

    private void findGemsPluginByFile() {
        try {
            File[] jarFiles;
            File pluginsFolder = new File("plugins");
            if (pluginsFolder.exists() && (jarFiles = pluginsFolder.listFiles((dir, name) -> name.toLowerCase().contains("gem") && name.endsWith(".jar"))) != null) {
                for (File file : jarFiles) {
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void setupGemsIntegration() {
        try {
            this.debugAvailablePlugins();
            this.findGemsPluginByFile();
            Plugin gems = CoreBridge.getPlugin(this.getServer().getPluginManager(), "Shards");
            if (gems == null) {
                gems = CoreBridge.getPlugin(this.getServer().getPluginManager(), "Shards");
            }
            if (gems != null && gems.isEnabled()) {
                this.gemsPlugin = gems;
                this.gemsIntegrationEnabled = true;
            } else {
                this.gemsIntegrationEnabled = false;
            }
        }
        catch (Exception e) {
            this.gemsIntegrationEnabled = false;
        }
    }

    public boolean processGemsCommand(Player player, String command, int price) {
        if (!this.gemsIntegrationEnabled || this.gemsPlugin == null) {
            return false;
        }
        try {
            Object gemsResult;
            UUID playerUUID = player.getUniqueId();
            if (command.contains("take") || command.contains("remove")) {
                boolean success = this.executeGemsMethod("takeShards", playerUUID, price);
                if (!success) {
                    String actionBarMessage = this.langManager.getActionBar("not-enough-shards");
                    String chatMessage = this.langManager.getMessage("not-enough-shards");
                    this.sendActionBar(player, actionBarMessage);
                    player.sendMessage(ColorUtils.color(chatMessage));
                }
                return success;
            }
            if (command.contains("give") || command.contains("add")) {
                return this.executeGemsMethod("addShards", playerUUID, price);
            }
            if ((command.contains("get") || command.contains("check")) && (gemsResult = this.executeGemsMethodWithReturn("getShards", playerUUID)) instanceof Integer) {
                int gems = (Integer)gemsResult;
                return true;
            }
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
        }
        return false;
    }

    private boolean executeGemsMethod(String methodName, UUID playerUUID, int amount) {
        try {
            Class<?> gemsClass = this.gemsPlugin.getClass();
            Method method = gemsClass.getMethod(methodName, UUID.class, Integer.TYPE);
            Object result = method.invoke(this.gemsPlugin, playerUUID, amount);
            return result instanceof Boolean ? (Boolean)result : false;
        }
        catch (Exception e) {
            return false;
        }
    }

    private Object executeGemsMethodWithReturn(String methodName, UUID playerUUID) {
        try {
            Class<?> gemsClass = this.gemsPlugin.getClass();
            Method method = gemsClass.getMethod(methodName, UUID.class);
            return method.invoke(this.gemsPlugin, playerUUID);
        }
        catch (Exception e) {
            return 0;
        }
    }

    public boolean isGemsIntegrationEnabled() {
        return this.gemsIntegrationEnabled;
    }

    public void reloadGemsIntegration() {
        this.setupGemsIntegration();
    }

    private void ensureAllResources() {
        File guiFolder = new File(this.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.shopsFolder = new File(this.getDataFolder(), "shops");
        if (!this.shopsFolder.exists()) {
            this.shopsFolder.mkdirs();
        }
        this.createConfigIfNotExists();
        this.createLangIfNotExists();
        this.createMainGuiIfNotExists();
        this.createBuyGuiIfNotExists();
        this.createShopFilesIfNotExists();
        this.createShardsConfigIfNotExists();
    }

    private void createShardsConfigIfNotExists() {
        try {
            File shardsFile = new File(this.getDataFolder(), "shards.yml");
            if (!shardsFile.exists()) {
                this.saveResource("shards.yml", false);
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void createConfigIfNotExists() {
        try {
            this.configFile = new File(this.getDataFolder(), "config.yml");
            if (!this.configFile.exists()) {
                this.saveResource("config.yml", false);
            }
        }
        catch (Exception e) {
            this.createDefaultConfig();
        }
    }

    private void createLangIfNotExists() {
        try {
            File langFile = new File(this.getDataFolder(), "lang.yml");
            if (!langFile.exists()) {
                this.saveResource("lang.yml", false);
            }
        }
        catch (Exception e) {
            this.createDefaultLangConfig();
        }
    }

    private void createMainGuiIfNotExists() {
        try {
            this.mainguiFile = new File(this.getDataFolder(), "gui/maingui.yml");
            if (!this.mainguiFile.exists()) {
                this.saveResource("gui/maingui.yml", false);
            }
        }
        catch (Exception e) {
            this.createDefaultMainGuiConfig();
        }
    }

    private void createBuyGuiIfNotExists() {
        try {
            File buyGuiFile = new File(this.getDataFolder(), "gui/buy.yml");
            if (!buyGuiFile.exists()) {
                this.saveResource("gui/buy.yml", false);
            }
        }
        catch (Exception e) {
            this.createDefaultBuyConfig();
        }
    }

    private void createShopFilesIfNotExists() {
        String[] shopFiles;
        for (String shopFile : shopFiles = new String[]{"nether.yml", "gear.yml", "food.yml", "end.yml"}) {
            try {
                File file = new File(this.shopsFolder, shopFile);
                if (file.exists()) continue;
                this.saveResource("shops/" + shopFile, false);
            }
            catch (Exception e) {
                this.createDefaultShopFile(shopFile.replace(".yml", ""));
            }
        }
    }

    private void createDefaultBuyConfig() {
        try {
            File buyGuiFile = new File(this.getDataFolder(), "gui/buy.yml");
            File parent = buyGuiFile.getParentFile();
            if (!parent.exists()) {
                parent.mkdirs();
            }
            YamlConfiguration config = new YamlConfiguration();
            String defaultContent = "# Placeholder for buy.yml\n# - %price% - Price of the item\n# - %clicked-item% - The item you clicked to buy\n# - %clicked-name% - The displayname of the item you clicked to buy\n# - %clicked-amount% - The amount of the item you clicked to buy\n# - %amount% - The amount you want to buy\n\n#Fill-Material Settings\nfill:\n  enabled: false\n  material: \"BLACK_STAINED_GLASS_PANE\"\n  display-name:\n  sound: \"ENTITY_VILLAGER_NO\"\n  slots: \"1\"\n\nconfirm-menu:\n  rows: 3\n  title: \"&8\u0299\u1d1c\u028f\u026a\u0274\u0262\"\nconfirm-purchase:\n  slot: 23\n  material: LIME_STAINED_GLASS_PANE\n  displayname: '&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d'\n  lore:\n    - '&fClick to buy'\ndecline-purchase:\n  displayname: '&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f'\n  slot: 21\n  material: RED_STAINED_GLASS_PANE\n  lore:\n    - '&fClick to cancel'\nitem-purchase:\n  material: '%clicked-item%'\n  slot: 13\n  amount: '%clicked-amount%'\n  lore:\n    - '&fAmount: &a%amount%'\n    - '&fPrice: &a%price%'\nadd1:\n  slot: 15\n  amount: 1\n  action: add1\n  displayname: '&a+1'\n  material: LIME_STAINED_GLASS_PANE\nadd10:\n  action: add10\n  slot: 16\n  material: LIME_STAINED_GLASS_PANE\n  displayname: '&a+10'\n  amount: 10\nadd64:\n  displayname: '&a+64'\n  material: LIME_STAINED_GLASS_PANE\n  action: add64\n  slot: 17\n  amount: 64\nremove1:\n  slot: 11\n  action: remove1\n  displayname: '&c-1'\n  amount: 1\n  material: RED_STAINED_GLASS_PANE\nremove10:\n  material: RED_STAINED_GLASS_PANE\n  slot: 10\n  action: remove10\n  amount: 10\n  displayname: '&c-10'\nremove64:\n  displayname: '&c-64'\n  material: RED_STAINED_GLASS_PANE\n  slot: 9\n  action: remove64\n  amount: 64";
            config.loadFromString(defaultContent);
            config.save(buyGuiFile);
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    @Override
    public void onDisable() {
        this.pluginEnabled = false;
    }

    private boolean setupEconomy() {
        try {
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
        catch (Exception e) {
            return false;
        }
    }

    private void loadConfigurations() {
        try {
            this.loadConfig();
            this.loadGuiTitles();
            this.loadPriceLoreConfig();
            this.loadCooldownConfig();
            this.economyManager.reload();
            this.loadMainGuiConfig();
            this.loadShops();
            this.loadBackButtonConfig();
        }
        catch (Exception e) {
            this.createDefaultConfigurations();
        }
    }

    private void createDefaultConfigurations() {
        try {
            this.createDefaultConfig();
            this.createDefaultMainGuiConfig();
            this.createDefaultLangConfig();
            this.createDefaultShopCategories();
            this.loadConfig();
            this.loadGuiTitles();
            this.loadPriceLoreConfig();
            this.loadCooldownConfig();
            this.economyManager.reload();
            this.loadMainGuiConfig();
            this.initializeCategories();
            this.loadBackButtonConfig();
        }
        catch (Exception e) {
            this.initializeDefaultCategories();
        }
    }

    private void createDefaultConfig() {
        try {
            File configFile = new File(this.getDataFolder(), "config.yml");
            if (!configFile.exists()) {
                YamlConfiguration config = new YamlConfiguration();
                String defaultContent = "####################################################################\n####################################################################\n####################################################################\n#\u2588\u2588    \u2588\u2588 \u2588\u2588    \u2588\u2588 \u2588\u2588      \u2588\u2588 \u2588\u2588\u2588    \u2588\u2588\u2588  \u2588\u2588\u2588\u2588\u2588  \u2588\u2588 \u2588\u2588\u2588\u2588\u2588\u2588\u2588\u2588 \u2588\u2588\u2588\u2588\u2588\u2588\u2588\n#\u2588\u2588    \u2588\u2588 \u2588\u2588    \u2588\u2588 \u2588\u2588      \u2588\u2588 \u2588\u2588\u2588\u2588  \u2588\u2588\u2588\u2588 \u2588\u2588   \u2588\u2588 \u2588\u2588    \u2588\u2588    \u2588\u2588\n#\u2588\u2588    \u2588\u2588 \u2588\u2588    \u2588\u2588 \u2588\u2588      \u2588\u2588 \u2588\u2588 \u2588\u2588\u2588\u2588 \u2588\u2588 \u2588\u2588\u2588\u2588\u2588\u2588\u2588 \u2588\u2588    \u2588\u2588    \u2588\u2588\u2588\u2588\u2588\n#\u2588\u2588  \u2588\u2588   \u2588\u2588  \u2588\u2588  \u2588\u2588      \u2588\u2588 \u2588\u2588  \u2588\u2588  \u2588\u2588 \u2588\u2588   \u2588\u2588 \u2588\u2588    \u2588\u2588    \u2588\u2588\n#\u2588\u2588\u2588\u2588     \u2588\u2588\u2588\u2588   \u2588\u2588\u2588\u2588\u2588\u2588\u2588 \u2588\u2588 \u2588\u2588      \u2588\u2588 \u2588\u2588   \u2588\u2588 \u2588\u2588    \u2588\u2588    \u2588\u2588\u2588\u2588\u2588\u2588\u2588\n####################################################################\n####################################################################\n####################################################################\n\n#This Plugin is from EliVB\n\n#This is a Plugin like DonutSMP Shop, you can change all of the messages.\n#For more Premium Skripts or Plugins join our Discord: \"https://discord.gg/V3fcWZrccj\"\n\n#permissions\n#shop.reload\n\n#Plugin Placeholders\n#%shop_total_items% - Total items in the shop\n#%shop_total_buyed% - Total money spend in the shop\n#%shop_formatted_total% - Formatted total money spend in the shop\n#%shop_buyed_money_1% - Total money spend by the player\n#%shop_buyed_items_1% - Total items buyed by the player\n#%shop_potion_me_money% - Rank of the player by money spend\n#%shop_potion_me_items% - Rank of the player by items buyed\n\n#Cooldown in seconds, this cooldown is buy cooldown\ncooldown: 3\n\n#You can change here the price lore and the lore line of the price in the item lore\nprice-lore: \"&a%price%\"\nlore-line: 1\n\neconomy:\n  provider: VAULT\n  currency-format: \"#,##0.##\"\n  abbreviations:\n    enabled: true #Accept 100k, 10k, 1m, etc... in the sign of price.\n    formats:\n      - 'k'\n      - 'm'\n      - 'b'\n      - 't'\n\ngui-titles:\n  end: '&8\u0455\u029c\u1d0f\u1d18 - \u1d07\u0274\u1d05'\n  ausr\u00fcstung: '&8\u0455\u029c\u1d0f\u1d18 - \u0262\u1d07\u1d00\u0280'\n  food: '&8\u0455\u029c\u1d0f\u1d18 - \ua730\u1d0f\u1d0f\u1d05'\n  nether: '&8\u0455\u029c\u1d0f\u1d18 - \u0274\u1d07\u1d1b\u029c\u1d07\u0280'\n\n#Here you can change the back button in the GUI\nback-button:\n  displayname: '&#FF0000\u0299\u1d00\u1d04\u1d0b'\n  material: RED_STAINED_GLASS_PANE\n  lore:\n    - '&fClick to return'\n\n#This Plugin supports custom sounds, you can change them here\nsounds:\n  click-sound: \"ui.button.click\"\n  decline-sound: \"entity.villager.no\"\n  buy-sound: \"entity.experience_orb.pickup\"\n  open-sound: \"\"";
                config.loadFromString(defaultContent);
                config.save(configFile);
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void createDefaultLangConfig() {
        try {
            File langFile = new File(this.getDataFolder(), "lang.yml");
            if (!langFile.exists()) {
                YamlConfiguration langConfig = new YamlConfiguration();
                String defaultContent = "#Here you can change all the messages and actions bars of the plugin\n\nmessages:\n  no-permission: '&#FF0000Du hast keine Berechtigung daf\u00fcr!'\n  player-only: '&#FF0000Nur Spieler k\u00f6nnen diesen Befehl verwenden!'\n  reload-success: '&#00FF00Shop-Konfiguration wurde neu geladen!'\n  category-unavailable: '&#FF0000Diese Kategorie ist derzeit nicht verf\u00fcgbar!'\n  shop-unavailable: '&#FF0000Der Shop ist derzeit nicht verf\u00fcgbar!'\n  not-enough-money: '&#FF0000Du hast nicht genug Geld!'\n  not-enough-gems: '&#FF0000Du hast nicht genug Gems!'\n  purchase-success: '&fDu hast &#11B0E3{item} &ff\u00fcr &#00FF00{price} &fgekauft'\n  purchase-gems: \"Du hast &#11B0E3{item} &ff\u00fcr &#A303F9{price} Gems &fgekauft\"\n  transaction-failed: '&#FF0000Transaktion fehlgeschlagen: {error}!'\n  inventory-full: '&#FF0000Dein Inventar ist voll!'\n  cooldown: '&cBitte warte noch &e{time} &cSekunden bevor du wieder kaufst!'\n\naction-bars:\n  reload-success: '&#00FF00Shop-Konfiguration wurde neu geladen!'\n  not-enough-gems: '&#FF0000Du hast nicht genug Gems!'\n  not-enough-money: '&#FF0000Du hast nicht genug Geld!'\n  purchase-success: '&fDu hast &#11B0E3{item} &ff\u00fcr &#00FF00{price} &fgekauft'\n  purchase-gems: \"Du hast &#11B0E3{item} &ff\u00fcr &#A303F9{price} Gems &fgekauft\"\n  transaction-failed: '&#FF0000Transaktion fehlgeschlagen: {error}!'";
                langConfig.loadFromString(defaultContent);
                langConfig.save(langFile);
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void loadGuiTitles() {
        try {
            ConfigurationSection configurationSection = this.config.getConfigurationSection("gui-titles");
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void loadPriceLoreConfig() {
        try {
            this.priceLoreFormat = this.config.getString("price-lore", "&a%price%");
            this.priceLoreLine = this.config.getInt("lore-line", 1);
            if (this.priceLoreLine < 1) {
                this.priceLoreLine = 1;
            }
        }
        catch (Exception e) {
            this.priceLoreFormat = "&a%price%";
            this.priceLoreLine = 1;
        }
    }

    private void loadCooldownConfig() {
        this.buyCooldown = this.config.getInt("cooldown", 3);
        if (this.buyCooldown < 0) {
            this.buyCooldown = 0;
        }
    }

    public boolean checkCooldown(Player player) {
        long lastPurchase;
        if (this.buyCooldown <= 0) {
            return true;
        }
        UUID uuid = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        long timeSinceLast = (currentTime - (lastPurchase = this.cooldownMap.getOrDefault(uuid, 0L).longValue())) / 1000L;
        if (timeSinceLast < (long)this.buyCooldown) {
            long remaining = (long)this.buyCooldown - timeSinceLast;
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("time", String.valueOf(remaining));
            String message = this.langManager.getMessage("cooldown", placeholders);
            player.sendMessage(ColorUtils.color(message));
            this.soundManager.playDeclineSound(player);
            return false;
        }
        this.cooldownMap.put(uuid, currentTime);
        return true;
    }

    public int getBuyCooldown() {
        return this.buyCooldown;
    }

    public void clearCooldowns() {
        this.cooldownMap.clear();
    }

    public String getGuiTitleFromConfig(String categoryKey, int currentPage, int totalPages) {
        String title = this.config.getString("gui-titles." + categoryKey);
        if (title == null) {
            return categoryKey + " &8\u0455\u029c\u1d0f\u1d18";
        }
        String pageDisplay = "";
        if (totalPages > 1) {
            pageDisplay = String.valueOf(currentPage);
        }
        title = title.replace("%page%", pageDisplay);
        title = title.replace("  ", " ").trim();
        return ColorUtils.color(title);
    }

    private void loadBackButtonConfig() {
        try {
            Material material;
            String displayName = this.config.getString("back-button.displayname", "&#FF0000\u0299\u1d00\u1d04\u1d0b");
            String materialName = this.config.getString("back-button.material", "RED_STAINED_GLASS_PANE");
            List<String> lore = this.config.contains("back-button.lore") && this.config.isList("back-button.lore") ? this.config.getStringList("back-button.lore") : Arrays.asList("&fClick to return");
            try {
                material = Material.valueOf((String)materialName.toUpperCase());
            }
            catch (IllegalArgumentException e) {
                material = Material.RED_STAINED_GLASS_PANE;
            }
            this.backButton = new ItemStack(material, 1);
            ItemMeta meta = this.backButton.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> formattedLore = new ArrayList<String>();
                for (String line : lore) {
                    formattedLore.add(ColorUtils.color(line));
                }
                meta.setLore(formattedLore);
                this.backButton.setItemMeta(meta);
            }
        }
        catch (Exception e) {
            this.createDefaultBackButton();
        }
    }

    private void createDefaultBackButton() {
        this.backButton = new ItemStack(Material.RED_STAINED_GLASS_PANE, 1);
        ItemMeta meta = this.backButton.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color("&#FF0000\u0299\u1d00\u1d04\u1d0b"));
            meta.setLore(Arrays.asList(ColorUtils.color("&fClick to return")));
            this.backButton.setItemMeta(meta);
        }
    }

    private void loadConfig() {
        try {
            this.configFile = new File(this.getDataFolder(), "config.yml");
            if (!this.configFile.exists()) {
                this.saveDefaultConfig();
            }
            this.config = YamlConfiguration.loadConfiguration((File)this.configFile);
            this.reloadConfig();
        }
        catch (Exception e) {
            this.config = new YamlConfiguration();
            this.initializeDefaultCategories();
        }
    }

    private void loadMainGuiConfig() {
        block8: {
            try {
                String slotsConfig;
                this.mainguiFile = new File(this.getDataFolder(), "gui/maingui.yml");
                if (!this.mainguiFile.exists()) {
                    this.createDefaultMainGuiConfig();
                }
                this.mainguiConfig = YamlConfiguration.loadConfiguration((File)this.mainguiFile);
                this.mainMenuTitle = this.mainguiConfig.getString("main-menu.title", "&8\u0455\u029c\u1d0f\u1d18");
                this.mainMenuTitle = ColorUtils.color(this.mainMenuTitle);
                this.mainMenuRows = this.mainguiConfig.getInt("main-menu.rows", 3);
                if (!this.mainguiConfig.contains("main-menu.fill")) break block8;
                this.fillEnabled = this.mainguiConfig.getBoolean("main-menu.fill.enabled", false);
                if (!this.fillEnabled) break block8;
                String materialName = this.mainguiConfig.getString("main-menu.fill.material", "BLACK_STAINED_GLASS_PANE");
                Material fillMaterial = Material.BLACK_STAINED_GLASS_PANE;
                try {
                    fillMaterial = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("Shop", illegalArgumentException); }
                this.fillItem = new ItemStack(fillMaterial, 1);
                ItemMeta meta = this.fillItem.getItemMeta();
                if (meta != null) {
                    String displayName = this.mainguiConfig.getString("main-menu.fill.display-name", "");
                    if (displayName != null && !displayName.trim().isEmpty()) {
                        meta.setDisplayName(ColorUtils.color(displayName));
                    }
                    meta.setLore(new ArrayList());
                    this.fillItem.setItemMeta(meta);
                }
                if ((slotsConfig = this.mainguiConfig.getString("main-menu.fill.slots", "")) != null && !slotsConfig.trim().isEmpty()) {
                    this.fillSlots = slotsConfig.split(",");
                }
            }
            catch (Exception e) {
                this.mainMenuTitle = "&8\u0455\u029c\u1d0f\u1d18";
                this.mainMenuRows = 3;
                this.fillEnabled = false;
                CoreLog.error("Shop", e);
            }
        }
    }

    private void createDefaultMainGuiConfig() {
        try {
            File guiFolder = new File(this.getDataFolder(), "gui");
            if (!guiFolder.exists()) {
                guiFolder.mkdirs();
            }
            this.mainguiFile = new File(guiFolder, "maingui.yml");
            if (!this.mainguiFile.exists()) {
                YamlConfiguration config = new YamlConfiguration();
                String defaultContent = "main-menu:\n  title: '&8\u0455\u029c\u1d0f\u1d18'\n  rows: 3\n\n  #Fill-Material Settings\n  fill:\n    enabled: false\n    material: \"BLACK_STAINED_GLASS_PANE\"\n    display-name: \"\"\n    sound: \"ENTITY_VILLAGER_NO\"\n    slots: \"1-9\"\n\n  categories:\n    end:\n      displayname: '&#00fc88\u1d07\u0274\u1d05'\n      material: END_STONE\n      action: end\n      slot: 11\n      lore:\n        - '&fClick to view the end shop'\n\n    nether:\n      displayname: '&#00fc88\u0274\u1d07\u1d1b\u029c\u1d07\u0280'\n      material: NETHERRACK\n      action: nether\n      slot: 12\n      lore:\n        - '&fClick to view the nether shop'\n\n    gear:\n      displayname: '&#00fc88\u0262\u1d07\u1d00\u0280'\n      material: TOTEM_OF_UNDYING\n      action: gear\n      slot: 13\n      lore:\n        - '&fClick to view the gear shop'\n\n    food:\n      displayname: '&#00fc88\ua730\u1d0f\u1d0f\u1d05'\n      material: COOKED_BEEF\n      action: food\n      slot: 14\n      lore:\n        - '&fClick to view the food shop'";
                config.loadFromString(defaultContent);
                config.save(this.mainguiFile);
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void loadShops() {
        try {
            if (this.shopsFolder == null) {
                this.shopsFolder = new File(this.getDataFolder(), "shops");
            }
            if (!this.shopsFolder.exists()) {
                this.shopsFolder.mkdirs();
                this.createDefaultShopCategories();
            }
            this.initializeCategories();
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void createDefaultShopCategories() {
        String[] defaultCategories;
        for (String category : defaultCategories = new String[]{"end", "nether", "gear", "food"}) {
            File categoryFile = new File(this.shopsFolder, category + ".yml");
            if (categoryFile.exists()) continue;
            this.createDefaultShopFile(category);
        }
    }

    @Override
    public void reloadConfig() {
        try {
            if (this.configFile == null) {
                this.configFile = new File(this.getDataFolder(), "config.yml");
            }
            this.config = YamlConfiguration.loadConfiguration((File)this.configFile);
            this.loadGuiTitles();
            this.loadPriceLoreConfig();
            this.loadCooldownConfig();
            this.economyManager.reload();
            this.loadMainGuiConfig();
            this.loadBackButtonConfig();
            this.soundManager.loadSounds();
            if (this.confirmMenu != null) {
                this.confirmMenu.reloadConfig();
            }
            if (this.shardConfirmMenu != null) {
                this.shardConfirmMenu.reloadConfig();
            }
            if (this.shardsManager != null) {
                this.shardsManager.reloadConfig();
            }
            this.reloadGemsIntegration();
            this.initializeCategories();
            this.clearCooldowns();
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
    }

    private void initializeCategories() {
        this.categories.clear();
        this.categoryInventories.clear();
        if (this.mainguiConfig == null) {
            this.loadMainGuiConfig();
            return;
        }
        ConfigurationSection categoriesSection = this.mainguiConfig.getConfigurationSection("main-menu.categories");
        if (categoriesSection == null) {
            this.initializeDefaultCategories();
            return;
        }
        try {
            Set<String> categoryKeys = categoriesSection.getKeys(false);
            if (categoryKeys == null || categoryKeys.isEmpty()) {
                this.initializeDefaultCategories();
                return;
            }
            for (String key : categoryKeys) {
                Material material;
                String path = "main-menu.categories." + key;
                String displayName = this.mainguiConfig.getString(path + ".displayname", "&c" + key);
                String materialName = this.mainguiConfig.getString(path + ".material", "CHEST");
                int slot = this.mainguiConfig.getInt(path + ".slot", 0);
                String action = this.mainguiConfig.getString(path + ".action", key);
                String command = this.mainguiConfig.getString(path + ".command", null);
                List<String> lore = this.mainguiConfig.getStringList(path + ".lore");
                List<String> enchantments = this.mainguiConfig.getStringList(path + ".enchant");
                try {
                    material = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException e) {
                    material = Material.CHEST;
                }
                ShopCategory category = new ShopCategory(displayName, material, slot, action);
                if (command != null && !command.isEmpty()) {
                    category.setCommand(command);
                }
                if (lore != null && !lore.isEmpty()) {
                    category.setLore(lore);
                }
                if (enchantments != null && !enchantments.isEmpty()) {
                    for (String enchantStr : enchantments) {
                        try {
                            String[] parts = enchantStr.split(":");
                            if (parts.length != 2) continue;
                            Enchantment enchant = Enchantment.getByName((String)parts[0].toUpperCase());
                            int level = Integer.parseInt(parts[1]);
                            if (enchant == null) continue;
                            category.addEnchantment(enchant, level);
                        }
                        catch (Exception exception) { CoreLog.warn("Shop", exception); }
                    }
                }
                this.categories.put(key, category);
                if ("command".equalsIgnoreCase(action)) continue;
                this.loadCategoryItems(action);
            }
        }
        catch (Exception e) {
            this.initializeDefaultCategories();
        }
    }

    private void loadCategoryItems(String categoryKey) {
        String fileName;
        File categoryFile;
        if (this.shopsFolder == null) {
            this.shopsFolder = new File(this.getDataFolder(), "shops");
        }
        if (!(categoryFile = new File(this.shopsFolder, fileName = categoryKey.toLowerCase() + ".yml")).exists()) {
            this.createDefaultShopFile(categoryKey);
            return;
        }
        try {
            YamlConfiguration categoryConfig = YamlConfiguration.loadConfiguration((File)categoryFile);
            CategoryInventory categoryInventory = new CategoryInventory(categoryKey);
            boolean categoryPremium = categoryConfig.getBoolean("premium", false);
            String categoryPermission = categoryConfig.getString("permission", "");
            categoryInventory.setPremium(categoryPremium);
            categoryInventory.setPermission(categoryPermission);
            int rows = categoryConfig.getInt("rows", 3);
            rows = Math.max(1, Math.min(6, rows));
            categoryInventory.setRows(rows);
            int totalPages = categoryConfig.getInt("pages", 1);
            totalPages = Math.max(1, totalPages);
            categoryInventory.setTotalPages(totalPages);
            if (categoryConfig.contains("icons")) {
                int prevSlot = categoryConfig.getInt("icons.previous-page-slot", 19);
                categoryInventory.setPreviousPageSlot(prevSlot);
                if (categoryConfig.contains("icons.previous-page")) {
                    String prevMaterial = categoryConfig.getString("icons.previous-page.material", "ARROW");
                    String prevDisplayName = categoryConfig.getString("icons.previous-page.displayname", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
                    List prevLore = categoryConfig.getStringList("icons.previous-page.lore");
                    try {
                        Material mat = Material.valueOf((String)prevMaterial.toUpperCase());
                        ItemStack prevItem = new ItemStack(mat, 1);
                        ItemMeta meta = prevItem.getItemMeta();
                        if (meta != null) {
                            meta.setDisplayName(ColorUtils.color(prevDisplayName));
                            if (prevLore != null && !prevLore.isEmpty()) {
                                ArrayList<String> formattedLore = new ArrayList<String>();
                                for (Object line : prevLore) {
                                    formattedLore.add(ColorUtils.color((String)line));
                                }
                                meta.setLore(formattedLore);
                            }
                            prevItem.setItemMeta(meta);
                        }
                        categoryInventory.setPreviousPageItem(prevItem);
                    }
                    catch (IllegalArgumentException mat) { CoreLog.debug("Shop", mat); }
                }
                int nextSlot = categoryConfig.getInt("icons.next-page-slot", 26);
                categoryInventory.setNextPageSlot(nextSlot);
                if (categoryConfig.contains("icons.next-page")) {
                    String nextMaterial = categoryConfig.getString("icons.next-page.material", "ARROW");
                    String nextDisplayName = categoryConfig.getString("icons.next-page.displayname", "&#00fc88\u0274\u1d07x\u1d1b");
                    List<String> nextLore = categoryConfig.getStringList("icons.next-page.lore");
                    try {
                        Material mat = Material.valueOf((String)nextMaterial.toUpperCase());
                        ItemStack nextItem = new ItemStack(mat, 1);
                        ItemMeta meta = nextItem.getItemMeta();
                        if (meta != null) {
                            meta.setDisplayName(ColorUtils.color(nextDisplayName));
                            if (nextLore != null && !nextLore.isEmpty()) {
                                ArrayList<String> formattedLore = new ArrayList<String>();
                                for (String line : nextLore) {
                                    formattedLore.add(ColorUtils.color(line));
                                }
                                meta.setLore(formattedLore);
                            }
                            nextItem.setItemMeta(meta);
                        }
                        categoryInventory.setNextPageItem(nextItem);
                    }
                    catch (IllegalArgumentException mat) { CoreLog.debug("Shop", mat); }
                }
            }
            if (!categoryConfig.contains("items")) {
                this.categoryInventories.put(categoryKey, categoryInventory);
                return;
            }
            ConfigurationSection itemsSection = categoryConfig.getConfigurationSection("items");
            if (itemsSection == null) {
                this.categoryInventories.put(categoryKey, categoryInventory);
                return;
            }
            Set<String> itemKeys = itemsSection.getKeys(false);
            if (itemKeys == null || itemKeys.isEmpty()) {
                this.categoryInventories.put(categoryKey, categoryInventory);
                return;
            }
            for (String itemKey : itemKeys) {
                Material material;
                List<String> lore;
                int amount;
                double price;
                String priceString;
                String displayName;
                String path = "items." + itemKey;
                String serializedItem = categoryConfig.getString(path + ".serialized-item");
                if (serializedItem != null && !serializedItem.isEmpty()) {
                    Material material2;
                    String materialName = categoryConfig.getString(path + ".material");
                    if (materialName == null) continue;
                    try {
                        material2 = Material.valueOf((String)materialName.toUpperCase());
                    }
                    catch (IllegalArgumentException e) {
                        continue;
                    }
                    displayName = categoryConfig.getString(path + ".displayname");
                    priceString = categoryConfig.getString(path + ".price", "0");
                    price = this.economyManager.parsePrice(priceString);
                    amount = categoryConfig.getInt(path + ".amount", 1);
                    lore = categoryConfig.getStringList(path + ".lore");
                    int slot = categoryConfig.getInt(path + ".slot", -1);
                    int page = categoryConfig.getInt(path + ".page", 1);
                    ArrayList<String> formattedLore = new ArrayList<String>();
                    if (lore != null) {
                        for (String line : lore) {
                            formattedLore.add(ColorUtils.color(line));
                        }
                    }
                    ShopItem shopItem = new ShopItem(material2, price, amount, displayName, formattedLore, slot);
                    shopItem.setPage(page);
                    shopItem.setSerializedItemStack(serializedItem);
                    String priceLore = this.createPriceLore(price);
                    shopItem.setPriceLore(priceLore);
                    categoryInventory.addItem(shopItem);
                    continue;
                }
                String materialName = categoryConfig.getString(path + ".material");
                if (materialName == null) continue;
                try {
                    material = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException e) {
                    continue;
                }
                displayName = categoryConfig.getString(path + ".displayname");
                priceString = categoryConfig.getString(path + ".price", "0");
                price = this.economyManager.parsePrice(priceString);
                amount = categoryConfig.getInt(path + ".amount", 1);
                lore = categoryConfig.getStringList(path + ".lore");
                List enchantments = categoryConfig.getStringList(path + ".enchant");
                int slot = categoryConfig.getInt(path + ".slot", -1);
                int page = categoryConfig.getInt(path + ".page", 1);
                String potionEffect = categoryConfig.getString(path + ".effect");
                int potionDuration = categoryConfig.getInt(path + ".duration", 3600);
                int potionAmplifier = categoryConfig.getInt(path + ".amplifier", 0);
                boolean potionUpgraded = categoryConfig.getBoolean(path + ".upgraded", false);
                List purchaseCommands = categoryConfig.getStringList(path + ".command");
                ArrayList<String> formattedLore = new ArrayList<String>();
                if (lore != null) {
                    for (String line : lore) {
                        formattedLore.add(ColorUtils.color(line));
                    }
                }
                ShopItem shopItem = new ShopItem(material, price, amount, displayName, formattedLore, slot);
                shopItem.setPage(page);
                if (potionEffect != null && !potionEffect.isEmpty()) {
                    shopItem.setPotionEffect(potionEffect);
                    shopItem.setPotionDuration(potionDuration);
                    shopItem.setPotionAmplifier(potionAmplifier);
                    shopItem.setPotionUpgraded(potionUpgraded);
                }
                if (purchaseCommands != null && !purchaseCommands.isEmpty()) {
                    shopItem.setPurchaseCommands(purchaseCommands);
                }
                ArrayList<String> originalLoreWithoutPrice = new ArrayList<String>(formattedLore);
                shopItem.setOriginalLore(originalLoreWithoutPrice);
                List<String> displayLore = this.createDisplayLore(shopItem, price, enchantments, originalLoreWithoutPrice);
                shopItem.setLore(displayLore);
                String priceLore = this.createPriceLore(price);
                shopItem.setPriceLore(priceLore);
                categoryInventory.addItem(shopItem);
            }
            this.categoryInventories.put(categoryKey, categoryInventory);
        }
        catch (Exception exception) {
            CoreLog.error("Shop", exception);
        }
    }

    private List<String> createDisplayLore(ShopItem shopItem, double price, List<String> enchantments, List<String> originalLore) {
        boolean hasEnchantments;
        ArrayList<String> displayLore = new ArrayList<String>();
        boolean bl = hasEnchantments = enchantments != null && !enchantments.isEmpty();
        if (hasEnchantments) {
            for (String enchantStr : enchantments) {
                try {
                    String[] parts = enchantStr.split(":");
                    if (parts.length != 2) continue;
                    Enchantment enchant = Enchantment.getByName((String)parts[0].toUpperCase());
                    int level = Integer.parseInt(parts[1]);
                    if (enchant == null) continue;
                    String enchantName = this.getEnchantmentDisplayName(enchant);
                    String romanLevel = this.toRoman(level);
                    displayLore.add("&7" + enchantName + " " + romanLevel);
                    shopItem.addEnchantment(enchant, level);
                }
                catch (Exception exception) { CoreLog.warn("Shop", exception); }
            }
        }
        if (originalLore != null && !originalLore.isEmpty()) {
            if (hasEnchantments && !displayLore.isEmpty()) {
                displayLore.add("");
            }
            displayLore.addAll(originalLore);
        }
        String priceLore = this.createPriceLore(price);
        if (!displayLore.isEmpty()) {
            displayLore.add("");
        }
        displayLore.add(priceLore);
        return displayLore;
    }

    private String createPriceLore(double price) {
        String formattedPrice = this.economy != null && this.economyEnabled ? this.economyManager.formatMoneyWithCurrency(price, this.economy.currencyNamePlural()) : this.economyManager.formatMoneyWithCurrency(price, "$");
        String lore = this.priceLoreFormat.replace("%price%", formattedPrice);
        return ColorUtils.color(lore);
    }

    private void createDefaultShopFile(String categoryKey) {
        try {
            File categoryFile;
            if (this.shopsFolder == null) {
                this.shopsFolder = new File(this.getDataFolder(), "shops");
            }
            if ((categoryFile = new File(this.shopsFolder, categoryKey + ".yml")).exists()) {
                return;
            }
            YamlConfiguration defaultConfig = new YamlConfiguration();
            switch (categoryKey.toLowerCase()) {
                case "gear": {
                    defaultConfig.set("items.obsidian.material", (Object)"OBSIDIAN");
                    defaultConfig.set("items.obsidian.price", (Object)100);
                    defaultConfig.set("items.obsidian.slot", (Object)9);
                    defaultConfig.set("items.obsidian.amount", (Object)1);
                    defaultConfig.set("items.end-crystal.material", (Object)"END_CRYSTAL");
                    defaultConfig.set("items.end-crystal.price", (Object)350);
                    defaultConfig.set("items.end-crystal.slot", (Object)10);
                    defaultConfig.set("items.end-crystal.amount", (Object)1);
                    defaultConfig.set("items.respawn-anchor.material", (Object)"RESPAWN_ANCHOR");
                    defaultConfig.set("items.respawn-anchor.price", (Object)1000);
                    defaultConfig.set("items.respawn-anchor.slot", (Object)11);
                    defaultConfig.set("items.respawn-anchor.amount", (Object)1);
                    defaultConfig.set("items.glowstone.material", (Object)"GLOWSTONE");
                    defaultConfig.set("items.glowstone.price", (Object)100);
                    defaultConfig.set("items.glowstone.slot", (Object)12);
                    defaultConfig.set("items.glowstone.amount", (Object)1);
                    defaultConfig.set("items.totem-of-undying.material", (Object)"TOTEM_OF_UNDYING");
                    defaultConfig.set("items.totem-of-undying.price", (Object)1500);
                    defaultConfig.set("items.totem-of-undying.slot", (Object)13);
                    defaultConfig.set("items.totem-of-undying.amount", (Object)1);
                    defaultConfig.set("items.ender-pearl.material", (Object)"ENDER_PEARL");
                    defaultConfig.set("items.ender-pearl.price", (Object)75);
                    defaultConfig.set("items.ender-pearl.slot", (Object)14);
                    defaultConfig.set("items.ender-pearl.amount", (Object)1);
                    defaultConfig.set("items.golden-apple.material", (Object)"GOLDEN_APPLE");
                    defaultConfig.set("items.golden-apple.price", (Object)250);
                    defaultConfig.set("items.golden-apple.slot", (Object)15);
                    defaultConfig.set("items.golden-apple.amount", (Object)1);
                    defaultConfig.set("items.bottle-o-enchanting.material", (Object)"EXPERIENCE_BOTTLE");
                    defaultConfig.set("items.bottle-o-enchanting.price", (Object)100);
                    defaultConfig.set("items.bottle-o-enchanting.slot", (Object)16);
                    defaultConfig.set("items.bottle-o-enchanting.amount", (Object)1);
                    defaultConfig.set("items.arrow.material", (Object)"ARROW");
                    defaultConfig.set("items.arrow.price", (Object)500);
                    defaultConfig.set("items.arrow.slot", (Object)17);
                    defaultConfig.set("items.arrow.amount", (Object)1);
                    break;
                }
                case "nether": {
                    defaultConfig.set("items.blaze-rod.material", (Object)"BLAZE_ROD");
                    defaultConfig.set("items.blaze-rod.price", (Object)150);
                    defaultConfig.set("items.blaze-rod.slot", (Object)9);
                    defaultConfig.set("items.blaze-rod.amount", (Object)1);
                    defaultConfig.set("items.nether-wart.material", (Object)"NETHER_WART");
                    defaultConfig.set("items.nether-wart.price", (Object)96);
                    defaultConfig.set("items.nether-wart.slot", (Object)10);
                    defaultConfig.set("items.nether-wart.amount", (Object)1);
                    defaultConfig.set("items.glowstone-dust.material", (Object)"GLOWSTONE_DUST");
                    defaultConfig.set("items.glowstone-dust.price", (Object)15);
                    defaultConfig.set("items.glowstone-dust.slot", (Object)11);
                    defaultConfig.set("items.glowstone-dust.amount", (Object)1);
                    defaultConfig.set("items.magma-cream.material", (Object)"MAGMA_CREAM");
                    defaultConfig.set("items.magma-cream.price", (Object)96);
                    defaultConfig.set("items.magma-cream.slot", (Object)12);
                    defaultConfig.set("items.magma-cream.amount", (Object)1);
                    defaultConfig.set("items.ghast-tear.material", (Object)"GHAST_TEAR");
                    defaultConfig.set("items.ghast-tear.price", (Object)350);
                    defaultConfig.set("items.ghast-tear.slot", (Object)13);
                    defaultConfig.set("items.ghast-tear.amount", (Object)1);
                    defaultConfig.set("items.quartz.material", (Object)"QUARTZ");
                    defaultConfig.set("items.quartz.price", (Object)30);
                    defaultConfig.set("items.quartz.slot", (Object)14);
                    defaultConfig.set("items.quartz.amount", (Object)1);
                    defaultConfig.set("items.soul-sand.material", (Object)"SOUL_SAND");
                    defaultConfig.set("items.soul-sand.price", (Object)50);
                    defaultConfig.set("items.soul-sand.slot", (Object)15);
                    defaultConfig.set("items.soul-sand.amount", (Object)1);
                    defaultConfig.set("items.magma-block.material", (Object)"MAGMA_BLOCK");
                    defaultConfig.set("items.magma-block.price", (Object)35);
                    defaultConfig.set("items.magma-block.slot", (Object)16);
                    defaultConfig.set("items.magma-block.amount", (Object)1);
                    defaultConfig.set("items.crying-obsidian.material", (Object)"CRYING_OBSIDIAN");
                    defaultConfig.set("items.crying-obsidian.price", (Object)150);
                    defaultConfig.set("items.crying-obsidian.slot", (Object)17);
                    defaultConfig.set("items.crying-obsidian.amount", (Object)1);
                    break;
                }
                case "end": {
                    defaultConfig.set("items.ender-chest.material", (Object)"ENDER_CHEST");
                    defaultConfig.set("items.ender-chest.price", (Object)2500);
                    defaultConfig.set("items.ender-chest.slot", (Object)9);
                    defaultConfig.set("items.ender-chest.amount", (Object)1);
                    defaultConfig.set("items.ender-pearl.material", (Object)"ENDER_PEARL");
                    defaultConfig.set("items.ender-pearl.price", (Object)75);
                    defaultConfig.set("items.ender-pearl.slot", (Object)10);
                    defaultConfig.set("items.ender-pearl.amount", (Object)1);
                    defaultConfig.set("items.end-stone.material", (Object)"END_STONE");
                    defaultConfig.set("items.end-stone.price", (Object)128);
                    defaultConfig.set("items.end-stone.slot", (Object)11);
                    defaultConfig.set("items.end-stone.amount", (Object)16);
                    defaultConfig.set("items.dragon-breath.material", (Object)"DRAGON_BREATH");
                    defaultConfig.set("items.dragon-breath.price", (Object)1000);
                    defaultConfig.set("items.dragon-breath.slot", (Object)12);
                    defaultConfig.set("items.dragon-breath.amount", (Object)1);
                    defaultConfig.set("items.end-rod.material", (Object)"END_ROD");
                    defaultConfig.set("items.end-rod.price", (Object)100);
                    defaultConfig.set("items.end-rod.slot", (Object)13);
                    defaultConfig.set("items.end-rod.amount", (Object)1);
                    defaultConfig.set("items.chorus-fruit.material", (Object)"CHORUS_FRUIT");
                    defaultConfig.set("items.chorus-fruit.price", (Object)108);
                    defaultConfig.set("items.chorus-fruit.slot", (Object)14);
                    defaultConfig.set("items.chorus-fruit.amount", (Object)1);
                    defaultConfig.set("items.popped-chorus-fruit.material", (Object)"POPPED_CHORUS_FRUIT");
                    defaultConfig.set("items.popped-chorus-fruit.price", (Object)24);
                    defaultConfig.set("items.popped-chorus-fruit.slot", (Object)15);
                    defaultConfig.set("items.popped-chorus-fruit.amount", (Object)1);
                    defaultConfig.set("items.shulker-shell.material", (Object)"SHULKER_SHELL");
                    defaultConfig.set("items.shulker-shell.price", (Object)350);
                    defaultConfig.set("items.shulker-shell.slot", (Object)16);
                    defaultConfig.set("items.shulker-shell.amount", (Object)1);
                    defaultConfig.set("items.shulker-box.material", (Object)"SHULKER_BOX");
                    defaultConfig.set("items.shulker-box.price", (Object)800);
                    defaultConfig.set("items.shulker-box.slot", (Object)17);
                    defaultConfig.set("items.shulker-box.amount", (Object)1);
                    break;
                }
                case "food": {
                    defaultConfig.set("items.potato.material", (Object)"POTATO");
                    defaultConfig.set("items.potato.price", (Object)96);
                    defaultConfig.set("items.potato.slot", (Object)9);
                    defaultConfig.set("items.potato.amount", (Object)1);
                    defaultConfig.set("items.sweet-berries.material", (Object)"SWEET_BERRIES");
                    defaultConfig.set("items.sweet-berries.price", (Object)50);
                    defaultConfig.set("items.sweet-berries.slot", (Object)10);
                    defaultConfig.set("items.sweet-berries.amount", (Object)1);
                    defaultConfig.set("items.melon-slice.material", (Object)"MELON_SLICE");
                    defaultConfig.set("items.melon-slice.price", (Object)36);
                    defaultConfig.set("items.melon-slice.slot", (Object)11);
                    defaultConfig.set("items.melon-slice.amount", (Object)1);
                    defaultConfig.set("items.carrot.material", (Object)"CARROT");
                    defaultConfig.set("items.carrot.price", (Object)96);
                    defaultConfig.set("items.carrot.slot", (Object)12);
                    defaultConfig.set("items.carrot.amount", (Object)1);
                    defaultConfig.set("items.apple.material", (Object)"APPLE");
                    defaultConfig.set("items.apple.price", (Object)25);
                    defaultConfig.set("items.apple.slot", (Object)13);
                    defaultConfig.set("items.apple.amount", (Object)1);
                    defaultConfig.set("items.cooked-chicken.material", (Object)"COOKED_CHICKEN");
                    defaultConfig.set("items.cooked-chicken.price", (Object)48);
                    defaultConfig.set("items.cooked-chicken.slot", (Object)14);
                    defaultConfig.set("items.cooked-chicken.amount", (Object)1);
                    defaultConfig.set("items.cooked-beef.material", (Object)"COOKED_BEEF");
                    defaultConfig.set("items.cooked-beef.price", (Object)35);
                    defaultConfig.set("items.cooked-beef.slot", (Object)15);
                    defaultConfig.set("items.cooked-beef.amount", (Object)1);
                    defaultConfig.set("items.golden-carrot.material", (Object)"GOLDEN_CARROT");
                    defaultConfig.set("items.golden-carrot.price", (Object)120);
                    defaultConfig.set("items.golden-carrot.slot", (Object)16);
                    defaultConfig.set("items.golden-carrot.amount", (Object)1);
                    defaultConfig.set("items.golden-apple.material", (Object)"GOLDEN_APPLE");
                    defaultConfig.set("items.golden-apple.price", (Object)250);
                    defaultConfig.set("items.golden-apple.slot", (Object)17);
                    defaultConfig.set("items.golden-apple.amount", (Object)1);
                    break;
                }
                default: {
                    defaultConfig.set("items.default_item.material", (Object)"CHEST");
                    defaultConfig.set("items.default_item.displayname", (Object)"&fDefault Item");
                    defaultConfig.set("items.default_item.price", (Object)100);
                    defaultConfig.set("items.default_item.amount", (Object)1);
                    defaultConfig.set("items.default_item.slot", (Object)13);
                }
            }
            defaultConfig.save(categoryFile);
            this.loadCategoryItems(categoryKey);
        }
        catch (Exception exception) {
            CoreLog.error("Shop", exception);
        }
    }

    private void initializeDefaultCategories() {
        this.categories.clear();
        this.categoryInventories.clear();
        ShopCategory end = new ShopCategory("&#00fc88\u1d07\u0274\u1d05", Material.END_STONE, 11, "end");
        end.addLoreLine("&fClick to view the end shop");
        this.categories.put("end", end);
        ShopCategory nether = new ShopCategory("&#00fc88\u0274\u1d07\u1d1b\u029c\u1d07\u0280", Material.NETHERRACK, 12, "nether");
        nether.addLoreLine("&fClick to view the nether shop");
        this.categories.put("nether", nether);
        ShopCategory gear = new ShopCategory("&#00fc88\u0262\u1d07\u1d00\u0280", Material.TOTEM_OF_UNDYING, 13, "gear");
        gear.addLoreLine("&fClick to view the gear shop");
        this.categories.put("gear", gear);
        ShopCategory food = new ShopCategory("&#00fc88\ua730\u1d0f\u1d0f\u1d05", Material.COOKED_BEEF, 14, "food");
        food.addLoreLine("&fClick to view the food shop");
        this.categories.put("food", food);
        for (String key : this.categories.keySet()) {
            this.categoryInventories.put(key, new CategoryInventory(key));
            this.loadCategoryItems(key);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("shop")) {
            if (!this.pluginEnabled) {
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("addhanditem")) {
                if (!sender.hasPermission("shop.add")) {
                    sender.sendMessage(this.langManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player)) {
                    sender.sendMessage(this.langManager.getMessage("player-only"));
                    return true;
                }
                Player player = (Player)sender;
                this.handleAddHandItemCommand(player, args);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("removeitem")) {
                if (!sender.hasPermission("shop.remove")) {
                    sender.sendMessage(this.langManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player)) {
                    sender.sendMessage(this.langManager.getMessage("player-only"));
                    return true;
                }
                Player player = (Player)sender;
                this.handleRemoveItemCommand(player, args);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("addshop")) {
                if (!sender.hasPermission("shop.addshop")) {
                    sender.sendMessage(this.langManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player)) {
                    sender.sendMessage(this.langManager.getMessage("player-only"));
                    return true;
                }
                Player player = (Player)sender;
                this.handleAddShopCommand(player, args);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("removeshop")) {
                if (!sender.hasPermission("shop.removeshop")) {
                    sender.sendMessage(this.langManager.getMessage("no-permission"));
                    return true;
                }
                if (!(sender instanceof Player)) {
                    sender.sendMessage(this.langManager.getMessage("player-only"));
                    return true;
                }
                Player player = (Player)sender;
                this.handleRemoveShopCommand(player, args);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("shop.reload")) {
                    sender.sendMessage(this.langManager.getMessage("no-permission"));
                    return true;
                }
                try {
                    String BRIGHT_CYAN = "\u001b[96m";
                    String BRIGHT_RED = "\u001b[91m";
                    String RESET = "\u001b[0m";
                    this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                    this.reloadConfig();
                    this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                    this.langManager.reload();
                    this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
                    this.loadShops();
                    this.getLogger().info("\u001b[91m\u2560 Reloaded Shops!\u001b[0m");
                    this.loadMainGuiConfig();
                    this.getLogger().info("\u001b[91m\u2560 Reloaded Guis!\u001b[0m");
                    this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                    this.economyEnabled = this.setupEconomy();
                    if (sender instanceof Player) {
                        Player player = (Player)sender;
                        String actionBarMessage = this.langManager.getActionBar("reload-success");
                        String chatMessage = this.langManager.getMessage("reload-success");
                        this.sendActionBar(player, actionBarMessage);
                        player.sendMessage(chatMessage);
                    } else {
                        sender.sendMessage(this.langManager.getMessage("reload-success"));
                    }
                }
                catch (Exception BRIGHT_CYAN) { CoreLog.warn("Shop", BRIGHT_CYAN); }
                return true;
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getMessage("player-only"));
                return true;
            }
            Player player = (Player)sender;
            this.soundManager.playOpenSound(player);
            this.openMainShop(player);
            return true;
        }
        return false;
    }

    private void handleRemoveShopCommand(Player player, String[] args) {
        int slot;
        if (args.length < 2) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-usage")));
            return;
        }
        String slotStr = args[1];
        try {
            slot = Integer.parseInt(slotStr);
            int maxSlots = this.mainMenuRows * 9;
            if (slot < 0 || slot >= maxSlots) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("max", String.valueOf(maxSlots - 1));
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-invalid-slot", placeholders)));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-invalid-slot")));
            return;
        }
        String categoryToRemove = null;
        for (Map.Entry<String, ShopCategory> entry : this.categories.entrySet()) {
            if (entry.getValue().getSlot() != slot) continue;
            categoryToRemove = entry.getKey();
            break;
        }
        if (categoryToRemove == null) {
            HashMap placeholders = new HashMap();
            placeholders.put("slot", String.valueOf(slot));
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-no-shop-found", placeholders)));
            return;
        }
        try {
            File shopFile;
            File configFile;
            YamlConfiguration config;
            File mainguiFile = new File(this.getDataFolder(), "gui/maingui.yml");
            YamlConfiguration mainguiConfig = YamlConfiguration.loadConfiguration((File)mainguiFile);
            if (mainguiConfig.contains("main-menu.categories." + categoryToRemove)) {
                mainguiConfig.set("main-menu.categories." + categoryToRemove, null);
                mainguiConfig.save(mainguiFile);
            }
            if ((config = YamlConfiguration.loadConfiguration((File)(configFile = new File(this.getDataFolder(), "config.yml")))).contains("gui-titles." + categoryToRemove)) {
                config.set("gui-titles." + categoryToRemove, null);
                config.save(configFile);
                this.config = YamlConfiguration.loadConfiguration((File)configFile);
            }
            if ((shopFile = new File(this.shopsFolder, categoryToRemove + ".yml")).exists()) {
                shopFile.delete();
            }
            this.loadMainGuiConfig();
            this.loadGuiTitles();
            this.initializeCategories();
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("slot", String.valueOf(slot));
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-success", placeholders)));
            this.soundManager.playAddItemSound(player);
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("error", e.getMessage());
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeshop-failed", placeholders)));
            this.soundManager.playFailedSound(player);
        }
    }

    private void handleAddShopCommand(Player player, String[] args) {
        Material material;
        int slot;
        if (args.length < 6) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-usage")));
            return;
        }
        String shopName = args[1].toLowerCase();
        String slotStr = args[2];
        String materialName = args[3].toUpperCase();
        String displayName = args[4];
        String guiName = args[5].toLowerCase();
        if (this.categoryExists(shopName)) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("name", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-already-exists", placeholders)));
            return;
        }
        try {
            slot = Integer.parseInt(slotStr);
            int maxSlots = this.mainMenuRows * 9;
            if (slot < 0 || slot >= maxSlots) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("max", String.valueOf(maxSlots - 1));
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-invalid-slot", placeholders)));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-invalid-slot")));
            return;
        }
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("material", materialName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-invalid-material", placeholders)));
            return;
        }
        try {
            File mainguiFile;
            YamlConfiguration mainguiConfig;
            File configFile = new File(this.getDataFolder(), "config.yml");
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)configFile);
            if (!config.contains("gui-titles." + shopName)) {
                String existingTitle = config.getString("gui-titles." + guiName);
                if (existingTitle != null) {
                    config.set("gui-titles." + shopName, (Object)existingTitle);
                } else {
                    String defaultTitle = shopName.toUpperCase();
                    config.set("gui-titles." + shopName, (Object)defaultTitle);
                }
                config.save(configFile);
                this.config = YamlConfiguration.loadConfiguration((File)configFile);
            }
            if (!(mainguiConfig = YamlConfiguration.loadConfiguration((File)(mainguiFile = new File(this.getDataFolder(), "gui/maingui.yml")))).contains("main-menu.categories")) {
                mainguiConfig.createSection("main-menu.categories");
            }
            String categoryPath = "main-menu.categories." + shopName;
            mainguiConfig.set(categoryPath + ".displayname", (Object)displayName);
            mainguiConfig.set(categoryPath + ".material", (Object)material.toString());
            mainguiConfig.set(categoryPath + ".action", (Object)shopName);
            mainguiConfig.set(categoryPath + ".slot", (Object)slot);
            List<String> defaultLore = Arrays.asList(ColorUtils.color("&fClick to view the " + shopName + " shop"));
            mainguiConfig.set(categoryPath + ".lore", defaultLore);
            mainguiConfig.save(mainguiFile);
            File shopFile = new File(this.shopsFolder, shopName + ".yml");
            if (!shopFile.exists()) {
                YamlConfiguration shopConfig = new YamlConfiguration();
                shopConfig.set("rows", (Object)3);
                shopConfig.set("pages", (Object)1);
                shopConfig.save(shopFile);
            }
            this.loadMainGuiConfig();
            this.loadGuiTitles();
            this.initializeCategories();
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("name", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-success", placeholders)));
            this.soundManager.playAddItemSound(player);
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("error", e.getMessage());
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addshop-failed", placeholders)));
            this.soundManager.playFailedSound(player);
        }
    }

    private void handleAddHandItemCommand(Player player, String[] args) {
        int currentPages;
        int page;
        int slot;
        double price;
        if (args.length < 5) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-usage")));
            return;
        }
        String shopName = args[1].toLowerCase();
        String priceStr = args[2];
        String slotStr = args[3];
        String pageStr = args[4];
        if (!this.categoryExists(shopName)) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-shop-not-exist", placeholders)));
            return;
        }
        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (handItem == null || handItem.getType() == Material.AIR) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-no-item")));
            return;
        }
        String serializedItem = null;
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream((OutputStream)outputStream);
            dataOutput.writeObject((Object)handItem);
            dataOutput.close();
            serializedItem = Base64Coder.encodeLines(outputStream.toByteArray());
        }
        catch (Exception e) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("error", e.getMessage());
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-failed", placeholders)));
            return;
        }
        try {
            price = this.economyManager.parsePriceFromString(priceStr);
            if (price <= 0.0) {
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-price")));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-price")));
            return;
        }
        try {
            slot = Integer.parseInt(slotStr);
            CategoryInventory categoryInv = this.categoryInventories.get(shopName);
            int maxSlots = (categoryInv != null ? categoryInv.getRows() : 3) * 9;
            if (slot < 0 || slot >= maxSlots) {
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("max", String.valueOf(maxSlots - 1));
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-slot", placeholders)));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-slot")));
            return;
        }
        try {
            page = Integer.parseInt(pageStr);
            if (page < 1) {
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-page")));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-invalid-page")));
            return;
        }
        Material material = handItem.getType();
        int amount = handItem.getAmount();
        String displayName = null;
        ArrayList lore = new ArrayList();
        HashMap enchantments = new HashMap();
        if (handItem.hasItemMeta()) {
            ItemMeta meta = handItem.getItemMeta();
            if (meta.hasDisplayName()) {
                displayName = meta.getDisplayName();
            }
            if (meta.hasLore()) {
                lore = new ArrayList(meta.getLore());
            }
            if (meta.hasEnchants()) {
                enchantments.putAll(meta.getEnchants());
            }
        }
        String itemKey = material.toString().toLowerCase() + "_" + System.currentTimeMillis();
        File shopFile = new File(this.shopsFolder, shopName + ".yml");
        YamlConfiguration shopConfig = YamlConfiguration.loadConfiguration((File)shopFile);
        if (!shopConfig.contains("items")) {
            shopConfig.createSection("items");
        }
        if (!shopConfig.contains("rows")) {
            shopConfig.set("rows", (Object)3);
        }
        if (!shopConfig.contains("pages")) {
            int maxPage = 1;
            ConfigurationSection itemsSection = shopConfig.getConfigurationSection("items");
            if (itemsSection != null) {
                for (Object key : itemsSection.getKeys(false)) {
                    int n = shopConfig.getInt("items." + (String)key + ".page", 1);
                    if (n <= maxPage) continue;
                    maxPage = n;
                }
            }
            shopConfig.set("pages", (Object)maxPage);
        }
        if (page > (currentPages = shopConfig.getInt("pages", 1))) {
            shopConfig.set("pages", (Object)page);
            CategoryInventory categoryInv = this.categoryInventories.get(shopName);
            if (categoryInv != null) {
                categoryInv.setTotalPages(page);
            }
        }
        String itemPath = "items." + itemKey;
        shopConfig.set(itemPath + ".material", (Object)material.toString());
        shopConfig.set(itemPath + ".price", (Object)price);
        shopConfig.set(itemPath + ".slot", (Object)slot);
        shopConfig.set(itemPath + ".amount", (Object)amount);
        shopConfig.set(itemPath + ".page", (Object)page);
        shopConfig.set(itemPath + ".serialized-item", (Object)serializedItem);
        if (displayName != null && !displayName.isEmpty()) {
            shopConfig.set(itemPath + ".displayname", (Object)displayName);
        }
        if (!lore.isEmpty()) {
            shopConfig.set(itemPath + ".lore", lore);
        }
        if (!enchantments.isEmpty()) {
            ArrayList<String> enchantList = new ArrayList<String>();
            for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)enchantments.entrySet()) {
                enchantList.add(((Enchantment)entry.getKey()).getKey().getKey() + ":" + String.valueOf(entry.getValue()));
            }
            shopConfig.set(itemPath + ".enchant", enchantList);
        }
        try {
            shopConfig.save(shopFile);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-success", placeholders)));
            this.loadCategoryItems(shopName);
            this.soundManager.playAddItemSound(player);
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("error", e.getMessage());
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("addhanditem-failed", placeholders)));
            this.soundManager.playFailedSound(player);
        }
    }

    private void handleRemoveItemCommand(Player player, String[] args) {
        HashMap<String, String> placeholders;
        int page;
        int slot;
        if (args.length < 4) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-usage")));
            return;
        }
        String shopName = args[1].toLowerCase();
        String slotStr = args[2];
        String pageStr = args[3];
        if (!this.categoryExists(shopName)) {
            HashMap<String, String> placeholders2 = new HashMap<String, String>();
            placeholders2.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-shop-not-exist", placeholders2)));
            return;
        }
        try {
            slot = Integer.parseInt(slotStr);
            CategoryInventory categoryInv = this.categoryInventories.get(shopName);
            int maxSlots = (categoryInv != null ? categoryInv.getRows() : 3) * 9;
            if (slot < 0 || slot >= maxSlots) {
                HashMap<String, String> placeholders3 = new HashMap<String, String>();
                placeholders3.put("max", String.valueOf(maxSlots - 1));
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-invalid-slot", placeholders3)));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-invalid-slot")));
            return;
        }
        try {
            page = Integer.parseInt(pageStr);
            if (page < 1) {
                player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-invalid-page")));
                return;
            }
        }
        catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-invalid-page")));
            return;
        }
        File shopFile = new File(this.shopsFolder, shopName + ".yml");
        if (!shopFile.exists()) {
            HashMap<String, String> placeholders4 = new HashMap<String, String>();
            placeholders4.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-shop-not-exist", placeholders4)));
            return;
        }
        YamlConfiguration shopConfig = YamlConfiguration.loadConfiguration((File)shopFile);
        ConfigurationSection itemsSection = shopConfig.getConfigurationSection("items");
        if (itemsSection == null) {
            HashMap<String, String> placeholders5 = new HashMap<String, String>();
            placeholders5.put("slot", String.valueOf(slot));
            placeholders5.put("page", String.valueOf(page));
            placeholders5.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-item-not-found", placeholders5)));
            return;
        }
        String itemKeyToRemove = null;
        for (String itemKey : itemsSection.getKeys(false)) {
            int itemSlot = shopConfig.getInt("items." + itemKey + ".slot", -1);
            int itemPage = shopConfig.getInt("items." + itemKey + ".page", 1);
            if (itemSlot != slot || itemPage != page) continue;
            itemKeyToRemove = itemKey;
            break;
        }
        if (itemKeyToRemove == null) {
            placeholders = new HashMap<String, String>();
            placeholders.put("slot", String.valueOf(slot));
            placeholders.put("page", String.valueOf(page));
            placeholders.put("shop", shopName);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-item-not-found", placeholders)));
            return;
        }
        try {
            shopConfig.set("items." + itemKeyToRemove, null);
            if (shopConfig.getConfigurationSection("items").getKeys(false).isEmpty()) {
                shopConfig.set("items", null);
            }
            shopConfig.save(shopFile);
            placeholders = new HashMap();
            placeholders.put("shop", shopName);
            placeholders.put("slot", String.valueOf(slot));
            placeholders.put("page", String.valueOf(page));
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-success", placeholders)));
            this.loadCategoryItems(shopName);
            this.soundManager.playAddItemSound(player);
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            HashMap<String, String> placeholders6 = new HashMap<String, String>();
            placeholders6.put("error", e.getMessage());
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("removeitem-failed", placeholders6)));
            this.soundManager.playFailedSound(player);
        }
    }

    private void openMainShop(Player player) {
        int shardsSlot;
        int shardsSlotTemp;
        if (this.categories.isEmpty()) {
            player.sendMessage(this.langManager.getMessage("shop-unavailable"));
            return;
        }
        int size = this.mainMenuRows * 9;
        Inventory inv = Bukkit.createInventory(null, (int)size, (String)this.mainMenuTitle);
        HashSet<Integer> usedSlots = new HashSet<Integer>();
        for (ShopCategory shopCategory : this.categories.values()) {
            if (shopCategory.getSlot() < 0 || shopCategory.getSlot() >= size) continue;
            usedSlots.add(shopCategory.getSlot());
        }
        if (this.shardsManager != null && this.shardsManager.isShardsEnabled() && (shardsSlotTemp = this.shardsManager.getMainMenuSlot()) >= 0 && shardsSlotTemp < size) {
            usedSlots.add(shardsSlotTemp);
        }
        if (this.fillEnabled && this.fillItem != null && this.fillSlots.length > 0) {
            HashSet<Integer> fillSlotSet = new HashSet<Integer>();
            for (String slotRange : this.fillSlots) {
                try {
                    if (slotRange.contains("-")) {
                        String[] rangeParts = slotRange.split("-");
                        int start = Integer.parseInt(rangeParts[0].trim());
                        int end = Integer.parseInt(rangeParts[1].trim());
                        for (int i = start; i <= end; ++i) {
                            if (i < 0 || i >= size || usedSlots.contains(i)) continue;
                            fillSlotSet.add(i);
                        }
                        continue;
                    }
                    int slot = Integer.parseInt(slotRange.trim());
                    if (slot < 0 || slot >= size || usedSlots.contains(slot)) continue;
                    fillSlotSet.add(slot);
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("Shop", numberFormatException); }
            }
            Iterator iterator = fillSlotSet.iterator();
            while (iterator.hasNext()) {
                int slot = (Integer)iterator.next();
                inv.setItem(slot, this.fillItem.clone());
            }
        }
        for (ShopCategory shopCategory : this.categories.values()) {
            if (shopCategory.getSlot() >= size) continue;
            inv.setItem(shopCategory.getSlot(), shopCategory.getDisplayItem());
        }
        if (this.shardsManager != null && this.shardsManager.isShardsEnabled() && (shardsSlot = this.shardsManager.getMainMenuSlot()) < size) {
            inv.setItem(shardsSlot, this.shardsManager.getMainMenuItem());
        }
        player.openInventory(inv);
    }

    private void openCategory(Player player, String categoryKey) {
        this.openCategory(player, categoryKey, 1);
    }

    private void openCategory(Player player, String categoryKey, int page) {
        String requiredPerm;
        CategoryInventory categoryInventory = this.categoryInventories.get(categoryKey);
        if (categoryInventory == null) {
            player.sendMessage(this.langManager.getMessage("category-unavailable"));
            return;
        }
        if (categoryInventory.isPremium() && (requiredPerm = categoryInventory.getPermission()) != null && !requiredPerm.isEmpty() && !player.hasPermission(requiredPerm)) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("permission", requiredPerm);
            player.sendMessage(ColorUtils.color(this.langManager.getMessage("no-access", placeholders)));
            return;
        }
        int totalPages = categoryInventory.getTotalPages();
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }
        this.categoryPages.computeIfAbsent(categoryKey, k -> new HashMap()).put(player.getUniqueId(), page);
        int rows = categoryInventory.getRows();
        int size = rows * 9;
        String categoryTitle = this.getGuiTitleFromConfig(categoryKey, page, totalPages);
        Inventory inv = Bukkit.createInventory(null, (int)size, (String)categoryTitle);
        categoryInventory.populateInventory(inv, page);
        if (page == 1) {
            if (this.backButton != null) {
                int backSlot = this.config.getInt("back-button.slot", size - 5);
                if (backSlot >= 0 && backSlot < size) {
                    inv.setItem(backSlot, this.backButton);
                } else {
                    inv.setItem(size - 1, this.backButton);
                }
            } else {
                this.createDefaultBackButton();
                int backSlot = this.config.getInt("back-button.slot", size - 5);
                if (backSlot >= 0 && backSlot < size) {
                    inv.setItem(backSlot, this.backButton);
                } else {
                    inv.setItem(size - 1, this.backButton);
                }
            }
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        String shardShopTitle = "";
        if (this.shardsManager != null) {
            shardShopTitle = this.shardsManager.getShardShopTitle();
        }
        String shardConfirmTitle = "";
        if (this.shardConfirmMenu != null) {
            shardConfirmTitle = this.shardConfirmMenu.getTitle();
        }
        if (title.equals(this.mainMenuTitle)) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) {
                return;
            }
            Player player = (Player)event.getWhoClicked();
            ItemStack clickedItem = event.getCurrentItem();
            if (this.fillEnabled && this.fillItem != null && clickedItem.isSimilar(this.fillItem)) {
                return;
            }
            if (this.shardsManager != null && this.shardsManager.isShardsEnabled() && this.shardsManager.getMainMenuItem().isSimilar(clickedItem)) {
                this.shardsManager.openShardShop(player);
                return;
            }
            for (ShopCategory category : this.categories.values()) {
                if (!category.getDisplayItem().isSimilar(clickedItem)) continue;
                this.soundManager.playClickSound(player);
                String action = category.getAction();
                String command = category.getCommand();
                if ("command".equalsIgnoreCase(action) && command != null && !command.isEmpty()) {
                    player.performCommand(command);
                } else {
                    this.soundManager.playClickSound(player);
                    this.openCategory(player, action);
                }
                break;
            }
        } else if (this.isCategoryTitle(title)) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                event.setCancelled(true);
            }
            if (event.getCurrentItem() == null) {
                return;
            }
            Player player = (Player)event.getWhoClicked();
            ItemStack clickedItem = event.getCurrentItem();
            int clickedSlot = event.getSlot();
            if (this.backButton != null && clickedItem.isSimilar(this.backButton)) {
                if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                    event.setCancelled(true);
                }
                this.soundManager.playClickSound(player);
                this.openMainShop(player);
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                ShopItem shopItem;
                String categoryName = this.getCategoryNameFromTitle(title);
                if (categoryName.isEmpty()) {
                    return;
                }
                CategoryInventory categoryInventory = this.categoryInventories.get(categoryName);
                if (categoryInventory == null) {
                    return;
                }
                int currentPage = 1;
                if (this.categoryPages.containsKey(categoryName) && this.categoryPages.get(categoryName).containsKey(player.getUniqueId())) {
                    currentPage = this.categoryPages.get(categoryName).get(player.getUniqueId());
                }
                if (categoryInventory.getPreviousPageItem() != null && clickedItem.isSimilar(categoryInventory.getPreviousPageItem()) && clickedSlot == categoryInventory.getPreviousPageSlot() && currentPage > 1) {
                    this.soundManager.playClickSound(player);
                    this.openCategory(player, categoryName, currentPage - 1);
                    return;
                }
                if (categoryInventory.getNextPageItem() != null && clickedItem.isSimilar(categoryInventory.getNextPageItem()) && clickedSlot == categoryInventory.getNextPageSlot() && currentPage < categoryInventory.getTotalPages()) {
                    this.soundManager.playClickSound(player);
                    this.openCategory(player, categoryName, currentPage + 1);
                    return;
                }
                if (!clickedItem.hasItemMeta()) {
                    return;
                }
                if (categoryInventory != null && (shopItem = categoryInventory.getItem(clickedItem)) != null) {
                    this.soundManager.playClickSound(player);
                    UUID playerId = player.getUniqueId();
                    this.pendingPurchases.put(playerId, new PurchaseData(this, this, shopItem, clickedItem, clickedItem.getAmount(), categoryName));
                    if (this.confirmMenu != null) {
                        this.confirmMenu.openConfirmMenu(player, shopItem, clickedItem);
                    } else {
                        this.processPurchase(player, shopItem, clickedItem.getAmount());
                    }
                    return;
                }
            }
        } else if (this.confirmMenu != null && title.equals(this.confirmMenu.getTitle())) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                event.setCancelled(true);
            }
            if (!(event.getWhoClicked() instanceof Player)) {
                return;
            }
            Player player = (Player)event.getWhoClicked();
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem == null || !clickedItem.hasItemMeta()) {
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                UUID playerId = player.getUniqueId();
                PurchaseData purchaseData = this.pendingPurchases.get(playerId);
                if (purchaseData == null) {
                    return;
                }
                if (event.getSlot() == 13) {
                    this.soundManager.playClickSound(player);
                    return;
                }
                this.handleConfirmMenuAction(player, purchaseData, clickedItem, event.getSlot());
            }
        } else if (this.shardsManager != null && title.equals(shardShopTitle)) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null) {
                return;
            }
            Player player = (Player)event.getWhoClicked();
            ItemStack clickedItem = event.getCurrentItem();
            int clickedSlot = event.getSlot();
            if (this.backButton != null && clickedItem.isSimilar(this.backButton)) {
                this.soundManager.playClickSound(player);
                this.openMainShop(player);
                return;
            }
            if (!clickedItem.hasItemMeta()) {
                return;
            }
            ShardsManager.ShardShopItem shardItem = this.shardsManager.getShardItem(clickedItem, clickedSlot);
            if (shardItem != null) {
                this.soundManager.playClickSound(player);
                if (this.shardConfirmMenu != null) {
                    UUID playerId = player.getUniqueId();
                    this.pendingShardPurchases.put(playerId, new ShardPurchaseData(this, this, shardItem, clickedItem, clickedItem.getAmount()));
                    this.shardConfirmMenu.openConfirmMenu(player, shardItem, clickedItem);
                } else {
                    boolean success = shardItem.purchaseItem(player, clickedItem.getAmount());
                    if (success) {
                        this.soundManager.playBuySound(player);
                        player.closeInventory();
                    } else {
                        this.soundManager.playDeclineSound(player);
                    }
                }
                return;
            }
        } else if (this.shardConfirmMenu != null && title.equals(shardConfirmTitle)) {
            if (event.isShiftClick()) {
                event.setCancelled(true);
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                event.setCancelled(true);
            }
            if (!(event.getWhoClicked() instanceof Player)) {
                return;
            }
            Player player = (Player)event.getWhoClicked();
            ItemStack clickedItem = event.getCurrentItem();
            if (clickedItem == null || !clickedItem.hasItemMeta()) {
                return;
            }
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
                UUID playerId = player.getUniqueId();
                ShardPurchaseData purchaseData = this.pendingShardPurchases.get(playerId);
                if (purchaseData == null) {
                    return;
                }
                String action = this.shardConfirmMenu.getButtonAction(event.getSlot());
                if (action == null) {
                    return;
                }
                switch (action) {
                    case "confirm": {
                        ShardsManager.ShardShopItem shardShopItem = purchaseData.shardItem;
                        this.pendingShardPurchases.get(playerId);
                        boolean success = shardShopItem.purchaseItem(player, purchaseData.amount);
                        if (success) {
                            this.pendingShardPurchases.remove(playerId);
                            this.soundManager.playBuySound(player);
                            ShardShopInPlace.refresh(this.shardsManager, player);
                            break;
                        }
                        this.soundManager.playDeclineSound(player);
                        break;
                    }
                    case "back": {
                        this.soundManager.playClickSound(player);
                        this.pendingShardPurchases.remove(playerId);
                        this.shardsManager.openShardShop(player);
                    }
                }
            }
        }
    }

    private String getCategoryNameFromTitle(String title) {
        ConfigurationSection titlesSection = this.config.getConfigurationSection("gui-titles");
        if (titlesSection != null) {
            for (String key : titlesSection.getKeys(false)) {
                String configTitle = this.config.getString("gui-titles." + key);
                if (configTitle == null) continue;
                String cleanConfigTitle = configTitle.replace("%page%", "").trim();
                String cleanTitle = title;
                if (!(cleanTitle = cleanTitle.replaceAll("\\s+\\d+$", "").trim()).equals(ColorUtils.color(cleanConfigTitle))) continue;
                return key;
            }
        }
        return "";
    }

    private boolean isCategoryTitle(String title) {
        ConfigurationSection titlesSection = this.config.getConfigurationSection("gui-titles");
        if (titlesSection != null) {
            for (String key : titlesSection.getKeys(false)) {
                String configTitle = this.config.getString("gui-titles." + key);
                if (configTitle == null) continue;
                String cleanConfigTitle = configTitle.replace("%page%", "").trim();
                String cleanTitle = title;
                if (!(cleanTitle = cleanTitle.replaceAll("\\s+\\d+$", "").trim()).equals(ColorUtils.color(cleanConfigTitle))) continue;
                return true;
            }
        }
        return false;
    }

    private void handleConfirmMenuAction(Player player, PurchaseData purchaseData, ItemStack clickedItem, int slot) {
        if (this.confirmMenu == null) {
            return;
        }
        String action = this.confirmMenu.getButtonAction(slot);
        if (action == null) {
            return;
        }
        Material material = purchaseData.shopItem.getMaterial();
        int maxStack = 64;
        if (material == Material.ENDER_PEARL) {
            maxStack = 16;
        } else if (material == Material.TOTEM_OF_UNDYING) {
            maxStack = 1;
        }
        switch (action) {
            case "confirm": {
                this.processPurchase(player, purchaseData.shopItem, purchaseData.amount);
                break;
            }
            case "back": {
                this.soundManager.playClickSound(player);
                this.openCategory(player, purchaseData.categoryName);
                this.pendingPurchases.remove(player.getUniqueId());
                break;
            }
            case "add1": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = Math.min(maxStack, purchaseData.amount + 1);
                this.updateConfirmMenu(player, purchaseData);
                break;
            }
            case "add10": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = Math.min(maxStack, purchaseData.amount + 10);
                this.updateConfirmMenu(player, purchaseData);
                break;
            }
            case "add64": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = maxStack;
                this.updateConfirmMenu(player, purchaseData);
                break;
            }
            case "remove1": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = Math.max(1, purchaseData.amount - 1);
                this.updateConfirmMenu(player, purchaseData);
                break;
            }
            case "remove10": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = Math.max(1, purchaseData.amount - 10);
                this.updateConfirmMenu(player, purchaseData);
                break;
            }
            case "remove64": {
                this.soundManager.playClickSound(player);
                purchaseData.amount = 1;
                this.updateConfirmMenu(player, purchaseData);
            }
        }
    }

    private void updateConfirmMenu(Player player, PurchaseData purchaseData) {
        ItemStack updatedItem = purchaseData.originalItem.clone();
        updatedItem.setAmount(purchaseData.amount);
        this.confirmMenu.openConfirmMenu(player, purchaseData.shopItem, updatedItem);
    }

    private void processPurchase(Player player, ShopItem shopItem, int amount) {
        try {
            boolean hasSpace;
            boolean hasCommands;
            double totalPrice = shopItem.getPrice() * (double)amount;
            if (!this.checkCooldown(player)) {
                return;
            }
            String itemName = shopItem.getDisplayName();
            if (itemName == null || itemName.isEmpty()) {
                itemName = this.getLocalizedItemName(shopItem.getMaterial());
            }
            boolean bl = hasCommands = shopItem.getPurchaseCommands() != null && !shopItem.getPurchaseCommands().isEmpty();
            if (!hasCommands && !(hasSpace = this.hasEnoughInventorySpace(player, shopItem, amount))) {
                this.soundManager.playDeclineSound(player);
                String message = this.langManager.getMessage("inventory-full");
                if (message != null) {
                    player.sendMessage(ColorUtils.color(message));
                }
                return;
            }
            if (hasCommands) {
                if (this.economy != null && this.economyEnabled) {
                    double balance = this.economy.getBalance((OfflinePlayer)player);
                    if (balance < totalPrice) {
                        this.soundManager.playDeclineSound(player);
                        String formattedPrice = this.economyManager.formatMoneyWithCurrency(totalPrice, this.economy.currencyNamePlural());
                        HashMap<String, String> placeholders = new HashMap<String, String>();
                        placeholders.put("price", formattedPrice);
                        placeholders.put("currency", this.economy.currencyNamePlural());
                        this.langManager.sendModuleMessage(player, "not-enough-money", placeholders);
                        return;
                    }
                    EconomyResponse response = this.economy.withdrawPlayer((OfflinePlayer)player, totalPrice);
                    if (!response.transactionSuccess()) {
                        this.soundManager.playDeclineSound(player);
                        HashMap<String, String> placeholders = new HashMap<String, String>();
                        placeholders.put("error", response.errorMessage);
                        this.langManager.sendModuleMessage(player, "transaction-failed", placeholders);
                        return;
                    }
                }
                for (String command : shopItem.getPurchaseCommands()) {
                    String processedCommand = command.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount));
                    if (this.isFolia) {
                        String finalCommand = processedCommand;
                        this.getServer().getGlobalRegionScheduler().execute((Plugin)this, () -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)finalCommand));
                        continue;
                    }
                    Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)processedCommand);
                }
                this.soundManager.playBuySound(player);
                String formattedPrice = this.economy != null && this.economyEnabled ? this.economyManager.formatMoneyWithCurrency(totalPrice, this.economy.currencyNamePlural()) : this.economyManager.formatMoneyWithCurrency(totalPrice, "$");
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("item", amount + "x " + itemName);
                placeholders.put("price", formattedPrice);
                this.langManager.sendModuleMessage(player, "purchase-success", placeholders);
                if (this.playerDataManager != null) {
                    String itemNameLog = shopItem.getMaterial().toString();
                    this.playerDataManager.logPurchase(player, itemNameLog, amount, totalPrice);
                }
                return;
            }
            if (this.economy == null || !this.economyEnabled) {
                ItemStack itemToGive = this.createItemWithoutPriceLore(shopItem, amount);
                this.addItemToPlayer(player, itemToGive);
                this.soundManager.playBuySound(player);
                String formattedPrice = this.economyManager.formatMoneyWithCurrency(totalPrice, "$");
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("item", amount + "x " + itemName);
                placeholders.put("price", formattedPrice);
                placeholders.put("currency", "$");
                this.langManager.sendModuleMessage(player, "purchase-success", placeholders);
                if (this.playerDataManager != null) {
                    String itemNameLog = shopItem.getMaterial().toString();
                    this.playerDataManager.logPurchase(player, itemNameLog, amount, totalPrice);
                }
                return;
            }
            double balance = this.economy.getBalance((OfflinePlayer)player);
            if (balance >= totalPrice) {
                EconomyResponse response = this.economy.withdrawPlayer((OfflinePlayer)player, totalPrice);
                if (response.transactionSuccess()) {
                    ItemStack itemToGive = this.createItemWithoutPriceLore(shopItem, amount);
                    this.addItemToPlayer(player, itemToGive);
                    this.soundManager.playBuySound(player);
                    String formattedPrice = this.economyManager.formatMoneyWithCurrency(totalPrice, this.economy.currencyNamePlural());
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("item", amount + "x " + itemName);
                    placeholders.put("price", formattedPrice);
                    placeholders.put("currency", this.economy.currencyNamePlural());
                    this.langManager.sendModuleMessage(player, "purchase-success", placeholders);
                    if (this.playerDataManager != null) {
                        String itemNameLog = shopItem.getMaterial().toString();
                        this.playerDataManager.logPurchase(player, itemNameLog, amount, totalPrice);
                    }
                } else {
                    this.soundManager.playDeclineSound(player);
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("error", response.errorMessage);
                    this.langManager.sendModuleMessage(player, "transaction-failed", placeholders);
                }
            } else {
                this.soundManager.playDeclineSound(player);
                String formattedPrice = this.economyManager.formatMoneyWithCurrency(totalPrice, this.economy.currencyNamePlural());
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("price", formattedPrice);
                placeholders.put("currency", this.economy.currencyNamePlural());
                this.langManager.sendModuleMessage(player, "not-enough-money", placeholders);
            }
        }
        catch (Exception e) {
            CoreLog.error("Shop", e);
            this.soundManager.playDeclineSound(player);
        }
    }

    private boolean hasEnoughInventorySpace(Player player, ShopItem shopItem, int amount) {
        int remainingAmount = amount;
        Material material = shopItem.getMaterial();
        int maxStackSize = material.getMaxStackSize();
        for (int i = 0; i <= 35; ++i) {
            int spaceInStack;
            ItemStack item = player.getInventory().getItem(i);
            if (remainingAmount <= 0) break;
            if (item == null || item.getType() == Material.AIR) {
                int canTake = Math.min(remainingAmount, maxStackSize);
                remainingAmount -= canTake;
                continue;
            }
            if (item.getType() != material || !this.itemsAreSimilarForStacking(item, shopItem) || (spaceInStack = maxStackSize - item.getAmount()) <= 0) continue;
            int canTake = Math.min(remainingAmount, spaceInStack);
            remainingAmount -= canTake;
        }
        return remainingAmount <= 0;
    }

    private boolean itemsAreSimilarForStacking(ItemStack existing, ShopItem newItem) {
        String newName;
        if (!existing.hasItemMeta() && (newItem.getDisplayName() == null || newItem.getDisplayName().isEmpty())) {
            return true;
        }
        ItemMeta existingMeta = existing.getItemMeta();
        if (existingMeta == null) {
            return newItem.getDisplayName() == null || newItem.getDisplayName().isEmpty();
        }
        String existingName = existingMeta.hasDisplayName() ? existingMeta.getDisplayName() : "";
        String string = newName = newItem.getDisplayName() != null ? newItem.getDisplayName() : "";
        if (!existingName.equals(newName)) {
            return false;
        }
        List existingLore = existingMeta.hasLore() ? existingMeta.getLore() : new ArrayList();
        List<String> newLore = newItem.getLore() != null ? newItem.getLore() : new ArrayList<String>();
        return existingLore.equals(newLore);
    }

    private String getLocalizedItemName(Material material) {
        if (material == null) {
            return "";
        }
        try {
            ItemStack tempItem = new ItemStack(material);
            ItemMeta meta = tempItem.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                return meta.getDisplayName();
            }
        }
        catch (Exception exception) { CoreLog.warn("Shop", exception); }
        return this.materialToReadableName(material.toString());
    }

    private String materialToReadableName(String materialName) {
        if (materialName == null) {
            return "";
        }
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return result.toString().trim();
    }

    public void sendActionBar(Player player, String message) {
        try {
            player.sendActionBar(ColorUtils.color(message));
        }
        catch (Exception e) {
            player.sendMessage(ColorUtils.color(message));
        }
    }

    private ItemStack createItemWithoutPriceLore(ShopItem shopItem, int amount) {
        ItemStack item;
        boolean hasEnchantments;
        if (shopItem.shouldUseSerializedItem() && shopItem.getSerializedItemStack() != null && !shopItem.getSerializedItemStack().isEmpty()) {
            try {
                ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(shopItem.getSerializedItemStack()));
                BukkitObjectInputStream dataInput = new BukkitObjectInputStream((InputStream)inputStream);
                ItemStack item2 = (ItemStack)dataInput.readObject();
                dataInput.close();
                item2.setAmount(amount);
                return item2;
            }
            catch (Exception e) {
                CoreLog.error("Shop", e);
            }
        }
        List<String> originalLore = shopItem.getOriginalLore();
        Map<Enchantment, Integer> enchantments = shopItem.getEnchantments();
        boolean bl = hasEnchantments = enchantments != null && !enchantments.isEmpty();
        if (shopItem.getPotionEffect() != null && !shopItem.getPotionEffect().isEmpty()) {
            PotionMeta meta;
            Material potionMaterial = shopItem.getMaterial();
            if (potionMaterial != Material.POTION && potionMaterial != Material.SPLASH_POTION && potionMaterial != Material.LINGERING_POTION) {
                potionMaterial = Material.POTION;
            }
            if ((meta = (PotionMeta)(item = new ItemStack(potionMaterial, amount)).getItemMeta()) != null) {
                PotionEffectType effectType;
                String effectStr = shopItem.getPotionEffect();
                String[] parts = effectStr.split(":");
                String effectName = parts[0];
                int amplifier = shopItem.getPotionAmplifier();
                if (parts.length > 1) {
                    try {
                        amplifier = Integer.parseInt(parts[1]);
                    }
                    catch (NumberFormatException numberFormatException) { CoreLog.debug("Shop", numberFormatException); }
                }
                if ((effectType = PotionEffectType.getByName((String)effectName)) == null) {
                    try {
                        effectType = PotionEffectType.getByKey((NamespacedKey)NamespacedKey.minecraft((String)effectName.toLowerCase()));
                    }
                    catch (Exception exception) { CoreLog.warn("Shop", exception); }
                }
                if (effectType != null) {
                    PotionEffect effect = new PotionEffect(effectType, shopItem.getPotionDuration(), amplifier);
                    meta.addCustomEffect(effect, true);
                }
                if (effectType != null) {
                    String name = effectType.getName();
                    if (name.equals("STRENGTH")) {
                        meta.setColor(Color.fromRGB((int)255, (int)128, (int)0));
                    } else if (name.equals("SPEED")) {
                        meta.setColor(Color.fromRGB((int)0, (int)191, (int)255));
                    } else if (name.equals("REGENERATION")) {
                        meta.setColor(Color.fromRGB((int)255, (int)105, (int)180));
                    } else if (name.equals("INVISIBILITY")) {
                        meta.setColor(Color.fromRGB((int)255, (int)255, (int)255));
                    } else if (name.equals("LEAPING") || name.equals("JUMP_BOOST")) {
                        meta.setColor(Color.fromRGB((int)255, (int)255, (int)153));
                    } else if (name.equals("FIRE_RESISTANCE")) {
                        meta.setColor(Color.fromRGB((int)255, (int)128, (int)0));
                    } else if (name.equals("WATER_BREATHING")) {
                        meta.setColor(Color.fromRGB((int)0, (int)128, (int)255));
                    } else if (name.equals("NIGHT_VISION")) {
                        meta.setColor(Color.fromRGB((int)144, (int)238, (int)144));
                    } else if (name.equals("POISON")) {
                        meta.setColor(Color.fromRGB((int)50, (int)200, (int)50));
                    } else {
                        meta.setColor(Color.fromRGB((int)50, (int)200, (int)50));
                    }
                }
                meta.setDisplayName(shopItem.getDisplayName());
                ArrayList<String> finalLore = new ArrayList<String>();
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                        String enchantName = this.getEnchantmentDisplayName(entry.getKey());
                        String romanLevel = this.toRoman(entry.getValue());
                        finalLore.add("\u00a77" + enchantName + " " + romanLevel);
                    }
                    if (originalLore != null && !originalLore.isEmpty()) {
                        if (!finalLore.isEmpty() && !((String)finalLore.get(finalLore.size() - 1)).isEmpty()) {
                            finalLore.add("");
                        }
                        finalLore.addAll(originalLore);
                    }
                } else if (originalLore != null && !originalLore.isEmpty()) {
                    finalLore.addAll(originalLore);
                }
                meta.setLore(finalLore);
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                        meta.addEnchant(entry.getKey(), entry.getValue().intValue(), true);
                    }
                    meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
                }
                item.setItemMeta((ItemMeta)meta);
            }
        } else {
            item = new ItemStack(shopItem.getMaterial(), amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(shopItem.getDisplayName());
                ArrayList<String> finalLore = new ArrayList<String>();
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                        String enchantName = this.getEnchantmentDisplayName(entry.getKey());
                        String romanLevel = this.toRoman(entry.getValue());
                        finalLore.add("\u00a77" + enchantName + " " + romanLevel);
                    }
                    if (originalLore != null && !originalLore.isEmpty()) {
                        if (!finalLore.isEmpty() && !((String)finalLore.get(finalLore.size() - 1)).isEmpty()) {
                            finalLore.add("");
                        }
                        finalLore.addAll(originalLore);
                    }
                } else if (originalLore != null && !originalLore.isEmpty()) {
                    finalLore.addAll(originalLore);
                }
                meta.setLore(finalLore);
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
                        meta.addEnchant(entry.getKey(), entry.getValue().intValue(), true);
                    }
                    meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private String getEnchantmentDisplayName(Enchantment enchant) {
        if (enchant == null) {
            return "Invaild";
        }
        switch (enchant.getKey().getKey()) {
            case "unbreaking": {
                return "Unbreaking";
            }
            case "protection": {
                return "Protection";
            }
            case "fire_protection": {
                return "Fire protection";
            }
            case "feather_falling": {
                return "Falldamage";
            }
            case "blast_protection": {
                return "Blast protection";
            }
            case "projectile_protection": {
                return "Projectile protection";
            }
            case "sharpness": {
                return "Sharpness";
            }
            case "bane_of_arthropods": {
                return "Bane of arthropods";
            }
            case "smite": {
                return "Smite";
            }
            case "efficiency": {
                return "Efficiency";
            }
            case "fortune": {
                return "Fortune";
            }
            case "looting": {
                return "Looting";
            }
            case "power": {
                return "Power";
            }
            case "flame": {
                return "Flame";
            }
            case "infinity": {
                return "Infinity";
            }
            case "punch": {
                return "Punch";
            }
            case "aqua_affinity": {
                return "Aqua Affinity";
            }
            case "respiration": {
                return "Respiration";
            }
            case "thorns": {
                return "Thorns";
            }
            case "mending": {
                return "Mending";
            }
            case "silk_touch": {
                return "Silk Touch";
            }
            case "depth_strider": {
                return "Depth Strider";
            }
            case "frost_walker": {
                return "Frost Walker";
            }
            case "sweeping": {
                return "Sweeping Edge";
            }
            case "quick_charge": {
                return "Quick Charge";
            }
            case "multishot": {
                return "Multishot";
            }
            case "piercing": {
                return "Piercing";
            }
            case "loyalty": {
                return "Loyalty";
            }
            case "impaling": {
                return "Impaling";
            }
            case "riptide": {
                return "Riptide";
            }
            case "channeling": {
                return "Channeling";
            }
            case "swift_sneak": {
                return "Swift Sneak";
            }
            case "soul_speed": {
                return "Soul Speed";
            }
        }
        return enchant.getKey().getKey();
    }

    private String toRoman(int number) {
        switch (number) {
            case 1: {
                return "I";
            }
            case 2: {
                return "II";
            }
            case 3: {
                return "III";
            }
            case 4: {
                return "IV";
            }
            case 5: {
                return "V";
            }
            case 6: {
                return "VI";
            }
            case 7: {
                return "VII";
            }
            case 8: {
                return "VIII";
            }
            case 9: {
                return "IX";
            }
            case 10: {
                return "X";
            }
        }
        return String.valueOf(number);
    }

    private void addItemToPlayer(Player player, ItemStack item) {
        HashMap leftover = player.getInventory().addItem(new ItemStack[]{item});
        if (!leftover.isEmpty()) {
            player.sendMessage(this.langManager.getMessage("inventory-full"));
        }
    }

    public List<String> getCategoryNames() {
        return new ArrayList<String>(this.categories.keySet());
    }

    public boolean categoryExists(String categoryKey) {
        return this.categories.containsKey(categoryKey);
    }

    public Economy getEconomy() {
        return this.economy;
    }

    public boolean isEconomyEnabled() {
        return this.economyEnabled;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public ConfirmMenu getConfirmMenu() {
        return this.confirmMenu;
    }

    public ShardConfirmMenu getShardConfirmMenu() {
        return this.shardConfirmMenu;
    }

    public EconomyManager getEconomyManager() {
        return this.economyManager;
    }

    public ShardsManager getShardsManager() {
        return this.shardsManager;
    }

    public ItemStack getBackButton() {
        return this.backButton;
    }

    public PlayerDataManager getPlayerDataManager() {
        return this.playerDataManager;
    }

    private class PurchaseData {
        public ShopItem shopItem;
        public ItemStack originalItem;
        public int amount;
        public String categoryName;

        public PurchaseData(Shop shop, Shop shop2, ShopItem shopItem, ItemStack originalItem, int amount, String categoryName) {
            this.shopItem = shopItem;
            this.originalItem = originalItem;
            this.amount = amount;
            this.categoryName = categoryName;
        }
    }

    private class ShardPurchaseData {
        public ShardsManager.ShardShopItem shardItem;
        public ItemStack originalItem;
        public int amount;

        public ShardPurchaseData(Shop shop, Shop shop2, ShardsManager.ShardShopItem shardItem, ItemStack originalItem, int amount) {
            this.shardItem = shardItem;
            this.originalItem = originalItem;
            this.amount = amount;
        }
    }
}

