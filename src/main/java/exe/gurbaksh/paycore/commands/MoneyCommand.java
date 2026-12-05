package exe.gurbaksh.paycore.commands;

import exe.gurbaksh.paycore.Manager.ConfigManager;
import exe.gurbaksh.paycore.Manager.LangManager;
import exe.gurbaksh.paycore.Manager.MoneyManager;
import java.util.ArrayList;
import java.util.List;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class MoneyCommand
implements CommandExecutor,
TabCompleter {
    private final MoneyManager moneyManager;
    private final ConfigManager configManager;
    private final LangManager langManager;

    public MoneyCommand(MoneyManager moneyManager, ConfigManager configManager, LangManager langManager) {
        this.moneyManager = moneyManager;
        this.configManager = configManager;
        this.langManager = langManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.langManager.getPlayerOnly());
                return true;
            }
            Player player = (Player)sender;
            double balance = this.moneyManager.getBalance(player);
            String chatMessage = this.langManager.getMoneyBalanceSelf(this.moneyManager.formatDetailed(balance));
            sender.sendMessage(chatMessage);
            String actionMessage = this.langManager.getMoneyBalanceSelfActionBar(this.moneyManager.formatDetailed(balance));
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)actionMessage));
            return true;
        }
        String targetName = args[0];
        if (!sender.hasPermission("paycore.bal.other") && !sender.hasPermission("paycore.admin")) {
            sender.sendMessage(this.langManager.getNoPermission());
            return true;
        }
        Player target = null;
        double balance = 0.0;
        boolean found = false;
        Player onlineTarget = Bukkit.getPlayer((String)targetName);
        if (onlineTarget != null) {
            target = onlineTarget;
            balance = this.moneyManager.getBalance(onlineTarget);
            found = true;
        } else if (this.moneyManager.hasAccount(targetName)) {
            balance = this.moneyManager.getBalanceByName(targetName);
            found = true;
            String chatMessage = this.langManager.getMoneyBalanceOther(targetName, this.moneyManager.formatDetailed(balance));
            sender.sendMessage(chatMessage);
            if (sender instanceof Player) {
                Player senderPlayer = (Player)sender;
                String actionMessage = this.langManager.getMoneyBalanceOtherActionBar(targetName, this.moneyManager.formatDetailed(balance));
                senderPlayer.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)actionMessage));
            }
            return true;
        }
        if (!found) {
            sender.sendMessage(this.langManager.getPlayerNotFound());
            return true;
        }
        if (target != null) {
            String chatMessage = this.langManager.getMoneyBalanceOther(target.getName(), this.moneyManager.formatDetailed(balance));
            sender.sendMessage(chatMessage);
            if (sender instanceof Player) {
                Player senderPlayer = (Player)sender;
                String actionMessage = this.langManager.getMoneyBalanceOtherActionBar(target.getName(), this.moneyManager.formatDetailed(balance));
                senderPlayer.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)actionMessage));
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && (sender.hasPermission("paycore.bal.other") || sender.hasPermission("paycore.admin"))) {
            String partialName = args[0].toLowerCase();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.getName().toLowerCase().startsWith(partialName)) continue;
                completions.add(player.getName());
            }
            List<String> offlinePlayerNames = this.moneyManager.getAllPlayerNames();
            for (String playerName : offlinePlayerNames) {
                if (!playerName.toLowerCase().startsWith(partialName) || completions.contains(playerName)) continue;
                completions.add(playerName);
            }
        }
        return completions;
    }
}

