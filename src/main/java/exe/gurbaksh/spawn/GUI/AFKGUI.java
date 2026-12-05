package exe.gurbaksh.spawn.GUI;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.spawn.AFKData;
import exe.gurbaksh.spawn.Manager.AFKManager;
import exe.gurbaksh.spawn.Spawn;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class AFKGUI
implements Listener,
InventoryHolder {
    private final Spawn plugin;
    private final AFKManager afkManager;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();
    private String title;
    private int rows;
    private int size;
    private GUIAFKSettings afkSettings;
    private GUIAFKSettings maxedPlayersSettings;
    private GUISlot randomAFKSlot;
    private GUISlot backSlot;
    private GUISlot nextSlot;

    public AFKGUI(Spawn plugin, AFKManager afkManager) {
        this.plugin = plugin;
        this.afkManager = afkManager;
        this.loadConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private void loadConfig() {
        YamlConfiguration guiConfig;
        ConfigurationSection guiSection;
        File guiFile = new File(this.plugin.getDataFolder(), "gui/afk-gui.yml");
        if (!guiFile.exists()) {
            this.plugin.saveResource("gui/afk-gui.yml", false);
        }
        if ((guiSection = (guiConfig = YamlConfiguration.loadConfiguration((File)guiFile)).getConfigurationSection("afk-gui")) == null) {
            return;
        }
        this.title = guiSection.getString("title", "&8\u1d00\ua730\u1d0b \u1d00\u0280\u1d07\u1d00\ua731");
        this.rows = guiSection.getInt("row", 6);
        this.size = this.rows * 9;
        ConfigurationSection settingsSection = guiSection.getConfigurationSection("gui-settings");
        if (settingsSection != null) {
            ConfigurationSection nextSection;
            ConfigurationSection backSection;
            ConfigurationSection randomSection;
            ConfigurationSection maxedSection;
            ConfigurationSection afkSection = settingsSection.getConfigurationSection("spawn");
            if (afkSection != null) {
                this.afkSettings = new GUIAFKSettings();
                String materialName = afkSection.getString("material", "ITEM_FRAME");
                this.afkSettings.material = Material.getMaterial((String)materialName);
                if (this.afkSettings.material == null) {
                    this.afkSettings.material = Material.ITEM_FRAME;
                }
                this.afkSettings.displayName = afkSection.getString("displayName", "&#A303F9\u1d00\ua730\u1d0b %name%");
                this.afkSettings.lore = afkSection.getStringList("lore");
            }
            if ((maxedSection = settingsSection.getConfigurationSection("maxed-players")) != null) {
                this.maxedPlayersSettings = new GUIAFKSettings();
                String materialName = maxedSection.getString("material", "REDSTONE_BLOCK");
                this.maxedPlayersSettings.material = Material.getMaterial((String)materialName);
                if (this.maxedPlayersSettings.material == null) {
                    this.maxedPlayersSettings.material = Material.REDSTONE_BLOCK;
                }
                this.maxedPlayersSettings.displayName = maxedSection.getString("displayName", "&c\u1d00\ua730\u1d0b %name%");
                this.maxedPlayersSettings.lore = maxedSection.getStringList("lore");
            }
            if ((randomSection = settingsSection.getConfigurationSection("random-afk")) != null) {
                this.randomAFKSlot = new GUISlot();
                String materialName = randomSection.getString("material", "AMETHYST_BLOCK");
                this.randomAFKSlot.material = Material.getMaterial((String)materialName);
                if (this.randomAFKSlot.material == null) {
                    this.randomAFKSlot.material = Material.AMETHYST_BLOCK;
                }
                this.randomAFKSlot.displayName = randomSection.getString("displayName", "&#A303F9\u1d00\ua730\u1d0b");
                this.randomAFKSlot.lore = randomSection.getStringList("lore");
                this.randomAFKSlot.slot = randomSection.getInt("slot", 49);
            }
            if ((backSection = settingsSection.getConfigurationSection("back")) != null) {
                this.backSlot = new GUISlot();
                String materialName = backSection.getString("material", "ARROW");
                this.backSlot.material = Material.getMaterial((String)materialName);
                if (this.backSlot.material == null) {
                    this.backSlot.material = Material.ARROW;
                }
                this.backSlot.displayName = backSection.getString("displayName", "&a\u0299\u1d00\u1d04\u1d0b");
                this.backSlot.lore = backSection.getStringList("lore");
                this.backSlot.slot = backSection.getInt("slot", 45);
            }
            if ((nextSection = settingsSection.getConfigurationSection("next")) != null) {
                this.nextSlot = new GUISlot();
                String materialName = nextSection.getString("material", "ARROW");
                this.nextSlot.material = Material.getMaterial((String)materialName);
                if (this.nextSlot.material == null) {
                    this.nextSlot.material = Material.ARROW;
                }
                this.nextSlot.displayName = nextSection.getString("displayName", "&a\u0274\u1d07x\u1d1b");
                this.nextSlot.lore = nextSection.getStringList("lore");
                this.nextSlot.slot = nextSection.getInt("slot", 53);
            }
        }
    }

    private Component translateAllColorCodes(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        String convertedText = ColorUtils.color(text);
        TextComponent component = LegacyComponentSerializer.builder().character('\u00a7').hexColors().build().deserialize(convertedText);
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private List<Component> translateLore(List<String> loreLines) {
        if (loreLines == null || loreLines.isEmpty()) {
            return new ArrayList<Component>();
        }
        return loreLines.stream().map(line -> {
            String converted = ColorUtils.color(line);
            TextComponent comp = LegacyComponentSerializer.builder().character('\u00a7').hexColors().build().deserialize(converted);
            return comp.decoration(TextDecoration.ITALIC, false);
        }).collect(Collectors.toList());
    }

    public void openGUI(Player player) {
        this.openGUI(player, 0);
    }

    public void openGUI(Player player, int page) {
        Inventory inv = Bukkit.createInventory((InventoryHolder)this, (int)this.size, (Component)this.translateAllColorCodes(this.title));
        this.playerPages.put(player.getUniqueId(), page);
        int itemsPerPage = 45;
        int startIndex = page * itemsPerPage;
        ArrayList<AFKData> afkList = new ArrayList<AFKData>(this.afkManager.getAllAFKAreas().values());
        afkList.sort(Comparator.comparing(AFKData::getName));
        for (int i = 0; i < Math.min(itemsPerPage, afkList.size() - startIndex); ++i) {
            GUIAFKSettings settings;
            int index = startIndex + i;
            AFKData afkData = (AFKData)afkList.get(index);
            boolean isMaxed = afkData.isFull();
            GUIAFKSettings gUIAFKSettings = settings = isMaxed ? this.maxedPlayersSettings : this.afkSettings;
            if (settings == null || settings.material == null) continue;
            ItemStack item = new ItemStack(settings.material);
            ItemMeta meta = item.getItemMeta();
            String displayName = settings.displayName.replace("%name%", afkData.getName());
            meta.displayName(this.translateAllColorCodes(displayName));
            if (settings.lore != null && !settings.lore.isEmpty()) {
                ArrayList<String> processedLore = new ArrayList<String>();
                for (String line : settings.lore) {
                    String processedLine = line.replace("%name%", afkData.getName()).replace("%current%", String.valueOf(afkData.getCurrentPlayers())).replace("%max%", afkData.getMaxPlayers() > 0 ? String.valueOf(afkData.getMaxPlayers()) : "\u221e");
                    processedLore.add(processedLine);
                }
                meta.lore(this.translateLore(processedLore));
            }
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }
        if (this.randomAFKSlot != null && this.randomAFKSlot.material != null) {
            ItemStack randomItem = new ItemStack(this.randomAFKSlot.material);
            ItemMeta randomMeta = randomItem.getItemMeta();
            randomMeta.displayName(this.translateAllColorCodes(this.randomAFKSlot.displayName));
            if (this.randomAFKSlot.lore != null && !this.randomAFKSlot.lore.isEmpty()) {
                randomMeta.lore(this.translateLore(this.randomAFKSlot.lore));
            }
            randomItem.setItemMeta(randomMeta);
            inv.setItem(this.randomAFKSlot.slot, randomItem);
        }
        if (page > 0 && this.backSlot != null && this.backSlot.material != null) {
            ItemStack backItem = new ItemStack(this.backSlot.material);
            ItemMeta backMeta = backItem.getItemMeta();
            backMeta.displayName(this.translateAllColorCodes(this.backSlot.displayName));
            if (this.backSlot.lore != null && !this.backSlot.lore.isEmpty()) {
                backMeta.lore(this.translateLore(this.backSlot.lore));
            }
            backItem.setItemMeta(backMeta);
            inv.setItem(this.backSlot.slot, backItem);
        }
        if ((page + 1) * 45 < afkList.size() && this.nextSlot != null && this.nextSlot.material != null) {
            ItemStack nextItem = new ItemStack(this.nextSlot.material);
            ItemMeta nextMeta = nextItem.getItemMeta();
            nextMeta.displayName(this.translateAllColorCodes(this.nextSlot.displayName));
            if (this.nextSlot.lore != null && !this.nextSlot.lore.isEmpty()) {
                nextMeta.lore(this.translateLore(this.nextSlot.lore));
            }
            nextItem.setItemMeta(nextMeta);
            inv.setItem(this.nextSlot.slot, nextItem);
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof AFKGUI)) {
            return;
        }
        if (event.getCurrentItem() == null) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        int currentPage = this.playerPages.getOrDefault(player.getUniqueId(), 0);
        if (this.randomAFKSlot != null && slot == this.randomAFKSlot.slot) {
            player.closeInventory();
            Map<String, AFKData> allAFKAreas = this.afkManager.getAllAFKAreas();
            if (allAFKAreas.isEmpty()) {
                return;
            }
            List availableAFKs = allAFKAreas.values().stream().filter(afk -> !afk.isFull()).collect(Collectors.toList());
            if (availableAFKs.isEmpty()) {
                return;
            }
            AFKData randomAFK = (AFKData)availableAFKs.get(new Random().nextInt(availableAFKs.size()));
            this.afkManager.teleportToAFK(player, randomAFK.getName());
            return;
        }
        if (this.backSlot != null && slot == this.backSlot.slot) {
            if (currentPage > 0) {
                this.openGUI(player, currentPage - 1);
            }
            return;
        }
        if (this.nextSlot != null && slot == this.nextSlot.slot) {
            int itemsPerPage = 45;
            ArrayList<AFKData> afkList = new ArrayList<AFKData>(this.afkManager.getAllAFKAreas().values());
            if ((currentPage + 1) * itemsPerPage < afkList.size()) {
                this.openGUI(player, currentPage + 1);
            }
            return;
        }
        if (slot < 45) {
            int itemsPerPage = 45;
            int afkIndex = currentPage * itemsPerPage + slot;
            ArrayList<AFKData> afkList = new ArrayList<AFKData>(this.afkManager.getAllAFKAreas().values());
            afkList.sort(Comparator.comparing(AFKData::getName));
            if (afkIndex >= 0 && afkIndex < afkList.size()) {
                player.closeInventory();
                AFKData afkData = (AFKData)afkList.get(afkIndex);
                this.afkManager.teleportToAFK(player, afkData.getName());
            }
        }
    }

    public Inventory getInventory() {
        return null;
    }

    private static class GUIAFKSettings {
        Material material;
        String displayName;
        List<String> lore;

        private GUIAFKSettings() {
        }
    }

    private static class GUISlot {
        Material material;
        String displayName;
        List<String> lore;
        int slot;

        private GUISlot() {
        }
    }
}

