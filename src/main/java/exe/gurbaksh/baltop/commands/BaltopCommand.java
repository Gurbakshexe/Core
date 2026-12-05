package exe.gurbaksh.baltop.commands;

import exe.gurbaksh.baltop.Baltop;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class BaltopCommand
implements CommandExecutor,
TabCompleter {
    private final Baltop plugin;

    public BaltopCommand(Baltop plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("baltop.reload")) {
                sender.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
                return true;
            }
            this.plugin.reload();
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded GUI!\u001b[0m");
            this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            sender.sendMessage(this.plugin.getLangManager().getMessage("reloaded"));
            return true;
        }
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player)sender;
        if (!player.hasPermission("baltop.use")) {
            player.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
            return true;
        }
        int page = 1;
        if (args.length > 0) {
            try {
                page = Integer.parseInt(args[0]);
                if (page < 1) {
                    page = 1;
                }
            }
            catch (NumberFormatException e) {
                return true;
            }
        }
        int finalPage = page;
        CompletableFuture.runAsync(() -> this.plugin.runTask(player, () -> this.plugin.getBaltopGUI().open(player, finalPage))).exceptionally(ex -> {
            this.plugin.runTask(player, () -> {});
            return null;
        });
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            ArrayList<String> completions = new ArrayList<String>();
            if (sender.hasPermission("baltop.reload")) {
                completions.add("reload");
            }
            return completions;
        }
        return new ArrayList<String>();
    }
}

