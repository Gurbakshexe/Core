package exe.gurbaksh.crates.gui;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.NumberFormatting;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.manager.CrateManager;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

public class ItemEditorGUI
implements Listener {
    private final Crates plugin;
    private final CrateManager.CrateData crateData;
    private final Player player;
    private Inventory inventory;
    private final Map<Integer, Integer> slotToRewardIndex = new HashMap<Integer, Integer>();
    private boolean saved = false;
    private String rootKey;

    public ItemEditorGUI(Crates plugin, CrateManager.CrateData crateData, Player player) {
        this.plugin = plugin;
        this.crateData = crateData;
        this.player = player;
        this.rootKey = this.findRootKey();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    private String findRootKey() {
        File file = new File(this.plugin.getDataFolder(), "crates/" + this.crateData.name + ".yml");
        if (!file.exists()) {
            return this.crateData.name + "-crate";
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        Set rootKeys = config.getKeys(false);
        for (String key : rootKeys) {
            if (!config.contains(key + ".inventory")) continue;
            return key;
        }
        return this.crateData.name + "-crate";
    }

    public void open() {
        int size = this.crateData.rows * 9;
        String title = ColorUtils.color("&8Edit: " + this.crateData.name);
        this.inventory = Bukkit.createInventory(null, (int)size, (String)title);
        this.slotToRewardIndex.clear();
        for (int i = 0; i < this.crateData.rewards.size(); ++i) {
            CrateManager.Reward reward = this.crateData.rewards.get(i);
            if (reward.slot >= size) continue;
            this.inventory.setItem(reward.slot, reward.icon.clone());
            this.slotToRewardIndex.put(reward.slot, i);
        }
        this.player.openInventory(this.inventory);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        int slot = event.getRawSlot();
        int size = this.crateData.rows * 9;
        if (slot < 0 || slot >= size) {
            return;
        }
        event.setCancelled(false);
        this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {}, null);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        event.setCancelled(false);
        this.player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {}, null);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!event.getInventory().equals((Object)this.inventory)) {
            return;
        }
        HumanEntity humanEntity = event.getPlayer();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player p = (Player)humanEntity;
        if (!p.equals((Object)this.player)) {
            return;
        }
        if (!this.saved) {
            this.saveCurrentItems();
        }
        InventoryClickEvent.getHandlerList().unregister((Listener)this);
        InventoryDragEvent.getHandlerList().unregister((Listener)this);
        InventoryCloseEvent.getHandlerList().unregister((Listener)this);
    }

    private void saveCurrentItems() {
        ArrayList<CrateManager.Reward> newRewards = new ArrayList<CrateManager.Reward>();
        for (int slot = 0; slot < this.crateData.rows * 9; ++slot) {
            ItemStack item = this.inventory.getItem(slot);
            if (item == null || item.getType() == Material.AIR) continue;
            CrateManager.Reward reward = new CrateManager.Reward();
            reward.slot = slot;
            reward.icon = item.clone();
            if (this.slotToRewardIndex.containsKey(slot)) {
                int oldIndex = this.slotToRewardIndex.get(slot);
                if (oldIndex < this.crateData.rewards.size()) {
                    reward.commands = new ArrayList<String>(this.crateData.rewards.get((int)oldIndex).commands);
                    reward.chance = this.crateData.rewards.get((int)oldIndex).chance;
                }
            } else {
                reward.commands = new ArrayList<String>();
                reward.chance = 100.0;
            }
            newRewards.add(reward);
        }
        newRewards.sort(Comparator.comparingInt(r -> r.slot));
        this.crateData.rewards.clear();
        this.crateData.rewards.addAll(newRewards);
        this.saveToYaml();
        this.slotToRewardIndex.clear();
        for (int i = 0; i < this.crateData.rewards.size(); ++i) {
            this.slotToRewardIndex.put(this.crateData.rewards.get((int)i).slot, i);
        }
        this.saved = true;
    }

    private void saveToYaml() {
        File file = new File(this.plugin.getDataFolder(), "crates/" + this.crateData.name + ".yml");
        if (!file.exists()) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.crate-not-found", "crate", this.crateData.name);
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        config.set(this.rootKey + ".rewards", null);
        for (int i = 0; i < this.crateData.rewards.size(); ++i) {
            CrateManager.Reward reward = this.crateData.rewards.get(i);
            String path = this.rootKey + ".rewards." + (i + 1);
            config.set(path + ".slot", (Object)reward.slot);
            config.set(path + ".icon.material", (Object)reward.icon.getType().name());
            if (reward.icon.getAmount() > 1) {
                config.set(path + ".icon.amount", (Object)reward.icon.getAmount());
            }
            if (reward.icon.hasItemMeta()) {
                ArmorTrim trim;
                ArmorMeta armorMeta;
                BlockStateMeta blockStateMeta;
                ItemMeta meta = reward.icon.getItemMeta();
                if (meta.hasDisplayName()) {
                    config.set(path + ".icon.name", (Object)meta.getDisplayName());
                }
                if (meta.hasLore()) {
                    config.set(path + ".icon.lore", (Object)meta.getLore());
                }
                if (meta.hasEnchants()) {
                    for (Map.Entry ench : meta.getEnchants().entrySet()) {
                        config.set(path + ".icon.enchantments." + ((Enchantment)ench.getKey()).getKey().getKey(), ench.getValue());
                    }
                }
                if (meta instanceof PotionMeta) {
                    PotionMeta potionMeta = (PotionMeta)meta;
                    try {
                        PotionType baseType = potionMeta.getBasePotionType();
                        if (baseType != null) {
                            config.set(path + ".icon.potion-type", (Object)baseType.name());
                        }
                    }
                    catch (Exception baseType) { CoreLog.warn("ItemEditorGUI", baseType); }
                    if (potionMeta.hasCustomEffects()) {
                        int effectIndex = 0;
                        for (PotionEffect effect : potionMeta.getCustomEffects()) {
                            String effectPath = path + ".icon.custom-effects.effect" + effectIndex;
                            config.set(effectPath + ".type", (Object)effect.getType().getName());
                            config.set(effectPath + ".duration", (Object)effect.getDuration());
                            config.set(effectPath + ".amplifier", (Object)effect.getAmplifier());
                            config.set(effectPath + ".ambient", (Object)effect.isAmbient());
                            config.set(effectPath + ".particles", (Object)effect.hasParticles());
                            config.set(effectPath + ".icon", (Object)effect.hasIcon());
                            ++effectIndex;
                        }
                    }
                    if (potionMeta.hasColor()) {
                        Color color = potionMeta.getColor();
                        String hexColor = NumberFormatting.stringFormat("#%02X%02X%02X", new Object[]{color.getRed(), color.getGreen(), color.getBlue()});
                        config.set(path + ".icon.color", (Object)hexColor);
                    }
                }
                if (reward.icon.getType().toString().endsWith("SHULKER_BOX") && meta instanceof BlockStateMeta && (blockStateMeta = (BlockStateMeta)meta).hasBlockState()) {
                    try {
                        ShulkerBox shulkerBox = (ShulkerBox)blockStateMeta.getBlockState();
                        Inventory shulkerInv = shulkerBox.getInventory();
                        for (int slot = 0; slot < shulkerInv.getSize(); ++slot) {
                            ItemStack content = shulkerInv.getItem(slot);
                            if (content == null || content.getType() == Material.AIR) continue;
                            String contentPath = path + ".icon.shulker-contents." + slot;
                            this.saveItemToConfig(config, contentPath, content);
                        }
                    }
                    catch (Exception shulkerBox) { CoreLog.warn("ItemEditorGUI", shulkerBox); }
                }
                if (meta instanceof ArmorMeta && (armorMeta = (ArmorMeta)meta).hasTrim() && (trim = armorMeta.getTrim()) != null) {
                    String materialName = trim.getMaterial().getKey().getKey();
                    String patternName = trim.getPattern().getKey().getKey();
                    config.set(path + ".icon.trim.material", (Object)materialName);
                    config.set(path + ".icon.trim.pattern", (Object)patternName);
                }
            }
            config.set(path + ".chance", (Object)(reward.chance + "%"));
            if (reward.commands.isEmpty()) continue;
            config.set(path + ".commands", reward.commands);
        }
        try {
            config.save(file);
            this.plugin.getCrateManager().loadAllCrates();
        }
        catch (Exception e) {
            this.plugin.getLangManager().sendMessage(this.player, "messages.crate-not-found", "crate", this.crateData.name);
            CoreLog.error("ItemEditorGUI", e);
        }
    }

    /*
     * WARNING - void declaration
     */
    private void saveItemToConfig(YamlConfiguration yamlConfiguration, String string, ItemStack itemStack) {
        void item;
        void path;
        void config;
        yamlConfiguration.set(string + ".itemstack", (Object)itemStack.clone());
        config.set((String)path + ".material", (Object)item.getType().name());
        if (item.getAmount() > 1) {
            config.set((String)path + ".amount", (Object)item.getAmount());
        }
        if (item.hasItemMeta()) {
            BlockStateMeta blockStateMeta;
            ItemMeta meta = item.getItemMeta();
            if (meta.hasDisplayName()) {
                config.set((String)path + ".name", (Object)meta.getDisplayName());
            }
            if (meta.hasLore()) {
                config.set((String)path + ".lore", (Object)meta.getLore());
            }
            if (meta.hasEnchants()) {
                for (Map.Entry ench : meta.getEnchants().entrySet()) {
                    config.set((String)path + ".enchantments." + ((Enchantment)ench.getKey()).getKey().getKey(), ench.getValue());
                }
            }
            if (meta instanceof PotionMeta) {
                PotionMeta potionMeta = (PotionMeta)meta;
                try {
                    PotionType baseType = potionMeta.getBasePotionType();
                    if (baseType != null) {
                        config.set((String)path + ".potion-type", (Object)baseType.name());
                    }
                }
                catch (Exception baseType) { CoreLog.warn("ItemEditorGUI", baseType); }
                if (potionMeta.hasCustomEffects()) {
                    int effectIndex = 0;
                    for (PotionEffect effect : potionMeta.getCustomEffects()) {
                        String effectPath = (String)path + ".custom-effects.effect" + effectIndex;
                        config.set(effectPath + ".type", (Object)effect.getType().getName());
                        config.set(effectPath + ".duration", (Object)effect.getDuration());
                        config.set(effectPath + ".amplifier", (Object)effect.getAmplifier());
                        config.set(effectPath + ".ambient", (Object)effect.isAmbient());
                        config.set(effectPath + ".particles", (Object)effect.hasParticles());
                        config.set(effectPath + ".icon", (Object)effect.hasIcon());
                        ++effectIndex;
                    }
                }
                if (potionMeta.hasColor()) {
                    Color color = potionMeta.getColor();
                    String hexColor = NumberFormatting.stringFormat("#%02X%02X%02X", new Object[]{color.getRed(), color.getGreen(), color.getBlue()});
                    config.set((String)path + ".color", (Object)hexColor);
                }
            }
            if (item.getType().toString().endsWith("SHULKER_BOX") && meta instanceof BlockStateMeta && (blockStateMeta = (BlockStateMeta)meta).hasBlockState()) {
                try {
                    ShulkerBox shulkerBox = (ShulkerBox)blockStateMeta.getBlockState();
                    Inventory shulkerInv = shulkerBox.getInventory();
                    for (int slot = 0; slot < shulkerInv.getSize(); ++slot) {
                        ItemStack content = shulkerInv.getItem(slot);
                        if (content == null || content.getType() == Material.AIR) continue;
                        this.saveItemToConfig((YamlConfiguration)config, (String)path + ".shulker-contents." + slot, content);
                    }
                }
                catch (Exception exception) { CoreLog.warn("ItemEditorGUI", exception); }
            }
        }
    }
}

