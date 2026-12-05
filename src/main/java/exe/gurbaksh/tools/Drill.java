package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class Drill {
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
    private final Material convertToMaterial;

    public Drill(Tools plugin) {
        this.plugin = plugin;
        File configFile = new File(String.valueOf(plugin.getDataFolder()) + "/Tools", "drill.yml");
        this.config = YamlConfiguration.loadConfiguration((File)configFile);
        this.usesKey = new NamespacedKey((Plugin)plugin, "drill_uses");
        this.createdKey = new NamespacedKey((Plugin)plugin, "drill_created");
        this.expiresKey = new NamespacedKey((Plugin)plugin, "drill_expires");
        this.modeKey = new NamespacedKey((Plugin)plugin, "drill_mode");
        this.disabledKey = new NamespacedKey((Plugin)plugin, "drill_disabled");
        this.ownerKey = new NamespacedKey((Plugin)plugin, "drill_owner");
        String materialName = this.config.getString("material", "NETHERITE_PICKAXE");
        Material tempMaterial = Material.matchMaterial((String)materialName);
        this.material = tempMaterial == null ? Material.NETHERITE_PICKAXE : tempMaterial;
        this.customModelData = this.config.getInt("custom-model-data", 1000);
        String mode = this.config.getString("durability.mode", "time").toLowerCase();
        this.durabilityMode = DurabilityMode.fromString(mode);
        this.maxUses = this.config.getInt("durability.uses", 100);
        this.timeDuration = this.config.getString("durability.time", "3d");
        this.durationMillis = this.parseDuration(this.timeDuration);
        String convertTo = this.config.getString("durability.convert-to", "NETHERITE_PICKAXE");
        this.convertToMaterial = Material.matchMaterial((String)convertTo) != null ? Material.matchMaterial((String)convertTo) : Material.NETHERITE_PICKAXE;
        String soundName = this.config.getString("sound.type", "BLOCK_AMETHYST_BLOCK_STEP");
        this.soundType = this.getSoundByName(soundName);
        this.soundVolume = (float)this.config.getDouble("sound.volume", 0.1);
        this.soundPitch = (float)this.config.getDouble("sound.pitch", 1.0);
        String mainParticleName = this.config.getString("particle.type", "PORTAL");
        this.mainParticle = this.getParticleByName(mainParticleName);
        this.mainParticleCount = this.config.getInt("particle.count", 3);
        String additionalParticleName = this.config.getString("particle.additional-particle.type", "DRAGON_BREATH");
        this.additionalParticle = this.getParticleByName(additionalParticleName);
        this.additionalParticleCount = this.config.getInt("particle.additional-particle.count", 0);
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

    private Sound getSoundByName(String name) {
        try {
            switch (name.toUpperCase()) {
                case "BLOCK_AMETHYST_BLOCK_STEP": {
                    return Sound.BLOCK_AMETHYST_BLOCK_STEP;
                }
                case "BLOCK_STONE_STEP": 
                case "BLOCK_STONE_FALL": {
                    return Sound.BLOCK_STONE_FALL;
                }
                case "ENTITY_PLAYER_LEVELUP": {
                    return Sound.ENTITY_PLAYER_LEVELUP;
                }
                case "BLOCK_ANVIL_USE": {
                    return Sound.BLOCK_ANVIL_USE;
                }
                case "ENTITY_EXPERIENCE_ORB_PICKUP": {
                    return Sound.ENTITY_EXPERIENCE_ORB_PICKUP;
                }
            }
            return Sound.BLOCK_STONE_FALL;
        }
        catch (Exception e) {
            return Sound.BLOCK_STONE_FALL;
        }
    }

    private Particle getParticleByName(String name) {
        try {
            switch (name.toUpperCase()) {
                case "PORTAL": {
                    return Particle.PORTAL;
                }
                case "DRAGON_BREATH": {
                    return Particle.DRAGON_BREATH;
                }
                case "CLOUD": {
                    return Particle.CLOUD;
                }
                case "FLAME": {
                    return Particle.FLAME;
                }
                case "CRIT": {
                    return Particle.CRIT;
                }
                case "SOUL_FIRE_FLAME": {
                    return Particle.SOUL_FIRE_FLAME;
                }
                case "ELECTRIC_SPARK": {
                    return Particle.ELECTRIC_SPARK;
                }
                case "GLOW": {
                    return Particle.GLOW;
                }
            }
            return Particle.PORTAL;
        }
        catch (Exception e) {
            return Particle.PORTAL;
        }
    }

    private ItemStack createItem() {
        ItemStack drill = new ItemStack(this.material);
        ItemMeta meta = drill.getItemMeta();
        if (meta != null) {
            String displayName = this.config.getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07");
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
                        String enchantName = parts[0].trim();
                        int level = Integer.parseInt(parts[1].trim());
                        Enchantment enchant = Enchantment.getByName((String)enchantName);
                        if (enchant == null || !enchant.canEnchantItem(drill)) continue;
                        meta.addEnchant(enchant, level, true);
                    }
                    catch (Exception exception) { CoreLog.warn("Drill", exception); }
                }
            }
            meta.setCustomModelData(Integer.valueOf(this.customModelData));
            this.updateLore(meta);
            drill.setItemMeta(meta);
        }
        return drill;
    }

    public ItemStack getItemForPlayer(Player player) {
        ItemStack freshDrill = this.item.clone();
        ItemMeta meta = freshDrill.getItemMeta();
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
            freshDrill.setItemMeta(meta);
        }
        return freshDrill;
    }

    public ItemStack getItemWithCustomDurability(Player player, String mode, int customUses, long customTime) {
        ItemStack freshDrill = this.item.clone();
        ItemMeta meta = freshDrill.getItemMeta();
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
            freshDrill.setItemMeta(meta);
        }
        return freshDrill;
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
                loreList.add("&7Breaks 9 Blocks at Once");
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

    public int getRemainingUses(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Integer uses = (Integer)container.get(this.usesKey, PersistentDataType.INTEGER);
        return uses != null ? uses : 0;
    }

    public long getRemainingTime(ItemMeta meta) {
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Long expiresAt = (Long)container.get(this.expiresKey, PersistentDataType.LONG);
        if (expiresAt == null) {
            return 0L;
        }
        long remaining = expiresAt - System.currentTimeMillis();
        return Math.max(0L, remaining);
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
        player.sendMessage(this.plugin.getLang("tool-expired", "tool_name", "\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07"));
    }

    public boolean isDisabled(ItemMeta meta) {
        return false;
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

    public Material getConvertToMaterial() {
        return this.convertToMaterial;
    }

    public ItemStack getItem() {
        ItemStack freshDrill = this.item.clone();
        ItemMeta meta = freshDrill.getItemMeta();
        if (meta != null) {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (this.durabilityMode == DurabilityMode.TIME) {
                long currentTime = System.currentTimeMillis();
                container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
                this.updateLore(meta);
                freshDrill.setItemMeta(meta);
            }
        }
        return freshDrill;
    }

    public int mine3x3(Player player, Block center) {
        if (center == null) {
            return 0;
        }
        int blocksBroken = 0;
        ItemStack drillItem = player.getInventory().getItemInMainHand();
        BlockFace face = this.getTargetBlockFace(player);
        for (int x = -1; x <= 1; ++x) {
            for (int y = -1; y <= 1; ++y) {
                for (int z = -1; z <= 1; ++z) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    Block block = null;
                    try {
                        switch (face) {
                            case NORTH: 
                            case SOUTH: {
                                block = center.getRelative(x, y, 0);
                                break;
                            }
                            case EAST: 
                            case WEST: {
                                block = center.getRelative(0, y, z);
                                break;
                            }
                            case UP: 
                            case DOWN: {
                                block = center.getRelative(x, 0, z);
                                break;
                            }
                            default: {
                                block = center.getRelative(x, y, z);
                                break;
                            }
                        }
                    }
                    catch (Exception e) {
                        continue;
                    }
                    if (block == null || block.getType() == Material.AIR || block.getType() == Material.BEDROCK || block.getType() == Material.BARRIER || block.getType().getHardness() < 0.0f) continue;
                    try {
                        block.breakNaturally(drillItem);
                        this.playBlockEffects(player, block);
                        ++blocksBroken;
                        continue;
                    }
                    catch (Exception exception) { CoreLog.warn("Drill", exception); }
                }
            }
        }
        return blocksBroken;
    }

    private BlockFace getTargetBlockFace(Player player) {
        float yaw = player.getLocation().getYaw();
        if (yaw < 0.0f) {
            yaw += 360.0f;
        }
        if (yaw >= 315.0f || yaw < 45.0f) {
            return BlockFace.SOUTH;
        }
        if (yaw >= 45.0f && yaw < 135.0f) {
            return BlockFace.WEST;
        }
        if (yaw >= 135.0f && yaw < 225.0f) {
            return BlockFace.NORTH;
        }
        return BlockFace.EAST;
    }

    public void playBlockEffects(Player player, Block block) {
        Location location = block.getLocation().add(0.5, 0.5, 0.5);
        if (this.config.getBoolean("sound.enabled", true)) {
            player.getWorld().playSound(location, this.soundType, this.soundVolume, this.soundPitch);
        }
        if (this.config.getBoolean("particle.enabled", true)) {
            player.getWorld().spawnParticle(this.mainParticle, location, 3, 0.1, 0.1, 0.1, 0.01);
            if (this.config.getBoolean("particle.additional-particle.enabled", false) && this.additionalParticleCount > 0) {
                player.getWorld().spawnParticle(this.additionalParticle, location, 1, 0.05, 0.05, 0.05, 0.005);
            }
        }
    }

    public void playEffects(Player player, Block block) {
        this.playBlockEffects(player, block);
    }

    public float calculateBreakSpeed(Player player, ItemStack item, Block block) {
        PotionEffectType fatigueType;
        PotionEffectType hasteType;
        float breakSpeed = 1.0f;
        breakSpeed = this.getToolEfficiency(this.material);
        if (!this.isToolSuitableForBlock(this.material, block.getType())) {
            return breakSpeed / 5.0f;
        }
        if (item.hasItemMeta() && item.getItemMeta().hasEnchant(Enchantment.EFFICIENCY)) {
            int efficiencyLevel = item.getItemMeta().getEnchantLevel(Enchantment.EFFICIENCY);
            float efficiencyBonus = efficiencyLevel > 0 ? (float)(efficiencyLevel * efficiencyLevel + 1) : 0.0f;
            breakSpeed += efficiencyBonus;
        }
        if ((hasteType = this.getHasteEffectType()) != null && player.hasPotionEffect(hasteType)) {
            PotionEffect hasteEffect = player.getPotionEffect(hasteType);
            int hasteLevel = hasteEffect.getAmplifier() + 1;
            float hasteMultiplier = 1.0f + 0.2f * (float)hasteLevel;
            breakSpeed *= hasteMultiplier;
        }
        if ((fatigueType = this.getMiningFatigueEffectType()) != null && player.hasPotionEffect(fatigueType)) {
            PotionEffect fatigueEffect = player.getPotionEffect(fatigueType);
            int fatigueLevel = fatigueEffect.getAmplifier() + 1;
            float fatigueMultiplier = (float)Math.pow(0.3, fatigueLevel);
            breakSpeed *= fatigueMultiplier;
        }
        if (player.isInWater() && !this.hasAquaAffinity(player)) {
            breakSpeed /= 5.0f;
        }
        if (!player.isOnGround()) {
            breakSpeed /= 5.0f;
        }
        return Math.max(breakSpeed, 0.1f);
    }

    public boolean isDrill(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(this.modeKey, PersistentDataType.STRING);
    }

    private PotionEffectType getHasteEffectType() {
        try {
            return PotionEffectType.getByName((String)"FAST_DIGGING");
        }
        catch (Exception e) {
            try {
                return PotionEffectType.getByName((String)"HASTE");
            }
            catch (Exception e2) {
                return null;
            }
        }
    }

    private PotionEffectType getMiningFatigueEffectType() {
        try {
            return PotionEffectType.getByName((String)"SLOW_DIGGING");
        }
        catch (Exception e) {
            try {
                return PotionEffectType.getByName((String)"MINING_FATIGUE");
            }
            catch (Exception e2) {
                return null;
            }
        }
    }

    private float getToolEfficiency(Material tool) {
        switch (tool) {
            case NETHERITE_PICKAXE: {
                return 9.0f;
            }
            case DIAMOND_PICKAXE: {
                return 8.0f;
            }
            case IRON_PICKAXE: {
                return 6.0f;
            }
            case STONE_PICKAXE: {
                return 4.0f;
            }
            case GOLDEN_PICKAXE: {
                return 12.0f;
            }
            case WOODEN_PICKAXE: {
                return 2.0f;
            }
        }
        return 1.0f;
    }

    public boolean isToolSuitableForBlock(Material tool, Material block) {
        if (!tool.toString().contains("PICKAXE")) {
            return false;
        }
        switch (block) {
            case BEDROCK: 
            case BARRIER: 
            case COMMAND_BLOCK: 
            case CHAIN_COMMAND_BLOCK: 
            case REPEATING_COMMAND_BLOCK: 
            case STRUCTURE_BLOCK: 
            case JIGSAW: 
            case END_PORTAL: 
            case END_PORTAL_FRAME: 
            case NETHER_PORTAL: {
                return false;
            }
        }
        return true;
    }

    private boolean hasAquaAffinity(Player player) {
        ItemStack helmet = player.getInventory().getHelmet();
        return helmet != null && helmet.containsEnchantment(Enchantment.AQUA_AFFINITY);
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

        public String getConfigName() {
            return this.configName;
        }
    }
}

