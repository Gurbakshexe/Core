package exe.gurbaksh.killreward;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.Plugin;

public class KillReward
extends FeatureModule
implements Listener,
TabCompleter {
    private Connection databaseConnection;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.initDatabase();
        if (this.getCommand("killreward") != null) {
            this.getCommand("killreward").setTabCompleter((TabCompleter)this);
        }
    }

    private void initDatabase() {
        try {
            File dataFolder = this.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            String dbPath = new File(dataFolder, "Data/storage.db").getAbsolutePath();
            this.databaseConnection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            String createTableSQL = "CREATE TABLE IF NOT EXISTS cooldowns (uuid VARCHAR(36) PRIMARY KEY, cooldown_end BIGINT NOT NULL)";
            this.databaseConnection.createStatement().execute(createTableSQL);
        }
        catch (SQLException sQLException) { CoreLog.warn("KillReward", sQLException); }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private long getCooldownEnd(UUID uuid) {
        String query = "SELECT cooldown_end FROM cooldowns WHERE uuid = ?";
        try (PreparedStatement stmt = this.databaseConnection.prepareStatement(query);){
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (!rs.next()) return 0L;
            long l = rs.getLong("cooldown_end");
            return l;
        }
        catch (SQLException sQLException) { CoreLog.warn("KillReward", sQLException); }
        return 0L;
    }

    private void setCooldownEnd(UUID uuid, long cooldownEnd) {
        String query = "INSERT OR REPLACE INTO cooldowns (uuid, cooldown_end) VALUES (?, ?)";
        try (PreparedStatement stmt = this.databaseConnection.prepareStatement(query);){
            stmt.setString(1, uuid.toString());
            stmt.setLong(2, cooldownEnd);
            stmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("KillReward", sQLException); }
    }

    private void removeCooldown(UUID uuid) {
        String query = "DELETE FROM cooldowns WHERE uuid = ?";
        try (PreparedStatement stmt = this.databaseConnection.prepareStatement(query);){
            stmt.setString(1, uuid.toString());
            stmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("KillReward", sQLException); }
    }

    @Override
    public void onDisable() {
        try {
            if (this.databaseConnection != null && !this.databaseConnection.isClosed()) {
                this.databaseConnection.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("KillReward", sQLException); }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer != null && !killer.equals((Object)victim)) {
            if (this.isOnCooldown(killer)) {
                return;
            }
            if (this.getConfig().getBoolean("cooldown.enabled", false)) {
                int cooldownMinutes = this.getConfig().getInt("cooldown.time", 60);
                this.setCooldown(killer, cooldownMinutes);
            }
            ArrayList<String> commands = new ArrayList(this.getConfig().getStringList("reward-commands"));
            String killerName = killer.getName();
            String victimName = victim.getName();
            ConfigurationSection killRewardSection = this.getConfig().getConfigurationSection("kill-reward");
            String titleMessage = null;
            String subtitleMessage = null;
            List chatMessages = new ArrayList();
            List actionbarMessages = new ArrayList();
            if (killRewardSection != null) {
                List subtitles;
                ConfigurationSection subtitleSection;
                List titles;
                ConfigurationSection titleSection;
                ConfigurationSection actionbarSection;
                ConfigurationSection chatSection = killRewardSection.getConfigurationSection("module.chat");
                if (chatSection != null && chatSection.getBoolean("enabled", false)) {
                    chatMessages = chatSection.getStringList("message");
                }
                if ((actionbarSection = killRewardSection.getConfigurationSection("module.actionbar")) != null && actionbarSection.getBoolean("enabled", false)) {
                    actionbarMessages = actionbarSection.getStringList("message");
                }
                if ((titleSection = killRewardSection.getConfigurationSection("module.title")) != null && titleSection.getBoolean("enabled", false) && !(titles = titleSection.getStringList("message")).isEmpty()) {
                    titleMessage = (String)titles.get(0);
                }
                if ((subtitleSection = killRewardSection.getConfigurationSection("module.subtitle")) != null && subtitleSection.getBoolean("enabled", false) && !(subtitles = subtitleSection.getStringList("message")).isEmpty()) {
                    subtitleMessage = (String)subtitles.get(0);
                }
            }
            ArrayList<String> finalChatMessages = chatMessages;
            ArrayList<String> finalActionbarMessages = actionbarMessages;
            String finalTitleMessage = titleMessage;
            String finalSubtitleMessage = subtitleMessage;
            String finalVictimName = victimName;
            Player finalKiller = killer;
            this.getServer().getGlobalRegionScheduler().execute((Plugin)this, () -> {
                for (String command : commands) {
                    String formattedCommand = command.replace("%player%", killerName);
                    Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)formattedCommand);
                }
            });
            finalKiller.getScheduler().run((Plugin)this, entityTask -> {
                String formattedMessage;
                for (String message : finalChatMessages) {
                    formattedMessage = message.replace("%player%", finalVictimName);
                    finalKiller.sendMessage(ColorUtils.color(formattedMessage));
                }
                for (String message : finalActionbarMessages) {
                    formattedMessage = message.replace("%player%", finalVictimName);
                    this.sendActionBar(finalKiller, ColorUtils.color(formattedMessage));
                }
                if (finalTitleMessage != null) {
                    String title = finalTitleMessage.replace("%player%", finalVictimName);
                    title = ColorUtils.color(title);
                    String subtitle = "";
                    if (finalSubtitleMessage != null) {
                        subtitle = finalSubtitleMessage.replace("%player%", finalVictimName);
                        subtitle = ColorUtils.color(subtitle);
                    }
                    finalKiller.sendTitle(title, subtitle, 10, 70, 20);
                } else if (finalSubtitleMessage != null) {
                    String subtitle = finalSubtitleMessage.replace("%player%", finalVictimName);
                    finalKiller.sendTitle("", ColorUtils.color(subtitle), 10, 70, 20);
                }
            }, null);
        }
    }

    private void sendActionBar(Player player, String message) {
        try {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)message));
        }
        catch (Exception e) {
            player.sendMessage(message);
        }
    }

    private boolean isOnCooldown(Player player) {
        if (!this.getConfig().getBoolean("cooldown.enabled", false)) {
            return false;
        }
        long cooldownEnd = this.getCooldownEnd(player.getUniqueId());
        if (cooldownEnd > System.currentTimeMillis()) {
            long minutesLeft = (cooldownEnd - System.currentTimeMillis()) / 60000L;
            long secondsLeft = (cooldownEnd - System.currentTimeMillis()) % 60000L / 1000L;
            return true;
        }
        if (cooldownEnd > 0L) {
            this.removeCooldown(player.getUniqueId());
        }
        return false;
    }

    private void setCooldown(Player player, int minutes) {
        long cooldownTime = minutes * 60 * 1000;
        long cooldownEnd = System.currentTimeMillis() + cooldownTime;
        this.setCooldownEnd(player.getUniqueId(), cooldownEnd);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("killreward")) {
            if (args.length == 0) {
                this.sendHelp(sender);
                return true;
            }
            if (args[0].equalsIgnoreCase("reload")) {
                if (sender.hasPermission("killreward.reload")) {
                    this.reloadConfig();
                    String BRIGHT_CYAN = "\u001b[96m";
                    String BRIGHT_RED = "\u001b[91m";
                    String RESET = "\u001b[0m";
                    this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                    this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                    this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                    String reloadMsg = this.getConfig().getString("messages.plugin-reloaded");
                    if (reloadMsg != null) {
                        sender.sendMessage(ColorUtils.color(reloadMsg));
                    }
                } else {
                    String noPermMsg = this.getConfig().getString("messages.no-permission");
                    if (noPermMsg != null) {
                        sender.sendMessage(ColorUtils.color(noPermMsg));
                    }
                }
                return true;
            }
            this.sendHelp(sender);
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("killreward") && args.length == 1) {
            ArrayList<String> completions = new ArrayList<String>();
            if (sender.hasPermission("killreward.reload")) {
                completions.add("reload");
            }
            ArrayList<String> filtered = new ArrayList<String>();
            String currentArg = args[0].toLowerCase();
            for (String completion : completions) {
                if (!completion.toLowerCase().startsWith(currentArg)) continue;
                filtered.add(completion);
            }
            return filtered;
        }
        return new ArrayList<String>();
    }

    private void sendHelp(CommandSender sender) {
    }
}

