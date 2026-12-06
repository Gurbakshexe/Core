package exe.gurbaksh.rtp.manager;

import exe.gurbaksh.core.utils.CoreLog;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

public final class RTPAsyncSearch {
    private static final Class<?> BUKKIT_CLASS;
    private static final Class<?> SERVER_CLASS;
    private static final Class<?> WORLD_CLASS;
    private static final Class<?> LOCATION_CLASS;
    private static final Class<?> PLUGIN_CLASS;
    private static final Class<?> REGION_SCHEDULER_CLASS;
    private static final Method BUKKIT_GET_SERVER;
    private static final Method SERVER_GET_REGION_SCHEDULER;
    private static final Method WORLD_GET_CHUNK_ASYNC;
    private static final Method WORLD_GET_ENVIRONMENT;
    private static final Method WORLD_GET_HIGHEST_Y;
    private static final Method REGION_RUN;
    private static final Constructor<?> LOCATION_CONSTRUCTOR;

    private RTPAsyncSearch() {
    }

    public static void search(Object object, Object object2, int n, int n2, int n3, int n4, int n5, int n6, CompletableFuture<Object> completableFuture) {
        if (completableFuture == null || completableFuture.isDone()) {
            return;
        }
        if (n6 >= n5) {
            completableFuture.complete(null);
            return;
        }
        int n7 = Math.max(1, n2 - n);
        int n8 = Math.max(1, n4 - n3);
        int n9 = n + ThreadLocalRandom.current().nextInt(n7);
        int n10 = n3 + ThreadLocalRandom.current().nextInt(n8);
        try {
            CompletableFuture completableFuture2 = (CompletableFuture)WORLD_GET_CHUNK_ASYNC.invoke(object2, n9 >> 4, n10 >> 4, true);
            completableFuture2.whenComplete((object3, throwable) -> {
                if (throwable != null || object3 == null) {
                    RTPAsyncSearch.retry(object, object2, n, n2, n3, n4, n5, n6, completableFuture);
                    return;
                }
                RTPAsyncSearch.scheduleSafetyCheck(object, object2, n9, n10, n, n2, n3, n4, n5, n6, completableFuture);
            });
        }
        catch (Throwable throwable2) {
            RTPAsyncSearch.retry(object, object2, n, n2, n3, n4, n5, n6, completableFuture);
        }
    }

    private static void scheduleSafetyCheck(Object object, Object object2, int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8, CompletableFuture<Object> completableFuture) {
        try {
            Object object4 = RTPAsyncSearch.pluginOf(object);
            Object object5 = BUKKIT_GET_SERVER.invoke(null, new Object[0]);
            Object object6 = SERVER_GET_REGION_SCHEDULER.invoke(object5, new Object[0]);
            Object obj = LOCATION_CONSTRUCTOR.newInstance(object2, n, 0.0, n2);
            Consumer<Object> consumer = object3 -> {
                if (completableFuture.isDone()) {
                    return;
                }
                try {
                    int n9 = RTPAsyncSearch.findSafeY(object, object2, n, n2);
                    if (n9 != -1) {
                        Object safeLocation = LOCATION_CONSTRUCTOR.newInstance(object2, (double)n + 0.5, n9, (double)n2 + 0.5);
                        Method method = object.getClass().getMethod("isLocationSafe", LOCATION_CLASS);
                        if (((Boolean)method.invoke(object, safeLocation)).booleanValue()) {
                            completableFuture.complete(safeLocation);
                            return;
                        }
                    }
                }
                catch (Throwable throwable) { CoreLog.warn("RTPAsyncSearch", throwable); }
                RTPAsyncSearch.retry(object, object2, n3, n4, n5, n6, n7, n8, completableFuture);
            };
            REGION_RUN.invoke(object6, object4, obj, consumer);
        }
        catch (Throwable throwable) {
            RTPAsyncSearch.retry(object, object2, n3, n4, n5, n6, n7, n8, completableFuture);
        }
    }

    private static int findSafeY(Object object, Object object2, int n, int n2) throws Exception {
        Object object3 = WORLD_GET_ENVIRONMENT.invoke(object2, new Object[0]);
        if ("NETHER".equalsIgnoreCase(String.valueOf(object3))) {
            Method method = object.getClass().getDeclaredMethod("findSafeNetherY", WORLD_CLASS, Integer.TYPE, Integer.TYPE);
            method.setAccessible(true);
            return (Integer)method.invoke(object, object2, n, n2);
        }
        return (Integer)WORLD_GET_HIGHEST_Y.invoke(object2, n, n2) + 1;
    }

    private static Object pluginOf(Object object) throws Exception {
        Field field = object.getClass().getDeclaredField("plugin");
        field.setAccessible(true);
        return field.get(object);
    }

    private static void retry(Object object, Object object2, int n, int n2, int n3, int n4, int n5, int n6, CompletableFuture<Object> completableFuture) {
        if (!completableFuture.isDone()) {
            RTPAsyncSearch.search(object, object2, n, n2, n3, n4, n5, n6 + 1, completableFuture);
        }
    }

    static {
        try {
            BUKKIT_CLASS = Class.forName("org.bukkit.Bukkit");
            SERVER_CLASS = Class.forName("org.bukkit.Server");
            WORLD_CLASS = Class.forName("org.bukkit.World");
            LOCATION_CLASS = Class.forName("org.bukkit.Location");
            PLUGIN_CLASS = Class.forName("org.bukkit.plugin.Plugin");
            REGION_SCHEDULER_CLASS = Class.forName("io.papermc.paper.threadedregions.scheduler.RegionScheduler");
            BUKKIT_GET_SERVER = BUKKIT_CLASS.getMethod("getServer", new Class[0]);
            SERVER_GET_REGION_SCHEDULER = SERVER_CLASS.getMethod("getRegionScheduler", new Class[0]);
            WORLD_GET_CHUNK_ASYNC = WORLD_CLASS.getMethod("getChunkAtAsync", Integer.TYPE, Integer.TYPE, Boolean.TYPE);
            WORLD_GET_ENVIRONMENT = WORLD_CLASS.getMethod("getEnvironment", new Class[0]);
            WORLD_GET_HIGHEST_Y = WORLD_CLASS.getMethod("getHighestBlockYAt", Integer.TYPE, Integer.TYPE);
            REGION_RUN = REGION_SCHEDULER_CLASS.getMethod("run", PLUGIN_CLASS, LOCATION_CLASS, Consumer.class);
            LOCATION_CONSTRUCTOR = LOCATION_CLASS.getConstructor(WORLD_CLASS, Double.TYPE, Double.TYPE, Double.TYPE);
        }
        catch (ReflectiveOperationException reflectiveOperationException) {
            throw new ExceptionInInitializerError(reflectiveOperationException);
        }
    }
}

