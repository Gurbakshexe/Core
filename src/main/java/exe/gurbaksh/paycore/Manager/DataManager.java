package exe.gurbaksh.paycore.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
    private final File dataFolder;
    private final Map<UUID, PlayerData> playerDataCache;
    private final Map<String, UUID> playerNameToUUID;
    private final Map<UUID, String> uuidToPlayerName;
    private final int maxCacheSize = 500;
    private final double defaultBalance;
    private final Logger logger;
    private Connection backupConnection;
    private final ExecutorService backupExecutor;
    private final ConcurrentHashMap<UUID, ReentrantLock> balanceLocks = new ConcurrentHashMap<UUID, ReentrantLock>();

    public DataManager(File dataFolder, double defaultBalance) {
        this.backupExecutor = Executors.newSingleThreadExecutor();
        this.dataFolder = dataFolder;
        this.defaultBalance = defaultBalance;
        this.playerDataCache = new ConcurrentHashMap<UUID, PlayerData>();
        this.playerNameToUUID = new ConcurrentHashMap<String, UUID>();
        this.uuidToPlayerName = new ConcurrentHashMap<UUID, String>();
        this.logger = Logger.getLogger("Paycore");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.initializeBackupDatabase();
        this.loadUUIDMapping();
    }

    private void initializeBackupDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            File backupFile = new File(this.dataFolder.getParentFile(), "paycore_backup.db");
            this.backupConnection = DriverManager.getConnection("jdbc:sqlite:" + backupFile.getAbsolutePath() + "?journal_mode=WAL&synchronous=NORMAL&cache_size=10000");
            try (Statement stmt = this.backupConnection.createStatement();){
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute("PRAGMA synchronous=NORMAL");
                stmt.execute("PRAGMA cache_size=10000");
                stmt.execute("CREATE TABLE IF NOT EXISTS players (uuid TEXT PRIMARY KEY, name TEXT NOT NULL, balance REAL DEFAULT 0.0, pay_toggle INTEGER DEFAULT 0, pay_gui INTEGER DEFAULT 1, last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
                stmt.execute("CREATE TABLE IF NOT EXISTS transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, transaction_uuid TEXT NOT NULL, player_uuid TEXT NOT NULL, type TEXT NOT NULL, amount REAL NOT NULL, other_player TEXT, reason TEXT, timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (player_uuid) REFERENCES players(uuid))");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_players_uuid ON players(uuid)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_players_name ON players(name)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_transactions_player ON transactions(player_uuid)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_transactions_time ON transactions(timestamp)");
                this.syncAllPlayersToBackup();
            }
        }
        catch (Exception e) {
            CoreLog.error("DataManager", e);
        }
    }

    private void syncAllPlayersToBackup() {
        try {
            File[] playerFiles = this.dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
            if (playerFiles == null) {
                return;
            }
            for (File playerFile : playerFiles) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                    String playerName = config.getString("player.name");
                    String uuidStr = config.getString("player.uuid");
                    if (playerName == null || uuidStr == null) continue;
                    UUID uuid = UUID.fromString(uuidStr);
                    double balance = config.getDouble("balance", this.defaultBalance);
                    boolean payToggle = config.getBoolean("pay-toggle-enabled", false);
                    boolean payGui = config.getBoolean("pay-gui-enabled", true);
                    this.savePlayerToBackupAsync(uuid, playerName, balance, payToggle, payGui);
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        catch (Exception exception) { CoreLog.warn("DataManager", exception); }
    }

    private void savePlayerToBackupAsync(UUID uuid, String playerName, double balance, boolean payToggle, boolean payGui) {
        this.backupExecutor.submit(() -> {
            try {
                this.savePlayerToBackup(uuid, playerName, balance, payToggle, payGui);
            }
            catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        });
    }

    private void savePlayerToBackup(UUID uuid, String playerName, double balance, boolean payToggle, boolean payGui) throws SQLException {
        if (this.backupConnection == null || this.backupConnection.isClosed()) {
            return;
        }
        String query = "INSERT OR REPLACE INTO players (uuid, name, balance, pay_toggle, pay_gui) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
            pstmt.setString(1, uuid.toString());
            pstmt.setString(2, playerName);
            pstmt.setDouble(3, balance);
            pstmt.setInt(4, payToggle ? 1 : 0);
            pstmt.setInt(5, payGui ? 1 : 0);
            pstmt.executeUpdate();
        }
    }

    private void savePlayerToBackup(UUID uuid, String playerName, double balance) throws SQLException {
        this.savePlayerToBackup(uuid, playerName, balance, false, true);
    }

    private void addTransactionToBackupAsync(UUID playerUUID, UUID transactionUUID, String type, double amount, String otherPlayer, String reason) {
        this.backupExecutor.submit(() -> {
            try {
                this.addTransactionToBackup(playerUUID, transactionUUID, type, amount, otherPlayer, reason);
            }
            catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        });
    }

    private void addTransactionToBackup(UUID playerUUID, UUID transactionUUID, String type, double amount, String otherPlayer, String reason) throws SQLException {
        if (this.backupConnection == null || this.backupConnection.isClosed()) {
            return;
        }
        String query = "INSERT INTO transactions (transaction_uuid, player_uuid, type, amount, other_player, reason) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
            pstmt.setString(1, transactionUUID.toString());
            pstmt.setString(2, playerUUID.toString());
            pstmt.setString(3, type);
            pstmt.setDouble(4, amount);
            pstmt.setString(5, otherPlayer);
            pstmt.setString(6, reason);
            pstmt.executeUpdate();
        }
    }

    private void loadUUIDMapping() {
        File[] files = this.dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String fileName = file.getName();
                String playerName = fileName.substring(0, fileName.length() - 4);
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    if (!config.contains("player.uuid")) continue;
                    UUID uuid = UUID.fromString(config.getString("player.uuid"));
                    String savedName = config.getString("player.name");
                    if (savedName != null && !savedName.equals(playerName)) {
                        this.renamePlayerFile(file, playerName, savedName);
                        playerName = savedName;
                    }
                    this.playerNameToUUID.put(playerName.toLowerCase(), uuid);
                    this.uuidToPlayerName.put(uuid, playerName);
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
    }

    private void renamePlayerFile(File oldFile, String oldName, String newName) {
        try {
            File newFile = new File(this.dataFolder, newName + ".yml");
            if (!newFile.exists()) {
                Files.move(oldFile.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)newFile);
                config.set("player.name", (Object)newName);
                config.save(newFile);
            } else {
                this.mergePlayerFiles(oldFile, newFile, oldName, newName);
                oldFile.delete();
            }
        }
        catch (Exception exception) { CoreLog.warn("DataManager", exception); }
    }

    private void mergePlayerFiles(File oldFile, File newFile, String oldName, String newName) throws IOException {
        double newBalance;
        YamlConfiguration oldConfig = YamlConfiguration.loadConfiguration((File)oldFile);
        YamlConfiguration newConfig = YamlConfiguration.loadConfiguration((File)newFile);
        double oldBalance = oldConfig.getDouble("balance", this.defaultBalance);
        if (oldBalance > (newBalance = newConfig.getDouble("balance", this.defaultBalance))) {
            newConfig.set("balance", (Object)oldBalance);
        }
        boolean oldPayToggle = oldConfig.getBoolean("pay-toggle-enabled", false);
        boolean newPayToggle = newConfig.getBoolean("pay-toggle-enabled", false);
        if (oldPayToggle && !newPayToggle) {
            newConfig.set("pay-toggle-enabled", (Object)true);
        }
        boolean oldPayGui = oldConfig.getBoolean("pay-gui-enabled", true);
        boolean newPayGui = newConfig.getBoolean("pay-gui-enabled", true);
        if (!oldPayGui && newPayGui) {
            newConfig.set("pay-gui-enabled", (Object)false);
        }
        List oldHistory = oldConfig.getMapList("payment-history");
        List newHistory = newConfig.getMapList("payment-history");
        HashSet<String> existingTransactions = new HashSet<String>();
        for (Map entry : (Iterable<Map>)(Iterable<?>)newHistory) {
            if (entry.get("transactionId") == null) continue;
            existingTransactions.add(entry.get("transactionId").toString());
        }
        for (Map entry : (Iterable<Map>)(Iterable<?>)oldHistory) {
            if (entry.get("transactionId") == null || existingTransactions.contains(entry.get("transactionId").toString())) continue;
            newHistory.add(entry);
        }
        newConfig.set("payment-history", (Object)newHistory);
        newConfig.save(newFile);
    }

    public PlayerData getPlayerData(UUID uuid, String currentPlayerName) {
        if (this.playerDataCache.size() > 500) {
            this.clearOldestCacheEntries(100);
        }
        return this.playerDataCache.computeIfAbsent(uuid, k -> {
            String fileName = this.findFileNameForUUID(uuid, currentPlayerName);
            File dataFile = new File(this.dataFolder, fileName + ".yml");
            this.checkAndUpdatePlayerName(uuid, currentPlayerName, fileName);
            PlayerData data = new PlayerData(uuid, currentPlayerName, dataFile, this.defaultBalance, this);
            data.loadData();
            this.playerNameToUUID.put(currentPlayerName.toLowerCase(), uuid);
            this.uuidToPlayerName.put(uuid, currentPlayerName);
            this.savePlayerToBackupAsync(uuid, currentPlayerName, data.getBalance(), data.isPayToggleEnabled(), data.isPayGuiEnabled());
            return data;
        });
    }

    private String findFileNameForUUID(UUID uuid, String currentPlayerName) {
        String existingName = this.uuidToPlayerName.get(uuid);
        if (existingName != null) {
            return existingName;
        }
        String backupName = this.getNameFromBackup(uuid);
        if (backupName != null) {
            this.uuidToPlayerName.put(uuid, backupName);
            return backupName;
        }
        for (Map.Entry<String, UUID> entry : this.playerNameToUUID.entrySet()) {
            if (!entry.getValue().equals(uuid)) continue;
            this.uuidToPlayerName.put(uuid, entry.getKey());
            return entry.getKey();
        }
        File[] files = this.dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    UUID fileUUID;
                    YamlConfiguration config;
                    String fileName = file.getName().replace(".yml", "");
                    if ((fileName.toLowerCase().contains(currentPlayerName.toLowerCase()) || currentPlayerName.toLowerCase().contains(fileName.toLowerCase())) && (config = YamlConfiguration.loadConfiguration((File)file)).contains("player.uuid") && (fileUUID = UUID.fromString(config.getString("player.uuid"))).equals(uuid)) {
                        String savedName = config.getString("player.name");
                        if (savedName != null && !savedName.equals(fileName)) {
                            this.renamePlayerFile(file, fileName, savedName);
                            this.uuidToPlayerName.put(uuid, savedName);
                            return savedName;
                        }
                        this.uuidToPlayerName.put(uuid, fileName);
                        return fileName;
                    }
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        return currentPlayerName;
    }

    private void checkAndUpdatePlayerName(UUID uuid, String currentPlayerName, String fileName) {
        File oldFile;
        if (!currentPlayerName.equals(fileName) && (oldFile = new File(this.dataFolder, fileName + ".yml")).exists()) {
            this.renamePlayerFile(oldFile, fileName, currentPlayerName);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private Double getBalanceFromBackup(UUID uuid) {
        try {
            if (this.backupConnection == null) return null;
            if (this.backupConnection.isClosed()) {
                return null;
            }
            String query = "SELECT balance FROM players WHERE uuid = ?";
            try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return null;
                    Double d = rs.getDouble("balance");
                    return d;
                }
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        return null;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private String getNameFromBackup(UUID uuid) {
        try {
            if (this.backupConnection == null) return null;
            if (this.backupConnection.isClosed()) {
                return null;
            }
            String query = "SELECT name FROM players WHERE uuid = ?";
            try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                pstmt.setString(1, uuid.toString());
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return null;
                    String string = rs.getString("name");
                    return string;
                }
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        return null;
    }

    /** Saves and removes one cached entry unless a balance operation currently holds its lock. */
    private boolean evict(UUID uuid) {
        ReentrantLock lock = this.getBalanceLock(uuid);
        if (!lock.tryLock()) {
            return false;
        }
        try {
            PlayerData data = this.playerDataCache.remove(uuid);
            if (data != null) {
                data.saveData();
            }
            return true;
        }
        finally {
            lock.unlock();
        }
    }

    private void clearOldestCacheEntries(int count) {
        int cleared = 0;
        for (UUID uuid : this.playerDataCache.keySet()) {
            if (cleared >= count) {
                break;
            }
            if (this.evict(uuid)) {
                ++cleared;
            }
        }
    }

    public void saveAllData() {
        for (PlayerData data : this.playerDataCache.values()) {
            data.saveData();
        }
    }

    public void unloadPlayerData(UUID uuid) {
        ReentrantLock lock = this.getBalanceLock(uuid);
        lock.lock();
        try {
            PlayerData data = this.playerDataCache.remove(uuid);
            if (data != null) {
                data.saveData();
            }
        }
        finally {
            lock.unlock();
        }
    }

    /** Saves and drops every cached entry that is not mid-transaction; busy entries stay cached and are retried on the next run. */
    public void unloadAllData() {
        for (UUID uuid : new java.util.ArrayList<UUID>(this.playerDataCache.keySet())) {
            this.evict(uuid);
        }
    }

    public boolean playerExists(UUID uuid) {
        if (this.playerDataCache.containsKey(uuid)) {
            return true;
        }
        File[] files = this.dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    UUID fileUUID;
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    if (config.contains("player.uuid") && (fileUUID = UUID.fromString(config.getString("player.uuid"))).equals(uuid)) {
                        return true;
                    }
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        return this.getNameFromBackup(uuid) != null;
    }

    public boolean playerExists(String playerName) {
        UUID uuid = this.playerNameToUUID.get(playerName.toLowerCase());
        if (uuid != null) {
            return true;
        }
        File file = new File(this.dataFolder, playerName + ".yml");
        return file.exists();
    }

    public UUID getUUIDFromName(String playerName) {
        return this.playerNameToUUID.get(playerName.toLowerCase());
    }

    public File getDataFolder() {
        return this.dataFolder;
    }

    public PlayerData getPlayerDataByName(String playerName) {
        if (playerName == null) {
            throw new IllegalArgumentException("playerName cannot be null");
        }
        String key = playerName.toLowerCase();
        UUID uuid = this.playerNameToUUID.get(key);
        if (uuid == null) {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)playerName);
            if (offlinePlayer != null && offlinePlayer.hasPlayedBefore()) {
                uuid = offlinePlayer.getUniqueId();
                this.playerNameToUUID.put(key, uuid);
            } else {
                File file = new File(this.dataFolder, playerName + ".yml");
                if (file.exists()) {
                    try {
                        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                        if (config.contains("player.uuid")) {
                            uuid = UUID.fromString(config.getString("player.uuid"));
                            this.playerNameToUUID.put(key, uuid);
                            this.uuidToPlayerName.put(uuid, playerName);
                        }
                    }
                    catch (Exception e) {
                        uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
                        this.playerNameToUUID.put(key, uuid);
                    }
                } else {
                    uuid = this.findUUIDByNameInBackup(playerName);
                    if (uuid != null) {
                        this.playerNameToUUID.put(key, uuid);
                        this.uuidToPlayerName.put(uuid, playerName);
                    } else {
                        uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
                        this.playerNameToUUID.put(key, uuid);
                    }
                }
            }
        }
        return this.getPlayerData(uuid, playerName);
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private UUID findUUIDByNameInBackup(String playerName) {
        try {
            if (this.backupConnection == null) return null;
            if (this.backupConnection.isClosed()) {
                return null;
            }
            String query = "SELECT uuid FROM players WHERE LOWER(name) = LOWER(?)";
            try (PreparedStatement pstmt = this.backupConnection.prepareStatement(query);){
                pstmt.setString(1, playerName);
                try (ResultSet rs = pstmt.executeQuery();){
                    if (!rs.next()) return null;
                    UUID uUID = UUID.fromString(rs.getString("uuid"));
                    return uUID;
                }
            }
        }
        catch (SQLException sQLException) {
            return null;
        }
        catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("DataManager", illegalArgumentException); }
        return null;
    }

    public List<String> getAllPlayerNames() {
        ArrayList<String> playerNames = new ArrayList<String>();
        File[] files = this.dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    String playerName = config.getString("player.name");
                    if (playerName != null) {
                        playerNames.add(playerName);
                        continue;
                    }
                    String fileName = file.getName();
                    playerNames.add(fileName.substring(0, fileName.length() - 4));
                }
                catch (Exception exception) { CoreLog.warn("DataManager", exception); }
            }
        }
        return playerNames;
    }

    public void updatePlayerName(UUID uuid, String newPlayerName) {
        String oldFileName = this.uuidToPlayerName.get(uuid);
        if (oldFileName != null) {
            File oldFile;
            this.playerNameToUUID.remove(oldFileName.toLowerCase());
            this.uuidToPlayerName.put(uuid, newPlayerName);
            this.playerNameToUUID.put(newPlayerName.toLowerCase(), uuid);
            PlayerData data = this.playerDataCache.get(uuid);
            if (data != null) {
                data.setPlayerName(newPlayerName);
            }
            if ((oldFile = new File(this.dataFolder, oldFileName + ".yml")).exists()) {
                this.renamePlayerFile(oldFile, oldFileName, newPlayerName);
            }
        }
    }

    public void closeConnection() {
        this.backupExecutor.shutdown();
        try {
            if (!this.backupExecutor.awaitTermination(10L, java.util.concurrent.TimeUnit.SECONDS)) {
                CoreLog.warn("DataManager", new IllegalStateException("Pending backup writes did not finish within 10s"));
            }
        }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        try {
            if (this.backupConnection != null && !this.backupConnection.isClosed()) {
                this.backupConnection.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
    }

    private ReentrantLock getBalanceLock(UUID uUID) {
        return this.balanceLocks.computeIfAbsent(uUID, k -> new ReentrantLock());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public double getBalanceAtomic(UUID uUID, String string) {
        if (uUID == null) {
            return 0.0;
        }
        ReentrantLock object2 = this.getBalanceLock(uUID);
        object2.lock();
        try {
            return this.getPlayerData(uUID, string).getBalance();
        } finally {
            object2.unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean tryWithdraw(UUID uUID, String string, double d) {
        if (uUID == null || !(d > 0.0) || !Double.isFinite(d)) {
            return false;
        }
        ReentrantLock object2 = this.getBalanceLock(uUID);
        object2.lock();
        try {
            PlayerData playerData = this.getPlayerData(uUID, string);
            double d2 = playerData.getBalance();
            if (!Double.isFinite(d2) || d2 < d) {
                return false;
            }
            double d3 = d2 - d;
            if (d3 < 0.0 || !Double.isFinite(d3)) {
                return false;
            }
            playerData.setBalance(d3);
            return true;
        } finally {
            object2.unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean depositAtomic(UUID uUID, String string, double d) {
        if (uUID == null || !(d > 0.0) || !Double.isFinite(d)) {
            return false;
        }
        ReentrantLock object2 = this.getBalanceLock(uUID);
        object2.lock();
        try {
            PlayerData playerData = this.getPlayerData(uUID, string);
            double d2 = playerData.getBalance();
            if (!Double.isFinite(d2)) {
                return false;
            }
            double d3 = d2 + d;
            if (!Double.isFinite(d3) || d3 < 0.0) {
                return false;
            }
            playerData.setBalance(d3);
            return true;
        } finally {
            object2.unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean setBalanceAtomic(UUID uUID, String string, double d) {
        if (uUID == null || d < 0.0 || !Double.isFinite(d)) {
            return false;
        }
        ReentrantLock object2 = this.getBalanceLock(uUID);
        object2.lock();
        try {
            this.getPlayerData(uUID, string).setBalance(d);
            return true;
        } finally {
            object2.unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean transferAtomic(UUID uUID, String string, UUID uUID2, String string2, double d) {
        UUID uUID3;
        UUID uUID4;
        if (uUID == null || uUID2 == null || !(d > 0.0) || !Double.isFinite(d)) {
            return false;
        }
        if (uUID.equals(uUID2)) {
            return true;
        }
        if (uUID.toString().compareTo(uUID2.toString()) <= 0) {
            uUID4 = uUID;
            uUID3 = uUID2;
        } else {
            uUID4 = uUID2;
            uUID3 = uUID;
        }
        ReentrantLock object3 = this.getBalanceLock(uUID4);
        ReentrantLock object4 = this.getBalanceLock(uUID3);
        object3.lock();
        try {
            object4.lock();
            try {
                PlayerData playerData = this.getPlayerData(uUID, string);
                PlayerData playerData2 = this.getPlayerData(uUID2, string2);
                double d2 = playerData.getBalance();
                double d3 = playerData2.getBalance();
                if (!Double.isFinite(d2) || !Double.isFinite(d3) || d2 < d) {
                    return false;
                }
                double d4 = d2 - d;
                double d5 = d3 + d;
                if (d4 < 0.0 || !Double.isFinite(d4) || !Double.isFinite(d5)) {
                    return false;
                }
                playerData.setBalance(d4);
                playerData2.setBalance(d5);
                return true;
            } finally {
                object4.unlock();
            }
        } finally {
            object3.unlock();
        }
    }

    public static class PlayerData {
        private final UUID playerUUID;
        private String playerName;
        private double balance;
        private boolean payToggleEnabled;
        private boolean payGuiEnabled;
        private final List<PaymentRecord> paymentHistory;
        private final File dataFile;
        private final FileConfiguration config;
        private final double defaultBalance;
        private boolean modified = false;
        private long lastSave = System.currentTimeMillis();
        private final DataManager dataManager;

        public PlayerData(UUID playerUUID, String playerName, File dataFile, double defaultBalance, DataManager dataManager) {
            this.playerUUID = playerUUID;
            this.playerName = playerName;
            this.paymentHistory = new ArrayList<PaymentRecord>();
            this.dataFile = dataFile;
            this.config = YamlConfiguration.loadConfiguration((File)dataFile);
            this.defaultBalance = defaultBalance;
            this.dataManager = dataManager;
            this.payToggleEnabled = false;
            this.payGuiEnabled = true;
            this.loadData();
        }

        public void loadData() {
            String savedName;
            if (!this.dataFile.exists()) {
                Double backupBalance = this.dataManager.getBalanceFromBackup(this.playerUUID);
                if (backupBalance != null) {
                    this.balance = backupBalance;
                    this.modified = true;
                    this.saveData();
                    return;
                }
                this.balance = this.defaultBalance;
                this.payToggleEnabled = false;
                this.payGuiEnabled = true;
                this.modified = true;
                this.saveData();
                return;
            }
            this.balance = this.config.getDouble("balance", this.defaultBalance);
            this.payToggleEnabled = this.config.getBoolean("pay-toggle-enabled", false);
            this.payGuiEnabled = this.config.getBoolean("pay-gui-enabled", true);
            if (this.config.contains("player.name") && (savedName = this.config.getString("player.name")) != null && !savedName.isEmpty()) {
                this.playerName = savedName;
            }
            if (this.config.contains("payment-history")) {
                List historyList = this.config.getMapList("payment-history");
                for (Map historyEntry : (Iterable<Map>)(Iterable<?>)historyList) {
                    PaymentRecord record = PaymentRecord.fromMap(historyEntry);
                    if (record == null) continue;
                    this.paymentHistory.add(record);
                }
            }
        }

        public void saveData() {
            if (!this.modified && System.currentTimeMillis() - this.lastSave < 30000L) {
                return;
            }
            this.config.set("player.uuid", (Object)this.playerUUID.toString());
            this.config.set("player.name", (Object)this.playerName);
            this.config.set("balance", (Object)this.balance);
            this.config.set("pay-toggle-enabled", (Object)this.payToggleEnabled);
            this.config.set("pay-gui-enabled", (Object)this.payGuiEnabled);
            ArrayList<Map<String, Object>> historyList = new ArrayList<Map<String, Object>>();
            for (PaymentRecord record : this.paymentHistory) {
                historyList.add(record.toMap());
            }
            this.config.set("payment-history", historyList);
            try {
                this.config.save(this.dataFile);
                this.modified = false;
                this.lastSave = System.currentTimeMillis();
                this.dataManager.savePlayerToBackupAsync(this.playerUUID, this.playerName, this.balance, this.payToggleEnabled, this.payGuiEnabled);
            }
            catch (Exception e) {
                CoreLog.error("DataManager", e);
            }
        }

        public void saveTransactionToBackup(PaymentRecord record) {
            this.dataManager.addTransactionToBackupAsync(this.playerUUID, record.getTransactionId(), record.getType().name(), record.getAmount(), record.getToPlayer() != null ? record.getToPlayer().toString() : null, record.getReason());
        }

        public double getBalance() {
            return this.balance;
        }

        public void setBalance(double balance) {
            if (this.balance != balance) {
                this.balance = balance;
                this.modified = true;
            }
        }

        public void addBalance(double amount) {
            if (amount != 0.0) {
                this.balance += amount;
                this.modified = true;
            }
        }

        public void subtractBalance(double amount) {
            if (amount != 0.0) {
                this.balance -= amount;
                this.modified = true;
            }
        }

        public void addPaymentRecord(PaymentRecord record) {
            this.paymentHistory.add(record);
            if (this.paymentHistory.size() > 100) {
                this.paymentHistory.remove(0);
            }
            this.modified = true;
            this.saveTransactionToBackup(record);
        }

        public List<PaymentRecord> getPaymentHistory() {
            return new ArrayList<PaymentRecord>(this.paymentHistory);
        }

        public List<PaymentRecord> getRecentPayments(int count) {
            int fromIndex = Math.max(0, this.paymentHistory.size() - count);
            return new ArrayList<PaymentRecord>(this.paymentHistory.subList(fromIndex, this.paymentHistory.size()));
        }

        public UUID getPlayerUUID() {
            return this.playerUUID;
        }

        public String getPlayerName() {
            return this.playerName;
        }

        public void setPlayerName(String playerName) {
            if (!this.playerName.equals(playerName)) {
                this.playerName = playerName;
                this.modified = true;
            }
        }

        public File getDataFile() {
            return this.dataFile;
        }

        public boolean isPayToggleEnabled() {
            return this.payToggleEnabled;
        }

        public void setPayToggleEnabled(boolean enabled) {
            if (this.payToggleEnabled != enabled) {
                this.payToggleEnabled = enabled;
                this.modified = true;
            }
        }

        public boolean isPayGuiEnabled() {
            return this.payGuiEnabled;
        }

        public void setPayGuiEnabled(boolean enabled) {
            if (this.payGuiEnabled != enabled) {
                this.payGuiEnabled = enabled;
                this.modified = true;
            }
        }
    }

    public static class PaymentRecord {
        private final UUID transactionId;
        private final PaymentType type;
        private final UUID fromPlayer;
        private final String fromPlayerName;
        private final UUID toPlayer;
        private final String toPlayerName;
        private final double amount;
        private final Date timestamp;
        private final String reason;

        public PaymentRecord(PaymentType type, UUID fromPlayer, String fromPlayerName, UUID toPlayer, String toPlayerName, double amount, String reason) {
            this.transactionId = UUID.randomUUID();
            this.type = type;
            this.fromPlayer = fromPlayer;
            this.fromPlayerName = fromPlayerName != null ? fromPlayerName : "SYSTEM";
            this.toPlayer = toPlayer;
            this.toPlayerName = toPlayerName != null ? toPlayerName : "SYSTEM";
            this.amount = amount;
            this.timestamp = new Date();
            this.reason = reason != null ? reason : "";
        }

        public PaymentRecord(UUID transactionId, PaymentType type, UUID fromPlayer, String fromPlayerName, UUID toPlayer, String toPlayerName, double amount, Date timestamp, String reason) {
            this.transactionId = transactionId;
            this.type = type;
            this.fromPlayer = fromPlayer;
            this.fromPlayerName = fromPlayerName != null ? fromPlayerName : "SYSTEM";
            this.toPlayer = toPlayer;
            this.toPlayerName = toPlayerName != null ? toPlayerName : "SYSTEM";
            this.amount = amount;
            this.timestamp = timestamp;
            this.reason = reason != null ? reason : "";
        }

        public Map<String, Object> toMap() {
            HashMap<String, Object> map = new HashMap<String, Object>();
            map.put("transactionId", this.transactionId.toString());
            map.put("type", this.type.name());
            map.put("fromPlayer", this.fromPlayer != null ? this.fromPlayer.toString() : null);
            map.put("fromPlayerName", this.fromPlayerName);
            map.put("toPlayer", this.toPlayer != null ? this.toPlayer.toString() : null);
            map.put("toPlayerName", this.toPlayerName);
            map.put("amount", this.amount);
            map.put("timestamp", this.timestamp.getTime());
            map.put("reason", this.reason);
            return map;
        }

        public static PaymentRecord fromMap(Map<?, ?> map) {
            try {
                UUID transactionId = UUID.fromString((String)map.get("transactionId"));
                PaymentType type = PaymentType.valueOf((String)map.get("type"));
                UUID fromPlayer = map.get("fromPlayer") != null ? UUID.fromString((String)map.get("fromPlayer")) : null;
                String fromPlayerName = (String)map.get("fromPlayerName");
                UUID toPlayer = map.get("toPlayer") != null ? UUID.fromString((String)map.get("toPlayer")) : null;
                String toPlayerName = (String)map.get("toPlayerName");
                double amount = ((Number)map.get("amount")).doubleValue();
                Date timestamp = new Date(((Number)map.get("timestamp")).longValue());
                String reason = (String)map.get("reason");
                return new PaymentRecord(transactionId, type, fromPlayer, fromPlayerName, toPlayer, toPlayerName, amount, timestamp, reason);
            }
            catch (Exception e) {
                return null;
            }
        }

        public UUID getTransactionId() {
            return this.transactionId;
        }

        public PaymentType getType() {
            return this.type;
        }

        public UUID getFromPlayer() {
            return this.fromPlayer;
        }

        public String getFromPlayerName() {
            return this.fromPlayerName;
        }

        public UUID getToPlayer() {
            return this.toPlayer;
        }

        public String getToPlayerName() {
            return this.toPlayerName;
        }

        public double getAmount() {
            return this.amount;
        }

        public Date getTimestamp() {
            return this.timestamp;
        }

        public String getReason() {
            return this.reason;
        }

        public static enum PaymentType {
            PAY,
            ADMIN_GIVE,
            ADMIN_TAKE,
            ADMIN_SET,
            SHOP_PURCHASE,
            OTHER;

        }
    }
}

