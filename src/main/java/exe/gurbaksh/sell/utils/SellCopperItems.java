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
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Material;

public final class SellCopperItems {
    private static final Pattern PRICE_KEY = Pattern.compile("^\\s{2,}([A-Z0-9_]+)\\s*:");

    private SellCopperItems() {
    }

    public static void ensureCopperItems(File file) {
        block31: {
            if (file == null) {
                return;
            }
            try {
                Object object;
                Object object3;
                if (!file.exists() && !file.mkdirs()) {
                    return;
                }
                File file2 = new File(file, "copper.yml");
                HashSet<String> hashSet = new HashSet<String>();
                if (file2.isFile()) {
                    object3 = Files.newBufferedReader(file2.toPath(), StandardCharsets.UTF_8);
                    try {
                        String string;
                        boolean bl = false;
                        while ((string = ((BufferedReader)object3).readLine()) != null) {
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
                            Matcher object22 = PRICE_KEY.matcher(string);
                            if (!object22.find()) continue;
                            hashSet.add(object22.group(1));
                        }
                    }
                    finally {
                        if (object3 != null) {
                            ((BufferedReader)object3).close();
                        }
                    }
                }
                List<Material> copperMaterials = new ArrayList<Material>();
                for (Material material : Material.values()) {
                    String string;
                    if (material == null || !material.isItem() || !(string = material.name()).contains("COPPER") || string.startsWith("LEGACY_") || hashSet.contains(string)) continue;
                    copperMaterials.add(material);
                }
                copperMaterials.sort(Comparator.comparing(Enum::name));
                if (!file2.exists()) {
                    object = Files.newBufferedWriter(file2.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);
                    try {
                        SellCopperItems.writeHeader((BufferedWriter)object);
                        Iterator<Material> iterator = copperMaterials.iterator();
                        while (iterator.hasNext()) {
                            Material material = iterator.next();
                            SellCopperItems.writeEntry((BufferedWriter)object, material);
                        }
                        break block31;
                    }
                    finally {
                        if (object != null) {
                            ((BufferedWriter)object).close();
                        }
                    }
                }
                if (copperMaterials.isEmpty()) break block31;
                object = Files.readString(file2.toPath(), StandardCharsets.UTF_8);
                try (BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter((OutputStream)new FileOutputStream(file2, true), StandardCharsets.UTF_8));){
                    if (!(((String)object).isEmpty() || ((String)object).endsWith("\n") || ((String)object).endsWith("\r"))) {
                        bufferedWriter.newLine();
                    }
                    Iterator<Material> iterator = copperMaterials.iterator();
                    while (iterator.hasNext()) {
                        Material material = iterator.next();
                        SellCopperItems.writeEntry(bufferedWriter, material);
                    }
                }
            }
            catch (Throwable throwable) { CoreLog.warn("SellCopperItems", throwable); }
        }
    }

    private static void writeEntry(BufferedWriter bufferedWriter, Material material) throws IOException {
        bufferedWriter.write("  " + material.name() + ": " + SellSafePricing.yamlPrice(material));
        bufferedWriter.newLine();
    }

    private static void writeHeader(BufferedWriter bufferedWriter) throws IOException {
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.write("# Sell - Copper Items");
        bufferedWriter.newLine();
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.write("# Automatically includes every current/future COPPER item.");
        bufferedWriter.newLine();
        bufferedWriter.write("# Prices are intentionally conservative to reduce crafting exploits.");
        bufferedWriter.newLine();
        bufferedWriter.write("# Existing prices are never overwritten.");
        bufferedWriter.newLine();
        bufferedWriter.write("# ================================================================");
        bufferedWriter.newLine();
        bufferedWriter.newLine();
        bufferedWriter.write("prices:");
        bufferedWriter.newLine();
    }
}

