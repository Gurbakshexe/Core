package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.spawners.SpawnerConfirmHead;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public final class SpawnerMainHead {
    private static volatile Class<?> guiItemClass;
    private static volatile Field slotField;
    private static volatile Class<?> inventoryClass;
    private static volatile Class<?> itemClass;
    private static volatile Method setItemMethod;

    private SpawnerMainHead() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    public static void put(Object object, Object object2, Object object3, String string, List<?> list, Object object4) {
        if (object2 == null) return;
        if (object3 == null) return;
        if (object4 == null) {
            return;
        }
        try {
            Field field = slotField;
            Class<?> clazz = object3.getClass();
            if (field == null || guiItemClass != clazz) {
                Class<SpawnerMainHead> clazz2 = SpawnerMainHead.class;
                // MONITORENTER : exe.gurbaksh.spawners.SpawnerMainHead.class
                field = slotField;
                if (field == null || guiItemClass != clazz) {
                    field = clazz.getDeclaredField("slot");
                    field.setAccessible(true);
                    guiItemClass = clazz;
                    slotField = field;
                }
                // MONITOREXIT : clazz2
            }
            int n = (Integer)field.get(object3);
            Object object5 = SpawnerConfirmHead.create(object, null, 1, string, list, object4);
            if (object5 == null) {
                return;
            }
            Method method = setItemMethod;
            Class<?> clazz3 = object2.getClass();
            Class<?> clazz4 = object5.getClass();
            if (method == null || inventoryClass != clazz3 || itemClass != clazz4) {
                Class<SpawnerMainHead> clazz5 = SpawnerMainHead.class;
                // MONITORENTER : exe.gurbaksh.spawners.SpawnerMainHead.class
                method = setItemMethod;
                if (method == null || inventoryClass != clazz3 || itemClass != clazz4) {
                    method = SpawnerMainHead.findSetItem(clazz3, clazz4);
                    inventoryClass = clazz3;
                    itemClass = clazz4;
                    setItemMethod = method;
                }
                // MONITOREXIT : clazz5
            }
            method.invoke(object2, n, object5);
            return;
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerMainHead", throwable); }
    }

    private static Method findSetItem(Class<?> clazz, Class<?> clazz2) throws NoSuchMethodException {
        try {
            return clazz.getMethod("setItem", Integer.TYPE, clazz2);
        }
        catch (NoSuchMethodException noSuchMethodException) {
            for (Method method : clazz.getMethods()) {
                Class<?>[] classArray = method.getParameterTypes();
                if (!method.getName().equals("setItem") || classArray.length != 2 || classArray[0] != Integer.TYPE || !classArray[1].isAssignableFrom(clazz2)) continue;
                return method;
            }
            throw noSuchMethodException;
        }
    }
}

