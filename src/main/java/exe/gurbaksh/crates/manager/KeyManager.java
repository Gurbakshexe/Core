package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.utils.ToolRewardFix;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class KeyManager {
    private final Crates plugin;
    private final Map<String, KeyData> keys = new ConcurrentHashMap<String, KeyData>();
    private final Map<UUID, Long> keyCooldowns = new ConcurrentHashMap<UUID, Long>();

    public KeyManager(Crates plugin) {
        this.plugin = plugin;
    }

    public void loadAllKeys() {
        File keysDir = new File(this.plugin.getDataFolder(), "keys");
        if (!keysDir.exists()) {
            keysDir.mkdirs();
        }
        this.keys.clear();
        File[] allFiles = keysDir.listFiles();
        if (allFiles == null || allFiles.length == 0) {
            return;
        }
        for (File file : allFiles) {
        }
        File[] ymlFiles = keysDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (ymlFiles == null || ymlFiles.length == 0) {
            return;
        }
        for (File file : ymlFiles) {
            this.loadKey(file);
        }
    }

    private void loadKey(File file) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        String keyName = file.getName().replace("-key.yml", "");
        KeyData data = new KeyData();
        data.crateName = keyName;
        ConfigurationSection keySection = config.getConfigurationSection("key");
        if (keySection != null) {
            String materialName = keySection.getString("item", "TRIPWIRE_HOOK");
            Material material = Material.getMaterial((String)materialName);
            data.itemMaterial = material != null ? material : Material.TRIPWIRE_HOOK;
            data.name = ColorUtils.color(keySection.getString("name", "keys"));
            data.lore = keySection.getStringList("lore").stream().map(ColorUtils::color).toList();
        }
        this.keys.put(keyName.toLowerCase(), data);
    }

    public ItemStack createKey(String crateName) {
        KeyData data = this.keys.get(crateName.toLowerCase());
        if (data == null) {
            return null;
        }
        ItemStack key = new ItemStack(data.itemMaterial);
        ItemMeta meta = key.getItemMeta();
        meta.setDisplayName(data.name);
        meta.setLore(data.lore);
        NamespacedKey namespacedKey = new NamespacedKey((Plugin)this.plugin, "crate_key");
        meta.getPersistentDataContainer().set(namespacedKey, PersistentDataType.STRING, (Object)crateName.toLowerCase());
        key.setItemMeta(meta);
        return key;
    }

    public String getCrateFromKey(ItemStack item) {
        NamespacedKey key;
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
        if (container.has(key = new NamespacedKey((Plugin)this.plugin, "crate_key"), PersistentDataType.STRING)) {
            String crateName = (String)container.get(key, PersistentDataType.STRING);
            return crateName;
        }
        return null;
    }

    public void giveKey(Player player, String crateName, int amount) {
        ItemStack key = this.createKey(crateName);
        if (key == null) {
            this.plugin.getLangManager().sendMessage(player, "messages.crate-not-found", "crate", crateName);
            return;
        }
        key.setAmount(amount);
        ToolRewardFix.addPrepared(player.getInventory(), new ItemStack[]{key});
        this.plugin.getLangManager().sendMessage(player, "messages.received-keys", "amount", amount, "crate", crateName);
    }

    public boolean hasCooldown(Player player) {
        if (!this.keyCooldowns.containsKey(player.getUniqueId())) {
            return false;
        }
        return this.keyCooldowns.get(player.getUniqueId()) > System.currentTimeMillis();
    }

    public long getRemainingCooldown(Player player) {
        if (!this.hasCooldown(player)) {
            return 0L;
        }
        return (this.keyCooldowns.get(player.getUniqueId()) - System.currentTimeMillis()) / 1000L;
    }

    public void setCooldown(Player player) {
        int cooldownSeconds = this.plugin.getKeyCooldown();
        this.keyCooldowns.put(player.getUniqueId(), System.currentTimeMillis() + (long)cooldownSeconds * 1000L);
    }

    public int takePhysicalKey(Player player, String crateName, int amount) {
        int removed = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            String itemCrate;
            if (item == null || (itemCrate = this.getCrateFromKey(item)) == null || !itemCrate.equalsIgnoreCase(crateName)) continue;
            if (amount == -1) {
                removed += item.getAmount();
                item.setAmount(0);
                continue;
            }
            int toRemove = Math.min(amount - removed, item.getAmount());
            item.setAmount(item.getAmount() - toRemove);
            if ((removed += toRemove) >= amount) break;
        }
        player.updateInventory();
        return removed;
    }

    public void giveVirtualKey(Player player, String crateName, int amount) {
        this.plugin.getDataManager().addVirtualKey(player.getUniqueId(), crateName, amount);
        this.plugin.getLangManager().sendMessage(player, "messages.received-keys", "amount", amount, "crate", crateName);
    }

    public int getVirtualKeyCount(Player player, String crateName) {
        int count = this.plugin.getDataManager().getVirtualKeyCount(player.getUniqueId(), crateName);
        return count;
    }

    public boolean hasVirtualKey(Player player, String crateName) {
        boolean has = this.getVirtualKeyCount(player, crateName) > 0;
        return has;
    }

    public boolean useVirtualKey(Player player, String crateName) {
        boolean used = this.plugin.getDataManager().useVirtualKey(player.getUniqueId(), crateName);
        return used;
    }

    public int clearPhysicalKeys(Player player, String crateName) {
        return this.takePhysicalKey(player, crateName, -1);
    }

    public int clearAllPhysicalKeys(Player player) {
        int totalRemoved = 0;
        for (String crateName : this.keys.keySet()) {
            totalRemoved += this.clearPhysicalKeys(player, crateName);
        }
        return totalRemoved;
    }

    public void clearVirtualKeys(Player player, String crateName) {
        this.plugin.getDataManager().clearVirtualKeys(player.getUniqueId(), crateName);
    }

    public void clearAllVirtualKeys(Player player) {
        this.plugin.getDataManager().clearAllVirtualKeys(player.getUniqueId());
    }

    private static class KeyData {
        String crateName;
        Material itemMaterial;
        String name;
        List<String> lore;

        private KeyData() {
        }
    }
}

