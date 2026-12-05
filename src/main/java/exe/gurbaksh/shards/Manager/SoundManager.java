package exe.gurbaksh.shards.Manager;

import exe.gurbaksh.shards.ShardsPlugin;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class SoundManager {
    private final ShardsPlugin plugin;
    private final FileConfiguration config;
    private final Map<String, Sound> soundCache = new HashMap<String, Sound>();

    public SoundManager(ShardsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
        this.initializeSoundCache();
    }

    private void initializeSoundCache() {
        this.cacheSound("ui.button.click", Sound.UI_BUTTON_CLICK);
        this.cacheSound("entity.player.levelup", Sound.ENTITY_PLAYER_LEVELUP);
        this.cacheSound("entity.experience_orb.pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        this.cacheSound("block.note_block.pling", Sound.BLOCK_NOTE_BLOCK_PLING);
        this.cacheSound("entity.villager.yes", Sound.ENTITY_VILLAGER_YES);
        this.cacheSound("entity.villager.no", Sound.ENTITY_VILLAGER_NO);
        this.cacheSound("block.anvil.land", Sound.BLOCK_ANVIL_LAND);
        this.cacheSound("entity.item.pickup", Sound.ENTITY_ITEM_PICKUP);
        this.cacheSound("block.note_block.bell", Sound.BLOCK_NOTE_BLOCK_BELL);
        this.cacheSound("ui.toast.in", Sound.UI_TOAST_IN);
        this.cacheSound("ui.toast.out", Sound.UI_TOAST_OUT);
        this.cacheSound("entity.experience_orb.pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
    }

    private void cacheSound(String configKey, Sound sound) {
        this.soundCache.put(configKey.toLowerCase(), sound);
    }

    public void playSound(Player player, String configPath) {
        if (player == null) {
            return;
        }
        this.plugin.runForEntity((Entity)player, () -> {
            String soundKey = this.config.getString("Sounds." + configPath, "");
            if (soundKey == null || soundKey.isEmpty() || soundKey.equalsIgnoreCase("none")) {
                return;
            }
            Sound sound = this.getSoundByKey(soundKey);
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
        });
    }

    private Sound getSoundByKey(String soundKey) {
        String normalizedKey = soundKey.toLowerCase().replace("_", ".");
        Sound cachedSound = this.soundCache.get(normalizedKey);
        if (cachedSound != null) {
            return cachedSound;
        }
        try {
            return this.findSoundByKey(normalizedKey);
        }
        catch (Exception e) {
            return null;
        }
    }

    private Sound findSoundByKey(String key) {
        switch (key) {
            case "ui.button.click": {
                return Sound.UI_BUTTON_CLICK;
            }
            case "entity.player.levelup": {
                return Sound.ENTITY_PLAYER_LEVELUP;
            }
            case "entity.experience_orb.pickup": {
                return Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
            }
            case "block.note_block.pling": {
                return Sound.BLOCK_NOTE_BLOCK_PLING;
            }
            case "entity.villager.yes": {
                return Sound.ENTITY_VILLAGER_YES;
            }
            case "entity.villager.no": {
                return Sound.ENTITY_VILLAGER_NO;
            }
            case "block.anvil.land": {
                return Sound.BLOCK_ANVIL_LAND;
            }
            case "entity.item.pickup": {
                return Sound.ENTITY_ITEM_PICKUP;
            }
            case "block.note_block.bell": {
                return Sound.BLOCK_NOTE_BLOCK_BELL;
            }
            case "ui.toast.in": {
                return Sound.UI_TOAST_IN;
            }
            case "ui.toast.out": {
                return Sound.UI_TOAST_OUT;
            }
        }
        return this.getFallbackSound(key);
    }

    private Sound getFallbackSound(String key) {
        return null;
    }

    public void playClickSound(Player player) {
        this.playSound(player, "click-sound");
    }

    public void playReloadSound(Player player) {
        this.playSound(player, "plugin-reloaded");
    }

    public void playCustomSound(Player player, String soundKey) {
        if (player == null) {
            return;
        }
        this.plugin.runForEntity((Entity)player, () -> {
            Sound sound = this.getSoundByKey(soundKey);
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
        });
    }

    public boolean isSoundEnabled(String configPath) {
        String soundKey = this.config.getString("Sounds." + configPath, "");
        return soundKey != null && !soundKey.isEmpty() && !soundKey.equalsIgnoreCase("none");
    }

    public void reload() {
        this.soundCache.clear();
        this.initializeSoundCache();
    }

    public List<String> getAvailableSoundKeys() {
        return Arrays.asList("ui.button.click", "entity.player.levelup", "entity.experience_orb.pickup", "block.note_block.pling", "entity.villager.yes", "entity.villager.no", "block.anvil.land", "entity.item.pickup", "block.note_block.bell", "ui.toast.in", "ui.toast.out");
    }
}

