package exe.gurbaksh.spawners;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SpawnerInfoTooltip {
    private SpawnerInfoTooltip() {
    }

    public static String title(List<?> list) {
        if (list == null || list.isEmpty()) {
            return " ";
        }
        Object obj = list.get(0);
        return obj == null ? " " : String.valueOf(obj);
    }

    public static List<?> remaining(List<?> list) {
        if (list == null || list.size() <= 1) {
            return Collections.emptyList();
        }
        return new ArrayList(list.subList(1, list.size()));
    }
}

