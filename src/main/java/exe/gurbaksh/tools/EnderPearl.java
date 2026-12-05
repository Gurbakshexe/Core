package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class EnderPearl {
    private final Tools plugin;
    private final FileConfiguration config;
    private final ItemStack item;
    private final NamespacedKey usesKey;
    private final NamespacedKey createdKey;
    private final NamespacedKey expiresKey;
    private final NamespacedKey modeKey;
    private final NamespacedKey disabledKey;
    private final NamespacedKey ownerKey;
    private final int customModelData;
    private final Material material;
    private final DurabilityMode durabilityMode;
    private final int maxUses;
    private final String timeDuration;
    private final long durationMillis;

    public EnderPearl(Tools plugin) {
        this.plugin = plugin;
        File configFile = new File(String.valueOf(plugin.getDataFolder()) + "/Tools", "enderpearl.yml");
        this.config = YamlConfiguration.loadConfiguration((File)configFile);
        this.usesKey = new NamespacedKey((Plugin)plugin, "enderpearl_uses");
        this.createdKey = new NamespacedKey((Plugin)plugin, "enderpearl_created");
        this.expiresKey = new NamespacedKey((Plugin)plugin, "enderpearl_expires");
        this.modeKey = new NamespacedKey((Plugin)plugin, "enderpearl_mode");
        this.disabledKey = new NamespacedKey((Plugin)plugin, "enderpearl_disabled");
        this.ownerKey = new NamespacedKey((Plugin)plugin, "enderpearl_owner");
        String materialName = this.config.getString("material", "ENDER_PEARL");
        Material tempMaterial = Material.matchMaterial((String)materialName);
        this.material = tempMaterial == null ? Material.ENDER_PEARL : tempMaterial;
        this.customModelData = this.config.getInt("custom-model-data", 1000);
        String mode = this.config.getString("durability.mode", "infinite").toLowerCase();
        this.durabilityMode = DurabilityMode.fromString(mode);
        this.maxUses = this.config.getInt("durability.uses", 100);
        this.timeDuration = this.config.getString("durability.time", "3d");
        this.durationMillis = this.parseDuration(this.timeDuration);
        this.item = this.createItem();
    }

    private long parseDuration(String duration) {
        if (duration == null || duration.isEmpty()) {
            return 259200000L;
        }
        duration = duration.toLowerCase().trim();
        try {
            if (duration.endsWith("d")) {
                long days = Long.parseLong(duration.substring(0, duration.length() - 1));
                return days * 24L * 60L * 60L * 1000L;
            }
            if (duration.endsWith("h")) {
                long hours = Long.parseLong(duration.substring(0, duration.length() - 1));
                return hours * 60L * 60L * 1000L;
            }
            if (duration.endsWith("m")) {
                long minutes = Long.parseLong(duration.substring(0, duration.length() - 1));
                return minutes * 60L * 1000L;
            }
            if (duration.endsWith("w")) {
                long weeks = Long.parseLong(duration.substring(0, duration.length() - 1));
                return weeks * 7L * 24L * 60L * 60L * 1000L;
            }
            return Long.parseLong(duration) * 60L * 1000L;
        }
        catch (NumberFormatException e) {
            return 259200000L;
        }
    }

    private ItemStack createItem() {
        ItemStack enderPearl = new ItemStack(this.material);
        ItemMeta meta = enderPearl.getItemMeta();
        if (meta != null) {
            String displayName = this.config.getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f");
            meta.setDisplayName(ColorUtils.color(displayName));
            PersistentDataContainer container = meta.getPersistentDataContainer();
            container.set(this.modeKey, PersistentDataType.STRING, (Object)this.durabilityMode.name());
            long currentTime = System.currentTimeMillis();
            switch (this.durabilityMode.ordinal()) {
                case 0: {
                    container.set(this.usesKey, PersistentDataType.INTEGER, (Object)this.maxUses);
                    break;
                }
                case 1: {
                    container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                    container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
                    break;
                }
            }
            if (this.config.getBoolean("enchantments.enabled", false)) {
                ConfigurationSection enchantSection;
                if (this.config.contains("enchantments.list") && this.config.isList("enchantments.list")) {
                    List enchantList = this.config.getStringList("enchantments.list");
                    for (String enchantEntry : enchantList) {
                        try {
                            String[] parts = enchantEntry.split(":");
                            if (parts.length != 2) continue;
                            String enchantName = parts[0].trim();
                            int level = Integer.parseInt(parts[1].trim());
                            Enchantment enchant = Enchantment.getByName((String)enchantName);
                            if (enchant == null || !enchant.canEnchantItem(enderPearl)) continue;
                            meta.addEnchant(enchant, level, true);
                        }
                        catch (Exception parts) { CoreLog.warn("EnderPearl", parts); }
                    }
                } else if (this.config.contains("enchantments.list") && this.config.isConfigurationSection("enchantments.list") && (enchantSection = this.config.getConfigurationSection("enchantments.list")) != null) {
                    for (String enchantName : enchantSection.getKeys(false)) {
                        try {
                            Enchantment enchant = Enchantment.getByName((String)enchantName);
                            if (enchant == null) continue;
                            int level = enchantSection.getInt(enchantName, 1);
                            if (!enchant.canEnchantItem(enderPearl)) continue;
                            meta.addEnchant(enchant, level, true);
                        }
                        catch (Exception exception) { CoreLog.warn("EnderPearl", exception); }
                    }
                }
            }
            meta.setCustomModelData(Integer.valueOf(this.customModelData));
            this.updateLore(meta);
            enderPearl.setItemMeta(meta);
        }
        return enderPearl;
    }

    public ItemStack getItemForPlayer(Player player) {
        ItemStack freshPearl = this.item.clone();
        ItemMeta meta = freshPearl.getItemMeta();
        if (meta != null) {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (player != null) {
                container.set(this.ownerKey, PersistentDataType.STRING, (Object)player.getUniqueId().toString());
            }
            if (this.durabilityMode == DurabilityMode.TIME) {
                long currentTime = System.currentTimeMillis();
                container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
            }
            this.updateLore(meta, player);
            freshPearl.setItemMeta(meta);
        }
        return freshPearl;
    }

    public ItemStack getItemWithCustomDurability(Player player, String mode, int customUses, long customTime) {
        ItemStack freshPearl = this.item.clone();
        ItemMeta meta = freshPearl.getItemMeta();
        if (meta != null) {
            DurabilityMode newMode;
            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (player != null) {
                container.set(this.ownerKey, PersistentDataType.STRING, (Object)player.getUniqueId().toString());
            }
            switch (mode.toLowerCase()) {
                case "uses": {
                    newMode = DurabilityMode.USES;
                    container.set(this.usesKey, PersistentDataType.INTEGER, (Object)customUses);
                    break;
                }
                case "time": {
                    newMode = DurabilityMode.TIME;
                    long currentTime = System.currentTimeMillis();
                    container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                    container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + customTime));
                    break;
                }
                default: {
                    newMode = DurabilityMode.INFINITE;
                }
            }
            container.set(this.modeKey, PersistentDataType.STRING, (Object)newMode.name());
            this.updateLore(meta, player);
            freshPearl.setItemMeta(meta);
        }
        return freshPearl;
    }

    public void updateLore(ItemMeta meta) {
        this.updateLore(meta, null);
    }

    public void updateLore(ItemMeta meta, Player player) {
        List loreList = this.config.getStringList("lore");
        if (loreList.isEmpty()) {
            String loreText = this.config.getString("lore", "");
            if (!loreText.isEmpty()) {
                loreList.add(loreText);
            } else {
                loreList.add("&7Ender Pearl that never breaks");
                loreList.add("&8Self Destruct:");
                loreList.add("&8%durability%");
            }
        }
        ArrayList<String> translatedLore = new ArrayList<String>();
        String durabilityText = this.getDurabilityText(meta);
        String playerName = this.getPlayerNameFromMeta(meta);
        if (playerName == null && player != null) {
            playerName = player.getName();
        }
        if (playerName == null) {
            playerName = "Console";
        }
        for (String line : loreList) {
            String translatedLine = ColorUtils.color(line.replace("%durability%", durabilityText).replace("{player}", playerName));
            translatedLore.add(translatedLine);
        }
        meta.setLore(translatedLore);
    }

    private String getPlayerNameFromMeta(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String uuidStr = (String)container.get(this.ownerKey, PersistentDataType.STRING);
        if (uuidStr != null) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                Player player = Bukkit.getPlayer((UUID)uuid);
                if (player != null) {
                    return player.getName();
                }
                OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((UUID)uuid);
                if (offlinePlayer.getName() != null) {
                    return offlinePlayer.getName();
                }
            }
            catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private String getDurabilityText(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String modeStr = (String)container.get(this.modeKey, PersistentDataType.STRING);
        DurabilityMode currentMode = modeStr != null ? DurabilityMode.valueOf(modeStr) : this.durabilityMode;
        switch (currentMode.ordinal()) {
            case 0: {
                Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
                if (uses == null) {
                    uses = this.maxUses;
                }
                return "" + uses;
            }
            case 1: {
                long remaining;
                Long expiresAt = (Long)container.get(this.expiresKey, PersistentDataType.LONG);
                if (expiresAt == null) {
                    long currentTime = System.currentTimeMillis();
                    container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                    container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
                    expiresAt = currentTime + this.durationMillis;
                }
                if ((remaining = expiresAt - System.currentTimeMillis()) <= 0L) {
                    return "0m";
                }
                return this.formatTime(remaining);
            }
            case 2: {
                return "\u00a7f\u221e";
            }
        }
        return "";
    }

    private String formatTime(long millis) {
        if (millis <= 0L) {
            return "0m";
        }
        long days = millis / 86400000L;
        long hours = millis % 86400000L / 3600000L;
        long minutes = millis % 3600000L / 60000L;
        if (days > 0L) {
            return days + "d " + hours + "h " + minutes + "m";
        }
        if (hours > 0L) {
            return hours + "h " + minutes + "m";
        }
        return minutes + "m";
    }

    public boolean isExpired(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String modeStr = (String)container.get(this.modeKey, PersistentDataType.STRING);
        DurabilityMode currentMode = modeStr != null ? DurabilityMode.valueOf(modeStr) : this.durabilityMode;
        switch (currentMode.ordinal()) {
            case 0: {
                Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
                return uses != null && uses <= 0;
            }
            case 1: {
                Long expiresAt = (Long)container.get(this.expiresKey, PersistentDataType.LONG);
                if (expiresAt == null) {
                    return false;
                }
                return System.currentTimeMillis() > expiresAt;
            }
            case 2: {
                return false;
            }
        }
        return false;
    }

    public boolean hasUsesLeft(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
        if (uses == null) {
            return true;
        }
        return uses > 0;
    }

    public boolean decreaseUses(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
        if (uses == null || uses <= 0) {
            return false;
        }
        Integer n = uses;
        uses = uses - 1;
        container.set(this.usesKey, PersistentDataType.INTEGER, (Object)uses);
        this.updateLore(meta);
        return true;
    }

    public void handleExpiredTool(Player player, ItemStack item) {
        player.getInventory().remove(item);
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
        player.sendMessage(this.plugin.getLang("tool-expired", "tool_name", "\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f"));
    }

    public boolean isEnderPearl(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(this.modeKey, PersistentDataType.STRING);
    }

    public NamespacedKey getUsesKey() {
        return this.usesKey;
    }

    public NamespacedKey getCreatedKey() {
        return this.createdKey;
    }

    public NamespacedKey getExpiresKey() {
        return this.expiresKey;
    }

    public NamespacedKey getModeKey() {
        return this.modeKey;
    }

    public NamespacedKey getDisabledKey() {
        return this.disabledKey;
    }

    public NamespacedKey getOwnerKey() {
        return this.ownerKey;
    }

    public long getDurationMillis() {
        return this.durationMillis;
    }

    public int getMaxUses() {
        return this.maxUses;
    }

    public DurabilityMode getDurabilityMode() {
        return this.durabilityMode;
    }

    public int getCustomModelData() {
        return this.customModelData;
    }

    public FileConfiguration getConfig() {
        return this.config;
    }

    public Material getMaterial() {
        return this.material;
    }

    public String getTimeDuration() {
        return this.timeDuration;
    }

    public ItemStack getItem() {
        ItemStack freshPearl = this.item.clone();
        ItemMeta meta = freshPearl.getItemMeta();
        if (meta != null) {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (this.durabilityMode == DurabilityMode.TIME) {
                long currentTime = System.currentTimeMillis();
                container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
                this.updateLore(meta);
                freshPearl.setItemMeta(meta);
            }
        }
        return freshPearl;
    }

    public static enum DurabilityMode {
        USES("uses"),
        TIME("time"),
        INFINITE("infinite");

        private final String configName;

        private DurabilityMode(String configName) {
            this.configName = configName;
        }

        public static DurabilityMode fromString(String name) {
            for (DurabilityMode mode : DurabilityMode.values()) {
                if (!mode.configName.equalsIgnoreCase(name)) continue;
                return mode;
            }
            return INFINITE;
        }

        public String getConfigName() {
            return this.configName;
        }
    }
}

