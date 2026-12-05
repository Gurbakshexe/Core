package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.manager.HologramManager;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class DataManager {
    private final Crates plugin;
    private Connection connection;
    private final Map<Location, String> boundCrates = new ConcurrentHashMap<Location, String>();
    private final ConcurrentHashMap<String, Integer> virtualKeyCache = new ConcurrentHashMap();

    public DataManager(Crates crates) {
        this.plugin = crates;
        this.setupDatabase();
        this.loadBoundCrates();
    }

    private void setupDatabase() {
        File dataFolder = this.plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        File dbFile = new File(dataFolder, "Data/storage.db");
        try {
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            this.createTables();
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("DataManager", e);
        }
    }

    private void createTables() {
        String crateLocationsTable = "CREATE TABLE IF NOT EXISTS crate_locations (\n    id INTEGER PRIMARY KEY AUTOINCREMENT,\n    world_uuid TEXT NOT NULL,\n    world_name TEXT NOT NULL,\n    x INTEGER NOT NULL,\n    y INTEGER NOT NULL,\n    z INTEGER NOT NULL,\n    crate_name TEXT NOT NULL,\n    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,\n    UNIQUE(world_uuid, x, y, z)\n)\n";
        String virtualKeysTable = "CREATE TABLE IF NOT EXISTS virtual_keys (\n    player_uuid TEXT NOT NULL,\n    crate_name TEXT NOT NULL,\n    amount INTEGER DEFAULT 0,\n    PRIMARY KEY (player_uuid, crate_name)\n)\n";
        String crateEffectsTable = "CREATE TABLE IF NOT EXISTS crate_effects (\n    crate_name TEXT PRIMARY KEY,\n    effect TEXT DEFAULT 'CHOOSE'\n)\n";
        try (Statement stmt = this.connection.createStatement();){
            stmt.execute(crateLocationsTable);
            stmt.execute(virtualKeysTable);
            stmt.execute(crateEffectsTable);
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
    }

    public void saveCrateLocation(Location location, String crateName) {
        this.removeCrateLocation(location);
        String sql = "INSERT INTO crate_locations (world_uuid, world_name, x, y, z, crate_name) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            List<HologramManager.HologramLine> lines;
            pstmt.setString(1, location.getWorld().getUID().toString());
            pstmt.setString(2, location.getWorld().getName());
            pstmt.setInt(3, location.getBlockX());
            pstmt.setInt(4, location.getBlockY());
            pstmt.setInt(5, location.getBlockZ());
            pstmt.setString(6, crateName.toLowerCase());
            pstmt.executeUpdate();
            this.boundCrates.put(location, crateName.toLowerCase());
            if (this.plugin.getHologramManager() != null && (lines = this.plugin.getHologramManager().getHologramLines(crateName)) != null && !lines.isEmpty()) {
                this.plugin.getHologramManager().spawnHologram(location, crateName, lines);
            }
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
    }

    public void removeCrateLocation(Location location) {
        String sql = "DELETE FROM crate_locations WHERE world_uuid = ? AND x = ? AND y = ? AND z = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, location.getWorld().getUID().toString());
            pstmt.setInt(2, location.getBlockX());
            pstmt.setInt(3, location.getBlockY());
            pstmt.setInt(4, location.getBlockZ());
            int deleted = pstmt.executeUpdate();
            String crateName = this.boundCrates.remove(location);
            if (crateName != null && this.plugin.getHologramManager() != null) {
                this.plugin.getHologramManager().despawnHologram(crateName);
            }
            if (deleted > 0) {
                // empty if block
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
    }

    public void loadBoundCrates() {
        this.boundCrates.clear();
        String sql = "SELECT world_uuid, world_name, x, y, z, crate_name FROM crate_locations";
        try (Statement stmt = this.connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql);){
            while (rs.next()) {
                String worldUuid = rs.getString("world_uuid");
                World world = Bukkit.getWorld((UUID)UUID.fromString(worldUuid));
                if (world == null) {
                    world = Bukkit.getWorld((String)rs.getString("world_name"));
                }
                if (world == null) continue;
                Location loc = new Location(world, (double)rs.getInt("x"), (double)rs.getInt("y"), (double)rs.getInt("z"));
                String crateName = rs.getString("crate_name");
                this.boundCrates.put(loc, crateName);
            }
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
    }

    public String getCrateAtLocation(Location location) {
        String crate = this.boundCrates.get(location);
        return crate;
    }

    public Map<Location, String> getAllBoundCrates() {
        return new HashMap<Location, String>(this.boundCrates);
    }

    public synchronized void addVirtualKey(UUID playerUUID, String crateName, int amount) {
        String sql = "INSERT INTO virtual_keys (player_uuid, crate_name, amount) VALUES (?, ?, ?) ON CONFLICT(player_uuid, crate_name) DO UPDATE SET amount = amount + ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, crateName.toLowerCase());
            pstmt.setInt(3, amount);
            pstmt.setInt(4, amount);
            pstmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        this.invalidateVirtualKeyCache(playerUUID, crateName);
    }

    public synchronized boolean useVirtualKey(UUID playerUUID, String crateName) {
        boolean bl;
        block8: {
            String sql = "UPDATE virtual_keys SET amount = amount - 1 WHERE player_uuid = ? AND crate_name = ? AND amount > 0";
            PreparedStatement pstmt = this.connection.prepareStatement(sql);
            try {
                pstmt.setString(1, playerUUID.toString());
                pstmt.setString(2, crateName.toLowerCase());
                int affected = pstmt.executeUpdate();
                boolean bl2 = bl = affected > 0;
                if (pstmt == null) break block8;
            }
            catch (Throwable throwable) {
                try {
                    if (pstmt != null) {
                        try {
                            pstmt.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (SQLException e) {
                    this.invalidateVirtualKeyCache(playerUUID, crateName);
                    return false;
                }
            }
            pstmt.close();
        }
        this.invalidateVirtualKeyCache(playerUUID, crateName);
        return bl;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private synchronized int queryVirtualKeyCount(UUID playerUUID, String crateName) {
        String sql = "SELECT amount FROM virtual_keys WHERE player_uuid = ? AND crate_name = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, crateName.toLowerCase());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return 0;
            int n = rs.getInt("amount");
            return n;
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        return 0;
    }

    public synchronized void clearVirtualKeys(UUID playerUUID, String crateName) {
        String sql = "DELETE FROM virtual_keys WHERE player_uuid = ? AND crate_name = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, crateName.toLowerCase());
            pstmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        this.invalidateVirtualKeyCache(playerUUID, crateName);
    }

    public synchronized void clearAllVirtualKeys(UUID playerUUID) {
        String sql = "DELETE FROM virtual_keys WHERE player_uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        this.virtualKeyCache.clear();
    }

    public void setCrateEffect(String crateName, String effect) {
        String sql = "INSERT OR REPLACE INTO crate_effects (crate_name, effect) VALUES (?, ?)";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, crateName.toLowerCase());
            pstmt.setString(2, effect.toUpperCase());
            pstmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public String getCrateEffect(String crateName) {
        String sql = "SELECT effect FROM crate_effects WHERE crate_name = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, crateName.toLowerCase());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return null;
            String string = rs.getString("effect");
            return string;
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
        return null;
    }

    public void removeCrateEffect(String crateName) {
        String sql = "DELETE FROM crate_effects WHERE crate_name = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, crateName.toLowerCase());
            pstmt.executeUpdate();
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
    }

    public Connection getConnection() {
        return this.connection;
    }

    public void closeConnection() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("DataManager", sQLException); }
    }

    private String virtualKeyCacheKey(UUID uUID, String string) {
        return uUID.toString() + "|" + string.toLowerCase();
    }

    private void invalidateVirtualKeyCache(UUID uUID, String string) {
        this.virtualKeyCache.remove(this.virtualKeyCacheKey(uUID, string));
    }

    public int getVirtualKeyCount(UUID uUID, String string) {
        String string2 = this.virtualKeyCacheKey(uUID, string);
        Integer n = this.virtualKeyCache.get(string2);
        if (n != null) {
            return n;
        }
        int n2 = this.queryVirtualKeyCount(uUID, string);
        this.virtualKeyCache.put(string2, n2);
        return n2;
    }
}

