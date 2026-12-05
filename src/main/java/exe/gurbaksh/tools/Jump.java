package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

public class Jump {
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
    private final int jumpDistance;
    private final int cooldownSeconds;
    private final DurabilityMode durabilityMode;
    private final int maxUses;
    private final String timeDuration;
    private final long durationMillis;

    public Jump(Tools plugin) {
        this.plugin = plugin;
        File configFile = new File(String.valueOf(plugin.getDataFolder()) + "/Tools", "jump.yml");
        this.config = YamlConfiguration.loadConfiguration((File)configFile);
        this.usesKey = new NamespacedKey((Plugin)plugin, "jump_uses");
        this.createdKey = new NamespacedKey((Plugin)plugin, "jump_created");
        this.expiresKey = new NamespacedKey((Plugin)plugin, "jump_expires");
        this.modeKey = new NamespacedKey((Plugin)plugin, "jump_mode");
        this.ownerKey = new NamespacedKey((Plugin)plugin, "jump_owner");
        String materialName = this.config.getString("material", "WIND_CHARGE");
        Material tempMaterial = Material.matchMaterial((String)materialName);
        this.material = tempMaterial == null ? Material.WIND_CHARGE : tempMaterial;
        this.customModelData = this.config.getInt("custom-model-data", 1000);
        String mode = this.config.getString("durability.mode", "time").toLowerCase();
        this.durabilityMode = DurabilityMode.fromString(mode);
        this.maxUses = this.config.getInt("durability.uses", 100);
        this.timeDuration = this.config.getString("durability.time", "1d");
        this.durationMillis = this.parseDuration(this.timeDuration);
        this.jumpDistance = this.config.getInt("jump.distance", 4);
        this.cooldownSeconds = this.config.getInt("jump.cooldown", 15);
        String soundName = this.config.getString("sound.type", "ENTITY_WIND_CHARGE_WIND_BURST");
        this.soundType = this.getSoundByName(soundName);
        this.soundVolume = (float)this.config.getDouble("sound.volume", 1.0);
        this.soundPitch = (float)this.config.getDouble("sound.pitch", 1.0);
        String mainParticleName = this.config.getString("particle.type", "CLOUD");
        this.mainParticle = this.getParticleByName(mainParticleName);
        this.mainParticleCount = this.config.getInt("particle.count", 30);
        String additionalParticleName = this.config.getString("particle.additional-particle.type", "CRIT");
        this.additionalParticle = this.getParticleByName(additionalParticleName);
        this.additionalParticleCount = this.config.getInt("particle.additional-particle.count", 15);
        this.item = this.createItem();
    }

    private long parseDuration(String duration) {
        if (duration == null || duration.isEmpty()) {
            return 86400000L;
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
            return 86400000L;
        }
    }

