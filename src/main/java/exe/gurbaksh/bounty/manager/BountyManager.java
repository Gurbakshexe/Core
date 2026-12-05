package exe.gurbaksh.bounty.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Sched;

import exe.gurbaksh.bounty.Bounty;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public class BountyManager {
    private final Bounty plugin;
    private final Map<UUID, Double> bountyCache;
    private final Map<UUID, Long> bountyTimestampCache;
    private final Map<UUID, Map.Entry<UUID, Map.Entry<String, Double>>> pendingBounties;

    public BountyManager(Bounty plugin) {
        this.plugin = plugin;
        this.bountyCache = new ConcurrentHashMap<UUID, Double>();
        this.bountyTimestampCache = new ConcurrentHashMap<UUID, Long>();
        this.pendingBounties = new ConcurrentHashMap<UUID, Map.Entry<UUID, Map.Entry<String, Double>>>();
        this.loadAllBounties();
    }

    private void loadAllBounties() {
        try (Statement stmt = this.plugin.getDatabaseConnection().createStatement();
             ResultSet rs = stmt.executeQuery("SELECT target_uuid, SUM(amount) as total, MAX(timestamp) as last FROM bounties WHERE claimed = 0 GROUP BY target_uuid");){
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("target_uuid"));
                this.bountyCache.put(uuid, rs.getDouble("total"));
                this.bountyTimestampCache.put(uuid, rs.getLong("last"));
            }
        }
        catch (SQLException e) {
            CoreLog.error("BountyManager", e);
        }
    }

    public CompletableFuture<Boolean> addBounty(UUID target, String targetName, UUID adder, double amount) {
        return CompletableFuture.supplyAsync(() -> {
            Boolean bl;
            block8: {
                PreparedStatement stmt = this.plugin.getDatabaseConnection().prepareStatement("INSERT INTO bounties (target_uuid, target_name, amount, added_by, timestamp) VALUES (?, ?, ?, ?, ?)");
                try {
                    stmt.setString(1, target.toString());
                    stmt.setString(2, targetName);
                    stmt.setDouble(3, amount);
                    stmt.setString(4, adder != null ? adder.toString() : null);
                    stmt.setLong(5, System.currentTimeMillis());
                    stmt.execute();
                    this.bountyCache.merge(target, amount, Double::sum);
                    this.bountyTimestampCache.put(target, System.currentTimeMillis());
                    bl = true;
                    if (stmt == null) break block8;
                }
                catch (Throwable throwable) {
                    try {
                        if (stmt != null) {
                            try {
                                stmt.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        CoreLog.error("BountyManager", e);
                        return false;
                    }
                }
                stmt.close();
            }
            return bl;
        });
    }

    public CompletableFuture<Double> claimBounty(UUID target, UUID killer) {
        return CompletableFuture.supplyAsync(() -> {
            Double d;
            block9: {
                double total = this.getBounty(target);
                if (total <= 0.0) {
                    return 0.0;
                }
                PreparedStatement stmt = this.plugin.getDatabaseConnection().prepareStatement("UPDATE bounties SET claimed = 1 WHERE target_uuid = ? AND claimed = 0");
                try {
                    stmt.setString(1, target.toString());
                    stmt.execute();
                    this.bountyCache.remove(target);
                    this.bountyTimestampCache.remove(target);
                    d = total;
                    if (stmt == null) break block9;
                }
                catch (Throwable throwable) {
                    try {
                        if (stmt != null) {
                            try {
                                stmt.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (SQLException e) {
                        CoreLog.error("BountyManager", e);
                        return 0.0;
                    }
                }
                stmt.close();
            }
            return d;
        });
    }

    public double getBounty(UUID target) {
        return this.bountyCache.getOrDefault(target, 0.0);
    }

    public long getBountyTimestamp(UUID target) {
        return this.bountyTimestampCache.getOrDefault(target, 0L);
    }

    public List<Map.Entry<UUID, Double>> getTopBounties(int limit) {
        return this.bountyCache.entrySet().stream().sorted(Map.Entry.<UUID, Double>comparingByValue().reversed()).limit(limit).toList();
    }

    public List<Map.Entry<UUID, Double>> getAllBountiesSorted(String sortBy) {
        return this.bountyCache.entrySet().stream().sorted(switch (sortBy) {
            case "oldest" -> Comparator.<Map.Entry<UUID, Double>, Long>comparing(e -> this.bountyTimestampCache.getOrDefault(e.getKey(), 0L));
            case "highest_price" -> Map.Entry.<UUID, Double>comparingByValue().reversed();
            case "lowest_price" -> Map.Entry.<UUID, Double>comparingByValue();
            default -> Comparator.<Map.Entry<UUID, Double>>comparingLong(e -> this.bountyTimestampCache.getOrDefault(e.getKey(), 0L)).reversed();
        }).toList();
    }

    public void addPendingBounty(UUID adder, UUID targetUUID, String targetName, double amount) {
        this.pendingBounties.put(adder, Map.entry(targetUUID, Map.entry(targetName, amount)));
        Sched.globalLater((Plugin)this.plugin, () -> this.removePendingBounty(adder), 600L);
    }

    public Map.Entry<UUID, Map.Entry<String, Double>> getPendingBounty(UUID adder) {
        return this.pendingBounties.get(adder);
    }

    public boolean hasPendingBounty(UUID adder) {
        return this.pendingBounties.containsKey(adder);
    }

    public void removePendingBounty(UUID adder) {
        this.pendingBounties.remove(adder);
    }
}

