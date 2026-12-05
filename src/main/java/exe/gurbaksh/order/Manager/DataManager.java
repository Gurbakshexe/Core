package exe.gurbaksh.order.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.order.Manager.OrderItem;
import exe.gurbaksh.order.Order;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class DataManager {
    private final Order plugin;
    private File ordersFile;
    private FileConfiguration ordersConfig;

    public DataManager(Order plugin) {
        this.plugin = plugin;
        this.initialize();
    }

    private void initialize() {
        this.ordersFile = new File(this.plugin.getDataFolder(), "Data/orders.yml");
        if (!this.ordersFile.exists()) {
            try {
                this.plugin.getDataFolder().mkdirs();
                this.ordersFile.createNewFile();
            }
            catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
        }
        this.ordersConfig = YamlConfiguration.loadConfiguration((File)this.ordersFile);
    }

    private void saveConfig() {
        try {
            this.ordersConfig.save(this.ordersFile);
        }
        catch (IOException iOException) { CoreLog.warn("DataManager", iOException); }
    }

    public void saveOrder(OrderItem order) {
        if (order.getOrderUuid() == null) {
            order.setOrderUuid(UUID.randomUUID());
        }
        String orderUuid = order.getOrderUuid().toString();
        String path = orderUuid + ".";
        this.ordersConfig.set(path + "cancel", (Object)(!order.isActive() ? 1 : 0));
        this.ordersConfig.set(path + "owner-id", (Object)order.getCreator().toString());
        this.ordersConfig.set(path + "price", (Object)order.getPricePerItem());
        this.ordersConfig.set(path + "request-amount", (Object)order.getRequestedAmount());
        this.ordersConfig.set(path + "delivered-amount", (Object)order.getDeliveredAmount());
        this.ordersConfig.set(path + "amount-to-be-collected", (Object)order.getAvailableToCollect());
        this.ordersConfig.set(path + "economy-name", (Object)"Vault");
        this.ordersConfig.set(path + "expire-time", (Object)order.getExpireDate().getTime());
        this.ordersConfig.set(path + "deletion-time", (Object)order.getDeletionDate().getTime());
        this.ordersConfig.set(path + "item-id", (Object)order.getItemId());
        String requirementPath = path + "requirement.";
        if (order.isSpecialItem()) {
            this.ordersConfig.set(requirementPath + "type", (Object)order.getItemType());
            if (order.getItemType().equals("ENCHANTED_BOOK")) {
                this.ordersConfig.set(requirementPath + "enchantment", (Object)order.getSubType());
            } else if (order.getItemType().equals("POTION") || order.getItemType().equals("TIPPED_ARROW")) {
                this.ordersConfig.set(requirementPath + "effect", (Object)order.getSubType());
            }
        } else {
            this.ordersConfig.set(requirementPath + "type", (Object)"NORMAL_ITEM");
        }
        this.saveConfig();
    }

    public void updateOrder(OrderItem order) {
        if (order.getOrderUuid() == null) {
            this.saveOrder(order);
            return;
        }
        String orderUuid = order.getOrderUuid().toString();
        if (!this.ordersConfig.contains(orderUuid)) {
            this.saveOrder(order);
            return;
        }
        String path = orderUuid + ".";
        this.ordersConfig.set(path + "cancel", (Object)(!order.isActive() ? 1 : 0));
        this.ordersConfig.set(path + "owner-id", (Object)order.getCreator().toString());
        this.ordersConfig.set(path + "price", (Object)order.getPricePerItem());
        this.ordersConfig.set(path + "request-amount", (Object)order.getRequestedAmount());
        this.ordersConfig.set(path + "delivered-amount", (Object)order.getDeliveredAmount());
        this.ordersConfig.set(path + "amount-to-be-collected", (Object)order.getAvailableToCollect());
        this.ordersConfig.set(path + "expire-time", (Object)order.getExpireDate().getTime());
        this.ordersConfig.set(path + "deletion-time", (Object)order.getDeletionDate().getTime());
        this.ordersConfig.set(path + "item-id", (Object)order.getItemId());
        this.saveConfig();
    }

    public void deleteOrderByUuid(UUID orderUuid) {
        if (orderUuid == null) {
            return;
        }
        this.ordersConfig.set(orderUuid.toString(), null);
        this.saveConfig();
    }

    public List<OrderItem> loadAllOrders() {
        ArrayList<OrderItem> orders = new ArrayList<OrderItem>();
        for (String key : this.ordersConfig.getKeys(false)) {
            if (key.length() != 36) continue;
            try {
                OrderItem orderItem;
                Material material;
                String ownerIdStr;
                UUID orderUuid = UUID.fromString(key);
                String path = key + ".";
                boolean isCancelled = this.ordersConfig.getBoolean(path + "cancel", false);
                if (isCancelled || (ownerIdStr = this.ordersConfig.getString(path + "owner-id")) == null) continue;
                UUID ownerId = UUID.fromString(ownerIdStr);
                double price = this.ordersConfig.getDouble(path + "price");
                int requestAmount = this.ordersConfig.getInt(path + "request-amount");
                int deliveredAmount = this.ordersConfig.getInt(path + "delivered-amount", 0);
                int amountToBeCollected = this.ordersConfig.getInt(path + "amount-to-be-collected", 0);
                long expireTime = this.ordersConfig.getLong(path + "expire-time", System.currentTimeMillis() + 86400000L);
                long deletionTime = this.ordersConfig.getLong(path + "deletion-time", expireTime + 86400000L);
                String requirementPath = path + "requirement.";
                String requirementType = this.ordersConfig.getString(requirementPath + "type");
                if (requirementType == null) continue;
                if (requirementType.equals("ENCHANTED_BOOK") || requirementType.equals("POTION") || requirementType.equals("TIPPED_ARROW")) {
                    String subType = null;
                    subType = requirementType.equals("ENCHANTED_BOOK") ? this.ordersConfig.getString(requirementPath + "enchantment") : this.ordersConfig.getString(requirementPath + "effect");
                    material = Material.STONE;
                    if (requirementType.equals("ENCHANTED_BOOK")) {
                        material = Material.ENCHANTED_BOOK;
                    } else if (requirementType.equals("POTION")) {
                        material = Material.POTION;
                    } else if (requirementType.equals("TIPPED_ARROW")) {
                        material = Material.TIPPED_ARROW;
                    }
                    orderItem = new OrderItem(requirementType + " " + subType, Arrays.asList("Special Item"), price, material, requirementType + "_" + subType, new ArrayList<String>(), ownerId, requirementType, subType, requestAmount);
                } else {
                    if (requirementType.equals("NORMAL_ITEM")) {
                        String itemId = this.ordersConfig.getString(path + "item-id");
                        if (itemId == null) continue;
                        try {
                            material = Material.valueOf((String)itemId.toUpperCase());
                            orderItem = new OrderItem(this.formatMaterialName(itemId), Arrays.asList("Normal Item"), price, material, itemId, new ArrayList<String>(), ownerId, requestAmount);
                        }
                        catch (IllegalArgumentException e) {
                            continue;
                        }
                    } else {
                        try {
                            material = Material.valueOf((String)requirementType);
                            orderItem = new OrderItem(this.formatMaterialName(requirementType), Arrays.asList("Normal Item"), price, material, requirementType, new ArrayList<String>(), ownerId, requestAmount);
                        }
                        catch (IllegalArgumentException e) {
                            continue;
                        }
                    }
                }
                orderItem.setOrderUuid(orderUuid);
                orderItem.setDeliveredAmount(deliveredAmount);
                int collectedAmount = deliveredAmount - amountToBeCollected;
                orderItem.setCollectedAmount(collectedAmount);
                orderItem.setActive(!isCancelled);
                orderItem.setExpireDate(new Date(expireTime));
                orderItem.setDeletionDate(new Date(deletionTime));
                orderItem.setDeliveryTime(this.plugin.getConfig().getInt("expire-time-seconds", 604800) / 3600);
                orderItem.setPaidAmount((double)requestAmount * price);
                orders.add(orderItem);
            }
            catch (Exception exception) { CoreLog.warn("DataManager", exception); }
        }
        return orders;
    }

    public OrderItem getOrderByUuid(UUID orderUuid) {
        if (orderUuid == null) {
            return null;
        }
        String key = orderUuid.toString();
        if (!this.ordersConfig.contains(key)) {
            return null;
        }
        try {
            OrderItem orderItem;
            String path = key + ".";
            boolean isCancelled = this.ordersConfig.getBoolean(path + "cancel", false);
            if (isCancelled) {
                return null;
            }
            String ownerIdStr = this.ordersConfig.getString(path + "owner-id");
            if (ownerIdStr == null) {
                return null;
            }
            UUID ownerId = UUID.fromString(ownerIdStr);
            double price = this.ordersConfig.getDouble(path + "price");
            int requestAmount = this.ordersConfig.getInt(path + "request-amount");
            int deliveredAmount = this.ordersConfig.getInt(path + "delivered-amount", 0);
            int amountToBeCollected = this.ordersConfig.getInt(path + "amount-to-be-collected", 0);
            long expireTime = this.ordersConfig.getLong(path + "expire-time", System.currentTimeMillis() + 86400000L);
            long deletionTime = this.ordersConfig.getLong(path + "deletion-time", expireTime + 86400000L);
            String requirementPath = path + "requirement.";
            String requirementType = this.ordersConfig.getString(requirementPath + "type");
            if (requirementType == null) {
                return null;
            }
            if (requirementType.equals("ENCHANTED_BOOK") || requirementType.equals("POTION") || requirementType.equals("TIPPED_ARROW")) {
                String subType = null;
                subType = requirementType.equals("ENCHANTED_BOOK") ? this.ordersConfig.getString(requirementPath + "enchantment") : this.ordersConfig.getString(requirementPath + "effect");
                Material material = Material.STONE;
                if (requirementType.equals("ENCHANTED_BOOK")) {
                    material = Material.ENCHANTED_BOOK;
                } else if (requirementType.equals("POTION")) {
                    material = Material.POTION;
                } else if (requirementType.equals("TIPPED_ARROW")) {
                    material = Material.TIPPED_ARROW;
                }
                orderItem = new OrderItem(requirementType + " " + subType, Arrays.asList("Special Item"), price, material, requirementType + "_" + subType, new ArrayList<String>(), ownerId, requirementType, subType, requestAmount);
            } else {
                if (requirementType.equals("NORMAL_ITEM")) {
                    String itemId = this.ordersConfig.getString(path + "item-id");
                    if (itemId == null) {
                        return null;
                    }
                    try {
                        Material material = Material.valueOf((String)itemId.toUpperCase());
                        orderItem = new OrderItem(this.formatMaterialName(itemId), Arrays.asList("Normal Item"), price, material, itemId, new ArrayList<String>(), ownerId, requestAmount);
                    }
                    catch (IllegalArgumentException e) {
                        return null;
                    }
                }
                try {
                    Material material = Material.valueOf((String)requirementType);
                    orderItem = new OrderItem(this.formatMaterialName(requirementType), Arrays.asList("Normal Item"), price, material, requirementType, new ArrayList<String>(), ownerId, requestAmount);
                }
                catch (IllegalArgumentException e) {
                    return null;
                }
            }
            orderItem.setOrderUuid(orderUuid);
            orderItem.setDeliveredAmount(deliveredAmount);
            orderItem.setCollectedAmount(deliveredAmount - amountToBeCollected);
            orderItem.setActive(true);
            orderItem.setExpireDate(new Date(expireTime));
            orderItem.setDeletionDate(new Date(deletionTime));
            orderItem.setDeliveryTime(this.plugin.getConfig().getInt("expire-time-seconds", 604800) / 3600);
            orderItem.setPaidAmount((double)requestAmount * price);
            return orderItem;
        }
        catch (Exception e) {
            return null;
        }
    }

    public List<OrderItem> getOrdersByOwner(UUID ownerId) {
        ArrayList<OrderItem> result = new ArrayList<OrderItem>();
        for (OrderItem order : this.loadAllOrders()) {
            if (order.getCreator() == null || !order.getCreator().equals(ownerId)) continue;
            result.add(order);
        }
        return result;
    }

    public int getTotalOrderCount() {
        return this.loadAllOrders().size();
    }

    public double getTotalOrderValue() {
        double total = 0.0;
        for (OrderItem order : this.loadAllOrders()) {
            if (!order.isActive()) continue;
            total += order.getPricePerItem() * (double)order.getRequestedAmount();
        }
        return total;
    }

    private String formatMaterialName(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    public void close() {
        this.saveConfig();
    }
}

