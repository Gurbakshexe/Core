package exe.gurbaksh.order.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.order.Order;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class EditOrderManager {
    private final Order plugin;
    private FileConfiguration editOrderConfig;
    private File editOrderFile;

    public EditOrderManager(Order plugin) {
        this.plugin = plugin;
        this.loadConfig();
    }

    private void loadConfig() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.editOrderFile = new File(guiFolder, "edit-order.yml");
        if (!this.editOrderFile.exists()) {
            this.plugin.saveResource("gui/edit-order.yml", false);
        }
        this.editOrderConfig = YamlConfiguration.loadConfiguration((File)this.editOrderFile);
    }

    public String getEditOrderTitle() {
        return this.editOrderConfig.getString("edit-order.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Edit Order");
    }

    public int getEditOrderRows() {
        return this.editOrderConfig.getInt("edit-order.rows", 3);
    }

    public Map<String, Object> getEditOrderItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.editOrderConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            ConfigurationSection backSection;
            ConfigurationSection noCollectSection;
            ConfigurationSection collectSection;
            ConfigurationSection cancelSection;
            ConfigurationSection sourceSection;
            ConfigurationSection bgSection;
            if (itemsSection.contains("background") && (bgSection = itemsSection.getConfigurationSection("background")) != null) {
                HashMap<String, Object> background = new HashMap<String, Object>();
                background.put("material", bgSection.getString("material", "BLACK_STAINED_GLASS_PANE"));
                background.put("name", bgSection.getString("name", " "));
                background.put("lore", bgSection.getStringList("lore"));
                String slotsStr = bgSection.getString("slots", "0,1,2,9,11,19,20");
                List<Integer> slots = this.parseSlots(slotsStr);
                background.put("slots", slots);
                items.put("background", background);
            }
            if (itemsSection.contains("source-item") && (sourceSection = itemsSection.getConfigurationSection("source-item")) != null) {
                HashMap<String, Integer> sourceItem = new HashMap<String, Integer>();
                sourceItem.put("slot", sourceSection.getInt("slot", 10));
                items.put("source-item", sourceItem);
            }
            if (itemsSection.contains("cancel-order") && (cancelSection = itemsSection.getConfigurationSection("cancel-order")) != null) {
                HashMap<String, Object> cancelOrder = new HashMap<String, Object>();
                cancelOrder.put("material", cancelSection.getString("material", "RED_TERRACOTTA"));
                cancelOrder.put("name", cancelSection.getString("name", "&#00fc88\u1d04\u1d00\u0274\u1d04\u1d07\u029f"));
                cancelOrder.put("lore", cancelSection.getStringList("lore"));
                cancelOrder.put("slot", cancelSection.getInt("slot", 13));
                items.put("cancel-order", cancelOrder);
            }
            if (itemsSection.contains("collect-items") && (collectSection = itemsSection.getConfigurationSection("collect-items")) != null) {
                HashMap<String, Object> collectItems = new HashMap<String, Object>();
                collectItems.put("material", collectSection.getString("material", "CHEST"));
                collectItems.put("name", collectSection.getString("name", "&#00fc88\u1d04\u1d0f\u029f\u029f\u1d07\u1d04\u1d1b"));
                collectItems.put("lore", collectSection.getStringList("lore"));
                collectItems.put("slot", collectSection.getInt("slot", 15));
                items.put("collect-items", collectItems);
            }
            if (itemsSection.contains("no-collect-items") && (noCollectSection = itemsSection.getConfigurationSection("no-collect-items")) != null) {
                HashMap<String, Object> noCollectItems = new HashMap<String, Object>();
                noCollectItems.put("material", noCollectSection.getString("material", "CHEST"));
                noCollectItems.put("name", noCollectSection.getString("name", "&#00fc88\u0274\u1d0f \u1d04\u1d0f\u029f\u029f\u1d07\u1d04\u1d1b"));
                noCollectItems.put("lore", noCollectSection.getStringList("lore"));
                noCollectItems.put("slot", noCollectSection.getInt("slot", 15));
                items.put("no-collect-items", noCollectItems);
            }
            if (itemsSection.contains("back") && (backSection = itemsSection.getConfigurationSection("back")) != null) {
                HashMap<String, Object> back = new HashMap<String, Object>();
                back.put("material", backSection.getString("material", "RED_STAINED_GLASS_PANE"));
                back.put("name", backSection.getString("name", "&#00fc88\u0299\u1d00\u1d04\u1d0b"));
                back.put("lore", backSection.getStringList("lore"));
                back.put("slot", backSection.getInt("slot", 18));
                items.put("back", back);
            }
        }
        return items;
    }

    private List<Integer> parseSlots(String slotsStr) {
        String[] parts;
        ArrayList<Integer> slots = new ArrayList<Integer>();
        for (String part : parts = slotsStr.split(",")) {
            try {
                slots.add(Integer.parseInt(part.trim()));
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("EditOrderManager", numberFormatException); }
        }
        return slots;
    }

    public void reloadConfig() {
        this.loadConfig();
    }
}

