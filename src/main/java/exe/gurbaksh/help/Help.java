package exe.gurbaksh.help;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.Entity;
import exe.gurbaksh.core.Sched;

public class Help
extends FeatureModule
implements CommandExecutor,
TabCompleter,
Listener {
    private static Help instance;
    private FileConfiguration config;
    private final Map<Integer, GUIItem> guiItems = new HashMap<Integer, GUIItem>();
    private final Map<String, String> messages = new HashMap<String, String>();
    private final Map<String, String> sounds = new HashMap<String, String>();
    private String title;
    private int rows;
    private boolean folia;

    @Override
    public void onEnable() {
        instance = this;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.folia = true;
        }
        catch (ClassNotFoundException e) {
            this.folia = false;
        }
        this.saveDefaultConfig();
        this.loadConfig();
        this.registerCommands();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    private void registerCommands() {
        try {
            PluginCommand mainCommand;
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap)commandMapField.get(Bukkit.getServer());
            try {
                Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
                knownCommandsField.setAccessible(true);
                Map knownCommands = (Map)knownCommandsField.get(commandMap);
                knownCommands.remove("help");
                knownCommands.remove("core:help");
                List<String> aliases = this.getConfig().getStringList("command-aliases");
                for (String alias : aliases) {
                    knownCommands.remove(alias);
                    knownCommands.remove("core:" + alias);
                }
            }
            catch (Exception knownCommandsField) { CoreLog.warn("Help", knownCommandsField); }
            if ((mainCommand = this.getCommand("help")) != null) {
                mainCommand.setExecutor((CommandExecutor)this);
                mainCommand.setTabCompleter((TabCompleter)this);
                mainCommand.setPermission("help.use");
                mainCommand.setUsage("/help");
                mainCommand.setLabel("help");
                mainCommand.setAliases(new ArrayList());
                commandMap.register("core", (Command)mainCommand);
            }
            List<String> aliases = this.getConfig().getStringList("command-aliases");
            for (String alias : aliases) {
                if (alias.equals("help")) continue;
                PluginCommand aliasCommand = this.getCommand(alias);
                if (aliasCommand == null) {
                    aliasCommand = this.createCommand(alias);
                }
                if (aliasCommand == null) continue;
                aliasCommand.setExecutor((CommandExecutor)this);
                aliasCommand.setTabCompleter((TabCompleter)this);
                aliasCommand.setPermission("help.use");
                aliasCommand.setUsage("/" + alias);
                aliasCommand.setLabel(alias);
                aliasCommand.setAliases(new ArrayList());
                commandMap.register("core", (Command)aliasCommand);
            }
        }
        catch (Exception e) {
            CoreLog.error("Help", e);
        }
    }

    private PluginCommand createCommand(String name) {
        try {
            Constructor constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            PluginCommand command = (PluginCommand)constructor.newInstance(name, this);
            return command;
        }
        catch (Exception e) {
            CoreLog.error("Help", e);
            return null;
        }
    }

    @Override
    public void onDisable() {
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();
        this.loadConfig();
    }

    private void loadConfig() {
        this.config = this.getConfig();
        this.title = ColorUtils.color(this.config.getString("title", "&8Server Info"));
        this.rows = this.config.getInt("rows", 3);
        this.guiItems.clear();
        ConfigurationSection itemsSection = this.config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (Object key : itemsSection.getKeys(false)) {
                try {
                    int slot = itemsSection.getInt((String)key + ".slot");
                    GUIItem item = new GUIItem(slot, itemsSection.getString((String)key + ".item"), itemsSection.getString((String)key + ".cmd"), ColorUtils.color(itemsSection.getString((String)key + ".name")), itemsSection.getStringList((String)key + ".lore").stream().map(ColorUtils::color).toList());
                    this.guiItems.put(slot, item);
                }
                catch (Exception slot) { CoreLog.warn("Help", slot); }
            }
        }
        this.messages.clear();
        ConfigurationSection messagesSection = this.config.getConfigurationSection("messages");
        if (messagesSection != null) {
            for (String key : messagesSection.getKeys(false)) {
                this.messages.put(key, ColorUtils.color(messagesSection.getString(key)));
            }
        }
        this.sounds.clear();
        ConfigurationSection soundsSection = this.config.getConfigurationSection("sounds");
        if (soundsSection != null) {
            for (String key : soundsSection.getKeys(false)) {
                String soundName = soundsSection.getString(key + ".sound");
                if (soundName == null) continue;
                this.sounds.put(key, soundName);
            }
        }
    }

    private void playSound(CommandSender sender, String soundKey) {
        if (!(sender instanceof Player)) {
            return;
        }
        Player player = (Player)sender;
        String soundName = this.sounds.get(soundKey);
        if (soundName != null) {
            try {
                player.playSound(player.getLocation(), soundName, 1.0f, 1.0f);
            }
            catch (Exception exception) { CoreLog.warn("Help", exception); }
        }
    }

    private Material getMaterial(String materialName) {
        if (materialName == null) {
            return Material.STONE;
        }
        try {
            Material material;
            NamespacedKey key = NamespacedKey.fromString((String)materialName.toLowerCase());
            if (key == null) {
                key = NamespacedKey.minecraft((String)materialName.toLowerCase());
            }
            if ((material = (Material)Registry.MATERIAL.get(key)) != null) {
                return material;
            }
        }
        catch (Exception key) { CoreLog.warn("Help", key); }
        try {
            NamespacedKey key;
            Material material;
            String formattedName = materialName.toLowerCase();
            if (!formattedName.contains(":") && (material = (Material)Registry.MATERIAL.get(key = NamespacedKey.minecraft((String)formattedName))) != null) {
                return material;
            }
        }
        catch (Exception exception) { CoreLog.warn("Help", exception); }
        return Material.STONE;
    }

    private ItemStack createItem(String materialName, String displayName, List<String> lore) {
        Material material = this.getMaterial(materialName);
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void openHelpGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, (int)(this.rows * 9), (String)this.title);
        for (GUIItem item : this.guiItems.values()) {
            if (item.slot() < 0 || item.slot() >= this.rows * 9) continue;
            ItemStack stack = this.createItem(item.material(), item.name(), item.lore());
            inv.setItem(item.slot(), stack);
        }
        if (this.folia) {
            player.getScheduler().run((Plugin)instance, scheduledTask -> player.openInventory(inv), null);
        } else {
            player.openInventory(inv);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (sender.hasPermission("help.reload")) {
                    String BRIGHT_CYAN = "\u001b[96m";
                    String BRIGHT_RED = "\u001b[91m";
                    String RESET = "\u001b[0m";
                    this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                    this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                    this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                    this.reloadConfig();
                    sender.sendMessage(this.messages.getOrDefault("reload", "&aConfig reloaded!"));
                    this.playSound(sender, "reload");
                } else {
                    sender.sendMessage(this.messages.getOrDefault("no-perm", "&cYou do not have permission to do that!"));
                }
                return true;
            }
            sender.sendMessage(this.messages.getOrDefault("only-player", "&cOnly players can use this"));
            return true;
        }
        Player player = (Player)sender;
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (player.hasPermission("help.reload")) {
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                this.reloadConfig();
                player.sendMessage(this.messages.getOrDefault("reload", "&aConfig reloaded!"));
                this.playSound((CommandSender)player, "reload");
            } else {
                player.sendMessage(this.messages.getOrDefault("no-perm", "&cYou do not have permission to do that!"));
                this.playSound((CommandSender)player, "no-perm");
            }
            return true;
        }
        this.openHelpGUI(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && sender.hasPermission("help.reload")) {
            completions.add("reload");
        }
        return completions;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(this.title)) {
            return;
        }
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        event.setCancelled(true);
        int slot = event.getSlot();
        GUIItem item = this.guiItems.get(slot);
        if (item != null && item.command() != null && !item.command().isEmpty()) {
            if (this.folia) {
                player.getScheduler().run((Plugin)instance, scheduledTask -> {}, null);
            }
            if (this.folia) {
                player.getScheduler().run((Plugin)instance, scheduledTask -> player.performCommand(item.command()), null);
            } else {
                Sched.entityLater((Plugin)this, (Entity)player, () -> player.performCommand(item.command()), 1L);
            }
        }
    }

    public static Help getInstance() {
        return instance;
    }

    public boolean isFolia() {
        return this.folia;
    }


    private record GUIItem(int slot, String material, String command, String name, List<String> lore) {
    }
}

