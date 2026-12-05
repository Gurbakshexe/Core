package exe.gurbaksh.order.Manager;

import exe.gurbaksh.order.Order;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class SoundManager {
    private final Order plugin;
    private final Map<String, SoundConfig> sounds;

    public SoundManager(Order plugin) {
        this.plugin = plugin;
        this.sounds = new HashMap<String, SoundConfig>();
        this.loadSounds();
    }

    private void loadSounds() {
        this.sounds.clear();
        ConfigurationSection soundsSection = this.plugin.getConfig().getConfigurationSection("sounds");
        if (soundsSection == null) {
            return;
        }
        for (String key : soundsSection.getKeys(false)) {
            ConfigurationSection soundSection = soundsSection.getConfigurationSection(key);
            if (soundSection == null) continue;
            boolean enabled = soundSection.getBoolean("enabled", true);
            String soundName = soundSection.getString("sound", "UI_BUTTON_CLICK");
            float volume = (float)soundSection.getDouble("volume", 1.0);
            float pitch = (float)soundSection.getDouble("pitch", 1.0);
            SoundConfig config = new SoundConfig(enabled, soundName, volume, pitch);
            this.sounds.put(key.toLowerCase(), config);
        }
    }

    public void playSound(Player player, String soundKey) {
        if (player == null || soundKey == null) {
            return;
        }
        SoundConfig config = this.sounds.get(soundKey.toLowerCase());
        if (config == null || !config.isEnabled()) {
            return;
        }
        Sound sound = this.getSoundFromRegistry(config.getSoundName());
        if (sound != null) {
            player.playSound(player.getLocation(), sound, config.getVolume(), config.getPitch());
        }
    }

    public void playSound(Location location, String soundKey) {
        if (location == null || location.getWorld() == null || soundKey == null) {
            return;
        }
        SoundConfig config = this.sounds.get(soundKey.toLowerCase());
        if (config == null || !config.isEnabled()) {
            return;
        }
        Sound sound = this.getSoundFromRegistry(config.getSoundName());
        if (sound != null) {
            location.getWorld().playSound(location, sound, config.getVolume(), config.getPitch());
        }
    }

    public void playSound(Iterable<? extends Player> players, String soundKey) {
        for (Player player : players) {
            this.playSound(player, soundKey);
        }
    }

    public boolean isSoundEnabled(String soundKey) {
        SoundConfig config = this.sounds.get(soundKey.toLowerCase());
        return config != null && config.isEnabled();
    }

    public SoundConfig getSoundConfig(String soundKey) {
        return this.sounds.get(soundKey.toLowerCase());
    }

    public void reload() {
        this.plugin.reloadConfig();
        this.loadSounds();
    }

    private Sound getSoundFromRegistry(String soundName) {
        try {
            String keyName = soundName.startsWith("minecraft:") ? soundName.substring(9) : soundName;
            keyName = keyName.toLowerCase().replace('_', '.');
            NamespacedKey key = NamespacedKey.minecraft((String)keyName);
            Sound sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
            keyName = soundName.toLowerCase().replace('_', '/');
            key = NamespacedKey.minecraft((String)keyName);
            sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
            keyName = soundName.toLowerCase().replace('_', ' ');
            key = NamespacedKey.minecraft((String)keyName);
            sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
            key = NamespacedKey.minecraft((String)soundName.toLowerCase());
            sound = (Sound)Registry.SOUNDS.get(key);
            if (sound == null) {
                // empty if block
            }
            return sound;
        }
        catch (Exception e) {
            return null;
        }
    }

    public void listAllSounds() {
        int count = 0;
        for (Sound sound : Registry.SOUNDS) {
            if (count < 50) {
                Object var4_4 = null;
            }
            ++count;
        }
    }

    public Set<String> getConfiguredSounds() {
        return this.sounds.keySet();
    }

    public boolean isValidSound(String soundName) {
        try {
            String keyName = soundName.toLowerCase().replace('_', '.');
            NamespacedKey key = NamespacedKey.minecraft((String)keyName);
            return Registry.SOUNDS.get(key) != null;
        }
        catch (Exception e) {
            return false;
        }
    }

    public static class SoundConfig {
        private final boolean enabled;
        private final String soundName;
        private final float volume;
        private final float pitch;

        public SoundConfig(boolean enabled, String soundName, float volume, float pitch) {
            this.enabled = enabled;
            this.soundName = soundName;
            this.volume = volume;
            this.pitch = pitch;
        }

        public boolean isEnabled() {
            return this.enabled;
        }

        public String getSoundName() {
            return this.soundName;
        }

        public float getVolume() {
            return this.volume;
        }

        public float getPitch() {
            return this.pitch;
        }

        public String toString() {
            return "SoundConfig{enabled=" + this.enabled + ", sound=" + this.soundName + ", volume=" + this.volume + ", pitch=" + this.pitch + "}";
        }
    }
}

