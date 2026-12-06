package exe.gurbaksh.homes.commands;

import exe.gurbaksh.homes.Home;
import exe.gurbaksh.homes.manager.GUIManager;
import exe.gurbaksh.homes.manager.LangManager;
import exe.gurbaksh.homes.manager.SoundManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class HomeCommand
implements CommandExecutor,
TabCompleter {
    private final Home plugin;
    private final LangManager langManager;
    private final SoundManager soundManager;
    private final GUIManager guiManager;

    public HomeCommand(Home plugin, LangManager langManager, SoundManager soundManager, GUIManager guiManager) {
        this.plugin = plugin;
        this.langManager = langManager;
        this.soundManager = soundManager;
        this.guiManager = guiManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("You can't do this!");
            return true;
        }
        Player player = (Player)sender;
        String cmdName = command.getName().toLowerCase();
        if (cmdName.equals("home")) {
            if (args.length == 0) {
                this.plugin.getMainGUI().openHomeGUI(player);
                return true;
            }
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                this.handleReload(sender);
                return true;
            }
            if (args.length >= 3 && args[0].equalsIgnoreCase("rename")) {
                StringBuilder nameBuilder = new StringBuilder();
                for (int i = 2; i < args.length; ++i) {
                    if (nameBuilder.length() > 0) {
                        nameBuilder.append(" ");
                    }
                    nameBuilder.append(args[i]);
                }
                String newName = nameBuilder.toString();
                this.handleRename(player, args[1], newName);
                return true;
            }
            if (args.length >= 2 && args[0].equalsIgnoreCase("admin")) {
                this.handleAdmin(player, args[1]);
                return true;
            }
            try {
                int homeNumber = Integer.parseInt(args[0]);
                this.handleTeleportHome(player, homeNumber);
                return true;
            }
            catch (NumberFormatException e) {
                this.sendCommandUsage(sender);
                return true;
            }
        }
        if (cmdName.equals("sethome")) {
            int homeNumber = 1;
            if (args.length >= 1) {
                try {
                    homeNumber = Integer.parseInt(args[0]);
                }
                catch (NumberFormatException e) {
                    this.langManager.sendMessage(player, "messages.invalid-home");
                    return true;
                }
            }
            int maxHomes = this.guiManager.getHomeBedSlots().size();
            if (homeNumber < 1 || homeNumber > maxHomes) {
                this.langManager.sendMessage(player, "messages.invalid-home");
                return true;
            }
            if (!this.plugin.getMainGUI().canSetHome(player, homeNumber)) {
                this.langManager.sendPremiumRequired(player, "home.limit." + homeNumber);
                return true;
            }
            Location location = player.getLocation();
            if (!this.plugin.getMainGUI().canSetHomeAtLocation(player, location)) {
                return true;
            }
            this.plugin.getMainGUI().setHome(player, homeNumber, location);
            this.langManager.sendHomeSet(player, homeNumber);
            return true;
        }
        if (cmdName.equals("delhome")) {
            int homeNumber = 1;
            if (args.length >= 1) {
                try {
                    homeNumber = Integer.parseInt(args[0]);
                }
                catch (NumberFormatException e) {
                    this.langManager.sendMessage(player, "messages.invalid-home");
                    return true;
                }
            }
            int maxHomes = this.guiManager.getHomeBedSlots().size();
            if (homeNumber < 1 || homeNumber > maxHomes) {
                this.langManager.sendMessage(player, "messages.invalid-home");
                return true;
            }
            if (!this.plugin.getMainGUI().hasHome(player, homeNumber)) {
                this.langManager.sendMessage(player, "messages.invalid-home");
                return true;
            }
            this.plugin.getMainGUI().deleteHome(player, homeNumber);
            this.langManager.sendHomeDeleted(player, homeNumber);
            return true;
        }
        return false;
    }

    private void handleRename(Player player, String homeNumberStr, String newName) {
        int homeNumber;
        try {
            homeNumber = Integer.parseInt(homeNumberStr);
        }
        catch (NumberFormatException e) {
            this.langManager.sendMessage(player, "messages.invalid-home");
            return;
        }
        if (!this.plugin.getMainGUI().hasHome(player, homeNumber)) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("home", String.valueOf(homeNumber));
            this.langManager.sendMessage(player, "messages.invalid-home", placeholders);
            return;
        }
        if (newName.length() > 30) {
            this.langManager.sendMessage(player, "messages.rename-too-long");
            return;
        }
        if (newName.matches(".*[&%$#@<>{}].*")) {
            this.langManager.sendMessage(player, "messages.rename-invalid-chars");
            return;
        }
        this.plugin.getMainGUI().renameHome(player, homeNumber, newName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("home", String.valueOf(homeNumber));
        placeholders.put("name", newName);
        this.langManager.sendMessage(player, "messages.rename-success", placeholders);
        this.soundManager.playClick(player);
    }

    private void handleAdmin(Player admin, String targetName) {
        if (!admin.hasPermission("home.others")) {
            this.langManager.sendNoPermission(admin);
            this.soundManager.playNoPermission(admin);
            return;
        }
        Player target = Bukkit.getPlayer((String)targetName);
        if (target != null) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("player", target.getName());
            this.langManager.sendMessage(admin, "messages.opening-others-gui", placeholders);
            this.plugin.getMainGUI().openHomeGUI(target, admin);
        } else {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("player", targetName);
            this.langManager.sendMessage(admin, "messages.opening-others-gui", placeholders);
            HashMap<Integer, Location> offlineHomes = this.plugin.getDataManager().loadPlayerDataByName(targetName);
            if (offlineHomes == null || offlineHomes.isEmpty()) {
                HashMap<String, String> errorPlaceholders = new HashMap<String, String>();
                errorPlaceholders.put("player", targetName);
                this.langManager.sendMessage(admin, "messages.player-not-found", errorPlaceholders);
                return;
            }
            HashMap<Integer, String> offlineNames = this.plugin.getDataManager().loadHomeNamesByName(targetName);
            this.plugin.getMainGUI().setTempOfflineData(admin, targetName, offlineHomes, offlineNames);
            this.plugin.getMainGUI().openOfflineHomeGUI(admin, targetName);
        }
    }

    private void handleTeleportHome(Player player, int homeNumber) {
        int maxHomes = this.guiManager.getHomeBedSlots().size();
        if (homeNumber < 1 || homeNumber > maxHomes) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("home", String.valueOf(homeNumber));
            this.langManager.sendMessage(player, "messages.invalid-home", placeholders);
            return;
        }
        if (!this.plugin.getMainGUI().hasHome(player, homeNumber)) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("home", String.valueOf(homeNumber));
            this.langManager.sendMessage(player, "messages.invalid-home", placeholders);
            return;
        }
        if (!this.plugin.getMainGUI().canSetHome(player, homeNumber)) {
            this.langManager.sendPremiumRequired(player, "home.limit." + homeNumber);
            return;
        }
        if (this.plugin.getMainGUI().isTeleporting(player)) {
            this.langManager.sendAlreadyTeleporting(player);
            return;
        }
        this.plugin.getMainGUI().handleHomeBedClick(player, player, homeNumber);
    }

    private void sendCommandUsage(CommandSender sender) {
        if (sender instanceof Player) {
            Player player = (Player)sender;
            this.langManager.sendMessage(player, "command-usage");
            if (player.hasPermission("home.reload")) {
                this.langManager.sendMessage(player, "command-usage-admin");
            }
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("home.reload")) {
            if (sender instanceof Player) {
                this.langManager.sendNoPermission((Player)sender);
                this.soundManager.playNoPermission((Player)sender);
            }
            return;
        }
        try {
            this.plugin.reloadConfig();
            this.langManager.reloadLangConfig();
            this.guiManager.reloadGUIConfigs();
            this.plugin.getDataManager().reloadData();
            this.plugin.getMainGUI().loadBlockedConfig();
            if (sender instanceof Player) {
                Player player = (Player)sender;
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUI!\u001b[0m");
                this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                this.langManager.sendReloadSuccess(player);
                this.soundManager.playReloadSuccess(player);
            }
        }
        catch (Exception e) {
            if (sender instanceof Player) {
                // empty if block
            }
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block14: {
            String cmdName;
            block12: {
                block16: {
                    block15: {
                        block13: {
                            completions = new ArrayList<String>();
                            cmdName = command.getName().toLowerCase();
                            if (!cmdName.equals("home")) break block12;
                            if (args.length != 1) break block13;
                            if ("rename".startsWith(args[0].toLowerCase())) {
                                completions.add("rename");
                            }
                            if (sender.hasPermission("home.reload") && "reload".startsWith(args[0].toLowerCase())) {
                                completions.add("reload");
                            }
                            if (sender.hasPermission("home.others") && "admin".startsWith(args[0].toLowerCase())) {
                                completions.add("admin");
                            }
                            if (sender instanceof Player) {
                                Player player = (Player)sender;
                                int maxHomes = this.guiManager.getHomeBedSlots().size();
                                for (int i = 1; i <= maxHomes; ++i) {
                                    String num;
                                    if (!this.plugin.getMainGUI().hasHome(player, i) || !(num = String.valueOf(i)).startsWith(args[0])) continue;
                                    completions.add(num);
                                }
                            } else {
                                int maxHomes = this.guiManager.getHomeBedSlots().size();
                                for (int i = 1; i <= maxHomes; ++i) {
                                    String num = String.valueOf(i);
                                    if (!num.startsWith(args[0])) continue;
                                    completions.add(num);
                                }
                            }
                            break block14;
                        }
                        if (args.length != 2 || !args[0].equalsIgnoreCase("rename")) break block15;
                        if (!(sender instanceof Player)) break block14;
                        Player player = (Player)sender;
                        int maxHomes = this.guiManager.getHomeBedSlots().size();
                        for (int i = 1; i <= maxHomes; ++i) {
                            String num;
                            if (!this.plugin.getMainGUI().hasHome(player, i) || !(num = String.valueOf(i)).startsWith(args[1])) continue;
                            completions.add(num);
                        }
                        break block14;
                    }
                    if (args.length < 3 || !args[0].equalsIgnoreCase("rename")) break block16;
                    completions.add("<name>");
                    break block14;
                }
                if (args.length != 2 || !args[0].equalsIgnoreCase("admin") || !sender.hasPermission("home.others")) break block14;
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (!onlinePlayer.getName().toLowerCase().startsWith(args[1].toLowerCase())) continue;
                    completions.add(onlinePlayer.getName());
                }
                List<String> offlinePlayers = this.plugin.getDataManager().getAllPlayersWithHomes();
                for (String offlineName : offlinePlayers) {
                    if (!offlineName.toLowerCase().startsWith(args[1].toLowerCase()) || completions.contains(offlineName)) continue;
                    completions.add(offlineName);
                }
                break block14;
            }
            if ((cmdName.equals("sethome") || cmdName.equals("delhome")) && args.length == 1) {
                int maxHomes = this.guiManager.getHomeBedSlots().size();
                for (int i = 1; i <= maxHomes; ++i) {
                    String num = String.valueOf(i);
                    if (!num.startsWith(args[0])) continue;
                    completions.add(num);
                }
            }
        }
        return completions;
    }
}

