package exe.gurbaksh.homes.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.homes.Home;
import exe.gurbaksh.homes.Manager.DataManager;
import exe.gurbaksh.homes.Manager.GUIManager;
import exe.gurbaksh.homes.Manager.LangManager;
import exe.gurbaksh.homes.Manager.SoundManager;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class MainGUI
implements Listener {
    private final Home plugin;
    private final LangManager langManager;
    private final SoundManager soundManager;
    private final GUIManager guiManager;
    private final DataManager dataManager;
    private final HashMap<UUID, HashMap<Integer, Location>> playerHomes;
    private final HashMap<UUID, Boolean> teleportingPlayers;
    private final HashMap<UUID, Integer> deleteConfirmations;
    private final HashMap<UUID, UUID> viewingPlayer;
    private final HashMap<UUID, HashMap<Integer, String>> homeNames;
    private final HashMap<UUID, HashMap<Integer, Location>> tempOfflineHomes;
    private final HashMap<UUID, HashMap<Integer, String>> tempOfflineNames;
    private final HashMap<UUID, String> tempOfflinePlayerName;
    private Boolean worldGuardEnabled = null;
    private List<String> blockedWorlds;
    private List<String> blockedRegions;
    private final InventoryHolder mainHolder = new InventoryHolder(this){

        public Inventory getInventory() {
            return null;
        }
    };
    private final InventoryHolder confirmHolder = new InventoryHolder(this){

        public Inventory getInventory() {
            return null;
        }
    };

    public MainGUI(Home plugin, LangManager langManager, SoundManager soundManager, GUIManager guiManager, DataManager dataManager) {
        this.plugin = plugin;
        this.langManager = langManager;
        this.soundManager = soundManager;
        this.guiManager = guiManager;
        this.dataManager = dataManager;
        this.playerHomes = new HashMap();
        this.teleportingPlayers = new HashMap();
        this.deleteConfirmations = new HashMap();
        this.viewingPlayer = new HashMap();
        this.homeNames = new HashMap();
        this.tempOfflineHomes = new HashMap();
        this.tempOfflineNames = new HashMap();
        this.tempOfflinePlayerName = new HashMap();
        this.loadBlockedConfig();
    }

    public void loadBlockedConfig() {
        this.blockedWorlds = this.plugin.getConfig().getStringList("block-world");
        this.blockedRegions = this.plugin.getConfig().getStringList("block-world-guard");
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private void checkWorldGuard() {
        if (this.worldGuardEnabled != null) {
            return;
        }
        try {
            this.worldGuardEnabled = CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "WorldGuard") != null;
            if (!this.worldGuardEnabled.booleanValue()) return;
        }
        catch (Throwable t) {
            this.worldGuardEnabled = false;
        }
    }

    private boolean isInBlockedRegion(Location location) {
        if (this.worldGuardEnabled == null) {
            this.checkWorldGuard();
        }
        if (!this.worldGuardEnabled.booleanValue()) {
            return false;
        }
        try {
            return this.checkWorldGuardRegion(location);
        }
        catch (Throwable t) {
            this.worldGuardEnabled = false;
            return false;
        }
    }

    private boolean checkWorldGuardRegion(Location location) {
        World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
        BlockVector3 blockVector = BukkitAdapter.asBlockVector((Location)location);
        com.sk89q.worldedit.util.Location weLocation = new com.sk89q.worldedit.util.Location((Extent)world, (double)blockVector.getX(), (double)blockVector.getY(), (double)blockVector.getZ());
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();
        ApplicableRegionSet regions = query.getApplicableRegions(weLocation);
        for (ProtectedRegion region : regions) {
            if (!this.blockedRegions.contains(region.getId())) continue;
            return true;
        }
        return false;
    }

    private String getRegionAtLocation(Location location) {
        if (this.worldGuardEnabled == null || !this.worldGuardEnabled.booleanValue()) {
            return null;
        }
        try {
            World world = BukkitAdapter.adapt((org.bukkit.World)location.getWorld());
            BlockVector3 blockVector = BukkitAdapter.asBlockVector((Location)location);
            com.sk89q.worldedit.util.Location weLocation = new com.sk89q.worldedit.util.Location((Extent)world, (double)blockVector.getX(), (double)blockVector.getY(), (double)blockVector.getZ());
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(weLocation);
            for (ProtectedRegion region : regions) {
                if (!this.blockedRegions.contains(region.getId())) continue;
                return region.getId();
            }
        }
        catch (Throwable throwable) { CoreLog.warn("MainGUI", throwable); }
        return null;
    }

    public boolean canSetHomeAtLocation(Player player, Location location) {
        String worldName;
        if (this.blockedRegions != null && !this.blockedRegions.isEmpty() && this.isInBlockedRegion(location)) {
            String regionName = this.getRegionAtLocation(location);
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("region", regionName != null ? regionName : "unknown");
            this.langManager.sendMessage(player, "messages.region-blocked", placeholders);
            return false;
        }
        if (this.blockedWorlds != null && !this.blockedWorlds.isEmpty() && this.blockedWorlds.contains(worldName = location.getWorld().getName())) {
            HashMap<String, String> placeholders = new HashMap<String, String>();
            placeholders.put("world", worldName);
            this.langManager.sendMessage(player, "messages.world-blocked", placeholders);
            return false;
        }
        return true;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.loadPlayerData(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        this.savePlayerData(player);
        this.playerHomes.remove(player.getUniqueId());
        this.teleportingPlayers.remove(player.getUniqueId());
        this.deleteConfirmations.remove(player.getUniqueId());
        this.viewingPlayer.remove(player.getUniqueId());
        this.homeNames.remove(player.getUniqueId());
        this.tempOfflineHomes.remove(player.getUniqueId());
        this.tempOfflineNames.remove(player.getUniqueId());
        this.tempOfflinePlayerName.remove(player.getUniqueId());
    }

    public void loadPlayerData(Player player) {
        HashMap<Integer, Location> homes = this.dataManager.loadPlayerData(player);
        this.playerHomes.put(player.getUniqueId(), homes);
        HashMap<Integer, String> names = this.dataManager.loadHomeNames(player);
        if (names != null && !names.isEmpty()) {
            this.homeNames.put(player.getUniqueId(), names);
        }
    }

    public void savePlayerData(Player player) {
        HashMap<Integer, Location> homes = this.playerHomes.get(player.getUniqueId());
        if (homes != null) {
            this.dataManager.savePlayerData(player, homes);
        }
    }

    public HashMap<Integer, Location> getPlayerHomes(UUID playerId) {
        return this.playerHomes.getOrDefault(playerId, new HashMap());
    }

    public HashMap<Integer, String> getHomeNames(Player player) {
        return this.homeNames.getOrDefault(player.getUniqueId(), new HashMap());
    }

    public void setHome(Player player, int homeNumber, Location location) {
        if (!this.canSetHomeAtLocation(player, location)) {
            return;
        }
        UUID playerId = player.getUniqueId();
        if (!this.playerHomes.containsKey(playerId)) {
            this.playerHomes.put(playerId, new HashMap());
        }
        this.playerHomes.get(playerId).put(homeNumber, location);
        this.dataManager.savePlayerData(player, this.playerHomes.get(playerId));
    }

    public Location getHome(Player player, int homeNumber) {
        UUID playerId = player.getUniqueId();
        if (this.playerHomes.containsKey(playerId)) {
            return this.playerHomes.get(playerId).get(homeNumber);
        }
        return null;
    }

    public void deleteHome(Player player, int homeNumber) {
        UUID playerId = player.getUniqueId();
        if (this.playerHomes.containsKey(playerId)) {
            this.playerHomes.get(playerId).remove(homeNumber);
            this.dataManager.savePlayerData(player, this.playerHomes.get(playerId));
        }
        this.dataManager.deleteHome(player, homeNumber);
        if (this.homeNames.containsKey(playerId)) {
            this.homeNames.get(playerId).remove(homeNumber);
            this.dataManager.saveHomeName(player, homeNumber, null);
        }
    }

    public boolean hasHome(Player player, int homeNumber) {
        UUID playerId = player.getUniqueId();
        if (this.playerHomes.containsKey(playerId)) {
            return this.playerHomes.get(playerId).containsKey(homeNumber);
        }
        return false;
    }

    public int getMaxHomes(Player player) {
        int maxSlots;
        int defaultMax = this.plugin.getConfig().getInt("homes.default-max-homes", 3);
        for (int i = maxSlots = this.guiManager.getHomeBedSlots().size(); i >= 1; --i) {
            if (!player.hasPermission("home.limit." + i)) continue;
            return i;
        }
        return defaultMax;
    }

    public boolean canSetHome(Player player, int homeNumber) {
        return homeNumber <= this.getMaxHomes(player);
    }

    public void setTeleporting(Player player, boolean teleporting) {
        this.teleportingPlayers.put(player.getUniqueId(), teleporting);
    }

    public boolean isTeleporting(Player player) {
        return this.teleportingPlayers.getOrDefault(player.getUniqueId(), false);
    }

    public void renameHome(Player player, int homeNumber, String newName) {
        UUID playerId = player.getUniqueId();
        if (!this.homeNames.containsKey(playerId)) {
            this.homeNames.put(playerId, new HashMap());
        }
        this.homeNames.get(playerId).put(homeNumber, newName);
        this.dataManager.saveHomeName(player, homeNumber, newName);
    }

    public String getHomeName(Player player, int homeNumber) {
        UUID playerId = player.getUniqueId();
        if (this.homeNames.containsKey(playerId) && this.homeNames.get(playerId).containsKey(homeNumber)) {
            return this.homeNames.get(playerId).get(homeNumber);
        }
        return null;
    }

    public void startRename(Player player, int homeNumber) {
        if (!this.hasHome(player, homeNumber)) {
            this.langManager.sendMessage(player, "messages.home-not-found");
            return;
        }
        String currentName = this.getHomeName(player, homeNumber);
        this.plugin.getSignManager().openSignEditor(player, (p, input) -> this.finishRename((Player)p, homeNumber, (String)input));
    }

    public void finishRename(Player player, int homeNumber, String newName) {
        if (newName.length() > 20) {
            this.langManager.sendMessage(player, "messages.rename-too-long");
            this.openHomeGUI(player);
            return;
        }
        if (newName.matches(".*[&%$#@<>{}].*")) {
            this.langManager.sendMessage(player, "messages.rename-invalid-chars");
            this.openHomeGUI(player);
            return;
        }
        this.renameHome(player, homeNumber, newName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("home", String.valueOf(homeNumber));
        placeholders.put("name", newName);
        this.langManager.sendMessage(player, "messages.rename-success", placeholders);
        this.openHomeGUI(player);
    }

    public void openHomeGUI(Player player) {
        try {
            Inventory inventory = Bukkit.createInventory((InventoryHolder)this.mainHolder, (int)this.guiManager.getMainGUISize(), (String)this.guiManager.getMainGUITitle());
            List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
            List<Integer> dyeSlots = this.guiManager.getHomeDyeSlots();
            int totalHomes = bedSlots.size();
            for (int i = 0; i < totalHomes; ++i) {
                if (i >= bedSlots.size() || i >= dyeSlots.size()) continue;
                int homeNumber = i + 1;
                boolean canUseHome = this.canSetHome(player, homeNumber);
                boolean isSet = this.hasHome(player, homeNumber);
                String customName = this.getHomeName(player, homeNumber);
                ItemStack bedItem = this.guiManager.getHomeBedItem(homeNumber, isSet, canUseHome, customName);
                ItemStack dyeItem = this.guiManager.getHomeDyeItem(homeNumber, isSet, canUseHome, customName);
                inventory.setItem(bedSlots.get(i).intValue(), bedItem);
                inventory.setItem(dyeSlots.get(i).intValue(), dyeItem);
            }
            this.viewingPlayer.remove(player.getUniqueId());
            this.tempOfflineHomes.remove(player.getUniqueId());
            this.tempOfflineNames.remove(player.getUniqueId());
            this.tempOfflinePlayerName.remove(player.getUniqueId());
            player.openInventory(inventory);
        }
        catch (Exception exception) { CoreLog.warn("MainGUI", exception); }
    }

    public void openHomeGUI(Player target, Player admin) {
        try {
            String title = this.guiManager.getMainGUITitle() + "\u00a7r " + target.getName();
            Inventory inventory = Bukkit.createInventory((InventoryHolder)this.mainHolder, (int)this.guiManager.getMainGUISize(), (String)title);
            List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
            List<Integer> dyeSlots = this.guiManager.getHomeDyeSlots();
            int totalHomes = bedSlots.size();
            for (int i = 0; i < totalHomes; ++i) {
                if (i >= bedSlots.size() || i >= dyeSlots.size()) continue;
                int homeNumber = i + 1;
                boolean canUseHome = this.canSetHome(target, homeNumber);
                boolean isSet = this.hasHome(target, homeNumber);
                String customName = this.getHomeName(target, homeNumber);
                ItemStack bedItem = this.guiManager.getHomeBedItem(homeNumber, isSet, canUseHome, customName);
                ItemStack dyeItem = this.guiManager.getHomeDyeItem(homeNumber, isSet, canUseHome, customName);
                inventory.setItem(bedSlots.get(i).intValue(), bedItem);
                inventory.setItem(dyeSlots.get(i).intValue(), dyeItem);
            }
            this.viewingPlayer.put(admin.getUniqueId(), target.getUniqueId());
            this.tempOfflineHomes.remove(admin.getUniqueId());
            this.tempOfflineNames.remove(admin.getUniqueId());
            this.tempOfflinePlayerName.remove(admin.getUniqueId());
            admin.openInventory(inventory);
        }
        catch (Exception exception) { CoreLog.warn("MainGUI", exception); }
    }

    public void setTempOfflineData(Player admin, String playerName, HashMap<Integer, Location> homes, HashMap<Integer, String> names) {
        this.tempOfflineHomes.put(admin.getUniqueId(), homes);
        this.tempOfflineNames.put(admin.getUniqueId(), names);
        this.tempOfflinePlayerName.put(admin.getUniqueId(), playerName);
    }

    public void openOfflineHomeGUI(Player admin, String targetName) {
        try {
            String title = this.guiManager.getMainGUITitle() + "\u00a7r " + targetName;
            Inventory inventory = Bukkit.createInventory((InventoryHolder)this.mainHolder, (int)this.guiManager.getMainGUISize(), (String)title);
            List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
            List<Integer> dyeSlots = this.guiManager.getHomeDyeSlots();
            int totalHomes = bedSlots.size();
            HashMap<Integer, Location> offlineHomes = this.tempOfflineHomes.get(admin.getUniqueId());
            HashMap<Integer, String> offlineNames = this.tempOfflineNames.get(admin.getUniqueId());
            for (int i = 0; i < totalHomes; ++i) {
                if (i >= bedSlots.size() || i >= dyeSlots.size()) continue;
                int homeNumber = i + 1;
                boolean isSet = offlineHomes != null && offlineHomes.containsKey(homeNumber);
                String customName = offlineNames != null ? offlineNames.get(homeNumber) : null;
                boolean canUseHome = true;
                ItemStack bedItem = this.guiManager.getHomeBedItem(homeNumber, isSet, canUseHome, customName);
                ItemStack dyeItem = this.guiManager.getHomeDyeItem(homeNumber, isSet, canUseHome, customName);
                inventory.setItem(bedSlots.get(i).intValue(), bedItem);
                inventory.setItem(dyeSlots.get(i).intValue(), dyeItem);
            }
            this.viewingPlayer.put(admin.getUniqueId(), null);
            admin.openInventory(inventory);
        }
        catch (Exception exception) { CoreLog.warn("MainGUI", exception); }
    }

    public void openConfirmGUI(Player player, int homeNumber) {
        try {
            UUID targetId = this.viewingPlayer.get(player.getUniqueId());
            boolean isOfflineView = targetId == null && this.tempOfflinePlayerName.containsKey(player.getUniqueId());
            Player target = null;
            String customName = null;
            if (isOfflineView) {
                HashMap<Integer, String> offlineNames = this.tempOfflineNames.get(player.getUniqueId());
                if (offlineNames != null) {
                    customName = offlineNames.get(homeNumber);
                }
            } else {
                Player player2 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
                if (target != null) {
                    customName = this.getHomeName(target, homeNumber);
                }
            }
            Inventory inventory = Bukkit.createInventory((InventoryHolder)this.confirmHolder, (int)this.guiManager.getConfirmGUISize(), (String)this.guiManager.getConfirmGUITitle());
            inventory.setItem(this.guiManager.getConfirmHomeInfoSlot(), this.guiManager.getConfirmHomeInfo(homeNumber, customName));
            inventory.setItem(this.guiManager.getConfirmCancelSlot(), this.guiManager.getConfirmCancelButton());
            inventory.setItem(this.guiManager.getConfirmConfirmSlot(), this.guiManager.getConfirmConfirmButton());
            this.deleteConfirmations.put(player.getUniqueId(), homeNumber);
            player.openInventory(inventory);
        }
        catch (Exception exception) { CoreLog.warn("MainGUI", exception); }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder == this.mainHolder) {
            event.setCancelled(true);
            if (event.isRightClick()) {
                this.handleHomeGUIRightClick(player, event.getSlot());
            } else {
                this.handleHomeGUIClick(player, event.getSlot());
            }
        } else if (holder == this.confirmHolder) {
            event.setCancelled(true);
            this.handleConfirmGUIClick(player, event.getSlot());
        }
    }

    private void handleHomeGUIRightClick(Player player, int slot) {
        Player target;
        UUID targetId = this.viewingPlayer.get(player.getUniqueId());
        Player player2 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
        if (target == null) {
            if (this.tempOfflinePlayerName.containsKey(player.getUniqueId())) {
                return;
            }
            this.viewingPlayer.remove(player.getUniqueId());
            this.openHomeGUI(player);
            return;
        }
        List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
        int totalHomes = bedSlots.size();
        for (int i = 0; i < totalHomes; ++i) {
            if (i >= bedSlots.size() || slot != bedSlots.get(i)) continue;
            int homeNumber = i + 1;
            if (targetId == null && this.hasHome(target, homeNumber)) {
                this.startRename(player, homeNumber);
            }
            return;
        }
    }

    private void handleHomeGUIClick(Player player, int slot) {
        Player target;
        boolean isOfflineView;
        UUID targetId = this.viewingPlayer.get(player.getUniqueId());
        boolean bl = isOfflineView = targetId == null && this.tempOfflinePlayerName.containsKey(player.getUniqueId());
        if (isOfflineView) {
            List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
            for (int i = 0; i < bedSlots.size(); ++i) {
                if (slot != bedSlots.get(i)) continue;
                this.handleOfflineHomeBedClick(player, i + 1);
                return;
            }
            return;
        }
        Player player2 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
        if (target == null) {
            this.viewingPlayer.remove(player.getUniqueId());
            this.openHomeGUI(player);
            return;
        }
        List<Integer> bedSlots = this.guiManager.getHomeBedSlots();
        List<Integer> dyeSlots = this.guiManager.getHomeDyeSlots();
        int totalHomes = bedSlots.size();
        for (int i = 0; i < totalHomes; ++i) {
            if (i < bedSlots.size() && slot == bedSlots.get(i)) {
                this.handleHomeBedClick(target, player, i + 1);
                return;
            }
            if (i >= dyeSlots.size() || slot != dyeSlots.get(i)) continue;
            this.handleHomeDyeClick(target, player, i + 1);
            return;
        }
    }

    private void handleOfflineHomeBedClick(Player admin, int homeNumber) {
        HashMap<Integer, Location> offlineHomes = this.tempOfflineHomes.get(admin.getUniqueId());
        String offlinePlayerName = this.tempOfflinePlayerName.get(admin.getUniqueId());
        if (offlineHomes == null || offlinePlayerName == null) {
            return;
        }
        if (offlineHomes.containsKey(homeNumber)) {
            if (this.isTeleporting(admin)) {
                this.langManager.sendAlreadyTeleporting(admin);
                this.soundManager.playNoPermission(admin);
                return;
            }
            Location homeLocation = offlineHomes.get(homeNumber);
            if (homeLocation != null) {
                admin.closeInventory();
                admin.teleportAsync(homeLocation).thenAccept(success -> {
                    if (success.booleanValue()) {
                        this.plugin.runAtPlayer(admin, () -> {
                            HashMap<String, String> placeholders = new HashMap<String, String>();
                            placeholders.put("player", offlinePlayerName);
                            placeholders.put("home", String.valueOf(homeNumber));
                            this.langManager.sendMessage(admin, "messages.admin-teleport-completed", placeholders);
                            this.soundManager.playTeleportComplete(admin);
                        });
                    }
                });
            }
        }
    }

    public void handleHomeBedClick(Player target, Player clicker, int homeNumber) {
        if (!clicker.equals((Object)target)) {
            if (!this.canSetHome(target, homeNumber)) {
                this.langManager.sendPremiumRequired(clicker, "home.limit." + homeNumber);
                this.soundManager.playNoPermission(clicker);
                return;
            }
            if (!this.hasHome(target, homeNumber)) {
                if (!this.canSetHomeAtLocation(clicker, clicker.getLocation())) {
                    return;
                }
                this.setHome(target, homeNumber, clicker.getLocation());
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("player", target.getName());
                placeholders.put("home", String.valueOf(homeNumber));
                this.langManager.sendMessage(clicker, "messages.admin-home-set", placeholders);
                this.soundManager.playClick(clicker);
                this.openHomeGUI(target, clicker);
            } else {
                if (this.isTeleporting(clicker)) {
                    this.langManager.sendAlreadyTeleporting(clicker);
                    this.soundManager.playNoPermission(clicker);
                    return;
                }
                Location homeLocation = this.getHome(target, homeNumber);
                if (homeLocation != null) {
                    String customName = this.getHomeName(target, homeNumber);
                    clicker.closeInventory();
                    clicker.teleportAsync(homeLocation).thenAccept(success -> {
                        if (success.booleanValue()) {
                            this.plugin.runAtPlayer(clicker, () -> {
                                HashMap<String, String> placeholders = new HashMap<String, String>();
                                placeholders.put("player", target.getName());
                                String displayName = customName != null && !customName.isEmpty() ? customName : String.valueOf(homeNumber);
                                placeholders.put("home", displayName);
                                this.langManager.sendMessage(clicker, "messages.admin-teleport-completed", placeholders);
                                this.soundManager.playTeleportComplete(clicker);
                            });
                        }
                    });
                }
            }
        } else {
            if (!this.canSetHome(clicker, homeNumber)) {
                this.langManager.sendPremiumRequired(clicker, "home.limit." + homeNumber);
                this.soundManager.playNoPermission(clicker);
                return;
            }
            if (!this.hasHome(clicker, homeNumber)) {
                if (!this.canSetHomeAtLocation(clicker, clicker.getLocation())) {
                    return;
                }
                this.setHome(clicker, homeNumber, clicker.getLocation());
                String customName = this.getHomeName(clicker, homeNumber);
                this.langManager.sendHomeSet(clicker, homeNumber, customName);
                this.soundManager.playClick(clicker);
                this.openHomeGUI(clicker);
            } else {
                if (this.isTeleporting(clicker)) {
                    this.langManager.sendAlreadyTeleporting(clicker);
                    this.soundManager.playNoPermission(clicker);
                    return;
                }
                if (clicker.hasPermission("home.bypass")) {
                    Location homeLocation = this.getHome(clicker, homeNumber);
                    if (homeLocation != null) {
                        String customName = this.getHomeName(clicker, homeNumber);
                        clicker.closeInventory();
                        clicker.teleportAsync(homeLocation).thenAccept(success -> {
                            if (success.booleanValue()) {
                                this.plugin.runAtPlayer(clicker, () -> {
                                    this.langManager.sendTeleportCompleted(clicker, homeNumber, customName);
                                    this.soundManager.playTeleportComplete(clicker);
                                });
                            }
                        });
                    }
                } else {
                    clicker.closeInventory();
                    this.startTeleport(clicker, homeNumber);
                }
            }
        }
    }

    private void handleHomeDyeClick(Player target, Player clicker, int homeNumber) {
        if (!this.canSetHome(target, homeNumber)) {
            this.langManager.sendPremiumRequired(clicker, "home.limit." + homeNumber);
            this.soundManager.playNoPermission(clicker);
            return;
        }
        if (this.hasHome(target, homeNumber)) {
            this.openConfirmGUI(clicker, homeNumber);
        }
    }

    private void handleConfirmGUIClick(Player player, int slot) {
        if (slot == this.guiManager.getConfirmConfirmSlot()) {
            Player target;
            boolean isOfflineView;
            Integer homeNumber = this.deleteConfirmations.get(player.getUniqueId());
            UUID targetId = this.viewingPlayer.get(player.getUniqueId());
            boolean bl = isOfflineView = targetId == null && this.tempOfflinePlayerName.containsKey(player.getUniqueId());
            if (isOfflineView && homeNumber != null && homeNumber > 0) {
                HashMap<Integer, Location> offlineHomes = this.tempOfflineHomes.get(player.getUniqueId());
                HashMap<Integer, String> offlineNames = this.tempOfflineNames.get(player.getUniqueId());
                String offlinePlayerName = this.tempOfflinePlayerName.get(player.getUniqueId());
                if (offlineHomes != null && offlineHomes.containsKey(homeNumber)) {
                    offlineHomes.remove(homeNumber);
                    if (offlineNames != null) {
                        offlineNames.remove(homeNumber);
                    }
                    this.langManager.sendHomeDeleted(player, homeNumber);
                    this.soundManager.playClick(player);
                    this.deleteConfirmations.remove(player.getUniqueId());
                    this.openOfflineHomeGUI(player, offlinePlayerName);
                }
                return;
            }
            Player player2 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
            if (target == null) {
                this.viewingPlayer.remove(player.getUniqueId());
                this.openHomeGUI(player);
                return;
            }
            if (homeNumber != null && homeNumber > 0) {
                String customName = this.getHomeName(target, homeNumber);
                this.deleteHome(target, homeNumber);
                this.langManager.sendHomeDeleted(player, homeNumber, customName);
                this.soundManager.playClick(player);
                this.deleteConfirmations.remove(player.getUniqueId());
            }
            if (targetId != null) {
                this.openHomeGUI(target, player);
            } else {
                this.openHomeGUI(player);
            }
        } else if (slot == this.guiManager.getConfirmCancelSlot()) {
            Player target;
            boolean isOfflineView;
            this.soundManager.playClick(player);
            this.deleteConfirmations.remove(player.getUniqueId());
            UUID targetId = this.viewingPlayer.get(player.getUniqueId());
            boolean bl = isOfflineView = targetId == null && this.tempOfflinePlayerName.containsKey(player.getUniqueId());
            if (isOfflineView) {
                String offlinePlayerName = this.tempOfflinePlayerName.get(player.getUniqueId());
                this.openOfflineHomeGUI(player, offlinePlayerName);
                return;
            }
            Player player3 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
            if (targetId != null && target != null) {
                this.openHomeGUI(target, player);
            } else {
                this.openHomeGUI(player);
            }
        }
    }

    private void startTeleport(final Player player, final int homeNumber) {
        if (homeNumber == -1) {
            return;
        }
        this.setTeleporting(player, true);
        final Location startLocation = player.getLocation().clone();
        final int teleportDelay = this.plugin.getConfig().getInt("homes.teleport-delay", 5);
        double maxDistance = this.plugin.getConfig().getDouble("homes.teleport_distance", 0.3);
        final double maxDistanceSquared = maxDistance * maxDistance;
        final String customName = this.getHomeName(player, homeNumber);
        final Object[] taskHolder = new Object[1];
        final String startWorldName = startLocation.getWorld().getName();
        Runnable countdownTask = new Runnable(){
            int count;
            boolean firstRun;
            Location lastValidLocation;
            String lastWorldName;
            boolean isCancelled;
            final /* synthetic */ MainGUI this$0;
            {
                this.this$0 = this$0;
                this.count = teleportDelay;
                this.firstRun = true;
                this.lastValidLocation = startLocation.clone();
                this.lastWorldName = startWorldName;
                this.isCancelled = false;
            }

            private void cancelTask() {
                if (this.isCancelled) {
                    return;
                }
                this.isCancelled = true;
                if (taskHolder[0] != null) {
                    this.this$0.plugin.cancelTask(taskHolder[0]);
                    taskHolder[0] = null;
                }
                this.this$0.setTeleporting(player, false);
            }

            @Override
            public void run() {
                if (this.isCancelled) {
                    return;
                }
                if (this.firstRun) {
                    this.firstRun = false;
                    int currentCount = this.count;
                    this.this$0.plugin.runAtPlayer(player, () -> {
                        this.this$0.langManager.sendTeleportCountdown(player, currentCount);
                        this.this$0.soundManager.playTeleportCooldown(player);
                    });
                    return;
                }
                if (!this.this$0.isTeleporting(player) || !player.isOnline()) {
                    this.cancelTask();
                    return;
                }
                Location currentLocation = player.getLocation();
                String currentWorldName = currentLocation.getWorld().getName();
                if (!currentWorldName.equals(this.lastWorldName)) {
                    this.lastWorldName = currentWorldName;
                    this.lastValidLocation = currentLocation.clone();
                } else {
                    double deltaZ;
                    double deltaY;
                    double deltaX = currentLocation.getX() - this.lastValidLocation.getX();
                    double distanceSquared = deltaX * deltaX + (deltaY = currentLocation.getY() - this.lastValidLocation.getY()) * deltaY + (deltaZ = currentLocation.getZ() - this.lastValidLocation.getZ()) * deltaZ;
                    if (distanceSquared > maxDistanceSquared) {
                        this.this$0.plugin.runAtPlayer(player, () -> {
                            this.this$0.langManager.sendTeleportCancelledMovement(player);
                            this.this$0.soundManager.playTeleportCancel(player);
                        });
                        this.cancelTask();
                        return;
                    }
                    this.lastValidLocation = currentLocation.clone();
                }
                --this.count;
                if (this.count <= 0) {
                    Location homeLocation;
                    Player target;
                    UUID targetId = this.this$0.viewingPlayer.get(player.getUniqueId());
                    Player player2 = target = targetId != null ? Bukkit.getPlayer((UUID)targetId) : player;
                    if (target == null) {
                        target = player;
                    }
                    if ((homeLocation = this.this$0.getHome(target, homeNumber)) != null && homeLocation.getWorld() != null && Bukkit.getWorld((UUID)homeLocation.getWorld().getUID()) != null) {
                        player.teleportAsync(homeLocation).thenAccept(success -> {
                            if (success.booleanValue()) {
                                this.this$0.plugin.runAtPlayer(player, () -> {
                                    this.this$0.langManager.sendTeleportCompleted(player, homeNumber, customName);
                                    this.this$0.soundManager.playTeleportComplete(player);
                                });
                            }
                        });
                    }
                    this.cancelTask();
                    return;
                }
                int currentCount = this.count;
                this.this$0.plugin.runAtPlayer(player, () -> {
                    this.this$0.langManager.sendTeleportCountdown(player, currentCount);
                    this.this$0.soundManager.playTeleportCooldown(player);
                });
            }
        };
        taskHolder[0] = this.plugin.runGlobalTimer(countdownTask, 1L, 20L);
    }

    public HashMap<Integer, Location> getPlayerHomes(Player player) {
        return this.playerHomes.getOrDefault(player.getUniqueId(), new HashMap());
    }

    public int getHomeCount(Player player) {
        HashMap<Integer, Location> homes = this.playerHomes.get(player.getUniqueId());
        return homes != null ? homes.size() : 0;
    }

    public void clearAllHomes(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.playerHomes.containsKey(playerId)) {
            this.playerHomes.get(playerId).clear();
            this.dataManager.savePlayerData(player, new HashMap<Integer, Location>());
        }
    }
}

