package exe.gurbaksh.teams.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Sched;
import com.mojang.authlib.GameProfile;
import exe.gurbaksh.teams.GUI.TeamGUI;
import exe.gurbaksh.teams.Manager.DataManager;
import exe.gurbaksh.teams.Manager.TeamRankManager;
import exe.gurbaksh.teams.Team;
import java.lang.reflect.Field;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class TeamGUIManager {
    private final Team plugin;
    private final TeamGUI teamGUI;
    private final Map<UUID, PlayerSettings> playerSettings;
    private final Map<String, ItemStack> cachedPlayerHeads;
    private final Map<String, UUID> nameToUUIDCache;
    private final Map<UUID, Object> loadingTasks;
    private final Set<UUID> waitingForChatInput;

    public TeamGUIManager(Team plugin, TeamGUI teamGUI) {
        this.plugin = plugin;
        this.teamGUI = teamGUI;
        this.playerSettings = new ConcurrentHashMap<UUID, PlayerSettings>();
        this.cachedPlayerHeads = new ConcurrentHashMap<String, ItemStack>();
        this.nameToUUIDCache = new ConcurrentHashMap<String, UUID>();
        this.loadingTasks = new ConcurrentHashMap<UUID, Object>();
        this.waitingForChatInput = ConcurrentHashMap.newKeySet();
    }

    public PlayerSettings getPlayerSettings(UUID playerUuid) {
        return this.playerSettings.computeIfAbsent(playerUuid, k -> new PlayerSettings());
    }

    public void setSearchQuery(UUID playerUuid, String query) {
        this.getPlayerSettings(playerUuid).setSearchQuery(query);
    }

    public void setWaitingForChatInput(UUID playerUuid, boolean waiting) {
        if (waiting) {
            this.waitingForChatInput.add(playerUuid);
        } else {
            this.waitingForChatInput.remove(playerUuid);
        }
    }

    public boolean isWaitingForChatInput(UUID playerUuid) {
        return this.waitingForChatInput.contains(playerUuid);
    }

    public void resetPlayerSettings(Player player) {
        UUID uuid = player.getUniqueId();
        this.playerSettings.remove(uuid);
        this.waitingForChatInput.remove(uuid);
        Object task = this.loadingTasks.remove(uuid);
        if (task instanceof Sched.Handle) {
            ((Sched.Handle)task).cancel();
        }
    }

    public boolean isHeadCached(String playerName) {
        return this.cachedPlayerHeads.containsKey(playerName);
    }

    public ItemStack getCachedPlayerHead(String playerName, String teamName) {
        ItemStack head = this.cachedPlayerHeads.get(playerName);
        if (head != null) {
            head = head.clone();
            return head;
        }
        return this.createPlayerHead(playerName, teamName);
    }

    public void clearHeadCache() {
        this.cachedPlayerHeads.clear();
        this.nameToUUIDCache.clear();
        this.loadingTasks.values().forEach(task -> {
            if (task instanceof Sched.Handle) {
                ((Sched.Handle)task).cancel();
            }
        });
        this.loadingTasks.clear();
    }

    public void removeFromHeadCache(String playerName) {
        this.cachedPlayerHeads.remove(playerName);
        this.nameToUUIDCache.remove(playerName);
    }

    public void loadMissingHeadsAsync(final Player player, final DataManager team, List<String> allMembers, final List<String> missingHeads, final int page) {
        final UUID playerUUID = player.getUniqueId();
        if (this.loadingTasks.containsKey(playerUUID)) {
            Object oldTask = this.loadingTasks.get(playerUUID);
            if (oldTask instanceof Sched.Handle) {
                ((Sched.Handle)oldTask).cancel();
            }
            this.loadingTasks.remove(playerUUID);
        }
        final AtomicBoolean isRunning = new AtomicBoolean(true);
        final Runnable loadRunnable = new Runnable(){
            private int currentIndex = 0;
            {
            }

            @Override
            public void run() {
                if (!isRunning.get()) {
                    return;
                }
                if (this.currentIndex >= missingHeads.size()) {
                    TeamGUIManager.this.plugin.runTask(player, () -> TeamGUIManager.this.teamGUI.openTeamGUI(player, page));
                    isRunning.set(false);
                    TeamGUIManager.this.loadingTasks.remove(playerUUID);
                    return;
                }
                String memberName = (String)missingHeads.get(this.currentIndex);
                TeamGUIManager.this.plugin.runTaskAsynchronously(() -> {
                    ItemStack head = TeamGUIManager.this.createPlayerHead(memberName, team.getName());
                    TeamGUIManager.this.plugin.runTask(() -> {
                        if (isRunning.get() && !TeamGUIManager.this.cachedPlayerHeads.containsKey(memberName)) {
                            TeamGUIManager.this.cachedPlayerHeads.put(memberName, head);
                        }
                    });
                });
                ++this.currentIndex;
            }
        };
        final AtomicReference<Sched.Handle> handleRef = new AtomicReference<Sched.Handle>();
        Sched.Handle loadHandle = Sched.globalTimer((Plugin)this.plugin, () -> {
            if (!isRunning.get()) {
                Sched.Handle self = handleRef.get();
                if (self != null) {
                    self.cancel();
                }
                return;
            }
            loadRunnable.run();
        }, 0L, 5L);
        handleRef.set(loadHandle);
        this.loadingTasks.put(playerUUID, loadHandle);
        this.teamGUI.openPlaceholderGUI(player, team, allMembers, page);
    }

    public ItemStack createPlayerHead(String playerName, String teamName) {
        if (this.cachedPlayerHeads.containsKey(playerName)) {
            return this.cachedPlayerHeads.get(playerName).clone();
        }
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        Player onlinePlayer = Bukkit.getPlayer((String)playerName);
        if (onlinePlayer != null && (head = this.getHeadFromOnlinePlayer(onlinePlayer)) != null) {
            return head;
        }
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)playerName);
        if (offlinePlayer.hasPlayedBefore() && (head = this.getHeadFromOfflinePlayer(offlinePlayer)) != null) {
            return head;
        }
        UUID uuid = this.getUUIDFromName(playerName);
        if (uuid != null && (head = this.getHeadFromUUID(uuid, playerName)) != null) {
            return head;
        }
        return new ItemStack(Material.PLAYER_HEAD);
    }

    private ItemStack getHeadFromOnlinePlayer(Player player) {
        try {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer((OfflinePlayer)player);
                head.setItemMeta((ItemMeta)meta);
                return head;
            }
        }
        catch (Exception exception) { CoreLog.warn("TeamGUIManager", exception); }
        return null;
    }

    private ItemStack getHeadFromOfflinePlayer(OfflinePlayer offlinePlayer) {
        try {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(offlinePlayer);
                head.setItemMeta((ItemMeta)meta);
                return head;
            }
        }
        catch (Exception exception) { CoreLog.warn("TeamGUIManager", exception); }
        return null;
    }

    private UUID getUUIDFromName(String playerName) {
        UUID uuid;
        if (this.nameToUUIDCache.containsKey(playerName)) {
            return this.nameToUUIDCache.get(playerName);
        }
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)playerName);
        if (offlinePlayer.hasPlayedBefore() && (uuid = offlinePlayer.getUniqueId()) != null && uuid.version() != 0) {
            this.nameToUUIDCache.put(playerName, uuid);
            return uuid;
        }
        try {
            String uuidString;
            UUID uuid2;
            URL url = new URL("https://api.mojang.com/users/profiles/minecraft/" + playerName);
            Scanner scanner = new Scanner(url.openStream());
            String response = scanner.useDelimiter("\\A").next();
            scanner.close();
            if (response.contains("\"id\"") && (uuid2 = this.formatUUID(uuidString = response.split("\"id\":\"")[1].split("\"")[0])) != null) {
                this.nameToUUIDCache.put(playerName, uuid2);
                return uuid2;
            }
        }
        catch (Exception exception) { CoreLog.warn("TeamGUIManager", exception); }
        return null;
    }

    private ItemStack getHeadFromUUID(UUID uuid, String playerName) {
        try {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            if (meta != null) {
                GameProfile profile = new GameProfile(uuid, playerName);
                Field profileField = meta.getClass().getDeclaredField("profile");
                profileField.setAccessible(true);
                profileField.set(meta, profile);
                head.setItemMeta((ItemMeta)meta);
                return head;
            }
        }
        catch (Exception exception) { CoreLog.warn("TeamGUIManager", exception); }
        return null;
    }

    private UUID formatUUID(String uuidString) {
        try {
            if (uuidString.length() == 32) {
                String formatted = uuidString.substring(0, 8) + "-" + uuidString.substring(8, 12) + "-" + uuidString.substring(12, 16) + "-" + uuidString.substring(16, 20) + "-" + uuidString.substring(20, 32);
                return UUID.fromString(formatted);
            }
            if (uuidString.length() == 36) {
                return UUID.fromString(uuidString);
            }
        }
        catch (Exception exception) { CoreLog.warn("TeamGUIManager", exception); }
        return null;
    }

    public void sortMembers(List<String> members, SortOption option, String teamName) {
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        switch (option.ordinal()) {
            case 0: {
                if (team != null) {
                    members.sort((m1, m2) -> {
                        long t1 = team.getMemberJoinTime((String)m1);
                        long t2 = team.getMemberJoinTime((String)m2);
                        if (t1 == 0L) {
                            t1 = Long.MAX_VALUE;
                        }
                        if (t2 == 0L) {
                            t2 = Long.MAX_VALUE;
                        }
                        return Long.compare(t1, t2);
                    });
                    break;
                }
                members.sort(String.CASE_INSENSITIVE_ORDER);
                break;
            }
            case 1: {
                members.sort((m1, m2) -> {
                    int permCount2;
                    DataManager teamData = this.plugin.getTeamManager().getTeamByName(teamName);
                    if (teamData == null) {
                        return m1.compareToIgnoreCase((String)m2);
                    }
                    boolean isOwner1 = teamData.isLeader((String)m1);
                    boolean isOwner2 = teamData.isLeader((String)m2);
                    if (isOwner1 && !isOwner2) {
                        return -1;
                    }
                    if (!isOwner1 && isOwner2) {
                        return 1;
                    }
                    int permCount1 = this.countPermissions((String)m1, teamName);
                    if (permCount1 != (permCount2 = this.countPermissions((String)m2, teamName))) {
                        return Integer.compare(permCount2, permCount1);
                    }
                    return m1.compareToIgnoreCase((String)m2);
                });
                break;
            }
            case 2: {
                members.sort(String.CASE_INSENSITIVE_ORDER);
                break;
            }
            case 3: {
                members.sort((m1, m2) -> {
                    boolean online2;
                    boolean online1 = Bukkit.getPlayer((String)m1) != null;
                    boolean bl = online2 = Bukkit.getPlayer((String)m2) != null;
                    if (online1 && !online2) {
                        return -1;
                    }
                    if (!online1 && online2) {
                        return 1;
                    }
                    return m1.compareToIgnoreCase((String)m2);
                });
            }
        }
    }

    private int countPermissions(String playerName, String teamName) {
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        if (team == null) {
            return 0;
        }
        if (team.isLeader(playerName)) {
            return 100;
        }
        int count = 0;
        TeamRankManager rankManager = this.plugin.getRankManager();
        if (rankManager.hasPermission(playerName, teamName, "pvp_toggle")) {
            ++count;
        }
        if (rankManager.hasPermission(playerName, teamName, "home_access")) {
            ++count;
        }
        if (rankManager.hasPermission(playerName, teamName, "home_set")) {
            ++count;
        }
        if (rankManager.hasPermission(playerName, teamName, "manage_members")) {
            ++count;
        }
        if (rankManager.hasPermission(playerName, teamName, "delete_team")) {
            ++count;
        }
        return count;
    }

    public static class PlayerSettings {
        private int currentPage = 0;
        private String searchQuery = "";
        private SortOption sortOption = SortOption.ONLINE_MEMBERS;

        public int getCurrentPage() {
            return this.currentPage;
        }

        public void setCurrentPage(int page) {
            this.currentPage = page;
        }

        public String getSearchQuery() {
            return this.searchQuery;
        }

        public void setSearchQuery(String query) {
            this.searchQuery = query;
        }

        public SortOption getSortOption() {
            return this.sortOption;
        }

        public void setSortOption(SortOption option) {
            this.sortOption = option;
        }
    }

    public static enum SortOption {
        JOIN_DATE("Join Date"),
        PERMISSIONS("Permissions"),
        ALPHABETICALLY("Alphabetically"),
        ONLINE_MEMBERS("Online Members");

        private final String displayName;

        private SortOption(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return this.displayName;
        }
    }
}

