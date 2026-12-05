package exe.gurbaksh.media;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.media.MediaHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.Plugin;

public final class Media
extends FeatureModule
implements CommandExecutor,
TabCompleter,
Listener {
    private final Set<UUID> viewers = new HashSet<UUID>();
    private String guiTitle;
    private int rows;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.loadSettings();
        if (this.getCommand("media") != null) {
            this.getCommand("media").setExecutor((CommandExecutor)this);
            this.getCommand("media").setTabCompleter((TabCompleter)this);
        }
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.getLogger().info("Loaded successfully");
    }

    private void loadSettings() {
        FileConfiguration fileConfiguration = this.getConfig();
        this.guiTitle = ColorUtils.color(fileConfiguration.getString("gui.title", "\u1d0d\u1d07\u1d05\u026a\u1d00 \u0280\u1d00\u0274\u1d0b"));
        this.rows = Math.max(1, Math.min(6, fileConfiguration.getInt("gui.rows", 3)));
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (stringArray.length > 0 && stringArray[0].equalsIgnoreCase("reload")) {
            if (!commandSender.hasPermission("media.reload")) {
                this.sendMessage(commandSender, "messages.no-permission", "&cYou do not have permission to do that!");
                return true;
            }
            this.reloadConfig();
            this.loadSettings();
            this.sendMessage(commandSender, "messages.reload", "&aConfig reloaded!");
            this.playSound(commandSender, "sounds.reload");
            return true;
        }
        if (stringArray.length > 0) {
            this.sendMessage(commandSender, "messages.usage", "&cUsage: /media [reload]");
            return true;
        }
        if (!(commandSender instanceof Player)) {
            this.sendMessage(commandSender, "messages.only-player", "&cOnly players can open the media GUI.");
            return true;
        }
        Player player = (Player)commandSender;
        if (!player.hasPermission("media.use")) {
            this.sendMessage((CommandSender)player, "messages.no-permission", "&cYou do not have permission to do that!");
            return true;
        }
        this.openGui(player);
        return true;
    }

    private void openGui(Player player) {
        int n;
        Object object;
        Inventory inventory = Bukkit.createInventory(null, (int)(this.rows * 9), (String)this.guiTitle);
        FileConfiguration fileConfiguration = this.getConfig();
        if (fileConfiguration.getBoolean("fill.enabled", false)) {
            Material material = this.parseMaterial(fileConfiguration.getString("fill.material", "BLACK_STAINED_GLASS_PANE"), Material.BLACK_STAINED_GLASS_PANE);
            Object object2 = new ItemStack(material);
            object = object2.getItemMeta();
            if (object != null) {
                object.setDisplayName(ColorUtils.color(fileConfiguration.getString("fill.name", " ")));
                object2.setItemMeta(object);
            }
            for (n = 0; n < inventory.getSize(); ++n) {
                inventory.setItem(n, (org.bukkit.inventory.ItemStack)object2);
            }
        }
        if (fileConfiguration.isConfigurationSection("media-ranks")) {
            for (Object object2 : fileConfiguration.getConfigurationSection("media-ranks").getKeys(false)) {
                object = "media-ranks." + (String)object2 + ".";
                if (!fileConfiguration.getBoolean((String)object + "enabled", true)) continue;
                n = fileConfiguration.getInt((String)object + "slot", 13);
                if (n < 0 || n >= inventory.getSize()) {
                    this.getLogger().warning("Skipping media rank '" + (String)object2 + "': slot " + n + " is outside the GUI.");
                    continue;
                }
                Material material = this.parseMaterial(fileConfiguration.getString((String)object + "material", "LEATHER_HELMET"), Material.LEATHER_HELMET);
                ItemStack itemStack = new ItemStack(material);
                ItemMeta itemMeta = itemStack.getItemMeta();
                if (itemMeta == null) continue;
                itemMeta.setDisplayName(ColorUtils.color(fileConfiguration.getString((String)object + "name", "&#FF55FF&lMEDIA RANK")));
                ArrayList<String> arrayList = new ArrayList<String>();
                for (String string : fileConfiguration.getStringList((String)object + "lore")) {
                    arrayList.add(ColorUtils.color(string));
                }
                itemMeta.setLore(arrayList);
                itemMeta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_DYE, ItemFlag.HIDE_ATTRIBUTES});
                if (itemMeta instanceof LeatherArmorMeta) {
                    String string;
                    LeatherArmorMeta leatherArmorMeta = (LeatherArmorMeta)itemMeta;
                    string = this.parseColor(fileConfiguration.getString((String)object + "leather-color", "#FF69B4"));
                    if (string != null) {
                        leatherArmorMeta.setColor((Color)string);
                    }
                }
                itemStack.setItemMeta(itemMeta);
                inventory.setItem(n, itemStack);
            }
        }
        this.viewers.add(player.getUniqueId());
        player.openInventory(inventory);
        this.playSound((CommandSender)player, "sounds.open");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent inventoryClickEvent) {
        HumanEntity humanEntity = inventoryClickEvent.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        if (!this.viewers.contains(player.getUniqueId())) {
            return;
        }
        inventoryClickEvent.setCancelled(true);
        int n = inventoryClickEvent.getRawSlot();
        if (n < 0 || n >= inventoryClickEvent.getView().getTopInventory().getSize()) {
            return;
        }
        FileConfiguration fileConfiguration = this.getConfig();
        if (!fileConfiguration.isConfigurationSection("media-ranks")) {
            return;
        }
        for (String string : fileConfiguration.getConfigurationSection("media-ranks").getKeys(false)) {
            String string2 = "media-ranks." + string + ".";
            if (!fileConfiguration.getBoolean(string2 + "enabled", true) || fileConfiguration.getInt(string2 + "slot", 13) != n) continue;
            this.playSound((CommandSender)player, "sounds.click");
            String string3 = fileConfiguration.getString(string2 + "click-command", "");
            if (string3 != null && !string3.isBlank()) {
                String string4 = string3.replace("%player%", player.getName()).replace("%rank%", string);
                if (string4.startsWith("/")) {
                    string4 = string4.substring(1);
                }
                MediaHelper.performAndClose(player, string4);
            }
            return;
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent inventoryCloseEvent) {
        HumanEntity humanEntity = inventoryCloseEvent.getPlayer();
        if (humanEntity instanceof Player) {
            Player player = (Player)humanEntity;
            this.viewers.remove(player.getUniqueId());
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2;
        if (stringArray.length == 1 && commandSender.hasPermission("media.reload") && "reload".startsWith(string2 = stringArray[0].toLowerCase(Locale.ROOT))) {
            return Collections.singletonList("reload");
        }
        return Collections.emptyList();
    }

    private Material parseMaterial(String string, Material material) {
        if (string == null) {
            return material;
        }
        Material material2 = Material.matchMaterial((String)string.trim());
        if (material2 == null) {
            this.getLogger().warning("Invalid material in config: " + string + ". Using " + material.name() + ".");
            return material;
        }
        return material2;
    }

    private Color parseColor(String string) {
        if (string == null) {
            return null;
        }
        String string2 = string.trim().replace("#", "");
        if (string2.startsWith("&") && string2.length() == 7) {
            string2 = string2.substring(1);
        }
        if (string2.length() != 6) {
            return null;
        }
        try {
            int n = Integer.parseInt(string2, 16);
            return Color.fromRGB((int)(n >> 16 & 0xFF), (int)(n >> 8 & 0xFF), (int)(n & 0xFF));
        }
        catch (NumberFormatException numberFormatException) {
            this.getLogger().warning("Invalid leather color in config: " + string);
            return null;
        }
    }

    private void sendMessage(CommandSender commandSender, String string, String string2) {
        String string3 = this.getConfig().getString(string, string2);
        if (string3 != null && !string3.isEmpty()) {
            commandSender.sendMessage(ColorUtils.color(string3));
        }
    }

    private void playSound(CommandSender commandSender, String string) {
        if (!(commandSender instanceof Player)) {
            return;
        }
        Player player = (Player)commandSender;
        String string2 = this.getConfig().getString(string, "");
        if (string2 == null || string2.isBlank()) {
            return;
        }
        try {
            Sound sound = Sound.valueOf((String)string2.toUpperCase(Locale.ROOT).replace("MINECRAFT:", "").replace('.', '_'));
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        }
        catch (IllegalArgumentException illegalArgumentException) {
            this.getLogger().warning("Invalid sound in config: " + string2);
        }
    }

}

