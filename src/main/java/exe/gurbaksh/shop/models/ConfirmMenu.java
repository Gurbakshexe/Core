package exe.gurbaksh.shop.models;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shop.Shop;
import exe.gurbaksh.shop.models.ShopItem;
import exe.gurbaksh.shop.utils.EconomyManager;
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

public class ConfirmMenu {
    private final FeatureModule plugin;
    private FileConfiguration confirmConfig;
    private File confirmFile;
    private final Map<Integer, String> slotActions = new HashMap<Integer, String>();
    private EconomyManager economyManager;
    private ShopItem currentShopItem;
    private ItemStack currentClickedItem;
    private String currentClickedName;
    private int currentClickedAmount;
    private int currentAmount;
    private double currentPrice;
    private boolean fillEnabled = false;
    private ItemStack fillItem = null;
    private String[] fillSlots = new String[0];
    private static final Map<Material, Integer> CUSTOM_MAX_STACK = new HashMap<Material, Integer>();
    private static final Set<Material> NON_STACKABLE_ITEMS;

    private int getMaxStackForItem(Material material) {
        if (CUSTOM_MAX_STACK.containsKey(material)) {
            return CUSTOM_MAX_STACK.get(material);
        }
        if (NON_STACKABLE_ITEMS.contains(material)) {
            return 1;
        }
        return material.getMaxStackSize();
    }

    public ConfirmMenu(FeatureModule plugin) {
        this.plugin = plugin;
        if (plugin instanceof Shop) {
            this.economyManager = ((Shop)plugin).getEconomyManager();
        }
        this.loadConfirmConfig();
    }

