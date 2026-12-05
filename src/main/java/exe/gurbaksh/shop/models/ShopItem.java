package exe.gurbaksh.shop.models;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

public class ShopItem {
    private Material material;
    private double price;
    private int amount;
    private String displayName;
    private List<String> lore;
    private List<String> originalLore;
    private int slot;
    private int page = 1;
    private Map<Enchantment, Integer> enchantments = new HashMap<Enchantment, Integer>();
    private String priceLore;
    private String serializedItemStack;
    private boolean useSerializedItem = false;
    private String potionEffect;
    private int potionDuration = 3600;
    private int potionAmplifier = 0;
    private boolean potionUpgraded = false;
    private List<String> purchaseCommands = new ArrayList<String>();

    public ShopItem(Material material, double price, int amount, String displayName, List<String> lore, int slot) {
        this.material = material;
        this.price = price;
        this.amount = amount;
        this.displayName = ColorUtils.color(displayName);
        this.slot = slot;
        this.originalLore = new ArrayList<String>();
        this.lore = new ArrayList<String>();
        if (lore != null) {
            for (String line : lore) {
                String translated = ColorUtils.color(line);
                this.originalLore.add(translated);
                this.lore.add(translated);
            }
        }
    }

    public void setPriceLore(String priceLore) {
        this.priceLore = ColorUtils.color(priceLore);
    }

