package exe.gurbaksh.sell.utils;

import java.util.Locale;
import org.bukkit.Material;

public final class SellSafePricing {
    private SellSafePricing() {
    }

    public static double price(Material material) {
        if (material == null) {
            return 0.1;
        }
        String string = material.name();
        if (string.contains("COPPER")) {
            if (string.equals("RAW_COPPER")) {
                return 0.75;
            }
            if (string.equals("COPPER_INGOT")) {
                return 1.0;
            }
            if (string.equals("COPPER_BLOCK") || string.equals("RAW_COPPER_BLOCK")) {
                return 8.0;
            }
            if (string.contains("ORE")) {
                return 0.75;
            }
            if (string.contains("SLAB")) {
                return 0.2;
            }
            if (string.contains("STAIRS")) {
                return 0.3;
            }
            if (string.contains("DOOR")) {
                return 0.35;
            }
            if (string.contains("TRAPDOOR")) {
                return 0.35;
            }
            if (string.contains("GRATE")) {
                return 0.35;
            }
            if (string.contains("BULB")) {
                return 0.35;
            }
            return 0.4;
        }
        if (string.endsWith("_NUGGET")) {
            return 0.05;
        }
        if (string.endsWith("_INGOT")) {
            return 0.5;
        }
        if (string.startsWith("RAW_") && !string.endsWith("_BLOCK")) {
            return 0.35;
        }
        if (string.endsWith("_ORE")) {
            return 0.35;
        }
        if (string.endsWith("_BLOCK")) {
            return 2.5;
        }
        if (string.endsWith("_SLAB")) {
            return 0.1;
        }
        if (string.endsWith("_STAIRS")) {
            return 0.15;
        }
        if (string.endsWith("_DOOR") || string.endsWith("_TRAPDOOR")) {
            return 0.15;
        }
        if (string.endsWith("_SWORD") || string.endsWith("_PICKAXE") || string.endsWith("_AXE") || string.endsWith("_SHOVEL") || string.endsWith("_HOE")) {
            return 0.5;
        }
        if (string.endsWith("_HELMET") || string.endsWith("_CHESTPLATE") || string.endsWith("_LEGGINGS") || string.endsWith("_BOOTS")) {
            return 0.5;
        }
        return 0.1;
    }

    public static String yamlPrice(Material material) {
        return String.format(Locale.ROOT, "%.2f", SellSafePricing.price(material));
    }
}

