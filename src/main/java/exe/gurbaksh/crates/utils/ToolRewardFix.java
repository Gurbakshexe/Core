package exe.gurbaksh.crates.utils;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class ToolRewardFix {
    private static final String[][] TOOLS = new String[][]{{"getDrill", "isDrill"}, {"getTreeChopper", "isTreeChopper"}, {"getShovel", "isShovel"}, {"getHoe", "isHoe"}, {"getEnderPearl", "isEnderPearl"}, {"getRocket", "isRocket"}, {"getWaterBucket", "isWaterBucket"}, {"getLavaBucket", "isLavaBucket"}, {"getJump", "isJump"}};

    private ToolRewardFix() {
    }

    public static HashMap<Integer, ItemStack> addPrepared(PlayerInventory playerInventory, ItemStack[] itemStackArray) {
        Object object;
        Object object2;
        if (playerInventory == null || itemStackArray == null) {
            return new HashMap<Integer, ItemStack>();
        }
        Object object3 = ToolRewardFix.invokeNoArgs(playerInventory, "getHolder");
        Object object4 = ToolRewardFix.resolveToolsFeature();
        if (object3 != null && object4 != null) {
            for (int i = 0; i < itemStackArray.length; ++i) {
                object2 = itemStackArray[i];
                if (object2 == null) continue;
                try {
                    Object object5;
                    object = ToolRewardFix.findTool(object4, (org.bukkit.inventory.ItemStack)object2);
                    if (object == null || (object5 = ToolRewardFix.invokeSingleArg(((ToolMatch)object).tool, "getItemForPlayer", object3)) == null || !ToolRewardFix.isItemStack(object5)) continue;
                    int n = ToolRewardFix.intValue(ToolRewardFix.invokeNoArgs(object2, "getAmount"), 1);
                    ToolRewardFix.invokeSingleArg(object5, "setAmount", Math.max(1, n));
                    itemStackArray[i] = (ItemStack)object5;
                    continue;
                }
                catch (Throwable throwable) { CoreLog.warn("ToolRewardFix", throwable); }
            }
        }
        try {
            Method method = ToolRewardFix.findArrayMethod(playerInventory.getClass(), "addItem");
            if (method == null) {
                return new HashMap<Integer, ItemStack>();
            }
            object2 = method.invoke((Object)playerInventory, new Object[]{itemStackArray});
            if (object2 instanceof HashMap) {
                object = (HashMap)object2;
                return (java.util.HashMap<java.lang.Integer,org.bukkit.inventory.ItemStack>)object;
            }
        }
        catch (Throwable throwable) { CoreLog.warn("ToolRewardFix", throwable); }
        return new HashMap<Integer, ItemStack>();
    }

    private static ToolMatch findTool(Object object, ItemStack itemStack) {
        for (String[] stringArray : TOOLS) {
            Object object2 = ToolRewardFix.invokeNoArgs(object, stringArray[0]);
            if (object2 == null) continue;
            Object object3 = ToolRewardFix.invokeSingleArg(object2, stringArray[1], itemStack);
            if (Boolean.TRUE.equals(object3)) {
                return new ToolMatch(object2);
            }
            Object object4 = ToolRewardFix.invokeNoArgs(object2, "getItem");
            if (object4 == null || !ToolRewardFix.looksLikeSameTool(itemStack, object4)) continue;
            return new ToolMatch(object2);
        }
        return null;
    }

    private static boolean looksLikeSameTool(Object object, Object object2) {
        try {
            Object object3 = ToolRewardFix.invokeNoArgs(object, "getType");
            Object object4 = ToolRewardFix.invokeNoArgs(object2, "getType");
            if (object3 == null || object4 == null || !object3.equals(object4)) {
                return false;
            }
            Object object5 = ToolRewardFix.invokeNoArgs(object, "getItemMeta");
            Object object6 = ToolRewardFix.invokeNoArgs(object2, "getItemMeta");
            if (object5 == null || object6 == null) {
                return false;
            }
            String string = ToolRewardFix.stringValue(ToolRewardFix.invokeNoArgs(object5, "getDisplayName"));
            String string2 = ToolRewardFix.stringValue(ToolRewardFix.invokeNoArgs(object6, "getDisplayName"));
            if (string != null && string2 != null) {
                if (string.equals(string2)) {
                    return true;
                }
                if (ToolRewardFix.normalizeName(string).equals(ToolRewardFix.normalizeName(string2))) {
                    return true;
                }
            }
            Integer n = ToolRewardFix.customModelData(object5);
            Integer n2 = ToolRewardFix.customModelData(object6);
            return n != null && n2 != null && n.equals(n2);
        }
        catch (Throwable throwable) {
            return false;
        }
    }

    private static Integer customModelData(Object object) {
        try {
            Integer n;
            Object object2 = ToolRewardFix.invokeNoArgs(object, "hasCustomModelData");
            if (!Boolean.TRUE.equals(object2)) {
                return null;
            }
            Object object3 = ToolRewardFix.invokeNoArgs(object, "getCustomModelData");
            if (object3 instanceof Number) {
                Number number = (Number)object3;
                n = number.intValue();
            } else {
                n = null;
            }
            return n;
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    private static String normalizeName(String string) {
        if (string == null) {
            return "";
        }
        return string.replaceAll("(?i)\u00a7[0-9A-FK-ORX]", "").replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }

    private static Object resolveToolsFeature() {
        try {
            Class<?> clazz = Class.forName("exe.gurbaksh.core.FeatureModule");
            Class<?> clazz2 = Class.forName("exe.gurbaksh.tools.Tools");
            Method method = clazz.getMethod("getPlugin", Class.class);
            return method.invoke(null, clazz2);
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    private static boolean isItemStack(Object object) {
        if (object == null) {
            return false;
        }
        for (Class<?> clazz = object.getClass(); clazz != null; clazz = clazz.getSuperclass()) {
            if (!"org.bukkit.inventory.ItemStack".equals(clazz.getName())) continue;
            return true;
        }
        return false;
    }

    private static Method findArrayMethod(Class<?> clazz, String string) {
        for (Method method : clazz.getMethods()) {
            Class<?> clazz2;
            if (!method.getName().equals(string) || method.getParameterCount() != 1 || !(clazz2 = method.getParameterTypes()[0]).isArray() || !"org.bukkit.inventory.ItemStack".equals(clazz2.getComponentType().getName())) continue;
            return method;
        }
        return null;
    }

    private static Object invokeNoArgs(Object object, String string) {
        if (object == null) {
            return null;
        }
        try {
            Method method = object.getClass().getMethod(string, new Class[0]);
            return method.invoke(object, new Object[0]);
        }
        catch (Throwable throwable) {
            return null;
        }
    }

    private static Object invokeSingleArg(Object object, String string, Object object2) {
        if (object == null) {
            return null;
        }
        try {
            for (Method method : object.getClass().getMethods()) {
                if (!method.getName().equals(string) || method.getParameterCount() != 1) continue;
                Class<?> clazz = method.getParameterTypes()[0];
                if (object2 != null && !ToolRewardFix.wrap(clazz).isAssignableFrom(object2.getClass())) continue;
                return method.invoke(object, object2);
            }
        }
        catch (Throwable throwable) { CoreLog.warn("ToolRewardFix", throwable); }
        return null;
    }

    private static Class<?> wrap(Class<?> clazz) {
        if (!clazz.isPrimitive()) {
            return clazz;
        }
        if (clazz == Integer.TYPE) {
            return Integer.class;
        }
        if (clazz == Long.TYPE) {
            return Long.class;
        }
        if (clazz == Boolean.TYPE) {
            return Boolean.class;
        }
        if (clazz == Byte.TYPE) {
            return Byte.class;
        }
        if (clazz == Short.TYPE) {
            return Short.class;
        }
        if (clazz == Float.TYPE) {
            return Float.class;
        }
        if (clazz == Double.TYPE) {
            return Double.class;
        }
        if (clazz == Character.TYPE) {
            return Character.class;
        }
        return clazz;
    }

    private static int intValue(Object object, int n) {
        int n2;
        if (object instanceof Number) {
            Number number = (Number)object;
            n2 = number.intValue();
        } else {
            n2 = n;
        }
        return n2;
    }

    private static String stringValue(Object object) {
        String string;
        return object instanceof String ? (string = (String)object) : null;
    }

    private static final class ToolMatch {
        final Object tool;

        ToolMatch(Object object) {
            this.tool = object;
        }
    }
}

