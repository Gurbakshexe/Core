package exe.gurbaksh.enderchest;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.sell.Sell;
import exe.gurbaksh.sell.manager.WorthManager;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public final class EnderChest
extends FeatureModule
implements Listener {
    private final Map<UUID, Inventory> openInventories = new HashMap<UUID, Inventory>();
    private List<String> commandAliases = List.of("ec", "echest");
    private String title = "&#00A4FCEnder Chest";
    private int size = 27;
    private WorthManager worthManager;

    @Override
    public void onEnable() {
        PluginCommand pluginCommand;
        PluginCommand pluginCommand2;
        this.saveDefaultConfig();
        this.loadSettings();
        File file = new File(this.getDataFolder(), "Data/playerdata");
        if (!file.exists()) {
            file.mkdirs();
        }
        if ((pluginCommand2 = this.getCommand("enderchest")) != null) {
            pluginCommand2.setExecutor((CommandExecutor)this);
            pluginCommand2.setTabCompleter((TabCompleter)this);
        }
        if ((pluginCommand = this.getCommand("endersee")) != null) {
            pluginCommand.setExecutor((CommandExecutor)this);
            pluginCommand.setTabCompleter((TabCompleter)this);
        }
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
        for (Map.Entry<UUID, Inventory> entry : this.openInventories.entrySet()) {
            this.saveInventory(entry.getKey(), entry.getValue());
        }
        this.openInventories.clear();
    }

    public void reload() {
        this.reloadConfig();
        this.loadSettings();
    }

    private void loadSettings() {
        this.title = this.getConfig().getString("menu.title", "&#00A4FCEnder Chest");
        int n = this.getConfig().getInt("menu.size", 27);
        this.size = Math.max(9, Math.min(54, (n + 8) / 9 * 9));
        List list = this.getConfig().getStringList("commands.enderchest.aliases");
        this.commandAliases = list.isEmpty() ? List.of("ec", "echest") : List.copyOf(list);
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2 = command.getName().toLowerCase(Locale.ROOT);
        if (string2.equals("enderchest")) {
            if (stringArray.length == 1 && stringArray[0].equalsIgnoreCase("reload")) {
                if (!commandSender.hasPermission("enderchest.reload")) {
                    commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cNo permission.")));
                    return true;
                }
                this.reload();
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.reloaded", "&#00A4FCEnderChest config reloaded.")));
                return true;
            }
            if (!(commandSender instanceof Player)) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.players-only", "&cPlayers only.")));
                return true;
            }
            Player player = (Player)commandSender;
            if (!player.hasPermission("enderchest.use")) {
                player.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cNo permission.")));
                return true;
            }
            this.open(player, player.getUniqueId(), player.getName());
            return true;
        }
        if (string2.equals("endersee")) {
            if (!commandSender.hasPermission("enderchest.admin")) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cNo permission.")));
                return true;
            }
            if (!(commandSender instanceof Player)) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.players-only", "&cPlayers only.")));
                return true;
            }
            Player player = (Player)commandSender;
            if (stringArray.length != 1) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.endersee-usage", "&cUsage: /endersee <player>")));
                return true;
            }
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)stringArray[0]);
            if (!offlinePlayer.hasPlayedBefore() && !offlinePlayer.isOnline()) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.player-not-found", "&cPlayer not found.")));
                return true;
            }
            this.open(player, offlinePlayer.getUniqueId(), offlinePlayer.getName() == null ? stringArray[0] : offlinePlayer.getName());
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2 = command.getName().toLowerCase(Locale.ROOT);
        if (string2.equals("enderchest") && stringArray.length == 1 && commandSender.hasPermission("enderchest.reload")) {
            return "reload".startsWith(stringArray[0].toLowerCase(Locale.ROOT)) ? List.of("reload") : List.of();
        }
        if (string2.equals("endersee") && stringArray.length == 1 && commandSender.hasPermission("enderchest.admin")) {
            String string3 = stringArray[0].toLowerCase(Locale.ROOT);
            ArrayList<String> arrayList = new ArrayList<String>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.getName().toLowerCase(Locale.ROOT).startsWith(string3)) continue;
                arrayList.add(player.getName());
            }
            arrayList.sort(String.CASE_INSENSITIVE_ORDER);
            return arrayList;
        }
        return List.of();
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onOpen(InventoryOpenEvent inventoryOpenEvent) {
        Inventory inventory = inventoryOpenEvent.getInventory();
        if (inventory.getHolder() instanceof EnderHolder) {
            this.applyWorthLore(inventory);
        }
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onWorthClick(InventoryClickEvent inventoryClickEvent) {
        ItemStack itemStack;
        Inventory inventory = inventoryClickEvent.getView().getTopInventory();
        if (!(inventory.getHolder() instanceof EnderHolder)) {
            return;
        }
        WorthManager worthManager = this.getWorthManager();
        if (worthManager == null || !worthManager.isEnabled()) {
            return;
        }
        ItemStack itemStack2 = inventoryClickEvent.getCurrentItem();
        if (itemStack2 != null) {
            worthManager.processItemInstant(itemStack2);
        }
        if ((itemStack = inventoryClickEvent.getCursor()) != null) {
            worthManager.processItemInstant(itemStack);
        }
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onWorthDrag(InventoryDragEvent inventoryDragEvent) {
        Inventory inventory = inventoryDragEvent.getView().getTopInventory();
        if (!(inventory.getHolder() instanceof EnderHolder)) {
            return;
        }
        WorthManager worthManager = this.getWorthManager();
        if (worthManager == null || !worthManager.isEnabled()) {
            return;
        }
        for (ItemStack itemStack : inventoryDragEvent.getNewItems().values()) {
            if (itemStack == null) continue;
            worthManager.processItemInstant(itemStack);
        }
    }

    private void applyWorthLore(Inventory inventory) {
        WorthManager worthManager = this.getWorthManager();
        if (worthManager == null || !worthManager.isEnabled()) {
            return;
        }
        for (ItemStack itemStack : inventory.getContents()) {
            if (itemStack == null) continue;
            worthManager.processItemInstant(itemStack);
        }
    }

    private WorthManager getWorthManager() {
        if (this.worthManager != null && this.worthManager.isEnabled()) {
            return this.worthManager;
        }
        try {
            Sell sell = FeatureModule.getPlugin(Sell.class);
            if (sell != null) {
                this.worthManager = sell.getWorthManager();
            }
        }
        catch (Throwable throwable) {
            this.worthManager = null;
        }
        return this.worthManager;
    }

    @EventHandler
    public void onClose(InventoryCloseEvent inventoryCloseEvent) {
        Inventory inventory = inventoryCloseEvent.getInventory();
        InventoryHolder inventoryHolder = inventory.getHolder();
        if (inventoryHolder instanceof EnderHolder) {
            EnderHolder enderHolder = (EnderHolder)inventoryHolder;
            this.saveInventory(enderHolder.target, inventory);
        }
    }

    @EventHandler
    public void onAlias(PlayerCommandPreprocessEvent playerCommandPreprocessEvent) {
        String string = playerCommandPreprocessEvent.getMessage();
        if (string == null || string.length() < 2 || string.charAt(0) != '/') {
            return;
        }
        int n = string.indexOf(32);
        String string3 = (n < 0 ? string.substring(1) : string.substring(1, n)).toLowerCase(Locale.ROOT);
        if (string3.equals("enderchest")) {
            return;
        }
        if (!this.commandAliases.stream().anyMatch(string2 -> string2.equalsIgnoreCase(string3))) {
            return;
        }
        playerCommandPreprocessEvent.setCancelled(true);
        String string4 = n < 0 ? "" : string.substring(n);
        Bukkit.dispatchCommand((CommandSender)playerCommandPreprocessEvent.getPlayer(), (String)("enderchest" + string4));
    }

    private void open(Player player, UUID uUID2, String string) {
        Inventory inventory = this.openInventories.computeIfAbsent(uUID2, uUID -> this.loadInventory((UUID)uUID, string));
        player.openInventory(inventory);
    }

    private Inventory loadInventory(UUID uUID, String string) {
        Inventory inventory;
        EnderHolder enderHolder = new EnderHolder(uUID);
        String string2 = ColorUtils.color(this.title.replace("%player%", string == null ? "Player" : string));
        enderHolder.inventory = inventory = Bukkit.createInventory((InventoryHolder)enderHolder, (int)this.size, (String)string2);
        File file = this.playerFile(uUID);
        if (!file.exists()) {
            return inventory;
        }
        YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration((File)file);
        List list = yamlConfiguration.getList("contents");
        if (list == null) {
            return inventory;
        }
        int n = Math.min(this.size, list.size());
        for (int i = 0; i < n; ++i) {
            Object e = list.get(i);
            if (!(e instanceof ItemStack)) continue;
            ItemStack itemStack = (ItemStack)e;
            inventory.setItem(i, itemStack);
        }
        return inventory;
    }

    private void saveInventory(UUID uUID, Inventory inventory) {
        File file = this.playerFile(uUID);
        File file2 = file.getParentFile();
        if (!file2.exists()) {
            file2.mkdirs();
        }
        YamlConfiguration yamlConfiguration = new YamlConfiguration();
        yamlConfiguration.set("contents", Arrays.asList(inventory.getContents()));
        try {
            yamlConfiguration.save(file);
        }
        catch (IOException iOException) {
            this.getLogger().warning("Could not save ender chest data for " + String.valueOf(uUID) + ": " + iOException.getMessage());
        }
    }

    private File playerFile(UUID uUID) {
        return new File(this.getDataFolder(), "Data/playerdata/" + String.valueOf(uUID) + ".yml");
    }

    private static final class EnderHolder
    implements InventoryHolder {
        private final UUID target;
        private Inventory inventory;

        private EnderHolder(UUID uUID) {
            this.target = uUID;
        }

        public Inventory getInventory() {
            return this.inventory;
        }
    }
}

