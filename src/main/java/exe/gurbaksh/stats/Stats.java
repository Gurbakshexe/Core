package exe.gurbaksh.stats;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.stats.PlaceholderFix;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public final class Stats
extends FeatureModule
implements Listener {
    private FileConfiguration guiConfig;
    private final Map<UUID, String> openInventories = new HashMap<UUID, String>();
    private boolean papiEnabled = false;
    private Set<String> knownPlayersCache = null;
    private static final Map<String, Sound> SOUND_MAP = Stats.createSoundMap();

    private static Map<String, Sound> createSoundMap() {
        HashMap<String, Sound> map = new HashMap<String, Sound>();
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj != null && registryObj instanceof Iterable) {
                Iterable soundRegistry = (Iterable)registryObj;
                for (Sound sound : (Iterable<Sound>)(Iterable<?>)soundRegistry) {
                    if (!(sound instanceof Keyed)) continue;
                    String key = sound.getKey().getKey();
                    map.put(key.toUpperCase(), sound);
                    map.put(sound.getKey().toString().toUpperCase(), sound);
                }
            } else {
                Stats.initializeLegacySoundMap(map);
            }
        }
        catch (Exception e) {
            Stats.initializeLegacySoundMap(map);
        }
        return map;
    }

    private static void initializeLegacySoundMap(Map<String, Sound> map) {
        try {
            map.put("ENTITY_PLAYER_LEVELUP", Sound.ENTITY_PLAYER_LEVELUP);
            map.put("UI_BUTTON_CLICK", Sound.UI_BUTTON_CLICK);
            map.put("ENTITY_VILLAGER_NO", Sound.ENTITY_VILLAGER_NO);
            map.put("BLOCK_NOTE_BLOCK_PLING", Sound.BLOCK_NOTE_BLOCK_PLING);
            map.put("ENTITY_EXPERIENCE_ORB_PICKUP", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        }
        catch (Exception exception) { CoreLog.warn("Stats", exception); }
    }

    private Sound getSoundByKey(String soundKey) {
        String upperSoundKey = soundKey.toUpperCase();
        Sound sound = SOUND_MAP.get(upperSoundKey);
        if (sound != null) {
            return sound;
        }
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj != null) {
                Object soundObj;
                NamespacedKey key;
                Method getMethod = registryObj.getClass().getMethod("get", NamespacedKey.class);
                NamespacedKey namespacedKey = key = upperSoundKey.contains(":") ? NamespacedKey.fromString((String)upperSoundKey.toLowerCase()) : NamespacedKey.minecraft((String)upperSoundKey.toLowerCase());
                if (key != null && (soundObj = getMethod.invoke(registryObj, key)) instanceof Sound) {
                    return (Sound)soundObj;
                }
            }
        }
        catch (Exception registryClass) { CoreLog.warn("Stats", registryClass); }
        try {
            if (this.isLegacySoundAPI()) {
                Sound[] sounds;
                Method valuesMethod = Sound.class.getMethod("values", new Class[0]);
                for (Sound s : sounds = (Sound[])valuesMethod.invoke(null, new Object[0])) {
                    Method nameMethod = Sound.class.getMethod("name", new Class[0]);
                    String name = (String)nameMethod.invoke((Object)s, new Object[0]);
                    if (!name.equalsIgnoreCase(upperSoundKey)) continue;
                    return s;
                }
            }
        }
        catch (Exception valuesMethod) { CoreLog.warn("Stats", valuesMethod); }
        try {
            return Sound.ENTITY_PLAYER_LEVELUP;
        }
        catch (Exception e) {
            return this.getAnyAvailableSound();
        }
    }

    private Sound getAnyAvailableSound() {
        try {
            Iterator iterator;
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj instanceof Iterable && (iterator = ((Iterable)registryObj).iterator()).hasNext()) {
                Sound s = (Sound)iterator.next();
                return s;
            }
        }
        catch (Exception e) {
            try {
                Method valuesMethod = Sound.class.getMethod("values", new Class[0]);
                Sound[] sounds = (Sound[])valuesMethod.invoke(null, new Object[0]);
                if (sounds.length > 0) {
                    return sounds[0];
                }
            }
            catch (Exception exception) { CoreLog.warn("Stats", exception); }
        }
        return null;
    }

    private boolean isLegacySoundAPI() {
        try {
            Sound.class.getMethod("values", new Class[0]);
            return true;
        }
        catch (NoSuchMethodException e) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.createGuiConfig();
        this.reloadConfigs();
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            this.papiEnabled = true;
        }
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        if (this.getCommand("stats") != null) {
            this.getCommand("stats").setExecutor((CommandExecutor)this);
        }
    }

    private void createGuiConfig() {
        File guiFile = new File(this.getDataFolder(), "gui.yml");
        if (!guiFile.exists()) {
            this.saveResource("gui.yml", false);
        }
    }

    private void reloadConfigs() {
        this.reloadConfig();
        this.guiConfig = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "gui.yml"));
        this.knownPlayersCache = null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            String message = this.getConfig().getString("messages.only-player", "&cOnly players can use this command.");
            sender.sendMessage(ColorUtils.color(message));
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            this.openStatsGUI(player, player.getName());
        } else if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("stats.reload")) {
                String message = this.getConfig().getString("messages.no-permission", "&cYou don't have permission to do this.");
                player.sendMessage(ColorUtils.color(message));
                this.playSound(player, "sounds.no-permission");
                return true;
            }
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded gui.yml!\u001b[0m");
            this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            this.reloadConfigs();
            String message = this.getConfig().getString("messages.reload", "&aDonutStats reloaded successfully.");
            player.sendMessage(ColorUtils.color(message));
            this.playSound(player, "sounds.plugin-reloaded");
        } else if (args.length == 1) {
            String targetName = args[0];
            if (!this.isValidPlayerName(targetName)) {
                String message = this.getConfig().getString("messages.player-not-found", "&cPlayer %player% not found.");
                message = message.replace("%player%", targetName);
                player.sendMessage(ColorUtils.color(message));
                this.playSound(player, "sounds.no-permission");
                return true;
            }
            this.openStatsGUI(player, targetName);
        }
        return true;
    }

    private boolean isValidPlayerName(String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return false;
        }
        if (Bukkit.getPlayerExact((String)playerName) != null) {
            return true;
        }
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)playerName);
        return offlinePlayer.hasPlayedBefore();
    }

    public void openStatsGUI(Player player, String targetName) {
        int rows = this.guiConfig.getInt("gui.rows", 4);
        String title = targetName.equalsIgnoreCase(player.getName()) ? this.guiConfig.getString("gui.title", "&8\u1d0d\u028f s\u1d1b\u1d00\u1d1bs") : this.guiConfig.getString("gui.title-other", "%player_name% &8s\u1d1b\u1d00\u1d1bs").replace("%player_name%", targetName);
        String coloredTitle = ColorUtils.color(title);
        StatsGUIHolder holder = new StatsGUIHolder(targetName, player.getUniqueId());
        Inventory gui = Bukkit.createInventory((InventoryHolder)holder, (int)(rows * 9), (String)coloredTitle);
        this.openInventories.put(player.getUniqueId(), targetName);
        OfflinePlayer offlineTarget = null;
        Player onlineTarget = Bukkit.getPlayer((String)targetName);
        if (onlineTarget != null) {
            offlineTarget = onlineTarget;
        } else {
            OfflinePlayer offPlayer = Bukkit.getOfflinePlayer((String)targetName);
            if (offPlayer.hasPlayedBefore() || offPlayer.isOnline()) {
                offlineTarget = offPlayer;
            }
        }
        if (this.guiConfig.contains("items")) {
            for (String key : this.guiConfig.getConfigurationSection("items").getKeys(false)) {
                String path = "items." + key;
                String materialName = this.guiConfig.getString(path + ".material", "BARRIER").toUpperCase();
                Material material = Material.getMaterial((String)materialName);
                if (material == null) {
                    material = Material.BARRIER;
                }
                String name = this.guiConfig.getString(path + ".name", "&cUnknown");
                String coloredName = ColorUtils.color(name);
                List<String> lore = this.guiConfig.getStringList(path + ".lore");
                ArrayList<String> processedLore = new ArrayList<String>();
                for (String line : lore) {
                    String processed = line.replace("%player_name%", targetName);
                    if (this.papiEnabled && offlineTarget != null) {
                        processed = PlaceholderFix.setPlaceholders((OfflinePlayer)offlineTarget, processed);
                    }
                    processedLore.add(ColorUtils.color(processed));
                }
                ItemStack item = new ItemStack(material);
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(coloredName);
                meta.setLore(processedLore);
                item.setItemMeta(meta);
                int slot = this.guiConfig.getInt(path + ".slot", -1);
                if (slot < 0 || slot >= rows * 9) continue;
                gui.setItem(slot, item);
            }
        }
        player.openInventory(gui);
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        if (event.getInventory().getHolder() instanceof StatsGUIHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)event.getView().getTopInventory()) && event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR) {
                this.playSound(player, "sounds.click-sound");
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        HumanEntity humanEntity = event.getPlayer();
        if (humanEntity instanceof Player) {
            Player player = (Player)humanEntity;
            this.openInventories.remove(player.getUniqueId());
        }
    }

    private void playSound(Player player, String soundPath) {
        String soundName = this.getConfig().getString(soundPath);
        if (soundName == null || soundName.isEmpty()) {
            return;
        }
        Sound sound = this.getSoundByKey(soundName);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
    }

    @Override
    public void onDisable() {
        this.openInventories.clear();
    }

    private static /* synthetic */ boolean lambda$loadKnownPlayersCache$0(File dir, String name) {
        return name.endsWith(".dat");
    }

    public static class StatsGUIHolder
    implements InventoryHolder {
        private final String targetName;
        private final UUID playerUUID;

        public StatsGUIHolder(String targetName, UUID playerUUID) {
            this.targetName = targetName;
            this.playerUUID = playerUUID;
        }

        public String getTargetName() {
            return this.targetName;
        }

        public UUID getPlayerUUID() {
            return this.playerUUID;
        }

        public Inventory getInventory() {
            return null;
        }
    }
}

