package exe.gurbaksh.core;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.CopyOption;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class Core
extends JavaPlugin
implements CommandExecutor {
    private static final LinkedHashMap<String, String> FEATURES = new LinkedHashMap();
    private final List<FeatureModule> enabled = new ArrayList<FeatureModule>();
    private final Map<String, FeatureModule> enabledByName = new HashMap<String, FeatureModule>();
    private static final LinkedHashMap<String, String> COMMAND_OWNERS = new LinkedHashMap();
    private static final Set<String> RELOAD_METHODS = Set.of("reload", "reloadAll", "reloadConfig", "reloadConfigs", "reloadPluginConfig", "reloadKeyAllConfig", "reloadLangConfig", "reloadCommandMonitoring", "reloadGemsIntegration", "reloadConfigValues", "reloadLang", "reloadToolInstances", "loadConfigurations", "loadConfig", "loadConfigValues", "loadGuiConfig", "loadGUIConfig", "loadSettings", "loadLangFile", "loadBlockedConfig");

    private static void own(String string, String string2) {
        COMMAND_OWNERS.put(string, string2);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void onEnable() {
        List<FeatureModule> pluginCommand;
        CoreBridge.CORE = this;
        CoreBridge.clear();
        this.getDataFolder().mkdirs();
        this.migrateLegacyData();
        CoreBridge.STARTING = true;
        try {
            pluginCommand = new ArrayList<FeatureModule>();
            for (Map.Entry<String, String> object : FEATURES.entrySet()) {
                try {
                    Class<?> clazz = Class.forName(object.getValue(), true, ((Object)((Object)this)).getClass().getClassLoader());
                    FeatureModule featureModule = (FeatureModule)clazz.getDeclaredConstructor(new Class[0]).newInstance(new Object[0]);
                    CoreBridge.register(object.getKey(), featureModule);
                    pluginCommand.add(featureModule);
                }
                catch (Throwable throwable) {
                    this.getLogger().log(Level.SEVERE, "Could not initialize Core feature " + object.getKey(), throwable);
                }
            }
            for (FeatureModule featureModule : pluginCommand) {
                try {
                    featureModule.onLoad();
                }
                catch (Throwable throwable) {
                    this.getLogger().log(Level.SEVERE, "Feature " + featureModule.getFeatureName() + " failed during load", throwable);
                }
            }
            for (FeatureModule featureModule : pluginCommand) {
                try {
                    featureModule.setFeatureEnabled(true);
                    featureModule.onEnable();
                    this.enabled.add(featureModule);
                    this.enabledByName.put(featureModule.getFeatureName().toLowerCase(Locale.ROOT), featureModule);
                }
                catch (Throwable throwable) {
                    featureModule.setFeatureEnabled(false);
                    this.getLogger().log(Level.SEVERE, "Feature " + featureModule.getFeatureName() + " failed during enable", throwable);
                }
            }
        }
        finally {
            CoreBridge.STARTING = false;
        }
        org.bukkit.command.PluginCommand coreCommand = this.getCommand("core");
        if (coreCommand != null) {
            coreCommand.setExecutor((CommandExecutor)this);
        }
        this.bindFeatureCommands();
    }

    public boolean onCommand(CommandSender commandSender, Command command, String string, String[] stringArray) {
        String string2 = command.getName().toLowerCase(Locale.ROOT);
        if (string2.equals("core")) {
            if (stringArray.length == 1 && stringArray[0].equalsIgnoreCase("reload")) {
                if (!commandSender.hasPermission("core.reload")) {
                    commandSender.sendMessage("\u00a7cYou do not have permission to reload Core.");
                    return true;
                }
                int n = this.reloadAllFeatures();
                commandSender.sendMessage("\u00a7aCore reloaded successfully. \u00a77(" + n + "/" + this.enabled.size() + " features refreshed)");
                return true;
            }
            commandSender.sendMessage("\u00a7cUsage: /core reload");
            return true;
        }
        String string3 = COMMAND_OWNERS.get(string2);
        if (string3 == null) {
            return false;
        }
        FeatureModule featureModule = this.enabledByName.get(string3.toLowerCase(Locale.ROOT));
        if (featureModule == null || !featureModule.isEnabled()) {
            commandSender.sendMessage("\u00a7cThat Core feature is currently unavailable.");
            return true;
        }
        if (!string2.equals("nv") && stringArray.length > 0 && stringArray[0].equalsIgnoreCase("reload")) {
            commandSender.sendMessage("\u00a7cFeature reload commands were removed. Use \u00a7f/core reload\u00a7c.");
            return true;
        }
        try {
            return featureModule.onCommand(commandSender, command, string, stringArray);
        }
        catch (Throwable throwable) {
            this.getLogger().log(Level.SEVERE, "Command /" + string2 + " failed in feature " + string3, Core.unwrap(throwable));
            commandSender.sendMessage("\u00a7cAn internal Core error occurred while running this command.");
            return true;
        }
    }

    private void bindFeatureCommands() {
        for (Map.Entry<String, String> entry : COMMAND_OWNERS.entrySet()) {
            FeatureModule featureModule;
            PluginCommand pluginCommand = this.getCommand(entry.getKey());
            if (pluginCommand == null || (featureModule = this.enabledByName.get(entry.getValue().toLowerCase(Locale.ROOT))) == null || !featureModule.isEnabled()) continue;
            CommandExecutor commandExecutor = pluginCommand.getExecutor();
            if (commandExecutor == null || commandExecutor == this) {
                pluginCommand.setExecutor((CommandExecutor)featureModule);
                pluginCommand.setTabCompleter((TabCompleter)featureModule);
                continue;
            }
            if (commandExecutor != featureModule) continue;
            pluginCommand.setTabCompleter((TabCompleter)featureModule);
        }
    }

    private int reloadAllFeatures() {
        int n = 0;
        for (FeatureModule featureModule : this.enabled) {
            try {
                this.reloadBaseConfigFromDisk(featureModule);
                this.syncShadowConfigField(featureModule);
                this.syncNamedYamlFields(featureModule);
                this.invokeReloadHooksDeep(featureModule);
                ++n;
            }
            catch (Throwable throwable) {
                this.getLogger().log(Level.WARNING, "Could not fully reload feature " + featureModule.getFeatureName(), Core.unwrap(throwable));
            }
        }
        return n;
    }

    private void reloadBaseConfigFromDisk(FeatureModule featureModule) throws Exception {
        File file = new File(featureModule.getDataFolder(), "config.yml");
        YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration((File)file);
        Field field = FeatureModule.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(featureModule, yamlConfiguration);
    }

    private void syncShadowConfigField(FeatureModule featureModule) {
        for (Class<?> clazz = featureModule.getClass(); clazz != null && clazz != FeatureModule.class && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !FileConfiguration.class.isAssignableFrom(field.getType()) || !field.getName().equalsIgnoreCase("config")) continue;
                try {
                    field.setAccessible(true);
                    field.set(featureModule, featureModule.getConfig());
                }
                catch (Throwable throwable) { CoreLog.warn("Core", throwable); }
            }
        }
    }

    private void syncNamedYamlFields(FeatureModule featureModule) {
        for (Class<?> clazz = featureModule.getClass(); clazz != null && clazz != FeatureModule.class && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                File file;
                if (Modifier.isStatic(field.getModifiers()) || !FileConfiguration.class.isAssignableFrom(field.getType())) continue;
                String string = field.getName().toLowerCase(Locale.ROOT);
                String string2 = null;
                if (string.equals("messages") || string.equals("messagesconfig")) {
                    string2 = "messages.yml";
                } else if (string.equals("warpsconfig")) {
                    string2 = "warps.yml";
                } else if (string.equals("config")) {
                    string2 = "config.yml";
                }
                if (string2 == null || !(file = new File(featureModule.getDataFolder(), string2)).isFile()) continue;
                try {
                    field.setAccessible(true);
                    field.set(featureModule, YamlConfiguration.loadConfiguration((File)file));
                }
                catch (Throwable throwable) { CoreLog.warn("Core", throwable); }
            }
        }
    }

    private void invokeReloadHooksDeep(Object object) throws Exception {
        Set<Object> set = Collections.newSetFromMap(new IdentityHashMap());
        HashSet<String> hashSet = new HashSet<String>();
        this.reloadObject(object, set, hashSet, 0);
    }

    private void reloadObject(Object object, Set<Object> set, Set<String> set2, int n) throws Exception {
        Object object2;
        Class<?> clazz;
        if (object == null || n > 5 || !set.add(object)) {
            return;
        }
        Class<?> clazz2 = object.getClass();
        String string = clazz2.getPackageName();
        if (!(string.startsWith("exe.gurbaksh.") || string.startsWith("og.shyamstudio.donutChatHover") || string.startsWith("xyz.ravirai.raiwarps"))) {
            return;
        }
        for (clazz = clazz2; clazz != null && clazz != FeatureModule.class && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (AccessibleObject accessibleObject : clazz.getDeclaredMethods()) {
                if (Modifier.isStatic(((Method)accessibleObject).getModifiers()) || ((Method)accessibleObject).getParameterCount() != 0 || !this.isConfigReloadHook(((Method)accessibleObject).getName()) || object instanceof FeatureModule && (((Method)accessibleObject).getName().equalsIgnoreCase("reload") || ((Method)accessibleObject).getName().equalsIgnoreCase("reloadAll")) || !set2.add((String)(object2 = System.identityHashCode(object) + ":" + clazz.getName() + "#" + ((Method)accessibleObject).getName()))) continue;
                try {
                    ((Method)accessibleObject).setAccessible(true);
                    ((Method)accessibleObject).invoke(object, new Object[0]);
                }
                catch (InvocationTargetException invocationTargetException) {
                    Throwable throwable = invocationTargetException.getCause();
                    if (throwable instanceof NullPointerException || throwable instanceof IllegalStateException) continue;
                    if (throwable instanceof Exception) {
                        Exception exception = (Exception)throwable;
                        throw exception;
                    }
                    if (throwable instanceof Error) {
                        Error error = (Error)throwable;
                        throw error;
                    }
                    throw invocationTargetException;
                }
            }
        }
        for (clazz = clazz2; clazz != null && clazz != FeatureModule.class && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (AccessibleObject accessibleObject : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(((Field)accessibleObject).getModifiers()) || ((Field)accessibleObject).getType().isPrimitive() || ((Field)accessibleObject).getType().isEnum()) continue;
                try {
                    String string2;
                    ((Field)accessibleObject).setAccessible(true);
                    object2 = ((Field)accessibleObject).get(object);
                    if (object2 == null || !(string2 = object2.getClass().getPackageName()).startsWith("exe.gurbaksh.") && !string2.startsWith("og.shyamstudio.donutChatHover") && !string2.startsWith("xyz.ravirai.raiwarps")) continue;
                    this.reloadObject(object2, set, set2, n + 1);
                }
                catch (IllegalAccessException illegalAccessException) { CoreLog.warn("Core", illegalAccessException); }
            }
        }
    }

    private boolean isConfigReloadHook(String string) {
        if (string == null) {
            return false;
        }
        String string2 = string.toLowerCase(Locale.ROOT);
        if (string2.startsWith("reload")) {
            return true;
        }
        return string2.startsWith("loadconfig") || string2.startsWith("loadlang") || string2.startsWith("loadgui") || string2.equals("loadsettings") || string2.equals("loadconfigurations") || string2.equals("loadblockedconfig") || string2.equals("initializesoundcache") || string2.equals("initializecategories");
    }

    private static Throwable unwrap(Throwable throwable) {
        InvocationTargetException invocationTargetException;
        if (throwable instanceof InvocationTargetException && (invocationTargetException = (InvocationTargetException)throwable).getCause() != null) {
            return invocationTargetException.getCause();
        }
        return throwable;
    }

    private void migrateLegacyData() {
        File file = this.getDataFolder().getParentFile();
        if (file == null) {
            return;
        }
        for (String string : FEATURES.keySet()) {
            File file2;
            File file3 = new File(file, string);
            File file4 = new File(this.getDataFolder(), string);
            if (file3.isDirectory() && !file3.equals(this.getDataFolder())) {
                try {
                    Core.mergeTree(file3.toPath(), file4.toPath());
                    Core.deleteEmptyTree(file3.toPath());
                }
                catch (IOException iOException) {
                    this.getLogger().log(Level.WARNING, "Could not migrate legacy " + string + " data", iOException);
                }
            }
            if (!(file2 = new File(file, "GurbakshCore" + File.separator + string)).isDirectory()) continue;
            try {
                Core.mergeTree(file2.toPath(), file4.toPath());
                Core.deleteEmptyTree(file2.toPath());
            }
            catch (IOException iOException) {
                this.getLogger().log(Level.WARNING, "Could not migrate old GurbakshCore/" + string + " data", iOException);
            }
        }
        this.migrateRenamedFeatureFolder("DonutChatHover", "ChatHover");
        this.migrateRenamedFeatureFolder("DonutWarps", "Warps");
        File file5 = new File(this.getDataFolder(), "modules");
        if (file5.isDirectory()) {
            try {
                Core.deleteTree(file5.toPath());
            }
            catch (IOException iOException) { CoreLog.warn("Core", iOException); }
        }
    }

    private void migrateRenamedFeatureFolder(String string, String string2) {
        File file = new File(this.getDataFolder(), string);
        File file2 = new File(this.getDataFolder(), string2);
        if (!file.isDirectory()) {
            return;
        }
        try {
            Core.mergeTree(file.toPath(), file2.toPath());
            Core.deleteEmptyTree(file.toPath());
        }
        catch (IOException iOException) {
            this.getLogger().log(Level.WARNING, "Could not migrate Core/" + string + " to Core/" + string2, iOException);
        }
    }

    private static void mergeTree(Path path, Path path2) throws IOException {
        Files.createDirectories(path2, new FileAttribute[0]);
        try (Stream<Path> stream = Files.walk(path, new FileVisitOption[0]);){
            for (Path path3 : (Iterable<Path>)stream::iterator) {
                if (path3.equals(path)) continue;
                Path path4 = path.relativize(path3);
                Path path5 = path2.resolve(path4);
                if (Files.isDirectory(path3, new LinkOption[0])) {
                    Files.createDirectories(path5, new FileAttribute[0]);
                    continue;
                }
                if (Files.exists(path5, new LinkOption[0])) continue;
                Files.createDirectories(path5.getParent(), new FileAttribute[0]);
                Files.move(path3, path5, new CopyOption[0]);
            }
        }
    }

    private static void deleteEmptyTree(Path path2) throws IOException {
        if (!Files.exists(path2, new LinkOption[0])) {
            return;
        }
        try (Stream<Path> stream = Files.walk(path2, new FileVisitOption[0]);){
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                block9: {
                    try {
                        if (!Files.isDirectory(path, new LinkOption[0])) break block9;
                        try (Stream<Path> children = Files.list(path);){
                            if (children.findAny().isEmpty()) {
                                Files.deleteIfExists(path);
                            }
                        }
                    }
                    catch (IOException iOException) { CoreLog.warn("Core", iOException); }
                }
            });
        }
    }

    private static void deleteTree(Path path2) throws IOException {
        if (!Files.exists(path2, new LinkOption[0])) {
            return;
        }
        try (Stream<Path> stream = Files.walk(path2, new FileVisitOption[0]);){
            stream.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                }
                catch (IOException iOException) { CoreLog.warn("Core", iOException); }
            });
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void onDisable() {
        ListIterator<FeatureModule> listIterator = this.enabled.listIterator(this.enabled.size());
        while (listIterator.hasPrevious()) {
            FeatureModule featureModule = listIterator.previous();
            try {
                featureModule.onDisable();
            }
            catch (Throwable throwable) {
                this.getLogger().log(Level.WARNING, "Feature " + featureModule.getFeatureName() + " failed during disable", throwable);
            }
            finally {
                featureModule.setFeatureEnabled(false);
            }
        }
        this.enabled.clear();
        this.enabledByName.clear();
        CoreBridge.clear();
        CoreBridge.CORE = null;
    }

    private static /* synthetic */ boolean lambda$wrapLegacyReloadCommands$0(CommandExecutor commandExecutor, CommandSender commandSender, Command command, String string, String[] stringArray) {
        boolean bl;
        boolean bl2 = bl = command.getName().toLowerCase(Locale.ROOT).startsWith("reload") || command.getName().toLowerCase(Locale.ROOT).endsWith("reload") || stringArray.length > 0 && stringArray[0].equalsIgnoreCase("reload");
        if (bl) {
            commandSender.sendMessage("\u00a7cThis reload command was removed. Use \u00a7f/core reload\u00a7c.");
            return true;
        }
        return commandExecutor.onCommand(commandSender, command, string, stringArray);
    }

    static {
        FEATURES.put("Paycore", "exe.gurbaksh.paycore.Paycore");
        FEATURES.put("Placeholders", "exe.gurbaksh.placeholders.Placeholders");
        FEATURES.put("Shards", "exe.gurbaksh.shards.ShardsPlugin");
        FEATURES.put("Teams", "exe.gurbaksh.teams.Team");
        FEATURES.put("Auction", "exe.gurbaksh.auction.AuctionHouse");
        FEATURES.put("Baltop", "exe.gurbaksh.baltop.Baltop");
        FEATURES.put("Billford", "exe.gurbaksh.billford.Billford");
        FEATURES.put("Bounty", "exe.gurbaksh.bounty.Bounty");
        FEATURES.put("Combat", "exe.gurbaksh.combat.Combat");
        FEATURES.put("Crates", "exe.gurbaksh.crates.Crates");
        FEATURES.put("DeathMessages", "exe.gurbaksh.deathmessages.Killtoggle");
        FEATURES.put("Discord", "exe.gurbaksh.discord.Discord");
        FEATURES.put("Help", "exe.gurbaksh.help.Help");
        FEATURES.put("Homes", "exe.gurbaksh.homes.Home");
        FEATURES.put("Keyall", "exe.gurbaksh.keyall.KeyAll");
        FEATURES.put("KillReward", "exe.gurbaksh.killreward.KillReward");
        FEATURES.put("Leaderboards", "exe.gurbaksh.leaderboards.Leaderboards");
        FEATURES.put("MSG", "exe.gurbaksh.msg.MSG");
        FEATURES.put("Media", "exe.gurbaksh.media.Media");
        FEATURES.put("Order", "exe.gurbaksh.order.Order");
        FEATURES.put("RTP", "exe.gurbaksh.rtp.RTP");
        FEATURES.put("Rules", "exe.gurbaksh.rules.Rules");
        FEATURES.put("Sell", "exe.gurbaksh.sell.Sell");
        FEATURES.put("Settings", "exe.gurbaksh.settings.Settings");
        FEATURES.put("Shop", "exe.gurbaksh.shop.Shop");
        FEATURES.put("Spawn", "exe.gurbaksh.spawn.Spawn");
        FEATURES.put("Stats", "exe.gurbaksh.stats.Stats");
        FEATURES.put("Store", "exe.gurbaksh.store.Store");
        FEATURES.put("TPA", "exe.gurbaksh.tpa.TPA");
        FEATURES.put("Tools", "exe.gurbaksh.tools.Tools");
        FEATURES.put("NightVision", "exe.gurbaksh.nightvision.NightVision");
        FEATURES.put("ChatHover", "exe.gurbaksh.core.chathover.ChatHoverFeature");
        FEATURES.put("Warps", "exe.gurbaksh.warp.WarpsFeature");
        Core.own("ah", "Auction");
        Core.own("ahfastbuytoggle", "Auction");
        Core.own("ahfastselltoggle", "Auction");
        Core.own("baltop", "Baltop");
        Core.own("billford", "Billford");
        Core.own("bounty", "Bounty");
        Core.own("combat", "Combat");
        Core.own("crate", "Crates");
        Core.own("deathmessages", "DeathMessages");
        Core.own("discord", "Discord");
        Core.own("help", "Help");
        Core.own("home", "Homes");
        Core.own("sethome", "Homes");
        Core.own("delhome", "Homes");
        Core.own("keyall", "Keyall");
        Core.own("killreward", "KillReward");
        Core.own("leaderboards", "Leaderboards");
        Core.own("msg", "MSG");
        Core.own("reply", "MSG");
        Core.own("msgblock", "MSG");
        Core.own("msgunblock", "MSG");
        Core.own("msgtoggle", "MSG");
        Core.own("msg", "MSG");
        Core.own("media", "Media");
        Core.own("pay", "Paycore");
        Core.own("money", "Paycore");
        Core.own("eco", "Paycore");
        Core.own("paytoggle", "Paycore");
        Core.own("payguitoggle", "Paycore");
        Core.own("rtp", "RTP");
        Core.own("rtpqueue", "RTP");
        Core.own("rules", "Rules");
        Core.own("sell", "Sell");
        Core.own("worth", "Sell");
        Core.own("sellaxe", "Sell");
        Core.own("worthtoggle", "Sell");
        Core.own("sellhistory", "Sell");
        Core.own("setworth", "Sell");
        Core.own("settings", "Settings");
        Core.own("shop", "Shop");
        Core.own("spawn", "Spawn");
        Core.own("setspawn", "Spawn");
        Core.own("delspawn", "Spawn");
        Core.own("spawns", "Spawn");
        Core.own("afk", "Spawn");
        Core.own("setafk", "Spawn");
        Core.own("delafk", "Spawn");
        Core.own("afks", "Spawn");
        Core.own("stats", "Stats");
        Core.own("store", "Store");
        Core.own("tpa", "TPA");
        Core.own("tpahere", "TPA");
        Core.own("tpaccept", "TPA");
        Core.own("tpadeny", "TPA");
        Core.own("tpacancel", "TPA");
        Core.own("tpatoggle", "TPA");
        Core.own("tpaheretoggle", "TPA");
        Core.own("tpagui", "TPA");
        Core.own("tpaheregui", "TPA");
        Core.own("tpauto", "TPA");
        Core.own("team", "Teams");
        Core.own("tool", "Tools");
        Core.own("nv", "NightVision");
        Core.own("setwarp", "Warps");
        Core.own("delwarp", "Warps");
        Core.own("warp", "Warps");
        Core.own("warps", "Warps");
        FEATURES.put("Spawners", "exe.gurbaksh.spawners.Spawners");
        COMMAND_OWNERS.put("spawner", "Spawners");
        COMMAND_OWNERS.put("spawner", "Spawners");
        COMMAND_OWNERS.put("spawner", "Spawners");
        COMMAND_OWNERS.put("spawner", "Spawners");
        FEATURES.put("EnderChest", "exe.gurbaksh.enderchest.EnderChest");
    }
}

