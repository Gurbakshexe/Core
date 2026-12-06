package exe.gurbaksh.shards.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shards.manager.LangManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.io.InputStream;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;

public class ShardManager {
    private final ShardsPlugin plugin;
    private final LangManager langManager;
    private final Map<UUID, Integer> playerShards = new ConcurrentHashMap<UUID, Integer>();
    private final Map<UUID, Long> lastShardTime = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Long> pausedCooldown = new ConcurrentHashMap<UUID, Long>();
    private final long COOLDOWN_TIME = 60000L;
    private FileConfiguration levelConfig;
    private Economy economy;

    public ShardManager(ShardsPlugin plugin) {
        this.plugin = plugin;
        this.langManager = plugin.getLangManager();
        this.setupEconomy();
        this.loadLevelConfig();
        this.startShardTimer();
        this.startNextShardTimer();
    }

    private void setupEconomy() {
        if (CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "Vault") == null) {
            return;
        }
        ServicesManager servicesManager = this.plugin.getServer().getServicesManager();
        RegisteredServiceProvider<Economy> registration = servicesManager.getRegistration(Economy.class);
        this.economy = registration != null ? (Economy)registration.getProvider() : null;
    }

    private void loadLevelConfig() {
        File levelFile = new File(this.plugin.getDataFolder(), "level.yml");
        if (!levelFile.exists()) {
            this.copyFromResources();
        }
        try {
            this.levelConfig = YamlConfiguration.loadConfiguration((File)levelFile);
            if (!this.levelConfig.getKeys(false).isEmpty()) {
                return;
            }
        }
        catch (Exception exception) { CoreLog.warn("ShardManager", exception); }
    }

    private void copyFromResources() {
        try {
            InputStream in;
            if (!this.plugin.getDataFolder().exists()) {
                this.plugin.getDataFolder().mkdirs();
            }
            if ((in = this.plugin.getResource("level.yml")) != null) {
                Files.copy(in, new File(this.plugin.getDataFolder(), "level.yml").toPath(), new CopyOption[0]);
            }
        }
        catch (Exception exception) { CoreLog.warn("ShardManager", exception); }
    }

    private void startShardTimer() {
        this.plugin.runTaskTimer(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.plugin.runForEntity((Entity)player, () -> this.giveShardPerMinute(player));
            }
        }, 20L, 1200L);
    }

    private void startNextShardTimer() {
        this.plugin.runTaskTimer(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.plugin.runForEntity((Entity)player, () -> {
                    long remaining;
                    int gemsPerMinute;
                    long currentTime;
                    long elapsed;
                    if (!this.canEarnShardsAtLocation(player)) {
                        return;
                    }
                    UUID playerId = player.getUniqueId();
                    Long lastTime = this.lastShardTime.get(playerId);
                    if (lastTime != null && (elapsed = (currentTime = System.currentTimeMillis()) - lastTime) >= 60000L && (gemsPerMinute = this.getShardsPerMinute(player)) > 0) {
                        this.giveShards(player, gemsPerMinute);
                        this.sendActionBarMessage(player, gemsPerMinute);
                        this.lastShardTime.put(playerId, currentTime);
                        this.pausedCooldown.remove(playerId);
                    }
                    if (this.levelConfig.getBoolean("next.next-message", true) && (remaining = this.getRemainingCooldown(player)) > 0L) {
                        String message = this.levelConfig.getString("next.next-shard-in", "&7Next shard in &#A303F%shards_next_shard%");
                        message = message.replace("%shards_next_shard%", this.formatTime(remaining));
                        player.sendActionBar(ColorUtils.color(message));
                    }
                });
            }
        }, 1L, 20L);
    }

    private String formatTime(long seconds) {
        if (seconds <= 0L) {
            return "0s";
        }
        long minutes = seconds / 60L;
        long remainingSeconds = seconds % 60L;
        return "" + minutes + remainingSeconds + "s";
    }

    public void giveShardPerMinute(Player player) {
        long elapsed;
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        Long lastTime = this.lastShardTime.get(playerId);
        if (!this.canEarnShardsAtLocation(player)) {
            return;
        }
        if (!player.hasPermission("shards.use")) {
            return;
        }
        if (lastTime != null && (elapsed = currentTime - lastTime) < 60000L) {
            return;
        }
        int gemsPerMinute = this.getShardsPerMinute(player);
        if (gemsPerMinute > 0) {
            this.giveShards(player, gemsPerMinute);
            this.sendActionBarMessage(player, gemsPerMinute);
            this.lastShardTime.put(playerId, currentTime);
            this.pausedCooldown.remove(playerId);
        }
    }

    public void onPlayerLeaveArea(Player player) {
        long currentTime;
        long elapsed;
        UUID playerId = player.getUniqueId();
        Long lastTime = this.lastShardTime.get(playerId);
        if (lastTime != null && (elapsed = (currentTime = System.currentTimeMillis()) - lastTime) < 60000L) {
            long remaining = 60000L - elapsed;
            this.pausedCooldown.put(playerId, remaining);
            this.lastShardTime.remove(playerId);
        }
    }

    public void onPlayerEnterArea(Player player) {
        UUID playerId = player.getUniqueId();
        this.sendAreaJoinMessages(player);
        if (this.pausedCooldown.containsKey(playerId)) {
            long remaining = this.pausedCooldown.get(playerId);
            long currentTime = System.currentTimeMillis();
            long newLastTime = currentTime - (60000L - remaining);
            this.lastShardTime.put(playerId, newLastTime);
            this.pausedCooldown.remove(playerId);
            this.updateActionBarForPlayer(player);
        } else {
            Long lastTime = this.lastShardTime.get(playerId);
            if (lastTime != null) {
                long currentTime = System.currentTimeMillis();
                long elapsed = currentTime - lastTime;
                if (elapsed < 60000L) {
                    this.updateActionBarForPlayer(player);
                } else {
                    this.startNewTimer(player);
                }
            } else {
                this.startNewTimer(player);
            }
        }
    }

    public void startNewTimer(Player player) {
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        this.lastShardTime.put(playerId, currentTime);
        this.pausedCooldown.remove(playerId);
        this.updateActionBarForPlayer(player);
    }

    public void updateActionBarForPlayer(Player player) {
        if (!this.plugin.getConfig().getBoolean("next.next-message", true)) {
            return;
        }
        if (!this.canEarnShardsAtLocation(player)) {
            return;
        }
        long remaining = this.getRemainingCooldown(player);
        if (remaining <= 0L) {
            return;
        }
        String message = this.plugin.getConfig().getString("next.next-shard-in", "&7Next shard in &#A303F%shards_next_shard%");
        message = message.replace("%shards_next_shard%", this.formatTime(remaining));
        player.sendActionBar(ColorUtils.color(message));
    }

    private boolean canEarnShardsAtLocation(Player player) {
        return this.plugin.isCachedEarningArea(player);
    }

    private void sendActionBarMessage(Player player, int n) {
        String string = this.langManager.getMessage("shard-recieved").replace("%shards_added%", String.valueOf(n));
        player.sendMessage(string);
    }

    private void sendAreaJoinMessages(Player player) {
        boolean titleEnabled;
        boolean actionBarEnabled;
        if (this.plugin.getConfig() == null) {
            return;
        }
        boolean chatEnabled = this.plugin.getConfig().getBoolean("area-join.module.chat.enabled", false);
        if (chatEnabled) {
            List chatMessages = this.plugin.getConfig().getStringList("area-join.module.chat.message");
            for (Object message : chatMessages) {
                if (message == null || ((String)message).isEmpty()) continue;
                player.sendMessage(ColorUtils.color((String)message));
            }
        }
        if (actionBarEnabled = this.plugin.getConfig().getBoolean("area-join.module.actionbar.enabled", false)) {
            List<String> actionBarMessages = this.plugin.getConfig().getStringList("area-join.module.actionbar.message");
            for (String message : actionBarMessages) {
                if (message == null || message.isEmpty()) continue;
                player.sendActionBar(ColorUtils.color(message));
            }
        }
        if (titleEnabled = this.plugin.getConfig().getBoolean("area-join.module.title.enabled", false)) {
            List titleMessages = this.plugin.getConfig().getStringList("area-join.module.title.message");
            String title = titleMessages.size() > 0 ? (String)titleMessages.get(0) : "";
            String subtitle = "";
            boolean subtitleEnabled = this.plugin.getConfig().getBoolean("area-join.module.subtitle.enabled", false);
            if (subtitleEnabled) {
                List subMessages = this.plugin.getConfig().getStringList("area-join.module.subtitle.message");
                subtitle = subMessages.size() > 0 ? (String)subMessages.get(0) : "";
            }
            player.sendTitle(ColorUtils.color(title), ColorUtils.color(subtitle), 10, 70, 20);
        }
    }

    public boolean isLevelSystemEnabled() {
        return this.levelConfig.getBoolean("enabled", true);
    }

    public int getShardsPerMinute(Player player) {
        if (this.plugin.isVIPEnabled() && player.hasPermission("shards.vip")) {
            return this.plugin.getVIPShardsPerMinute();
        }
        if (!this.isLevelSystemEnabled()) {
            return this.levelConfig.getInt("level-settings.default-shards-per-minute", 1);
        }
        return this.getShardsPerMinuteForLevel(this.getShardLevel(player));
    }

    public int getShardsPerMinuteForLevel(int level) {
        int defaultGems = this.levelConfig.getInt("level-settings.default-shards-per-minute", 1);
        int moreGemsPerUpgrade = this.levelConfig.getInt("level-settings.more-shards-per-upgrade", 1);
        return defaultGems + (level - 1) * moreGemsPerUpgrade;
    }

    public double getUpgradeCost(int currentLevel) {
        String baseCostStr = this.levelConfig.getString("level-settings.base_cost", "100k");
        double baseCost = this.parseCost(baseCostStr);
        String costMultiplierStr = this.levelConfig.getString("level-settings.cost_multiplier", "25%");
        double costMultiplier = this.parsePercentage(costMultiplierStr);
        return baseCost * Math.pow(1.0 + costMultiplier, currentLevel - 1);
    }

    public double getUpgradeCost(Player player) {
        int currentLevel = this.getShardLevel(player);
        return this.getUpgradeCost(currentLevel);
    }

    private String formatShardsNumber(double number) {
        if (number >= 1.0E9) {
            double billions = number / 1.0E9;
            if (billions == (double)((long)billions)) {
                return NumberFormatting.stringFormat("%.0fB", new Object[]{billions});
            }
            return NumberFormatting.stringFormat("%.1fB", new Object[]{billions});
        }
        if (number >= 1000000.0) {
            double millions = number / 1000000.0;
            if (millions == (double)((long)millions)) {
                return NumberFormatting.stringFormat("%.0fM", new Object[]{millions});
            }
            return NumberFormatting.stringFormat("%.1fM", new Object[]{millions});
        }
        if (number >= 1000.0) {
            double thousands = number / 1000.0;
            if (thousands == (double)((long)thousands)) {
                return NumberFormatting.stringFormat("%.0fk", new Object[]{thousands});
            }
            return NumberFormatting.stringFormat("%.1fk", new Object[]{thousands});
        }
        return NumberFormatting.stringFormat("%.0f", new Object[]{number});
    }

    public String getUpgradeCostFormatted(Player player) {
        double upgradeCost = this.getUpgradeCost(player);
        String currency = this.getUpgradeCurrency();
        if (currency.equalsIgnoreCase("VAULT") && this.economy != null) {
            return this.economy.format(upgradeCost);
        }
        return this.formatShardsNumber(upgradeCost) + " \u2726";
    }

    private double parseCost(String costStr) {
        if (costStr == null) {
            return 100000.0;
        }
        costStr = costStr.toLowerCase().trim();
        try {
            if (costStr.endsWith("K")) {
                return Double.parseDouble(costStr.replace("K", "")) * 1000.0;
            }
            if (costStr.endsWith("M")) {
                return Double.parseDouble(costStr.replace("M", "")) * 1000000.0;
            }
            if (costStr.endsWith("B")) {
                return Double.parseDouble(costStr.replace("B", "")) * 1.0E9;
            }
            return Double.parseDouble(costStr);
        }
        catch (NumberFormatException e) {
            return 100000.0;
        }
    }

    private double parsePercentage(String percentageStr) {
        if (percentageStr == null) {
            return 0.25;
        }
        percentageStr = percentageStr.toLowerCase().trim();
        try {
            if (percentageStr.endsWith("%")) {
                return Double.parseDouble(percentageStr.replace("%", "")) / 100.0;
            }
            return Double.parseDouble(percentageStr);
        }
        catch (NumberFormatException e) {
            return 0.25;
        }
    }

    public int getMaxLevel() {
        return this.levelConfig.getInt("max-level", 100);
    }

    public void sendLevelUpMessage(Player player, int newLevel) {
        String personalMessage = this.levelConfig.getString("level-settings.level_up_message", "&#00FF00You upgraded your shards level to &#A303F9%shards_level%&#00FF00!");
        personalMessage = personalMessage.replace("%shards_level%", String.valueOf(newLevel)).replace("%player%", player.getName());
        player.sendActionBar(ColorUtils.color(personalMessage));
        if (this.levelConfig.getBoolean("announce_level_ups", true)) {
            if (this.levelConfig.isList("message")) {
                List<String> announceMessages = this.levelConfig.getStringList("message");
                for (String message : announceMessages) {
                    message = message.replace("%shards_level%", String.valueOf(newLevel)).replace("%player%", player.getName());
                    Bukkit.broadcastMessage((String)ColorUtils.color(message));
                }
            } else {
                String announceMessage = this.levelConfig.getString("message", "");
                announceMessage = announceMessage.replace("%shards_level%", String.valueOf(newLevel)).replace("%player%", player.getName());
                Bukkit.broadcastMessage((String)ColorUtils.color(announceMessage));
            }
        }
    }

    public String getUpgradeCurrency() {
        return this.levelConfig.getString("currency", "VAULT");
    }

    public void giveShards(Player player, int amount) {
        if (player == null || amount <= 0) {
            return;
        }
        UUID playerId = player.getUniqueId();
        try {
            int boosterAmount = this.plugin.getShardBoosterManager().getBoosterAmount(player);
            int finalAmount = amount * boosterAmount;
            this.plugin.getDatabaseManager().addShards(playerId, finalAmount);
            int currentGems = this.getShards(playerId);
            this.playerShards.put(playerId, currentGems + finalAmount);
        }
        catch (Exception e) {
            CoreLog.error("ShardManager", e);
        }
    }

    public boolean takeShards(Player player, int amount) {
        if (player == null || amount <= 0) {
            return false;
        }
        UUID playerId = player.getUniqueId();
        int currentGems = this.getShards(playerId);
        if (currentGems < amount) {
            return false;
        }
        try {
            this.plugin.getDatabaseManager().removeGems(playerId, amount);
            this.playerShards.put(playerId, currentGems - amount);
            return true;
        }
        catch (Exception e) {
            return false;
        }
    }

    public void setShards(Player player, int amount) {
        if (player == null) {
            return;
        }
        UUID playerId = player.getUniqueId();
        try {
            this.plugin.getDatabaseManager().setShards(playerId, amount);
            this.playerShards.put(playerId, amount);
        }
        catch (Exception exception) { CoreLog.warn("ShardManager", exception); }
    }

    public int getShards(UUID playerId) {
        if (this.playerShards.containsKey(playerId)) {
            return this.playerShards.get(playerId);
        }
        try {
            int gems = this.plugin.getDatabaseManager().getShards(playerId);
            this.playerShards.put(playerId, gems);
            return gems;
        }
        catch (Exception e) {
            CoreLog.error("ShardManager", e);
            return 0;
        }
    }

    public int getShards(Player player) {
        return this.getShards(player.getUniqueId());
    }

    public int getShardLevel(Player player) {
        if (this.plugin instanceof ShardsPlugin) {
            return this.plugin.getDatabaseManager().getShardLevel(player.getUniqueId());
        }
        return 1;
    }

    public void setShardLevel(Player player, int level) {
        UUID playerId = player.getUniqueId();
        try {
            this.plugin.getDatabaseManager().setShardLevel(playerId, level);
            this.sendLevelUpMessage(player, level);
        }
        catch (Exception e) {
            CoreLog.error("ShardManager", e);
        }
    }

    public void loadPlayerData(Player player) {
        UUID playerId = player.getUniqueId();
        int gems = this.getShards(playerId);
        int level = this.getShardLevel(player);
    }

    public void savePlayerData(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.playerShards.containsKey(playerId)) {
            int gems = this.playerShards.get(playerId);
            try {
                this.plugin.getDatabaseManager().setShards(playerId, gems);
            }
            catch (Exception exception) { CoreLog.warn("ShardManager", exception); }
        }
        this.playerShards.remove(playerId);
    }

    public boolean hasEnoughShards(Player player, int amount) {
        return this.getShards(player) >= amount;
    }

    public long getRemainingCooldown(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.pausedCooldown.containsKey(playerId)) {
            long remaining = this.pausedCooldown.get(playerId);
            if (remaining <= 0L) {
                this.pausedCooldown.remove(playerId);
                return 0L;
            }
            return (remaining + 500L) / 1000L;
        }
        Long lastTime = this.lastShardTime.get(playerId);
        if (lastTime == null) {
            return 0L;
        }
        long currentTime = System.currentTimeMillis();
        long elapsed = currentTime - lastTime;
        if (elapsed >= 60000L) {
            return 0L;
        }
        long remaining = 60000L - elapsed;
        return (remaining + 500L) / 1000L;
    }

    public long getRemainingCooldownMillis(Player player) {
        Long lastTime = this.lastShardTime.get(player.getUniqueId());
        if (lastTime == null) {
            return 0L;
        }
        long currentTime = System.currentTimeMillis();
        long timePassed = currentTime - lastTime;
        if (timePassed >= 60000L) {
            return 0L;
        }
        return 60000L - timePassed;
    }

    public void resetCooldown(Player player) {
        UUID playerId = player.getUniqueId();
        this.lastShardTime.put(playerId, System.currentTimeMillis() - 60000L);
        this.pausedCooldown.remove(playerId);
    }

    public void forceResetCooldown(Player player) {
        UUID playerId = player.getUniqueId();
        this.lastShardTime.remove(playerId);
        this.pausedCooldown.remove(playerId);
    }

    public void resetCooldownOnQuit(Player player) {
        UUID playerId = player.getUniqueId();
        this.lastShardTime.remove(playerId);
        this.pausedCooldown.remove(playerId);
    }

    public String getPlayerStats(Player player) {
        int gems = this.getShards(player);
        int level = this.getShardLevel(player);
        int gemsPerMinute = this.getShardsPerMinute(player);
        double upgradeCost = this.getUpgradeCost(player);
        String currency = this.getUpgradeCurrency();
        Object formattedCost = currency.equalsIgnoreCase("VAULT") && this.economy != null ? this.economy.format(upgradeCost) : NumberFormatting.stringFormat("%,.0f", new Object[]{upgradeCost}) + " \u2726";
        return NumberFormatting.stringFormat("&7Shards: &e%,d &7| Level: &e%d &7| Shards/Minute: &e%d &7| Upgrade: &e%s", new Object[]{gems, level, gemsPerMinute, formattedCost});
    }

    public String getDetailedPlayerStats(Player player) {
        int gems = this.getShards(player);
        int level = this.getShardLevel(player);
        int gemsPerMinute = this.getShardsPerMinute(player);
        double upgradeCost = this.getUpgradeCost(player);
        int maxLevel = this.getMaxLevel();
        long cooldown = this.getRemainingCooldown(player);
        String currency = this.getUpgradeCurrency();
        Object formattedCost = currency.equalsIgnoreCase("VAULT") && this.economy != null ? this.economy.format(upgradeCost) : NumberFormatting.stringFormat("%,.0f", new Object[]{upgradeCost});
        return NumberFormatting.stringFormat("&7Shards: &e%,d &7| Level: &e%d/%d &7| Shards/Minute: &e%d\n&7Upgrade-Costs: &e%s &7| Cooldown: &e%d Sekunden", new Object[]{gems, level, maxLevel, gemsPerMinute, formattedCost, cooldown});
    }

    public void reloadLevelConfig() {
        this.loadLevelConfig();
    }

    public boolean canUpgrade(Player player) {
        int maxLevel;
        int currentLevel = this.getShardLevel(player);
        if (currentLevel >= (maxLevel = this.getMaxLevel())) {
            return false;
        }
        double upgradeCost = this.getUpgradeCost(player);
        String currency = this.getUpgradeCurrency();
        if (currency.equalsIgnoreCase("VAULT")) {
            if (this.economy != null) {
                return this.economy.has((OfflinePlayer)player, upgradeCost);
            }
            return false;
        }
        if (currency.equalsIgnoreCase("DonutShards")) {
            int upgradeCostInt;
            int currentGems = this.getShards(player);
            return currentGems >= (upgradeCostInt = (int)Math.round(upgradeCost));
        }
        if (this.economy != null) {
            return this.economy.has((OfflinePlayer)player, upgradeCost);
        }
        return false;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public boolean upgradePlayer(Player player) {
        if (!this.canUpgrade(player)) {
            return false;
        }
        double upgradeCost = this.getUpgradeCost(player);
        int upgradeCostInt = (int)Math.round(upgradeCost);
        String currency = this.getUpgradeCurrency();
        try {
            if (currency.equalsIgnoreCase("VAULT")) {
                if (this.economy == null) return false;
                if (!this.economy.withdrawPlayer((OfflinePlayer)player, upgradeCost).transactionSuccess()) {
                    return false;
                }
            } else if (currency.equalsIgnoreCase("DonutShards")) {
                boolean success = this.takeShards(player, upgradeCostInt);
                if (!success) {
                    return false;
                }
            } else {
                if (this.economy == null) return false;
                if (!this.economy.withdrawPlayer((OfflinePlayer)player, upgradeCost).transactionSuccess()) {
                    return false;
                }
            }
            int newLevel = this.getShardLevel(player) + 1;
            this.setShardLevel(player, newLevel);
            return true;
        }
        catch (Exception e) {
            CoreLog.error("ShardManager", e);
            return false;
        }
    }

    public FileConfiguration getLevelConfig() {
        return this.levelConfig;
    }
}

