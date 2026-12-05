package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public class ToolsGUI
implements Listener {
    private final Tools plugin;
    private String guiTitle;
    private int rows;
    private final Map<Integer, String> slotToToolMap = new HashMap<Integer, String>();
    private final Map<UUID, Long> clickCooldown = new HashMap<UUID, Long>();
    private static final long COOLDOWN_TIME = 250L;
    private static final GUIHolder GUI_HOLDER = new GUIHolder();

    public ToolsGUI(Tools plugin) {
        this.plugin = plugin;
        this.rows = plugin.getGuiConfig().getInt("rows", 3);
        this.guiTitle = ColorUtils.color(plugin.getGuiConfig().getString("title", "&8\u1d1b\u1d0f\u1d0f\u029f\ua731"));
    }

    public void reloadGUI() {
        this.rows = this.plugin.getGuiConfig().getInt("rows", 3);
        this.guiTitle = ColorUtils.color(this.plugin.getGuiConfig().getString("title", "&8\u1d1b\u1d0f\u1d0f\u029f\ua731"));
    }

    public void openGUI(Player player) {
        int inventorySize = this.rows * 9;
        Inventory gui = Bukkit.createInventory((InventoryHolder)GUI_HOLDER, (int)inventorySize, (String)this.guiTitle);
        this.slotToToolMap.clear();
        if (this.plugin.getGuiConfig().getBoolean("fill.enabled", false)) {
            this.fillBackground(gui);
        }
        this.addToolsToGUI(gui);
        this.addCloseButton(gui);
        this.plugin.runGlobal(() -> player.openInventory(gui));
    }

    private void fillBackground(Inventory gui) {
        Material fillMaterial = Material.valueOf((String)this.plugin.getGuiConfig().getString("fill.material", "BLACK_STAINED_GLASS_PANE"));
        String fillDisplayName = ColorUtils.color(this.plugin.getGuiConfig().getString("fill.display-name", " "));
        ItemStack background = this.createItem(fillMaterial, fillDisplayName, new ArrayList<String>());
        String slotsConfig = this.plugin.getGuiConfig().getString("fill.slots", "0-8,18-26");
        List<Integer> slotsToFill = this.parseSlots(slotsConfig, gui.getSize());
        for (int slot : slotsToFill) {
            if (slot >= gui.getSize()) continue;
            gui.setItem(slot, background);
        }
    }

    private void addToolsToGUI(Inventory gui) {
        int jumpSlot;
        int lavaBucketSlot;
        int waterBucketSlot;
        int rocketSlot;
        int enderPearlSlot;
        int hoeSlot;
        int shovelSlot;
        int treeChopperSlot;
        int drillSlot = this.plugin.getGuiConfig().getInt("Tools.Drill-slot", 11);
        if (drillSlot < gui.getSize()) {
            gui.setItem(drillSlot, this.plugin.getDrill().getItem());
            this.slotToToolMap.put(drillSlot, "drill");
        }
        if ((treeChopperSlot = this.plugin.getGuiConfig().getInt("Tools.treechopper-slot", 13)) < gui.getSize()) {
            gui.setItem(treeChopperSlot, this.plugin.getTreeChopper().getItem());
            this.slotToToolMap.put(treeChopperSlot, "treechopper");
        }
        if ((shovelSlot = this.plugin.getGuiConfig().getInt("Tools.shovel-slot", 15)) < gui.getSize()) {
            gui.setItem(shovelSlot, this.plugin.getShovel().getItem());
            this.slotToToolMap.put(shovelSlot, "shovel");
        }
        if ((hoeSlot = this.plugin.getGuiConfig().getInt("Tools.hoe-slot", 12)) < gui.getSize()) {
            gui.setItem(hoeSlot, this.plugin.getHoe().getItem());
            this.slotToToolMap.put(hoeSlot, "hoe");
        }
        if ((enderPearlSlot = this.plugin.getGuiConfig().getInt("Tools.enderpearl-slot", 14)) < gui.getSize()) {
            gui.setItem(enderPearlSlot, this.plugin.getEnderPearl().getItem());
            this.slotToToolMap.put(enderPearlSlot, "enderpearl");
        }
        if ((rocketSlot = this.plugin.getGuiConfig().getInt("Tools.rocket-slot", 16)) < gui.getSize()) {
            gui.setItem(rocketSlot, this.plugin.getRocket().getItem());
            this.slotToToolMap.put(rocketSlot, "rocket");
        }
        if ((waterBucketSlot = this.plugin.getGuiConfig().getInt("Tools.waterbucket-slot", 20)) < gui.getSize()) {
            gui.setItem(waterBucketSlot, this.plugin.getWaterBucket().getItem());
            this.slotToToolMap.put(waterBucketSlot, "waterbucket");
        }
        if ((lavaBucketSlot = this.plugin.getGuiConfig().getInt("Tools.lavabucket-slot", 22)) < gui.getSize()) {
            gui.setItem(lavaBucketSlot, this.plugin.getLavaBucket().getItem());
            this.slotToToolMap.put(lavaBucketSlot, "lavabucket");
        }
        if ((jumpSlot = this.plugin.getGuiConfig().getInt("Tools.jump-slot", 24)) < gui.getSize()) {
            gui.setItem(jumpSlot, this.plugin.getJump().getItem());
            this.slotToToolMap.put(jumpSlot, "jump");
        }
    }

    private void addCloseButton(Inventory gui) {
        int closeSlot = this.plugin.getGuiConfig().getInt("Close-button.slot", 18);
        if (closeSlot >= gui.getSize()) {
            return;
        }
        Material closeMaterial = Material.valueOf((String)this.plugin.getGuiConfig().getString("Close-button.material", "RED_STAINED_GLASS_PANE"));
        String closeDisplayName = ColorUtils.color(this.plugin.getGuiConfig().getString("Close-button.display-name", "&#FF0000\u1d04\u029f\u1d0f\ua731\u1d07"));
        ArrayList<String> closeLore = new ArrayList<String>();
        for (String loreLine : this.plugin.getGuiConfig().getStringList("Close-button.lore")) {
            closeLore.add(ColorUtils.color(loreLine));
        }
        ItemStack closeButton = this.createItem(closeMaterial, closeDisplayName, closeLore);
        gui.setItem(closeSlot, closeButton);
    }

    private ItemStack createItem(Material material, String displayName, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(displayName);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private List<Integer> parseSlots(String slotsConfig, int maxSlots) {
        String[] parts;
        ArrayList<Integer> slots = new ArrayList<Integer>();
        for (String part : parts = slotsConfig.split(",")) {
            if (part.contains("-")) {
                String[] range = part.split("-");
                try {
                    int start = Integer.parseInt(range[0].trim());
                    int end = Integer.parseInt(range[1].trim());
                    for (int i = start; i <= end; ++i) {
                        if (i >= maxSlots) continue;
                        slots.add(i);
                    }
                    continue;
                }
                catch (NumberFormatException numberFormatException) {
                    continue;
                }
            }
            try {
                int slot = Integer.parseInt(part.trim());
                if (slot >= maxSlots) continue;
                slots.add(slot);
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("ToolsGUI", numberFormatException); }
        }
        return slots;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        long lastClick;
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        Inventory inventory = event.getInventory();
        if (!(inventory.getHolder() instanceof GUIHolder)) {
            return;
        }
        event.setCancelled(true);
        int clickedSlot = event.getRawSlot();
        if (clickedSlot < 0 || clickedSlot >= inventory.getSize()) {
            return;
        }
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }
        UUID playerId = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (this.clickCooldown.containsKey(playerId) && currentTime - (lastClick = this.clickCooldown.get(playerId).longValue()) < 250L) {
            return;
        }
        this.clickCooldown.put(playerId, currentTime);
        int closeSlot = this.plugin.getGuiConfig().getInt("Close-button.slot", 18);
        if (clickedSlot == closeSlot) {
            this.playSound(player, "sounds.close-sound", "ui.button.click");
            this.plugin.runEntity((Entity)player, () -> player.closeInventory());
            return;
        }
        if (this.slotToToolMap.containsKey(clickedSlot)) {
            String toolType = this.slotToToolMap.get(clickedSlot);
            this.giveTool(player, toolType);
        }
    }

    private void giveTool(Player player, String toolType) {
        String displayName;
        ItemStack toolItem;
        switch (toolType.toLowerCase()) {
            case "drill": {
                toolItem = this.plugin.getDrill().getItemForPlayer(player);
                displayName = this.plugin.getDrill().getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07");
                break;
            }
            case "treechopper": {
                toolItem = this.plugin.getTreeChopper().getItemForPlayer(player);
                displayName = this.plugin.getTreeChopper().getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d00x\u1d07");
                break;
            }
            case "shovel": {
                toolItem = this.plugin.getShovel().getItemForPlayer(player);
                displayName = this.plugin.getShovel().getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \ua731\u029c\u1d0f\u1d20\u1d07\u029f");
                break;
            }
            case "hoe": {
                toolItem = this.plugin.getHoe().getItemForPlayer(player);
                displayName = this.plugin.getHoe().getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u029c\u1d0f\u1d07");
                break;
            }
            case "enderpearl": {
                toolItem = this.plugin.getEnderPearl().getItemForPlayer(player);
                displayName = this.plugin.getEnderPearl().getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f");
                break;
            }
            case "rocket": {
                toolItem = this.plugin.getRocket().getItemForPlayer(player);
                displayName = this.plugin.getRocket().getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u028f \u0280\u1d0f\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "waterbucket": {
                toolItem = this.plugin.getWaterBucket().getItemForPlayer(player);
                displayName = this.plugin.getWaterBucket().getConfig().getString("name", "&#3B9EFF\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d21\u1d00\u1d1b\u1d07\u0280 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "lavabucket": {
                toolItem = this.plugin.getLavaBucket().getItemForPlayer(player);
                displayName = this.plugin.getLavaBucket().getConfig().getString("name", "&#FF6600\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u029f\u1d00\u1d20\u1d00 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "jump": {
                toolItem = this.plugin.getJump().getItemForPlayer(player);
                displayName = this.plugin.getJump().getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18");
                break;
            }
            default: {
                return;
            }
        }
        if (toolItem != null) {
            if (player.getInventory().firstEmpty() == -1) {
                player.sendMessage(this.plugin.getLang("inventory-full"));
                this.playSound(player, "sounds.inventory-full-sound", "entity.villager.no");
                return;
            }
            this.plugin.runEntity((Entity)player, () -> {
                player.getInventory().addItem(new ItemStack[]{toolItem.clone()});
                String translatedName = ColorUtils.color(displayName);
                player.sendMessage(this.plugin.getLang("tool-received", "tool_name", translatedName));
                this.playSound(player, "sounds.tool-given-sound", "entity.experience_orb.pickup");
            });
        }
    }

    private void playSound(Player player, String configPath, String defaultSound) {
        try {
            String soundName = this.plugin.getGuiConfig().getString(configPath, defaultSound);
            if (soundName != null && !soundName.isEmpty()) {
                String formattedSound = this.convertSoundName(soundName);
                this.plugin.runEntity((Entity)player, () -> player.playSound(player.getLocation(), formattedSound, 1.0f, 1.0f));
            } else {
                String formattedDefault = this.convertSoundName(defaultSound);
                this.plugin.runEntity((Entity)player, () -> player.playSound(player.getLocation(), formattedDefault, 1.0f, 1.0f));
            }
        }
        catch (Exception e) {
            try {
                String formattedDefault = this.convertSoundName(defaultSound);
                this.plugin.runEntity((Entity)player, () -> player.playSound(player.getLocation(), formattedDefault, 1.0f, 1.0f));
            }
            catch (Exception exception) { CoreLog.warn("ToolsGUI", exception); }
        }
    }

    private String convertSoundName(String soundName) {
        if (soundName == null || soundName.isEmpty()) {
            return soundName;
        }
        if (soundName.contains(".")) {
            return soundName.toLowerCase();
        }
        Object converted = soundName.toLowerCase().replace("_", ".");
        if (!(((String)converted).startsWith("block.") || ((String)converted).startsWith("entity.") || ((String)converted).startsWith("ui.") || ((String)converted).contains("."))) {
            converted = "entity." + (String)converted;
        }
        return (java.lang.String)converted;
    }

    private static class GUIHolder
    implements InventoryHolder {
        private GUIHolder() {
        }

        @NotNull
        public Inventory getInventory() {
            return Bukkit.createInventory(null, (int)9);
        }
    }
}

