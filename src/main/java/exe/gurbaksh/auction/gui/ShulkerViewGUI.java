package exe.gurbaksh.auction.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.AuctionGUI;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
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

public class ShulkerViewGUI
implements Listener {
    private static ShulkerViewGUI INSTANCE;
    private final Map<UUID, ItemStack> openShulkerViews = new HashMap<UUID, ItemStack>();
    private FileConfiguration shulkerConfig;
    private File shulkerFile;

    public ShulkerViewGUI() {
        INSTANCE = this;
        this.setupShulkerConfig();
    }

    private void setupShulkerConfig() {
        File dataFolder = AuctionHouse.getInstance().getDataFolder();
        File guiFolder = new File(dataFolder, "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.shulkerFile = new File(guiFolder, "shulker.view.gui.yml");
        if (!this.shulkerFile.exists()) {
            this.createDefaultConfig();
        }
        this.shulkerConfig = YamlConfiguration.loadConfiguration((File)this.shulkerFile);
    }

    private void createDefaultConfig() {
        this.shulkerConfig.set("gui-settings.rows", (Object)4);
        this.shulkerConfig.set("gui-settings.titel", (Object)"&8\ua731\u029c\u1d1c\u029f\u1d0b\u1d07\u0280 \u1d20\u026a\u1d07\u1d21");
        this.shulkerConfig.set("back-button.slot", (Object)27);
        this.shulkerConfig.set("back-button.material", (Object)"RED_STAINED_GLASS_PANE");
        this.shulkerConfig.set("back-button.displayname", (Object)"&#fc0404\u0299\u1d00\u1d04\u1d0b");
        this.shulkerConfig.set("back-button.lore", Arrays.asList("&fClick to close"));
        try {
            this.shulkerConfig.save(this.shulkerFile);
        }
        catch (Exception e) {
            CoreLog.error("ShulkerViewGUI", e);
        }
    }

    public void reloadConfig() {
        this.shulkerConfig = YamlConfiguration.loadConfiguration((File)this.shulkerFile);
    }

    private static ShulkerViewGUI getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ShulkerViewGUI();
        }
        return INSTANCE;
    }

    public static void openShulkerView(Player player, ItemStack shulkerItem) {
        ShulkerViewGUI guiInstance = ShulkerViewGUI.getInstance();
        guiInstance.openGUI(player, shulkerItem);
    }

    private void openGUI(Player player, ItemStack shulkerItem) {
        int backSlot;
        if (shulkerItem == null || !this.isShulkerBox(shulkerItem.getType())) {
            return;
        }
        if (this.shulkerConfig == null) {
            this.setupShulkerConfig();
        }
        int rows = this.shulkerConfig.getInt("gui-settings.rows", 4);
        int size = rows * 9;
        String title = ColorUtils.color(this.shulkerConfig.getString("gui-settings.titel", "&8\ua731\u029c\u1d1c\u029f\u1d0b\u1d07\u0280 \u1d20\u026a\u1d07\u1d21"));
        Inventory gui = Bukkit.createInventory(null, (int)size, (String)title);
        this.openShulkerViews.put(player.getUniqueId(), shulkerItem.clone());
        ItemStack[] shulkerContents = this.getShulkerContents(shulkerItem);
        if (shulkerContents != null) {
            for (int i = 0; i < Math.min(shulkerContents.length, 27); ++i) {
                if (shulkerContents[i] == null || shulkerContents[i].getType() == Material.AIR) continue;
                gui.setItem(i, shulkerContents[i]);
            }
        }
        if ((backSlot = this.shulkerConfig.getInt("back-button.slot", 27)) >= 0 && backSlot < size) {
            gui.setItem(backSlot, this.createBackButton());
        }
        player.openInventory(gui);
    }

    private boolean isShulkerBox(Material material) {
        return material.name().contains("SHULKER_BOX");
    }

    private ItemStack[] getShulkerContents(ItemStack shulkerItem) {
        if (shulkerItem == null || !(shulkerItem.getItemMeta() instanceof BlockStateMeta)) {
            return null;
        }
        BlockStateMeta meta = (BlockStateMeta)shulkerItem.getItemMeta();
        if (meta.getBlockState() instanceof ShulkerBox) {
            ShulkerBox shulker = (ShulkerBox)meta.getBlockState();
            return shulker.getInventory().getContents();
        }
        return null;
    }

    private ItemStack createBackButton() {
        String materialName = this.shulkerConfig.getString("back-button.material", "RED_STAINED_GLASS_PANE");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.RED_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String displayName = this.shulkerConfig.getString("back-button.displayname", "&#fc0404\u0299\u1d00\u1d04\u1d0b");
        meta.setDisplayName(ColorUtils.color(displayName));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.shulkerConfig.getStringList("back-button.lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isShulkerViewGUI(String title) {
        if (title == null) {
            return false;
        }
        String stripped = ColorUtils.stripColors((String)title);
        String guiTitle = ColorUtils.stripColors((String)ColorUtils.color(this.shulkerConfig.getString("gui-settings.titel", "&8\ua731\u029c\u1d1c\u029f\u1d0b\u1d07\u0280 \u1d20\u026a\u1d07\u1d21")));
        return stripped.equals(guiTitle);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        int backSlot;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        if (!this.isShulkerViewGUI(event.getView().getTitle())) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() == null) {
            return;
        }
        if (!event.getClickedInventory().equals((Object)event.getView().getTopInventory())) {
            return;
        }
        int clickedSlot = event.getSlot();
        if (clickedSlot == (backSlot = this.shulkerConfig.getInt("back-button.slot", 27))) {
            AuctionHouse.getInstance().playConfiguredSound(player, "sounds.click-sound");
            player.closeInventory();
            AuctionHouse.getInstance().runLater(() -> AuctionGUI.openAuctionHouse(player, 1), 2L);
            return;
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (this.isShulkerViewGUI(event.getView().getTitle())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player)event.getPlayer();
        if (this.isShulkerViewGUI(event.getView().getTitle())) {
            this.openShulkerViews.remove(player.getUniqueId());
        }
    }
}

