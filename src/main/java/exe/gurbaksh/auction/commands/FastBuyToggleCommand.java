package exe.gurbaksh.auction.commands;

import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.manager.PlayerDataManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FastBuyToggleCommand
implements CommandExecutor {
    public static boolean isFastBuyEnabled(Player player) {
        if (player.hasPermission("auction.fastbuy")) {
            PlayerDataManager dataManager = AuctionHouse.getInstance().getPlayerDataManager();
            return dataManager.getFastBuy(player.getUniqueId());
        }
        return false;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(AuctionHouse.getInstance().getLangManager().getPlayerOnly());
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("auction.fastbuy")) {
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getNoPermission());
            return true;
        }
        PlayerDataManager dataManager = AuctionHouse.getInstance().getPlayerDataManager();
        boolean current = dataManager.getFastBuy(player.getUniqueId());
        boolean newMode = !current;
        dataManager.setFastBuy(player.getUniqueId(), newMode);
        if (newMode) {
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getFastBuyOn());
        } else {
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getFastBuyOff());
        }
        return true;
    }
}

