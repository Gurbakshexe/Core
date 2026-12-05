package exe.gurbaksh.auction.utils;

import java.util.UUID;
import org.bukkit.inventory.ItemStack;

public class AuctionItem {
    private final UUID auctionId;
    private final UUID sellerUUID;
    private final String sellerName;
    private final ItemStack itemStack;
    private final double price;
    private final long createTime;
    private final long expireTime;

    public AuctionItem(UUID auctionId, UUID sellerUUID, String sellerName, ItemStack itemStack, double price, long createTime, long expireTime) {
        this.auctionId = auctionId;
        this.sellerUUID = sellerUUID;
        this.sellerName = sellerName;
        this.itemStack = itemStack;
        this.price = price;
        this.createTime = createTime;
        this.expireTime = expireTime;
    }

    public UUID getAuctionId() {
        return this.auctionId;
    }

    public UUID getSellerUUID() {
        return this.sellerUUID;
    }

    public String getSellerName() {
        return this.sellerName;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }

    public double getPrice() {
        return this.price;
    }

    public long getCreateTime() {
        return this.createTime;
    }

    public long getExpireTime() {
        return this.expireTime;
    }

    public String getTimeLeft() {
        long timeLeft = this.expireTime - System.currentTimeMillis();
        if (timeLeft <= 0L) {
            return "expired";
        }
        long seconds = timeLeft / 1000L;
        long minutes = seconds / 60L;
        long hours = minutes / 60L;
        long days = hours / 24L;
        StringBuilder timeString = new StringBuilder();
        if (days > 0L) {
            timeString.append(days).append("d ");
        }
        if (hours > 0L) {
            timeString.append(hours % 24L).append("h ");
        }
        if (minutes > 0L) {
            timeString.append(minutes % 60L).append("m ");
        }
        timeString.append(seconds % 60L).append("s");
        return timeString.toString().trim();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > this.expireTime;
    }
}

