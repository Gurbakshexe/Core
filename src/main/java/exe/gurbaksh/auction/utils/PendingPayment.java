package exe.gurbaksh.auction.utils;

import java.util.UUID;

public class PendingPayment {
    private final UUID sellerUUID;
    private final String sellerName;
    private final double amount;
    private final String itemName;
    private final int itemAmount;
    private final long timestamp;

    public PendingPayment(UUID sellerUUID, String sellerName, double amount, String itemName, int itemAmount) {
        this.sellerUUID = sellerUUID;
        this.sellerName = sellerName;
        this.amount = amount;
        this.itemName = itemName;
        this.itemAmount = itemAmount;
        this.timestamp = System.currentTimeMillis();
    }

    public UUID getSellerUUID() {
        return this.sellerUUID;
    }

    public String getSellerName() {
        return this.sellerName;
    }

    public double getAmount() {
        return this.amount;
    }

    public String getItemName() {
        return this.itemName;
    }

    public int getItemAmount() {
        return this.itemAmount;
    }

    public long getTimestamp() {
        return this.timestamp;
    }
}

