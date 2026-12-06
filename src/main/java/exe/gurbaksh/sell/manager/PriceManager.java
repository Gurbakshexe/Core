package exe.gurbaksh.sell.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.sell.utils.SellOptimizationGuard;
import exe.gurbaksh.sell.models.PriceModel;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public class PriceManager {
    private final Map<String, PriceModel> priceCategories = new HashMap<String, PriceModel>();
    private final Map<String, Double> enchantedBookPrices = new HashMap<String, Double>();
    private final Map<String, Double> potionPrices = new HashMap<String, Double>();
    private final File pricesFolder = new File("plugins/Core/Sell/prices");

    public PriceManager() {
        this.loadAllPriceCategories();
    }

    public void loadAllPriceCategories() {
        if (!this.pricesFolder.exists()) {
            this.pricesFolder.mkdirs();
        }
        this.copyDefaultConfigsFromResources();
        SellOptimizationGuard.ensureCopperItems(this.pricesFolder);
        SellOptimizationGuard.ensureUpdatedItems(this.pricesFolder);
        File[] priceFiles = this.pricesFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (priceFiles != null && priceFiles.length > 0) {
            File[] var2 = priceFiles;
            int var3 = priceFiles.length;
            for (int var4 = 0; var4 < var3; ++var4) {
                File priceFile = var2[var4];
                String categoryName = priceFile.getName().replace(".yml", "");
                this.loadPriceCategory(categoryName, priceFile);
            }
        }
    }

    private void copyDefaultConfigsFromResources() {
        String[] defaultFiles;
        String[] var2 = defaultFiles = new String[]{"blocks.yml", "ores.yml", "tools.yml", "crops.yml", "books.yml", "fish.yml", "mobs.yml", "natural.yml", "potions.yml"};
        int var3 = defaultFiles.length;
        for (int var4 = 0; var4 < var3; ++var4) {
            String fileName = var2[var4];
            File targetFile = new File(this.pricesFolder, fileName);
            if (targetFile.exists()) continue;
            try {
                InputStream inputStream = this.getClass().getClassLoader().getResourceAsStream(fileName);
                if (inputStream == null) {
                    inputStream = this.getClass().getClassLoader().getResourceAsStream("Sell/prices/" + fileName);
                }
                if (inputStream == null) continue;
                Files.copy(inputStream, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                continue;
            }
            catch (Exception exception) { CoreLog.warn("PriceManager", exception); }
        }
    }

    private void loadPriceCategory(String categoryName, File priceFile) {
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)priceFile);
            PriceModel priceModel = new PriceModel(categoryName);
            if (config.contains("prices")) {
                int loaded = 0;
                int enchantedBooksLoaded = 0;
                int potionsLoaded = 0;
                for (String materialName : config.getConfigurationSection("prices").getKeys(false)) {
                    try {
                        double price = config.getDouble("prices." + materialName);
                        if (materialName.startsWith("ENCHANTED_BOOK:")) {
                            String enchantmentKey = materialName.substring(15);
                            this.enchantedBookPrices.put(enchantmentKey, price);
                            ++enchantedBooksLoaded;
                            continue;
                        }
                        if (!(materialName.startsWith("POTION:") || materialName.startsWith("SPLASH_POTION:") || materialName.startsWith("LINGERING_POTION:"))) {
                            Material material = Material.getMaterial((String)materialName.toUpperCase());
                            if (material == null) continue;
                            priceModel.addPrice(material, price);
                            ++loaded;
                            continue;
                        }
                        this.potionPrices.put(materialName, price);
                        ++potionsLoaded;
                    }
                    catch (Exception exception) { CoreLog.warn("PriceManager", exception); }
                }
            }
            this.priceCategories.put(categoryName, priceModel);
        }
        catch (Exception exception) { CoreLog.warn("PriceManager", exception); }
    }

    public Double getPrice(Material material) {
        PriceModel priceModel;
        Iterator<PriceModel> var2 = this.priceCategories.values().iterator();
        do {
            if (var2.hasNext()) continue;
            return null;
        } while (!(priceModel = var2.next()).hasPrice(material));
        return priceModel.getPrice(material);
    }

    public Double getPriceWithDurability(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return null;
        }
        Double basePrice = null;
        basePrice = item.getType() == Material.ENCHANTED_BOOK ? this.getEnchantedBookPrice(item) : (item.getType().toString().contains("POTION") ? this.getPotionPrice(item) : this.getPrice(item.getType()));
        if (basePrice == null || basePrice <= 0.0) {
            return null;
        }
        short maxDurability = item.getType().getMaxDurability();
        if (maxDurability > 0) {
            if (item.hasItemMeta() && item.getItemMeta().isUnbreakable()) {
                return basePrice;
            }
            int currentDurability = maxDurability - item.getDurability();
            double durabilityPercent = (double)currentDurability / (double)maxDurability;
            double multiplier = Math.max(0.05, durabilityPercent);
            return basePrice * multiplier;
        }
        return basePrice;
    }

    public Double getEnchantedBookPrice(ItemStack item) {
        if (item != null && item.getType() == Material.ENCHANTED_BOOK && item.hasItemMeta()) {
            EnchantmentStorageMeta meta = (EnchantmentStorageMeta)item.getItemMeta();
            if (!meta.hasStoredEnchants()) {
                return null;
            }
            Map enchants = meta.getStoredEnchants();
            if (enchants.isEmpty()) {
                return null;
            }
            Map.Entry enchant = (java.util.Map.Entry)enchants.entrySet().iterator().next();
            String enchantmentKey = this.getEnchantmentKey((Enchantment)enchant.getKey(), (Integer)enchant.getValue());
            return this.enchantedBookPrices.get(enchantmentKey);
        }
        return null;
    }

    public Double getPotionPrice(ItemStack item) {
        if (item != null && item.getType().toString().contains("POTION") && item.hasItemMeta() && item.getItemMeta() instanceof PotionMeta) {
            PotionMeta meta = (PotionMeta)item.getItemMeta();
            String potionKey = null;
            if (!meta.getCustomEffects().isEmpty()) {
                PotionEffect primaryEffect = (PotionEffect)meta.getCustomEffects().get(0);
                PotionEffectType effectType = primaryEffect.getType();
                potionKey = item.getType().name() + ":" + effectType.getKey().getKey().toUpperCase();
            } else {
                try {
                    if (meta.getBasePotionType() != null) {
                        PotionType baseType = meta.getBasePotionType();
                        potionKey = item.getType().name() + ":" + baseType.name();
                    }
                }
                catch (Exception var7) {
                    potionKey = item.getType().name() + ":WATER";
                }
            }
            if (potionKey != null) {
                return this.potionPrices.get(potionKey);
            }
        }
        return null;
    }

    private String getEnchantmentKey(Enchantment enchantment, int level) {
        String enchantName = enchantment.getKey().getKey().toUpperCase();
        return enchantName + "_" + level;
    }

    public boolean hasPrice(Material material) {
        PriceModel priceModel;
        Iterator<PriceModel> var2 = this.priceCategories.values().iterator();
        do {
            if (var2.hasNext()) continue;
            return false;
        } while (!(priceModel = var2.next()).hasPrice(material));
        return true;
    }

    public boolean hasEnchantedBookPrice(ItemStack item) {
        return this.getEnchantedBookPrice(item) != null;
    }

    public boolean hasPotionPrice(ItemStack item) {
        return this.getPotionPrice(item) != null;
    }

    public void reloadPrices() {
        this.priceCategories.clear();
        this.enchantedBookPrices.clear();
        this.potionPrices.clear();
        this.loadAllPriceCategories();
    }

    public Map<String, PriceModel> getPriceCategories() {
        return new HashMap<String, PriceModel>(this.priceCategories);
    }

    public Map<String, Double> getEnchantedBookPrices() {
        return new HashMap<String, Double>(this.enchantedBookPrices);
    }

    public Map<String, Double> getPotionPrices() {
        return new HashMap<String, Double>(this.potionPrices);
    }
}

