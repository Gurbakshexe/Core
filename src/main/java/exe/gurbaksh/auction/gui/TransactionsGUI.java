package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.MyAuctionsGUI;
import exe.gurbaksh.auction.manager.ChatSignManager;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.manager.TransactionDataManager;
import exe.gurbaksh.auction.utils.Transaction;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class TransactionsGUI
implements Listener {
    private static TransactionsGUI INSTANCE;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();
    private final Set<UUID> openGuiPlayers = new HashSet<UUID>();
    private final Map<UUID, String> playerSearchTerms = new HashMap<UUID, String>();
    private final Map<UUID, UUID> playerViewingTarget = new HashMap<UUID, UUID>();
    private final Map<UUID, String> playerViewingTargetName = new HashMap<UUID, String>();
    private final Set<UUID> refreshingPlayers = new HashSet<UUID>();
    private int globalUpdateTaskId = -1;
    private FileConfiguration transactionsConfig;
    private File transactionsFile;
    private TransactionDataManager transactionDataManager;

    public TransactionsGUI() {
        INSTANCE = this;
        this.transactionDataManager = new TransactionDataManager();
        this.setupTransactionsConfig();
    }

    public static TransactionsGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new TransactionsGUI();
        }
        return INSTANCE;
    }

    private void setupTransactionsConfig() {
        File dataFolder = AuctionHouse.getInstance().getDataFolder();
        File guiFolder = new File(dataFolder, "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.transactionsFile = new File(guiFolder, "transactions.gui.yml");
        if (!this.transactionsFile.exists()) {
            AuctionHouse.getInstance().saveResource("gui/transactions.gui.yml", false);
        }
        this.transactionsConfig = YamlConfiguration.loadConfiguration((File)this.transactionsFile);
    }

    public void saveTransaction(Transaction transaction) {
        AuctionHouse.getInstance().runAsync(() -> this.transactionDataManager.saveTransaction(transaction));
    }

    public static void openTransactions(Player player) {
        TransactionsGUI.openTransactions(player, 1);
    }

    public static void openTransactions(Player player, int page) {
        TransactionsGUI guiInstance = TransactionsGUI.getInstance();
        guiInstance.playerViewingTarget.remove(player.getUniqueId());
        guiInstance.playerViewingTargetName.remove(player.getUniqueId());
        guiInstance.playerSearchTerms.remove(player.getUniqueId());
        guiInstance.openGUI(player, page, null);
    }

    public static void openTransactionsForPlayer(Player admin, UUID targetUUID, String targetName) {
        if (admin == null || targetUUID == null) {
            return;
        }
        TransactionsGUI guiInstance = TransactionsGUI.getInstance();
        guiInstance.playerViewingTarget.put(admin.getUniqueId(), targetUUID);
        guiInstance.playerViewingTargetName.put(admin.getUniqueId(), targetName);
        guiInstance.playerSearchTerms.remove(admin.getUniqueId());
        guiInstance.openGUI(admin, 1, null);
    }

    public static UUID getPlayerUUIDByName(String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return null;
        }
        TransactionsGUI guiInstance = TransactionsGUI.getInstance();
        return guiInstance.transactionDataManager.getPlayerUUIDByName(playerName);
    }

    public static void openTransactionsFiltered(Player player, List<Transaction> transactions, int page, String searchTerm) {
        TransactionsGUI guiInstance = TransactionsGUI.getInstance();
        if (searchTerm != null && !searchTerm.isEmpty()) {
            guiInstance.playerSearchTerms.put(player.getUniqueId(), searchTerm);
        }
        guiInstance.openGUI(player, page, transactions);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private void openGUI(Player player, int page, List<Transaction> customTransactions) {
        this.refreshingPlayers.add(player.getUniqueId());
        try {
            ItemStack nextPageItem;
            ItemStack previousPageItem;
            ItemStack searchItem;
            ItemStack refreshItem;
            Player target;
            String targetName;
            UUID playerUUID;
            String searchTerm = this.playerSearchTerms.get(player.getUniqueId());
            UUID targetUUID = this.playerViewingTarget.get(player.getUniqueId());
            UUID uUID = playerUUID = targetUUID != null ? targetUUID : player.getUniqueId();
            List<Transaction> transactions = customTransactions != null ? customTransactions : (searchTerm != null && !searchTerm.isEmpty() ? this.transactionDataManager.searchPlayerTransactions(playerUUID, searchTerm, page, this.getItemsPerPage()) : this.transactionDataManager.getPlayerTransactions(playerUUID, page, this.getItemsPerPage()));
            int totalTransactions = this.transactionDataManager.getPlayerTransactionCount(playerUUID);
            int itemsPerPage = this.getItemsPerPage();
            int totalPages = Math.max(1, (int)Math.ceil((double)totalTransactions / (double)itemsPerPage));
            page = Math.max(1, Math.min(page, totalPages));
            this.playerPages.put(player.getUniqueId(), page);
            String title = this.transactionsConfig.getString("transactions-gui.title", "&8\u1d1b\u0280\u1d00\u0274\ua731\u1d00\u1d04\u1d1b\u026a\u1d0f\u0274\ua731 (Page %current_page%)");
            title = title.replace("%current_page%", String.valueOf(page));
            if (targetUUID != null ? ((targetName = this.playerViewingTargetName.get(player.getUniqueId())) == null || targetName.isEmpty()) && (target = Bukkit.getPlayer((UUID)targetUUID)) == null : searchTerm == null || !searchTerm.isEmpty()) {
                // empty if block
            }
            int size = this.transactionsConfig.getInt("transactions-gui.size", 54);
            Inventory gui = Bukkit.createInventory(null, (int)size, (String)ColorUtils.color(title));
            List<Integer> transactionSlots = this.getTransactionSlotsFromConfig();
            int startIndex = (page - 1) * itemsPerPage;
            for (int i = 0; i < transactionSlots.size(); ++i) {
                int targetSlot;
                int transactionIndex = startIndex + i;
                if (transactionIndex >= transactions.size() || (targetSlot = transactionSlots.get(i).intValue()) < 0 || targetSlot >= gui.getSize()) continue;
                Transaction transaction = transactions.get(transactionIndex);
                gui.setItem(targetSlot, this.createTransactionItem(transaction, player));
            }
            ItemStack statsItem = this.createStatsItem(player);
            if (statsItem != null) {
                gui.setItem(this.transactionsConfig.getInt("items.stats.slot", 48), statsItem);
            }
            if ((refreshItem = this.createRefreshItem()) != null) {
                gui.setItem(this.transactionsConfig.getInt("items.refresh.slot", 49), refreshItem);
            }
            if ((searchItem = this.createSearchItem()) != null) {
                gui.setItem(this.transactionsConfig.getInt("items.search.slot", 50), searchItem);
            }
            if ((previousPageItem = this.createPreviousPageItem()) != null) {
                gui.setItem(this.transactionsConfig.getInt("items.previous-page.slot", 45), previousPageItem);
            }
            if ((nextPageItem = this.createNextPageItem()) != null) {
                gui.setItem(this.transactionsConfig.getInt("items.next-page.slot", 53), nextPageItem);
            }
            player.openInventory(gui);
            this.openGuiPlayers.add(player.getUniqueId());
            this.ensureGlobalAutoUpdateTask();
            return;
        }
        finally {
            this.refreshingPlayers.remove(player.getUniqueId());
        }
    }

    private List<Integer> getTransactionSlotsFromConfig() {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        List slotsList = this.transactionsConfig.getList("transactions-gui.transactions-slots");
        if (slotsList != null) {
            for (Object obj : slotsList) {
                if (obj instanceof Integer) {
                    slots.add((Integer)obj);
                    continue;
                }
                if (!(obj instanceof String)) continue;
                String slotStr = (String)obj;
                if (slotStr.contains("-")) {
                    String[] range = slotStr.split("-");
                    try {
                        int start = Integer.parseInt(range[0].trim());
                        int end = Integer.parseInt(range[1].trim());
                        for (int i = start; i <= end; ++i) {
                            slots.add(i);
                        }
                        continue;
                    }
                    catch (NumberFormatException numberFormatException) {
                        continue;
                    }
                }
                try {
                    slots.add(Integer.parseInt(slotStr.trim()));
                }
                catch (NumberFormatException numberFormatException) { CoreLog.debug("TransactionsGUI", numberFormatException); }
            }
        }
        Collections.sort(slots);
        return slots;
    }

    private int getItemsPerPage() {
        return this.getTransactionSlotsFromConfig().size();
    }

    private ItemStack createTransactionItem(Transaction transaction, Player viewer) {
        String itemDisplayName;
        Material configMaterial;
        ItemStack item = this.itemStackFromBase64(transaction.getItemStackBase64());
        if (item == null || item.getType() == Material.AIR) {
            item = new ItemStack(Material.PAPER);
        }
        ItemMeta meta = item.getItemMeta();
        String materialName = this.transactionsConfig.getString("items.source-item.material", "%item_material%");
        if (!materialName.equals("%item_material%") && (configMaterial = Material.getMaterial((String)materialName)) != null) {
            item.setType(configMaterial);
        }
        boolean hasCustomDisplayName = false;
        if (meta.hasDisplayName()) {
            itemDisplayName = meta.getDisplayName();
            hasCustomDisplayName = true;
        } else {
            itemDisplayName = null;
        }
        if (hasCustomDisplayName) {
            String name = this.transactionsConfig.getString("items.source-item.name", "%item_name%");
            name = name.replace("%item_name%", itemDisplayName);
            meta.setDisplayName(ColorUtils.color(name));
        }
        boolean isBuyer = transaction.getBuyerUUID().equals(viewer.getUniqueId());
        ArrayList<String> lore = new ArrayList<String>();
        Iterator iterator = this.transactionsConfig.getStringList("items.source-item.lore").iterator();
        while (iterator.hasNext()) {
            String line;
            String formatted = line = (String)iterator.next();
            formatted = isBuyer ? formatted.replace("%player_name%", transaction.getSellerName()).replace("%other_player%", transaction.getSellerName()).replace("%action%", "bought from") : formatted.replace("%player_name%", transaction.getBuyerName()).replace("%other_player%", transaction.getBuyerName()).replace("%action%", "sold to");
            String nameForLore = itemDisplayName;
            if (nameForLore == null) {
                nameForLore = this.formatMaterialName(item.getType().name());
            }
            formatted = formatted.replace("%amount%", String.valueOf(transaction.getItemAmount())).replace("%item_name%", nameForLore).replace("%price%", Eco.format(transaction.getPrice(), true)).replace("%time_ago%", transaction.getTimeAgo());
            lore.add(ColorUtils.color(formatted));
        }
        meta.setLore(lore);
        if (!hasCustomDisplayName) {
            ItemMeta newMeta = item.getItemMeta();
            newMeta.setLore(lore);
            item.setItemMeta(newMeta);
        } else {
            item.setItemMeta(meta);
        }
        return item;
    }

    private String formatMaterialName(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    private ItemStack createStatsItem(Player player) {
        String path = "items.stats";
        String materialName = this.transactionsConfig.getString(path + ".material", "BOOK");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.BOOK;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = this.transactionsConfig.getString(path + ".name", "&#00fc88\ua731\u1d1b\u1d00\u1d1b\ua731");
        meta.setDisplayName(ColorUtils.color(name));
        UUID targetUUID = this.playerViewingTarget.get(player.getUniqueId());
        UUID playerUUID = targetUUID != null ? targetUUID : player.getUniqueId();
        double totalSpent = this.transactionDataManager.getTotalSpent(playerUUID);
        double totalMade = this.transactionDataManager.getTotalMade(playerUUID);
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.transactionsConfig.getStringList(path + ".lore")) {
            String formatted = line.replace("%total_spent%", Eco.format(totalSpent, true)).replace("%total_made%", Eco.format(totalMade, true));
            lore.add(ColorUtils.color(formatted));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createRefreshItem() {
        String path = "items.refresh";
        String materialName = this.transactionsConfig.getString(path + ".material", "WRITABLE_BOOK");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.WRITABLE_BOOK;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = this.transactionsConfig.getString(path + ".name", "&#00fc88\u1d1b\u0280\u1d00\u0274\ua731\u1d00\u1d04\u1d1b\u026a\u1d0f\u0274\ua731");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.transactionsConfig.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSearchItem() {
        String path = "items.search";
        String materialName = this.transactionsConfig.getString(path + ".material", "OAK_SIGN");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.OAK_SIGN;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = this.transactionsConfig.getString(path + ".name", "&#00fc88\ua731\u1d07\u1d00\u0280\u1d04\u029c");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.transactionsConfig.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPreviousPageItem() {
        String path = "items.previous-page";
        String materialName = this.transactionsConfig.getString(path + ".material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = this.transactionsConfig.getString(path + ".name", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.transactionsConfig.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createNextPageItem() {
        String path = "items.next-page";
        String materialName = this.transactionsConfig.getString(path + ".material", "ARROW");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.ARROW;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String name = this.transactionsConfig.getString(path + ".name", "&#00fc88\u0274\u1d07x\u1d1b");
        meta.setDisplayName(ColorUtils.color(name));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.transactionsConfig.getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isTransactionsGUI(event.getView().getTitle())) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getCurrentItem() == null) {
            return;
        }
        if (!event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
            return;
        }
        int clickedSlot = event.getSlot();
        int currentPage = this.playerPages.getOrDefault(player.getUniqueId(), 1);
        if (clickedSlot == this.transactionsConfig.getInt("items.refresh.slot", 49)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            this.openGUI(player, currentPage, null);
            return;
        }
        if (clickedSlot == this.transactionsConfig.getInt("items.search.slot", 50)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            player.closeInventory();
            ChatSignManager chatSignManager = AuctionHouse.getInstance().getChatSignManager();
            chatSignManager.openSearch(player, searchTerm -> AuctionHouse.getInstance().runAsync(() -> {
                UUID targetUUID = this.playerViewingTarget.get(player.getUniqueId());
                UUID playerUUID = targetUUID != null ? targetUUID : player.getUniqueId();
                List<Transaction> results = this.transactionDataManager.searchPlayerTransactions(playerUUID, (String)searchTerm, 1, this.getItemsPerPage());
                AuctionHouse.getInstance().runForPlayer(player, () -> {
                    if (results == null || results.isEmpty()) {
                        player.sendMessage(AuctionHouse.getInstance().getLangManager().getNoTransactionsFound());
                        this.playerSearchTerms.remove(player.getUniqueId());
                        if (this.playerViewingTarget.containsKey(player.getUniqueId())) {
                            this.openGUI(player, 1, null);
                        } else {
                            TransactionsGUI.openTransactions(player);
                        }
                    } else {
                        TransactionsGUI.openTransactionsFiltered(player, results, 1, searchTerm);
                    }
                });
            }));
            return;
        }
        if (clickedSlot == this.transactionsConfig.getInt("items.previous-page.slot", 45)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            if (currentPage <= 1) {
                player.closeInventory();
                AuctionHouse.getInstance().runLater(() -> MyAuctionsGUI.openMyAuctions(player), 2L);
                return;
            }
            this.openGUI(player, currentPage - 1, null);
            return;
        }
        if (clickedSlot == this.transactionsConfig.getInt("items.next-page.slot", 53)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            UUID targetUUID = this.playerViewingTarget.get(player.getUniqueId());
            UUID playerUUID = targetUUID != null ? targetUUID : player.getUniqueId();
            int totalTransactions = this.transactionDataManager.getPlayerTransactionCount(playerUUID);
            int totalPages = Math.max(1, (int)Math.ceil((double)totalTransactions / (double)this.getItemsPerPage()));
            if (currentPage < totalPages) {
                this.openGUI(player, currentPage + 1, null);
            }
            return;
        }
        if (clickedSlot == this.transactionsConfig.getInt("items.stats.slot", 48)) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            return;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (this.isTransactionsGUI(event.getView().getTitle())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        if (this.isTransactionsGUI(event.getView().getTitle())) {
            if (!this.refreshingPlayers.contains(player.getUniqueId())) {
                this.openGuiPlayers.remove(player.getUniqueId());
                if (this.openGuiPlayers.isEmpty()) {
                    this.cancelGlobalAutoUpdateTask();
                }
                this.playerPages.remove(player.getUniqueId());
                this.playerViewingTarget.remove(player.getUniqueId());
                this.playerViewingTargetName.remove(player.getUniqueId());
                this.playerSearchTerms.remove(player.getUniqueId());
            } else {
                this.openGuiPlayers.remove(player.getUniqueId());
                if (this.openGuiPlayers.isEmpty()) {
                    this.cancelGlobalAutoUpdateTask();
                }
            }
        }
    }

    private boolean isTransactionsGUI(String title) {
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        String baseTitle = ColorUtils.stripColors((String)ColorUtils.color(this.transactionsConfig.getString("transactions-gui.title", "&8\u1d1b\u0280\u1d00\u0274\ua731\u1d00\u1d04\u1d1b\u026a\u1d0f\u0274\ua731 (Page %current_page%)").replace("%current_page%", "1")));
        return stripped.startsWith(baseTitle.split(" - ")[0]);
    }

    private void ensureGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            return;
        }
        int updateTicks = this.transactionsConfig.getInt("transactions-gui.auto-update-ticks", 20);
        if (updateTicks <= 0) {
            return;
        }
        this.globalUpdateTaskId = AuctionHouse.getInstance().runTimer(() -> {
            if (this.openGuiPlayers.isEmpty()) {
                this.cancelGlobalAutoUpdateTask();
                return;
            }
            ArrayList<UUID> players = new ArrayList<UUID>(this.openGuiPlayers);
            for (UUID uuid : players) {
                Player p = AuctionHouse.getInstance().getServer().getPlayer(uuid);
                if (p == null || !p.isOnline()) {
                    this.openGuiPlayers.remove(uuid);
                    continue;
                }
                if (p.getOpenInventory() == null) continue;
                if (!this.isTransactionsGUI(p.getOpenInventory().getTitle())) {
                    this.openGuiPlayers.remove(uuid);
                    continue;
                }
                int currentPage = this.playerPages.getOrDefault(uuid, 1);
                UUID targetUUID = this.playerViewingTarget.get(uuid);
                AuctionHouse.getInstance().runForPlayer(p, () -> this.openGUI(p, currentPage, null));
            }
        }, updateTicks, updateTicks);
    }

    private void cancelGlobalAutoUpdateTask() {
        if (this.globalUpdateTaskId != -1) {
            AuctionHouse.getInstance().cancelTask(this.globalUpdateTaskId);
            this.globalUpdateTaskId = -1;
        }
    }

    private ItemStack itemStackFromBase64(String data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        try {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(data));
            BukkitObjectInputStream dataInput = new BukkitObjectInputStream((InputStream)inputStream);
            ItemStack item = (ItemStack)dataInput.readObject();
            dataInput.close();
            return item;
        }
        catch (IOException | ClassNotFoundException e) {
            CoreLog.error("TransactionsGUI", e);
            return null;
        }
    }

    public void closeDatabase() {
        if (this.transactionDataManager != null) {
            this.transactionDataManager.closeConnection();
        }
    }
}

