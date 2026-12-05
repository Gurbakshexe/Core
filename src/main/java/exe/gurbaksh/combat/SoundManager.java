package exe.gurbaksh.combat;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.combat.Combat;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.entity.Player;

public class SoundManager {
    private final Combat plugin;
    private final Map<String, String> defaultSounds;

    public SoundManager(Combat plugin) {
        this.plugin = plugin;
        this.defaultSounds = new HashMap<String, String>();
        this.initializeDefaultSounds();
    }

    private void initializeDefaultSounds() {
        this.defaultSounds.put("reload", "ENTITY_PLAYER_LEVELUP");
        this.defaultSounds.put("command-blocked", "ENTITY_VILLAGER_NO");
    }

    public void playSound(Player player, String soundPath) {
        try {
            String soundKey = this.plugin.getConfig().getString("sounds." + soundPath, this.defaultSounds.get(soundPath));
            if (soundKey != null && !soundKey.isEmpty()) {
                player.playSound(player.getLocation(), soundKey, 1.0f, 1.0f);
            }
        }
        catch (Exception e) {
            this.playFallbackSound(player, soundPath);
        }
    }

    private void playFallbackSound(Player player, String soundPath) {
        try {
            String fallbackSound = this.getFallbackSound(soundPath);
            if (fallbackSound != null) {
                player.playSound(player.getLocation(), fallbackSound, 1.0f, 1.0f);
            }
        }
        catch (Exception exception) { CoreLog.warn("SoundManager", exception); }
    }

    private String getFallbackSound(String soundPath) {
        switch (soundPath) {
            case "reload": {
                return "entity.player.levelup";
            }
            case "command-blocked": {
                return "entity.villager.no";
            }
        }
        return null;
    }

    public void playReloadSound(Player player) {
        this.playSound(player, "reload");
    }

    public void playCommandBlockedSound(Player player) {
        this.playSound(player, "command-blocked");
    }
}

