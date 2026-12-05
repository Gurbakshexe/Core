package exe.gurbaksh.keyall;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.keyall.PAPI1;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class KeyAll
extends FeatureModule
implements TabCompleter {
    private FileConfiguration config;
    private Map<String, Long> globalCooldowns = new HashMap<String, Long>();
    private Map<String, Schedule> schedules = new HashMap<String, Schedule>();
    private Set<String> enabledKeyTypes = new HashSet<String>();
    private PAPI1 placeholderExpansion;
    private ScheduledTask foliaTask;
    private BukkitTask bukkitTask;
    private boolean isGivingKeys = false;
    private static final Map<String, Sound> SOUND_MAP = KeyAll.createSoundMap();

    private static Map<String, Sound> createSoundMap() {
        HashMap<String, Sound> map = new HashMap<String, Sound>();
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj != null && registryObj instanceof Iterable) {
                Iterable soundRegistry = (Iterable)registryObj;
                for (Sound sound : (Iterable<Sound>)(Iterable<?>)soundRegistry) {
                    if (!(sound instanceof Keyed)) continue;
                    String key = sound.getKey().getKey();
                    map.put(key.toUpperCase(), sound);
                    map.put(sound.getKey().toString().toUpperCase(), sound);
                }
            } else {
                KeyAll.initializeLegacySoundMap(map);
            }
        }
        catch (Exception e) {
            KeyAll.initializeLegacySoundMap(map);
        }
        return map;
    }

    private static void initializeLegacySoundMap(Map<String, Sound> map) {
        try {
            map.put("ENTITY_PLAYER_LEVELUP", Sound.ENTITY_PLAYER_LEVELUP);
            map.put("BLOCK_NOTE_BLOCK_PLING", Sound.BLOCK_NOTE_BLOCK_PLING);
            map.put("ENTITY_EXPERIENCE_ORB_PICKUP", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
            map.put("ENTITY_PLAYER_BURP", Sound.ENTITY_PLAYER_BURP);
            map.put("UI_TOAST_CHALLENGE_COMPLETE", Sound.UI_TOAST_CHALLENGE_COMPLETE);
            map.put("ENTITY_ENDER_DRAGON_GROWL", Sound.ENTITY_ENDER_DRAGON_GROWL);
            map.put("ENTITY_GENERIC_EXPLODE", Sound.ENTITY_GENERIC_EXPLODE);
            map.put("BLOCK_ANVIL_LAND", Sound.BLOCK_ANVIL_LAND);
            map.put("ENTITY_FIREWORK_ROCKET_LAUNCH", Sound.ENTITY_FIREWORK_ROCKET_LAUNCH);
            map.put("ENTITY_FIREWORK_ROCKET_TWINKLE", Sound.ENTITY_FIREWORK_ROCKET_TWINKLE);
        }
        catch (Exception exception) { CoreLog.warn("KeyAll", exception); }
    }

    private boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        this.reloadKeyAllConfig();
        this.getCommand("keyall").setTabCompleter((TabCompleter)this);
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            this.placeholderExpansion = new PAPI1(this);
            this.placeholderExpansion.register();
        }
        this.startAutoKeyCheck();
    }

    public void reloadKeyAllConfig() {
        this.reloadConfig();
        this.config = this.getConfig();
        this.globalCooldowns.clear();
        this.enabledKeyTypes.clear();
        this.schedules.clear();
        for (String keyType : this.config.getKeys(false)) {
            if (keyType.equals("messages") || keyType.equals("time-format") || keyType.equals("time-format-zero") || !this.config.getBoolean(keyType + ".enable", false)) continue;
            this.enabledKeyTypes.add(keyType);
            if (this.config.contains(keyType + ".schedule")) {
                Schedule schedule = this.loadSchedule(keyType);
                if (schedule == null) continue;
                this.schedules.put(keyType, schedule);
                continue;
            }
            this.initializeGlobalCooldown(keyType);
        }
    }

    private Schedule loadSchedule(String keyType) {
        try {
            String dateStr;
            ScheduleType type;
            String typeStr = this.config.getString(keyType + ".schedule.type", "interval").toUpperCase();
            try {
                type = ScheduleType.valueOf(typeStr);
            }
            catch (IllegalArgumentException e) {
                type = ScheduleType.INTERVAL;
            }
            Schedule schedule = new Schedule(this, keyType, type);
            if (type == ScheduleType.WEEKLY) {
                String dayStr = this.config.getString(keyType + ".schedule.day", "MONDAY");
                try {
                    schedule.setDayOfWeek(DayOfWeek.valueOf(dayStr.toUpperCase()));
                }
                catch (IllegalArgumentException e) {
                    schedule.setDayOfWeek(DayOfWeek.MONDAY);
                }
            }
            String timeStr = this.config.getString(keyType + ".schedule.time", "00:00");
            schedule.setTime(this.parseTime(timeStr));
            if (type == ScheduleType.CUSTOM && (dateStr = this.config.getString(keyType + ".schedule.date")) != null) {
                try {
                    schedule.setCustomDate(LocalDate.parse(dateStr));
                }
                catch (Exception exception) { CoreLog.warn("KeyAll", exception); }
            }
            String timezone = this.config.getString(keyType + ".schedule.timezone", "server");
            schedule.setTimezone(timezone);
            return schedule;
        }
        catch (Exception e) {
            return null;
        }
    }

    private LocalTime parseTime(String timeStr) {
        try {
            String[] parts = timeStr.split(":");
            if (parts.length == 2) {
                int hour = Integer.parseInt(parts[0]);
                int minute = Integer.parseInt(parts[1]);
                return LocalTime.of(hour, minute);
            }
        }
        catch (Exception exception) { CoreLog.warn("KeyAll", exception); }
        return LocalTime.of(0, 0);
    }

    @Override
    public void onDisable() {
        if (this.placeholderExpansion != null) {
        }
        if (this.isFolia() && this.foliaTask != null) {
            this.foliaTask.cancel();
        } else if (this.bukkitTask != null) {
            this.bukkitTask.cancel();
        }
    }

    private void initializeGlobalCooldown(String keyType) {
        if (!this.globalCooldowns.containsKey(keyType)) {
            int duration = this.config.getInt(keyType + ".duration", 60);
            long cooldownEnd = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(duration);
            this.globalCooldowns.put(keyType, cooldownEnd);
        }
    }

    private void startAutoKeyCheck() {
        if (this.isFolia()) {
            KeyAll pluginInstance = this;
            this.foliaTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this, task -> pluginInstance.checkAndDistributeKeys(), 20L, 20L);
        } else {
            this.bukkitTask = new BukkitRunnable(){

                public void run() {
                    KeyAll.this.checkAndDistributeKeys();
                }
            }.runTaskTimer((Plugin)this, 20L, 20L);
        }
    }

    private void checkAndDistributeKeys() {
        for (String keyType : this.enabledKeyTypes) {
            this.checkAndGiveKeyToAll(keyType);
        }
    }

    private void checkAndGiveKeyToAll(String string) {
        Schedule schedule = this.schedules.get(string);
        if (schedule != null) {
            if (schedule.shouldExecuteNow()) {
                this.giveKeyToAllPlayers(string);
            }
        } else {
            Long l = this.globalCooldowns.get(string);
            if (l == null) {
                this.initializeGlobalCooldown(string);
            } else if (l - System.currentTimeMillis() <= 0L) {
                this.giveKeyToAllPlayers(string);
                int n = this.config.getInt(string + ".cooldown-minutes", 60);
                long l2 = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(n);
                this.globalCooldowns.put(string, l2);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void giveKeyToAllPlayers(String keyType) {
        if (this.isGivingKeys) {
            return;
        }
        this.isGivingKeys = true;
        try {
            ArrayList onlinePlayers = new ArrayList(Bukkit.getOnlinePlayers());
            List<String> commands = this.config.getStringList(keyType + ".commands");
            if (!commands.isEmpty()) {
                ArrayList<String> playerNames = new ArrayList<String>();
                for (Player player : (Iterable<Player>)(Iterable<?>)onlinePlayers) {
                    playerNames.add(player.getName());
                }
                String allPlayerNames = String.join((CharSequence)",", playerNames);
                for (String cmd : commands) {
                    String formattedCmd = cmd.replace("%player%", allPlayerNames);
                    if (this.isFolia()) {
                        Bukkit.getGlobalRegionScheduler().execute((Plugin)this, () -> Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)formattedCmd));
                        continue;
                    }
                    Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)formattedCmd);
                }
            }
            for (Player player : (Iterable<Player>)(Iterable<?>)onlinePlayers) {
                this.sendPlayerMessagesAndSounds(player, keyType);
            }
        }
        finally {
            this.isGivingKeys = false;
        }
    }

    private void sendPlayerMessagesAndSounds(Player player, String keyType) {
        String soundName;
        if (player == null || !player.isOnline()) {
            return;
        }
        String timeRemaining = this.getCooldownFormatted(keyType);
        String message = this.config.getString(keyType + ".message");
        if (message != null) {
            boolean actionbar = this.config.getBoolean("messages.actionbar", true);
            boolean chat = this.config.getBoolean("messages.chat", false);
            boolean title = this.config.getBoolean("messages.title", false);
            String formattedMessage = ColorUtils.color(message.replace("%time%", timeRemaining));
            if (chat) {
                player.sendMessage(formattedMessage);
            }
            if (actionbar) {
                this.sendActionBar(player, formattedMessage);
            }
            if (title) {
                String subTitle = this.config.getString(keyType + ".sub-title", "");
                String subTitleText = "";
                if (!subTitle.isEmpty()) {
                    subTitleText = subTitle.replace("%time%", timeRemaining);
                    subTitleText = ColorUtils.color(subTitleText);
                }
                this.sendTitle(player, formattedMessage, subTitleText);
            }
        }
        if ((soundName = this.config.getString(keyType + ".sound")) != null) {
            try {
                Sound sound = this.getSoundByKey(soundName.toUpperCase());
                if (sound != null) {
                    player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                }
            }
            catch (Exception exception) { CoreLog.warn("KeyAll", exception); }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("keyall")) {
            if (args.length == 0) {
                if (sender.hasPermission("keyall.admin")) {
                    sender.sendMessage(this.getMessage("reload"));
                } else {
                    sender.sendMessage(this.getMessage("perm"));
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("keyall.admin")) {
                    sender.sendMessage(this.getMessage("perm"));
                    return true;
                }
                this.reloadKeyAllConfig();
                if (this.isFolia() && this.foliaTask != null) {
                    this.foliaTask.cancel();
                } else if (this.bukkitTask != null) {
                    this.bukkitTask.cancel();
                }
                this.startAutoKeyCheck();
                String BRIGHT_CYAN = "\u001b[96m";
                String BRIGHT_RED = "\u001b[91m";
                String RESET = "\u001b[0m";
                this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
                this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
                this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
                sender.sendMessage(this.getMessage("reload"));
                return true;
            }
            if (!sender.hasPermission("keyall.admin")) {
                sender.sendMessage(this.getMessage("perm"));
                return true;
            }
            String keyType = args[0];
            if (!this.enabledKeyTypes.contains(keyType)) {
                return true;
            }
            this.giveKeyToAllPlayers(keyType);
            return true;
        }
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1 && sender.hasPermission("keyall.admin")) {
            completions.add("reload");
            completions.addAll(this.enabledKeyTypes);
        }
        return completions;
    }

    private Sound getSoundByKey(String soundKey) {
        String upperSoundKey = soundKey.toUpperCase();
        Sound sound = SOUND_MAP.get(upperSoundKey);
        if (sound != null) {
            return sound;
        }
        try {
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj != null) {
                Object soundObj;
                Method getMethod = registryObj.getClass().getMethod("get", NamespacedKey.class);
                NamespacedKey key = null;
                key = upperSoundKey.contains(":") ? NamespacedKey.fromString((String)upperSoundKey.toLowerCase()) : NamespacedKey.minecraft((String)upperSoundKey.toLowerCase());
                if (key != null && (soundObj = getMethod.invoke(registryObj, key)) != null && soundObj instanceof Sound) {
                    return (Sound)soundObj;
                }
            }
        }
        catch (Exception registryClass) { CoreLog.warn("KeyAll", registryClass); }
        try {
            if (this.isLegacySoundAPI()) {
                Sound[] sounds;
                Method valuesMethod = Sound.class.getMethod("values", new Class[0]);
                for (Sound s : sounds = (Sound[])valuesMethod.invoke(null, new Object[0])) {
                    Method nameMethod = Sound.class.getMethod("name", new Class[0]);
                    String name = (String)nameMethod.invoke((Object)s, new Object[0]);
                    if (!name.equalsIgnoreCase(upperSoundKey)) continue;
                    return s;
                }
            }
        }
        catch (Exception valuesMethod) { CoreLog.warn("KeyAll", valuesMethod); }
        try {
            return Sound.ENTITY_PLAYER_LEVELUP;
        }
        catch (Exception e) {
            return this.getAnyAvailableSound();
        }
    }

    private Sound getAnyAvailableSound() {
        try {
            Iterable soundRegistry;
            Iterator iterator;
            Class<?> registryClass = Class.forName("org.bukkit.Registry");
            Method getRegistryMethod = Bukkit.class.getMethod("getRegistry", registryClass);
            Field soundField = registryClass.getField("SOUND");
            Object soundRegistryConstant = soundField.get(null);
            Object registryObj = getRegistryMethod.invoke(null, soundRegistryConstant);
            if (registryObj != null && registryObj instanceof Iterable && (iterator = (soundRegistry = (Iterable)registryObj).iterator()).hasNext()) {
                Sound s = (Sound)iterator.next();
                return s;
            }
        }
        catch (Exception e) {
            try {
                Method valuesMethod = Sound.class.getMethod("values", new Class[0]);
                Sound[] sounds = (Sound[])valuesMethod.invoke(null, new Object[0]);
                if (sounds.length > 0) {
                    return sounds[0];
                }
            }
            catch (Exception exception) { CoreLog.warn("KeyAll", exception); }
        }
        return null;
    }

    private boolean isLegacySoundAPI() {
        try {
            Sound.class.getMethod("values", new Class[0]);
            return true;
        }
        catch (NoSuchMethodException e) {
            return false;
        }
    }

    private void sendActionBar(Player player, String message) {
        try {
            player.sendActionBar(ColorUtils.color(message));
        }
        catch (NoSuchMethodError e) {
            player.sendMessage(ColorUtils.color(message));
        }
    }

    private void sendTitle(Player player, String title, String subtitle) {
        block2: {
            String titleText = title != null ? title : "";
            String subtitleText = subtitle != null ? subtitle : "";
            try {
                player.sendTitle(ColorUtils.color(titleText), ColorUtils.color(subtitleText), 10, 60, 10);
            }
            catch (NoSuchMethodError e) {
                player.sendMessage(ColorUtils.color(titleText));
                if (subtitleText.isEmpty()) break block2;
                player.sendMessage(ColorUtils.color(subtitleText));
            }
        }
    }

    private String getMessage(String path) {
        String message = this.config.getString("messages." + path, "&cMessage not found: " + path);
        return ColorUtils.color(message);
    }

    public String getCooldownFormatted(String keyType) {
        long cooldownEnd;
        long remaining;
        if (this.schedules.containsKey(keyType)) {
            Schedule schedule = this.schedules.get(keyType);
            long seconds = schedule.getSecondsUntilNext();
            if (seconds <= 0L) {
                String zeroTime = this.config.getString("time-format-zero", "0");
                return this.replaceTimePlaceholders(zeroTime, 0L, 0L, 0L, 0L, 0L, 0L);
            }
            long minutes = seconds / 60L;
            long hours = minutes / 60L;
            long days = hours / 24L;
            long remainingHours = hours % 24L;
            long remainingMinutes = minutes % 60L;
            long remainingSeconds = seconds % 60L;
            long totalMinutes = (long)Math.ceil((double)seconds / 60.0);
            long totalSeconds = seconds;
            String format = this.config.getString("time-format", "%m %s");
            return this.replaceTimePlaceholders(format, days, remainingHours, remainingMinutes, remainingSeconds, totalMinutes, totalSeconds);
        }
        if (!this.globalCooldowns.containsKey(keyType)) {
            this.initializeGlobalCooldown(keyType);
        }
        if ((remaining = (cooldownEnd = this.globalCooldowns.get(keyType).longValue()) - System.currentTimeMillis()) <= 0L) {
            String zeroTime = this.config.getString("time-format-zero", "0");
            return this.replaceTimePlaceholders(zeroTime, 0L, 0L, 0L, 0L, 0L, 0L);
        }
        long seconds = remaining / 1000L;
        long minutes = seconds / 60L;
        long hours = minutes / 60L;
        long days = hours / 24L;
        long remainingHours = hours % 24L;
        long remainingMinutes = minutes % 60L;
        long remainingSeconds = seconds % 60L;
        long totalMinutes = (long)Math.ceil((double)seconds / 60.0);
        long totalSeconds = seconds;
        String format = this.config.getString("time-format", "%m %s");
        return this.replaceTimePlaceholders(format, days, remainingHours, remainingMinutes, remainingSeconds, totalMinutes, totalSeconds);
    }

    private String replaceTimePlaceholders(String format, long days, long hours, long minutes, long seconds, long totalMinutes, long totalSeconds) {
        return format.replace("%d%", String.valueOf(days)).replace("%h%", String.valueOf(hours)).replace("%m%", String.valueOf(minutes)).replace("%s%", String.valueOf(seconds)).replace("%total_minutes%", String.valueOf(totalMinutes)).replace("%total_seconds%", String.valueOf(totalSeconds));
    }

    public String getCooldownFormatted(UUID playerUUID, String keyType) {
        return this.getCooldownFormatted(keyType);
    }

    public Set<String> getEnabledKeyTypes() {
        return this.enabledKeyTypes;
    }

    private class Schedule {
        private final String keyType;
        private final ScheduleType type;
        private DayOfWeek dayOfWeek = DayOfWeek.MONDAY;
        private LocalTime time = LocalTime.of(0, 0);
        private LocalDate customDate;
        private String timezone = "server";
        private long lastExecution = 0L;

        public Schedule(KeyAll keyAll, String keyType, ScheduleType type) {
            this.keyType = keyType;
            this.type = type;
        }

        public void setDayOfWeek(DayOfWeek dayOfWeek) {
            this.dayOfWeek = dayOfWeek;
        }

        public void setTime(LocalTime time) {
            this.time = time;
        }

        public void setCustomDate(LocalDate customDate) {
            this.customDate = customDate;
        }

        public void setTimezone(String timezone) {
            this.timezone = timezone;
        }

        private ZoneId getZoneId() {
            if ("server".equalsIgnoreCase(this.timezone)) {
                return ZoneId.systemDefault();
            }
            if ("UTC".equalsIgnoreCase(this.timezone)) {
                return ZoneOffset.UTC;
            }
            try {
                return ZoneId.of(this.timezone);
            }
            catch (Exception e) {
                return ZoneId.systemDefault();
            }
        }

        public ZonedDateTime getNextExecutionTime() {
            ZonedDateTime now = ZonedDateTime.now(this.getZoneId());
            switch (this.type.ordinal()) {
                case 0: {
                    ZonedDateTime weeklyTarget = now.with(this.dayOfWeek).with(this.time);
                    if (weeklyTarget.isBefore(now) || weeklyTarget.equals(now)) {
                        weeklyTarget = weeklyTarget.plusWeeks(1L);
                    }
                    return weeklyTarget;
                }
                case 1: {
                    ZonedDateTime dailyTarget = now.with(this.time);
                    if (dailyTarget.isBefore(now) || dailyTarget.equals(now)) {
                        dailyTarget = dailyTarget.plusDays(1L);
                    }
                    return dailyTarget;
                }
                case 2: {
                    if (this.customDate != null) {
                        ZonedDateTime customTarget = ZonedDateTime.of(this.customDate, this.time, this.getZoneId());
                        if (customTarget.isBefore(now)) {
                            customTarget = customTarget.plusYears(1L);
                        }
                        return customTarget;
                    }
                    return null;
                }
            }
            return null;
        }

        public boolean shouldExecuteNow() {
            boolean shouldExecute;
            long nextTime;
            ZonedDateTime next = this.getNextExecutionTime();
            if (next == null) {
                return false;
            }
            long now = System.currentTimeMillis();
            long diff = Math.abs(now - (nextTime = next.toInstant().toEpochMilli()));
            boolean bl = shouldExecute = diff <= 3000L && nextTime > this.lastExecution;
            if (shouldExecute) {
                this.lastExecution = nextTime;
            }
            return shouldExecute;
        }

        public long getSecondsUntilNext() {
            ZonedDateTime next = this.getNextExecutionTime();
            if (next == null) {
                return -1L;
            }
            long now = System.currentTimeMillis();
            long nextTime = next.toInstant().toEpochMilli();
            return Math.max(0L, (nextTime - now) / 1000L);
        }
    }

    private static enum ScheduleType {
        WEEKLY,
        DAILY,
        CUSTOM,
        INTERVAL;

    }
}

