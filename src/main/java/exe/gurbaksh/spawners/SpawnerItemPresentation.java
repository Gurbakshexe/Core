package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Field;
import java.lang.reflect.GenericDeclaration;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SpawnerItemPresentation {
    private SpawnerItemPresentation() {
    }

    public static void apply(Object object, Object object2, String string) {
        GenericDeclaration genericDeclaration;
        Object object3;
        if (object == null) {
            return;
        }
        String string2 = null;
        if (object2 != null) {
            try {
                object3 = object2.getClass().getDeclaredField("display");
                ((Field)object3).setAccessible(true);
                Object object4 = ((Field)object3).get(object2);
                if (object4 != null) {
                    string2 = String.valueOf(object4);
                }
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerItemPresentation", throwable); }
        }
        if (string2 == null || string2.isBlank()) {
            string2 = SpawnerItemPresentation.pretty(string);
        }
        object3 = string2 + " Spawner";
        boolean bl = false;
        try {
            genericDeclaration = Class.forName("net.kyori.adventure.text.Component");
            Class<?> clazz = Class.forName("net.kyori.adventure.text.format.TextDecoration");
            Object object5 = ((Class)genericDeclaration).getMethod("text", String.class).invoke(null, object3);
            Object obj = Enum.valueOf((Class)clazz, "ITALIC");
            object5 = object5.getClass().getMethod("decoration", clazz, Boolean.TYPE).invoke(object5, obj, false);
            try {
                object.getClass().getMethod("itemName", new Class[]{(Class)genericDeclaration}).invoke(object, object5);
                bl = true;
            }
            catch (NoSuchMethodException noSuchMethodException) {
                try {
                    object.getClass().getMethod("displayName", new Class[]{(Class)genericDeclaration}).invoke(object, object5);
                    bl = true;
                }
                catch (NoSuchMethodException noSuchMethodException2) { CoreLog.debug("SpawnerItemPresentation", noSuchMethodException2); }
            }
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerItemPresentation", throwable); }
        if (!bl) {
            try {
                genericDeclaration = object.getClass().getMethod("setDisplayName", String.class);
                ((Method)genericDeclaration).invoke(object, object3);
            }
            catch (Throwable throwable) { CoreLog.warn("SpawnerItemPresentation", throwable); }
        }
        try {
            genericDeclaration = object.getClass().getMethod("setLore", List.class);
            ((Method)genericDeclaration).invoke(object, Collections.emptyList());
        }
        catch (Throwable throwable) { CoreLog.warn("SpawnerItemPresentation", throwable); }
    }

    private static String pretty(String string) {
        if (string == null || string.isBlank()) {
            return "Monster";
        }
        String[] stringArray = string.toLowerCase(Locale.ROOT).replace('-', '_').split("_");
        StringBuilder stringBuilder = new StringBuilder();
        for (String string2 : stringArray) {
            if (string2.isEmpty()) continue;
            if (stringBuilder.length() > 0) {
                stringBuilder.append(' ');
            }
            stringBuilder.append(Character.toUpperCase(string2.charAt(0)));
            if (string2.length() <= 1) continue;
            stringBuilder.append(string2.substring(1));
        }
        return stringBuilder.length() == 0 ? "Monster" : stringBuilder.toString();
    }
}

