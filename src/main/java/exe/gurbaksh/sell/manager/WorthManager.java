package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.LevelManager;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.manager.SellManager;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;

public class WorthManager
implements Listener {
    private final PriceManager priceManager;
    private final CurrencyFormatter currencyFormatter;
    private final SellManager sellManager;
    private final Sell plugin;
    private final boolean isFolia;
    private boolean enabled;
    private String loreFormat;
    private boolean shulkerSupportEnabled;
    private final ConcurrentHashMap<Material, Double> priceCache = new ConcurrentHashMap();
    private List<String> dontShowInGuis;
    private final ConcurrentHashMap<Player, Boolean> playerInBlockedGUI = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Long> loreRemovalUntil = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Long> lastUpdateTime = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Boolean> playerWorthToggleStatus = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Boolean> playerInventoryFullCache = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Long> blockBreakCooldown = new ConcurrentHashMap();
    private final ConcurrentHashMap<Player, Boolean> playerIsBreakingBlock = new ConcurrentHashMap();
    private static final long LORE_REMOVAL_DURATION = 400L;
    private static final long UPDATE_INTERVAL = 400L;
    private static final long BLOCK_BREAK_COOLDOWN_TICKS = 50L;
    private static final long UPDATE_TIMER_TICKS = 400L;
    private String worthPrefix;
    private String worthSuffix;
    private boolean debug = true;

    public WorthManager(PriceManager priceManager, CurrencyFormatter currencyFormatter, SellManager sellManager, boolean isFolia) {
        this.priceManager = priceManager;
        this.currencyFormatter = currencyFormatter;
        this.sellManager = sellManager;
        this.plugin = sellManager.getPlugin();
        this.isFolia = isFolia;
        this.loadConfig();
        this.warmupCache();
        this.startUpdateTimer();
        if (this.debug) {
            // empty if block
        }
    }

    private void loadConfig() {
        this.enabled = this.plugin.getConfig().getBoolean("worth-lore.enabled", true);
        this.loreFormat = this.plugin.getConfig().getString("worth-lore.lore-format", "&7Worth: &#0bf52b%price%");
        this.shulkerSupportEnabled = this.plugin.getConfig().getBoolean("shulker-support.enabled", true);
        this.dontShowInGuis = this.plugin.getConfig().getStringList("don-t-show-gui");
        if (this.dontShowInGuis == null) {
            this.dontShowInGuis = new ArrayList<String>();
        }
        this.updateWorthPrefixSuffix();
        if (this.debug) {
            // empty if block
        }
    }

    private void updateWorthPrefixSuffix() {
        if (this.loreFormat == null || this.loreFormat.isEmpty()) {
            this.worthPrefix = null;
            this.worthSuffix = null;
            return;
        }
        String withColors = ColorUtils.color(this.loreFormat);
        String plainFormat = ColorUtils.stripColors((String)withColors);
        if (plainFormat == null || plainFormat.isEmpty()) {
            this.worthPrefix = null;
            this.worthSuffix = null;
            return;
        }
        int priceIndex = plainFormat.indexOf("%price%");
        if (priceIndex >= 0) {
            this.worthPrefix = plainFormat.substring(0, priceIndex);
            this.worthSuffix = plainFormat.substring(priceIndex + 7);
        } else {
            this.worthPrefix = plainFormat;
            this.worthSuffix = "";
        }
        if (this.debug) {
            // empty if block
        }
    }

    private boolean isWorthLoreLine(String line) {
        if (this.worthPrefix == null) {
            return false;
        }
        if (line == null) {
            return false;
        }
        String strippedLine = ColorUtils.stripColors((String)ColorUtils.color(line));
        if (!strippedLine.startsWith(this.worthPrefix)) {
            return false;
        }
        if (!strippedLine.endsWith(this.worthSuffix)) {
            return false;
        }
        int start = this.worthPrefix.length();
        int end = strippedLine.length() - this.worthSuffix.length();
        String pricePart = strippedLine.substring(start, end);
        String cleanPrice = pricePart.replaceAll("^[\\$\u20ac\u00a5\u00a3]|[\\$\u20ac\u00a5\u00a3]$", "");
        boolean isValid = false;
        if (cleanPrice.matches("\\d+(?:[\\.,]\\d+)?[KMB]")) {
            isValid = true;
        } else if (cleanPrice.matches("\\d+(?:[\\.,]\\d+)?")) {
            isValid = true;
        }
        return isValid;
    }

    private void warmupCache() {
        this.plugin.runAsync(() -> {
            for (Material material : Material.values()) {
                Double price = this.priceManager.getPrice(material);
                if (price == null) continue;
                this.priceCache.put(material, price);
            }
            if (this.debug) {
                // empty if block
            }
        });
    }

    private void startUpdateTimer() {
        long initialDelay = this.isFolia ? 10L : 0L;
        this.plugin.runTaskTimer(() -> {
            if (!this.enabled) {
                return;
            }
            long currentTime = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                Long lastUpdate;
                if (this.isInBlockBreakCooldown(player) || (lastUpdate = this.lastUpdateTime.get(player)) != null && currentTime - lastUpdate < 400L) continue;
                if (this.debug) {
                    // empty if block
                }
                this.updatePlayerInventory(player);
                this.lastUpdateTime.put(player, currentTime);
            }
        }, initialDelay, 400L);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!this.enabled) {
            return;
        }
        Player player = event.getPlayer();
        this.loadPlayerToggleStatus(player);
        if (this.debug) {
            // empty if block
        }
        this.plugin.runTaskLater(() -> {
            if (player.isOnline()) {
                this.updatePlayerInventory(player);
            }
        }, 5L);
    }

    @EventHandler
    public void onPlayerGameModeChange(PlayerGameModeChangeEvent event) {
        if (!this.enabled) {
            return;
        }
        Player player = event.getPlayer();
        if (this.debug) {
            // empty if block
        }
        this.plugin.runTaskLater(() -> {
            if (player.isOnline()) {
                this.removeAllWorthLoresFromInventory(player);
                this.updatePlayerInventory(player);
            }
        }, 1L);
    }

    public void onEntityPickupItem(EntityPickupItemEvent entityPickupItemEvent) {
        if (this.enabled && entityPickupItemEvent.getEntity() instanceof Player) {
            Player player = (Player)entityPickupItemEvent.getEntity();
            ItemStack itemStack = entityPickupItemEvent.getItem().getItemStack();
            boolean bl = !this.isInBlockBreakCooldown(player) && !this.playerIsBreakingBlock.containsKey(player) && this.playerInBlockedGUI.getOrDefault(player, false) == false && !this.isLoreRemovalActive(player) && this.getPlayerWorthToggleStatus(player) && !this.shouldDisableDueToFullInventory(player) && player.getGameMode() != GameMode.CREATIVE;
            this.updateItem(itemStack, bl, player);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!this.enabled) {
            return;
        }
        Player player = event.getPlayer();
        if (this.debug) {
            // empty if block
        }
        this.playerIsBreakingBlock.put(player, true);
        this.removeAllWorthLoresFromInventory(player);
        this.setBlockBreakCooldown(player);
        this.plugin.runTaskLater(() -> this.playerIsBreakingBlock.remove(player), 5L);
    }

    private void setBlockBreakCooldown(Player player) {
        this.blockBreakCooldown.put(player, System.currentTimeMillis());
        if (this.debug) {
            // empty if block
        }
        this.plugin.runTaskLater(() -> {
            this.blockBreakCooldown.remove(player);
            if (this.debug) {
                // empty if block
            }
            if (player.isOnline()) {
                this.updatePlayerInventory(player);
            }
        }, 50L);
    }

    private boolean isInBlockBreakCooldown(Player player) {
        boolean inCooldown = this.blockBreakCooldown.containsKey(player);
        if (!this.debug || inCooldown) {
            // empty if block
        }
        return inCooldown;
    }

    public void onInventoryClick(InventoryClickEvent inventoryClickEvent) {
        if (this.enabled && inventoryClickEvent.getWhoClicked() instanceof Player) {
            Player player = (Player)inventoryClickEvent.getWhoClicked();
            InventoryType inventoryType = inventoryClickEvent.getView().getTopInventory().getType();
            if (inventoryType != InventoryType.CRAFTING && inventoryType != InventoryType.PLAYER) {
                ItemStack itemStack;
                ItemStack itemStack2 = inventoryClickEvent.getCurrentItem();
                if (itemStack2 != null && itemStack2.getType() != Material.AIR) {
                    this.removeWorthLoreFast(itemStack2);
                }
                if ((itemStack = inventoryClickEvent.getCursor()) != null && itemStack.getType() != Material.AIR) {
                    this.removeWorthLoreFast(itemStack);
                }
                this.activateLoreRemoval(player);
            }
        }
    }

    public void onInventoryDrag(InventoryDragEvent inventoryDragEvent) {
        if (this.enabled && inventoryDragEvent.getWhoClicked() instanceof Player) {
            Player player = (Player)inventoryDragEvent.getWhoClicked();
            InventoryType inventoryType = inventoryDragEvent.getView().getTopInventory().getType();
            if (inventoryType != InventoryType.CRAFTING && inventoryType != InventoryType.PLAYER) {
                for (ItemStack itemStack : inventoryDragEvent.getNewItems().values()) {
                    if (itemStack == null || itemStack.getType() == Material.AIR) continue;
                    this.removeWorthLoreFast(itemStack);
                }
                this.activateLoreRemoval(player);
            }
        }
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        InventoryType type;
        if (!this.enabled || !(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        String title = event.getView().getTitle();
        boolean isBlocked = false;
        for (String blockedTitle : this.dontShowInGuis) {
            String translatedBlocked = ColorUtils.color(blockedTitle);
            if (!title.contains(translatedBlocked)) continue;
            isBlocked = true;
            break;
        }
        this.playerInBlockedGUI.put(player, isBlocked);
        if (this.debug) {
            // empty if block
        }
        if (this.isContainer(type = event.getInventory().getType())) {
            for (ItemStack item : event.getInventory().getContents()) {
                if (item == null || item.getType() == Material.AIR) continue;
                this.removeWorthLoreFast(item);
            }
        }
        this.updatePlayerInventory(player);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!this.enabled || !(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        if (this.debug) {
            // empty if block
        }
        this.playerInBlockedGUI.remove(player);
        this.updatePlayerInventory(player);
    }

    private void loadPlayerToggleStatus(Player player) {
        boolean toggleStatus = this.plugin.getPlayerDataManager().getPlayerConfig(player).getBoolean("worth-toggle", true);
        this.playerWorthToggleStatus.put(player, toggleStatus);
    }

    private void savePlayerToggleStatus(Player player, boolean status) {
        this.plugin.getPlayerDataManager().getPlayerConfig(player).set("worth-toggle", (Object)status);
        this.plugin.getPlayerDataManager().savePlayerConfig(player);
        this.playerWorthToggleStatus.put(player, status);
    }

    public void togglePlayerWorthLore(Player player) {
        boolean bl = this.playerWorthToggleStatus.getOrDefault(player, true);
        boolean bl2 = !bl;
        this.removeAllWorthLoresFromInventory(player);
        this.savePlayerToggleStatus(player, bl2);
        String string = bl2 ? this.sellManager.getLangManager().getMessage("messages.worth-toggle-enabled") : this.sellManager.getLangManager().getMessage("messages.worth-toggle-disabled");
        player.sendMessage(string);
    }

    private void removeAllWorthLoresFromInventory(Player player) {
        if (player == null) {
            return;
        }
        if (this.debug) {
            // empty if block
        }
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() == Material.AIR) continue;
            this.removeWorthLoreFast(item);
        }
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand != null && offHand.getType() != Material.AIR) {
            this.removeWorthLoreFast(offHand);
        }
    }

    public boolean getPlayerWorthToggleStatus(Player player) {
        return this.playerWorthToggleStatus.getOrDefault(player, true);
    }

    public void setPlayerWorthToggleStatus(Player player, boolean status) {
        this.savePlayerToggleStatus(player, status);
        this.updatePlayerInventory(player);
    }

    private void activateLoreRemoval(Player player) {
        this.loreRemovalUntil.put(player, System.currentTimeMillis() + 400L);
        if (this.debug) {
            // empty if block
        }
        this.updatePlayerInventory(player);
    }

    private boolean isInventoryNearlyFull(Player player) {
        if (player == null) {
            return false;
        }
        PlayerInventory inv = player.getInventory();
        int freeSlots = 0;
        for (int i = 0; i <= 35; ++i) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() != Material.AIR) continue;
            ++freeSlots;
        }
        ItemStack offHand = inv.getItem(40);
        if (offHand == null || offHand.getType() == Material.AIR) {
            ++freeSlots;
        }
        return freeSlots <= 1;
    }

    private void updateInventoryFullStatus(Player player) {
        boolean isNearlyFull = this.isInventoryNearlyFull(player);
        Boolean cachedStatus = this.playerInventoryFullCache.get(player);
        if (cachedStatus == null || cachedStatus != isNearlyFull) {
            if (this.debug) {
                // empty if block
            }
            this.playerInventoryFullCache.put(player, isNearlyFull);
        }
    }

    private boolean shouldDisableDueToFullInventory(Player player) {
        Boolean isNearlyFull = this.playerInventoryFullCache.get(player);
        if (isNearlyFull == null) {
            isNearlyFull = this.isInventoryNearlyFull(player);
            this.playerInventoryFullCache.put(player, isNearlyFull);
        }
        return isNearlyFull;
    }

    private void updatePlayerInventory(Player player) {
        if (!player.isOnline()) {
            return;
        }
        if (this.isInBlockBreakCooldown(player)) {
            return;
        }
        if (this.playerIsBreakingBlock.containsKey(player)) {
            return;
        }
        try {
            ItemStack cursor;
            ItemStack[] contents;
            boolean shouldAddLore;
            this.updateInventoryFullStatus(player);
            boolean showWorth = this.playerInBlockedGUI.getOrDefault(player, false) == false;
            boolean loreRemovalActive = this.isLoreRemovalActive(player);
            boolean worthToggleEnabled = this.getPlayerWorthToggleStatus(player);
            boolean inventoryFull = this.shouldDisableDueToFullInventory(player);
            boolean isCreative = player.getGameMode() == GameMode.CREATIVE;
            boolean bl = shouldAddLore = showWorth && !loreRemovalActive && worthToggleEnabled && !inventoryFull && !isCreative;
            if (!this.debug || shouldAddLore) {
                // empty if block
            }
            for (ItemStack item : contents = player.getInventory().getContents()) {
                if (item == null || item.getType() == Material.AIR) continue;
                this.updateItem(item, shouldAddLore, player);
            }
            ItemStack offHand = player.getInventory().getItemInOffHand();
            if (offHand != null && offHand.getType() != Material.AIR) {
                this.updateItem(offHand, shouldAddLore, player);
            }
            if ((cursor = player.getItemOnCursor()) != null && cursor.getType() != Material.AIR) {
                this.updateItem(cursor, shouldAddLore, player);
            }
        }
        catch (Exception exception) {
            if (this.debug) {
                // empty if block
            }
        }
    }

    private void updateItem(ItemStack itemStack, boolean bl, Player player) {
        if (itemStack == null) {
            return;
        }
        if (itemStack.getType() == Material.AIR) {
            return;
        }
        try {
            boolean bl2;
            boolean bl3 = this.hasWorthLore(itemStack);
            if (bl && this.shulkerSupportEnabled && this.isShulkerBox(itemStack)) {
                this.removeWorthLoreFast(itemStack);
                this.updateShulkerLoreFast(itemStack, player);
                return;
            }
            Double d = null;
            if (bl) {
                d = this.calculateTotalItemValue(itemStack, player);
            }
            boolean bl4 = bl2 = d != null;
            if (bl3 == bl2) {
                return;
            }
            this.removeWorthLoreFast(itemStack);
            if (bl && d != null && d > 0.0) {
                this.addWorthLoreFast(itemStack, d);
            }
            return;
        }
        catch (Exception exception) {
            if (this.debug) {
                CoreLog.error("WorthManager", exception);
            }
            return;
        }
    }

    private boolean hasWorthLore(ItemStack item) {
        if (!item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) {
            return false;
        }
        for (String line : meta.getLore()) {
            if (!this.isWorthLoreLine(line)) continue;
            return true;
        }
        return false;
    }

    private boolean isLoreRemovalActive(Player player) {
        Long removalEnd = this.loreRemovalUntil.get(player);
        if (removalEnd == null) {
            return false;
        }
        if (System.currentTimeMillis() > removalEnd) {
            this.loreRemovalUntil.remove(player);
            return false;
        }
        return true;
    }

    private boolean isContainer(InventoryType type) {
        return type == InventoryType.CHEST || type == InventoryType.ENDER_CHEST || type == InventoryType.BARREL || type == InventoryType.SHULKER_BOX || type == InventoryType.HOPPER || type == InventoryType.DROPPER || type == InventoryType.DISPENSER;
    }

    private void removeWorthLoreFast(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) {
            return;
        }
        try {
            ItemMeta meta = item.getItemMeta();
            if (meta == null || !meta.hasLore()) {
                return;
            }
            List<String> lore = meta.getLore();
            if (lore == null || lore.isEmpty()) {
                return;
            }
            ArrayList<String> newLore = new ArrayList<String>();
            boolean loreRemoved = false;
            for (String line : lore) {
                if (!this.isWorthLoreLine(line)) {
                    newLore.add(line);
                    continue;
                }
                loreRemoved = true;
                if (!this.debug) continue;
            }
            if (loreRemoved) {
                if (newLore.isEmpty()) {
                    meta.setLore(null);
                } else {
                    meta.setLore(newLore);
                }
                item.setItemMeta(meta);
            }
        }
        catch (Exception exception) { CoreLog.warn("WorthManager", exception); }
    }

    private void addWorthLoreFast(ItemStack item, double totalPrice) {
        try {
            ItemMeta meta = item.getItemMeta();
            if (meta == null) {
                return;
            }
            ArrayList<String> lore = meta.getLore();
            if (lore == null) {
                lore = new ArrayList<String>(1);
            }
            String worthLine = this.formatWorthLine(totalPrice);
            boolean alreadyExists = false;
            for (String line : lore) {
                if (!this.isWorthLoreLine(line)) continue;
                alreadyExists = true;
                break;
            }
            if (!alreadyExists) {
                if (this.debug) {
                    // empty if block
                }
                lore.add(worthLine);
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
        }
        catch (Exception exception) { CoreLog.warn("WorthManager", exception); }
    }

    private void updateShulkerLoreFast(ItemStack shulkerBox, Player player) {
        block12: {
            if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
                return;
            }
            try {
                BlockStateMeta meta = (BlockStateMeta)shulkerBox.getItemMeta();
                if (meta == null) {
                    return;
                }
                BlockState state = meta.getBlockState();
                if (!(state instanceof ShulkerBox)) {
                    return;
                }
                ShulkerBox shulker = (ShulkerBox)state;
                Inventory shulkerInventory = shulker.getInventory();
                if (shulkerInventory == null) {
                    return;
                }
                double totalValue = 0.0;
                int itemCount = 0;
                Double shulkerBoxPrice = this.getSingleItemPrice(shulkerBox, player);
                if (shulkerBoxPrice != null && shulkerBoxPrice > 0.0) {
                    totalValue += shulkerBoxPrice.doubleValue();
                }
                for (ItemStack item : shulkerInventory.getContents()) {
                    Double price;
                    if (item == null || item.getType() == Material.AIR || (price = this.getSingleItemPrice(item, player)) == null || !(price > 0.0)) continue;
                    totalValue += price * (double)item.getAmount();
                    itemCount += item.getAmount();
                }
                ArrayList<String> lore = meta.getLore();
                if (lore == null) {
                    lore = new ArrayList<String>();
                } else {
                    ArrayList<String> newLore = new ArrayList<String>();
                    for (String line : lore) {
                        if (this.isWorthLoreLine(line)) continue;
                        newLore.add(line);
                    }
                    lore = newLore;
                }
                if (totalValue > 0.0) {
                    String worthLine = this.formatShulkerWorthLine(totalValue, itemCount);
                    lore.add(worthLine);
                }
                meta.setLore(lore.isEmpty() ? null : lore);
                shulkerBox.setItemMeta((ItemMeta)meta);
            }
            catch (Exception exception) {
                if (!this.debug) break block12;
                CoreLog.error("WorthManager", exception);
            }
        }
    }

    private Double calculateTotalItemValue(ItemStack item, Player player) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        Double singlePrice = this.getSingleItemPrice(item, player);
        if (singlePrice == null || singlePrice <= 0.0) {
            return null;
        }
        return singlePrice * (double)item.getAmount();
    }

    private Double getSingleItemPrice(ItemStack item, Player player) {
        String category;
        LevelManager levelManager;
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        Double basePrice = this.priceManager.getPriceWithDurability(item);
        if (basePrice == null || basePrice <= 0.0) {
            return null;
        }
        if (this.plugin.isSellMultiEnabled() && (levelManager = this.plugin.getLevelManager()) != null && player != null && (category = levelManager.getCategoryForItem(item)) != null) {
            return levelManager.calculatePriceWithMultiplier(player, category, basePrice);
        }
        return basePrice;
    }

    private Double getSingleItemPrice(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        return this.priceManager.getPriceWithDurability(item);
    }

    private String formatShulkerWorthLine(double totalValue, int itemCount) {
        String formattedValue = this.currencyFormatter.format(totalValue);
        String line = this.loreFormat.replace("%price%", formattedValue);
        return ColorUtils.color(line);
    }

    private String formatWorthLine(double totalPrice) {
        String formattedPrice = this.currencyFormatter.format(totalPrice);
        String line = this.loreFormat.replace("%price%", formattedPrice);
        return ColorUtils.color(line);
    }

    private boolean isShulkerBox(ItemStack item) {
        if (item == null) {
            return false;
        }
        Material type = item.getType();
        return type == Material.SHULKER_BOX || type == Material.WHITE_SHULKER_BOX || type == Material.ORANGE_SHULKER_BOX || type == Material.MAGENTA_SHULKER_BOX || type == Material.LIGHT_BLUE_SHULKER_BOX || type == Material.YELLOW_SHULKER_BOX || type == Material.LIME_SHULKER_BOX || type == Material.PINK_SHULKER_BOX || type == Material.GRAY_SHULKER_BOX || type == Material.LIGHT_GRAY_SHULKER_BOX || type == Material.CYAN_SHULKER_BOX || type == Material.PURPLE_SHULKER_BOX || type == Material.BLUE_SHULKER_BOX || type == Material.BROWN_SHULKER_BOX || type == Material.GREEN_SHULKER_BOX || type == Material.RED_SHULKER_BOX || type == Material.BLACK_SHULKER_BOX;
    }

    public ItemStack processItemInstant(ItemStack item) {
        if (this.enabled && item != null && item.getType() != Material.AIR) {
            this.updateItem(item, true, null);
        }
        return item;
    }

    public List<ItemStack> processItemsInstant(List<ItemStack> items) {
        if (!this.enabled) {
            return items;
        }
        for (ItemStack item : items) {
            this.processItemInstant(item);
        }
        return items;
    }

    public void forceUpdatePlayer(Player player) {
        this.updatePlayerInventory(player);
    }

    public void onInventoryChanged(Player player) {
        this.activateLoreRemoval(player);
    }

    public void reloadConfig() {
        this.loadConfig();
        this.priceCache.clear();
        this.warmupCache();
        this.playerInBlockedGUI.clear();
        this.loreRemovalUntil.clear();
        this.playerInventoryFullCache.clear();
        this.blockBreakCooldown.clear();
        if (this.debug) {
            // empty if block
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public String getLoreFormat() {
        return this.loreFormat;
    }

    public boolean isShulkerSupportEnabled() {
        return this.shulkerSupportEnabled;
    }
}

