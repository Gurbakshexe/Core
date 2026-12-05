package exe.gurbaksh.paycore.commands;

import exe.gurbaksh.paycore.Manager.ConfigManager;
import exe.gurbaksh.paycore.Manager.LangManager;
import exe.gurbaksh.paycore.Manager.MoneyManager;
import exe.gurbaksh.paycore.Manager.PayGuiToggleManager;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class PayGuiToggleCommand
implements CommandExecutor,
TabCompleter {
    private final MoneyManager moneyManager;
    private final ConfigManager configManager;
    private final LangManager langManager;
    private final PayGuiToggleManager payGuiToggleManager;

    public PayGuiToggleCommand(MoneyManager moneyManager, ConfigManager configManager, LangManager langManager, PayGuiToggleManager payGuiToggleManager) {
        this.moneyManager = moneyManager;
        this.configManager = configManager;
        this.langManager = langManager;
        this.payGuiToggleManager = payGuiToggleManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.langManager.getPlayerOnly());
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("paycore.payguitoggle")) {
            player.sendMessage(this.langManager.getNoPermission());
            return true;
        }
        boolean isEnabled = this.payGuiToggleManager.togglePlayer(player.getUniqueId());
        if (isEnabled) {
            player.sendMessage(this.langManager.getPayGuiToggleEnabled());
        } else {
            player.sendMessage(this.langManager.getPayGuiToggleDisabled());
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<String>();
    }
}

