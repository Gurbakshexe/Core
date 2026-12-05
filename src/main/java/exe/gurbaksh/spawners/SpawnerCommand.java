package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.SpawnerType;
import exe.gurbaksh.spawners.Spawners;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class SpawnerCommand
implements CommandExecutor,
TabCompleter {
    private final Spawners plugin;

    SpawnerCommand(Spawners spawners) {
        this.plugin = spawners;
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!command.getName().equalsIgnoreCase("spawner")) {
            return false;
        }
        if (!commandSender.hasPermission("spawner.admin")) {
            commandSender.sendMessage("\u00a7cNo permission.");
            return true;
        }
        if (stringArray.length == 1 && stringArray[0].equalsIgnoreCase("reload")) {
            this.plugin.reloadFeature();
            commandSender.sendMessage("\u00a7aSpawners reloaded.");
            return true;
        }
        if ((stringArray.length == 2 || stringArray.length == 3) && stringArray[0].equalsIgnoreCase("give")) {
            int n;
            if (!(commandSender instanceof Player)) {
                commandSender.sendMessage("\u00a7cThis command must be used by a player.");
                return true;
            }
            Player player = (Player)commandSender;
            SpawnerType spawnerType = this.plugin.manager().type(stringArray[1]);
            if (spawnerType == null) {
                commandSender.sendMessage("\u00a7cUnknown spawner type. Use tab complete.");
                return true;
            }
            int n2 = 1;
            if (stringArray.length == 3) {
                try {
                    n2 = Integer.parseInt(stringArray[2]);
                }
                catch (NumberFormatException numberFormatException) {
                    commandSender.sendMessage("\u00a7cAmount must be a valid number.");
                    return true;
                }
            }
            if (n2 < 1) {
                commandSender.sendMessage("\u00a7cAmount must be at least 1.");
                return true;
            }
            for (int i = n2; i > 0; i -= n) {
                n = Math.min(64, i);
                ItemStack itemStack = this.plugin.manager().item(spawnerType.id, n);
                HashMap hashMap = player.getInventory().addItem(new ItemStack[]{itemStack});
                for (ItemStack itemStack2 : (Iterable<ItemStack>)(Iterable<?>)hashMap.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), itemStack2);
                }
            }
            commandSender.sendMessage(this.plugin.msg("messages.spawner-given").replace("%amount%", Integer.toString(n2)).replace("%type%", spawnerType.id));
            return true;
        }
        commandSender.sendMessage("\u00a77Usage: \u00a7f/spawner give <spawner> [amount] \u00a77or \u00a7f/spawner reload");
        return true;
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!command.getName().equalsIgnoreCase("spawner") || !commandSender.hasPermission("spawner.admin")) {
            return Collections.emptyList();
        }
        if (stringArray.length == 1) {
            return this.filter(List.of("give", "reload"), stringArray[0]);
        }
        if (stringArray.length == 2 && stringArray[0].equalsIgnoreCase("give")) {
            return this.filter(new ArrayList<String>(this.plugin.manager().typeNames()), stringArray[1]);
        }
        return Collections.emptyList();
    }

    private List<String> filter(List<String> list, String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        ArrayList<String> arrayList = new ArrayList<String>();
        for (String string3 : list) {
            if (!string3.toLowerCase(Locale.ROOT).startsWith(string2)) continue;
            arrayList.add(string3);
        }
        arrayList.sort(String.CASE_INSENSITIVE_ORDER);
        return arrayList;
    }
}

