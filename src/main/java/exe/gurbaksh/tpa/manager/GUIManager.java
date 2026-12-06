package exe.gurbaksh.tpa.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.tpa.TPA;
import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;

public class GUIManager {
    private final TPA plugin;
    private final Map<String, YamlConfiguration> guiConfigs = new HashMap<String, YamlConfiguration>();

    public GUIManager(TPA plugin) {
        this.plugin = plugin;
    }

    public void loadGUIConfigs() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.createDefaultGUI("gui/tpa-accept.yml");
        this.createDefaultGUI("gui/tpa-here-accept.yml");
        this.createDefaultGUI("gui/tpa-send.yml");
        this.createDefaultGUI("gui/tpa-here-send.yml");
        File[] files = guiFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String name2 = file.getName().replace(".yml", "");
                String internalName = this.convertToInternalName(name2);
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                this.guiConfigs.put(internalName, config);
            }
        }
    }

    private void createDefaultGUI(String resourcePath) {
        File targetFile = new File(this.plugin.getDataFolder(), resourcePath);
        if (!targetFile.exists()) {
            YamlConfiguration config = new YamlConfiguration();
            if (resourcePath.equals("gui/tpa-accept.yml")) {
                config.set("name", (Object)"&8\u1d1b\u1d18\u1d00 \u1d00\u1d04\u1d04\u1d07\u1d18\u1d1b");
                config.set("rows", (Object)3);
                config.set("icons.cancel-icon.slot", (Object)10);
                config.set("icons.cancel-icon.material", (Object)"RED_STAINED_GLASS_PANE");
                config.set("icons.cancel-icon.display-name", (Object)"&#FF0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f");
                config.set("icons.cancel-icon.lore", List.of("&fClick to decline the TPA request"));
                config.set("icons.location-icon.slot", (Object)12);
                config.set("icons.location-icon.material", (Object)"GRASS_BLOCK");
                config.set("icons.location-icon.display-name", (Object)"&#00f986\u029f\u1d0f\u1d04\u1d00\u1d1b\u026a\u1d0f\u0274");
                config.set("icons.location-icon.lore", List.of("&7%world%"));
                config.set("icons.player-icon.slot", (Object)13);
                config.set("icons.player-icon.material", (Object)"PLAYER_HEAD");
                config.set("icons.player-icon.display-name", (Object)"&#00f986\u1d18\u029f\u1d00\u028f\u1d07\u0280");
                config.set("icons.player-icon.lore", List.of("&7%player%"));
                config.set("icons.confirm-icon.slot", (Object)16);
                config.set("icons.confirm-icon.material", (Object)"LIME_STAINED_GLASS_PANE");
                config.set("icons.confirm-icon.display-name", (Object)"&#00FF00\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
                config.set("icons.confirm-icon.lore", List.of("&fClick to accept the teleport request from %player%"));
                config.set("icons.fly-icon.slot", (Object)14);
                config.set("icons.fly-icon.material", (Object)"FEATHER");
                config.set("icons.fly-icon.display-name", (Object)"&#00f986\u0493\u029f\u028f\u026a\u0274\u0262");
                config.set("icons.fly-icon.lore", List.of("&7%is_flying%"));
            } else if (resourcePath.equals("gui/tpa-here-accept.yml")) {
                config.set("name", (Object)"&8\u1d1b\u1d18\u1d00 \u029c\u1d07\u0280\u1d07 \u1d00\u1d04\u1d04\u1d07\u1d18\u1d1b");
                config.set("rows", (Object)3);
                config.set("icons.cancel-icon.slot", (Object)10);
                config.set("icons.cancel-icon.material", (Object)"RED_STAINED_GLASS_PANE");
                config.set("icons.cancel-icon.display-name", (Object)"&#FF0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f");
                config.set("icons.cancel-icon.lore", List.of("&fClick here to cancel"));
                config.set("icons.location-icon.slot", (Object)12);
                config.set("icons.location-icon.material", (Object)"GRASS_BLOCK");
                config.set("icons.location-icon.display-name", (Object)"&#00f986\u029f\u1d0f\u1d04\u1d00\u1d1b\u026a\u1d0f\u0274");
                config.set("icons.location-icon.lore", List.of("&7%world%"));
                config.set("icons.player-icon.slot", (Object)13);
                config.set("icons.player-icon.material", (Object)"PLAYER_HEAD");
                config.set("icons.player-icon.display-name", (Object)"&#00f986\u1d18\u029f\u1d00\u028f\u1d07\u0280");
                config.set("icons.player-icon.lore", List.of("&7%player%"));
                config.set("icons.confirm-icon.slot", (Object)16);
                config.set("icons.confirm-icon.material", (Object)"LIME_STAINED_GLASS_PANE");
                config.set("icons.confirm-icon.display-name", (Object)"&#00FF00\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
                config.set("icons.confirm-icon.lore", List.of("&fClick to accept the teleport Here request from %player%"));
                config.set("icons.fly-icon.slot", (Object)14);
                config.set("icons.fly-icon.material", (Object)"FEATHER");
                config.set("icons.fly-icon.display-name", (Object)"&#00f986\u0493\u029f\u028f\u026a\u0274\u0262");
                config.set("icons.fly-icon.lore", List.of("&7%is_flying%"));
            } else if (resourcePath.equals("gui/tpa-send.yml")) {
                config.set("name", (Object)"&8\u1d1b\u1d18\u1d00 \u0280\u1d07\u01eb\u1d1c\u1d07s\u1d1b");
                config.set("rows", (Object)3);
                config.set("icons.cancel-icon.slot", (Object)10);
                config.set("icons.cancel-icon.material", (Object)"RED_STAINED_GLASS_PANE");
                config.set("icons.cancel-icon.display-name", (Object)"&#FF0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f");
                config.set("icons.cancel-icon.lore", List.of("&fClick here to decline"));
                config.set("icons.location-icon.slot", (Object)12);
                config.set("icons.location-icon.material", (Object)"GRASS_BLOCK");
                config.set("icons.location-icon.display-name", (Object)"&#00f986\u029f\u1d0f\u1d04\u1d00\u1d1b\u026a\u1d0f\u0274");
                config.set("icons.location-icon.lore", List.of("&7%world%"));
                config.set("icons.player-icon.slot", (Object)13);
                config.set("icons.player-icon.material", (Object)"PLAYER_HEAD");
                config.set("icons.player-icon.display-name", (Object)"&#00f986\u1d18\u029f\u1d00\u028f\u1d07\u0280");
                config.set("icons.player-icon.lore", List.of("&7%player%"));
                config.set("icons.confirm-icon.slot", (Object)16);
                config.set("icons.confirm-icon.material", (Object)"LIME_STAINED_GLASS_PANE");
                config.set("icons.confirm-icon.display-name", (Object)"&#00FF00\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
                config.set("icons.confirm-icon.lore", List.of("&fClick to send a teleport to %player%"));
                config.set("icons.fly-icon.slot", (Object)14);
                config.set("icons.fly-icon.material", (Object)"FEATHER");
                config.set("icons.fly-icon.display-name", (Object)"&#00f986\u0493\u029f\u028f\u026a\u0274\u0262");
                config.set("icons.fly-icon.lore", List.of("&7%is_flying%"));
            } else if (resourcePath.equals("gui/tpa-here-send.yml")) {
                config.set("name", (Object)"&8\u1d1b\u1d18\u1d00 \u029c\u1d07\u0280\u1d07");
                config.set("rows", (Object)3);
                config.set("icons.cancel-icon.slot", (Object)10);
                config.set("icons.cancel-icon.material", (Object)"RED_STAINED_GLASS_PANE");
                config.set("icons.cancel-icon.display-name", (Object)"&#FF0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f");
                config.set("icons.cancel-icon.lore", List.of("&fClick to cancel the teleport"));
                config.set("icons.location-icon.slot", (Object)12);
                config.set("icons.location-icon.material", (Object)"GRASS_BLOCK");
                config.set("icons.location-icon.display-name", (Object)"&#00f986\u029f\u1d0f\u1d04\u1d00\u1d1b\u026a\u1d0f\u0274");
                config.set("icons.location-icon.lore", List.of("&7%world%"));
                config.set("icons.player-icon.slot", (Object)13);
                config.set("icons.player-icon.material", (Object)"PLAYER_HEAD");
                config.set("icons.player-icon.display-name", (Object)"&#00f986\u1d18\u029f\u1d00\u028f\u1d07\u0280");
                config.set("icons.player-icon.lore", List.of("&7%player%"));
                config.set("icons.confirm-icon.slot", (Object)16);
                config.set("icons.confirm-icon.material", (Object)"LIME_STAINED_GLASS_PANE");
                config.set("icons.confirm-icon.display-name", (Object)"&#00FF00\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d");
                config.set("icons.confirm-icon.lore", List.of("&fClick here to confirm"));
                config.set("icons.fly-icon.slot", (Object)14);
                config.set("icons.fly-icon.material", (Object)"FEATHER");
                config.set("icons.fly-icon.display-name", (Object)"&#00f986\u0493\u029f\u028f\u026a\u0274\u0262");
                config.set("icons.fly-icon.lore", List.of("&7%is_flying%"));
            }
            try {
                config.save(targetFile);
            }
            catch (Exception e) {
                CoreLog.error("GUIManager", e);
            }
        }
    }

    private String convertToInternalName(String fileName) {
        switch (fileName) {
            case "tpa-accept": {
                return "tpa_accept_gui";
            }
            case "tpa-here-accept": {
                return "tpa_here_accept_gui";
            }
            case "tpa-send": {
                return "tpa_send_gui";
            }
            case "tpa-here-send": {
                return "tpa_here_send_gui";
            }
        }
        return fileName;
    }

    public void reloadGUIConfigs() {
        this.guiConfigs.clear();
        this.loadGUIConfigs();
    }

    public YamlConfiguration getGUIConfig(String name) {
        return this.guiConfigs.get(name);
    }

    public String getGUIName(String guiName, String defaultName) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return defaultName;
        }
        return config.getString("name", defaultName);
    }

    public int getGUIRows(String guiName, int defaultRows) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return defaultRows;
        }
        return config.getInt("rows", defaultRows);
    }

    public int getIconSlot(String guiName, String iconName, int defaultSlot) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return defaultSlot;
        }
        return config.getInt("icons." + iconName + ".slot", defaultSlot);
    }

    public String getIconMaterial(String guiName, String iconName, String defaultMaterial) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return defaultMaterial;
        }
        return config.getString("icons." + iconName + ".material", defaultMaterial);
    }

    public String getIconDisplayName(String guiName, String iconName, String defaultName) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return defaultName;
        }
        return config.getString("icons." + iconName + ".display-name", defaultName);
    }

    public List<String> getIconLore(String guiName, String iconName) {
        YamlConfiguration config = this.guiConfigs.get(guiName);
        if (config == null) {
            return Collections.emptyList();
        }
        return config.getStringList("icons." + iconName + ".lore");
    }
}

