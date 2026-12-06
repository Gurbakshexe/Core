package exe.gurbaksh.core.utils;

import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.NamespacedKey;

/** Resolves sound names from config: LEGACY_NAME, dotted.key, or minecraft:dotted.key. */
public final class SoundUtils {
    private SoundUtils() {
    }

    /** Returns the sound or null when the name matches nothing in the registry. */
    public static Sound find(String name) {
        if (name == null) {
            return null;
        }
        String key = name.trim().toLowerCase();
        if (key.isEmpty()) {
            return null;
        }
        if (key.startsWith("minecraft:")) {
            key = key.substring(10);
        }
        key = key.replace('_', '.');
        NamespacedKey nk = NamespacedKey.fromString(key.contains(":") ? key : "minecraft:" + key);
        return nk == null ? null : (Sound)Registry.SOUNDS.get(nk);
    }

    public static Sound find(String name, Sound fallback) {
        Sound s = SoundUtils.find(name);
        return s != null ? s : fallback;
    }

    /** First registered sound, used only as a last resort. */
    public static Sound any() {
        for (Sound s : Registry.SOUNDS) {
            return s;
        }
        return null;
    }
}
