package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.Spawners;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.configuration.file.FileConfiguration;

public final class SpawnerConfigMigration {
    private static final Map<String, String> LEGACY = new LinkedHashMap<String, String>();

    private SpawnerConfigMigration() {
    }

    public static void migrate(Spawners spawners) {
        FileConfiguration fileConfiguration = spawners.getConfig();
        boolean bl = false;
        for (Map.Entry<String, String> entry : LEGACY.entrySet()) {
            if (!fileConfiguration.contains(entry.getKey())) continue;
            if (!fileConfiguration.contains(entry.getValue())) {
                fileConfiguration.set(entry.getValue(), fileConfiguration.get(entry.getKey()));
            }
            fileConfiguration.set(entry.getKey(), null);
            bl = true;
        }
        if (fileConfiguration.contains("action-bar-messages")) {
            fileConfiguration.set("action-bar-messages", null);
            bl = true;
        }
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.enabled", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.convert-on-interact", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.open-gui-after-convert", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.breaking.enabled", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.breaking.require-pickaxe", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.breaking.require-silk-touch", true);
        bl |= SpawnerConfigMigration.ensure(fileConfiguration, "natural-spawners.breaking.drop-as-core-spawner", true);
        if (bl |= SpawnerConfigMigration.ensure(fileConfiguration, "messages.natural-converted", "&aConverted the natural %type% spawner into a Core spawner.")) {
            spawners.saveConfig();
        }
        fileConfiguration.set("anti-esp", null);
        fileConfiguration.set("AntiESP", null);
        SpawnerConfigMigration.ensure(fileConfiguration, "messages.spawner-given", "&aGiven &f%amount%x %type% Spawner&a.");
        spawners.saveConfig();
    }

    private static boolean ensure(FileConfiguration fileConfiguration, String string, Object object) {
        if (fileConfiguration.contains(string)) {
            return false;
        }
        fileConfiguration.set(string, object);
        return true;
    }

    static {
        LEGACY.put("silk_break", "breaking.require-silk-touch");
        LEGACY.put("inv-break", "breaking.to-inventory");
        LEGACY.put("AntiESP", "anti-esp.enabled");
        LEGACY.put("sell_confirm_gui", "selling.confirm-menu.enabled");
        LEGACY.put("chat-messages", "messages.chat");
        LEGACY.put("sell_message", "messages.sell");
        LEGACY.put("nothing-to-sell_message", "messages.nothing-to-sell");
        LEGACY.put("spawners-added_message", "messages.spawner-stacked");
        LEGACY.put("another-player-gui_message", "messages.gui-in-use");
        LEGACY.put("no-pickaxe_message", "messages.no-pickaxe");
        LEGACY.put("no-silk-touch_message", "messages.no-silk-touch");
        LEGACY.put("Title", "selling.confirm-menu.title");
        LEGACY.put("size", "selling.confirm-menu.size");
        LEGACY.put("Cancel.slot", "selling.confirm-menu.cancel.slot");
        LEGACY.put("Cancel.Name", "selling.confirm-menu.cancel.name");
        LEGACY.put("Cancel.Lore", "selling.confirm-menu.cancel.lore");
        LEGACY.put("Cancel.Material", "selling.confirm-menu.cancel.material");
        LEGACY.put("Info.slot", "selling.confirm-menu.info.slot");
        LEGACY.put("Info.Name", "selling.confirm-menu.info.name");
        LEGACY.put("Storage_list", "selling.confirm-menu.info.storage-line");
        LEGACY.put("Confirm.slot", "selling.confirm-menu.confirm.slot");
        LEGACY.put("Confirm.Name", "selling.confirm-menu.confirm.name");
        LEGACY.put("Confirm.Lore", "selling.confirm-menu.confirm.lore");
        LEGACY.put("Confirm.Material", "selling.confirm-menu.confirm.material");
        for (String string : new String[]{"blaze", "skeleton", "creeper", "cow", "pig", "iron_golem", "spider", "zombified_piglin", "zombie"}) {
            LEGACY.put("Info.Material_" + string, "selling.confirm-menu.info.textures." + string);
        }
    }
}

