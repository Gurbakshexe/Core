package exe.gurbaksh.leaderboards.managers;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.leaderboards.Leaderboards;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundManager {
    private final Leaderboards plugin;

    public SoundManager(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public void playSound(Player player, String soundType) {
        Sound sound = this.getSound(switch (soundType) {
            case "click-sound" -> this.plugin.getConfigManager().getClickSound();
            case "reload-sound" -> this.plugin.getConfigManager().getReloadSound();
            default -> soundType;
        });
        if (sound != null) {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
    }

    private Sound getSound(String soundName) {
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)soundName.toLowerCase());
            Sound sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
        }
        catch (Exception exception) { CoreLog.warn("SoundManager", exception); }
        try {
            switch (soundName.toUpperCase()) {
                case "UI_BUTTON_CLICK": {
                    return this.getUISound();
                }
                case "ENTITY_PLAYER_LEVELUP": {
                    return this.getLevelUpSound();
                }
                case "BLOCK_NOTE_BLOCK_PLING": {
                    return this.getPlingSound();
                }
            }
            NamespacedKey key = NamespacedKey.minecraft((String)soundName.toLowerCase().replace("_", ""));
            Sound sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
        }
        catch (Exception exception) { CoreLog.warn("SoundManager", exception); }
        return null;
    }

    private Sound getUISound() {
        Sound[] possibleSounds;
        for (Sound sound : possibleSounds = new Sound[]{this.getSoundByName("ui.button.click"), this.getSoundByName("block.note_block.pling"), this.getSoundByName("block.wooden_button.click_on")}) {
            if (sound == null) continue;
            return sound;
        }
        return null;
    }

    private Sound getLevelUpSound() {
        Sound[] possibleSounds;
        for (Sound sound : possibleSounds = new Sound[]{this.getSoundByName("entity.player.levelup"), this.getSoundByName("entity.experience_orb.pickup")}) {
            if (sound == null) continue;
            return sound;
        }
        return null;
    }

    private Sound getPlingSound() {
        return this.getSoundByName("block.note_block.pling");
    }

    private Sound getSoundByName(String name) {
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)name);
            return (Sound)Registry.SOUNDS.get(key);
        }
        catch (Exception e) {
            return null;
        }
    }
}

