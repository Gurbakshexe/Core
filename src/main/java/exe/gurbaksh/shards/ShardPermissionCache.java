package exe.gurbaksh.shards;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.bukkit.entity.Player;

public final class ShardPermissionCache {
    private static final long TTL_MS = 5000L;
    private static final Map<Player, Entry> CACHE = Collections.synchronizedMap(new WeakHashMap());

    private ShardPermissionCache() {
    }

    public static boolean hasPermission(Player player, String string) {
        if (player == null || string == null) {
            return false;
        }
        long l = System.currentTimeMillis();
        Entry entry = CACHE.get(player);
        if (entry != null && entry.expiresAt > l && string.equals(entry.permission)) {
            return entry.allowed;
        }
        boolean bl = player.hasPermission(string);
        CACHE.put(player, new Entry(string, bl, l + 5000L));
        return bl;
    }

    private static final class Entry {
        final String permission;
        final boolean allowed;
        final long expiresAt;

        Entry(String string, boolean bl, long l) {
            this.permission = string;
            this.allowed = bl;
            this.expiresAt = l;
        }
    }
}

