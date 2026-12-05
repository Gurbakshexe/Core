package exe.gurbaksh.teams;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.teams.GUI.MemberManagerGUI;
import exe.gurbaksh.teams.GUI.TeamGUI;
import exe.gurbaksh.teams.Manager.DataManager;
import exe.gurbaksh.teams.Manager.HomeManager;
import exe.gurbaksh.teams.Manager.LangManager;
import exe.gurbaksh.teams.Manager.SignManager;
import exe.gurbaksh.teams.Manager.SoundManager;
import exe.gurbaksh.teams.Manager.TeamManager;
import exe.gurbaksh.teams.Manager.TeamRankManager;
import exe.gurbaksh.teams.Papi1;
import exe.gurbaksh.teams.PvPListener;
import exe.gurbaksh.teams.TeamChatListener;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public class Team
extends FeatureModule
implements Listener,
TabCompleter {
    private TeamManager teamManager;
    private LangManager langManager;
    private HomeManager teamHome;
    private TeamRankManager rankManager;
    private TeamGUI teamGUI;
    private MemberManagerGUI memberManagerGUI;
    private SoundManager soundManager;
    private SignManager signManager;
    private Map<String, DataManager> playerTeams;
    private boolean isFolia;
    private Set<UUID> teamChatEnabled;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.reloadConfig();
        this.isFolia = this.checkFolia();
        this.langManager = new LangManager(this);
        this.teamManager = new TeamManager(this);
        this.teamHome = new HomeManager(this);
        this.rankManager = new TeamRankManager(this);
        this.signManager = new SignManager(this);
        this.teamGUI = new TeamGUI(this);
        this.memberManagerGUI = new MemberManagerGUI(this);
        this.soundManager = new SoundManager(this);
        this.playerTeams = new HashMap<String, DataManager>();
        this.teamChatEnabled = new HashSet<UUID>();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new PvPListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new TeamChatListener(this), (Plugin)this);
        this.langManager.loadMessages();
        this.teamManager.loadAllTeams();
        this.rankManager.loadAllPermissions();
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            new Papi1(this).register();
        }
    }

    private boolean checkFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onDisable() {
        if (this.rankManager != null) {
            this.rankManager.saveAllPermissions();
        }
        if (this.teamGUI != null) {
            this.teamGUI.clearHeadCache();
        }
        if (this.teamHome != null) {
            this.teamHome.onDisable();
        }
        if (this.signManager != null) {
            // empty if block
        }
    }

    private boolean isTeamHomeEnabled() {
        return this.getConfig().getBoolean("team-home.enabled", true);
    }

    public void setTeamChatEnabled(Player player, boolean enabled) {
        if (enabled) {
            this.teamChatEnabled.add(player.getUniqueId());
        } else {
            this.teamChatEnabled.remove(player.getUniqueId());
        }
    }

    public boolean isTeamChatEnabled(Player player) {
        return this.teamChatEnabled.contains(player.getUniqueId());
    }

    public void sendTeamMessage(Player sender, String message) {
        DataManager team = this.teamManager.getPlayerTeam(sender.getName());
        if (team == null) {
            sender.sendMessage(this.langManager.getMessage("errors.not-in-team"));
            this.soundManager.playSound(sender, "error-sound");
            return;
        }
        String formattedMessage = this.langManager.getMessage("team.chat-format").replace("%player%", sender.getName()).replace("%message%", message).replace("%team%", team.getName());
        String coloredMessage = ColorUtils.color(formattedMessage);
        for (String memberName : team.getMembers()) {
            Player member = Bukkit.getPlayer((String)memberName);
            if (member == null || !member.isOnline()) continue;
            member.sendMessage(coloredMessage);
        }
    }

    public void runTaskAsynchronously(Runnable task) {
        if (this.isFolia) {
            this.getServer().getAsyncScheduler().runNow((Plugin)this, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runTaskLaterAsynchronously(Runnable task, long delay) {
        if (this.isFolia) {
            this.getServer().getAsyncScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delay * 50L, TimeUnit.MILLISECONDS);
        } else {
            this.getServer().getScheduler().runTaskLaterAsynchronously((Plugin)this, task, delay);
        }
    }

    public void runTaskTimerAsynchronously(Runnable task, long delay, long period) {
        if (this.isFolia) {
            this.getServer().getAsyncScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delay * 50L, period * 50L, TimeUnit.MILLISECONDS);
        } else {
            this.getServer().getScheduler().runTaskTimerAsynchronously((Plugin)this, task, delay, period);
        }
    }

    public void runTask(Player player, Runnable task) {
        if (this.isFolia) {
            player.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTask(Runnable task) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTaskLater(Player player, Runnable task, long delay) {
        if (this.isFolia) {
            player.getScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), null, delay);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delay);
        }
    }

    public void runTaskLater(Runnable task, long delay) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delay);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delay);
        }
    }

    public void runTaskTimer(Player player, Runnable task, long delay, long period) {
        if (this.isFolia) {
            player.getScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), null, delay, period);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delay, period);
        }
    }

    public void runTaskTimer(Runnable task, long delay, long period) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delay, period);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delay, period);
        }
    }

    public void runTaskAtLocation(Location location, Runnable task) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().run((Plugin)this, location, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runTaskLaterAtLocation(Location location, Runnable task, long delay) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().runDelayed((Plugin)this, location, scheduledTask -> task.run(), delay);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delay);
        }
    }

    public void runTaskTimerAtLocation(Location location, Runnable task, long delay, long period) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().runAtFixedRate((Plugin)this, location, scheduledTask -> task.run(), delay, period);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delay, period);
        }
    }

    public Object runGlobalTimer(Runnable task, long delay, long period) {
        if (this.isFolia) {
            return this.getServer().getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delay, period);
        }
        return this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delay, period);
    }

    public void cancelTask(Object task) {
        if (task == null) {
            return;
        }
        if (this.isFolia) {
            if (task instanceof ScheduledTask) {
                ((ScheduledTask)task).cancel();
            }
        } else if (task instanceof BukkitTask) {
            ((BukkitTask)task).cancel();
        } else if (task instanceof Integer) {
            this.getServer().getScheduler().cancelTask(((Integer)task).intValue());
        } else if (task instanceof Number) {
            this.getServer().getScheduler().cancelTask(((Number)task).intValue());
        }
    }

    public void cancelAllTasks() {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().cancelTasks((Plugin)this);
            this.getServer().getAsyncScheduler().cancelTasks((Plugin)this);
        } else {
            this.getServer().getScheduler().cancelTasks((Plugin)this);
        }
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    public TeamGUI getTeamGUI() {
        return this.teamGUI;
    }

    public MemberManagerGUI getMemberManagerGUI() {
        return this.memberManagerGUI;
    }

    public TeamManager getTeamManager() {
        return this.teamManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public HomeManager getTeamHome() {
        return this.teamHome;
    }

    public TeamRankManager getRankManager() {
        return this.rankManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }

    public Map<String, DataManager> getPlayerTeams() {
        return this.playerTeams;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("team")) {
            if (args.length == 0) {
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    this.teamGUI.openTeamGUI(player);
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("team.admin")) {
                    if (sender instanceof Player) {
                        sender.sendMessage(this.langManager.getMessage("errors.insufficient-rank"));
                        this.soundManager.playSound((Player)sender, "error-sound");
                    }
                    return true;
                }
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.getLogger().info(BRIGHT_CYAN + "Reloading configuration..." + RESET);
                this.reloadConfig();
                this.langManager.reloadMessages();
                this.teamManager.loadAllTeams();
                this.rankManager.loadAllPermissions();
                this.teamGUI.reloadConfig();
                this.memberManagerGUI.reloadConfig();
                this.teamManager.reloadBlockedTeamNames();
                this.teamManager.reloadTeamNameLengthSettings();
                if (this.teamHome != null) {
                    this.teamHome.reloadSettings();
                }
                this.getLogger().info(BRIGHT_RED + "\u2560 Reloaded config.yml!" + RESET);
                this.getLogger().info(BRIGHT_RED + "\u2560 Reloaded lang.yml!" + RESET);
                this.getLogger().info(BRIGHT_RED + "\u2560 Reloaded Playerdata!" + RESET);
                this.getLogger().info(BRIGHT_RED + "\u2560 Reloaded GUI!" + RESET);
                this.getLogger().info(BRIGHT_CYAN + "\u255a Successful reload!" + RESET);
                if (sender instanceof Player) {
                    sender.sendMessage(this.langManager.getMessage("team.plugin-reloaded"));
                    this.soundManager.playSound((Player)sender, "plugin-reloaded");
                } else {
                    sender.sendMessage(this.langManager.getMessage("team.plugin-reloaded"));
                }
                return true;
            }
            if (!(sender instanceof Player)) {
                return true;
            }
            Player player = (Player)sender;
            switch (args[0].toLowerCase()) {
                case "create": {
                    if (args.length < 2) {
                        return true;
                    }
                    this.teamManager.createTeam(player, args[1]);
                    break;
                }
                case "invite": {
                    if (args.length < 2) {
                        return true;
                    }
                    this.teamManager.invitePlayer(player, args[1]);
                    break;
                }
                case "join": {
                    this.teamManager.acceptInvite(player);
                    break;
                }
                case "leave": {
                    this.teamManager.leaveTeam(player);
                    break;
                }
                case "kick": {
                    if (args.length < 2) {
                        return true;
                    }
                    this.teamManager.kickPlayer(player, args[1]);
                    break;
                }
                case "delete": {
                    this.teamManager.disbandTeam(player);
                    break;
                }
                case "sethome": {
                    if (!this.isTeamHomeEnabled()) {
                        player.sendMessage(this.langManager.getMessage("errors.team-home-disabled"));
                        this.soundManager.playSound(player, "error-sound");
                        break;
                    }
                    this.teamHome.setHome(player);
                    break;
                }
                case "home": {
                    if (!this.isTeamHomeEnabled()) {
                        player.sendMessage(this.langManager.getMessage("errors.team-home-disabled"));
                        this.soundManager.playSound(player, "error-sound");
                        break;
                    }
                    this.teamHome.teleportToHome(player);
                    break;
                }
                case "delhome": {
                    if (!this.isTeamHomeEnabled()) {
                        player.sendMessage(this.langManager.getMessage("errors.team-home-disabled"));
                        this.soundManager.playSound(player, "error-sound");
                        break;
                    }
                    this.teamHome.deleteHome(player);
                    break;
                }
                case "transfer": {
                    if (args.length < 2) {
                        return true;
                    }
                    this.teamManager.transferLeadership(player, args[1]);
                    break;
                }
                case "gui": {
                    this.teamGUI.openTeamGUI(player);
                    break;
                }
                case "chat": {
                    if (args.length == 1) {
                        boolean isEnabled = this.isTeamChatEnabled(player);
                        if (isEnabled) {
                            this.setTeamChatEnabled(player, false);
                            player.sendMessage(this.langManager.getMessage("team.chat-disabled"));
                            break;
                        }
                        this.setTeamChatEnabled(player, true);
                        player.sendMessage(this.langManager.getMessage("team.chat-enabled"));
                        break;
                    }
                    if (args.length >= 2 && args[1].equalsIgnoreCase("toggle")) {
                        boolean isEnabled = this.isTeamChatEnabled(player);
                        if (isEnabled) {
                            this.setTeamChatEnabled(player, false);
                            player.sendMessage(this.langManager.getMessage("team.chat-disabled"));
                            break;
                        }
                        this.setTeamChatEnabled(player, true);
                        player.sendMessage(this.langManager.getMessage("team.chat-enabled"));
                        break;
                    }
                    String message = String.join((CharSequence)" ", Arrays.copyOfRange(args, 1, args.length));
                    this.sendTeamMessage(player, message);
                    break;
                }
                default: {
                    this.showHelp(player);
                }
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            ArrayList<String> commands = new ArrayList<String>(Arrays.asList("create", "invite", "join", "leave", "kick", "delete", "transfer", "gui", "chat"));
            if (this.isTeamHomeEnabled()) {
                commands.addAll(Arrays.asList("sethome", "home", "delhome"));
            }
            if (sender.hasPermission("team.admin")) {
                commands.add("reload");
            }
            for (String cmd : commands) {
                if (!cmd.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(cmd);
            }
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "invite": 
                case "kick": 
                case "transfer": {
                    for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                        if (!onlinePlayer.getName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                        completions.add(onlinePlayer.getName());
                    }
                    break;
                }
                case "join": {
                    Player player;
                    String pendingInvite;
                    if (sender instanceof Player && (pendingInvite = this.teamManager.getPendingInvite((player = (Player)sender).getName())) != null && pendingInvite.toLowerCase().startsWith(args[1].toLowerCase())) {
                        completions.add(pendingInvite);
                    }
                    break;
                }
                case "chat": {
                    completions.add("toggle");
                }
            }
        }
        return completions;
    }

    private void showHelp(Player player) {
        String[] normalLines;
        String normalHelp = this.langManager.getMessageWithoutPrefix("command-usage");
        for (String line : normalLines = normalHelp.split("\n")) {
            player.sendMessage(line);
        }
        if (player.hasPermission("team.admin")) {
            String[] adminLines;
            player.sendMessage("");
            String adminHelp = this.langManager.getMessageWithoutPrefix("command-usage-admin");
            for (String line : adminLines = adminHelp.split("\n")) {
                player.sendMessage(line);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.teamManager.getPlayerTeam(player.getName());
        this.teamChatEnabled.remove(player.getUniqueId());
    }
}

