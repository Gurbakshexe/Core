package exe.gurbaksh.paycore.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.paycore.manager.ConfigManager;
import exe.gurbaksh.paycore.manager.LangManager;
import exe.gurbaksh.paycore.manager.MoneyManager;
import exe.gurbaksh.paycore.manager.PayGuiToggleManager;
import exe.gurbaksh.paycore.manager.PayToggleManager;
import exe.gurbaksh.paycore.manager.SoundManager;
import exe.gurbaksh.paycore.Paycore;
import exe.gurbaksh.paycore.gui.PayConfirmGUI;
import java.util.ArrayList;
import java.util.List;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class PayCommand
implements CommandExecutor,
TabCompleter {
    private final Paycore plugin;
    private final MoneyManager moneyManager;
    private final ConfigManager configManager;
    private final LangManager langManager;
    private final PayToggleManager payToggleManager;
    private final PayConfirmGUI payConfirmGUI;
    private final PayGuiToggleManager payGuiToggleManager;
    private final SoundManager soundManager;

    public PayCommand(Paycore plugin, MoneyManager moneyManager, ConfigManager configManager, LangManager langManager, PayToggleManager payToggleManager, PayConfirmGUI payConfirmGUI, PayGuiToggleManager payGuiToggleManager, SoundManager soundManager) {
        this.plugin = plugin;
        this.moneyManager = moneyManager;
        this.configManager = configManager;
        this.langManager = langManager;
        this.payToggleManager = payToggleManager;
        this.payConfirmGUI = payConfirmGUI;
        this.payGuiToggleManager = payGuiToggleManager;
        this.soundManager = soundManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        double amount;
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("paycore.admin")) {
                sender.sendMessage(this.langManager.getNoPermission());
                return true;
            }
            return this.handleReload(sender);
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.langManager.getPlayerOnly());
            return true;
        }
        Player player = (Player)sender;
        if (args.length != 2) {
            this.sendUsage(player);
            return true;
        }
        String targetName = args[0];
        OfflinePlayer target = null;
        Player onlinePlayer = Bukkit.getPlayer((String)targetName);
        if (onlinePlayer != null) {
            target = onlinePlayer;
        } else {
            target = Bukkit.getOfflinePlayer((String)targetName);
            if (!target.hasPlayedBefore() && !this.moneyManager.hasAccount((OfflinePlayer)target)) {
                player.sendMessage(this.langManager.getPlayerNotFound());
                return true;
            }
            this.moneyManager.createPlayerAccount((OfflinePlayer)target);
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(this.langManager.getMessage("pay_self"));
            return true;
        }
        if (this.payToggleManager.isPayToggleEnabled(target.getUniqueId())) {
            player.sendMessage(this.langManager.getPayToggleReceiverBlocked(target.getName()));
            return true;
        }
        try {
            amount = this.moneyManager.parseNumber(args[1]);
        }
        catch (NumberFormatException e) {
            player.sendMessage(this.langManager.getInvalidAmount());
            player.sendMessage(this.moneyManager.getUsageExamples());
            return true;
        }
        if (amount <= 0.0) {
            player.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        if (amount > 1.0E18) {
            player.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        if (amount < 0.01) {
            player.sendMessage(this.langManager.getInvalidAmount());
            return true;
        }
        if (this.payGuiToggleManager.isPayGuiEnabled(player.getUniqueId())) {
            this.payConfirmGUI.openConfirmGUI(player, (OfflinePlayer)target, amount);
        } else {
            this.executeDirectPayment(player, (OfflinePlayer)target, amount);
        }
        return true;
    }

    private void executeDirectPayment(Player sender, OfflinePlayer target, double amount) {
        if (target.getUniqueId().equals(sender.getUniqueId())) {
            sender.sendMessage(this.langManager.getMessage("pay_self"));
            return;
        }
        EconomyResponse response = this.moneyManager.withdrawPlayer(sender, amount);
        if (!response.transactionSuccess()) {
            sender.sendMessage(this.langManager.getNotEnoughMoney());
            return;
        }
        EconomyResponse depositResponse = this.moneyManager.depositPlayer(target, amount);
        if (!depositResponse.transactionSuccess()) {
            this.moneyManager.depositPlayer(sender, amount);
            sender.sendMessage(this.langManager.getMessage("transaction_failed"));
            return;
        }
        if (target.isOnline() && target.getPlayer() != null) {
            this.soundManager.playPaySound(sender, target.getPlayer());
        } else {
            this.soundManager.playPaySound(sender);
        }
        sender.sendMessage(this.langManager.getPaySuccessSender(this.moneyManager.format(amount), target.getName()));
        if (target.isOnline() && target.getPlayer() != null) {
            Player targetPlayer = target.getPlayer();
            targetPlayer.sendMessage(this.langManager.getPaySuccessReceiver(this.moneyManager.format(amount), sender.getName()));
            targetPlayer.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)this.langManager.getPaySuccessReceiverActionBar(this.moneyManager.format(amount), sender.getName())));
        }
    }

    private boolean handleReload(CommandSender sender) {
        try {
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.configManager.reloadConfig();
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.langManager.reloadLang();
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUIS!\u001b[0m");
            if (this.soundManager != null) {
                this.soundManager.loadSounds();
            }
            this.moneyManager.saveAllData();
            this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(this.langManager.getReloadSuccess());
            if (this.payConfirmGUI != null) {
                this.payConfirmGUI.reloadConfig();
            }
        }
        catch (Exception exception) { CoreLog.warn("PayCommand", exception); }
        return true;
    }

    private void sendUsage(Player player) {
        player.sendMessage(this.langManager.getPayUsage());
        if (player.hasPermission("paycore.admin")) {
            player.sendMessage("");
            player.sendMessage(this.langManager.getPayUsageAdmin());
        }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions;
        block5: {
            String[] examples;
            block4: {
                completions = new ArrayList<String>();
                if (args.length != 1) break block4;
                if (sender.hasPermission("paycore.admin") && "reload".startsWith(args[0].toLowerCase())) {
                    completions.add("reload");
                }
                String partialName = args[0].toLowerCase();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.getName().toLowerCase().startsWith(partialName) || player.equals((Object)sender)) continue;
                    completions.add(player.getName());
                }
                List<String> offlinePlayerNames = this.moneyManager.getAllPlayerNames();
                for (String playerName : offlinePlayerNames) {
                    if (!playerName.toLowerCase().startsWith(partialName) || completions.contains(playerName)) continue;
                    completions.add(playerName);
                }
                break block5;
            }
            if (args.length != 2 || args[0].equalsIgnoreCase("reload")) break block5;
            String partialAmount = args[1].toLowerCase();
            for (String example : examples = new String[]{"10", "50", "100", "500", "1k", "5k", "10k", "50k", "100k"}) {
                if (!example.startsWith(partialAmount)) continue;
                completions.add(example);
            }
        }
        return completions;
    }
}

