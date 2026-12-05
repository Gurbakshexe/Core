package exe.gurbaksh.nightvision;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class NightVision
extends FeatureModule
implements Listener {
    private final Set<UUID> enabledPlayers = new HashSet<UUID>();

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.reload();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        for (Player player : this.getServer().getOnlinePlayers()) {
            if (!this.enabledPlayers.contains(player.getUniqueId())) continue;
            this.apply(player);
        }
    }

    @Override
    public void onDisable() {
        this.savePlayers();
    }

    public void reload() {
        this.reloadConfig();
        this.enabledPlayers.clear();
        for (String string : this.getConfig().getStringList("enabled-players")) {
            try {
                this.enabledPlayers.add(UUID.fromString(string));
            }
            catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("NightVision", illegalArgumentException); }
        }
        for (Player string : this.getServer().getOnlinePlayers()) {
            if (this.enabledPlayers.contains(string.getUniqueId())) {
                this.apply(string);
                continue;
            }
            string.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (!command.getName().equalsIgnoreCase("nv")) {
            return false;
        }
        if (stringArray.length > 0 && stringArray[0].equalsIgnoreCase("reload")) {
            String string2 = this.getConfig().getString("permissions.reload", "core.nightvision.reload");
            if (!commandSender.hasPermission(string2)) {
                commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
                return true;
            }
            this.reload();
            commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.reloaded", "&aNightVision configuration reloaded.")));
            return true;
        }
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(ColorUtils.color(this.getConfig().getString("messages.players-only", "&cOnly players can use this command.")));
            return true;
        }
        Player player = (Player)commandSender;
        if (!this.getConfig().getBoolean("enabled", true)) {
            player.sendMessage(ColorUtils.color(this.getConfig().getString("messages.feature-disabled", "&cNightVision is currently disabled.")));
            return true;
        }
        String string3 = this.getConfig().getString("permissions.use", "core.nightvision.use");
        if (!player.hasPermission(string3)) {
            player.sendMessage(ColorUtils.color(this.getConfig().getString("messages.no-permission", "&cYou do not have permission.")));
            return true;
        }
        UUID uUID = player.getUniqueId();
        if (this.enabledPlayers.remove(uUID)) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
            this.savePlayers();
            player.sendMessage(ColorUtils.color(this.getConfig().getString("messages.disabled", "&cNight vision disabled.")));
        } else {
            this.enabledPlayers.add(uUID);
            this.apply(player);
            this.savePlayers();
            player.sendMessage(ColorUtils.color(this.getConfig().getString("messages.enabled", "&aNight vision enabled.")));
        }
        return true;
    }

    @EventHandler(priority=EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent playerJoinEvent) {
        if (this.enabledPlayers.contains(playerJoinEvent.getPlayer().getUniqueId())) {
            this.apply(playerJoinEvent.getPlayer());
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onPotionChange(EntityPotionEffectEvent entityPotionEffectEvent) {
        org.bukkit.entity.Entity livingEntity = entityPotionEffectEvent.getEntity();
        if (!(livingEntity instanceof Player)) {
            return;
        }
        Player player = (Player)livingEntity;
        if (!this.enabledPlayers.contains(player.getUniqueId())) {
            return;
        }
        if (entityPotionEffectEvent.getOldEffect() == null || entityPotionEffectEvent.getOldEffect().getType() != PotionEffectType.NIGHT_VISION) {
            return;
        }
        if (entityPotionEffectEvent.getNewEffect() != null) {
            return;
        }
        if (entityPotionEffectEvent.getCause() != null && entityPotionEffectEvent.getCause().name().equals("TOTEM")) {
            entityPotionEffectEvent.setCancelled(true);
        }
    }

    private void apply(Player player) {
        if (!this.getConfig().getBoolean("enabled", true)) {
            return;
        }
        int n = Math.max(0, this.getConfig().getInt("effect.amplifier", 0));
        boolean bl = this.getConfig().getBoolean("effect.ambient", false);
        boolean bl2 = this.getConfig().getBoolean("effect.particles", false);
        boolean bl3 = this.getConfig().getBoolean("effect.icon", true);
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, -1, n, bl, bl2, bl3), true);
    }

    private void savePlayers() {
        List<String> list = this.enabledPlayers.stream().map(UUID::toString).sorted().toList();
        this.getConfig().set("enabled-players", list);
        this.saveConfig();
    }

}

