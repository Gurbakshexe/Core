package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.spawners.LocationKey;
import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerDropContext;
import exe.gurbaksh.spawners.SpawnerItemPresentation;
import exe.gurbaksh.spawners.SpawnerType;
import exe.gurbaksh.spawners.SpawnerVisuals;
import exe.gurbaksh.spawners.Spawners;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public final class SpawnerManager {
    private final Spawners plugin;
    private final Map<String, SpawnerType> types = new LinkedHashMap<String, SpawnerType>();
    private final ConcurrentHashMap<LocationKey, SpawnerData> data = new ConcurrentHashMap();
    private final File dataFile;
    private final NamespacedKey typeKey;
    private volatile boolean dirty;

    SpawnerManager(Spawners spawners) {
        this.plugin = spawners;
        this.dataFile = new File(spawners.getDataFolder(), "Data/spawners.properties");
        this.typeKey = new NamespacedKey((Plugin)spawners, "spawner_type");
    }

    public void reloadTypes() {
        this.types.clear();
        for (String string : List.of("Skeleton", "Zombie", "Creeper", "Blaze", "Zombified_piglin", "Spider", "Iron_golem", "Cow", "Pig")) {
            File file = new File(this.plugin.getDataFolder(), "SpawnerTypes/" + string + ".yml");
            if (!file.isFile()) continue;
            SpawnerType spawnerType = SpawnerType.load(string, file);
            this.types.put(spawnerType.id, spawnerType);
        }
    }

    public Collection<String> typeNames() {
        return List.copyOf(this.types.keySet());
    }

    public Collection<Map.Entry<LocationKey, SpawnerData>> entries() {
        return List.copyOf(this.data.entrySet());
    }

    public SpawnerType type(String string) {
        return string == null ? null : this.types.get(SpawnerManager.normalize(string));
    }

    public SpawnerData get(Location location) {
        return location == null ? null : this.data.get(LocationKey.of(location));
    }

    public SpawnerData create(Location location, String string, int n) {
        SpawnerVisuals.applyBlock(location, string);
        SpawnerData spawnerData = new SpawnerData(SpawnerManager.normalize(string), Math.max(1, n), System.currentTimeMillis());
        this.data.put(LocationKey.of(location), spawnerData);
        this.dirty = true;
        this.plugin.visibility().refreshLocation(location);
        return spawnerData;
    }

    public void remove(Location location) {
        if (location == null) {
            return;
        }
        this.data.remove(LocationKey.of(location));
        this.dirty = true;
        this.plugin.visibility().refreshLocation(location);
    }

    public ItemStack item(String string, int n) {
        SpawnerType spawnerType = this.type(string);
        String string2 = spawnerType == null ? SpawnerManager.normalize(string) : spawnerType.id;
        ItemStack itemStack = new ItemStack(Material.SPAWNER, Math.max(1, Math.min(64, n)));
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta != null) {
            ColorUtils.color(spawnerType == null ? "&dSpawner" : spawnerType.spawnerItemName);
            ArrayList<String> arrayList = new ArrayList<String>();
            if (spawnerType != null && !spawnerType.spawnerItemLore.isEmpty()) {
                for (String string3 : spawnerType.spawnerItemLore) {
                    arrayList.add(ColorUtils.color(string3));
                }
            } else {
                arrayList.add(ColorUtils.color("&7" + (spawnerType == null ? string2 : spawnerType.display)));
            }
            itemMeta.setLore(arrayList);
            itemMeta.getPersistentDataContainer().set(this.typeKey, PersistentDataType.STRING, string2);
            ItemMeta itemMeta2 = itemMeta;
            SpawnerItemPresentation.apply(itemMeta2, spawnerType, string2);
            itemStack.setItemMeta(itemMeta2);
        }
        return itemStack;
    }

    public String itemType(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() != Material.SPAWNER) {
            return null;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta == null) {
            return null;
        }
        String string = (String)itemMeta.getPersistentDataContainer().get(this.typeKey, PersistentDataType.STRING);
        return string == null ? null : SpawnerManager.normalize(string);
    }

    public void generate() {
        long l = System.currentTimeMillis();
        for (Map.Entry<LocationKey, SpawnerData> entry : this.data.entrySet()) {
            SpawnerType spawnerType;
            SpawnerData spawnerData = entry.getValue();
            if (l < spawnerData.nextGeneration || (spawnerType = this.type(spawnerData.type)) == null || !SpawnerVisuals.isChunkLoaded(this.location(entry.getKey()))) continue;
            spawnerData.nextGeneration = l + (long)spawnerType.speedSeconds * 1000L;
            long l2 = this.capacity(spawnerData, spawnerType);
            long l3 = Math.max(0L, l2 - spawnerData.stored());
            if (l3 <= 0L) continue;
            boolean bl = false;
            for (SpawnerType.Drop drop : spawnerType.drops) {
                long l4;
                if (l3 <= 0L) break;
                try {
                    l4 = Math.multiplyExact(drop.amount, (long)spawnerData.amount);
                }
                catch (ArithmeticException arithmeticException) {
                    l4 = Long.MAX_VALUE;
                }
                long l5 = Math.min(l3, l4);
                if (l5 <= 0L) continue;
                spawnerData.storage.merge(drop.material.name(), l5, Long::sum);
                l3 -= l5;
                bl = true;
            }
            if (!bl) continue;
            this.dirty = true;
        }
    }

    public long capacity(SpawnerData spawnerData, SpawnerType spawnerType) {
        try {
            return Math.multiplyExact((long)spawnerType.storagePerSpawner, (long)spawnerData.amount);
        }
        catch (ArithmeticException arithmeticException) {
            return Long.MAX_VALUE;
        }
    }

    public double sellValue(Location location) {
        SpawnerType spawnerType;
        SpawnerData spawnerData = this.get(location);
        SpawnerType spawnerType2 = spawnerType = spawnerData == null ? null : this.type(spawnerData.type);
        if (spawnerData == null || spawnerType == null) {
            return 0.0;
        }
        double d = 0.0;
        for (SpawnerType.Drop drop : spawnerType.drops) {
            d += (double)spawnerData.storage.getOrDefault(drop.material.name(), 0L).longValue() * drop.price;
        }
        return d;
    }

    public double sellAll(Location location) {
        double d = this.sellValue(location);
        SpawnerData spawnerData = this.get(location);
        if (spawnerData != null && d > 0.0) {
            spawnerData.storage.clear();
            this.dirty = true;
        }
        return d;
    }

    public List<Map.Entry<String, Long>> stacks(SpawnerData spawnerData) {
        ArrayList<Map.Entry<String, Long>> arrayList = new ArrayList<Map.Entry<String, Long>>();
        ArrayList<String> arrayList2 = new ArrayList<String>(spawnerData.storage.keySet());
        arrayList2.sort(String.CASE_INSENSITIVE_ORDER);
        for (String string : arrayList2) {
            long l;
            for (long i = Math.max(0L, spawnerData.storage.getOrDefault(string, 0L)); i > 0L; i -= l) {
                l = Math.min(64L, i);
                arrayList.add(new AbstractMap.SimpleImmutableEntry<String, Long>(string, l));
            }
        }
        return arrayList;
    }

    public void withdrawStack(Location location, int n, Player player, boolean bl) {
        SpawnerData spawnerData = this.get(location);
        if (spawnerData == null) {
            return;
        }
        List<Map.Entry<String, Long>> list = this.stacks(spawnerData);
        if (n < 0 || n >= list.size()) {
            return;
        }
        Map.Entry<String, Long> entry = list.get(n);
        this.giveOrDrop(location, player, entry.getKey(), entry.getValue(), bl);
        this.decrement(spawnerData, entry.getKey(), entry.getValue());
    }

    public void dropPage(Location location, int n, int n2) {
        SpawnerData spawnerData = this.get(location);
        if (spawnerData == null) {
            return;
        }
        List<Map.Entry<String, Long>> list = this.stacks(spawnerData);
        int n3 = Math.max(0, n) * n2;
        int n4 = Math.min(list.size(), n3 + n2);
        ArrayList<Map.Entry<String, Long>> arrayList = new ArrayList<Map.Entry<String, Long>>(list.subList(Math.min(n3, list.size()), n4));
        for (Map.Entry entry : arrayList) {
            this.giveOrDrop(location, null, (String)entry.getKey(), (Long)entry.getValue(), true);
            this.decrement(spawnerData, (String)entry.getKey(), (Long)entry.getValue());
        }
    }

    private void giveOrDrop(Location location, Player player, String string, long l, boolean bl) {
        int n;
        Material material = Material.matchMaterial((String)string);
        if (material == null || l <= 0L) {
            return;
        }
        for (int i = (int)Math.min(Integer.MAX_VALUE, l); i > 0; i -= n) {
            n = Math.min(64, i);
            ItemStack itemStack = new ItemStack(material, n);
            if (bl || player == null) {
                if (location.getWorld() == null) continue;
                SpawnerDropContext.drop(location.getWorld(), location, itemStack);
                continue;
            }
            HashMap hashMap = player.getInventory().addItem(new ItemStack[]{itemStack});
            for (ItemStack itemStack2 : (Iterable<ItemStack>)(Iterable<?>)hashMap.values()) {
                if (location.getWorld() == null) continue;
                SpawnerDropContext.drop(location.getWorld(), location, itemStack2);
            }
        }
    }

    private void decrement(SpawnerData spawnerData, String string, long l) {
        long l2 = spawnerData.storage.getOrDefault(string, 0L) - l;
        if (l2 <= 0L) {
            spawnerData.storage.remove(string);
        } else {
            spawnerData.storage.put(string, l2);
        }
        this.dirty = true;
    }

    public void load() {
        this.data.clear();
        Properties properties = new Properties();
        if (this.dataFile.isFile()) {
            try (BufferedReader bufferedReader = Files.newBufferedReader(this.dataFile.toPath(), StandardCharsets.UTF_8);){
                properties.load(bufferedReader);
            }
            catch (IOException iOException) { CoreLog.warn("SpawnerManager", iOException); }
        }
        for (String string : properties.stringPropertyNames()) {
            try {
                String[] stringArray = string.split(":", 4);
                String[] stringArray2 = properties.getProperty(string).split("\\|", 4);
                LocationKey locationKey = new LocationKey(SpawnerManager.decode(stringArray[0]), Integer.parseInt(stringArray[1]), Integer.parseInt(stringArray[2]), Integer.parseInt(stringArray[3]));
                SpawnerData spawnerData = new SpawnerData(stringArray2[0], Integer.parseInt(stringArray2[1]), Long.parseLong(stringArray2[2]));
                if (stringArray2.length == 4 && !stringArray2[3].isEmpty()) {
                    for (String string2 : stringArray2[3].split(",")) {
                        String[] stringArray3 = string2.split("=", 2);
                        if (stringArray3.length != 2) continue;
                        spawnerData.storage.put(stringArray3[0], Long.parseLong(stringArray3[1]));
                    }
                }
                this.data.put(locationKey, spawnerData);
            }
            catch (Exception exception) { CoreLog.warn("SpawnerManager", exception); }
        }
        this.dirty = false;
    }

    public void save() {
        if (!this.dirty) {
            return;
        }
        Properties properties = new Properties();
        for (Map.Entry<LocationKey, SpawnerData> object : this.data.entrySet()) {
            LocationKey locationKey = object.getKey();
            SpawnerData spawnerData = object.getValue();
            StringJoiner stringJoiner = new StringJoiner(",");
            for (Map.Entry<String, Long> entry : spawnerData.storage.entrySet()) {
                stringJoiner.add(entry.getKey() + "=" + String.valueOf(entry.getValue()));
            }
            properties.setProperty(SpawnerManager.encode(locationKey.world()) + ":" + locationKey.x() + ":" + locationKey.y() + ":" + locationKey.z(), spawnerData.type + "|" + spawnerData.amount + "|" + spawnerData.nextGeneration + "|" + String.valueOf(stringJoiner));
        }
        try {
            File file = this.dataFile.getParentFile();
            if (file != null) {
                file.mkdirs();
            }
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(this.dataFile.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);){
                properties.store(bufferedWriter, "Core Spawners data");
            }
            this.dirty = false;
        }
        catch (IOException iOException) {
            this.plugin.getLogger().warning("Could not save Spawners data: " + iOException.getMessage());
        }
    }

    public void markDirty() {
        this.dirty = true;
    }

    public Location location(LocationKey locationKey) {
        World world = Bukkit.getWorld((String)locationKey.world());
        return world == null ? null : new Location(world, (double)locationKey.x(), (double)locationKey.y(), (double)locationKey.z());
    }

    private static String normalize(String string) {
        return string.toUpperCase(Locale.ROOT).replace(' ', '_');
    }

    private static String encode(String string) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(string.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String string) {
        return new String(Base64.getUrlDecoder().decode(string), StandardCharsets.UTF_8);
    }
}

