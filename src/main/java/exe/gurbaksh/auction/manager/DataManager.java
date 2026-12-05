package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.utils.AuctionData;
import exe.gurbaksh.auction.utils.AuctionItem;
import exe.gurbaksh.auction.utils.PendingPayment;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
    private File dataFile;
    private FileConfiguration dataConfig;

    public DataManager() {
        this.setupDataFile();
    }

    private void setupDataFile() {
        this.dataFile = new File(AuctionHouse.getInstance().getDataFolder(), "ah.data");
        if (!this.dataFile.exists()) {
            try {
                this.dataFile.createNewFile();
            }
            catch (IOException e) {
                CoreLog.error("DataManager", e);
            }
        }
        this.dataConfig = YamlConfiguration.loadConfiguration((File)this.dataFile);
    }

    public void saveAuctions(List<AuctionItem> activeAuctions, Map<UUID, List<AuctionItem>> playerAuctions) {
        try {
            for (Object key : this.dataConfig.getKeys(false)) {
                this.dataConfig.set((String)key, null);
            }
            int activeIndex = 0;
            for (AuctionItem auction : activeAuctions) {
                AuctionData auctionData = new AuctionData(auction);
                String path = "active." + activeIndex;
                this.saveAuctionToPath(path, auctionData);
                ++activeIndex;
            }
            int playerIndex = 0;
            for (Map.Entry<UUID, List<AuctionItem>> entry : playerAuctions.entrySet()) {
                for (AuctionItem auction : entry.getValue()) {
                    AuctionData auctionData = new AuctionData(auction);
                    String path = "player." + playerIndex;
                    this.saveAuctionToPath(path, auctionData);
                    ++playerIndex;
                }
            }
            this.dataConfig.save(this.dataFile);
        }
        catch (IOException e) {
            CoreLog.error("DataManager", e);
        }
    }

    private void saveAuctionToPath(String path, AuctionData auctionData) {
        this.dataConfig.set(path + ".auctionId", (Object)auctionData.getAuctionId().toString());
        this.dataConfig.set(path + ".sellerUUID", (Object)auctionData.getSellerUUID().toString());
        this.dataConfig.set(path + ".sellerName", (Object)auctionData.getSellerName());
        this.dataConfig.set(path + ".itemStackBase64", (Object)auctionData.getItemStackBase64());
        this.dataConfig.set(path + ".price", (Object)auctionData.getPrice());
        this.dataConfig.set(path + ".createTime", (Object)auctionData.getCreateTime());
        this.dataConfig.set(path + ".expireTime", (Object)auctionData.getExpireTime());
    }

    public List<AuctionItem> loadAuctions() {
        AuctionItem auction;
        HashSet<UUID> loadedAuctionIds = new HashSet<UUID>();
        ArrayList<AuctionItem> auctions = new ArrayList<AuctionItem>();
        if (this.dataConfig.contains("active")) {
            for (String key : this.dataConfig.getConfigurationSection("active").getKeys(false)) {
                auction = this.loadAuctionFromPath("active." + key);
                if (auction == null || loadedAuctionIds.contains(auction.getAuctionId())) continue;
                auctions.add(auction);
                loadedAuctionIds.add(auction.getAuctionId());
            }
        }
        if (this.dataConfig.contains("player")) {
            for (String key : this.dataConfig.getConfigurationSection("player").getKeys(false)) {
                auction = this.loadAuctionFromPath("player." + key);
                if (auction == null || loadedAuctionIds.contains(auction.getAuctionId())) continue;
                auctions.add(auction);
                loadedAuctionIds.add(auction.getAuctionId());
            }
        }
        return auctions;
    }

    private AuctionItem loadAuctionFromPath(String path) {
        try {
            UUID auctionId = UUID.fromString(this.dataConfig.getString(path + ".auctionId"));
            UUID sellerUUID = UUID.fromString(this.dataConfig.getString(path + ".sellerUUID"));
            String sellerName = this.dataConfig.getString(path + ".sellerName");
            String itemStackBase64 = this.dataConfig.getString(path + ".itemStackBase64");
            double price = this.dataConfig.getDouble(path + ".price");
            long createTime = this.dataConfig.getLong(path + ".createTime");
            long expireTime = this.dataConfig.getLong(path + ".expireTime");
            AuctionData auctionData = new AuctionData(auctionId, sellerUUID, sellerName, itemStackBase64, price, createTime, expireTime);
            return auctionData.toAuctionItem();
        }
        catch (Exception e) {
            CoreLog.error("DataManager", e);
            return null;
        }
    }

    public void savePendingPayments(List<PendingPayment> pendingPayments) {
        try {
            this.dataConfig.set("pendingPayments", null);
            int index = 0;
            for (PendingPayment payment : pendingPayments) {
                String path = "pendingPayments." + index;
                this.dataConfig.set(path + ".sellerUUID", (Object)payment.getSellerUUID().toString());
                this.dataConfig.set(path + ".sellerName", (Object)payment.getSellerName());
                this.dataConfig.set(path + ".amount", (Object)payment.getAmount());
                this.dataConfig.set(path + ".itemName", (Object)payment.getItemName());
                this.dataConfig.set(path + ".itemAmount", (Object)payment.getItemAmount());
                this.dataConfig.set(path + ".timestamp", (Object)payment.getTimestamp());
                ++index;
            }
            this.dataConfig.save(this.dataFile);
        }
        catch (IOException e) {
            CoreLog.error("DataManager", e);
        }
    }

    public List<PendingPayment> loadPendingPayments() {
        ArrayList<PendingPayment> payments = new ArrayList<PendingPayment>();
        if (!this.dataConfig.contains("pendingPayments")) {
            return payments;
        }
        for (String key : this.dataConfig.getConfigurationSection("pendingPayments").getKeys(false)) {
            String path = "pendingPayments." + key;
            try {
                UUID sellerUUID = UUID.fromString(this.dataConfig.getString(path + ".sellerUUID"));
                String sellerName = this.dataConfig.getString(path + ".sellerName");
                double amount = this.dataConfig.getDouble(path + ".amount");
                String itemName = this.dataConfig.getString(path + ".itemName");
                int itemAmount = this.dataConfig.getInt(path + ".itemAmount");
                payments.add(new PendingPayment(sellerUUID, sellerName, amount, itemName, itemAmount));
            }
            catch (Exception e) {
                CoreLog.error("DataManager", e);
            }
        }
        return payments;
    }

    public void reloadData() {
        this.dataConfig = YamlConfiguration.loadConfiguration((File)this.dataFile);
    }
}

