package exe.gurbaksh.billford.commands;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.billford.Billford;
import exe.gurbaksh.billford.gui.BillfordGUI;
import exe.gurbaksh.billford.manager.PresetManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class BillfordCommand
implements CommandExecutor,
TabCompleter {
    private final Billford plugin;
    private final PresetManager presetManager;

    public BillfordCommand(Billford plugin) {
        this.plugin = plugin;
        this.presetManager = plugin.getPresetManager();
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            String msg = this.plugin.getConfig().getString("messages.not-a-player", "Only players can do this!");
            sender.sendMessage(ColorUtils.color(msg));
            return true;
        }
        Player player = (Player)sender;
        if (args.length == 0) {
            if (!player.hasPermission("billford.use")) {
                String msg = this.plugin.getConfig().getString("messages.no-permission", "&cYou don't have permission to do this!");
                player.sendMessage(ColorUtils.color(msg));
                return true;
            }
            new BillfordGUI(this.plugin, player).open();
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("billford.admin")) {
                String msg = this.plugin.getConfig().getString("messages.no-permission", "&cYou don't have permission to do this!");
                player.sendMessage(ColorUtils.color(msg));
                return true;
            }
            String BRIGHT_CYAN = "\u001b[96m";
            String BRIGHT_RED = "\u001b[91m";
            String RESET = "\u001b[0m";
            this.plugin.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[91m\u2560 Reloaded billford-gui.yml!\u001b[0m");
            this.plugin.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
            this.plugin.reloadConfig();
            this.plugin.getPresetManager().loadPresets();
            int newCooldown = this.plugin.getConfig().getInt("cooldown", 300);
            this.plugin.getCooldownManager().clearAllCooldowns();
            String msg = this.plugin.getConfig().getString("messages.reload", "&aBillford Plugin Reloaded!");
            player.sendMessage(ColorUtils.color(msg));
            this.playSound(player, "reload");
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setpreset")) {
            if (!player.hasPermission("billford.admin")) {
                String msg = this.plugin.getConfig().getString("messages.no-permission", "&cYou don't have permission to do this!");
                player.sendMessage(ColorUtils.color(msg));
                return true;
            }
            try {
                int presetId = Integer.parseInt(args[1]);
                boolean success = this.presetManager.setCurrentPreset(presetId);
                if (success) {
                    String msg = this.plugin.getConfig().getString("messages.preset-changed", "&fThe preset has been changed to &#7afc00%preset%&f!");
                    msg = msg.replace("%preset%", "#" + presetId);
                    player.sendMessage(ColorUtils.color(msg));
                } else {
                    String msg = this.plugin.getConfig().getString("messages.usage", "&cUsage: %usage%");
                    msg = msg.replace("%usage%", "/billford setpreset <id>");
                    player.sendMessage(ColorUtils.color(msg));
                    this.playSound(player, "error");
                }
            }
            catch (NumberFormatException e) {
                String msg = this.plugin.getConfig().getString("messages.usage", "&cUsage: %usage%");
                msg = msg.replace("%usage%", "/billford setpreset <id>");
                player.sendMessage(ColorUtils.color(msg));
                this.playSound(player, "error");
            }
            return true;
        }
        return true;
    }

    private void playSound(Player player, String soundType) {
        String soundPath = this.plugin.getConfig().getString("sounds." + soundType + ".sound");
        if (soundPath == null) {
            return;
        }
        try {
            player.playSound(player.getLocation(), soundPath, 1.0f, 1.0f);
        }
        catch (Exception exception) { CoreLog.warn("BillfordCommand", exception); }
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) {
            return new ArrayList<String>();
        }
        Player player = (Player)sender;
        ArrayList<String> suggestions = new ArrayList<String>();
        if (args.length == 1 && player.hasPermission("billford.admin")) {
            suggestions.addAll(Arrays.asList("reload", "setpreset"));
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setpreset") && player.hasPermission("billford.admin")) {
            String[] presets;
            String availablePresets = this.presetManager.getAvailablePresets();
            for (String preset : presets = availablePresets.replace("#", "").split(", ")) {
                if (!preset.startsWith(args[1])) continue;
                suggestions.add(preset);
            }
        }
        return suggestions;
    }
}

