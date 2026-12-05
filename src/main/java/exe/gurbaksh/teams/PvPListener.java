package exe.gurbaksh.teams;

import exe.gurbaksh.teams.Manager.DataManager;
import exe.gurbaksh.teams.Team;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.projectiles.ProjectileSource;

public class PvPListener
implements Listener {
    private final Team plugin;

    public PvPListener(Team plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        boolean pvpEnabled;
        Projectile proj;
        ProjectileSource shooter;
        Player attacker = null;
        if (event.getDamager() instanceof Player) {
            attacker = (Player)event.getDamager();
        } else if (event.getDamager() instanceof Projectile && (shooter = (proj = (Projectile)event.getDamager()).getShooter()) instanceof Player) {
            attacker = (Player)shooter;
        }
        if (attacker == null) {
            return;
        }
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        Player victim = (Player)event.getEntity();
        if (attacker.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        DataManager attackerTeam = this.plugin.getTeamManager().getPlayerTeam(attacker.getName());
        DataManager victimTeam = this.plugin.getTeamManager().getPlayerTeam(victim.getName());
        if (attackerTeam != null && victimTeam != null && attackerTeam.getName().equalsIgnoreCase(victimTeam.getName()) && !(pvpEnabled = attackerTeam.getTeamConfig().getBoolean("pvp-enabled", false))) {
            event.setCancelled(true);
            String msg = this.plugin.getLangManager().getMessage("team.pvp-disabled-damage");
            if (msg != null && !msg.isEmpty()) {
                attacker.sendMessage(msg);
            }
        }
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            return;
        }
    }
}

