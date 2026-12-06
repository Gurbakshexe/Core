package exe.gurbaksh.baltop.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.baltop.Baltop;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
    private final Baltop plugin;
    private Economy economy;
    private final DecimalFormat decimalFormat;
    private List<PlayerBalance> cachedFullTopList = null;
    private long lastFullUpdate = 0L;
    private final long FULL_UPDATE_INTERVAL = 30000L;
    private List<PlayerBalance> cachedRefreshList = null;
    private long lastRefreshUpdate = 0L;
    private final long REFRESH_UPDATE_INTERVAL = 5000L;
    private final Map<UUID, Double> balanceCache = new ConcurrentHashMap<UUID, Double>();
    private final Map<UUID, Long> balanceCacheTime = new ConcurrentHashMap<UUID, Long>();
    private final long BALANCE_CACHE_TIME = 5000L;
    private final Map<UUID, Integer> rankCache = new ConcurrentHashMap<UUID, Integer>();
    private int cachedTotalPlayers = -1;
    private long lastTotalUpdate = 0L;

    public EconomyManager(Baltop plugin) {
        this.plugin = plugin;
        this.decimalFormat = new DecimalFormat(plugin.getConfigManager().getCurrencyFormat());
        this.startAsyncUpdater();
    }

    private void startAsyncUpdater() {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this.plugin, scheduledTask -> this.updateFullTopListAsync(), 20L, 600L);
    }

    private void updateFullTopListAsync() {
        long now = System.currentTimeMillis();
        if (now - this.lastFullUpdate < 30000L) {
            return;
        }
        try {
            OfflinePlayer[] players;
            ArrayList<PlayerBalance> allWithMoney = new ArrayList<PlayerBalance>();
            for (OfflinePlayer player : players = Bukkit.getOfflinePlayers()) {
                double balance;
                String name = player.getName();
                if (name == null || name.isEmpty() || !((balance = this.getBalanceDirect(player)) > 0.0)) continue;
                allWithMoney.add(new PlayerBalance(name, balance, player.getUniqueId()));
            }
            allWithMoney.sort((a, b) -> Double.compare(b.balance, a.balance));
            for (int i = 0; i < allWithMoney.size(); ++i) {
                PlayerBalance pb = (PlayerBalance)allWithMoney.get(i);
                pb.rank = i + 1;
                this.rankCache.put(pb.uuid, pb.rank);
            }
            this.cachedFullTopList = allWithMoney;
            this.cachedTotalPlayers = allWithMoney.size();
            this.lastFullUpdate = now;
            this.lastTotalUpdate = now;
            this.updateRefreshCache(this.plugin.getConfigManager().getRefreshLimit());
        }
        catch (Exception exception) { CoreLog.warn("EconomyManager", exception); }
    }

    private void updateRefreshCache(int limit) {
        try {
            ArrayList<PlayerBalance> refreshList = new ArrayList<PlayerBalance>();
            OfflinePlayer[] players = Bukkit.getOfflinePlayers();
            int count = 0;
            for (OfflinePlayer player : players) {
                double balance;
                if (count >= limit) break;
                String name = player.getName();
                if (name == null || name.isEmpty() || !((balance = this.getBalanceDirect(player)) > 0.0)) continue;
                refreshList.add(new PlayerBalance(name, balance, player.getUniqueId()));
                ++count;
            }
            refreshList.sort((a, b) -> Double.compare(b.balance, a.balance));
            for (int i = 0; i < refreshList.size(); ++i) {
                ((PlayerBalance)refreshList.get((int)i)).rank = i + 1;
            }
            this.cachedRefreshList = refreshList;
            this.lastRefreshUpdate = System.currentTimeMillis();
        }
        catch (Exception exception) { CoreLog.warn("EconomyManager", exception); }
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

    public boolean setupEconomy() {
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "Vault") == null) {
            return false;
        }
        RegisteredServiceProvider rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = (Economy)rsp.getProvider();
        return this.economy != null;
    }

    public double getBalance(OfflinePlayer player) {
        return this.getBalanceWithCache(player);
    }

    public String formatMoney(double amount) {
        double formattedAmount;
        if (!this.plugin.getConfigManager().isAbbreviationsEnabled() || amount < 1000.0) {
            return NumberFormatting.format(this.decimalFormat, amount);
        }
        String[] units = new String[]{"", "K", "M", "B", "T"};
        List<String> customUnits = this.plugin.getConfigManager().getAbbreviationFormats();
        int unitIndex = 0;
        for (formattedAmount = amount; formattedAmount >= 1000.0 && unitIndex < units.length - 1; formattedAmount /= 1000.0, ++unitIndex) {
        }
        String unit = unitIndex > 0 && unitIndex <= customUnits.size() ? customUnits.get(unitIndex - 1) : units[unitIndex];
        return NumberFormatting.format(this.decimalFormat, formattedAmount) + unit;
    }

    public List<PlayerBalance> getTopPlayers(int limit, int page) {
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
                return new ArrayList<PlayerBalance>();
            }
        }
        int start = (page - 1) * limit;
        int end = Math.min(start + limit, this.cachedFullTopList.size());
        if (start >= this.cachedFullTopList.size()) {
            return new ArrayList<PlayerBalance>();
        }
        return new ArrayList<PlayerBalance>(this.cachedFullTopList.subList(start, end));
    }

    public List<PlayerBalance> getRefreshPlayers(int limit) {
        long now = System.currentTimeMillis();
        if (this.cachedRefreshList != null && now - this.lastRefreshUpdate < 5000L) {
            return new ArrayList<PlayerBalance>(this.cachedRefreshList);
        }
        this.updateRefreshCache(limit);
        if (this.cachedRefreshList == null) {
            return new ArrayList<PlayerBalance>();
        }
        return new ArrayList<PlayerBalance>(this.cachedRefreshList);
    }

    public void refreshTopPlayers(int limit) {
        Bukkit.getGlobalRegionScheduler().run((Plugin)this.plugin, scheduledTask -> this.updateRefreshCache(limit));
    }

    public void clearRefreshCache() {
        this.cachedRefreshList = null;
        this.lastRefreshUpdate = 0L;
    }

    public List<PlayerBalance> getAllPlayers() {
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
                return new ArrayList<PlayerBalance>();
            }
        }
        return new ArrayList<PlayerBalance>(this.cachedFullTopList);
    }

    public List<PlayerBalance> searchPlayers(String searchTerm) {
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
            return new ArrayList<PlayerBalance>();
        }
        ArrayList<PlayerBalance> results = new ArrayList<PlayerBalance>();
        String lowerSearch = searchTerm.toLowerCase();
        for (PlayerBalance pb : this.cachedFullTopList) {
            if (!pb.name.toLowerCase().contains(lowerSearch)) continue;
            results.add(pb);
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
            for (PlayerBalance pb : this.cachedFullTopList) {
                if (!pb.uuid.equals(uuid)) continue;
                this.rankCache.put(uuid, pb.rank);
                return pb.rank;
            }
        }
        return -1;
    }

    public void clearCache() {
        this.cachedFullTopList = null;
        this.rankCache.clear();
        this.balanceCache.clear();
        this.balanceCacheTime.clear();
        this.cachedTotalPlayers = -1;
        this.lastFullUpdate = 0L;
        this.lastTotalUpdate = 0L;
        this.clearRefreshCache();
        this.updateFullTopListAsync();
    }

    public boolean isEconomyAvailable() {
        return this.economy != null;
    }

    public static class PlayerBalance {
        public final String name;
        public final double balance;
        public final UUID uuid;
        public int rank;

        public PlayerBalance(String name, double balance, UUID uuid) {
            this.name = name;
            this.balance = balance;
            this.uuid = uuid;
            this.rank = 0;
        }
    }
}