    private Sound getSoundByName(String name) {
        if (name == null || name.isEmpty()) {
            return Sound.ENTITY_WIND_CHARGE_WIND_BURST;
        }
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)name.toLowerCase().replace("_", "."));
            Sound sound = (Sound)Registry.SOUNDS.get(key);
            if (sound != null) {
                return sound;
            }
        }
        catch (Exception exception) { CoreLog.warn("Jump", exception); }
        switch (name.toUpperCase()) {
            case "ENTITY_WIND_CHARGE_WIND_BURST": {
                return Sound.ENTITY_WIND_CHARGE_WIND_BURST;
            }
            case "ENTITY_PLAYER_ATTACK_KNOCKBACK": {
                return Sound.ENTITY_PLAYER_ATTACK_KNOCKBACK;
            }
            case "ENTITY_PLAYER_ATTACK_SWEEP": {
                return Sound.ENTITY_PLAYER_ATTACK_SWEEP;
            }
        }
        return Sound.ENTITY_WIND_CHARGE_WIND_BURST;
    }

    private Particle getParticleByName(String name) {
        if (name == null || name.isEmpty()) {
            return Particle.CLOUD;
        }
        try {
            NamespacedKey key = NamespacedKey.minecraft((String)name.toLowerCase().replace("_", "."));
            Particle particle = (Particle)Registry.PARTICLE_TYPE.get(key);
            if (particle != null) {
                return particle;
            }
        }
        catch (Exception key) { CoreLog.warn("Jump", key); }
        try {
            return Particle.valueOf((String)name.toUpperCase());
        }
        catch (IllegalArgumentException e) {
            return Particle.CLOUD;
        }
    }

    private ItemStack createItem() {
        ItemStack jump = new ItemStack(this.material);
        ItemMeta meta = jump.getItemMeta();
        if (meta != null) {
            String displayName = this.config.getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18");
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
                        if (enchant == null || !enchant.canEnchantItem(jump)) continue;
                        meta.addEnchant(enchant, level, true);
                    }
                    catch (Exception exception) { CoreLog.warn("Jump", exception); }
                }
            }
            meta.setCustomModelData(Integer.valueOf(this.customModelData));
            this.updateLore(meta);
            jump.setItemMeta(meta);
        }
        return jump;
    }

    public ItemStack getItemForPlayer(Player player) {
        ItemStack freshJump = this.item.clone();
        ItemMeta meta = freshJump.getItemMeta();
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
            freshJump.setItemMeta(meta);
        }
        return freshJump;
    }

    public ItemStack getItemWithCustomDurability(Player player, String mode, int customUses, long customTime) {
        ItemStack freshJump = this.item.clone();
        ItemMeta meta = freshJump.getItemMeta();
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
            freshJump.setItemMeta(meta);
        }
        return freshJump;
    }

    public void updateLore(ItemMeta meta) {
        this.updateLore(meta, null);
    }

    public void updateLore(ItemMeta meta, Player player) {
        File configFile = new File(String.valueOf(this.plugin.getDataFolder()) + "/Tools", "jump.yml");
        YamlConfiguration freshConfig = YamlConfiguration.loadConfiguration((File)configFile);
        List loreList = freshConfig.getStringList("lore");
        if (loreList.isEmpty()) {
            loreList.add("&7Boost you in the destination");
            loreList.add("&7that you look &a" + this.jumpDistance + " &7blocks");
            loreList.add("&8Cooldown: &f" + this.cooldownSeconds + "s");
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
            String translatedLine = ColorUtils.color(line.replace("%durability%", durabilityText).replace("%distance%", String.valueOf(this.jumpDistance)).replace("%cooldown%", String.valueOf(this.cooldownSeconds)).replace("{player}", playerName));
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
        player.sendMessage(this.plugin.getLang("tool-expired", "tool_name", "\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18"));
    }

    public boolean isJump(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(this.modeKey, PersistentDataType.STRING);
    }

    public void useJump(Player player, ItemStack jumpItem) {
        int remainingUses;
        ItemMeta meta = jumpItem.getItemMeta();
        if (meta == null) {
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
        if (currentMode == DurabilityMode.USES && (remainingUses = this.getRemainingUses(meta)) <= 0) {
            this.handleExpiredTool(player, jumpItem);
            return;
        }
        NamespacedKey cooldownKey = new NamespacedKey((Plugin)this.plugin, "jump_cooldown");
        Long cooldownEnd = (Long)container.get(cooldownKey, PersistentDataType.LONG);
        if (cooldownEnd != null && System.currentTimeMillis() < cooldownEnd) {
            long remainingSeconds = (cooldownEnd - System.currentTimeMillis()) / 1000L;
            player.sendMessage(this.plugin.getLang("jump-cooldown", "cooldown", String.valueOf(remainingSeconds + 1L)));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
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
        Vector direction = player.getLocation().getDirection();
        direction.setY(0);
        direction.normalize();
        double distance = this.jumpDistance;
        double velocity = distance * 0.35;
        direction.multiply(velocity);
        direction.setY(distance * 0.15 + 0.3);
        player.setVelocity(direction);
        long cooldownEndTime = System.currentTimeMillis() + (long)this.cooldownSeconds * 1000L;
        container.set(cooldownKey, PersistentDataType.LONG, (Object)cooldownEndTime);
        jumpItem.setItemMeta(meta);
        if (!isCreative) {
            if (currentMode == DurabilityMode.USES) {
                if (!this.decreaseUses(meta)) {
                    this.handleExpiredTool(player, jumpItem);
                    return;
                }
                jumpItem.setItemMeta(meta);
            } else if (currentMode == DurabilityMode.TIME) {
                this.updateLore(meta);
                jumpItem.setItemMeta(meta);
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

    public int getJumpDistance() {
        return this.jumpDistance;
    }

    public int getCooldownSeconds() {
        return this.cooldownSeconds;
    }

    public Material getMaterial() {
        return this.material;
    }

    public ItemStack getItem() {
        ItemStack freshJump = this.item.clone();
        ItemMeta meta = freshJump.getItemMeta();
        if (meta != null && this.durabilityMode == DurabilityMode.TIME) {
            long currentTime = System.currentTimeMillis();
            PersistentDataContainer container = meta.getPersistentDataContainer();
            container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
            container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
            this.updateLore(meta);
            freshJump.setItemMeta(meta);
        }
        return freshJump;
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

