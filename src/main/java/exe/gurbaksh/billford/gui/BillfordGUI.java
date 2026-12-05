package exe.gurbaksh.billford.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.billford.Billford;
import exe.gurbaksh.billford.manager.CooldownManager;
import exe.gurbaksh.billford.manager.PresetManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class BillfordGUI
implements Listener {
    private final Billford plugin;
    private final Player player;
    private Inventory inventory;
    private final PresetManager presetManager;
    private final CooldownManager cooldownManager;

    public BillfordGUI(Billford plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.presetManager = plugin.getPresetManager();
        this.cooldownManager = plugin.getCooldownManager();
    }

    public void open() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        String title = guiConfig.getString("billford-gui.title", "&8\u0299\u026a\u029f\u029f\ua730\u1d0f\u0280\u1d05");
        int rows = guiConfig.getInt("billford-gui.rows", 6);
        title = ColorUtils.color(title);
        this.inventory = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        this.setupGUI();
        this.player.openInventory(this.inventory);
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this.plugin);
    }

    private void setupGUI() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        boolean fillerEnabled = guiConfig.getBoolean("billford-gui.filler.enabled", true);
        if (fillerEnabled) {
            String fillerMaterial = guiConfig.getString("billford-gui.filler.material", "GRAY_STAINED_GLASS_PANE");
            List fillerSlots = guiConfig.getIntegerList("billford-gui.filler.slot");
            String displayName = guiConfig.getString("billford-gui.filler.displayname", "&7 ");
            List lore = guiConfig.getStringList("billford-gui.filler.lore");
            ItemStack filler = this.createItem(fillerMaterial, displayName, lore);
            Iterator iterator = fillerSlots.iterator();
            while (iterator.hasNext()) {
                int slot = (Integer)iterator.next();
                if (slot >= this.inventory.getSize()) continue;
                this.inventory.setItem(slot, filler);
            }
        }
        this.setupTradeConfirmItem();
        this.setupRequiredItem();
        this.setupTradeResultItem();
        this.setupInfoBook();
    }

    private void setupTradeConfirmItem() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        String path = "Items.trade-confirm-item";
        String material = guiConfig.getString(path + ".material", "HOPPER");
        String displayName = guiConfig.getString(path + ".displayname", "&8\u1d1b\u0280\u1d00\u1d05\u1d07");
        List lore = guiConfig.getStringList(path + ".lore");
        int slot = guiConfig.getInt(path + ".slot", 23);
        ItemStack item = this.createItem(material, displayName, lore);
        this.inventory.setItem(slot, item);
    }

    private void setupRequiredItem() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        String path = "Items.required-item";
        String requiredMaterial = this.presetManager.getRequiredItem();
        int requiredAmount = this.presetManager.getRequiredAmount();
        String displayName = guiConfig.getString(path + ".displayname", "%required_item_displayname%");
        int slot = guiConfig.getInt(path + ".slot", 10);
        String formattedMaterialName = this.formatMaterialName(requiredMaterial);
        String displayWithAmount = requiredAmount + "x " + formattedMaterialName;
        displayName = displayName.replace("%required_item_displayname%", displayWithAmount);
        displayName = ColorUtils.color(displayName);
        ItemStack item = this.createItem(requiredMaterial, displayName, null);
        item.setAmount(Math.min(requiredAmount, 64));
        ItemMeta meta = item.getItemMeta();
        ArrayList lore = new ArrayList();
        meta.setLore(lore);
        item.setItemMeta(meta);
        this.inventory.setItem(slot, item);
    }

    private void setupTradeResultItem() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        String path = "Items.trade-result";
        String tradeMaterial = this.presetManager.getTradeItem();
        int tradeAmount = this.presetManager.getTradeAmount();
        String displayName = guiConfig.getString(path + ".displayname", "%trade_result_displayname%");
        int slot = guiConfig.getInt(path + ".slot", 25);
        Object formattedMaterialName = this.formatMaterialName(tradeMaterial);
        if (tradeAmount > 1) {
            formattedMaterialName = tradeAmount + "x " + (String)formattedMaterialName;
        }
        displayName = displayName.replace("%trade_result_displayname%", (CharSequence)formattedMaterialName);
        displayName = ColorUtils.color(displayName);
        ItemStack item = this.createItem(tradeMaterial, displayName, null);
        item.setAmount(Math.min(tradeAmount, 64));
        this.inventory.setItem(slot, item);
    }

    private void setupInfoBook() {
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        String path = "Items.info-book";
        String material = guiConfig.getString(path + ".material", "BOOK");
        String displayName = guiConfig.getString(path + ".displayname", "&aBillford Trade");
        int slot = guiConfig.getInt(path + ".slot", 49);
        ArrayList<String> lore = new ArrayList<String>(guiConfig.getStringList(path + ".lore"));
        int tradeAmount = this.presetManager.getTradeAmount();
        String tradeItemStr = (String)(tradeAmount > 1 ? tradeAmount + "x " : "") + this.formatMaterialName(this.presetManager.getTradeItem());
        for (int i = 0; i < lore.size(); ++i) {
            String line = (String)lore.get(i);
            line = line.replace("%required_item%", this.presetManager.getRequiredAmount() + "x " + this.formatMaterialName(this.presetManager.getRequiredItem()));
            line = line.replace("%item%", tradeItemStr);
            line = ColorUtils.color(line);
            lore.set(i, line);
        }
        ItemStack item = this.createItem(material, displayName, lore);
        this.inventory.setItem(slot, item);
    }

    private ItemStack createItem(String materialName, String displayName, List<String> lore) {
        Material material;
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.STONE;
        }
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (displayName != null) {
            displayName = ColorUtils.color(displayName);
            meta.setDisplayName(displayName);
        }
        if (lore != null && !lore.isEmpty()) {
            ArrayList<String> formattedLore = new ArrayList<String>();
            for (String line : lore) {
                formattedLore.add(ColorUtils.color(line));
            }
            meta.setLore(formattedLore);
        }
        item.setItemMeta(meta);
        return item;
    }

    private String formatMaterialName(String material) {
        String[] words = material.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();
        for (String word : words) {
            formatted.append(word.substring(0, 1).toUpperCase()).append(word.substring(1)).append(" ");
        }
        return formatted.toString().trim();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        event.setCancelled(true);
        Player p = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        FileConfiguration guiConfig = this.plugin.getGuiConfig();
        int tradeSlot = guiConfig.getInt("Items.trade-confirm-item.slot", 23);
        if (slot == tradeSlot) {
            this.playSound(p, "click");
            this.performTrade(p);
        }
    }

    private void playSound(Player player, String soundType) {
        String soundPath = this.plugin.getConfig().getString("sounds." + soundType + ".sound");
        if (soundPath == null) {
            return;
        }
        try {
            player.playSound(player.getLocation(), soundPath, 1.0f, 1.0f);
        }
        catch (Exception exception) { CoreLog.warn("BillfordGUI", exception); }
    }

    private void performTrade(Player player) {
        if (!player.hasPermission("billford.bypass") && this.cooldownManager.isOnCooldown(player)) {
            int remaining = this.cooldownManager.getRemainingCooldown(player);
            String msg = this.plugin.getConfig().getString("messages.cooldown", "&cPlease wait %time% seconds!");
            msg = msg.replace("%time%", String.valueOf(remaining));
            msg = ColorUtils.color(msg);
            player.sendMessage(msg);
            this.playSound(player, "error");
            return;
        }
        String requiredItem = this.presetManager.getRequiredItem();
        int requiredAmount = this.presetManager.getRequiredAmount();
        String tradeItem = this.presetManager.getTradeItem();
        int tradeAmount = this.presetManager.getTradeAmount();
        int hasAmount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.getType().toString().equals(requiredItem)) continue;
            hasAmount += item.getAmount();
        }
        if (hasAmount < requiredAmount) {
            String msg = this.plugin.getConfig().getString("messages.no-required-items", "&cYou dont have the required items to trade!");
            msg = ColorUtils.color(msg);
            player.sendMessage(msg);
            this.playSound(player, "error");
            return;
        }
        int toRemove = requiredAmount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.getType().toString().equals(requiredItem) || toRemove <= 0) continue;
            int amount = item.getAmount();
            if (amount <= toRemove) {
                toRemove -= amount;
                item.setAmount(0);
                continue;
            }
            item.setAmount(amount - toRemove);
            toRemove = 0;
        }
        ItemStack result = new ItemStack(Material.valueOf((String)tradeItem), tradeAmount);
        int freeSlots = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) continue;
            ++freeSlots;
        }
        int neededSlots = (int)Math.ceil((double)tradeAmount / 64.0);
        if (freeSlots < neededSlots) {
            String msg = this.plugin.getConfig().getString("messages.inventory-full", "&cYour inventory is full!");
            msg = ColorUtils.color(msg);
            player.sendMessage(msg);
            player.getInventory().addItem(new ItemStack[]{new ItemStack(Material.valueOf((String)requiredItem), requiredAmount)});
            this.playSound(player, "error");
            return;
        }
        player.getInventory().addItem(new ItemStack[]{result});
        if (!player.hasPermission("billford.bypass")) {
            this.cooldownManager.setCooldown(player);
        }
        String successMsg = this.plugin.getConfig().getString("messages.trade-success", "&fYou have successfully traded your items for &#7afc00%trade_item%&f!");
        String tradeItemStr = (String)(tradeAmount > 1 ? tradeAmount + "x " : "") + this.formatMaterialName(tradeItem);
        successMsg = successMsg.replace("%trade_item%", tradeItemStr);
        successMsg = ColorUtils.color(successMsg);
        player.sendMessage(successMsg);
        this.playSound(player, "trade-success");
        player.closeInventory();
        this.plugin.getServer().getGlobalRegionScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> new BillfordGUI(this.plugin, player).open(), 2L);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().equals((Object)this.inventory)) {
            InventoryClickEvent.getHandlerList().unregister((Listener)this);
            InventoryCloseEvent.getHandlerList().unregister((Listener)this);
        }
    }
}

