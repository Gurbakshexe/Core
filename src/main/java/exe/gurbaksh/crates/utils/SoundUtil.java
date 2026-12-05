package exe.gurbaksh.crates.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundUtil {
    public static void playSound(Player player, String soundName, float volume, float pitch) {
        if (soundName == null || soundName.isEmpty()) {
            return;
        }
        if (player == null) {
            return;
        }
        NamespacedKey key = NamespacedKey.minecraft((String)soundName.toLowerCase());
        Sound sound = (Sound)Registry.SOUNDS.get(key);
        if (sound != null) {
            player.playSound(player.getLocation(), sound, volume, pitch);
            return;
        }
        String fallbackName = soundName.replace("BLOCK_NOTE_BLOCK_PLING", "block.note_block.pling");
        fallbackName = fallbackName.replace("BLOCK_NOTE_BLOCK_BASS", "block.note_block.bass");
        fallbackName = fallbackName.replace("UI_BUTTON_CLICK", "ui.button.click");
        fallbackName = fallbackName.replace("ENTITY_PLAYER_LEVELUP", "entity.player.levelup");
        fallbackName = fallbackName.replace("ENTITY_VILLAGER_NO", "entity.villager.no");
        NamespacedKey fallbackKey = NamespacedKey.minecraft((String)(fallbackName = fallbackName.replace("ENTITY_VILLAGER_YES", "entity.villager.yes")).toLowerCase());
        Sound fallbackSound = (Sound)Registry.SOUNDS.get(fallbackKey);
        if (fallbackSound != null) {
            player.playSound(player.getLocation(), fallbackSound, volume, pitch);
        }
    }
}

