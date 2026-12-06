package exe.gurbaksh.paycore.commands;

import exe.gurbaksh.paycore.manager.ConfigManager;
import exe.gurbaksh.paycore.manager.LangManager;
import exe.gurbaksh.paycore.manager.MoneyManager;
import exe.gurbaksh.paycore.manager.PayToggleManager;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class PayToggleCommand
implements CommandExecutor,
TabCompleter {
    private final MoneyManager moneyManager;
    private final ConfigManager configManager;
    private final LangManager langManager;
    private final PayToggleManager payToggleManager;

    public PayToggleCommand(MoneyManager moneyManager, ConfigManager configManager, LangManager langManager, PayToggleManager payToggleManager) {
        this.moneyManager = moneyManager;
        this.configManager = configManager;
        this.langManager = langManager;
        this.payToggleManager = payToggleManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.langManager.getPlayerOnly());
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("paycore.paytoggle")) {
            player.sendMessage(this.langManager.getNoPermission());
            return true;
        }
        boolean isEnabled = this.payToggleManager.togglePlayer(player.getUniqueId());
        if (isEnabled) {
            player.sendMessage(this.langManager.getPayToggleEnabled());
        } else {
            player.sendMessage(this.langManager.getPayToggleDisabled());
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<String>();
    }
}

