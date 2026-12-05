package exe.gurbaksh.spawn;

import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.spawn.GUI.AFKGUI;
import exe.gurbaksh.spawn.GUI.SpawnGUI;
import exe.gurbaksh.spawn.Manager.AFKManager;
import exe.gurbaksh.spawn.Manager.SpawnManager;
import exe.gurbaksh.spawn.SpawnData;
import java.util.HashMap;
import java.util.UUID;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

public class Spawn
extends FeatureModule
implements Listener {
    private static Spawn instance;
    private SpawnManager spawnManager;
    private SpawnGUI spawnGUI;
    private AFKManager afkManager;
    private AFKGUI afkGUI;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.spawnManager = new SpawnManager(this);
        this.spawnGUI = new SpawnGUI(this, this.spawnManager);
        this.afkManager = new AFKManager(this, this.spawnManager.getDataManager(), this.spawnManager.getLangManager(), this.spawnManager.getSoundManager());
        this.afkGUI = new AFKGUI(this, this.afkManager);
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        String spawnName;
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.getConfig().getBoolean("first-join.enabled", false) && !this.spawnManager.getDataManager().isFirstJoinDone(uuid) && this.spawnManager.spawnExists(spawnName = this.getConfig().getString("first-join.spawn-name", "first-join"))) {
            final String firstJoinSpawn = spawnName;
            player.getScheduler().runDelayed((Plugin)this, task -> {
                SpawnData spawnData = this.spawnManager.getSpawnData(firstJoinSpawn);
                if (spawnData != null && this.spawnManager.canPlayerUseSpawn(player, spawnData)) {
                    this.spawnManager.teleportToSpawnNoDelay(player, firstJoinSpawn);
                    this.spawnManager.getDataManager().setFirstJoinDone(uuid, true);
                    this.spawnManager.getSoundManager().playTeleportComplete(player);
                }
            }, null, 5L);
            return;
        }
        if (this.getConfig().getBoolean("join.enable", false) && this.spawnManager.spawnExists(spawnName = this.getConfig().getString("join.spawn-name", "spawn1"))) {
            final String joinSpawn = spawnName;
            player.getScheduler().runDelayed((Plugin)this, task -> {
                SpawnData spawnData = this.spawnManager.getSpawnData(joinSpawn);
                if (spawnData != null && this.spawnManager.canPlayerUseSpawn(player, spawnData)) {
                    this.spawnManager.teleportToSpawnNoDelay(player, joinSpawn);
                    this.spawnManager.getSoundManager().playTeleportComplete(player);
                }
            }, null, 5L);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd;
        if (!(sender instanceof Player)) {
            sender.sendMessage(this.spawnManager.getLangManager().getMessage("player-only"));
            return true;
        }
        Player player = (Player)sender;
        switch (cmd = command.getName().toLowerCase()) {
            case "spawn": {
                return this.handleSpawnCommand(player, args);
            }
            case "setspawn": {
                return this.handleSetSpawnCommand(player, args);
            }
            case "delspawn": {
                return this.handleDelSpawnCommand(player, args);
            }
            case "spawns": {
                return this.handleSpawnsCommand(player);
            }
            case "spawnreload": {
                return this.handleReloadCommand(player);
            }
            case "afk": {
                return this.handleAFKCommand(player, args);
            }
            case "setafk": {
                return this.handleSetAFKCommand(player, args);
            }
            case "delafk": {
                return this.handleDelAFKCommand(player, args);
            }
            case "afks": {
                return this.handleAFKsCommand(player);
            }
        }
        return false;
    }

    private boolean handleSpawnCommand(Player player, String[] args) {
        if (args.length == 0) {
            if (this.getConfig().getBoolean("spawn-gui", true)) {
                this.spawnGUI.openGUI(player);
                this.spawnManager.getSoundManager().playClick(player);
            } else {
                if (!this.spawnManager.spawnExists("spawn1")) {
                    this.spawnManager.getLangManager().sendMessage(player, "no-spawns");
                    this.spawnManager.getSoundManager().playNoPermission(player);
                    return true;
                }
                SpawnData spawnData = this.spawnManager.getSpawnData("spawn1");
                if (spawnData != null && !this.spawnManager.canPlayerUseSpawn(player, spawnData)) {
                    this.spawnManager.getLangManager().sendMessage(player, "no-permission-spawn");
                    this.spawnManager.getSoundManager().playNoPermission(player);
                    return true;
                }
                this.spawnManager.teleportToSpawn(player, "spawn1");
            }
            return true;
        }
        String spawnName = args[0].toLowerCase();
        if (!this.spawnManager.spawnExists(spawnName)) {
            this.spawnManager.getLangManager().sendMessage(player, "spawn-not-found");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        SpawnData spawnData = this.spawnManager.getSpawnData(spawnName);
        if (spawnData != null && !this.spawnManager.canPlayerUseSpawn(player, spawnData)) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission-spawn");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.spawnManager.teleportToSpawn(player, spawnName);
        return true;
    }

    private boolean handleSetSpawnCommand(Player player, String[] args) {
        String spawnName;
        if (!player.hasPermission("spawn.admin")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        int maxPlayers = -1;
        String permission = null;
        if (args.length == 0) {
            spawnName = "spawn1";
        } else {
            spawnName = args[0].toLowerCase();
            for (int i = 1; i < args.length; ++i) {
                String arg = args[i];
                try {
                    int value = Integer.parseInt(arg);
                    if (value < 1 && value != -1) {
                        this.spawnManager.getLangManager().sendMessage(player, "invalid-max");
                        this.spawnManager.getSoundManager().playNoPermission(player);
                        return true;
                    }
                    maxPlayers = value;
                    continue;
                }
                catch (NumberFormatException e) {
                    permission = permission == null ? arg : arg;
                }
            }
        }
        if (permission != null) {
            this.spawnManager.saveSpawn(spawnName, player.getLocation(), maxPlayers, permission);
        } else {
            this.spawnManager.saveSpawn(spawnName, player.getLocation(), maxPlayers);
        }
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", spawnName);
        placeholders.put("max", maxPlayers > 0 ? String.valueOf(maxPlayers) : "unlimited");
        placeholders.put("permission", permission != null ? permission : "none");
        this.spawnManager.getLangManager().sendMessage(player, "setspawn-success", placeholders);
        this.spawnManager.getSoundManager().playReloadSuccess(player);
        return true;
    }

    private boolean handleDelSpawnCommand(Player player, String[] args) {
        if (!player.hasPermission("spawn.admin")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        if (args.length == 0) {
            this.spawnManager.getLangManager().sendCommandUsage(player, true);
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        String spawnName = args[0].toLowerCase();
        if (!this.spawnManager.spawnExists(spawnName)) {
            this.spawnManager.getLangManager().sendMessage(player, "spawn-not-found");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.spawnManager.removeSpawn(spawnName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", spawnName);
        this.spawnManager.getLangManager().sendMessage(player, "delspawn-success", placeholders);
        this.spawnManager.getSoundManager().playReloadSuccess(player);
        return true;
    }

    private boolean handleSpawnsCommand(Player player) {
        if (!player.hasPermission("spawn.use")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.spawnGUI.openGUI(player);
        this.spawnManager.getSoundManager().playClick(player);
        return true;
    }

    private boolean handleReloadCommand(Player player) {
        if (!player.hasPermission("spawn.admin")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.reloadConfig();
        this.spawnManager.reloadSpawns();
        this.afkManager.loadAFKAreas();
        String BRIGHT_CYAN = "\u001b[96m";
        String BRIGHT_RED = "\u001b[91m";
        String RESET = "\u001b[0m";
        this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded GUIS!\u001b[0m");
        this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
        this.spawnManager.getLangManager().sendMessage(player, "reload-success");
        this.spawnManager.getLangManager().sendActionBar(player, "reload-success");
        this.spawnManager.getSoundManager().playReloadSuccess(player);
        return true;
    }

    private boolean handleAFKCommand(Player player, String[] args) {
        if (args.length == 0) {
            if (this.getConfig().getBoolean("afk-gui", true)) {
                this.afkGUI.openGUI(player);
                this.spawnManager.getSoundManager().playClick(player);
            } else {
                if (!this.afkManager.afkAreaExists("afk1")) {
                    this.spawnManager.getLangManager().sendMessage(player, "no-afk-areas");
                    this.spawnManager.getSoundManager().playNoPermission(player);
                    return true;
                }
                this.afkManager.teleportToAFK(player, "afk1");
            }
            return true;
        }
        String afkName = args[0].toLowerCase();
        if (!this.afkManager.afkAreaExists(afkName)) {
            this.spawnManager.getLangManager().sendMessage(player, "afk-not-found");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.afkManager.teleportToAFK(player, afkName);
        return true;
    }

    private boolean handleSetAFKCommand(Player player, String[] args) {
        String afkName;
        if (!player.hasPermission("afk.admin")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        int maxPlayers = -1;
        if (args.length == 0) {
            afkName = "afk1";
        } else {
            afkName = args[0].toLowerCase();
            if (args.length >= 2) {
                try {
                    maxPlayers = Integer.parseInt(args[1]);
                    if (maxPlayers < 1 && maxPlayers != -1) {
                        this.spawnManager.getLangManager().sendMessage(player, "invalid-max");
                        this.spawnManager.getSoundManager().playNoPermission(player);
                        return true;
                    }
                }
                catch (NumberFormatException e) {
                    this.spawnManager.getLangManager().sendMessage(player, "invalid-number");
                    this.spawnManager.getSoundManager().playNoPermission(player);
                    return true;
                }
            }
        }
        this.afkManager.saveAFKArea(afkName, player.getLocation(), maxPlayers);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", afkName);
        placeholders.put("max", maxPlayers > 0 ? String.valueOf(maxPlayers) : "unlimited");
        this.spawnManager.getLangManager().sendMessage(player, "setafk-success", placeholders);
        this.spawnManager.getSoundManager().playReloadSuccess(player);
        return true;
    }

    private boolean handleDelAFKCommand(Player player, String[] args) {
        if (!player.hasPermission("afk.admin")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        if (args.length == 0) {
            this.spawnManager.getLangManager().sendMessage(player, "afk-usage");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        String afkName = args[0].toLowerCase();
        if (!this.afkManager.afkAreaExists(afkName)) {
            this.spawnManager.getLangManager().sendMessage(player, "afk-not-found");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.afkManager.removeAFKArea(afkName);
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("name", afkName);
        this.spawnManager.getLangManager().sendMessage(player, "delafk-success", placeholders);
        this.spawnManager.getSoundManager().playReloadSuccess(player);
        return true;
    }

    private boolean handleAFKsCommand(Player player) {
        if (!player.hasPermission("afk.use")) {
            this.spawnManager.getLangManager().sendMessage(player, "no-permission");
            this.spawnManager.getSoundManager().playNoPermission(player);
            return true;
        }
        this.afkGUI.openGUI(player);
        this.spawnManager.getSoundManager().playClick(player);
        return true;
    }

    public static Spawn getInstance() {
        return instance;
    }

    public SpawnManager getSpawnManager() {
        return this.spawnManager;
    }

    public SpawnGUI getSpawnGUI() {
        return this.spawnGUI;
    }

    public AFKManager getAfkManager() {
        return this.afkManager;
    }

    public AFKGUI getAfkGUI() {
        return this.afkGUI;
    }
}

