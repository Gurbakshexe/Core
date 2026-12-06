package exe.gurbaksh.order.manager;

import exe.gurbaksh.order.Order;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class ConfirmDeliveryManager {
    private final Order plugin;
    private FileConfiguration confirmDeliveryConfig;
    private File confirmDeliveryFile;

    public ConfirmDeliveryManager(Order plugin) {
        this.plugin = plugin;
        this.loadConfig();
    }

    private void loadConfig() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.confirmDeliveryFile = new File(guiFolder, "confirm-delivery.yml");
        if (!this.confirmDeliveryFile.exists()) {
            this.plugin.saveResource("gui/confirm-delivery.yml", false);
        }
        this.confirmDeliveryConfig = YamlConfiguration.loadConfiguration((File)this.confirmDeliveryFile);
    }

    public String getConfirmDeliveryTitle() {
        return this.confirmDeliveryConfig.getString("confirm-delivery.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Confirm Delivery");
    }

    public int getConfirmDeliveryRows() {
        int rows = this.confirmDeliveryConfig.getInt("confirm-delivery.rows", 4);
        return Math.max(1, Math.min(6, rows));
    }

    public Map<String, Object> getConfirmDeliveryItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.confirmDeliveryConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            ConfigurationSection sourceSection;
            ConfigurationSection confirmSection;
            ConfigurationSection cancelSection;
            if (itemsSection.contains("cancel") && (cancelSection = itemsSection.getConfigurationSection("cancel")) != null) {
                HashMap<String, Object> cancel = new HashMap<String, Object>();
                cancel.put("material", cancelSection.getString("material", "RED_STAINED_GLASS_PANE"));
                cancel.put("slot", this.validateSlot(cancelSection.getInt("slot", 30), 4));
                cancel.put("name", cancelSection.getString("name", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f"));
                cancel.put("lore", cancelSection.getStringList("lore"));
                items.put("cancel", cancel);
            }
            if (itemsSection.contains("confirm") && (confirmSection = itemsSection.getConfigurationSection("confirm")) != null) {
                HashMap<String, Object> confirm = new HashMap<String, Object>();
                confirm.put("material", confirmSection.getString("material", "LIME_STAINED_GLASS_PANE"));
                confirm.put("slot", this.validateSlot(confirmSection.getInt("slot", 32), 4));
                confirm.put("name", confirmSection.getString("name", "&#04fc04\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d"));
                confirm.put("lore", confirmSection.getStringList("lore"));
                items.put("confirm", confirm);
            }
            if (itemsSection.contains("source-item") && (sourceSection = itemsSection.getConfigurationSection("source-item")) != null) {
                HashMap<String, Integer> sourceItem = new HashMap<String, Integer>();
                sourceItem.put("slot", this.validateSlot(sourceSection.getInt("slot", 31), 4));
                items.put("source-item", sourceItem);
            }
        }
        return items;
    }

    private int validateSlot(int slot, int rows) {
        int maxSlot = rows * 9 - 1;
        if (slot < 0 || slot > maxSlot) {
            return maxSlot;
        }
        return slot;
    }

    public void reloadConfig() {
        this.loadConfig();
    }
}

