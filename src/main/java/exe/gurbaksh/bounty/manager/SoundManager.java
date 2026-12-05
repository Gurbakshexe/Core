package exe.gurbaksh.bounty.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.bounty.Bounty;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundManager {
    private final Bounty plugin;

    public SoundManager(Bounty plugin) {
        this.plugin = plugin;
    }

    public void playSound(Player player, String soundKey) {
        if (player == null) {
            return;
        }
        boolean enabled = (Boolean)this.plugin.getConfigManager().getSoundConfig().getOrDefault(soundKey + ".enabled", true);
        if (!enabled) {
            return;
        }
        String soundName = (String)this.plugin.getConfigManager().getSoundConfig().getOrDefault(soundKey + ".sound", "UI_BUTTON_CLICK");
        try {
            Sound sound = Sound.valueOf((String)soundName);
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
        catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("SoundManager", illegalArgumentException); }
    }
}

