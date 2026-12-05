package exe.gurbaksh.warp;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.Sched;

import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.warp.WarpsFeature$1;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class WarpsFeature
extends FeatureModule
implements Listener {
    private File warpsFile;
    private File messagesFile;
    private FileConfiguration warpsConfig;
    private FileConfiguration messages;
    private final Map<UUID, Sched.Handle> pending = new HashMap<UUID, Sched.Handle>();
    private final Map<UUID, Location> starts = new HashMap<UUID, Location>();

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.ensureResource("messages.yml");
        this.ensureResource("warps.yml");
        this.reloadAll();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
        for (Sched.Handle bukkitTask : this.pending.values()) {
            if (bukkitTask == null) continue;
            bukkitTask.cancel();
        }
        this.pending.clear();
        this.starts.clear();
    }

    public void reloadAll() {
        this.reloadConfig();
        this.messagesFile = new File(this.getDataFolder(), "messages.yml");
        this.warpsFile = new File(this.getDataFolder(), "warps.yml");
        this.messages = YamlConfiguration.loadConfiguration((File)this.messagesFile);
        this.warpsConfig = YamlConfiguration.loadConfiguration((File)this.warpsFile);
    }

    public void reloadConfigs() {
        this.reloadAll();
    }

    public void loadConfigurations() {
        this.reloadAll();
    }

    private void ensureResource(String string) {
        File file = new File(this.getDataFolder(), string);
        if (!file.exists()) {
            this.saveResource(string, false);
        }
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2 = command.getName().toLowerCase(Locale.ROOT);
        if (!(commandSender instanceof Player)) {
            commandSender.sendMessage(ColorUtils.color("&cThis command can only be used by players."));
            return true;
        }
        Player player = (Player)commandSender;
        switch (string2) {
            case "setwarp": {
                return this.setWarp(player, stringArray);
            }
            case "delwarp": {
                return this.delWarp(player, stringArray);
            }
            case "warp": {
                return this.warp(player, stringArray);
            }
            case "reloadwarpsconfig": 
            case "reloadwarpsmessages": {
                commandSender.sendMessage(ColorUtils.color("&cUse &f/core reload &cto reload Core features."));
                return true;
            }
        }
        return false;
    }

    private boolean setWarp(Player player, String[] stringArray) {
        if (!player.hasPermission("core.warps.admin")) {
            return this.noPermission(player);
        }
        if (stringArray.length != 1) {
            player.sendMessage(this.msg("setwarp_usage"));
            return true;
        }
        String string = this.normalize(stringArray[0]);
        if (this.warpsConfig.contains("warps." + string)) {
            player.sendMessage(this.msg("warp_already_exists").replace("%warp%", string));
            return true;
        }
        Location location = player.getLocation();
        String string2 = "warps." + string + ".";
        this.warpsConfig.set(string2 + "world", (Object)location.getWorld().getName());
        this.warpsConfig.set(string2 + "x", (Object)location.getX());
        this.warpsConfig.set(string2 + "y", (Object)location.getY());
        this.warpsConfig.set(string2 + "z", (Object)location.getZ());
        this.warpsConfig.set(string2 + "yaw", (Object)Float.valueOf(location.getYaw()));
        this.warpsConfig.set(string2 + "pitch", (Object)Float.valueOf(location.getPitch()));
        this.saveWarps();
        player.sendMessage(this.msg("warp_set").replace("%warp%", string));
        return true;
    }

    private boolean delWarp(Player player, String[] stringArray) {
        if (!player.hasPermission("core.warps.admin")) {
            return this.noPermission(player);
        }
        if (stringArray.length != 1) {
            player.sendMessage(this.msg("delwarp_usage"));
            return true;
        }
        String string = this.normalize(stringArray[0]);
        if (!this.warpsConfig.contains("warps." + string)) {
            player.sendMessage(this.msg("warp_not_found").replace("%warp%", string));
            return true;
        }
        this.warpsConfig.set("warps." + string, null);
        this.saveWarps();
        player.sendMessage(this.msg("warp_deleted").replace("%warp%", string));
        return true;
    }

    private boolean warp(Player player, String[] stringArray) {
        boolean bl;
        if (!player.hasPermission("core.warps.use")) {
            return this.noPermission(player);
        }
        if (stringArray.length == 0) {
            Set<String> set = this.warpNames();
            if (set.isEmpty()) {
                player.sendMessage(this.msg("no_warps_set"));
            } else {
                player.sendMessage(this.msg("available_warps").replace("%warps%", String.join((CharSequence)", ", set)));
            }
            return true;
        }
        if (stringArray.length != 1) {
            player.sendMessage(this.msg("warp_usage"));
            return true;
        }
        String string2 = this.normalize(stringArray[0]);
        Location location = this.getWarp(string2);
        if (location == null) {
            player.sendMessage(this.msg("warp_not_found").replace("%warp%", string2));
            return true;
        }
        if (this.pending.containsKey(player.getUniqueId())) {
            player.sendMessage(this.msg("already_teleporting"));
            return true;
        }
        int n = Math.max(0, this.getConfig().getInt("teleport_countdown", 5));
        boolean bl2 = bl = player.hasPermission("core.warps.bypasscountdown") || this.getConfig().getStringList("countdown-bypass-worlds").stream().anyMatch(string -> string.equalsIgnoreCase(player.getWorld().getName()));
        if (bl || n == 0) {
            this.completeTeleport(player, location, string2);
            return true;
        }
        this.starts.put(player.getUniqueId(), player.getLocation().clone());
        this.play(player, "teleport_start");
        int[] nArray = new int[]{n};
        Sched.Handle bukkitTask = Sched.entityTimer((Plugin)this, player, () -> {
            if (!player.isOnline()) {
                this.cancelPending(player.getUniqueId());
                return;
            }
            if (nArray[0] <= 0) {
                this.cancelPending(player.getUniqueId());
                this.completeTeleport(player, location, string2);
                return;
            }
            String countdownMessage = this.msg("teleport_countdown").replace("%seconds%", String.valueOf(nArray[0]));
            if (this.getConfig().getBoolean("messages-chat", false)) {
                player.sendMessage(countdownMessage);
            }
            if (this.getConfig().getBoolean("messages-action-bar", true)) {
                player.sendActionBar(countdownMessage);
            }
            nArray[0] = nArray[0] - 1;
        }, 0L, 20L);
        this.pending.put(player.getUniqueId(), bukkitTask);
        return true;
    }

    private void completeTeleport(Player player, Location location, String string) {
        if (Sched.isFolia()) {
            player.teleportAsync(location);
        } else {
            player.teleport(location);
        }
        this.play(player, "teleport_success");
        player.sendMessage(this.msg("teleported_to_warp").replace("%warp%", string));
    }

    @EventHandler
    public void onMove(PlayerMoveEvent playerMoveEvent) {
        UUID uUID = playerMoveEvent.getPlayer().getUniqueId();
        if (!this.pending.containsKey(uUID) || playerMoveEvent.getTo() == null) {
            return;
        }
        Location location = this.starts.get(uUID);
        Location location2 = playerMoveEvent.getTo();
        if (location == null) {
            return;
        }
        if (location.getWorld() != location2.getWorld() || location.getBlockX() != location2.getBlockX() || location.getBlockY() != location2.getBlockY() || location.getBlockZ() != location2.getBlockZ()) {
            this.cancelPending(uUID);
            this.play(playerMoveEvent.getPlayer(), "teleport_cancel");
            playerMoveEvent.getPlayer().sendMessage(this.msg("teleport_cancelled_movement"));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent playerQuitEvent) {
        this.cancelPending(playerQuitEvent.getPlayer().getUniqueId());
    }

    private void cancelPending(UUID uUID) {
        Sched.Handle bukkitTask = this.pending.remove(uUID);
        this.starts.remove(uUID);
        if (bukkitTask != null) {
            bukkitTask.cancel();
        }
    }

    private Location getWarp(String string) {
        String string2 = "warps." + string + ".";
        String string3 = this.warpsConfig.getString(string2 + "world");
        if (string3 == null) {
            return null;
        }
        World world = Bukkit.getWorld((String)string3);
        if (world == null) {
            return null;
        }
        return new Location(world, this.warpsConfig.getDouble(string2 + "x"), this.warpsConfig.getDouble(string2 + "y"), this.warpsConfig.getDouble(string2 + "z"), (float)this.warpsConfig.getDouble(string2 + "yaw"), (float)this.warpsConfig.getDouble(string2 + "pitch"));
    }

    private Set<String> warpNames() {
        if (!this.warpsConfig.isConfigurationSection("warps")) {
            return Collections.emptySet();
        }
        return new WarpsFeature$1(this, String.CASE_INSENSITIVE_ORDER);
    }

    private void saveWarps() {
        try {
            this.warpsConfig.save(this.warpsFile);
        }
        catch (IOException iOException) {
            this.getLogger().warning("Could not save Warps/warps.yml: " + iOException.getMessage());
        }
    }

    private boolean noPermission(Player player) {
        player.sendMessage(this.msg("no_permission"));
        return true;
    }

    private String normalize(String string) {
        return string.toLowerCase(Locale.ROOT);
    }

    private String msg(String string) {
        return ColorUtils.color(this.messages.getString("messages." + string, "&cMissing message: " + string));
    }

    private void play(Player player, String string) {
        if (!this.getConfig().getBoolean("sounds.enable", true)) {
            return;
        }
        String string2 = this.getConfig().getString("sounds." + string);
        if (string2 == null || string2.isBlank()) {
            return;
        }
        try {
            player.playSound(player.getLocation(), Sound.valueOf((String)string2.toUpperCase(Locale.ROOT)), 1.0f, 1.0f);
        }
        catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("WarpsFeature", illegalArgumentException); }
    }

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
        if (command.getName().equalsIgnoreCase("warp") && stringArray.length == 1) {
            String string2 = stringArray[0].toLowerCase(Locale.ROOT);
            ArrayList<String> arrayList = new ArrayList<String>();
            for (String string3 : this.warpNames()) {
                if (!string3.toLowerCase(Locale.ROOT).startsWith(string2)) continue;
                arrayList.add(string3);
            }
            Collections.sort(arrayList, String.CASE_INSENSITIVE_ORDER);
            return arrayList;
        }
        return super.onTabComplete(commandSender, command, string, stringArray);
    }
}

