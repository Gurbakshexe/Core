package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;

public class WaterBucket {
    private final Tools plugin;
    private final FileConfiguration config;
    private final ItemStack item;
    private final NamespacedKey usesKey;
    private final NamespacedKey createdKey;
    private final NamespacedKey expiresKey;
    private final NamespacedKey modeKey;
    private final NamespacedKey ownerKey;
    private final int customModelData;
    private final Material material;
    private final Sound soundType;
    private final float soundVolume;
    private final float soundPitch;
    private final Particle mainParticle;
    private final int mainParticleCount;
    private final Particle additionalParticle;
    private final int additionalParticleCount;
    private final DurabilityMode durabilityMode;
    private final int maxUses;
    private final String timeDuration;
    private final long durationMillis;

    public WaterBucket(Tools plugin) {
        this.plugin = plugin;
        File configFile = new File(String.valueOf(plugin.getDataFolder()) + "/Tools", "waterbucket.yml");
        this.config = YamlConfiguration.loadConfiguration((File)configFile);
        this.usesKey = new NamespacedKey((Plugin)plugin, "waterbucket_uses");
        this.createdKey = new NamespacedKey((Plugin)plugin, "waterbucket_created");
        this.expiresKey = new NamespacedKey((Plugin)plugin, "waterbucket_expires");
        this.modeKey = new NamespacedKey((Plugin)plugin, "waterbucket_mode");
        this.ownerKey = new NamespacedKey((Plugin)plugin, "waterbucket_owner");
        String materialName = this.config.getString("material", "WATER_BUCKET");
        Material tempMaterial = Material.matchMaterial((String)materialName);
        this.material = tempMaterial == null ? Material.WATER_BUCKET : tempMaterial;
        this.customModelData = this.config.getInt("custom-model-data", 1002);
        String mode = this.config.getString("durability.mode", "infinite").toLowerCase();
        this.durabilityMode = DurabilityMode.fromString(mode);
        this.maxUses = this.config.getInt("durability.uses", 100);
        this.timeDuration = this.config.getString("durability.time", "3d");
        this.durationMillis = this.parseDuration(this.timeDuration);
        String soundName = this.config.getString("sound.type", "ENTITY_GENERIC_SPLASH");
        this.soundType = this.getSoundByName(soundName);
        this.soundVolume = (float)this.config.getDouble("sound.volume", 1.0);
        this.soundPitch = (float)this.config.getDouble("sound.pitch", 1.0);
        String mainParticleName = this.config.getString("particle.type", "SPLASH");
        this.mainParticle = this.getParticleByName(mainParticleName);
        this.mainParticleCount = this.config.getInt("particle.count", 10);
        String additionalParticleName = this.config.getString("particle.additional-particle.type", "CLOUD");
        this.additionalParticle = this.getParticleByName(additionalParticleName);
        this.additionalParticleCount = this.config.getInt("particle.additional-particle.count", 5);
        this.item = this.createItem();
    }

    private long parseDuration(String duration) {
        if (duration == null || duration.isEmpty()) {
            return 259200000L;
        }
        duration = duration.toLowerCase().trim();
        try {
            if (duration.endsWith("d")) {
                return Long.parseLong(duration.substring(0, duration.length() - 1)) * 24L * 60L * 60L * 1000L;
            }
            if (duration.endsWith("h")) {
                return Long.parseLong(duration.substring(0, duration.length() - 1)) * 60L * 60L * 1000L;
            }
            if (duration.endsWith("m")) {
                return Long.parseLong(duration.substring(0, duration.length() - 1)) * 60L * 1000L;
            }
            if (duration.endsWith("w")) {
                return Long.parseLong(duration.substring(0, duration.length() - 1)) * 7L * 24L * 60L * 60L * 1000L;
            }
            return Long.parseLong(duration) * 60L * 1000L;
        }
        catch (NumberFormatException e) {
            return 259200000L;
        }
    }

