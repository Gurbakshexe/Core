package exe.gurbaksh.crates.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.gui.CrateGUI;
import exe.gurbaksh.crates.gui.ItemEditorGUI;
import exe.gurbaksh.crates.manager.CrateManager;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class MainCommand
implements CommandExecutor,
TabCompleter {
    private final Crates plugin;

    public MainCommand(Crates plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean isConsole;
        boolean bl = isConsole = !(sender instanceof Player);
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            if (!isConsole) {
                this.plugin.getLangManager().sendHelp((Player)sender);
            }
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "reload": {
                if (isConsole || sender.hasPermission("crates.admin")) {
                    this.plugin.reload();
                    if (this.plugin.getHologramManager() != null) {
                        this.plugin.getHologramManager().reloadHolograms();
                    }
                    String BRIGHT_CYAN = "\u001b[96m";
                    String BRIGHT_RED = "\u001b[91m";
                    String RESET = "\u001b[0m";
                    this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUIS!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded Crates!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded Keys!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUI!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded Effects!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded Holograms!\u001b[0m");
                    this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                    if (isConsole) break;
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.reloaded", new Object[0]);
                    break;
                }
                if (isConsole) break;
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-permission", new Object[0]);
                break;
            }
            case "create": {
                if (!isConsole) {
                    Player player = (Player)sender;
                    if (!player.hasPermission("crates.admin")) {
                        this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                        return true;
                    }
                    if (args.length < 3 || !args[1].equalsIgnoreCase("crate")) {
                        this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc create crate <name>");
                        return true;
                    }
                    this.createCrate(player, args[2]);
                    break;
                }
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-only", new Object[0]);
                break;
            }
            case "remove": {
                if (!isConsole) {
                    Player player = (Player)sender;
                    if (!player.hasPermission("crates.admin")) {
                        this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                        return true;
                    }
                    if (args.length < 3 || !args[1].equalsIgnoreCase("crate")) {
                        this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc remove crate <name>");
                        return true;
                    }
                    this.removeCrate(player, args[2]);
                    break;
                }
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-only", new Object[0]);
                break;
            }
            case "bind": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 2) {
                    this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc bind <crate>");
                    return true;
                }
                this.bindCrate(player, args[1]);
                break;
            }
            case "unbind": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                this.unbindCrate(player);
                break;
            }
            case "view": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.view")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 2) {
                    this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc view <crate>");
                    return true;
                }
                this.viewCrate(player, args[1]);
                break;
            }
            case "givekey": {
                if (!isConsole && !sender.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 5) {
                    if (!isConsole) {
                        this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-usage", "usage", "/dc givekey <player> <crate> <type> <amount>");
                    }
                    return true;
                }
                this.giveKey(sender, args[1], args[2], args[3], args[4]);
                break;
            }
            case "takekey": {
                if (!isConsole && !sender.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 5) {
                    if (!isConsole) {
                        this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-usage", "usage", "/dc takekey <player> <crate> <type> <amount>");
                    }
                    return true;
                }
                this.takeKey(sender, args[1], args[2], args[3], args[4]);
                break;
            }
            case "keyclear": {
                if (!isConsole && !sender.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 4) {
                    if (!isConsole) {
                        this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-usage", "usage", "/dc keyclear <player> <crate> <type>");
                    }
                    return true;
                }
                this.keyClear(sender, args[1], args[2], args[3]);
                break;
            }
            case "keyall": {
                if (!isConsole && !sender.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 4) {
                    if (!isConsole) {
                        this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-usage", "usage", "/dc keyall <crate> <type> <amount>");
                    }
                    return true;
                }
                this.keyAll(sender, args[1], args[2], args[3]);
                break;
            }
            case "seteffect": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 3) {
                    this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc seteffect <crate> <choose/nowait/rolling>");
                    return true;
                }
                this.setEffect(player, args[1], args[2]);
                break;
            }
            case "removeeffect": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 3) {
                    this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc removeeffect <crate> <effect/all>");
                    return true;
                }
                this.removeEffect(player, args[1], args[2]);
                break;
            }
            case "itemeditor": 
            case "edit": {
                if (isConsole) break;
                Player player = (Player)sender;
                if (!player.hasPermission("crates.admin")) {
                    this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                    return true;
                }
                if (args.length < 2) {
                    this.plugin.getLangManager().sendMessage(player, "messages.invalid-usage", "usage", "/dc itemeditor <crate>");
                    return true;
                }
                this.openItemEditor(player, args[1]);
                break;
            }
            case "list": {
                if (!isConsole) {
                    this.listCrates((Player)sender);
                    break;
                }
                this.listCratesConsole(sender);
                break;
            }
            case "cleanup": 
            case "clean": 
            case "clearholograms": 
            case "ch": {
                if (!isConsole) {
                    Player player = (Player)sender;
                    if (!player.hasPermission("crates.admin")) {
                        this.plugin.getLangManager().sendMessage(player, "messages.no-permission", new Object[0]);
                        return true;
                    }
                    if (this.plugin.getHologramManager() == null) break;
                    this.plugin.getHologramManager().removeAllHologramEntities();
                    this.plugin.getHologramManager().spawnAllHolograms();
                    break;
                }
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-only", new Object[0]);
                break;
            }
            default: {
                if (isConsole) break;
                this.plugin.getLangManager().sendHelp((Player)sender);
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            ArrayList<String> subCommands = new ArrayList<String>();
            subCommands.add("help");
            subCommands.add("reload");
            subCommands.add("create");
            subCommands.add("remove");
            subCommands.add("bind");
            subCommands.add("unbind");
            subCommands.add("view");
            subCommands.add("givekey");
            subCommands.add("takekey");
            subCommands.add("keyclear");
            subCommands.add("keyall");
            subCommands.add("seteffect");
            subCommands.add("removeeffect");
            subCommands.add("itemeditor");
            subCommands.add("edit");
            subCommands.add("list");
            subCommands.add("cleanup");
            subCommands.add("clean");
            subCommands.add("clearholograms");
            subCommands.add("ch");
            if (sender instanceof Player && !sender.hasPermission("crates.admin")) {
                subCommands.remove("reload");
                subCommands.remove("create");
                subCommands.remove("remove");
                subCommands.remove("bind");
                subCommands.remove("unbind");
                subCommands.remove("givekey");
                subCommands.remove("takekey");
                subCommands.remove("keyclear");
                subCommands.remove("keyall");
                subCommands.remove("seteffect");
                subCommands.remove("removeeffect");
                subCommands.remove("itemeditor");
                subCommands.remove("edit");
                subCommands.remove("cleanup");
                subCommands.remove("clean");
                subCommands.remove("clearholograms");
                subCommands.remove("ch");
            }
            completions = this.filterCompletions(subCommands, args[0]);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "create": 
                case "remove": {
                    completions = this.filterCompletions(Arrays.asList("crate"), args[1]);
                    break;
                }
                case "bind": 
                case "seteffect": 
                case "removeeffect": 
                case "itemeditor": 
                case "edit": 
                case "view": 
                case "keyall": {
                    completions = new ArrayList<String>(this.plugin.getCrateManager().getAllCrates().keySet());
                    completions = this.filterCompletions(completions, args[1]);
                    break;
                }
                case "givekey": 
                case "takekey": 
                case "keyclear": {
                    completions = Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
                    completions = this.filterCompletions(completions, args[1]);
                }
            }
        } else if (args.length == 3) {
            switch (args[0].toLowerCase()) {
                case "create": 
                case "remove": {
                    if (!args[1].equalsIgnoreCase("crate")) break;
                    completions = new ArrayList<String>(this.plugin.getCrateManager().getAllCrates().keySet());
                    completions = this.filterCompletions(completions, args[2]);
                    break;
                }
                case "givekey": 
                case "takekey": {
                    completions = new ArrayList<String>(this.plugin.getCrateManager().getAllCrates().keySet());
                    completions = this.filterCompletions(completions, args[2]);
                    break;
                }
                case "keyall": {
                    completions = this.filterCompletions(Arrays.asList("virtual", "physical"), args[2]);
                    break;
                }
                case "keyclear": {
                    completions = new ArrayList<String>(this.plugin.getCrateManager().getAllCrates().keySet());
                    completions.add("all");
                    completions = this.filterCompletions(completions, args[2]);
                    break;
                }
                case "seteffect": {
                    completions = this.filterCompletions(Arrays.asList("choose", "nowait", "rolling"), args[2]);
                    break;
                }
                case "removeeffect": {
                    completions = this.filterCompletions(Arrays.asList("all"), args[2]);
                }
            }
        } else if (args.length == 4) {
            switch (args[0].toLowerCase()) {
                case "givekey": 
                case "takekey": {
                    completions = this.filterCompletions(Arrays.asList("virtual", "physical"), args[3]);
                    break;
                }
                case "keyall": {
                    completions = this.filterCompletions(Arrays.asList("1", "16", "32", "64"), args[3]);
                    break;
                }
                case "keyclear": {
                    completions = this.filterCompletions(Arrays.asList("virtual", "physical", "all"), args[3]);
                }
            }
        } else if (args.length == 5) {
            switch (args[0].toLowerCase()) {
                case "givekey": 
                case "takekey": {
                    completions = this.filterCompletions(Arrays.asList("1", "16", "32", "64", "all"), args[4]);
                }
            }
        }
        return completions;
    }

    private List<String> filterCompletions(List<String> suggestions, String input) {
        if (input == null || input.isEmpty()) {
            return suggestions;
        }
        return suggestions.stream().filter(s -> s.toLowerCase().startsWith(input.toLowerCase())).collect(Collectors.toList());
    }

    private void viewCrate(Player player, String crateName) {
        CrateManager.CrateData crate = this.plugin.getCrateManager().getCrate(crateName);
        if (crate == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        new CrateGUI(this.plugin, crate, player).open();
    }

    private void bindCrate(Player player, String crateName) {
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null || targetBlock.getType() == Material.AIR) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-block", new Object[0]);
            return;
        }
        if (this.plugin.getCrateManager().getCrate(crateName) == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        Location loc = targetBlock.getLocation();
        this.plugin.getDataManager().saveCrateLocation(loc, crateName);
        this.plugin.getLangManager().sendMessage(player, "messages.bind", "crate", crateName);
    }

    private void unbindCrate(Player player) {
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null || targetBlock.getType() == Material.AIR) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-block", new Object[0]);
            return;
        }
        Location loc = targetBlock.getLocation();
        String crateName = this.plugin.getDataManager().getCrateAtLocation(loc);
        if (crateName == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.no-crate-bind", new Object[0]);
            return;
        }
        this.plugin.getDataManager().removeCrateLocation(loc);
        this.plugin.getLangManager().sendMessage(player, "messages.unbind", "crate", crateName);
    }

    private void giveKey(CommandSender sender, String targetName, String crateName, String type, String amountStr) {
        int amount;
        if (this.plugin.getCrateManager().getCrate(crateName) == null) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.crate-not-found", "crate", crateName);
            }
            return;
        }
        try {
            amount = Integer.parseInt(amountStr);
            if (amount <= 0) {
                throw new NumberFormatException();
            }
        }
        catch (NumberFormatException e) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-amount", new Object[0]);
            }
            return;
        }
        Player target = Bukkit.getPlayer((String)targetName);
        if (target != null && target.isOnline()) {
            if (type.equalsIgnoreCase("physical")) {
                this.plugin.getKeyManager().giveKey(target, crateName, amount);
            } else {
                this.plugin.getKeyManager().giveVirtualKey(target, crateName, amount);
            }
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.given-keys", "amount", amount, "crate", crateName, "target", target.getName());
            }
        } else {
            UUID targetUUID = this.getPlayerUUID(targetName);
            if (targetUUID == null) {
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-not-found", new Object[0]);
                }
                return;
            }
            if (type.equalsIgnoreCase("physical")) {
                this.plugin.getDataManager().addVirtualKey(targetUUID, crateName, amount);
            } else {
                this.plugin.getDataManager().addVirtualKey(targetUUID, crateName, amount);
            }
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.given-keys", "amount", amount, "crate", crateName, "target", targetName);
            }
        }
    }

    private UUID getPlayerUUID(String playerName) {
        Player online = Bukkit.getPlayer((String)playerName);
        if (online != null) {
            return online.getUniqueId();
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer((String)playerName);
        if (offline != null && offline.hasPlayedBefore()) {
            return offline.getUniqueId();
        }
        return null;
    }

    private void takeKey(CommandSender sender, String targetName, String crateName, String type, String amountStr) {
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-not-found", new Object[0]);
            }
            return;
        }
        boolean all = amountStr.equalsIgnoreCase("all");
        int amount = all ? -1 : Integer.parseInt(amountStr);
        int removed = 0;
        if (type.equalsIgnoreCase("physical")) {
            removed = this.plugin.getKeyManager().takePhysicalKey(target, crateName, amount);
            if (sender instanceof Player) {
                if (all) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", crateName);
                } else {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-keys", "amount", removed, "crate", crateName);
                }
            }
        } else if (type.equalsIgnoreCase("virtual")) {
            if (all) {
                int count = this.plugin.getKeyManager().getVirtualKeyCount(target, crateName);
                this.plugin.getKeyManager().clearVirtualKeys(target, crateName);
                removed = count;
            } else {
                int currentCount = this.plugin.getKeyManager().getVirtualKeyCount(target, crateName);
                int toRemove = Math.min(amount, currentCount);
                for (int i = 0; i < toRemove; ++i) {
                    this.plugin.getKeyManager().useVirtualKey(target, crateName);
                }
                removed = toRemove;
            }
            if (sender instanceof Player) {
                if (all) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", crateName + " (virtual)");
                } else {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-keys", "amount", removed, "crate", crateName + " (virtual)");
                }
            }
        } else {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-type", new Object[0]);
            }
            return;
        }
    }

    private void keyClear(CommandSender sender, String targetName, String crateName, String type) {
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.player-not-found", new Object[0]);
            }
            return;
        }
        if (type.equalsIgnoreCase("physical")) {
            if (crateName.equalsIgnoreCase("all")) {
                int removed = this.plugin.getKeyManager().clearAllPhysicalKeys(target);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", "all");
                }
            } else {
                int removed = this.plugin.getKeyManager().clearPhysicalKeys(target, crateName);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", crateName);
                }
            }
        } else if (type.equalsIgnoreCase("virtual")) {
            if (crateName.equalsIgnoreCase("all")) {
                this.plugin.getKeyManager().clearAllVirtualKeys(target);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", "virtual");
                }
            } else {
                this.plugin.getKeyManager().clearVirtualKeys(target, crateName);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", crateName + " virtual");
                }
            }
        } else if (type.equalsIgnoreCase("all")) {
            if (crateName.equalsIgnoreCase("all")) {
                int removed = this.plugin.getKeyManager().clearAllPhysicalKeys(target);
                this.plugin.getKeyManager().clearAllVirtualKeys(target);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", "all keys");
                }
            } else {
                int removed = this.plugin.getKeyManager().clearPhysicalKeys(target, crateName);
                this.plugin.getKeyManager().clearVirtualKeys(target, crateName);
                if (sender instanceof Player) {
                    this.plugin.getLangManager().sendMessage((Player)sender, "messages.removed-all-keys", "crate", crateName);
                }
            }
        }
    }

    private void keyAll(CommandSender sender, String crateName, String type, String amountStr) {
        String typeDisplay;
        int amount;
        if (this.plugin.getCrateManager().getCrate(crateName) == null) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.crate-not-found", "crate", crateName);
            }
            return;
        }
        try {
            amount = Integer.parseInt(amountStr);
            if (amount <= 0) {
                throw new NumberFormatException();
            }
        }
        catch (NumberFormatException e) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-amount", new Object[0]);
            }
            return;
        }
        if (!type.equalsIgnoreCase("physical") && !type.equalsIgnoreCase("virtual")) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.invalid-type", new Object[0]);
            }
            return;
        }
        Collection onlinePlayers = Bukkit.getOnlinePlayers();
        if (onlinePlayers.isEmpty()) {
            if (sender instanceof Player) {
                this.plugin.getLangManager().sendMessage((Player)sender, "messages.no-players-online", new Object[0]);
            }
            return;
        }
        int playersReceived = 0;
        int totalKeysGiven = 0;
        for (Player target : (Iterable<Player>)(Iterable<?>)onlinePlayers) {
            if (type.equalsIgnoreCase("physical")) {
                this.plugin.getKeyManager().giveKey(target, crateName, amount);
            } else {
                this.plugin.getKeyManager().giveVirtualKey(target, crateName, amount);
            }
            ++playersReceived;
            totalKeysGiven += amount;
        }
        String string = typeDisplay = type.equalsIgnoreCase("physical") ? "physical" : "virtual";
        if (sender instanceof Player) {
            this.plugin.getLangManager().sendMessage((Player)sender, "messages.keyall-success", "amount", totalKeysGiven, "crate", crateName, "type", typeDisplay, "players", playersReceived);
        }
    }

    private void createCrate(Player player, String crateName) {
        if (this.plugin.getCrateManager().getCrate(crateName) != null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-already-exists", "crate", crateName);
            return;
        }
        File cratesDir = new File(this.plugin.getDataFolder(), "crates");
        if (!cratesDir.exists()) {
            cratesDir.mkdirs();
        }
        File crateFile = new File(cratesDir, crateName.toLowerCase() + ".yml");
        YamlConfiguration crateConfig = new YamlConfiguration();
        String rootKey = crateName.toLowerCase() + "-crate";
        crateConfig.set(rootKey + ".inventory.name", (Object)("&8" + crateName + " \u1d04\u0280\u1d00\u1d1b\u1d07"));
        crateConfig.set(rootKey + ".inventory.rows", (Object)3);
        crateConfig.set(rootKey + ".inventory.effect", (Object)"CHOOSE");
        crateConfig.set(rootKey + ".inventory.filler-item.enable", (Object)true);
        crateConfig.set(rootKey + ".inventory.filler-item.material", (Object)"BLACK_STAINED_GLASS_PANE");
        crateConfig.set(rootKey + ".inventory.filler-item.name", (Object)" ");
        crateConfig.set(rootKey + ".rewards.1.slot", (Object)13);
        crateConfig.set(rootKey + ".rewards.1.icon.material", (Object)"DIAMOND");
        crateConfig.set(rootKey + ".rewards.1.icon.name", (Object)"&fExample Reward");
        crateConfig.set(rootKey + ".rewards.1.icon.lore", Arrays.asList("&7/dc edit"));
        crateConfig.set(rootKey + ".rewards.1.chance", (Object)"100%");
        try {
            crateConfig.save(crateFile);
        }
        catch (Exception e) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-create-failed", "crate", crateName);
            CoreLog.error("MainCommand", e);
            return;
        }
        File keysDir = new File(this.plugin.getDataFolder(), "keys");
        if (!keysDir.exists()) {
            keysDir.mkdirs();
        }
        File keyFile = new File(keysDir, crateName.toLowerCase() + "-key.yml");
        YamlConfiguration keyConfig = new YamlConfiguration();
        keyConfig.set("key.item", (Object)"TRIPWIRE_HOOK");
        keyConfig.set("key.name", (Object)("&f" + crateName + " \u1d04\u0280\u1d00\u1d1b\u1d07 \u1d0b\u1d07\u028f"));
        keyConfig.set("key.lore", Arrays.asList("&f\u25cf &7Redeem at spawn!", "&f\u25cf &7Buy keys in &f&n/shop"));
        try {
            keyConfig.save(keyFile);
        }
        catch (Exception e) {
            this.plugin.getLangManager().sendMessage(player, "messages.key-create-failed", "crate", crateName);
            CoreLog.error("MainCommand", e);
            return;
        }
        this.plugin.getCrateManager().loadAllCrates();
        this.plugin.getKeyManager().loadAllKeys();
        this.plugin.getLangManager().sendMessage(player, "messages.crate-created", "crate", crateName);
    }

    private void removeCrate(Player player, String crateName) {
        File keyFile;
        if (this.plugin.getCrateManager().getCrate(crateName) == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        boolean success = true;
        File crateFile = new File(this.plugin.getDataFolder(), "crates/" + crateName.toLowerCase() + ".yml");
        if (crateFile.exists() && !crateFile.delete()) {
            success = false;
            this.plugin.getLangManager().sendMessage(player, "messages.crate-delete-failed", "crate", crateName);
        }
        if ((keyFile = new File(this.plugin.getDataFolder(), "keys/" + crateName.toLowerCase() + "-key.yml")).exists() && !keyFile.delete()) {
            success = false;
            this.plugin.getLangManager().sendMessage(player, "messages.key-delete-failed", "crate", crateName);
        }
        Map<Location, String> boundCrates = this.plugin.getDataManager().getAllBoundCrates();
        for (Map.Entry<Location, String> entry : boundCrates.entrySet()) {
            if (!entry.getValue().equalsIgnoreCase(crateName)) continue;
            this.plugin.getDataManager().removeCrateLocation(entry.getKey());
        }
        this.plugin.getDataManager().removeCrateEffect(crateName);
        try {
            Connection conn = this.plugin.getDataManager().getConnection();
            String sql = "DELETE FROM virtual_keys WHERE crate_name = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, crateName.toLowerCase());
            pstmt.executeUpdate();
            pstmt.close();
        }
        catch (Exception exception) { CoreLog.warn("MainCommand", exception); }
        this.plugin.getCrateManager().loadAllCrates();
        this.plugin.getKeyManager().loadAllKeys();
        if (success) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-removed", "crate", crateName);
        } else {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-remove-partial", "crate", crateName);
        }
    }

    private void setEffect(Player player, String crateName, String effect) {
        if (this.plugin.getCrateManager().getCrate(crateName) == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        if (!(effect.equalsIgnoreCase("choose") || effect.equalsIgnoreCase("nowait") || effect.equalsIgnoreCase("rolling"))) {
            this.plugin.getLangManager().sendMessage(player, "messages.invalid-effect", new Object[0]);
            return;
        }
        if (!effect.equalsIgnoreCase("rolling")) {
            if (!this.plugin.getEffectManager().hasEffect(effect.toLowerCase())) {
                this.plugin.getLangManager().sendMessage(player, "messages.effect-not-found", "effect", effect);
                return;
            }
        } else if (!this.plugin.getEffectManager().hasRollingEffect(effect.toLowerCase())) {
            this.plugin.getLangManager().sendMessage(player, "messages.effect-not-found", "effect", effect);
            return;
        }
        this.plugin.getCrateManager().setCrateEffect(crateName, effect);
        this.plugin.getLangManager().sendMessage(player, "messages.effect-set", "effect", effect.toUpperCase(), "crate", crateName);
    }

    private void removeEffect(Player player, String crateName, String effect) {
        if (effect.equalsIgnoreCase("all")) {
            this.plugin.getCrateManager().removeCrateEffect(crateName);
            this.plugin.getLangManager().sendMessage(player, "messages.effect-removed", "crate", crateName);
        } else {
            this.plugin.getLangManager().sendMessage(player, "messages.invalid-effect", new Object[0]);
        }
    }

    private void openItemEditor(Player player, String crateName) {
        CrateManager.CrateData crate = this.plugin.getCrateManager().getCrate(crateName);
        if (crate == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        new ItemEditorGUI(this.plugin, crate, player).open();
    }

    private void listCrates(Player player) {
        StringBuilder cratesList = new StringBuilder();
        for (String name : this.plugin.getCrateManager().getAllCrates().keySet()) {
            if (cratesList.length() > 0) {
                cratesList.append(", ");
            }
            cratesList.append(name);
        }
        String effect = "CHOOSE/NOWAIT/ROLLING";
        this.plugin.getLangManager().sendList(player, cratesList.toString(), effect);
    }

    private void listCratesConsole(CommandSender sender) {
        StringBuilder cratesList = new StringBuilder();
        for (String name : this.plugin.getCrateManager().getAllCrates().keySet()) {
            if (cratesList.length() > 0) {
                cratesList.append(", ");
            }
            cratesList.append(name);
        }
    }

    public String getCrateAtLocation(Location location) {
        return this.plugin.getDataManager().getCrateAtLocation(location);
    }
}

