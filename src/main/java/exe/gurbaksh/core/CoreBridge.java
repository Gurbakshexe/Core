package exe.gurbaksh.core;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.Core;
import exe.gurbaksh.core.FeatureModule;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

public final class CoreBridge {
    static Core CORE;
    static volatile boolean STARTING;
    private static final Map<String, FeatureModule> BY_NAME;
    private static final Map<Class<?>, FeatureModule> BY_CLASS;
    private static final Map<String, String> CLASS_TO_NAME;

    private static void map(String string, String string2) {
        CLASS_TO_NAME.put(string, string2);
    }

    static String nameFor(Class<?> clazz) {
        return CLASS_TO_NAME.getOrDefault(clazz.getName(), clazz.getSimpleName());
    }

    static void register(String string, FeatureModule featureModule) {
        BY_NAME.put(string.toLowerCase(Locale.ROOT), featureModule);
        BY_CLASS.put(featureModule.getClass(), featureModule);
    }

    static Collection<FeatureModule> modules() {
        return Collections.unmodifiableCollection(BY_NAME.values());
    }

    static void clear() {
        BY_NAME.clear();
        BY_CLASS.clear();
    }

    public static Plugin getPlugin(PluginManager pluginManager, String string) {
        if (string != null) {
            FeatureModule featureModule = BY_NAME.get(string.toLowerCase(Locale.ROOT));
            if (featureModule == null && string.equalsIgnoreCase("DonutChatHover")) {
                featureModule = BY_NAME.get("chathover");
            }
            if (featureModule == null && string.equalsIgnoreCase("DonutWarps")) {
                featureModule = BY_NAME.get("warps");
            }
            if (featureModule != null) {
                return featureModule;
            }
            if (string.equalsIgnoreCase("GurbakshCore")) {
                return CORE;
            }
            if (string.equalsIgnoreCase("Core")) {
                return CORE;
            }
            if (string.equalsIgnoreCase("Vault")) {
                Plugin vault = pluginManager.getPlugin("Vault");
                if (vault != null) {
                    return vault;
                }
                return CORE != null && CORE.isEnabled() && BY_NAME.containsKey("paycore") ? CORE : null;
            }
        }
        return pluginManager.getPlugin(string);
    }

    /** Returns the real Core plugin instance, which owns services registered by feature modules (for example the Vault economy). */
    public static Plugin owner() {
        return CORE;
    }

    public static boolean isPluginEnabled(PluginManager pluginManager, String string) {
        Plugin plugin = CoreBridge.getPlugin(pluginManager, string);
        return plugin != null && plugin.isEnabled();
    }

    public static Plugin[] getPlugins(PluginManager pluginManager) {
        Plugin[] pluginArray = pluginManager.getPlugins();
        Plugin[] pluginArray2 = Arrays.copyOf(pluginArray, pluginArray.length + BY_NAME.size());
        int n = pluginArray.length;
        for (FeatureModule featureModule : BY_NAME.values()) {
            pluginArray2[n++] = featureModule;
        }
        return pluginArray2;
    }

    public static void disablePlugin(PluginManager pluginManager, Plugin plugin) {
        if (plugin instanceof FeatureModule) {
            FeatureModule featureModule = (FeatureModule)plugin;
            if (featureModule.isEnabled()) {
                try {
                    featureModule.onDisable();
                }
                catch (Throwable throwable) { CoreLog.warn("CoreBridge", throwable); }
                featureModule.setFeatureEnabled(false);
            }
            return;
        }
        pluginManager.disablePlugin(plugin);
    }

    static <T extends FeatureModule> T featureByClass(Class<T> clazz) {
        FeatureModule featureModule = BY_CLASS.get(clazz);
        if (featureModule != null) {
            return (T)featureModule;
        }
        for (FeatureModule featureModule2 : BY_NAME.values()) {
            if (!clazz.isInstance(featureModule2)) continue;
            return (T)featureModule2;
        }
        return null;
    }

    static {
        BY_NAME = new LinkedHashMap<String, FeatureModule>();
        BY_CLASS = new ConcurrentHashMap();
        CLASS_TO_NAME = new HashMap<String, String>();
        CoreBridge.map("exe.gurbaksh.placeholders.Placeholders", "Placeholders");
        CoreBridge.map("exe.gurbaksh.paycore.Paycore", "Paycore");
        CoreBridge.map("exe.gurbaksh.shards.ShardsPlugin", "Shards");
        CoreBridge.map("exe.gurbaksh.teams.Team", "Teams");
        CoreBridge.map("exe.gurbaksh.auction.AuctionHouse", "Auction");
        CoreBridge.map("exe.gurbaksh.baltop.Baltop", "Baltop");
        CoreBridge.map("exe.gurbaksh.billford.Billford", "Billford");
        CoreBridge.map("exe.gurbaksh.bounty.Bounty", "Bounty");
        CoreBridge.map("exe.gurbaksh.combat.Combat", "Combat");
        CoreBridge.map("exe.gurbaksh.crates.Crates", "Crates");
        CoreBridge.map("exe.gurbaksh.deathmessages.Killtoggle", "DeathMessages");
        CoreBridge.map("exe.gurbaksh.discord.Discord", "Discord");
        CoreBridge.map("exe.gurbaksh.help.Help", "Help");
        CoreBridge.map("exe.gurbaksh.homes.Home", "Homes");
        CoreBridge.map("exe.gurbaksh.keyall.KeyAll", "Keyall");
        CoreBridge.map("exe.gurbaksh.killreward.KillReward", "KillReward");
        CoreBridge.map("exe.gurbaksh.leaderboards.Leaderboards", "Leaderboards");
        CoreBridge.map("exe.gurbaksh.msg.MSG", "MSG");
        CoreBridge.map("exe.gurbaksh.media.Media", "Media");
        CoreBridge.map("exe.gurbaksh.order.Order", "Order");
        CoreBridge.map("exe.gurbaksh.rtp.RTP", "RTP");
        CoreBridge.map("exe.gurbaksh.rules.Rules", "Rules");
        CoreBridge.map("exe.gurbaksh.sell.Sell", "Sell");
        CoreBridge.map("exe.gurbaksh.settings.Settings", "Settings");
        CoreBridge.map("exe.gurbaksh.shop.Shop", "Shop");
        CoreBridge.map("exe.gurbaksh.spawn.Spawn", "Spawn");
        CoreBridge.map("exe.gurbaksh.stats.Stats", "Stats");
        CoreBridge.map("exe.gurbaksh.store.Store", "Store");
        CoreBridge.map("exe.gurbaksh.tpa.TPA", "TPA");
        CoreBridge.map("exe.gurbaksh.tools.Tools", "Tools");
        CoreBridge.map("exe.gurbaksh.nightvision.NightVision", "NightVision");
        CoreBridge.map("exe.gurbaksh.core.chathover.ChatHoverFeature", "ChatHover");
        CoreBridge.map("exe.gurbaksh.warp.WarpsFeature", "Warps");
    }
}

