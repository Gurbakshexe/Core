package exe.gurbaksh.teams.Manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.teams.Manager.DataManager;
import exe.gurbaksh.teams.Team;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public class HomeManager {
    private final Team plugin;
    private final Map<UUID, Object[]> activeTeleports;
    private final Map<UUID, Boolean> teleportingPlayers;
    private int teleportDelay = 5;
    private double maxDistance = 0.3;

    public HomeManager(Team plugin) {
        this.plugin = plugin;
        this.activeTeleports = new ConcurrentHashMap<UUID, Object[]>();
        this.teleportingPlayers = new ConcurrentHashMap<UUID, Boolean>();
        this.loadTeleportSettings();
    }

    private void loadTeleportSettings() {
        this.teleportDelay = this.plugin.getConfig().getInt("team-home.teleport-delay", 5);
        this.maxDistance = this.plugin.getConfig().getDouble("team-home.teleport-distance", 0.3);
    }

    public void reloadSettings() {
        this.loadTeleportSettings();
    }

    private boolean isHomeEnabled() {
        return this.plugin.getConfig().getBoolean("team-home.enabled", true);
    }

    private void sendActionBar(Player player, String message) {
        String coloredMessage = ColorUtils.color(message);
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, (BaseComponent)new TextComponent(coloredMessage));
    }

    public boolean isTeleporting(Player player) {
        return this.teleportingPlayers.getOrDefault(player.getUniqueId(), false);
    }

    private void setTeleporting(Player player, boolean teleporting) {
        if (teleporting) {
            this.teleportingPlayers.put(player.getUniqueId(), true);
        } else {
            this.teleportingPlayers.remove(player.getUniqueId());
        }
    }

    public boolean setHome(Player player) {
        boolean hasPerm;
        if (!this.isHomeEnabled()) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.team-home-disabled"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        DataManager team = this.plugin.getTeamManager().getPlayerTeam(player.getName());
        if (team == null) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.not-in-team"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (!team.isLeader(player.getName()) && !(hasPerm = this.plugin.getRankManager().hasPermission(player.getName(), team.getName(), "home_set"))) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.insufficient-rank"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        Location homeLocation = player.getLocation();
        team.setHome(homeLocation);
        player.sendMessage(this.plugin.getLangManager().getMessage("team.home-set").replace("%x%", String.valueOf(homeLocation.getBlockX())).replace("%y%", String.valueOf(homeLocation.getBlockY())).replace("%z%", String.valueOf(homeLocation.getBlockZ())));
        this.plugin.getSoundManager().playSound(player, "success-sound");
        return true;
    }

    public boolean teleportToHome(Player player) {
        boolean hasPerm;
        if (!this.isHomeEnabled()) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.team-home-disabled"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        DataManager team = this.plugin.getTeamManager().getPlayerTeam(player.getName());
        if (team == null) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.not-in-team"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (!team.isLeader(player.getName()) && !(hasPerm = this.plugin.getRankManager().hasPermission(player.getName(), team.getName(), "home_access"))) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.insufficient-rank"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        Location homeLocation = team.getHome();
        if (homeLocation == null) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.no-team-home"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (homeLocation.getWorld() == null) {
            return false;
        }
        if (this.isTeleporting(player)) {
            this.sendActionBar(player, this.plugin.getLangManager().getMessageWithoutPrefix("team.already-teleporting"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (player.hasPermission("team.home.bypass")) {
            this.performTeleport(player, homeLocation);
        } else {
            this.startTeleport(player, homeLocation);
        }
        return true;
    }

    private void performTeleport(Player player, Location location) {
        if (this.plugin.isFolia()) {
            player.teleportAsync(location).thenAccept(success -> {
                if (success.booleanValue()) {
                    this.plugin.runTask(player, () -> {
                        this.sendActionBar(player, this.plugin.getLangManager().getMessageWithoutPrefix("team.teleport-completed"));
                        this.plugin.getSoundManager().playSound(player, "teleport-complete");
                    });
                }
            });
        } else {
            player.teleport(location);
            this.sendActionBar(player, this.plugin.getLangManager().getMessageWithoutPrefix("team.teleport-completed"));
            this.plugin.getSoundManager().playSound(player, "teleport-complete");
        }
    }

    private void startTeleport(final Player player, final Location targetLocation) {
        this.setTeleporting(player, true);
        final Location startLocation = player.getLocation().clone();
        final String startWorldName = startLocation.getWorld().getName();
        final double maxDistanceSquared = this.maxDistance * this.maxDistance;
        final int teleportDelayCopy = this.teleportDelay;
        final Object[] taskHolder = new Object[1];
        String startMessage = this.plugin.getLangManager().getMessageWithoutPrefix("team.teleport-countdown").replace("%count%", String.valueOf(teleportDelayCopy));
        this.sendActionBar(player, startMessage);
        this.plugin.getSoundManager().playSound(player, "teleport-cooldown");
        Runnable countdownTask = new Runnable(){
            int count;
            boolean firstRun;
            Location lastValidLocation;
            String lastWorldName;
            boolean isCancelled;
            final /* synthetic */ HomeManager this$0;
            {
                this.this$0 = this$0;
                this.count = teleportDelayCopy;
                this.firstRun = true;
                this.lastValidLocation = startLocation.clone();
                this.lastWorldName = startWorldName;
                this.isCancelled = false;
            }

            private void cancelTask() {
                if (this.isCancelled) {
                    return;
                }
                this.isCancelled = true;
                if (taskHolder[0] != null) {
                    this.this$0.plugin.cancelTask(taskHolder[0]);
                    taskHolder[0] = null;
                }
                this.this$0.setTeleporting(player, false);
                this.this$0.activeTeleports.remove(player.getUniqueId());
            }

            @Override
            public void run() {
                if (this.isCancelled) {
                    return;
                }
                if (this.firstRun) {
                    this.firstRun = false;
                    return;
                }
                if (!this.this$0.isTeleporting(player) || !player.isOnline()) {
                    this.cancelTask();
                    return;
                }
                DataManager team = this.this$0.plugin.getTeamManager().getPlayerTeam(player.getName());
                if (team == null || team.getHome() == null) {
                    this.this$0.plugin.runTask(player, () -> {
                        player.sendMessage(this.this$0.plugin.getLangManager().getMessage("errors.no-team-home"));
                        this.this$0.plugin.getSoundManager().playSound(player, "error-sound");
                    });
                    this.cancelTask();
                    return;
                }
                Location currentLocation = player.getLocation();
                String currentWorldName = currentLocation.getWorld().getName();
                if (!currentWorldName.equals(this.lastWorldName)) {
                    this.lastWorldName = currentWorldName;
                    this.lastValidLocation = currentLocation.clone();
                } else {
                    double deltaZ;
                    double deltaY;
                    double deltaX = currentLocation.getX() - this.lastValidLocation.getX();
                    double distanceSquared = deltaX * deltaX + (deltaY = currentLocation.getY() - this.lastValidLocation.getY()) * deltaY + (deltaZ = currentLocation.getZ() - this.lastValidLocation.getZ()) * deltaZ;
                    if (distanceSquared > maxDistanceSquared) {
                        this.this$0.plugin.runTask(player, () -> {
                            this.this$0.sendActionBar(player, this.this$0.plugin.getLangManager().getMessageWithoutPrefix("team.teleport-cancelled"));
                            this.this$0.plugin.getSoundManager().playSound(player, "teleport-cancel");
                        });
                        this.cancelTask();
                        return;
                    }
                    this.lastValidLocation = currentLocation.clone();
                }
                --this.count;
                if (this.count <= 0) {
                    this.this$0.plugin.runTask(player, () -> this.this$0.performTeleport(player, targetLocation));
                    this.cancelTask();
                } else {
                    int currentCount = this.count;
                    this.this$0.plugin.runTask(player, () -> {
                        String countdownMessage = this.this$0.plugin.getLangManager().getMessageWithoutPrefix("team.teleport-countdown").replace("%count%", String.valueOf(currentCount));
                        this.this$0.sendActionBar(player, countdownMessage);
                        this.this$0.plugin.getSoundManager().playSound(player, "teleport-cooldown");
                    });
                }
            }
        };
        taskHolder[0] = this.plugin.runGlobalTimer(countdownTask, 1L, 20L);
        this.activeTeleports.put(player.getUniqueId(), taskHolder);
    }

    public boolean deleteHome(Player player) {
        if (!this.isHomeEnabled()) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.team-home-disabled"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        DataManager team = this.plugin.getTeamManager().getPlayerTeam(player.getName());
        if (team == null) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.not-in-team"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (!team.isLeader(player.getName())) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.insufficient-rank"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        if (!team.hasHome()) {
            player.sendMessage(this.plugin.getLangManager().getMessage("errors.no-team-home"));
            this.plugin.getSoundManager().playSound(player, "error-sound");
            return false;
        }
        team.deleteHome();
        player.sendMessage(this.plugin.getLangManager().getMessage("team.home-deleted"));
        this.plugin.getSoundManager().playSound(player, "success-sound");
        return true;
    }

    public Location getTeamHome(String teamName) {
        if (!this.isHomeEnabled()) {
            return null;
        }
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        if (team != null) {
            return team.getHome();
        }
        return null;
    }

    public boolean hasTeamHome(String teamName) {
        if (!this.isHomeEnabled()) {
            return false;
        }
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        return team != null && team.hasHome();
    }

    public void removeTeamHome(String teamName) {
        if (!this.isHomeEnabled()) {
            return;
        }
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        if (team != null) {
            team.deleteHome();
        }
    }

    public void setTeamHome(String teamName, Location location) {
        if (!this.isHomeEnabled()) {
            return;
        }
        DataManager team = this.plugin.getTeamManager().getTeamByName(teamName);
        if (team != null) {
            team.setHome(location);
        }
    }

    public void onDisable() {
        this.cancelAllTeleports();
    }

    public void cancelAllTeleports() {
        for (Object[] taskData : this.activeTeleports.values()) {
            if (taskData == null || taskData[0] == null) continue;
            this.plugin.cancelTask(taskData[0]);
        }
        this.activeTeleports.clear();
        this.teleportingPlayers.clear();
    }
}

