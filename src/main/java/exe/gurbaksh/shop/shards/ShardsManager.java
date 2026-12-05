package exe.gurbaksh.shop.shards;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.shop.Shop;
import exe.gurbaksh.shop.models.ShardConfirmMenu;
import exe.gurbaksh.shop.utils.LangManager;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class ShardsManager {
    private final Shop plugin;
    private File shardsFile;
    private FileConfiguration shardsConfig;
    private String shardShopTitle;
    private int shardShopRows;
    private int shardShopBackButtonSlot;
    private ItemStack mainMenuItem;
    private Map<String, ShardShopItem> shardItems;
    private Map<Integer, ShardShopItem> slotToItemMap;
    private ShardConfirmMenu shardConfirmMenu;
    private boolean isFolia = false;

    public ShardsManager(Shop plugin) {
        this.plugin = plugin;
        this.shardItems = new HashMap<String, ShardShopItem>();
        this.slotToItemMap = new HashMap<Integer, ShardShopItem>();
        this.shardShopBackButtonSlot = 18;
        this.shardConfirmMenu = new ShardConfirmMenu(plugin);
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.loadShardsConfig();
    }

    public void loadShardsConfig() {
        try {
            this.shardsFile = new File(this.plugin.getDataFolder(), "shards.yml");
            if (!this.shardsFile.exists()) {
                if (this.plugin.getResource("shards.yml") != null) {
                    this.plugin.saveResource("shards.yml", false);
                } else {
                    this.createDefaultShardsConfig();
                }
            }
            this.shardsConfig = YamlConfiguration.loadConfiguration((File)this.shardsFile);
            this.loadMainMenuItem();
            this.loadShardShopGUI();
            this.loadShardItems();
        }
        catch (Exception e) {
            CoreLog.error("ShardsManager", e);
            this.createDefaultShardsConfig();
        }
    }

    private void createDefaultShardsConfig() {
        try {
            if (!this.plugin.getDataFolder().exists()) {
                this.plugin.getDataFolder().mkdirs();
            }
            this.shardsFile = new File(this.plugin.getDataFolder(), "shards.yml");
            if (!this.shardsFile.exists()) {
                YamlConfiguration config = new YamlConfiguration();
                String defaultContent = "#Here you can customize the Gui and the items in it\n#In few days I drop a shards Plugin!\n\nshards-enabled: true\n\nmain-menu:\n  slot: 15\n  material: AMETHYST_SHARD\n  displayname: '&#A303F9\ua731\u029c\u1d00\u0280\u1d05 \ua731\u029c\u1d0f\u1d18'\n  lore:\n    - '&fClick to view the shard shop'\n\nshard-shop:\n  gui-title: '&8\u0455\u029c\u1d0f\u1d18 - \ua731\u029c\u1d00\u0280\u1d05 \ua731\u029c\u1d0f\u1d18'\n  rows: 3\n  back-button-slot: 27\n\nitems:\n  common-key:\n    displayname: '&2\u1d04\u1d0f\u1d0d\u1d0d\u1d0f\u0274 \u1d0b\u1d07\u028f'\n    material: TRIPWIRE_HOOK\n    take-command: 'gems take %player% %price%'\n    give-command: 'crate giveKey common %player% 1'\n    price: 200\n    slot: 3\n    amount: 1\n    lore:\n      - '&fBuy Price: &#A303F9200x &#A303F9&lShards'\n\n  crimson-key:\n    displayname: '&4\u1d04\u0280\u026a\u1d0d\ua731\u1d0f\u0274 \u1d0b\u1d07\u028f'\n    material: TRIPWIRE_HOOK\n    take-command: 'gems take %player% %price%'\n    give-command: 'crate giveKey crimson %player% 1'\n    price: 2500\n    slot: 4\n    amount: 1\n    lore:\n      - '&fBuy Price: &#A303F92500x &#A303F9&lShards'\n\n  prime-key:\n    displayname: '&3\u1d18\u0280\u026a\u1d0d\u1d07 \u1d0b\u1d07\u028f'\n    material: TRIPWIRE_HOOK\n    take-command: 'gems take %player% %price%'\n    give-command: 'crate giveKey prime %player% 1'\n    price: 2000\n    slot: 5\n    amount: 1\n    lore:\n      - '&fBuy Price: &#A303F92000x &#A303F9&lShards'";
                config.loadFromString(defaultContent);
                config.save(this.shardsFile);
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardsManager", e);
        }
    }

    private void loadMainMenuItem() {
        try {
            Material material;
            String materialName = this.shardsConfig.getString("main-menu.material", "AMETHYST_SHARD");
            int slot = this.shardsConfig.getInt("main-menu.slot", 15);
            String displayName = this.shardsConfig.getString("main-menu.displayname", "&#A303F9\ua731\u029c\u1d00\u0280\u1d05 \ua731\u029c\u1d0f\u1d18");
            List<String> lore = this.shardsConfig.getStringList("main-menu.lore");
            try {
                material = Material.valueOf((String)materialName.toUpperCase());
            }
            catch (IllegalArgumentException e) {
                material = Material.PINK_CANDLE;
            }
            this.mainMenuItem = new ItemStack(material, 1);
            ItemMeta meta = this.mainMenuItem.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> formattedLore = new ArrayList<String>();
                for (String line : lore) {
                    formattedLore.add(ColorUtils.color(line));
                }
                meta.setLore(formattedLore);
                this.mainMenuItem.setItemMeta(meta);
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardsManager", e);
        }
    }

    private void loadShardShopGUI() {
        try {
            this.shardShopTitle = ColorUtils.color(this.shardsConfig.getString("shard-shop.gui-title", "&8\u0455\u029c\u1d0f\u1d18 - \ua731\u029c\u1d00\u0280\u1d05 \ua731\u029c\u1d0f\u1d18"));
            this.shardShopRows = this.shardsConfig.getInt("shard-shop.rows", 3);
            this.shardShopBackButtonSlot = this.shardsConfig.getInt("shard-shop.back-button-slot", 18);
        }
        catch (Exception e) {
            this.shardShopTitle = "&8\u0455\u029c\u1d0f\u1d18 - \ua731\u029c\u1d00\u0280\u1d05 \ua731\u029c\u1d0f\u1d18";
            this.shardShopRows = 3;
            this.shardShopBackButtonSlot = 18;
            CoreLog.error("ShardsManager", e);
        }
    }

    private void loadShardItems() {
        try {
            this.shardItems.clear();
            this.slotToItemMap.clear();
            if (!this.shardsConfig.contains("items")) {
                return;
            }
            for (String itemKey : this.shardsConfig.getConfigurationSection("items").getKeys(false)) {
                Material material;
                String path = "items." + itemKey;
                String displayName = this.shardsConfig.getString(path + ".displayname");
                String materialName = this.shardsConfig.getString(path + ".material");
                String takeCommand = this.shardsConfig.getString(path + ".take-command");
                String giveCommand = this.shardsConfig.getString(path + ".give-command");
                int price = this.shardsConfig.getInt(path + ".price", 0);
                int slot = this.shardsConfig.getInt(path + ".slot", -1);
                int amount = this.shardsConfig.getInt(path + ".amount", 1);
                List lore = this.shardsConfig.getStringList(path + ".lore");
                if (materialName == null) continue;
                try {
                    material = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException e) {
                    continue;
                }
                ShardShopItem shardItem = new ShardShopItem(material, price, amount, displayName, lore, slot, takeCommand, giveCommand);
                this.shardItems.put(itemKey, shardItem);
                if (slot < 0) continue;
                this.slotToItemMap.put(slot, shardItem);
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardsManager", e);
        }
    }

    public void openShardShop(Player player) {
        try {
            int size = this.shardShopRows * 9;
            Inventory inv = Bukkit.createInventory(null, (int)size, (String)this.shardShopTitle);
            for (ShardShopItem item : this.shardItems.values()) {
                if (item.getSlot() < 0 || item.getSlot() >= size) continue;
                inv.setItem(item.getSlot(), item.getDisplayItem());
            }
            if (this.plugin.getBackButton() != null) {
                int backSlot = this.shardShopBackButtonSlot;
                if (backSlot >= 0 && backSlot < size) {
                    inv.setItem(backSlot, this.plugin.getBackButton());
                } else {
                    inv.setItem(18, this.plugin.getBackButton());
                }
            }
            player.openInventory(inv);
        }
        catch (Exception e) {
            CoreLog.error("ShardsManager", e);
        }
    }

    public ShardShopItem getShardItem(ItemStack item, int slot) {
        if (item == null) {
            return null;
        }
        ShardShopItem slotItem = this.slotToItemMap.get(slot);
        if (slotItem != null) {
            return slotItem;
        }
        if (!item.hasItemMeta()) {
            return null;
        }
        String clickedDisplayName = item.getItemMeta().getDisplayName();
        for (ShardShopItem shardItem : this.shardItems.values()) {
            ItemStack displayItem = shardItem.getDisplayItem();
            if (!displayItem.hasItemMeta() || !displayItem.getItemMeta().getDisplayName().equals(clickedDisplayName)) continue;
            return shardItem;
        }
        return null;
    }

    public ShardShopItem getShardItem(ItemStack item) {
        return this.getShardItem(item, -1);
    }

    public ItemStack getMainMenuItem() {
        return this.mainMenuItem;
    }

    public int getMainMenuSlot() {
        return this.shardsConfig.getInt("main-menu.slot", 15);
    }

    public boolean isShardsEnabled() {
        return this.shardsConfig.getBoolean("shards-enabled", true);
    }

    public Map<String, ShardShopItem> getShardItems() {
        return this.shardItems;
    }

    public String getShardShopTitle() {
        return this.shardShopTitle;
    }

    public void reloadConfig() {
        this.loadShardsConfig();
        if (this.shardConfirmMenu != null) {
            this.shardConfirmMenu.reloadConfig();
        }
    }

    public ShardConfirmMenu getShardConfirmMenu() {
        return this.shardConfirmMenu;
    }

    public class ShardShopItem {
        private Material material;
        private int price;
        private int amount;
        private String displayName;
        private List<String> lore;
        private int slot;
        private String takeCommand;
        private String giveCommand;

        public ShardShopItem(Material material, int price, int amount, String displayName, List<String> lore, int slot, String takeCommand, String giveCommand) {
            this.material = material;
            this.price = price;
            this.amount = amount;
            this.displayName = displayName != null ? ColorUtils.color(displayName) : material.name();
            this.lore = lore != null ? lore : new ArrayList();
            this.slot = slot;
            this.takeCommand = takeCommand;
            this.giveCommand = giveCommand;
        }

        public ItemStack getDisplayItem() {
            ItemStack item = new ItemStack(this.material, this.amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(this.displayName);
                ArrayList<String> displayLore = new ArrayList<String>();
                for (String line : this.lore) {
                    String processedLine = line.replace("%price%", String.valueOf(this.price));
                    displayLore.add(ColorUtils.color(processedLine));
                }
                meta.setLore(displayLore);
                item.setItemMeta(meta);
            }
            return item;
        }

        public Material getMaterial() {
            return this.material;
        }

        public int getPrice() {
            return this.price;
        }

        public int getAmount() {
            return this.amount;
        }

        public String getDisplayName() {
            return this.displayName;
        }

        public List<String> getLore() {
            return this.lore;
        }

        public int getSlot() {
            return this.slot;
        }

        public String getTakeCommand() {
            return this.takeCommand;
        }

        public String getGiveCommand() {
            return this.giveCommand;
        }

        public boolean purchaseItem(Player player, int amount) {
            try {
                int totalPrice = this.price * amount;
                if (!ShardsManager.this.plugin.checkCooldown(player)) {
                    return false;
                }
                if (!this.hasEnoughInventorySpace(player, amount)) {
                    LangManager langManager = ShardsManager.this.plugin.getLangManager();
                    String message = langManager.getMessage("inventory-full");
                    if (message != null) {
                        player.sendMessage(ColorUtils.color(message));
                    }
                    return false;
                }
                boolean success = true;
                if (this.takeCommand != null && !this.takeCommand.isEmpty()) {
                    String processedTakeCommand = this.takeCommand.replace("%player%", player.getName()).replace("%price%", String.valueOf(totalPrice));
                    if (processedTakeCommand.toLowerCase().contains("shard")) {
                        success = ShardsManager.this.plugin.processGemsCommand(player, processedTakeCommand, totalPrice);
                    } else {
                        String finalCommand = processedTakeCommand;
                        if (ShardsManager.this.isFolia) {
                            ShardsManager.this.plugin.getServer().getGlobalRegionScheduler().execute((Plugin)ShardsManager.this.plugin, () -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)finalCommand));
                        } else {
                            success = Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)finalCommand);
                        }
                    }
                    if (!success) {
                        return false;
                    }
                }
                if (this.giveCommand != null && !this.giveCommand.isEmpty()) {
                    String processedGiveCommand;
                    String finalGiveCommand = processedGiveCommand = this.giveCommand.replace("%player%", player.getName()).replace("%amount%", String.valueOf(amount));
                    if (false) {
                        ShardsManager.this.plugin.getServer().getGlobalRegionScheduler().execute((Plugin)ShardsManager.this.plugin, () -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)finalGiveCommand));
                    } else {
                        Bukkit.dispatchCommand((CommandSender)player, (String)processedGiveCommand);
                    }
                } else {
                    HashMap leftover;
                    ItemStack itemToGive = new ItemStack(this.material, amount);
                    ItemMeta meta = itemToGive.getItemMeta();
                    if (meta != null) {
                        meta.setDisplayName(this.displayName);
                        ArrayList<String> itemLore = new ArrayList<String>();
                        for (String line : this.lore) {
                            if (line.contains("%price%")) continue;
                            itemLore.add(ColorUtils.color(line));
                        }
                        meta.setLore(itemLore);
                        itemToGive.setItemMeta(meta);
                    }
                    if (!(leftover = player.getInventory().addItem(new ItemStack[]{itemToGive})).isEmpty()) {
                        for (ItemStack remainingItem : (Iterable<ItemStack>)(Iterable<?>)leftover.values()) {
                            player.getWorld().dropItemNaturally(player.getLocation(), remainingItem);
                        }
                    }
                }
                LangManager langManager = ShardsManager.this.plugin.getLangManager();
                HashMap<String, String> placeholders = new HashMap<String, String>();
                placeholders.put("item", this.displayName);
                placeholders.put("price", String.valueOf(totalPrice));
                placeholders.put("amount", String.valueOf(amount));
                langManager.sendModuleMessage(player, "purchase-shards", placeholders);
                return true;
            }
            catch (Exception e) {
                CoreLog.error("ShardsManager", e);
                return false;
            }
        }

        private boolean hasEnoughInventorySpace(Player player, int amount) {
            int remainingAmount = amount;
            int maxStackSize = this.material.getMaxStackSize();
            if (maxStackSize == 1) {
                int emptySlots = 0;
                for (int i = 0; i <= 35; ++i) {
                    ItemStack item = player.getInventory().getItem(i);
                    if (item != null && item.getType() != Material.AIR || ++emptySlots < amount) continue;
                    return true;
                }
                return emptySlots >= amount;
            }
            for (int i = 0; i <= 35; ++i) {
                int spaceInStack;
                ItemStack item = player.getInventory().getItem(i);
                if (remainingAmount <= 0) break;
                if (item == null || item.getType() == Material.AIR) {
                    int canTake = Math.min(remainingAmount, maxStackSize);
                    remainingAmount -= canTake;
                    continue;
                }
                if (item.getType() != this.material || !this.itemsAreSimilar(item) || (spaceInStack = maxStackSize - item.getAmount()) <= 0) continue;
                int canTake = Math.min(remainingAmount, spaceInStack);
                remainingAmount -= canTake;
            }
            return remainingAmount <= 0;
        }

        private boolean itemsAreSimilar(ItemStack existing) {
            String newName;
            if (!existing.hasItemMeta() && (this.displayName == null || this.displayName.isEmpty())) {
                return true;
            }
            ItemMeta existingMeta = existing.getItemMeta();
            if (existingMeta == null) {
                return this.displayName == null || this.displayName.isEmpty();
            }
            String existingName = existingMeta.hasDisplayName() ? existingMeta.getDisplayName() : "";
            String string = newName = this.displayName != null ? this.displayName : "";
            if (!existingName.equals(newName)) {
                return false;
            }
            List<String> existingLore = existingMeta.hasLore() ? existingMeta.getLore() : new ArrayList<String>();
            ArrayList<String> newLore = this.lore != null ? this.lore : new ArrayList<String>();
            ArrayList<String> cleanNewLore = new ArrayList<String>();
            for (String line : newLore) {
                if (line.contains("%price%")) continue;
                cleanNewLore.add(line);
            }
            ArrayList<String> cleanExistingLore = new ArrayList<String>();
            for (String line : existingLore) {
                if (line.contains("Price") || line.contains("price") || line.contains("Shards") || line.contains("shards")) continue;
                cleanExistingLore.add(line);
            }
            return cleanExistingLore.equals(cleanNewLore);
        }
    }
}

