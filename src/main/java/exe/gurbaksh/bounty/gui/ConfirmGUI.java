package exe.gurbaksh.bounty.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.bounty.Bounty;
import exe.gurbaksh.bounty.utils.MessageUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class ConfirmGUI
implements Listener {
    private final Bounty plugin;
    private final Player player;
    private Player target;
    private UUID targetUUID;
    private String targetName;
    private final double amount;
    private Inventory inventory;
    private static final Map<UUID, ConfirmGUI> openGUIs = new HashMap<UUID, ConfirmGUI>();

    private String formatAmountWithAbbreviation(double amount) {
        boolean abbreviationsEnabled = this.plugin.getConfig().getBoolean("economy.abbreviations.enabled", true);
        if (!abbreviationsEnabled) {
            return MessageUtils.formatAmount(amount);
        }
        List formats = this.plugin.getConfig().getStringList("economy.abbreviations.formats");
        if (amount >= 1.0E12 && formats.contains("T")) {
            return NumberFormatting.stringFormat("%.1fT", new Object[]{amount / 1.0E12});
        }
        if (amount >= 1.0E9 && formats.contains("B")) {
            return NumberFormatting.stringFormat("%.1fB", new Object[]{amount / 1.0E9});
        }
        if (amount >= 1000000.0 && formats.contains("M")) {
            return NumberFormatting.stringFormat("%.1fM", new Object[]{amount / 1000000.0});
        }
        if (amount >= 1000.0 && formats.contains("K")) {
            return NumberFormatting.stringFormat("%.1fK", new Object[]{amount / 1000.0});
        }
        return MessageUtils.formatAmount(amount);
    }

    public ConfirmGUI(Bounty plugin, Player player, Player target, double amount) {
        this.plugin = plugin;
        this.player = player;
        this.target = target;
        this.targetUUID = target.getUniqueId();
        this.targetName = target.getName();
        this.amount = amount;
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public ConfirmGUI(Bounty plugin, Player player, UUID targetUUID, double amount) {
        this.plugin = plugin;
        this.player = player;
        this.target = null;
        this.targetUUID = targetUUID;
        this.targetName = Bukkit.getOfflinePlayer((UUID)targetUUID).getName();
        if (this.targetName == null) {
            this.targetName = "Unknown";
        }
        this.amount = amount;
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void open() {
        String title = this.plugin.getConfigManager().getConfirmGuiConfig().getString("gui-confirm.titel", "&8\u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d \u0299\u1d0f\u1d1c\u0274\u1d1b\u028f");
        int rows = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.rows", 3);
        this.inventory = Bukkit.createInventory(null, (int)(rows * 9), (String)ColorUtils.color(title));
        int confirmSlot = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.items.confirm.slot", 15);
        this.inventory.setItem(confirmSlot, this.createConfirmItem());
        int cancelSlot = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.items.cancel.slot", 11);
        this.inventory.setItem(cancelSlot, this.createCancelItem());
        int playerSlot = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.items.player.slot", 13);
        this.inventory.setItem(playerSlot, this.createPlayerHead());
        this.player.openInventory(this.inventory);
        openGUIs.put(this.player.getUniqueId(), this);
    }

    private ItemStack createConfirmItem() {
        String path = "gui-confirm.items.confirm";
        Material material = Material.getMaterial((String)this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".material", "LIME_STAINED_GLASS_PANE"));
        if (material == null) {
            material = Material.LIME_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".name", "&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d")));
        String amountFormatted = this.formatAmountWithAbbreviation(this.amount);
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.plugin.getConfigManager().getConfirmGuiConfig().getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line.replace("%amount_format%", amountFormatted)));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCancelItem() {
        String path = "gui-confirm.items.cancel";
        Material material = Material.getMaterial((String)this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".material", "RED_STAINED_GLASS_PANE"));
        if (material == null) {
            material = Material.RED_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".name", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.plugin.getConfigManager().getConfirmGuiConfig().getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPlayerHead() {
        String path = "gui-confirm.items.player";
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta)head.getItemMeta();
        String amountFormatted = this.formatAmountWithAbbreviation(this.amount);
        String displayName;
        if (this.target != null) {
            meta.setOwningPlayer((OfflinePlayer)this.target);
            displayName = this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".name", "&#00fc88%target_name%");
            displayName = displayName.replace("%target_name%", this.target.getName());
            meta.setDisplayName(ColorUtils.color(displayName));
        } else {
            displayName = this.plugin.getConfigManager().getConfirmGuiConfig().getString(path + ".name", "&#00fc88%target_name%");
            displayName = displayName.replace("%target_name%", this.targetName);
            meta.setDisplayName(ColorUtils.color(displayName));
            meta.setOwningPlayer(Bukkit.getOfflinePlayer((UUID)this.targetUUID));
        }
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.plugin.getConfigManager().getConfirmGuiConfig().getStringList(path + ".lore")) {
            String formattedLine = line.replace("%amount_format%", amountFormatted);
            lore.add(ColorUtils.color(formattedLine));
        }
        meta.setLore(lore);
        head.setItemMeta((ItemMeta)meta);
        return head;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player clickedPlayer = (Player)humanEntity;
        ConfirmGUI gui = openGUIs.get(clickedPlayer.getUniqueId());
        if (gui == null) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        int confirmSlot = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.items.confirm.slot", 15);
        int cancelSlot = this.plugin.getConfigManager().getConfirmGuiConfig().getInt("gui-confirm.items.cancel.slot", 11);
        if (event.getSlot() == confirmSlot) {
            Player bountySetter = gui.player;
            double bountyAmount = gui.amount;
            UUID finalTargetUUID = gui.targetUUID;
            String finalTargetName = gui.targetName;
            if (!this.plugin.getEconomy().has((OfflinePlayer)bountySetter, bountyAmount)) {
                MessageUtils.sendMessage(bountySetter, this.plugin.getConfigManager().getMessage("not-enough-balance"));
                bountySetter.closeInventory();
                return;
            }
            if (!this.plugin.getEconomy().withdrawPlayer((OfflinePlayer)bountySetter, bountyAmount).transactionSuccess()) {
                MessageUtils.sendMessage(bountySetter, this.plugin.getConfigManager().getMessage("not-enough-balance"));
                bountySetter.closeInventory();
                return;
            }
            this.plugin.getBountyManager().addBounty(finalTargetUUID, finalTargetName, bountySetter.getUniqueId(), bountyAmount).thenAccept(success -> {
                if (success.booleanValue()) {
                    String msg = this.plugin.getConfigManager().getMessage("bounty-added").replace("%amount_format%", this.formatAmountWithAbbreviation(bountyAmount)).replace("%target_name%", finalTargetName);
                    MessageUtils.sendMessage(bountySetter, msg);
                    MessageUtils.sendActionBar(bountySetter, this.plugin.getConfigManager().getActionBar("bounty-added").replace("%amount_format%", this.formatAmountWithAbbreviation(bountyAmount)).replace("%target_name%", finalTargetName));
                    this.plugin.getSoundManager().playSound(bountySetter, "bounty-added");
                    Player onlineTarget = Bukkit.getPlayer((UUID)finalTargetUUID);
                    if (onlineTarget != null && onlineTarget.isOnline()) {
                        String targetMsg = this.plugin.getConfigManager().getMessage("bounty-added-on-you").replace("%amount_format%", this.formatAmountWithAbbreviation(bountyAmount)).replace("%user_name%", bountySetter.getName());
                        MessageUtils.sendMessage(onlineTarget, targetMsg);
                        MessageUtils.sendActionBar(onlineTarget, this.plugin.getConfigManager().getActionBar("bounty-added-on-you").replace("%amount_format%", this.formatAmountWithAbbreviation(bountyAmount)).replace("%user_name%", bountySetter.getName()));
                    }
                }
            });
            bountySetter.closeInventory();
            this.plugin.getSoundManager().playSound(bountySetter, "gui-click");
        } else if (event.getSlot() == cancelSlot) {
            gui.player.closeInventory();
            this.plugin.getSoundManager().playSound(gui.player, "gui-click");
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        openGUIs.remove(event.getPlayer().getUniqueId());
    }
}

