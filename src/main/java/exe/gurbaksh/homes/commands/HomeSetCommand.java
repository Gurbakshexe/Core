package exe.gurbaksh.homes.commands;

import exe.gurbaksh.homes.gui.MainGUI;
import exe.gurbaksh.homes.Home;
import exe.gurbaksh.homes.manager.GUIManager;
import exe.gurbaksh.homes.manager.LangManager;
import java.util.Collections;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class HomeSetCommand
implements CommandExecutor,
TabCompleter {
    private final Home plugin;

    public HomeSetCommand(Home home) {
        this.plugin = home;
    }

    public static void bind(PluginCommand pluginCommand, Home home) {
        if (pluginCommand == null || home == null) {
            return;
        }
        HomeSetCommand homeSetCommand = new HomeSetCommand(home);
        pluginCommand.setExecutor((CommandExecutor)homeSetCommand);
        pluginCommand.setTabCompleter((TabCompleter)homeSetCommand);
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2;
        int n;
        String string3;
        LangManager langManager;
        MainGUI mainGUI;
        Player player;
        block12: {
            if (!(commandSender instanceof Player)) {
                commandSender.sendMessage("You can't do this!");
                return true;
            }
            player = (Player)commandSender;
            mainGUI = this.plugin.getMainGUI();
            GUIManager gUIManager = this.plugin.getGuiManager();
            langManager = this.plugin.getLangManager();
            int n2 = gUIManager.getHomeBedSlots().size();
            string3 = null;
            if (stringArray.length == 0) {
                n = HomeSetCommand.firstAvailable(mainGUI, player, n2);
                if (n == -1) {
                    langManager.sendMessage(player, "messages.invalid-home");
                    return true;
                }
            } else {
                string2 = stringArray[0];
                try {
                    n = Integer.parseInt(string2);
                    if (n < 1 || n > n2) {
                        langManager.sendMessage(player, "messages.invalid-home");
                        return true;
                    }
                }
                catch (NumberFormatException numberFormatException) {
                    string3 = string2;
                    if (string3.length() > 30) {
                        langManager.sendMessage(player, "messages.rename-too-long");
                        return true;
                    }
                    if (string3.matches(".*[&%$#@<>{}].*")) {
                        langManager.sendMessage(player, "messages.rename-invalid-chars");
                        return true;
                    }
                    n = HomeSetCommand.firstAvailable(mainGUI, player, n2);
                    if (n != -1) break block12;
                    langManager.sendMessage(player, "messages.invalid-home");
                    return true;
                }
            }
        }
        if (!mainGUI.canSetHome(player, n)) {
            langManager.sendPremiumRequired(player, "home" + n);
            return true;
        }
        Location homeLocation = player.getLocation();
        if (!mainGUI.canSetHomeAtLocation(player, homeLocation)) {
            return true;
        }
        mainGUI.setHome(player, n, homeLocation);
        if (string3 != null) {
            mainGUI.renameHome(player, n, string3);
        }
        langManager.sendHomeSet(player, n);
        return true;
    }

    private static int firstAvailable(MainGUI mainGUI, Player player, int n) {
        for (int i = 1; i <= n; ++i) {
            if (mainGUI.hasHome(player, i)) continue;
            return i;
        }
        return -1;
    }

    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        return Collections.emptyList();
    }
}

