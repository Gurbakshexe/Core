package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.MySQLManager;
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
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class PlayerDataManager {
    private final Sell plugin;
    private final File playerDataFolder;
    private final Map<UUID, FileConfiguration> playerConfigs;
    private final Map<UUID, File> playerFiles;
    private final MySQLManager mysqlManager;
    private boolean useMySQL;

    public PlayerDataManager(Sell plugin) {
        this.plugin = plugin;
        this.playerDataFolder = new File(plugin.getDataFolder(), "Data/playerdata");
        this.playerConfigs = new ConcurrentHashMap<UUID, FileConfiguration>();
        this.playerFiles = new ConcurrentHashMap<UUID, File>();
        this.mysqlManager = new MySQLManager(plugin);
        this.useMySQL = this.mysqlManager.isEnabled();
        if (this.useMySQL) {
            this.mysqlManager.connect();
        } else {
            this.createFolder();
        }
    }

    public MySQLManager getMySQLManager() {
        return this.mysqlManager;
    }

    private void createFolder() {
        if (!this.playerDataFolder.exists()) {
            this.playerDataFolder.mkdirs();
        }
    }

    public void loadPlayerConfig(Player player) {
        if (this.useMySQL) {
            UUID uuid = player.getUniqueId();
            Map<String, Object> data = this.mysqlManager.loadPlayerData(uuid);
            YamlConfiguration tempConfig = new YamlConfiguration();
            tempConfig.set("name", (Object)player.getName());
            tempConfig.set("uuid", (Object)uuid.toString());
            tempConfig.set("totalSold", data.getOrDefault("totalSold", 0.0));
            tempConfig.set("totalItems", data.getOrDefault("totalItems", 0));
            if (data.containsKey("levelData")) {
                Map levelData = (Map)data.get("levelData");
                for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)levelData.entrySet()) {
                    tempConfig.set("levels." + (String)entry.getKey(), entry.getValue());
                }
            }
            this.playerConfigs.put(uuid, (FileConfiguration)tempConfig);
        } else {
            this.loadPlayerConfig(player.getUniqueId(), player.getName());
        }
    }

    public void loadPlayerConfig(UUID uuid, String playerName) {
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        YamlConfiguration playerConfig = YamlConfiguration.loadConfiguration((File)playerFile);
        this.playerConfigs.put(uuid, (FileConfiguration)playerConfig);
        this.playerFiles.put(uuid, playerFile);
        if (!playerConfig.contains("name")) {
            playerConfig.set("name", (Object)playerName);
            playerConfig.set("uuid", (Object)uuid.toString());
            playerConfig.set("totalSold", (Object)0.0);
            playerConfig.set("totalItems", (Object)0);
            this.savePlayerConfig(uuid);
        }
    }

    public void savePlayerConfig(Player player) {
        this.savePlayerConfig(player.getUniqueId());
    }

    public void savePlayerConfig(UUID uuid) {
        if (!this.useMySQL) {
            if (this.playerConfigs.containsKey(uuid) && this.playerFiles.containsKey(uuid)) {
                try {
                    this.playerConfigs.get(uuid).save(this.playerFiles.get(uuid));
                }
                catch (IOException iOException) { CoreLog.warn("PlayerDataManager", iOException); }
            }
        } else if (this.playerConfigs.containsKey(uuid)) {
            FileConfiguration config = this.playerConfigs.get(uuid);
            String playerName = config.getString("name", "Unknown");
            double totalSold = config.getDouble("totalSold", 0.0);
            int totalItems = config.getInt("totalItems", 0);
            HashMap<String, Object> levelData = new HashMap<String, Object>();
            if (config.contains("levels")) {
                for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                    HashMap<String, Number> catData = new HashMap<String, Number>();
                    catData.put("totalEarned", config.getDouble("levels." + category + ".totalEarned", 0.0));
                    catData.put("level", config.getInt("levels." + category + ".level", 0));
                    catData.put("multiplier", config.getDouble("levels." + category + ".multiplier", 1.0));
                    levelData.put(category, catData);
                }
            }
            this.mysqlManager.savePlayerData(uuid, playerName, totalSold, totalItems, levelData);
        }
    }

    public void addSellLog(Player player, int itemCount, double totalPrice, String itemsSold) {
        this.addSellLog(player.getUniqueId(), itemCount, totalPrice, itemsSold);
    }

    public void addSellLog(UUID uuid, int itemCount, double totalPrice, String itemsSold) {
        this.addSellLog(uuid, itemCount, totalPrice, itemsSold, null);
    }

    public void addSellLog(UUID uuid, int itemCount, double totalPrice, String itemsSold, Map<String, Integer> shulkerContents) {
        if (this.useMySQL) {
            this.mysqlManager.saveSellLog(uuid, itemCount, totalPrice, itemsSold, shulkerContents);
            if (this.playerConfigs.containsKey(uuid)) {
                FileConfiguration config = this.playerConfigs.get(uuid);
                double currentTotal = config.getDouble("totalSold", 0.0);
                config.set("totalSold", (Object)(currentTotal + totalPrice));
                int currentItems = config.getInt("totalItems", 0);
                config.set("totalItems", (Object)(currentItems + itemCount));
            }
        } else if (this.playerConfigs.containsKey(uuid)) {
            FileConfiguration config = this.playerConfigs.get(uuid);
            String timestamp = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss").format(new Date());
            String logKey = "logs." + System.currentTimeMillis();
            config.set(logKey + ".timestamp", (Object)timestamp);
            config.set(logKey + ".items", (Object)itemCount);
            config.set(logKey + ".price", (Object)totalPrice);
            config.set(logKey + ".itemsSold", (Object)itemsSold);
            if (shulkerContents != null && !shulkerContents.isEmpty()) {
                for (Map.Entry<String, Integer> entry : shulkerContents.entrySet()) {
                    config.set(logKey + ".shulkerContents." + entry.getKey(), (Object)entry.getValue());
                }
            }
            double currentTotal = config.getDouble("totalSold", 0.0);
            config.set("totalSold", (Object)(currentTotal + totalPrice));
            int currentItems = config.getInt("totalItems", 0);
            config.set("totalItems", (Object)(currentItems + itemCount));
            this.limitLogSize(uuid);
            this.savePlayerConfig(uuid);
        }
    }

    public Map<String, Integer> getShulkerContents(UUID uuid, String logKey) {
        ConfigurationSection section;
        String path;
        FileConfiguration config;
        HashMap<String, Integer> contents = new HashMap<String, Integer>();
        if (this.useMySQL) {
            return contents;
        }
        if (this.playerConfigs.containsKey(uuid) && (config = this.playerConfigs.get(uuid)).contains(path = "logs." + logKey + ".shulkerContents") && (section = config.getConfigurationSection(path)) != null) {
            for (String key : section.getKeys(false)) {
                contents.put(key, section.getInt(key));
            }
        }
        return contents;
    }

    private void limitLogSize(UUID uuid) {
        Map<String, Object> logs;
        FileConfiguration config;
        if (!this.useMySQL && (config = this.playerConfigs.get(uuid)).contains("logs") && (logs = config.getConfigurationSection("logs").getValues(false)).size() > 1000) {
            logs.entrySet().stream().sorted((e1, e2) -> Long.compare(Long.parseLong((String)e1.getKey()), Long.parseLong((String)e2.getKey()))).limit(logs.size() - 1000).forEach(entry -> config.set("logs." + (String)entry.getKey(), null));
        }
    }

    public FileConfiguration getPlayerConfig(Player player) {
        return this.getPlayerConfig(player.getUniqueId());
    }

    public FileConfiguration getPlayerConfig(UUID uuid) {
        if (!this.playerConfigs.containsKey(uuid)) {
            if (this.useMySQL) {
                YamlConfiguration tempConfig = new YamlConfiguration();
                Map<String, Object> data = this.mysqlManager.loadPlayerData(uuid);
                tempConfig.set("name", (Object)"Unknown");
                tempConfig.set("uuid", (Object)uuid.toString());
                tempConfig.set("totalSold", data.getOrDefault("totalSold", 0.0));
                tempConfig.set("totalItems", data.getOrDefault("totalItems", 0));
                if (data.containsKey("levelData")) {
                    Map levelData = (Map)data.get("levelData");
                    for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)levelData.entrySet()) {
                        tempConfig.set("levels." + (String)entry.getKey(), entry.getValue());
                    }
                }
                this.playerConfigs.put(uuid, (FileConfiguration)tempConfig);
            } else {
                this.loadPlayerConfig(uuid, "Unknown");
            }
        }
        return this.playerConfigs.get(uuid);
    }

    public double getTotalSold(Player player) {
        return this.getTotalSold(player.getUniqueId());
    }

    public double getTotalSold(UUID uuid) {
        if (this.useMySQL && !this.playerConfigs.containsKey(uuid)) {
            Map<String, Object> data = this.mysqlManager.loadPlayerData(uuid);
            return (Double)data.getOrDefault("totalSold", 0.0);
        }
        FileConfiguration config = this.getPlayerConfig(uuid);
        return config.getDouble("totalSold", 0.0);
    }

    public int getTotalSoldItems(Player player) {
        return this.getTotalSoldItems(player.getUniqueId());
    }

    public int getTotalSoldItems(UUID uuid) {
        if (this.useMySQL && !this.playerConfigs.containsKey(uuid)) {
            Map<String, Object> data = this.mysqlManager.loadPlayerData(uuid);
            return (Integer)data.getOrDefault("totalItems", 0);
        }
        FileConfiguration config = this.getPlayerConfig(uuid);
        return config.getInt("totalItems", 0);
    }

    public void unloadPlayerConfig(Player player) {
        this.unloadPlayerConfig(player.getUniqueId());
    }

    public void unloadPlayerConfig(UUID uuid) {
        if (!this.useMySQL) {
            if (this.playerConfigs.containsKey(uuid)) {
                this.savePlayerConfig(uuid);
                this.playerConfigs.remove(uuid);
                this.playerFiles.remove(uuid);
            }
        } else if (this.playerConfigs.containsKey(uuid)) {
            FileConfiguration config = this.playerConfigs.get(uuid);
            String playerName = config.getString("name", "Unknown");
            double totalSold = config.getDouble("totalSold", 0.0);
            int totalItems = config.getInt("totalItems", 0);
            HashMap<String, Object> levelData = new HashMap<String, Object>();
            if (config.contains("levels")) {
                for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                    HashMap<String, Number> catData = new HashMap<String, Number>();
                    catData.put("totalEarned", config.getDouble("levels." + category + ".totalEarned", 0.0));
                    catData.put("level", config.getInt("levels." + category + ".level", 0));
                    catData.put("multiplier", config.getDouble("levels." + category + ".multiplier", 1.0));
                    levelData.put(category, catData);
                }
            }
            this.mysqlManager.savePlayerData(uuid, playerName, totalSold, totalItems, levelData);
            this.playerConfigs.remove(uuid);
        }
    }

    public Map<String, Object> getPlayerLogs(Player player) {
        return this.getPlayerLogs(player.getUniqueId());
    }

    public Map<String, Object> getPlayerLogs(UUID uuid) {
        if (this.useMySQL) {
            HashMap<String, Object> logsMap = new HashMap<String, Object>();
            Map<Long, Map<String, Object>> mysqlLogs = this.mysqlManager.getPlayerLogs(uuid, 1000);
            for (Map.Entry<Long, Map<String, Object>> entry : mysqlLogs.entrySet()) {
                logsMap.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return logsMap;
        }
        FileConfiguration config = this.getPlayerConfig(uuid);
        return config.contains("logs") ? config.getConfigurationSection("logs").getValues(false) : new HashMap<String, Object>();
    }

    public boolean deletePlayerData(Player player) {
        return this.deletePlayerData(player.getUniqueId());
    }

    public boolean deletePlayerData(UUID uuid) {
        this.unloadPlayerConfig(uuid);
        if (this.useMySQL) {
            return this.mysqlManager.deletePlayerData(uuid);
        }
        File[] playerFiles = this.playerDataFolder.listFiles();
        if (playerFiles != null) {
            File[] var3 = playerFiles;
            int var4 = playerFiles.length;
            for (int var5 = 0; var5 < var4; ++var5) {
                String playerName;
                File file = var3[var5];
                String fileName = file.getName().replace(".yml", "");
                if (!fileName.equalsIgnoreCase(playerName = this.getPlayerConfig(uuid).getString("name"))) continue;
                return file.delete();
            }
        }
        return false;
    }

    public File getPlayerFileByName(String playerName) {
        if (this.useMySQL) {
            return null;
        }
        File[] files = this.playerDataFolder.listFiles();
        if (files != null) {
            File[] var3 = files;
            int var4 = files.length;
            for (int var5 = 0; var5 < var4; ++var5) {
                File file = var3[var5];
                if (!file.getName().equalsIgnoreCase(playerName + ".yml")) continue;
                return file;
            }
        }
        return null;
    }

    public void resetPlayerData(Player player) {
        this.resetPlayerData(player.getUniqueId(), player.getName());
    }

    public void resetPlayerData(UUID uuid, String playerName) {
        if (this.useMySQL) {
            this.mysqlManager.resetPlayerData(uuid);
            if (this.playerConfigs.containsKey(uuid)) {
                FileConfiguration config = this.playerConfigs.get(uuid);
                config.set("totalSold", (Object)0.0);
                config.set("totalItems", (Object)0);
                config.set("logs", null);
                if (config.contains("levels")) {
                    for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                        config.set("levels." + category + ".totalEarned", (Object)0.0);
                        config.set("levels." + category + ".level", (Object)0);
                        config.set("levels." + category + ".multiplier", (Object)1.0);
                    }
                }
                this.savePlayerConfig(uuid);
            }
        } else {
            FileConfiguration config;
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                config = YamlConfiguration.loadConfiguration((File)playerFile);
                config.set("totalSold", (Object)0.0);
                config.set("totalItems", (Object)0);
                config.set("logs", null);
                if (config.contains("levels")) {
                    for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                        config.set("levels." + category + ".totalEarned", (Object)0.0);
                        config.set("levels." + category + ".level", (Object)0);
                        config.set("levels." + category + ".multiplier", (Object)1.0);
                    }
                }
                try {
                    config.save(playerFile);
                }
                catch (IOException e) {
                    CoreLog.error("PlayerDataManager", e);
                }
            }
            if (this.playerConfigs.containsKey(uuid)) {
                config = this.playerConfigs.get(uuid);
                config.set("totalSold", (Object)0.0);
                config.set("totalItems", (Object)0);
                config.set("logs", null);
                if (config.contains("levels")) {
                    for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                        config.set("levels." + category + ".totalEarned", (Object)0.0);
                        config.set("levels." + category + ".level", (Object)0);
                        config.set("levels." + category + ".multiplier", (Object)1.0);
                    }
                }
            }
        }
    }

    public void resetOfflinePlayerData(String playerName) {
        if (this.useMySQL) {
            this.mysqlManager.resetPlayerDataByName(playerName);
        } else {
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                config.set("totalSold", (Object)0.0);
                config.set("totalItems", (Object)0);
                config.set("logs", null);
                if (config.contains("levels")) {
                    for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                        config.set("levels." + category + ".totalEarned", (Object)0.0);
                        config.set("levels." + category + ".level", (Object)0);
                        config.set("levels." + category + ".multiplier", (Object)1.0);
                    }
                }
                try {
                    config.save(playerFile);
                }
                catch (IOException e) {
                    CoreLog.error("PlayerDataManager", e);
                }
            }
        }
    }

    public boolean resetPlayerDataByName(String playerName) {
        if (this.useMySQL) {
            return this.mysqlManager.resetPlayerDataByName(playerName);
        }
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        if (playerFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
            config.set("totalSold", (Object)0.0);
            config.set("totalItems", (Object)0);
            config.set("logs", null);
            if (config.contains("levels")) {
                for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                    config.set("levels." + category + ".totalEarned", (Object)0.0);
                    config.set("levels." + category + ".level", (Object)0);
                    config.set("levels." + category + ".multiplier", (Object)1.0);
                }
            }
            try {
                config.save(playerFile);
                return true;
            }
            catch (IOException e) {
                CoreLog.error("PlayerDataManager", e);
                return false;
            }
        }
        return false;
    }

    public double getOfflineTotalSold(String playerName) {
        if (this.useMySQL) {
            Map<String, Object> stats = this.mysqlManager.getOfflinePlayerStats(playerName);
            return (Double)stats.getOrDefault("totalSold", 0.0);
        }
        try {
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                return config.getDouble("totalSold", 0.0);
            }
        }
        catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
        return 0.0;
    }

    public int getOfflineTotalSoldItems(String playerName) {
        if (this.useMySQL) {
            Map<String, Object> stats = this.mysqlManager.getOfflinePlayerStats(playerName);
            return (Integer)stats.getOrDefault("totalItems", 0);
        }
        try {
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                return config.getInt("totalItems", 0);
            }
        }
        catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
        return 0;
    }

    public List<String> getAllPlayerNames() {
        if (this.useMySQL) {
            return this.mysqlManager.getAllPlayerNames();
        }
        ArrayList<String> playerNames = new ArrayList<String>();
        try {
            File[] files = this.playerDataFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.getName().endsWith(".yml")) continue;
                    String name = file.getName().replace(".yml", "");
                    playerNames.add(name);
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
        return playerNames;
    }

    public FileConfiguration getOfflinePlayerConfig(String playerName) {
        if (this.useMySQL) {
            Map<String, Object> stats = this.mysqlManager.getOfflinePlayerStats(playerName);
            if (!stats.isEmpty()) {
                YamlConfiguration tempConfig = new YamlConfiguration();
                tempConfig.set("totalSold", stats.get("totalSold"));
                tempConfig.set("totalItems", stats.get("totalItems"));
                tempConfig.set("uuid", stats.get("uuid"));
                tempConfig.set("name", (Object)playerName);
                if (stats.containsKey("levelData")) {
                    Map levelData = (Map)stats.get("levelData");
                    for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable<?>)levelData.entrySet()) {
                        tempConfig.set("levels." + (String)entry.getKey(), entry.getValue());
                    }
                }
                return tempConfig;
            }
            return null;
        }
        try {
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                return YamlConfiguration.loadConfiguration((File)playerFile);
            }
        }
        catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
        return null;
    }

    public boolean hasPlayerData(String playerName) {
        if (this.useMySQL) {
            return this.mysqlManager.hasPlayerData(playerName);
        }
        File playerFile = new File(this.playerDataFolder, playerName + ".yml");
        return playerFile.exists();
    }

    public Map<String, Object> getOfflinePlayerStats(String playerName) {
        if (this.useMySQL) {
            return this.mysqlManager.getOfflinePlayerStats(playerName);
        }
        HashMap<String, Object> stats = new HashMap<String, Object>();
        try {
            File playerFile = new File(this.playerDataFolder, playerName + ".yml");
            if (playerFile.exists()) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                stats.put("totalSold", config.getDouble("totalSold", 0.0));
                stats.put("totalItems", config.getInt("totalItems", 0));
                stats.put("uuid", config.getString("uuid", ""));
                if (config.contains("levels")) {
                    HashMap levelData = new HashMap();
                    for (String category : config.getConfigurationSection("levels").getKeys(false)) {
                        HashMap<String, Number> catData = new HashMap<String, Number>();
                        catData.put("totalEarned", config.getDouble("levels." + category + ".totalEarned", 0.0));
                        catData.put("level", config.getInt("levels." + category + ".level", 0));
                        catData.put("multiplier", config.getDouble("levels." + category + ".multiplier", 1.0));
                        levelData.put(category, catData);
                    }
                    stats.put("levelData", levelData);
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
        return stats;
    }
}

