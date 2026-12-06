package exe.gurbaksh.shards.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shards.manager.PlaceholderManager;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class Main
implements Listener {
    private final FeatureModule plugin;
    private FileConfiguration viewConfig;
    private File viewFile;
    private File guiFolder;
    private final Map<Player, Inventory> openGUIs = new ConcurrentHashMap<Player, Inventory>();

    public Main(FeatureModule plugin) {
        this.plugin = plugin;
        this.guiFolder = new File(plugin.getDataFolder(), "GUI");
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        this.loadViewConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void loadViewConfig() {
        if (!this.guiFolder.exists()) {
            this.guiFolder.mkdirs();
        }
        this.viewFile = new File(this.guiFolder, "gui.view.yml");
        if (!this.viewFile.exists()) {
            this.copyFromResources();
        }
        this.viewConfig = YamlConfiguration.loadConfiguration((File)this.viewFile);
        if (this.viewConfig.getKeys(false).isEmpty()) {
            this.createDefaultConfig();
            this.viewConfig = YamlConfiguration.loadConfiguration((File)this.viewFile);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void copyFromResources() {
        String[] possiblePaths = new String[]{"GUI/gui.view.yml", "gui.view.yml"};
        InputStream in = null;
        String foundPath = null;
        for (String path : possiblePaths) {
            in = this.plugin.getResource(path);
            if (in == null) continue;
            foundPath = path;
            break;
        }
        if (in != null && foundPath != null) {
            try {
                Files.copy(in, this.viewFile.toPath(), new CopyOption[0]);
            }
            catch (IOException e) {
                this.createDefaultConfig();
            }
            finally {
                try {
                    in.close();
                }
                catch (IOException iOException) { CoreLog.warn("Main", iOException); }
            }
        } else {
            this.createDefaultConfig();
        }
    }

    private void createDefaultConfig() {
        if (this.guiFolder == null) {
            this.guiFolder = new File(this.plugin.getDataFolder(), "GUI");
        }
        if (!this.guiFolder.exists()) {
            this.guiFolder.mkdirs();
        }
        if (this.viewFile == null) {
            this.viewFile = new File(this.guiFolder, "gui.view.yml");
        }
        try {
            if (!this.viewFile.exists()) {
                this.viewFile.createNewFile();
            }
        }
        catch (IOException iOException) { CoreLog.warn("Main", iOException); }
        if (this.viewConfig == null) {
            this.viewConfig = new YamlConfiguration();
        }
        this.viewConfig.set("gui.title", (Object)"&8\ua731\u029c\u1d00\u0280\u1d05");
        this.viewConfig.set("gui.rows", (Object)4);
        this.viewConfig.set("background.fill", (Object)false);
        this.viewConfig.set("background.material", (Object)"GRAY_STAINED_GLASS_PANE");
        this.viewConfig.set("background.name", (Object)"");
        this.viewConfig.set("background.lore", Collections.emptyList());
        this.viewConfig.set("background.slots", (Object)"0-8");
        this.viewConfig.set("items.gems-balance.material", (Object)"AMETHYST_SHARD");
        this.viewConfig.set("items.gems-balance.name", (Object)"&#A303F9\ua731\u029c\u1d00\u0280\u1d05");
        this.viewConfig.set("items.gems-balance.lore", Arrays.asList("&fClick to pay"));
        this.viewConfig.set("items.gems-balance.slot", (Object)13);
        this.viewConfig.set("items.close.material", (Object)"RED_STAINED_GLASS_PANE");
        this.viewConfig.set("items.close.name", (Object)"&#FF0000\u1d04\u029f\u1d0f\ua731\u1d07");
        this.viewConfig.set("items.close.lore", Arrays.asList("&fClick to return"));
        this.viewConfig.set("items.close.slot", (Object)27);
        this.viewConfig.set("items.back-page.material", (Object)"ARROW");
        this.viewConfig.set("items.back-page.name", (Object)"&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
        this.viewConfig.set("items.back-page.lore", Arrays.asList("&fClick to go to the previous page"));
        this.viewConfig.set("items.back-page.slot", (Object)30);
        this.viewConfig.set("items.refresh.material", (Object)"ANVIL");
        this.viewConfig.set("items.refresh.name", (Object)"&#A303F9\ua731\u029c\u1d00\u0280\u1d05");
        this.viewConfig.set("items.refresh.lore", Arrays.asList("&fClick to refresh"));
        this.viewConfig.set("items.refresh.slot", (Object)31);
        this.viewConfig.set("items.next-page.material", (Object)"ARROW");
        this.viewConfig.set("items.next-page.name", (Object)"&#00fc88\u0274\u1d07x\u1d1b");
        this.viewConfig.set("items.next-page.lore", Arrays.asList("&fClick to go to the next page"));
        this.viewConfig.set("items.next-page.slot", (Object)32);
        try {
            this.viewConfig.save(this.viewFile);
        }
        catch (IOException iOException) { CoreLog.warn("Main", iOException); }
    }

    public void reloadViewConfig() {
        this.closeAllOpenGUIs();
        if (!this.viewFile.exists()) {
            this.copyFromResources();
        }
        this.viewConfig = YamlConfiguration.loadConfiguration((File)this.viewFile);
    }

    private void closeAllOpenGUIs() {
        for (Player player : new ArrayList<Player>(this.openGUIs.keySet())) {
            if (!player.isOnline() || player.getOpenInventory() == null) continue;
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)finalPlayer).closeInventory());
                continue;
            }
            player.closeInventory();
        }
        this.openGUIs.clear();
    }

    public boolean isGUIEnabled() {
        return this.viewConfig.getBoolean("gui.enabled", true);
    }

    public String getGUITitle() {
        return ColorUtils.color(this.viewConfig.getString("gui.title", "&8\ua731\u029c\u1d00\u0280\u1d05"));
    }

    public int getGUISize() {
        int rows = this.viewConfig.getInt("gui.rows", 4);
        return rows * 9;
    }

    public int getGUIRows() {
        return this.viewConfig.getInt("gui.rows", 4);
    }

    public boolean isBackgroundFillEnabled() {
        return this.viewConfig.getBoolean("background.fill", true);
    }

    public ItemStack getBackgroundItem() {
        Material material = Material.valueOf((String)this.viewConfig.getString("background.material", "GRAY_STAINED_GLASS_PANE"));
        String name = ColorUtils.color(this.viewConfig.getString("background.name", " "));
        List lore = this.viewConfig.getStringList("background.lore");
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public List<Integer> getBackgroundSlots() {
        if (!this.isBackgroundFillEnabled()) {
            return new ArrayList<Integer>();
        }
        if (this.viewConfig.isString("background.slots")) {
            return this.parseSlotRanges(this.viewConfig.getString("background.slots", ""));
        }
        return this.viewConfig.getIntegerList("background.slots");
    }

    private List<Integer> parseSlotRanges(String slotRanges) {
        ArrayList<Integer> slots = new ArrayList<Integer>();
        if (slotRanges == null || slotRanges.isEmpty()) {
            return slots;
        }
        try {
            String[] ranges;
            for (String range : ranges = slotRanges.split(",")) {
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
                slots.add(Integer.parseInt(range.trim()));
            }
        }
        catch (NumberFormatException numberFormatException) { CoreLog.debug("Main", numberFormatException); }
        return slots;
    }

    public ItemStack getItem(String itemKey, Player player, int gems) {
        String path = "items." + itemKey;
        if (!this.viewConfig.contains(path)) {
            return null;
        }
        Material material = Material.valueOf((String)this.viewConfig.getString(path + ".material", "STONE"));
        String name = this.viewConfig.getString(path + ".name", " ");
        List<String> lore = this.viewConfig.getStringList(path + ".lore");
        name = PlaceholderManager.replacePlaceholders(name, player, gems);
        ArrayList<String> formattedLore = new ArrayList<String>();
        for (String line : lore) {
            formattedLore.add(ColorUtils.color(PlaceholderManager.replacePlaceholders(line, player, gems)));
        }
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(name));
            meta.setLore(formattedLore);
            item.setItemMeta(meta);
        }
        return item;
    }

    public int getItemSlot(String itemKey) {
        return this.viewConfig.getInt("items." + itemKey + ".slot", -1);
    }

    public boolean hasItem(String itemKey) {
        return this.viewConfig.contains("items." + itemKey);
    }

    public void openGUI(Player player) {
        if (this.plugin instanceof ShardsPlugin) {
            Player finalPlayer = player;
            ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> {
                try {
                    UUID playerUUID = finalPlayer.getUniqueId();
                    int gems = 0;
                    if (this.plugin instanceof ShardsPlugin) {
                        gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(playerUUID);
                    }
                    Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)this.getGUITitle());
                    if (this.isBackgroundFillEnabled()) {
                        ItemStack background = this.getBackgroundItem();
                        for (int slot : this.getBackgroundSlots()) {
                            if (slot < 0 || slot >= gui.getSize()) continue;
                            gui.setItem(slot, background);
                        }
                    }
                    this.setConfiguredItem(gui, "gems-balance", finalPlayer, gems);
                    this.setConfiguredItem(gui, "info", finalPlayer, gems);
                    this.setConfiguredItem(gui, "close", finalPlayer, gems);
                    this.setConfiguredItem(gui, "refresh", finalPlayer, gems);
                    this.setConfiguredItem(gui, "back-page", finalPlayer, gems);
                    this.setConfiguredItem(gui, "next-page", finalPlayer, gems);
                    finalPlayer.openInventory(gui);
                    this.openGUIs.put(finalPlayer, gui);
                }
                catch (Exception exception) { CoreLog.warn("Main", exception); }
            });
        } else {
            try {
                UUID playerUUID = player.getUniqueId();
                int gems = 0;
                if (this.plugin instanceof ShardsPlugin) {
                    gems = ((ShardsPlugin)this.plugin).getDatabaseManager().getShards(playerUUID);
                }
                Inventory gui = Bukkit.createInventory(null, (int)this.getGUISize(), (String)this.getGUITitle());
                if (this.isBackgroundFillEnabled()) {
                    ItemStack background = this.getBackgroundItem();
                    for (int slot : this.getBackgroundSlots()) {
                        if (slot < 0 || slot >= gui.getSize()) continue;
                        gui.setItem(slot, background);
                    }
                }
                this.setConfiguredItem(gui, "gems-balance", player, gems);
                this.setConfiguredItem(gui, "info", player, gems);
                this.setConfiguredItem(gui, "close", player, gems);
                this.setConfiguredItem(gui, "refresh", player, gems);
                this.setConfiguredItem(gui, "back-page", player, gems);
                this.setConfiguredItem(gui, "next-page", player, gems);
                player.openInventory(gui);
                this.openGUIs.put(player, gui);
            }
            catch (Exception exception) { CoreLog.warn("Main", exception); }
        }
    }

    private void setConfiguredItem(Inventory gui, String itemKey, Player player, int gems) {
        if (this.hasItem(itemKey)) {
            int slot = this.getItemSlot(itemKey);
            ItemStack item = this.getItem(itemKey, player, gems);
            if (slot >= 0 && slot < gui.getSize() && item != null) {
                gui.setItem(slot, item);
            }
        }
    }

    public void updateGUI(Player player) {
        if (player.getOpenInventory() != null && player.getOpenInventory().getTitle().equals(this.getGUITitle())) {
            this.openGUI(player);
        }
    }

    public void closeGUI(Player player) {
        this.openGUIs.remove(player);
    }

    public boolean isGemGUI(Inventory inventory) {
        return this.openGUIs.containsValue(inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) throws SQLException {
        if (event.getClickedInventory() == null) {
            return;
        }
        if (this.isGemGUI(event.getInventory())) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player) {
                Player player = (Player)event.getWhoClicked();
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
        if (this.isGemGUI(event.getInventory())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player) {
            this.closeGUI((Player)event.getPlayer());
        }
    }

    private void handleButtonClick(Player player, int slot, ItemStack item) throws SQLException {
        if (slot == this.getItemSlot("close")) {
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> ((Player)finalPlayer).closeInventory());
            } else {
                player.closeInventory();
            }
            return;
        }
        if (slot == this.getItemSlot("gems-balance")) {
            if (this.plugin instanceof ShardsPlugin) {
                ShardsPlugin gemsPlugin = (ShardsPlugin)this.plugin;
                gemsPlugin.getPayGUI().openPayGUI(player);
            }
            return;
        }
        if (slot == this.getItemSlot("refresh")) {
            this.updateGUI(player);
            this.sendMessage(player, "gui-updated");
        }
    }

    private void sendMessage(Player player, String messageKey) throws SQLException {
        if (this.plugin instanceof ShardsPlugin) {
            ShardsPlugin gemsPlugin = (ShardsPlugin)this.plugin;
            int gems = gemsPlugin.getDatabaseManager().getShards(player.getUniqueId());
            String message = gemsPlugin.getLangManager().getMessage(messageKey, player, gems);
            player.sendMessage(message);
        }
    }

    public void updateGemGUI(Player player, int newGems) {
        if (this.openGUIs.containsKey(player)) {
            if (this.plugin instanceof ShardsPlugin) {
                Player finalPlayer = player;
                ((ShardsPlugin)this.plugin).runForEntity((Entity)player, () -> {
                    finalPlayer.closeInventory();
                    this.openGUI(finalPlayer);
                });
            } else {
                player.closeInventory();
                this.openGUI(player);
            }
        }
    }
}

