package exe.gurbaksh.sell.placeholders;

import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.sell.Sell;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class DonutPlaceholderExpansion
extends PlaceholderExpansion {
    private final Sell plugin;

    public DonutPlaceholderExpansion(Sell plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "sell";
    }

    @NotNull
    public String getAuthor() {
        return "\u1d07\u029f\u026a\u1d20\u0299";
    }

    @NotNull
    public String getVersion() {
        return this.plugin.getDescription().getVersion();
    }

    public boolean persist() {
        return true;
    }

    public String onPlaceholderRequest(Player player, @NotNull String identifier) {
        if (this.plugin.getPlayerDataManager() == null) {
            return "0";
        }
        String identifierLower = identifier.toLowerCase();
        if (identifierLower.equals("potions_money_me") || identifierLower.equals("potion_money_me")) {
            return this.getPlayerMoneyRank(player);
        }
        if (identifierLower.equals("potions_items_me") || identifierLower.equals("potion_items_me")) {
            return this.getPlayerItemsRank(player);
        }
        if (identifierLower.startsWith("sold_money_name_")) {
            return this.getMoneyRankName(identifierLower.substring(16), player);
        }
        if (identifierLower.startsWith("sold_money_value_")) {
            return this.getMoneyRankValue(identifierLower.substring(17), player);
        }
        if (identifierLower.startsWith("sold_items_name_")) {
            return this.getItemsRankName(identifierLower.substring(16), player);
        }
        if (identifierLower.startsWith("sold_items_value_")) {
            return this.getItemsRankValue(identifierLower.substring(17), player);
        }
        if (identifierLower.startsWith("sold_money_")) {
            return this.getMoneyRank(identifierLower.substring(11), player);
        }
        if (identifierLower.startsWith("sold_items_")) {
            return this.getItemsRank(identifierLower.substring(11), player);
        }
        switch (identifierLower) {
            case "total_sold": {
                if (player == null) {
                    return "0";
                }
                double totalSold = this.plugin.getPlayerDataManager().getTotalSold(player);
                return NumberFormatting.stringFormat("%.2f", new Object[]{totalSold});
            }
            case "total_items": {
                if (player == null) {
                    return "0";
                }
                int totalItems = this.plugin.getPlayerDataManager().getTotalSoldItems(player);
                return String.valueOf(totalItems);
            }
            case "formatted_total": {
                if (player == null) {
                    return "0";
                }
                double totalAmount = this.plugin.getPlayerDataManager().getTotalSold(player);
                return this.plugin.getCurrencyFormatter().format(totalAmount);
            }
        }
        return null;
    }

    private String getPlayerMoneyRank(Player player) {
        if (player == null) {
            return "0";
        }
        try {
            List<PlayerMoneyData> allPlayers = this.getAllPlayersByMoney();
            for (int i = 0; i < allPlayers.size(); ++i) {
                PlayerMoneyData data = allPlayers.get(i);
                if (!data.getPlayerName().equalsIgnoreCase(player.getName())) continue;
                return String.valueOf(i + 1);
            }
            return String.valueOf(allPlayers.size() + 1);
        }
        catch (Exception e) {
            return "0";
        }
    }

    private String getPlayerItemsRank(Player player) {
        if (player == null) {
            return "0";
        }
        try {
            List<PlayerItemsData> allPlayers = this.getAllPlayersByItems();
            for (int i = 0; i < allPlayers.size(); ++i) {
                PlayerItemsData data = allPlayers.get(i);
                if (!data.getPlayerName().equalsIgnoreCase(player.getName())) continue;
                return String.valueOf(i + 1);
            }
            return String.valueOf(allPlayers.size() + 1);
        }
        catch (Exception e) {
            return "0";
        }
    }

    private String getMoneyRank(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerMoneyData> topPlayers = this.getAllPlayersByMoney();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerMoneyData data = topPlayers.get(rankNumber - 1);
            Object playerName = data.getPlayerName();
            double money = data.getMoney();
            if (currentPlayer != null && currentPlayer.getName().equalsIgnoreCase((String)playerName)) {
                playerName = (String)playerName;
            }
            String formattedMoney = this.plugin.getCurrencyFormatter().format(money);
            return (String)playerName + " " + formattedMoney;
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private String getMoneyRankName(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerMoneyData> topPlayers = this.getAllPlayersByMoney();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerMoneyData data = topPlayers.get(rankNumber - 1);
            Object playerName = data.getPlayerName();
            if (currentPlayer != null && currentPlayer.getName().equalsIgnoreCase((String)playerName)) {
                playerName = (String)playerName;
            }
            return (java.lang.String)playerName;
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private String getMoneyRankValue(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerMoneyData> topPlayers = this.getAllPlayersByMoney();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerMoneyData data = topPlayers.get(rankNumber - 1);
            return this.plugin.getCurrencyFormatter().format(data.getMoney());
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private String getItemsRank(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerItemsData> topPlayers = this.getAllPlayersByItems();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerItemsData data = topPlayers.get(rankNumber - 1);
            Object playerName = data.getPlayerName();
            int items = data.getItems();
            if (currentPlayer != null && currentPlayer.getName().equalsIgnoreCase((String)playerName)) {
                playerName = (String)playerName;
            }
            String formattedItems = this.formatNumber(items);
            return (String)playerName + " " + formattedItems;
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private String getItemsRankName(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerItemsData> topPlayers = this.getAllPlayersByItems();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerItemsData data = topPlayers.get(rankNumber - 1);
            Object playerName = data.getPlayerName();
            if (currentPlayer != null && currentPlayer.getName().equalsIgnoreCase((String)playerName)) {
                playerName = (String)playerName;
            }
            return (java.lang.String)playerName;
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private String getItemsRankValue(String rank, Player currentPlayer) {
        try {
            int rankNumber = Integer.parseInt(rank);
            if (rankNumber < 1) {
                return "Invalid Rank";
            }
            List<PlayerItemsData> topPlayers = this.getAllPlayersByItems();
            if (rankNumber > topPlayers.size()) {
                return "---";
            }
            PlayerItemsData data = topPlayers.get(rankNumber - 1);
            return this.formatNumber(data.getItems());
        }
        catch (NumberFormatException e) {
            return "Invalid Rank";
        }
        catch (Exception e) {
            return "Error";
        }
    }

    private List<PlayerMoneyData> getAllPlayersByMoney() {
        ArrayList<PlayerMoneyData> allPlayers = new ArrayList<PlayerMoneyData>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            double money = this.plugin.getPlayerDataManager().getTotalSold(player);
            allPlayers.add(new PlayerMoneyData(player.getName(), money, true));
        }
        List<String> allPlayerNames = this.plugin.getPlayerDataManager().getAllPlayerNames();
        for (String playerName : allPlayerNames) {
            double money;
            boolean isOnline = Bukkit.getPlayer((String)playerName) != null;
            if (isOnline || !((money = this.plugin.getPlayerDataManager().getOfflineTotalSold(playerName)) > 0.0)) continue;
            allPlayers.add(new PlayerMoneyData(playerName, money, false));
        }
        return allPlayers.stream().collect(Collectors.toMap(PlayerMoneyData::getPlayerName, data -> data, (existing, replacement) -> {
            if (existing.isOnline() && !replacement.isOnline()) {
                return existing;
            }
            if (!existing.isOnline() && replacement.isOnline()) {
                return replacement;
            }
            return existing.getMoney() >= replacement.getMoney() ? existing : replacement;
        })).values().stream().sorted(Comparator.comparingDouble(PlayerMoneyData::getMoney).reversed()).collect(Collectors.toList());
    }

    private List<PlayerItemsData> getAllPlayersByItems() {
        ArrayList<PlayerItemsData> allPlayers = new ArrayList<PlayerItemsData>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            int items = this.plugin.getPlayerDataManager().getTotalSoldItems(player);
            allPlayers.add(new PlayerItemsData(player.getName(), items, true));
        }
        List<String> allPlayerNames = this.plugin.getPlayerDataManager().getAllPlayerNames();
        for (String playerName : allPlayerNames) {
            int items;
            boolean isOnline = Bukkit.getPlayer((String)playerName) != null;
            if (isOnline || (items = this.plugin.getPlayerDataManager().getOfflineTotalSoldItems(playerName)) <= 0) continue;
            allPlayers.add(new PlayerItemsData(playerName, items, false));
        }
        return allPlayers.stream().collect(Collectors.toMap(PlayerItemsData::getPlayerName, data -> data, (existing, replacement) -> {
            if (existing.isOnline() && !replacement.isOnline()) {
                return existing;
            }
            if (!existing.isOnline() && replacement.isOnline()) {
                return replacement;
            }
            return existing.getItems() >= replacement.getItems() ? existing : replacement;
        })).values().stream().sorted(Comparator.comparingInt(PlayerItemsData::getItems).reversed()).collect(Collectors.toList());
    }

    private String formatNumber(int number) {
        if (number >= 1000000) {
            return NumberFormatting.stringFormat("%.1fM", new Object[]{(double)number / 1000000.0});
        }
        if (number >= 1000) {
            return NumberFormatting.stringFormat("%.1fk", new Object[]{(double)number / 1000.0});
        }
        return String.valueOf(number);
    }

    public boolean canRegister() {
        return true;
    }

    public boolean register() {
        if (!this.canRegister()) {
            return false;
        }
        try {
            return super.register();
        }
        catch (Exception var2) {
            return false;
        }
    }

    private static class PlayerMoneyData {
        private final String playerName;
        private final double money;
        private final boolean online;

        public PlayerMoneyData(String playerName, double money, boolean online) {
            this.playerName = playerName;
            this.money = money;
            this.online = online;
        }

        public String getPlayerName() {
            return this.playerName;
        }

        public double getMoney() {
            return this.money;
        }

        public boolean isOnline() {
            return this.online;
        }
    }

    private static class PlayerItemsData {
        private final String playerName;
        private final int items;
        private final boolean online;

        public PlayerItemsData(String playerName, int items, boolean online) {
            this.playerName = playerName;
            this.items = items;
            this.online = online;
        }

        public String getPlayerName() {
            return this.playerName;
        }

        public int getItems() {
            return this.items;
        }

        public boolean isOnline() {
            return this.online;
        }
    }
}

