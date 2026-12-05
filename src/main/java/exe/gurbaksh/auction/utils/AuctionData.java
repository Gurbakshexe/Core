package exe.gurbaksh.auction.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.utils.AuctionItem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class AuctionData {
    private UUID auctionId;
    private UUID sellerUUID;
    private String sellerName;
    private String itemStackBase64;
    private double price;
    private long createTime;
    private long expireTime;

    public AuctionData(AuctionItem auctionItem) {
        this.auctionId = auctionItem.getAuctionId();
        this.sellerUUID = auctionItem.getSellerUUID();
        this.sellerName = auctionItem.getSellerName();
        this.itemStackBase64 = this.itemStackToBase64(auctionItem.getItemStack());
        this.price = auctionItem.getPrice();
        this.createTime = auctionItem.getCreateTime();
        this.expireTime = auctionItem.getExpireTime();
    }

    public AuctionData(UUID auctionId, UUID sellerUUID, String sellerName, String itemStackBase64, double price, long createTime, long expireTime) {
        this.auctionId = auctionId;
        this.sellerUUID = sellerUUID;
        this.sellerName = sellerName;
        this.itemStackBase64 = itemStackBase64;
        this.price = price;
        this.createTime = createTime;
        this.expireTime = expireTime;
    }

    public AuctionItem toAuctionItem() {
        ItemStack itemStack = this.itemStackFromBase64(this.itemStackBase64);
        if (itemStack == null) {
            return null;
        }
        return new AuctionItem(this.auctionId, this.sellerUUID, this.sellerName, itemStack, this.price, this.createTime, this.expireTime);
    }

    private String itemStackToBase64(ItemStack item) {
        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream((OutputStream)outputStream);
            dataOutput.writeObject((Object)item);
            dataOutput.close();
            return Base64Coder.encodeLines(outputStream.toByteArray());
        }
        catch (Exception e) {
            CoreLog.error("AuctionData", e);
            return null;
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
            CoreLog.error("AuctionData", e);
            return null;
        }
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

    public String getItemStackBase64() {
        return this.itemStackBase64;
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
}

