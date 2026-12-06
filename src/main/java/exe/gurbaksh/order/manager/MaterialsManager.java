package exe.gurbaksh.order.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.Order;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class MaterialsManager {
    private final Order plugin;
    private FileConfiguration materialsConfig;
    private FileConfiguration listMaterialsConfig;
    private File materialsFile;
    private File listMaterialsFile;
    private final List<SpecialItemEntry> allItems;
    private final Map<String, SpecialItemEntry> itemByIdentifier;
    private final Map<String, Material> specialTypeMapping = new HashMap<String, Material>();

    public MaterialsManager(Order plugin) {
        this.plugin = plugin;
        this.allItems = new ArrayList<SpecialItemEntry>();
        this.itemByIdentifier = new HashMap<String, SpecialItemEntry>();
        SpecialItemEntry.setPlugin(plugin);
        this.initSpecialItemsMapping();
        this.loadConfigs();
    }

    private void initSpecialItemsMapping() {
        this.specialTypeMapping.put("enchanted_books", Material.ENCHANTED_BOOK);
        this.specialTypeMapping.put("potions", Material.POTION);
        this.specialTypeMapping.put("tipped_arrows", Material.TIPPED_ARROW);
        this.specialTypeMapping.put("firework_rockets", Material.FIREWORK_ROCKET);
    }

    private void loadConfigs() {
        this.materialsFile = new File(this.plugin.getDataFolder(), "items.yml");
        this.materialsConfig = !this.materialsFile.exists() ? new YamlConfiguration() : YamlConfiguration.loadConfiguration((File)this.materialsFile);
        File guiFolder = new File(this.plugin.getDataFolder(), "gui");
        if (!guiFolder.exists()) {
            guiFolder.mkdirs();
        }
        this.listMaterialsFile = new File(guiFolder, "list-materials.yml");
        if (!this.listMaterialsFile.exists()) {
            this.plugin.saveResource("gui/list-materials.yml", false);
        }
        this.listMaterialsConfig = YamlConfiguration.loadConfiguration((File)this.listMaterialsFile);
        this.loadAllItems();
    }

    private void loadAllItems() {
        this.allItems.clear();
        this.itemByIdentifier.clear();
        int normalLoaded = this.loadNormalMaterials();
        int specialLoaded = this.loadSpecialItems();
        if (this.allItems.isEmpty()) {
            this.loadAllMinecraftMaterials();
        }
        HashMap<ItemType, Integer> typeCount = new HashMap<ItemType, Integer>();
        for (SpecialItemEntry object : this.allItems) {
            typeCount.put(object.type, typeCount.getOrDefault((Object)object.type, 0) + 1);
        }
        for (Map.Entry entry : typeCount.entrySet()) {
        }
        if (!this.allItems.isEmpty()) {
            for (int i = 0; i < Math.min(10, this.allItems.size()); ++i) {
                SpecialItemEntry specialItemEntry = this.allItems.get(i);
            }
        }
    }

    private int loadNormalMaterials() {
        int loaded = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(this.materialsFile));){
            String line;
            while ((line = reader.readLine()) != null) {
                if ((line = line.trim()).isEmpty() || line.startsWith("#")) continue;
                if (line.endsWith(":")) {
                    String materialName = line.substring(0, line.length() - 1).trim();
                    if (this.specialTypeMapping.containsKey(materialName.toLowerCase())) continue;
                    this.loadMaterial(materialName, loaded);
                    ++loaded;
                    continue;
                }
                this.loadMaterial(line, loaded);
                ++loaded;
            }
        }
        catch (IOException iOException) { CoreLog.warn("MaterialsManager", iOException); }
        return loaded;
    }

    private int loadSpecialItems() {
        int loaded = 0;
        try {
            String currentCategory = null;
            Material currentBaseMaterial = null;
            ItemType currentType = null;
            try (BufferedReader reader = new BufferedReader(new FileReader(this.materialsFile));){
                String line;
                while ((line = reader.readLine()) != null) {
                    if ((line = line.trim()).isEmpty() || line.startsWith("#")) continue;
                    if (line.endsWith(":")) {
                        String category = line.substring(0, line.length() - 1).trim();
                        if (this.specialTypeMapping.containsKey(category.toLowerCase())) {
                            currentCategory = category.toLowerCase();
                            currentBaseMaterial = this.specialTypeMapping.get(currentCategory);
                            currentType = this.getItemTypeFromCategory(currentCategory);
                            continue;
                        }
                        currentCategory = null;
                        currentBaseMaterial = null;
                        currentType = null;
                        continue;
                    }
                    if (currentCategory == null || currentBaseMaterial == null || currentType == null) continue;
                    String itemName = line.trim();
                    if (itemName.startsWith("-")) {
                        itemName = itemName.substring(1).trim();
                    }
                    if (itemName.isEmpty()) continue;
                    SpecialItemEntry entry = new SpecialItemEntry(currentType, currentBaseMaterial, itemName, this.formatItemName(currentCategory, itemName), 100.0);
                    this.allItems.add(entry);
                    this.itemByIdentifier.put(entry.getIdentifier(), entry);
                    ++loaded;
                }
            }
        }
        catch (IOException iOException) { CoreLog.warn("MaterialsManager", iOException); }
        return loaded;
    }

    private ItemType getItemTypeFromCategory(String category) {
        switch (category.toLowerCase()) {
            case "enchanted_books": {
                return ItemType.ENCHANTED_BOOK;
            }
            case "potions": {
                return ItemType.POTION;
            }
            case "tipped_arrows": {
                return ItemType.TIPPED_ARROW;
            }
            case "firework_rockets": {
                return ItemType.FIREWORK_ROCKET;
            }
        }
        return ItemType.NORMAL_ITEM;
    }

    private void loadMaterial(String materialName, int index) {
        if (materialName == null || materialName.isEmpty()) {
            return;
        }
        if (materialName.endsWith(":")) {
            materialName = materialName.substring(0, materialName.length() - 1).trim();
        }
        try {
            Material material = Material.getMaterial((String)materialName.toUpperCase());
            if (material != null && material.isItem()) {
                SpecialItemEntry entry = new SpecialItemEntry(material, 100.0);
                this.allItems.add(entry);
                this.itemByIdentifier.put(entry.getIdentifier(), entry);
            }
        }
        catch (Exception exception) { CoreLog.warn("MaterialsManager", exception); }
    }

    private void loadAllMinecraftMaterials() {
        for (Material material : Material.values()) {
            if (!material.isItem() || material == Material.AIR) continue;
            SpecialItemEntry entry = new SpecialItemEntry(material, 100.0);
            this.allItems.add(entry);
            this.itemByIdentifier.put(entry.getIdentifier(), entry);
        }
    }

    private String formatItemName(String category, String itemName) {
        Object formattedCategory = category.substring(0, 1).toUpperCase() + category.substring(1);
        formattedCategory = ((String)formattedCategory).replace("_", " ");
        String formattedName = itemName.replace("_", " ").toLowerCase();
        String[] words = formattedName.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return result.toString().trim() + " (" + (String)formattedCategory + ")";
    }

    public String getListMaterialsTitle(int page) {
        String title = this.listMaterialsConfig.getString("list-materials.title", "&8\u1d0f\u0280\u1d05\u1d07\u0280s -> Select Item");
        return ColorUtils.color(title);
    }

    public int getListMaterialsRows() {
        return this.listMaterialsConfig.getInt("list-materials.rows", 6);
    }

    public Map<String, Object> getListMaterialsItems() {
        HashMap<String, Object> items = new HashMap<String, Object>();
        ConfigurationSection itemsSection = this.listMaterialsConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            ConfigurationSection nextSection;
            ConfigurationSection filterSection;
            ConfigurationSection sortSection;
            ConfigurationSection searchSection;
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
            if (itemsSection.contains("search") && (searchSection = itemsSection.getConfigurationSection("search")) != null) {
                HashMap<String, Object> search = new HashMap<String, Object>();
                search.put("material", searchSection.getString("material", "OAK_SIGN"));
                search.put("slot", searchSection.getInt("slot", 50));
                search.put("name", searchSection.getString("name", "&#00fc88s\u1d07\u1d00\u0280\u1d04\u029c"));
                search.put("lore", searchSection.getStringList("lore"));
                items.put("search", search);
            }
            if (itemsSection.contains("sort") && (sortSection = itemsSection.getConfigurationSection("sort")) != null) {
                HashMap<String, Object> sort = new HashMap<String, Object>();
                sort.put("material", sortSection.getString("material", "CAULDRON"));
                sort.put("slot", sortSection.getInt("slot", 48));
                sort.put("name", sortSection.getString("name", "&#00fc88Sort"));
                sort.put("active_prefix", sortSection.getString("active_prefix", "&#00fc88\u25cf "));
                sort.put("inactive_prefix", sortSection.getString("inactive_prefix", "&f\u25cf "));
                sort.put("keys", sortSection.getStringList("keys"));
                sort.put("options", sortSection.getStringList("options"));
                items.put("sort", sort);
            }
            if (itemsSection.contains("filter") && (filterSection = itemsSection.getConfigurationSection("filter")) != null) {
                HashMap<String, Object> filter = new HashMap<String, Object>();
                filter.put("material", filterSection.getString("material", "HOPPER"));
                filter.put("slot", filterSection.getInt("slot", 49));
                filter.put("name", filterSection.getString("name", "&#00fc88Filter"));
                filter.put("active_prefix", filterSection.getString("active_prefix", "&#00fc88\u25cf "));
                filter.put("inactive_prefix", filterSection.getString("inactive_prefix", "&f\u25cf "));
                filter.put("keys", filterSection.getStringList("keys"));
                filter.put("options", filterSection.getStringList("options"));
                items.put("filter", filter);
            }
            if (itemsSection.contains("next-page") && (nextSection = itemsSection.getConfigurationSection("next-page")) != null) {
                HashMap<String, Object> nextPage = new HashMap<String, Object>();
                nextPage.put("material", nextSection.getString("material", "ARROW"));
                nextPage.put("displayname", nextSection.getString("displayname", "&#00fc88\u0274\u1d07x\u1d1b"));
                nextPage.put("lore", nextSection.getStringList("lore"));
                items.put("next-page", nextPage);
            }
        } else {
            HashMap<String, Object> prevPage = new HashMap<String, Object>();
            prevPage.put("material", "ARROW");
            prevPage.put("displayname", "&#00fc88\u1d18\u0280\u1d07\u1d20\u026a\u1d0f\u1d1c\ua731");
            prevPage.put("lore", Arrays.asList("&fClick to go to the previous page"));
            HashMap<String, Object> nextPage = new HashMap<String, Object>();
            nextPage.put("material", "ARROW");
            nextPage.put("displayname", "&#00fc88\u0274\u1d07x\u1d1b");
            nextPage.put("lore", Arrays.asList("&fClick to go to the next page"));
            items.put("previous-page-slot", 45);
            items.put("previous-page", prevPage);
            items.put("next-page-slot", 53);
            items.put("next-page", nextPage);
        }
        return items;
    }

    public List<SpecialItemEntry> getAllItems() {
        return new ArrayList<SpecialItemEntry>(this.allItems);
    }

    public List<SpecialItemEntry> getItemsPage(int page, int itemsPerPage) {
        int start = (page - 1) * itemsPerPage;
        int end = Math.min(start + itemsPerPage, this.allItems.size());
        if (start >= this.allItems.size() || start < 0) {
            return new ArrayList<SpecialItemEntry>();
        }
        return this.allItems.subList(start, end);
    }

    public int getTotalPages(int itemsPerPage) {
        return Math.max(1, (int)Math.ceil((double)this.allItems.size() / (double)itemsPerPage));
    }

    public SpecialItemEntry getItemByIdentifier(String identifier) {
        return this.itemByIdentifier.getOrDefault(identifier, null);
    }

    public SpecialItemEntry getNormalItem(Material material) {
        String identifier = material.name();
        return this.itemByIdentifier.get(identifier);
    }

    public ItemStack getItemStackForGUI(SpecialItemEntry entry) {
        if (entry == null) {
            return new ItemStack(Material.STONE);
        }
        return entry.itemStack.clone();
    }

    public ItemStack getOrderItemStack(SpecialItemEntry entry, int amount) {
        if (entry == null) {
            return new ItemStack(Material.STONE, amount);
        }
        ItemStack item = entry.itemStack.clone();
        item.setAmount(amount);
        return item;
    }

    public double getItemPrice(SpecialItemEntry entry) {
        return entry != null ? entry.price : 100.0;
    }

    public void setItemPrice(SpecialItemEntry entry, double price) {
        if (entry != null) {
            // empty if block
        }
    }

    public void reloadConfig() {
        this.loadConfigs();
    }

    public void debugInfo() {
        HashMap<ItemType, Integer> counts = new HashMap<ItemType, Integer>();
        for (SpecialItemEntry entry : this.allItems) {
            counts.put(entry.type, counts.getOrDefault((Object)entry.type, 0) + 1);
        }
        for (Map.Entry entry : counts.entrySet()) {
        }
    }

    public static class SpecialItemEntry {
        public final ItemType type;
        public final Material baseMaterial;
        public final String subType;
        public final String displayName;
        public final double price;
        public ItemStack itemStack;
        private static Order plugin;

        public static void setPlugin(Order pluginInstance) {
            plugin = pluginInstance;
        }

        public SpecialItemEntry(ItemType type, Material baseMaterial, String subType, String displayName, double price) {
            this.type = type;
            this.baseMaterial = baseMaterial;
            this.subType = subType;
            this.displayName = displayName;
            this.price = price;
            this.itemStack = this.createItemStack();
        }

        public SpecialItemEntry(Material material, double price) {
            this.type = ItemType.NORMAL_ITEM;
            this.baseMaterial = material;
            this.subType = "";
            this.displayName = this.formatMaterialName(material.name());
            this.price = price;
            this.itemStack = new ItemStack(material, 1);
        }

        private ItemStack createItemStack() {
            ItemStack item = new ItemStack(this.baseMaterial, 1);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                block9: {
                    PotionMeta potionMeta;
                    meta.setDisplayName(ColorUtils.color(this.displayName));
                    ArrayList lore = new ArrayList();
                    if (!this.subType.isEmpty()) {
                        // empty if block
                    }
                    meta.setLore(lore);
                    if (this.type == ItemType.POTION && meta instanceof PotionMeta) {
                        potionMeta = (PotionMeta)meta;
                        this.createPotion(potionMeta, this.subType);
                    }
                    if (this.type == ItemType.TIPPED_ARROW && meta instanceof PotionMeta) {
                        potionMeta = (PotionMeta)meta;
                        this.createPotion(potionMeta, this.subType);
                    }
                    if (this.type == ItemType.ENCHANTED_BOOK && meta instanceof EnchantmentStorageMeta) {
                        EnchantmentStorageMeta esm = (EnchantmentStorageMeta)meta;
                        try {
                            String[] parts = this.subType.split("_");
                            if (parts.length < 2) break block9;
                            String enchantName = parts[0];
                            int level = Integer.parseInt(parts[1]);
                            for (Enchantment enchant : Enchantment.values()) {
                                if (!enchant.getKey().getKey().equalsIgnoreCase(enchantName)) continue;
                                esm.addStoredEnchant(enchant, level, true);
                                break;
                            }
                        }
                        catch (Exception e) {
                            if (plugin != null) {
                                // empty if block
                            }
                        }
                    }
                }
                item.setItemMeta(meta);
            }
            return item;
        }

        private void createPotion(PotionMeta potionMeta, String potionName) {
            try {
                if (plugin != null) {
                    // empty if block
                }
                String cleanName = potionName;
                boolean isSplash = cleanName.startsWith("SPLASH_");
                boolean isLingering = cleanName.startsWith("LINGERING_");
                if (isSplash) {
                    cleanName = cleanName.substring(7);
                } else if (isLingering) {
                    cleanName = cleanName.substring(10);
                }
                int duration = 3600;
                int amplifier = 0;
                if (cleanName.startsWith("LONG_")) {
                    duration = 9600;
                    cleanName = cleanName.substring(5);
                } else if (cleanName.startsWith("STRONG_")) {
                    amplifier = 1;
                    cleanName = cleanName.substring(7);
                }
                if (cleanName.equals("WATER") || cleanName.equals("MUNDANE") || cleanName.equals("THICK") || cleanName.equals("AWKWARD") || cleanName.equals("UNCRAFTABLE")) {
                    Color color = this.getOriginalMinecraftColor(cleanName);
                    potionMeta.setColor(color);
                    return;
                }
                PotionEffectType effectType = this.getPotionEffectTypeFromName(cleanName);
                if (effectType != null) {
                    PotionEffect effect = new PotionEffect(effectType, duration, amplifier, true, true, true);
                    potionMeta.addCustomEffect(effect, true);
                    Color color = this.getOriginalMinecraftColor(effectType);
                    potionMeta.setColor(color);
                } else {
                    for (PotionEffectType type : PotionEffectType.values()) {
                        if (type == null || !type.getName().equalsIgnoreCase(cleanName)) continue;
                        PotionEffect effect = new PotionEffect(type, duration, amplifier, true, true, true);
                        potionMeta.addCustomEffect(effect, true);
                        Color color = this.getOriginalMinecraftColor(type);
                        potionMeta.setColor(color);
                        return;
                    }
                    Color color = this.tryFindPotionColor(cleanName);
                    if (color != null) {
                        potionMeta.setColor(color);
                    } else {
                        potionMeta.setColor(Color.fromRGB((int)162, (int)0, (int)255));
                    }
                }
            }
            catch (Exception e) {
                if (plugin != null) {
                    // empty if block
                }
                potionMeta.setColor(Color.fromRGB((int)162, (int)0, (int)255));
            }
        }

        private Color tryFindPotionColor(String potionName) {
            HashMap<String, Color> colorMapping = new HashMap<String, Color>();
            colorMapping.put("NIGHT_VISION", Color.fromRGB((int)0, (int)0, (int)51));
            colorMapping.put("INVISIBILITY", Color.fromRGB((int)127, (int)131, (int)146));
            colorMapping.put("JUMP", Color.fromRGB((int)34, (int)255, (int)76));
            colorMapping.put("LEAPING", Color.fromRGB((int)34, (int)255, (int)76));
            colorMapping.put("FIRE_RESISTANCE", Color.fromRGB((int)228, (int)154, (int)58));
            colorMapping.put("SPEED", Color.fromRGB((int)124, (int)175, (int)198));
            colorMapping.put("SWIFTNESS", Color.fromRGB((int)124, (int)175, (int)198));
            colorMapping.put("SLOWNESS", Color.fromRGB((int)90, (int)108, (int)129));
            colorMapping.put("TURTLE_MASTER", Color.fromRGB((int)100, (int)150, (int)100));
            colorMapping.put("WATER_BREATHING", Color.fromRGB((int)46, (int)82, (int)153));
            colorMapping.put("HEALING", Color.fromRGB((int)248, (int)36, (int)35));
            colorMapping.put("HARMING", Color.fromRGB((int)67, (int)10, (int)9));
            colorMapping.put("STRENGTH", Color.fromRGB((int)147, (int)36, (int)35));
            colorMapping.put("POISON", Color.fromRGB((int)78, (int)147, (int)49));
            colorMapping.put("REGENERATION", Color.fromRGB((int)205, (int)92, (int)171));
            colorMapping.put("WEAKNESS", Color.fromRGB((int)72, (int)77, (int)72));
            colorMapping.put("LUCK", Color.fromRGB((int)51, (int)153, (int)0));
            colorMapping.put("SLOW_FALLING", Color.fromRGB((int)255, (int)255, (int)255));
            String upperName = potionName.toUpperCase();
            if (colorMapping.containsKey(upperName)) {
                return (Color)colorMapping.get(upperName);
            }
            return null;
        }

        private Color getOriginalMinecraftColor(String potionName) {
            switch (potionName.toUpperCase()) {
                case "WATER": {
                    return Color.fromRGB((int)59, (int)92, (int)188);
                }
                case "MUNDANE": {
                    return Color.fromRGB((int)60, (int)60, (int)60);
                }
                case "THICK": {
                    return Color.fromRGB((int)67, (int)10, (int)9);
                }
                case "AWKWARD": {
                    return Color.fromRGB((int)56, (int)56, (int)207);
                }
                case "UNCRAFTABLE": {
                    return Color.fromRGB((int)67, (int)10, (int)9);
                }
            }
            return Color.fromRGB((int)162, (int)0, (int)255);
        }

        private Color getOriginalMinecraftColor(PotionEffectType effectType) {
            String effectName;
            if (effectType == null) {
                return Color.fromRGB((int)162, (int)0, (int)255);
            }
            switch (effectName = effectType.getName().toUpperCase()) {
                case "NIGHT_VISION": {
                    return Color.fromRGB((int)0, (int)0, (int)51);
                }
                case "INVISIBILITY": {
                    return Color.fromRGB((int)127, (int)131, (int)146);
                }
                case "JUMP_BOOST": {
                    return Color.fromRGB((int)34, (int)255, (int)76);
                }
                case "FIRE_RESISTANCE": {
                    return Color.fromRGB((int)228, (int)154, (int)58);
                }
                case "SPEED": {
                    return Color.fromRGB((int)124, (int)175, (int)198);
                }
                case "SLOWNESS": {
                    return Color.fromRGB((int)90, (int)108, (int)129);
                }
                case "TURTLE_MASTER": {
                    return Color.fromRGB((int)100, (int)150, (int)100);
                }
                case "WATER_BREATHING": {
                    return Color.fromRGB((int)46, (int)82, (int)153);
                }
                case "INSTANT_HEALTH": {
                    return Color.fromRGB((int)248, (int)36, (int)35);
                }
                case "HARM": {
                    return Color.fromRGB((int)67, (int)10, (int)9);
                }
                case "STRENGTH": {
                    return Color.fromRGB((int)147, (int)36, (int)35);
                }
                case "SLOW_FALLING": {
                    return Color.fromRGB((int)255, (int)255, (int)255);
                }
                case "LUCK": {
                    return Color.fromRGB((int)51, (int)153, (int)0);
                }
                case "POISON": {
                    return Color.fromRGB((int)78, (int)147, (int)49);
                }
                case "REGENERATION": {
                    return Color.fromRGB((int)205, (int)92, (int)171);
                }
                case "WEAKNESS": {
                    return Color.fromRGB((int)72, (int)77, (int)72);
                }
            }
            if (effectType.getColor() != null) {
                return effectType.getColor();
            }
            return Color.fromRGB((int)162, (int)0, (int)255);
        }

        private PotionEffectType getPotionEffectTypeFromName(String potionName) {
            HashMap<String, PotionEffectType> potionMapping = new HashMap<String, PotionEffectType>();
            potionMapping.put("NIGHT_VISION", PotionEffectType.NIGHT_VISION);
            potionMapping.put("INVISIBILITY", PotionEffectType.INVISIBILITY);
            potionMapping.put("JUMP", PotionEffectType.JUMP_BOOST);
            potionMapping.put("LEAPING", PotionEffectType.JUMP_BOOST);
            potionMapping.put("FIRE_RESISTANCE", PotionEffectType.FIRE_RESISTANCE);
            potionMapping.put("SPEED", PotionEffectType.SPEED);
            potionMapping.put("SWIFTNESS", PotionEffectType.SPEED);
            potionMapping.put("SLOWNESS", PotionEffectType.SLOWNESS);
            potionMapping.put("WATER_BREATHING", PotionEffectType.WATER_BREATHING);
            potionMapping.put("HEALING", PotionEffectType.INSTANT_HEALTH);
            potionMapping.put("STRENGTH", PotionEffectType.STRENGTH);
            potionMapping.put("POISON", PotionEffectType.POISON);
            potionMapping.put("REGENERATION", PotionEffectType.REGENERATION);
            potionMapping.put("WEAKNESS", PotionEffectType.WEAKNESS);
            potionMapping.put("LUCK", PotionEffectType.LUCK);
            potionMapping.put("SLOW_FALLING", PotionEffectType.SLOW_FALLING);
            String upperName = potionName.toUpperCase();
            if (potionMapping.containsKey(upperName)) {
                return (PotionEffectType)potionMapping.get(upperName);
            }
            try {
                return PotionEffectType.getByName((String)upperName);
            }
            catch (Exception exception) {
                return null;
            }
        }

        private String formatMaterialName(String materialName) {
            String[] words = materialName.toLowerCase().split("_");
            StringBuilder formatted = new StringBuilder();
            for (String word : words) {
                if (word.isEmpty()) continue;
                formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
            }
            return formatted.toString().trim();
        }

        public String getIdentifier() {
            if (this.type == ItemType.NORMAL_ITEM) {
                return this.baseMaterial.name();
            }
            return this.type.name() + ":" + this.subType;
        }

        public String toString() {
            return this.displayName + " (" + String.valueOf((Object)this.type) + ")";
        }
    }

    public static enum ItemType {
        ENCHANTED_BOOK,
        POTION,
        TIPPED_ARROW,
        FIREWORK_ROCKET,
        NORMAL_ITEM;

    }
}

