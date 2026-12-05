package exe.gurbaksh.bounty.manager;

import exe.gurbaksh.core.utils.CoreLog;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import exe.gurbaksh.bounty.Bounty;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class HeadCacheManager {
    private final Bounty plugin;

    public HeadCacheManager(Bounty plugin) {
        this.plugin = plugin;
        this.updateAllOnlinePlayers();
    }

    public void cacheHead(UUID uuid, String name, String base64) {
        CompletableFuture.runAsync(() -> {
            try (PreparedStatement stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("INSERT OR REPLACE INTO player_heads (uuid, name, head_base64, last_updated) VALUES (?, ?, ?, ?)");){
                stmt.setString(1, uuid.toString());
                stmt.setString(2, name);
                stmt.setString(3, base64);
                stmt.setLong(4, System.currentTimeMillis());
                stmt.execute();
            }
            catch (SQLException sQLException) { CoreLog.warn("HeadCacheManager", sQLException); }
        });
    }

    public CompletableFuture<String> getHeadBase64(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (PreparedStatement stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("SELECT head_base64 FROM player_heads WHERE uuid = ?");){
                stmt.setString(1, uuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (!rs.next()) return null;
                String string = rs.getString("head_base64");
                return string;
            }
            catch (SQLException e) {
                CoreLog.error("HeadCacheManager", e);
            }
            return null;
        });
    }

    public CompletableFuture<String> getPlayerName(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            Player player = Bukkit.getPlayer((UUID)uuid);
            if (player != null && player.isOnline()) {
                return player.getName();
            }
            try (PreparedStatement stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("SELECT name FROM player_heads WHERE uuid = ?");){
                stmt.setString(1, uuid.toString());
                ResultSet rs = stmt.executeQuery();
                if (!rs.next()) return null;
                String string = rs.getString("name");
                return string;
            }
            catch (SQLException e) {
                CoreLog.error("HeadCacheManager", e);
            }
            return null;
        });
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public String getPlayerNameSync(UUID uuid) {
        Player player = Bukkit.getPlayer((UUID)uuid);
        if (player != null && player.isOnline()) {
            return player.getName();
        }
        try (PreparedStatement stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("SELECT name FROM player_heads WHERE uuid = ?");){
            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();
            if (!rs.next()) return null;
            String string = rs.getString("name");
            return string;
        }
        catch (SQLException e) {
            CoreLog.error("HeadCacheManager", e);
        }
        return null;
    }

    public CompletableFuture<String> getOrFetchHeadBase64(UUID uuid, String playerName) {
        return this.getHeadBase64(uuid).thenCompose(cached -> {
            if (cached != null && !cached.isEmpty()) {
                return CompletableFuture.completedFuture(cached);
            }
            return this.fetchHeadFromMinecraft(uuid, playerName);
        });
    }

    private CompletableFuture<String> fetchHeadFromMinecraft(UUID uuid, String playerName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PlayerProfile profile = Bukkit.createProfile((UUID)uuid, (String)playerName);
                profile.update().join();
                for (ProfileProperty property : profile.getProperties()) {
                    String base64;
                    if (!property.getName().equals("textures") || (base64 = property.getValue()) == null || base64.isEmpty()) continue;
                    this.cacheHead(uuid, playerName, base64);
                    return base64;
                }
            }
            catch (Exception exception) { CoreLog.warn("HeadCacheManager", exception); }
            return null;
        });
    }

    public String fetchHeadSync(UUID uuid, String playerName) {
        try {
            PlayerProfile profile = Bukkit.createProfile((UUID)uuid, (String)playerName);
            profile.update().join();
            for (ProfileProperty property : profile.getProperties()) {
                String base64;
                if (!property.getName().equals("textures") || (base64 = property.getValue()) == null || base64.isEmpty()) continue;
                this.cacheHead(uuid, playerName, base64);
                return base64;
            }
        }
        catch (Exception exception) { CoreLog.warn("HeadCacheManager", exception); }
        return null;
    }

    public void updateAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.fetchHeadFromMinecraft(player.getUniqueId(), player.getName());
        }
    }
}

