package exe.gurbaksh.core;

import exe.gurbaksh.core.Core;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class CoreFinalTabs
extends Core {
    @Override
    public void onEnable() {
        super.onEnable();
        this.installEcoCompleter();
        this.installBountyCompleter();
    }

    private void installEcoCompleter() {
        PluginCommand pluginCommand = this.getCommand("eco");
        if (pluginCommand != null) {
            pluginCommand.setTabCompleter((TabCompleter)new EcoTabCompleter());
        }
    }

    private void installBountyCompleter() {
        PluginCommand pluginCommand = this.getCommand("bounty");
        if (pluginCommand != null) {
            pluginCommand.setTabCompleter((TabCompleter)new BountyTabCompleter());
        }
    }

    private static List<String> filter(List<String> list, String string) {
        String string2 = string == null ? "" : string.toLowerCase(Locale.ROOT);
        ArrayList<String> arrayList = new ArrayList<String>();
        for (String string3 : list) {
            if (string3 == null || !string3.toLowerCase(Locale.ROOT).startsWith(string2)) continue;
            arrayList.add(string3);
        }
        arrayList.sort(String.CASE_INSENSITIVE_ORDER);
        return arrayList;
    }

    private static final class EcoTabCompleter
    implements TabCompleter {
        private static final List<String> OPERATIONS = Arrays.asList("give", "take", "set", "clear");
        private static final List<String> AMOUNTS = Arrays.asList("100", "1k", "10k", "100k", "1m", "10m", "100m", "1b");

        private EcoTabCompleter() {
        }

        public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
            String string2;
            if (!commandSender.hasPermission("paycore.admin")) {
                return Collections.emptyList();
            }
            if (stringArray.length == 1) {
                return CoreFinalTabs.filter(OPERATIONS, stringArray[0]);
            }
            if (stringArray.length == 2) {
                String string3 = stringArray[0].toLowerCase(Locale.ROOT);
                if (string3.equals("clear")) {
                    return CoreFinalTabs.filter(Collections.singletonList("all-players"), stringArray[1]);
                }
                if (!(string3.equals("give") || string3.equals("take") || string3.equals("set"))) {
                    return Collections.emptyList();
                }
                ArrayList<String> arrayList = new ArrayList<String>();
                arrayList.add("all");
                for (Player player : Bukkit.getOnlinePlayers()) {
                    arrayList.add(player.getName());
                }
                return CoreFinalTabs.filter(arrayList, stringArray[1]);
            }
            if (stringArray.length == 3 && ((string2 = stringArray[0].toLowerCase(Locale.ROOT)).equals("give") || string2.equals("take") || string2.equals("set"))) {
                return CoreFinalTabs.filter(AMOUNTS, stringArray[2]);
            }
            return Collections.emptyList();
        }
    }

    private static final class BountyTabCompleter
    implements TabCompleter {
        private static final List<String> AMOUNTS = Arrays.asList("100", "1k", "10k", "100k", "1m", "10m", "100m");

        private BountyTabCompleter() {
        }

        public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
            if (stringArray.length == 1) {
                return CoreFinalTabs.filter(Collections.singletonList("add"), stringArray[0]);
            }
            if (!stringArray[0].equalsIgnoreCase("add")) {
                return Collections.emptyList();
            }
            if (stringArray.length == 2) {
                ArrayList<String> arrayList = new ArrayList<String>();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (commandSender instanceof Player && player.getName().equalsIgnoreCase(((Player)commandSender).getName())) continue;
                    arrayList.add(player.getName());
                }
                return CoreFinalTabs.filter(arrayList, stringArray[1]);
            }
            if (stringArray.length == 3) {
                return CoreFinalTabs.filter(AMOUNTS, stringArray[2]);
            }
            return Collections.emptyList();
        }
    }
}

