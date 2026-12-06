package exe.gurbaksh.placeholders;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class Placeholders
extends FeatureModule {
    private static Placeholders instance;
    private FileConfiguration config;
    private final DecimalFormat decimalFormat = new DecimalFormat("#,##0.00");
    private final DecimalFormat wholeNumberFormat = new DecimalFormat("#,##0");
    private Economy economy = null;
    private final Map<String, CachedData> cache = new ConcurrentHashMap<String, CachedData>();
    private final long CACHE_TIME = 10000L;
    private boolean isFolia = false;
    private Path statsFolderPath;
    private final Map<UUID, BlockStats> blockStatsCache = new ConcurrentHashMap<UUID, BlockStats>();
    private final long BLOCK_STATS_CACHE_TIME = 30000L;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.config = this.getConfig();
        if (!this.setupEconomy()) {
            // empty if block
        }
        this.isFolia = this.checkFolia();
        if (this.isFolia) {
            this.findStatsFolder();
        }
        if (!CoreBridge.isPluginEnabled(Bukkit.getPluginManager(), "PlaceholderAPI")) {
            CoreBridge.disablePlugin(Bukkit.getPluginManager(), this);
            return;
        }
        new HoloramsExpansion(this).register();
    }

    private boolean setupEconomy() {
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "Vault") == null) {
            return false;
        }
        RegisteredServiceProvider rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = (Economy)rsp.getProvider();
        return this.economy != null;
    }

    private boolean checkFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    private void findStatsFolder() {
        try {
            String[] possiblePaths = new String[]{"world/stats", "world_nether/stats", "world_the_end/stats", "region/world/stats", "region/world_nether/stats", "region/world_the_end/stats"};
            File serverFolder = Bukkit.getWorldContainer();
            for (String path : possiblePaths) {
                File testFolder = new File(serverFolder, path);
                if (!testFolder.exists() || !testFolder.isDirectory()) continue;
                this.statsFolderPath = testFolder.toPath();
                return;
            }
        }
        catch (Exception exception) { CoreLog.warn("Placeholders", exception); }
    }

    @Override
    public void onDisable() {
    }

    public static Placeholders getInstance() {
        return instance;
    }

    public String getRandomNA() {
        List naList = this.config.getStringList("n/a");
        if (naList.isEmpty()) {
            return "N/A";
        }
        Random random = new Random();
        return (String)naList.get(random.nextInt(naList.size()));
    }

    public String formatAmount(double amount) {
        int unitIndex;
        if (amount < 1000.0) {
            return NumberFormatting.format(this.wholeNumberFormat, amount);
        }
        String[] units = new String[]{"", "K", "M", "B", "T"};
        String[] customUnits = new String[]{this.config.getString("amount-format.k", "K"), this.config.getString("amount-format.m", "M"), this.config.getString("amount-format.b", "B"), this.config.getString("amount-format.t", "T")};
        for (unitIndex = 0; amount >= 1000.0 && unitIndex < units.length - 1; amount /= 1000.0, ++unitIndex) {
        }
        String unit = unitIndex > 0 && unitIndex <= customUnits.length ? customUnits[unitIndex - 1] : units[unitIndex];
        return NumberFormatting.format(this.decimalFormat, amount) + unit;
    }

    public String formatPlaytime(long minutes) {
        if (minutes < 60L) {
            return minutes + this.config.getString("playtime-format.m", "m");
        }
        long hours = minutes / 60L;
        long remainingMinutes = minutes % 60L;
        if (hours < 24L) {
            return hours + this.config.getString("playtime-format.h", "h") + (String)(remainingMinutes > 0L ? " " + remainingMinutes + this.config.getString("playtime-format.m", "m") : "");
        }
        long days = hours / 24L;
        long remainingHours = hours % 24L;
        return days + this.config.getString("playtime-format.d", "d") + (String)(remainingHours > 0L ? " " + remainingHours + this.config.getString("playtime-format.h", "h") : "") + (String)(remainingMinutes > 0L ? " " + remainingMinutes + this.config.getString("playtime-format.m", "m") : "");
    }

    private int getBlocksPlaced(OfflinePlayer player) {
        try {
            BlockStats stats = this.getBlockStats(player.getUniqueId());
            return stats != null ? stats.placed : 0;
        }
        catch (Exception e) {
            return 0;
        }
    }

    private int getBlocksBroken(OfflinePlayer player) {
        try {
            BlockStats stats = this.getBlockStats(player.getUniqueId());
            return stats != null ? stats.broken : 0;
        }
        catch (Exception e) {
            return 0;
        }
    }

    private BlockStats getBlockStats(UUID playerUUID) {
        BlockStats cached = this.blockStatsCache.get(playerUUID);
        if (cached != null && System.currentTimeMillis() - cached.timestamp < 30000L) {
            return cached;
        }
        BlockStats stats = new BlockStats();
        try {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)playerUUID);
            if (player.isOnline() && player.getPlayer() != null) {
                Player onlinePlayer = player.getPlayer();
                stats.placed = this.getTotalBlocksPlacedOnline(onlinePlayer);
                stats.broken = this.getTotalBlocksBrokenOnline(onlinePlayer);
            } else if (this.isFolia && this.statsFolderPath != null) {
                stats.placed = this.loadAllPlacedBlocksFromFile(playerUUID);
                stats.broken = this.loadAllBrokenBlocksFromFile(playerUUID);
            } else {
                stats.placed = this.getTotalBlocksPlacedOffline(player);
                stats.broken = this.getTotalBlocksBrokenOffline(player);
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        stats.timestamp = System.currentTimeMillis();
        this.blockStatsCache.put(playerUUID, stats);
        return stats;
    }

    private int getTotalBlocksPlacedOnline(Player player) {
        int total = 0;
        try {
            for (Material material : Material.values()) {
                if (!material.isBlock()) continue;
                try {
                    total += player.getStatistic(Statistic.USE_ITEM, material);
                }
                catch (IllegalArgumentException e) { CoreLog.debug("Placeholders", e); }
                catch (Exception e) { CoreLog.warn("Placeholders", e); }
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        return total;
    }

    private int getTotalBlocksBrokenOnline(Player player) {
        int total = 0;
        try {
            for (Material material : Material.values()) {
                if (!material.isBlock()) continue;
                try {
                    total += player.getStatistic(Statistic.MINE_BLOCK, material);
                }
                catch (IllegalArgumentException e) { CoreLog.debug("Placeholders", e); }
                catch (Exception e) { CoreLog.warn("Placeholders", e); }
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        return total;
    }

    private int loadAllPlacedBlocksFromFile(UUID playerUUID) {
        try {
            if (this.statsFolderPath == null) {
                return 0;
            }
            Path statsFile = this.statsFolderPath.resolve(playerUUID.toString() + ".json");
            if (!Files.exists(statsFile, new LinkOption[0])) {
                return 0;
            }
            String content = new String(Files.readAllBytes(statsFile));
            int total = 0;
            String searchPattern = "\"minecraft:used:";
            int index = 0;
            while ((index = content.indexOf(searchPattern, index)) != -1) {
                int colonIndex = content.indexOf(":", index + searchPattern.length());
                int valueStartIndex = colonIndex + 1;
                int valueEndIndex = content.indexOf(",", valueStartIndex);
                if (valueEndIndex == -1) {
                    valueEndIndex = content.indexOf("}", valueStartIndex);
                }
                if (valueEndIndex > valueStartIndex) {
                    String valueStr = content.substring(valueStartIndex, valueEndIndex).trim();
                    if (!(valueStr = valueStr.replaceAll("[^0-9]", "")).isEmpty()) {
                        total += Integer.parseInt(valueStr);
                    }
                }
                index = valueEndIndex;
            }
            return total;
        }
        catch (Exception e) {
            return 0;
        }
    }

    private int loadAllBrokenBlocksFromFile(UUID playerUUID) {
        try {
            if (this.statsFolderPath == null) {
                return 0;
            }
            Path statsFile = this.statsFolderPath.resolve(playerUUID.toString() + ".json");
            if (!Files.exists(statsFile, new LinkOption[0])) {
                return 0;
            }
            String content = new String(Files.readAllBytes(statsFile));
            int total = 0;
            String searchPattern = "\"minecraft:mined:";
            int index = 0;
            while ((index = content.indexOf(searchPattern, index)) != -1) {
                int colonIndex = content.indexOf(":", index + searchPattern.length());
                int valueStartIndex = colonIndex + 1;
                int valueEndIndex = content.indexOf(",", valueStartIndex);
                if (valueEndIndex == -1) {
                    valueEndIndex = content.indexOf("}", valueStartIndex);
                }
                if (valueEndIndex > valueStartIndex) {
                    String valueStr = content.substring(valueStartIndex, valueEndIndex).trim();
                    if (!(valueStr = valueStr.replaceAll("[^0-9]", "")).isEmpty()) {
                        total += Integer.parseInt(valueStr);
                    }
                }
                index = valueEndIndex;
            }
            return total;
        }
        catch (Exception e) {
            return 0;
        }
    }

    private int getTotalBlocksPlacedOffline(OfflinePlayer player) {
        int total = 0;
        try {
            for (Material material : Material.values()) {
                if (!material.isBlock()) continue;
                try {
                    total += player.getStatistic(Statistic.USE_ITEM, material);
                }
                catch (IllegalArgumentException e) { CoreLog.debug("Placeholders", e); }
                catch (Exception e) { CoreLog.warn("Placeholders", e); }
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        return total;
    }

    private int getTotalBlocksBrokenOffline(OfflinePlayer player) {
        int total = 0;
        try {
            for (Material material : Material.values()) {
                if (!material.isBlock()) continue;
                try {
                    total += player.getStatistic(Statistic.MINE_BLOCK, material);
                }
                catch (IllegalArgumentException e) { CoreLog.debug("Placeholders", e); }
                catch (Exception e) { CoreLog.warn("Placeholders", e); }
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        return total;
    }

    private int loadStatisticFromFile(UUID playerUUID, String statisticKey) {
        try {
            String searchKey;
            String content;
            int keyIndex;
            if (this.statsFolderPath == null) {
                return 0;
            }
            Path statsFile = this.statsFolderPath.resolve(playerUUID.toString() + ".json");
            if (Files.exists(statsFile, new LinkOption[0]) && (keyIndex = (content = new String(Files.readAllBytes(statsFile))).indexOf(searchKey = "\"" + statisticKey + "\":")) != -1) {
                int valueStartIndex = keyIndex + searchKey.length();
                int valueEndIndex = content.indexOf(",", valueStartIndex);
                if (valueEndIndex == -1) {
                    valueEndIndex = content.indexOf("}", valueStartIndex);
                }
                if (valueEndIndex > valueStartIndex) {
                    String valueStr = content.substring(valueStartIndex, valueEndIndex).trim();
                    if (!(valueStr = valueStr.replaceAll("[^0-9]", "")).isEmpty()) {
                        return Integer.parseInt(valueStr);
                    }
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("Placeholders", exception); }
        return 0;
    }

    private List<PlayerData> getServerPlayerData(String category) {
        String cacheKey = "server_data_" + category;
        CachedData cached = this.cache.get(cacheKey);
        if (cached != null && System.currentTimeMillis() - cached.timestamp < 10000L) {
            return cached.playerDataList;
        }
        List<PlayerData> playerDataList = new ArrayList<PlayerData>();
        HashSet<UUID> addedPlayers = new HashSet<UUID>();
        try {
            OfflinePlayer[] allPlayers;
            for (OfflinePlayer offlinePlayer : allPlayers = Bukkit.getOfflinePlayers()) {
                UUID playerUUID;
                String playerName = offlinePlayer.getName();
                if (playerName == null || playerName.isEmpty() || addedPlayers.contains(playerUUID = offlinePlayer.getUniqueId())) continue;
                double balance = this.getPlayerBalance(offlinePlayer);
                long playtime = this.getPlaytimeMinutes(offlinePlayer);
                int mobsKilled = this.getMobsKilled(offlinePlayer);
                int deaths = this.getDeaths(offlinePlayer);
                int kills = this.getKills(offlinePlayer);
                int blocksPlaced = this.getBlocksPlaced(offlinePlayer);
                int blocksBroken = this.getBlocksBroken(offlinePlayer);
                boolean hasData = false;
                switch (category) {
                    case "balance": {
                        hasData = balance > 0.0;
                        break;
                    }
                    case "playtime": {
                        hasData = playtime > 0L;
                        break;
                    }
                    case "mobs_killed": {
                        hasData = mobsKilled > 0;
                        break;
                    }
                    case "deaths": {
                        hasData = deaths > 0;
                        break;
                    }
                    case "kills": {
                        hasData = kills > 0;
                        break;
                    }
                    case "blocks_placed": {
                        hasData = blocksPlaced > 0;
                        break;
                    }
                    case "blocks_broken": {
                        boolean bl = hasData = blocksBroken > 0;
                    }
                }
                if (!hasData) continue;
                playerDataList.add(new PlayerData(playerName, balance, playtime, mobsKilled, deaths, kills, blocksPlaced, blocksBroken, playerUUID));
                addedPlayers.add(playerUUID);
            }
        }
        catch (Exception e) {
            CoreLog.error("Placeholders", e);
        }
        this.sortPlayerData(playerDataList, category);
        if (playerDataList.size() > 100) {
            playerDataList = playerDataList.subList(0, 100);
        }
        this.cache.put(cacheKey, new CachedData(playerDataList, System.currentTimeMillis()));
        return playerDataList;
    }

    private int getPlayerPosition(String category, UUID playerUUID) {
        if (playerUUID == null) {
            return -1;
        }
        List<PlayerData> allPlayerData = this.getAllPlayerDataForPosition(category);
        for (int i = 0; i < allPlayerData.size(); ++i) {
            if (!allPlayerData.get((int)i).uuid.equals(playerUUID)) continue;
            return i + 1;
        }
        return -1;
    }

    private List<PlayerData> getAllPlayerDataForPosition(String category) {
        ArrayList<PlayerData> playerDataList = new ArrayList<PlayerData>();
        HashSet<UUID> addedPlayers = new HashSet<UUID>();
        try {
            OfflinePlayer[] allPlayers;
            for (OfflinePlayer offlinePlayer : allPlayers = Bukkit.getOfflinePlayers()) {
                UUID playerUUID;
                String playerName = offlinePlayer.getName();
                if (playerName == null || playerName.isEmpty() || addedPlayers.contains(playerUUID = offlinePlayer.getUniqueId())) continue;
                double balance = this.getPlayerBalance(offlinePlayer);
                long playtime = this.getPlaytimeMinutes(offlinePlayer);
                int mobsKilled = this.getMobsKilled(offlinePlayer);
                int deaths = this.getDeaths(offlinePlayer);
                int kills = this.getKills(offlinePlayer);
                int blocksPlaced = this.getBlocksPlaced(offlinePlayer);
                int blocksBroken = this.getBlocksBroken(offlinePlayer);
                boolean hasData = false;
                switch (category) {
                    case "balance": {
                        hasData = balance > 0.0;
                        break;
                    }
                    case "playtime": {
                        hasData = playtime > 0L;
                        break;
                    }
                    case "mobs_killed": {
                        hasData = mobsKilled > 0;
                        break;
                    }
                    case "deaths": {
                        hasData = deaths > 0;
                        break;
                    }
                    case "kills": {
                        hasData = kills > 0;
                        break;
                    }
                    case "blocks_placed": {
                        hasData = blocksPlaced > 0;
                        break;
                    }
                    case "blocks_broken": {
                        boolean bl = hasData = blocksBroken > 0;
                    }
                }
                if (!hasData) continue;
                playerDataList.add(new PlayerData(playerName, balance, playtime, mobsKilled, deaths, kills, blocksPlaced, blocksBroken, playerUUID));
                addedPlayers.add(playerUUID);
            }
        }
        catch (Exception exception) { CoreLog.warn("Placeholders", exception); }
        this.sortPlayerData(playerDataList, category);
        return playerDataList;
    }

    private double getPlayerBalance(OfflinePlayer player) {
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

    private long getPlaytimeMinutes(OfflinePlayer player) {
        try {
            Player onlinePlayer;
            if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null) {
                return onlinePlayer.getStatistic(Statistic.PLAY_ONE_MINUTE) / 1200;
            }
            if (this.isFolia) {
                return this.loadStatisticFromFile(player.getUniqueId(), "minecraft:play_one_minute") / 1200;
            }
            return player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 1200;
        }
        catch (Exception e) {
            return 0L;
        }
    }

    private int getMobsKilled(OfflinePlayer player) {
        try {
            Player onlinePlayer;
            if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null) {
                return onlinePlayer.getStatistic(Statistic.MOB_KILLS);
            }
            if (this.isFolia) {
                return this.loadStatisticFromFile(player.getUniqueId(), "minecraft:mob_kills");
            }
            return player.getStatistic(Statistic.MOB_KILLS);
        }
        catch (Exception e) {
            return 0;
        }
    }

    private int getDeaths(OfflinePlayer player) {
        try {
            Player onlinePlayer;
            if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null) {
                return onlinePlayer.getStatistic(Statistic.DEATHS);
            }
            if (this.isFolia) {
                return this.loadStatisticFromFile(player.getUniqueId(), "minecraft:deaths");
            }
            return player.getStatistic(Statistic.DEATHS);
        }
        catch (Exception e) {
            return 0;
        }
    }

    private int getKills(OfflinePlayer player) {
        try {
            Player onlinePlayer;
            if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null) {
                return onlinePlayer.getStatistic(Statistic.PLAYER_KILLS);
            }
            if (this.isFolia) {
                return this.loadStatisticFromFile(player.getUniqueId(), "minecraft:player_kills");
            }
            return player.getStatistic(Statistic.PLAYER_KILLS);
        }
        catch (Exception e) {
            return 0;
        }
    }

    private void sortPlayerData(List<PlayerData> playerDataList, String category) {
        switch (category) {
            case "balance": {
                playerDataList.sort((a, b) -> Double.compare(b.balance, a.balance));
                break;
            }
            case "playtime": {
                playerDataList.sort((a, b) -> Long.compare(b.playtimeMinutes, a.playtimeMinutes));
                break;
            }
            case "mobs_killed": {
                playerDataList.sort((a, b) -> Integer.compare(b.mobsKilled, a.mobsKilled));
                break;
            }
            case "deaths": {
                playerDataList.sort((a, b) -> Integer.compare(b.deaths, a.deaths));
                break;
            }
            case "kills": {
                playerDataList.sort((a, b) -> Integer.compare(b.kills, a.kills));
                break;
            }
            case "blocks_placed": {
                playerDataList.sort((a, b) -> Integer.compare(b.blocksPlaced, a.blocksPlaced));
                break;
            }
            case "blocks_broken": {
                playerDataList.sort((a, b) -> Integer.compare(b.blocksBroken, a.blocksBroken));
            }
        }
    }

    private PlayerData getPlayerDataForRank(String category, int rank) {
        List<PlayerData> playerDataList = this.getServerPlayerData(category);
        if (playerDataList.isEmpty()) {
            return null;
        }
        if (rank < 1) {
            rank = 1;
        }
        if (rank > playerDataList.size()) {
            return null;
        }
        return playerDataList.get(rank - 1);
    }

    public void clearCache() {
        this.cache.clear();
        this.blockStatsCache.clear();
    }

    public boolean hasEconomy() {
        return this.economy != null;
    }

    public class HoloramsExpansion
    extends PlaceholderExpansion {
        private final Placeholders plugin;

        public HoloramsExpansion(Placeholders plugin) {
            this.plugin = plugin;
        }

        public String getIdentifier() {
            return "holorams";
        }

        public String getAuthor() {
            return "EliVB";
        }

        public String getVersion() {
            return this.plugin.getDescription().getVersion();
        }

        public boolean persist() {
            return true;
        }

        public String onPlaceholderRequest(Player player, String identifier) {
            if (player == null && (identifier.equals("player_name") || identifier.endsWith("_me_formatted") || identifier.endsWith("_me") || identifier.endsWith("_position") && !identifier.contains("_position_"))) {
                return this.plugin.getRandomNA();
            }
            if (identifier.equals("player_name")) {
                if (player != null) {
                    return player.getName();
                }
                return this.plugin.getRandomNA();
            }
            try {
                String numberStr;
                int number;
                if (identifier.equals("blocks_placed_me")) {
                    if (player != null) {
                        int blocksPlaced = this.plugin.getBlocksPlaced((OfflinePlayer)player);
                        return String.valueOf(blocksPlaced);
                    }
                    return "0";
                }
                if (identifier.equals("blocks_placed_me_formatted")) {
                    if (player != null) {
                        int blocksPlaced = this.plugin.getBlocksPlaced((OfflinePlayer)player);
                        return this.plugin.formatAmount(blocksPlaced);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("blocks_placed_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("blocks_placed", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_placed_name_") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_placed_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_placed", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_placed_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_placed_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_placed", number);
                    return data != null ? this.plugin.formatAmount(data.blocksPlaced) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_placed_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_placed_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_placed", number);
                    return data != null ? String.valueOf(data.blocksPlaced) : "0";
                }
                if (identifier.equals("blocks_broken_me")) {
                    if (player != null) {
                        int blocksBroken = this.plugin.getBlocksBroken((OfflinePlayer)player);
                        return String.valueOf(blocksBroken);
                    }
                    return "0";
                }
                if (identifier.equals("blocks_broken_me_formatted")) {
                    if (player != null) {
                        int blocksBroken = this.plugin.getBlocksBroken((OfflinePlayer)player);
                        return this.plugin.formatAmount(blocksBroken);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("blocks_broken_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("blocks_broken", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_broken_name_") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_broken_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_broken", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_broken_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_broken_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_broken", number);
                    return data != null ? this.plugin.formatAmount(data.blocksBroken) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("blocks_broken_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("blocks_broken_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("blocks_broken", number);
                    return data != null ? String.valueOf(data.blocksBroken) : "0";
                }
                if (identifier.equals("balance_me")) {
                    if (player != null) {
                        if (!this.plugin.hasEconomy()) {
                            return "0";
                        }
                        double balance = this.plugin.getPlayerBalance((OfflinePlayer)player);
                        return NumberFormatting.format(this.plugin.wholeNumberFormat, balance);
                    }
                    return "0";
                }
                if (identifier.equals("balance_me_formatted")) {
                    if (player != null) {
                        if (!this.plugin.hasEconomy()) {
                            return "N/A";
                        }
                        double balance = this.plugin.getPlayerBalance((OfflinePlayer)player);
                        return this.plugin.formatAmount(balance);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("balance_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("balance", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("balance_name_") && (number = Integer.parseInt(numberStr = identifier.substring("balance_name_".length()))) >= 1 && number <= 100) {
                    if (!this.plugin.hasEconomy()) {
                        return "No Economy";
                    }
                    PlayerData data = this.getPlayerDataForRank("balance", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("balance_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("balance_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    if (!this.plugin.hasEconomy()) {
                        return "N/A";
                    }
                    PlayerData data = this.getPlayerDataForRank("balance", number);
                    return data != null ? this.plugin.formatAmount(data.balance) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("balance_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("balance_amount_".length()))) >= 1 && number <= 100) {
                    if (!this.plugin.hasEconomy()) {
                        return "0";
                    }
                    PlayerData data = this.getPlayerDataForRank("balance", number);
                    return data != null ? NumberFormatting.format(this.plugin.wholeNumberFormat, data.balance) : "0";
                }
                if (identifier.equals("playtime_me")) {
                    if (player != null) {
                        long playtime = this.plugin.getPlaytimeMinutes((OfflinePlayer)player);
                        return String.valueOf(playtime);
                    }
                    return "0";
                }
                if (identifier.equals("playtime_me_formatted")) {
                    if (player != null) {
                        long playtime = this.plugin.getPlaytimeMinutes((OfflinePlayer)player);
                        return this.plugin.formatPlaytime(playtime);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("playtime_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("playtime", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("playtime_name_") && (number = Integer.parseInt(numberStr = identifier.substring("playtime_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("playtime", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("playtime_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("playtime_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("playtime", number);
                    return data != null ? this.plugin.formatPlaytime(data.playtimeMinutes) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("playtime_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("playtime_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("playtime", number);
                    return data != null ? String.valueOf(data.playtimeMinutes) : "0";
                }
                if (identifier.equals("mobs_killed_me")) {
                    if (player != null) {
                        int mobsKilled = this.plugin.getMobsKilled((OfflinePlayer)player);
                        return String.valueOf(mobsKilled);
                    }
                    return "0";
                }
                if (identifier.equals("mobs_killed_me_formatted")) {
                    if (player != null) {
                        int mobsKilled = this.plugin.getMobsKilled((OfflinePlayer)player);
                        return this.plugin.formatAmount(mobsKilled);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("mobs_killed_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("mobs_killed", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("mobs_killed_name_") && (number = Integer.parseInt(numberStr = identifier.substring("mobs_killed_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("mobs_killed", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("mobs_killed_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("mobs_killed_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("mobs_killed", number);
                    return data != null ? this.plugin.formatAmount(data.mobsKilled) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("mobs_killed_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("mobs_killed_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("mobs_killed", number);
                    return data != null ? String.valueOf(data.mobsKilled) : "0";
                }
                if (identifier.equals("deaths_me")) {
                    if (player != null) {
                        int deaths = this.plugin.getDeaths((OfflinePlayer)player);
                        return String.valueOf(deaths);
                    }
                    return "0";
                }
                if (identifier.equals("deaths_me_formatted")) {
                    if (player != null) {
                        int deaths = this.plugin.getDeaths((OfflinePlayer)player);
                        return this.plugin.formatAmount(deaths);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("deaths_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("deaths", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("deaths_name_") && (number = Integer.parseInt(numberStr = identifier.substring("deaths_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("deaths", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("deaths_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("deaths_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("deaths", number);
                    return data != null ? this.plugin.formatAmount(data.deaths) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("deaths_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("deaths_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("deaths", number);
                    return data != null ? String.valueOf(data.deaths) : "0";
                }
                if (identifier.equals("kills_me")) {
                    if (player != null) {
                        int kills = this.plugin.getKills((OfflinePlayer)player);
                        return String.valueOf(kills);
                    }
                    return "0";
                }
                if (identifier.equals("kills_me_formatted")) {
                    if (player != null) {
                        int kills = this.plugin.getKills((OfflinePlayer)player);
                        return this.plugin.formatAmount(kills);
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.equals("kills_position")) {
                    if (player != null) {
                        int position = this.getPlayerPosition("kills", player.getUniqueId());
                        if (position > 0) {
                            return String.valueOf(position);
                        }
                        return "N/A";
                    }
                    return this.plugin.getRandomNA();
                }
                if (identifier.startsWith("kills_name_") && (number = Integer.parseInt(numberStr = identifier.substring("kills_name_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("kills", number);
                    return data != null ? data.playerName : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("kills_amount_") && identifier.endsWith("_formatted") && (number = Integer.parseInt(numberStr = identifier.substring("kills_amount_".length(), identifier.length() - "_formatted".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("kills", number);
                    return data != null ? this.plugin.formatAmount(data.kills) : this.plugin.getRandomNA();
                }
                if (identifier.startsWith("kills_amount_") && (number = Integer.parseInt(numberStr = identifier.substring("kills_amount_".length()))) >= 1 && number <= 100) {
                    PlayerData data = this.getPlayerDataForRank("kills", number);
                    return data != null ? String.valueOf(data.kills) : "0";
                }
            }
            catch (NumberFormatException e) {
                return this.plugin.getRandomNA();
            }
            catch (Exception e) {
                return this.plugin.getRandomNA();
            }
            return null;
        }

        private int getPlayerPosition(String category, UUID playerUUID) {
            return Placeholders.this.getPlayerPosition(category, playerUUID);
        }

        private PlayerData getPlayerDataForRank(String category, int rank) {
            return Placeholders.this.getPlayerDataForRank(category, rank);
        }
    }

    private static class BlockStats {
        int placed = 0;
        int broken = 0;
        long timestamp = 0L;

        private BlockStats() {
        }
    }

    private static class CachedData {
        public final List<PlayerData> playerDataList;
        public final long timestamp;

        public CachedData(List<PlayerData> playerDataList, long timestamp) {
            this.playerDataList = playerDataList;
            this.timestamp = timestamp;
        }
    }

    public static class PlayerData {
        public final String playerName;
        public final double balance;
        public final long playtimeMinutes;
        public final int mobsKilled;
        public final int deaths;
        public final int kills;
        public final int blocksPlaced;
        public final int blocksBroken;
        public final UUID uuid;

        public PlayerData(String playerName, double balance, long playtimeMinutes, int mobsKilled, int deaths, int kills, int blocksPlaced, int blocksBroken, UUID uuid) {
            this.playerName = playerName;
            this.balance = balance;
            this.playtimeMinutes = playtimeMinutes;
            this.mobsKilled = mobsKilled;
            this.deaths = deaths;
            this.kills = kills;
            this.blocksPlaced = blocksPlaced;
            this.blocksBroken = blocksBroken;
            this.uuid = uuid;
        }
    }
}

