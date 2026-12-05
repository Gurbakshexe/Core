package exe.gurbaksh.bounty.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.bounty.Bounty;
import exe.gurbaksh.bounty.gui.BountyGUI;
import exe.gurbaksh.bounty.gui.ConfirmGUI;
import exe.gurbaksh.bounty.manager.SignManager;
import exe.gurbaksh.bounty.utils.MessageUtils;
import exe.gurbaksh.core.NumberFormatting;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class BountyCommand
implements CommandExecutor,
TabCompleter {
    private final Bounty plugin;
    private SignManager signManager;

    public BountyCommand(Bounty plugin) {
        this.plugin = plugin;
    }

    public void setSignManager(SignManager signManager) {
        this.signManager = signManager;
    }

    private String formatAmountWithAbbreviation(double amount) {
        boolean abbreviationsEnabled = this.plugin.getConfig().getBoolean("economy.abbreviations.enabled", true);
        if (!abbreviationsEnabled) {
            return MessageUtils.formatAmount(amount);
        }
        List formats = this.plugin.getConfig().getStringList("economy.abbreviations.formats");
        if (amount >= 1.0E12 && formats.contains("T")) {
            return NumberFormatting.stringFormat("%.1fT", new Object[]{amount / 1.0E12});
        }
        if (amount >= 1.0E9 && formats.contains("B")) {
            return NumberFormatting.stringFormat("%.1fB", new Object[]{amount / 1.0E9});
        }
        if (amount >= 1000000.0 && formats.contains("M")) {
            return NumberFormatting.stringFormat("%.1fM", new Object[]{amount / 1000000.0});
        }
        if (amount >= 1000.0 && formats.contains("K")) {
            return NumberFormatting.stringFormat("%.1fK", new Object[]{amount / 1000.0});
        }
        return MessageUtils.formatAmount(amount);
    }

    private double parseAmountWithAbbreviation(String input) throws NumberFormatException {
        if (input == null || input.isEmpty()) {
            throw new NumberFormatException("Empty input");
        }
        boolean abbreviationsEnabled = this.plugin.getConfig().getBoolean("economy.abbreviations.enabled", true);
        if (!abbreviationsEnabled) {
            return Double.parseDouble(input);
        }
        List formats = this.plugin.getConfig().getStringList("economy.abbreviations.formats");
        String upperInput = input.toUpperCase();
        double multiplier = 1.0;
        String numberPart = input;
        for (String format : formats) {
            if (!upperInput.endsWith(format)) continue;
            switch (format) {
                case "K": {
                    multiplier = 1000.0;
                    break;
                }
                case "M": {
                    multiplier = 1000000.0;
                    break;
                }
                case "B": {
                    multiplier = 1.0E9;
                    break;
                }
                case "T": {
                    multiplier = 1.0E12;
                }
            }
            numberPart = input.substring(0, input.length() - format.length());
            break;
        }
        double number = Double.parseDouble(numberPart);
        return number * multiplier;
    }

    /*
     * Unable to fully structure code
     */
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                new BountyGUI(this.plugin, (Player)sender, this.signManager).open();
            } else {
                sender.sendMessage(ColorUtils.color(this.plugin.getConfigManager().getMessage("player-only")));
            }
            return true;
        }
        var5_5 = args[0].toLowerCase();
        var6_6 = -1;
        switch (var5_5.hashCode()) {
            case 96417: {
                if (!var5_5.equals("add")) break;
                var6_6 = 0;
                break;
            }
            case -934641255: {
                if (!var5_5.equals("reload")) break;
                var6_6 = 1;
            }
        }
        switch (var6_6) {
            case 0: {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ColorUtils.color(this.plugin.getConfigManager().getMessage("player-only")));
                    return true;
                }
                player = (Player)sender;
                if (!player.hasPermission("bounty.use")) {
                    MessageUtils.sendMessage(player, this.plugin.getConfigManager().getMessage("no-permission"));
                    this.plugin.getSoundManager().playSound(player, "no-perm");
                    return true;
                }
                if (args.length < 3) {
                    return true;
                }
                targetName = args[1];
                try {
                    amount = this.parseAmountWithAbbreviation(args[2]);
                }
                catch (NumberFormatException e) {
                    MessageUtils.sendMessage(player, this.plugin.getConfigManager().getMessage("invalid-amount"));
                    return true;
                }
                targetOnline = Bukkit.getPlayer((String)targetName);
                targetUUID = null;
                finalName = targetName;
                if (targetOnline == null || !targetOnline.isOnline()) ** GOTO lbl43
                targetUUID = targetOnline.getUniqueId();
                finalName = targetOnline.getName();
                ** GOTO lbl64
