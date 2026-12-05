package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.spawners.LocationKey;
import exe.gurbaksh.spawners.SpawnerConfirmHead;
import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerGuiNaming;
import exe.gurbaksh.spawners.SpawnerInfoTooltip;
import exe.gurbaksh.spawners.SpawnerMainHead;
import exe.gurbaksh.spawners.SpawnerType;
import exe.gurbaksh.spawners.Spawners;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class SpawnerGui {
    private final Spawners plugin;
    private final Map<UUID, View> open = new ConcurrentHashMap<UUID, View>();
    private final Map<LocationKey, UUID> locks = new ConcurrentHashMap<LocationKey, UUID>();
    private final Set<UUID> transitioning = ConcurrentHashMap.newKeySet();

    SpawnerGui(Spawners spawners) {
        this.plugin = spawners;
    }

    public View view(Player player) {
        return this.open.get(player.getUniqueId());
    }

    public boolean open(Player player, Location location, int n) {
        SpawnerType spawnerType;
        SpawnerData spawnerData = this.plugin.manager().get(location);
        SpawnerType spawnerType2 = spawnerType = spawnerData == null ? null : this.plugin.manager().type(spawnerData.type);
        if (spawnerData == null || spawnerType == null) {
            return false;
        }
        LocationKey locationKey = LocationKey.of(location);
        UUID uUID = this.locks.putIfAbsent(locationKey, player.getUniqueId());
        if (uUID != null && !uUID.equals(player.getUniqueId())) {
            String string = Bukkit.getPlayer((UUID)uUID) == null ? "another player" : Bukkit.getPlayer((UUID)uUID).getName();
            player.sendMessage(this.plugin.msg("messages.gui-in-use").replace("%player%", string));
            return false;
        }
        List<Map.Entry<String, Long>> list = this.plugin.manager().stacks(spawnerData);
        int n2 = spawnerType.stacksPerPage;
        int n3 = Math.max(1, (list.size() + n2 - 1) / n2);
        int n4 = Math.max(0, Math.min(n, n3 - 1));
        String string = spawnerType.guiTitle.replace("%amount%", String.valueOf(spawnerData.amount));
        Inventory inventory = this.plugin.getServer().createInventory(null, spawnerType.guiSize, ColorUtils.color(string));
        int n5 = n4 * n2;
        int n6 = Math.min(list.size(), n5 + n2);
        for (int i = n5; i < n6; ++i) {
            Map.Entry<String, Long> entry = list.get(i);
            Material material = Material.matchMaterial((String)entry.getKey());
            if (material == null) continue;
            int n7 = (int)Math.min(64L, entry.getValue());
            String string2 = "&f" + SpawnerGui.pretty(entry.getKey());
            String cfr_ignored_0 = "&7Amount: &f" + String.valueOf(entry.getValue());
            inventory.setItem(i - n5, this.item(material, n7, string2, java.util.Collections.singletonList(cfr_ignored_0)));
        }
        this.put(inventory, spawnerType.sellAll, spawnerType.sellAll.name, spawnerType.sellAll.lore);
        this.put(inventory, spawnerType.dropAll, spawnerType.dropAll.name, spawnerType.dropAll.lore);
        long l = this.plugin.manager().capacity(spawnerData, spawnerType);
        long l2 = spawnerData.stored();
        double d = l <= 0L ? 0.0 : Math.min(100.0, (double)l2 * 100.0 / (double)l);
        ArrayList<Object> arrayList = new ArrayList<Object>();
        for (SpawnerType.Drop object : spawnerType.drops) {
            long l3 = spawnerData.storage.getOrDefault(object.material.name(), 0L);
            if (l3 <= 0L) continue;
            arrayList.add(spawnerType.storageLine.replace("%amount%", String.valueOf(l3)).replace("%item%", SpawnerGui.pretty(object.material.name())));
        }
        for (String string3 : spawnerType.info.lore) {
            if (string3.equalsIgnoreCase("%storage_list%")) continue;
            arrayList.add(string3.replace("%filled_percent%", this.plugin.percent(d)).replace("%amount%", String.valueOf(spawnerData.amount)));
        }
        if (arrayList.isEmpty()) {
            arrayList.add("#00fc88(" + this.plugin.percent(d) + "% filled)");
        }
        SpawnerType.GuiItem guiItem = spawnerType.info;
        spawnerType.info.name.replace("%amount%", String.valueOf(spawnerData.amount));
        ArrayList<Object> arrayList2 = arrayList;
        SpawnerMainHead.put(this, inventory, guiItem, SpawnerInfoTooltip.title(arrayList2), SpawnerInfoTooltip.remaining(arrayList2), spawnerType);
        if (n4 > 0) {
            this.put(inventory, spawnerType.previous, spawnerType.previous.name, spawnerType.previous.lore);
        }
        if (n4 < n3 - 1) {
            this.put(inventory, spawnerType.next, spawnerType.next.name, spawnerType.next.lore);
        }
        if (this.open.containsKey(player.getUniqueId())) {
            this.transitioning.add(player.getUniqueId());
        }
        this.open.put(player.getUniqueId(), new View(location, n4, false));
        player.openInventory(inventory);
        return true;
    }

    public void openConfirm(Player player, Location location, int n) {
        SpawnerType spawnerType;
        SpawnerData spawnerData = this.plugin.manager().get(location);
        SpawnerType spawnerType2 = spawnerType = spawnerData == null ? null : this.plugin.manager().type(spawnerData.type);
        if (spawnerData == null || spawnerType == null) {
            return;
        }
        int n2 = SpawnerGui.normalize(this.plugin.getConfig().getInt("selling.confirm-menu.size", 27));
        String string = this.plugin.getConfig().getString("selling.confirm-menu.title", "#545657\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d s\u1d07\u029f\u029f");
        Inventory inventory = this.plugin.getServer().createInventory(null, n2, ColorUtils.color(string));
        Material material = SpawnerGui.mat(this.plugin.getConfig().getString("selling.confirm-menu.cancel.material", "RED_STAINED_GLASS_PANE"), Material.RED_STAINED_GLASS_PANE);
        Material material2 = SpawnerGui.mat(this.plugin.getConfig().getString("selling.confirm-menu.confirm.material", "GREEN_STAINED_GLASS_PANE"), Material.GREEN_STAINED_GLASS_PANE);
        int n3 = this.plugin.getConfig().getInt("selling.confirm-menu.cancel.slot", 11);
        int n4 = this.plugin.getConfig().getInt("selling.confirm-menu.info.slot", 13);
        int n5 = this.plugin.getConfig().getInt("selling.confirm-menu.confirm.slot", 15);
        inventory.setItem(n3, this.item(material, 1, this.plugin.getConfig().getString("selling.confirm-menu.cancel.name", "#ff0000\u1d04\u1d00\u0274\u1d04\u1d07\u029f"), this.plugin.getConfig().getStringList("selling.confirm-menu.cancel.lore")));
        ArrayList<String> arrayList = new ArrayList<String>();
        String string2 = this.plugin.getConfig().getString("selling.confirm-menu.info.storage-line", "#00fc88%amount% &f%item%");
        for (SpawnerType.Drop drop : spawnerType.drops) {
            long l = spawnerData.storage.getOrDefault(drop.material.name(), 0L);
            if (l <= 0L) continue;
            arrayList.add(string2.replace("%amount%", String.valueOf(l)).replace("%item%", SpawnerGui.pretty(drop.material.name())));
        }
        if (arrayList.isEmpty()) {
            arrayList.add(this.plugin.msg("messages.nothing-to-sell"));
        }
        inventory.setItem(n4, (ItemStack)SpawnerConfirmHead.create(this, Material.PLAYER_HEAD, 1, this.plugin.getConfig().getString("selling.confirm-menu.info.name", "#00fc88\u029f\u1d0f\u1d0f\u1d1b"), arrayList, spawnerType));
        double d = this.plugin.manager().sellValue(location);
        ArrayList<String> arrayList2 = new ArrayList<String>();
        for (String string3 : this.plugin.getConfig().getStringList("selling.confirm-menu.confirm.lore")) {
            arrayList2.add(string3.replace("%value%", this.plugin.money(d)));
        }
        inventory.setItem(n5, this.item(material2, 1, this.plugin.getConfig().getString("selling.confirm-menu.confirm.name", "#00fc88\u1d04\u1d0f\u0274\u0493\u026a\u0280\u1d0d"), arrayList2));
        if (this.open.containsKey(player.getUniqueId())) {
            this.transitioning.add(player.getUniqueId());
        }
        this.open.put(player.getUniqueId(), new View(location, n, true));
        player.openInventory(inventory);
    }

    public void close(Player player) {
        if (this.transitioning.remove(player.getUniqueId())) {
            return;
        }
        View view = this.open.remove(player.getUniqueId());
        if (view != null) {
            this.locks.remove(LocationKey.of(view.location()), player.getUniqueId());
        }
    }

    public void keepLock(Player player, View view) {
        if (view != null) {
            this.locks.put(LocationKey.of(view.location()), player.getUniqueId());
        }
    }

    private void put(Inventory inventory, SpawnerType.GuiItem guiItem, String string, List<String> list) {
        if (guiItem.slot < 0 || guiItem.slot >= inventory.getSize()) {
            return;
        }
        inventory.setItem(guiItem.slot, this.item(guiItem.material, 1, string, list));
    }

    private ItemStack item(Material material, int n, String string, List<String> list) {
        ItemStack itemStack = new ItemStack(material, Math.max(1, Math.min(64, n)));
        ItemMeta itemMeta = itemStack.getItemMeta();
        if (itemMeta != null) {
            SpawnerGuiNaming.setIfPresent(itemMeta, ColorUtils.color(string == null ? "" : string));
            ArrayList<String> arrayList = new ArrayList<String>();
            if (list != null) {
                for (String string2 : list) {
                    arrayList.add(ColorUtils.color(string2));
                }
            }
            itemMeta.setLore(arrayList);
            itemStack.setItemMeta(itemMeta);
        }
        return itemStack;
    }

    private static Material mat(String string, Material material) {
        Material material2 = Material.matchMaterial((String)(string == null ? "" : string));
        return material2 == null ? material : material2;
    }

    private static int normalize(int n) {
        return Math.max(9, Math.min(54, (n + 8) / 9 * 9));
    }

    private static String pretty(String string) {
        return string.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public record View(Location location, int page, boolean confirm) {
    }
}

