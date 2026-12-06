package exe.gurbaksh.order.commands;

import exe.gurbaksh.order.gui.OrderGUI;
import exe.gurbaksh.order.manager.OrderItem;
import exe.gurbaksh.order.Order;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class OrderCommand
implements CommandExecutor,
TabCompleter {
    private final Order plugin;
    private final OrderGUI orderGUI;

    public OrderCommand(Order plugin, OrderGUI orderGUI) {
        this.plugin = plugin;
        this.orderGUI = orderGUI;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.plugin.getLangManager().getMessage("only-players"));
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("order.use")) {
            this.plugin.getLangManager().sendMessage(player, "no-permission");
            this.plugin.getSoundManager().playSound(player, "error");
            return true;
        }
        if (args.length == 0) {
            this.orderGUI.openOrderGUI(player, 1);
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("search")) {
            if (args.length < 2) {
                return true;
            }
            StringBuilder searchBuilder = new StringBuilder();
            for (int i = 1; i < args.length; ++i) {
                if (i > 1) {
                    searchBuilder.append(" ");
                }
                searchBuilder.append(args[i]);
            }
            String searchTerm = searchBuilder.toString();
            this.orderGUI.openOrderGUI(player, 1, searchTerm);
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (player.hasPermission("order.admin")) {
                this.plugin.reloadAll();
                this.plugin.getSoundManager().playSound(player, "reload");
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUIS!\u001b[0m");
                this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded items.yml!\u001b[0m");
                this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                this.plugin.getLangManager().sendMessage(player, "plugin-reloaded");
            } else {
                this.plugin.getLangManager().sendMessage(player, "no-permission");
                this.plugin.getSoundManager().playSound(player, "error");
            }
            return true;
        }
        if (player.hasPermission("order.admin")) {
            this.plugin.getLangManager().sendMultilineMessage(player, "command-usage-admin");
        } else {
            this.plugin.getLangManager().sendMultilineMessage(player, "command-usage");
        }
        this.plugin.getSoundManager().playSound(player, "error");
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String partial;
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            partial = args[0].toLowerCase();
            if ("search".startsWith(partial)) {
                completions.add("search");
            }
            if (sender.hasPermission("order.admin") && "reload".startsWith(partial)) {
                completions.add("reload");
            }
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("search")) {
            partial = args[args.length - 1].toLowerCase();
            HashSet<String> materials = new HashSet<String>();
            for (OrderItem order : this.plugin.getOrderManager().getActiveOrders()) {
                String materialName = order.getMaterial().name().toLowerCase();
                materials.add(materialName);
                if (!order.isSpecialItem() || order.getSubType() == null) continue;
                materials.add(order.getSubType().toLowerCase());
            }
            for (String material : materials) {
                if (!material.startsWith(partial)) continue;
                completions.add(material);
            }
        }
        return completions;
    }
}

