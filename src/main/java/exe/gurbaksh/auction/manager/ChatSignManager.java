package exe.gurbaksh.auction.manager;

import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.AuctionGUI;
import exe.gurbaksh.auction.manager.SignManager;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class ChatSignManager
implements Listener {
    private final AuctionHouse plugin;
    private SignManager signManager;
    private final Map<UUID, Consumer<String>> chatListeners = new ConcurrentHashMap<UUID, Consumer<String>>();
    private final Map<UUID, Long> chatTimeout = new ConcurrentHashMap<UUID, Long>();
    private static final long CHAT_TIMEOUT_MS = 30000L;
    private boolean useSignAPI;
    private boolean useChatAPI;
    private String[] cachedSignLines;

    public ChatSignManager(AuctionHouse plugin) {
        this.plugin = plugin;
        this.signManager = new SignManager(plugin);
        this.loadConfig();
        this.loadSignLines();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void loadConfig() {
        this.useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
        this.useChatAPI = this.plugin.getConfig().getBoolean("chat-input.ChatAPI", false);
    }

    private void loadSignLines() {
        List signLines = this.plugin.getConfig().getStringList("sign-gui");
        this.cachedSignLines = new String[4];
        if (signLines != null && signLines.size() >= 4) {
            for (int i = 0; i < 4; ++i) {
                String line = (String)signLines.get(i);
                this.cachedSignLines[i] = line != null && !line.isEmpty() ? line : "";
            }
        } else {
            this.cachedSignLines[0] = "";
            this.cachedSignLines[1] = "\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191";
            this.cachedSignLines[2] = "   Search    ";
            this.cachedSignLines[3] = "";
        }
    }

    public void openInput(Player player, Consumer<String> callback) {
        this.openInput(player, callback, "");
    }

    public void openInput(Player player, Consumer<String> callback, String defaultText) {
        player.closeInventory();
        if (this.useSignAPI && !this.useChatAPI) {
            this.openSignInput(player, callback, defaultText);
        } else if (!this.useSignAPI && this.useChatAPI) {
            this.openChatInput(player, callback);
        } else if (this.useSignAPI && this.useChatAPI) {
            this.openSignInput(player, callback, defaultText);
        } else {
            this.openSignInput(player, callback, defaultText);
        }
    }

    private void openSignInput(Player player, final Consumer<String> callback, String defaultText) {
        String[] lines = (String[])this.cachedSignLines.clone();
        if (defaultText != null && !defaultText.isEmpty()) {
            lines[0] = defaultText;
        }
        this.signManager.openSignEditor(player, lines, (p, input) -> {
            if (input == null || input.isEmpty()) {
                this.plugin.runForPlayer((Player)p, () -> AuctionGUI.openAuctionHouse(p));
                return;
            }
            if (this.plugin.isFolia()) {
                this.plugin.runForPlayer((Player)p, () -> callback.accept((String)input));
            } else {
                new BukkitRunnable(this, (String)input){
                    final /* synthetic */ String val$input;
                    {
                        this.val$input = string;
                    }

                    public void run() {
                        callback.accept(this.val$input);
                    }
                }.runTask((Plugin)this.plugin);
            }
        });
    }

    private void openChatInput(Player player, Consumer<String> callback) {
        UUID playerId = player.getUniqueId();
        if (this.chatListeners.containsKey(playerId)) {
            return;
        }
        this.chatListeners.put(playerId, callback);
        this.chatTimeout.put(playerId, System.currentTimeMillis() + 30000L);
        player.sendMessage(AuctionHouse.getInstance().getLangManager().getSearchPrompt());
    }

    public void openSearch(Player player, Consumer<String> callback) {
        this.openInput(player, callback);
    }

    public void openPriceInput(Player player, Consumer<String> callback) {
        this.openInput(player, callback, "0");
    }

    public void openAmountInput(Player player, Consumer<String> callback) {
        this.openInput(player, callback, "1");
    }

    public void removeChatListener(UUID playerId) {
        this.chatListeners.remove(playerId);
        this.chatTimeout.remove(playerId);
    }

    public boolean isWaitingForChatInput(UUID playerId) {
        if (!this.chatListeners.containsKey(playerId)) {
            return false;
        }
        Long timeout = this.chatTimeout.get(playerId);
        if (timeout != null && System.currentTimeMillis() > timeout) {
            this.removeChatListener(playerId);
            return false;
        }
        return true;
    }

    public void closeAllSessions() {
        if (this.signManager != null) {
            // empty if block
        }
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (!this.isWaitingForChatInput(playerId)) {
            return;
        }
        event.setCancelled(true);
        final String message = event.getMessage().trim();
        if (message.equalsIgnoreCase("cancel") || message.equalsIgnoreCase("cancel")) {
            this.removeChatListener(playerId);
            player.sendMessage(AuctionHouse.getInstance().getLangManager().getSearchCancelled());
            this.plugin.runForPlayer(player, () -> AuctionGUI.openAuctionHouse(player));
            return;
        }
        final Consumer<String> callback = this.chatListeners.remove(playerId);
        this.chatTimeout.remove(playerId);
        if (callback != null) {
            if (this.plugin.isFolia()) {
                this.plugin.runForPlayer(player, () -> callback.accept(message));
            } else {
                new BukkitRunnable(this){

                    public void run() {
                        callback.accept(message);
                    }
                }.runTask((Plugin)this.plugin);
            }
        }
    }

    public void startCleanupTask() {
        this.plugin.runTimer(() -> {
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<UUID, Long>> iterator = this.chatTimeout.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Long> entry = iterator.next();
                if (now <= entry.getValue()) continue;
                this.chatListeners.remove(entry.getKey());
                iterator.remove();
            }
        }, 1200L, 1200L);
    }
}

