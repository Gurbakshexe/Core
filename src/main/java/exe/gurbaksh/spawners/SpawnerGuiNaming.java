package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

public final class SpawnerGuiNaming {
    private SpawnerGuiNaming() {
    }

    public static void setIfPresent(Object object, String string) {
        if (object == null || string == null || string.isEmpty()) {
            return;
        }
        try {
            Method method = object.getClass().getMethod("setDisplayName", String.class);
            method.invoke(object, string);
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerGuiNaming", throwable); }
    }

    public static List<?> noLootLore(Object object) {
        return Collections.emptyList();
    }
}

