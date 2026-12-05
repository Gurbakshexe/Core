package exe.gurbaksh.core;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Core;
import exe.gurbaksh.core.CoreFinalTabs;
import exe.gurbaksh.core.runtime.DataFolderOrganizer;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.Plugin;

public final class CoreManaged
extends CoreFinalTabs
implements Listener {
    private static final Map<String, String> FEATURE_ALIASES = new HashMap<String, String>();
    private final Map<String, Boolean> featureFlags = new LinkedHashMap<String, Boolean>();
    private final List<String> allFeatureNames = new ArrayList<String>();

    private static void alias(String string, String string2, String ... stringArray) {
        FEATURE_ALIASES.put(string2.toLowerCase(Locale.ROOT), string2);
        for (String string3 : stringArray) {
            FEATURE_ALIASES.put(string3.toLowerCase(Locale.ROOT), string2);
        }
    }

    @Override
    public void onEnable() {
        DataFolderOrganizer.prepare(this.getDataFolder());
        try {
            this.prepareFeatureConfigAndApplyFlags();
        }
        catch (Throwable throwable) {
            this.getLogger().log(Level.SEVERE, "Could not read Core feature configuration; enabling all features.", throwable);
        }
        super.onEnable();
        this.installReloadTabCompleters();
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    private void installReloadTabCompleters() {
    }

    private void prepareFeatureConfigAndApplyFlags() throws Exception {
        Field field = Core.class.getDeclaredField("FEATURES");
        field.setAccessible(true);
        LinkedHashMap linkedHashMap = (LinkedHashMap)field.get(null);
        this.allFeatureNames.clear();
        this.allFeatureNames.addAll(linkedHashMap.keySet());
        File file = this.getDataFolder();
        if (!file.exists()) {
            file.mkdirs();
        }
        File file2 = new File(file, "config.yml");
        Map<String, Boolean> map = this.readFlags(file2);
        this.featureFlags.clear();
        for (String object : this.allFeatureNames) {
            this.featureFlags.put(object, map.getOrDefault(object.toLowerCase(Locale.ROOT), true));
        }
        this.featureFlags.put("Placeholders", true);
        this.writeFlags(file2, this.featureFlags);
        Iterator<Object> iterator = linkedHashMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry entry = (Map.Entry)iterator.next();
            if (this.featureFlags.getOrDefault(entry.getKey(), true).booleanValue()) continue;
            iterator.remove();
        }
    }

    private Map<String, Boolean> readFlags(File file) {
        HashMap<String, Boolean> hashMap = new HashMap<String, Boolean>();
        if (!file.isFile()) {
            return hashMap;
        }
        try {
            for (String string : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                int n;
                String string2 = string.trim();
                if (string2.isEmpty() || string2.startsWith("#") || string2.equalsIgnoreCase("features:") || (n = string2.indexOf(58)) <= 0) continue;
                String string3 = string2.substring(0, n).trim().toLowerCase(Locale.ROOT);
                String string4 = string2.substring(n + 1).trim();
                if (!string4.equalsIgnoreCase("true") && !string4.equalsIgnoreCase("false")) continue;
                hashMap.put(string3, Boolean.parseBoolean(string4));
            }
        }
        catch (IOException iOException) {
            this.getLogger().log(Level.WARNING, "Could not read plugins/Core/config.yml", iOException);
        }
        return hashMap;
    }

    private void writeFlags(File file, Map<String, Boolean> map) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("# ============================================================\n#                     CORE v1.0 SETTINGS\n# ============================================================\n# Feature Control\n# Enable or disable individual Core features below.\n#\n");
        stringBuilder.append("# true  = feature loads on server startup\n# false = feature stays completely disabled\n# IMPORTANT: Restart the server after changing a feature state.\n#\n");
        stringBuilder.append("# Each feature has its own config folder under plugins/Core/<Feature>/.\n# Use that feature's reload command to apply its config changes.\n# Example: /billford reload, /bounty reload, /nv reload\n# ============================================================\n\n");
        stringBuilder.append("features:\n");
        for (Map.Entry<String, Boolean> entry : map.entrySet()) {
            stringBuilder.append("  ").append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
        }
        Files.writeString(file.toPath(), (CharSequence)stringBuilder.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
    }

    public void onPlayerCommand(PlayerCommandPreprocessEvent playerCommandPreprocessEvent) {
    }

    public void onServerCommand(ServerCommandEvent serverCommandEvent) {
    }

    private ParsedReload parseReload(String string) {
        if (string == null) {
            return null;
        }
        String string2 = string.trim();
        if (string2.isEmpty()) {
            return null;
        }
        String[] stringArray = string2.split("\\s+");
        if (stringArray.length != 2 || !stringArray[1].equalsIgnoreCase("reload")) {
            return null;
        }
        String string3 = stringArray[0].toLowerCase(Locale.ROOT);
        if (string3.equalsIgnoreCase("worth") || string3.equalsIgnoreCase("worthtoggle")) {
            return null;
        }
        if (string3.equals("core")) {
            return null;
        }
        String object = FEATURE_ALIASES.get(string3);
        if (object == null) {
            for (String object2 : this.allFeatureNames) {
                if (!object2.equalsIgnoreCase(string3)) continue;
                object = object2;
                break;
            }
        }
        if (object == null) {
            try {
                Field field = Core.class.getDeclaredField("COMMAND_OWNERS");
                field.setAccessible(true);
                Map map = (Map)field.get(null);
                Object v = map.get(string3);
                if (v instanceof String) {
                    object = (String)v;
                }
            }
            catch (Throwable throwable) { CoreLog.warn("CoreManaged", throwable); }
        }
        return object == null ? null : new ParsedReload(object);
    }

    private void handleFeatureReload(CommandSender commandSender, String string) {
        String string2 = "core.reload." + string.toLowerCase(Locale.ROOT);
        if (!commandSender.isOp() && !commandSender.hasPermission(string2)) {
            commandSender.sendMessage("\u00a7cYou do not have permission to reload " + string + ".");
            return;
        }
        try {
            Field field = Core.class.getDeclaredField("enabledByName");
            field.setAccessible(true);
            Map map = (Map)field.get((Object)this);
            Object v = map.get(string.toLowerCase(Locale.ROOT));
            if (v == null) {
                commandSender.sendMessage("\u00a7c" + string + " is disabled or unavailable. Enable it in plugins/Core/config.yml and restart.");
                return;
            }
            Class<?> clazz = Class.forName("exe.gurbaksh.core.FeatureModule");
            this.invokeCoreReloadStep("reloadBaseConfigFromDisk", clazz, v);
            this.invokeCoreReloadStep("syncShadowConfigField", clazz, v);
            this.invokeCoreReloadStep("syncNamedYamlFields", clazz, v);
            this.invokeCoreReloadStep("invokeReloadHooksDeep", Object.class, v);
            commandSender.sendMessage("\u00a7a" + string + " configuration reloaded.");
        }
        catch (Throwable throwable) {
            this.getLogger().log(Level.WARNING, "Could not reload Core feature " + string, CoreManaged.unwrap(throwable));
            commandSender.sendMessage("\u00a7cCould not fully reload " + string + ". Check console.");
        }
    }

    private void invokeCoreReloadStep(String string, Class<?> clazz, Object object) throws Exception {
        Method method = Core.class.getDeclaredMethod(string, clazz);
        method.setAccessible(true);
        method.invoke((Object)this, object);
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable throwable2 = throwable;
        while ((throwable2 instanceof InvocationTargetException || throwable2 instanceof ExecutionException) && throwable2.getCause() != null) {
            throwable2 = throwable2.getCause();
        }
        return throwable2;
    }

    static {
        CoreManaged.alias("auction", "Auction", "ah", "auction", "auctionhouse");
        CoreManaged.alias("baltop", "Baltop", "baltop");
        CoreManaged.alias("billford", "Billford", "billford");
        CoreManaged.alias("bounty", "Bounty", "bounty");
        CoreManaged.alias("combat", "Combat", "combat");
        CoreManaged.alias("crates", "Crates", "crate", "crate", "crates");
        CoreManaged.alias("deathmessages", "DeathMessages", "deathmessages");
        CoreManaged.alias("discord", "Discord", "discord");
        CoreManaged.alias("help", "Help", "help", "guide");
        CoreManaged.alias("homes", "Homes", "home", "homes");
        CoreManaged.alias("keyall", "Keyall", "keyall");
        CoreManaged.alias("killreward", "KillReward", "killreward");
        CoreManaged.alias("leaderboards", "Leaderboards", "leaderboards", "leaderboard");
        CoreManaged.alias("msg", "MSG", "msg");
        CoreManaged.alias("media", "Media", "media");
        CoreManaged.alias("order", "Order", "order");
        CoreManaged.alias("paycore", "Paycore", "paycore", "eco", "money", "pay");
        CoreManaged.alias("placeholders", "Placeholders", "placeholders");
        CoreManaged.alias("rtp", "RTP", "rtp");
        CoreManaged.alias("rules", "Rules", "rules");
        CoreManaged.alias("sell", "Sell", "sell");
        CoreManaged.alias("settings", "Settings", "settings");
        CoreManaged.alias("shards", "Shards", "shards");
        CoreManaged.alias("shop", "Shop", "shop");
        CoreManaged.alias("spawn", "Spawn", "spawn");
        CoreManaged.alias("stats", "Stats", "stats");
        CoreManaged.alias("store", "Store", "store");
        CoreManaged.alias("teams", "Teams", "team", "teams");
        CoreManaged.alias("tools", "Tools", "tool", "tools", "tool");
        CoreManaged.alias("tpa", "TPA", "tpa");
        CoreManaged.alias("nightvision", "NightVision", "nightvision", "nv");
        CoreManaged.alias("chathover", "ChatHover", "chathover");
        CoreManaged.alias("warps", "Warps", "warp", "warps");
    }

    private static final class ReloadAddingCompleter
    implements TabCompleter {
        private final TabCompleter delegate;

        private ReloadAddingCompleter(TabCompleter tabCompleter) {
            this.delegate = tabCompleter;
        }

        public List<String> onTabComplete(CommandSender commandSender, Command command, String string, String[] stringArray) {
            String string2;
            List list = null;
            if (this.delegate != null) {
                try {
                    list = this.delegate.onTabComplete(commandSender, command, string, stringArray);
                }
                catch (Throwable throwable) { CoreLog.warn("CoreManaged", throwable); }
            }
            if (command.getName().equalsIgnoreCase("worth") || command.getName().equalsIgnoreCase("worthtoggle")) {
                return list;
            }
            if (stringArray == null || stringArray.length != 1) {
                return list;
            }
            String string3 = string2 = stringArray[0] == null ? "" : stringArray[0].toLowerCase(Locale.ROOT);
            if (!"reload".startsWith(string2)) {
                return list;
            }
            LinkedHashSet<String> linkedHashSet = new LinkedHashSet<String>();
            if (list != null) {
                linkedHashSet.addAll(list);
            }
            linkedHashSet.add("reload");
            return new ArrayList<String>(linkedHashSet);
        }
    }

    private static final class ParsedReload {
        final String feature;

        ParsedReload(String string) {
            this.feature = string;
        }
    }
}

