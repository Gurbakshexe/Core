package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public class CrateManager {
    private final Crates plugin;
    private final Map<String, CrateData> crates = new ConcurrentHashMap<String, CrateData>();

    public CrateManager(Crates plugin) {
        this.plugin = plugin;
    }

    public void loadAllCrates() {
        File cratesDir = new File(this.plugin.getDataFolder(), "crates");
        if (!cratesDir.exists()) {
            cratesDir.mkdirs();
        }
        this.crates.clear();
        File[] allFiles = cratesDir.listFiles();
        if (allFiles == null || allFiles.length == 0) {
            return;
        }
        for (File file : allFiles) {
        }
        File[] ymlFiles = cratesDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (ymlFiles == null || ymlFiles.length == 0) {
            return;
        }
        for (File file : ymlFiles) {
            this.loadCrate(file);
        }
    }

    private void loadCrate(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        String crateName = file.getName().replace(".yml", "");
        Set<String> rootKeys = config.getKeys(false);
        CrateData data = new CrateData();
        data.name = crateName;
        String rootKey = crateName + "-crate";
        ConfigurationSection invSection = config.getConfigurationSection(rootKey + ".inventory");
        ConfigurationSection rewardsSection = config.getConfigurationSection(rootKey + ".rewards");
        if (invSection == null) {
            invSection = config.getConfigurationSection(crateName + ".inventory");
            rewardsSection = config.getConfigurationSection(crateName + ".rewards");
        }
        if (invSection == null) {
            for (String key : rootKeys) {
                ConfigurationSection testSection = config.getConfigurationSection(key + ".inventory");
                if (testSection == null) continue;
                invSection = testSection;
                rewardsSection = config.getConfigurationSection(key + ".rewards");
                break;
            }
        }
        if (invSection != null) {
            data.inventoryName = ColorUtils.color(invSection.getString("name", "Kiste"));
            String configEffect = invSection.getString("effect", "CHOOSE");
            data.effect = configEffect.equalsIgnoreCase("ROLLING") ? "ROLLING" : configEffect.toUpperCase();
            data.rows = invSection.getInt("rows", 3);
            ConfigurationSection fillerSection = invSection.getConfigurationSection("filler-item");
            if (fillerSection != null && fillerSection.getBoolean("enable")) {
                data.fillerItem = this.createItemFromConfig(fillerSection);
            }
        }
        if (rewardsSection != null) {
            for (String key : rewardsSection.getKeys(false)) {
                ConfigurationSection rewardSection = rewardsSection.getConfigurationSection(key);
                Reward reward = new Reward();
                reward.slot = rewardSection.getInt("slot");
                reward.icon = this.createItemFromConfig(rewardSection.getConfigurationSection("icon"));
                reward.commands = rewardSection.getStringList("commands");
                reward.broadcast = rewardSection.getBoolean("broadcast", false);
                if (rewardSection.contains("chance")) {
                    String chanceStr = rewardSection.getString("chance");
                    chanceStr = chanceStr.replace("%", "");
                    reward.chance = Double.parseDouble(chanceStr);
                } else {
                    reward.chance = 100.0;
                }
                data.rewards.add(reward);
            }
        }
        this.crates.put(crateName.toLowerCase(), data);
        String dbEffect = this.plugin.getDataManager().getCrateEffect(crateName);
        if (dbEffect != null) {
            data.effect = dbEffect.toUpperCase();
        }
    }

    private ItemStack createItemFromConfigLegacy(ConfigurationSection section) {
        ConfigurationSection contentsSection;
        String materialName = section.getString("material", "STONE");
        Material material = Material.getMaterial((String)materialName);
        if (material == null) {
            material = Material.STONE;
        }
        int amount = section.getInt("amount", 1);
        ItemStack item = new ItemStack(material, amount);
        ItemMeta meta = item.getItemMeta();
        if (section.contains("name")) {
            meta.setDisplayName(ColorUtils.color(section.getString("name")));
        }
        if (section.contains("lore")) {
            List lore = section.getStringList("lore").stream().map(ColorUtils::color).collect(Collectors.toList());
            meta.setLore(lore);
        }
        if (section.contains("enchantments")) {
            ConfigurationSection enchSection = section.getConfigurationSection("enchantments");
            for (String enchName : enchSection.getKeys(false)) {
                Enchantment enchant = Enchantment.getByKey((NamespacedKey)NamespacedKey.minecraft((String)enchName.toLowerCase()));
                if (enchant == null) continue;
                int level = enchSection.getInt(enchName);
                meta.addEnchant(enchant, level, true);
            }
        }
        if (meta instanceof PotionMeta) {
            String colorHex;
            PotionMeta potionMeta = (PotionMeta)meta;
            if (section.contains("potion-type")) {
                String potionTypeName = section.getString("potion-type");
                try {
                    PotionType potionType = PotionType.valueOf((String)potionTypeName.toUpperCase());
                    potionMeta.setBasePotionType(potionType);
                }
                catch (IllegalArgumentException e) {
                    this.plugin.getLogger().warning("Unknown potion type: " + potionTypeName);
                }
            }
            if (section.contains("custom-effects")) {
                ConfigurationSection effectsSection = section.getConfigurationSection("custom-effects");
                for (String effectKey : effectsSection.getKeys(false)) {
                    ConfigurationSection effectSection = effectsSection.getConfigurationSection(effectKey);
                    if (effectSection == null) continue;
                    String effectTypeName = effectSection.getString("type");
                    int duration = effectSection.getInt("duration", 20);
                    int amplifier = effectSection.getInt("amplifier", 0);
                    boolean ambient = effectSection.getBoolean("ambient", false);
                    boolean particles = effectSection.getBoolean("particles", true);
                    boolean icon = effectSection.getBoolean("icon", true);
                    try {
                        PotionEffectType effectType = PotionEffectType.getByName((String)effectTypeName.toUpperCase());
                        if (effectType == null) continue;
                        PotionEffect effect = new PotionEffect(effectType, duration, amplifier, ambient, particles, icon);
                        potionMeta.addCustomEffect(effect, true);
                    }
                    catch (IllegalArgumentException e) {
                        this.plugin.getLogger().warning("Unknown potion effect type: " + effectTypeName);
                    }
                }
            }
            if (section.contains("color") && (colorHex = section.getString("color")) != null && colorHex.matches("#[0-9A-Fa-f]{6}")) {
                try {
                    Color awtColor = Color.decode(colorHex);
                    org.bukkit.Color color = org.bukkit.Color.fromRGB((int)awtColor.getRed(), (int)awtColor.getGreen(), (int)awtColor.getBlue());
                    potionMeta.setColor(color);
                }
                catch (Exception e) {
                    this.plugin.getLogger().warning("Invalid color format: " + colorHex);
                }
            }
            meta = potionMeta;
        }
        if (material.toString().endsWith("SHULKER_BOX") && section.contains("shulker-contents") && (contentsSection = section.getConfigurationSection("shulker-contents")) != null && meta instanceof BlockStateMeta) {
            BlockStateMeta blockStateMeta = (BlockStateMeta)meta;
            try {
                ShulkerBox shulkerBox = (ShulkerBox)blockStateMeta.getBlockState();
                Inventory shulkerInv = shulkerBox.getInventory();
                for (String slotKey : contentsSection.getKeys(false)) {
                    ItemStack shulkerItem;
                    int slot = Integer.parseInt(slotKey);
                    ConfigurationSection itemSection = contentsSection.getConfigurationSection(slotKey);
                    if (itemSection == null || (shulkerItem = this.createItemFromConfig(itemSection)) == null) continue;
                    shulkerInv.setItem(slot, shulkerItem);
                }
                blockStateMeta.setBlockState((BlockState)shulkerBox);
                meta = blockStateMeta;
            }
            catch (Exception shulkerBox) { CoreLog.warn("CrateManager", shulkerBox); }
        }
        if (section.contains("trim") && meta instanceof ArmorMeta) {
            ConfigurationSection trimSection = section.getConfigurationSection("trim");
            String materialName2 = trimSection.getString("material");
            String patternName = trimSection.getString("pattern");
            ArmorMeta armorMeta = (ArmorMeta)meta;
            TrimMaterial trimMaterial = this.getTrimMaterialByName(materialName2);
            TrimPattern trimPattern = this.getTrimPatternByName(patternName);
            if (trimMaterial != null && trimPattern != null) {
                try {
                    armorMeta.setTrim(new ArmorTrim(trimMaterial, trimPattern));
                    meta = armorMeta;
                }
                catch (Exception exception) { CoreLog.warn("CrateManager", exception); }
            }
        }
        item.setItemMeta(meta);
        return item;
    }

    private TrimMaterial getTrimMaterialByName(String name) {
        switch (name.toLowerCase()) {
            case "quartz": {
                return TrimMaterial.QUARTZ;
            }
            case "iron": {
                return TrimMaterial.IRON;
            }
            case "netherite": {
                return TrimMaterial.NETHERITE;
            }
            case "redstone": {
                return TrimMaterial.REDSTONE;
            }
            case "copper": {
                return TrimMaterial.COPPER;
            }
            case "gold": {
                return TrimMaterial.GOLD;
            }
            case "emerald": {
                return TrimMaterial.EMERALD;
            }
            case "diamond": {
                return TrimMaterial.DIAMOND;
            }
            case "lapis": {
                return TrimMaterial.LAPIS;
            }
            case "amethyst": {
                return TrimMaterial.AMETHYST;
            }
        }
        return null;
    }

    private TrimPattern getTrimPatternByName(String name) {
        switch (name.toLowerCase()) {
            case "sentry": {
                return TrimPattern.SENTRY;
            }
            case "dune": {
                return TrimPattern.DUNE;
            }
            case "coast": {
                return TrimPattern.COAST;
            }
            case "wild": {
                return TrimPattern.WILD;
            }
            case "ward": {
                return TrimPattern.WARD;
            }
            case "eye": {
                return TrimPattern.EYE;
            }
            case "vex": {
                return TrimPattern.VEX;
            }
            case "tide": {
                return TrimPattern.TIDE;
            }
            case "snout": {
                return TrimPattern.SNOUT;
            }
            case "rib": {
                return TrimPattern.RIB;
            }
            case "spire": {
                return TrimPattern.SPIRE;
            }
            case "wayfinder": {
                return TrimPattern.WAYFINDER;
            }
            case "shaper": {
                return TrimPattern.SHAPER;
            }
            case "silence": {
                return TrimPattern.SILENCE;
            }
            case "raiser": {
                return TrimPattern.RAISER;
            }
            case "host": {
                return TrimPattern.HOST;
            }
        }
        return null;
    }

    public CrateData getCrate(String name) {
        CrateData data = this.crates.get(name.toLowerCase());
        if (data == null) {
            // empty if block
        }
        return data;
    }

    public Map<String, CrateData> getAllCrates() {
        return this.crates;
    }

    public void setCrateEffect(String crateName, String effect) {
        this.plugin.getDataManager().setCrateEffect(crateName, effect);
        CrateData data = this.crates.get(crateName.toLowerCase());
        if (data != null) {
            data.effect = effect.toUpperCase();
        }
    }

    public String getCrateEffect(String string) {
        CrateData crateData = this.crates.get(string.toLowerCase());
        if (crateData != null && crateData.effect != null) {
            return crateData.effect.toUpperCase();
        }
        String string2 = this.plugin.getDataManager().getCrateEffect(string);
        if (string2 != null) {
            return string2.toUpperCase();
        }
        return "CHOOSE";
    }

    public void removeCrateEffect(String crateName) {
        this.plugin.getDataManager().removeCrateEffect(crateName);
        CrateData data = this.crates.get(crateName.toLowerCase());
        if (data != null) {
            File file = new File(this.plugin.getDataFolder(), "crates/" + crateName + ".yml");
            if (file.exists()) {
                String configEffect;
                String rootKey;
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                ConfigurationSection invSection = config.getConfigurationSection((rootKey = crateName + "-crate") + ".inventory");
                if (invSection == null) {
                    invSection = config.getConfigurationSection(crateName + ".inventory");
                }
                data.effect = invSection != null ? ((configEffect = invSection.getString("effect", "CHOOSE")).equalsIgnoreCase("ROLLING") ? "ROLLING" : configEffect.toUpperCase()) : "CHOOSE";
            } else {
                data.effect = "CHOOSE";
            }
        }
    }

    private ItemStack createItemFromConfig(ConfigurationSection configurationSection) {
        ItemStack itemStack = configurationSection.getItemStack("itemstack");
        if (itemStack != null) {
            return itemStack.clone();
        }
        return this.createItemFromConfigLegacy(configurationSection);
    }

    public static class CrateData {
        public String name;
        public String inventoryName;
        public String effect;
        public int rows;
        public ItemStack fillerItem;
        public List<Reward> rewards = new ArrayList<Reward>();
    }

    public static class Reward {
        public int slot;
        public ItemStack icon;
        public List<String> commands = new ArrayList<String>();
        public double chance = 100.0;
        public boolean broadcast = false;
    }
}

