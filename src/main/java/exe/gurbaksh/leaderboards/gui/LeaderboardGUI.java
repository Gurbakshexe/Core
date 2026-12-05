package exe.gurbaksh.leaderboards.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.NumberFormatting;
import exe.gurbaksh.leaderboards.Leaderboards;
import exe.gurbaksh.leaderboards.managers.DataManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

public class LeaderboardGUI {
    private final Leaderboards plugin;
    private final Map<UUID, Map<Integer, UUID>> openInventories = new ConcurrentHashMap<UUID, Map<Integer, UUID>>();

    public LeaderboardGUI(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public void openMainMenu(Player player) {
        FileConfiguration guiConfig = this.plugin.getConfigManager().getMainGUI();
        if (guiConfig == null) {
            return;
        }
        String title = guiConfig.getString("main.title", "&8\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05\ua731");
        title = ColorUtils.color(title);
        int rows = guiConfig.getInt("main.rows", 3);
        Inventory inv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        if (guiConfig.contains("main.items")) {
            for (String key : guiConfig.getConfigurationSection("main.items").getKeys(false)) {
                int slot;
                String path = "main.items." + key;
                boolean enabled = guiConfig.getBoolean(path + ".enabled", true);
                if (!enabled || (slot = guiConfig.getInt(path + ".slot", -1)) < 0) continue;
                String materialName = guiConfig.getString(path + ".material", "STONE");
                String displayName = guiConfig.getString(path + ".display-name", key);
                List lore = guiConfig.getStringList(path + ".lore");
                Material material = Material.getMaterial((String)materialName);
                if (material == null) {
                    material = Material.STONE;
                }
                ItemStack item = new ItemStack(material);
                ItemMeta meta = item.getItemMeta();
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : lore) {
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
                item.setItemMeta(meta);
                inv.setItem(slot, item);
            }
        }
        player.openInventory(inv);
    }

    public void openLeaderboard(Player player, String leaderboardType, int page) {
        List<?> entries;
        int totalPlayers;
        DataManager.StatType statType = DataManager.StatType.fromGuiName(leaderboardType);
        FileConfiguration guiConfig = this.plugin.getConfigManager().getLeaderboardGUI(leaderboardType);
        if (guiConfig == null) {
            return;
        }
        String playerRange = guiConfig.getString("players", "0-44");
        int playersPerPage = this.getPlayersPerPage(playerRange);
        if (statType == DataManager.StatType.MONEY) {
            totalPlayers = this.plugin.getDataManager().getTotalPlayersWithMoney();
            List<DataManager.MoneyEntry> moneyEntries = this.plugin.getDataManager().getTopPlayers(playersPerPage, page);
            entries = moneyEntries;
        } else {
            totalPlayers = this.plugin.getDataManager().getTotalPlayersWithStat(statType);
            entries = this.plugin.getDataManager().getLeaderboard(statType, page, playersPerPage);
        }
        int totalPages = Math.max(1, (int)Math.ceil((double)totalPlayers / (double)playersPerPage));
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }
        String title = guiConfig.getString("title", "&8\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05\ua731 (Page %page%/%total%)");
        title = title.replace("%page%", String.valueOf(page)).replace("%total%", String.valueOf(totalPages));
        title = title.replace("Leaderboard", "\u1d0d\u1d0f\u0455\u1d1b");
        title = ColorUtils.color(title);
        int rows = guiConfig.getInt("row", 6);
        Inventory inv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        HashMap<Integer, UUID> slotToUUID = new HashMap<Integer, UUID>();
        List<Integer> playerSlots = this.getPlayerSlots(playerRange);
        String valueFormat = this.getValueFormat(statType);
        for (int i = 0; i < playerSlots.size() && i < entries.size(); ++i) {
            int rank;
            long value;
            String name;
            UUID uuid;
            int slot = playerSlots.get(i);
            if (statType == DataManager.StatType.MONEY) {
                entry = (DataManager.MoneyEntry)entries.get(i);
                uuid = ((DataManager.MoneyEntry)entry).uuid;
                name = ((DataManager.MoneyEntry)entry).name;
                value = (long)((DataManager.MoneyEntry)entry).balance;
                rank = ((DataManager.MoneyEntry)entry).rank;
            } else {
                entry = (DataManager.StatEntry)entries.get(i);
                uuid = ((DataManager.StatEntry)entry).uuid;
                name = ((DataManager.StatEntry)entry).name;
                value = ((DataManager.StatEntry)entry).value;
                rank = ((DataManager.StatEntry)entry).rank;
            }
            ItemStack head = this.plugin.getHeadDatabaseManager().getPlayerHead(uuid, name);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            String displayNameFormat = guiConfig.getString("items.player.display-name", "&#04fc84%name%");
            String displayName = displayNameFormat.replace("%name%", name).replace("%rank%", "#" + rank);
            meta.setDisplayName(ColorUtils.color(displayName));
            List loreFormat = guiConfig.getStringList("items.player.lore");
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : loreFormat) {
                line = line.replace("%name%", name).replace("%value%", this.formatValue(value, valueFormat)).replace("%rank%", "#" + rank);
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            head.setItemMeta((ItemMeta)meta);
            inv.setItem(slot, head);
            slotToUUID.put(slot, uuid);
        }
        this.addSelfItem(player, inv, guiConfig, statType, slotToUUID, valueFormat);
        this.addButton(inv, guiConfig, "back");
        this.addButton(inv, guiConfig, "refresh");
        this.addButton(inv, guiConfig, "search");
        this.addButton(inv, guiConfig, "next");
        this.openInventories.put(player.getUniqueId(), slotToUUID);
        player.openInventory(inv);
    }

