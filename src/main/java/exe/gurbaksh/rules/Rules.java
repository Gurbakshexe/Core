package exe.gurbaksh.rules;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class Rules
extends FeatureModule
implements CommandExecutor,
TabCompleter,
Listener {
    private static Rules instance;
    private Map<Player, Inventory> ruleInventories = new HashMap<Player, Inventory>();
    private Map<Player, Inventory> confirmInventories = new HashMap<Player, Inventory>();
    private Connection connection;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.saveConfirmRulesConfig();
        this.initDatabase();
        this.getCommand("rules").setExecutor((CommandExecutor)this);
        this.getCommand("rules").setTabCompleter((TabCompleter)this);
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException e) {
            CoreLog.error("Rules", e);
        }
    }

    private void saveConfirmRulesConfig() {
        File confirmFile = new File(this.getDataFolder(), "confirm-rules.yml");
        if (!confirmFile.exists()) {
            this.saveResource("confirm-rules.yml", false);
        }
    }

    private void initDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + String.valueOf(this.getDataFolder()) + "/Data/data.db");
            String sql = "CREATE TABLE IF NOT EXISTS rule_confirmations (uuid VARCHAR(36) PRIMARY KEY,player_name VARCHAR(16),confirmed BOOLEAN DEFAULT 0,confirmed_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
            Statement stmt = this.connection.createStatement();
            stmt.execute(sql);
            stmt.close();
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("Rules", e);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private boolean hasConfirmedRules(Player player) {
        String sql = "SELECT confirmed FROM rule_confirmations WHERE uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, player.getUniqueId().toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return false;
            boolean bl = rs.getBoolean("confirmed");
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("Rules", e);
        }
        return false;
    }

    private void setConfirmedRules(Player player) {
        String sql = "INSERT INTO rule_confirmations (uuid, player_name, confirmed) VALUES (?, ?, 1) ON CONFLICT(uuid) DO UPDATE SET confirmed = 1, player_name = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, player.getUniqueId().toString());
            pstmt.setString(2, player.getName());
            pstmt.setString(3, player.getName());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("Rules", e);
        }
    }

    public static Rules getInstance() {
        return instance;
    }

    private void playSound(Player player, String soundName) {
        if (soundName == null || soundName.isEmpty()) {
            return;
        }
        try {
            Sound sound;
            NamespacedKey key = NamespacedKey.fromString((String)soundName.toLowerCase().replace("_", ":"));
            if (key == null) {
                key = NamespacedKey.fromString((String)("minecraft:" + soundName.toLowerCase()));
            }
            if (key != null && (sound = (Sound)Registry.SOUNDS.get(key)) != null) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                return;
            }
        }
        catch (Exception exception) { CoreLog.warn("Rules", exception); }
    }

    private String getKickMessage() {
        YamlConfiguration confirmConfig = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "confirm-rules.yml"));
        List<String> kickLines = confirmConfig.getStringList("kick-screen");
        if (kickLines.isEmpty()) {
            // empty if block
        }
        StringBuilder message = new StringBuilder();
        for (String line : kickLines) {
            if (message.length() > 0) {
                message.append("\n");
            }
            message.append(ColorUtils.color(line));
        }
        return message.toString();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("rules.reload")) {
                String noPermMsg = this.getConfig().getString("messages.no-permission", "&cYou do not have permission to use this command.");
                sender.sendMessage(ColorUtils.color(noPermMsg));
                if (sender instanceof Player) {
                    this.playSound((Player)sender, this.getConfig().getString("sounds.no-permission", "entity.villager.no"));
                }
                return true;
            }
            this.reloadConfig();
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.getLogger().info("\u001b[91m\u2560 Reloaded confirm-rules.yml!\u001b[0m");
            this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            String reloadMsg = this.getConfig().getString("messages.reload", "&aConfig reloaded!");
            sender.sendMessage(ColorUtils.color(reloadMsg));
            if (sender instanceof Player) {
                this.playSound((Player)sender, this.getConfig().getString("sounds.reload", "entity.experience_orb.pickup"));
            }
            return true;
        }
        if (sender instanceof Player) {
            Player player = (Player)sender;
            this.openRulesGUI(player);
        }
        return true;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        YamlConfiguration confirmConfig = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "confirm-rules.yml"));
        boolean firstJoinOnly = confirmConfig.getBoolean("options.first-join", false);
        if (firstJoinOnly && !this.hasConfirmedRules(player)) {
            player.getScheduler().run((Plugin)this, scheduledTask -> this.openConfirmRulesGUI(player), null);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && sender.hasPermission("rules.reload")) {
            completions.add("reload");
        }
        return completions.stream().filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
    }

    private void openRulesGUI(Player player) {
        String title = ColorUtils.color(this.getConfig().getString("title", "&8\u0280\u1d1c\u029f\u1d07\ua731"));
        int rows = this.getConfig().getInt("rows", 3);
        Inventory inv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        FileConfiguration config = this.getConfig();
        if (config.contains("gui-settings")) {
            for (String key : config.getConfigurationSection("gui-settings").getKeys(false)) {
                String path = "gui-settings." + key;
                String itemName = config.getString(path + ".item");
                int slot = config.isInt(path + ".slot") ? config.getInt(path + ".slot") : Integer.parseInt(config.getString(path + ".slot"));
                String displayName = ColorUtils.color(config.getString(path + ".name", "Rule"));
                List<String> lore = config.getStringList(path + ".lore");
                try {
                    Material material = Material.valueOf((String)itemName);
                    ItemStack item = new ItemStack(material);
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null) {
                        meta.setDisplayName(displayName);
                        ArrayList<String> coloredLore = new ArrayList<String>();
                        for (String line : lore) {
                            coloredLore.add(ColorUtils.color(line));
                        }
                        meta.setLore(coloredLore);
                        item.setItemMeta(meta);
                    }
                    inv.setItem(slot, item);
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("Rules", illegalArgumentException); }
            }
        }
        this.ruleInventories.put(player, inv);
        player.openInventory(inv);
    }

    private void openConfirmRulesGUI(Player player) {
        YamlConfiguration confirmConfig = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "confirm-rules.yml"));
        String title = ColorUtils.color(confirmConfig.getString("confirm-rules.title", "&8\u0280\u1d1c\u029f\u1d07\ua731 \u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d"));
        int rows = confirmConfig.getInt("confirm-rules.rows", 3);
        Inventory inv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        if (confirmConfig.contains("items")) {
            for (String key : confirmConfig.getConfigurationSection("items").getKeys(false)) {
                String path = "items." + key;
                int slot = confirmConfig.isInt(path + ".slot") ? confirmConfig.getInt(path + ".slot") : Integer.parseInt(confirmConfig.getString(path + ".slot"));
                String itemName = confirmConfig.getString(path + ".material");
                String displayName = ColorUtils.color(confirmConfig.getString(path + ".displayname", ""));
                List<String> lore = confirmConfig.getStringList(path + ".lore");
                if (itemName == null) {
                    itemName = confirmConfig.getString(path + ".item");
                }
                try {
                    Material material = Material.valueOf((String)itemName);
                    ItemStack item = new ItemStack(material);
                    ItemMeta meta = item.getItemMeta();
                    if (meta != null && displayName != null && !displayName.isEmpty()) {
                        meta.setDisplayName(displayName);
                        ArrayList<String> coloredLore = new ArrayList<String>();
                        for (String line : lore) {
                            coloredLore.add(ColorUtils.color(line));
                        }
                        meta.setLore(coloredLore);
                        item.setItemMeta(meta);
                    }
                    inv.setItem(slot, item);
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("Rules", illegalArgumentException); }
            }
        }
        this.confirmInventories.put(player, inv);
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        Inventory inv = event.getInventory();
        if (this.confirmInventories.containsValue(inv)) {
            if (!this.hasConfirmedRules(player)) {
                player.kickPlayer(this.getKickMessage());
            }
            this.confirmInventories.remove(player);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String command;
        int configSlot;
        int slot;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        Inventory inv = event.getInventory();
        if (this.ruleInventories.containsValue(inv)) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null) {
                return;
            }
            if (!event.getCurrentItem().hasItemMeta()) {
                return;
            }
            slot = event.getSlot();
            FileConfiguration config = this.getConfig();
            if (config.contains("gui-settings")) {
                for (String key : config.getConfigurationSection("gui-settings").getKeys(false)) {
                    configSlot = config.isInt("gui-settings." + key + ".slot") ? config.getInt("gui-settings." + key + ".slot") : Integer.parseInt(config.getString("gui-settings." + key + ".slot"));
                    if (slot != configSlot) continue;
                    command = config.getString("gui-settings." + key + ".command-on-click");
                    if (command == null || command.isEmpty()) break;
                    this.getConfig().getString("sounds.click", "ui.button.click");
                    player.closeInventory();
                    player.performCommand(command);
                    break;
                }
            }
        }
        if (this.confirmInventories.containsValue(inv)) {
            event.setCancelled(true);
            if (event.getCurrentItem() == null) {
                return;
            }
            if (!event.getCurrentItem().hasItemMeta()) {
                return;
            }
            slot = event.getSlot();
            YamlConfiguration confirmConfig = YamlConfiguration.loadConfiguration((File)new File(this.getDataFolder(), "confirm-rules.yml"));
            if (confirmConfig.contains("items")) {
                for (String key : confirmConfig.getConfigurationSection("items").getKeys(false)) {
                    configSlot = confirmConfig.isInt("items." + key + ".slot") ? confirmConfig.getInt("items." + key + ".slot") : Integer.parseInt(confirmConfig.getString("items." + key + ".slot"));
                    if (slot != configSlot) continue;
                    command = confirmConfig.getString("items." + key + ".command-on-click");
                    String displayName = confirmConfig.getString("items." + key + ".displayname", "");
                    String itemName = confirmConfig.getString("items." + key + ".material", "");
                    this.playSound(player, this.getConfig().getString("sounds.click", "ui.button.click"));
                    if (itemName.contains("LIME") || displayName.toLowerCase().contains("confirm") || displayName.contains("\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d")) {
                        this.setConfirmedRules(player);
                        player.closeInventory();
                        break;
                    }
                    if (itemName.contains("RED") || displayName.toLowerCase().contains("cancel") || displayName.contains("\u1d04\u1d00\u0274\u1d04\u1d07\u029f")) {
                        player.closeInventory();
                        player.kickPlayer(this.getKickMessage());
                        break;
                    }
                    if (command == null || command.isEmpty()) break;
                    player.closeInventory();
                    this.getConfig().getString("sounds.click", "ui.button.click");
                    player.performCommand(command);
                    break;
                }
            }
        }
    }

}

