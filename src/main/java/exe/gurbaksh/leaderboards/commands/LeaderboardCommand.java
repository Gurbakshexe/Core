package exe.gurbaksh.leaderboards.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.leaderboards.Leaderboards;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class LeaderboardCommand
implements CommandExecutor,
TabCompleter {
    private final Leaderboards plugin;

    public LeaderboardCommand(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("leaderboards.reload")) {
                sender.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
                return true;
            }
            this.plugin.reload();
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUIS!\u001b[0m");
            this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(this.plugin.getLangManager().getMessage("reloaded"));
            return true;
        }
        if (args.length > 0 && !args[0].equalsIgnoreCase("reload")) {
            if (!(sender instanceof Player)) {
                return true;
            }
            Player player = (Player)sender;
            if (!player.hasPermission("leaderboards.use")) {
                player.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
                return true;
            }
            String type = args[0].toLowerCase();
            int page = 1;
            if (args.length > 1) {
                try {
                    page = Integer.parseInt(args[1]);
                    if (page < 1) {
                        page = 1;
                    }
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("LeaderboardCommand", numberFormatException); }
            }
            this.openLeaderboard(player, type, page);
            return true;
        }
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("leaderboards.use")) {
            player.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
            return true;
        }
        this.plugin.getLeaderboardGUI().openMainMenu(player);
        return true;
    }

    private void openLeaderboard(Player player, String type, int page) {
        switch (type) {
            case "money": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "money", page);
                break;
            }
            case "deaths": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "deaths", page);
                break;
            }
            case "playtime": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "playtime", page);
                break;
            }
            case "blocks-placed": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "blocks-placed", page);
                break;
            }
            case "blocks-broken": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "blocks-broken", page);
                break;
            }
            case "mobs-killed": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "mobs-killed", page);
                break;
            }
            case "player-kills": {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "player-kills", page);
                break;
            }
            default: {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, "money", page);
            }
        }
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (stringArray != null && stringArray.length == 1 && commandSender.hasPermission("leaderboards.reload")) {
            String string2;
            String string3 = string2 = stringArray[0] == null ? "" : stringArray[0].toLowerCase(Locale.ROOT);
            if ("reload".startsWith(string2)) {
                return Collections.singletonList("reload");
            }
        }
        return Collections.emptyList();
    }
}

