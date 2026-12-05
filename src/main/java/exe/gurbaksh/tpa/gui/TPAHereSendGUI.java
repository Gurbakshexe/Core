package exe.gurbaksh.tpa.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tpa.TPA;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

public class TPAHereSendGUI
implements Listener {
    private final TPA plugin;
    private final Player sender;
    private final Player target;
    private Inventory gui;
    private final String guiConfigName = "tpa_here_send_gui";

    public TPAHereSendGUI(TPA plugin, Player sender, Player target) {
        this.plugin = plugin;
        this.sender = sender;
        this.target = target;
    }

    public void open() {
        String guiName = this.plugin.getGUIManager().getGUIName("tpa_here_send_gui", "&8\u1d1b\u1d18\u1d00 \u029c\u1d07\u0280\u1d07");
        int rows = this.plugin.getGUIManager().getGUIRows("tpa_here_send_gui", 3);
        this.gui = Bukkit.createInventory(null, (int)(rows * 9), (String)ColorUtils.color(guiName));
        ItemStack cancelItem = this.createIcon("cancel-icon", Material.RED_STAINED_GLASS_PANE);
        int cancelSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "cancel-icon", 10);
        this.gui.setItem(cancelSlot, cancelItem);
        ItemStack locationItem = this.createLocationIcon();
        int locationSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "location-icon", 12);
        this.gui.setItem(locationSlot, locationItem);
        ItemStack playerItem = this.createPlayerIcon();
        int playerSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "player-icon", 13);
        this.gui.setItem(playerSlot, playerItem);
        ItemStack confirmItem = this.createIcon("confirm-icon", Material.LIME_STAINED_GLASS_PANE);
        int confirmSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "confirm-icon", 16);
        this.gui.setItem(confirmSlot, confirmItem);
        ItemStack flyItem = this.createIcon("fly-icon", Material.FEATHER);
        int flySlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "fly-icon", 14);
        this.gui.setItem(flySlot, flyItem);
        PluginManager pm = this.plugin.getServer().getPluginManager();
        pm.registerEvents((Listener)this, (Plugin)this.plugin);
        this.sender.openInventory(this.gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (!event.getInventory().equals((Object)this.gui)) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        int confirmSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "confirm-icon", 16);
        int cancelSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "cancel-icon", 10);
        int locationSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "location-icon", 12);
        int playerSlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "player-icon", 13);
        int flySlot = this.plugin.getGUIManager().getIconSlot("tpa_here_send_gui", "fly-icon", 14);
        if (slot == confirmSlot || slot == cancelSlot || slot == locationSlot || slot == playerSlot || slot == flySlot) {
            this.plugin.getSoundManager().playButtonClickSound(player);
        }
        if (slot == confirmSlot) {
            player.closeInventory();
            this.plugin.sendTPARequestDirect(this.sender, this.target, true);
        } else if (slot == cancelSlot) {
            player.closeInventory();
            this.sender.sendMessage(this.plugin.getLanguageManager().getMessage("request-cancelled"));
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!event.getInventory().equals((Object)this.gui)) {
            return;
        }
        HandlerList.unregisterAll((Listener)this);
    }

    private String getFlyStatus(boolean isFlying) {
        String path = "fly-status." + isFlying;
        String status = this.plugin.getConfigManager().getConfig().getString(path);
        if (status == null) {
            return isFlying ? "Yes" : "No";
        }
        return ColorUtils.color(status);
    }

    private ItemStack createIcon(String iconName, Material defaultMaterial) {
        List<String> lore;
        String materialName = this.plugin.getGUIManager().getIconMaterial("tpa_here_send_gui", iconName, defaultMaterial.name());
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = defaultMaterial;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String displayName = this.plugin.getGUIManager().getIconDisplayName("tpa_here_send_gui", iconName, null);
        if (displayName != null) {
            String parsed = ColorUtils.color(displayName);
            if (displayName.contains("%player%")) {
                parsed = parsed.replace("%player%", this.target.getName());
            }
            meta.setDisplayName(parsed);
        }
        if ((lore = this.plugin.getGUIManager().getIconLore("tpa_here_send_gui", iconName)) != null && !lore.isEmpty()) {
            ArrayList<String> translatedLore = new ArrayList<String>();
            for (String line : lore) {
                String translated = ColorUtils.color(line);
                if (line.contains("%player%")) {
                    translated = translated.replace("%player%", this.target.getName());
                }
                if (line.contains("%world%")) {
                    String worldName = this.sender.getWorld().getName();
                    String worldNickname = this.plugin.getConfigManager().getWorldNickname(worldName);
                    translated = translated.replace("%world%", ColorUtils.color(worldNickname));
                }
                if (line.contains("%is_flying%")) {
                    String flyStatus = this.getFlyStatus(this.sender.isFlying());
                    translated = translated.replace("%is_flying%", flyStatus);
                }
                translatedLore.add(translated);
            }
            meta.setLore(translatedLore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createLocationIcon() {
        ItemStack item = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta meta = item.getItemMeta();
        String displayName = this.plugin.getGUIManager().getIconDisplayName("tpa_here_send_gui", "location-icon", "&#00f986\u029f\u1d0f\u1d04\u1d00\u1d1b\u026a\u1d0f\u0274");
        meta.setDisplayName(ColorUtils.color(displayName));
        List<String> lore = this.plugin.getGUIManager().getIconLore("tpa_here_send_gui", "location-icon");
        if (lore != null && !lore.isEmpty()) {
            ArrayList<String> translatedLore = new ArrayList<String>();
            for (String line : lore) {
                String translated = ColorUtils.color(line);
                if (line.contains("%world%")) {
                    String worldName = this.sender.getWorld().getName();
                    String worldNickname = this.plugin.getConfigManager().getWorldNickname(worldName);
                    translated = translated.replace("%world%", ColorUtils.color(worldNickname));
                }
                translatedLore.add(translated);
            }
            meta.setLore(translatedLore);
        } else {
            String worldName = this.sender.getWorld().getName();
            String worldNickname = this.plugin.getConfigManager().getWorldNickname(worldName);
            ArrayList<String> loreList = new ArrayList<String>();
            loreList.add(ColorUtils.color("&7" + worldNickname));
            meta.setLore(loreList);
        }
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPlayerIcon() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta)item.getItemMeta();
        meta.setOwningPlayer((OfflinePlayer)this.target);
        String displayName = this.plugin.getGUIManager().getIconDisplayName("tpa_here_send_gui", "player-icon", "&#00f986\u1d18\u029f\u1d00\u028f\u1d07\u0280");
        meta.setDisplayName(ColorUtils.color(displayName));
        List<String> lore = this.plugin.getGUIManager().getIconLore("tpa_here_send_gui", "player-icon");
        if (lore != null && !lore.isEmpty()) {
            ArrayList<String> translatedLore = new ArrayList<String>();
            for (String line : lore) {
                String translated = ColorUtils.color(line);
                if (line.contains("%player%")) {
                    translated = translated.replace("%player%", this.target.getName());
                }
                translatedLore.add(translated);
            }
            meta.setLore(translatedLore);
        } else {
            ArrayList<String> loreList = new ArrayList<String>();
            loreList.add(ColorUtils.color("&7" + this.target.getName()));
            meta.setLore(loreList);
        }
        item.setItemMeta((ItemMeta)meta);
        return item;
    }
}

