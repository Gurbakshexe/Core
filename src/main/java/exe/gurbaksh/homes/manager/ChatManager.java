package exe.gurbaksh.homes.manager;

import exe.gurbaksh.homes.Home;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class ChatManager
implements Listener {
    private final Home plugin;
    private final Map<UUID, ChatSession> activeSessions;
    private boolean useSignAPI;

    public ChatManager(Home plugin) {
        this.plugin = plugin;
        this.activeSessions = new ConcurrentHashMap<UUID, ChatSession>();
        this.useSignAPI = plugin.getConfig().getBoolean("chat-input.SignAPI", true);
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void reload() {
        this.useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
    }

    public void openChatEditor(Player player, String prompt, BiConsumer<Player, String> callback) {
        UUID uuid = player.getUniqueId();
        this.closeSession(player);
        ChatSession session = new ChatSession(callback, prompt);
        this.activeSessions.put(uuid, session);
        player.closeInventory();
        this.plugin.getLangManager().sendMessage(player, "messages.rename-prompt");
    }

    public void openChatEditor(Player player, BiConsumer<Player, String> callback) {
        this.openChatEditor(player, "Enter the name:", callback);
    }

    public void openHomeRenameEditor(Player player, int homeNumber, String currentName, BiConsumer<Player, String> callback) {
        UUID uuid = player.getUniqueId();
        this.closeSession(player);
        String prompt = "Enter a new name for Home " + homeNumber + (String)(currentName != null && !currentName.isEmpty() ? " (current: " + currentName + ")" : "");
        ChatSession session = new ChatSession(callback, prompt);
        session.setCancelCallback(() -> this.plugin.getLangManager().sendRenameCancelled(player));
        this.activeSessions.put(uuid, session);
        this.plugin.getLangManager().sendRenamePrompt(player);
    }

    public void closeSession(Player player) {
        UUID uuid = player.getUniqueId();
        ChatSession session = this.activeSessions.remove(uuid);
        if (session == null || session.callback != null) {
            // empty if block
        }
    }

    public boolean hasActiveSession(Player player) {
        return this.activeSessions.containsKey(player.getUniqueId());
    }

    public ChatSession getSession(Player player) {
        return this.activeSessions.get(player.getUniqueId());
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.useSignAPI) {
            return;
        }
        if (!this.activeSessions.containsKey(uuid)) {
            return;
        }
        event.setCancelled(true);
        String message = event.getMessage();
        ChatSession session = this.activeSessions.remove(uuid);
        if (message.equalsIgnoreCase("cancel") || message.equalsIgnoreCase("exit") || message.equalsIgnoreCase("abort")) {
            this.plugin.getLangManager().sendRenameCancelled(player);
            if (session.cancelCallback != null) {
                session.cancelCallback.run();
            }
            return;
        }
        if (message.trim().isEmpty()) {
            this.plugin.getLangManager().sendRenamePrompt(player);
            this.activeSessions.put(uuid, session);
            return;
        }
        if (session.callback != null) {
            this.plugin.runGlobal(() -> session.callback.accept(player, message.trim()));
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.closeSession(event.getPlayer());
    }

    public static class ChatSession {
        final BiConsumer<Player, String> callback;
        final String prompt;
        Runnable cancelCallback;

        public ChatSession(BiConsumer<Player, String> callback, String prompt) {
            this.callback = callback;
            this.prompt = prompt;
        }

        public ChatSession(BiConsumer<Player, String> callback, String prompt, Runnable cancelCallback) {
            this.callback = callback;
            this.prompt = prompt;
            this.cancelCallback = cancelCallback;
        }

        public void setCancelCallback(Runnable cancelCallback) {
            this.cancelCallback = cancelCallback;
        }
    }
}

