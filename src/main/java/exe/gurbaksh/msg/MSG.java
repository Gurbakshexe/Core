package exe.gurbaksh.msg;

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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class MSG
extends FeatureModule
implements TabCompleter {
    private static MSG instance;
    private Map<UUID, UUID> lastMessage;
    private Set<UUID> msgDisabled;
    private Map<UUID, Set<UUID>> blockedPlayers;
    private MiniMessage miniMessage;
    private boolean isFolia;
    private Connection database;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.lastMessage = new ConcurrentHashMap<UUID, UUID>();
        this.msgDisabled = ConcurrentHashMap.newKeySet();
        this.blockedPlayers = new ConcurrentHashMap<UUID, Set<UUID>>();
        this.miniMessage = MiniMessage.miniMessage();
        this.getCommand("msg").setTabCompleter((TabCompleter)this);
        this.getCommand("reply").setTabCompleter((TabCompleter)this);
        this.getCommand("msgblock").setTabCompleter((TabCompleter)this);
        this.getCommand("msgunblock").setTabCompleter((TabCompleter)this);
        this.getCommand("msgtoggle").setTabCompleter((TabCompleter)this);
        this.getCommand("msgblock").setTabCompleter((TabCompleter)this);
        this.initDatabase();
        this.loadDataFromDatabase();
    }

    @Override
    public void onDisable() {
        this.saveAllToDatabase();
        this.closeDatabase();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String commandName;
        if (!(sender instanceof Player)) {
            return new ArrayList<String>();
        }
        Player player = (Player)sender;
        switch (commandName = command.getName().toLowerCase()) {
            case "msg": {
                return this.handleMsgTabComplete(player, args);
            }
            case "reply": {
                return this.handleReplyTabComplete(player, args);
            }
            case "msgblock": {
                return this.handleMsgBlockTabComplete(player, args);
            }
            case "msgunblock": {
                return this.handleMsgUnblockTabComplete(player, args);
            }
            case "msgtoggle": {
                return this.handleMsgToggleTabComplete(player, args);
            }
            case "donutmsg": {
                return this.handleDonutMsgTabComplete(player, args);
            }
        }
        return new ArrayList<String>();
    }

    private List<String> handleMsgTabComplete(Player player, String[] args) {
        List<String> suggestions;
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().filter(p -> !p.equals((Object)player)).map(Player::getName).filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length >= 2 && !(suggestions = this.getConfig().getStringList("tab-suggestions.msg")).isEmpty()) {
            String lastArg = args[args.length - 1];
            return (java.util.List<java.lang.String>)suggestions.stream().filter(suggestion -> suggestion.toLowerCase().startsWith(lastArg.toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }

    private List<String> handleReplyTabComplete(Player player, String[] args) {
        List<String> suggestions;
        if (args.length >= 1 && !(suggestions = this.getConfig().getStringList("tab-suggestions.reply")).isEmpty()) {
            String lastArg = args[args.length - 1];
            return (java.util.List<java.lang.String>)suggestions.stream().filter(suggestion -> suggestion.toLowerCase().startsWith(lastArg.toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }

    private List<String> handleMsgBlockTabComplete(Player player, String[] args) {
        if (args.length == 1) {
            Set<UUID> blocked = this.blockedPlayers.getOrDefault(player.getUniqueId(), new HashSet<UUID>());
            return Bukkit.getOnlinePlayers().stream().filter(p -> !p.equals((Object)player)).filter(p -> !blocked.contains(p.getUniqueId())).map(Player::getName).filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }

    private List<String> handleMsgUnblockTabComplete(Player player, String[] args) {
        if (args.length == 1) {
            Set<UUID> blocked = this.blockedPlayers.getOrDefault(player.getUniqueId(), new HashSet<UUID>());
            return blocked.stream().map(blockedId -> Bukkit.getPlayer(blockedId)).filter(Objects::nonNull).map(Player::getName).filter(name -> name.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }

    private List<String> handleMsgToggleTabComplete(Player player, String[] args) {
        return new ArrayList<String>();
    }

    private List<String> handleDonutMsgTabComplete(Player player, String[] args) {
        if (args.length == 1 && player.hasPermission("msgblock.reload")) {
            ArrayList<String> suggestions = new ArrayList<String>();
            suggestions.add("reload");
            return suggestions.stream().filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }

    private void initDatabase() {
        try {
            File dataFolder = this.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            File dbFile = new File(dataFolder, "Data/data.db");
            String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
            this.database = DriverManager.getConnection(url);
            String blockedTable = "CREATE TABLE IF NOT EXISTS blocked_players (id INTEGER PRIMARY KEY AUTOINCREMENT,player_uuid VARCHAR(36) NOT NULL,blocked_uuid VARCHAR(36) NOT NULL,blocked_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(player_uuid, blocked_uuid))";
            String disabledTable = "CREATE TABLE IF NOT EXISTS msg_disabled (id INTEGER PRIMARY KEY AUTOINCREMENT,player_uuid VARCHAR(36) NOT NULL UNIQUE,disabled_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)";
            try (Statement stmt = this.database.createStatement();){
                stmt.execute(blockedTable);
                stmt.execute(disabledTable);
            }
        }
        catch (SQLException e) {
            CoreLog.error("MSG", e);
        }
    }

    private void loadDataFromDatabase() {
        this.runTaskAsync(() -> {
            try {
                String blockedQuery = "SELECT player_uuid, blocked_uuid FROM blocked_players";
                try (Statement stmt = this.database.createStatement();
                     ResultSet rs = stmt.executeQuery(blockedQuery);){
                    while (rs.next()) {
                        UUID playerUUID = UUID.fromString(rs.getString("player_uuid"));
                        UUID blockedUUID = UUID.fromString(rs.getString("blocked_uuid"));
                        this.blockedPlayers.computeIfAbsent(playerUUID, k -> ConcurrentHashMap.newKeySet()).add(blockedUUID);
                    }
                }
                String disabledQuery = "SELECT player_uuid FROM msg_disabled";
                try (Statement stmt = this.database.createStatement();
                     ResultSet rs = stmt.executeQuery(disabledQuery);){
                    while (rs.next()) {
                        UUID playerUUID = UUID.fromString(rs.getString("player_uuid"));
                        this.msgDisabled.add(playerUUID);
                    }
                }
            }
            catch (SQLException e) {
                CoreLog.error("MSG", e);
            }
        });
    }

    private void saveAllToDatabase() {
        try {
            String deleteBlocked = "DELETE FROM blocked_players";
            String deleteDisabled = "DELETE FROM msg_disabled";
            try (Statement stmt = this.database.createStatement();){
                stmt.execute(deleteBlocked);
                stmt.execute(deleteDisabled);
            }
            String insertBlocked = "INSERT INTO blocked_players (player_uuid, blocked_uuid) VALUES (?, ?)";
            try (PreparedStatement pstmt = this.database.prepareStatement(insertBlocked);){
                for (Map.Entry<UUID, Set<UUID>> entry : this.blockedPlayers.entrySet()) {
                    for (UUID blocked : entry.getValue()) {
                        pstmt.setString(1, entry.getKey().toString());
                        pstmt.setString(2, blocked.toString());
                        pstmt.addBatch();
                    }
                }
                pstmt.executeBatch();
            }
            String insertDisabled = "INSERT INTO msg_disabled (player_uuid) VALUES (?)";
            try (PreparedStatement pstmt = this.database.prepareStatement(insertDisabled);){
                for (UUID uuid : this.msgDisabled) {
                    pstmt.setString(1, uuid.toString());
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
            }
        }
        catch (SQLException e) {
            CoreLog.error("MSG", e);
        }
    }

    private void saveBlockedPlayer(UUID playerUUID, UUID blockedUUID) {
        this.runTaskAsync(() -> {
            try {
                String query = "INSERT OR REPLACE INTO blocked_players (player_uuid, blocked_uuid) VALUES (?, ?)";
                try (PreparedStatement pstmt = this.database.prepareStatement(query);){
                    pstmt.setString(1, playerUUID.toString());
                    pstmt.setString(2, blockedUUID.toString());
                    pstmt.executeUpdate();
                }
            }
            catch (SQLException sQLException) { CoreLog.warn("MSG", sQLException); }
        });
    }

    private void removeBlockedPlayer(UUID playerUUID, UUID blockedUUID) {
        this.runTaskAsync(() -> {
            try {
                String query = "DELETE FROM blocked_players WHERE player_uuid = ? AND blocked_uuid = ?";
                try (PreparedStatement pstmt = this.database.prepareStatement(query);){
                    pstmt.setString(1, playerUUID.toString());
                    pstmt.setString(2, blockedUUID.toString());
                    pstmt.executeUpdate();
                }
            }
            catch (SQLException sQLException) { CoreLog.warn("MSG", sQLException); }
        });
    }

    private void saveMsgToggleStatus(UUID playerUUID, boolean enabled) {
        this.runTaskAsync(() -> {
            block15: {
                try {
                    if (enabled) {
                        String query = "DELETE FROM msg_disabled WHERE player_uuid = ?";
                        try (PreparedStatement pstmt = this.database.prepareStatement(query);){
                            pstmt.setString(1, playerUUID.toString());
                            pstmt.executeUpdate();
                            break block15;
                        }
                    }
                    String query = "INSERT OR REPLACE INTO msg_disabled (player_uuid) VALUES (?)";
                    try (PreparedStatement pstmt = this.database.prepareStatement(query);){
                        pstmt.setString(1, playerUUID.toString());
                        pstmt.executeUpdate();
                    }
                }
                catch (SQLException sQLException) { CoreLog.warn("MSG", sQLException); }
            }
        });
    }

    private void closeDatabase() {
        try {
            if (this.database != null && !this.database.isClosed()) {
                this.database.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("MSG", sQLException); }
    }

    public static MSG getInstance() {
        return instance;
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    public void runTask(Player player, Runnable task) {
        if (this.isFolia) {
            player.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTaskAsync(Runnable task) {
        if (this.isFolia) {
            Bukkit.getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            Bukkit.getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public String formatMessage(String message) {
        if (message == null) {
            return "";
        }
        return ColorUtils.color(message);
    }

    public void sendMessage(Player player, String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        String formatted = this.formatMessage(message);
        if (this.isFolia) {
            this.runTask(player, () -> {
                TextComponent component = LegacyComponentSerializer.legacySection().deserialize(formatted);
                player.sendMessage((Component)component);
            });
        } else {
            player.sendMessage(formatted);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player)sender;
        switch (command.getName().toLowerCase()) {
            case "msg": {
                return this.handleMsgCommand(player, args);
            }
            case "reply": {
                return this.handleReplyCommand(player, args);
            }
            case "msgblock": {
                return this.handleMsgBlockCommand(player, args);
            }
            case "msgunblock": {
                return this.handleMsgUnblockCommand(player, args);
            }
            case "msgtoggle": {
                return this.handleMsgToggleCommand(player);
            }
            case "donutmsg": {
                return this.handleReloadCommand(player, args);
            }
        }
        return false;
    }

    private boolean handleMsgCommand(Player sender, String[] args) {
        if (args.length < 2) {
            this.sendMessage(sender, this.getConfig().getString("messages.usage-msg", "&cUsage: /msg <player> <message>"));
            return true;
        }
        Player receiver = Bukkit.getPlayer((String)args[0]);
        if (receiver == null) {
            this.sendMessage(sender, this.getConfig().getString("messages.no-target", "&cPlayer not found"));
            return true;
        }
        if (sender.equals((Object)receiver)) {
            this.sendMessage(sender, this.getConfig().getString("messages.self-message", "&cYou cannot message yourself"));
            return true;
        }
        StringBuilder messageBuilder = new StringBuilder();
        for (int i = 1; i < args.length; ++i) {
            messageBuilder.append(args[i]).append(" ");
        }
        String messageText = messageBuilder.toString().trim();
        if (this.msgDisabled.contains(receiver.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.msg-toggle-player", "&#00a3fb%player% &fhas &#00a3fbPrivate Messages disabled. &fTry again later").replace("%player%", receiver.getName()));
            return true;
        }
        Set blocked = this.blockedPlayers.getOrDefault(receiver.getUniqueId(), new HashSet());
        if (blocked.contains(sender.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.msg-blocked", "&fYou cant send messages to &#00a3fb%player% &fbecause they have &cblocked &fyou").replace("%player%", receiver.getName()));
            return true;
        }
        String senderMessage = this.getConfig().getString("messages.msg-normal", "&#00a3fb%sender% &8&l-> &#00a3fb%receiver%: &f%message%").replace("%sender%", sender.getName()).replace("%receiver%", receiver.getName()).replace("%message%", messageText);
        String receiverMessage = this.getConfig().getString("messages.msg-normal", "&#00a3fb%sender% &8&l-> &#00a3fb%receiver%: &f%message%").replace("%sender%", sender.getName()).replace("%receiver%", receiver.getName()).replace("%message%", messageText);
        this.runTask(sender, () -> this.sendMessage(sender, senderMessage));
        this.runTask(receiver, () -> this.sendMessage(receiver, receiverMessage));
        this.lastMessage.put(sender.getUniqueId(), receiver.getUniqueId());
        this.lastMessage.put(receiver.getUniqueId(), sender.getUniqueId());
        return true;
    }

    private boolean handleReplyCommand(Player sender, String[] args) {
        if (args.length < 1) {
            this.sendMessage(sender, this.getConfig().getString("messages.usage-msg", "&cUsage: /msg <player> <message>"));
            return true;
        }
        UUID lastReceiverId = this.lastMessage.get(sender.getUniqueId());
        if (lastReceiverId == null) {
            return true;
        }
        Player receiver = Bukkit.getPlayer((UUID)lastReceiverId);
        if (receiver == null) {
            this.sendMessage(sender, this.getConfig().getString("messages.no-target", "&cPlayer not found"));
            return true;
        }
        StringBuilder messageBuilder = new StringBuilder();
        for (String arg : args) {
            messageBuilder.append(arg).append(" ");
        }
        String messageText = messageBuilder.toString().trim();
        if (this.msgDisabled.contains(receiver.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.msg-toggle-player", "&#00a3fb%player% &fhas &#00a3fbPrivate Messages disabled. &fTry again later").replace("%player%", receiver.getName()));
            return true;
        }
        Set blocked = this.blockedPlayers.getOrDefault(receiver.getUniqueId(), new HashSet());
        if (blocked.contains(sender.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.msg-blocked", "&fYou cant send messages to &#00a3fb%player% &fbecause they have &cblocked &fyou").replace("%player%", receiver.getName()));
            return true;
        }
        String senderMessage = this.getConfig().getString("messages.msg-normal", "&#00a3fb%sender% &8&l-> &#00a3fb%receiver%: &f%message%").replace("%sender%", sender.getName()).replace("%receiver%", receiver.getName()).replace("%message%", messageText);
        String receiverMessage = this.getConfig().getString("messages.msg-normal", "&#00a3fb%sender% &8&l-> &#00a3fb%receiver%: &f%message%").replace("%sender%", sender.getName()).replace("%receiver%", receiver.getName()).replace("%message%", messageText);
        this.runTask(sender, () -> this.sendMessage(sender, senderMessage));
        this.runTask(receiver, () -> this.sendMessage(receiver, receiverMessage));
        return true;
    }

    private boolean handleMsgBlockCommand(Player sender, String[] args) {
        if (args.length < 1) {
            this.sendMessage(sender, this.getConfig().getString("messages.usage-msgblock", "&cUsage: /msgblock <player>"));
            return true;
        }
        Player target = Bukkit.getPlayer((String)args[0]);
        if (target == null) {
            this.sendMessage(sender, this.getConfig().getString("messages.no-target", "&cPlayer not found"));
            return true;
        }
        if (sender.equals((Object)target)) {
            this.sendMessage(sender, this.getConfig().getString("messages.self-block", "&cYou cannot block yourself"));
            return true;
        }
        Set blocked = this.blockedPlayers.computeIfAbsent(sender.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
        if (blocked.add(target.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.blocked", "&fYou have blocked &#00a3fb%player% &ffrom texting you").replace("%player%", target.getName()));
            this.saveBlockedPlayer(sender.getUniqueId(), target.getUniqueId());
        }
        return true;
    }

    private boolean handleMsgUnblockCommand(Player sender, String[] args) {
        if (args.length < 1) {
            this.sendMessage(sender, this.getConfig().getString("messages.usage-msgunblock", "&cUsage: /msgunblock <player>"));
            return true;
        }
        Player target = Bukkit.getPlayer((String)args[0]);
        if (target == null) {
            this.sendMessage(sender, this.getConfig().getString("messages.no-target", "&cPlayer not found"));
            return true;
        }
        Set<UUID> blocked = this.blockedPlayers.get(sender.getUniqueId());
        if (blocked != null && blocked.remove(target.getUniqueId())) {
            this.sendMessage(sender, this.getConfig().getString("messages.unblocked", "&fYou have unblocked &#00a3fb%player% &ffrom texting you").replace("%player%", target.getName()));
            this.removeBlockedPlayer(sender.getUniqueId(), target.getUniqueId());
        }
        return true;
    }

    private boolean handleMsgToggleCommand(Player sender) {
        boolean wasDisabled = this.msgDisabled.contains(sender.getUniqueId());
        if (wasDisabled) {
            this.msgDisabled.remove(sender.getUniqueId());
            this.sendMessage(sender, this.getConfig().getString("messages.msg-toggle-on", "&fYou have &#00a3fbenabled &ftext Private Messages"));
        } else {
            this.msgDisabled.add(sender.getUniqueId());
            this.sendMessage(sender, this.getConfig().getString("messages.msg-toggle-off", "&fYou have &#00a3fbdisabled &ftext Private Messages"));
        }
        this.saveMsgToggleStatus(sender.getUniqueId(), wasDisabled);
        return true;
    }

    private boolean handleReloadCommand(Player sender, String[] args) {
        if (!sender.hasPermission("msg.reload")) {
            this.sendMessage(sender, this.getConfig().getString("messages.no-permission", "&cYou do not have permission to perform this action"));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            this.runTaskAsync(() -> {
                this.reloadConfig();
                this.blockedPlayers.clear();
                this.msgDisabled.clear();
                this.loadDataFromDatabase();
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                this.runTask(sender, () -> this.sendMessage(sender, this.getConfig().getString("messages.plugin-reloaded", "&#0bf52bDonutMSG has been reloaded!")));
            });
        }
        return true;
    }

}

