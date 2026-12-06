package exe.gurbaksh.order.manager;

import exe.gurbaksh.order.Order;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class CollectItemsManager {
    private final Order plugin;
    private FileConfiguration collectItemsConfig;
    private File collectItemsFile;

    public CollectItemsManager(Order plugin) {
        this.plugin = plugin;
        this.loadConfig();
    }

    private void loadConfig() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.collectItemsFile = new File(guiFolder, "collect-items.yml");
        if (!this.collectItemsFile.exists()) {
            this.plugin.saveResource("gui/collect-items.yml", false);
        }
        this.collectItemsConfig = YamlConfiguration.loadConfiguration((File)this.collectItemsFile);
    }

    public String getCollectItemsTitle() {
        return this.collectItemsConfig.getString("collect-items.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Collect Items");
    }

    public int getCollectItemsRows() {
        return this.collectItemsConfig.getInt("collect-items.rows", 6);
    }

    public Map<String, Object> getCollectItemsItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.collectItemsConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            ConfigurationSection dropSection;
            ConfigurationSection nextSection;
            ConfigurationSection prevSection;
            int prevSlot = itemsSection.getInt("previous-page-slot", 45);
            items.put("previous-page-slot", prevSlot);
            int nextSlot = itemsSection.getInt("next-page-slot", 53);
            items.put("next-page-slot", nextSlot);
            if (itemsSection.contains("previous-page") && (prevSection = itemsSection.getConfigurationSection("previous-page")) != null) {
                HashMap<String, Object> prevPage = new HashMap<String, Object>();
                prevPage.put("material", prevSection.getString("material", "ARROW"));
                prevPage.put("displayname", prevSection.getString("displayname", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731"));
                prevPage.put("lore", prevSection.getStringList("lore"));
                items.put("previous-page", prevPage);
            }
            if (itemsSection.contains("next-page") && (nextSection = itemsSection.getConfigurationSection("next-page")) != null) {
                HashMap<String, Object> nextPage = new HashMap<String, Object>();
                nextPage.put("material", nextSection.getString("material", "ARROW"));
                nextPage.put("displayname", nextSection.getString("displayname", "&#00fc88\u0274\u1d07x\u1d1b"));
                nextPage.put("lore", nextSection.getStringList("lore"));
                items.put("next-page", nextPage);
            }
            if (itemsSection.contains("drop-loot") && (dropSection = itemsSection.getConfigurationSection("drop-loot")) != null) {
                HashMap<String, Object> dropLoot = new HashMap<String, Object>();
                dropLoot.put("material", dropSection.getString("material", "DISPENSER"));
                dropLoot.put("slot", dropSection.getInt("slot", 49));
                dropLoot.put("name", dropSection.getString("name", "&#00fc88\u1d05\u0280\u1d0f\u1d18 \u029f\u1d0f\u1d0f\u1d1b"));
                dropLoot.put("lore", dropSection.getStringList("lore"));
                items.put("drop-loot", dropLoot);
            }
        }
        return items;
    }

    public void reloadConfig() {
        this.loadConfig();
    }
}

