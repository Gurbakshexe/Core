package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.tools.Drill;
import exe.gurbaksh.tools.DrillListener;
import exe.gurbaksh.tools.EnderPearl;
import exe.gurbaksh.tools.EnderPearlListener;
import exe.gurbaksh.tools.Hoe;
import exe.gurbaksh.tools.HoeListener;
import exe.gurbaksh.tools.Jump;
import exe.gurbaksh.tools.JumpListener;
import exe.gurbaksh.tools.LavaBucket;
import exe.gurbaksh.tools.LavaBucketListener;
import exe.gurbaksh.tools.PlotService;
import exe.gurbaksh.tools.Rocket;
import exe.gurbaksh.tools.RocketListener;
import exe.gurbaksh.tools.Shovel;
import exe.gurbaksh.tools.ShovelListener;
import exe.gurbaksh.tools.ToolExpiryChecker;
import exe.gurbaksh.tools.ToolsGUI;
import exe.gurbaksh.tools.TreeChopper;
import exe.gurbaksh.tools.TreeChopperListener;
import exe.gurbaksh.tools.WaterBucket;
import exe.gurbaksh.tools.WaterBucketListener;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class Tools
extends FeatureModule
implements TabCompleter {
    private File toolsFolder;
    private EnderPearl enderPearl;
    private Jump jump;
    private File langFile;
    private FileConfiguration langConfig;
    private File guiFile;
    private FileConfiguration guiConfig;
    private Drill drill;
    private TreeChopper treeChopper;
    private Shovel shovel;
    private Hoe hoe;
    private Rocket rocket;
    private WaterBucket waterBucket;
    private LavaBucket lavaBucket;
    private ToolsGUI toolsGUI;
    private ToolExpiryChecker expiryChecker;
    private PlotService plotService;
    private boolean isFolia = false;
    private static final String PERMISSION_ADMIN = "tools.admin";

    @Override
    public void onEnable() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
        this.plotService = new PlotService(this);
        this.toolsFolder = new File(this.getDataFolder(), "Tools");
        if (!this.toolsFolder.exists()) {
            this.toolsFolder.mkdirs();
        }
        this.loadLangFile();
        this.loadGUIConfig();
        this.createDefaultToolIfNotExists("drill");
        this.createDefaultToolIfNotExists("treechopper");
        this.createDefaultToolIfNotExists("shovel");
        this.createDefaultToolIfNotExists("hoe");
        this.createDefaultToolIfNotExists("enderpearl");
        this.createDefaultToolIfNotExists("rocket");
        this.createDefaultToolIfNotExists("waterbucket");
        this.createDefaultToolIfNotExists("lavabucket");
        this.createDefaultToolIfNotExists("jump");
        this.reloadToolInstances();
        this.toolsGUI = new ToolsGUI(this);
        this.expiryChecker = new ToolExpiryChecker(this);
        this.expiryChecker.start();
        this.getServer().getPluginManager().registerEvents((Listener)new DrillListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new TreeChopperListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new ShovelListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new HoeListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new EnderPearlListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new RocketListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new WaterBucketListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new LavaBucketListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new JumpListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.toolsGUI, (Plugin)this);
        if (this.getCommand("tool") != null) {
            this.getCommand("tool").setTabCompleter((TabCompleter)this);
        } else {
            this.getLogger().warning(this.getLang("error-command-not-found"));
        }
    }

    @Override
    public void onDisable() {
        if (this.expiryChecker != null) {
            this.expiryChecker.stop();
        }
    }

    public PlotService getPlotService() {
        if (this.plotService == null) {
            this.plotService = new PlotService(this);
        }
        return this.plotService;
    }

    public void runGlobal(Runnable task) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runGlobalLater(Runnable task, long delayTicks) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), delayTicks);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runGlobalTimer(Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), delayTicks, periodTicks);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void runAsync(Runnable task) {
        if (this.isFolia) {
            this.getServer().getGlobalRegionScheduler().run((Plugin)this, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTaskAsynchronously((Plugin)this, task);
        }
    }

    public void runEntity(Entity entity, Runnable task) {
        if (this.isFolia) {
            entity.getScheduler().run((Plugin)this, scheduledTask -> task.run(), null);
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runEntityLater(Entity entity, Runnable task, long delayTicks) {
        if (this.isFolia) {
            entity.getScheduler().runDelayed((Plugin)this, scheduledTask -> task.run(), null, delayTicks);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runEntityTimer(Entity entity, Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            entity.getScheduler().runAtFixedRate((Plugin)this, scheduledTask -> task.run(), null, delayTicks, periodTicks);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void runAtLocation(Location location, Runnable task) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().run((Plugin)this, location, scheduledTask -> task.run());
        } else {
            this.getServer().getScheduler().runTask((Plugin)this, task);
        }
    }

    public void runAtLocationLater(Location location, Runnable task, long delayTicks) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().runDelayed((Plugin)this, location, scheduledTask -> task.run(), delayTicks);
        } else {
            this.getServer().getScheduler().runTaskLater((Plugin)this, task, delayTicks);
        }
    }

    public void runAtLocationTimer(Location location, Runnable task, long delayTicks, long periodTicks) {
        if (this.isFolia) {
            this.getServer().getRegionScheduler().runAtFixedRate((Plugin)this, location, scheduledTask -> task.run(), delayTicks, periodTicks);
        } else {
            this.getServer().getScheduler().runTaskTimer((Plugin)this, task, delayTicks, periodTicks);
        }
    }

    public void cancelTask(Object taskId) {
        if (!this.isFolia && taskId instanceof Integer) {
            this.getServer().getScheduler().cancelTask(((Integer)taskId).intValue());
        }
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    private void loadLangFile() {
        this.langFile = new File(this.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
    }

    private void loadGUIConfig() {
        this.guiFile = new File(this.getDataFolder(), "gui.yml");
        if (!this.guiFile.exists()) {
            this.saveResource("gui.yml", false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration((File)this.guiFile);
    }

    public void saveGUIConfig() {
        try {
            this.guiConfig.save(this.guiFile);
        }
        catch (IOException iOException) { CoreLog.warn("Tools", iOException); }
    }

    public String getLang(String key) {
        String message = this.langConfig.getString(key, "Message not found: " + key);
        if (message.startsWith("@")) {
            String referenceKey = message.substring(1);
            message = this.langConfig.getString(referenceKey, message);
        }
        return ColorUtils.color(message);
    }

    public String getLang(String key, String ... replacements) {
        String message = this.getLang(key);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 >= replacements.length) continue;
            message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }
        return message;
    }

    private void createDefaultToolIfNotExists(String toolName) {
        File file = new File(this.toolsFolder, toolName + ".yml");
        if (!file.exists()) {
            this.saveDefaultTool(toolName);
        }
    }

    private void saveDefaultTool(String toolName) {
        File file = new File(this.toolsFolder, toolName + ".yml");
        try {
            YamlConfiguration config = new YamlConfiguration();
            if (toolName.equals("drill")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07");
                ArrayList<String> drillLore = new ArrayList<String>();
                drillLore.add("&7Breaks 9 Blocks at Once");
                drillLore.add("&8Self Destruct:");
                drillLore.add("&8%durability%");
                config.set("lore", drillLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"NETHERITE_PICKAXE");
                config.set("durability.mode", (Object)"time");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> drillEnchants = new ArrayList<String>();
                drillEnchants.add("EFFICIENCY:5");
                drillEnchants.add("UNBREAKING:3");
                drillEnchants.add("FORTUNE:3");
                drillEnchants.add("MENDING:1");
                config.set("enchantments.list", drillEnchants);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"BLOCK_AMETHYST_BLOCK_STEP");
                config.set("sound.volume", (Object)0.1);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"PORTAL");
                config.set("particle.count", (Object)20);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"DRAGON_BREATH");
                config.set("particle.additional-particle.count", (Object)15);
            } else if (toolName.equals("treechopper")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d00x\u1d07");
                ArrayList<String> treeLore = new ArrayList<String>();
                treeLore.add("&7Breaks Trees instantly");
                treeLore.add("&8Self Destruct:");
                treeLore.add("&8%durability%");
                config.set("lore", treeLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"NETHERITE_AXE");
                config.set("durability.mode", (Object)"time");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> axeEnchants = new ArrayList<String>();
                axeEnchants.add("EFFICIENCY:5");
                axeEnchants.add("UNBREAKING:3");
                axeEnchants.add("SHARPNESS:3");
                axeEnchants.add("MENDING:1");
                axeEnchants.add("SWEEPING_EDGE:3");
                config.set("enchantments.list", axeEnchants);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"ITEM_AXE_STRIP");
                config.set("sound.volume", (Object)0.5);
                config.set("sound.pitch", (Object)1.2);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"CRIT");
                config.set("particle.count", (Object)15);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"CLOUD");
                config.set("particle.additional-particle.count", (Object)10);
            } else if (toolName.equals("shovel")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \ua731\u029c\u1d0f\u1d20\u1d07\u029f");
                ArrayList<String> shovelLore = new ArrayList<String>();
                shovelLore.add("&7Breaks 9 Blocks at Once");
                shovelLore.add("&8Self Destruct:");
                shovelLore.add("&8%durability%");
                config.set("lore", shovelLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"NETHERITE_SHOVEL");
                config.set("durability.mode", (Object)"time");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> shovelEnchants = new ArrayList<String>();
                shovelEnchants.add("EFFICIENCY:5");
                shovelEnchants.add("UNBREAKING:3");
                shovelEnchants.add("FORTUNE:3");
                shovelEnchants.add("MENDING:1");
                config.set("enchantments.list", shovelEnchants);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"BLOCK_GRASS_BREAK");
                config.set("sound.volume", (Object)0.3);
                config.set("sound.pitch", (Object)1.1);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"CLOUD");
                config.set("particle.count", (Object)25);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"CRIT");
                config.set("particle.additional-particle.count", (Object)15);
            } else if (toolName.equals("hoe")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u029c\u1d0f\u1d07");
                ArrayList<String> hoeLore = new ArrayList<String>();
                hoeLore.add("&7Plant 9 Blocks at once");
                hoeLore.add("&8Self Destruct:");
                hoeLore.add("&8%durability%");
                config.set("lore", hoeLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"NETHERITE_HOE");
                config.set("durability.mode", (Object)"time");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> hoeEnchants = new ArrayList<String>();
                hoeEnchants.add("EFFICIENCY:5");
                hoeEnchants.add("UNBREAKING:3");
                hoeEnchants.add("FORTUNE:3");
                hoeEnchants.add("MENDING:1");
                config.set("enchantments.list", hoeEnchants);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"BLOCK_CROP_BREAK");
                config.set("sound.volume", (Object)0.4);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"VILLAGER_HAPPY");
                config.set("particle.count", (Object)15);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"CLOUD");
                config.set("particle.additional-particle.count", (Object)10);
            } else if (toolName.equals("enderpearl")) {
                config.set("name", (Object)"&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f");
                ArrayList<String> pearlLore = new ArrayList<String>();
                pearlLore.add("&7Ender Pearl that never breaks");
                pearlLore.add("&8Self Destruct:");
                pearlLore.add("&8%durability%");
                config.set("lore", pearlLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"ENDER_PEARL");
                config.set("durability.mode", (Object)"infinite");
                config.set("enchantments.enabled", (Object)false);
                config.set("enchantments.list", new ArrayList());
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"ENTITY_ENDERMAN_TELEPORT");
                config.set("sound.volume", (Object)1.0);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"PORTAL");
                config.set("particle.count", (Object)50);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"DRAGON_BREATH");
                config.set("particle.additional-particle.count", (Object)30);
            } else if (toolName.equals("rocket")) {
                config.set("name", (Object)"&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u028f \u0280\u1d0f\u1d04\u1d0b\u1d07\u1d1b");
                ArrayList<String> rocketLore = new ArrayList<String>();
                rocketLore.add("&7Boosts your Elytra flight!");
                rocketLore.add("&8Durability: &f%durability%");
                config.set("lore", rocketLore);
                config.set("custom-model-data", (Object)1001);
                config.set("material", (Object)"FIREWORK_ROCKET");
                config.set("durability.mode", (Object)"infinite");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> rocketEnchants = new ArrayList<String>();
                rocketEnchants.add("UNBREAKING:3");
                rocketEnchants.add("MENDING:1");
                config.set("enchantments.list", rocketEnchants);
                config.set("rocket.flight-duration", (Object)1);
                config.set("rocket.boost-power", (Object)1.5);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"ENTITY_FIREWORK_ROCKET_LAUNCH");
                config.set("sound.volume", (Object)1.0);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"FIREWORK");
                config.set("particle.count", (Object)30);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"FLAME");
                config.set("particle.additional-particle.count", (Object)20);
            } else if (toolName.equals("waterbucket")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d21\u1d00\u1d1b\u1d07\u0280 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                ArrayList<String> waterLore = new ArrayList<String>();
                waterLore.add("&7Infinite Water Bucket");
                waterLore.add("&8Durability: &f%durability%");
                config.set("lore", waterLore);
                config.set("custom-model-data", (Object)1002);
                config.set("material", (Object)"WATER_BUCKET");
                config.set("durability.mode", (Object)"infinite");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)false);
                ArrayList<String> waterEnchants = new ArrayList<String>();
                waterEnchants.add("UNBREAKING:3");
                waterEnchants.add("MENDING:1");
                config.set("enchantments.list", waterEnchants);
                config.set("sound.enabled", (Object)false);
                config.set("sound.type", (Object)"ENTITY_GENERIC_SPLASH");
                config.set("sound.volume", (Object)1.0);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)false);
                config.set("particle.type", (Object)"SPLASH");
                config.set("particle.count", (Object)10);
                config.set("particle.additional-particle.enabled", (Object)false);
                config.set("particle.additional-particle.type", (Object)"CLOUD");
                config.set("particle.additional-particle.count", (Object)5);
            } else if (toolName.equals("lavabucket")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u029f\u1d00\u1d20\u1d00 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                ArrayList<String> lavaLore = new ArrayList<String>();
                lavaLore.add("&7Infinite Lava Bucket");
                lavaLore.add("&8Durability: &f%durability%");
                config.set("lore", lavaLore);
                config.set("custom-model-data", (Object)1003);
                config.set("material", (Object)"LAVA_BUCKET");
                config.set("durability.mode", (Object)"infinite");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"3d");
                config.set("enchantments.enabled", (Object)false);
                ArrayList<String> lavaEnchants = new ArrayList<String>();
                lavaEnchants.add("UNBREAKING:3");
                lavaEnchants.add("MENDING:1");
                config.set("enchantments.list", lavaEnchants);
                config.set("sound.enabled", (Object)false);
                config.set("sound.type", (Object)"ENTITY_GENERIC_EXTINGUISH_FIRE");
                config.set("sound.volume", (Object)1.0);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)false);
                config.set("particle.type", (Object)"FLAME");
                config.set("particle.count", (Object)10);
                config.set("particle.additional-particle.enabled", (Object)false);
                config.set("particle.additional-particle.type", (Object)"LAVA");
                config.set("particle.additional-particle.count", (Object)5);
            } else if (toolName.equals("jump")) {
                config.set("name", (Object)"&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18");
                ArrayList<String> jumpLore = new ArrayList<String>();
                jumpLore.add("&7Boost you in the destination");
                jumpLore.add("&7that you look &#A20AD6%distance% &7blocks");
                jumpLore.add("&8Cooldown: &f%cooldown%s");
                jumpLore.add("&8Durability: &f%durability%");
                config.set("lore", jumpLore);
                config.set("custom-model-data", (Object)1000);
                config.set("material", (Object)"WIND_CHARGE");
                config.set("durability.mode", (Object)"time");
                config.set("durability.uses", (Object)100);
                config.set("durability.time", (Object)"1d");
                config.set("enchantments.enabled", (Object)true);
                ArrayList<String> jumpEnchants = new ArrayList<String>();
                jumpEnchants.add("UNBREAKING:3");
                jumpEnchants.add("MENDING:1");
                config.set("enchantments.list", jumpEnchants);
                config.set("jump.distance", (Object)4);
                config.set("jump.cooldown", (Object)15);
                config.set("sound.enabled", (Object)true);
                config.set("sound.type", (Object)"ENTITY_WIND_CHARGE_WIND_BURST");
                config.set("sound.volume", (Object)1.0);
                config.set("sound.pitch", (Object)1.0);
                config.set("particle.enabled", (Object)true);
                config.set("particle.type", (Object)"CLOUD");
                config.set("particle.count", (Object)30);
                config.set("particle.additional-particle.enabled", (Object)true);
                config.set("particle.additional-particle.type", (Object)"CRIT");
                config.set("particle.additional-particle.count", (Object)15);
            }
            config.save(file);
            this.getLogger().info(this.getLang("config-created", "tool", toolName));
        }
        catch (IOException e) {
            this.getLogger().warning(this.getLang("error-config-save", "error", e.getMessage()));
        }
    }

    private void reloadToolInstances() {
        this.drill = new Drill(this);
        this.treeChopper = new TreeChopper(this);
        this.shovel = new Shovel(this);
        this.hoe = new Hoe(this);
        this.enderPearl = new EnderPearl(this);
        this.rocket = new Rocket(this);
        this.waterBucket = new WaterBucket(this);
        this.lavaBucket = new LavaBucket(this);
        this.jump = new Jump(this);
    }

    private long parseDuration(String duration) {
        if (duration == null || duration.isEmpty()) {
            return 259200000L;
        }
        duration = duration.toLowerCase().trim();
        try {
            if (duration.endsWith("d")) {
                long days = Long.parseLong(duration.substring(0, duration.length() - 1));
                return days * 24L * 60L * 60L * 1000L;
            }
            if (duration.endsWith("h")) {
                long hours = Long.parseLong(duration.substring(0, duration.length() - 1));
                return hours * 60L * 60L * 1000L;
            }
            if (duration.endsWith("m")) {
                long minutes = Long.parseLong(duration.substring(0, duration.length() - 1));
                return minutes * 60L * 1000L;
            }
            if (duration.endsWith("w")) {
                long weeks = Long.parseLong(duration.substring(0, duration.length() - 1));
                return weeks * 7L * 24L * 60L * 60L * 1000L;
            }
            return Long.parseLong(duration) * 60L * 1000L;
        }
        catch (NumberFormatException e) {
            return 259200000L;
        }
    }

    private String formatTime(long millis) {
        if (millis <= 0L) {
            return "0m";
        }
        long days = millis / 86400000L;
        long hours = millis % 86400000L / 3600000L;
        long minutes = millis % 3600000L / 60000L;
        if (days > 0L) {
            return days + "d " + hours + "h " + minutes + "m";
        }
        return hours + "h " + minutes + "m";
    }

    public boolean reduceUses(Player player, ItemStack item, String toolType) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        NamespacedKey usesKey = this.getUsesKeyForTool(toolType);
        if (usesKey == null) {
            return false;
        }
        Integer currentUses = (Integer)container.getOrDefault(usesKey, PersistentDataType.INTEGER, (Object)this.getMaxUsesForTool(toolType));
        if (currentUses == -1) {
            return true;
        }
        if (currentUses <= 0) {
            return false;
        }
        int newUses = currentUses - 1;
        container.set(usesKey, PersistentDataType.INTEGER, (Object)newUses);
        this.updateItemLore(meta, toolType, newUses);
        item.setItemMeta(meta);
        return true;
    }

    public int getUses(ItemStack item, String toolType) {
        if (item == null || !item.hasItemMeta()) {
            return this.getMaxUsesForTool(toolType);
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        NamespacedKey usesKey = this.getUsesKeyForTool(toolType);
        if (usesKey == null) {
            return this.getMaxUsesForTool(toolType);
        }
        return (Integer)container.getOrDefault(usesKey, PersistentDataType.INTEGER, (Object)this.getMaxUsesForTool(toolType));
    }

    public int getMaxUsesForTool(String toolType) {
        File toolFile = new File(this.toolsFolder, toolType.toLowerCase() + ".yml");
        if (!toolFile.exists()) {
            return 100;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)toolFile);
        if (config.contains("durability.uses")) {
            return config.getInt("durability.uses", 100);
        }
        return config.getInt("uses", 100);
    }

    private NamespacedKey getUsesKeyForTool(String toolType) {
        switch (toolType.toLowerCase()) {
            case "drill": {
                return this.drill.getUsesKey();
            }
            case "treechopper": {
                return this.treeChopper.getUsesKey();
            }
            case "shovel": {
                return this.shovel.getUsesKey();
            }
            case "hoe": {
                return this.hoe.getUsesKey();
            }
            case "enderpearl": {
                return this.enderPearl.getUsesKey();
            }
            case "rocket": {
                return this.rocket.getUsesKey();
            }
            case "waterbucket": {
                return this.waterBucket.getUsesKey();
            }
            case "lavabucket": {
                return this.lavaBucket.getUsesKey();
            }
            case "jump": {
                return this.jump.getUsesKey();
            }
        }
        return null;
    }

    private void updateItemLore(ItemMeta meta, String toolType, int currentUses) {
        File toolFile = new File(this.toolsFolder, toolType.toLowerCase() + ".yml");
        if (!toolFile.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)toolFile);
        ArrayList<String> loreList = config.getStringList("lore");
        int maxUses = 100;
        maxUses = config.contains("durability.uses") ? config.getInt("durability.uses", 100) : config.getInt("uses", 100);
        if (loreList.isEmpty()) {
            loreList = new ArrayList<String>();
            loreList.add("");
            loreList.add("&#A20AD6\u23fa &fFrom the &#A20AD6Epic Crate");
            loreList.add("&#A20AD6\u23fa &f%uses%");
            loreList.add("");
            loreList.add("&#A20AD6&l\u279f &#A20AD6/\ua731\u029c\u1d0f\u1d18");
        }
        ArrayList<String> translatedLore = new ArrayList<String>();
        for (String line : loreList) {
            String usesText = currentUses == -1 ? "&fuses: \u221e" : "&fuses: " + currentUses + "/" + maxUses;
            String translatedLine = ColorUtils.color(line.replace("%uses%", usesText));
            translatedLore.add(translatedLine);
        }
        meta.setLore(translatedLore);
    }

    public boolean isTool(ItemStack item, String toolType) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        NamespacedKey usesKey = this.getUsesKeyForTool(toolType);
        if (usesKey == null) {
            return false;
        }
        return container.has(usesKey, PersistentDataType.INTEGER);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("tool")) {
            return this.handleToolCommand(sender, args);
        }
        return false;
    }

    private boolean handleToolCommand(CommandSender sender, String[] args) {
        String subCommand;
        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            sender.sendMessage(this.getLang("no-permission"));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(this.getLang("command-usage"));
            return true;
        }
        switch (subCommand = args[0].toLowerCase()) {
            case "give": {
                if (args.length >= 2) {
                    this.handleGiveCommand(sender, args);
                } else {
                    sender.sendMessage(this.getLang("command-usage"));
                }
                return true;
            }
            case "reload": {
                this.reloadTools(sender);
                return true;
            }
            case "items": {
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    this.toolsGUI.openGUI(player);
                } else {
                    sender.sendMessage(this.getLang("player-only"));
                }
                return true;
            }
            case "help": {
                sender.sendMessage(this.getLang("command-usage"));
                return true;
            }
        }
        sender.sendMessage(this.getLang("command-usage"));
        return true;
    }

    private void handleGiveCommand(CommandSender sender, String[] args) {
        if (args.length == 2) {
            if (sender instanceof Player) {
                Player player = (Player)sender;
                this.giveTool(player, args[1], 1);
            } else {
                sender.sendMessage(this.getLang("player-only"));
            }
        } else {
            if (args.length >= 3) {
                String targetName = args[1];
                String toolName = args[2];
                int amount = 1;
                if (args.length >= 4 && (args[3].equalsIgnoreCase("uses") || args[3].equalsIgnoreCase("time") || args[3].equalsIgnoreCase("infinite"))) {
                    Player target;
                    String value;
                    String mode = args[3].toLowerCase();
                    String string = value = args.length >= 5 ? args[4] : null;
                    if (args.length >= 6) {
                        try {
                            amount = Integer.parseInt(args[5]);
                            if (amount < 1) {
                                amount = 1;
                            }
                            if (amount > 64) {
                                amount = 64;
                            }
                        }
                        catch (NumberFormatException e) {
                            sender.sendMessage(this.getLang("invalid-amount"));
                            return;
                        }
                    }
                    if ((target = Bukkit.getPlayer((String)targetName)) == null) {
                        sender.sendMessage(this.getLang("player-not-found", "player", targetName));
                        return;
                    }
                    this.giveToolWithCustomDurability(sender, target, toolName, mode, value, amount);
                    return;
                }
                if (args.length >= 4) {
                    try {
                        amount = Integer.parseInt(args[3]);
                        if (amount < 1) {
                            amount = 1;
                        }
                        if (amount > 64) {
                            amount = 64;
                        }
                    }
                    catch (NumberFormatException e) {
                        sender.sendMessage(this.getLang("invalid-amount"));
                        return;
                    }
                    Player target = Bukkit.getPlayer((String)targetName);
                    if (target == null) {
                        sender.sendMessage(this.getLang("player-not-found", "player", targetName));
                        return;
                    }
                    this.giveToolToPlayer(sender, target, toolName, amount);
                    return;
                }
                Player target = Bukkit.getPlayer((String)targetName);
                if (target == null) {
                    sender.sendMessage(this.getLang("player-not-found", "player", targetName));
                    return;
                }
                this.giveToolToPlayer(sender, target, toolName, 1);
                return;
            }
            sender.sendMessage(this.getLang("command-usage"));
        }
    }

    private void giveToolWithCustomDurability(CommandSender sender, Player target, String toolName, String mode, String value, int amount) {
        File toolFile = new File(this.toolsFolder, toolName + ".yml");
        if (!toolFile.exists()) {
            sender.sendMessage(this.getLang("tool-not-found"));
            return;
        }
        YamlConfiguration toolConfig = YamlConfiguration.loadConfiguration((File)toolFile);
        int defaultMaxUses = toolConfig.getInt("durability.uses", 100);
        String defaultTime = toolConfig.getString("durability.time", "3d");
        int customUses = defaultMaxUses;
        long customTime = this.parseDuration(defaultTime);
        String modeDisplay = "";
        String valueText = "";
        switch (mode.toLowerCase()) {
            case "uses": {
                modeDisplay = this.getLang("mode-uses");
                if (value != null && !value.isEmpty()) {
                    try {
                        customUses = Integer.parseInt(value);
                        if (customUses < 1) {
                            customUses = 1;
                        }
                        if (customUses > 10000) {
                            customUses = 10000;
                        }
                    }
                    catch (NumberFormatException e) {
                        sender.sendMessage(this.getLang("invalid-amount"));
                        return;
                    }
                }
                valueText = String.valueOf(customUses);
                break;
            }
            case "time": {
                modeDisplay = this.getLang("mode-time");
                if (value != null && !value.isEmpty() && (customTime = this.parseDuration(value)) <= 0L) {
                    customTime = this.parseDuration(defaultTime);
                }
                valueText = this.formatTime(customTime);
                break;
            }
            case "infinite": {
                modeDisplay = this.getLang("mode-infinite");
                valueText = "\u221e";
                break;
            }
            default: {
                sender.sendMessage(this.getLang("invalid-mode", "mode", mode));
                return;
            }
        }
        ItemStack toolItem = null;
        String displayName = "";
        switch (toolName.toLowerCase()) {
            case "drill": {
                toolItem = this.drill.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.drill.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07");
                break;
            }
            case "treechopper": {
                toolItem = this.treeChopper.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.treeChopper.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d00x\u1d07");
                break;
            }
            case "shovel": {
                toolItem = this.shovel.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.shovel.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \ua731\u029c\u1d0f\u1d20\u1d07\u029f");
                break;
            }
            case "hoe": {
                toolItem = this.hoe.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.hoe.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u029c\u1d0f\u1d07");
                break;
            }
            case "enderpearl": {
                toolItem = this.enderPearl.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.enderPearl.getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f");
                break;
            }
            case "rocket": {
                toolItem = this.rocket.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.rocket.getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u028f \u0280\u1d0f\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "waterbucket": {
                toolItem = this.waterBucket.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.waterBucket.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d21\u1d00\u1d1b\u1d07\u0280 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "lavabucket": {
                toolItem = this.lavaBucket.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.lavaBucket.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u029f\u1d00\u1d20\u1d00 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "jump": {
                toolItem = this.jump.getItemWithCustomDurability(target, mode.toLowerCase(), customUses, customTime);
                displayName = this.jump.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18");
                break;
            }
            default: {
                sender.sendMessage(this.getLang("tool-not-found"));
                return;
            }
        }
        if (toolItem != null) {
            toolItem.setAmount(amount);
            target.getInventory().addItem(new ItemStack[]{toolItem});
            String translatedName = ColorUtils.color(displayName);
            String senderMessage = this.getLang("tool-given-custom", "tool_name", translatedName, "mode", modeDisplay, "value", valueText, "player", target.getName());
            String targetMessage = this.getLang("tool-received-custom", "tool_name", translatedName, "mode", modeDisplay, "value", valueText);
            sender.sendMessage(senderMessage);
            target.sendMessage(targetMessage);
        }
    }

    private void giveTool(Player player, String toolName, int amount) {
        this.giveToolToPlayer((CommandSender)player, player, toolName, amount);
    }

    private void giveToolToPlayer(CommandSender sender, Player target, String toolName, int amount) {
        File toolFile = new File(this.toolsFolder, toolName + ".yml");
        if (!toolFile.exists()) {
            sender.sendMessage(this.getLang("tool-not-found"));
            return;
        }
        ItemStack toolItem = null;
        String displayName = "";
        switch (toolName.toLowerCase()) {
            case "drill": {
                toolItem = this.drill.getItemForPlayer(target);
                displayName = this.drill.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d18\u026a\u1d04\u1d0b\u1d00x\u1d07");
                break;
            }
            case "treechopper": {
                toolItem = this.treeChopper.getItemForPlayer(target);
                displayName = this.treeChopper.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u1d00x\u1d07");
                break;
            }
            case "shovel": {
                toolItem = this.shovel.getItemForPlayer(target);
                displayName = this.shovel.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \ua731\u029c\u1d0f\u1d20\u1d07\u029f");
                break;
            }
            case "hoe": {
                toolItem = this.hoe.getItemForPlayer(target);
                displayName = this.hoe.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u028f\ua731\u1d1b \u029c\u1d0f\u1d07");
                break;
            }
            case "enderpearl": {
                toolItem = this.enderPearl.getItemForPlayer(target);
                displayName = this.enderPearl.getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u1d07 \u1d07\u0274\u1d05\u1d07\u0280 \u1d18\u1d07\u1d00\u0280\u029f");
                break;
            }
            case "rocket": {
                toolItem = this.rocket.getItemForPlayer(target);
                displayName = this.rocket.getConfig().getString("name", "&#A20AD6\u026a\u0274\ua730\u026a\u0274\u026a\u1d1b\u028f \u0280\u1d0f\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "waterbucket": {
                toolItem = this.waterBucket.getItemForPlayer(target);
                displayName = this.waterBucket.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d21\u1d00\u1d1b\u1d07\u0280 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "lavabucket": {
                toolItem = this.lavaBucket.getItemForPlayer(target);
                displayName = this.lavaBucket.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u029f\u1d00\u1d20\u1d00 \u0299\u1d1c\u1d04\u1d0b\u1d07\u1d1b");
                break;
            }
            case "jump": {
                toolItem = this.jump.getItemForPlayer(target);
                displayName = this.jump.getConfig().getString("name", "&#A20AD6\u1d00\u1d0d\u1d07\u1d1b\u029c\u028f\ua731\u1d1b \u1d0a\u1d1c\u1d0d\u1d18");
                break;
            }
            default: {
                sender.sendMessage(this.getLang("tool-not-found"));
                return;
            }
        }
        if (toolItem != null) {
            toolItem.setAmount(amount);
            target.getInventory().addItem(new ItemStack[]{toolItem});
            String translatedName = ColorUtils.color(displayName);
            if (sender == target) {
                sender.sendMessage(this.getLang("tool-received", "tool_name", translatedName, "amount", String.valueOf(amount)));
            } else {
                sender.sendMessage(this.getLang("tool-given-to-other", "tool_name", translatedName, "amount", String.valueOf(amount), "player", target.getName()));
                target.sendMessage(this.getLang("tool-received-from-other", "tool_name", translatedName, "amount", String.valueOf(amount), "sender", sender.getName()));
            }
        }
    }

    private void reloadTools(CommandSender sender) {
        String BRIGHT_CYAN = "\u001b[96m";
        String BRIGHT_RED = "\u001b[91m";
        String RESET = "\u001b[0m";
        this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
        this.loadLangFile();
        this.loadGUIConfig();
        this.reloadToolInstances();
        this.toolsGUI.reloadGUI();
        this.plotService = new PlotService(this);
        if (this.expiryChecker != null) {
            this.expiryChecker.stop();
            this.expiryChecker = new ToolExpiryChecker(this);
            this.expiryChecker.start();
        }
        this.getLogger().info("\u001b[91m\u2560 Reloaded lang.yml!\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded gui.yml!\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded DonutTools!\u001b[0m");
        this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
        sender.sendMessage(this.getLang("plugin-reloaded"));
        if (sender instanceof Player) {
            Player player = (Player)sender;
            String soundName = this.getGuiConfig().getString("reload-sound", "entity.player.levelup");
            try {
                player.playSound(player.getLocation(), soundName, 1.0f, 1.0f);
            }
            catch (Exception e) {
                try {
                    player.playSound(player.getLocation(), "entity.player.levelup", 1.0f, 1.0f);
                }
                catch (Exception exception) { CoreLog.warn("Tools", exception); }
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            return completions;
        }
        if (args.length == 1) {
            completions.add("give");
            completions.add("reload");
            completions.add("items");
            completions.add("help");
            String input = args[0].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("give")) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    completions.add(player.getName());
                }
            }
            String input = args[1].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        } else if (args.length == 3) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("give")) {
                completions.add("drill");
                completions.add("treechopper");
                completions.add("shovel");
                completions.add("hoe");
                completions.add("enderpearl");
                completions.add("rocket");
                completions.add("waterbucket");
                completions.add("lavabucket");
                completions.add("jump");
            }
            String input = args[2].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        } else if (args.length == 4) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("give")) {
                completions.add("uses");
                completions.add("time");
                completions.add("infinite");
            }
            String input = args[3].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        } else if (args.length == 5) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("give")) {
                String mode = args[3].toLowerCase();
                if (mode.equals("uses")) {
                    completions.add("1");
                    completions.add("10");
                    completions.add("50");
                    completions.add("100");
                    completions.add("500");
                    completions.add("1000");
                } else if (mode.equals("time")) {
                    completions.add("1d");
                    completions.add("3d");
                    completions.add("7d");
                    completions.add("30d");
                    completions.add("1h");
                    completions.add("12h");
                    completions.add("24h");
                } else if (mode.equals("infinite")) {
                    // empty if block
                }
            }
            String input = args[4].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        } else if (args.length == 6) {
            String subCommand = args[0].toLowerCase();
            if (subCommand.equals("give")) {
                completions.add("1");
                completions.add("5");
                completions.add("10");
                completions.add("16");
                completions.add("32");
                completions.add("64");
            }
            String input = args[5].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(input));
        }
        return completions;
    }

    public File getToolsFolder() {
        return this.toolsFolder;
    }

    public Drill getDrill() {
        return this.drill;
    }

    public TreeChopper getTreeChopper() {
        return this.treeChopper;
    }

    public Shovel getShovel() {
        return this.shovel;
    }

    public Hoe getHoe() {
        return this.hoe;
    }

    public Rocket getRocket() {
        return this.rocket;
    }

    public WaterBucket getWaterBucket() {
        return this.waterBucket;
    }

    public LavaBucket getLavaBucket() {
        return this.lavaBucket;
    }

    public Jump getJump() {
        return this.jump;
    }

    public FileConfiguration getLangConfig() {
        return this.langConfig;
    }

    public FileConfiguration getGuiConfig() {
        return this.guiConfig;
    }

    public ToolsGUI getToolsGUI() {
        return this.toolsGUI;
    }

    public EnderPearl getEnderPearl() {
        return this.enderPearl;
    }

    public ToolExpiryChecker getExpiryChecker() {
        return this.expiryChecker;
    }
}

