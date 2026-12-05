package exe.gurbaksh.leaderboards.managers;

import exe.gurbaksh.core.utils.CoreLog;
import com.destroystokyo.paper.profile.PlayerProfile;
import exe.gurbaksh.leaderboards.Leaderboards;
import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerTextures;

public class HeadDatabaseManager {
    private final Leaderboards plugin;
    private Connection connection;
    private final ConcurrentHashMap<UUID, ItemStack> headCache = new ConcurrentHashMap();
    private final long CACHE_TIME = 3600000L;
    private ScheduledExecutorService scheduler;

    public HeadDatabaseManager(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public void initializeDatabase() {
        try {
            File dbFile = new File(this.plugin.getDataFolder(), "Data/heads.db");
            if (!dbFile.exists()) {
                dbFile.createNewFile();
            }
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            this.createTable();
        }
        catch (Exception exception) { CoreLog.warn("HeadDatabaseManager", exception); }
    }

    private void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS player_heads (uuid VARCHAR(36) PRIMARY KEY,name VARCHAR(16),texture_url TEXT,last_updated BIGINT)";
        try (Statement stmt = this.connection.createStatement();){
            stmt.execute(sql);
        }
    }

    public ItemStack getPlayerHead(UUID uuid, String playerName) {
        if (this.headCache.containsKey(uuid)) {
            return this.headCache.get(uuid).clone();
        }
        ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
        SkullMeta meta = (SkullMeta)head.getItemMeta();
        String textureURL = this.getTextureFromDatabase(uuid);
        if (textureURL != null && !textureURL.isEmpty()) {
            this.setSkullTexture(meta, textureURL);
        } else {
            Player player = Bukkit.getPlayer((UUID)uuid);
            if (player != null && player.isOnline()) {
                meta.setOwningPlayer((OfflinePlayer)player);
                this.saveTextureToDatabase(uuid, playerName, this.getTextureFromPlayer(player));
            } else {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer((UUID)uuid));
            }
        }
        head.setItemMeta((ItemMeta)meta);
        this.headCache.put(uuid, head.clone());
        if (this.scheduler == null) {
            this.scheduler = Executors.newSingleThreadScheduledExecutor();
        }
        this.scheduler.schedule(() -> this.headCache.remove(uuid), 3600000L, TimeUnit.MILLISECONDS);
        return head;
    }

    private String getTextureFromPlayer(Player player) {
        try {
            PlayerProfile profile = player.getPlayerProfile();
            PlayerTextures textures = profile.getTextures();
            if (textures.getSkin() != null) {
                return textures.getSkin().toString();
            }
        }
        catch (Exception exception) { CoreLog.warn("HeadDatabaseManager", exception); }
        return null;
    }

    private void setSkullTexture(SkullMeta meta, String textureURL) {
        try {
            UUID hashUUID = UUID.nameUUIDFromBytes(textureURL.getBytes());
            org.bukkit.profile.PlayerProfile profile = Bukkit.createPlayerProfile((UUID)hashUUID);
            PlayerTextures textures = profile.getTextures();
            textures.setSkin(new URL(textureURL));
            profile.setTextures(textures);
            meta.setOwnerProfile(profile);
        }
        catch (Exception exception) { CoreLog.warn("HeadDatabaseManager", exception); }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private String getTextureFromDatabase(UUID uuid) {
        String sql = "SELECT texture_url FROM player_heads WHERE uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, uuid.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return null;
            String string = rs.getString("texture_url");
            return string;
        }
        catch (SQLException e) {
            CoreLog.error("HeadDatabaseManager", e);
        }
        return null;
    }

    private void saveTextureToDatabase(UUID uuid, String name, String textureURL) {
        if (textureURL == null) {
            return;
        }
        String sql = "INSERT OR REPLACE INTO player_heads (uuid, name, texture_url, last_updated) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, uuid.toString());
            pstmt.setString(2, name);
            pstmt.setString(3, textureURL);
            pstmt.setLong(4, System.currentTimeMillis());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("HeadDatabaseManager", e);
        }
    }

    public void closeDatabase() {
        if (this.scheduler != null && !this.scheduler.isShutdown()) {
            this.scheduler.shutdown();
        }
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException e) {
            CoreLog.error("HeadDatabaseManager", e);
        }
    }
}

