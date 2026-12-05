package exe.gurbaksh.spawners;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.Sched;

import exe.gurbaksh.core.CompactNumber;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.spawners.NaturalSpawnerBridge;
import exe.gurbaksh.spawners.SpawnerCommand;
import exe.gurbaksh.spawners.SpawnerConfigMigration;
import exe.gurbaksh.spawners.SpawnerExplosionListener;
import exe.gurbaksh.spawners.SpawnerGui;
import exe.gurbaksh.spawners.SpawnerGuiListener;
import exe.gurbaksh.spawners.SpawnerListener;
import exe.gurbaksh.spawners.SpawnerManager;
import exe.gurbaksh.spawners.SpawnerVisibility;
import java.io.File;
import java.util.List;
import java.util.Locale;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.scheduler.BukkitTask;

public final class Spawners
extends FeatureModule {
    private SpawnerManager manager;
    private SpawnerGui gui;
    private SpawnerVisibility visibility;
    private Economy economy;
    private Sched.Handle generationTask;
    private Sched.Handle saveTask;

    public SpawnerManager manager() {
        return this.manager;
    }

    public SpawnerGui gui() {
        return this.gui;
    }

    public SpawnerVisibility visibility() {
        return this.visibility;
    }

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents((Listener)new NaturalSpawnerBridge(this), (Plugin)this);
        this.saveDefaultConfig();
        SpawnerConfigMigration.migrate(this);
        this.ensureResources();
        this.manager = new SpawnerManager(this);
        this.manager.reloadTypes();
        this.manager.load();
        this.gui = new SpawnerGui(this);
        this.visibility = new SpawnerVisibility(this);
        RegisteredServiceProvider registeredServiceProvider = this.getServer().getServicesManager().getRegistration(Economy.class);
        this.economy = registeredServiceProvider == null ? null : (Economy)registeredServiceProvider.getProvider();
        SpawnerCommand spawnerCommand = new SpawnerCommand(this);
        PluginCommand pluginCommand = this.getCommand("spawner");
        if (pluginCommand != null) {
            pluginCommand.setExecutor((CommandExecutor)spawnerCommand);
            pluginCommand.setTabCompleter((TabCompleter)spawnerCommand);
        }
        this.getServer().getPluginManager().registerEvents((Listener)new SpawnerListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new SpawnerGuiListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new SpawnerExplosionListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.visibility, (Plugin)this);
        this.generationTask = Sched.globalTimer((Plugin)this, this.manager::generate, 20L, 20L);
        this.saveTask = Sched.globalTimer((Plugin)this, () -> Sched.async((Plugin)this, this.manager::save), 600L, 600L);
    }

    @Override
    public void onDisable() {
        if (this.generationTask != null) {
            this.generationTask.cancel();
        }
        if (this.saveTask != null) {
            this.saveTask.cancel();
        }
        if (this.manager != null) {
            this.manager.save();
        }
    }

    public void reloadFeature() {
        this.reloadConfig();
        this.ensureResources();
        this.manager.reloadTypes();
    }

    public String msg(String string) {
        return ColorUtils.color(this.getConfig().getString(string, ""));
    }

    public void message(Player player, String string) {
        if (string == null || string.isEmpty()) {
            return;
        }
        if (this.getConfig().getBoolean("messages.chat", true)) {
            player.sendMessage(string);
        }
    }

    public boolean deposit(Player player, double d) {
        return this.economy != null && this.economy.depositPlayer((OfflinePlayer)player, d).transactionSuccess();
    }

    public String money(double d) {
        return CompactNumber.format(d);
    }

    public String percent(double d) {
        return String.format(Locale.ROOT, "%.1f", d);
    }

    private void ensureResources() {
        for (String string : List.of("Skeleton.yml", "Zombie.yml", "Creeper.yml", "Blaze.yml", "Zombified_piglin.yml", "Spider.yml", "Iron_golem.yml", "Cow.yml", "Pig.yml")) {
            File file = new File(this.getDataFolder(), "SpawnerTypes/" + string);
            if (file.exists()) continue;
            this.saveResource("SpawnerTypes/" + string, false);
        }
    }
}

