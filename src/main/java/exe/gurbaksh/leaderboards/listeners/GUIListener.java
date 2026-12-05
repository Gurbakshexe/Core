package exe.gurbaksh.leaderboards.listeners;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.leaderboards.Leaderboards;
import exe.gurbaksh.leaderboards.managers.DataManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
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
    private final Leaderboards plugin;
    private final Map<UUID, String> waitingForSearch = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, Long> lastClickTime = new ConcurrentHashMap<UUID, Long>();
    private final long CLICK_COOLDOWN = 200L;
    private final String MAIN_MENU_TITLE = ColorUtils.color("&8\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05\ua731");

    public GUIListener(Leaderboards plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onInventoryClick(InventoryClickEvent event) {
        boolean isLeaderboard;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        String title = event.getView().getTitle();
        boolean isMainMenu = title.equals(this.MAIN_MENU_TITLE);
        boolean bl = isLeaderboard = title.contains("Leaderboard") || title.contains("\u029f\u1d07\u1d00\u1d05\u1d07\u0280\u0299\u1d0f\u1d00\u0280\u1d05") || title.contains("\u1d0d\u1d0f\u0455\u1d1b");
        if (!isMainMenu && !isLeaderboard) {
            return;
        }
        event.setCancelled(true);
        int slot = event.getSlot();
        if (slot < 0) {
            return;
        }
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (this.lastClickTime.containsKey(uuid) && now - this.lastClickTime.get(uuid) < 200L) {
            return;
        }
        this.lastClickTime.put(uuid, now);
        if (isMainMenu) {
            this.handleMainMenuClick(player, slot);
        } else {
            this.handleLeaderboardClick(player, title, slot);
        }
    }

    private void handleMainMenuClick(Player player, int slot) {
        Map<Integer, String> slotToLeaderboard = this.getMainMenuSlots();
        if (slotToLeaderboard.containsKey(slot)) {
            String leaderboardType = slotToLeaderboard.get(slot);
            this.plugin.getSoundManager().playSound(player, "click-sound");
            this.plugin.getLeaderboardGUI().openLeaderboard(player, leaderboardType, 1);
        }
    }

    private Map<Integer, String> getMainMenuSlots() {
        HashMap<Integer, String> slots = new HashMap<Integer, String>();
        slots.put(10, "money");
        slots.put(11, "deaths");
        slots.put(12, "playtime");
        slots.put(13, "blocks-placed");
        slots.put(14, "blocks-broken");
        slots.put(15, "mobs-killed");
        slots.put(16, "player-kills");
        return slots;
    }

    private void handleLeaderboardClick(Player player, String title, int slot) {
        UUID clickedUUID;
        String leaderboardType = this.extractLeaderboardType(title);
        if (leaderboardType == null) {
            return;
        }
        Map<Integer, UUID> slotMap = this.plugin.getLeaderboardGUI().getOpenInventory(player.getUniqueId());
        if (slotMap != null && slotMap.containsKey(slot) && (clickedUUID = slotMap.get(slot)) != null) {
            String command;
            this.plugin.getSoundManager();
            OfflinePlayer target = Bukkit.getOfflinePlayer((UUID)clickedUUID);
            String playerName = target.getName();
            if (playerName == null) {
                playerName = clickedUUID.toString().substring(0, 8);
            }
            if ((command = this.getPlayerCommand(leaderboardType).replace("%player%", playerName)).startsWith("/")) {
                command = command.substring(1);
            }
            String finalCommand = command;
            this.plugin.runTask(player, () -> player.performCommand(finalCommand));
            return;
        }
        int currentPage = this.extractPageFromTitle(title);
        FileConfiguration guiConfig = this.plugin.getConfigManager().getLeaderboardGUI(leaderboardType);
        if (guiConfig == null) {
            return;
        }
        int backSlot = guiConfig.getInt("items.back.slot", -1);
        if (slot == backSlot) {
            this.plugin.getSoundManager().playSound(player, "click-sound");
            if (currentPage > 1) {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, leaderboardType, currentPage - 1);
            } else {
                this.plugin.getLeaderboardGUI().openMainMenu(player);
            }
            return;
        }
        int nextSlot = guiConfig.getInt("items.next.slot", -1);
        if (slot == nextSlot) {
            this.plugin.getSoundManager().playSound(player, "click-sound");
            int totalPlayers = this.plugin.getDataManager().getTotalPlayersWithStat(DataManager.StatType.fromGuiName(leaderboardType));
            String playerRange = guiConfig.getString("players", "0-44");
            int playersPerPage = this.getPlayersPerPage(playerRange);
            int totalPages = (int)Math.ceil((double)totalPlayers / (double)playersPerPage);
            if (currentPage < totalPages) {
                this.plugin.getLeaderboardGUI().openLeaderboard(player, leaderboardType, currentPage + 1);
            }
            return;
        }
        int refreshSlot = guiConfig.getInt("items.refresh.slot", -1);
        if (slot == refreshSlot) {
            this.plugin.getSoundManager().playSound(player, "click-sound");
            this.plugin.getDataManager().clearCache();
            this.plugin.getLeaderboardGUI().openLeaderboard(player, leaderboardType, currentPage);
            return;
        }
        int searchSlot = guiConfig.getInt("items.search.slot", -1);
        if (slot == searchSlot) {
            this.plugin.getSoundManager().playSound(player, "click-sound");
            this.startSearch(player, leaderboardType, currentPage);
        }
    }

    private void startSearch(Player player, String leaderboardType, int currentPage) {
        if (!player.hasPermission("leaderboards.use")) {
            player.sendMessage(this.plugin.getLangManager().getMessage("no-permissions"));
            return;
        }
        UUID uuid = player.getUniqueId();
        this.waitingForSearch.put(uuid, leaderboardType);
        boolean useSignAPI = this.plugin.getConfigManager().useSignAPI();
        if (useSignAPI) {
            List<String> signLines = this.plugin.getConfigManager().getSignGUILines();
            String[] lines = new String[4];
            for (int i = 0; i < 4 && i < signLines.size(); ++i) {
                lines[i] = signLines.get(i);
            }
            int page = currentPage;
            this.plugin.getSignManager().openSignEditor(player, lines, (p, input) -> {
                String searchTerm = input.trim();
                this.waitingForSearch.remove(p.getUniqueId());
                if (searchTerm.isEmpty() || searchTerm.equalsIgnoreCase("cancel")) {
                    p.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
                    this.plugin.getLeaderboardGUI().openLeaderboard((Player)p, leaderboardType, page);
                } else {
                    this.plugin.getLeaderboardGUI().openSearchResults((Player)p, leaderboardType, searchTerm, 1);
                }
            });
        } else {
            player.closeInventory();
            player.sendMessage(this.plugin.getLangManager().getMessage("chat-input"));
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.waitingForSearch.containsKey(uuid)) {
            event.setCancelled(true);
            String leaderboardType = this.waitingForSearch.remove(uuid);
            String message = event.getMessage();
            if (message.equalsIgnoreCase("cancel")) {
                player.sendMessage(this.plugin.getLangManager().getMessage("search-cancelled"));
                this.plugin.runTask(player, () -> this.plugin.getLeaderboardGUI().openLeaderboard(player, leaderboardType, 1));
            } else {
                this.plugin.runTask(player, () -> this.plugin.getLeaderboardGUI().openSearchResults(player, leaderboardType, message, 1));
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        this.waitingForSearch.remove(uuid);
        this.lastClickTime.remove(uuid);
        this.plugin.getLeaderboardGUI().removeOpenInventory(uuid);
    }

    private String extractLeaderboardType(String title) {
        if (title.contains("\u1d0d\u1d0f\u0274\u1d07\u028f")) {
            return "money";
        }
        if (title.contains("\u1d05\u1d07\u1d00\u1d1b\u029c\ua731")) {
            return "deaths";
        }
        if (title.contains("\u1d18\u029f\u1d00\u028f\u1d1b\u026a\u1d0d\u1d07")) {
            return "playtime";
        }
        if (title.contains("\u0299\u029f\u1d0f\u1d04\u1d0b\ua731 \u1d18\u029f\u1d00\u1d04\u1d07\u1d05")) {
            return "blocks-placed";
        }
        if (title.contains("\u0299\u029f\u1d0f\u1d04\u1d0b\ua731 \u0299\u0280\u1d0f\u1d0b\u1d07\u0274")) {
            return "blocks-broken";
        }
        if (title.contains("\u1d0d\u1d0f\u0299\ua731 \u1d0b\u026a\u029f\u029f\u1d07\u1d05")) {
            return "mobs-killed";
        }
        if (title.contains("\u1d18\u029f\u1d00\u028f\u1d07\u0280 \u1d0b\u026a\u029f\u029f\ua731")) {
            return "player-kills";
        }
        return "money";
    }

    private int extractPageFromTitle(String title) {
        try {
            int start;
            int end;
            int pageIndex = title.indexOf("Page ");
            if (pageIndex == -1) {
                return 1;
            }
            for (end = start = pageIndex + 5; end < title.length() && Character.isDigit(title.charAt(end)); ++end) {
            }
            if (end > start) {
                return Integer.parseInt(title.substring(start, end));
            }
        }
        catch (Exception exception) { CoreLog.warn("GUIListener", exception); }
        return 1;
    }

    private int getPlayersPerPage(String range) {
        if (range.contains("-")) {
            String[] parts = range.split("-");
            try {
                int start = Integer.parseInt(parts[0]);
                int end = Integer.parseInt(parts[1]);
                return end - start + 1;
            }
            catch (NumberFormatException e) {
                return 45;
            }
        }
        return 45;
    }

    private String getPlayerCommand(String leaderboardType) {
        FileConfiguration guiConfig = this.plugin.getConfigManager().getLeaderboardGUI(leaderboardType);
        if (guiConfig != null) {
            return guiConfig.getString("items.player.command", "stats %player%");
        }
        return "stats %player%";
    }
}

