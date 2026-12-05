package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.CoreLog;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

public final class SpawnerType {
    public final String id;
    public final String display;
    public final int speedSeconds;
    public final int storagePerSpawner;
    public final int guiSize;
    public final int stacksPerPage;
    public final int antiEspRadius;
    public final String guiTitle;
    public final String spawnerItemName;
    public final List<String> spawnerItemLore;
    public final String storageLine;
    public final GuiItem sellAll;
    public final GuiItem dropAll;
    public final GuiItem info;
    public final GuiItem previous;
    public final GuiItem next;
    public final List<Drop> drops;

    private SpawnerType(String string, String string2, int n, int n2, int n3, int n4, int n5, String string3, String string4, List<String> list, String string5, GuiItem guiItem, GuiItem guiItem2, GuiItem guiItem3, GuiItem guiItem4, GuiItem guiItem5, List<Drop> list2) {
        this.id = string;
        this.display = string2;
        this.speedSeconds = Math.max(1, n);
        this.storagePerSpawner = Math.max(1, n2);
        this.guiSize = SpawnerType.normalizeGuiSize(n3);
        this.stacksPerPage = Math.max(1, Math.min(this.guiSize, n4));
        this.antiEspRadius = Math.max(1, n5);
        this.guiTitle = string3;
        this.spawnerItemName = string4;
        this.spawnerItemLore = List.copyOf(list);
        this.storageLine = string5;
        this.sellAll = guiItem;
        this.dropAll = guiItem2;
        this.info = guiItem3;
        this.previous = guiItem4;
        this.next = guiItem5;
        this.drops = List.copyOf(list2);
    }

    public static SpawnerType load(String string, File file) {
        Object object;
        Object object22;
        YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration((File)file);
        ArrayList<Drop> arrayList = new ArrayList<Drop>();
        for (Object object22 : yamlConfiguration.getStringList("Generated_Items")) {
            Material material;
            object = ((String)object22).split(":");
            if (((String[])object).length < 3 || (material = Material.matchMaterial((String)object[0].trim().toUpperCase(Locale.ROOT))) == null || !material.isItem()) continue;
            try {
                arrayList.add(new Drop(material, Long.parseLong(((String)object[1]).trim()), Double.parseDouble(((String)object[2]).trim())));
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("SpawnerType", numberFormatException); }
        }
        Object object3 = SpawnerType.pretty(string);
        object22 = yamlConfiguration.getStringList("SpawnerItem_lore");
        if (!object22.isEmpty() && !((String)(object = ColorUtils.stripColors((String)object22.get(0)).trim())).isBlank()) {
            object3 = object;
        }
        return new SpawnerType(string.toUpperCase(Locale.ROOT), (String)object3, yamlConfiguration.getInt("Generation_Speed", 60), yamlConfiguration.getInt("Spawner_storage", 670), yamlConfiguration.getInt("GUI_Size", 54), yamlConfiguration.getInt("Stacks_per_page", 45), yamlConfiguration.getInt("AntiESP_radius", 15), yamlConfiguration.getString("Gui_Title", "#545657%amount% " + (String)object3 + " spawners"), yamlConfiguration.getString("SpawnerItem_name", "&dSpawner"), (List<String>)object22, yamlConfiguration.getString("selling.confirm-menu.info.storage-line", "#00fc88%amount% &f%item%"), SpawnerType.guiItem(yamlConfiguration, "SellAll", 48, Material.GOLD_INGOT), SpawnerType.guiItem(yamlConfiguration, "DropAll", 50, Material.DROPPER), SpawnerType.guiItem(yamlConfiguration, "Info", 49, Material.PAPER), SpawnerType.guiItem(yamlConfiguration, "Previous_Page", 45, Material.ARROW), SpawnerType.guiItem(yamlConfiguration, "Next_Page", 53, Material.ARROW), arrayList);
    }

    private static GuiItem guiItem(YamlConfiguration yamlConfiguration, String string, int n, Material material) {
        List list;
        Material material2 = Material.matchMaterial((String)yamlConfiguration.getString(string + ".Material", material.name()));
        if (material2 == null) {
            material2 = material;
        }
        if ((list = yamlConfiguration.getStringList(string + ".Lore")).isEmpty()) {
            list = yamlConfiguration.getStringList(string + ".lore");
        }
        return new GuiItem(yamlConfiguration.getInt(string + ".slot", n), yamlConfiguration.getString(string + ".Name", ""), material2, list);
    }

    private static int normalizeGuiSize(int n) {
        int n2 = Math.max(1, Math.min(6, (n + 8) / 9));
        return n2 * 9;
    }

    private static String pretty(String string) {
        String string2 = string.toLowerCase(Locale.ROOT).replace('_', ' ');
        StringBuilder stringBuilder = new StringBuilder();
        boolean bl = true;
        for (char c : string2.toCharArray()) {
            if (bl && Character.isLetter(c)) {
                stringBuilder.append(Character.toUpperCase(c));
                bl = false;
                continue;
            }
            stringBuilder.append(c);
            if (c != ' ') continue;
            bl = true;
        }
        return stringBuilder.toString();
    }

    public static final class GuiItem {
        public final int slot;
        public final String name;
        public final Material material;
        public final List<String> lore;

        GuiItem(int n, String string, Material material, List<String> list) {
            this.slot = n;
            this.name = string;
            this.material = material;
            this.lore = List.copyOf(list);
        }
    }

    public static final class Drop {
        public final Material material;
        public final long amount;
        public final double price;

        Drop(Material material, long l, double d) {
            this.material = material;
            this.amount = Math.max(0L, l);
            this.price = Math.max(0.0, d);
        }
    }
}

