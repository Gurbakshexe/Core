package exe.gurbaksh.sell.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.utils.SellSafePricing;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Material;

public final class SellUpdatedItems {
    private static final Pattern PRICE_KEY = Pattern.compile("^\\s{2,}([A-Z0-9_]+)\\s*:");

    private SellUpdatedItems() {
    }

    public static void ensureUpdatedItems(File file2) {
        block22: {
            if (file2 == null) {
                return;
            }
            try {
                Object object;
                if (!file2.exists() && !file2.mkdirs()) {
                    return;
                }
                File file3 = new File(file2, "updated-items.yml");
                HashSet<String> hashSet = new HashSet<String>();
                File[] fileArray = file2.listFiles((file, string) -> string != null && string.toLowerCase(Locale.ROOT).endsWith(".yml"));
                if (fileArray != null) {
                    for (File file4 : fileArray) {
                        SellUpdatedItems.collectConfigured(file4, hashSet);
                    }
                }
                ArrayList<Material> arrayList = new ArrayList<Material>();
                for (Material material : Material.values()) {
                    String string2;
                    if (material == null || !material.isItem() || "AIR".equals(string2 = material.name()) || string2.startsWith("LEGACY_") || string2.contains("COPPER") || hashSet.contains(string2)) continue;
                    arrayList.add(material);
                }
                arrayList.sort(Comparator.comparing(Enum::name));
                if (!file3.exists()) {
                    object = Files.newBufferedWriter(file3.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);
                    try {
                        SellUpdatedItems.writeHeader((BufferedWriter)object);
                        Iterator iterator = arrayList.iterator();
                        while (iterator.hasNext()) {
                            Material material = (Material)iterator.next();
                            SellUpdatedItems.writeEntry((BufferedWriter)object, material);
                        }
                        break block22;
                    }
                    finally {
                        if (object != null) {
                            ((BufferedWriter)object).close();
                        }
                    }
                }
                if (arrayList.isEmpty()) break block22;
                object = Files.readString(file3.toPath(), StandardCharsets.UTF_8);
                try (BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter((OutputStream)new FileOutputStream(file3, true), StandardCharsets.UTF_8));){
                    if (!(((String)object).isEmpty() || ((String)object).endsWith("\n") || ((String)object).endsWith("\r"))) {
                        bufferedWriter.newLine();
                    }
                    Iterator iterator = arrayList.iterator();
                    while (iterator.hasNext()) {
                        Material material;
                        material = (Material)iterator.next();
                        SellUpdatedItems.writeEntry(bufferedWriter, material);
                    }
                }
            }
            catch (Throwable throwable) { CoreLog.warn("SellUpdatedItems", throwable); }
        }
    }

    private static void writeEntry(BufferedWriter bufferedWriter, Material material) throws IOException {
        bufferedWriter.write("  " + material.name() + ": " + SellSafePricing.yamlPrice(material));
        bufferedWriter.newLine();
    }

    private static void collectConfigured(File file, Set<String> set) {
        if (file == null || !file.isFile()) {
            return;
        }
        try (BufferedReader bufferedReader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8);){
            String string;
            boolean bl = false;
            while ((string = bufferedReader.readLine()) != null) {
                String string2 = string.trim();
                if (string2.equals("prices:")) {
                    bl = true;
                    continue;
                }
                if (!bl || string2.isEmpty() || string2.startsWith("#")) continue;
                if (!Character.isWhitespace(string.charAt(0))) {
                    bl = false;
                    continue;
                }
                Matcher matcher = PRICE_KEY.matcher(string);
                if (!matcher.find()) continue;
                set.add(matcher.group(1));
            }
        }
        catch (IOException iOException) { CoreLog.warn("SellUpdatedItems", iOException); }
    }

    private static void writeHeader(BufferedWriter bufferedWriter) throws IOException {
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.write("# Sell - New / Updated Minecraft Items");
        bufferedWriter.newLine();
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.write("# Automatically populated from the server's current Material list.");
        bufferedWriter.newLine();
        bufferedWriter.write("# New entries receive LOW economy-safe starter prices.");
        bufferedWriter.newLine();
        bufferedWriter.write("# Existing values are never overwritten.");
        bufferedWriter.newLine();
        bufferedWriter.write("# Review/edit these prices for your own economy when convenient.");
        bufferedWriter.newLine();
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.newLine();
        bufferedWriter.write("prices:");
        bufferedWriter.newLine();
    }
}

