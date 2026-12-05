package exe.gurbaksh.auction.utils;

import java.util.UUID;

public class Transaction {
    private final UUID transactionId;
    private final UUID buyerUUID;
    private final String buyerName;
    private final UUID sellerUUID;
    private final String sellerName;
    private final UUID auctionId;
    private final String itemStackBase64;
    private final String itemName;
    private final int itemAmount;
    private final double price;
    private final double fee;
    private final long transactionTime;
    private final TransactionType type;

    public Transaction(UUID transactionId, UUID buyerUUID, String buyerName, UUID sellerUUID, String sellerName, UUID auctionId, String itemStackBase64, String itemName, int itemAmount, double price, double fee, long transactionTime, TransactionType type) {
        this.transactionId = transactionId;
        this.buyerUUID = buyerUUID;
        this.buyerName = buyerName;
        this.sellerUUID = sellerUUID;
        this.sellerName = sellerName;
        this.auctionId = auctionId;
        this.itemStackBase64 = itemStackBase64;
        this.itemName = itemName;
        this.itemAmount = itemAmount;
        this.price = price;
        this.fee = fee;
        this.transactionTime = transactionTime;
        this.type = type;
    }

    public UUID getTransactionId() {
        return this.transactionId;
    }

    public UUID getBuyerUUID() {
        return this.buyerUUID;
    }

    public String getBuyerName() {
        return this.buyerName;
    }

    public UUID getSellerUUID() {
        return this.sellerUUID;
    }

    public String getSellerName() {
        return this.sellerName;
    }

    public UUID getAuctionId() {
        return this.auctionId;
    }

    public String getItemStackBase64() {
        return this.itemStackBase64;
    }

    public String getItemName() {
        return this.itemName;
    }

    public int getItemAmount() {
        return this.itemAmount;
    }

    public double getPrice() {
        return this.price;
    }

    public double getFee() {
        return this.fee;
    }

    public long getTransactionTime() {
        return this.transactionTime;
    }

    public TransactionType getType() {
        return this.type;
    }

    public String getTimeAgo() {
        long diff = System.currentTimeMillis() - this.transactionTime;
        long seconds = diff / 1000L;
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

    public static enum TransactionType {
        PURCHASE,
        SALE;

    }
}

