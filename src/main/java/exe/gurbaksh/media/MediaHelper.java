package exe.gurbaksh.media;

import org.bukkit.entity.Player;

public final class MediaHelper {
    private MediaHelper() {
    }

    public static boolean performAndClose(Player player, String string) {
        boolean bl = player.performCommand(string);
        player.closeInventory();
        return bl;
    }
}

