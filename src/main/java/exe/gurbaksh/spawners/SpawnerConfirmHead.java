package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class SpawnerConfirmHead {
    private SpawnerConfirmHead() {
    }

    public static Object create(Object object, Object object2, int n, String string, List<?> list, Object object3) {
        try {
            Object object42;
            Class<?> clazz = Class.forName("org.bukkit.Material");
            Object obj = Enum.valueOf((Class)clazz, "PLAYER_HEAD");
            Class<?> clazz2 = Class.forName("org.bukkit.inventory.ItemStack");
            Object obj2 = clazz2.getConstructor(clazz, Integer.TYPE).newInstance(obj, Math.max(1, Math.min(64, n)));
            Object object5 = clazz2.getMethod("getItemMeta", new Class[0]).invoke(obj2, new Object[0]);
            if (object5 == null) {
                return obj2;
            }
            try {
                object5.getClass().getMethod("setDisplayName", String.class).invoke(object5, SpawnerConfirmHead.color(string));
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerConfirmHead", throwable); }
            ArrayList<String> arrayList = new ArrayList<String>();
            if (list != null) {
                for (Object loreEntry : list) {
                    if (loreEntry == null) continue;
                    arrayList.add(SpawnerConfirmHead.color(String.valueOf(loreEntry)));
                }
            }
            try {
                object5.getClass().getMethod("setLore", List.class).invoke(object5, arrayList);
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerConfirmHead", throwable); }
            String string2 = SpawnerConfirmHead.textureUrl(object, SpawnerConfirmHead.typeId(object3));
            if (string2 != null && !string2.isBlank()) {
                try {
                    object42 = Class.forName("org.bukkit.Bukkit");
                    Object object6 = ((Class)object42).getMethod("createPlayerProfile", UUID.class).invoke(null, UUID.randomUUID());
                    Object object7 = object6.getClass().getMethod("getTextures", new Class[0]).invoke(object6, new Object[0]);
                    object7.getClass().getMethod("setSkin", URL.class).invoke(object7, new URL(string2));
                    Class<?> clazz3 = Class.forName("org.bukkit.profile.PlayerTextures");
                    object6.getClass().getMethod("setTextures", clazz3).invoke(object6, object7);
                    Class<?> clazz4 = Class.forName("org.bukkit.profile.PlayerProfile");
                    object5.getClass().getMethod("setOwnerProfile", clazz4).invoke(object5, object6);
                }
                catch (Throwable throwable) { CoreLog.warn("SpawnerConfirmHead", throwable); }
            }
            object42 = Class.forName("org.bukkit.inventory.meta.ItemMeta");
            clazz2.getMethod("setItemMeta", new Class[]{(java.lang.Class)object42}).invoke(obj2, object5);
            return obj2;
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    private static String typeId(Object object) {
        try {
            Field field = object.getClass().getDeclaredField("id");
            field.setAccessible(true);
            Object object2 = field.get(object);
            if (object2 != null) {
                return String.valueOf(object2).toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
            }
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerConfirmHead", throwable); }
        return "skeleton";
    }

    private static String textureUrl(Object object, String string) {
        try {
            Field field = object.getClass().getDeclaredField("plugin");
            field.setAccessible(true);
            Object object2 = field.get(object);
            Object object3 = object2.getClass().getMethod("getConfig", new Class[0]).invoke(object2, new Object[0]);
            return (String)object3.getClass().getMethod("getString", String.class).invoke(object3, "selling.confirm-menu.info.textures." + string);
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    private static String color(String string) {
        if (string == null) {
            return null;
        }
        try {
            Class<?> clazz = Class.forName("exe.gurbaksh.spawners.Text");
            Method method = clazz.getDeclaredMethod("color", String.class);
            method.setAccessible(true);
            return (String)method.invoke(null, string);
        }
        catch (Throwable throwable) {
            return string;
        }
    }
}

