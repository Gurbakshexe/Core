package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Method;
import java.util.Locale;

public final class SpawnerVisuals {
    private SpawnerVisuals() {
    }

    private static String normalize(String string) {
        return string == null ? "" : string.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
    }

    private static Object entityType(String string) throws Exception {
        Class<?> clazz = Class.forName("org.bukkit.entity.EntityType");
        return Enum.valueOf((Class)clazz, SpawnerVisuals.normalize(string));
    }

    public static void decorateItem(Object object, String string) {
        if (object == null) {
            return;
        }
        try {
            Method method;
            Object object2 = object.getClass().getMethod("getItemMeta", new Class[0]).invoke(object, new Object[0]);
            if (object2 == null) {
                return;
            }
            try {
                method = object2.getClass().getMethod("getBlockState", new Class[0]);
            }
            catch (NoSuchMethodException noSuchMethodException) {
                return;
            }
            Object object3 = method.invoke(object2, new Object[0]);
            if (object3 == null) {
                return;
            }
            Object object4 = SpawnerVisuals.entityType(string);
            Class<?> clazz = Class.forName("org.bukkit.entity.EntityType");
            object3.getClass().getMethod("setSpawnedType", clazz).invoke(object3, object4);
            try {
                object3.getClass().getMethod("setSpawnCount", Integer.TYPE).invoke(object3, 0);
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerVisuals", throwable); }
            Class<?> clazz2 = Class.forName("org.bukkit.block.BlockState");
            object2.getClass().getMethod("setBlockState", clazz2).invoke(object2, object3);
            Class<?> clazz3 = Class.forName("org.bukkit.inventory.meta.ItemMeta");
            object.getClass().getMethod("setItemMeta", clazz3).invoke(object, object2);
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerVisuals", throwable); }
    }

    public static void applyBlock(Object object, String string) {
        if (object == null) {
            return;
        }
        try {
            Object object2 = object.getClass().getMethod("getBlock", new Class[0]).invoke(object, new Object[0]);
            Object object3 = object2.getClass().getMethod("getState", new Class[0]).invoke(object2, new Object[0]);
            if (object3 == null) {
                return;
            }
            Class<?> clazz = Class.forName("org.bukkit.block.CreatureSpawner");
            if (!clazz.isInstance(object3)) {
                return;
            }
            Object object4 = SpawnerVisuals.entityType(string);
            Class<?> clazz2 = Class.forName("org.bukkit.entity.EntityType");
            clazz.getMethod("setSpawnedType", clazz2).invoke(object3, object4);
            try {
                clazz.getMethod("setSpawnCount", Integer.TYPE).invoke(object3, 0);
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerVisuals", throwable); }
            clazz.getMethod("update", Boolean.TYPE, Boolean.TYPE).invoke(object3, true, true);
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerVisuals", throwable); }
    }

    public static boolean isChunkLoaded(Object object) {
        if (object == null) {
            return false;
        }
        try {
            Object object2 = object.getClass().getMethod("getWorld", new Class[0]).invoke(object, new Object[0]);
            if (object2 == null) {
                return false;
            }
            int n = (Integer)object.getClass().getMethod("getBlockX", new Class[0]).invoke(object, new Object[0]);
            int n2 = (Integer)object.getClass().getMethod("getBlockZ", new Class[0]).invoke(object, new Object[0]);
            return (Boolean)object2.getClass().getMethod("isChunkLoaded", Integer.TYPE, Integer.TYPE).invoke(object2, n >> 4, n2 >> 4);
        }
        catch (Throwable throwable) {
            return true;
        }
    }
}

