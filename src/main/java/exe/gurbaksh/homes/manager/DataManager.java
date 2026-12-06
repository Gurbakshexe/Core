package exe.gurbaksh.homes.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.homes.Home;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class DataManager {
    private final Home plugin;
    private final File playerDataFolder;
    private final Map<String, UUID> playerNameToUUID = new ConcurrentHashMap<String, UUID>();
    private final Map<UUID, String> uuidToPlayerName = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, String> currentPlayerFiles = new ConcurrentHashMap<UUID, String>();

    public DataManager(Home plugin) {
        this.plugin = plugin;
        this.playerDataFolder = new File(plugin.getDataFolder(), "Data/playerdata");
        if (!this.playerDataFolder.exists()) {
            this.playerDataFolder.mkdirs();
        }
        this.scanExistingFiles();
    }

    private void scanExistingFiles() {
        File[] files = this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    String fileName = file.getName().replace(".yml", "");
                    if (!config.contains("uuid")) continue;
                    UUID uuid = UUID.fromString(config.getString("uuid"));
                    this.uuidToPlayerName.put(uuid, fileName);
                    this.playerNameToUUID.put(fileName.toLowerCase(), uuid);
                    this.currentPlayerFiles.put(uuid, fileName);
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
    }

    private File findPlayerFile(UUID playerId, String currentName) {
        File file;
        String knownFileName = this.currentPlayerFiles.get(playerId);
        if (knownFileName != null && (file = new File(this.playerDataFolder, knownFileName + ".yml")).exists()) {
            return file;
        }
        File[] files = this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file2 : files) {
                try {
                    UUID fileUUID;
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file2);
                    if (config.contains("uuid") && (fileUUID = UUID.fromString(config.getString("uuid"))).equals(playerId)) {
                        String fileName = file2.getName().replace(".yml", "");
                        this.currentPlayerFiles.put(playerId, fileName);
                        return file2;
                    }
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        Object fileName = currentName;
        File newFile = new File(this.playerDataFolder, (String)fileName + ".yml");
        int counter = 1;
        while (newFile.exists()) {
            fileName = currentName + "_" + counter;
            newFile = new File(this.playerDataFolder, (String)fileName + ".yml");
            ++counter;
        }
        this.currentPlayerFiles.put(playerId, (String)fileName);
        return newFile;
    }

    public void updatePlayerName(UUID playerId, String newPlayerName, String oldPlayerName) {
        File playerFile;
        File newFile;
        File oldFile;
        if (playerId == null || newPlayerName == null || newPlayerName.trim().isEmpty()) {
            return;
        }
        String oldName = this.uuidToPlayerName.get(playerId);
        if (oldName != null) {
            this.playerNameToUUID.remove(oldName.toLowerCase());
        }
        if (oldPlayerName != null && !oldPlayerName.equals(oldName)) {
            this.playerNameToUUID.remove(oldPlayerName.toLowerCase());
        }
        this.uuidToPlayerName.put(playerId, newPlayerName);
        this.playerNameToUUID.put(newPlayerName.toLowerCase(), playerId);
        String currentFileName = this.currentPlayerFiles.get(playerId);
        if (currentFileName != null && !currentFileName.equals(newPlayerName) && (oldFile = new File(this.playerDataFolder, currentFileName + ".yml")).exists() && !(newFile = new File(this.playerDataFolder, newPlayerName + ".yml")).exists() && oldFile.renameTo(newFile)) {
            this.currentPlayerFiles.put(playerId, newPlayerName);
        }
        if ((playerFile = this.findPlayerFile(playerId, newPlayerName)).exists()) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                config.set("name", (Object)newPlayerName);
                config.save(playerFile);
            }
            catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
        }
    }

    public void savePlayerData(UUID playerId) {
        Player player = Bukkit.getPlayer((UUID)playerId);
        if (player == null) {
            return;
        }
        HashMap<Integer, Location> homes = this.plugin.getMainGUI().getPlayerHomes(playerId);
        this.savePlayerData(player, homes);
    }

    public void savePlayerData(Player player) {
        UUID playerId = player.getUniqueId();
        HashMap<Integer, Location> homes = this.plugin.getMainGUI().getPlayerHomes(playerId);
        this.savePlayerData(player, homes);
    }

    public void savePlayerData(Player player, HashMap<Integer, Location> homes) {
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        File playerFile = this.findPlayerFile(playerId, playerName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        config.set("name", (Object)playerName);
        config.set("uuid", (Object)playerId.toString());
        config.set("lastSeen", (Object)this.getCurrentTimestamp());
        String oldName = this.uuidToPlayerName.get(playerId);
        if (oldName == null || !oldName.equals(playerName)) {
            this.updatePlayerName(playerId, playerName, oldName);
        }
        if (homes != null && !homes.isEmpty()) {
            for (Map.Entry<Integer, Location> entry : homes.entrySet()) {
                int homeNumber = entry.getKey();
                Location location = entry.getValue();
                String homePath = "homes." + homeNumber + ".";
                config.set(homePath + "timestamp", (Object)this.getCurrentTimestamp());
                config.set(homePath + "world", (Object)location.getWorld().getName());
                config.set(homePath + "x", (Object)location.getX());
                config.set(homePath + "y", (Object)location.getY());
                config.set(homePath + "z", (Object)location.getZ());
                config.set(homePath + "yaw", (Object)Float.valueOf(location.getYaw()));
                config.set(homePath + "pitch", (Object)Float.valueOf(location.getPitch()));
                HashMap<Integer, String> homeNames = this.plugin.getMainGUI().getHomeNames(player);
                if (homeNames == null || !homeNames.containsKey(homeNumber)) continue;
                config.set(homePath + "name", (Object)homeNames.get(homeNumber));
            }
        } else {
            config.set("homes", null);
        }
        try {
            config.save(playerFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public HashMap<Integer, Location> loadPlayerData(UUID playerId) {
        Player player = Bukkit.getPlayer((UUID)playerId);
        if (player != null) {
            return this.loadPlayerData(player);
        }
        File[] files = this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    UUID fileUUID;
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    if (config.contains("uuid") && (fileUUID = UUID.fromString(config.getString("uuid"))).equals(playerId)) {
                        return this.loadHomesFromConfig(config);
                    }
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        return new HashMap<Integer, Location>();
    }

    public HashMap<Integer, Location> loadPlayerData(Player player) {
        String storedName;
        String playerName;
        UUID playerId = player.getUniqueId();
        File playerFile = this.findPlayerFile(playerId, playerName = player.getName());
        if (!playerFile.exists()) {
            return new HashMap<Integer, Location>();
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        String storedUUID = config.getString("uuid", "");
        if (!storedUUID.equals(playerId.toString())) {
            config.set("uuid", (Object)playerId.toString());
            try {
                config.save(playerFile);
            }
            catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
        }
        if (!(storedName = config.getString("name", "")).equals(playerName)) {
            this.updatePlayerName(playerId, playerName, storedName);
        }
        return this.loadHomesFromConfig(config);
    }

    private HashMap<Integer, Location> loadHomesFromConfig(YamlConfiguration config) {
        HashMap<Integer, Location> homes = new HashMap<Integer, Location>();
        if (config.contains("homes")) {
            for (String homeKey : config.getConfigurationSection("homes").getKeys(false)) {
                try {
                    int homeNumber = Integer.parseInt(homeKey);
                    String homePath = "homes." + homeNumber + ".";
                    String worldName = config.getString(homePath + "world");
                    double x = config.getDouble(homePath + "x");
                    double y = config.getDouble(homePath + "y");
                    double z = config.getDouble(homePath + "z");
                    float yaw = (float)config.getDouble(homePath + "yaw", 0.0);
                    float pitch = (float)config.getDouble(homePath + "pitch", 0.0);
                    World world = Bukkit.getWorld((String)worldName);
                    if (world == null) continue;
                    Location location = new Location(world, x, y, z, yaw, pitch);
                    homes.put(homeNumber, location);
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("DataManager", numberFormatException); }
            }
        }
        return homes;
    }

    public void saveHomeName(Player player, int homeNumber, String name) {
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        File playerFile = this.findPlayerFile(playerId, playerName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        if (name != null && !name.isEmpty()) {
            config.set("homes." + homeNumber + ".name", (Object)name);
        } else {
            config.set("homes." + homeNumber + ".name", null);
        }
        try {
            config.save(playerFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public HashMap<Integer, String> loadHomeNames(Player player) {
        String playerName;
        UUID playerId = player.getUniqueId();
        File playerFile = this.findPlayerFile(playerId, playerName = player.getName());
        if (!playerFile.exists()) {
            return new HashMap<Integer, String>();
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        HashMap<Integer, String> homeNames = new HashMap<Integer, String>();
        if (config.contains("homes")) {
            for (String homeKey : config.getConfigurationSection("homes").getKeys(false)) {
                try {
                    int homeNumber = Integer.parseInt(homeKey);
                    String name = config.getString("homes." + homeNumber + ".name");
                    if (name == null || name.isEmpty()) continue;
                    homeNames.put(homeNumber, name);
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("DataManager", numberFormatException); }
            }
        }
        return homeNames;
    }

    public HashMap<Integer, String> loadHomeNamesByName(String playerName) {
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        if (!playerFile.exists()) {
            return new HashMap<Integer, String>();
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        HashMap<Integer, String> homeNames = new HashMap<Integer, String>();
        if (config.contains("homes")) {
            for (String homeKey : config.getConfigurationSection("homes").getKeys(false)) {
                try {
                    int homeNumber = Integer.parseInt(homeKey);
                    String name = config.getString("homes." + homeNumber + ".name");
                    if (name == null || name.isEmpty()) continue;
                    homeNames.put(homeNumber, name);
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("DataManager", numberFormatException); }
            }
        }
        return homeNames;
    }

    public void deleteHome(Player player, int homeNumber) {
        String playerName;
        UUID playerId = player.getUniqueId();
        File playerFile = this.findPlayerFile(playerId, playerName = player.getName());
        if (!playerFile.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        config.set("homes." + homeNumber, null);
        try {
            config.save(playerFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public boolean hasHome(Player player, int homeNumber) {
        String playerName;
        UUID playerId = player.getUniqueId();
        File playerFile = this.findPlayerFile(playerId, playerName = player.getName());
        if (!playerFile.exists()) {
            return false;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        return config.contains("homes." + homeNumber);
    }

    public String getHomeTimestamp(Player player, int homeNumber) {
        String playerName;
        UUID playerId = player.getUniqueId();
        File playerFile = this.findPlayerFile(playerId, playerName = player.getName());
        if (!playerFile.exists()) {
            return null;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        return config.getString("homes." + homeNumber + ".timestamp");
    }

    public HashMap<Integer, Location> loadPlayerDataByName(String playerName) {
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        if (!playerFile.exists()) {
            return new HashMap<Integer, Location>();
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        return this.loadHomesFromConfig(config);
    }

    public boolean hasPlayerData(String playerName) {
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        return playerFile.exists();
    }

    public boolean deletePlayerData(String playerName) {
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        if (playerFile.exists()) {
            UUID uuid = this.playerNameToUUID.get(playerName.toLowerCase());
            if (uuid != null) {
                this.uuidToPlayerName.remove(uuid);
                this.currentPlayerFiles.remove(uuid);
            }
            this.playerNameToUUID.remove(playerName.toLowerCase());
            return playerFile.delete();
        }
        return false;
    }

    private String getCurrentTimestamp() {
        SimpleDateFormat formatter = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
        return formatter.format(new Date());
    }

    public void reloadData() {
        this.playerNameToUUID.clear();
        this.uuidToPlayerName.clear();
        this.currentPlayerFiles.clear();
        this.scanExistingFiles();
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.plugin.getMainGUI().loadPlayerData(player);
        }
    }

    public File getPlayerDataFolder() {
        return this.playerDataFolder;
    }

    public List<String> getAllPlayersWithHomes() {
        ArrayList<String> players = new ArrayList<String>();
        for (Map.Entry<UUID, String> entry : this.uuidToPlayerName.entrySet()) {
            players.add(entry.getValue());
        }
        return players;
    }

    public UUID getUUIDFromName(String playerName) {
        return this.playerNameToUUID.get(playerName.toLowerCase());
    }

    public String getNameFromUUID(UUID uuid) {
        return this.uuidToPlayerName.get(uuid);
    }
}

