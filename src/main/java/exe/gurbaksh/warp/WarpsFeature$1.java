package exe.gurbaksh.warp;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.warp.WarpsFeature;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Comparator;
import java.util.TreeSet;

public final class WarpsFeature$1
extends TreeSet<String> {
    public WarpsFeature$1(WarpsFeature warpsFeature, Comparator<String> comparator) {
        super(comparator);
        try {
            Field field = WarpsFeature.class.getDeclaredField("warpsConfig");
            field.setAccessible(true);
            Object object = field.get(warpsFeature);
            if (object == null) {
                return;
            }
            Method method = object.getClass().getMethod("getConfigurationSection", String.class);
            Object object2 = method.invoke(object, "warps");
            if (object2 == null) {
                return;
            }
            Method method2 = object2.getClass().getMethod("getKeys", Boolean.TYPE);
            Object object3 = method2.invoke(object2, false);
            if (object3 instanceof Collection) {
                for (Object e : (Collection)object3) {
                    if (e == null) continue;
                    this.add(String.valueOf(e));
                }
            }
        }
        catch (ReflectiveOperationException reflectiveOperationException) { CoreLog.warn("WarpsFeature$1", reflectiveOperationException); }
    }
}

