package exe.gurbaksh.paycore.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.paycore.Manager.LangManager;
import exe.gurbaksh.paycore.Manager.MoneyManager;
import exe.gurbaksh.paycore.Manager.SoundManager;
import exe.gurbaksh.paycore.Paycore;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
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

public class PayConfirmGUI
implements Listener {
    private final Paycore plugin;
    private final MoneyManager moneyManager;
    private final LangManager langManager;
    private final SoundManager soundManager;
    private FileConfiguration guiConfig;
    private File guiFile;
    private final Map<UUID, PaymentRequest> pendingPayments;

    public PayConfirmGUI(Paycore plugin, MoneyManager moneyManager, LangManager langManager, SoundManager soundManager) {
        this.plugin = plugin;
        this.moneyManager = moneyManager;
        this.langManager = langManager;
        this.soundManager = soundManager;
        this.pendingPayments = new ConcurrentHashMap<UUID, PaymentRequest>();
        this.loadGuiConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private void loadGuiConfig() {
        this.guiFile = new File(this.plugin.getDataFolder(), "gui/pay-confirm.yml");
        if (!this.guiFile.exists()) {
            this.guiFile.getParentFile().mkdirs();
            this.plugin.saveResource("gui/pay-confirm.yml", false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration((File)this.guiFile);
    }

    public void reloadConfig() {
        this.loadGuiConfig();
    }

    public void openConfirmGUI(Player sender, OfflinePlayer target, double amount) {
        int rows = this.guiConfig.getInt("pay-confirm-gui.rows", 3);
        String title = this.guiConfig.getString("pay-confirm-gui.title", "&8\u1d18\u1d00\u028f\u1d0d\u1d07\u0274\u1d1b \u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d");
        Inventory gui = Bukkit.createInventory(null, (int)(rows * 9), (String)ColorUtils.color(title));
        String formattedAmount = this.moneyManager.format(amount);
        int confirmSlot = this.guiConfig.getInt("pay-confirm-gui.confirm-del.slot", 15);
        String confirmMaterial = this.guiConfig.getString("pay-confirm-gui.confirm-del.material", "LIME_STAINED_GLASS_PANE");
        String confirmDisplayName = this.guiConfig.getString("pay-confirm-gui.confirm-del.displayname", "&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
        List confirmLore = this.guiConfig.getStringList("pay-confirm-gui.confirm-del.lore");
        ItemStack confirmItem = this.createItem(confirmMaterial, confirmDisplayName, confirmLore, formattedAmount, target.getName(), amount);
        gui.setItem(confirmSlot, confirmItem);
        int infoSlot = this.guiConfig.getInt("pay-confirm-gui.info.slot", 13);
        String infoMaterial = this.guiConfig.getString("pay-confirm-gui.info.material", "PLAYER_HEAD");
        String infoDisplayName = this.guiConfig.getString("pay-confirm-gui.info.displayname", "&#00A0FC%target_player%");
        List infoLore = this.guiConfig.getStringList("pay-confirm-gui.info.lore");
        ItemStack infoItem = this.createInfoItem(target, infoMaterial, infoDisplayName, infoLore, formattedAmount);
        gui.setItem(infoSlot, infoItem);
        int declineSlot = this.guiConfig.getInt("pay-confirm-gui.decline-del.slot", 11);
        String declineMaterial = this.guiConfig.getString("pay-confirm-gui.decline-del.material", "RED_STAINED_GLASS_PANE");
        String declineDisplayName = this.guiConfig.getString("pay-confirm-gui.decline-del.displayname", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07");
        List declineLore = this.guiConfig.getStringList("pay-confirm-gui.decline-del.lore");
        ItemStack declineItem = this.createItem(declineMaterial, declineDisplayName, declineLore, formattedAmount, target.getName(), amount);
        gui.setItem(declineSlot, declineItem);
        this.pendingPayments.put(sender.getUniqueId(), new PaymentRequest(target, amount));
        sender.openInventory(gui);
    }

    private ItemStack createItem(String materialName, String displayName, List<String> lore, String formattedAmount, String targetName, double amount) {
        ItemStack item;
        ItemMeta meta;
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.LIME_STAINED_GLASS_PANE;
        }
        if ((meta = (item = new ItemStack(material)).getItemMeta()) != null) {
            displayName = displayName.replace("%money_amount%", formattedAmount).replace("%target_player%", targetName);
            meta.setDisplayName(ColorUtils.color(displayName));
            ArrayList<String> coloredLore = new ArrayList<String>();
            for (String line : lore) {
                line = line.replace("%money_amount%", formattedAmount).replace("%target_player%", targetName).replace("%amount%", String.valueOf(amount));
                coloredLore.add(ColorUtils.color(line));
            }
            meta.setLore(coloredLore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createInfoItem(OfflinePlayer target, String materialName, String displayName, List<String> lore, String formattedAmount) {
        ItemStack item;
        if (materialName.equalsIgnoreCase("PLAYER_HEAD")) {
            item = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta)item.getItemMeta();
            if (meta != null) {
                if (target.isOnline() && target.getPlayer() != null) {
                    meta.setOwningPlayer((OfflinePlayer)target.getPlayer());
                } else {
                    meta.setOwningPlayer(target);
                }
                displayName = displayName.replace("%money_amount%", formattedAmount).replace("%target_player%", target.getName());
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : lore) {
                    line = line.replace("%money_amount%", formattedAmount).replace("%target_player%", target.getName());
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
                item.setItemMeta((ItemMeta)meta);
            }
        } else {
            ItemMeta meta;
            Material material = Material.getMaterial((String)materialName);
            if (material == null) {
                material = Material.PLAYER_HEAD;
            }
            if ((meta = (item = new ItemStack(material)).getItemMeta()) != null) {
                displayName = displayName.replace("%money_amount%", formattedAmount).replace("%target_player%", target.getName());
                meta.setDisplayName(ColorUtils.color(displayName));
                ArrayList<String> coloredLore = new ArrayList<String>();
                for (String line : lore) {
                    line = line.replace("%money_amount%", formattedAmount).replace("%target_player%", target.getName());
                    coloredLore.add(ColorUtils.color(line));
                }
                meta.setLore(coloredLore);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String configTitle;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        String title = event.getView().getTitle();
        if (!title.equals(configTitle = ColorUtils.color(this.guiConfig.getString("pay-confirm-gui.title", "&8\u1d18\u1d00\u028f\u1d0d\u1d07\u0274\u1d1b \u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d")))) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        PaymentRequest request = this.pendingPayments.get(player.getUniqueId());
        if (request == null) {
            player.closeInventory();
            return;
        }
        int confirmSlot = this.guiConfig.getInt("pay-confirm-gui.confirm-del.slot", 15);
        int declineSlot = this.guiConfig.getInt("pay-confirm-gui.decline-del.slot", 11);
        int infoSlot = this.guiConfig.getInt("pay-confirm-gui.info.slot", 13);
        if (slot == confirmSlot) {
            this.executePayment(player, request.getTarget(), request.getAmount());
            this.pendingPayments.remove(player.getUniqueId());
            player.closeInventory();
        } else if (slot == declineSlot) {
            this.soundManager.playClickSound(player);
            this.pendingPayments.remove(player.getUniqueId());
            player.closeInventory();
        } else if (slot == infoSlot) {
            this.soundManager.playClickSound(player);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        String configTitle;
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        String title = event.getView().getTitle();
        if (title.equals(configTitle = ColorUtils.color(this.guiConfig.getString("pay-confirm-gui.title", "&8\u1d18\u1d00\u028f\u1d0d\u1d07\u0274\u1d1b \u1d04\u1d0f\u0274\ua730\u026a\u0280\u1d0d")))) {
            Player player = (Player)event.getPlayer();
            this.pendingPayments.remove(player.getUniqueId());
        }
    }

    private void executePayment(Player sender, OfflinePlayer target, double amount) {
        if (target == null) {
            sender.sendMessage(this.langManager.getPlayerNotFound());
            return;
        }
        if (target.getUniqueId().equals(sender.getUniqueId())) {
            sender.sendMessage(this.langManager.getMessage("pay_self"));
            return;
        }
        EconomyResponse response = this.moneyManager.withdrawPlayer(sender, amount);
        if (!response.transactionSuccess()) {
            sender.sendMessage(this.langManager.getNotEnoughMoney());
            return;
        }
        EconomyResponse depositResponse = this.moneyManager.depositPlayer(target, amount);
        if (!depositResponse.transactionSuccess()) {
            this.moneyManager.depositPlayer(sender, amount);
            return;
        }
        if (target.isOnline() && target.getPlayer() != null) {
            this.soundManager.playPaySound(sender, target.getPlayer());
        } else {
            this.soundManager.playPaySound(sender);
        }
        sender.sendMessage(this.langManager.getPaySuccessSender(this.moneyManager.format(amount), target.getName()));
        if (target.isOnline() && target.getPlayer() != null) {
            Player targetPlayer = target.getPlayer();
            targetPlayer.sendMessage(this.langManager.getPaySuccessReceiver(this.moneyManager.format(amount), sender.getName()));
            targetPlayer.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)this.langManager.getPaySuccessReceiverActionBar(this.moneyManager.format(amount), sender.getName())));
        }
    }

    public boolean hasPendingPayment(Player player) {
        return this.pendingPayments.containsKey(player.getUniqueId());
    }

    public void cancelPendingPayment(Player player) {
        this.pendingPayments.remove(player.getUniqueId());
    }

    private static class PaymentRequest {
        private final OfflinePlayer target;
        private final double amount;

        public PaymentRequest(OfflinePlayer target, double amount) {
            this.target = target;
            this.amount = amount;
        }

        public OfflinePlayer getTarget() {
            return this.target;
        }

        public double getAmount() {
            return this.amount;
        }
    }
}

