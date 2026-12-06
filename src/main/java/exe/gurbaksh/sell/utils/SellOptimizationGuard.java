package exe.gurbaksh.sell.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.utils.SellCopperItems;
import exe.gurbaksh.sell.utils.SellUpdatedItems;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

public final class SellOptimizationGuard {
    private static final String MARKER = ".core-material-count";

    private SellOptimizationGuard() {
    }

    public static void ensureCopperItems(File file) {
        if (SellOptimizationGuard.needsRefresh(file, "copper")) {
            SellCopperItems.ensureCopperItems(file);
            SellOptimizationGuard.markRefreshed(file, "copper");
        }
    }

    public static void ensureUpdatedItems(File file) {
        if (SellOptimizationGuard.needsRefresh(file, "updated")) {
            SellUpdatedItems.ensureUpdatedItems(file);
            SellOptimizationGuard.markRefreshed(file, "updated");
        }
    }

    private static boolean needsRefresh(File file, String string) {
        if (file == null) {
            return false;
        }
        int n = SellOptimizationGuard.materialCount();
        if (n < 0) {
            return true;
        }
        File file2 = new File(file, ".core-material-count-" + string);
        if (!file2.isFile()) {
            return true;
        }
        try {
            String string2 = Files.readString(file2.toPath(), StandardCharsets.US_ASCII).trim();
            return Integer.parseInt(string2) != n;
        }
        catch (Exception exception) {
            return true;
        }
    }

    private static void markRefreshed(File file, String string) {
        int n = SellOptimizationGuard.materialCount();
        if (file == null || n < 0) {
            return;
        }
        try {
            if (!file.exists()) {
                file.mkdirs();
            }
            Files.writeString(new File(file, ".core-material-count-" + string).toPath(), (CharSequence)Integer.toString(n), StandardCharsets.US_ASCII, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
        catch (IOException iOException) { CoreLog.warn("SellOptimizationGuard", iOException); }
    }

    private static int materialCount() {
        try {
            Class<?> clazz = Class.forName("org.bukkit.Material", false, SellOptimizationGuard.class.getClassLoader());
            Object[] objArray = clazz.getEnumConstants();
            return objArray == null ? -1 : objArray.length;
        }
        catch (Throwable throwable) {
            return -1;
        }
    }
}

