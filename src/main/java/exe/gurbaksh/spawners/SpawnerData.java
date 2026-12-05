package exe.gurbaksh.spawners;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SpawnerData {
    public String type;
    public int amount;
    public long nextGeneration;
    public final Map<String, Long> storage = new ConcurrentHashMap<String, Long>();

    public SpawnerData(String string, int n, long l) {
        this.type = string;
        this.amount = Math.max(1, n);
        this.nextGeneration = l;
    }

    public long stored() {
        long l = 0L;
        for (long l2 : this.storage.values()) {
            l += l2;
        }
        return l;
    }
}

