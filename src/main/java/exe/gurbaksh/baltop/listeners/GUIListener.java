package exe.gurbaksh.baltop.listeners;

import exe.gurbaksh.baltop.Baltop;
import exe.gurbaksh.baltop.gui.BaltopGUIHolder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class GUIListener
implements Listener {
    private final Baltop plugin;
    private final Map<UUID, Runnable> searchCallbacks = new HashMap<UUID, Runnable>();
    private final Map<String, Integer> buttonSlotCache = new ConcurrentHashMap<String, Integer>();
    private int cachedPlayersPerPage = 0;
    private final Map<UUID, Long> lastClickTime = new ConcurrentHashMap<UUID, Long>();
    private final long CLICK_COOLDOWN = 200L;
    private final Map<UUID, Map<Integer, UUID>> playerSlotToUUID = new ConcurrentHashMap<UUID, Map<Integer, UUID>>();
    private final Map<UUID, String> playerNameCache = new ConcurrentHashMap<UUID, String>();
    private int cachedTotalPages = 0;
    private long lastTotalUpdate = 0L;
    private final long TOTAL_CACHE_TIME = 5000L;
    private final Map<UUID, Long> lastRefreshTime = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Integer> refreshCount = new ConcurrentHashMap<UUID, Integer>();
    private final long REFRESH_WINDOW = 1000L;
    private final Map<UUID, Integer> currentPageCache = new ConcurrentHashMap<UUID, Integer>();

    public GUIListener(Baltop plugin) {
        this.plugin = plugin;
        this.loadButtonSlots();
        this.loadPlayersPerPage();
    }

    public void setSlotToUUID(UUID playerId, Map<Integer, UUID> slotToUUID) {
        this.playerSlotToUUID.put(playerId, slotToUUID);
    }

    private void removeSlotToUUID(UUID playerId) {
        this.playerSlotToUUID.remove(playerId);
    }

    private void loadButtonSlots() {
        this.buttonSlotCache.put("back", this.plugin.getConfigManager().getGUIConfig().getInt("menu.items.back.slot", -1));
        this.buttonSlotCache.put("next", this.plugin.getConfigManager().getGUIConfig().getInt("menu.items.next.slot", -1));
        this.buttonSlotCache.put("refresh", this.plugin.getConfigManager().getGUIConfig().getInt("menu.items.refresh.slot", -1));
        this.buttonSlotCache.put("search", this.plugin.getConfigManager().getGUIConfig().getInt("menu.items.search.slot", -1));
    }

    private void loadPlayersPerPage() {
        String playersRange = this.plugin.getConfigManager().getGUIConfig().getString("menu.players", "0-44");
        if (playersRange.contains("-")) {
            String[] parts = playersRange.split("-");
            try {
                int start = Integer.parseInt(parts[0]);
                int end = Integer.parseInt(parts[1]);
                this.cachedPlayersPerPage = end - start + 1;
            }
            catch (NumberFormatException e) {
                this.cachedPlayersPerPage = 45;
            }
        } else {
            this.cachedPlayersPerPage = 45;
        }
    }

    private String getCachedPlayerName(UUID uuid) {
        OfflinePlayer offlinePlayer;
        String name = this.playerNameCache.get(uuid);
        if (name == null && (name = (offlinePlayer = Bukkit.getOfflinePlayer((UUID)uuid)).getName()) != null) {
            this.playerNameCache.put(uuid, name);
        }
        return name;
    }

    private int getCachedTotalPages() {
        long now = System.currentTimeMillis();
        if (now - this.lastTotalUpdate > 5000L) {
            int totalPlayers = this.plugin.getEconomyManager().getTotalPlayersWithMoney();
            int maxPlayersPerPage = this.plugin.getConfigManager().getRefreshLimit();
            int playersPerPage = Math.min(this.cachedPlayersPerPage, maxPlayersPerPage);
            this.cachedTotalPages = (totalPlayers + playersPerPage - 1) / playersPerPage;
            int maxPages = this.plugin.getConfigManager().getMaxPages();
            if (this.cachedTotalPages > maxPages) {
                this.cachedTotalPages = maxPages;
            }
            this.lastTotalUpdate = now;
        }
        return this.cachedTotalPages;
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (!(event.getView().getTopInventory().getHolder() instanceof BaltopGUIHolder)) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        if (slot < 0) {
            return;
        }
        String title = event.getView().getTitle();
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastClick = this.lastClickTime.get(uuid);
        if (lastClick != null && now - lastClick < 200L) {
            return;
        }
        this.lastClickTime.put(uuid, now);
        int buttonSlot = this.getButtonSlotFast(slot);
        if (buttonSlot == 1) {
            this.handleBackButton(player, title);
        } else if (buttonSlot == 2) {
            this.handleNextButton(player, title);
        } else if (buttonSlot == 3) {
            this.handleRefreshButton(player, title);
        } else if (buttonSlot == 4) {
            this.handleSearchButton(player);
        } else {
            this.handlePlayerHeadClick(player, slot);
        }
    }

    private int getButtonSlotFast(int slot) {
        if (slot == this.buttonSlotCache.getOrDefault("back", -1)) {
            return 1;
        }
        if (slot == this.buttonSlotCache.getOrDefault("next", -1)) {
            return 2;
        }
        if (slot == this.buttonSlotCache.getOrDefault("refresh", -1)) {
            return 3;
        }
        if (slot == this.buttonSlotCache.getOrDefault("search", -1)) {
            return 4;
        }
        return 0;
    }

    private void handlePlayerHeadClick(Player player, int slot) {
        Map<Integer, UUID> slotMap = this.playerSlotToUUID.get(player.getUniqueId());
        if (slotMap == null) {
            return;
        }
        UUID clickedUUID = slotMap.get(slot);
        if (clickedUUID == null) {
            return;
        }
        String playerName = this.getCachedPlayerName(clickedUUID);
        if (playerName != null) {
            String command = this.plugin.getBaltopGUI().getPlayerCommand().replace("%player%", playerName);
            player.performCommand(command);
        }
    }

    private void handleBackButton(Player player, String title) {
        this.playClickSound(player);
        int currentPage = this.getCurrentPage(player);
        if (currentPage > 1) {
            int newPage = currentPage - 1;
            this.currentPageCache.put(player.getUniqueId(), newPage);
            this.plugin.runTask(player, () -> this.plugin.getBaltopGUI().open(player, newPage));
        }
    }

    private void handleNextButton(Player player, String title) {
        this.playClickSound(player);
        int currentPage = this.getCurrentPage(player);
        int totalPages = this.getCachedTotalPages();
        if (currentPage < totalPages) {
            int newPage = currentPage + 1;
            this.currentPageCache.put(player.getUniqueId(), newPage);
            this.plugin.runTask(player, () -> this.plugin.getBaltopGUI().open(player, newPage));
        }
    }

    private void handleRefreshButton(Player player, String title) {
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastRefresh = this.lastRefreshTime.get(uuid);
        if (lastRefresh != null && now - lastRefresh < 1000L) {
            int count = this.refreshCount.getOrDefault(uuid, 0) + 1;
            this.refreshCount.put(uuid, count);
            int maxReload = this.plugin.getConfigManager().getRefreshLimit();
            if (count > maxReload) {
                return;
            }
        } else {
            this.refreshCount.put(uuid, 1);
            this.lastRefreshTime.put(uuid, now);
        }
        this.playClickSound(player);
        int currentPage = this.getCurrentPage(player);
        this.plugin.getEconomyManager().clearRefreshCache();
        this.plugin.getEconomyManager().refreshTopPlayers(this.plugin.getConfigManager().getRefreshLimit());
        this.plugin.runTask(player, () -> this.plugin.getBaltopGUI().openWithRefresh(player, currentPage));
    }

    private void handleSearchButton(Player player) {
        this.playClickSound(player);
        if (player.hasPermission("baltop.use")) {
            player.closeInventory();
            this.plugin.getSearchManager().openSearchGUI(player, () -> this.plugin.runTask(player, () -> this.plugin.getBaltopGUI().open(player, 1)));
        } else {
            player.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
        }
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.plugin.getSearchManager().isWaitingForSearch(uuid)) {
            event.setCancelled(true);
            String message = event.getMessage();
            Runnable callback = this.searchCallbacks.get(uuid);
            this.plugin.getSearchManager().handleChatSearch(player, message, () -> {
                if (callback != null) {
                    callback.run();
                }
                this.searchCallbacks.remove(uuid);
            });
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        this.searchCallbacks.remove(uuid);
        this.lastClickTime.remove(uuid);
        this.lastRefreshTime.remove(uuid);
        this.refreshCount.remove(uuid);
        this.currentPageCache.remove(uuid);
        this.removeSlotToUUID(uuid);
        this.plugin.getSearchManager().setWaitingForSearch(uuid, false);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            UUID uuid = event.getPlayer().getUniqueId();
            this.lastClickTime.remove(uuid);
        }
    }

    public void setSearchCallback(UUID playerId, Runnable callback) {
        this.searchCallbacks.put(playerId, callback);
    }

    private int getCurrentPage(Player player) {
        UUID uuid = player.getUniqueId();
        return this.currentPageCache.getOrDefault(uuid, 1);
    }

    public void setCurrentPage(UUID playerId, int page) {
        this.currentPageCache.put(playerId, page);
    }

    private void playClickSound(Player player) {
        String clickSound = this.plugin.getConfigManager().getClickSound();
        if (clickSound != null && !clickSound.equals("none") && !clickSound.isEmpty()) {
            this.plugin.getSoundManager().playSound(player, "click-sound");
        }
    }
}

