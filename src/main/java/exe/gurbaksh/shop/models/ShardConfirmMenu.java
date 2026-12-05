package exe.gurbaksh.shop.models;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.shop.shards.ShardsManager;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class ShardConfirmMenu {
    private final FeatureModule plugin;
    private FileConfiguration confirmConfig;
    private File confirmFile;
    private final Map<Integer, String> slotActions = new HashMap<Integer, String>();
    private ShardsManager.ShardShopItem currentShardItem;
    private ItemStack currentClickedItem;
    private String currentDisplayName;
    private int currentAmount;
    private int currentPrice;
    private boolean fillEnabled = false;
    private ItemStack fillItem = null;
    private String[] fillSlots = new String[0];

    public ShardConfirmMenu(FeatureModule plugin) {
        this.plugin = plugin;
        this.loadConfirmConfig();
    }

    private void loadConfirmConfig() {
        block9: {
            try {
                String slotsConfig;
                File guiFolder = new File(this.plugin.getDataFolder(), "gui");
                if (!guiFolder.exists()) {
                    guiFolder.mkdirs();
                }
                this.confirmFile = new File(guiFolder, "shardsbuy.yml");
                if (!this.confirmFile.exists()) {
                    this.createDefaultShardsBuyConfig();
                }
                this.confirmConfig = YamlConfiguration.loadConfiguration((File)this.confirmFile);
                this.loadSlotActions();
                if (!this.confirmConfig.contains("fill")) break block9;
                this.fillEnabled = this.confirmConfig.getBoolean("fill.enabled", false);
                if (!this.fillEnabled) break block9;
                String materialName = this.confirmConfig.getString("fill.material", "BLACK_STAINED_GLASS_PANE");
                Material fillMaterial = Material.BLACK_STAINED_GLASS_PANE;
                try {
                    fillMaterial = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("ShardConfirmMenu", illegalArgumentException); }
                this.fillItem = new ItemStack(fillMaterial, 1);
                ItemMeta meta = this.fillItem.getItemMeta();
                if (meta != null) {
                    String displayName = this.confirmConfig.getString("fill.display-name", "");
                    if (displayName != null && !displayName.trim().isEmpty()) {
                        meta.setDisplayName(ColorUtils.color(displayName));
                    }
                    meta.setLore(new ArrayList());
                    this.fillItem.setItemMeta(meta);
                }
                if ((slotsConfig = this.confirmConfig.getString("fill.slots", "")) != null && !slotsConfig.trim().isEmpty()) {
                    this.fillSlots = slotsConfig.split(",");
                }
            }
            catch (Exception e) {
                CoreLog.error("ShardConfirmMenu", e);
                this.confirmConfig = new YamlConfiguration();
            }
        }
    }

    private void loadSlotActions() {
        String[][] buttonConfigs;
        this.slotActions.clear();
        for (String[] config : buttonConfigs = new String[][]{{"confirm-menu.confirm-purchase.", "confirm"}, {"confirm-menu.decline-purchase.", "back"}}) {
            int slot;
            String path = config[0];
            String action = config[1];
            if (!this.confirmConfig.contains(path + "slot") || (slot = this.confirmConfig.getInt(path + "slot", -1)) == -1) continue;
            this.slotActions.put(slot, action);
        }
    }

    private void createDefaultShardsBuyConfig() {
        try {
            File guiFolder = new File(this.plugin.getDataFolder(), "gui");
            if (!guiFolder.exists()) {
                guiFolder.mkdirs();
            }
            this.confirmFile = new File(guiFolder, "shardsbuy.yml");
            if (!this.confirmFile.exists()) {
                YamlConfiguration config = new YamlConfiguration();
                String defaultContent = "# Placeholder for shardsbuy.yml\n# - %price% - Price of the item\n# - %clicked-item% - The item you clicked to buy\n# - %clicked-name% - The displayname of the item you clicked to buy\n# - %clicked-amount% - The amount of the item you clicked to buy\n# - %amount% - The amount you want to buy\n\n#Fill-Material Settings\nfill:\n  enabled: false\n  material: \"BLACK_STAINED_GLASS_PANE\"\n  display-name: \"\"\n  sound: \"ENTITY_VILLAGER_NO\"\n  slots: \"0-8,9-17,18-26\"\n\nconfirm-menu:\n  rows: 3\n  title: \"&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05\"\n\n  confirm-purchase:\n    slot: 15\n    material: LIME_STAINED_GLASS_PANE\n    displayname: '&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d'\n    lore:\n      - '&fClick to buy'\n\n  decline-purchase:\n    displayname: '&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f'\n    slot: 11\n    material: RED_STAINED_GLASS_PANE\n    lore:\n      - '&fClick to cancel'\n\n  item-purchase:\n    material: '%clicked-item%'\n    slot: 13\n    amount: '%clicked-amount%'\n    lore:\n      - '&fAmount: &#A303F9%amount%'\n      - '&fPrice: &#A303F9%price%'";
                config.loadFromString(defaultContent);
                config.save(this.confirmFile);
            }
        }
        catch (Exception e) {
            CoreLog.error("ShardConfirmMenu", e);
        }
    }

    public void openConfirmMenu(Player player, ShardsManager.ShardShopItem shardItem, ItemStack clickedItem) {
        String[][] buttonPaths;
        if (clickedItem == null || this.confirmConfig == null) {
            return;
        }
        this.currentShardItem = shardItem;
        this.currentClickedItem = clickedItem;
        this.currentDisplayName = shardItem.getDisplayName();
        this.currentAmount = clickedItem.getAmount();
        this.currentPrice = shardItem.getPrice() * this.currentAmount;
        int rows = this.confirmConfig.getInt("confirm-menu.rows", 3);
        String titleConfig = this.confirmConfig.getString("confirm-menu.title", "&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05");
        if (titleConfig == null) {
            titleConfig = "&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05";
        }
        String title = ColorUtils.color(titleConfig);
        Inventory confirmInv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        HashSet<Integer> usedSlots = new HashSet<Integer>();
        for (String[] path : buttonPaths = new String[][]{{"confirm-menu.confirm-purchase.", "confirm"}, {"confirm-menu.decline-purchase.", "back"}}) {
            int slot;
            if (!this.confirmConfig.contains(path[0] + "slot") || (slot = this.confirmConfig.getInt(path[0] + "slot", -1)) < 0 || slot >= rows * 9) continue;
            usedSlots.add(slot);
        }
        int itemSlot = this.confirmConfig.getInt("confirm-menu.item-purchase.slot", 13);
        if (itemSlot >= 0 && itemSlot < rows * 9) {
            usedSlots.add(itemSlot);
        }
        if (this.fillEnabled && this.fillItem != null && this.fillSlots.length > 0) {
            this.setupFillItems(confirmInv, rows, usedSlots);
        }
        this.setupItemDisplay(confirmInv);
        this.setupButtons(confirmInv);
        player.openInventory(confirmInv);
    }

    private void setupFillItems(Inventory inv, int rows, Set<Integer> usedSlots) {
        int size = rows * 9;
        HashSet<Integer> fillSlotSet = new HashSet<Integer>();
        for (String slotRange : this.fillSlots) {
            try {
                if (slotRange.contains("-")) {
                    String[] rangeParts = slotRange.split("-");
                    int start = Integer.parseInt(rangeParts[0].trim());
                    int end = Integer.parseInt(rangeParts[1].trim());
                    for (int i = start; i <= end; ++i) {
                        if (i < 0 || i >= size || usedSlots.contains(i)) continue;
                        fillSlotSet.add(i);
                    }
                    continue;
                }
                int slot = Integer.parseInt(slotRange.trim());
                if (slot < 0 || slot >= size || usedSlots.contains(slot)) continue;
                fillSlotSet.add(slot);
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("ShardConfirmMenu", numberFormatException); }
        }
        Iterator iterator = fillSlotSet.iterator();
        while (iterator.hasNext()) {
            int slot = (Integer)iterator.next();
            inv.setItem(slot, this.fillItem.clone());
        }
    }

    private void setupItemDisplay(Inventory inv) {
        String path = "confirm-menu.item-purchase.";
        int slot = this.confirmConfig.getInt(path + "slot", 13);
        ItemStack displayItem = this.currentClickedItem.clone();
        String amountConfig = this.confirmConfig.getString(path + "amount", "1");
        int displayAmount = this.parseAmountPlaceholder(amountConfig);
        displayItem.setAmount(Math.max(1, Math.min(64, displayAmount)));
        ItemMeta meta = displayItem.getItemMeta();
        if (meta != null) {
            ArrayList<String> lore = new ArrayList<String>();
            List<String> configLore = this.confirmConfig.getStringList(path + "lore");
            for (String line : configLore) {
                String formattedLine = this.replacePlaceholders(line);
                lore.add(ColorUtils.color(formattedLine));
            }
            meta.setLore(lore);
            if (meta.getItemFlags().contains(ItemFlag.HIDE_ENCHANTS)) {
                meta.removeItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
            }
            displayItem.setItemMeta(meta);
        }
        inv.setItem(slot, displayItem);
    }

    private void setupButtons(Inventory inv) {
        this.setupButton(inv, "confirm-menu.confirm-purchase.");
        this.setupButton(inv, "confirm-menu.decline-purchase.");
    }

    private void setupButton(Inventory inv, String path) {
        ItemMeta meta;
        Material material;
        if (this.confirmConfig == null || !this.confirmConfig.contains(path + "material")) {
            return;
        }
        String materialName = this.confirmConfig.getString(path + "material");
        if (materialName == null || materialName.isEmpty()) {
            return;
        }
        materialName = this.replaceMaterialPlaceholder(materialName);
        int slot = this.confirmConfig.getInt(path + "slot", -1);
        if (slot == -1) {
            return;
        }
        String displayNameConfig = this.confirmConfig.getString(path + "displayname", "");
        String displayName = this.replacePlaceholders(displayNameConfig != null ? displayNameConfig : "");
        try {
            material = Material.valueOf((String)materialName.toUpperCase());
        }
        catch (IllegalArgumentException e) {
            return;
        }
        ItemStack button = new ItemStack(material);
        if (this.confirmConfig.contains(path + "amount")) {
            String amountConfig = this.confirmConfig.getString(path + "amount", "1");
            int buttonAmount = this.parseAmountPlaceholder(amountConfig);
            button.setAmount(Math.max(1, Math.min(64, buttonAmount)));
        }
        if ((meta = button.getItemMeta()) != null) {
            meta.setDisplayName(ColorUtils.color(displayName));
            ArrayList<String> lore = new ArrayList<String>();
            for (String line : this.confirmConfig.getStringList(path + "lore")) {
                String formattedLine = this.replacePlaceholders(line);
                lore.add(ColorUtils.color(formattedLine));
            }
            meta.setLore(lore);
            button.setItemMeta(meta);
        }
        inv.setItem(slot, button);
    }

    private String replacePlaceholders(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("%price%", String.valueOf(this.currentPrice)).replace("%clicked-item%", this.currentClickedItem != null ? this.currentClickedItem.getType().toString() : "AIR").replace("%clicked-name%", this.currentDisplayName).replace("%clicked-amount%", String.valueOf(this.currentAmount)).replace("%amount%", String.valueOf(this.currentAmount));
    }

    private String replaceMaterialPlaceholder(String materialName) {
        if (materialName.equals("%clicked-item%") && this.currentClickedItem != null) {
            return this.currentClickedItem.getType().toString();
        }
        return materialName;
    }

    private int parseAmountPlaceholder(String amountConfig) {
        if (amountConfig.equals("%clicked-amount%")) {
            return this.currentAmount;
        }
        try {
            return Integer.parseInt(amountConfig);
        }
        catch (NumberFormatException e) {
            return 1;
        }
    }

    public void updateAmount(int newAmount) {
        this.currentAmount = Math.max(1, newAmount);
        this.currentPrice = this.currentShardItem.getPrice() * this.currentAmount;
    }

    public int getCurrentAmount() {
        return this.currentAmount;
    }

    public int getCurrentPrice() {
        return this.currentPrice;
    }

    public String getTitle() {
        if (this.confirmConfig == null) {
            return ColorUtils.color("&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05");
        }
        String titleConfig = this.confirmConfig.getString("confirm-menu.title", "&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05");
        if (titleConfig == null) {
            titleConfig = "&8\u0299\u1d1c\u028f\u026a\u0274\u0262 \ua731\u029c\u1d00\u0280\u1d05";
        }
        return ColorUtils.color(titleConfig);
    }

    public void reloadConfig() {
        this.loadConfirmConfig();
    }

    public String getButtonAction(int slot) {
        return this.slotActions.get(slot);
    }
}