    private void loadConfirmConfig() {
        block12: {
            try {
                String slotsConfig;
                File guiFolder = new File(this.plugin.getDataFolder(), "gui");
                if (!guiFolder.exists()) {
                    guiFolder.mkdirs();
                }
                this.confirmFile = new File(guiFolder, "buy.yml");
                if (!this.confirmFile.exists()) {
                    try {
                        this.plugin.saveResource("gui/buy.yml", false);
                    }
                    catch (IllegalArgumentException e) {
                        this.createDefaultBuyConfig();
                    }
                    catch (Exception e) {
                        this.createDefaultBuyConfig();
                    }
                }
                this.confirmConfig = YamlConfiguration.loadConfiguration((File)this.confirmFile);
                this.loadSlotActions();
                if (!this.confirmConfig.contains("fill")) break block12;
                this.fillEnabled = this.confirmConfig.getBoolean("fill.enabled", false);
                if (!this.fillEnabled) break block12;
                String materialName = this.confirmConfig.getString("fill.material", "BLACK_STAINED_GLASS_PANE");
                Material fillMaterial = Material.BLACK_STAINED_GLASS_PANE;
                try {
                    fillMaterial = Material.valueOf((String)materialName.toUpperCase());
                }
                catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("ConfirmMenu", illegalArgumentException); }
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
                CoreLog.error("ConfirmMenu", e);
                this.confirmConfig = new YamlConfiguration();
            }
        }
    }

    private void loadSlotActions() {
        String[][] buttonConfigs;
        this.slotActions.clear();
        for (String[] config : buttonConfigs = new String[][]{{"confirm-menu.confirm-purchase.", "confirm"}, {"confirm-menu.decline-purchase.", "back"}, {"confirm-menu.add1.", "add1"}, {"confirm-menu.add10.", "add10"}, {"confirm-menu.add64.", "add64"}, {"confirm-menu.remove1.", "remove1"}, {"confirm-menu.remove10.", "remove10"}, {"confirm-menu.remove64.", "remove64"}}) {
            int slot;
            String path = config[0];
            String action = config[1];
            if (!this.confirmConfig.contains(path + "slot") || (slot = this.confirmConfig.getInt(path + "slot", -1)) == -1) continue;
            this.slotActions.put(slot, action);
        }
    }

    private void createDefaultBuyConfig() {
        try {
            YamlConfiguration defaultConfig = new YamlConfiguration();
            String defaultContent = "# Placeholder for buy.yml\n# - %price% - Price of the item\n# - %clicked-item% - The item you clicked to buy\n# - %clicked-name% - The displayname of the item you clicked to buy\n# - %clicked-amount% - The amount of the item you clicked to buy\n# - %amount% - The amount you want to buy\n# - %item-name% - The readable name of the item\n\n#Fill-Material Settings\nfill:\n  enabled: false\n  material: \"BLACK_STAINED_GLASS_PANE\"\n  display-name:\n  sound: \"ENTITY_VILLAGER_NO\"\n  slots: \"1\"\n\nconfirm-menu:\n  rows: 3\n  title: \"&8\u0299\u1d1c\u028f\u026a\u0274\u0262\"\n  confirm-purchase:\n    slot: 23\n    material: LIME_STAINED_GLASS_PANE\n    displayname: '&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d'\n    lore:\n      - '&fClick to buy'\n  decline-purchase:\n    displayname: '&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f'\n    slot: 21\n    material: RED_STAINED_GLASS_PANE\n    lore:\n      - '&fClick to cancel'\n  item-purchase:\n    material: '%clicked-item%'\n    slot: 13\n    amount: '%clicked-amount%'\n    lore:\n      - '&fAmount: &a%amount%'\n      - '&fPrice: &a%price%'\n  add1:\n    slot: 15\n    amount: 1\n    action: add1\n    displayname: '&a+1'\n    material: LIME_STAINED_GLASS_PANE\n  add10:\n    action: add10\n    slot: 16\n    material: LIME_STAINED_GLASS_PANE\n    displayname: '&a+10'\n    amount: 10\n  add64:\n    displayname: '&a+64'\n    material: LIME_STAINED_GLASS_PANE\n    action: add64\n    slot: 17\n    amount: 64\n  remove1:\n    slot: 11\n    action: remove1\n    displayname: '&c-1'\n    amount: 1\n    material: RED_STAINED_GLASS_PANE\n  remove10:\n    material: RED_STAINED_GLASS_PANE\n    slot: 10\n    action: remove10\n    amount: 10\n    displayname: '&c-10'\n  remove64:\n    displayname: '&c-64'\n    material: RED_STAINED_GLASS_PANE\n    slot: 9\n    action: remove64\n    amount: 64";
            defaultConfig.loadFromString(defaultContent);
            defaultConfig.save(this.confirmFile);
        }
        catch (Exception e) {
            CoreLog.error("ConfirmMenu", e);
        }
    }

    public void openConfirmMenu(Player player, ShopItem shopItem, ItemStack clickedItem) {
        if (clickedItem == null) {
            return;
        }
        if (this.confirmConfig == null) {
            return;
        }
        this.currentShopItem = shopItem;
        this.currentClickedItem = clickedItem;
        this.currentClickedName = this.getItemDisplayName(clickedItem);
        this.currentClickedAmount = clickedItem.getAmount();
        this.currentAmount = clickedItem.getAmount();
        this.currentPrice = shopItem.getPrice() * (double)this.currentAmount;
        int rows = this.confirmConfig.getInt("confirm-menu.rows", 3);
        String titleConfig = this.confirmConfig.getString("confirm-menu.title", "&8\u0299\u1d1c\u028f\u026a\u0274\u0262");
        if (titleConfig == null) {
            titleConfig = "&8\u0299\u1d1c\u028f\u026a\u0274\u0262";
        }
        String title = ColorUtils.color(titleConfig);
        Inventory confirmInv = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        HashSet<Integer> usedSlots = new HashSet<Integer>();
        boolean showAmountButtons = this.getMaxStackForItem(shopItem.getMaterial()) > 1;
        String[][] buttonPaths = showAmountButtons ? new String[][]{{"confirm-menu.confirm-purchase.", "confirm"}, {"confirm-menu.decline-purchase.", "back"}, {"confirm-menu.add1.", "add1"}, {"confirm-menu.add10.", "add10"}, {"confirm-menu.add64.", "add64"}, {"confirm-menu.remove1.", "remove1"}, {"confirm-menu.remove10.", "remove10"}, {"confirm-menu.remove64.", "remove64"}} : new String[][]{{"confirm-menu.confirm-purchase.", "confirm"}, {"confirm-menu.decline-purchase.", "back"}};
        for (String[] path : buttonPaths) {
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
        this.setupButtons(confirmInv, showAmountButtons);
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
            catch (NumberFormatException numberFormatException) { CoreLog.debug("ConfirmMenu", numberFormatException); }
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
        int maxStack = this.getMaxStackForItem(this.currentShopItem.getMaterial());
        displayAmount = Math.min(displayAmount, maxStack);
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

    private void setupButtons(Inventory inv, boolean showAmountButtons) {
        this.setupButton(inv, "confirm-menu.confirm-purchase.");
        this.setupButton(inv, "confirm-menu.decline-purchase.");
        if (showAmountButtons) {
            this.setupButton(inv, "confirm-menu.add1.");
            this.setupButton(inv, "confirm-menu.add10.");
            this.setupButton(inv, "confirm-menu.add64.");
            this.setupButton(inv, "confirm-menu.remove1.");
            this.setupButton(inv, "confirm-menu.remove10.");
            this.setupButton(inv, "confirm-menu.remove64.");
        }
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
            int maxStack = this.getMaxStackForItem(this.currentShopItem.getMaterial());
            buttonAmount = Math.min(buttonAmount, maxStack);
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
        String localizedItemName = "";
        if (this.currentClickedItem != null) {
            localizedItemName = this.getLocalizedItemName(this.currentClickedItem);
        }
        return text.replace("%price%", this.formatPrice(this.currentPrice)).replace("%clicked-item%", this.currentClickedItem != null ? this.currentClickedItem.getType().toString() : "AIR").replace("%clicked-name%", this.currentClickedName).replace("%clicked-amount%", String.valueOf(this.currentClickedAmount)).replace("%amount%", String.valueOf(this.currentAmount)).replace("%item-name%", localizedItemName);
    }

    private String getLocalizedItemName(ItemStack item) {
        if (item == null) {
            return "";
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        return this.materialToReadableName(item.getType().toString());
    }

    private String replaceMaterialPlaceholder(String materialName) {
        if (materialName.equals("%clicked-item%") && this.currentClickedItem != null) {
            return this.currentClickedItem.getType().toString();
        }
        return materialName;
    }

    private int parseAmountPlaceholder(String amountConfig) {
        if (amountConfig.equals("%clicked-amount%")) {
            return this.currentClickedAmount;
        }
        try {
            return Integer.parseInt(amountConfig);
        }
        catch (NumberFormatException e) {
            return 1;
        }
    }

    private String getItemDisplayName(ItemStack item) {
        if (item == null) {
            return "Unknown";
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        return this.materialToReadableName(item.getType().toString());
    }

    private String materialToReadableName(String materialName) {
        if (materialName == null) {
            return "";
        }
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.length() <= 0) continue;
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return result.toString().trim();
    }

    private String formatPrice(double price) {
        if (this.economyManager != null) {
            Shop shop;
            if (this.plugin instanceof Shop && (shop = (Shop)this.plugin).getEconomy() != null && shop.isEconomyEnabled()) {
                return this.economyManager.formatMoneyWithCurrency(price, shop.getEconomy().currencyNamePlural());
            }
            return this.economyManager.formatMoneyWithCurrency(price, "$");
        }
        return NumberFormatting.stringFormat("%,.2f", new Object[]{price});
    }

    public void updateAmount(int newAmount, ShopItem shopItem) {
        int maxStack = this.getMaxStackForItem(shopItem.getMaterial());
        this.currentAmount = Math.max(1, Math.min(newAmount, maxStack));
        this.currentPrice = shopItem.getPrice() * (double)this.currentAmount;
    }

    public int getCurrentAmount() {
        return this.currentAmount;
    }

    public double getCurrentPrice() {
        return this.currentPrice;
    }

    public String getTitle() {
        if (this.confirmConfig == null) {
            return ColorUtils.color("&8\u0299\u1d1c\u028f\u026a\u0274\u0262");
        }
        String titleConfig = this.confirmConfig.getString("confirm-menu.title", "&8\u0299\u1d1c\u028f\u026a\u0274\u0262");
        if (titleConfig == null) {
            titleConfig = "&8\u0299\u1d1c\u028f\u026a\u0274\u0262";
        }
        return ColorUtils.color(titleConfig);
    }

    public void reloadConfig() {
        this.loadConfirmConfig();
    }

    public String getButtonAction(int slot) {
        return this.slotActions.get(slot);
    }

    public void setEconomyManager(EconomyManager economyManager) {
        this.economyManager = economyManager;
    }

    static {
        CUSTOM_MAX_STACK.put(Material.ENDER_PEARL, 16);
        CUSTOM_MAX_STACK.put(Material.TOTEM_OF_UNDYING, 1);
        NON_STACKABLE_ITEMS = new HashSet<Material>();
        NON_STACKABLE_ITEMS.add(Material.LEATHER_HELMET);
        NON_STACKABLE_ITEMS.add(Material.LEATHER_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.LEATHER_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.LEATHER_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.CHAINMAIL_HELMET);
        NON_STACKABLE_ITEMS.add(Material.CHAINMAIL_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.CHAINMAIL_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.CHAINMAIL_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.IRON_HELMET);
        NON_STACKABLE_ITEMS.add(Material.IRON_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.IRON_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.IRON_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_HELMET);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_HELMET);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_HELMET);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_CHESTPLATE);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_LEGGINGS);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_BOOTS);
        NON_STACKABLE_ITEMS.add(Material.WOODEN_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.WOODEN_AXE);
        NON_STACKABLE_ITEMS.add(Material.WOODEN_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.WOODEN_HOE);
        NON_STACKABLE_ITEMS.add(Material.WOODEN_SWORD);
        NON_STACKABLE_ITEMS.add(Material.STONE_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.STONE_AXE);
        NON_STACKABLE_ITEMS.add(Material.STONE_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.STONE_HOE);
        NON_STACKABLE_ITEMS.add(Material.STONE_SWORD);
        NON_STACKABLE_ITEMS.add(Material.IRON_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.IRON_AXE);
        NON_STACKABLE_ITEMS.add(Material.IRON_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.IRON_HOE);
        NON_STACKABLE_ITEMS.add(Material.IRON_SWORD);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_AXE);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_HOE);
        NON_STACKABLE_ITEMS.add(Material.GOLDEN_SWORD);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_AXE);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_HOE);
        NON_STACKABLE_ITEMS.add(Material.DIAMOND_SWORD);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_PICKAXE);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_AXE);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_SHOVEL);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_HOE);
        NON_STACKABLE_ITEMS.add(Material.NETHERITE_SWORD);
        NON_STACKABLE_ITEMS.add(Material.SHIELD);
        NON_STACKABLE_ITEMS.add(Material.BOW);
        NON_STACKABLE_ITEMS.add(Material.CROSSBOW);
        NON_STACKABLE_ITEMS.add(Material.TRIDENT);
        NON_STACKABLE_ITEMS.add(Material.FISHING_ROD);
        NON_STACKABLE_ITEMS.add(Material.CARROT_ON_A_STICK);
        NON_STACKABLE_ITEMS.add(Material.WARPED_FUNGUS_ON_A_STICK);
        NON_STACKABLE_ITEMS.add(Material.SHEARS);
        NON_STACKABLE_ITEMS.add(Material.FLINT_AND_STEEL);
        NON_STACKABLE_ITEMS.add(Material.BRUSH);
        NON_STACKABLE_ITEMS.add(Material.SPYGLASS);
        NON_STACKABLE_ITEMS.add(Material.MACE);
        NON_STACKABLE_ITEMS.add(Material.ELYTRA);
        NON_STACKABLE_ITEMS.add(Material.TURTLE_HELMET);
    }
}

