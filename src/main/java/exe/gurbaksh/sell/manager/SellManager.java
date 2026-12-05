package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.gui.MainGUI;
import exe.gurbaksh.sell.gui.ProgressGUI;
import exe.gurbaksh.sell.gui.ProgressItemListGUI;
import exe.gurbaksh.sell.gui.SellHistoryGUI;
import exe.gurbaksh.sell.gui.WorthGUI;
import exe.gurbaksh.sell.manager.LangManager;
import exe.gurbaksh.sell.manager.LevelManager;
import exe.gurbaksh.sell.manager.PlayerDataManager;
import exe.gurbaksh.sell.manager.PriceManager;
import exe.gurbaksh.sell.manager.WorthManager;
import exe.gurbaksh.sell.utils.CurrencyFormatter;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.plugin.Plugin;

public class SellManager
implements Listener {
    private final Sell plugin;
    private final Economy economy;
    private final CurrencyFormatter currencyFormatter;
    private final PriceManager priceManager;
    private final LangManager langManager;
    private final PlayerDataManager playerDataManager;
    private final boolean isFolia;
    private final Map<UUID, MainGUI> openGUIs;
    private final Map<UUID, WorthGUI> openWorthGUIs;
    private final Map<UUID, SellHistoryGUI> openHistoryGUIs;
    private final Map<UUID, ProgressGUI> openProgressGUIs;
    private final Map<UUID, ProgressItemListGUI> openProgressItemListGUIs;
    private Sound sellSuccessSound;
    private Sound noSellableItemsSound;
    private Sound pluginReloadedSound;
    private Sound clickSound;
    private final Map<String, Sound> soundConversionTable;
    private boolean shulkerSupportEnabled;

    public SellManager(Sell plugin, Economy economy, CurrencyFormatter currencyFormatter, LangManager langManager, PlayerDataManager playerDataManager, boolean isFolia) {
        this.plugin = plugin;
        this.economy = economy;
        this.currencyFormatter = currencyFormatter;
        this.priceManager = new PriceManager();
        this.langManager = langManager;
        this.playerDataManager = playerDataManager;
        this.isFolia = isFolia;
        this.openGUIs = new ConcurrentHashMap<UUID, MainGUI>();
        this.openWorthGUIs = new ConcurrentHashMap<UUID, WorthGUI>();
        this.openHistoryGUIs = new ConcurrentHashMap<UUID, SellHistoryGUI>();
        this.openProgressGUIs = new ConcurrentHashMap<UUID, ProgressGUI>();
        this.openProgressItemListGUIs = new ConcurrentHashMap<UUID, ProgressItemListGUI>();
        this.soundConversionTable = this.createSoundConversionTable();
        this.shulkerSupportEnabled = plugin.isShulkerSupportEnabled();
        this.loadSounds();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private Map<String, Sound> createSoundConversionTable() {
        HashMap<String, Sound> table = new HashMap<String, Sound>();
        table.put("entity.experience_orb.pickup", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        table.put("entity.villager.no", Sound.ENTITY_VILLAGER_NO);
        table.put("entity.villager.yes", Sound.ENTITY_VILLAGER_YES);
        table.put("entity.player.levelup", Sound.ENTITY_PLAYER_LEVELUP);
        table.put("entity.player.burp", Sound.ENTITY_PLAYER_BURP);
        table.put("entity.player.hurt", Sound.ENTITY_PLAYER_HURT);
        table.put("entity.item.pickup", Sound.ENTITY_ITEM_PICKUP);
        table.put("entity.arrow.hit", Sound.ENTITY_ARROW_HIT);
        table.put("entity.chicken.egg", Sound.ENTITY_CHICKEN_EGG);
        table.put("entity.creeper.primed", Sound.ENTITY_CREEPER_PRIMED);
        table.put("entity.ender_dragon.death", Sound.ENTITY_ENDER_DRAGON_DEATH);
        table.put("entity.generic.explode", Sound.ENTITY_GENERIC_EXPLODE);
        table.put("entity.generic.eat", Sound.ENTITY_GENERIC_EAT);
        table.put("entity.generic.drink", Sound.ENTITY_GENERIC_DRINK);
        table.put("block.note_block.pling", Sound.BLOCK_NOTE_BLOCK_PLING);
        table.put("block.note_block.bell", Sound.BLOCK_NOTE_BLOCK_BELL);
        table.put("block.note_block.harp", Sound.BLOCK_NOTE_BLOCK_HARP);
        table.put("block.anvil.land", Sound.BLOCK_ANVIL_LAND);
        table.put("block.anvil.use", Sound.BLOCK_ANVIL_USE);
        table.put("block.chest.open", Sound.BLOCK_CHEST_OPEN);
        table.put("block.chest.close", Sound.BLOCK_CHEST_CLOSE);
        table.put("block.ender_chest.open", Sound.BLOCK_ENDER_CHEST_OPEN);
        table.put("block.ender_chest.close", Sound.BLOCK_ENDER_CHEST_CLOSE);
        table.put("block.wooden_door.open", Sound.BLOCK_WOODEN_DOOR_OPEN);
        table.put("block.wooden_door.close", Sound.BLOCK_WOODEN_DOOR_CLOSE);
        table.put("block.iron_door.open", Sound.BLOCK_IRON_DOOR_OPEN);
        table.put("block.iron_door.close", Sound.BLOCK_IRON_DOOR_CLOSE);
        table.put("block.stone.break", Sound.BLOCK_STONE_BREAK);
        table.put("block.stone.place", Sound.BLOCK_STONE_PLACE);
        table.put("block.grass.break", Sound.BLOCK_GRASS_BREAK);
        table.put("block.grass.place", Sound.BLOCK_GRASS_PLACE);
        table.put("block.glass.break", Sound.BLOCK_GLASS_BREAK);
        table.put("block.glass.place", Sound.BLOCK_GLASS_PLACE);
        table.put("ui.button.click", Sound.UI_BUTTON_CLICK);
        table.put("ui.toast.in", Sound.UI_TOAST_IN);
        table.put("ui.toast.out", Sound.UI_TOAST_OUT);
        table.put("ui.toast.challenge_complete", Sound.UI_TOAST_CHALLENGE_COMPLETE);
        table.put("ambient.cave", Sound.AMBIENT_CAVE);
        table.put("ambient.underwater.enter", Sound.AMBIENT_UNDERWATER_ENTER);
        table.put("ambient.underwater.exit", Sound.AMBIENT_UNDERWATER_EXIT);
        table.put("music.creative", Sound.MUSIC_CREATIVE);
        table.put("music.end", Sound.MUSIC_END);
        table.put("music.game", Sound.MUSIC_GAME);
        table.put("music.menu", Sound.MUSIC_MENU);
        table.put("music.dragon", Sound.MUSIC_DRAGON);
        table.put("music.disc.11", Sound.MUSIC_DISC_11);
        table.put("music.disc.13", Sound.MUSIC_DISC_13);
        table.put("music.disc.blocks", Sound.MUSIC_DISC_BLOCKS);
        table.put("music.disc.cat", Sound.MUSIC_DISC_CAT);
        table.put("music.disc.chirp", Sound.MUSIC_DISC_CHIRP);
        table.put("music.disc.far", Sound.MUSIC_DISC_FAR);
        table.put("music.disc.mall", Sound.MUSIC_DISC_MALL);
        table.put("music.disc.mellohi", Sound.MUSIC_DISC_MELLOHI);
        table.put("music.disc.stal", Sound.MUSIC_DISC_STAL);
        table.put("music.disc.strad", Sound.MUSIC_DISC_STRAD);
        table.put("music.disc.wait", Sound.MUSIC_DISC_WAIT);
        table.put("music.disc.ward", Sound.MUSIC_DISC_WARD);
        table.put("weather.rain", Sound.WEATHER_RAIN);
        table.put("weather.rain.above", Sound.WEATHER_RAIN_ABOVE);
        return table;
    }

    private void loadSounds() {
        try {
            String sellSuccess = this.plugin.getConfig().getString("sounds.sell-success", "entity.experience_orb.pickup");
            String noSellable = this.plugin.getConfig().getString("sounds.no-sellable-items", "entity.villager.no");
            String reloaded = this.plugin.getConfig().getString("sounds.plugin-reloaded", "entity.player.levelup");
            String click = this.plugin.getConfig().getString("sounds.click-sound", "UI_BUTTON_CLICK");
            this.sellSuccessSound = this.getSoundCompat(sellSuccess, Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
            this.noSellableItemsSound = this.getSoundCompat(noSellable, Sound.ENTITY_VILLAGER_NO);
            this.pluginReloadedSound = this.getSoundCompat(reloaded, Sound.ENTITY_PLAYER_LEVELUP);
            this.clickSound = this.getSoundCompat(click, Sound.UI_BUTTON_CLICK);
        }
        catch (Exception var4) {
            this.sellSuccessSound = Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
            this.noSellableItemsSound = Sound.ENTITY_VILLAGER_NO;
            this.pluginReloadedSound = Sound.ENTITY_PLAYER_LEVELUP;
            this.clickSound = Sound.UI_BUTTON_CLICK;
        }
    }

    private Sound getSoundCompat(String soundName, Sound fallback) {
        try {
            Sound legacySound;
            Sound modernSound = this.getModernSound(soundName);
            if (modernSound != null) {
                return modernSound;
            }
            Sound convertedSound = this.getSoundFromConversionTable(soundName);
            if (convertedSound != null) {
                return convertedSound;
            }
            String convertedName = this.convertSoundNameToLegacy(soundName);
            if (convertedName != null && (legacySound = this.getSoundFromConversionTable(convertedName)) != null) {
                return legacySound;
            }
            return fallback;
        }
        catch (Exception var7) {
            return fallback;
        }
    }

    private Sound getSoundFromConversionTable(String soundName) {
        return this.soundConversionTable.get(soundName);
    }

    private String convertSoundNameToLegacy(String modernName) {
        if (modernName.startsWith("minecraft:")) {
            modernName = modernName.substring(10);
        }
        return modernName.replace(".", "_").toUpperCase();
    }

    private Sound getModernSound(String soundName) {
        try {
            String namespace;
            String key;
            NamespacedKey namespacedKey;
            String[] parts;
            if (soundName.contains(".") && (parts = soundName.split("\\.")).length >= 2 && (namespacedKey = NamespacedKey.fromString((String)(key = soundName.substring((namespace = parts[0]).length() + 1)), (Plugin)this.plugin)) != null) {
                return this.getSoundByReflection(namespacedKey);
            }
        }
        catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        return null;
    }

    private Sound getSoundByReflection(NamespacedKey key) {
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = registryClass.getMethod("getRegistry", Class.class);
            Object soundRegistry = getRegistryMethod.invoke(null, Sound.class);
            Method getMethod = soundRegistry.getClass().getMethod("get", NamespacedKey.class);
            Object sound = getMethod.invoke(soundRegistry, key);
            if (sound instanceof Sound) {
                return (Sound)sound;
            }
        }
        catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        return null;
    }

    public void reloadConfig() {
        this.priceManager.reloadPrices();
        this.langManager.reloadLangConfig();
        MainGUI.reloadConfig();
        WorthGUI.reloadConfig();
        SellHistoryGUI.reloadConfig();
        ProgressGUI.reloadConfig();
        ProgressItemListGUI.reloadConfig();
        this.loadSounds();
        this.shulkerSupportEnabled = this.plugin.isShulkerSupportEnabled();
    }

    public void openSellGUI(Player player) {
        if (this.plugin.isPluginEnabled()) {
            try {
                MainGUI gui = new MainGUI(player, this.plugin);
                this.openGUIs.put(player.getUniqueId(), gui);
                if (this.isFolia) {
                    player.getScheduler().run((Plugin)this.plugin, scheduledTask -> player.openInventory(gui.getInventory()), null);
                } else {
                    player.openInventory(gui.getInventory());
                }
            }
            catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        }
    }

    public void openWorthGUI(Player player) {
        if (this.plugin.isPluginEnabled()) {
            try {
                WorthGUI gui = new WorthGUI(this.priceManager, this.currencyFormatter, player, this);
                this.openWorthGUIs.put(player.getUniqueId(), gui);
                if (this.isFolia) {
                    player.getScheduler().run((Plugin)this.plugin, scheduledTask -> player.openInventory(gui.getInventory()), null);
                } else {
                    player.openInventory(gui.getInventory());
                }
            }
            catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        }
    }

    public void openSellHistoryGUI(Player player) {
        if (this.plugin.isPluginEnabled()) {
            try {
                SellHistoryGUI gui = new SellHistoryGUI(this.playerDataManager, this.currencyFormatter, player, this);
                this.openHistoryGUIs.put(player.getUniqueId(), gui);
                if (this.isFolia) {
                    player.getScheduler().run((Plugin)this.plugin, scheduledTask -> player.openInventory(gui.getInventory()), null);
                } else {
                    player.openInventory(gui.getInventory());
                }
            }
            catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        }
    }

    public void openSellHistoryForPlayer(Player viewer, Player target) {
        if (this.plugin.isPluginEnabled()) {
            try {
                SellHistoryGUI gui = new SellHistoryGUI(this.playerDataManager, this.currencyFormatter, target, viewer, this);
                this.openHistoryGUIs.put(viewer.getUniqueId(), gui);
                if (this.isFolia) {
                    viewer.getScheduler().run((Plugin)this.plugin, scheduledTask -> viewer.openInventory(gui.getInventory()), null);
                } else {
                    viewer.openInventory(gui.getInventory());
                }
            }
            catch (Exception exception) { CoreLog.warn("SellManager", exception); }
        }
    }

    public void openOfflineSellHistoryGUI(Player viewer, String targetName, FileConfiguration offlineConfig, Map<String, Object> offlineStats) {
        if (this.plugin.isPluginEnabled()) {
            try {
                SellHistoryGUI gui = new SellHistoryGUI(this.playerDataManager, this.currencyFormatter, targetName, offlineConfig, offlineStats, viewer, this);
                this.openHistoryGUIs.put(viewer.getUniqueId(), gui);
                if (this.isFolia) {
                    viewer.getScheduler().run((Plugin)this.plugin, scheduledTask -> viewer.openInventory(gui.getInventory()), null);
                } else {
                    viewer.openInventory(gui.getInventory());
                }
            }
            catch (Exception e) {
                CoreLog.error("SellManager", e);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player) {
            Object gui;
            Player player = (Player)event.getWhoClicked();
            if (this.openProgressItemListGUIs.containsKey(player.getUniqueId())) {
                gui = this.openProgressItemListGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((ProgressItemListGUI)gui).getInventory())) {
                    Double price;
                    Material material;
                    event.setCancelled(true);
                    if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                        return;
                    }
                    int slot = event.getRawSlot();
                    if (((ProgressItemListGUI)gui).isPreviousPageSlot(slot)) {
                        ((ProgressItemListGUI)gui).previousPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((ProgressItemListGUI)gui).isNextPageSlot(slot)) {
                        ((ProgressItemListGUI)gui).nextPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((ProgressItemListGUI)gui).isCloseButtonSlot(slot)) {
                        ((ProgressItemListGUI)gui).close();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (!((ProgressItemListGUI)gui).isNavigationSlot(slot) && (material = ((ProgressItemListGUI)gui).getMaterialInSlot(slot)) != null && (price = this.priceManager.getPrice(material)) != null && price > 0.0) {
                        String itemName = this.formatMaterialName(material);
                        String formattedPrice = this.currencyFormatter.format(price);
                        String actionBarMessage = this.langManager.getMessageWithoutPrefix("action-bars.item-worth").replace("%item%", itemName).replace("%price%", formattedPrice);
                        player.sendActionBar(ColorUtils.color(actionBarMessage));
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    }
                    return;
                }
            }
            if (this.openProgressGUIs.containsKey(player.getUniqueId())) {
                gui = this.openProgressGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((ProgressGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                        return;
                    }
                    int slot = event.getRawSlot();
                    if (((ProgressGUI)gui).isBackButtonSlot(slot)) {
                        this.openSellGUI(player);
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((ProgressGUI)gui).isCategoryIconSlot(slot)) {
                        ProgressItemListGUI itemListGUI = new ProgressItemListGUI(player, this.plugin, this, ((ProgressGUI)gui).getCategory(), ((ProgressGUI)gui).getCategoryKey(), ((ProgressGUI)gui).getCategoryMaterial());
                        this.openProgressItemListGUIs.put(player.getUniqueId(), itemListGUI);
                        player.openInventory(itemListGUI.getInventory());
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    }
                    return;
                }
            }
            if (this.openHistoryGUIs.containsKey(player.getUniqueId())) {
                gui = this.openHistoryGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((SellHistoryGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                        return;
                    }
                    int slot = event.getRawSlot();
                    if (((SellHistoryGUI)gui).isPreviousPageSlot(slot)) {
                        ((SellHistoryGUI)gui).previousPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((SellHistoryGUI)gui).isNextPageSlot(slot)) {
                        ((SellHistoryGUI)gui).nextPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((SellHistoryGUI)gui).isSortButtonSlot(slot)) {
                        ((SellHistoryGUI)gui).switchSort();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((SellHistoryGUI)gui).isRefreshButtonSlot(slot)) {
                        ((SellHistoryGUI)gui).refreshHistory();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((SellHistoryGUI)gui).isStatisticsSlot(slot)) {
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    }
                    return;
                }
            } else if (this.openWorthGUIs.containsKey(player.getUniqueId())) {
                gui = this.openWorthGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((WorthGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
                        return;
                    }
                    int slot = event.getRawSlot();
                    if (((WorthGUI)gui).isPreviousPageSlot(slot)) {
                        ((WorthGUI)gui).previousPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((WorthGUI)gui).isNextPageSlot(slot)) {
                        ((WorthGUI)gui).nextPage();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((WorthGUI)gui).isSortButtonSlot(slot)) {
                        ((WorthGUI)gui).switchSort();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((WorthGUI)gui).isRefreshButtonSlot(slot)) {
                        ((WorthGUI)gui).refreshGUI();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((WorthGUI)gui).isFilterButtonSlot(slot)) {
                        ((WorthGUI)gui).switchFilter();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (((WorthGUI)gui).isCloseButtonSlot(slot)) {
                        player.closeInventory();
                        player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                    } else if (!((WorthGUI)gui).isNavigationSlot(slot)) {
                        ItemStack clickedItem = event.getCurrentItem();
                        Double price = null;
                        String itemName = "";
                        if (this.shulkerSupportEnabled && this.isShulkerBox(clickedItem)) {
                            price = this.calculateShulkerBoxTotalValue(clickedItem);
                            if (price != null && price > 0.0) {
                                itemName = clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName() ? clickedItem.getItemMeta().getDisplayName() : "Shulker";
                            }
                        } else if (clickedItem.getType() == Material.ENCHANTED_BOOK) {
                            price = this.priceManager.getEnchantedBookPrice(clickedItem);
                            if (price != null && price > 0.0) {
                                itemName = clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName() ? clickedItem.getItemMeta().getDisplayName() : "Enchanted Book";
                            }
                        } else if (this.isPotion(clickedItem)) {
                            price = this.priceManager.getPotionPrice(clickedItem);
                            if (price != null && price > 0.0) {
                                itemName = clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName() ? clickedItem.getItemMeta().getDisplayName() : this.formatMaterialName(clickedItem.getType());
                            }
                        } else {
                            Material material = ((WorthGUI)gui).getMaterialInSlot(slot);
                            if (material != null) {
                                price = this.priceManager.getPrice(material);
                                itemName = this.formatMaterialName(material);
                            }
                        }
                        if (price != null && price > 0.0) {
                            String formattedPrice = this.currencyFormatter.format(price);
                            String actionBarMessage = this.langManager.getMessageWithoutPrefix("action-bars.item-worth").replace("%item%", itemName).replace("%price%", formattedPrice);
                            player.sendActionBar(ColorUtils.color(actionBarMessage));
                            player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                        }
                    }
                    return;
                }
            } else if (this.openGUIs.containsKey(player.getUniqueId())) {
                gui = this.openGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((MainGUI)gui).getInventory())) {
                    int slot = event.getRawSlot();
                    if (((MainGUI)gui).isInfoSlot(slot)) {
                        event.setCancelled(true);
                        String categoryKey = ((MainGUI)gui).getCategoryAtSlot(slot);
                        if (categoryKey != null) {
                            Material categoryMaterial = this.getMaterialForCategory(categoryKey);
                            ProgressGUI progressGUI = new ProgressGUI(player, this.plugin, this, categoryKey, categoryKey, categoryMaterial);
                            this.openProgressGUIs.put(player.getUniqueId(), progressGUI);
                            player.openInventory(progressGUI.getInventory());
                            player.playSound(player.getLocation(), this.clickSound, 1.0f, 1.0f);
                        }
                        return;
                    }
                    if (event.getClickedInventory() != null && event.getClickedInventory().equals((Object)((MainGUI)gui).getInventory()) && event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR && this.isGUIBackgroundItem(event.getCurrentItem())) {
                        event.setCancelled(true);
                        return;
                    }
                }
            }
        }
    }

    private Material getMaterialForCategory(String category) {
        switch (category.toLowerCase()) {
            case "crops": {
                return Material.WHEAT;
            }
            case "ores": {
                return Material.DIAMOND;
            }
            case "mobs": {
                return Material.BONE;
            }
            case "natural": {
                return Material.OAK_LEAVES;
            }
            case "tools": {
                return Material.NETHERITE_HELMET;
            }
            case "fish": {
                return Material.TROPICAL_FISH;
            }
            case "books": {
                return Material.ENCHANTED_BOOK;
            }
            case "potions": {
                return Material.POTION;
            }
            case "blocks": {
                return Material.BRICK;
            }
        }
        return Material.STONE;
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player) {
            Object gui;
            Player player = (Player)event.getWhoClicked();
            if (this.openProgressItemListGUIs.containsKey(player.getUniqueId())) {
                gui = this.openProgressItemListGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((ProgressItemListGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    return;
                }
            }
            if (this.openProgressGUIs.containsKey(player.getUniqueId())) {
                gui = this.openProgressGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((ProgressGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    return;
                }
            }
            if (this.openHistoryGUIs.containsKey(player.getUniqueId())) {
                gui = this.openHistoryGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((SellHistoryGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    return;
                }
            } else if (this.openWorthGUIs.containsKey(player.getUniqueId())) {
                gui = this.openWorthGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((WorthGUI)gui).getInventory())) {
                    event.setCancelled(true);
                    return;
                }
            } else if (this.openGUIs.containsKey(player.getUniqueId())) {
                gui = this.openGUIs.get(player.getUniqueId());
                if (event.getView().getTopInventory().equals((Object)((MainGUI)gui).getInventory())) {
                    Iterator iterator = event.getRawSlots().iterator();
                    while (iterator.hasNext()) {
                        ItemStack item;
                        int slot = (Integer)iterator.next();
                        if (slot >= ((MainGUI)gui).getInventory().getSize() || !this.isGUIBackgroundItem(item = ((MainGUI)gui).getInventory().getItem(slot))) continue;
                        event.setCancelled(true);
                        return;
                    }
                }
            }
        }
    }

    private boolean isGUIBackgroundItem(ItemStack item) {
        if (item == null) {
            return false;
        }
        String typeName = item.getType().name();
        return typeName.endsWith("STAINED_GLASS_PANE") || typeName.equals("GLASS_PANE") || typeName.equals("BARRIER");
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Object gui;
        Player player = (Player)event.getPlayer();
        if (this.openProgressItemListGUIs.containsKey(player.getUniqueId())) {
            gui = this.openProgressItemListGUIs.get(player.getUniqueId());
            if (event.getView().getTopInventory().equals((Object)((ProgressItemListGUI)gui).getInventory())) {
                this.openProgressItemListGUIs.remove(player.getUniqueId());
            }
        }
        if (this.openProgressGUIs.containsKey(player.getUniqueId())) {
            gui = this.openProgressGUIs.get(player.getUniqueId());
            if (event.getView().getTopInventory().equals((Object)((ProgressGUI)gui).getInventory())) {
                this.openProgressGUIs.remove(player.getUniqueId());
            }
        }
        if (this.openHistoryGUIs.containsKey(player.getUniqueId())) {
            gui = this.openHistoryGUIs.get(player.getUniqueId());
            if (event.getView().getTopInventory().equals((Object)((SellHistoryGUI)gui).getInventory())) {
                this.openHistoryGUIs.remove(player.getUniqueId());
            }
        } else if (this.openWorthGUIs.containsKey(player.getUniqueId())) {
            gui = this.openWorthGUIs.get(player.getUniqueId());
            if (event.getView().getTopInventory().equals((Object)((WorthGUI)gui).getInventory())) {
                this.openWorthGUIs.remove(player.getUniqueId());
            }
        } else if (this.openGUIs.containsKey(player.getUniqueId())) {
            gui = this.openGUIs.get(player.getUniqueId());
            if (event.getView().getTopInventory().equals((Object)((MainGUI)gui).getInventory())) {
                this.openGUIs.remove(player.getUniqueId());
                MainGUI mainGui = (MainGUI)gui;
                if (this.isFolia) {
                    player.getScheduler().run((Plugin)this.plugin, sellTask -> this.sellItems(player, mainGui), null);
                } else {
                    this.sellItems(player, mainGui);
                }
            }
        }
    }

    private void sellItems(Player player, MainGUI gui) {
        double totalMoney = 0.0;
        int totalItems = 0;
        HashMap<String, Integer> soldItemsMap = new HashMap<String, Integer>();
        HashMap<String, Map<String, Integer>> shulkerContentsMap = new HashMap<String, Map<String, Integer>>();
        HashMap<String, Double> categoryEarnings = new HashMap<String, Double>();
        ArrayList<ItemStack> unsellableItems = new ArrayList<ItemStack>();
        LevelManager levelManager = this.plugin.getLevelManager();
        for (int slot = 0; slot < gui.getInventory().getSize(); ++slot) {
            ItemStack item = gui.getInventory().getItem(slot);
            if (item != null && gui.isInfoSlot(slot) || item == null || item.getType() == Material.AIR || this.isGUIBackgroundItem(item)) continue;
            if (this.shulkerSupportEnabled && this.isShulkerBox(item)) {
                boolean hasUnsoldItems;
                Inventory shulkerInventory;
                double contentValue = 0.0;
                int contentItemCount = 0;
                double boxValue = 0.0;
                int boxItemCount = 0;
                HashMap<String, Double> boxCategoryEarnings = new HashMap<String, Double>();
                HashMap<String, Integer> boxContents = new HashMap<String, Integer>();
                ArrayList<ItemStack> unsoldShulkerItems = new ArrayList<ItemStack>();
                try {
                    Double shulkerBoxPrice;
                    ShulkerBox shulker;
                    BlockState state;
                    BlockStateMeta meta = (BlockStateMeta)item.getItemMeta();
                    if (meta != null && (state = meta.getBlockState()) instanceof ShulkerBox && (shulkerInventory = (shulker = (ShulkerBox)state).getInventory()) != null) {
                        for (ItemStack shulkerItem : shulkerInventory.getContents()) {
                            if (shulkerItem == null || shulkerItem.getType() == Material.AIR) continue;
                            Double basePrice = this.getItemPrice(shulkerItem);
                            if (basePrice != null && basePrice > 0.0) {
                                int amount = shulkerItem.getAmount();
                                double finalPrice = basePrice;
                                String category = null;
                                if (levelManager != null && (category = levelManager.getCategoryForItem(shulkerItem)) != null) {
                                    finalPrice = this.plugin.isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
                                    boxCategoryEarnings.merge(category, finalPrice * (double)amount, Double::sum);
                                }
                                double itemTotal = finalPrice * (double)amount;
                                contentValue += itemTotal;
                                contentItemCount += amount;
                                String itemKey = shulkerItem.getType().name();
                                soldItemsMap.merge(itemKey, amount, Integer::sum);
                                boxContents.merge(itemKey, amount, Integer::sum);
                                continue;
                            }
                            unsoldShulkerItems.add(shulkerItem.clone());
                        }
                    }
                    if ((shulkerBoxPrice = this.getItemPrice(item)) != null && shulkerBoxPrice > 0.0) {
                        boxValue = shulkerBoxPrice * (double)item.getAmount();
                        boxItemCount = item.getAmount();
                        String shulkerType = item.getType().name();
                        soldItemsMap.merge(shulkerType, item.getAmount(), Integer::sum);
                    }
                }
                catch (Exception meta) { CoreLog.warn("SellManager", meta); }
                boolean hasContentToSell = contentValue > 0.0;
                boolean hasBoxToSell = boxValue > 0.0;
                boolean bl = hasUnsoldItems = !unsoldShulkerItems.isEmpty();
                if (hasContentToSell || hasBoxToSell || hasUnsoldItems) {
                    if (hasContentToSell) {
                        totalMoney += contentValue;
                        totalItems += contentItemCount;
                        java.util.Iterator<Map.Entry<String, Double>> boxEarningsIterator = boxCategoryEarnings.entrySet().iterator();
                        while (boxEarningsIterator.hasNext()) {
                            Map.Entry<String, Double> entry = boxEarningsIterator.next();
                            categoryEarnings.merge((String)entry.getKey(), (Double)entry.getValue(), Double::sum);
                        }
                        if (!boxContents.isEmpty()) {
                            String boxKey = UUID.randomUUID().toString();
                            shulkerContentsMap.put(boxKey, new HashMap(boxContents));
                        }
                    }
                    if (hasBoxToSell) {
                        totalMoney += boxValue;
                        totalItems += boxItemCount;
                        for (ItemStack unsoldItem : unsoldShulkerItems) {
                            if (unsoldItem == null || unsoldItem.getType() == Material.AIR) continue;
                            unsellableItems.add(unsoldItem);
                        }
                        gui.getInventory().setItem(slot, null);
                        continue;
                    }
                    if (!hasContentToSell && !hasUnsoldItems) continue;
                    ItemStack resultBox = item.clone();
                    try {
                        BlockState boxState;
                        BlockStateMeta boxMeta = (BlockStateMeta)resultBox.getItemMeta();
                        if (boxMeta != null && (boxState = boxMeta.getBlockState()) instanceof ShulkerBox) {
                            ShulkerBox shulker = (ShulkerBox)boxState;
                            shulker.getInventory().clear();
                            for (ItemStack unsoldItem : unsoldShulkerItems) {
                                if (unsoldItem == null || unsoldItem.getType() == Material.AIR) continue;
                                shulker.getInventory().addItem(new ItemStack[]{unsoldItem});
                            }
                            boxMeta.setBlockState((BlockState)shulker);
                            resultBox.setItemMeta((ItemMeta)boxMeta);
                        }
                    }
                    catch (Exception e) {
                        resultBox = item.clone();
                    }
                    unsellableItems.add(resultBox);
                    gui.getInventory().setItem(slot, null);
                    continue;
                }
                unsellableItems.add(item);
                gui.getInventory().setItem(slot, null);
                continue;
            }
            Double basePrice = this.getItemPrice(item);
            if (basePrice != null && basePrice > 0.0) {
                int amount = item.getAmount();
                double finalPrice = basePrice;
                String category = null;
                if (levelManager != null && (category = levelManager.getCategoryForItem(item)) != null) {
                    finalPrice = this.plugin.isSellMultiEnabled() ? levelManager.calculatePriceWithMultiplier(player, category, basePrice) : basePrice.doubleValue();
                }
                double itemTotal = finalPrice * (double)amount;
                totalMoney += itemTotal;
                totalItems += amount;
                if (levelManager != null && category != null) {
                    categoryEarnings.merge(category, itemTotal, Double::sum);
                }
                String itemKey = item.getType().name();
                soldItemsMap.merge(itemKey, amount, Integer::sum);
                gui.getInventory().setItem(slot, null);
                continue;
            }
            unsellableItems.add(item);
            gui.getInventory().setItem(slot, null);
        }
        if (levelManager != null) {
            for (Map.Entry entry : categoryEarnings.entrySet()) {
                levelManager.addEarnings(player, (String)entry.getKey(), (Double)entry.getValue());
            }
        }
        for (ItemStack item : unsellableItems) {
            HashMap leftover;
            if (item == null || item.getType() == Material.AIR || (leftover = player.getInventory().addItem(new ItemStack[]{item})).isEmpty()) continue;
            for (ItemStack left : (Iterable<ItemStack>)(Iterable<?>)leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }
        if (totalMoney > 0.0) {
            if (this.isFolia) {
                double depositAmount = totalMoney;
                int depositItems = totalItems;
                HashMap soldCopy = new HashMap(soldItemsMap);
                HashMap shulkerCopy = new HashMap(shulkerContentsMap);
                player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {
                    this.economy.depositPlayer((OfflinePlayer)player, depositAmount);
                    this.sendSellSuccess(player, depositItems, depositAmount, soldCopy, shulkerCopy);
                }, null);
            } else {
                this.economy.depositPlayer((OfflinePlayer)player, totalMoney);
                this.sendSellSuccess(player, totalItems, totalMoney, soldItemsMap, shulkerContentsMap);
            }
        }
    }

    private void sendSellSuccess(Player player, int totalItems, double totalMoney, Map<String, Integer> soldItemsMap, Map<String, Map<String, Integer>> shulkerContentsMap) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", String.valueOf(totalItems));
        placeholders.put("price", this.currencyFormatter.format(totalMoney));
        placeholders.put("item", "Items");
        this.langManager.sendSellSuccess(player, totalItems, totalMoney);
        player.playSound(player.getLocation(), this.sellSuccessSound, 1.0f, 1.0f);
        String itemsSoldString = this.createItemsSoldString(soldItemsMap, shulkerContentsMap);
        HashMap<String, Integer> flattenedShulkerContents = new HashMap<String, Integer>();
        for (Map.Entry<String, Map<String, Integer>> entry : shulkerContentsMap.entrySet()) {
            for (Map.Entry<String, Integer> contentEntry : entry.getValue().entrySet()) {
                flattenedShulkerContents.put(contentEntry.getKey(), flattenedShulkerContents.getOrDefault(contentEntry.getKey(), 0) + contentEntry.getValue());
            }
        }
        if (!flattenedShulkerContents.isEmpty()) {
            this.playerDataManager.addSellLog(player.getUniqueId(), totalItems, totalMoney, itemsSoldString, flattenedShulkerContents);
        } else {
            this.playerDataManager.addSellLog(player.getUniqueId(), totalItems, totalMoney, itemsSoldString);
        }
    }

    private String createItemsSoldString(Map<String, Integer> soldItems, Map<String, Map<String, Integer>> shulkerContents) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> entry : soldItems.entrySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(entry.getKey()).append(":").append(entry.getValue());
        }
        for (Map.Entry<String, Map<String, Integer>> entry : shulkerContents.entrySet()) {
            for (Map.Entry contentEntry : (Iterable<Map.Entry>)(Iterable<?>)((Map)entry.getValue()).entrySet()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append((String)contentEntry.getKey()).append(":").append(contentEntry.getValue());
            }
        }
        return sb.toString();
    }

    private String createItemsSoldString(Map<String, Integer> soldItems) {
        return this.createItemsSoldString(soldItems, new HashMap<String, Map<String, Integer>>());
    }

    private double calculateShulkerBoxTotalValue(ItemStack shulkerBox) {
        if (!this.shulkerSupportEnabled || !this.isShulkerBox(shulkerBox)) {
            return 0.0;
        }
        double totalValue = 0.0;
        try {
            BlockStateMeta meta;
            Double shulkerBoxValue = this.getItemPrice(shulkerBox);
            if (shulkerBoxValue != null && shulkerBoxValue > 0.0) {
                totalValue += shulkerBoxValue * (double)shulkerBox.getAmount();
            }
            if ((meta = (BlockStateMeta)shulkerBox.getItemMeta()) == null) {
                return totalValue;
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox)) {
                return totalValue;
            }
            ShulkerBox shulker = (ShulkerBox)state;
            Inventory shulkerInventory = shulker.getInventory();
            for (ItemStack item : shulkerInventory.getContents()) {
                Double price;
                if (item == null || item.getType() == Material.AIR || (price = this.getItemPrice(item)) == null || !(price > 0.0)) continue;
                totalValue += price * (double)item.getAmount();
            }
        }
        catch (Exception e) {
            return totalValue;
        }
        return totalValue;
    }

    private Double getItemPrice(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        return this.priceManager.getPriceWithDurability(item);
    }

    private boolean isShulkerBox(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        Material type = item.getType();
        return type == Material.SHULKER_BOX || type == Material.WHITE_SHULKER_BOX || type == Material.ORANGE_SHULKER_BOX || type == Material.MAGENTA_SHULKER_BOX || type == Material.LIGHT_BLUE_SHULKER_BOX || type == Material.YELLOW_SHULKER_BOX || type == Material.LIME_SHULKER_BOX || type == Material.PINK_SHULKER_BOX || type == Material.GRAY_SHULKER_BOX || type == Material.LIGHT_GRAY_SHULKER_BOX || type == Material.CYAN_SHULKER_BOX || type == Material.PURPLE_SHULKER_BOX || type == Material.BLUE_SHULKER_BOX || type == Material.BROWN_SHULKER_BOX || type == Material.GREEN_SHULKER_BOX || type == Material.RED_SHULKER_BOX || type == Material.BLACK_SHULKER_BOX;
    }

    public void playReloadSound(Player player) {
        player.playSound(player.getLocation(), this.pluginReloadedSound, 1.0f, 1.0f);
    }

    public WorthManager getWorthManager() {
        return new WorthManager(this.priceManager, this.currencyFormatter, this, this.isFolia);
    }

    private String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace("_", " ");
        String[] words = name.split(" ");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    private boolean isPotion(ItemStack item) {
        return item != null && (item.getType() == Material.POTION || item.getType() == Material.SPLASH_POTION || item.getType() == Material.LINGERING_POTION) && item.hasItemMeta() && item.getItemMeta() instanceof PotionMeta;
    }

    public PriceManager getPriceManager() {
        return this.priceManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public PlayerDataManager getPlayerDataManager() {
        return this.playerDataManager;
    }

    public Map<UUID, MainGUI> getOpenGUIs() {
        return new HashMap<UUID, MainGUI>(this.openGUIs);
    }

    public Map<UUID, WorthGUI> getOpenWorthGUIs() {
        return new HashMap<UUID, WorthGUI>(this.openWorthGUIs);
    }

    public Map<UUID, SellHistoryGUI> getOpenHistoryGUIs() {
        return new HashMap<UUID, SellHistoryGUI>(this.openHistoryGUIs);
    }

    public Map<UUID, ProgressGUI> getOpenProgressGUIs() {
        return new HashMap<UUID, ProgressGUI>(this.openProgressGUIs);
    }

    public Map<UUID, ProgressItemListGUI> getOpenProgressItemListGUIs() {
        return new HashMap<UUID, ProgressItemListGUI>(this.openProgressItemListGUIs);
    }

    public void registerProgressGUI(Player player, ProgressGUI gui) {
        this.openProgressGUIs.put(player.getUniqueId(), gui);
    }

    public void unregisterProgressItemListGUI(Player player) {
        this.openProgressItemListGUIs.remove(player.getUniqueId());
    }

    public Sound getSellSuccessSound() {
        return this.sellSuccessSound;
    }

    public Sound getNoSellableItemsSound() {
        return this.noSellableItemsSound;
    }

    public Sound getPluginReloadedSound() {
        return this.pluginReloadedSound;
    }

    public Sound getClickSound() {
        return this.clickSound;
    }

    public Sell getPlugin() {
        return this.plugin;
    }

    public boolean isShulkerSupportEnabled() {
        return this.shulkerSupportEnabled;
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    private /* synthetic */ void lambda$onInventoryClose$5(Player player, MainGUI gui, ScheduledTask scheduledTask) {
        this.sellItems(player, gui);
    }
}

