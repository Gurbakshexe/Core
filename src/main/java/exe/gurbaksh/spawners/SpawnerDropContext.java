package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;

public final class SpawnerDropContext {
    private static final ThreadLocal<Object> PLAYER = new ThreadLocal();

    private SpawnerDropContext() {
    }

    public static void setPlayer(Object object) {
        PLAYER.set(object);
    }

    public static void clear() {
        PLAYER.remove();
    }

    public static Object drop(Object object, Object object2, Object object3) {
        Object object4 = PLAYER.get();
        if (object4 != null) {
            try {
                Object object5 = object4.getClass().getMethod("getEyeLocation", new Class[0]).invoke(object4, new Object[0]);
                Object object6 = object5.getClass().getMethod("getDirection", new Class[0]).invoke(object5, new Object[0]);
                try {
                    object6 = object6.getClass().getMethod("normalize", new Class[0]).invoke(object6, new Object[0]);
                }
                catch (Throwable throwable) { CoreLog.warn("SpawnerDropContext", throwable); }
                Object object7 = object6.getClass().getMethod("multiply", Double.TYPE).invoke(object6, 0.85);
                Object object8 = object5.getClass().getMethod("add", Class.forName("org.bukkit.util.Vector")).invoke(object5, object7);
                Object object9 = object.getClass().getMethod("dropItem", Class.forName("org.bukkit.Location"), Class.forName("org.bukkit.inventory.ItemStack")).invoke(object, object8, object3);
                try {
                    Object object10 = object6.getClass().getMethod("multiply", Double.TYPE).invoke(object6, 0.22);
                    object9.getClass().getMethod("setVelocity", Class.forName("org.bukkit.util.Vector")).invoke(object9, object10);
                }
                catch (Throwable throwable) { CoreLog.warn("SpawnerDropContext", throwable); }
                return object9;
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerDropContext", throwable); }
        }
        try {
            return object.getClass().getMethod("dropItemNaturally", Class.forName("org.bukkit.Location"), Class.forName("org.bukkit.inventory.ItemStack")).invoke(object, object2, object3);
        }
        catch (Throwable throwable) {
            return null;
        }
    }
}

