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

    private static Object loadExpansion() throws ReflectiveOperationException {
        synchronized (PlaceholderFix.class) {
            if (expansion != null) {
                return expansion;
            }
            Class<?> placeholders = Class.forName("exe.gurbaksh.placeholders.Placeholders");
            Object instance = placeholders.getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
            if (instance == null) {
                return null;
            }
            Class<?> expansionClass = Class.forName("exe.gurbaksh.placeholders.Placeholders$HoloramsExpansion");
            Constructor<?> twoArg = null;
            for (Constructor<?> candidate : expansionClass.getConstructors()) {
                if (candidate.getParameterCount() != 2) continue;
                twoArg = candidate;
                break;
            }
            if (twoArg == null) {
                return null;
            }
            Object created = twoArg.newInstance(instance, instance);
            try {
                expansionClass.getMethod("register", new Class[0]).invoke(created, new Object[0]);
            }
            catch (Throwable throwable) { CoreLog.warn("PlaceholderFix", throwable); }
            expansion = created;
            return created;
        }
    }

    private static String resolveHolorams(Object player, String text) {
        try {
            Object holorams = PlaceholderFix.loadExpansion();
            if (holorams == null) {
                return text;
            }
            Method request = null;
            for (Method method : holorams.getClass().getMethods()) {
                if (!method.getName().equals("onPlaceholderRequest") || method.getParameterCount() != 2) continue;
                request = method;
                break;
            }
            if (request == null) {
                return text;
            }
            Matcher matcher = HOLORAMS.matcher(text);
            StringBuffer out = new StringBuffer();
            while (matcher.find()) {
                String key = matcher.group(1);
                String replacement = null;
                try {
                    Object value = request.invoke(holorams, player, key);
                    if (value != null) {
                        replacement = String.valueOf(value);
                    }
                }
                catch (Throwable throwable) { CoreLog.warn("PlaceholderFix", throwable); }
                if (replacement == null) {
                    replacement = matcher.group(0);
                }
                matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(out);
            return out.toString();
        }
        catch (Throwable throwable) {
            return text;
        }
    }
}