lbl43:
                // 1 sources

                offlineTarget = Bukkit.getOfflinePlayer((String)targetName);
                if (offlineTarget == null || !offlineTarget.hasPlayedBefore()) ** GOTO lbl48
                targetUUID = offlineTarget.getUniqueId();
                finalName = offlineTarget.getName() != null ? offlineTarget.getName() : targetName;
                ** GOTO lbl64
lbl48:
                // 1 sources

                try {
                    stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("SELECT uuid, name FROM player_heads WHERE name LIKE ? OR uuid LIKE ? LIMIT 1");
                    try {
                        stmt.setString(1, "%" + targetName + "%");
                        stmt.setString(2, "%" + targetName + "%");
                        rs = stmt.executeQuery();
                        if (rs.next()) {
                            targetUUID = UUID.fromString(rs.getString("uuid"));
                            finalName = rs.getString("name");
                        }
                    }
                    finally {
                        if (stmt != null) {
                            stmt.close();
                        }
                    }
                }
                catch (SQLException e) {
                    CoreLog.error("BountyCommand", e);
                }
lbl64:
                // 4 sources

                if (targetUUID == null) {
                    MessageUtils.sendMessage(player, this.plugin.getConfigManager().getMessage("player-not-found"));
                    return true;
                }
                if (player.getUniqueId().equals(targetUUID)) {
                    MessageUtils.sendMessage(player, this.plugin.getConfigManager().getMessage("cannot-add-bounty-to-yourself"));
                    return true;
                }
                if (amount < this.plugin.getConfigManager().getMinAmount()) {
                    msg = this.plugin.getConfigManager().getMessage("amount-below-min").replace("%min_amount_format%", this.formatAmountWithAbbreviation(this.plugin.getConfigManager().getMinAmount()));
                    MessageUtils.sendMessage(player, msg);
                    return true;
                }
                if (amount > this.plugin.getConfigManager().getMaxAmount()) {
                    msg = this.plugin.getConfigManager().getMessage("amount-above-max").replace("%max_amount_format%", this.formatAmountWithAbbreviation(this.plugin.getConfigManager().getMaxAmount()));
                    MessageUtils.sendMessage(player, msg);
                    return true;
                }
                if (!this.plugin.getEconomy().has((OfflinePlayer)player, amount)) {
                    MessageUtils.sendMessage(player, this.plugin.getConfigManager().getMessage("not-enough-balance"));
                    return true;
                }
                if (targetOnline != null) {
                    new ConfirmGUI(this.plugin, player, targetOnline, amount).open();
                    break;
                }
                new ConfirmGUI(this.plugin, player, targetUUID, amount).open();
                break;
            }
            case 1: {
                if (!sender.hasPermission("bounty.reload")) {
                    if (sender instanceof Player) {
                        MessageUtils.sendMessage((Player)sender, this.plugin.getConfigManager().getMessage("no-permission"));
                        this.plugin.getSoundManager().playSound((Player)sender, "no-perm");
                    }
                    return true;
                }
                this.plugin.getConfigManager().reload();
                this.plugin.reloadConfig();
                sender.sendMessage(ColorUtils.color(this.plugin.getConfigManager().getMessage("reload")));
                break;
            }
            default: {
                if (sender instanceof Player) {
                    new BountyGUI(this.plugin, (Player)sender, this.signManager).open();
                    break;
                }
                sender.sendMessage(ColorUtils.color(this.plugin.getConfigManager().getMessage("player-only")));
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            completions.add("add");
            completions.add("reload");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("add")) {
            String input = args[1].toLowerCase();
            for (Player player : Bukkit.getOnlinePlayers()) {
                completions.add(player.getName());
            }
            try (PreparedStatement stmt = this.plugin.getHeadDatabaseConnection().prepareStatement("SELECT name FROM player_heads ORDER BY name ASC LIMIT 100");){
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    String name2 = rs.getString("name");
                    if (completions.contains(name2)) continue;
                    completions.add(name2);
                }
            }
            catch (SQLException sQLException) { CoreLog.warn("BountyCommand", sQLException); }
            completions = completions.stream().filter(name -> name.toLowerCase().startsWith(input)).distinct().limit(50L).collect(Collectors.toList());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("add")) {
            completions.add(String.valueOf((int)this.plugin.getConfigManager().getMinAmount()));
            completions.add(String.valueOf((int)this.plugin.getConfigManager().getMaxAmount()));
        }
        return completions;
    }
}

