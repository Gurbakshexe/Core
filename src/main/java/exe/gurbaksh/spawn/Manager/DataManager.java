package exe.gurbaksh.spawn.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.spawn.Spawn;
import exe.gurbaksh.spawn.SpawnData;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
    private final Spawn plugin;
    private final File spawnsFile;
    private final File playerDataFile;
    private YamlConfiguration spawnsConfig;
    private YamlConfiguration playerDataConfig;
    private final Map<String, SpawnData> spawns = new HashMap<String, SpawnData>();
    private final Map<UUID, Boolean> firstJoinDone = new HashMap<UUID, Boolean>();

    public DataManager(Spawn plugin) {
        this.plugin = plugin;
        this.spawnsFile = new File(plugin.getDataFolder(), "Data/spawns.yml");
        this.playerDataFile = new File(plugin.getDataFolder(), "Data/playerdata.yml");
        this.loadSpawns();
        this.loadPlayerData();
    }

    public void loadPlayerData() {
        this.firstJoinDone.clear();
        if (!this.playerDataFile.exists()) {
            try {
                this.playerDataFile.createNewFile();
                this.playerDataConfig = new YamlConfiguration();
                this.savePlayerDataFile();
            }
            catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
            return;
        }
        this.playerDataConfig = YamlConfiguration.loadConfiguration((File)this.playerDataFile);
        if (this.playerDataConfig.contains("players")) {
            for (String uuidString : this.playerDataConfig.getConfigurationSection("players").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidString);
                    boolean firstJoinDone = this.playerDataConfig.getBoolean("players." + uuidString + ".first-join-done", false);
                    this.firstJoinDone.put(uuid, firstJoinDone);
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("DataManager", illegalArgumentException); }
            }
        }
    }

    public void setFirstJoinDone(UUID uuid, boolean done) {
        this.firstJoinDone.put(uuid, done);
        if (this.playerDataConfig == null) {
            this.playerDataConfig = new YamlConfiguration();
        }
        String path = "players." + uuid.toString() + ".";
        this.playerDataConfig.set(path + "first-join-done", (Object)done);
        this.playerDataConfig.set(path + "last-joined", (Object)System.currentTimeMillis());
        this.savePlayerDataFile();
    }

    public boolean isFirstJoinDone(UUID uuid) {
        return this.firstJoinDone.getOrDefault(uuid, false);
    }

    public void resetPlayerData(UUID uuid) {
        this.firstJoinDone.remove(uuid);
        if (this.playerDataConfig != null) {
            this.playerDataConfig.set("players." + uuid.toString(), null);
            this.savePlayerDataFile();
        }
    }

    private void savePlayerDataFile() {
        try {
            this.playerDataConfig.save(this.playerDataFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public void loadSpawns() {
        this.spawns.clear();
        if (!this.spawnsFile.exists()) {
            try {
                this.spawnsFile.createNewFile();
            }
            catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
            return;
        }
        this.spawnsConfig = YamlConfiguration.loadConfiguration((File)this.spawnsFile);
        if (this.spawnsConfig.contains("spawns")) {
            for (String key : this.spawnsConfig.getConfigurationSection("spawns").getKeys(false)) {
                World world;
                String path = "spawns." + key + ".";
                String worldName = this.spawnsConfig.getString(path + "world");
                if (worldName == null || (world = this.plugin.getServer().getWorld(worldName)) == null) continue;
                double x = this.spawnsConfig.getDouble(path + "x");
                double y = this.spawnsConfig.getDouble(path + "y");
                double z = this.spawnsConfig.getDouble(path + "z");
                float yaw = (float)this.spawnsConfig.getDouble(path + "yaw");
                float pitch = (float)this.spawnsConfig.getDouble(path + "pitch");
                int maxPlayers = this.spawnsConfig.getInt(path + "maxPlayers", -1);
                String permission = this.spawnsConfig.getString(path + "permission", null);
                Location loc = new Location(world, x, y, z, yaw, pitch);
                SpawnData spawnData = new SpawnData(key, loc, maxPlayers, permission);
                this.spawns.put(key, spawnData);
            }
        }
    }

    public void saveSpawn(String name, Location loc, int maxPlayers) {
        this.saveSpawn(name, loc, maxPlayers, null);
    }

    public void saveSpawn(String name, Location loc, int maxPlayers, String permission) {
        SpawnData spawnData = new SpawnData(name, loc, maxPlayers, permission);
        this.spawns.put(name, spawnData);
        if (this.spawnsConfig == null) {
            this.spawnsConfig = new YamlConfiguration();
        }
        String path = "spawns." + name + ".";
        this.spawnsConfig.set(path + "world", (Object)loc.getWorld().getName());
        this.spawnsConfig.set(path + "x", (Object)loc.getX());
        this.spawnsConfig.set(path + "y", (Object)loc.getY());
        this.spawnsConfig.set(path + "z", (Object)loc.getZ());
        this.spawnsConfig.set(path + "yaw", (Object)Float.valueOf(loc.getYaw()));
        this.spawnsConfig.set(path + "pitch", (Object)Float.valueOf(loc.getPitch()));
        this.spawnsConfig.set(path + "maxPlayers", (Object)maxPlayers);
        if (permission != null && !permission.isEmpty()) {
            this.spawnsConfig.set(path + "permission", (Object)permission);
        } else {
            this.spawnsConfig.set(path + "permission", null);
        }
        this.saveSpawnsFile();
    }

    public void removeSpawn(String name) {
        this.spawns.remove(name);
        if (this.spawnsConfig != null) {
            this.spawnsConfig.set("spawns." + name, null);
            this.saveSpawnsFile();
        }
    }

    private void saveSpawnsFile() {
        try {
            this.spawnsConfig.save(this.spawnsFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public SpawnData getSpawn(String name) {
        return this.spawns.get(name);
    }

    public Map<String, SpawnData> getAllSpawns() {
        return new HashMap<String, SpawnData>(this.spawns);
    }

    public boolean spawnExists(String name) {
        return this.spawns.containsKey(name);
    }

    public void reload() {
        this.loadSpawns();
        this.loadPlayerData();
    }
}

