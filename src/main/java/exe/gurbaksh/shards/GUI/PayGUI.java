package exe.gurbaksh.shards.GUI;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shards.Manager.DatabaseManager;
import exe.gurbaksh.shards.Manager.LangManager;
import exe.gurbaksh.shards.Manager.PlaceholderManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class PayGUI
implements Listener {
    private final FeatureModule plugin;
    private FileConfiguration payConfig;
    private File payFile;
    private File guiFolder;
    private final Map<Player, Inventory> openPayGUIs = new ConcurrentHashMap<Player, Inventory>();
    private final Map<Player, OfflinePlayer> selectedPlayers = new ConcurrentHashMap<Player, OfflinePlayer>();
    private final Map<Player, Boolean> awaitingChatInput = new ConcurrentHashMap<Player, Boolean>();
    private final Map<Player, Integer> currentPages = new ConcurrentHashMap<Player, Integer>();
    private final Set<Player> processingChat = ConcurrentHashMap.newKeySet();
    private final Map<Player, List<OfflinePlayer>> playerLists = new ConcurrentHashMap<Player, List<OfflinePlayer>>();

    public PayGUI(FeatureModule plugin) {
        this.plugin = plugin;
        this.guiFolder = new File(plugin.getDataFolder(), "GUI");
        File dataFolder = plugin.getDataFolder();
        if (dataFolder.exists() || !dataFolder.mkdirs()) {
            // empty if block
        }
        this.loadPayConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void loadPayConfig() {
        if (this.guiFolder.exists() || !this.guiFolder.mkdirs()) {
            // empty if block
        }
        this.payFile = new File(this.guiFolder, "gui.pay.yml");
        if (!this.payFile.exists()) {
            this.copyFromResources();
        }
        this.payConfig = YamlConfiguration.loadConfiguration((File)this.payFile);
        if (this.payConfig.getKeys(false).isEmpty()) {
            this.createDefaultConfig();
            this.payConfig = YamlConfiguration.loadConfiguration((File)this.payFile);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void copyFromResources() {
        String path;
        String[] possiblePaths = new String[]{"GUI/gui.pay.yml", "gui.pay.yml"};
        InputStream in = null;
        String[] stringArray = possiblePaths;
        int n = stringArray.length;
        for (int i = 0; i < n && (in = this.plugin.getResource(path = stringArray[i])) == null; ++i) {
        }
        if (in != null) {
            try {
                Files.copy(in, this.payFile.toPath(), new CopyOption[0]);
            }
            catch (IOException e) {
                this.createDefaultConfig();
            }
            finally {
                try {
                    in.close();
                }
                catch (IOException iOException) { CoreLog.warn("PayGUI", iOException); }
            }
        } else {
            this.createDefaultConfig();
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private void createDefaultConfig() {
        if (this.guiFolder == null) {
            this.guiFolder = new File(this.plugin.getDataFolder(), "GUI");
        }
        if (this.guiFolder.exists() || !this.guiFolder.mkdirs()) {
            // empty if block
        }
        if (this.payFile == null) {
            this.payFile = new File(this.guiFolder, "gui.pay.yml");
        }
        try {
            boolean created;
            if (!this.payFile.exists() && (created = this.payFile.createNewFile())) {
                // empty if block
            }
        }
        catch (IOException iOException) { CoreLog.warn("PayGUI", iOException); }
        if (this.payConfig == null) {
            this.payConfig = new YamlConfiguration();
        }
        this.payConfig.set("gui.title", (Object)"&8\ua731\u029c\u1d00\u0280\u1d05 (Page %current_page%)");
        this.payConfig.set("gui.rows", (Object)6);
        this.payConfig.set("background.fill", (Object)false);
        this.payConfig.set("background.material", (Object)"BLACK_STAINED_GLASS_PANE");
        this.payConfig.set("background.name", (Object)"");
        this.payConfig.set("background.lore", Collections.emptyList());
        this.payConfig.set("items.back-page.material", (Object)"ARROW");
        this.payConfig.set("items.back-page.name", (Object)"&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
        this.payConfig.set("items.back-page.lore", Arrays.asList("&fClick to go to the previous page"));
        this.payConfig.set("items.back-page.slot", (Object)45);
        this.payConfig.set("items.refresh.material", (Object)"ANVIL");
        this.payConfig.set("items.refresh.name", (Object)"&#A303F9\ua731\u029c\u1d00\u0280\u1d05");
        this.payConfig.set("items.refresh.lore", Arrays.asList("&fClick to refresh"));
        this.payConfig.set("items.refresh.slot", (Object)49);
        this.payConfig.set("items.next-page.material", (Object)"ARROW");
        this.payConfig.set("items.next-page.name", (Object)"&#00fc88\u0274\u1d07x\u1d1b");
        this.payConfig.set("items.next-page.lore", Arrays.asList("&fClick to go to the next page"));
        this.payConfig.set("items.next-page.slot", (Object)53);
        this.payConfig.set("player.online.material", (Object)"PLAYER_HEAD");
        this.payConfig.set("player.online.name", (Object)"&#04fc04%player_name%");
        this.payConfig.set("player.online.lore", Arrays.asList("&fClick to pay shards"));
        this.payConfig.set("player.offline.material", (Object)"PLAYER_HEAD");
        this.payConfig.set("player.offline.name", (Object)"&#fc0404%player_name%");
        this.payConfig.set("player.offline.lore", Arrays.asList("&fClick to pay shards"));
        try {
            this.payConfig.save(this.payFile);
            return;
        }
        catch (IOException iOException) { CoreLog.warn("PayGUI", iOException); }
    }

    public boolean isPayGUIEnabled() {
        return this.payConfig.getBoolean("gui.enabled", true);
    }

    public void openPayGUI(Player player) {
        if (!this.isPayGUIEnabled()) {
            return;
        }
        this.openPayGUI(player, 1);
    }

    public void openPayGUI(Player player, int page) {
        if (this.plugin instanceof ShardsPlugin) {
            Player finalPlayer = player;
            int finalPage = page;
            ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> {
                try {
                    int currentPage;
                    if (this.awaitingChatInput.getOrDefault(finalPlayer, false).booleanValue()) {
                        this.resetPlayerState(finalPlayer);
                    }
                    List<OfflinePlayer> allPlayers = this.getAllPlayers();
                    allPlayers.removeIf(offlinePlayer -> offlinePlayer.getUniqueId().equals(finalPlayer.getUniqueId()));
                    this.playerLists.put(finalPlayer, new ArrayList<OfflinePlayer>(allPlayers));
                    int playersPerPage = 45;
                    int totalPages = (int)Math.ceil((double)allPlayers.size() / (double)playersPerPage);
                    if (totalPages < 1) {
                        totalPages = 1;
                    }
                    if ((currentPage = finalPage) < 1) {
                        currentPage = 1;
                    }
                    if (currentPage > totalPages) {
                        currentPage = totalPages;
                    }
                    this.currentPages.put(finalPlayer, currentPage);
                    int startIndex = Math.max(0, (currentPage - 1) * playersPerPage);
                    int endIndex = Math.min(startIndex + playersPerPage, allPlayers.size());
                    String title = this.getGUITitle(currentPage, totalPages);
                    Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)title);
                    if (this.isBackgroundFillEnabled()) {
                        ItemStack background = this.getBackgroundItem();
                        for (int slot : this.getBackgroundSlots()) {
                            if (slot < 0 || slot >= gui.getSize()) continue;
                            gui.setItem(slot, background);
                        }
                    }
                    if (this.hasItem("back-page")) {
                        this.setConfiguredItem(gui, "back-page", finalPlayer, currentPage, totalPages, allPlayers.size());
                    }
                    if (this.hasItem("previous-page")) {
                        this.setConfiguredItem(gui, "previous-page", finalPlayer, currentPage, totalPages, allPlayers.size());
                    }
                    if (this.hasItem("refresh")) {
                        this.setConfiguredItem(gui, "refresh", finalPlayer, currentPage, totalPages, allPlayers.size());
                    }
                    if (this.hasItem("next-page")) {
                        this.setConfiguredItem(gui, "next-page", finalPlayer, currentPage, totalPages, allPlayers.size());
                    }
                    for (int i = startIndex; i < endIndex; ++i) {
                        OfflinePlayer targetPlayer = allPlayers.get(i);
                        int gems = 0;
                        if (this.plugin instanceof ShardsPlugin) {
                            gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(targetPlayer.getUniqueId());
                        }
                        ItemStack playerHead = this.createPlayerHeadFromConfig(targetPlayer, gems);
                        int slot = i - startIndex;
                        if (slot >= playersPerPage) continue;
                        gui.setItem(slot, playerHead);
                    }
                    finalPlayer.openInventory(gui);
                    this.openPayGUIs.put(finalPlayer, gui);
                }
                catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
            });
        } else {
            try {
                int currentPage;
                if (this.awaitingChatInput.getOrDefault(player, false).booleanValue()) {
                    this.resetPlayerState(player);
                }
                List<OfflinePlayer> allPlayers = this.getAllPlayers();
                allPlayers.removeIf(offlinePlayer -> offlinePlayer.getUniqueId().equals(player.getUniqueId()));
                this.playerLists.put(player, new ArrayList<OfflinePlayer>(allPlayers));
                int playersPerPage = 45;
                int totalPages = (int)Math.ceil((double)allPlayers.size() / (double)playersPerPage);
                if (totalPages < 1) {
                    totalPages = 1;
                }
                if ((currentPage = page) < 1) {
                    currentPage = 1;
                }
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                this.currentPages.put(player, currentPage);
                int startIndex = Math.max(0, (currentPage - 1) * playersPerPage);
                int endIndex = Math.min(startIndex + playersPerPage, allPlayers.size());
                String title = this.getGUITitle(currentPage, totalPages);
                Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)title);
                if (this.isBackgroundFillEnabled()) {
                    ItemStack background = this.getBackgroundItem();
                    for (int slot : this.getBackgroundSlots()) {
                        if (slot < 0 || slot >= gui.getSize()) continue;
                        gui.setItem(slot, background);
                    }
                }
                if (this.hasItem("back-page")) {
                    this.setConfiguredItem(gui, "back-page", player, currentPage, totalPages, allPlayers.size());
                }
                if (this.hasItem("previous-page")) {
                    this.setConfiguredItem(gui, "previous-page", player, currentPage, totalPages, allPlayers.size());
                }
                if (this.hasItem("refresh")) {
                    this.setConfiguredItem(gui, "refresh", player, currentPage, totalPages, allPlayers.size());
                }
                if (this.hasItem("next-page")) {
                    this.setConfiguredItem(gui, "next-page", player, currentPage, totalPages, allPlayers.size());
                }
                for (int i = startIndex; i < endIndex; ++i) {
                    OfflinePlayer targetPlayer = allPlayers.get(i);
                    int gems = 0;
                    if (this.plugin instanceof ShardsPlugin) {
                        gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(targetPlayer.getUniqueId());
                    }
                    ItemStack playerHead = this.createPlayerHeadFromConfig(targetPlayer, gems);
                    int slot = i - startIndex;
                    if (slot >= playersPerPage) continue;
                    gui.setItem(slot, playerHead);
                }
                player.openInventory(gui);
                this.openPayGUIs.put(player, gui);
            }
            catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
        }
    }

    public ItemStack createPlayerHeadFromConfig(OfflinePlayer targetPlayer, int gems) {
        Material material;
        String configPath = targetPlayer.isOnline() ? "player.online" : "player.offline";
        String materialName = this.payConfig.getString(configPath + ".material", "PLAYER_HEAD");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.PLAYER_HEAD;
        }
        String playerName = targetPlayer.getName();
        if (playerName == null && (playerName = this.getPlayerNameFromData(targetPlayer.getUniqueId())) == null) {
            playerName = "...";
        }
        String name = this.payConfig.getString(configPath + ".name", "player_name%");
        List<String> lore = this.payConfig.getStringList(configPath + ".lore");
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player_name", playerName);
        placeholders.put("shards", String.valueOf(gems));
        name = PlaceholderManager.replacePlaceholders(name, placeholders);
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            formattedLore.add(ColorUtils.color(PlaceholderManager.replacePlaceholders(line, placeholders)));
        }
        ItemStack item = new ItemStack(material, 1);
        if (material == Material.PLAYER_HEAD) {
            SkullMeta skullMeta = (SkullMeta)item.getItemMeta();
            if (skullMeta != null) {
                skullMeta.setOwningPlayer(targetPlayer);
                skullMeta.setDisplayName(ColorUtils.color(name));
                skullMeta.setLore(formattedLore);
                item.setItemMeta((ItemMeta)skullMeta);
            }
        } else {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.color(name));
                meta.setLore(formattedLore);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private String getPlayerNameFromData(UUID playerUUID) {
        File playerDataFolder = new File(this.plugin.getDataFolder(), "Data/playerdata");
        File playerFile = new File(playerDataFolder, playerUUID.toString() + ".yml");
        if (playerFile.exists()) {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                return config.getString("name");
            }
            catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
        }
        return null;
    }

    public String getGUITitle(int currentPage, int totalPages) {
        String title = this.payConfig.getString("gui.title", "&8\ua731\u029c\u1d00\u0280\u1d05 (Page %current_page%)");
        title = title.replace("%current_page%", String.valueOf(currentPage)).replace("%total_pages%", String.valueOf(totalPages));
        return ColorUtils.color(title);
    }

    private void startChatInput(Player player, OfflinePlayer targetPlayer) {
        if (!player.hasPermission("shards.pay")) {
            return;
        }
        this.selectedPlayers.put(player, targetPlayer);
        this.awaitingChatInput.put(player, true);
        if (this.plugin instanceof ShardsPlugin) {
            ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)player).closeInventory());
        } else {
            player.closeInventory();
        }
        if (this.plugin instanceof ShardsPlugin) {
            LangManager langManager = ((ShardsPlugin)this.plugin).getLangManager();
            this.sendChatInputMessages(player, langManager);
        }
    }

    private void sendChatInputMessages(Player player, LangManager langManager) {
        String message = langManager.getMessage("send-shards-chat-input");
        if (message != null && !message.isEmpty()) {
            for (String line : message.split("\n")) {
                if (line.trim().isEmpty()) continue;
                player.sendMessage(ColorUtils.color(line.trim()));
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void onChatInput(Player player, String input) {
        Player finalPlayer;
        if (!this.awaitingChatInput.getOrDefault(player, false).booleanValue()) {
            return;
        }
        if (this.processingChat.contains(player)) {
            return;
        }
        this.processingChat.add(player);
        final Player playerRef = player;
        OfflinePlayer targetPlayer = this.selectedPlayers.get(player);
        if (targetPlayer == null) {
            this.sendMessage(player, "player-not-found", new Object[0]);
            this.resetPlayerState(player);
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer2 = player;
                ((ShardsPlugin)this.plugin).runTaskLater(() -> this.processingChat.remove(finalPlayer2), 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processingChat.remove(playerRef), 2L);
            }
            return;
        }
        if (input.equalsIgnoreCase("cancel")) {
            this.sendSingleMessageWithoutPrefix(player, "send-shards-chat-cancel", new Object[0]);
            this.resetPlayerState(player);
            this.openPayGUI(player);
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer3 = player;
                ((ShardsPlugin)this.plugin).runTaskLater(() -> this.processingChat.remove(finalPlayer3), 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processingChat.remove(playerRef), 2L);
            }
            return;
        }
        try {
            int amount = Integer.parseInt(input);
            if (amount <= 0) {
                this.sendMessage(player, "invalid-number", new Object[0]);
                if (this.plugin instanceof ShardsPlugin) {
                    finalPlayer = player;
                    ((ShardsPlugin)this.plugin).runTaskLater(() -> this.processingChat.remove(finalPlayer), 2L);
                } else {
                    Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processingChat.remove(playerRef), 2L);
                }
                return;
            }
            try {
                this.processPayment(player, targetPlayer, amount);
            }
            catch (NumberFormatException e) {
                this.sendMessage(player, "invalid-number", new Object[0]);
            }
        }
        finally {
            if (this.plugin instanceof ShardsPlugin) {
                finalPlayer = player;
                ((ShardsPlugin)this.plugin).runTaskLater(() -> this.processingChat.remove(finalPlayer), 2L);
            } else {
                Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.processingChat.remove(playerRef), 2L);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void processPayment(Player player, OfflinePlayer targetPlayer, int amount) {
        if (targetPlayer == null) {
            this.resetPlayerState(player);
            return;
        }
        if (!(this.plugin instanceof ShardsPlugin)) {
            this.resetPlayerState(player);
            return;
        }
        DatabaseManager dbManager = ((ShardsPlugin)this.plugin).getDatabaseManager();
        int playerShards = dbManager.getShards(player.getUniqueId());
        if (playerShards < amount) {
            this.sendMessage(player, "not-enough-shards", new Object[0]);
            this.resetPlayerState(player);
            return;
        }
        if (amount <= 0) {
            this.sendMessage(player, "invalid-number", new Object[0]);
            this.resetPlayerState(player);
            return;
        }
        try {
            boolean success = dbManager.transferGems(player.getUniqueId(), targetPlayer.getUniqueId(), amount);
            if (success) {
                int newGems = playerShards - amount;
                this.sendPaymentMessage(player, "shards-send", amount, targetPlayer.getName(), newGems);
                if (targetPlayer.isOnline() && targetPlayer.getPlayer() != null) {
                    Player receiver = targetPlayer.getPlayer();
                    int receiverGems = dbManager.getShards(receiver.getUniqueId());
                    this.sendPaymentMessage(receiver, "shards-received", amount, player.getName(), receiverGems);
                }
            }
        }
        catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
        finally {
            this.resetPlayerState(player);
        }
    }

    private void sendPaymentMessage(Player player, String messageKey, int amount, String targetName, int newGems) {
        String message;
        if (this.plugin instanceof ShardsPlugin && (message = ((ShardsPlugin)this.plugin).getLangManager().getMessage(messageKey)) != null && !message.isEmpty()) {
            if (messageKey.equals("shards-send")) {
                message = message.replace("%shards_send%", String.valueOf(amount)).replace("%player%", targetName);
            } else if (messageKey.equals("shards-received")) {
                message = message.replace("%shards_received%", String.valueOf(amount)).replace("%target_player%", targetName);
            }
            message = message.replace("%shards%", String.valueOf(newGems)).replace("%shards_send%", String.valueOf(amount)).replace("%shards_received%", String.valueOf(amount)).replace("%shards_given%", String.valueOf(amount)).replace("%shards_taken%", String.valueOf(amount)).replace("%shards_set%", String.valueOf(amount));
            player.sendMessage(ColorUtils.color(message));
        }
    }

    private void resetPlayerState(Player player) {
        this.awaitingChatInput.remove(player);
        this.selectedPlayers.remove(player);
        this.processingChat.remove(player);
        this.playerLists.remove(player);
    }

    private void sendMessage(Player player, String messageKey, Object ... args) {
        String message;
        if (this.plugin instanceof ShardsPlugin && (message = ((ShardsPlugin)this.plugin).getLangManager().getMessage(messageKey)) != null && !message.isEmpty()) {
            message = this.replaceCustomPlaceholders(message, player, args);
            player.sendMessage(ColorUtils.color(message));
        }
    }

    private void sendSingleMessageWithoutPrefix(Player player, String messageKey, Object ... args) {
        String message;
        if (this.plugin instanceof ShardsPlugin && (message = ((ShardsPlugin)this.plugin).getLangManager().getMessageWithoutPrefix(messageKey)) != null && !message.isEmpty()) {
            message = this.replaceCustomPlaceholders(message, player, args);
            player.sendMessage(ColorUtils.color(message));
        }
    }

    private String replaceCustomPlaceholders(String message, Player player, Object ... args) {
        if (message == null) {
            return "";
        }
        if (this.plugin instanceof ShardsPlugin) {
            int gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(player.getUniqueId());
            message = message.replace("%player%", player.getName()).replace("%shards%", String.valueOf(gems)).replace("%shards_send%", String.valueOf(gems));
        }
        for (int i = 0; i < args.length; ++i) {
            message = message.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return message;
    }

    public boolean isAwaitingChatInput(Player player) {
        return this.awaitingChatInput.getOrDefault(player, false);
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (this.isAwaitingChatInput(player)) {
            event.setCancelled(true);
            String message = event.getMessage();
            if (this.processingChat.contains(player)) {
                return;
            }
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                String finalMessage = message;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> this.onChatInput(finalPlayer, finalMessage));
            } else {
                Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> this.onChatInput(player, message));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        this.resetPlayerState(player);
        this.openPayGUIs.remove(player);
        this.currentPages.remove(player);
    }

    public void reloadPayConfig() {
        this.closeAllOpenGUIs();
        this.loadPayConfig();
    }

    private void closeAllOpenGUIs() {
        for (Player player : new ArrayList<Player>(this.openPayGUIs.keySet())) {
            if (!player.isOnline()) continue;
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)finalPlayer).closeInventory());
                continue;
            }
            player.closeInventory();
        }
        this.openPayGUIs.clear();
        this.currentPages.clear();
        this.playerLists.clear();
    }

    public String getGUITitle() {
        return ColorUtils.color(this.payConfig.getString("gui.title", "&8\ua731\u029c\u1d00\u0280\u1d05 (Page %current_page%)"));
    }

    public int getGUISize() {
        int rows = this.payConfig.getInt("gui.rows", 6);
        return rows * 9;
    }

    public boolean isBackgroundFillEnabled() {
        return this.payConfig.getBoolean("background.fill", false);
    }

    public ItemStack getBackgroundItem() {
        Material material;
        String materialName = this.payConfig.getString("background.material", "BLACK_STAINED_GLASS_PANE");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.BLACK_STAINED_GLASS_PANE;
        }
        String name = ColorUtils.color(this.payConfig.getString("background.name", ""));
        List<String> lore = this.payConfig.getStringList("background.lore");
        ArrayList<String> coloredLore = new ArrayList<String>();
        for (String line : lore) {
            coloredLore.add(ColorUtils.color(line));
        }
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (!coloredLore.isEmpty()) {
                meta.setLore(coloredLore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public List<Integer> getBackgroundSlots() {
        if (!this.isBackgroundFillEnabled()) {
            return new ArrayList<Integer>();
        }
        if (this.payConfig.isString("background.slots")) {
            return this.parseSlotRanges(this.payConfig.getString("background.slots", ""));
        }
        return this.payConfig.getIntegerList("background.slots");
    }

    private List<Integer> parseSlotRanges(String slotRanges) {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        if (slotRanges == null || slotRanges.isEmpty()) {
            return slots;
        }
        try {
            for (String range : slotRanges.split(",")) {
                if ((range = range.trim()).contains("-")) {
                    String[] parts = range.split("-");
                    if (parts.length != 2) continue;
                    int start = Integer.parseInt(parts[0].trim());
                    int end = Integer.parseInt(parts[1].trim());
                    for (int i = start; i <= end; ++i) {
                        slots.add(i);
                    }
                    continue;
                }
                slots.add(Integer.parseInt(range));
            }
        }
        catch (NumberFormatException numberFormatException) { CoreLog.debug("PayGUI", numberFormatException); }
        return slots;
    }

    public ItemStack getItem(String itemKey, Player player, int currentPage, int totalPages, int totalPlayers) {
        Material material;
        String path = "items." + itemKey;
        if (!this.payConfig.contains(path)) {
            return null;
        }
        String materialName = this.payConfig.getString(path + ".material", "STONE");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.STONE;
        }
        String name = this.payConfig.getString(path + ".name", " ");
        List<String> lore = this.payConfig.getStringList(path + ".lore");
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("current_page", String.valueOf(currentPage));
        placeholders.put("total_pages", String.valueOf(totalPages));
        placeholders.put("total_players", String.valueOf(totalPlayers));
        if (player != null) {
            int gems = 0;
            if (this.plugin instanceof ShardsPlugin) {
                gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(player.getUniqueId());
            }
            placeholders.put("player", player.getName());
            placeholders.put("shards", String.valueOf(gems));
        }
        name = PlaceholderManager.replacePlaceholders(name, placeholders);
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            formattedLore.add(ColorUtils.color(PlaceholderManager.replacePlaceholders(line, placeholders)));
        }
        ItemStack item = new ItemStack(material, 1);
        if (material == Material.PLAYER_HEAD && this.payConfig.contains(path + ".skull-owner")) {
            SkullMeta skullMeta = (SkullMeta)item.getItemMeta();
            if (skullMeta != null) {
                String skullOwner = this.payConfig.getString(path + ".skull-owner");
                if (skullOwner != null && skullOwner.equals("%player%") && player != null) {
                    skullMeta.setOwningPlayer((OfflinePlayer)player);
                } else if (skullOwner != null && !skullOwner.equals("%player%")) {
                    OfflinePlayer skullPlayer = Bukkit.getOfflinePlayer((String)skullOwner);
                    skullMeta.setOwningPlayer(skullPlayer);
                }
                skullMeta.setDisplayName(ColorUtils.color(name));
                skullMeta.setLore(formattedLore);
                item.setItemMeta((ItemMeta)skullMeta);
            }
        } else {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.color(name));
                meta.setLore(formattedLore);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public int getItemSlot(String itemKey) {
        return this.payConfig.getInt("items." + itemKey + ".slot", -1);
    }

    public boolean hasItem(String itemKey) {
        return this.payConfig.contains("items." + itemKey);
    }

    private List<OfflinePlayer> getAllPlayers() {
        File[] playerFiles;
        ArrayList<OfflinePlayer> allPlayers = new ArrayList<OfflinePlayer>(Bukkit.getOnlinePlayers());
        File playerDataFolder = new File(this.plugin.getDataFolder(), "Data/playerdata");
        if (playerDataFolder.exists() && (playerFiles = playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"))) != null) {
            for (File playerFile : playerFiles) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
                    String uuidString = config.getString("uuid");
                    if (uuidString == null) continue;
                    UUID uuid = UUID.fromString(uuidString);
                    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((UUID)uuid);
                    boolean alreadyExists = allPlayers.stream().anyMatch(p -> p.getUniqueId().equals(uuid));
                    if (alreadyExists) continue;
                    allPlayers.add(offlinePlayer);
                }
                catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
            }
        }
        return allPlayers;
    }

    private void setConfiguredItem(Inventory gui, String itemKey, Player player, int currentPage, int totalPages, int totalPlayers) {
        if (this.hasItem(itemKey)) {
            int slot = this.getItemSlot(itemKey);
            ItemStack item = this.getItem(itemKey, player, currentPage, totalPages, totalPlayers);
            if (slot >= 0 && slot < gui.getSize() && item != null) {
                gui.setItem(slot, item);
            }
        }
    }

    public void closePayGUI(Player player) {
        this.resetPlayerState(player);
        this.openPayGUIs.remove(player);
        this.currentPages.remove(player);
    }

    public boolean isPayGUI(Inventory inventory) {
        return this.openPayGUIs.containsValue(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null) {
            return;
        }
        if (this.isPayGUI(event.getInventory())) {
            event.setCancelled(true);
            HumanEntity humanEntity = event.getWhoClicked();
            if (humanEntity instanceof Player) {
                Player player = (Player)humanEntity;
                if (event.getCurrentItem() != null && event.getClickedInventory().equals((Object)event.getInventory())) {
                    if (this.plugin instanceof ShardsPlugin) {
                        ((ShardsPlugin)this.plugin).getSoundManager().playClickSound(player);
                    }
                    this.handleButtonClick(player, event.getSlot(), event.getCurrentItem());
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (this.isPayGUI(event.getInventory())) {
            event.setCancelled(true);
        }
    }

    private void handleButtonClick(Player player, int slot, ItemStack item) {
        try {
            if (this.hasItem("back-page") && slot == this.getItemSlot("back-page")) {
                if (this.plugin instanceof ShardsPlugin) {
                    ((ShardsPlugin)this.plugin).getViewManager().openGUI(player);
                }
                return;
            }
            if (this.hasItem("refresh") && slot == this.getItemSlot("refresh")) {
                int currentPage = this.currentPages.getOrDefault(player, 1);
                this.openPayGUI(player, currentPage);
                return;
            }
            if (this.hasItem("previous-page") && slot == this.getItemSlot("previous-page")) {
                int currentPage = this.currentPages.getOrDefault(player, 1);
                if (currentPage > 1) {
                    this.openPayGUI(player, currentPage - 1);
                }
                return;
            }
            if (this.hasItem("next-page") && slot == this.getItemSlot("next-page")) {
                int currentPage = this.currentPages.getOrDefault(player, 1);
                List<OfflinePlayer> allPlayers = this.getAllPlayers();
                allPlayers.removeIf(offlinePlayer -> offlinePlayer.getUniqueId().equals(player.getUniqueId()));
                int totalPages = (int)Math.ceil((double)allPlayers.size() / 45.0);
                if (totalPages < 1) {
                    totalPages = 1;
                }
                if (currentPage < totalPages) {
                    this.openPayGUI(player, currentPage + 1);
                }
                return;
            }
            if (slot >= 0 && slot < 45) {
                this.handlePlayerSelection(player, slot, item);
            }
        }
        catch (Exception exception) { CoreLog.warn("PayGUI", exception); }
    }

    private void handlePlayerSelection(Player player, int slot, ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) {
            return;
        }
        if (this.awaitingChatInput.getOrDefault(player, false).booleanValue()) {
            return;
        }
        List<OfflinePlayer> playerList = this.playerLists.get(player);
        if (playerList == null) {
            return;
        }
        int currentPage = this.currentPages.getOrDefault(player, 1);
        int startIndex = Math.max(0, (currentPage - 1) * 45);
        int playerIndex = startIndex + slot;
        if (playerIndex >= 0 && playerIndex < playerList.size()) {
            OfflinePlayer targetPlayer = playerList.get(playerIndex);
            this.startChatInput(player, targetPlayer);
        }
    }
}

