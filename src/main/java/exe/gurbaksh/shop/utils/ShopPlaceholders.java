package exe.gurbaksh.shop.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shop.Shop;
import exe.gurbaksh.shop.utils.EconomyManager;
import exe.gurbaksh.shop.utils.PlayerDataManager;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ShopPlaceholders
extends PlaceholderExpansion {
    private final Shop plugin;
    private final EconomyManager economyManager;
    private final Pattern NUMBER_PATTERN = Pattern.compile("\\d+");

    public ShopPlaceholders(Shop plugin) {
        this.plugin = plugin;
        this.economyManager = plugin.getEconomyManager();
    }

    @NotNull
    public String getIdentifier() {
        return "shop";
    }

    @NotNull
    public String getAuthor() {
        return this.plugin.getDescription().getAuthors().toString();
    }

    @NotNull
    public String getVersion() {
        return this.plugin.getDescription().getVersion();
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
            return "";
        }
        PlayerDataManager playerDataManager = this.plugin.getPlayerDataManager();
        if (playerDataManager == null) {
            return "0";
        }
        if (params.equalsIgnoreCase("total_items")) {
            int totalItems = playerDataManager.getTotalItemsBought(player.getUniqueId());
            return String.valueOf(totalItems);
        }
        if (params.equalsIgnoreCase("total_items_formatted")) {
            int totalItems = playerDataManager.getTotalItemsBought(player.getUniqueId());
            return this.formatNumber(totalItems);
        }
        if (params.equalsIgnoreCase("total_buyed")) {
            double totalBuyed = playerDataManager.getTotalSpent(player.getUniqueId());
            return String.valueOf((long)totalBuyed);
        }
        if (params.equalsIgnoreCase("formatted_total")) {
            double totalBuyed = playerDataManager.getTotalSpent(player.getUniqueId());
            if (this.economyManager != null) {
                return this.economyManager.formatMoney(totalBuyed);
            }
            return String.valueOf((long)totalBuyed);
        }
        if (params.toLowerCase().startsWith("buyed_money_") && !params.toLowerCase().contains("name")) {
            String numberStr = this.extractNumber(params);
            if (numberStr != null) {
                return this.getMoneyRankValue(numberStr);
            }
            return "Invalid rank";
        }
        if (params.toLowerCase().startsWith("buyed_items_") && !params.toLowerCase().contains("name")) {
            String numberStr = this.extractNumber(params);
            if (numberStr != null) {
                return this.getItemsRankValue(numberStr);
            }
            return "Invalid rank";
        }
        if (params.toLowerCase().startsWith("buyed_money_name_")) {
            String numberStr = this.extractNumber(params);
            if (numberStr != null) {
                return this.getMoneyRankName(numberStr);
            }
            return "Invalid rank";
        }
        if (params.toLowerCase().startsWith("buyed_items_name_")) {
            String numberStr = this.extractNumber(params);
            if (numberStr != null) {
                return this.getItemsRankName(numberStr);
            }
            return "Invalid rank";
        }
        if (params.equalsIgnoreCase("potion_me_money")) {
            return this.getMoneyRankForPlayer(player);
        }
        if (params.equalsIgnoreCase("potion_me_items")) {
            return this.getItemsRankForPlayer(player);
        }
        return null;
    }

    private String extractNumber(String input) {
        Matcher matcher = this.NUMBER_PATTERN.matcher(input);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    private String getMoneyRankValue(String rankStr) {
        try {
            int requestedRank = Integer.parseInt(rankStr);
            if (requestedRank < 1 || requestedRank > 100) {
                return "Invalid rank";
            }
            List<PlayerRankData> allPlayersData = this.getAllPlayersMoneyData();
            if (requestedRank > allPlayersData.size()) {
                return "---";
            }
            PlayerRankData playerData = allPlayersData.get(requestedRank - 1);
            if (this.economyManager != null) {
                return this.economyManager.formatMoney(playerData.total);
            }
            return String.valueOf((long)playerData.total);
        }
        catch (NumberFormatException e) {
            return "Invalid rank";
        }
    }

    private String getItemsRankValue(String rankStr) {
        try {
            int requestedRank = Integer.parseInt(rankStr);
            if (requestedRank < 1 || requestedRank > 100) {
                return "Invalid rank";
            }
            List<PlayerRankData> allPlayersData = this.getAllPlayersItemsData();
            if (requestedRank > allPlayersData.size()) {
                return "---";
            }
            PlayerRankData playerData = allPlayersData.get(requestedRank - 1);
            return this.formatNumber((long)playerData.total);
        }
        catch (NumberFormatException e) {
            return "Invalid rank";
        }
    }

    private String getMoneyRankName(String rankStr) {
        try {
            int requestedRank = Integer.parseInt(rankStr);
            if (requestedRank < 1 || requestedRank > 100) {
                return "Invalid rank";
            }
            List<PlayerRankData> allPlayersData = this.getAllPlayersMoneyData();
            if (requestedRank > allPlayersData.size()) {
                return "---";
            }
            PlayerRankData playerData = allPlayersData.get(requestedRank - 1);
            return playerData.playerName;
        }
        catch (NumberFormatException e) {
            return "Invalid rank";
        }
    }

    private String getItemsRankName(String rankStr) {
        try {
            int requestedRank = Integer.parseInt(rankStr);
            if (requestedRank < 1 || requestedRank > 100) {
                return "Invalid rank";
            }
            List<PlayerRankData> allPlayersData = this.getAllPlayersItemsData();
            if (requestedRank > allPlayersData.size()) {
                return "---";
            }
            PlayerRankData playerData = allPlayersData.get(requestedRank - 1);
            return playerData.playerName;
        }
        catch (NumberFormatException e) {
            return "Invalid rank";
        }
    }

    private String getMoneyRankForPlayer(OfflinePlayer player) {
        if (player == null || player.getName() == null) {
            return "0";
        }
        List<PlayerRankData> allPlayersData = this.getAllPlayersMoneyData();
        for (int i = 0; i < allPlayersData.size(); ++i) {
            PlayerRankData playerData = allPlayersData.get(i);
            if (!player.getName().equalsIgnoreCase(playerData.playerName)) continue;
            return String.valueOf(i + 1);
        }
        return "0";
    }

    private String getItemsRankForPlayer(OfflinePlayer player) {
        if (player == null || player.getName() == null) {
            return "0";
        }
        List<PlayerRankData> allPlayersData = this.getAllPlayersItemsData();
        for (int i = 0; i < allPlayersData.size(); ++i) {
            PlayerRankData playerData = allPlayersData.get(i);
            if (!player.getName().equalsIgnoreCase(playerData.playerName)) continue;
            return String.valueOf(i + 1);
        }
        return "0";
    }

    private List<PlayerRankData> getAllPlayersMoneyData() {
        ArrayList<PlayerRankData> allData = new ArrayList<PlayerRankData>();
        File playerDataFolder = new File(this.plugin.getDataFolder(), "players");
        if (!playerDataFolder.exists() || !playerDataFolder.isDirectory()) {
            return allData;
        }
        File[] playerFiles = playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (playerFiles == null) {
            return allData;
        }
        for (File file : playerFiles) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                String playerName = config.getString("name", file.getName().replace(".yml", ""));
                double totalBuyed = config.getDouble("totalbuy", 0.0);
                if (!(totalBuyed > 0.0)) continue;
                allData.add(new PlayerRankData(playerName, totalBuyed));
            }
            catch (Exception exception) { CoreLog.warn("ShopPlaceholders", exception); }
        }
        allData.sort((a, b) -> Double.compare(b.total, a.total));
        return allData;
    }

    private List<PlayerRankData> getAllPlayersItemsData() {
        ArrayList<PlayerRankData> allData = new ArrayList<PlayerRankData>();
        File playerDataFolder = new File(this.plugin.getDataFolder(), "players");
        if (!playerDataFolder.exists() || !playerDataFolder.isDirectory()) {
            return allData;
        }
        File[] playerFiles = playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (playerFiles == null) {
            return allData;
        }
        for (File file : playerFiles) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                String playerName = config.getString("name", file.getName().replace(".yml", ""));
                int totalItems = config.getInt("totalItems", 0);
                if (totalItems <= 0) continue;
                allData.add(new PlayerRankData(playerName, totalItems));
            }
            catch (Exception exception) { CoreLog.warn("ShopPlaceholders", exception); }
        }
        allData.sort((a, b) -> Double.compare(b.total, a.total));
        return allData;
    }

    private String formatNumber(long number) {
        if (number >= 1000000L) {
            return NumberFormatting.stringFormat("%.1fM", new Object[]{(double)number / 1000000.0});
        }
        if (number >= 1000L) {
            return NumberFormatting.stringFormat("%.1fk", new Object[]{(double)number / 1000.0});
        }
        return String.valueOf(number);
    }

    public boolean register() {
        try {
            if (CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "PlaceholderAPI") != null) {
                return super.register();
            }
        }
        catch (Throwable throwable) { CoreLog.warn("ShopPlaceholders", throwable); }
        return false;
    }

    private static class PlayerRankData {
        String playerName;
        double total;

        PlayerRankData(String playerName, double total) {
            this.playerName = playerName;
            this.total = total;
        }
    }
}

