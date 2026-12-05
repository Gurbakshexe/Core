package exe.gurbaksh.homes.Manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.homes.Home;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class GUIManager {
    private final Home plugin;
    private FileConfiguration mainGuiConfig;
    private FileConfiguration confirmGuiConfig;
    private File mainGuiFile;
    private File confirmGuiFile;

    public GUIManager(Home plugin) {
        this.plugin = plugin;
        this.loadGUIConfigs();
    }

    public void loadGUIConfigs() {
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.mainGuiFile = new File(guiFolder, "main.gui.yml");
        if (!this.mainGuiFile.exists()) {
            this.plugin.saveResource("gui/main.gui.yml", false);
        }
        this.mainGuiConfig = YamlConfiguration.loadConfiguration((File)this.mainGuiFile);
        this.confirmGuiFile = new File(guiFolder, "confirm.gui.yml");
        if (!this.confirmGuiFile.exists()) {
            this.plugin.saveResource("gui/confirm.gui.yml", false);
        }
        this.confirmGuiConfig = YamlConfiguration.loadConfiguration((File)this.confirmGuiFile);
    }

    public void reloadGUIConfigs() {
        this.loadGUIConfigs();
    }

    public String getMainGUITitle() {
        return ColorUtils.color(this.mainGuiConfig.getString("title", "&8\u029c\u1d0f\u1d0d\u1d07\ua731"));
    }

    public int getMainGUISize() {
        int rows = this.mainGuiConfig.getInt("rows", 4);
        return rows * 9;
    }

    public List<Integer> getHomeBedSlots() {
        String[] slotArray;
        ArrayList<Integer> slots = new ArrayList<Integer>();
        String slotString = this.mainGuiConfig.getString("homes.slot-beds", "11,12,13,14,15");
        for (String slot : slotArray = slotString.split(",")) {
            try {
                slots.add(Integer.parseInt(slot.trim()));
            }
            catch (NumberFormatException e) {
                for (int i = 11; i <= 15; ++i) {
                    slots.add(i);
                }
                break;
            }
        }
        return slots;
    }

    public List<Integer> getHomeDyeSlots() {
        String[] slotArray;
        ArrayList<Integer> slots = new ArrayList<Integer>();
        String slotString = this.mainGuiConfig.getString("homes.slot-dyes", "20,21,22,23,24");
        for (String slot : slotArray = slotString.split(",")) {
            try {
                slots.add(Integer.parseInt(slot.trim()));
            }
            catch (NumberFormatException e) {
                for (int i = 20; i <= 24; ++i) {
                    slots.add(i);
                }
                break;
            }
        }
        return slots;
    }

    public ItemStack getHomeBedItem(int homeNumber, boolean isSet, boolean hasPremium) {
        String state = !hasPremium ? "no-permission" : (isSet ? "home-set" : "home-not-set");
        String path = state + ".bed.";
        Material material = Material.valueOf((String)this.mainGuiConfig.getString(path + "material", state.equals("home-set") ? "LIGHT_BLUE_BED" : (state.equals("no-permission") ? "RED_BED" : "LIGHT_GRAY_BED")));
        String name = ColorUtils.color(this.mainGuiConfig.getString(path + "name", state.equals("home-set") ? "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%" : (state.equals("no-permission") ? "&#FF0000\u0274\u1d0f \u1d18\u1d07\u0280\u1d0d\u026a\ua731\ua731\u026a\u1d0f\u0274" : "&7\u0274\u1d0f \u029c\u1d0f\u1d0d\u1d07 \ua731\u1d07\u1d1b"))).replace("%home%", String.valueOf(homeNumber));
        List<String> lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
        lore = this.replaceInList(lore, "%home%", String.valueOf(homeNumber));
        return this.createItem(material, name, lore);
    }

    public ItemStack getHomeBedItem(int homeNumber, boolean isSet, boolean hasPremium, String customName) {
        List<String> lore;
        String name;
        String state = !hasPremium ? "no-permission" : (isSet ? "home-set" : "home-not-set");
        String path = state + ".bed.";
        Material material = Material.valueOf((String)this.mainGuiConfig.getString(path + "material", state.equals("home-set") ? "LIGHT_BLUE_BED" : (state.equals("no-permission") ? "RED_BED" : "LIGHT_GRAY_BED")));
        if (isSet && customName != null && !customName.isEmpty()) {
            String nameFormat = this.mainGuiConfig.getString(path + "name", "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%");
            name = ColorUtils.color(nameFormat.replace("%home%", customName));
            lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", customName);
        } else {
            name = ColorUtils.color(this.mainGuiConfig.getString(path + "name", state.equals("home-set") ? "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%" : (state.equals("no-permission") ? "&#FF0000\u0274\u1d0f \u1d18\u1d07\u0280\u1d0d\u026a\ua731\ua731\u026a\u1d0f\u0274" : "&7\u0274\u1d0f \u029c\u1d0f\u1d0d\u1d07 \ua731\u1d07\u1d1b"))).replace("%home%", String.valueOf(homeNumber));
            lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", String.valueOf(homeNumber));
        }
        return this.createItem(material, name, lore);
    }

    public ItemStack getHomeDyeItem(int homeNumber, boolean isSet, boolean hasPremium) {
        String state = !hasPremium ? "no-permission" : (isSet ? "home-set" : "home-not-set");
        String path = state + ".dye.";
        Material material = Material.valueOf((String)this.mainGuiConfig.getString(path + "material", state.equals("home-set") ? "BLUE_DYE" : (state.equals("no-permission") ? "RED_DYE" : "GRAY_DYE")));
        String name = ColorUtils.color(this.mainGuiConfig.getString(path + "name", state.equals("home-set") ? "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%" : (state.equals("no-permission") ? "&#FF0000\u0274\u1d0f \u1d18\u1d07\u0280\u1d0d\u026a\ua731\ua731\u026a\u1d0f\u0274" : "&7\u0274\u1d0f \u029c\u1d0f\u1d0d\u1d07 \ua731\u1d07\u1d1b"))).replace("%home%", String.valueOf(homeNumber));
        List<String> lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
        lore = this.replaceInList(lore, "%home%", String.valueOf(homeNumber));
        return this.createItem(material, name, lore);
    }

    public ItemStack getHomeDyeItem(int homeNumber, boolean isSet, boolean hasPremium, String customName) {
        List<String> lore;
        String name;
        String state = !hasPremium ? "no-permission" : (isSet ? "home-set" : "home-not-set");
        String path = state + ".dye.";
        Material material = Material.valueOf((String)this.mainGuiConfig.getString(path + "material", state.equals("home-set") ? "BLUE_DYE" : (state.equals("no-permission") ? "RED_DYE" : "GRAY_DYE")));
        if (isSet && customName != null && !customName.isEmpty()) {
            String nameFormat = this.mainGuiConfig.getString(path + "name", "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%");
            name = ColorUtils.color(nameFormat.replace("%home%", customName));
            lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", customName);
        } else {
            name = ColorUtils.color(this.mainGuiConfig.getString(path + "name", state.equals("home-set") ? "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%" : (state.equals("no-permission") ? "&#FF0000\u0274\u1d0f \u1d18\u1d07\u0280\u1d0d\u026a\ua731\ua731\u026a\u1d0f\u0274" : "&7\u0274\u1d0f \u029c\u1d0f\u1d0d\u1d07 \ua731\u1d07\u1d1b"))).replace("%home%", String.valueOf(homeNumber));
            lore = this.translateLore(this.mainGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", String.valueOf(homeNumber));
        }
        return this.createItem(material, name, lore);
    }

    public String getConfirmGUITitle() {
        return ColorUtils.color(this.confirmGuiConfig.getString("title", "&8\u1d04\u1d0f\u0274\ua730\u0280\u026a\u1d0d"));
    }

    public int getConfirmGUISize() {
        int rows = this.confirmGuiConfig.getInt("rows", 3);
        return rows * 9;
    }

    public ItemStack getConfirmHomeInfo(int homeNumber, String customName) {
        List<String> lore;
        String name;
        String path = "items.home-info.";
        Material material = Material.valueOf((String)this.confirmGuiConfig.getString(path + "material", "BLUE_DYE"));
        if (customName != null && !customName.isEmpty()) {
            String nameFormat = this.confirmGuiConfig.getString(path + "name", "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%");
            name = ColorUtils.color(nameFormat.replace("%home%", customName));
            lore = this.translateLore(this.confirmGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", customName);
        } else {
            name = ColorUtils.color(this.confirmGuiConfig.getString(path + "name", "&#0044FC\u029c\u1d0f\u1d0d\u1d07 %home%")).replace("%home%", String.valueOf(homeNumber));
            lore = this.translateLore(this.confirmGuiConfig.getStringList(path + "lore"));
            lore = this.replaceInList(lore, "%home%", String.valueOf(homeNumber));
        }
        return this.createItem(material, name, lore);
    }

    public ItemStack getConfirmHomeInfo(int homeNumber) {
        return this.getConfirmHomeInfo(homeNumber, null);
    }

    public ItemStack getConfirmCancelButton() {
        String path = "items.cancel.";
        Material material = Material.valueOf((String)this.confirmGuiConfig.getString(path + "material", "RED_STAINED_GLASS_PANE"));
        String name = ColorUtils.color(this.confirmGuiConfig.getString(path + "name", "&#FF0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f"));
        List<String> lore = this.translateLore(this.confirmGuiConfig.getStringList(path + "lore"));
        return this.createItem(material, name, lore);
    }

    public ItemStack getConfirmConfirmButton() {
        String path = "items.confirm.";
        Material material = Material.valueOf((String)this.confirmGuiConfig.getString(path + "material", "LIME_STAINED_GLASS_PANE"));
        String name = ColorUtils.color(this.confirmGuiConfig.getString(path + "name", "&#0bf52b\u1d04\u1d0f\u0274\ua730\u0280\u026a\u1d0d"));
        List<String> lore = this.translateLore(this.confirmGuiConfig.getStringList(path + "lore"));
        return this.createItem(material, name, lore);
    }

    public int getConfirmHomeInfoSlot() {
        return this.confirmGuiConfig.getInt("items.home-info.slot", 13);
    }

    public int getConfirmCancelSlot() {
        return this.confirmGuiConfig.getInt("items.cancel.slot", 11);
    }

    public int getConfirmConfirmSlot() {
        return this.confirmGuiConfig.getInt("items.confirm.slot", 15);
    }

    private List<String> translateLore(List<String> lore) {
        ArrayList<String> translated = new ArrayList<String>();
        for (String line : lore) {
            translated.add(ColorUtils.color(line));
        }
        return translated;
    }

    private List<String> replaceInList(List<String> list, String target, String replacement) {
        ArrayList<String> result = new ArrayList<String>();
        for (String line : list) {
            result.add(line.replace(target, replacement));
        }
        return result;
    }

    private ItemStack createItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null && !lore.isEmpty()) {
                meta.setLore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}