    private Sound getSoundByName(String name) {
        if (name == null || name.isEmpty()) {
            return Sound.ENTITY_GENERIC_SPLASH;
        }
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)name.toLowerCase().replace("_", "."));
            Sound sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
        }
        catch (Exception exception) { CoreLog.warn("WaterBucket", exception); }
        switch (name.toUpperCase()) {
            case "ENTITY_GENERIC_SPLASH": {
                return Sound.ENTITY_GENERIC_SPLASH;
            }
            case "BLOCK_WATER_AMBIENT": {
                return Sound.BLOCK_WATER_AMBIENT;
            }
        }
        return Sound.ENTITY_GENERIC_SPLASH;
    }

    private Particle getParticleByName(String name) {
        if (name == null || name.isEmpty()) {
            return Particle.valueOf((String)"SPLASH");
        }
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)name.toLowerCase().replace("_", "."));
            Particle particle = (Particle)Registry.PARTICLE_TYPE.get(key);
            if (particle != null) {
                return particle;
            }
        }
        catch (Exception key) { CoreLog.warn("WaterBucket", key); }
        try {
            return Particle.valueOf((String)name.toUpperCase());
        }
        catch (IllegalArgumentException e) {
            return Particle.valueOf((String)"SPLASH");
        }
    }

    private ItemStack createItem() {
        ItemStack bucket = new ItemStack(this.material);
        ItemMeta meta = bucket.getItemMeta();
        if (meta != null) {
            String displayName = this.config.getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d21\u1d00\u1d1b\u1d07\u0280 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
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
            if (this.config.getBoolean("enchantments.enabled", true)) {
                List enchantList = this.config.getStringList("enchantments.list");
                for (String enchantEntry : enchantList) {
                    try {
                        String[] parts = enchantEntry.split(":");
                        if (parts.length != 2) continue;
                        Enchantment enchant = Enchantment.getByName((String)parts[0].trim());
                        int level = Integer.parseInt(parts[1].trim());
                        if (enchant == null || !enchant.canEnchantItem(bucket)) continue;
                        meta.addEnchant(enchant, level, true);
                    }
                    catch (Exception exception) { CoreLog.warn("WaterBucket", exception); }
                }
            }
            meta.setCustomModelData(Integer.valueOf(this.customModelData));
            this.updateLore(meta);
            bucket.setItemMeta(meta);
        }
        return bucket;
    }

    public ItemStack getItemForPlayer(Player player) {
        ItemStack freshBucket = this.item.clone();
        ItemMeta meta = freshBucket.getItemMeta();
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
            freshBucket.setItemMeta(meta);
        }
        return freshBucket;
    }

    public ItemStack getItemWithCustomDurability(Player player, String mode, int customUses, long customTime) {
        ItemStack freshBucket = this.item.clone();
        ItemMeta meta = freshBucket.getItemMeta();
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
            freshBucket.setItemMeta(meta);
        }
        return freshBucket;
    }

    public void updateLore(ItemMeta meta) {
        this.updateLore(meta, null);
    }

    public void updateLore(ItemMeta meta, Player player) {
        List loreList = this.config.getStringList("lore");
        if (loreList.isEmpty()) {
            loreList.add("&7Infinite Water Bucket");
            loreList.add("&8Durability: &f%durability%");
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
                return "" + (uses == null ? this.maxUses : uses);
            }
            case 1: {
                Long expiresAt = (Long)container.get(this.expiresKey, PersistentDataType.LONG);
                if (expiresAt == null) {
                    return "0m";
                }
                long remaining = expiresAt - System.currentTimeMillis();
                if (remaining <= 0L) {
                    return "0m";
                }
                return this.formatTime(remaining);
            }
            case 2: {
                return "\u221e";
            }
        }
        return "";
    }

    private String formatTime(long millis) {
        long days = millis / 86400000L;
        long hours = millis % 86400000L / 3600000L;
        long minutes = millis % 3600000L / 60000L;
        if (days > 0L) {
            return days + "d " + hours + "h";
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
                return expiresAt != null && System.currentTimeMillis() > expiresAt;
            }
        }
        return false;
    }

    public int getRemainingUses(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
        return uses != null ? uses : 0;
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
        player.sendMessage(this.plugin.getLang("tool-expired", "tool_name", "Water Bucket"));
    }

    public boolean isWaterBucket(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(this.modeKey, PersistentDataType.STRING);
    }

    public void useBucket(Player player, ItemStack bucketItem) {
        int remainingUses;
        ItemMeta meta = bucketItem.getItemMeta();
        if (meta == null) {
            return;
        }
        if (player.getWorld().getEnvironment() == World.Environment.NETHER) {
            player.sendMessage(this.plugin.getLang("water-in-nether"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        boolean isCreative = player.getGameMode() == GameMode.CREATIVE;
        PersistentDataContainer container = meta.getPersistentDataContainer();
        DurabilityMode currentMode = null;
        if (container.has(this.modeKey, PersistentDataType.STRING)) {
            String modeStr = (String)container.get(this.modeKey, PersistentDataType.STRING);
            try {
                currentMode = DurabilityMode.valueOf(modeStr);
            }
            catch (IllegalArgumentException e) {
                currentMode = this.durabilityMode;
            }
        } else {
            currentMode = this.durabilityMode;
        }
        if (this.config.getBoolean("sound.enabled", true)) {
            player.getWorld().playSound(player.getLocation(), this.soundType, this.soundVolume, this.soundPitch);
        }
        if (this.config.getBoolean("particle.enabled", true)) {
            Location loc = player.getLocation().add(0.0, 1.0, 0.0);
            player.getWorld().spawnParticle(this.mainParticle, loc, this.mainParticleCount, 0.5, 0.5, 0.5, 0.1);
            if (this.config.getBoolean("particle.additional-particle.enabled", true)) {
                player.getWorld().spawnParticle(this.additionalParticle, loc, this.additionalParticleCount, 0.3, 0.3, 0.3, 0.05);
            }
        }
        if (currentMode == DurabilityMode.USES && (remainingUses = this.getRemainingUses(meta)) <= 0) {
            this.handleExpiredTool(player, bucketItem);
            return;
        }
        RayTraceResult rayTrace = player.getWorld().rayTraceBlocks(player.getEyeLocation(), player.getEyeLocation().getDirection(), 5.0, FluidCollisionMode.NEVER, true);
        boolean used = false;
        if (rayTrace != null && rayTrace.getHitBlock() != null) {
            Block placeBlock;
            Block hitBlock = rayTrace.getHitBlock();
            BlockFace hitFace = rayTrace.getHitBlockFace();
            if (hitBlock.getType() == Material.WATER) {
                hitBlock.setType(Material.AIR);
                player.getWorld().playSound(hitBlock.getLocation(), Sound.ITEM_BUCKET_FILL, 1.0f, 1.0f);
                used = true;
            } else if (hitFace != null && (placeBlock = hitBlock.getRelative(hitFace)).getType() == Material.AIR) {
                if (placeBlock.getWorld().getEnvironment() == World.Environment.NETHER) {
                    player.sendMessage(this.plugin.getLang("water-in-nether"));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
                placeBlock.setType(Material.WATER);
                player.getWorld().playSound(placeBlock.getLocation(), Sound.ITEM_BUCKET_EMPTY, 1.0f, 1.0f);
                used = true;
            }
        }
        if (used && !isCreative) {
            if (currentMode == DurabilityMode.USES) {
                if (!this.decreaseUses(meta)) {
                    this.handleExpiredTool(player, bucketItem);
                    return;
                }
                bucketItem.setItemMeta(meta);
            } else if (currentMode == DurabilityMode.TIME) {
                this.updateLore(meta);
                bucketItem.setItemMeta(meta);
            }
        }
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

    public NamespacedKey getOwnerKey() {
        return this.ownerKey;
    }

    public int getMaxUses() {
        return this.maxUses;
    }

    public DurabilityMode getDurabilityMode() {
        return this.durabilityMode;
    }

    public FileConfiguration getConfig() {
        return this.config;
    }

    public Sound getSoundType() {
        return this.soundType;
    }

    public float getSoundVolume() {
        return this.soundVolume;
    }

    public float getSoundPitch() {
        return this.soundPitch;
    }

    public Particle getMainParticle() {
        return this.mainParticle;
    }

    public int getMainParticleCount() {
        return this.mainParticleCount;
    }

    public Particle getAdditionalParticle() {
        return this.additionalParticle;
    }

    public int getAdditionalParticleCount() {
        return this.additionalParticleCount;
    }

    public ItemStack getItem() {
        ItemStack freshBucket = this.item.clone();
        ItemMeta meta = freshBucket.getItemMeta();
        if (meta != null && this.durabilityMode == DurabilityMode.TIME) {
            long currentTime = System.currentTimeMillis();
            PersistentDataContainer container = meta.getPersistentDataContainer();
            container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
            container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
            this.updateLore(meta);
            freshBucket.setItemMeta(meta);
        }
        return freshBucket;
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
            return USES;
        }
    }
}

