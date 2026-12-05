package exe.gurbaksh.order.GUI;

import exe.gurbaksh.core.NumberFormatting;
import exe.gurbaksh.order.GUI.OrderGUI;
import exe.gurbaksh.order.Order;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;

public class OrderChatListener
implements Listener {
    private final Order plugin;
    private final OrderGUI orderGUI;
    private final Map<UUID, String> awaitingInput;

    public OrderChatListener(Order plugin, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.orderGUI = orderGUI;
        this.awaitingInput = new HashMap<UUID, String>();
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        Map<String, Object> playerData = this.orderGUI.getPlayerNewOrderData(player);
        if (!playerData.containsKey("awaiting_input")) {
            return;
        }
        boolean useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", true);
        if (!useChatAPI) {
            return;
        }
        String inputType = (String)playerData.get("awaiting_input");
        String message = event.getMessage().trim();
        if (message.equalsIgnoreCase("cancel")) {
            event.setCancelled(true);
            playerData.remove("awaiting_input");
            this.orderGUI.getNewOrderData().put(playerId, playerData);
            this.plugin.getLangManager().sendMessage(player, "chat-input-cancel");
            this.plugin.getSoundManager().playSound(player, "error");
            if (this.plugin.isFolia()) {
                player.getScheduler().run((Plugin)this.plugin, task -> this.orderGUI.openNewOrderGUI(player), null);
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.orderGUI.openNewOrderGUI(player));
            }
            return;
        }
        try {
            long value = this.parseAbbreviatedNumber(message);
            if (value < 0L) {
                event.setCancelled(true);
                HashMap<String, String> placeholders = new HashMap<String, String>();
                if (inputType.equals("amount")) {
                    placeholders.put("%type%", "amount");
                } else if (inputType.equals("price")) {
                    placeholders.put("%type%", "price");
                }
                this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
                this.plugin.getSoundManager().playSound(player, "error");
                return;
            }
            if (inputType.equals("amount")) {
                int min = this.plugin.getOrderManager().getMinItemPerOrder();
                int max = this.plugin.getOrderManager().getMaxItemPerOrder();
                if (value < (long)min) {
                    event.setCancelled(true);
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("%min%", String.valueOf(min));
                    this.plugin.getLangManager().sendMessage(player, "amount-too-low", placeholders);
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
                if (max != -1 && value > (long)max) {
                    event.setCancelled(true);
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("%max%", String.valueOf(max));
                    this.plugin.getLangManager().sendMessage(player, "amount-too-high", placeholders);
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
                playerData.put("amount", (int)value);
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%amount%", this.formatNumber(value));
                this.plugin.getLangManager().sendMessage(player, "amount-set", placeholders);
                this.plugin.getSoundManager().playSound(player, "gui-click");
            } else if (inputType.equals("price")) {
                int min = this.plugin.getOrderManager().getMinPricePerItem();
                int max = this.plugin.getOrderManager().getMaxPricePerItem();
                if (value < (long)min) {
                    event.setCancelled(true);
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("%min%", String.valueOf(min));
                    this.plugin.getLangManager().sendMessage(player, "price-too-low", placeholders);
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
                if (max != -1 && value > (long)max) {
                    event.setCancelled(true);
                    HashMap<String, String> placeholders = new HashMap<String, String>();
                    placeholders.put("%max%", String.valueOf(max));
                    this.plugin.getLangManager().sendMessage(player, "price-too-high", placeholders);
                    this.plugin.getSoundManager().playSound(player, "error");
                    return;
                }
                playerData.put("pricePerItem", value);
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("%price%", this.formatNumber(value));
                this.plugin.getLangManager().sendMessage(player, "price-set", placeholders);
                this.plugin.getSoundManager().playSound(player, "gui-click");
            }
            playerData.remove("awaiting_input");
            this.orderGUI.getNewOrderData().put(playerId, playerData);
            if (this.plugin.isFolia()) {
                player.getScheduler().run((Plugin)this.plugin, task -> this.orderGUI.openNewOrderGUI(player), null);
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.orderGUI.openNewOrderGUI(player));
            }
            event.setCancelled(true);
        }
        catch (NumberFormatException e) {
            event.setCancelled(true);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            if (inputType.equals("amount")) {
                placeholders.put("%type%", "amount");
            } else if (inputType.equals("price")) {
                placeholders.put("%type%", "price");
            }
            this.plugin.getLangManager().sendMessage(player, "chat-input", placeholders);
            this.plugin.getSoundManager().playSound(player, "error");
        }
    }

    private long parseAbbreviatedNumber(String input) {
        if (input == null || input.isEmpty()) {
            return -1L;
        }
        input = input.trim().toLowerCase();
        char lastChar = (input = input.replace(",", "")).charAt(input.length() - 1);
        if (Character.isLetter(lastChar)) {
            String numberPart = input.substring(0, input.length() - 1);
            char suffix = lastChar;
            try {
                double value = Double.parseDouble(numberPart);
                switch (suffix) {
                    case 'k': {
                        return (long)(value * 1000.0);
                    }
                    case 'm': {
                        return (long)(value * 1000000.0);
                    }
                    case 'b': {
                        return (long)(value * 1.0E9);
                    }
                    case 't': {
                        return (long)(value * 1.0E12);
                    }
                }
                return -1L;
            }
            catch (NumberFormatException e) {
                return -1L;
            }
        }
        try {
            return Long.parseLong(input);
        }
        catch (NumberFormatException e) {
            return -1L;
        }
    }

    private String formatNumber(long number) {
        if (number >= 1000000000000L) {
            double result = (double)number / 1.0E12;
            return NumberFormatting.stringFormat("%.2fT", new Object[]{result});
        }
        if (number >= 1000000000L) {
            double result = (double)number / 1.0E9;
            return NumberFormatting.stringFormat("%.2fB", new Object[]{result});
        }
        if (number >= 1000000L) {
            double result = (double)number / 1000000.0;
            return NumberFormatting.stringFormat("%.2fM", new Object[]{result});
        }
        if (number >= 1000L) {
            double result = (double)number / 1000.0;
            return NumberFormatting.stringFormat("%.2fK", new Object[]{result});
        }
        return String.valueOf(number);
    }
}

