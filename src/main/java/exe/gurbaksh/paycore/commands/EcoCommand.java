package exe.gurbaksh.paycore.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.paycore.manager.ConfigManager;
import exe.gurbaksh.paycore.manager.LangManager;
import exe.gurbaksh.paycore.manager.MoneyManager;
import java.util.ArrayList;
import java.util.List;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class EcoCommand
implements CommandExecutor,
TabCompleter {
    private final MoneyManager moneyManager;
    private final ConfigManager configManager;
    private final LangManager langManager;

    public EcoCommand(MoneyManager moneyManager, ConfigManager configManager, LangManager langManager) {
        this.moneyManager = moneyManager;
        this.configManager = configManager;
        this.langManager = langManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String operation;
        double amount;
        if (!sender.hasPermission("paycore.admin")) {
            sender.sendMessage(this.langManager.getNoPermission());
            return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("clear") && args[1].equalsIgnoreCase("all-players")) {
            List<String> allPlayerNames = this.moneyManager.getAllPlayerNames();
            double defaultBalance = this.configManager.getDefaultBalance();
            for (String playerName : allPlayerNames) {
                try {
                    OfflinePlayer target = Bukkit.getOfflinePlayer((String)playerName);
                    this.moneyManager.createPlayerAccount(target);
                    this.moneyManager.setBalance(target, defaultBalance);
                }
                catch (Exception target) { CoreLog.warn("EcoCommand", target); }
            }
            sender.sendMessage(this.langManager.getClearAllSuccess());
            return true;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("all")) {
            double amount2;
            String operation2 = args[0].toLowerCase();
            try {
                amount2 = this.moneyManager.parseNumber(args[2]);
            }
            catch (NumberFormatException e) {
                sender.sendMessage(this.langManager.getInvalidAmount());
                return true;
            }
            if (amount2 <= 0.0) {
                sender.sendMessage(this.langManager.getInvalidAmount());
                return true;
            }
            if (amount2 > 1.0E18) {
                sender.sendMessage(this.langManager.getInvalidAmount());
                return true;
            }
            List<String> allPlayerNames = this.moneyManager.getAllPlayerNames();
            int successCount = 0;
            for (String playerName : allPlayerNames) {
                try {
                    OfflinePlayer target = Bukkit.getOfflinePlayer((String)playerName);
                    this.moneyManager.createPlayerAccount(target);
                    if (operation2.equals("give")) {
                        if (!this.moneyManager.depositPlayer(target, amount2).transactionSuccess()) continue;
                    } else if (operation2.equals("take")) {
                        if (!this.moneyManager.withdrawPlayer(target, amount2).transactionSuccess()) continue;
                    } else {
                        sender.sendMessage(this.langManager.getEcoInvalidOperation());
                        return true;
                    }
                    ++successCount;
                }
                catch (Exception exception) { CoreLog.warn("EcoCommand", exception); }
            }
            if (operation2.equals("give")) {
                sender.sendMessage(this.langManager.getEcoGiveAll(this.moneyManager.format(amount2)));
            } else if (operation2.equals("take")) {
                sender.sendMessage(this.langManager.getEcoTakeAll(this.moneyManager.format(amount2)));
            }
            return true;
        }
        if (args.length < 3) {
            return true;
        }
        String targetName = args[1];
        OfflinePlayer target = null;
        Player onlinePlayer = Bukkit.getPlayer((String)targetName);
        if (onlinePlayer != null) {
            target = onlinePlayer;
        } else {
            target = Bukkit.getOfflinePlayer((String)targetName);
            this.moneyManager.createPlayerAccount((OfflinePlayer)target);
        }
        try {
            amount = this.moneyManager.parseNumber(args[2]);
        }
        catch (NumberFormatException e) {
            sender.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        if (amount <= -1.0) {
            sender.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        if (amount > 1.0E18) {
            sender.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        switch (operation = args[0].toLowerCase()) {
            case "give": {
                EconomyResponse giveResponse = this.moneyManager.depositPlayer((OfflinePlayer)target, amount);
                if (!giveResponse.transactionSuccess()) break;
                sender.sendMessage(this.langManager.getEcoGiveSuccess(this.moneyManager.format(amount), target.getName()));
                if (!target.isOnline() || target.getPlayer() == null) break;
                break;
            }
            case "take": {
                EconomyResponse takeResponse = this.moneyManager.withdrawPlayer((OfflinePlayer)target, amount);
                if (!takeResponse.transactionSuccess()) break;
                sender.sendMessage(this.langManager.getEcoTakeSuccess(this.moneyManager.format(amount), target.getName()));
                if (!target.isOnline() || target.getPlayer() == null) break;
                break;
            }
            case "set": {
                this.moneyManager.setBalance((OfflinePlayer)target, amount);
                sender.sendMessage(this.langManager.getEcoSetSuccess(this.moneyManager.format(amount), target.getName()));
                if (!target.isOnline() || target.getPlayer() == null) break;
                break;
            }
            default: {
                sender.sendMessage(this.langManager.getEcoInvalidOperation());
                return true;
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block8: {
            block9: {
                block10: {
                    block7: {
                        String[] operations;
                        completions = new ArrayList<String>();
                        if (!sender.hasPermission("paycore.admin")) {
                            return completions;
                        }
                        if (args.length != 1) break block7;
                        for (String op : operations = new String[]{"give", "take", "set", "clear"}) {
                            if (!op.startsWith(args[0].toLowerCase())) continue;
                            completions.add(op);
                        }
                        break block8;
                    }
                    if (args.length != 2) break block9;
                    if (!args[0].equalsIgnoreCase("clear")) break block10;
                    if (!"all-players".startsWith(args[1].toLowerCase())) break block8;
                    completions.add("all-players");
                    break block8;
                }
                String partialName = args[1].toLowerCase();
                if ("all".startsWith(partialName)) {
                    completions.add("all");
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.getName().toLowerCase().startsWith(partialName)) continue;
                    completions.add(player.getName());
                }
                List<String> offlinePlayerNames = this.moneyManager.getAllPlayerNames();
                for (String playerName : offlinePlayerNames) {
                    if (!playerName.toLowerCase().startsWith(partialName) || completions.contains(playerName)) continue;
                    completions.add(playerName);
                }
                break block8;
            }
            if (args.length == 3 && !args[0].equalsIgnoreCase("clear")) {
                String[] examples;
                String partialAmount = args[2].toLowerCase();
                for (String example : examples = new String[]{"100", "1k", "10k", "100k", "1m", "10m", "100m", "1b"}) {
                    if (!example.startsWith(partialAmount)) continue;
                    completions.add(example);
                }
            }
        }
        return completions;
    }
}