    private void addButton(Inventory inv, FileConfiguration guiConfig, String buttonKey) {
        String path = "items." + buttonKey;
        if (!guiConfig.contains(path)) {
            return;
        }
        int slot = guiConfig.getInt(path + ".slot", -1);
        if (slot < 0) {
            return;
        }
        String materialName = guiConfig.getString(path + ".material", "STONE");
        String displayName = guiConfig.getString(path + ".display-name", buttonKey);
        List lore = guiConfig.getStringList(path + ".lore");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.STONE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(displayName));
        ArrayList<String> coloredLore = new ArrayList<String>();
        for (String line : lore) {
            coloredLore.add(ColorUtils.color(line));
        }
        meta.setLore(coloredLore);
        item.setItemMeta(meta);
        inv.setItem(slot, item);
    }

    private void addSelfItem(Player player, Inventory inv, FileConfiguration guiConfig, DataManager.StatType statType, Map<Integer, UUID> slotToUUID, String valueFormat) {
        int playerRank;
        long playerValue;
        int selfSlot = guiConfig.getInt("items.self.slot", 48);
        if (statType == DataManager.StatType.MONEY) {
            playerValue = (long)this.plugin.getDataManager().getBalance((OfflinePlayer)player);
            playerRank = this.plugin.getDataManager().getPlayerRank((OfflinePlayer)player);
        } else {
            playerValue = this.plugin.getDataManager().getStat((OfflinePlayer)player, statType);
            playerRank = this.plugin.getDataManager().getPlayerRank((OfflinePlayer)player, statType);
        }
        ItemStack selfHead = this.plugin.getHeadDatabaseManager().getPlayerHead(player.getUniqueId(), player.getName());
        SkullMeta selfMeta = (SkullMeta)selfHead.getItemMeta();
        String displayNameFormat = guiConfig.getString("items.self.display-name", "&#04fc84%name%");
        String displayName = displayNameFormat.replace("%name%", player.getName());
        selfMeta.setDisplayName(ColorUtils.color(displayName));
        List loreFormat = guiConfig.getStringList("items.self.lore");
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : loreFormat) {
            line = line.replace("%name%", player.getName()).replace("%value%", this.formatValue(playerValue, valueFormat)).replace("%rank%", "#" + String.valueOf(playerRank > 0 ? Integer.valueOf(playerRank) : "?"));
            lore.add(ColorUtils.color(line));
        }
        selfMeta.setLore(lore);
        selfHead.setItemMeta((ItemMeta)selfMeta);
        inv.setItem(selfSlot, selfHead);
        slotToUUID.put(selfSlot, player.getUniqueId());
    }

    private List<Integer> getPlayerSlots(String range) {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        if (range.contains("-")) {
            String[] parts = range.split("-");
            try {
                int start = Integer.parseInt(parts[0]);
                int end = Integer.parseInt(parts[1]);
                for (int i = start; i <= end; ++i) {
                    slots.add(i);
                }
            }
            catch (NumberFormatException e) {
                for (int i = 0; i < 45; ++i) {
                    slots.add(i);
                }
            }
        } else {
            for (int i = 0; i < 45; ++i) {
                slots.add(i);
            }
        }
        return slots;
    }

    private int getPlayersPerPage(String range) {
        return this.getPlayerSlots(range).size();
    }

    private String getValueFormat(DataManager.StatType type) {
        switch (type) {
            case PLAYTIME: {
                return "time";
            }
            case MONEY: {
                return "money";
            }
        }
        return "number";
    }

    private String formatValue(long value, String format) {
        if (format.equals("time")) {
            long seconds = value / 1000L;
            long hours = seconds / 3600L;
            long minutes = seconds % 3600L / 60L;
            long secs = seconds % 60L;
            if (hours > 0L) {
                return NumberFormatting.stringFormat("%dh %dm", new Object[]{hours, minutes});
            }
            if (minutes > 0L) {
                return NumberFormatting.stringFormat("%dm %ds", new Object[]{minutes, secs});
            }
            return NumberFormatting.stringFormat("%ds", new Object[]{secs});
        }
        if (format.equals("money")) {
            return this.plugin.getConfigManager().formatMoney(value);
        }
        return NumberFormatting.stringFormat("%,d", new Object[]{value});
    }

    public void openSearchResults(Player player, String leaderboardType, String searchTerm, int page) {
        List<?> results;
        DataManager.StatType statType = DataManager.StatType.fromGuiName(leaderboardType);
        FileConfiguration guiConfig = this.plugin.getConfigManager().getLeaderboardGUI(leaderboardType);
        if (guiConfig == null) {
            return;
        }
        if (statType == DataManager.StatType.MONEY) {
            List<DataManager.MoneyEntry> moneyResults = this.plugin.getDataManager().searchPlayers(searchTerm);
            results = moneyResults;
        } else {
            results = this.plugin.getDataManager().searchPlayers(statType, searchTerm);
        }
        if (results.isEmpty()) {
            this.openLeaderboard(player, leaderboardType, 1);
            return;
        }
        String title = guiConfig.getString("title", "&8\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05\ua731 (Page %page%/%total%)");
        title = title.replace("%page%", "1").replace("%total%", "1");
        title = title.replace("Leaderboard", "\u1d0d\u1d0f\u0455\u1d1b");
        title = ColorUtils.color(title);
        int rows = guiConfig.getInt("row", 6);
        Inventory inv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        HashMap<Integer, UUID> slotToUUID = new HashMap<Integer, UUID>();
        List<Integer> playerSlots = this.getPlayerSlots(guiConfig.getString("players", "0-44"));
        String valueFormat = this.getValueFormat(statType);
        int maxResults = Math.min(results.size(), playerSlots.size());
        for (int i = 0; i < maxResults; ++i) {
            int rank;
            long value;
            String name;
            UUID uuid;
            int slot = playerSlots.get(i);
            if (statType == DataManager.StatType.MONEY) {
                entry = (DataManager.MoneyEntry)results.get(i);
                uuid = ((DataManager.MoneyEntry)entry).uuid;
                name = ((DataManager.MoneyEntry)entry).name;
                value = (long)((DataManager.MoneyEntry)entry).balance;
                rank = ((DataManager.MoneyEntry)entry).rank;
            } else {
                entry = (DataManager.StatEntry)results.get(i);
                uuid = ((DataManager.StatEntry)entry).uuid;
                name = ((DataManager.StatEntry)entry).name;
                value = ((DataManager.StatEntry)entry).value;
                rank = ((DataManager.StatEntry)entry).rank;
            }
            ItemStack head = this.plugin.getHeadDatabaseManager().getPlayerHead(uuid, name);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            String displayNameFormat = guiConfig.getString("items.player.display-name", "&#04fc84%name%");
            String displayName = displayNameFormat.replace("%name%", name).replace("%rank%", "#" + rank);
            meta.setDisplayName(ColorUtils.color(displayName));
            List loreFormat = guiConfig.getStringList("items.player.lore");
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : loreFormat) {
                line = line.replace("%name%", name).replace("%value%", this.formatValue(value, valueFormat)).replace("%rank%", "#" + rank);
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            head.setItemMeta((ItemMeta)meta);
            inv.setItem(slot, head);
            slotToUUID.put(slot, uuid);
        }
        this.addSelfItem(player, inv, guiConfig, statType, slotToUUID, valueFormat);
        this.addButton(inv, guiConfig, "back");
        this.addButton(inv, guiConfig, "refresh");
        this.addButton(inv, guiConfig, "search");
        this.openInventories.put(player.getUniqueId(), slotToUUID);
        player.openInventory(inv);
    }

    public Map<Integer, UUID> getOpenInventory(UUID playerId) {
        return this.openInventories.get(playerId);
    }

    public void removeOpenInventory(UUID playerId) {
        this.openInventories.remove(playerId);
    }

    public String getPlayerCommand(FileConfiguration guiConfig) {
        return guiConfig.getString("items.player.command", "stats %player%");
    }
}

