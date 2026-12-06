package exe.gurbaksh.order.manager;

import exe.gurbaksh.order.Order;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class ConfirmCancelManager {
    private final Order plugin;
    private FileConfiguration confirmCancelConfig;
    private File confirmCancelFile;

    public ConfirmCancelManager(Order plugin) {
        this.plugin = plugin;
        this.loadConfig();
    }

    private void loadConfig() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.confirmCancelFile = new File(guiFolder, "confirm-cancel.yml");
        if (!this.confirmCancelFile.exists()) {
            this.plugin.saveResource("gui/confirm-cancel.yml", false);
        }
        this.confirmCancelConfig = YamlConfiguration.loadConfiguration((File)this.confirmCancelFile);
    }

    public String getConfirmCancelTitle() {
        return this.confirmCancelConfig.getString("confirm-cancel.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Cancel Order");
    }

    public int getConfirmCancelRows() {
        int rows = this.confirmCancelConfig.getInt("confirm-cancel.rows", 3);
        return Math.max(1, Math.min(6, rows));
    }

    public Map<String, Object> getConfirmCancelItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.confirmCancelConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            ConfigurationSection sourceSection;
            ConfigurationSection confirmSection;
            ConfigurationSection cancelSection;
            if (itemsSection.contains("cancel") && (cancelSection = itemsSection.getConfigurationSection("cancel")) != null) {
                HashMap<String, Object> cancel = new HashMap<String, Object>();
                cancel.put("material", cancelSection.getString("material", "RED_STAINED_GLASS_PANE"));
                cancel.put("slot", this.validateSlot(cancelSection.getInt("slot", 11), this.getConfirmCancelRows()));
                cancel.put("name", cancelSection.getString("name", "&#fc0404\u1d04\u1d00\u0274\u1d04\u1d07\u029f"));
                cancel.put("lore", cancelSection.getStringList("lore"));
                items.put("cancel", cancel);
            }
            if (itemsSection.contains("confirm") && (confirmSection = itemsSection.getConfigurationSection("confirm")) != null) {
                HashMap<String, Object> confirm = new HashMap<String, Object>();
                confirm.put("material", confirmSection.getString("material", "LIME_STAINED_GLASS_PANE"));
                confirm.put("slot", this.validateSlot(confirmSection.getInt("slot", 15), this.getConfirmCancelRows()));
                confirm.put("name", confirmSection.getString("name", "&#04fc04\u1d00\u1d04\u1d04\u1d07\u1d18\u1d1b"));
                confirm.put("lore", confirmSection.getStringList("lore"));
                items.put("confirm", confirm);
            }
            if (itemsSection.contains("source-item") && (sourceSection = itemsSection.getConfigurationSection("source-item")) != null) {
                HashMap<String, Integer> sourceItem = new HashMap<String, Integer>();
                sourceItem.put("slot", this.validateSlot(sourceSection.getInt("slot", 13), this.getConfirmCancelRows()));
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

