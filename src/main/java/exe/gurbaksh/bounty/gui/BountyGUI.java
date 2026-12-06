package exe.gurbaksh.bounty.gui;

import exe.gurbaksh.core.utils.ColorUtils;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import exe.gurbaksh.bounty.Bounty;
import exe.gurbaksh.bounty.manager.SignManager;
import exe.gurbaksh.bounty.utils.MessageUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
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

public class BountyGUI
implements Listener {
    private final Bounty plugin;
    private final Player player;
    private final SignManager signManager;
    private Inventory inventory;
    private String currentSort = "highest_price";
    private int currentPage = 0;
    private String searchFilter = null;
    private boolean isSearchMode = false;
    private static final int ITEMS_PER_PAGE = 45;
    private static final Map<UUID, BountyGUI> openGUIs = new ConcurrentHashMap<UUID, BountyGUI>();

    public BountyGUI(Bounty plugin, Player player, SignManager signManager) {
        this.plugin = plugin;
        this.player = player;
        this.signManager = signManager;
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void open() {
        this.openPage(0);
    }

    public void openWithSearch(String search) {
        this.searchFilter = search;
        this.isSearchMode = true;
        this.currentPage = 0;
        this.openPage(0);
    }

    public void clearSearch() {
        this.searchFilter = null;
        this.isSearchMode = false;
        this.currentPage = 0;
        this.openPage(0);
    }

    private String formatBountyAmount(double amount) {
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

    private void openPage(int page) {
        this.currentPage = page;
        List<Map.Entry<UUID, Double>> allBounties = this.plugin.getBountyManager().getAllBountiesSorted(this.currentSort);
        List<Map.Entry<UUID, Double>> bounties = this.isSearchMode && this.searchFilter != null && !this.searchFilter.isEmpty() ? allBounties.stream().filter(entry -> {
            String name = this.plugin.getHeadCacheManager().getPlayerNameSync((UUID)entry.getKey());
            return name != null && name.toLowerCase().contains(this.searchFilter.toLowerCase());
        }).toList() : allBounties;
        int totalPages = (int)Math.ceil((double)bounties.size() / 45.0);
        if (totalPages == 0) {
            totalPages = 1;
        }
        String title = this.plugin.getConfigManager().getMainGuiConfig().getString("gui-main.title", "&8\u0299\u1d0f\u1d1c\u0274\u1d1b\u028f (Page %page%/%max%)").replace("%page%", String.valueOf(page + 1)).replace("%max%", String.valueOf(totalPages));
        title = ColorUtils.color(title);
        int rows = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.rows", 6);
        this.inventory = Bukkit.createInventory(null, (int)(rows * 9), (String)title);
        int start = page * 45;
        int end = Math.min(start + 45, bounties.size());
        int slot = 0;
        for (int i = start; i < end; ++i) {
            Map.Entry<UUID, Double> entry2 = bounties.get(i);
            UUID uuid = entry2.getKey();
            double bounty = entry2.getValue();
            int currentSlot = slot++;
            this.loadPlayerHeadAsync(uuid, currentSlot, bounty);
        }
        this.addNavigationItems(totalPages);
        this.player.openInventory(this.inventory);
        openGUIs.put(this.player.getUniqueId(), this);
    }

    private void loadPlayerHeadAsync(UUID uuid, int slot, double bounty) {
        this.plugin.getHeadCacheManager().getPlayerName(uuid).thenAccept(playerName -> {
            if (playerName == null) {
                return;
            }
            String finalName = playerName;
            this.plugin.getHeadCacheManager().getOrFetchHeadBase64(uuid, (String)playerName).thenAccept(base64 -> {
                ItemStack head = this.createPlayerHead(uuid, finalName, bounty, (String)base64);
                if (head != null) {
                    this.player.getScheduler().run((org.bukkit.plugin.Plugin)this.plugin, headTask -> this.inventory.setItem(slot, head), null);
                }
            });
        });
    }

    private ItemStack createPlayerHead(UUID uuid, String name, double bounty, String base64) {
        SkullMeta meta;
        ItemStack head;
        block8: {
            head = new ItemStack(Material.PLAYER_HEAD);
            meta = (SkullMeta)head.getItemMeta();
            if (base64 != null && !base64.isEmpty()) {
                try {
                    PlayerProfile profile = Bukkit.createProfile((UUID)uuid, (String)name);
                    profile.setProperty(new ProfileProperty("textures", base64));
                    meta.setPlayerProfile(profile);
                }
                catch (Exception e) {
                    Player target = Bukkit.getPlayer((UUID)uuid);
                    if (target != null) {
                        meta.setOwningPlayer((OfflinePlayer)target);
                        break block8;
                    }
                    meta.setOwningPlayer(Bukkit.getOfflinePlayer((UUID)uuid));
                }
            } else {
                Player target = Bukkit.getPlayer((UUID)uuid);
                if (target != null && target.isOnline()) {
                    meta.setOwningPlayer((OfflinePlayer)target);
                } else {
                    meta.setOwningPlayer(Bukkit.getOfflinePlayer((UUID)uuid));
                }
            }
        }
        meta.setDisplayName(ColorUtils.color(this.plugin.getConfigManager().getMainGuiConfig().getString("gui-main.items.bounty-head.name", "&#00fc88%name%").replace("%name%", name)));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.plugin.getConfigManager().getMainGuiConfig().getStringList("gui-main.items.bounty-head.lore")) {
            String formattedBounty = this.formatBountyAmount(bounty);
            lore.add(ColorUtils.color(line.replace("%bounty%", formattedBounty)));
        }
        meta.setLore(lore);
        head.setItemMeta((ItemMeta)meta);
        return head;
    }

    private void addNavigationItems(int totalPages) {
        int searchSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.search.slot", 50);
        this.inventory.setItem(searchSlot, this.createGuiItem("search"));
        int refreshSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.refresh.slot", 49);
        this.inventory.setItem(refreshSlot, this.createGuiItem("refresh"));
        int sortSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.sort.slot", 48);
        this.inventory.setItem(sortSlot, this.createSortItem());
        if (this.currentPage > 0) {
            int prevSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.previous-page.slot", 45);
            this.inventory.setItem(prevSlot, this.createGuiItem("previous-page"));
        }
        if (this.currentPage < totalPages - 1) {
            int nextSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.next-page.slot", 53);
            this.inventory.setItem(nextSlot, this.createGuiItem("next-page"));
        }
    }

    private ItemStack createGuiItem(String key) {
        String path = "gui-main.items." + key;
        Material material = Material.getMaterial((String)this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".material", "STONE"));
        if (material == null) {
            material = Material.STONE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ColorUtils.color(this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".name", "&fItem")));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : this.plugin.getConfigManager().getMainGuiConfig().getStringList(path + ".lore")) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createSortItem() {
        String path = "gui-main.items.sort";
        Material material = Material.getMaterial((String)this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".material", "HOPPER"));
        if (material == null) {
            material = Material.HOPPER;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        List keys = this.plugin.getConfigManager().getMainGuiConfig().getStringList(path + ".keys");
        List options = this.plugin.getConfigManager().getMainGuiConfig().getStringList(path + ".options");
        String activePrefix = this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".active_prefix", "&#00fc88\u2022 ");
        String inactivePrefix = this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".inactive_prefix", "&f\u2022 ");
        meta.setDisplayName(ColorUtils.color(this.plugin.getConfigManager().getMainGuiConfig().getString(path + ".name", "&fSort")));
        ArrayList<String> lore = new ArrayList<String>();
        for (int i = 0; i < keys.size() && i < options.size(); ++i) {
            String prefix = ((String)keys.get(i)).equals(this.currentSort) ? activePrefix : inactivePrefix;
            lore.add(ColorUtils.color(prefix + (String)options.get(i)));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack item;
        int sortSlot;
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player clickedPlayer = (Player)humanEntity;
        if (!openGUIs.containsKey(clickedPlayer.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) {
            return;
        }
        int slot = event.getSlot();
        if (slot == (sortSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.sort.slot", 48))) {
            this.cycleSort();
            this.openPage(0);
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
            return;
        }
        int refreshSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.refresh.slot", 49);
        if (slot == refreshSlot) {
            if (this.isSearchMode) {
                this.clearSearch();
            } else {
                this.openPage(this.currentPage);
            }
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
            return;
        }
        int prevSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.previous-page.slot", 45);
        if (slot == prevSlot) {
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
            if (this.currentPage > 0) {
                this.openPage(this.currentPage - 1);
            }
            return;
        }
        int nextSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.next-page.slot", 53);
        if (slot == nextSlot) {
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
            List<Map.Entry<UUID, Double>> allBounties = this.plugin.getBountyManager().getAllBountiesSorted(this.currentSort);
            List<Map.Entry<UUID, Double>> bounties = this.isSearchMode && this.searchFilter != null && !this.searchFilter.isEmpty() ? allBounties.stream().filter(entry -> {
                String name = this.plugin.getHeadCacheManager().getPlayerNameSync((UUID)entry.getKey());
                return name != null && name.toLowerCase().contains(this.searchFilter.toLowerCase());
            }).toList() : allBounties;
            int totalPages = (int)Math.ceil((double)bounties.size() / 45.0);
            if (totalPages == 0) {
                totalPages = 1;
            }
            if (this.currentPage < totalPages - 1) {
                this.openPage(this.currentPage + 1);
            }
            return;
        }
        int searchSlot = this.plugin.getConfigManager().getMainGuiConfig().getInt("gui-main.items.search.slot", 50);
        if (slot == searchSlot) {
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
            clickedPlayer.closeInventory();
            if (this.signManager != null && this.plugin.getConfig().getBoolean("chat-input.SignAPI", true)) {
                this.signManager.openSignEditor(clickedPlayer, (player1, input) -> {
                    if (input != null && !input.isEmpty()) {
                        new BountyGUI(this.plugin, (Player)player1, this.signManager).openWithSearch((String)input);
                    } else {
                        new BountyGUI(this.plugin, (Player)player1, this.signManager).open();
                    }
                });
            } else {
                MessageUtils.sendMessage(clickedPlayer, this.plugin.getConfigManager().getMessage("search-prompt"));
            }
            return;
        }
        if (slot < 45 && (item = event.getCurrentItem()) != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            String name = ColorUtils.stripColors((String)item.getItemMeta().getDisplayName());
            this.plugin.getSoundManager().playSound(clickedPlayer, "gui-click");
        }
    }

    private void cycleSort() {
        List keys = this.plugin.getConfigManager().getMainGuiConfig().getStringList("gui-main.items.sort.keys");
        int currentIndex = keys.indexOf(this.currentSort);
        this.currentSort = currentIndex + 1 < keys.size() ? (String)keys.get(currentIndex + 1) : (String)keys.get(0);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        openGUIs.remove(event.getPlayer().getUniqueId());
    }
}

