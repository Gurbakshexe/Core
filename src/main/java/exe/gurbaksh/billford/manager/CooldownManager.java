package exe.gurbaksh.billford.manager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

public class CooldownManager {
    private final Map<UUID, Long> cooldowns = new HashMap<UUID, Long>();
    private final int cooldownSeconds;

    public CooldownManager(int cooldownSeconds) {
        this.cooldownSeconds = cooldownSeconds;
    }

    public boolean isOnCooldown(Player player) {
        long cooldownMillis;
        UUID uuid = player.getUniqueId();
        if (!this.cooldowns.containsKey(uuid)) {
            return false;
        }
        long lastUsed = this.cooldowns.get(uuid);
        long currentTime = System.currentTimeMillis();
        return currentTime - lastUsed < (cooldownMillis = (long)this.cooldownSeconds * 1000L);
    }

    public int getRemainingCooldown(Player player) {
        UUID uuid = player.getUniqueId();
        if (!this.cooldowns.containsKey(uuid)) {
            return 0;
        }
        long lastUsed = this.cooldowns.get(uuid);
        long cooldownMillis = (long)this.cooldownSeconds * 1000L;
        long currentTime = System.currentTimeMillis();
        long remaining = cooldownMillis - (currentTime - lastUsed);
        if (remaining <= 0L) {
            this.cooldowns.remove(uuid);
            return 0;
        }
        return (int)Math.ceil((double)remaining / 1000.0);
    }

    public void setCooldown(Player player) {
        this.cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void removeCooldown(Player player) {
        this.cooldowns.remove(player.getUniqueId());
    }

    public void clearAllCooldowns() {
        this.cooldowns.clear();
    }
}

