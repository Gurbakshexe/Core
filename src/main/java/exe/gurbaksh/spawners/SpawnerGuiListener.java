package exe.gurbaksh.spawners;

import exe.gurbaksh.spawners.SpawnerData;
import exe.gurbaksh.spawners.SpawnerDropContext;
import exe.gurbaksh.spawners.SpawnerGui;
import exe.gurbaksh.spawners.SpawnerSellFast;
import exe.gurbaksh.spawners.SpawnerType;
import exe.gurbaksh.spawners.Spawners;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

public final class SpawnerGuiListener
implements Listener {
    private final Spawners plugin;

    SpawnerGuiListener(Spawners spawners) {
        this.plugin = spawners;
    }

    @EventHandler
    public void click(InventoryClickEvent inventoryClickEvent) {
        SpawnerType spawnerType;
        Object object = inventoryClickEvent.getWhoClicked();
        if (!(object instanceof Player)) {
            return;
        }
        Player player = (Player)object;
        object = this.plugin.gui().view(player);
        if (object == null) {
            return;
        }
        inventoryClickEvent.setCancelled(true);
        SpawnerData spawnerData = this.plugin.manager().get(((SpawnerGui.View)object).location());
        SpawnerType spawnerType2 = spawnerType = spawnerData == null ? null : this.plugin.manager().type(spawnerData.type);
        if (spawnerData == null || spawnerType == null) {
            player.closeInventory();
            return;
        }
        int n = inventoryClickEvent.getRawSlot();
        if (((SpawnerGui.View)object).confirm()) {
            int n2 = this.plugin.getConfig().getInt("selling.confirm-menu.cancel.slot", 11);
            int n3 = this.plugin.getConfig().getInt("selling.confirm-menu.confirm.slot", 15);
            if (n == n2) {
                this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
                this.plugin.gui().open(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page());
            } else if (n == n3) {
                this.sell(player, (SpawnerGui.View)object);
            }
            return;
        }
        if (n >= 0 && n < spawnerType.stacksPerPage) {
            int n4 = ((SpawnerGui.View)object).page() * spawnerType.stacksPerPage + n;
            this.plugin.manager().withdrawStack(((SpawnerGui.View)object).location(), n4, player, false);
            this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
            this.plugin.gui().open(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page());
            return;
        }
        if (n == spawnerType.previous.slot && ((SpawnerGui.View)object).page() > 0) {
            this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
            this.plugin.gui().open(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page() - 1);
        } else if (n == spawnerType.next.slot) {
            this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
            this.plugin.gui().open(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page() + 1);
        } else if (n == spawnerType.sellAll.slot) {
            if (this.plugin.manager().sellValue(((SpawnerGui.View)object).location()) <= 0.0) {
                player.sendMessage(this.plugin.msg("messages.nothing-to-sell"));
                return;
            }
            if (this.plugin.getConfig().getBoolean("selling.confirm-menu.enabled", true)) {
                this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
                this.plugin.gui().openConfirm(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page());
            } else {
                this.sell(player, (SpawnerGui.View)object);
            }
        } else if (n == spawnerType.dropAll.slot) {
            SpawnerDropContext.setPlayer(player);
            this.plugin.manager().dropPage(((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page(), spawnerType.stacksPerPage);
            SpawnerDropContext.clear();
            this.plugin.gui().keepLock(player, (SpawnerGui.View)object);
            this.plugin.gui().open(player, ((SpawnerGui.View)object).location(), ((SpawnerGui.View)object).page());
        }
    }

    private void sell(Player player, SpawnerGui.View view) {
        double d = this.plugin.manager().sellValue(view.location());
        if (d <= 0.0) {
            player.sendMessage(this.plugin.msg("messages.nothing-to-sell"));
            return;
        }
        if (!this.plugin.deposit(player, d)) {
            player.sendMessage("\u00a7cCould not deposit the sale value.");
            return;
        }
        SpawnerSellFast.clear(this.plugin.manager(), view.location());
        player.sendMessage(this.plugin.msg("messages.sell").replace("%value%", this.plugin.money(d)));
        this.plugin.gui().keepLock(player, view);
        this.plugin.gui().open(player, view.location(), view.page());
    }

    @EventHandler
    public void close(InventoryCloseEvent inventoryCloseEvent) {
        HumanEntity humanEntity = inventoryCloseEvent.getPlayer();
        if (humanEntity instanceof Player) {
            Player player = (Player)humanEntity;
            this.plugin.gui().close(player);
        }
    }
}

