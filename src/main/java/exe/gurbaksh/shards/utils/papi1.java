package exe.gurbaksh.shards.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shards.manager.DatabaseManager;
import exe.gurbaksh.shards.manager.ShardManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class papi1
extends PlaceholderExpansion {
    private final ShardsPlugin plugin;

    public papi1(ShardsPlugin plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "shards";
    }

    @NotNull
    public String getAuthor() {
        return "EliVB";
    }

    @NotNull
    public String getVersion() {
        return "1.0";
    }

    public boolean persist() {
        return true;
    }

    public boolean canRegister() {
        return true;
    }

    @Nullable
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "0";
        }
        try {
            DatabaseManager dbManager = this.plugin.getDatabaseManager();
            ShardManager shardManager = this.plugin.getShardManager();
            if (params.equalsIgnoreCase("")) {
                int gems = dbManager.getShards(player.getUniqueId());
                return String.valueOf(gems).concat(" Shards");
            }
            if (params.equalsIgnoreCase("short")) {
                int gems = dbManager.getShards(player.getUniqueId());
                return this.formatShort(gems);
            }
            if (params.equalsIgnoreCase("level")) {
                int level = dbManager.getShardLevel(player.getUniqueId());
                return String.valueOf(level);
            }
            if (params.equalsIgnoreCase("added")) {
                int level = dbManager.getShardLevel(player.getUniqueId());
                return String.valueOf(Math.max(1, level));
            }
            if (params.equalsIgnoreCase("next") || params.equalsIgnoreCase("next_shard")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    long remaining = shardManager.getRemainingCooldown(onlinePlayer);
                    return this.formatTime(remaining);
                }
                return "0s";
            }
            if (params.equalsIgnoreCase("next_raw")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    return String.valueOf(shardManager.getRemainingCooldown(onlinePlayer));
                }
                return "0";
            }
            if (params.equalsIgnoreCase("cooldown")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    long remaining = shardManager.getRemainingCooldown(onlinePlayer);
                    if (remaining <= 0L) {
                        return "Ready!";
                    }
                    return this.formatTime(remaining);
                }
                return "Ready!";
            }
            if (params.equalsIgnoreCase("per_minute") || params.equalsIgnoreCase("shards_per_minute")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    return String.valueOf(shardManager.getShardsPerMinute(onlinePlayer));
                }
                return "0";
            }
            if (params.equalsIgnoreCase("upgrade_cost")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    return shardManager.getUpgradeCostFormatted(onlinePlayer);
                }
                return "0";
            }
            if (params.equalsIgnoreCase("upgrade_cost_raw")) {
                Player onlinePlayer;
                if (player.isOnline() && (onlinePlayer = player.getPlayer()) != null && shardManager != null) {
                    return String.valueOf(shardManager.getUpgradeCost(onlinePlayer));
                }
                return "0";
            }
            if (params.equalsIgnoreCase("max_level")) {
                if (shardManager != null) {
                    return String.valueOf(shardManager.getMaxLevel());
                }
                return "100";
            }
            if (params.equalsIgnoreCase("position_me_shards")) {
                return String.valueOf(this.getPlayerGemsRank(player.getUniqueId(), dbManager));
            }
            if (params.equalsIgnoreCase("position_me_level")) {
                return String.valueOf(this.getPlayerLevelRank(player.getUniqueId(), dbManager));
            }
            if (params.toLowerCase().startsWith("top_") && !params.toLowerCase().startsWith("top_name_") && !params.toLowerCase().startsWith("top_value_")) {
                try {
                    String numberStr = params.substring(4);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        return this.getShardsTopEntry(position, player, dbManager);
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
            if (params.toLowerCase().startsWith("level_") && !params.toLowerCase().startsWith("level_name_") && !params.toLowerCase().startsWith("level_value_")) {
                try {
                    String numberStr = params.substring(6);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        return this.getLevelTopEntry(position, player, dbManager);
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
            if (params.toLowerCase().startsWith("top_name_")) {
                try {
                    String numberStr = params.substring(9);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        String result = this.getShardsTopName(position);
                        return result;
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
            if (params.toLowerCase().startsWith("top_value_")) {
                try {
                    String numberStr = params.substring(10);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        String result = this.getShardsTopValue(position);
                        return result;
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
            if (params.toLowerCase().startsWith("level_name_")) {
                try {
                    String numberStr = params.substring(11);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        String result = this.getLevelTopName(position);
                        return result;
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
            if (params.toLowerCase().startsWith("level_value_")) {
                try {
                    String numberStr = params.substring(12);
                    int position = Integer.parseInt(numberStr);
                    if (position >= 1 && position <= 100) {
                        String result = this.getLevelTopValue(position);
                        return result;
                    }
                    return "-";
                }
                catch (NumberFormatException e) {
                    return "Invalid";
                }
            }
        }
        catch (Exception e) {
            CoreLog.error("papi1", e);
            return "0";
        }
        return null;
    }

    @Nullable
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        return this.onRequest((OfflinePlayer)player, params);
    }

    private String formatShort(int gems) {
        if (gems < 1000) {
            return String.valueOf(gems);
        }
        if (gems < 1000000) {
            double k = (double)gems / 1000.0;
            if (k == (double)((int)k)) {
                return NumberFormatting.stringFormat("%dk", new Object[]{(int)k});
            }
            return NumberFormatting.stringFormat("%.1fk", new Object[]{k});
        }
        double m = (double)gems / 1000000.0;
        if (m == (double)((int)m)) {
            return NumberFormatting.stringFormat("%dM", new Object[]{(int)m});
        }
        return NumberFormatting.stringFormat("%.1fM", new Object[]{m});
    }

    private String formatTime(long seconds) {
        if (seconds <= 0L) {
            return "0s";
        }
        long minutes = seconds / 60L;
        long hours = minutes / 60L;
        long days = hours / 24L;
        if (days > 0L) {
            return days + "d " + hours % 24L + "h";
        }
        if (hours > 0L) {
            return hours + "h " + minutes % 60L + "m " + seconds % 60L + "s";
        }
        if (minutes > 0L) {
            return minutes + "m " + seconds % 60L + "s";
        }
        return seconds + "s";
    }

    private int getPlayerGemsRank(UUID playerUUID, DatabaseManager dbManager) {
        OfflinePlayer player = this.plugin.getServer().getOfflinePlayer(playerUUID);
        if (player == null || !player.hasPlayedBefore()) {
            return 0;
        }
        List<Map.Entry<String, Integer>> allPlayers = dbManager.getTopPlayers(Integer.MAX_VALUE);
        String playerName = player.getName();
        if (playerName == null || allPlayers.isEmpty()) {
            return 0;
        }
        for (int i = 0; i < allPlayers.size(); ++i) {
            String currentName = allPlayers.get(i).getKey();
            if (currentName == null || !currentName.equalsIgnoreCase(playerName)) continue;
            return i + 1;
        }
        return allPlayers.size() + 1;
    }

    private int getPlayerLevelRank(UUID playerUUID, DatabaseManager dbManager) {
        OfflinePlayer player = this.plugin.getServer().getOfflinePlayer(playerUUID);
        if (player == null || !player.hasPlayedBefore()) {
            return 0;
        }
        List<Map.Entry<String, Integer>> allPlayers = dbManager.getTopPlayersByLevel(Integer.MAX_VALUE);
        String playerName = player.getName();
        if (playerName == null || allPlayers.isEmpty()) {
            return 0;
        }
        for (int i = 0; i < allPlayers.size(); ++i) {
            String currentName = allPlayers.get(i).getKey();
            if (currentName == null || !currentName.equalsIgnoreCase(playerName)) continue;
            return i + 1;
        }
        return allPlayers.size() + 1;
    }

    private String getShardsTopEntry(int position, OfflinePlayer requestingPlayer, DatabaseManager dbManager) {
        List<Map.Entry<String, Integer>> topPlayers = dbManager.getTopPlayers(100);
        if (position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        String playerName = entry.getKey();
        int gems = entry.getValue();
        String formattedGems = this.formatShort(gems);
        if (requestingPlayer != null && requestingPlayer.getName() != null && requestingPlayer.getName().equalsIgnoreCase(playerName)) {
            return playerName + " " + formattedGems;
        }
        return playerName + " " + formattedGems;
    }

    private String getLevelTopEntry(int position, OfflinePlayer requestingPlayer, DatabaseManager dbManager) {
        List<Map.Entry<String, Integer>> topPlayers = dbManager.getTopPlayersByLevel(100);
        if (position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        String playerName = entry.getKey();
        int level = entry.getValue();
        if (requestingPlayer != null && requestingPlayer.getName() != null && requestingPlayer.getName().equalsIgnoreCase(playerName)) {
            return playerName + " " + level;
        }
        return playerName + " " + level;
    }

    private String getShardsTopName(int position) {
        List<Map.Entry<String, Integer>> topPlayers = this.plugin.getDatabaseManager().getTopPlayers(100);
        if (topPlayers == null || position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        String result = entry.getKey();
        return result;
    }

    private String getShardsTopValue(int position) {
        List<Map.Entry<String, Integer>> topPlayers = this.plugin.getDatabaseManager().getTopPlayers(100);
        if (topPlayers == null || position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        int gems = entry.getValue();
        String result = this.formatShort(gems);
        return result;
    }

    private String getLevelTopName(int position) {
        List<Map.Entry<String, Integer>> topPlayers = this.plugin.getDatabaseManager().getTopPlayersByLevel(100);
        if (topPlayers == null || position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        String result = entry.getKey();
        return result;
    }

    private String getLevelTopValue(int position) {
        List<Map.Entry<String, Integer>> topPlayers = this.plugin.getDatabaseManager().getTopPlayersByLevel(100);
        if (topPlayers == null || position > topPlayers.size()) {
            return "-";
        }
        Map.Entry<String, Integer> entry = topPlayers.get(position - 1);
        int value = entry.getValue();
        String result = String.valueOf(value);
        return result;
    }
}

