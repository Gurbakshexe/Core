package exe.gurbaksh.settings;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.Sched;

import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class Settings
extends FeatureModule
implements Listener,
TabCompleter {
    private FileConfiguration config;
    private FileConfiguration langConfig;
    private final Map<UUID, Long> cooldowns = new HashMap<UUID, Long>();
    private final Map<UUID, Map<String, Boolean>> playerSettings = new HashMap<UUID, Map<String, Boolean>>();
    private final Map<String, Sound> soundCache = new HashMap<String, Sound>();
    private final Map<String, String> commandToSettingMap = new HashMap<String, String>();
    private boolean isFolia = false;

    @Override
    public void onEnable() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.saveDefaultConfig();
        this.config = this.getConfig();
        this.loadLang();
        this.initializeSoundCache();
        this.initializeCommandMonitoring();
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.getCommand("settings").setTabCompleter((TabCompleter)this);
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.loadPlayerSettingsAsync(player.getUniqueId());
        }
    }

    private void loadPlayerSettingsAsync(UUID uuid) {
        if (this.isFolia) {
            this.getServer().getAsyncScheduler().runNow((Plugin)this, scheduledTask -> {
                Map<String, Boolean> settings = this.getPlayerSettingsFromFile(uuid);
                ConfigurationSection section = this.config.getConfigurationSection("settings-gui.items");
                if (section != null) {
                    for (String key : section.getKeys(false)) {
                        boolean defaultValue = this.config.getBoolean("settings-gui.items." + key + ".default", true);
                        boolean value = settings.getOrDefault(key, defaultValue);
                        settings.put(key, value);
                    }
                }
                Map<String, Boolean> finalSettings = settings;
                this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask2 -> this.playerSettings.put(uuid, finalSettings));
            });
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, () -> {
                Map<String, Boolean> settings = this.getPlayerSettingsFromFile(uuid);
                ConfigurationSection section = this.config.getConfigurationSection("settings-gui.items");
                if (section != null) {
                    for (String key : section.getKeys(false)) {
                        boolean defaultValue = this.config.getBoolean("settings-gui.items." + key + ".default", true);
                        boolean value = settings.getOrDefault(key, defaultValue);
                        settings.put(key, value);
                    }
                }
                Map<String, Boolean> finalSettings = settings;
                Sched.global((Plugin)this, () -> this.playerSettings.put(uuid, finalSettings));
            });
        }
    }

    private void initializeCommandMonitoring() {
        this.commandToSettingMap.clear();
        ConfigurationSection section = this.config.getConfigurationSection("settings-gui.items");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                String path = "settings-gui.items." + key;
                String command = this.config.getString(path + ".command");
                if (command == null || command.isEmpty()) continue;
                String baseCommand = command.replace("%status%", "").trim();
                this.commandToSettingMap.put(baseCommand.toLowerCase(), key);
            }
        }
    }

    public void reloadCommandMonitoring() {
        this.initializeCommandMonitoring();
    }

    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent e) {
        String commandWithoutSlash;
        String[] parts;
        String baseCommand;
        if (!this.config.getBoolean("settings-gui.command-monitoring.enabled", true)) {
            return;
        }
        String message = e.getMessage().toLowerCase();
        Player player = e.getPlayer();
        UUID uuid = player.getUniqueId();
        if (message.startsWith("/") && this.commandToSettingMap.containsKey(baseCommand = (parts = (commandWithoutSlash = message.substring(1)).split(" "))[0])) {
            String settingKey = this.commandToSettingMap.get(baseCommand);
            if (this.isFolia) {
                player.getScheduler().runDelayed((Plugin)this, scheduledTask -> {
                    try {
                        boolean newStatus = this.determineNewStatus(commandWithoutSlash, settingKey, player);
                        this.savePlayerSetting(uuid, settingKey, newStatus);
                        if (this.config.getBoolean("settings-gui.command-monitoring.notify-player", false)) {
                            String string = newStatus ? ColorUtils.color(this.config.getString("settings-gui.status.on", "&#00FF00&lON")) : ColorUtils.color(this.config.getString("settings-gui.status.off", "&x&F&9&1&8&1&8&lOFF"));
                        }
                    }
                    catch (Exception exception) { CoreLog.warn("Settings", exception); }
                }, null, 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this, () -> {
                    try {
                        boolean newStatus = this.determineNewStatus(commandWithoutSlash, settingKey, player);
                        this.savePlayerSetting(uuid, settingKey, newStatus);
                        if (this.config.getBoolean("settings-gui.command-monitoring.notify-player", false)) {
                            String string = newStatus ? ColorUtils.color(this.config.getString("settings-gui.status.on", "&#00FF00&lON")) : ColorUtils.color(this.config.getString("settings-gui.status.off", "&x&F&9&1&8&1&8&lOFF"));
                        }
                    }
                    catch (Exception exception) { CoreLog.warn("Settings", exception); }
                }, 2L);
            }
        }
    }

    private boolean determineNewStatus(String fullCommand, String settingKey, Player player) {
        if (fullCommand.contains(" on") || fullCommand.contains(" enable") || fullCommand.contains(" ON")) {
            return true;
        }
        if (fullCommand.contains(" off") || fullCommand.contains(" disable") || fullCommand.contains(" OFF")) {
            return false;
        }
        boolean currentStatus = this.getSettingValue(player.getUniqueId(), settingKey);
        return !currentStatus;
    }

    @Override
    public void onDisable() {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().cancelTasks((Plugin)this);
            this.getServer().getAsyncScheduler().cancelTasks((Plugin)this);
        } else {
            Bukkit.getScheduler().cancelTasks((Plugin)this);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && sender.hasPermission("settings.reload")) {
            completions.add("reload");
        }
        return completions;
    }

    private void loadLang() {
        File langFile = new File(this.getDataFolder(), "lang.yml");
        if (!langFile.exists()) {
            this.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)langFile);
    }

    private String getLang(String path, String defaultValue) {
        if (this.langConfig.contains(path)) {
            return ColorUtils.color(this.langConfig.getString(path));
        }
        return ColorUtils.color(defaultValue);
    }

    private void reloadLang() {
        File langFile = new File(this.getDataFolder(), "lang.yml");
        this.langConfig = YamlConfiguration.loadConfiguration((File)langFile);
    }

    private void initializeSoundCache() {
        this.soundCache.clear();
        this.addSoundToCache("ui_button_click", Sound.UI_BUTTON_CLICK);
        this.addSoundToCache("block_note_block_chime", Sound.BLOCK_NOTE_BLOCK_CHIME);
        this.addSoundToCache("entity_experience_orb_pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        this.addSoundToCache("block_note_block_pling", Sound.BLOCK_NOTE_BLOCK_PLING);
        this.addSoundToCache("block_chest_open", Sound.BLOCK_CHEST_OPEN);
        this.addSoundToCache("block_chest_close", Sound.BLOCK_CHEST_CLOSE);
        this.addSoundToCache("entity_player_levelup", Sound.ENTITY_PLAYER_LEVELUP);
        this.addSoundToCache("item_armor_equip_leather", Sound.ITEM_ARMOR_EQUIP_LEATHER);
        this.addSoundToCache("entity_villager_no", Sound.ENTITY_VILLAGER_NO);
        this.addSoundToCache("entity_villager_yes", Sound.ENTITY_VILLAGER_YES);
        this.addSoundToCache("block_note_block_bell", Sound.BLOCK_NOTE_BLOCK_BELL);
        this.addSoundToCache("block_note_block_xylophone", Sound.BLOCK_NOTE_BLOCK_XYLOPHONE);
        this.addSoundToCache("entity_item_pickup", Sound.ENTITY_ITEM_PICKUP);
        this.addSoundToCache("ui.button.click", Sound.UI_BUTTON_CLICK);
        this.addSoundToCache("block.note_block.chime", Sound.BLOCK_NOTE_BLOCK_CHIME);
        this.addSoundToCache("entity.experience_orb.pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        this.addSoundToCache("entity.villager.no", Sound.ENTITY_VILLAGER_NO);
        this.addSoundToCache("entity.villager.yes", Sound.ENTITY_VILLAGER_YES);
    }

    private void addSoundToCache(String key, Sound sound) {
        this.soundCache.put(key.toLowerCase(), sound);
        this.soundCache.put(key.toLowerCase().replace("_", "."), sound);
        this.soundCache.put(key.toLowerCase().replace("_", " "), sound);
    }

    private void loadPlayerSettings(UUID uuid) {
        if (this.isFolia) {
            this.loadPlayerSettingsAsync(uuid);
        } else {
            Map<String, Boolean> settings = this.getPlayerSettingsFromFile(uuid);
            ConfigurationSection section = this.config.getConfigurationSection("settings-gui.items");
            if (section != null) {
                for (String key : section.getKeys(false)) {
                    boolean defaultValue = this.config.getBoolean("settings-gui.items." + key + ".default", true);
                    boolean value = settings.getOrDefault(key, defaultValue);
                    settings.put(key, value);
                }
            }
            this.playerSettings.put(uuid, settings);
        }
    }

    private void savePlayerSetting(UUID uuid, String key, boolean value) {
        if (!this.playerSettings.containsKey(uuid)) {
            this.playerSettings.put(uuid, new HashMap());
        }
        this.playerSettings.get(uuid).put(key, value);
        if (this.isFolia) {
            this.getServer().getAsyncScheduler().runNow((Plugin)this, scheduledTask -> this.savePlayerSettingToFile(uuid, key, value));
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, () -> this.savePlayerSettingToFile(uuid, key, value));
        }
    }

    private boolean getSettingValue(UUID uuid, String key) {
        Map settings = this.playerSettings.getOrDefault(uuid, new HashMap());
        return (boolean)settings.getOrDefault(key, this.config.getBoolean("settings-gui.items." + key + ".default", true));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        this.loadPlayerSettings(e.getPlayer().getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("settings.reload")) {
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    sender.sendMessage(this.getLang("no-permission", "&#FF0000You don't have permission for this!"));
                    String soundName = this.config.getString("sound.no-permission", "ENTITY_VILLAGER_NO");
                    Sound sound = this.getSoundFromCache(soundName);
                    if (sound != null) {
                        player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                    }
                }
                return true;
            }
            this.reloadConfig();
            this.config = this.getConfig();
            this.reloadLang();
            this.reloadCommandMonitoring();
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.loadPlayerSettings(player.getUniqueId());
            }
            if (sender instanceof Player) {
                Player player = (Player)sender;
                String soundName = this.config.getString("sound.settings-reload", "ENTITY_PLAYER_LEVELUP");
                Sound sound = this.getSoundFromCache(soundName);
                if (sound != null) {
                    player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                }
            }
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(this.getLang("plugin-reload", "&#00FF00Plugin reloaded successfully!"));
            return true;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.getLang("only-players", "&#FF0000Only players can use this!"));
            return true;
        }
        Player player = (Player)sender;
        this.openSettings(player);
        return true;
    }

    private void openSettings(Player player) {
        ConfigurationSection section;
        UUID uuid = player.getUniqueId();
        Map settings = this.playerSettings.getOrDefault(uuid, new HashMap());
        Inventory inv = Bukkit.createInventory(null, (int)this.config.getInt("settings-gui.gui-slots", 54), (String)ColorUtils.color(this.config.getString("settings-gui.title", "&8\u0455\u1d07\u1d1b\u1d1b\u026a\u0274\u0262\u0455")));
        if (this.config.getBoolean("settings-gui.fill.enabled", true)) {
            this.fillInventory(inv);
        }
        if ((section = this.config.getConfigurationSection("settings-gui.items")) != null) {
            for (String key : section.getKeys(false)) {
                int slot;
                ItemStack item;
                ItemMeta meta;
                boolean status = (boolean)settings.getOrDefault(key, true);
                String path = "settings-gui.items." + key;
                Material mat = Material.matchMaterial((String)this.config.getString(path + ".material", "STONE"));
                if (mat == null) {
                    mat = Material.STONE;
                }
                if ((meta = (item = new ItemStack(mat)).getItemMeta()) != null) {
                    meta.setDisplayName(ColorUtils.color(this.config.getString(path + ".display-name", "\u0455\u1d07\u1d1b\u1d1b\u026a\u0274\u0262\u0455")));
                    ArrayList<String> loreLines = new ArrayList<String>();
                    Object loreObj = this.config.get(path + ".lore");
                    if (loreObj instanceof List) {
                        List loreList = (List)loreObj;
                        for (Object lineObj : loreList) {
                            if (lineObj == null) continue;
                            String line = lineObj.toString();
                            String statusText = status ? ColorUtils.color(this.config.getString("settings-gui.status.on", "&#00FF00&lON")) : ColorUtils.color(this.config.getString("settings-gui.status.off", "&x&F&9&1&8&1&8&lOFF"));
                            line = line.replace("%status%", statusText);
                            loreLines.add(ColorUtils.color(line));
                        }
                    } else if (loreObj instanceof String) {
                        String[] lines;
                        String loreText = (String)loreObj;
                        String statusText = status ? ColorUtils.color(this.config.getString("settings-gui.status.on", "&#00FF00&lON")) : ColorUtils.color(this.config.getString("settings-gui.status.off", "&x&F&9&1&8&1&8&lOFF"));
                        for (String line : lines = loreText.split("\n")) {
                            line = line.replace("%status%", statusText);
                            loreLines.add(ColorUtils.color(line));
                        }
                    } else {
                        String statusText = status ? ColorUtils.color(this.config.getString("settings-gui.status.on", "&#00FF00&lON")) : ColorUtils.color(this.config.getString("settings-gui.status.off", "&x&F&9&1&8&1&8&lOFF"));
                        loreLines.add("Status: " + statusText);
                    }
                    meta.setLore(loreLines);
                    item.setItemMeta(meta);
                }
                if ((slot = this.config.getInt(path + ".slot", -1)) < 0 || slot >= inv.getSize()) continue;
                inv.setItem(slot, item);
            }
        }
        player.openInventory(inv);
    }

    private void fillInventory(Inventory inv) {
        ItemStack fillItem;
        ItemMeta meta;
        String fillMaterialName = this.config.getString("settings-gui.fill.material", "BLACK_STAINED_GLASS_PANE");
        Material fillMaterial = Material.matchMaterial((String)fillMaterialName);
        if (fillMaterial == null) {
            fillMaterial = Material.BLACK_STAINED_GLASS_PANE;
        }
        if ((meta = (fillItem = new ItemStack(fillMaterial)).getItemMeta()) != null) {
            meta.setDisplayName(ColorUtils.color(this.config.getString("settings-gui.fill.display-name", " ")));
            fillItem.setItemMeta(meta);
        }
        String slotsConfig = this.config.getString("settings-gui.fill.slots", "0-8,45-53");
        Set<Integer> slotsToFill = this.parseSlots(slotsConfig, inv.getSize());
        for (int slot : slotsToFill) {
            if (slot < 0 || slot >= inv.getSize()) continue;
            inv.setItem(slot, fillItem);
        }
    }

    private Set<Integer> parseSlots(String slotsConfig, int inventorySize) {
        HashSet<Integer> slots = new HashSet<Integer>();
        if (slotsConfig == null || slotsConfig.isEmpty()) {
            return slots;
        }
        for (String part : slotsConfig.split(",")) {
            if ((part = part.trim()).contains("-")) {
                String[] range = part.split("-");
                if (range.length != 2) continue;
                try {
                    int start = Integer.parseInt(range[0].trim());
                    int end = Integer.parseInt(range[1].trim());
                    for (int i = Math.max(0, start); i <= Math.min(end, inventorySize - 1); ++i) {
                        slots.add(i);
                    }
                    continue;
                }
                catch (NumberFormatException numberFormatException) {
                    continue;
                }
            }
            try {
                int slot = Integer.parseInt(part.trim());
                if (slot < 0 || slot >= inventorySize) continue;
                slots.add(slot);
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("Settings", numberFormatException); }
        }
        return slots;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        ConfigurationSection section;
        if (!(e.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)e.getWhoClicked();
        UUID uuid = player.getUniqueId();
        String guiTitle = ColorUtils.color(this.config.getString("settings-gui.title", "&8\u0455\u1d07\u1d1b\u1d1b\u026a\u0274\u0262\u0455"));
        if (!guiTitle.equals(e.getView().getTitle())) {
            return;
        }
        e.setCancelled(true);
        if (e.getCurrentItem() == null || e.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        if (this.config.getBoolean("settings-gui.cooldown.enabled", true)) {
            long now = System.currentTimeMillis();
            if (this.cooldowns.containsKey(uuid)) {
                long cooldownTime = (long)this.config.getInt("settings-gui.cooldown.duration", 3) * 1000L;
                long elapsed = now - this.cooldowns.get(uuid);
                if (elapsed < cooldownTime) {
                    long timeLeft = (cooldownTime - elapsed) / 1000L;
                    player.sendMessage(this.getLang("cooldown-message", "&#FF0000Please wait %time% seconds before changing settings again!").replace("%time%", String.valueOf(timeLeft)));
                    String soundName = this.config.getString("sound.you-must-wait", "ENTITY_VILLAGER_NO");
                    Sound sound = this.getSoundFromCache(soundName);
                    if (sound != null) {
                        player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                    }
                    return;
                }
            }
            this.cooldowns.put(uuid, now);
        }
        if ((section = this.config.getConfigurationSection("settings-gui.items")) != null) {
            for (String key : section.getKeys(false)) {
                String soundName;
                Sound sound;
                String path = "settings-gui.items." + key;
                int slot = this.config.getInt(path + ".slot", -1);
                if (e.getSlot() != slot) continue;
                boolean current = (boolean)((Map)this.playerSettings.getOrDefault(uuid, new HashMap())).getOrDefault(key, true);
                boolean newValue = !current;
                this.savePlayerSetting(uuid, key, newValue);
                String command = this.config.getString(path + ".command");
                if (command != null && !command.isEmpty()) {
                    Bukkit.dispatchCommand((CommandSender)player, (String)command.replace("%status%", newValue ? "on" : "off"));
                }
                if ((sound = this.getSoundFromCache(soundName = this.config.getString("sound.menu-click", "UI_BUTTON_CLICK"))) != null) {
                    player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                }
                if (this.isFolia) {
                    player.getScheduler().runDelayed((Plugin)this, scheduledTask -> this.openSettings(player), null, 1L);
                    break;
                }
                Bukkit.getScheduler().runTaskLater((Plugin)this, () -> this.openSettings(player), 1L);
                break;
            }
        }
        String fillSlotsConfig = this.config.getString("settings-gui.fill.slots", "0-8,45-53");
        if (this.config.getBoolean("settings-gui.fill.enabled", true)) {
            Set<Integer> fillSlots = this.parseSlots(fillSlotsConfig, e.getInventory().getSize());
            String fillSoundName = this.config.getString("settings-gui.fill.sound", "UI_BUTTON_CLICK");
            Sound fillSound = this.getSoundFromCache(fillSoundName);
            if (fillSlots.contains(e.getSlot()) && fillSound != null) {
                player.playSound(player.getLocation(), fillSound, 1.0f, 1.0f);
            }
        }
    }

    private Sound getSoundFromCache(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String normalized = name.toLowerCase().replace(".", "_").replace(" ", "_").trim();
        if (this.soundCache.containsKey(normalized)) {
            return this.soundCache.get(normalized);
        }
        String alternative1 = normalized.replace("_", ".");
        if (this.soundCache.containsKey(alternative1)) {
            return this.soundCache.get(alternative1);
        }
        String alternative2 = normalized.replace("_", " ");
        if (this.soundCache.containsKey(alternative2)) {
            return this.soundCache.get(alternative2);
        }
        HashMap<String, Sound> commonSounds = new HashMap<String, Sound>();
        commonSounds.put("ui_button_click", Sound.UI_BUTTON_CLICK);
        commonSounds.put("entity_villager_no", Sound.ENTITY_VILLAGER_NO);
        commonSounds.put("entity_player_levelup", Sound.ENTITY_PLAYER_LEVELUP);
        commonSounds.put("entity_experience_orb_pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        commonSounds.put("block_note_block_pling", Sound.BLOCK_NOTE_BLOCK_PLING);
        for (Map.Entry entry : commonSounds.entrySet()) {
            if (!normalized.contains((CharSequence)entry.getKey()) && !((String)entry.getKey()).contains(normalized)) continue;
            this.soundCache.put(normalized, (Sound)entry.getValue());
            return (Sound)entry.getValue();
        }
        return null;
    }

    private File getPlayerDataFolder() {
        File folder = new File(this.getDataFolder(), "Data/playerdata");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        return folder;
    }

    private File getPlayerFile(UUID uuid) {
        Player player = Bukkit.getPlayer((UUID)uuid);
        String fileName = player != null && player.isOnline() ? player.getName() + ".yml" : String.valueOf(uuid) + ".yml";
        return new File(this.getPlayerDataFolder(), fileName);
    }

    private Map<String, Boolean> getPlayerSettingsFromFile(UUID uuid) {
        HashMap<String, Boolean> settings = new HashMap<String, Boolean>();
        File playerFile = this.getPlayerFile(uuid);
        if (playerFile.exists()) {
            try {
                ConfigurationSection settingsSection;
                YamlConfiguration playerConfig = YamlConfiguration.loadConfiguration((File)playerFile);
                if (playerConfig.contains("name") && playerConfig.contains("uuid") && (settingsSection = playerConfig.getConfigurationSection("settings")) != null) {
                    for (String key : settingsSection.getKeys(false)) {
                        settings.put(key, settingsSection.getBoolean(key));
                    }
                }
            }
            catch (Exception exception) { CoreLog.warn("Settings", exception); }
        }
        return settings;
    }

    private void savePlayerSettingToFile(UUID uuid, String key, boolean value) {
        File playerFile = this.getPlayerFile(uuid);
        YamlConfiguration playerConfig = new YamlConfiguration();
        try {
            Player player = Bukkit.getPlayer((UUID)uuid);
            if (player != null) {
                playerConfig.set("name", (Object)player.getName());
                playerConfig.set("uuid", (Object)uuid.toString());
            }
            Map<String, Boolean> existingSettings = this.getPlayerSettingsFromFile(uuid);
            existingSettings.put(key, value);
            for (Map.Entry<String, Boolean> entry : existingSettings.entrySet()) {
                playerConfig.set("settings." + entry.getKey(), (Object)entry.getValue());
            }
            playerConfig.save(playerFile);
        }
        catch (Exception exception) { CoreLog.warn("Settings", exception); }
    }
}

