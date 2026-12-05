package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

public class HologramManager
implements Listener {
    private final Crates plugin;
    private final Map<String, List<HologramLine>> holograms = new ConcurrentHashMap<String, List<HologramLine>>();
    private final Map<Location, String> hologramLocations = new ConcurrentHashMap<Location, String>();
    private final Map<String, List<ArmorStand>> spawnedHolograms = new ConcurrentHashMap<String, List<ArmorStand>>();
    private ScheduledTask task;
    private final AtomicBoolean isReloading = new AtomicBoolean(false);

    public HologramManager(Crates plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
        this.loadAllHolograms();
        this.removeAllHologramEntities();
        this.spawnAllHologramsSync();
        this.startUpdateTask();
    }

    private void startUpdateTask() {
        this.stopUpdateTask();
        this.task = Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this.plugin, scheduledTask -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                for (Map.Entry<String, List<ArmorStand>> entry : this.spawnedHolograms.entrySet()) {
                    String crateName = entry.getKey();
                    List<ArmorStand> stands = entry.getValue();
                    List<HologramLine> lines = this.holograms.get(crateName);
                    if (lines == null || stands == null) continue;
                    for (int i = 0; i < stands.size(); ++i) {
                        ArmorStand stand = stands.get(i);
                        if (stand == null) continue;
                        int finalI = i;
                        String finalCrateName = crateName;
                        stand.getScheduler().run((Plugin)this.plugin, entityTask -> {
                            String pattern;
                            int start;
                            int end;
                            if (stand.isDead()) {
                                return;
                            }
                            int lineIndex = 0;
                            String text = "";
                            for (HologramLine line : lines) {
                                List<String> lineTexts = line.getLines();
                                for (int j = 0; j < lineTexts.size(); ++j) {
                                    if (lineIndex == finalI) {
                                        text = lineTexts.get(j);
                                        break;
                                    }
                                    ++lineIndex;
                                }
                                if (text.isEmpty()) continue;
                                break;
                            }
                            if (text.isEmpty()) {
                                return;
                            }
                            String formattedLine = text;
                            if (formattedLine.contains("%crate_keys_") && (end = formattedLine.indexOf("%", (start = formattedLine.indexOf(pattern = "%crate_keys_")) + pattern.length())) > start) {
                                String fullPlaceholder = formattedLine.substring(start, end + 1);
                                String cratePlaceholder = formattedLine.substring(start + pattern.length(), end);
                                int count = this.plugin.getKeyManager().getVirtualKeyCount(player, cratePlaceholder);
                                formattedLine = formattedLine.replace(fullPlaceholder, String.valueOf(count));
                            }
                            formattedLine = formattedLine.replace("%crate%", finalCrateName);
                            String string = ColorUtils.color(formattedLine);
                            ArmorStand armorStand = stand;
                            if (!Objects.equals(armorStand.getCustomName(), string)) {
                                armorStand.setCustomName(string);
                            }
                        }, null);
                    }
                }
            }
        }, 20L, 100L);
    }

    private void stopUpdateTask() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }

    public void spawnAllHologramsAsync() {
        Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> this.spawnAllHologramsSync(), 20L);
    }

    public void spawnAllHologramsSync() {
        if (this.isReloading.get()) {
            return;
        }
        this.removeAllHologramEntities();
        Map<Location, String> boundCrates = this.plugin.getDataManager().getAllBoundCrates();
        if (boundCrates.isEmpty()) {
            return;
        }
        for (Map.Entry<Location, String> entry : boundCrates.entrySet()) {
            Location location = entry.getKey();
            String crateName = entry.getValue();
            List<HologramLine> lines = this.holograms.get(crateName.toLowerCase());
            if (lines == null || lines.isEmpty()) continue;
            this.spawnHologramSync(location, crateName, lines);
        }
    }

    public void spawnHologramSync(Location location, String crateName, List<HologramLine> lines) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        Bukkit.getRegionScheduler().execute((Plugin)this.plugin, location, () -> {
            this.removeHologramsAtLocation(location);
            List<ArmorStand> spawned = new java.util.concurrent.CopyOnWriteArrayList<ArmorStand>();
            Location baseLoc = location.clone().add(0.5, 0.0, 0.5);
            int lineCount = 0;
            for (HologramLine line : lines) {
                List<String> lineTexts = line.getLines();
                double baseHeight = line.getHeight();
                for (int i = 0; i < lineTexts.size(); ++i) {
                    String text = lineTexts.get(i);
                    double offset = (double)i * -0.28;
                    Location spawnLoc = baseLoc.clone().add(0.0, baseHeight + offset, 0.0);
                    try {
                        ArmorStand armorStand = (ArmorStand)world.spawnEntity(spawnLoc, EntityType.ARMOR_STAND);
                        armorStand.setVisible(false);
                        armorStand.setGravity(false);
                        armorStand.setMarker(true);
                        armorStand.setInvulnerable(true);
                        armorStand.setSmall(true);
                        armorStand.setCustomNameVisible(true);
                        String formattedLine = text;
                        if (formattedLine.contains("%crate_keys_")) {
                            formattedLine = formattedLine.replaceAll("%crate_keys_[^%]*%", "0");
                        }
                        formattedLine = formattedLine.replace("%crate%", crateName);
                        String string = ColorUtils.color(formattedLine);
                        ArmorStand armorStand2 = armorStand;
                        if (!Objects.equals(armorStand2.getCustomName(), string)) {
                            armorStand2.setCustomName(string);
                        }
                        spawned.add(armorStand);
                        this.hologramLocations.put(spawnLoc, crateName);
                        ++lineCount;
                        continue;
                    }
                    catch (Exception exception) { CoreLog.warn("HologramManager", exception); }
                }
            }
            if (!spawned.isEmpty()) {
                this.spawnedHolograms.put(crateName.toLowerCase(), spawned);
            }
        });
    }

    public void spawnHologram(Location location, String crateName, List<HologramLine> lines) {
        this.spawnHologramSync(location, crateName, lines);
    }

    public void spawnAllHolograms() {
        this.spawnAllHologramsSync();
    }

    public void despawnHologram(String crateName) {
        List<ArmorStand> spawned = this.spawnedHolograms.remove(crateName.toLowerCase());
        if (spawned != null) {
            int removed = 0;
            for (ArmorStand stand : spawned) {
                if (stand == null) continue;
                this.removeStand(stand);
                ++removed;
            }
        }
    }

    public void despawnAllHolograms() {
        int totalRemoved = 0;
        for (List<ArmorStand> stands : this.spawnedHolograms.values()) {
            for (ArmorStand stand : stands) {
                if (stand == null) continue;
                this.removeStand(stand);
                ++totalRemoved;
            }
        }
        this.spawnedHolograms.clear();
        this.hologramLocations.clear();
    }

    public void removeAllHologramEntities() {
        int mapRemoved = 0;
        for (List<ArmorStand> stands : this.spawnedHolograms.values()) {
            for (ArmorStand stand : stands) {
                if (stand == null) continue;
                this.removeStand(stand);
                ++mapRemoved;
            }
        }
        this.spawnedHolograms.clear();
        this.hologramLocations.clear();
        this.cleanOrphanedArmorStands();
    }

    /** Removes an armor stand on the thread that owns it (its entity scheduler). */
    private void removeStand(ArmorStand stand) {
        if (!this.plugin.isEnabled()) {
            return;
        }
        try {
            stand.getScheduler().run((Plugin)this.plugin, removeTask -> stand.remove(), null);
        }
        catch (RuntimeException exception) { CoreLog.warn("HologramManager", exception); }
    }

    private static boolean isHologramStand(ArmorStand stand) {
        return stand.isMarker() && !stand.isVisible() && !stand.hasGravity() && stand.isSmall();
    }

    /** Removes unmanaged hologram armor stands around each bound crate, inside the region that owns it. */
    private void cleanOrphanedArmorStands() {
        if (!this.plugin.isEnabled()) {
            return;
        }
        for (Location bound : this.plugin.getDataManager().getAllBoundCrates().keySet()) {
            World world = bound.getWorld();
            if (world == null) continue;
            Bukkit.getRegionScheduler().execute((Plugin)this.plugin, bound, () -> {
                Location center = bound.clone().add(0.5, 2.0, 0.5);
                for (Entity entity : world.getNearbyEntities(center, 1.0, 8.0, 1.0, e -> e instanceof ArmorStand)) {
                    ArmorStand stand = (ArmorStand)entity;
                    if (!HologramManager.isHologramStand(stand) || this.isManaged(stand)) continue;
                    stand.remove();
                }
            });
        }
    }

    private boolean isManaged(ArmorStand stand) {
        for (List<ArmorStand> managed : this.spawnedHolograms.values()) {
            if (managed.contains(stand)) return true;
        }
        return false;
    }

    /** Must be called on the region thread that owns {@code location}. */
    private void removeHologramsAtLocation(Location location) {
        World world = location.getWorld();
        if (world != null) {
            Location center = location.clone().add(0.5, 2.0, 0.5);
            for (Entity entity : world.getNearbyEntities(center, 1.0, 8.0, 1.0, e -> e instanceof ArmorStand)) {
                ArmorStand stand = (ArmorStand)entity;
                if (!HologramManager.isHologramStand(stand)) continue;
                for (List<ArmorStand> managed : this.spawnedHolograms.values()) {
                    managed.remove(stand);
                }
                stand.remove();
            }
            this.spawnedHolograms.values().removeIf(List::isEmpty);
        }
        this.hologramLocations.keySet().removeIf(loc -> loc.getBlockX() == location.getBlockX() && loc.getBlockY() == location.getBlockY() && loc.getBlockZ() == location.getBlockZ() && Objects.equals(loc.getWorld(), location.getWorld()));
    }

    public void loadAllHolograms() {
        this.holograms.clear();
        File cratesDir = new File(this.plugin.getDataFolder(), "crates");
        if (!cratesDir.exists()) {
            return;
        }
        File[] files = cratesDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        int loadedCount = 0;
        for (File file : files) {
            String crateName = file.getName().replace(".yml", "");
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
            String rootKey = this.findRootKey(config);
            ConfigurationSection hologramSection = null;
            if (rootKey != null) {
                hologramSection = config.getConfigurationSection(rootKey + ".hologram");
            }
            if (hologramSection == null) {
                hologramSection = config.getConfigurationSection("hologram");
            }
            if (hologramSection == null) {
                for (String key : config.getKeys(false)) {
                    ConfigurationSection testSection = config.getConfigurationSection(key + ".hologram");
                    if (testSection == null) continue;
                    hologramSection = testSection;
                    break;
                }
            }
            if (hologramSection == null) continue;
            ArrayList<HologramLine> lines = new ArrayList<HologramLine>();
            for (String key : hologramSection.getKeys(false)) {
                ConfigurationSection lineSection = hologramSection.getConfigurationSection(key);
                if (lineSection == null) continue;
                double height = lineSection.getDouble("height", 0.0);
                List lineTexts = lineSection.getStringList("lines");
                HologramLine line = new HologramLine(height, lineTexts);
                lines.add(line);
            }
            lines.sort(Comparator.comparingDouble(HologramLine::getHeight));
            if (lines.isEmpty()) continue;
            this.holograms.put(crateName.toLowerCase(), lines);
            ++loadedCount;
        }
    }

    private String findRootKey(YamlConfiguration config) {
        Set<String> rootKeys = config.getKeys(false);
        for (String key : rootKeys) {
            if (!config.contains(key + ".inventory")) continue;
            return key;
        }
        for (String key : rootKeys) {
            if (!config.contains(key + ".rewards")) continue;
            return key;
        }
        for (String key : rootKeys) {
            if (!config.contains(key + ".hologram")) continue;
            return key;
        }
        if (!rootKeys.isEmpty()) {
            return (String)rootKeys.iterator().next();
        }
        return null;
    }

    public void reloadHolograms() {
        if (!this.isReloading.compareAndSet(false, true)) {
            return;
        }
        try {
            this.stopUpdateTask();
            this.removeAllHologramEntities();
            this.holograms.clear();
            this.loadAllHolograms();
            Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> {
                try {
                    this.removeAllHologramEntities();
                    Map<Location, String> boundCrates = this.plugin.getDataManager().getAllBoundCrates();
                    for (Map.Entry<Location, String> entry : boundCrates.entrySet()) {
                        Location location = entry.getKey();
                        String crateName = entry.getValue();
                        List<HologramLine> lines = this.holograms.get(crateName.toLowerCase());
                        if (lines == null || lines.isEmpty()) continue;
                        this.spawnHologramSync(location, crateName, lines);
                    }
                    this.startUpdateTask();
                }
                finally {
                    this.isReloading.set(false);
                }
            }, 10L);
        }
        catch (Exception e) {
            this.isReloading.set(false);
            CoreLog.error("HologramManager", e);
        }
    }

    public List<HologramLine> getHologramLines(String crateName) {
        return this.holograms.get(crateName.toLowerCase());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        player.getScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> this.updateHologramsForPlayer(player), null, 20L);
    }

    public void updateHologramsForPlayer(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        for (Map.Entry<String, List<ArmorStand>> entry : this.spawnedHolograms.entrySet()) {
            String crateName = entry.getKey();
            List<ArmorStand> stands = entry.getValue();
            List<HologramLine> lines = this.holograms.get(crateName);
            if (lines == null || stands == null) continue;
            for (int i = 0; i < stands.size(); ++i) {
                ArmorStand stand = stands.get(i);
                if (stand == null) continue;
                int finalI = i;
                String finalCrateName = crateName;
                stand.getScheduler().run((Plugin)this.plugin, entityTask -> {
                    String pattern;
                    int start;
                    int end;
                    if (stand.isDead()) {
                        return;
                    }
                    int lineIndex = 0;
                    String text = "";
                    for (HologramLine line : lines) {
                        List<String> lineTexts = line.getLines();
                        for (int j = 0; j < lineTexts.size(); ++j) {
                            if (lineIndex == finalI) {
                                text = lineTexts.get(j);
                                break;
                            }
                            ++lineIndex;
                        }
                        if (text.isEmpty()) continue;
                        break;
                    }
                    if (text.isEmpty()) {
                        return;
                    }
                    String formattedLine = text;
                    if (formattedLine.contains("%crate_keys_") && (end = formattedLine.indexOf("%", (start = formattedLine.indexOf(pattern = "%crate_keys_")) + pattern.length())) > start) {
                        String fullPlaceholder = formattedLine.substring(start, end + 1);
                        String cratePlaceholder = formattedLine.substring(start + pattern.length(), end);
                        int count = this.plugin.getKeyManager().getVirtualKeyCount(player, cratePlaceholder);
                        formattedLine = formattedLine.replace(fullPlaceholder, String.valueOf(count));
                    }
                    formattedLine = formattedLine.replace("%crate%", finalCrateName);
                    String string = ColorUtils.color(formattedLine);
                    ArmorStand armorStand = stand;
                    if (!Objects.equals(armorStand.getCustomName(), string)) {
                        armorStand.setCustomName(string);
                    }
                }, null);
            }
        }
    }

    public void refreshHologram(String crateName) {
        this.despawnHologram(crateName);
        List<HologramLine> lines = this.holograms.get(crateName.toLowerCase());
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Map<Location, String> boundCrates = this.plugin.getDataManager().getAllBoundCrates();
        for (Map.Entry<Location, String> entry : boundCrates.entrySet()) {
            if (!entry.getValue().equalsIgnoreCase(crateName)) continue;
            this.spawnHologramSync(entry.getKey(), crateName, lines);
            break;
        }
    }

    public static class HologramLine {
        private final double height;
        private final List<String> lines;

        public HologramLine(double height, List<String> lines) {
            this.height = height;
            this.lines = lines;
        }

        public double getHeight() {
            return this.height;
        }

        public List<String> getLines() {
            return this.lines;
        }

        public String getFormattedLine(Crates plugin, String crateName) {
            return this.getFormattedLine(plugin, crateName, null);
        }

        public String getFormattedLine(Crates plugin, String crateName, Player player) {
            if (this.lines.isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (String line : this.lines) {
                String pattern;
                int start;
                int end;
                String formatted;
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                if ((formatted = line).contains("%crate_keys_") && (end = formatted.indexOf("%", (start = formatted.indexOf(pattern = "%crate_keys_")) + pattern.length())) > start) {
                    String fullPlaceholder = formatted.substring(start, end + 1);
                    String cratePlaceholder = formatted.substring(start + pattern.length(), end);
                    if (player != null) {
                        int count = plugin.getKeyManager().getVirtualKeyCount(player, cratePlaceholder);
                        formatted = formatted.replace(fullPlaceholder, String.valueOf(count));
                    } else {
                        formatted = formatted.replace(fullPlaceholder, "0");
                    }
                }
                formatted = formatted.replace("%crate%", crateName);
                sb.append(formatted);
            }
            return sb.toString();
        }
    }
}

