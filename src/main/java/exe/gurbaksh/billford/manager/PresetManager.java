package exe.gurbaksh.billford.manager;

import exe.gurbaksh.billford.Billford;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public class PresetManager {
    private final Billford plugin;
    private final Map<Integer, Map<String, String>> presets;
    private int currentPresetId;

    public PresetManager(Billford plugin) {
        this.plugin = plugin;
        this.presets = new HashMap<Integer, Map<String, String>>();
        this.currentPresetId = 1;
        this.loadPresets();
    }

    public void loadPresets() {
        this.presets.clear();
        FileConfiguration config = this.plugin.getConfig();
        if (config.contains("presets")) {
            Set<String> presetKeys = config.getConfigurationSection("presets").getKeys(false);
            for (String key : presetKeys) {
                List requiredItems;
                int id = Integer.parseInt(key);
                String tradeItem = config.getString("presets." + key + ".trade-item");
                HashMap<String, String> preset = new HashMap<String, String>();
                preset.put("id", String.valueOf(id));
                preset.put("trade-item", tradeItem);
                int amount = config.getInt("presets." + key + ".amount", 1);
                preset.put("trade-amount", String.valueOf(amount));
                if (config.contains("presets." + key + ".required-items") && !(requiredItems = config.getStringList("presets." + key + ".required-items")).isEmpty()) {
                    String reqItem = (String)requiredItems.get(0);
                    String[] parts = reqItem.split(" ", 2);
                    if (parts.length == 2) {
                        preset.put("required-amount", parts[0]);
                        preset.put("required-item", parts[1]);
                    } else {
                        preset.put("required-amount", "1");
                        preset.put("required-item", reqItem);
                    }
                }
                this.presets.put(id, preset);
            }
        }
        if (this.presets.isEmpty()) {
            HashMap<String, String> defaultPreset = new HashMap<String, String>();
            defaultPreset.put("id", "1");
            defaultPreset.put("trade-item", "PISTON");
            defaultPreset.put("trade-amount", "1");
            defaultPreset.put("required-amount", "1");
            defaultPreset.put("required-item", "NETHERITE_INGOT");
            this.presets.put(1, defaultPreset);
        }
        if (!this.presets.containsKey(this.currentPresetId)) {
            this.currentPresetId = 1;
        }
    }

    public boolean setCurrentPreset(int presetId) {
        if (this.presets.containsKey(presetId)) {
            this.currentPresetId = presetId;
            return true;
        }
        return false;
    }

    public int getCurrentPresetId() {
        return this.currentPresetId;
    }

    public String getAvailablePresets() {
        StringBuilder sb = new StringBuilder();
        for (int id : this.presets.keySet()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append("#").append(id);
        }
        return sb.toString();
    }

    public void rotatePreset() {
        if (this.presets.size() <= 1) {
            return;
        }
        int nextId = this.currentPresetId + 1;
        if (!this.presets.containsKey(nextId)) {
            nextId = this.getSmallestPresetId();
        }
        this.currentPresetId = nextId;
    }

    private int getSmallestPresetId() {
        int smallest = Integer.MAX_VALUE;
        for (int id : this.presets.keySet()) {
            if (id >= smallest) continue;
            smallest = id;
        }
        return smallest;
    }

    public Map<String, String> getCurrentPreset() {
        return this.presets.getOrDefault(this.currentPresetId, this.presets.get(1));
    }

    public String getTradeItem() {
        Map<String, String> preset = this.getCurrentPreset();
        return preset != null ? preset.get("trade-item") : "PISTON";
    }

    public int getTradeAmount() {
        Map<String, String> preset = this.getCurrentPreset();
        String amount = preset != null ? preset.get("trade-amount") : "1";
        try {
            return Integer.parseInt(amount);
        }
        catch (NumberFormatException e) {
            return 1;
        }
    }

    public String getRequiredItem() {
        Map<String, String> preset = this.getCurrentPreset();
        return preset != null ? preset.get("required-item") : "NETHERITE_INGOT";
    }

    public int getRequiredAmount() {
        Map<String, String> preset = this.getCurrentPreset();
        String amount = preset != null ? preset.get("required-amount") : "1";
        try {
            return Integer.parseInt(amount);
        }
        catch (NumberFormatException e) {
            return 1;
        }
    }

    public boolean isValidMaterial(String material) {
        try {
            Material.valueOf((String)material);
            return true;
        }
        catch (IllegalArgumentException e) {
            return false;
        }
    }
}

