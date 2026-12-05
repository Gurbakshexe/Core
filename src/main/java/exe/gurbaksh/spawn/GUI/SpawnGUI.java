package exe.gurbaksh.spawn.GUI;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.spawn.Manager.SpawnManager;
import exe.gurbaksh.spawn.Spawn;
import exe.gurbaksh.spawn.SpawnData;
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

public class SpawnGUI
implements Listener,
InventoryHolder {
    private final Spawn plugin;
    private final SpawnManager spawnManager;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();
    private String title;
    private int rows;
    private int size;
    private GUISpawnSettings spawnSettings;
    private GUISpawnSettings maxedPlayersSettings;
    private GUISlot randomSpawnSlot;
    private GUISlot backSlot;
    private GUISlot nextSlot;

    public SpawnGUI(Spawn plugin, SpawnManager spawnManager) {
        this.plugin = plugin;
        this.spawnManager = spawnManager;
        this.loadConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private void loadConfig() {
        YamlConfiguration guiConfig;
        ConfigurationSection guiSection;
        File guiFile = new File(this.plugin.getDataFolder(), "gui/spawn-gui.yml");
        if (!guiFile.exists()) {
            this.plugin.saveResource("gui/spawn-gui.yml", false);
        }
        if ((guiSection = (guiConfig = YamlConfiguration.loadConfiguration((File)guiFile)).getConfigurationSection("spawn-gui")) == null) {
            return;
        }
        this.title = guiSection.getString("title", "&8\ua731\u1d18\u1d00\u1d21\u0274\ua731");
        this.rows = guiSection.getInt("row", 6);
        this.size = this.rows * 9;
        ConfigurationSection settingsSection = guiSection.getConfigurationSection("gui-settings");
        if (settingsSection != null) {
            ConfigurationSection nextSection;
            ConfigurationSection backSection;
            ConfigurationSection rsSection;
            ConfigurationSection maxedSection;
            ConfigurationSection spawnSection = settingsSection.getConfigurationSection("spawn");
            if (spawnSection != null) {
                this.spawnSettings = new GUISpawnSettings();
                this.spawnSettings.material = Material.getMaterial((String)spawnSection.getString("material", "ITEM_FRAME"));
                this.spawnSettings.displayName = spawnSection.getString("displayName", "&b\ua731\u1d18\u1d00\u1d21\u0274 %name%");
                this.spawnSettings.lore = spawnSection.getStringList("lore");
            }
            if ((maxedSection = settingsSection.getConfigurationSection("maxed-players")) != null) {
                this.maxedPlayersSettings = new GUISpawnSettings();
                this.maxedPlayersSettings.material = Material.getMaterial((String)maxedSection.getString("material", "REDSTONE_BLOCK"));
                this.maxedPlayersSettings.displayName = maxedSection.getString("displayName", "&c\ua731\u1d18\u1d00\u1d21\u0274 %name%");
                this.maxedPlayersSettings.lore = maxedSection.getStringList("lore");
            }
            if ((rsSection = settingsSection.getConfigurationSection("random-spawn")) != null) {
                this.randomSpawnSlot = new GUISlot();
                this.randomSpawnSlot.material = Material.getMaterial((String)rsSection.getString("material", "LIGHT_BLUE_GLAZED_TERRACOTTA"));
                this.randomSpawnSlot.displayName = rsSection.getString("displayName", "&a\ua731\u1d18\u1d00\u1d21\u0274");
                this.randomSpawnSlot.lore = rsSection.getStringList("lore");
                this.randomSpawnSlot.slot = rsSection.getInt("slot", 49);
            }
            if ((backSection = settingsSection.getConfigurationSection("back")) != null) {
                this.backSlot = new GUISlot();
                this.backSlot.material = Material.getMaterial((String)backSection.getString("material", "ARROW"));
                this.backSlot.displayName = backSection.getString("displayName", "&a\u0299\u1d00\u1d04\u1d0b");
                this.backSlot.lore = backSection.getStringList("lore");
                this.backSlot.slot = backSection.getInt("slot", 45);
            }
            if ((nextSection = settingsSection.getConfigurationSection("next")) != null) {
                this.nextSlot = new GUISlot();
                this.nextSlot.material = Material.getMaterial((String)nextSection.getString("material", "ARROW"));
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
        List spawnList = this.spawnManager.getAllSpawns().values().stream().filter(spawn -> this.spawnManager.canPlayerUseSpawn(player, (SpawnData)spawn)).sorted(Comparator.comparing(SpawnData::getName)).collect(Collectors.toList());
        for (int i = 0; i < Math.min(itemsPerPage, spawnList.size() - startIndex); ++i) {
            GUISpawnSettings settings;
            int index = startIndex + i;
            SpawnData spawnData = (SpawnData)spawnList.get(index);
            boolean isMaxed = spawnData.isFull();
            GUISpawnSettings gUISpawnSettings = settings = isMaxed ? this.maxedPlayersSettings : this.spawnSettings;
            if (settings == null) continue;
            ItemStack item = new ItemStack(settings.material);
            ItemMeta meta = item.getItemMeta();
            String displayName = settings.displayName.replace("%name%", spawnData.getName());
            meta.displayName(this.translateAllColorCodes(displayName));
            ArrayList<String> processedLore = new ArrayList<String>();
            for (String line : settings.lore) {
                String processedLine = line.replace("%name%", spawnData.getName()).replace("%current%", String.valueOf(spawnData.getCurrentPlayers())).replace("%max%", spawnData.getMaxPlayers() > 0 ? String.valueOf(spawnData.getMaxPlayers()) : "\u221e");
                processedLine = spawnData.hasPermissionRequired() ? processedLine.replace("%permission%", spawnData.getPermission()) : processedLine.replace("%permission%", "None");
                processedLore.add(processedLine);
            }
            meta.lore(this.translateLore(processedLore));
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }
        if (this.randomSpawnSlot != null) {
            ItemStack randomItem = new ItemStack(this.randomSpawnSlot.material);
            ItemMeta randomMeta = randomItem.getItemMeta();
            randomMeta.displayName(this.translateAllColorCodes(this.randomSpawnSlot.displayName));
            randomMeta.lore(this.translateLore(this.randomSpawnSlot.lore));
            randomItem.setItemMeta(randomMeta);
            inv.setItem(this.randomSpawnSlot.slot, randomItem);
        }
        if (page > 0 && this.backSlot != null) {
            ItemStack backItem = new ItemStack(this.backSlot.material);
            ItemMeta backMeta = backItem.getItemMeta();
            backMeta.displayName(this.translateAllColorCodes(this.backSlot.displayName));
            backMeta.lore(this.translateLore(this.backSlot.lore));
            backItem.setItemMeta(backMeta);
            inv.setItem(this.backSlot.slot, backItem);
        }
        if ((page + 1) * 45 < spawnList.size() && this.nextSlot != null) {
            ItemStack nextItem = new ItemStack(this.nextSlot.material);
            ItemMeta nextMeta = nextItem.getItemMeta();
            nextMeta.displayName(this.translateAllColorCodes(this.nextSlot.displayName));
            nextMeta.lore(this.translateLore(this.nextSlot.lore));
            nextItem.setItemMeta(nextMeta);
            inv.setItem(this.nextSlot.slot, nextItem);
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SpawnGUI)) {
            return;
        }
        if (event.getCurrentItem() == null) {
            return;
        }
        event.setCancelled(true);
        Player player = (Player)event.getWhoClicked();
        int slot = event.getSlot();
        int currentPage = this.playerPages.getOrDefault(player.getUniqueId(), 0);
        if (this.randomSpawnSlot != null && slot == this.randomSpawnSlot.slot) {
            player.closeInventory();
            Map<String, SpawnData> allSpawns = this.spawnManager.getAllSpawns();
            if (allSpawns.isEmpty()) {
                return;
            }
            List availableSpawns = allSpawns.values().stream().filter(spawn -> !spawn.isFull() && this.spawnManager.canPlayerUseSpawn(player, (SpawnData)spawn)).collect(Collectors.toList());
            if (availableSpawns.isEmpty()) {
                this.spawnManager.getLangManager().sendMessage(player, "no-available-spawns");
                return;
            }
            SpawnData randomSpawn = (SpawnData)availableSpawns.get(new Random().nextInt(availableSpawns.size()));
            this.spawnManager.teleportToSpawn(player, randomSpawn.getName());
            this.spawnManager.getSoundManager().playClick(player);
            return;
        }
        if (this.backSlot != null && slot == this.backSlot.slot) {
            if (currentPage > 0) {
                this.openGUI(player, currentPage - 1);
                this.spawnManager.getSoundManager().playClick(player);
            } else {
                this.spawnManager.getSoundManager().playNoPermission(player);
            }
            return;
        }
        if (this.nextSlot != null && slot == this.nextSlot.slot) {
            int itemsPerPage = 45;
            List spawnList = this.spawnManager.getAllSpawns().values().stream().filter(spawn -> this.spawnManager.canPlayerUseSpawn(player, (SpawnData)spawn)).collect(Collectors.toList());
            if ((currentPage + 1) * itemsPerPage < spawnList.size()) {
                this.openGUI(player, currentPage + 1);
                this.spawnManager.getSoundManager().playClick(player);
            } else {
                this.spawnManager.getSoundManager().playNoPermission(player);
            }
            return;
        }
        if (slot < 45) {
            int itemsPerPage = 45;
            int spawnIndex = currentPage * itemsPerPage + slot;
            List spawnList = this.spawnManager.getAllSpawns().values().stream().filter(spawn -> this.spawnManager.canPlayerUseSpawn(player, (SpawnData)spawn)).sorted(Comparator.comparing(SpawnData::getName)).collect(Collectors.toList());
            if (spawnIndex >= 0 && spawnIndex < spawnList.size()) {
                player.closeInventory();
                SpawnData spawnData = (SpawnData)spawnList.get(spawnIndex);
                this.spawnManager.teleportToSpawn(player, spawnData.getName());
                this.spawnManager.getSoundManager().playClick(player);
            }
        }
    }

    public Inventory getInventory() {
        return null;
    }

    private static class GUISpawnSettings {
        Material material;
        String displayName;
        List<String> lore;

        private GUISpawnSettings() {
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

