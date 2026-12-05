package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.TransactionsGUI;
import exe.gurbaksh.auction.manager.ConfigManager;
import exe.gurbaksh.auction.manager.DataManager;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.manager.LangManager;
import exe.gurbaksh.auction.utils.AuctionItem;
import exe.gurbaksh.auction.utils.PendingPayment;
import exe.gurbaksh.auction.utils.Transaction;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class AuctionManager {
    private final List<AuctionItem> activeAuctions;
    private final Map<UUID, List<AuctionItem>> playerAuctions;
    private final DataManager dataManager;
    private final Set<UUID> processingAuctions = Collections.synchronizedSet(new HashSet());
    private int expireTaskId = -1;
    private final List<PendingPayment> pendingPayments = new ArrayList<PendingPayment>();

    public AuctionManager() {
        this.activeAuctions = new ArrayList<AuctionItem>();
        this.playerAuctions = new HashMap<UUID, List<AuctionItem>>();
        this.dataManager = new DataManager();
        this.loadAuctions();
        this.startExpireCheckTask();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void createAuction(Player player, double price) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        ConfigManager configManager = AuctionHouse.getInstance().getConfigManager();
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType() == Material.AIR) {
            player.sendMessage(lang.getNoItemInHand());
            return;
        }
        if (this.isItemOrShulkerContentBlacklisted(itemInHand, configManager)) {
            String itemName = lang.formatItemName(itemInHand);
            player.sendMessage(lang.getBlacklistedItem(itemName));
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.blacklisted-sound");
            return;
        }
        if (price <= 0.0) {
            player.sendMessage(lang.getInvalidPrice());
            return;
        }
        double minPrice = AuctionHouse.getInstance().getConfigManager().getMinimumPrice();
        double maxPrice = AuctionHouse.getInstance().getConfigManager().getMaximumPrice();
        if (price < minPrice) {
            String formattedMinPrice = this.formatPriceValue(minPrice);
            player.sendMessage(lang.getPriceTooLow(formattedMinPrice));
            return;
        }
        if (maxPrice > 0.0 && price > maxPrice) {
            String formattedMaxPrice = this.formatPriceValue(maxPrice);
            player.sendMessage(lang.getPriceTooHigh(formattedMaxPrice));
            return;
        }
        int maxAuctions = this.getMaxAuctionsForPlayer(player);
        int currentAuctions = this.getPlayerAuctions(player.getUniqueId()).size();
        if (currentAuctions >= maxAuctions) {
            player.sendMessage(lang.getLimitReached(String.valueOf(currentAuctions), String.valueOf(maxAuctions)));
            return;
        }
        AuctionHouse.getInstance().runForPlayer(player, () -> player.getInventory().setItemInMainHand(null));
        int durationHours = AuctionHouse.getInstance().getConfigManager().getAuctionDurationHours();
        AuctionItem auctionItem = new AuctionItem(UUID.randomUUID(), player.getUniqueId(), player.getName(), itemInHand.clone(), price, System.currentTimeMillis(), System.currentTimeMillis() + (long)(durationHours * 60 * 60) * 1000L);
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            this.activeAuctions.add(auctionItem);
            this.playerAuctions.computeIfAbsent(player.getUniqueId(), k -> new ArrayList()).add(auctionItem);
        }
        String formattedPrice = Eco.format(price, true);
        player.sendMessage(lang.getAuctionCreated(formattedPrice));
        String itemDisplayName = lang.formatItemName(itemInHand);
        String broadcastMessage = lang.getChatBroadcast(player.getName(), String.valueOf(itemInHand.getAmount()), itemDisplayName, formattedPrice);
        if (broadcastMessage != null && !broadcastMessage.isEmpty()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.sendMessage(broadcastMessage);
            }
        }
        AuctionHouse.getInstance().getWebhookManager().sendListingWebhook(auctionItem);
        this.saveAllAuctions();
    }

    private boolean isItemOrShulkerContentBlacklisted(ItemStack item, ConfigManager configManager) {
        BlockStateMeta meta;
        if (item == null) {
            return false;
        }
        if (configManager.isBlacklisted(item.getType())) {
            return true;
        }
        if (item.getType().name().contains("SHULKER_BOX") && item.getItemMeta() instanceof BlockStateMeta && (meta = (BlockStateMeta)item.getItemMeta()).getBlockState() instanceof ShulkerBox) {
            ItemStack[] contents;
            ShulkerBox shulker = (ShulkerBox)meta.getBlockState();
            for (ItemStack content : contents = shulker.getInventory().getContents()) {
                if (content == null || content.getType() == Material.AIR || !this.isItemOrShulkerContentBlacklisted(content, configManager)) continue;
                return true;
            }
        }
        return false;
    }

    private String formatPriceValue(double value) {
        if (value >= 1.0E9) {
            return (long)(value / 1.0E9) + "b";
        }
        if (value >= 1000000.0) {
            return (long)(value / 1000000.0) + "m";
        }
        if (value >= 1000.0) {
            return (long)(value / 1000.0) + "k";
        }
        if (value == (double)((long)value)) {
            return String.valueOf((long)value);
        }
        return String.valueOf(value);
    }

    public int getMaxAuctionsForPlayer(Player player) {
        int maxAuctions = 1;
        for (int i = 44; i >= 1; --i) {
            if (!player.hasPermission("auction.limit." + i)) continue;
            maxAuctions = i;
            break;
        }
        return maxAuctions;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    public boolean buyAuction(Player buyer, AuctionItem auctionItem) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        AuctionHouse plugin = AuctionHouse.getInstance();
        if (this.processingAuctions.contains(auctionItem.getAuctionId())) {
            buyer.sendMessage(lang.getAuctionAlreadySold());
            return false;
        }
        this.processingAuctions.add(auctionItem.getAuctionId());
        try {
            boolean withdrawSuccess;
            AuctionItem auctionToBuy = null;
            List<AuctionItem> list = this.activeAuctions;
            // MONITORENTER : list
            for (AuctionItem item2 : this.activeAuctions) {
                if (!item2.getAuctionId().equals(auctionItem.getAuctionId())) continue;
                auctionToBuy = item2;
                break;
            }
            if (auctionToBuy == null) {
                buyer.sendMessage(lang.getAuctionAlreadySold());
                boolean bl = false;
                // MONITOREXIT : list
                return bl;
            }
            // MONITOREXIT : list
            if (auctionToBuy.getSellerUUID().equals(buyer.getUniqueId())) {
                buyer.sendMessage(lang.getOwnAuction());
                boolean bl = false;
                return bl;
            }
            double price = auctionToBuy.getPrice();
            Economy economy = plugin.getEconomy();
            if (!economy.has((OfflinePlayer)buyer, price)) {
                buyer.sendMessage(lang.getNotEnoughMoney());
                boolean bl = false;
                return bl;
            }
            if (!this.hasEnoughInventorySpace(buyer, auctionToBuy.getItemStack())) {
                buyer.sendMessage(lang.getInventoryFull());
                plugin.playConfiguredSound(buyer, "sounds.inventory-full-sound");
                boolean bl = false;
                return bl;
            }
            double feePercentage = plugin.getConfigManager().getFeePercentage();
            double feeAmount = 0.0;
            double sellerAmount = price;
            if (feePercentage > 0.0) {
                feeAmount = price * (feePercentage / 100.0);
                sellerAmount = price - feeAmount;
            }
            if (!(withdrawSuccess = economy.withdrawPlayer((OfflinePlayer)buyer, price).transactionSuccess())) {
                buyer.sendMessage(lang.getNotEnoughMoney());
                boolean bl = false;
                return bl;
            }
            boolean auctionRemoved = false;
            UUID sellerUUID = auctionToBuy.getSellerUUID();
            UUID auctionId = auctionToBuy.getAuctionId();
            ItemStack itemStack = auctionToBuy.getItemStack().clone();
            String sellerName = auctionToBuy.getSellerName();
            List<AuctionItem> list2 = this.activeAuctions;
            // MONITORENTER : list2
            auctionRemoved = this.activeAuctions.removeIf(item -> item.getAuctionId().equals(auctionId));
            if (auctionRemoved) {
                List<AuctionItem> playerAuctionList = this.playerAuctions.get(sellerUUID);
                if (playerAuctionList != null) {
                    playerAuctionList.removeIf(item -> item.getAuctionId().equals(auctionId));
                    if (playerAuctionList.isEmpty()) {
                        this.playerAuctions.remove(sellerUUID);
                    }
                }
                this.saveAllAuctions();
            }
            // MONITOREXIT : list2
            if (!auctionRemoved) {
                economy.depositPlayer((OfflinePlayer)buyer, price);
                buyer.sendMessage(lang.getAuctionAlreadySold());
                boolean bl = false;
                return bl;
            }
            boolean itemAdded = false;
            try {
                HashMap leftover = buyer.getInventory().addItem(new ItemStack[]{itemStack});
                itemAdded = leftover.isEmpty();
                if (!itemAdded) {
                    economy.depositPlayer((OfflinePlayer)buyer, price);
                    List<AuctionItem> list3 = this.activeAuctions;
                    // MONITORENTER : list3
                    AuctionItem newAuction = new AuctionItem(auctionId, sellerUUID, sellerName, itemStack, price, auctionToBuy.getCreateTime(), auctionToBuy.getExpireTime());
                    this.activeAuctions.add(newAuction);
                    this.playerAuctions.computeIfAbsent(sellerUUID, k -> new ArrayList()).add(newAuction);
                    this.saveAllAuctions();
                    // MONITOREXIT : list3
                    buyer.sendMessage(lang.getInventoryFull());
                    plugin.playConfiguredSound(buyer, "sounds.inventory-full-sound");
                    boolean bl = false;
                    return bl;
                }
            }
            catch (Exception e) {
                economy.depositPlayer((OfflinePlayer)buyer, price);
                List<AuctionItem> list4 = this.activeAuctions;
                // MONITORENTER : list4
                AuctionItem newAuction = new AuctionItem(auctionId, sellerUUID, sellerName, itemStack, price, auctionToBuy.getCreateTime(), auctionToBuy.getExpireTime());
                this.activeAuctions.add(newAuction);
                this.playerAuctions.computeIfAbsent(sellerUUID, k -> new ArrayList()).add(newAuction);
                this.saveAllAuctions();
                // MONITOREXIT : list4
                CoreLog.error("AuctionManager", e);
                boolean bl = false;
                return bl;
            }
            String itemDisplayName = lang.formatItemName(itemStack);
            Player seller = plugin.getServer().getPlayer(sellerUUID);
            if (seller != null && seller.isOnline()) {
                economy.depositPlayer((OfflinePlayer)seller, sellerAmount);
                String sellerMessage = lang.getItemSold(buyer.getName(), String.valueOf(itemStack.getAmount()), itemDisplayName, Eco.format(price, true));
                seller.sendMessage(sellerMessage);
            } else {
                this.addPendingPayment(sellerUUID, sellerName, sellerAmount, itemDisplayName, itemStack.getAmount());
            }
            String buyerMessage = lang.getItemBought(String.valueOf(itemStack.getAmount()), itemDisplayName, Eco.format(price, true));
            buyer.sendMessage(buyerMessage);
            try {
                String itemStackBase64 = this.itemStackToBase64(itemStack);
                String itemName = itemStack.getType().toString();
                int itemAmount = itemStack.getAmount();
                Transaction purchaseTransaction = new Transaction(UUID.randomUUID(), buyer.getUniqueId(), buyer.getName(), sellerUUID, sellerName, auctionId, itemStackBase64, itemName, itemAmount, price, feeAmount, System.currentTimeMillis(), Transaction.TransactionType.PURCHASE);
                Transaction saleTransaction = new Transaction(UUID.randomUUID(), buyer.getUniqueId(), buyer.getName(), sellerUUID, sellerName, auctionId, itemStackBase64, itemName, itemAmount, sellerAmount, feeAmount, System.currentTimeMillis(), Transaction.TransactionType.SALE);
                TransactionsGUI transactionsGUI = plugin.getTransactionsGUI();
                if (transactionsGUI != null) {
                    plugin.runAsync(() -> {
                        transactionsGUI.saveTransaction(purchaseTransaction);
                        transactionsGUI.saveTransaction(saleTransaction);
                    });
                }
                plugin.getWebhookManager().sendPurchaseWebhook(purchaseTransaction, auctionToBuy);
            }
            catch (Exception exception) { CoreLog.warn("AuctionManager", exception); }
            boolean bl = true;
            return bl;
        }
        finally {
            this.processingAuctions.remove(auctionItem.getAuctionId());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void addPendingPayment(UUID sellerUUID, String sellerName, double amount, String itemName, int itemAmount) {
        List<PendingPayment> list = this.pendingPayments;
        synchronized (list) {
            this.pendingPayments.add(new PendingPayment(sellerUUID, sellerName, amount, itemName, itemAmount));
            this.saveAllAuctions();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<PendingPayment> getPendingPaymentsForPlayer(UUID playerUUID) {
        ArrayList<PendingPayment> playerPayments = new ArrayList<PendingPayment>();
        List<PendingPayment> list = this.pendingPayments;
        synchronized (list) {
            Iterator<PendingPayment> iterator = this.pendingPayments.iterator();
            while (iterator.hasNext()) {
                PendingPayment payment = iterator.next();
                if (!payment.getSellerUUID().equals(playerUUID)) continue;
                playerPayments.add(payment);
                iterator.remove();
            }
            if (!playerPayments.isEmpty()) {
                this.saveAllAuctions();
            }
        }
        return playerPayments;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<PendingPayment> getPendingPayments() {
        List<PendingPayment> list = this.pendingPayments;
        synchronized (list) {
            return new ArrayList<PendingPayment>(this.pendingPayments);
        }
    }

    private boolean hasEnoughInventorySpace(Player player, ItemStack item) {
        if (item == null) {
            return true;
        }
        PlayerInventory inv = player.getInventory();
        int freeSlots = 0;
        int remaining = item.getAmount();
        int maxStackSize = item.getMaxStackSize();
        for (ItemStack slot : inv.getStorageContents()) {
            if (slot != null && slot.getType() != Material.AIR) continue;
            ++freeSlots;
        }
        if ((double)freeSlots >= Math.ceil((double)remaining / (double)maxStackSize)) {
            return true;
        }
        for (ItemStack slot : inv.getStorageContents()) {
            int spaceInSlot;
            if (remaining <= 0) break;
            if (slot == null || slot.getType() == Material.AIR || !slot.isSimilar(item) || (spaceInSlot = maxStackSize - slot.getAmount()) <= 0) continue;
            remaining -= spaceInSlot;
        }
        return remaining <= 0;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void removeAuction(AuctionItem auctionItem) {
        AuctionHouse.getInstance().getWebhookManager().sendRemoveItemWebhook(auctionItem);
        this.processingAuctions.remove(auctionItem.getAuctionId());
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            this.activeAuctions.removeIf(item -> item.getAuctionId().equals(auctionItem.getAuctionId()));
            List<AuctionItem> playerAuctionList = this.playerAuctions.get(auctionItem.getSellerUUID());
            if (playerAuctionList != null) {
                playerAuctionList.removeIf(item -> item.getAuctionId().equals(auctionItem.getAuctionId()));
                if (playerAuctionList.isEmpty()) {
                    this.playerAuctions.remove(auctionItem.getSellerUUID());
                }
            }
            this.saveAllAuctions();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<AuctionItem> getActiveAuctions() {
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            return new ArrayList<AuctionItem>(this.activeAuctions);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<AuctionItem> getPlayerAuctions(UUID playerUUID) {
        Map<UUID, List<AuctionItem>> map = this.playerAuctions;
        synchronized (map) {
            return new ArrayList<AuctionItem>(this.playerAuctions.getOrDefault(playerUUID, new ArrayList()));
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<AuctionItem> getPlayerAuctions(String playerName) {
        ArrayList<AuctionItem> results = new ArrayList<AuctionItem>();
        if (playerName == null) {
            return results;
        }
        String nameLower = playerName.toLowerCase();
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            for (AuctionItem auction : this.activeAuctions) {
                if (auction.getSellerName() == null || !auction.getSellerName().toLowerCase().equals(nameLower)) continue;
                results.add(auction);
            }
        }
        return results;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<AuctionItem> searchAuctions(String searchTerm) {
        ArrayList<AuctionItem> results = new ArrayList<AuctionItem>();
        if (searchTerm == null) {
            return results;
        }
        String searchLower = searchTerm.toLowerCase();
        String searchLowerUnderscore = searchLower.replace(' ', '_');
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            for (AuctionItem auction : this.activeAuctions) {
                String itemName = auction.getItemStack().getType().toString().toLowerCase();
                String sellerName = auction.getSellerName().toLowerCase();
                if (!itemName.contains(searchLower) && !itemName.contains(searchLowerUnderscore) && !sellerName.contains(searchLower)) continue;
                results.add(auction);
            }
        }
        return results;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void loadAuctions() {
        List<AuctionItem> loadedAuctions = this.dataManager.loadAuctions();
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            this.activeAuctions.clear();
            this.playerAuctions.clear();
            this.processingAuctions.clear();
            for (AuctionItem auction : loadedAuctions) {
                this.playerAuctions.computeIfAbsent(auction.getSellerUUID(), k -> new ArrayList()).add(auction);
                if (auction.isExpired()) continue;
                this.activeAuctions.add(auction);
            }
        }
        List<PendingPayment> loadedPayments = this.dataManager.loadPendingPayments();
        List<PendingPayment> list2 = this.pendingPayments;
        synchronized (list2) {
            this.pendingPayments.clear();
            this.pendingPayments.addAll(loadedPayments);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void saveAllAuctions() {
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            this.dataManager.saveAuctions(this.activeAuctions, this.playerAuctions);
            this.dataManager.savePendingPayments(this.getPendingPayments());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void checkExpiredAuctions() {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        long currentTime = System.currentTimeMillis();
        ArrayList<AuctionItem> expiredAuctions = new ArrayList<AuctionItem>();
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            Iterator<AuctionItem> iterator = this.activeAuctions.iterator();
            while (iterator.hasNext()) {
                AuctionItem auction = iterator.next();
                if (currentTime <= auction.getExpireTime()) continue;
                expiredAuctions.add(auction);
                this.processingAuctions.remove(auction.getAuctionId());
                iterator.remove();
            }
            if (!expiredAuctions.isEmpty()) {
                this.saveAllAuctions();
            }
        }
        for (AuctionItem auction : expiredAuctions) {
            AuctionHouse.getInstance().getWebhookManager().sendRemoveItemWebhook(auction);
            Player seller = AuctionHouse.getInstance().getServer().getPlayer(auction.getSellerUUID());
            if (seller == null || !seller.isOnline()) continue;
            ItemStack itemStack = auction.getItemStack();
            String expireDate = this.formatDate(auction.getExpireTime());
            String itemDisplayName = lang.formatItemName(itemStack);
            AuctionHouse.getInstance().runForPlayer(seller, () -> seller.sendMessage(lang.getExpired(String.valueOf(itemStack.getAmount()), itemDisplayName, expireDate)));
        }
    }

    private String formatDate(long timestamp) {
        Date date = new Date(timestamp);
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        return sdf.format(date);
    }

    private void startExpireCheckTask() {
        int checkInterval = AuctionHouse.getInstance().getConfigManager().getExpireCheckInterval();
        this.expireTaskId = AuctionHouse.getInstance().runTimer(() -> this.checkExpiredAuctions(), (long)checkInterval * 20L, (long)checkInterval * 20L);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean forceRemoveAuction(UUID auctionId, Player staff) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        AuctionItem toRemove = null;
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            for (AuctionItem auction : this.activeAuctions) {
                if (!auction.getAuctionId().equals(auctionId)) continue;
                toRemove = auction;
                break;
            }
        }
        if (toRemove != null) {
            this.processingAuctions.remove(toRemove.getAuctionId());
            Player seller = AuctionHouse.getInstance().getServer().getPlayer(toRemove.getSellerUUID());
            if (seller != null && seller.isOnline()) {
                ItemStack itemStack = toRemove.getItemStack();
                String itemDisplayName = lang.formatItemName(itemStack);
                AuctionHouse.getInstance().runForPlayer(seller, () -> {
                    HashMap leftover = seller.getInventory().addItem(new ItemStack[]{itemStack});
                    if (!leftover.isEmpty()) {
                        seller.getWorld().dropItem(seller.getLocation(), itemStack);
                    }
                    seller.sendMessage(lang.getAdminRemoved(staff.getName(), String.valueOf(itemStack.getAmount()), itemDisplayName, "Today"));
                });
            }
            AuctionHouse.getInstance().getWebhookManager().sendRemoveItemWebhook(toRemove);
            this.removeAuction(toRemove);
            staff.sendMessage(lang.getAdminRemovedInfo());
            return true;
        }
        return false;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void clearAllAuctions(Player staff) {
        ArrayList<AuctionItem> auctionsToClear;
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            auctionsToClear = new ArrayList<AuctionItem>(this.activeAuctions);
            this.processingAuctions.clear();
            this.activeAuctions.clear();
            this.playerAuctions.clear();
            this.saveAllAuctions();
        }
        for (AuctionItem auction : auctionsToClear) {
            AuctionHouse.getInstance().getWebhookManager().sendRemoveItemWebhook(auction);
            Player seller = AuctionHouse.getInstance().getServer().getPlayer(auction.getSellerUUID());
            if (seller == null || !seller.isOnline()) continue;
            ItemStack itemStack = auction.getItemStack();
            String itemDisplayName = lang.formatItemName(itemStack);
            AuctionHouse.getInstance().runForPlayer(seller, () -> {
                HashMap leftover = seller.getInventory().addItem(new ItemStack[]{itemStack});
                if (!leftover.isEmpty()) {
                    seller.getWorld().dropItem(seller.getLocation(), itemStack);
                }
                seller.sendMessage(lang.getAdminCancelled(staff.getName(), String.valueOf(itemStack.getAmount()), itemDisplayName, "Today"));
            });
        }
        staff.sendMessage(lang.getAdminCancelledInfo());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public AuctionItem getAuctionById(UUID auctionId) {
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            for (AuctionItem auction : this.activeAuctions) {
                if (!auction.getAuctionId().equals(auctionId)) continue;
                return auction;
            }
        }
        return null;
    }

    public AuctionItem getPlayerAuctionById(UUID playerUUID, UUID auctionId) {
        List<AuctionItem> playerAuctionList = this.playerAuctions.get(playerUUID);
        if (playerAuctionList != null) {
            for (AuctionItem auction : playerAuctionList) {
                if (!auction.getAuctionId().equals(auctionId)) continue;
                return auction;
            }
        }
        return null;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public List<UUID> getAllPlayerUUIDs() {
        ArrayList<UUID> uuids = new ArrayList<UUID>();
        Map<UUID, List<AuctionItem>> map = this.playerAuctions;
        synchronized (map) {
            uuids.addAll(this.playerAuctions.keySet());
        }
        return uuids;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public int getTotalAuctions() {
        List<AuctionItem> list = this.activeAuctions;
        synchronized (list) {
            return this.activeAuctions.size();
        }
    }

    public int getPlayerAuctionCount(UUID playerUUID) {
        return this.getPlayerAuctions(playerUUID).size();
    }

    private String itemStackToBase64(ItemStack item) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream((OutputStream)outputStream);
            dataOutput.writeObject((Object)item);
            dataOutput.close();
            return Base64Coder.encodeLines(outputStream.toByteArray());
        }
        catch (IOException e) {
            CoreLog.error("AuctionManager", e);
            return null;
        }
    }
}

