package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.PlayerDataManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class MySQLManager {
    private final Sell plugin;
    private Connection connection;
    private long lastValidated;
    private boolean mysqlEnabled;
    private String host;
    private String database;
    private String user;
    private String password;
    private int port;

    public MySQLManager(Sell plugin) {
        this.plugin = plugin;
        this.loadMySQLConfig();
    }

    private String generateRandomPassword() {
        Random random = new Random();
        Object digits = "";
        for (int i = 0; i < 3; ++i) {
            digits = (String)digits + random.nextInt(10);
        }
        Object letters = "";
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (int i = 0; i < 3; ++i) {
            letters = (String)letters + alphabet.charAt(random.nextInt(alphabet.length()));
        }
        String combined = (String)digits + (String)letters;
        char[] chars = combined.toCharArray();
        for (int i = chars.length - 1; i > 0; --i) {
            int j = random.nextInt(i + 1);
            char temp = chars[i];
            chars[i] = chars[j];
            chars[j] = temp;
        }
        return new String(chars);
    }

    private void loadMySQLConfig() {
        String randomPassword;
        YamlConfiguration mysqlConfig;
        File mysqlFile = new File(this.plugin.getDataFolder(), "mysql.yml");
        try {
            if (!mysqlFile.exists()) {
                this.plugin.saveResource("mysql.yml", false);
                mysqlConfig = YamlConfiguration.loadConfiguration((File)mysqlFile);
                randomPassword = this.generateRandomPassword();
                mysqlConfig.set("password", (Object)randomPassword);
                mysqlConfig.save(mysqlFile);
            }
        }
        catch (Exception e) {
            CoreLog.error("MySQLManager", e);
        }
        mysqlConfig = YamlConfiguration.loadConfiguration((File)mysqlFile);
        this.mysqlEnabled = mysqlConfig.getBoolean("enable", false);
        this.host = mysqlConfig.getString("ip", "127.0.0.1");
        this.port = mysqlConfig.getInt("port", 3306);
        this.user = mysqlConfig.getString("user", "root");
        this.password = mysqlConfig.getString("password", "");
        this.database = mysqlConfig.getString("name", "Sell");
        if (this.mysqlEnabled && (this.password == null || this.password.isEmpty())) {
            randomPassword = this.generateRandomPassword();
            mysqlConfig.set("password", (Object)randomPassword);
            try {
                mysqlConfig.save(mysqlFile);
                this.password = randomPassword;
            }
            catch (IOException e) {
                CoreLog.error("MySQLManager", e);
            }
        }
    }

    public boolean isEnabled() {
        return this.mysqlEnabled;
    }

    public synchronized void connect() {
        if (!this.mysqlEnabled) {
            return;
        }
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                return;
            }
            this.connection = DriverManager.getConnection("jdbc:mysql://" + this.host + ":" + this.port + "/" + this.database + "?useSSL=false", this.user, this.password);
            this.lastValidated = System.currentTimeMillis();
            this.createTables();
        }
        catch (SQLException e) {
            this.mysqlEnabled = false;
            CoreLog.error("MySQLManager", e);
        }
    }

    /** Returns a live connection, validating (and reopening if dropped) at most every 30 seconds. */
    private synchronized Connection conn() {
        if (this.connection == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastValidated < 30000L) {
            return this.connection;
        }
        try {
            if (!this.connection.isValid(2)) {
                try {
                    this.connection.close();
                }
                catch (SQLException ignored) {
                    CoreLog.debug("MySQLManager", ignored);
                }
                this.connection = DriverManager.getConnection("jdbc:mysql://" + this.host + ":" + this.port + "/" + this.database + "?useSSL=false", this.user, this.password);
            }
            this.lastValidated = now;
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return this.connection;
    }

    public void disconnect() {
        if (this.connection != null) {
            try {
                this.connection.close();
            }
            catch (SQLException e) {
                CoreLog.error("MySQLManager", e);
            }
        }
    }

    private void createTables() throws SQLException {
        String playerTable = "CREATE TABLE IF NOT EXISTS player_data (uuid VARCHAR(36) PRIMARY KEY,player_name VARCHAR(16) NOT NULL,total_sold DOUBLE DEFAULT 0,total_items INT DEFAULT 0,level_data TEXT,last_login TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP);";
        String logsTable = "CREATE TABLE IF NOT EXISTS sell_logs (id INT AUTO_INCREMENT PRIMARY KEY,uuid VARCHAR(36) NOT NULL,timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,item_count INT NOT NULL,total_price DOUBLE NOT NULL,items_sold TEXT,INDEX idx_uuid (uuid));";
        String shulkerTable = "CREATE TABLE IF NOT EXISTS shulker_contents (id INT AUTO_INCREMENT PRIMARY KEY,log_id INT NOT NULL,item_type VARCHAR(64) NOT NULL,amount INT NOT NULL,FOREIGN KEY (log_id) REFERENCES sell_logs(id) ON DELETE CASCADE);";
        try (Statement stmt = this.conn().createStatement();){
            stmt.execute(playerTable);
            stmt.execute(logsTable);
            stmt.execute(shulkerTable);
        }
    }

    public void savePlayerData(UUID uuid, String playerName, double totalSold, int totalItems, Map<String, Object> levelData) {
        if (!this.mysqlEnabled || this.conn() == null) {
            return;
        }
        String query = "INSERT INTO player_data (uuid, player_name, total_sold, total_items, level_data) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE player_name = VALUES(player_name), total_sold = VALUES(total_sold), total_items = VALUES(total_items), level_data = VALUES(level_data)";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setString(1, uuid.toString());
            ps.setString(2, playerName);
            ps.setDouble(3, totalSold);
            ps.setInt(4, totalItems);
            ps.setString(5, this.convertLevelDataToJson(levelData));
            ps.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
    }

    public void savePlayerData(UUID uuid, String playerName, double totalSold, int totalItems) {
        this.savePlayerData(uuid, playerName, totalSold, totalItems, new HashMap<String, Object>());
    }

    public Map<String, Object> loadPlayerData(UUID uuid) {
        HashMap<String, Object> data = new HashMap<String, Object>();
        if (!this.mysqlEnabled || this.conn() == null) {
            return data;
        }
        String query = "SELECT * FROM player_data WHERE uuid = ?";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> levelData;
                data.put("totalSold", rs.getDouble("total_sold"));
                data.put("totalItems", rs.getInt("total_items"));
                String levelDataJson = rs.getString("level_data");
                if (levelDataJson != null && !levelDataJson.isEmpty() && !(levelData = this.parseLevelDataFromJson(levelDataJson)).isEmpty()) {
                    data.put("levelData", levelData);
                }
            } else {
                data.put("totalSold", 0.0);
                data.put("totalItems", 0);
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return data;
    }

    public int saveSellLog(UUID uuid, int itemCount, double totalPrice, String itemsSold, Map<String, Integer> shulkerContents) {
        if (!this.mysqlEnabled || this.conn() == null) {
            return -1;
        }
        try {
            String logQuery = "INSERT INTO sell_logs (uuid, item_count, total_price, items_sold) VALUES (?, ?, ?, ?)";
            PreparedStatement ps = this.conn().prepareStatement(logQuery, 1);
            ps.setString(1, uuid.toString());
            ps.setInt(2, itemCount);
            ps.setDouble(3, totalPrice);
            ps.setString(4, itemsSold);
            ps.executeUpdate();
            ResultSet generatedKeys = ps.getGeneratedKeys();
            int logId = -1;
            if (generatedKeys.next()) {
                logId = generatedKeys.getInt(1);
            }
            if (shulkerContents != null && !shulkerContents.isEmpty() && logId != -1) {
                String shulkerQuery = "INSERT INTO shulker_contents (log_id, item_type, amount) VALUES (?, ?, ?)";
                PreparedStatement shulkerPs = this.conn().prepareStatement(shulkerQuery);
                for (Map.Entry<String, Integer> entry : shulkerContents.entrySet()) {
                    shulkerPs.setInt(1, logId);
                    shulkerPs.setString(2, entry.getKey());
                    shulkerPs.setInt(3, entry.getValue());
                    shulkerPs.addBatch();
                }
                shulkerPs.executeBatch();
                shulkerPs.close();
            }
            ps.close();
            return logId;
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
            return -1;
        }
    }

    public Map<Long, Map<String, Object>> getPlayerLogs(UUID uuid, int limit) {
        LinkedHashMap<Long, Map<String, Object>> logs = new LinkedHashMap<Long, Map<String, Object>>();
        if (!this.mysqlEnabled || this.conn() == null) {
            return logs;
        }
        String query = "SELECT * FROM sell_logs WHERE uuid = ? ORDER BY timestamp DESC LIMIT ?";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setString(1, uuid.toString());
            ps.setInt(2, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                HashMap<String, Object> logData = new HashMap<String, Object>();
                long timestamp = rs.getTimestamp("timestamp").getTime();
                int logId = rs.getInt("id");
                logData.put("items", rs.getInt("item_count"));
                logData.put("price", rs.getDouble("total_price"));
                logData.put("itemsSold", rs.getString("items_sold"));
                logData.put("timestamp", new SimpleDateFormat("dd.MM.yyyy HH:mm:ss").format(rs.getTimestamp("timestamp")));
                Map<String, Integer> shulkerContents = this.getShulkerContents(logId);
                if (!shulkerContents.isEmpty()) {
                    logData.put("shulkerContents", shulkerContents);
                }
                logs.put(timestamp, logData);
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return logs;
    }

    private Map<String, Integer> getShulkerContents(int logId) {
        HashMap<String, Integer> contents = new HashMap<String, Integer>();
        if (!this.mysqlEnabled || this.conn() == null) {
            return contents;
        }
        String query = "SELECT * FROM shulker_contents WHERE log_id = ?";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setInt(1, logId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                contents.put(rs.getString("item_type"), rs.getInt("amount"));
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return contents;
    }

    public Map<String, Object> getOfflinePlayerStats(String playerName) {
        HashMap<String, Object> stats = new HashMap<String, Object>();
        if (!this.mysqlEnabled || this.conn() == null) {
            return stats;
        }
        String query = "SELECT * FROM player_data WHERE player_name = ?";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setString(1, playerName);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Map<String, Object> levelData;
                stats.put("totalSold", rs.getDouble("total_sold"));
                stats.put("totalItems", rs.getInt("total_items"));
                stats.put("uuid", rs.getString("uuid"));
                String levelDataJson = rs.getString("level_data");
                if (levelDataJson != null && !levelDataJson.isEmpty() && !(levelData = this.parseLevelDataFromJson(levelDataJson)).isEmpty()) {
                    stats.put("levelData", levelData);
                }
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return stats;
    }

    public List<String> getAllPlayerNames() {
        ArrayList<String> playerNames = new ArrayList<String>();
        if (!this.mysqlEnabled || this.conn() == null) {
            return playerNames;
        }
        String query = "SELECT player_name FROM player_data ORDER BY player_name";
        try (Statement stmt = this.conn().createStatement();
             ResultSet rs = stmt.executeQuery(query);){
            while (rs.next()) {
                playerNames.add(rs.getString("player_name"));
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return playerNames;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public boolean hasPlayerData(String playerName) {
        if (!this.mysqlEnabled) return false;
        if (this.conn() == null) {
            return false;
        }
        String query = "SELECT COUNT(*) FROM player_data WHERE player_name = ?";
        try (PreparedStatement ps = this.conn().prepareStatement(query);){
            ps.setString(1, playerName);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return false;
            boolean bl = rs.getInt(1) > 0;
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return false;
    }

    public boolean deletePlayerData(UUID uuid) {
        boolean bl;
        block9: {
            if (!this.mysqlEnabled || this.conn() == null) {
                return false;
            }
            String query = "DELETE FROM player_data WHERE uuid = ?";
            PreparedStatement ps = this.conn().prepareStatement(query);
            try {
                ps.setString(1, uuid.toString());
                boolean bl2 = bl = ps.executeUpdate() > 0;
                if (ps == null) break block9;
            }
            catch (Throwable throwable) {
                try {
                    if (ps != null) {
                        try {
                            ps.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (SQLException e) {
                    CoreLog.error("MySQLManager", e);
                    return false;
                }
            }
            ps.close();
        }
        return bl;
    }

    public void resetPlayerData(UUID uuid) {
        if (!this.mysqlEnabled || this.conn() == null) {
            return;
        }
        try {
            String updateQuery = "UPDATE player_data SET total_sold = 0, total_items = 0, level_data = '{}' WHERE uuid = ?";
            try (PreparedStatement ps = this.conn().prepareStatement(updateQuery);){
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            }
            String deleteLogsQuery = "DELETE FROM sell_logs WHERE uuid = ?";
            try (PreparedStatement ps = this.conn().prepareStatement(deleteLogsQuery);){
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            }
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public boolean resetPlayerDataByName(String playerName) {
        if (!this.mysqlEnabled) return false;
        if (this.conn() == null) {
            return false;
        }
        String uuidQuery = "SELECT uuid FROM player_data WHERE player_name = ?";
        try (PreparedStatement ps = this.conn().prepareStatement(uuidQuery);){
            ps.setString(1, playerName);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) return false;
            UUID uuid = UUID.fromString(rs.getString("uuid"));
            this.resetPlayerData(uuid);
            boolean bl = true;
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return false;
    }

    public void resetPlayerData(Player player) {
        this.resetPlayerData(player.getUniqueId());
    }

    private String convertLevelDataToJson(Map<String, Object> levelData) {
        if (levelData == null || levelData.isEmpty()) {
            return "{}";
        }
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : levelData.entrySet()) {
            if (!first) {
                json.append(",");
            }
            first = false;
            json.append("\"").append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value instanceof Map) {
                json.append(this.convertCategoryDataToJson((Map)value));
                continue;
            }
            json.append(value);
        }
        json.append("}");
        return json.toString();
    }

    private String convertCategoryDataToJson(Map<String, Object> catData) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : catData.entrySet()) {
            if (!first) {
                json.append(",");
            }
            first = false;
            json.append("\"").append(entry.getKey()).append("\":").append(entry.getValue());
        }
        json.append("}");
        return json.toString();
    }

    private Map<String, Object> parseLevelDataFromJson(String json) {
        HashMap<String, Object> levelData = new HashMap<String, Object>();
        if (json == null || json.isEmpty() || json.equals("{}")) {
            return levelData;
        }
        try {
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                json = json.substring(1, json.length() - 1);
                int depth = 0;
                StringBuilder currentCategory = new StringBuilder();
                StringBuilder currentValue = new StringBuilder();
                boolean inKey = true;
                boolean inString = false;
                for (int i = 0; i < json.length(); ++i) {
                    char c = json.charAt(i);
                    if (c == '\"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                        boolean bl = inString = !inString;
                        if (inKey) {
                            currentCategory.append(c);
                            continue;
                        }
                        currentValue.append(c);
                        continue;
                    }
                    if (!inString) {
                        if (c == '{') {
                            ++depth;
                        } else if (c == '}') {
                            --depth;
                        } else {
                            if (c == ':' && depth == 1 && inKey) {
                                inKey = false;
                                continue;
                            }
                            if (c == ',' && depth == 1) {
                                String category = currentCategory.toString().replace("\"", "");
                                String valueStr = currentValue.toString().trim();
                                Map<String, Object> catData = this.parseCategoryData(valueStr);
                                if (!catData.isEmpty()) {
                                    levelData.put(category, catData);
                                }
                                currentCategory = new StringBuilder();
                                currentValue = new StringBuilder();
                                inKey = true;
                                continue;
                            }
                        }
                    }
                    if (inKey) {
                        currentCategory.append(c);
                        continue;
                    }
                    currentValue.append(c);
                }
                if (currentCategory.length() > 0 && currentValue.length() > 0) {
                    String category = currentCategory.toString().replace("\"", "");
                    String valueStr = currentValue.toString().trim();
                    Map<String, Object> catData = this.parseCategoryData(valueStr);
                    if (!catData.isEmpty()) {
                        levelData.put(category, catData);
                    }
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("MySQLManager", exception); }
        return levelData;
    }

    private Map<String, Object> parseCategoryData(String json) {
        HashMap<String, Object> catData = new HashMap<String, Object>();
        if (json == null || json.isEmpty()) {
            return catData;
        }
        try {
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                String[] parts;
                json = json.substring(1, json.length() - 1);
                for (String part : parts = json.split(",")) {
                    String[] kv = part.split(":", 2);
                    if (kv.length != 2) continue;
                    String key = kv[0].trim().replace("\"", "");
                    String value = kv[1].trim();
                    try {
                        if (value.contains(".")) {
                            catData.put(key, Double.parseDouble(value));
                            continue;
                        }
                        catData.put(key, Integer.parseInt(value));
                    }
                    catch (NumberFormatException e) {
                        catData.put(key, value);
                    }
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("MySQLManager", exception); }
        return catData;
    }

    public void migrateFromFiles(PlayerDataManager playerDataManager) {
        if (!this.mysqlEnabled || this.conn() == null) {
            return;
        }
        try {
            List<String> mysqlPlayers = this.getAllPlayerNames();
            if (!mysqlPlayers.isEmpty()) {
                return;
            }
            List<String> ymlPlayers = playerDataManager.getAllPlayerNames();
            if (ymlPlayers.isEmpty()) {
                return;
            }
            this.plugin.getLogger().info("YML-Data: " + ymlPlayers.size());
            this.plugin.getLogger().info("Migration started...");
            int success = 0;
            int failed = 0;
            for (String playerName : ymlPlayers) {
                try {
                    ConfigurationSection logsSection;
                    FileConfiguration config = playerDataManager.getOfflinePlayerConfig(playerName);
                    if (config == null) {
                        ++failed;
                        continue;
                    }
                    String uuidStr = config.getString("uuid");
                    if (uuidStr == null) {
                        ++failed;
                        continue;
                    }
                    UUID uuid = UUID.fromString(uuidStr);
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
                    this.savePlayerData(uuid, playerName, totalSold, totalItems, levelData);
                    if (config.contains("logs") && (logsSection = config.getConfigurationSection("logs")) != null) {
                        for (String logKey : logsSection.getKeys(false)) {
                            ConfigurationSection shulkerSection;
                            String path = "logs." + logKey;
                            int items = config.getInt(path + ".items", 0);
                            double price = config.getDouble(path + ".price", 0.0);
                            String itemsSold = config.getString(path + ".itemsSold", "");
                            HashMap<String, Integer> shulkerContents = new HashMap<String, Integer>();
                            if (config.contains(path + ".shulkerContents") && (shulkerSection = config.getConfigurationSection(path + ".shulkerContents")) != null) {
                                for (String itemType : shulkerSection.getKeys(false)) {
                                    shulkerContents.put(itemType, shulkerSection.getInt(itemType));
                                }
                            }
                            this.saveSellLog(uuid, items, price, itemsSold, shulkerContents);
                        }
                    }
                    if (++success % 10 != 0) continue;
                    this.plugin.getLogger().info("Migriert: " + success + "/" + ymlPlayers.size() + " Player...");
                }
                catch (Exception e) {
                    CoreLog.error("MySQLManager", e);
                    ++failed;
                }
            }
            this.plugin.getLogger().info("Migration completed!");
            this.plugin.getLogger().info("Successfully migrated: " + success);
            if (failed > 0) {
                this.plugin.getLogger().info("Errors: " + failed);
            }
            this.createYmlBackup(playerDataManager);
        }
        catch (Exception e) {
            CoreLog.error("MySQLManager", e);
        }
    }

    private void createYmlBackup(PlayerDataManager playerDataManager) {
        try {
            File playerDataFolder = new File(this.plugin.getDataFolder(), "Data/playerdata");
            if (!playerDataFolder.exists()) {
                return;
            }
            File backupFolder = new File(this.plugin.getDataFolder(), "Data/backups/playerdata_" + System.currentTimeMillis());
            this.copyFolder(playerDataFolder, backupFolder);
        }
        catch (Exception exception) { CoreLog.warn("MySQLManager", exception); }
    }

    private void copyFolder(File source, File target) throws IOException {
        if (source.isDirectory()) {
            String[] children;
            if (!target.exists()) {
                target.mkdirs();
            }
            if ((children = source.list()) != null) {
                for (String child : children) {
                    this.copyFolder(new File(source, child), new File(target, child));
                }
            }
        } else {
            try (FileInputStream in = new FileInputStream(source);
                 FileOutputStream out = new FileOutputStream(target);){
                int length;
                byte[] buf = new byte[1024];
                while ((length = ((InputStream)in).read(buf)) > 0) {
                    ((OutputStream)out).write(buf, 0, length);
                }
            }
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public boolean isDatabaseEmpty() {
        if (!this.mysqlEnabled) return true;
        if (this.conn() == null) {
            return true;
        }
        String query = "SELECT COUNT(*) FROM player_data";
        try (Statement stmt = this.conn().createStatement();
             ResultSet rs = stmt.executeQuery(query);){
            if (!rs.next()) return true;
            boolean bl = rs.getInt(1) == 0;
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("MySQLManager", e);
        }
        return true;
    }

    public boolean isConnected() {
        try {
            return this.connection != null && !this.connection.isClosed();
        }
        catch (SQLException e) {
            return false;
        }
    }
}

