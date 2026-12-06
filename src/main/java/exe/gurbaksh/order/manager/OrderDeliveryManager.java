package exe.gurbaksh.order.manager;

import exe.gurbaksh.order.manager.OrderItem;
import exe.gurbaksh.order.manager.OrderManager;
import exe.gurbaksh.order.Order;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class OrderDeliveryManager {
    private final Order plugin;
    private final OrderManager orderManager;
    private final Economy economy;

    public OrderDeliveryManager(Order plugin, OrderManager orderManager) {
        this.plugin = plugin;
        this.orderManager = orderManager;
        this.economy = orderManager.getEconomy();
    }

    public DeliveryResult deliverItems(Player player, OrderItem order, int amount, List<ItemStack> itemsFromGUI) {
        Player creator;
        if (amount <= 0) {
            return new DeliveryResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("error"));
        }
        if (order.isExpired()) {
            return new DeliveryResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("expired"));
        }
        if (!order.isActive()) {
            return new DeliveryResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("order-not-available"));
        }
        int remainingAmount = order.getRemainingAmount();
        if (amount > remainingAmount) {
            return new DeliveryResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("too-many-items"));
        }
        order.addDeliveredAmount(amount);
        this.orderManager.updateOrderItem(order);
        double reward = (double)amount * order.getPricePerItem();
        if (this.economy != null) {
            this.economy.depositPlayer((OfflinePlayer)player, reward);
            HashMap<String, String> rewardPlaceholders = new HashMap<String, String>();
            rewardPlaceholders.put("%reward%", this.orderManager.formatCurrency(reward));
            this.plugin.getLangManager().sendMessage(player, "reward-messages", rewardPlaceholders);
        }
        this.notifyOrderCreator(order, player.getName(), amount, reward);
        if (order.isFullyDelivered() && order.getCreator() != null && (creator = Bukkit.getPlayer((UUID)order.getCreator())) != null && creator.isOnline()) {
            this.plugin.getLangManager().sendMessage(creator, "order-finished");
        }
        return new DeliveryResult(true, "");
    }

    public PaymentResult makePayment(Player player, OrderItem order, double amount) {
        Player creator;
        if (amount <= 0.0) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("error"));
        }
        if (order.isExpired()) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("expired"));
        }
        if (!order.isActive()) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("order-not-available"));
        }
        double remainingPayment = order.getRemainingPayment();
        if (amount > remainingPayment) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("error"));
        }
        if (this.economy == null) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("error"));
        }
        if (!this.economy.has((OfflinePlayer)player, amount)) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("no-money"));
        }
        if (!this.economy.withdrawPlayer((OfflinePlayer)player, amount).transactionSuccess()) {
            return new PaymentResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("no-money"));
        }
        order.addPaidAmount(amount);
        this.orderManager.updateOrderItem(order);
        if (order.getCreator() != null && (creator = Bukkit.getPlayer((UUID)order.getCreator())) != null && creator.isOnline()) {
            this.economy.depositPlayer((OfflinePlayer)creator, amount);
        }
        return new PaymentResult(true, "");
    }

    public CancelResult cancelOrder(Player player, OrderItem order) {
        Player creator;
        if (!player.getUniqueId().equals(order.getCreator()) && !player.hasPermission("order.admin")) {
            return new CancelResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("no-permission"));
        }
        if (order.isExpired()) {
            return new CancelResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("expired"));
        }
        if (!order.isActive()) {
            return new CancelResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("order-not-available"));
        }
        if (order.getAvailableToCollect() > 0) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("%amount%", String.valueOf(order.getAvailableToCollect()));
            return new CancelResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("cannot-cancel-items-to-collect", placeholders));
        }
        if (order.getDeliveredAmount() > 0) {
            return new CancelResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("error"));
        }
        double paidAmount = order.getPaidAmount();
        if (paidAmount > 0.0 && this.economy != null && order.getCreator() != null && (creator = Bukkit.getPlayer((UUID)order.getCreator())) != null && creator.isOnline()) {
            this.economy.depositPlayer((OfflinePlayer)creator, paidAmount);
            HashMap<String, String> refundPlaceholders = new HashMap<String, String>();
            refundPlaceholders.put("%amount%", this.orderManager.formatCurrency(paidAmount));
            this.plugin.getLangManager().sendMessage(player, "refund-success", refundPlaceholders);
        }
        order.setActive(false);
        this.orderManager.updateOrderItem(order);
        return new CancelResult(true, this.plugin.getLangManager().getMessageWithoutPrefix("order-cancelled-success"));
    }

    public CollectResult collectItems(Player player, OrderItem order) {
        int stackSize;
        if (!player.getUniqueId().equals(order.getCreator()) && !player.hasPermission("order.admin")) {
            return new CollectResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("no-permission"));
        }
        int deliveredAmount = order.getDeliveredAmount();
        if (deliveredAmount <= 0) {
            return new CollectResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("no-items-to-collect"));
        }
        int freeSlots = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) continue;
            ++freeSlots;
        }
        int neededSlots = (int)Math.ceil((double)deliveredAmount / 64.0);
        if (freeSlots < neededSlots) {
            return new CollectResult(false, this.plugin.getLangManager().getMessageWithoutPrefix("inventory-full"));
        }
        Material material = order.getMaterial();
        for (int remaining = deliveredAmount; remaining > 0; remaining -= stackSize) {
            stackSize = Math.min(remaining, 64);
            player.getInventory().addItem(new ItemStack[]{new ItemStack(material, stackSize)});
        }
        order.setDeliveredAmount(0);
        this.orderManager.updateOrderItem(order);
        HashMap<String, String> collectPlaceholders = new HashMap<String, String>();
        collectPlaceholders.put("%amount%", String.valueOf(deliveredAmount));
        collectPlaceholders.put("%item%", this.getItemName(order));
        this.plugin.getLangManager().sendMessage(player, "items-collected", collectPlaceholders);
        return new CollectResult(true, "");
    }

    private void notifyOrderCreator(OrderItem order, String delivererName, int amount, double reward) {
        Player creator;
        if (order.getCreator() != null && (creator = Bukkit.getPlayer((UUID)order.getCreator())) != null && creator.isOnline()) {
            HashMap<String, String> deliveredPlaceholders = new HashMap<String, String>();
            deliveredPlaceholders.put("%player%", delivererName);
            deliveredPlaceholders.put("%amount%", String.valueOf(amount));
            deliveredPlaceholders.put("%item%", this.getItemName(order));
            this.plugin.getLangManager().sendMessage(creator, "delivered-user", deliveredPlaceholders);
        }
    }

    private String getItemName(OrderItem order) {
        return order.isSpecialItem() ? order.getName() : this.formatMaterialName(order.getMaterial().name());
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

    public static class DeliveryResult {
        private final boolean success;
        private final String message;

        public DeliveryResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return this.success;
        }

        public String getMessage() {
            return this.message;
        }
    }

    public static class PaymentResult {
        private final boolean success;
        private final String message;

        public PaymentResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return this.success;
        }

        public String getMessage() {
            return this.message;
        }
    }

    public static class CancelResult {
        private final boolean success;
        private final String message;

        public CancelResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return this.success;
        }

        public String getMessage() {
            return this.message;
        }
    }

    public static class CollectResult {
        private final boolean success;
        private final String message;

        public CollectResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return this.success;
        }

        public String getMessage() {
            return this.message;
        }
    }
}

