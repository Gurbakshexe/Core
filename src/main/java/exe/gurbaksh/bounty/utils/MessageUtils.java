package exe.gurbaksh.bounty.utils;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import org.bukkit.entity.Player;

public class MessageUtils {

    public static void sendMessage(Player player, String message) {
        if (player != null && message != null && !message.isEmpty()) {
            player.sendMessage(ColorUtils.color(message));
        }
    }

    public static void sendActionBar(Player player, String message) {
        if (player != null && message != null && !message.isEmpty()) {
            String coloredMessage = ColorUtils.color(message);
            player.sendActionBar(coloredMessage);
        }
    }

    public static String formatAmount(double amount) {
        if (amount == (double)((long)amount)) {
            return NumberFormatting.stringFormat("%,d", new Object[]{(long)amount});
        }
        return NumberFormatting.stringFormat("%,.2f", new Object[]{amount});
    }
}

