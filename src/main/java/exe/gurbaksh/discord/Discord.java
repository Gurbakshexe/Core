package exe.gurbaksh.discord;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public final class Discord
extends FeatureModule
implements TabExecutor,
Listener {
    private FileConfiguration config;
    private FileConfiguration guiConfig;
    private File guiFile;
    private boolean guiEnabled;
    private int guiRows;
    private String guiTitle;
    private String guiMaterial;
    private int guiSlot;
    private String guiDisplayName;
    private List<String> guiLore;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.loadGuiConfig();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        this.reloadConfigValues();
        if (this.getCommand("discord") != null) {
            this.getCommand("discord").setExecutor((CommandExecutor)this);
            this.getCommand("discord").setTabCompleter((TabCompleter)this);
        }
    }

    private void loadGuiConfig() {
        this.guiFile = new File(this.getDataFolder(), "gui.yml");
        if (!this.guiFile.exists()) {
            this.saveResource("gui.yml", false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration((File)this.guiFile);
        this.guiEnabled = this.guiConfig.getBoolean("gui.enable", true);
        this.guiRows = this.guiConfig.getInt("gui.rows", 3);
        this.guiTitle = ColorUtils.color(this.guiConfig.getString("gui.title", "&8\u1d05\u026a\ua731\u1d04\u1d0f\u0280\u1d05"));
        this.guiMaterial = this.guiConfig.getString("items.material", "LIGHT_BLUE_CANDLE");
        this.guiSlot = this.guiConfig.getInt("items.slot", 13);
        this.guiDisplayName = ColorUtils.color(this.guiConfig.getString("items.name", "&#03a3f9&lDISCORD SERVER"));
        this.guiLore = new ArrayList<String>();
        List<String> rawLore = this.guiConfig.getStringList("items.lore");
        for (String line : rawLore) {
            this.guiLore.add(ColorUtils.color(line));
        }
    }

    @Override
    public void onDisable() {
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();
        this.reloadConfigValues();
        this.loadGuiConfig();
    }

    private void reloadConfigValues() {
        this.config = this.getConfig();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("discord")) {
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (sender.hasPermission("discord.reload")) {
                    this.reloadConfig();
                    String BRIGHT_CYAN = "\u001b[96m";
                    String BRIGHT_RED = "\u001b[91m";
                    String RESET = "\u001b[0m";
                    this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                    this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                    this.getLogger().info("\u001b[91m\u2560 Reloaded gui.yml!\u001b[0m");
                    this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                    this.sendConfigMessages(sender, "message.reload");
                }
                return true;
            }
            if (sender instanceof Player) {
                Player player = (Player)sender;
                if (this.guiEnabled) {
                    this.openDiscordGUI(player);
                } else {
                    this.sendDiscordMessage(player);
                }
                this.playSound(player, "sounds.pling");
            } else {
                sender.sendMessage("Only players can use this command!");
            }
        }
        return true;
    }

    private void openDiscordGUI(Player player) {
        int size = this.guiRows * 9;
        Inventory gui = Bukkit.createInventory(null, (int)size, (String)this.guiTitle);
        ItemStack item = this.createDiscordItem();
        if (item != null && this.guiSlot >= 0 && this.guiSlot < size) {
            gui.setItem(this.guiSlot, item);
        }
        player.openInventory(gui);
    }

    private ItemStack createDiscordItem() {
        try {
            Material mat = Material.getMaterial((String)this.guiMaterial);
            if (mat == null) {
                mat = Material.LIGHT_BLUE_CANDLE;
            }
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            if (this.guiDisplayName != null && !this.guiDisplayName.isEmpty()) {
                meta.setDisplayName(this.guiDisplayName);
            }
            if (this.guiLore != null && !this.guiLore.isEmpty()) {
                meta.setLore(this.guiLore);
            }
            item.setItemMeta(meta);
            return item;
        }
        catch (Exception e) {
            return null;
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        String title = event.getView().getTitle();
        if (!title.equals(this.guiTitle)) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null) {
            return;
        }
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        if (slot == this.guiSlot) {
            player.closeInventory();
            this.sendDiscordMessage(player);
            this.playSound(player, "sounds.pling");
        }
    }

    private void sendDiscordMessage(Player player) {
        if (this.config.contains("message.discord") && this.config.contains("message.link")) {
            String link = this.config.getString("message.link", "https://discord.gg/yourserver");
            List<String> discordMessages = this.config.getStringList("message.discord");
            for (String line : discordMessages) {
                String formattedLine = line.replace("%link%", link);
                player.sendMessage(ColorUtils.color(formattedLine));
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (title.equals(this.guiTitle)) {
            event.setCancelled(true);
        }
    }

    private void playSound(Player player, String path) {
        if (this.config.getBoolean(path + ".enabled", true)) {
            try {
                String soundName = this.config.getString(path + ".sound", "BLOCK_NOTE_BLOCK_PLING");
                float volume = (float)this.config.getDouble(path + ".volume", 0.5);
                float pitch = (float)this.config.getDouble(path + ".pitch", 1.0);
                String soundKey = this.convertToMinecraftKey(soundName);
                player.playSound(player.getLocation(), soundKey, volume, pitch);
            }
            catch (Exception exception) { CoreLog.warn("Discord", exception); }
        }
    }

    private String convertToMinecraftKey(String oldSound) {
        if (oldSound == null) {
            return "minecraft:block.note_block.pling";
        }
        if (oldSound.contains(":")) {
            return oldSound;
        }
        String converted = oldSound.toLowerCase().replace("block_", "block.").replace("item_", "item.").replace("entity_", "entity.").replace("ambient_", "ambient.").replace("music_", "music.").replace("ui_", "ui.").replace("_", ".");
        if ((converted = converted.replaceAll("\\.+", ".")).endsWith(".")) {
            converted = converted.substring(0, converted.length() - 1);
        }
        return "minecraft:" + converted;
    }

    private void sendConfigMessages(CommandSender sender, String path) {
        if (this.config.contains(path)) {
            List<String> messages = this.config.getStringList(path);
            for (String line : messages) {
                sender.sendMessage(ColorUtils.color(line));
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("discord.reload")) {
            ArrayList<String> completions = new ArrayList<String>();
            if ("reload".startsWith(args[0].toLowerCase())) {
                completions.add("reload");
            }
            return completions;
        }
        return new ArrayList<String>();
    }
}

