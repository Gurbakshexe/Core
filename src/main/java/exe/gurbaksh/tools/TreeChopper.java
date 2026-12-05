package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.tools.Tools;
import exe.gurbaksh.tools.WorldGuardService;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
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

public class TreeChopper {
    private final Tools plugin;
    private final FileConfiguration config;
    private final ItemStack item;
    private final NamespacedKey usesKey;
    private final NamespacedKey createdKey;
    private final NamespacedKey expiresKey;
    private final NamespacedKey modeKey;
    private final NamespacedKey timeWarnedKey;
    private final NamespacedKey usesWarnedKey;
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

    public TreeChopper(Tools plugin) {
        this.plugin = plugin;
        File configFile = new File(String.valueOf(plugin.getDataFolder()) + "/Tools", "treechopper.yml");
        this.config = YamlConfiguration.loadConfiguration((File)configFile);
        this.usesKey = new NamespacedKey((Plugin)plugin, "treechopper_uses");
        this.createdKey = new NamespacedKey((Plugin)plugin, "treechopper_created");
        this.expiresKey = new NamespacedKey((Plugin)plugin, "treechopper_expires");
        this.modeKey = new NamespacedKey((Plugin)plugin, "treechopper_mode");
        this.timeWarnedKey = new NamespacedKey((Plugin)plugin, "treechopper_time_warned");
        this.usesWarnedKey = new NamespacedKey((Plugin)plugin, "treechopper_uses_warned");
        this.ownerKey = new NamespacedKey((Plugin)plugin, "treechopper_owner");
        String materialName = this.config.getString("material", "DIAMOND_AXE");
        Material tempMaterial = Material.matchMaterial((String)materialName);
        this.material = tempMaterial == null ? Material.DIAMOND_AXE : tempMaterial;
        this.customModelData = this.config.getInt("custom-model-data", 1002);
        String mode = this.config.getString("durability.mode", "time").toLowerCase();
        this.durabilityMode = DurabilityMode.fromString(mode);
        this.maxUses = this.config.getInt("durability.uses", 100);
        this.timeDuration = this.config.getString("durability.time", "3d");
        this.durationMillis = this.parseDuration(this.timeDuration);
        String soundName = this.config.getString("sound.type", "ITEM_AXE_STRIP");
        this.soundType = this.getSoundByName(soundName);
        this.soundVolume = (float)this.config.getDouble("sound.volume", 0.5);
        this.soundPitch = (float)this.config.getDouble("sound.pitch", 1.2);
        String mainParticleName = this.config.getString("particle.type", "CRIT");
        this.mainParticle = this.getParticleByName(mainParticleName);
        this.mainParticleCount = this.config.getInt("particle.count", 15);
        String additionalParticleName = this.config.getString("particle.additional-particle.type", "CLOUD");
        this.additionalParticle = this.getParticleByName(additionalParticleName);
        this.additionalParticleCount = this.config.getInt("particle.additional-particle.count", 10);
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
        switch (name.toUpperCase()) {
            case "ITEM_AXE_STRIP": {
                return Sound.ITEM_AXE_STRIP;
            }
            case "BLOCK_WOOD_BREAK": {
                return Sound.BLOCK_WOOD_BREAK;
            }
        }
        return Sound.ITEM_AXE_STRIP;
    }

    private Particle getParticleByName(String name) {
        switch (name.toUpperCase()) {
            case "CRIT": {
                return Particle.CRIT;
            }
            case "CLOUD": {
                return Particle.CLOUD;
            }
            case "SMOKE": {
                return Particle.SMOKE;
            }
        }
        return Particle.CRIT;
    }

