package exe.gurbaksh.rtp.manager;

import exe.gurbaksh.rtp.RTP;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.bukkit.Material;

public final class RTPPerformance {
    private static final Map<RTP, Set<String>> BLACKLIST_CACHE = Collections.synchronizedMap(new WeakHashMap());

    private RTPPerformance() {
    }

    public static boolean isBlacklisted(RTP rTP, Material material) {
        if (rTP == null || material == null) {
            return false;
        }
        Set<String> set = BLACKLIST_CACHE.get(rTP);
        if (set == null) {
            HashSet<String> hashSet = new HashSet<String>();
            for (String string : rTP.getConfig().getStringList("blacklisted-blocks")) {
                if (string == null) continue;
                hashSet.add(string.toUpperCase(Locale.ROOT));
            }
            set = Collections.unmodifiableSet(hashSet);
            BLACKLIST_CACHE.put(rTP, set);
        }
        return set.contains(material.name());
    }

    public static void clear(RTP rTP) {
        if (rTP != null) {
            BLACKLIST_CACHE.remove(rTP);
        }
    }
}

