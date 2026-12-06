package exe.gurbaksh.shards.commands;

import exe.gurbaksh.shards.manager.DatabaseManager;
import exe.gurbaksh.shards.manager.LangManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

public class ShardsCommand
implements TabExecutor {
    private final ShardsPlugin plugin;
    private final LangManager lang;

    public ShardsCommand(ShardsPlugin shardsPlugin) {
        this.plugin = shardsPlugin;
        this.lang = shardsPlugin.getLangManager();
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (stringArray.length == 0) {
            if (commandSender instanceof Player) {
                this.sendBalance((Player)commandSender);
            } else {
                this.sendAdminHelp(commandSender);
            }
            return true;
        }
        String string2 = stringArray[0].toLowerCase(Locale.ROOT);
        if (!this.isAdminSubcommand(string2)) {
            if (commandSender.hasPermission("shards.admin")) {
                this.sendAdminHelp(commandSender);
            } else {
                this.send(commandSender, "no-permission");
            }
            return true;
        }
        if (!commandSender.hasPermission("shards.admin")) {
            this.send(commandSender, "no-permission");
            return true;
        }
        switch (string2) {
            case "reload": {
                this.lang.reloadLangConfig();
                this.plugin.reloadPluginConfig();
                this.plugin.getShardManager().reloadLevelConfig();
                this.plugin.getShardBoosterManager().reloadBoosterConfig();
                this.send(commandSender, "reload-success");
                return true;
            }
            case "give": 
            case "take": 
            case "set": {
                if (stringArray.length != 3) {
                    this.sendAdminHelp(commandSender);
                    return true;
                }
                this.handleBalanceMutation(commandSender, string2, stringArray[1], stringArray[2]);
                return true;
            }
            case "booster": {
                if (stringArray.length != 4) {
                    this.sendAdminHelp(commandSender);
                    return true;
                }
                this.handleBooster(commandSender, stringArray[1], stringArray[2], stringArray[3]);
                return true;
            }
        }
        this.sendAdminHelp(commandSender);
        return true;
    }

    private void sendBalance(Player player) {
        int n = this.plugin.getDatabaseManager().getShards(player.getUniqueId());
        String string = this.lang.getMessage("shards-balance");
        if (string != null && !string.isEmpty()) {
            string = PlaceholderAPI.setPlaceholders((OfflinePlayer)player, (String)string);
            string = string.replace("%shards%", String.valueOf(n)).replace("%player%", player.getName());
            player.sendMessage(string);
        }
    }

    private void handleBalanceMutation(CommandSender commandSender, String string, String string2, String string3) {
        int n;
        try {
            n = Integer.parseInt(string3);
            if (n < 0) {
                throw new NumberFormatException();
            }
        }
        catch (NumberFormatException numberFormatException) {
            this.send(commandSender, "invalid-number");
            return;
        }
        Target target = this.findTarget(string2);
        if (target == null) {
            this.send(commandSender, "player-not-found");
            return;
        }
        DatabaseManager databaseManager = this.plugin.getDatabaseManager();
        switch (string) {
            case "give": {
                databaseManager.addShards(target.uuid, n);
                this.sendReplaced(commandSender, "shards-given", "%shards_given%", n, "%player%", target.name);
                break;
            }
            case "take": {
                int n2 = databaseManager.getShards(target.uuid);
                if (n2 < n) {
                    this.send(commandSender, "not-enough-shards");
                    return;
                }
                databaseManager.removeGems(target.uuid, n);
                this.sendReplaced(commandSender, "shards-taken", "%shards_taken%", n, "%player%", target.name);
                break;
            }
            case "set": {
                databaseManager.setShards(target.uuid, n);
                this.sendReplaced(commandSender, "shards-set", "%shards_set%", n, "%player%", target.name);
            }
        }
    }

    private void handleBooster(CommandSender commandSender, String string, String string2, String string3) {
        Player player = Bukkit.getPlayer((String)string);
        if (player == null) {
            this.send(commandSender, "player-not-found");
            return;
        }
        try {
            int n = Integer.parseInt(string2);
            int n2 = Integer.parseInt(string3);
            if (n <= 0 || n2 <= 0) {
                throw new NumberFormatException();
            }
            this.plugin.getShardBoosterManager().giveBooster(player, n, n2);
        }
        catch (NumberFormatException numberFormatException) {
            this.send(commandSender, "invalid-number");
        }
    }

    private Target findTarget(String string) {
        Player player = Bukkit.getPlayer((String)string);
        if (player != null) {
            return new Target(player.getUniqueId(), player.getName());
        }
        OfflinePlayer[] offlinePlayerArray = Bukkit.getOfflinePlayers();
        if (offlinePlayerArray != null) {
            for (OfflinePlayer offlinePlayer : offlinePlayerArray) {
                String string2 = offlinePlayer.getName();
                if (string2 == null || !string2.equalsIgnoreCase(string)) continue;
                return new Target(offlinePlayer.getUniqueId(), string2);
            }
        }
        return null;
    }

    private boolean isAdminSubcommand(String string) {
        return string.equals("reload") || string.equals("give") || string.equals("take") || string.equals("set") || string.equals("booster");
    }

    private void sendAdminHelp(CommandSender commandSender) {
        String string = this.lang.getMessageWithoutPrefix("command-usage-admin");
        if (string != null && !string.isEmpty()) {
            commandSender.sendMessage(string);
        }
    }

    private void send(CommandSender commandSender, String string) {
        String string2 = this.lang.getMessage(string);
        if (string2 != null && !string2.isEmpty()) {
            commandSender.sendMessage(string2);
        }
    }

    private void sendReplaced(CommandSender commandSender, String string, String string2, int n, String string3, String string4) {
        String string5 = this.lang.getMessage(string);
        if (string5 != null && !string5.isEmpty()) {
            commandSender.sendMessage(string5.replace(string2, String.valueOf(n)).replace(string3, string4));
        }
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!commandSender.hasPermission("shards.admin")) {
            return Collections.emptyList();
        }
        if (stringArray.length == 1) {
            return ShardsCommand.filter(List.of("give", "take", "set", "booster", "reload"), stringArray[0]);
        }
        if (stringArray.length == 2 && (ShardsCommand.eq(stringArray[0], "give") || ShardsCommand.eq(stringArray[0], "take") || ShardsCommand.eq(stringArray[0], "set") || ShardsCommand.eq(stringArray[0], "booster"))) {
            ArrayList<String> arrayList = new ArrayList<String>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                arrayList.add(player.getName());
            }
            return ShardsCommand.filter(arrayList, stringArray[1]);
        }
        if (stringArray.length == 3 && (ShardsCommand.eq(stringArray[0], "give") || ShardsCommand.eq(stringArray[0], "take") || ShardsCommand.eq(stringArray[0], "set"))) {
            return ShardsCommand.filter(List.of("10", "50", "100", "500", "1000"), stringArray[2]);
        }
        if (stringArray.length == 3 && ShardsCommand.eq(stringArray[0], "booster")) {
            return ShardsCommand.filter(List.of("1", "6", "12", "24"), stringArray[2]);
        }
        if (stringArray.length == 4 && ShardsCommand.eq(stringArray[0], "booster")) {
            return ShardsCommand.filter(List.of("1", "2", "3", "5"), stringArray[3]);
        }
        return Collections.emptyList();
    }

    private static boolean eq(String string, String string2) {
        return string.equalsIgnoreCase(string2);
    }

    private static List<String> filter(List<String> list, String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        ArrayList<String> arrayList = new ArrayList<String>();
        for (String string3 : list) {
            if (!string3.toLowerCase(Locale.ROOT).startsWith(string2)) continue;
            arrayList.add(string3);
        }
        return arrayList;
    }

    private static final class Target {
        private final UUID uuid;
        private final String name;

        private Target(UUID uUID, String string) {
            this.uuid = uUID;
            this.name = string;
        }
    }
}