    private ItemStack createItem() {
        ItemStack treeChopper = new ItemStack(this.material);
        ItemMeta meta = treeChopper.getItemMeta();
        if (meta != null) {
            String displayName = this.config.getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d00x\u1d07");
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
                if (this.config.contains("enchantments.list") && this.config.isConfigurationSection("enchantments.list")) {
                    ConfigurationSection enchantSection = this.config.getConfigurationSection("enchantments.list");
                    if (enchantSection != null) {
                        for (String enchantName : enchantSection.getKeys(false)) {
                            try {
                                Enchantment enchant = Enchantment.getByName((String)enchantName);
                                if (enchant == null) continue;
                                int level = enchantSection.getInt(enchantName, 1);
                                if (!enchant.canEnchantItem(treeChopper)) continue;
                                meta.addEnchant(enchant, level, true);
                            }
                            catch (Exception enchant) { CoreLog.warn("TreeChopper", enchant); }
                        }
                    }
                } else if (this.config.contains("enchantments.list") && this.config.isList("enchantments.list")) {
                    List enchantList = this.config.getStringList("enchantments.list");
                    for (String enchantEntry : enchantList) {
                        try {
                            String[] parts = enchantEntry.split(":");
                            if (parts.length != 2) continue;
                            String enchantName = parts[0].trim();
                            int level = Integer.parseInt(parts[1].trim());
                            Enchantment enchant = Enchantment.getByName((String)enchantName);
                            if (enchant == null || !enchant.canEnchantItem(treeChopper)) continue;
                            meta.addEnchant(enchant, level, true);
                        }
                        catch (Exception exception) { CoreLog.warn("TreeChopper", exception); }
                    }
                }
            }
            meta.setCustomModelData(Integer.valueOf(this.customModelData));
            this.updateLore(meta);
            treeChopper.setItemMeta(meta);
        }
        return treeChopper;
    }

    public ItemStack getItemForPlayer(Player player) {
        ItemStack freshAxe = this.item.clone();
        ItemMeta meta = freshAxe.getItemMeta();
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
            freshAxe.setItemMeta(meta);
        }
        return freshAxe;
    }

    public ItemStack getItemWithCustomDurability(Player player, String mode, int customUses, long customTime) {
        ItemStack freshAxe = this.item.clone();
        ItemMeta meta = freshAxe.getItemMeta();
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
            freshAxe.setItemMeta(meta);
        }
        return freshAxe;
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
                loreList.add("&7Breaks Trees instantly");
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
        player.sendMessage(this.plugin.getLang("tool-expired", "tool_name", "\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d00x\u1d07"));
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

    public NamespacedKey getTimeWarnedKey() {
        return this.timeWarnedKey;
    }

    public NamespacedKey getUsesWarnedKey() {
        return this.usesWarnedKey;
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

    public String getTimeDuration() {
        return this.timeDuration;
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

    public boolean isLog(Material material) {
        switch (material) {
            case OAK_LOG: 
            case SPRUCE_LOG: 
            case BIRCH_LOG: 
            case JUNGLE_LOG: 
            case ACACIA_LOG: 
            case DARK_OAK_LOG: 
            case MANGROVE_LOG: 
            case CHERRY_LOG: 
            case PALE_OAK_LOG: 
            case CRIMSON_STEM: 
            case WARPED_STEM: 
            case STRIPPED_OAK_LOG: 
            case STRIPPED_SPRUCE_LOG: 
            case STRIPPED_BIRCH_LOG: 
            case STRIPPED_JUNGLE_LOG: 
            case STRIPPED_ACACIA_LOG: 
            case STRIPPED_DARK_OAK_LOG: 
            case STRIPPED_MANGROVE_LOG: 
            case STRIPPED_CHERRY_LOG: 
            case STRIPPED_PALE_OAK_LOG: 
            case STRIPPED_CRIMSON_STEM: 
            case STRIPPED_WARPED_STEM: 
            case OAK_WOOD: 
            case SPRUCE_WOOD: 
            case BIRCH_WOOD: 
            case JUNGLE_WOOD: 
            case ACACIA_WOOD: 
            case DARK_OAK_WOOD: 
            case MANGROVE_WOOD: 
            case CHERRY_WOOD: 
            case PALE_OAK_WOOD: 
            case CRIMSON_HYPHAE: 
            case WARPED_HYPHAE: 
            case STRIPPED_OAK_WOOD: 
            case STRIPPED_SPRUCE_WOOD: 
            case STRIPPED_BIRCH_WOOD: 
            case STRIPPED_JUNGLE_WOOD: 
            case STRIPPED_ACACIA_WOOD: 
            case STRIPPED_DARK_OAK_WOOD: 
            case STRIPPED_MANGROVE_WOOD: 
            case STRIPPED_CHERRY_WOOD: 
            case STRIPPED_PALE_OAK_WOOD: {
                return true;
            }
        }
        return false;
    }

    public int fellTree(Player player, Block startBlock) {
        if (startBlock == null) {
            return 0;
        }
        int blocksBroken = 0;
        ItemStack axeItem = player.getInventory().getItemInMainHand();
        Set<Block> treeBlocks = this.findTreeBlocks(startBlock);
        WorldGuardService worldGuardService = null;
        try {
            worldGuardService = new WorldGuardService(this.plugin);
        }
        catch (Throwable throwable) { CoreLog.warn("TreeChopper", throwable); }
        for (Block block : treeBlocks) {
            if (worldGuardService != null && !worldGuardService.canBuild(player, block.getLocation()) || !this.isLog(block.getType()) || block.getType() == Material.AIR) continue;
            block.breakNaturally(axeItem);
            ++blocksBroken;
        }
        return blocksBroken;
    }

    private Set<Block> findTreeBlocks(Block start) {
        HashSet<Block> treeBlocks = new HashSet<Block>();
        LinkedList<Block> queue = new LinkedList<Block>();
        HashSet<Block> visited = new HashSet<Block>();
        for (int x = -1; x <= 1; ++x) {
            for (int y = -1; y <= 1; ++y) {
                for (int z = -1; z <= 1; ++z) {
                    Block neighbor;
                    if (x == 0 && y == 0 && z == 0 || !this.isLog((neighbor = start.getRelative(x, y, z)).getType())) continue;
                    queue.add(neighbor);
                    visited.add(neighbor);
                }
            }
        }
        int maxBlocks = 200;
        int currentBlocks = 0;
        while (!queue.isEmpty() && currentBlocks < maxBlocks) {
            Block current = (Block)queue.poll();
            treeBlocks.add(current);
            ++currentBlocks;
            for (int x = -1; x <= 1; ++x) {
                for (int y = -1; y <= 1; ++y) {
                    for (int z = -1; z <= 1; ++z) {
                        Block neighbor;
                        if (x == 0 && y == 0 && z == 0 || visited.contains(neighbor = current.getRelative(x, y, z)) || !this.isLog(neighbor.getType())) continue;
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }
        return treeBlocks;
    }

    public void playEffects(Player player, Block block) {
        Location location = block.getLocation().add(0.5, 0.5, 0.5);
        if (this.config.getBoolean("sound.enabled", true)) {
            player.getWorld().playSound(location, this.soundType, this.soundVolume, this.soundPitch);
        }
        if (this.config.getBoolean("particle.enabled", true)) {
            player.getWorld().spawnParticle(this.mainParticle, location, this.mainParticleCount);
            if (this.config.getBoolean("particle.additional-particle.enabled", true)) {
                player.getWorld().spawnParticle(this.additionalParticle, location, this.additionalParticleCount);
            }
        }
    }

    public boolean isTreeChopper(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(this.modeKey, PersistentDataType.STRING);
    }

    public ItemStack getItem() {
        ItemStack freshAxe = this.item.clone();
        ItemMeta meta = freshAxe.getItemMeta();
        if (meta != null) {
            PersistentDataContainer container = meta.getPersistentDataContainer();
            if (this.durabilityMode == DurabilityMode.TIME) {
                long currentTime = System.currentTimeMillis();
                container.set(this.createdKey, PersistentDataType.LONG, (Object)currentTime);
                container.set(this.expiresKey, PersistentDataType.LONG, (Object)(currentTime + this.durationMillis));
                this.updateLore(meta);
                freshAxe.setItemMeta(meta);
            }
        }
        return freshAxe;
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

