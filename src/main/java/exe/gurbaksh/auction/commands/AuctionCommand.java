package exe.gurbaksh.auction.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.commands.FastSellToggleCommand;
import exe.gurbaksh.auction.gui.AuctionGUI;
import exe.gurbaksh.auction.gui.ConfirmListingGUI;
import exe.gurbaksh.auction.gui.TransactionsGUI;
import exe.gurbaksh.auction.manager.ConfigManager;
import exe.gurbaksh.auction.manager.Eco;
import exe.gurbaksh.auction.manager.GUIManager;
import exe.gurbaksh.auction.manager.LangManager;
import exe.gurbaksh.auction.utils.AuctionItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

public class AuctionCommand
implements CommandExecutor,
TabCompleter {
    private static final List<String> MATERIAL_SUGGESTIONS = new ArrayList<String>();

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(lang.getPlayerOnly());
                return true;
            }
            AuctionGUI.openAuctionHouse((Player)sender);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "sell": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(lang.getPlayerOnly());
                    return true;
                }
                if (args.length < 2) {
                    this.sendHelp(sender);
                    return true;
                }
                try {
                    Double price = Eco.parsePrice(args[1]);
                    if (price == null) {
                        sender.sendMessage(lang.getInvalidPrice());
                        return true;
                    }
                    Player player = (Player)sender;
                    ItemStack itemInHand = player.getInventory().getItemInMainHand();
                    if (itemInHand.getType() == Material.AIR) {
                        player.sendMessage(lang.getNoItemInHand());
                        return true;
                    }
                    if (FastSellToggleCommand.isFastSellEnabled(player)) {
                        AuctionHouse.getInstance().getAuctionManager().createAuction(player, price);
                        break;
                    }
                    ConfirmListingGUI.openConfirmListing(player, itemInHand, price);
                }
                catch (Exception e) {
                    sender.sendMessage(lang.getInvalidPrice());
                }
                break;
            }
            case "view": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(lang.getPlayerOnly());
                    return true;
                }
                if (args.length < 2) {
                    this.sendHelp(sender);
                    return true;
                }
                StringBuilder vsb = new StringBuilder();
                for (int i = 1; i < args.length; ++i) {
                    if (vsb.length() > 0) {
                        vsb.append(' ');
                    }
                    vsb.append(args[i]);
                }
                String viewPlayerName = vsb.toString().trim();
                List<AuctionItem> playerAuctions = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(viewPlayerName);
                if (playerAuctions == null || playerAuctions.isEmpty()) {
                    sender.sendMessage(lang.getItemNotFound());
                    return true;
                }
                AuctionGUI.openAuctionHouseFiltered((Player)sender, playerAuctions, 1, viewPlayerName);
                break;
            }
            case "search": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(lang.getPlayerOnly());
                    return true;
                }
                if (args.length < 2) {
                    this.sendHelp(sender);
                    return true;
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < args.length; ++i) {
                    if (sb.length() > 0) {
                        sb.append(' ');
                    }
                    sb.append(args[i]);
                }
                String searchTerm = sb.toString().trim();
                List<AuctionItem> results = AuctionHouse.getInstance().getAuctionManager().searchAuctions(searchTerm);
                if (results == null || results.isEmpty()) {
                    sender.sendMessage(lang.getItemNotFound());
                    AuctionGUI.openAuctionHouse((Player)sender, 1);
                    break;
                }
                AuctionGUI.openAuctionHouseFiltered((Player)sender, results, 1, null);
                break;
            }
            case "history": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(lang.getPlayerOnly());
                    return true;
                }
                Player player = (Player)sender;
                if (args.length == 1) {
                    TransactionsGUI.openTransactions(player);
                    return true;
                }
                if (args.length == 2) {
                    if (!player.hasPermission("auction.admin")) {
                        player.sendMessage(lang.getNoPermission());
                        return true;
                    }
                    String targetName = args[1];
                    Player target = Bukkit.getPlayer((String)targetName);
                    UUID targetUUID = null;
                    String targetDisplayName = targetName;
                    if (target != null && target.isOnline()) {
                        targetUUID = target.getUniqueId();
                        targetDisplayName = target.getName();
                    } else {
                        targetUUID = TransactionsGUI.getPlayerUUIDByName(targetName);
                        if (targetUUID == null) {
                            List<AuctionItem> auctions = AuctionHouse.getInstance().getAuctionManager().getActiveAuctions();
                            for (AuctionItem auction : auctions) {
                                if (auction.getSellerName() == null || !auction.getSellerName().equalsIgnoreCase(targetName)) continue;
                                targetUUID = auction.getSellerUUID();
                                targetDisplayName = auction.getSellerName();
                                break;
                            }
                        }
                        if (targetUUID == null) {
                            for (UUID uuid : AuctionHouse.getInstance().getAuctionManager().getAllPlayerUUIDs()) {
                                String name;
                                List<AuctionItem> playerAuctionList = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(uuid);
                                if (playerAuctionList.isEmpty() || (name = playerAuctionList.get(0).getSellerName()) == null || !name.equalsIgnoreCase(targetName)) continue;
                                targetUUID = uuid;
                                targetDisplayName = name;
                                break;
                            }
                        }
                        if (targetUUID == null) {
                            return true;
                        }
                    }
                    TransactionsGUI.openTransactionsForPlayer(player, targetUUID, targetDisplayName);
                    return true;
                }
                this.sendHelp(sender);
                break;
            }
            case "reload": {
                if (!sender.hasPermission("auction.admin")) {
                    sender.sendMessage(lang.getNoPermission());
                    return true;
                }
                this.reloadPlugin(sender);
                break;
            }
            case "help": {
                this.sendHelp(sender);
                break;
            }
            default: {
                this.sendHelp(sender);
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            ArrayList<String> commands = new ArrayList<String>();
            commands.add("help");
            commands.add("sell");
            commands.add("view");
            commands.add("search");
            commands.add("history");
            if (sender.hasPermission("auction.admin")) {
                commands.add("reload");
            }
            StringUtil.copyPartialMatches((String)args[0], commands, completions);
            Collections.sort(completions);
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "view": {
                    String low;
                    LinkedHashMap<String, String> lowerToOriginal = new LinkedHashMap<String, String>();
                    List<AuctionItem> allAuctions = AuctionHouse.getInstance().getAuctionManager().getActiveAuctions();
                    for (AuctionItem ai : allAuctions) {
                        String seller = ai.getSellerName();
                        if (seller == null) continue;
                        low = seller.toLowerCase();
                        lowerToOriginal.putIfAbsent(low, seller);
                    }
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        String name = p.getName();
                        low = name.toLowerCase();
                        lowerToOriginal.putIfAbsent(low, name);
                    }
                    for (UUID uuid : AuctionHouse.getInstance().getAuctionManager().getAllPlayerUUIDs()) {
                        String name;
                        java.util.List<exe.gurbaksh.auction.utils.AuctionItem> playerAuctionList;
                        Player p = Bukkit.getPlayer((UUID)uuid);
                        if (p != null || (playerAuctionList = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(uuid)).isEmpty() || (name = playerAuctionList.get(0).getSellerName()) == null) continue;
                        String low2 = name.toLowerCase();
                        lowerToOriginal.putIfAbsent(low2, name);
                    }
                    ArrayList lowerList = new ArrayList(lowerToOriginal.keySet());
                    ArrayList<String> lowerMatches = new ArrayList<String>();
                    String partial = args[1] == null ? "" : args[1].toLowerCase();
                    StringUtil.copyPartialMatches((String)partial, lowerList, lowerMatches);
                    for (String lowMatch : lowerMatches) {
                        String original = lowerToOriginal.getOrDefault(lowMatch, lowMatch);
                        completions.add(original);
                    }
                    break;
                }
                case "search": {
                    completions = new ArrayList();
                    break;
                }
                case "sell": {
                    ArrayList<String> priceSuggestions = new ArrayList<String>();
                    priceSuggestions.add("1k");
                    priceSuggestions.add("10k");
                    priceSuggestions.add("100k");
                    priceSuggestions.add("1m");
                    StringUtil.copyPartialMatches((String)args[1], priceSuggestions, completions);
                    break;
                }
                case "history": {
                    if (!sender.hasPermission("auction.admin")) break;
                    ArrayList<String> playerNames = new ArrayList<String>();
                    for (Player p : Bukkit.getOnlinePlayers()) {
                        playerNames.add(p.getName());
                    }
                    for (UUID uuid : AuctionHouse.getInstance().getAuctionManager().getAllPlayerUUIDs()) {
                        String name;
                        List<AuctionItem> playerAuctionList;
                        Player p = Bukkit.getPlayer((UUID)uuid);
                        if (p != null || (playerAuctionList = AuctionHouse.getInstance().getAuctionManager().getPlayerAuctions(uuid)).isEmpty() || (name = playerAuctionList.get(0).getSellerName()) == null || playerNames.contains(name)) continue;
                        playerNames.add(name);
                    }
                    StringUtil.copyPartialMatches((String)args[1], playerNames, completions);
                }
            }
        }
        return completions;
    }

    private void reloadPlugin(CommandSender sender) {
        LangManager lang = AuctionHouse.getInstance().getLangManager();
        try {
            ConfigManager configManager = AuctionHouse.getInstance().getConfigManager();
            configManager.setupConfig();
            GUIManager guiManager = AuctionHouse.getInstance().getGuiManager();
            guiManager.reloadGUIConfig();
            lang.reloadLangConfig();
            AuctionHouse.getInstance().getAuctionManager().saveAllAuctions();
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            Bukkit.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            Bukkit.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            Bukkit.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            Bukkit.getLogger().info("\u001b[91m\u2560 Reloaded GUI!\u001b[0m");
            Bukkit.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(lang.getConfigReloaded());
            if (sender instanceof Player) {
                AuctionHouse.getInstance().playConfiguredSound((Player)sender, "sounds.reload-sound");
            }
        }
        catch (Exception e) {
            CoreLog.error("AuctionCommand", e);
        }
    }

    private void sendHelp(CommandSender sender) {
        List<String> normalHelp = AuctionHouse.getInstance().getLangManager().getHelp();
        for (String line : normalHelp) {
            sender.sendMessage(line);
        }
        if (sender.hasPermission("auction.admin")) {
            List<String> adminHelp = AuctionHouse.getInstance().getLangManager().getAdminHelp();
            for (String line : adminHelp) {
                sender.sendMessage(line);
            }
        }
    }

    static {
        for (Material mat : Material.values()) {
            if (mat == Material.AIR) continue;
            MATERIAL_SUGGESTIONS.add(mat.toString().toLowerCase().replace('_', ' '));
        }
        Collections.sort(MATERIAL_SUGGESTIONS);
    }
}