    public String getPriceLore() {
        return this.priceLore;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getPage() {
        return this.page;
    }

    public void setSerializedItemStack(String serialized) {
        this.serializedItemStack = serialized;
        this.useSerializedItem = serialized != null && !serialized.isEmpty();
    }

    public String getSerializedItemStack() {
        return this.serializedItemStack;
    }

    public boolean shouldUseSerializedItem() {
        return this.useSerializedItem;
    }

    public void setPotionEffect(String effect) {
        this.potionEffect = effect;
    }

    public String getPotionEffect() {
        return this.potionEffect;
    }

    public void setPotionDuration(int duration) {
        this.potionDuration = duration;
    }

    public int getPotionDuration() {
        return this.potionDuration;
    }

    public void setPotionAmplifier(int amplifier) {
        this.potionAmplifier = amplifier;
    }

    public int getPotionAmplifier() {
        return this.potionAmplifier;
    }

    public void setPotionUpgraded(boolean upgraded) {
        this.potionUpgraded = upgraded;
    }

    public boolean isPotionUpgraded() {
        return this.potionUpgraded;
    }

    public void setPurchaseCommands(List<String> commands) {
        this.purchaseCommands = commands;
    }

    public List<String> getPurchaseCommands() {
        return this.purchaseCommands;
    }

    public void addPurchaseCommand(String command) {
        this.purchaseCommands.add(command);
    }

    public void addEnchantment(Enchantment enchantment, int level) {
        this.enchantments.put(enchantment, level);
    }

    public ItemStack getItemStack() {
        ItemStack item;
        if (this.useSerializedItem && this.serializedItemStack != null && !this.serializedItemStack.isEmpty()) {
            try {
                ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(this.serializedItemStack));
                BukkitObjectInputStream dataInput = new BukkitObjectInputStream((InputStream)inputStream);
                ItemStack item2 = (ItemStack)dataInput.readObject();
                dataInput.close();
                item2.setAmount(this.amount);
                ItemMeta meta = item2.getItemMeta();
                if (meta != null) {
                    boolean hasEnchantments;
                    if (this.displayName != null && !this.displayName.isEmpty()) {
                        meta.setDisplayName(this.displayName);
                    }
                    ArrayList<String> finalLore = new ArrayList<String>();
                    boolean bl = hasEnchantments = this.enchantments != null && !this.enchantments.isEmpty();
                    if (hasEnchantments) {
                        for (Map.Entry<Enchantment, Integer> entry : this.enchantments.entrySet()) {
                            String enchantName = this.getEnchantmentDisplayName(entry.getKey());
                            String romanLevel = this.toRoman(entry.getValue());
                            finalLore.add("\u00a77" + enchantName + " " + romanLevel);
                        }
                        if (this.originalLore != null && !this.originalLore.isEmpty()) {
                            finalLore.add("");
                        }
                    }
                    if (this.originalLore != null && !this.originalLore.isEmpty()) {
                        finalLore.addAll(this.originalLore);
                    }
                    if (this.priceLore != null && !this.priceLore.isEmpty()) {
                        if (!finalLore.isEmpty()) {
                            finalLore.add("");
                        }
                        finalLore.add(this.priceLore);
                    }
                    meta.setLore(finalLore);
                    if (meta.getItemFlags().contains(ItemFlag.HIDE_ENCHANTS)) {
                        meta.removeItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
                    }
                    item2.setItemMeta(meta);
                }
                return item2;
            }
            catch (Exception e) {
                CoreLog.error("ShopItem", e);
            }
        }
        if (this.potionEffect != null && !this.potionEffect.isEmpty()) {
            PotionMeta meta;
            Material potionMaterial = this.material;
            if (potionMaterial != Material.POTION && potionMaterial != Material.SPLASH_POTION && potionMaterial != Material.LINGERING_POTION) {
                potionMaterial = Material.POTION;
            }
            if ((meta = (PotionMeta)(item = new ItemStack(potionMaterial, this.amount)).getItemMeta()) != null) {
                boolean hasEnchantments;
                PotionEffectType effectType;
                String effectName = this.potionEffect;
                int amplifier = this.potionAmplifier;
                if (this.potionEffect.contains(":")) {
                    String[] parts = this.potionEffect.split(":");
                    effectName = parts[0];
                    try {
                        amplifier = Integer.parseInt(parts[1]) - 1;
                    }
                    catch (NumberFormatException numberFormatException) { CoreLog.debug("ShopItem", numberFormatException); }
                }
                if ((effectType = PotionEffectType.getByName((String)effectName)) == null) {
                    try {
                        effectType = PotionEffectType.getByKey((NamespacedKey)NamespacedKey.minecraft((String)effectName.toLowerCase()));
                    }
                    catch (Exception exception) { CoreLog.warn("ShopItem", exception); }
                }
                if (effectType != null) {
                    PotionEffect effect = new PotionEffect(effectType, this.potionDuration, amplifier);
                    meta.clearCustomEffects();
                    meta.addCustomEffect(effect, true);
                }
                if (effectType != null) {
                    String name = effectType.getName();
                    if (name.equals("STRENGTH")) {
                        meta.setColor(Color.fromRGB((int)255, (int)128, (int)0));
                    } else if (name.equals("SPEED")) {
                        meta.setColor(Color.fromRGB((int)0, (int)191, (int)255));
                    } else if (name.equals("REGENERATION")) {
                        meta.setColor(Color.fromRGB((int)255, (int)105, (int)180));
                    } else if (name.equals("INVISIBILITY")) {
                        meta.setColor(Color.fromRGB((int)255, (int)255, (int)255));
                    } else if (name.equals("LEAPING") || name.equals("JUMP_BOOST")) {
                        meta.setColor(Color.fromRGB((int)255, (int)255, (int)153));
                    } else if (name.equals("FIRE_RESISTANCE")) {
                        meta.setColor(Color.fromRGB((int)255, (int)128, (int)0));
                    } else if (name.equals("WATER_BREATHING")) {
                        meta.setColor(Color.fromRGB((int)0, (int)128, (int)255));
                    } else if (name.equals("NIGHT_VISION")) {
                        meta.setColor(Color.fromRGB((int)144, (int)238, (int)144));
                    } else if (name.equals("POISON")) {
                        meta.setColor(Color.fromRGB((int)50, (int)200, (int)50));
                    } else {
                        meta.setColor(Color.fromRGB((int)50, (int)200, (int)50));
                    }
                }
                if (this.displayName != null && !this.displayName.isEmpty()) {
                    meta.setDisplayName(this.displayName);
                }
                ArrayList<String> finalLore = new ArrayList<String>();
                boolean bl = hasEnchantments = this.enchantments != null && !this.enchantments.isEmpty();
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : this.enchantments.entrySet()) {
                        String enchantName = this.getEnchantmentDisplayName(entry.getKey());
                        String romanLevel = this.toRoman(entry.getValue());
                        finalLore.add("\u00a77" + enchantName + " " + romanLevel);
                    }
                    if (this.originalLore != null && !this.originalLore.isEmpty()) {
                        finalLore.add("");
                    }
                }
                if (this.originalLore != null && !this.originalLore.isEmpty()) {
                    finalLore.addAll(this.originalLore);
                }
                if (this.priceLore != null && !this.priceLore.isEmpty()) {
                    if (!finalLore.isEmpty()) {
                        finalLore.add("");
                    }
                    finalLore.add(this.priceLore);
                }
                meta.setLore(finalLore);
                if (!this.enchantments.isEmpty()) {
                    for (Map.Entry<Enchantment, Integer> entry : this.enchantments.entrySet()) {
                        meta.addEnchant(entry.getKey(), entry.getValue().intValue(), true);
                    }
                    meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
                }
                item.setItemMeta((ItemMeta)meta);
            }
        } else {
            item = new ItemStack(this.material, this.amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                boolean hasEnchantments;
                meta.setDisplayName(this.displayName);
                ArrayList<String> finalLore = new ArrayList<String>();
                boolean bl = hasEnchantments = this.enchantments != null && !this.enchantments.isEmpty();
                if (hasEnchantments) {
                    for (Map.Entry<Enchantment, Integer> entry : this.enchantments.entrySet()) {
                        String enchantName = this.getEnchantmentDisplayName(entry.getKey());
                        String romanLevel = this.toRoman(entry.getValue());
                        finalLore.add("\u00a77" + enchantName + " " + romanLevel);
                    }
                    if (this.originalLore != null && !this.originalLore.isEmpty()) {
                        finalLore.add("");
                    }
                }
                if (this.originalLore != null && !this.originalLore.isEmpty()) {
                    finalLore.addAll(this.originalLore);
                }
                if (this.priceLore != null && !this.priceLore.isEmpty()) {
                    if (!finalLore.isEmpty()) {
                        finalLore.add("");
                    }
                    finalLore.add(this.priceLore);
                }
                meta.setLore(finalLore);
                if (!this.enchantments.isEmpty()) {
                    for (Map.Entry<Enchantment, Integer> entry : this.enchantments.entrySet()) {
                        meta.addEnchant(entry.getKey(), entry.getValue().intValue(), true);
                    }
                    meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    public List<String> getOriginalLore() {
        return new ArrayList<String>(this.originalLore);
    }

    public void setOriginalLore(List<String> originalLore) {
        this.originalLore.clear();
        if (originalLore != null) {
            for (String line : originalLore) {
                this.originalLore.add(ColorUtils.color(line));
            }
        }
    }

    public void setLore(List<String> lore) {
        this.lore.clear();
        if (lore != null) {
            for (String line : lore) {
                this.lore.add(ColorUtils.color(line));
            }
        }
    }

    public double getPrice() {
        return this.price;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public int getSlot() {
        return this.slot;
    }

    public Material getMaterial() {
        return this.material;
    }

    public int getAmount() {
        return this.amount;
    }

    public List<String> getLore() {
        return new ArrayList<String>(this.lore);
    }

    public Map<Enchantment, Integer> getEnchantments() {
        return new HashMap<Enchantment, Integer>(this.enchantments);
    }

    private String getEnchantmentDisplayName(Enchantment enchant) {
        if (enchant == null) {
            return "Invalid";
        }
        switch (enchant.getKey().getKey()) {
            case "unbreaking": {
                return "Unbreaking";
            }
            case "protection": {
                return "Protection";
            }
            case "fire_protection": {
                return "Fire Protection";
            }
            case "feather_falling": {
                return "Feather Falling";
            }
            case "blast_protection": {
                return "Blast Protection";
            }
            case "projectile_protection": {
                return "Projectile Protection";
            }
            case "sharpness": {
                return "Sharpness";
            }
            case "bane_of_arthropods": {
                return "Bane of Arthropods";
            }
            case "smite": {
                return "Smite";
            }
            case "efficiency": {
                return "Efficiency";
            }
            case "fortune": {
                return "Fortune";
            }
            case "looting": {
                return "Looting";
            }
            case "power": {
                return "Power";
            }
            case "flame": {
                return "Flame";
            }
            case "infinity": {
                return "Infinity";
            }
            case "punch": {
                return "Punch";
            }
            case "aqua_affinity": {
                return "Aqua Affinity";
            }
            case "respiration": {
                return "Respiration";
            }
            case "thorns": {
                return "Thorns";
            }
            case "mending": {
                return "Mending";
            }
            case "silk_touch": {
                return "Silk Touch";
            }
            case "depth_strider": {
                return "Depth Strider";
            }
            case "frost_walker": {
                return "Frost Walker";
            }
            case "sweeping": {
                return "Sweeping Edge";
            }
            case "quick_charge": {
                return "Quick Charge";
            }
            case "multishot": {
                return "Multishot";
            }
            case "piercing": {
                return "Piercing";
            }
            case "loyalty": {
                return "Loyalty";
            }
            case "impaling": {
                return "Impaling";
            }
            case "riptide": {
                return "Riptide";
            }
            case "channeling": {
                return "Channeling";
            }
            case "swift_sneak": {
                return "Swift Sneak";
            }
            case "soul_speed": {
                return "Soul Speed";
            }
        }
        return enchant.getKey().getKey();
    }

    private String toRoman(int number) {
        switch (number) {
            case 1: {
                return "I";
            }
            case 2: {
                return "II";
            }
            case 3: {
                return "III";
            }
            case 4: {
                return "IV";
            }
            case 5: {
                return "V";
            }
            case 6: {
                return "VI";
            }
            case 7: {
                return "VII";
            }
            case 8: {
                return "VIII";
            }
            case 9: {
                return "IX";
            }
            case 10: {
                return "X";
            }
        }
        return String.valueOf(number);
    }
}

