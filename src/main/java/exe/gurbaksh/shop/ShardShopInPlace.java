package exe.gurbaksh.shop;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

public final class ShardShopInPlace {
    private ShardShopInPlace() {
    }

    public static void refresh(Object object, Object object2) {
        if (object == null || object2 == null) {
            return;
        }
        try {
            Object object3;
            Object object42;
            Field field = object.getClass().getDeclaredField("shardShopRows");
            field.setAccessible(true);
            int n = (Integer)field.get(object) * 9;
            Object object5 = object2.getClass().getMethod("getOpenInventory", new Class[0]).invoke(object2, new Object[0]);
            Object object6 = object5.getClass().getMethod("getTopInventory", new Class[0]).invoke(object5, new Object[0]);
            int n2 = (Integer)object6.getClass().getMethod("getSize", new Class[0]).invoke(object6, new Object[0]);
            if (n2 != n) {
                return;
            }
            object6.getClass().getMethod("clear", new Class[0]).invoke(object6, new Object[0]);
            Field field2 = object.getClass().getDeclaredField("shardItems");
            field2.setAccessible(true);
            Map map = (Map)field2.get(object);
            Class<?> clazz = Class.forName("org.bukkit.inventory.ItemStack");
            Method method = object6.getClass().getMethod("setItem", Integer.TYPE, clazz);
            for (Object shardItem : map.values()) {
                int n3 = (Integer)shardItem.getClass().getMethod("getSlot", new Class[0]).invoke(shardItem, new Object[0]);
                if (n3 < 0 || n3 >= n2 || (object3 = shardItem.getClass().getMethod("getDisplayItem", new Class[0]).invoke(shardItem, new Object[0])) == null) continue;
                method.invoke(object6, n3, object3);
            }
            Field field3 = object.getClass().getDeclaredField("plugin");
            field3.setAccessible(true);
            object42 = field3.get(object);
            Object object7 = object42.getClass().getMethod("getBackButton", new Class[0]).invoke(object42, new Object[0]);
            if (object7 != null) {
                object3 = object.getClass().getDeclaredField("shardShopBackButtonSlot");
                ((Field)object3).setAccessible(true);
                int n4 = (Integer)((Field)object3).get(object);
                if (n4 < 0 || n4 >= n2) {
                    n4 = 18;
                }
                method.invoke(object6, n4, object7);
            }
            object3 = object.getClass().getDeclaredField("shardShopTitle");
            ((Field)object3).setAccessible(true);
            String string = String.valueOf(((Field)object3).get(object));
            try {
                object5.getClass().getMethod("setTitle", String.class).invoke(object5, string);
            }
            catch (Throwable throwable) { CoreLog.warn("ShardShopInPlace", throwable); }
        }
        catch (Throwable throwable) { CoreLog.warn("ShardShopInPlace", throwable); }
    }
}

