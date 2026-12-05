package exe.gurbaksh.leaderboards.managers;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.leaderboards.Leaderboards;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class DataManager {
    private final Leaderboards plugin;
    private Connection connection;
    private Economy economy;
    private List<MoneyEntry> cachedFullTopList = null;
    private long lastFullUpdate = 0L;
    private final long FULL_UPDATE_INTERVAL = 30000L;
    private final Map<UUID, Double> balanceCache = new ConcurrentHashMap<UUID, Double>();
    private final Map<UUID, Long> balanceCacheTime = new ConcurrentHashMap<UUID, Long>();
    private final long BALANCE_CACHE_TIME = 5000L;
    private final Map<UUID, Integer> rankCache = new ConcurrentHashMap<UUID, Integer>();
    private int cachedTotalPlayers = -1;
    private long lastTotalUpdate = 0L;
    private ScheduledExecutorService scheduler;
    private ScheduledExecutorService dbScheduler;

    public DataManager(Leaderboards plugin) {
        this.plugin = plugin;
        this.setupEconomy();
        this.startAsyncUpdater();
    }

    private void setupEconomy() {
        RegisteredServiceProvider rsp;
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "Vault") != null && (rsp = Bukkit.getServicesManager().getRegistration(Economy.class)) != null) {
            this.economy = (Economy)rsp.getProvider();
        }
    }

    private void startAsyncUpdater() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
        this.scheduler.scheduleAtFixedRate(() -> {
            try {
                this.updateFullTopListAsync();
            }
            catch (Exception exception) { CoreLog.warn("DataManager", exception); }
        }, 1L, 60L, TimeUnit.SECONDS);
    }

    private void updateFullTopListAsync() {
        if (this.economy == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastFullUpdate < 60000L) {
            return;
        }
        try {
            OfflinePlayer[] players;
            ArrayList<MoneyEntry> allWithMoney = new ArrayList<MoneyEntry>();
            for (OfflinePlayer player : players = Bukkit.getOfflinePlayers()) {
                double balance;
                String name = player.getName();
                if (name == null || name.isEmpty() || !((balance = this.getBalanceDirect(player)) > 0.0)) continue;
                allWithMoney.add(new MoneyEntry(player.getUniqueId(), name, balance));
            }
            allWithMoney.sort((a, b) -> Double.compare(b.balance, a.balance));
            for (int i = 0; i < allWithMoney.size(); ++i) {
                MoneyEntry entry = (MoneyEntry)allWithMoney.get(i);
                entry.rank = i + 1;
                this.rankCache.put(entry.uuid, entry.rank);
            }
            this.cachedFullTopList = allWithMoney;
            this.cachedTotalPlayers = allWithMoney.size();
            this.lastFullUpdate = now;
            this.lastTotalUpdate = now;
        }
        catch (Exception exception) { CoreLog.warn("DataManager", exception); }
    }

    private double getBalanceDirect(OfflinePlayer player) {
        if (this.economy != null && this.economy.isEnabled()) {
            try {
                return this.economy.getBalance(player);
            }
            catch (Exception e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    private double getBalanceWithCache(OfflinePlayer player) {
        Long cacheTime;
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (this.balanceCache.containsKey(uuid) && (cacheTime = this.balanceCacheTime.get(uuid)) != null && now - cacheTime < 5000L) {
            return this.balanceCache.get(uuid);
        }
        double balance = this.getBalanceDirect(player);
        this.balanceCache.put(uuid, balance);
        this.balanceCacheTime.put(uuid, now);
        return balance;
    }

    public List<MoneyEntry> getTopPlayers(int limit, int page) {
        if (this.cachedFullTopList == null) {
            this.updateFullTopListAsync();
            for (int i = 0; i < 10 && this.cachedFullTopList == null; ++i) {
                try {
                    Thread.sleep(100L);
                    continue;
                }
                catch (InterruptedException e) {
                    break;
                }
            }
            if (this.cachedFullTopList == null) {
                return new ArrayList<MoneyEntry>();
            }
        }
        int start = (page - 1) * limit;
        int end = Math.min(start + limit, this.cachedFullTopList.size());
        if (start >= this.cachedFullTopList.size()) {
            return new ArrayList<MoneyEntry>();
        }
        return new ArrayList<MoneyEntry>(this.cachedFullTopList.subList(start, end));
    }

    public List<MoneyEntry> getAllPlayers() {
        if (this.cachedFullTopList == null) {
            this.updateFullTopListAsync();
            for (int i = 0; i < 10 && this.cachedFullTopList == null; ++i) {
                try {
                    Thread.sleep(100L);
                    continue;
                }
                catch (InterruptedException e) {
                    break;
                }
            }
            if (this.cachedFullTopList == null) {
                return new ArrayList<MoneyEntry>();
            }
        }
        return new ArrayList<MoneyEntry>(this.cachedFullTopList);
    }

    public List<MoneyEntry> searchPlayers(String searchTerm) {
        if (this.cachedFullTopList == null) {
            this.updateFullTopListAsync();
            for (int i = 0; i < 10 && this.cachedFullTopList == null; ++i) {
                try {
                    Thread.sleep(100L);
                    continue;
                }
                catch (InterruptedException e) {
                    break;
                }
            }
        }
        if (this.cachedFullTopList == null) {
            return new ArrayList<MoneyEntry>();
        }
        ArrayList<MoneyEntry> results = new ArrayList<MoneyEntry>();
        String lowerSearch = searchTerm.toLowerCase();
        for (MoneyEntry entry : this.cachedFullTopList) {
            if (!entry.name.toLowerCase().contains(lowerSearch)) continue;
            results.add(entry);
        }
        return results;
    }

    public int getTotalPlayersWithMoney() {
        if (this.cachedTotalPlayers == -1 && this.cachedFullTopList != null) {
            this.cachedTotalPlayers = this.cachedFullTopList.size();
        }
        return this.cachedTotalPlayers > 0 ? this.cachedTotalPlayers : 0;
    }

    public int getPlayerRank(OfflinePlayer player) {
        UUID uuid = player.getUniqueId();
        if (this.rankCache.containsKey(uuid)) {
            return this.rankCache.get(uuid);
        }
        if (this.cachedFullTopList != null) {
            for (MoneyEntry entry : this.cachedFullTopList) {
                if (!entry.uuid.equals(uuid)) continue;
                this.rankCache.put(uuid, entry.rank);
                return entry.rank;
            }
        }
        return -1;
    }

    public double getBalance(OfflinePlayer player) {
        return this.getBalanceWithCache(player);
    }

    public void clearCache() {
        this.cachedFullTopList = null;
        this.rankCache.clear();
        this.balanceCache.clear();
        this.balanceCacheTime.clear();
        this.cachedTotalPlayers = -1;
        this.lastFullUpdate = 0L;
        this.lastTotalUpdate = 0L;
        this.updateFullTopListAsync();
    }

    public void initializeDatabase() {
        try {
            File dbFile = new File(this.plugin.getDataFolder(), "Data/stats.db");
            if (!dbFile.exists()) {
                dbFile.createNewFile();
            }
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            this.createTables();
        }
        catch (Exception exception) { CoreLog.warn("DataManager", exception); }
    }

    private void createTables() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS player_stats (uuid VARCHAR(36) PRIMARY KEY,name VARCHAR(16),blocks_broken BIGINT DEFAULT 0,blocks_placed BIGINT DEFAULT 0,deaths BIGINT DEFAULT 0,mobs_killed BIGINT DEFAULT 0,player_kills BIGINT DEFAULT 0,playtime BIGINT DEFAULT 0,last_updated BIGINT)";
        try (Statement stmt = this.connection.createStatement();){
            stmt.execute(sql);
        }
    }

    public void updateStat(Player player, StatType type, long amount) {
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        if (this.dbScheduler == null) {
            this.dbScheduler = Executors.newSingleThreadScheduledExecutor();
        }
        this.dbScheduler.execute(() -> {
            String sql = "INSERT INTO player_stats (uuid, name, " + type.getDbColumn() + ", last_updated) VALUES (?, ?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET " + type.getDbColumn() + " = " + type.getDbColumn() + " + ?, name = excluded.name, last_updated = excluded.last_updated";
            try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
                pstmt.setString(1, uuid.toString());
                pstmt.setString(2, name);
                pstmt.setLong(3, amount);
                pstmt.setLong(4, System.currentTimeMillis());
                pstmt.setLong(5, amount);
                pstmt.executeUpdate();
            }
            catch (SQLException e) {
                CoreLog.error("DataManager", e);
            }
        });
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public long getStat(OfflinePlayer player, StatType type) {
        UUID uuid = player.getUniqueId();
        String sql = "SELECT " + type.getDbColumn() + " FROM player_stats WHERE uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, uuid.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return 0L;
            long l = rs.getLong(1);
            return l;
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
        return 0L;
    }

    public List<StatEntry> getLeaderboard(StatType type, int page, int playersPerPage) {
        if (type == StatType.MONEY) {
            List<MoneyEntry> moneyEntries = this.getTopPlayers(playersPerPage, page);
            ArrayList<StatEntry> entries = new ArrayList<StatEntry>();
            for (MoneyEntry me : moneyEntries) {
                entries.add(new StatEntry(me.uuid, me.name, (long)me.balance, me.rank));
            }
            return entries;
        }
        int offset = (page - 1) * playersPerPage;
        String sql = "SELECT uuid, name, " + type.getDbColumn() + " FROM player_stats WHERE " + type.getDbColumn() + " > 0 ORDER BY " + type.getDbColumn() + " DESC LIMIT ? OFFSET ?";
        ArrayList<StatEntry> entries = new ArrayList<StatEntry>();
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setInt(1, playersPerPage);
            pstmt.setInt(2, offset);
            ResultSet rs = pstmt.executeQuery();
            int rank = offset + 1;
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                String name = rs.getString("name");
                long value = rs.getLong(type.getDbColumn());
                entries.add(new StatEntry(uuid, name, value, rank++));
            }
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
        return entries;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public int getTotalPlayersWithStat(StatType type) {
        if (type == StatType.MONEY) {
            return this.getTotalPlayersWithMoney();
        }
        String sql = "SELECT COUNT(*) FROM player_stats WHERE " + type.getDbColumn() + " > 0";
        try (Statement stmt = this.connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql);){
            if (!rs.next()) return 0;
            int n = rs.getInt(1);
            return n;
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
        return 0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public int getPlayerRank(OfflinePlayer player, StatType type) {
        if (type == StatType.MONEY) {
            return this.getPlayerRank(player);
        }
        long playerValue = this.getStat(player, type);
        if (playerValue <= 0L) {
            return -1;
        }
        String sql = "SELECT COUNT(*) + 1 FROM player_stats WHERE " + type.getDbColumn() + " > ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setLong(1, playerValue);
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return -1;
            int n = rs.getInt(1);
            return n;
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
        return -1;
    }

    public List<StatEntry> searchPlayers(StatType type, String searchTerm) {
        if (type == StatType.MONEY) {
            List<MoneyEntry> moneyResults = this.searchPlayers(searchTerm);
            ArrayList<StatEntry> results = new ArrayList<StatEntry>();
            for (MoneyEntry me : moneyResults) {
                results.add(new StatEntry(me.uuid, me.name, (long)me.balance, me.rank));
            }
            return results;
        }
        String sql = "SELECT uuid, name, " + type.getDbColumn() + " FROM player_stats WHERE name LIKE ? AND " + type.getDbColumn() + " > 0 ORDER BY " + type.getDbColumn() + " DESC LIMIT 100";
        ArrayList<StatEntry> results = new ArrayList<StatEntry>();
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, "%" + searchTerm + "%");
            ResultSet rs = pstmt.executeQuery();
            int rank = 1;
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                String name = rs.getString("name");
                long value = rs.getLong(type.getDbColumn());
                results.add(new StatEntry(uuid, name, value, rank++));
            }
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
        return results;
    }

    public void shutdown() {
        if (this.scheduler != null && !this.scheduler.isShutdown()) {
            this.scheduler.shutdown();
        }
        if (this.dbScheduler != null && !this.dbScheduler.isShutdown()) {
            this.dbScheduler.shutdown();
        }
        this.closeDatabase();
    }

    public void closeDatabase() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException e) {
            CoreLog.error("DataManager", e);
        }
    }

    public static class MoneyEntry {
        public final UUID uuid;
        public final String name;
        public final double balance;
        public int rank;

        public MoneyEntry(UUID uuid, String name, double balance) {
            this.uuid = uuid;
            this.name = name;
            this.balance = balance;
        }
    }

    public static enum StatType {
        BLOCKS_BROKEN("blocks_broken", "blocks-broken"),
        BLOCKS_PLACED("blocks_placed", "blocks-placed"),
        DEATHS("deaths", "deaths"),
        MOBS_KILLED("mobs_killed", "mobs-killed"),
        MONEY("money", "money"),
        PLAYER_KILLS("player_kills", "player-kills"),
        PLAYTIME("playtime", "playtime");

        private final String dbColumn;
        private final String guiName;

        private StatType(String dbColumn, String guiName) {
            this.dbColumn = dbColumn;
            this.guiName = guiName;
        }

        public String getDbColumn() {
            return this.dbColumn;
        }

        public String getGuiName() {
            return this.guiName;
        }

        public static StatType fromGuiName(String guiName) {
            for (StatType type : StatType.values()) {
                if (!type.guiName.equals(guiName)) continue;
                return type;
            }
            return MONEY;
        }
    }

    public static class StatEntry {
        public final UUID uuid;
        public final String name;
        public long value;
        public int rank;

        public StatEntry(UUID uuid, String name, long value, int rank) {
            this.uuid = uuid;
            this.name = name;
            this.value = value;
            this.rank = rank;
        }
    }
}

