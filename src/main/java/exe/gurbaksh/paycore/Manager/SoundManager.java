package exe.gurbaksh.paycore.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public class SoundManager {
    private final FeatureModule plugin;
    private Sound clickSound;
    private Sound paySound;
    private boolean soundsEnabled;
    private static final Map<String, Sound> SOUND_CACHE = new HashMap<String, Sound>();

    public SoundManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.loadSounds();
    }

    public void loadSounds() {
        FileConfiguration config = this.plugin.getConfig();
        String clickSoundName = config.getString("sounds.click-sound", "UI_BUTTON_CLICK");
        String paySoundName = config.getString("sounds.pay-sound", "ENTITY_PLAYER_LEVELUP");
        this.soundsEnabled = config.getBoolean("sounds.enabled", true);
        this.clickSound = this.getSoundSafe(clickSoundName, this.getDefaultClickSound());
        this.paySound = this.getSoundSafe(paySoundName, this.getDefaultPaySound());
    }

    private Sound getSoundSafe(String soundName, Sound defaultSound) {
        if (soundName == null || soundName.isEmpty()) {
            return defaultSound;
        }
        String upperKey = soundName.toUpperCase();
        if (SOUND_CACHE.containsKey(upperKey)) {
            return SOUND_CACHE.get(upperKey);
        }
        try {
            Field field = Sound.class.getField(upperKey);
            Sound sound = (Sound)field.get(null);
            SOUND_CACHE.put(upperKey, sound);
            return sound;
        }
        catch (IllegalAccessException | NoSuchFieldException e) {
            return defaultSound;
        }
    }

    private Sound getDefaultClickSound() {
        String[] clickSoundNames;
        for (String name : clickSoundNames = new String[]{"UI_BUTTON_CLICK", "UI_BUTTON_CLICK", "CLICK", "ENTITY_EXPERIENCE_ORB_PICKUP"}) {
            try {
                Field field = Sound.class.getField(name);
                return (Sound)field.get(null);
            }
            catch (IllegalAccessException | NoSuchFieldException reflectiveOperationException) { CoreLog.warn("SoundManager", reflectiveOperationException); }
        }
        return null;
    }

    private Sound getDefaultPaySound() {
        String[] paySoundNames;
        for (String name : paySoundNames = new String[]{"ENTITY_PLAYER_LEVELUP", "ENTITY_PLAYER_LEVELUP", "LEVEL_UP", "ENTITY_EXPERIENCE_ORB_PICKUP"}) {
            try {
                Field field = Sound.class.getField(name);
                return (Sound)field.get(null);
            }
            catch (IllegalAccessException | NoSuchFieldException reflectiveOperationException) { CoreLog.warn("SoundManager", reflectiveOperationException); }
        }
        return null;
    }

    public void reloadSounds() {
        this.loadSounds();
    }

    public void playClickSound(Player player) {
        if (this.soundsEnabled && player != null && player.isOnline() && this.clickSound != null) {
            player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
        }
    }

    public void playPaySound(Player player) {
        if (this.soundsEnabled && player != null && player.isOnline() && this.paySound != null) {
            player.playSound(player.getLocation(), this.paySound, 1.0f, 1.0f);
        }
    }

    public void playPaySound(Player sender, Player receiver) {
        if (this.soundsEnabled) {
            if (sender != null && sender.isOnline() && this.paySound != null) {
                sender.playSound(sender.getLocation(), this.paySound, 1.0f, 1.0f);
            }
            if (receiver != null && receiver.isOnline() && this.paySound != null) {
                receiver.playSound(receiver.getLocation(), this.paySound, 1.0f, 1.0f);
            }
        }
    }

    public boolean isSoundsEnabled() {
        return this.soundsEnabled;
    }

    public void setSoundsEnabled(boolean enabled) {
        this.soundsEnabled = enabled;
        this.plugin.getConfig().set("sounds.enabled", (Object)enabled);
        this.plugin.saveConfig();
    }
}

