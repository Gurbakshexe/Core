package exe.gurbaksh.shards.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.shards.ShardsPlugin;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class ShardBoosterManager
implements Listener {
    private final ShardsPlugin plugin;
    private FileConfiguration boosterConfig;
    private File boosterFile;
    private final Map<UUID, Long> activeBoosters = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Integer> boosterAmounts = new ConcurrentHashMap<UUID, Integer>();
    private final NamespacedKey boosterKey;

    public ShardBoosterManager(ShardsPlugin plugin) {
        this.plugin = plugin;
        this.boosterKey = new NamespacedKey((Plugin)plugin, "shard_booster");
        this.loadBoosterConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private void loadBoosterConfig() {
        this.boosterFile = new File(this.plugin.getDataFolder(), "ShardsBooster.yml");
        if (!this.boosterFile.exists()) {
            this.plugin.saveResource("ShardsBooster.yml", false);
        }
        this.boosterConfig = YamlConfiguration.loadConfiguration((File)this.boosterFile);
    }

    public void reloadBoosterConfig() {
        this.loadBoosterConfig();
    }

    private void startBoosterChecker() {
        this.plugin.runTaskTimer(() -> {
            long currentTime = System.currentTimeMillis();
            this.activeBoosters.entrySet().removeIf(entry -> {
                if ((Long)entry.getValue() <= currentTime) {
                    String message;
                    UUID playerId = (UUID)entry.getKey();
                    this.boosterAmounts.remove(playerId);
                    this.plugin.getDatabaseManager().setBoosterData(playerId, 0L, 0);
                    Player player = Bukkit.getPlayer((UUID)playerId);
                    if (player != null && player.isOnline() && (message = this.plugin.getLangManager().getMessage("booster-expired")) != null && !message.isEmpty()) {
                        player.sendMessage(ColorUtils.color(message));
                    }
                    return true;
                }
                return false;
            });
        }, 1200L, 1200L);
    }

    public void loadAllBoosters() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.loadBoosterData(player);
        }
        this.startBoosterChecker();
    }

    public void loadBoosterData(Player player) {
        UUID playerId = player.getUniqueId();
        long endTime = this.plugin.getDatabaseManager().getBoosterEndTime(playerId);
        int amount = this.plugin.getDatabaseManager().getBoosterAmountFromData(playerId);
        if (endTime > System.currentTimeMillis() && amount > 0) {
            this.activeBoosters.put(playerId, endTime);
            this.boosterAmounts.put(playerId, amount);
            long l = (endTime - System.currentTimeMillis()) / 3600000L;
        } else if (endTime > 0L) {
            this.plugin.getDatabaseManager().setBoosterData(playerId, 0L, 0);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (!this.isBoosterItem(item)) {
            return;
        }
        event.setCancelled(true);
        if (this.activateBoosterFromItem(player, item)) {
            this.plugin.getSoundManager().playSound(player, "booster-activate");
        }
    }

    public void giveBoosterItem(Player player, int durationHours, int amount) {
        ItemStack boosterItem = this.createBoosterItem(durationHours, amount);
        if (player.getInventory().firstEmpty() != -1) {
            player.getInventory().addItem(new ItemStack[]{boosterItem});
        } else {
            player.getWorld().dropItem(player.getLocation(), boosterItem);
        }
        String message = this.plugin.getLangManager().getMessage("booster-item-received");
        if (message != null && !message.isEmpty()) {
            message = message.replace("%amount%", String.valueOf(amount)).replace("%time%", String.valueOf(durationHours));
            player.sendMessage(ColorUtils.color(message));
        }
    }

    public ItemStack createBoosterItem(int durationHours, int amount) {
        Material material;
        String materialName = this.boosterConfig.getString("shards-booster.material", "GLASS_BOTTLE");
        try {
            material = Material.valueOf((String)materialName);
        }
        catch (IllegalArgumentException e) {
            material = Material.GLASS_BOTTLE;
        }
        String name = this.boosterConfig.getString("shards-booster.name", "&#A20AD6\ua731\u029c\u1d00\u0280\u1d05 \u0299\u1d0f\u1d0f\ua731\u1d1b\u1d07\u0280");
        List<String> lore = this.boosterConfig.getStringList("shards-booster.lore");
        name = name.replace("%amount%", String.valueOf(amount)).replace("%time%", String.valueOf(durationHours));
        List<String> formattedLore = lore.stream().map(line -> line.replace("%amount%", String.valueOf(amount)).replace("%time%", String.valueOf(durationHours))).map(ColorUtils::color).collect(Collectors.toList());
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(name));
            meta.setLore(formattedLore);
            meta.getPersistentDataContainer().set(this.boosterKey, PersistentDataType.STRING, (durationHours + ";" + amount));
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isBoosterItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(this.boosterKey, PersistentDataType.STRING);
    }

    public boolean activateBoosterFromItem(Player player, ItemStack item) {
        if (!this.isBoosterItem(item)) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String data = (String)meta.getPersistentDataContainer().get(this.boosterKey, PersistentDataType.STRING);
        if (data == null) {
            return false;
        }
        String[] parts = data.split(";");
        if (parts.length != 2) {
            return false;
        }
        try {
            int durationHours = Integer.parseInt(parts[0]);
            int amount = Integer.parseInt(parts[1]);
            this.activateBooster(player, durationHours, amount);
            item.setAmount(item.getAmount() - 1);
            String message = this.plugin.getLangManager().getMessage("booster-activated");
            if (message != null && !message.isEmpty()) {
                message = message.replace("%amount%", String.valueOf(amount)).replace("%time%", String.valueOf(durationHours));
                player.sendMessage(ColorUtils.color(message));
            }
            return true;
        }
        catch (NumberFormatException e) {
            return false;
        }
    }

    public void activateBooster(Player player, int durationHours, int amount) {
        UUID playerId = player.getUniqueId();
        long endTime = System.currentTimeMillis() + (long)durationHours * 60L * 60L * 1000L;
        if (this.hasActiveBooster(player)) {
            this.activeBoosters.remove(playerId);
            this.boosterAmounts.remove(playerId);
        }
        this.activeBoosters.put(playerId, endTime);
        this.boosterAmounts.put(playerId, amount);
        this.plugin.getDatabaseManager().setBoosterData(playerId, endTime, amount);
    }

    public void removeBooster(Player player) {
        UUID playerId = player.getUniqueId();
        this.activeBoosters.remove(playerId);
        this.boosterAmounts.remove(playerId);
        this.plugin.getDatabaseManager().setBoosterData(playerId, 0L, 0);
    }

    public void giveBooster(Player player, int durationHours, int amount) {
        this.giveBoosterItem(player, durationHours, amount);
    }

    public boolean hasActiveBooster(Player player) {
        UUID playerId = player.getUniqueId();
        if (!this.activeBoosters.containsKey(playerId)) {
            return false;
        }
        if (this.activeBoosters.get(playerId) <= System.currentTimeMillis()) {
            this.activeBoosters.remove(playerId);
            this.boosterAmounts.remove(playerId);
            this.plugin.getDatabaseManager().setBoosterData(playerId, 0L, 0);
            return false;
        }
        return true;
    }

    public int getBoosterAmount(Player player) {
        UUID playerId = player.getUniqueId();
        if (!this.hasActiveBooster(player)) {
            return 1;
        }
        return this.boosterAmounts.getOrDefault(playerId, 1);
    }

    public long getRemainingTime(Player player) {
        UUID playerId = player.getUniqueId();
        if (!this.activeBoosters.containsKey(playerId)) {
            return 0L;
        }
        long remaining = this.activeBoosters.get(playerId) - System.currentTimeMillis();
        return Math.max(0L, remaining);
    }

    public String getRemainingTimeFormatted(Player player) {
        long remainingMillis = this.getRemainingTime(player);
        if (remainingMillis <= 0L) {
            return "0s";
        }
        long remainingSeconds = remainingMillis / 1000L;
        long hours = remainingSeconds / 3600L;
        long minutes = remainingSeconds % 3600L / 60L;
        long seconds = remainingSeconds % 60L;
        if (hours > 0L) {
            return NumberFormatting.stringFormat("%dh %dm", new Object[]{hours, minutes});
        }
        if (minutes > 0L) {
            return NumberFormatting.stringFormat("%dm %ds", new Object[]{minutes, seconds});
        }
        return NumberFormatting.stringFormat("%ds", new Object[]{seconds});
    }

    public int getAppliedAmount(Player player, int originalAmount) {
        if (this.hasActiveBooster(player)) {
            return originalAmount * this.getBoosterAmount(player);
        }
        return originalAmount;
    }

    public FileConfiguration getBoosterConfig() {
        return this.boosterConfig;
    }

    public String getBoosterName() {
        return ColorUtils.color(this.boosterConfig.getString("shards-booster.name", "&#A20AD6\ua731\u029c\u1d00\u0280\u1d05 \u0299\u1d0f\u1d0f\ua731\u1d1b\u1d07\u0280"));
    }

    public String getBoosterMaterial() {
        return this.boosterConfig.getString("shards-booster.material", "GLASS_BOTTLE");
    }

    public int getDefaultAmount() {
        return this.boosterConfig.getInt("shards-booster.shard-amount", 4);
    }

    public int getDefaultDuration() {
        return this.boosterConfig.getInt("shards-booster.duration", 24);
    }
}

