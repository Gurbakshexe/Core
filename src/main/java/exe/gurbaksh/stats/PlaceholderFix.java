package exe.gurbaksh.stats;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.OfflinePlayer;

public final class PlaceholderFix {
    private static final Pattern HOLORAMS = Pattern.compile("%holorams_([^%]+)%", 2);
    private static volatile Object expansion;

    private PlaceholderFix() {
    }

    public static String setPlaceholders(OfflinePlayer offlinePlayer, String string) {
        if (string == null) {
            return null;
        }
        String string2 = string;
        try {
            Class<?> clazz = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Class<?> clazz2 = Class.forName("org.bukkit.OfflinePlayer");
            Method method = clazz.getMethod("setPlaceholders", clazz2, String.class);
            Object object = method.invoke(null, offlinePlayer, string);
            if (object instanceof String) {
                string2 = (String)object;
            }
        }
        catch (Throwable throwable) { CoreLog.warn("PlaceholderFix", throwable); }
        if (string2 != null && string2.toLowerCase(Locale.ROOT).contains("%holorams_")) {
            string2 = PlaceholderFix.resolveHolorams(offlinePlayer, string2);
        }
        return string2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * WARNING - void declaration
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    private static String resolveHolorams(Object object, String string) {
        try {
            Constructor<?> constructor;
            Object object2;
            Object object3;
            Object object4 = expansion;
            if (object4 == null) {
                object3 = PlaceholderFix.class;
                // MONITORENTER : exe.gurbaksh.stats.PlaceholderFix.class
                object4 = expansion;
                if (object4 == null) {
                    object2 = Class.forName("exe.gurbaksh.placeholders.Placeholders");
                    Method method = ((Class)object2).getMethod("getInstance", new Class[0]);
                    Object object5 = method.invoke(null, new Object[0]);
                    if (object5 == null) {
                        // MONITOREXIT : object3
                        return string;
                    }
                    Class<?> clazz = Class.forName("exe.gurbaksh.placeholders.Placeholders$HoloramsExpansion");
                    constructor = null;
                    for (Constructor<?> constructor2 : clazz.getConstructors()) {
                        if (constructor2.getParameterCount() != 2) continue;
                        constructor = constructor2;
                        break;
                    }
                    if (constructor == null) {
                        // MONITOREXIT : object3
                        return string;
                    }
                    object4 = constructor.newInstance(object5, object5);
                    try {
                        Method method2 = clazz.getMethod("register", new Class[0]);
                        method2.invoke(object4, new Object[0]);
                    }
                    catch (Throwable throwable) { CoreLog.warn("PlaceholderFix", throwable); }
                    expansion = object4;
                }
                // MONITOREXIT : object3
            }
            object3 = null;
            for (Method method : object4.getClass().getMethods()) {
                if (!method.getName().equals("onPlaceholderRequest") || method.getParameterCount() != 2) continue;
                object3 = method;
                break;
            }
            if (object3 == null) return string;
            if (object == null) {
                return string;
            }
            object2 = HOLORAMS.matcher(string);
            StringBuffer stringBuffer = new StringBuffer();
            while (true) {
                void var7_20;
                void var7_18;
                if (!((Matcher)object2).find()) {
                    ((Matcher)object2).appendTail(stringBuffer);
                    return stringBuffer.toString();
                }
                String string2 = ((Matcher)object2).group(1);
                Object var7_16 = null;
                try {
                    constructor = ((Method)object3).invoke(object4, object, string2);
                    if (constructor != null) {
                        String string3 = String.valueOf(constructor);
                    }
                }
                catch (Throwable throwable) { CoreLog.warn("PlaceholderFix", throwable); }
                if (var7_18 == null) {
                    String string4 = ((Matcher)object2).group(0);
                }
                ((Matcher)object2).appendReplacement(stringBuffer, Matcher.quoteReplacement((String)var7_20));
            }
        }
        catch (Throwable throwable) {
            return string;
        }
    }
}

