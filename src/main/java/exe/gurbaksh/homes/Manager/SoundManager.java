package exe.gurbaksh.homes.Manager;

import exe.gurbaksh.homes.Home;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.entity.Player;

public class SoundManager {
    private final Home plugin;
    private final Map<String, String> defaultSounds;

    public SoundManager(Home plugin) {
        this.plugin = plugin;
        this.defaultSounds = new HashMap<String, String>();
        this.initializeDefaultSounds();
    }

    private void initializeDefaultSounds() {
        this.defaultSounds.put("teleport-cooldown", "block.note_block.pling");
        this.defaultSounds.put("teleport-complete", "entity.enderman.teleport");
        this.defaultSounds.put("teleport-cancel", "entity.villager.no");
        this.defaultSounds.put("no-permission", "entity.villager.no");
        this.defaultSounds.put("reload-success", "entity.player.levelup");
        this.defaultSounds.put("click-sound", "ui.button.click");
    }

    public void playSound(Player player, String soundPath) {
        try {
            String soundKey = this.plugin.getConfig().getString("Sounds." + soundPath, this.defaultSounds.get(soundPath));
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
        catch (Exception e) {
            this.plugin.getLogger().warning("Could not play fallback sound for: " + soundPath);
        }
    }

    private String getFallbackSound(String soundPath) {
        switch (soundPath) {
            case "teleport-cooldown": {
                return "block.note_block.pling";
            }
            case "teleport-complete": {
                return "entity.enderman.teleport";
            }
            case "teleport-cancel": 
            case "no-permission": {
                return "entity.villager.no";
            }
            case "reload-success": {
                return "entity.player.levelup";
            }
        }
        return "ui.button.click";
    }

    public void playTeleportCooldown(Player player) {
        this.playSound(player, "teleport-cooldown");
    }

    public void playTeleportComplete(Player player) {
        this.playSound(player, "teleport-complete");
    }

    public void playTeleportCancel(Player player) {
        this.playSound(player, "teleport-cancel");
    }

    public void playNoPermission(Player player) {
        this.playSound(player, "no-permission");
    }

    public void playClick(Player player) {
        this.playSound(player, "click-sound");
    }

    public void playReloadSuccess(Player player) {
        this.playSound(player, "reload-success");
    }
}

