package exe.gurbaksh.shards.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;

public class DatabaseManager {
    private final FeatureModule plugin;
    private final File playerDataFolder;
    private final File backupDbFile;
    private final Map<String, Object> fileLocks = new ConcurrentHashMap<String, Object>();
    private Connection backupConnection;
    private boolean databaseReady = false;
    private final Map<UUID, PlayerCache> cache = new ConcurrentHashMap<UUID, PlayerCache>();
    private final Map<UUID, Boolean> pendingSaves = new ConcurrentHashMap<UUID, Boolean>();
    private boolean preloadDone = false;

    public DatabaseManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.playerDataFolder = new File(plugin.getDataFolder(), "Data/playerdata");
        this.backupDbFile = new File(plugin.getDataFolder(), "Data/data.db");
    }

    public void initializeDatabase() {
        if (!this.playerDataFolder.exists()) {
            this.playerDataFolder.mkdirs();
        }
        this.initializeBackupDatabaseSchema();
        this.cleanupOldBackups(7);
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runAsync(() -> this.preloadAllPlayers());
        } else {
            this.preloadAllPlayers();
        }
        this.startAutoSaveTask();
        this.databaseReady = true;
    }

    public void preloadAllPlayers() {
        if (this.preloadDone) {
            return;
        }
        this.preloadDone = true;
        File[] files = this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                String uuidStr = config.getString("uuid");
                String name2 = config.getString("name");
                if (uuidStr == null || name2 == null) continue;
                UUID uuid = UUID.fromString(uuidStr);
                int gems = config.getInt("shards", 0);
                int level = config.getInt("shards_level", 1);
                long boosterEnd = config.getLong("booster.endTime", 0L);
                int boosterAmount = config.getInt("booster.amount", 0);
                PlayerCache pc = new PlayerCache(name2, gems, level);
                pc.boosterEnd = boosterEnd;
                pc.boosterAmount = boosterAmount;
                this.cache.put(uuid, pc);
            }
            catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
        }
    }

    private void startAutoSaveTask() {
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runTaskTimer(() -> {
                if (this.pendingSaves.isEmpty()) {
                    return;
                }
                for (UUID uuid : this.pendingSaves.keySet()) {
                    PlayerCache pc = this.cache.get(uuid);
                    if (pc == null || pc.name == null) continue;
                    this.savePlayerToFile(uuid, pc);
                }
                this.pendingSaves.clear();
            }, 1200L, 1200L);
        }
    }

    private void savePlayerToFile(UUID uuid, PlayerCache pc) {
        try {
            String safeName = pc.name.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
            File file = new File(this.playerDataFolder, safeName + ".yml");
            YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration((File)file) : new YamlConfiguration();
            config.set("name", (Object)pc.name);
            config.set("uuid", (Object)uuid.toString());
            config.set("shards", (Object)pc.gems);
            config.set("shards_level", (Object)pc.level);
            if (pc.boosterEnd > 0L) {
                config.set("booster.endTime", (Object)pc.boosterEnd);
                config.set("booster.amount", (Object)pc.boosterAmount);
            } else {
                config.set("booster", null);
            }
            this.saveConfig(config, file);
            if (this.databaseReady) {
                this.savePlayerToBackupAsync(uuid, pc.name, pc.gems, pc.level);
            }
        }
        catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
    }

    private PlayerCache getOrCreate(UUID uuid) {
        OfflinePlayer op;
        PlayerCache pc = this.cache.get(uuid);
        if (pc != null) {
            return pc;
        }
        String name = null;
        int gems = 0;
        int level = 1;
        long boosterEnd = 0L;
        int boosterAmount = 0;
        File[] files = this.playerDataFolder.listFiles((dir, n) -> n.endsWith(".yml"));
        if (files != null) {
            String uuidStr = uuid.toString();
            for (File f : files) {
                try {
                    YamlConfiguration cfg = YamlConfiguration.loadConfiguration((File)f);
                    if (!uuidStr.equals(cfg.getString("uuid"))) continue;
                    name = cfg.getString("name");
                    gems = cfg.getInt("shards", 0);
                    level = cfg.getInt("shards_level", 1);
                    boosterEnd = cfg.getLong("booster.endTime", 0L);
                    boosterAmount = cfg.getInt("booster.amount", 0);
                    break;
                }
                catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
            }
        }
        if (name == null && (name = (op = Bukkit.getOfflinePlayer((UUID)uuid)).getName()) != null) {
            String safeName = name.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
            File newFile = new File(this.playerDataFolder, safeName + ".yml");
            YamlConfiguration cfg = new YamlConfiguration();
            cfg.set("name", (Object)name);
            cfg.set("uuid", (Object)uuid.toString());
            cfg.set("shards", (Object)0);
            cfg.set("shards_level", (Object)1);
            try {
                cfg.save(newFile);
            }
            catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
        }
        pc = new PlayerCache(name, gems, level);
        pc.boosterEnd = boosterEnd;
        pc.boosterAmount = boosterAmount;
        this.cache.put(uuid, pc);
        return pc;
    }

    private void markDirty(UUID uuid) {
        this.pendingSaves.put(uuid, true);
    }

    public int getShards(UUID uuid) {
        return this.getOrCreate((UUID)uuid).gems;
    }

    public int getShardLevel(UUID uuid) {
        return this.getOrCreate((UUID)uuid).level;
    }

    public void setShards(UUID uuid, int amount) {
        this.getOrCreate((UUID)uuid).gems = Math.max(0, amount);
        this.markDirty(uuid);
    }

    public void addShards(UUID uuid, int amount) {
        this.getOrCreate((UUID)uuid).gems += amount;
        this.markDirty(uuid);
    }

    public boolean removeGems(UUID uuid, int amount) {
        PlayerCache pc = this.getOrCreate(uuid);
        if (pc.gems < amount) {
            return false;
        }
        pc.gems -= amount;
        this.markDirty(uuid);
        return true;
    }

    public void setShardLevel(UUID uuid, int level) {
        PlayerCache pc = this.getOrCreate(uuid);
        int oldLevel = pc.level;
        pc.level = Math.max(1, level);
        this.markDirty(uuid);
        this.addLevelLogEntry(pc.name, "SET_LEVEL", oldLevel, level);
        this.syncPlayerToBackupAsync(uuid, pc.name);
    }

    public void setBoosterData(UUID uuid, long endTime, int amount) {
        PlayerCache pc = this.getOrCreate(uuid);
        pc.boosterEnd = endTime;
        pc.boosterAmount = amount;
        this.markDirty(uuid);
    }

    public long getBoosterEndTime(UUID uuid) {
        return this.getOrCreate((UUID)uuid).boosterEnd;
    }

    public int getBoosterAmountFromData(UUID uuid) {
        return this.getOrCreate((UUID)uuid).boosterAmount;
    }

    public String findPlayerNameByUUID(UUID uuid) {
        PlayerCache pc = this.cache.get(uuid);
        return pc != null ? pc.name : null;
    }

    public boolean transferGems(UUID fromUUID, UUID toUUID, int amount) {
        if (amount <= 0) {
            return false;
        }
        if (this.getShards(fromUUID) < amount) {
            return false;
        }
        this.removeGems(fromUUID, amount);
        this.addShards(toUUID, amount);
        return true;
    }

    public void setPlayerData(UUID uuid, int gems, int level) {
        PlayerCache pc = this.getOrCreate(uuid);
        pc.gems = Math.max(0, gems);
        pc.level = Math.max(1, level);
        this.markDirty(uuid);
        this.syncPlayerToBackupAsync(uuid, pc.name);
    }

    public String getPlayerName(UUID uuid) {
        PlayerCache pc = this.cache.get(uuid);
        if (pc != null) {
            return pc.name;
        }
        String name = this.findPlayerNameByUUID(uuid);
        if (name != null) {
            return name;
        }
        try {
            return this.getNameFromBackup(uuid);
        }
        catch (SQLException e) {
            return null;
        }
    }

    public List<Map.Entry<String, Integer>> getTopPlayers(int limit) {
        HashMap<String, Integer> topPlayers = new HashMap<String, Integer>();
        for (PlayerCache pc : this.cache.values()) {
            if (pc.name == null) continue;
            topPlayers.put(pc.name, pc.gems);
        }
        return topPlayers.entrySet().stream().sorted(Map.Entry.comparingByValue().reversed()).limit(limit).collect(Collectors.toList());
    }

    public List<Map.Entry<String, Integer>> getTopPlayersByLevel(int limit) {
        HashMap<String, Integer> topPlayers = new HashMap<String, Integer>();
        for (PlayerCache pc : this.cache.values()) {
            if (pc.name == null) continue;
            topPlayers.put(pc.name, pc.level);
        }
        return topPlayers.entrySet().stream().sorted(Map.Entry.comparingByValue().reversed()).limit(limit).collect(Collectors.toList());
    }

    private void initializeBackupDatabaseSchema() {
        try {
            Class.forName("org.sqlite.JDBC");
            String url = "jdbc:sqlite:" + this.backupDbFile.getAbsolutePath() + "?journal_mode=WAL&busy_timeout=5000&synchronous=NORMAL";
            this.backupConnection = DriverManager.getConnection(url);
            try (Statement stmt = this.backupConnection.createStatement();){
                stmt.execute("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, gems INTEGER DEFAULT 0, gem_level INTEGER DEFAULT 1, last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
                stmt.execute("CREATE TABLE IF NOT EXISTS backup_history (id INTEGER PRIMARY KEY AUTOINCREMENT, backup_type TEXT NOT NULL, timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, player_count INTEGER DEFAULT 0, description TEXT)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_players_uuid ON players(uuid)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_players_name ON players(name)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_backup_timestamp ON backup_history(timestamp)");
            }
        }
        catch (Exception e) {
            CoreLog.error("DatabaseManager", e);
        }
    }

    private void savePlayerToBackupAsync(UUID uuid, String playerName, int gems, int gemLevel) {
        if (!this.databaseReady) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runAsync(() -> {
                try {
                    if (this.backupConnection == null || this.backupConnection.isClosed()) {
                        return;
                    }
                    String query = "INSERT OR REPLACE INTO players (uuid, name, gems, gem_level, last_updated) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
                    try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                        pstmt.setString(1, uuid.toString());
                        pstmt.setString(2, playerName);
                        pstmt.setInt(3, gems);
                        pstmt.setInt(4, gemLevel);
                        pstmt.executeUpdate();
                    }
                }
                catch (SQLException e) {
                    if (!e.getMessage().contains("busy")) {
                        // empty if block
                    }
                }
            });
        }
    }

    private void syncPlayerToBackupAsync(UUID uuid, String playerName) {
        if (!this.databaseReady || playerName == null) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runAsync(() -> {
                try {
                    File playerFile = this.getPlayerFile(playerName);
                    if (playerFile.exists()) {
                        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                        int gems = config.getInt("shards", 0);
                        int gemLevel = config.getInt("shards_level", 1);
                        this.savePlayerToBackup(uuid, playerName, gems, gemLevel);
                    }
                }
                catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
            });
        }
    }

    private void savePlayerToBackup(UUID uuid, String playerName, int gems, int gemLevel) throws SQLException {
        if (this.backupConnection == null || this.backupConnection.isClosed()) {
            return;
        }
        String query = "INSERT OR REPLACE INTO players (uuid, name, gems, gem_level, last_updated) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
        try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
            pstmt.setString(1, uuid.toString());
            pstmt.setString(2, playerName);
            pstmt.setInt(3, gems);
            pstmt.setInt(4, gemLevel);
            pstmt.executeUpdate();
        }
    }

    public void createBackup(String reason) {
        if (!this.databaseReady) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runAsync(() -> {
                try {
                    int playerCount = this.syncAllPlayersToBackupBatch();
                    try (PreparedStatement pstmt = this.backupConnection.prepareStatement("INSERT INTO backup_history (backup_type, player_count, description) VALUES (?, ?, ?)");){
                        pstmt.setString(1, "auto");
                        pstmt.setInt(2, playerCount);
                        pstmt.setString(3, reason);
                        pstmt.executeUpdate();
                    }
                }
                catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
            });
        }
    }

    public boolean createManualBackup() {
        try {
            this.createBackup("manual");
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    public void cleanupOldBackups(int keepDays) {
        if (!this.databaseReady) {
            return;
        }
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runAsync(() -> {
                try {
                    if (this.backupConnection == null || this.backupConnection.isClosed()) {
                        return;
                    }
                    String query = "DELETE FROM backup_history WHERE timestamp < datetime('now', '-' || ? || ' days')";
                    try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                        pstmt.setInt(1, keepDays);
                        pstmt.executeUpdate();
                    }
                }
                catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
            });
        }
    }

    public List<String> getBackupList() {
        ArrayList<String> backups = new ArrayList<String>();
        if (!this.databaseReady) {
            return backups;
        }
        try {
            if (this.backupConnection == null || this.backupConnection.isClosed()) {
                return backups;
            }
            String query = "SELECT id, backup_type, timestamp, player_count, description FROM backup_history ORDER BY timestamp DESC LIMIT 50";
            try (Statement stmt = this.backupConnection.createStatement();
                 ResultSet rs = stmt.executeQuery(query);){
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                while (rs.next()) {
                    String timestamp = rs.getString("timestamp");
                    String type = rs.getString("backup_type");
                    int playerCount = rs.getInt("player_count");
                    String description = rs.getString("description");
                    backups.add(timestamp + " | " + type + " | " + playerCount + " players | " + description);
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
        return backups;
    }

    public boolean restoreBackup(String backupName) {
        try {
            int backupId = Integer.parseInt(backupName);
            return this.restoreBackupById(backupId);
        }
        catch (NumberFormatException e) {
            return this.restoreBackupByDescription(backupName);
        }
    }

    private boolean restoreBackupById(int backupId) {
        try {
            this.createBackup("before_restore");
            List<PlayerData> backupPlayers = this.getAllPlayersFromBackup();
            for (PlayerData player : backupPlayers) {
                this.restorePlayerData(player);
            }
            return true;
        }
        catch (Exception e) {
            CoreLog.error("DatabaseManager", e);
            return false;
        }
    }

    private boolean restoreBackupByDescription(String description) {
        try {
            List<PlayerData> backupPlayers = this.getAllPlayersFromBackup();
            for (PlayerData player : backupPlayers) {
                this.restorePlayerData(player);
            }
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    private int syncAllPlayersToBackupBatch() {
        try {
            File[] playerFiles = this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
            if (playerFiles == null) {
                return 0;
            }
            int synced = 0;
            String query = "INSERT OR REPLACE INTO players (uuid, name, gems, gem_level, last_updated) VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
            try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                for (File playerFile : playerFiles) {
                    try {
                        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                        String playerName = config.getString("name");
                        String uuidStr = config.getString("uuid");
                        if (playerName == null || uuidStr == null) continue;
                        UUID uuid = UUID.fromString(uuidStr);
                        int gems = config.getInt("shards", 0);
                        int gemLevel = config.getInt("shards_level", 1);
                        pstmt.setString(1, uuid.toString());
                        pstmt.setString(2, playerName);
                        pstmt.setInt(3, gems);
                        pstmt.setInt(4, gemLevel);
                        pstmt.addBatch();
                        if (++synced % 100 != 0) continue;
                        pstmt.executeBatch();
                    }
                    catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
                }
                pstmt.executeBatch();
            }
            return synced;
        }
        catch (Exception e) {
            return 0;
        }
    }

    private String getNameFromBackup(UUID uuid) throws SQLException {
        if (this.backupConnection == null || this.backupConnection.isClosed()) {
            return null;
        }
        String query = "SELECT name FROM players WHERE uuid = ?";
        try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
            pstmt.setString(1, uuid.toString());
            try (ResultSet rs = pstmt.executeQuery();){
                if (rs.next()) {
                    String string = rs.getString("name");
                    return string;
                }
            }
        }
        return null;
    }

    private List<PlayerData> getAllPlayersFromBackup() throws SQLException {
        ArrayList<PlayerData> players;
        block17: {
            players = new ArrayList<PlayerData>();
            if (this.backupConnection == null || this.backupConnection.isClosed()) {
                return players;
            }
            String query = "SELECT uuid, name, gems, gem_level FROM players";
            try (Statement stmt = this.backupConnection.createStatement();){
                ResultSet rs = stmt.executeQuery(query);
                block12: while (true) {
                    while (rs.next()) {
                        String uuidStr = rs.getString("uuid");
                        String name = rs.getString("name");
                        int gems = rs.getInt("gems");
                        int gemLevel = rs.getInt("gem_level");
                        try {
                            UUID uuid = UUID.fromString(uuidStr);
                            players.add(new PlayerData(uuid, name, gems, gemLevel));
                            continue block12;
                        }
                        catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("DatabaseManager", illegalArgumentException); }
                    }
                    break block17;
                    {
                        continue block12;
                        break;
                    }
                    break;
                }
                finally {
                    if (rs != null) {
                        rs.close();
                    }
                }
            }
        }
        return players;
    }

    private void restorePlayerData(PlayerData playerData) {
        try {
            String playerName = playerData.name;
            File playerFile = this.getPlayerFile(playerName);
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
            config.set("name", (Object)playerName);
            config.set("uuid", (Object)playerData.uuid.toString());
            config.set("shards", (Object)playerData.gems);
            config.set("shards_level", (Object)playerData.gemLevel);
            this.saveConfig(config, playerFile);
            PlayerCache pc = this.cache.get(playerData.uuid);
            if (pc != null) {
                pc.gems = playerData.gems;
                pc.level = playerData.gemLevel;
            }
        }
        catch (Exception exception) { CoreLog.warn("DatabaseManager", exception); }
    }

    private void createPlayerRecord(UUID uuid, String playerName) {
        File playerFile = this.getPlayerFile(playerName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        config.set("name", (Object)playerName);
        config.set("uuid", (Object)uuid.toString());
        config.set("shards", (Object)0);
        config.set("shards_level", (Object)1);
        config.set("logs", null);
        this.saveConfig(config, playerFile);
        if (this.databaseReady) {
            this.savePlayerToBackupAsync(uuid, playerName, 0, 1);
        }
    }

    private void updatePlayerUUID(String playerName, UUID uuid) {
        File playerFile = this.getPlayerFile(playerName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        String currentUUID = config.getString("uuid");
        if (currentUUID == null || !currentUUID.equals(uuid.toString())) {
            config.set("uuid", (Object)uuid.toString());
            this.saveConfig(config, playerFile);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void saveConfig(YamlConfiguration config, File file) {
        Object object = this.getFileLock(file);
        synchronized (object) {
            try {
                config.save(file);
            }
            catch (IOException iOException) { CoreLog.warn("DatabaseManager", iOException); }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private Object getFileLock(File file) {
        String lockKey = file.getAbsolutePath().intern();
        Map<String, Object> map = this.fileLocks;
        synchronized (map) {
            return this.fileLocks.computeIfAbsent(lockKey, k -> new Object());
        }
    }

    private void addLevelLogEntry(String playerName, String action, int oldLevel, int newLevel) {
        if (playerName == null) {
            return;
        }
        File playerFile = this.getPlayerFile(playerName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
        String timestamp = String.valueOf(System.currentTimeMillis());
        String logEntry = "[" + timestamp + "] " + action + ": Level " + oldLevel + " -> " + newLevel;
        List<String> logs = config.getStringList("logs");
        logs.add(0, logEntry);
        if (logs.size() > 100) {
            logs = logs.subList(0, 100);
        }
        config.set("logs", (Object)logs);
        this.saveConfig(config, playerFile);
    }

    private File getPlayerFile(String playerName) {
        String safeFileName = playerName.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
        return new File(this.playerDataFolder, safeFileName + ".yml");
    }

    public void closeConnection() {
        for (UUID uuid : this.pendingSaves.keySet()) {
            PlayerCache pc = this.cache.get(uuid);
            if (pc == null) continue;
            this.savePlayerToFile(uuid, pc);
        }
        this.pendingSaves.clear();
        try {
            if (this.backupConnection != null && !this.backupConnection.isClosed()) {
                this.backupConnection.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DatabaseManager", sQLException); }
    }

    private static class PlayerCache {
        String name;
        int gems;
        int level;
        long boosterEnd;
        int boosterAmount;

        PlayerCache(String name, int gems, int level) {
            this.name = name;
            this.gems = gems;
            this.level = level;
        }
    }

    private static class PlayerData {
        UUID uuid;
        String name;
        int gems;
        int gemLevel;

        PlayerData(UUID uuid, String name, int gems, int gemLevel) {
            this.uuid = uuid;
            this.name = name;
            this.gems = gems;
            this.gemLevel = gemLevel;
        }
    }
}

