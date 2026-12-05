package exe.gurbaksh.baltop.managers;

import exe.gurbaksh.baltop.Baltop;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class SearchManager {
    private final Baltop plugin;
    private final ConcurrentHashMap<UUID, String> searchQueries = new ConcurrentHashMap();
    private final ConcurrentHashMap<UUID, Boolean> waitingForSearch = new ConcurrentHashMap();

    public SearchManager(Baltop plugin) {
        this.plugin = plugin;
    }

    public void openSearchGUI(Player player, Runnable onComplete) {
        boolean useSignAPI = this.plugin.getConfigManager().useSignAPI();
        boolean useChatAPI = this.plugin.getConfigManager().useChatAPI();
        if (useSignAPI && !useChatAPI) {
            this.openSignSearch(player, onComplete);
        } else if (!useSignAPI && useChatAPI) {
            this.openChatSearch(player, onComplete);
        } else if (useSignAPI && useChatAPI) {
            this.openSignSearch(player, onComplete);
        } else {
            this.openChatSearch(player, onComplete);
        }
    }

    private void openSignSearch(Player player, Runnable onComplete) {
        List<String> signLines = this.plugin.getConfigManager().getSignGUILines();
        String[] lines = new String[4];
        for (int i = 0; i < 4; ++i) {
            String line;
            lines[i] = i < signLines.size() ? ((line = signLines.get(i)) != null ? line : "") : "";
        }
        this.plugin.getSignManager().openSignEditor(player, lines, (p, input) -> {
            String searchTerm = input.trim();
            if (searchTerm.isEmpty()) {
                p.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }
            if (searchTerm.equalsIgnoreCase("cancel")) {
                p.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }
            this.setSearchQuery(p.getUniqueId(), searchTerm);
            this.plugin.getSoundManager().playSound((Player)p, "click-sound");
            if (onComplete != null) {
                Bukkit.getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> {
                    String query = this.getSearchQuery(p.getUniqueId());
                    this.plugin.getBaltopGUI().openSearchResults((Player)p, query);
                }, 1L);
            }
        });
    }

    private void openChatSearch(Player player, Runnable onComplete) {
        UUID playerId = player.getUniqueId();
        if (this.isWaitingForSearch(playerId)) {
            return;
        }
        this.setWaitingForSearch(playerId, true);
        player.sendMessage(this.plugin.getLangManager().getMessage("chat-input"));
        if (onComplete != null) {
            this.plugin.getGUIListener().setSearchCallback(playerId, () -> {
                String query = this.getSearchQuery(playerId);
                this.plugin.getBaltopGUI().openSearchResults(player, query);
            });
        }
    }

    public void handleChatSearch(Player player, String message, Runnable onComplete) {
        UUID playerId = player.getUniqueId();
        if (!this.isWaitingForSearch(playerId)) {
            return;
        }
        this.setWaitingForSearch(playerId, false);
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        if (message.equalsIgnoreCase("clear")) {
            this.clearSearchQuery(playerId);
            player.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
        } else {
            this.setSearchQuery(playerId, message);
        }
        if (onComplete != null) {
            onComplete.run();
        }
    }

    public void setSearchQuery(UUID playerId, String query) {
        if (query == null || query.isEmpty()) {
            this.searchQueries.remove(playerId);
        } else {
            this.searchQueries.put(playerId, query);
        }
    }

    public String getSearchQuery(UUID playerId) {
        return this.searchQueries.getOrDefault(playerId, "");
    }

    public void clearSearchQuery(UUID playerId) {
        this.searchQueries.remove(playerId);
    }

    public void setWaitingForSearch(UUID playerId, boolean waiting) {
        if (waiting) {
            this.waitingForSearch.put(playerId, true);
        } else {
            this.waitingForSearch.remove(playerId);
        }
    }

    public boolean isWaitingForSearch(UUID playerId) {
        return this.waitingForSearch.containsKey(playerId);
    }

    public void clearAll() {
        this.searchQueries.clear();
        this.waitingForSearch.clear();
    }
}

