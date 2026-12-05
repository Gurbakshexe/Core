package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.AuctionHouse;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class PlayerDataManager {
    private Connection connection;
    private final AuctionHouse plugin = AuctionHouse.getInstance();

    public PlayerDataManager() {
        this.initDatabase();
    }

    private void initDatabase() {
        try {
            File dataFolder = this.plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            File dbFile = new File(dataFolder, "Data/player.db");
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            this.createTables();
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
    }

    private void createTables() throws SQLException {
        String createPlayerSettingsTable = "    CREATE TABLE IF NOT EXISTS player_settings (\n        player_uuid VARCHAR(36) PRIMARY KEY,\n        fast_buy BOOLEAN DEFAULT 0,\n        fast_sell BOOLEAN DEFAULT 0,\n        last_updated BIGINT NOT NULL\n    )\n";
        try (Statement stmt = this.connection.createStatement();){
            stmt.execute(createPlayerSettingsTable);
        }
    }

    public void setFastBuy(UUID playerUUID, boolean enabled) {
        boolean currentFastSell = false;
        String checkSql = "SELECT fast_sell FROM player_settings WHERE player_uuid = ?";
        try (PreparedStatement checkStmt = this.connection.prepareStatement(checkSql);){
            checkStmt.setString(1, playerUUID.toString());
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                currentFastSell = rs.getBoolean("fast_sell");
            }
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
        String sql = "    INSERT OR REPLACE INTO player_settings (player_uuid, fast_buy, fast_sell, last_updated)\n    VALUES (?, ?, ?, ?)\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setBoolean(2, enabled);
            pstmt.setBoolean(3, currentFastSell);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public boolean getFastBuy(UUID playerUUID) {
        String sql = "SELECT fast_buy FROM player_settings WHERE player_uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return false;
            boolean bl = rs.getBoolean("fast_buy");
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
        return false;
    }

    public void setFastSell(UUID playerUUID, boolean enabled) {
        boolean currentFastBuy = false;
        String checkSql = "SELECT fast_buy FROM player_settings WHERE player_uuid = ?";
        try (PreparedStatement checkStmt = this.connection.prepareStatement(checkSql);){
            checkStmt.setString(1, playerUUID.toString());
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                currentFastBuy = rs.getBoolean("fast_buy");
            }
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
        String sql = "    INSERT OR REPLACE INTO player_settings (player_uuid, fast_buy, fast_sell, last_updated)\n    VALUES (?, ?, ?, ?)\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setBoolean(2, currentFastBuy);
            pstmt.setBoolean(3, enabled);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public boolean getFastSell(UUID playerUUID) {
        String sql = "SELECT fast_sell FROM player_settings WHERE player_uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return false;
            boolean bl = rs.getBoolean("fast_sell");
            return bl;
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
        return false;
    }

    public void savePlayerSettings(UUID playerUUID, boolean fastBuy, boolean fastSell) {
        String sql = "    INSERT OR REPLACE INTO player_settings (player_uuid, fast_buy, fast_sell, last_updated)\n    VALUES (?, ?, ?, ?)\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setBoolean(2, fastBuy);
            pstmt.setBoolean(3, fastSell);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public PlayerSettings loadPlayerSettings(UUID playerUUID) {
        String sql = "SELECT fast_buy, fast_sell FROM player_settings WHERE player_uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return new PlayerSettings(false, false);
            PlayerSettings playerSettings = new PlayerSettings(rs.getBoolean("fast_buy"), rs.getBoolean("fast_sell"));
            return playerSettings;
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
        return new PlayerSettings(false, false);
    }

    public void closeConnection() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException e) {
            CoreLog.error("PlayerDataManager", e);
        }
    }

    public static class PlayerSettings {
        private final boolean fastBuy;
        private final boolean fastSell;

        public PlayerSettings(boolean fastBuy, boolean fastSell) {
            this.fastBuy = fastBuy;
            this.fastSell = fastSell;
        }

        public boolean isFastBuy() {
            return this.fastBuy;
        }

        public boolean isFastSell() {
            return this.fastSell;
        }
    }
}

