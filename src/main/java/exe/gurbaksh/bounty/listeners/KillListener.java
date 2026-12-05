package exe.gurbaksh.bounty.listeners;

import exe.gurbaksh.bounty.Bounty;
import exe.gurbaksh.bounty.utils.MessageUtils;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class KillListener
implements Listener {
    private final Bounty plugin;

    public KillListener(Bounty plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) {
            return;
        }
        double bounty = this.plugin.getBountyManager().getBounty(victim.getUniqueId());
        if (bounty <= 0.0) {
            return;
        }
        if (killer.equals((Object)victim) && !this.plugin.getConfigManager().isKillMyselfGetReward()) {
            return;
        }
        this.plugin.getBountyManager().claimBounty(victim.getUniqueId(), killer.getUniqueId()).thenAccept(claimedAmount -> {
            if (claimedAmount > 0.0) {
                this.plugin.getEconomy().depositPlayer((OfflinePlayer)killer, (double)claimedAmount);
                String msg = this.plugin.getConfigManager().getMessage("u-got-bounty-kill").replace("%user_name%", victim.getName());
                MessageUtils.sendMessage(killer, msg);
                MessageUtils.sendActionBar(killer, this.plugin.getConfigManager().getActionBar("u-got-bounty-kill").replace("%user_name%", victim.getName()));
                this.plugin.getSoundManager().playSound(killer, "bounty-added");
            }
        });
    }
}

