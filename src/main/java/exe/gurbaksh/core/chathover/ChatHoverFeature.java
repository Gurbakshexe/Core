package exe.gurbaksh.core.chathover;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import me.clip.placeholderapi.PlaceholderAPI;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.milkbowl.vault.chat.Chat;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class ChatHoverFeature
extends FeatureModule
implements Listener {
    private Chat chat;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.hookVaultChat();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        PluginCommand pluginCommand = this.getCommand("chathover");
        if (pluginCommand != null) {
            pluginCommand.setExecutor((CommandExecutor)this);
            pluginCommand.setTabCompleter((TabCompleter)this);
        }
    }

    public void reloadAll() {
        this.reloadConfig();
        this.hookVaultChat();
    }

    public void reloadConfigs() {
        this.reloadAll();
    }

    public void loadConfig() {
        this.reloadAll();
    }

    private void hookVaultChat() {
        try {
            RegisteredServiceProvider registeredServiceProvider = Bukkit.getServicesManager().getRegistration(Chat.class);
            this.chat = registeredServiceProvider == null ? null : (Chat)registeredServiceProvider.getProvider();
        }
        catch (Throwable throwable) {
            this.chat = null;
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onChat(AsyncPlayerChatEvent asyncPlayerChatEvent) {
        String string;
        asyncPlayerChatEvent.getRecipients().remove(asyncPlayerChatEvent.getPlayer());
        Player player = asyncPlayerChatEvent.getPlayer();
        String string2 = this.getConfig().getString("chat-format", "{prefix}{name}&r: {message}");
        String string3 = ChatHoverFeature.placeholder(player, "%luckperms_primary_group_name%");
        if (string3 != null && !string3.startsWith("%") && (string = this.getConfig().getString("group-formats." + string3.toLowerCase(Locale.ROOT))) != null && !string.isBlank()) {
            string2 = string;
        }
        string = this.chat == null ? "" : ChatHoverFeature.safe(this.chat.getPlayerPrefix(player));
        String string4 = this.chat == null ? "" : ChatHoverFeature.safe(this.chat.getPlayerSuffix(player));
        String string5 = "\u0000CORE_CHAT_NAME\u0000";
        String string6 = string2.replace("{prefix}", string).replace("{suffix}", string4).replace("{name}", string5).replace("{displayname}", string5).replace("{world}", player.getWorld().getName()).replace("{username-color}", "").replace("{message-color}", "").replace("{message}", ChatHoverFeature.sanitizePlayerMessage(asyncPlayerChatEvent.getMessage()));
        string6 = PlaceholderAPI.setPlaceholders((Player)player, (String)string6);
        string6 = ColorUtils.color(string6);
        int n = string6.indexOf(string5);
        String string7 = n >= 0 ? string6.substring(0, n) : "";
        String string8 = n >= 0 ? string6.substring(n + string5.length()) : string6;
        String string9 = ColorUtils.color(player.getName());
        String string10 = this.getConfig().getString("hover-text", "&7%player%\n&7Click To Msg!");
        string10 = ChatHoverFeature.normalizeHoverPlaceholders(string10.replace("%player%", player.getName()));
        string10 = PlaceholderAPI.setPlaceholders((Player)player, (String)string10);
        BaseComponent[] baseComponentArray = TextComponent.fromLegacyText((String)ColorUtils.color(string10));
        String string11 = this.getConfig().getString("click-command", "/msg %player%").replace("%player%", player.getName());
        BaseComponent[] baseComponentArray2 = TextComponent.fromLegacyText((String)string7);
        BaseComponent[] baseComponentArray3 = TextComponent.fromLegacyText((String)string9);
        BaseComponent[] baseComponentArray4 = TextComponent.fromLegacyText((String)string8);
        HoverEvent hoverEvent = new HoverEvent(HoverEvent.Action.SHOW_TEXT, baseComponentArray);
        ClickEvent clickEvent = new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, string11);
        for (BaseComponent baseComponent : baseComponentArray3) {
            baseComponent.setHoverEvent(hoverEvent);
            baseComponent.setClickEvent(clickEvent);
        }
        asyncPlayerChatEvent.setCancelled(true);
        for (Player player2 : asyncPlayerChatEvent.getRecipients()) {
            player2.spigot().sendMessage(ChatHoverFeature.join(baseComponentArray2, baseComponentArray3, baseComponentArray4));
        }
        Bukkit.getConsoleSender().sendMessage(string6.replace(string5, player.getName()));
        ChatHoverFeature.sendSelfHoverOnly(player, baseComponentArray2, baseComponentArray3, baseComponentArray4);
    }

    private static BaseComponent[] join(BaseComponent[] baseComponentArray, BaseComponent[] baseComponentArray2, BaseComponent[] baseComponentArray3) {
        BaseComponent[] baseComponentArray4 = new BaseComponent[baseComponentArray.length + baseComponentArray2.length + baseComponentArray3.length];
        System.arraycopy(baseComponentArray, 0, baseComponentArray4, 0, baseComponentArray.length);
        System.arraycopy(baseComponentArray2, 0, baseComponentArray4, baseComponentArray.length, baseComponentArray2.length);
        System.arraycopy(baseComponentArray3, 0, baseComponentArray4, baseComponentArray.length + baseComponentArray2.length, baseComponentArray3.length);
        return baseComponentArray4;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (command.getName().equalsIgnoreCase("chathover")) {
            if (stringArray.length == 1 && stringArray[0].equalsIgnoreCase("reload")) {
                if (!commandSender.hasPermission("core.chathover.reload")) {
                    commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cYou don't have permission to use this command!")));
                    return true;
                }
                this.reloadAll();
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.reload-success", "&aChatHover configuration reloaded successfully!")));
                return true;
            }
            commandSender.sendMessage(ColorUtils.color("&cUsage: /chathover reload"));
            return true;
        }
        return false;
    }

    private static String normalizeHoverPlaceholders(String string) {
        if (string == null) {
            return "";
        }
        return string.replace("%vault_eco_balance_formatted%", "%holorams_balance_me_formatted%").replace("%vault_eco_balance%", "%holorams_balance_me%").replace("%kills%", "%holorams_kills_me_formatted%").replace("%playtime%", "%holorams_playtime_me_formatted%").replace("%deaths%", "%holorams_deaths_me_formatted%");
    }

    private static String safe(String string) {
        return string == null ? "" : string;
    }

    private static String placeholder(Player player, String string) {
        try {
            return PlaceholderAPI.setPlaceholders((Player)player, (String)string);
        }
        catch (Throwable throwable) {
            return string;
        }
    }

    private static String sanitizePlayerMessage(String string) {
        if (string == null) {
            return "";
        }
        return ColorUtils.escape(string.replace("&", "").replace("\u00a7", ""));
    }

    public List onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (command.getName().equalsIgnoreCase("chathover") && stringArray.length == 1 && "reload".startsWith(stringArray[0].toLowerCase(Locale.ROOT))) {
            return Collections.singletonList("reload");
        }
        return Collections.emptyList();
    }

    private static void sendSelfHoverOnly(Player player, BaseComponent[] baseComponentArray, BaseComponent[] baseComponentArray2, BaseComponent[] baseComponentArray3) {
        BaseComponent[] baseComponentArray4 = baseComponentArray2;
        int n = baseComponentArray4.length;
        for (int i = 0; i < n; ++i) {
            baseComponentArray4[i].setClickEvent(null);
        }
        player.spigot().sendMessage(ChatHoverFeature.join(baseComponentArray, baseComponentArray2, baseComponentArray3));
    }
}

