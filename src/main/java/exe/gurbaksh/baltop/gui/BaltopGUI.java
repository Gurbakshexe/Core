package exe.gurbaksh.baltop.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.baltop.Baltop;
import exe.gurbaksh.baltop.gui.BaltopGUIHolder;
import exe.gurbaksh.baltop.manager.EconomyManager;
import exe.gurbaksh.core.utils.PaginationRules;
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
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class BaltopGUI {
    private final Baltop plugin;
    private final int ROWS;
    private final String TITLE;
    private final List<Integer> playerSlots;
    private final String playerDisplayNameFormat;
    private final List<String> playerLoreFormat;
    private final String playerCommandFormat;
    private final String selfDisplayNameFormat;
    private final List<String> selfLoreFormat;
    private final int selfSlot;
    private final ConcurrentHashMap<String, ButtonData> buttonCache = new ConcurrentHashMap();
    private Inventory cachedInventory = null;
    private Map<Integer, UUID> cachedSlotToUUID = null;
    private long cacheTime = 0L;
    private final long CACHE_DURATION = 10000L;

    public BaltopGUI(Baltop plugin) {
        this.plugin = plugin;
        FileConfiguration guiConfig = plugin.getConfigManager().getGUIConfig();
        this.ROWS = guiConfig.getInt("menu.row", 6);
        this.TITLE = guiConfig.getString("menu.title", "&8\u1d0d\u1d0f\u0455\u1d1b \u1d0d\u1d0f\u0274\u1d07\u028f (Page %page%/%total%) ");
        this.playerSlots = new ArrayList<Integer>();
        String playersRange = guiConfig.getString("menu.players", "0-44");
        this.parseSlotRange(playersRange);
        this.playerDisplayNameFormat = guiConfig.getString("menu.items.player.display_name", "&#04fc84%name%");
        this.playerLoreFormat = guiConfig.getStringList("menu.items.player.lore");
        this.playerCommandFormat = guiConfig.getString("menu.items.player.command", "stats %player%");
        this.selfDisplayNameFormat = guiConfig.getString("menu.items.self.display_name", "&#04fc84%name%");
        this.selfLoreFormat = guiConfig.getStringList("menu.items.self.lore");
        this.selfSlot = guiConfig.getInt("menu.items.self.slot", 48);
        this.cacheButton(guiConfig, "back");
        this.cacheButton(guiConfig, "refresh");
        this.cacheButton(guiConfig, "search");
        this.cacheButton(guiConfig, "next");
    }

    private void cacheButton(FileConfiguration guiConfig, String buttonKey) {
        String path = "menu.items." + buttonKey;
        if (!guiConfig.contains(path)) {
            return;
        }
        ButtonData data = new ButtonData();
        data.slot = guiConfig.getInt(path + ".slot");
        data.materialName = guiConfig.getString(path + ".material", "STONE");
        data.displayName = guiConfig.getString(path + ".display_name", buttonKey);
        data.lore = guiConfig.getStringList(path + ".lore");
        this.buttonCache.put(buttonKey, data);
    }

    private void parseSlotRange(String range) {
        if (range.contains("-")) {
            String[] parts = range.split("-");
            try {
                int start = Integer.parseInt(parts[0]);
                int end = Integer.parseInt(parts[1]);
                for (int i = start; i <= end; ++i) {
                    this.playerSlots.add(i);
                }
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("BaltopGUI", numberFormatException); }
        }
    }

    public void open(Player player, int page) {
        try {
            int totalPlayers = this.plugin.getEconomyManager().getTotalPlayersWithMoney();
            int maxPlayersPerPage = this.plugin.getConfigManager().getRefreshLimit();
            int playersPerPage = Math.min(this.playerSlots.size(), maxPlayersPerPage);
            int totalPages = (int)Math.ceil((double)totalPlayers / (double)playersPerPage);
            int maxPages = this.plugin.getConfigManager().getMaxPages();
            if (totalPages > maxPages) {
                totalPages = maxPages;
            }
            if (page < 1) {
                page = 1;
            }
            if (totalPages > 0 && page > totalPages) {
                page = totalPages;
            }
            if (totalPages == 0) {
                totalPages = 1;
            }
            String title = this.TITLE.replace("%page%", String.valueOf(page)).replace("%total%", String.valueOf(totalPages));
            title = ColorUtils.color(title);
            Inventory inv = null;
            Map<Integer, UUID> slotToUUID = null;
            if (page == 1 && this.cachedInventory != null && this.cachedSlotToUUID != null && System.currentTimeMillis() - this.cacheTime < 10000L) {
                inv = Bukkit.createInventory((InventoryHolder)new BaltopGUIHolder(), (int)(this.ROWS * 9), (String)title);
                inv.setContents(this.cachedInventory.getContents());
                slotToUUID = new HashMap<Integer, UUID>(this.cachedSlotToUUID);
            } else {
                InventoryData data = this.createInventoryWithData(player, page, totalPages, playersPerPage, title);
                inv = data.inventory;
                slotToUUID = data.slotToUUID;
                if (page == 1) {
                    this.cachedInventory = Bukkit.createInventory((InventoryHolder)new BaltopGUIHolder(), (int)(this.ROWS * 9), (String)title);
                    this.cachedInventory.setContents(inv.getContents());
                    this.cachedSlotToUUID = new HashMap<Integer, UUID>(slotToUUID);
                    this.cacheTime = System.currentTimeMillis();
                    Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> {
                        this.cachedInventory = null;
                        this.cachedSlotToUUID = null;
                    }, 200L);
                }
            }
            this.plugin.getGUIListener().setSlotToUUID(player.getUniqueId(), slotToUUID);
            this.plugin.getGUIListener().setCurrentPage(player.getUniqueId(), page);
            Inventory finalInv = inv;
            PaginationRules.cleanupBaltop(inv, page, totalPages);
            this.plugin.runTask(player, () -> player.openInventory(finalInv));
        }
        catch (Exception e) {
            CoreLog.error("BaltopGUI", e);
        }
    }

    public void openWithRefresh(Player player, int page) {
        try {
            int slotIndex;
            int refreshLimit = this.plugin.getConfigManager().getRefreshLimit();
            List<EconomyManager.PlayerBalance> topPlayers = this.plugin.getEconomyManager().getRefreshPlayers(refreshLimit);
            int totalPlayers = topPlayers.size();
            int playersPerPage = Math.min(this.playerSlots.size(), refreshLimit);
            int totalPages = (int)Math.ceil((double)totalPlayers / (double)playersPerPage);
            int maxPages = this.plugin.getConfigManager().getMaxPages();
            if (totalPages > maxPages) {
                totalPages = maxPages;
            }
            if (page < 1) {
                page = 1;
            }
            if (totalPages > 0 && page > totalPages) {
                page = totalPages;
            }
            if (totalPages == 0) {
                totalPages = 1;
            }
            String title = this.TITLE.replace("%page%", String.valueOf(page)).replace("%total%", String.valueOf(totalPages));
            title = ColorUtils.color(title);
            Inventory inv = Bukkit.createInventory((InventoryHolder)new BaltopGUIHolder(), (int)(this.ROWS * 9), (String)title);
            HashMap<Integer, UUID> slotToUUID = new HashMap<Integer, UUID>();
            int start = (page - 1) * playersPerPage;
            int end = Math.min(start + playersPerPage, topPlayers.size());
            for (int i = start; i < end && (slotIndex = i - start) < this.playerSlots.size(); ++i) {
                int slot = this.playerSlots.get(slotIndex);
                EconomyManager.PlayerBalance pb = topPlayers.get(i);
                ItemStack head = this.plugin.getHeadDatabaseManager().getPlayerHead(pb.uuid, pb.name);
                SkullMeta meta = (SkullMeta)head.getItemMeta();
                String displayName = this.playerDisplayNameFormat.replace("%name%", pb.name).replace("%rank%", String.valueOf(pb.rank));
                displayName = ColorUtils.color(displayName);
                meta.setDisplayName(displayName);
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : this.playerLoreFormat) {
                    line = line.replace("%name%", pb.name).replace("%value%", this.plugin.getEconomyManager().formatMoney(pb.balance)).replace("%rank%", "#" + pb.rank);
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
                head.setItemMeta((ItemMeta)meta);
                inv.setItem(slot, head);
                slotToUUID.put(slot, pb.uuid);
            }
            this.addSelfItem(player, inv, slotToUUID);
            this.addButtonCached(inv, "back");
            this.addButtonCached(inv, "refresh");
            this.addButtonCached(inv, "search");
            this.addButtonCached(inv, "next");
            this.plugin.getGUIListener().setSlotToUUID(player.getUniqueId(), slotToUUID);
            this.plugin.getGUIListener().setCurrentPage(player.getUniqueId(), page);
            Inventory finalInv = inv;
            PaginationRules.cleanupBaltop(inv, page, totalPages);
            this.plugin.runTask(player, () -> player.openInventory(finalInv));
        }
        catch (Exception e) {
            CoreLog.error("BaltopGUI", e);
            this.open(player, 1);
        }
    }

    public void openSearchResults(Player player, String searchTerm) {
        try {
            List<EconomyManager.PlayerBalance> results = this.plugin.getEconomyManager().searchPlayers(searchTerm);
            if (results.isEmpty()) {
                this.open(player, 1);
                return;
            }
            String title = this.TITLE.replace("%page%", "1").replace("%total%", "1");
            title = ColorUtils.color(title);
            Inventory inv = Bukkit.createInventory((InventoryHolder)new BaltopGUIHolder(), (int)(this.ROWS * 9), (String)title);
            HashMap<Integer, UUID> slotToUUID = new HashMap<Integer, UUID>();
            int maxResults = Math.min(results.size(), this.playerSlots.size());
            for (int i = 0; i < maxResults; ++i) {
                int slot = this.playerSlots.get(i);
                EconomyManager.PlayerBalance pb = results.get(i);
                ItemStack head = this.plugin.getHeadDatabaseManager().getPlayerHead(pb.uuid, pb.name);
                SkullMeta meta = (SkullMeta)head.getItemMeta();
                String displayName = this.playerDisplayNameFormat.replace("%name%", pb.name).replace("%rank%", String.valueOf(pb.rank));
                displayName = ColorUtils.color(displayName);
                meta.setDisplayName(displayName);
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : this.playerLoreFormat) {
                    line = line.replace("%name%", pb.name).replace("%value%", this.plugin.getEconomyManager().formatMoney(pb.balance)).replace("%rank%", "#" + pb.rank);
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
                head.setItemMeta((ItemMeta)meta);
                inv.setItem(slot, head);
                slotToUUID.put(slot, pb.uuid);
            }
            this.addSelfItem(player, inv, slotToUUID);
            this.addButtonCached(inv, "back");
            this.addButtonCached(inv, "refresh");
            this.addButtonCached(inv, "search");
            this.addButtonCached(inv, "next");
            this.plugin.getGUIListener().setSlotToUUID(player.getUniqueId(), slotToUUID);
            this.plugin.getGUIListener().setCurrentPage(player.getUniqueId(), 1);
            Inventory finalInv = inv;
            PaginationRules.cleanupBaltop(inv, 1, 1);
            this.plugin.runTask(player, () -> player.openInventory(finalInv));
        }
        catch (Exception e) {
            CoreLog.error("BaltopGUI", e);
            this.open(player, 1);
        }
    }

    private InventoryData createInventoryWithData(Player player, int page, int totalPages, int playersPerPage, String title) {
        Inventory inv = Bukkit.createInventory((InventoryHolder)new BaltopGUIHolder(), (int)(this.ROWS * 9), (String)title);
        HashMap<Integer, UUID> slotToUUID = new HashMap<Integer, UUID>();
        List<EconomyManager.PlayerBalance> topPlayers = this.plugin.getEconomyManager().getTopPlayers(playersPerPage, page);
        for (int i = 0; i < this.playerSlots.size() && i < topPlayers.size(); ++i) {
            int slot = this.playerSlots.get(i);
            EconomyManager.PlayerBalance pb = topPlayers.get(i);
            ItemStack head = this.plugin.getHeadDatabaseManager().getPlayerHead(pb.uuid, pb.name);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            String displayName = this.playerDisplayNameFormat.replace("%name%", pb.name).replace("%rank%", String.valueOf(pb.rank));
            displayName = ColorUtils.color(displayName);
            meta.setDisplayName(displayName);
            ArrayList<String> coloredLore = new ArrayList<String>();
            for (String line : this.playerLoreFormat) {
                line = line.replace("%name%", pb.name).replace("%value%", this.plugin.getEconomyManager().formatMoney(pb.balance)).replace("%rank%", "#" + pb.rank);
                coloredLore.add(ColorUtils.color(line));
            }
            meta.setLore(coloredLore);
            head.setItemMeta((ItemMeta)meta);
            inv.setItem(slot, head);
            slotToUUID.put(slot, pb.uuid);
        }
        this.addSelfItem(player, inv, slotToUUID);
        this.addButtonCached(inv, "back");
        this.addButtonCached(inv, "refresh");
        this.addButtonCached(inv, "search");
        this.addButtonCached(inv, "next");
        return new InventoryData(inv, slotToUUID);
    }

    private void addSelfItem(Player player, Inventory inv, Map<Integer, UUID> slotToUUID) {
        int playerRank = this.plugin.getEconomyManager().getPlayerRank((OfflinePlayer)player);
        double playerBalance = this.plugin.getEconomyManager().getBalance((OfflinePlayer)player);
        ItemStack selfHead = this.plugin.getHeadDatabaseManager().getPlayerHead(player.getUniqueId(), player.getName());
        SkullMeta selfMeta = (SkullMeta)selfHead.getItemMeta();
        String selfDisplayName = this.selfDisplayNameFormat.replace("%name%", player.getName());
        selfDisplayName = ColorUtils.color(selfDisplayName);
        selfMeta.setDisplayName(selfDisplayName);
        ArrayList<String> coloredSelfLore = new ArrayList<String>();
        for (String line : this.selfLoreFormat) {
            line = line.replace("%name%", player.getName()).replace("%value%", this.plugin.getEconomyManager().formatMoney(playerBalance)).replace("%rank%", "#" + String.valueOf(playerRank > 0 ? Integer.valueOf(playerRank) : "?"));
            coloredSelfLore.add(ColorUtils.color(line));
        }
        selfMeta.setLore(coloredSelfLore);
        selfHead.setItemMeta((ItemMeta)selfMeta);
        inv.setItem(this.selfSlot, selfHead);
        slotToUUID.put(this.selfSlot, player.getUniqueId());
    }

    private void addButtonCached(Inventory inv, String buttonKey) {
        ButtonData data = this.buttonCache.get(buttonKey);
        if (data == null) {
            return;
        }
        try {
            Material material = Material.getMaterial((String)data.materialName);
            if (material == null) {
                material = Material.STONE;
            }
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            String displayName = ColorUtils.color(data.displayName);
            meta.setDisplayName(displayName);
            ArrayList<String> coloredLore = new ArrayList<String>();
            for (String line : data.lore) {
                coloredLore.add(ColorUtils.color(line));
            }
            meta.setLore(coloredLore);
            item.setItemMeta(meta);
            inv.setItem(data.slot, item);
        }
        catch (Exception exception) { CoreLog.warn("BaltopGUI", exception); }
    }

    public String getPlayerCommand() {
        return this.playerCommandFormat;
    }

    private static class ButtonData {
        int slot;
        String materialName;
        String displayName;
        List<String> lore;

        private ButtonData() {
        }
    }

    private static class InventoryData {
        Inventory inventory;
        Map<Integer, UUID> slotToUUID;

        InventoryData(Inventory inventory, Map<Integer, UUID> slotToUUID) {
            this.inventory = inventory;
            this.slotToUUID = slotToUUID;
        }
    }
}

