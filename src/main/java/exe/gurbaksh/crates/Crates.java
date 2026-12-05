package exe.gurbaksh.crates;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.crates.commands.MainCommand;
import exe.gurbaksh.crates.listeners.CrateListener;
import exe.gurbaksh.crates.manager.CrateManager;
import exe.gurbaksh.crates.manager.DataManager;
import exe.gurbaksh.crates.manager.EffectManager;
import exe.gurbaksh.crates.manager.HologramManager;
import exe.gurbaksh.crates.manager.KeyManager;
import exe.gurbaksh.crates.manager.LangManager;
import exe.gurbaksh.crates.manager.PlaceholderManager;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public class Crates
extends FeatureModule {
    private static Crates instance;
    private CrateManager crateManager;
    private KeyManager keyManager;
    private DataManager dataManager;
    private LangManager langManager;
    private PlaceholderManager placeholderManager;
    private EffectManager effectManager;
    private HologramManager hologramManager;
    private MainCommand mainCommand;
    private int keyCooldown;
    private String clickSound;
    private String confirmSound;
    private String deniedSound;

    @Override
    public void onEnable() {
        instance = this;
        this.saveDefaultConfig();
        this.reloadConfig();
        this.loadConfigValues();
        this.saveDefaultCrates();
        this.saveDefaultKeys();
        this.saveDefaultEffects();
        this.saveDefaultGui();
        this.saveDefaultLang();
        this.dataManager = new DataManager(this);
        this.langManager = new LangManager(this);
        this.crateManager = new CrateManager(this);
        this.keyManager = new KeyManager(this);
        this.effectManager = new EffectManager(this);
        this.crateManager.loadAllCrates();
        this.keyManager.loadAllKeys();
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            this.placeholderManager = new PlaceholderManager(this);
            this.placeholderManager.registerExpansion();
        }
        this.hologramManager = new HologramManager(this);
        if (this.getCommand("crate") != null) {
            this.mainCommand = new MainCommand(this);
            this.getCommand("crate").setExecutor((CommandExecutor)this.mainCommand);
            this.getCommand("crate").setTabCompleter((TabCompleter)this.mainCommand);
        }
        this.getServer().getPluginManager().registerEvents((Listener)new CrateListener(this), (Plugin)this);
    }

    @Override
    public void onDisable() {
        if (this.placeholderManager != null) {
            this.placeholderManager.unregisterExpansion();
        }
        if (this.hologramManager != null) {
            this.hologramManager.removeAllHologramEntities();
        }
        if (this.dataManager != null) {
            this.dataManager.closeConnection();
        }
    }

    private void loadConfigValues() {
        this.keyCooldown = this.getConfig().getInt("key-cooldown", 1);
        this.clickSound = this.getConfig().getString("sounds.click-sound", "UI_BUTTON_CLICK");
        this.confirmSound = this.getConfig().getString("sounds.confirm-sound", "BLOCK_NOTE_BLOCK_PLING");
        this.deniedSound = this.getConfig().getString("sounds.denied-sound", "BLOCK_NOTE_BLOCK_BASS");
    }

    private void saveDefaultCrates() {
        String[] crateFiles;
        File cratesDir = new File(this.getDataFolder(), "crates");
        if (!cratesDir.exists()) {
            cratesDir.mkdirs();
        }
        for (String fileName : crateFiles = new String[]{"amethyst.yml", "common.yml", "crimson.yml", "gold.yml", "prime.yml"}) {
            File targetFile = new File(cratesDir, fileName);
            if (targetFile.exists()) continue;
            this.copyResource("crates/" + fileName, targetFile);
        }
    }

    private void saveDefaultKeys() {
        String[] keyFiles;
        File keysDir = new File(this.getDataFolder(), "keys");
        if (!keysDir.exists()) {
            keysDir.mkdirs();
        }
        for (String fileName : keyFiles = new String[]{"amethyst-key.yml", "common-key.yml", "crimson-key.yml", "gold-key.yml", "prime-key.yml"}) {
            File targetFile = new File(keysDir, fileName);
            if (targetFile.exists()) continue;
            this.copyResource("keys/" + fileName, targetFile);
        }
    }

    private void saveDefaultEffects() {
        String[] effectFiles;
        File effectsDir = new File(this.getDataFolder(), "effects");
        if (!effectsDir.exists()) {
            effectsDir.mkdirs();
        }
        for (String fileName : effectFiles = new String[]{"nowait.yml", "choose.yml", "rolling.yml"}) {
            File targetFile = new File(effectsDir, fileName);
            if (targetFile.exists()) continue;
            this.copyResource("effects/" + fileName, targetFile);
        }
    }

    private void saveDefaultGui() {
        String[] guiFiles;
        File guiDir = new File(this.getDataFolder(), "gui");
        if (!guiDir.exists()) {
            guiDir.mkdirs();
        }
        for (String fileName : guiFiles = new String[]{"confirm-gui.yml", "itemeditor-gui.yml"}) {
            File targetFile = new File(guiDir, fileName);
            if (targetFile.exists()) continue;
            this.copyResource("gui/" + fileName, targetFile);
        }
    }

    private void saveDefaultLang() {
        File langFile;
        File langDir = new File(this.getDataFolder(), "lang");
        if (!langDir.exists()) {
            langDir.mkdirs();
        }
        if (!(langFile = new File(langDir, "lang.yml")).exists()) {
            this.copyResource("lang.yml", langFile);
        }
    }

    private void copyResource(String resourcePath, File destination) {
        if (destination.exists()) {
            return;
        }
        try (InputStream in = this.getResource(resourcePath);){
            if (in == null) {
                return;
            }
            destination.getParentFile().mkdirs();
            Files.copy(in, destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException iOException) { CoreLog.warn("Crates", iOException); }
    }

    public void reload() {
        this.reloadConfig();
        this.loadConfigValues();
        this.langManager.loadLanguage();
        this.effectManager.loadEffects();
        this.crateManager.loadAllCrates();
        this.keyManager.loadAllKeys();
        this.dataManager.loadBoundCrates();
        if (this.hologramManager != null) {
            this.hologramManager.reloadHolograms();
        }
    }

    public static Crates getInstance() {
        return instance;
    }

    public CrateManager getCrateManager() {
        return this.crateManager;
    }

    public KeyManager getKeyManager() {
        return this.keyManager;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public PlaceholderManager getPlaceholderManager() {
        return this.placeholderManager;
    }

    public EffectManager getEffectManager() {
        return this.effectManager;
    }

    public HologramManager getHologramManager() {
        return this.hologramManager;
    }

    public MainCommand getMainCommand() {
        return this.mainCommand;
    }

    public int getKeyCooldown() {
        return this.keyCooldown;
    }

    public String getClickSound() {
        return this.clickSound;
    }

    public String getConfirmSound() {
        return this.confirmSound;
    }

    public String getDeniedSound() {
        return this.deniedSound;
    }
}

