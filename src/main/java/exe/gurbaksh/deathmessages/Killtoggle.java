package exe.gurbaksh.deathmessages;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Killtoggle
extends FeatureModule
implements Listener,
TabCompleter {
    private FileConfiguration config;
    private FileConfiguration playerData;
    private FileConfiguration webhookConfig;
    private File configFile;
    private File playerDataFile;
    private File webhookFile;
    private volatile boolean deathMessagesEnabled = true;
    private final ReentrantReadWriteLock configLock = new ReentrantReadWriteLock();
    private final ReentrantReadWriteLock playerDataLock = new ReentrantReadWriteLock();
    private final ReentrantReadWriteLock webhookLock = new ReentrantReadWriteLock();
    private final DecimalFormat heartFormat = new DecimalFormat("0.0");
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private boolean placeholderApiEnabled = false;

    @Override
    public void onEnable() {
        if (!this.getDataFolder().exists()) {
            this.getDataFolder().mkdirs();
        }
        this.loadConfig();
        this.loadPlayerData();
        this.loadWebhookConfig();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        if (this.getCommand("deathmessages") != null) {
            this.getCommand("deathmessages").setTabCompleter((TabCompleter)this);
        }
        this.registerPlaceholderAPI();
    }

    private void registerPlaceholderAPI() {
        if (CoreBridge.getPlugin(Bukkit.getPluginManager(), "PlaceholderAPI") != null) {
            this.placeholderApiEnabled = true;
            new DeathMessagesPlaceholderExpansion(this).register();
        } else {
            this.placeholderApiEnabled = false;
        }
    }

    public boolean getPlayerToggleStatusPublic(UUID uuid) {
        return this.getPlayerToggleStatus(uuid);
    }

    @Override
    public void onDisable() {
        this.saveConfig();
        this.savePlayerData();
        this.saveWebhookConfig();
    }

    private void loadConfig() {
        this.configLock.writeLock().lock();
        try {
            this.configFile = new File(this.getDataFolder(), "config.yml");
            if (!this.configFile.exists()) {
                this.saveDefaultConfig();
            }
            this.reloadConfig();
            this.deathMessagesEnabled = this.config.getBoolean("death-messages-enabled", true);
        }
        finally {
            this.configLock.writeLock().unlock();
        }
    }

    private void loadPlayerData() {
        this.playerDataLock.writeLock().lock();
        try {
            this.playerDataFile = new File(this.getDataFolder(), "Data/playerdata.yml");
            if (!this.playerDataFile.exists()) {
                try {
                    this.playerDataFile.createNewFile();
                }
                catch (IOException iOException) { CoreLog.warn("Killtoggle", iOException); }
            }
            this.playerData = YamlConfiguration.loadConfiguration((File)this.playerDataFile);
        }
        finally {
            this.playerDataLock.writeLock().unlock();
        }
    }

    private void loadWebhookConfig() {
        this.webhookLock.writeLock().lock();
        try {
            this.webhookFile = new File(this.getDataFolder(), "webhook.yml");
            if (!this.webhookFile.exists()) {
                this.saveResource("webhook.yml", false);
            }
            this.webhookConfig = YamlConfiguration.loadConfiguration((File)this.webhookFile);
        }
        catch (Exception exception) { CoreLog.warn("Killtoggle", exception); }
        finally {
            this.webhookLock.writeLock().unlock();
        }
    }

    private void saveWebhookConfig() {
        this.webhookLock.writeLock().lock();
        try {
            if (this.webhookConfig != null && this.webhookFile != null) {
                this.webhookConfig.save(this.webhookFile);
                this.getLogger().info("Saved webhook.yml");
            }
        }
        catch (IOException iOException) { CoreLog.warn("Killtoggle", iOException); }
        finally {
            this.webhookLock.writeLock().unlock();
        }
    }

    private void savePlayerData() {
        this.playerDataLock.writeLock().lock();
        try {
            if (this.playerData != null && this.playerDataFile != null) {
                this.playerData.save(this.playerDataFile);
            }
        }
        catch (IOException iOException) { CoreLog.warn("Killtoggle", iOException); }
        finally {
            this.playerDataLock.writeLock().unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private boolean getPlayerToggleStatus(UUID uuid) {
        this.playerDataLock.readLock().lock();
        try {
            String path = uuid.toString() + ".status";
            boolean bl = this.playerData.getBoolean(path, true);
            return bl;
        }
        finally {
            this.playerDataLock.readLock().unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void setPlayerToggleStatus(UUID uuid, boolean status) {
        this.playerDataLock.writeLock().lock();
        try {
            String path = uuid.toString() + ".status";
            this.playerData.set(path, (Object)status);
            this.savePlayerData();
        }
        finally {
            this.playerDataLock.writeLock().unlock();
        }
    }

    @Override
    public void saveConfig() {
        this.configLock.writeLock().lock();
        try {
            if (this.config != null && this.configFile != null) {
                this.config.save(this.configFile);
            }
        }
        catch (IOException iOException) { CoreLog.warn("Killtoggle", iOException); }
        finally {
            this.configLock.writeLock().unlock();
        }
    }

    @Override
    public void reloadConfig() {
        this.configLock.writeLock().lock();
        try {
            if (this.configFile == null) {
                this.configFile = new File(this.getDataFolder(), "config.yml");
            }
            this.config = YamlConfiguration.loadConfiguration((File)this.configFile);
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration((Reader)new InputStreamReader(this.getResource("config.yml"), StandardCharsets.UTF_8));
            this.config.setDefaults((Configuration)defaultConfig);
        }
        finally {
            this.configLock.writeLock().unlock();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void sendDiscordWebhook(String killer, String victim, ItemStack item, Double hearts, String cause, boolean isKill) {
        this.webhookLock.readLock().lock();
        try {
            List<String> descriptionLines;
            String title;
            int color;
            boolean enabled = this.webhookConfig.getBoolean("enabled", false);
            if (!enabled) {
                return;
            }
            String urlString = this.webhookConfig.getString("url", "");
            if (urlString.isEmpty() || urlString.equals("discord webhook here")) {
                return;
            }
            if (isKill && !this.webhookConfig.getBoolean("events.player-killed", true)) {
                return;
            }
            if (!isKill && !this.webhookConfig.getBoolean("events.player-death", true)) {
                return;
            }
            String username = this.webhookConfig.getString("username", "DeathMessages");
            String avatarUrl = this.webhookConfig.getString("avatar-url", "");
            if (isKill) {
                color = this.webhookConfig.getInt("messages.killed-color", 5814783);
                title = this.webhookConfig.getString("messages.embed-title-killed", "\u2694\ufe0f Player %killer% killed %victim%");
                title = title.replace("%killer%", killer).replace("%victim%", victim);
                descriptionLines = this.webhookConfig.getStringList("messages.webhook-killed");
            } else {
                color = this.webhookConfig.getInt("messages.death-color", 0xFFAA00);
                title = this.webhookConfig.getString("messages.embed-title-death", "\ud83d\udc80 Player %victim% died");
                title = title.replace("%victim%", victim);
                descriptionLines = this.webhookConfig.getStringList("messages.webhook-death");
            }
            String currentTime = this.timeFormat.format(new Date());
            StringBuilder description = new StringBuilder();
            for (String line : descriptionLines) {
                String processedLine = line.replace("%killer%", killer != null ? killer : "Unknown").replace("%victim%", victim != null ? victim : "Unknown").replace("%item%", this.getItemName(item)).replace("%hearts%", hearts != null ? this.heartFormat.format(hearts) : "?").replace("%cause%", cause != null ? cause : "Unknown").replace("%time%", currentTime);
                description.append(processedLine).append("\n");
            }
            String json = this.buildWebhookJson(username, avatarUrl, title, description.toString(), color);
            this.sendHttpRequest(urlString, json);
        }
        finally {
            this.webhookLock.readLock().unlock();
        }
    }

    private String getItemName(ItemStack item) {
        if (item == null) {
            return "Hand";
        }
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        if (item.getType() != null) {
            Object itemName = item.getType().toString().toLowerCase().replace("_", " ");
            itemName = ((String)itemName).substring(0, 1).toUpperCase() + ((String)itemName).substring(1);
            return (java.lang.String)itemName;
        }
        return "Unknown";
    }

    private String buildWebhookJson(String username, String avatarUrl, String title, String description, int color) {
        Object json = "{\n";
        json = (String)json + "  \"username\": \"" + this.escapeJson(username) + "\",\n";
        if (avatarUrl != null && !avatarUrl.isEmpty()) {
            json = (String)json + "  \"avatar_url\": \"" + this.escapeJson(avatarUrl) + "\",\n";
        }
        json = (String)json + "  \"embeds\": [\n";
        json = (String)json + "    {\n";
        json = (String)json + "      \"title\": \"" + this.escapeJson(title) + "\",\n";
        json = (String)json + "      \"description\": \"" + this.escapeJson(description) + "\",\n";
        json = (String)json + "      \"color\": " + color + ",\n";
        json = (String)json + "      \"footer\": {\n";
        json = (String)json + "        \"text\": \"DeathMessages Plugin\"\n";
        json = (String)json + "      },\n";
        json = (String)json + "      \"timestamp\": \"" + new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").format(new Date()) + "\"\n";
        json = (String)json + "    }\n";
        json = (String)json + "  ]\n";
        json = (String)json + "}";
        return (java.lang.String)json;
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private void sendHttpRequest(String urlString, String json) {
        Bukkit.getAsyncScheduler().runNow((Plugin)this, task -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(urlString);
                connection = (HttpURLConnection)url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("User-Agent", "DeathMessages-Plugin");
                connection.setDoOutput(true);
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                try (OutputStream os = connection.getOutputStream();){
                    byte[] input = json.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }
                int responseCode = connection.getResponseCode();
                if (responseCode >= 400) {
                } else if (responseCode == 204) {
                    // empty if block
                }
            }
            catch (Exception exception) { CoreLog.warn("Killtoggle", exception); }
            finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private String replacePlaceholders(String message, Player player, ItemStack item, Double hearts) {
        if (player == null || message == null) {
            return message;
        }
        boolean status = this.getPlayerToggleStatus(player.getUniqueId());
        String visibleStatus = status ? "true" : "false";
        message = message.replace("%deathmessages_visible%", visibleStatus);
        if (item != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            message = message.replace("%item%", item.getItemMeta().getDisplayName());
        } else if (item != null && item.getType() != null) {
            Object itemName = item.getType().toString().toLowerCase().replace("_", " ");
            itemName = ((String)itemName).substring(0, 1).toUpperCase() + ((String)itemName).substring(1);
            message = message.replace("%item%", (CharSequence)itemName);
        } else {
            message = message.replace("%item%", "unknown item");
        }
        if (hearts != null) {
            String heartsFormatted = this.heartFormat.format(hearts);
            message = message.replace("%hearts%", heartsFormatted);
        } else {
            message = message.replace("%hearts%", "?");
        }
        return message;
    }

    private String getDeathCauseKey(Player victim, Player killer) {
        if (victim.getLastDamageCause() == null) {
            return killer != null ? "killed" : "died";
        }
        EntityDamageEvent.DamageCause cause = victim.getLastDamageCause().getCause();
        if (killer == null) {
            switch (cause) {
                case VOID: {
                    return "void";
                }
                case DROWNING: {
                    return "drown";
                }
                case LAVA: 
                case FIRE: 
                case FIRE_TICK: {
                    return "lava";
                }
                case FALL: {
                    return "fall";
                }
                case SUFFOCATION: {
                    return "suffocate";
                }
                case STARVATION: {
                    return "starve";
                }
                case POISON: 
                case MAGIC: {
                    return "magic_death";
                }
                case WITHER: {
                    return "wither";
                }
                case DRAGON_BREATH: {
                    return "dragon";
                }
                case CONTACT: {
                    return "cactus";
                }
                case LIGHTNING: {
                    return "lightning";
                }
                case SUICIDE: {
                    return "suicide";
                }
            }
            return "died";
        }
        switch (cause) {
            case VOID: {
                return "void_player";
            }
            case PROJECTILE: {
                return "shoot";
            }
            case DROWNING: {
                return "drown_player";
            }
            case LAVA: 
            case FIRE: 
            case FIRE_TICK: {
                return "lava_player";
            }
            case FALL: {
                return "fall_player";
            }
            case POISON: 
            case MAGIC: {
                return "magic";
            }
            case WITHER: {
                return "wither_player";
            }
            case DRAGON_BREATH: {
                return "dragon_player";
            }
            case ENTITY_ATTACK: 
            case ENTITY_SWEEP_ATTACK: {
                ItemStack weapon = killer.getInventory().getItemInMainHand();
                if (weapon != null && !weapon.getType().isAir() && (weapon.getType().name().contains("SWORD") || weapon.getType().name().contains("AXE"))) {
                    return "item_kill";
                }
                return "killed";
            }
            case BLOCK_EXPLOSION: 
            case ENTITY_EXPLOSION: {
                return "explosion_player";
            }
            case THORNS: {
                return "thorns";
            }
        }
        return "killed";
    }

    private Double getAttackerHearts(Player attacker) {
        if (attacker == null) {
            return null;
        }
        double health = attacker.getHealth();
        double hearts = health / 2.0;
        return hearts;
    }

    private ItemStack getAttackerItem(Player attacker) {
        if (attacker == null) {
            return null;
        }
        ItemStack item = attacker.getInventory().getItemInMainHand();
        if (item == null || item.getType().isAir()) {
            return null;
        }
        return item;
    }

    private String getReadableCause(Player victim) {
        if (victim.getLastDamageCause() == null) {
            return "Unknown";
        }
        EntityDamageEvent.DamageCause cause = victim.getLastDamageCause().getCause();
        switch (cause) {
            case VOID: {
                return "Void";
            }
            case DROWNING: {
                return "Drowning";
            }
            case LAVA: {
                return "Lava";
            }
            case FIRE: {
                return "Fire";
            }
            case FALL: {
                return "Fall damage";
            }
            case SUFFOCATION: {
                return "Suffocation";
            }
            case STARVATION: {
                return "Starvation";
            }
            case POISON: {
                return "Poison";
            }
            case MAGIC: {
                return "Magic";
            }
            case WITHER: {
                return "Wither";
            }
            case DRAGON_BREATH: {
                return "Dragon Breath";
            }
            case CONTACT: {
                return "Cactus";
            }
            case LIGHTNING: {
                return "Lightning";
            }
            case SUICIDE: {
                return "Suicide";
            }
            case ENTITY_ATTACK: {
                return "Entity attack";
            }
            case PROJECTILE: {
                return "Projectile";
            }
            case BLOCK_EXPLOSION: {
                return "Explosion";
            }
            case ENTITY_EXPLOSION: {
                return "Explosion";
            }
        }
        return cause.toString();
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        event.setDeathMessage(null);
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        String deathKey = this.getDeathCauseKey(victim, killer);
        ItemStack item = this.getAttackerItem(killer);
        Double hearts = this.getAttackerHearts(killer);
        String readableCause = this.getReadableCause(victim);
        if (killer != null) {
            this.sendDiscordWebhook(killer.getName(), victim.getName(), item, hearts, readableCause, true);
        } else {
            this.sendDiscordWebhook(null, victim.getName(), null, null, readableCause, false);
        }
        if (!this.deathMessagesEnabled) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean status = this.getPlayerToggleStatus(player.getUniqueId());
            if (!status) continue;
            String message = this.getMessage(deathKey);
            if (message.equals("Message not found: " + deathKey)) {
                message = killer != null ? this.getMessage("killed") : this.getMessage("died");
            }
            message = message.replace("%victim%", victim.getName()).replace("%attacker%", killer != null ? killer.getName() : "");
            message = this.replacePlaceholders(message, player, item, hearts);
            String coloredMessage = ColorUtils.color(message);
            player.sendMessage(coloredMessage);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private String getMessage(String key) {
        this.configLock.readLock().lock();
        try {
            String message;
            String string = message = this.config.getString("messages." + key, "Message not found: " + key);
            return string;
        }
        finally {
            this.configLock.readLock().unlock();
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                Player player = (Player)sender;
                boolean status = this.getPlayerToggleStatus(player.getUniqueId());
                String msg = status ? this.getMessage("current-enabled") : this.getMessage("current-disabled");
                msg = this.replacePlaceholders(msg, player, null, null);
                player.sendMessage(ColorUtils.color(msg));
            } else {
                sender.sendMessage(ColorUtils.color(this.getMessage("only-players")));
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("deathmessages.admin")) {
                sender.sendMessage(ColorUtils.color(this.getMessage("no-permission")));
                return true;
            }
            if (sender instanceof Player) {
                Player player = (Player)sender;
                player.getScheduler().run((Plugin)this, task -> this.reloadAndUpdateConfig(sender), null);
            } else {
                this.reloadAndUpdateConfig(sender);
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("toggle")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ColorUtils.color(this.getMessage("only-players")));
                return true;
            }
            Player player = (Player)sender;
            if (!player.hasPermission("deathmessages.toggle")) {
                player.sendMessage(ColorUtils.color(this.getMessage("no-permission")));
                return true;
            }
            player.getScheduler().run((Plugin)this, task -> {
                boolean currentStatus = this.getPlayerToggleStatus(player.getUniqueId());
                boolean newStatus = !currentStatus;
                this.setPlayerToggleStatus(player.getUniqueId(), newStatus);
                String msg = newStatus ? this.getMessage("toggle-enabled") : this.getMessage("toggle-disabled");
                msg = this.replacePlaceholders(msg, player, null, null);
                player.sendMessage(ColorUtils.color(msg));
            }, null);
            return true;
        }
        return true;
    }

    private void reloadAndUpdateConfig(CommandSender sender) {
        this.reloadConfig();
        this.configLock.writeLock().lock();
        try {
            this.deathMessagesEnabled = this.config.getBoolean("death-messages-enabled", true);
        }
        finally {
            this.configLock.writeLock().unlock();
        }
        this.webhookLock.writeLock().lock();
        try {
            if (this.webhookFile != null && this.webhookFile.exists()) {
                this.webhookConfig = YamlConfiguration.loadConfiguration((File)this.webhookFile);
            }
        }
        catch (Exception exception) { CoreLog.warn("Killtoggle", exception); }
        finally {
            this.webhookLock.writeLock().unlock();
        }
        String BRIGHT_CYAN = "\u001b[96m";
        String BRIGHT_RED = "\u001b[91m";
        String RESET = "\u001b[0m";
        this.getLogger().info("\u001b[96mReloading configuration...\u001b[0m");
        this.getLogger().info("\u001b[91m\u2560 Reloaded config.yml!\u001b[0m");
        this.getLogger().info("\u001b[96m\u255a Reloaded webhook.yml!\u001b[0m");
        this.getLogger().info("\u001b[96m\u255a Successful reload!\u001b[0m");
        if (sender instanceof Player) {
            Player player = (Player)sender;
            String msg = this.getMessage("reload-success");
            msg = this.replacePlaceholders(msg, player, null, null);
            sender.sendMessage(ColorUtils.color(msg));
        } else {
            sender.sendMessage(ColorUtils.color(this.getMessage("reload-success")));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            if (sender.hasPermission("deathmessages.toggle") && "toggle".startsWith(args[0].toLowerCase())) {
                completions.add("toggle");
            }
            if (sender.hasPermission("deathmessages.admin") && "reload".startsWith(args[0].toLowerCase())) {
                completions.add("reload");
            }
        }
        return completions;
    }

    private static class DeathMessagesPlaceholderExpansion
    extends PlaceholderExpansion {
        private final Killtoggle plugin;

        public DeathMessagesPlaceholderExpansion(Killtoggle plugin) {
            this.plugin = plugin;
        }

        @NotNull
        public String getIdentifier() {
            return "deathmessages";
        }

        @NotNull
        public String getAuthor() {
            return "EliVB";
        }

        @NotNull
        public String getVersion() {
            return this.plugin.getDescription().getVersion();
        }

        public boolean persist() {
            return true;
        }

        @Nullable
        public String onPlaceholderRequest(Player player, @NotNull String params) {
            if (player == null) {
                return "";
            }
            if (params.equalsIgnoreCase("visible")) {
                boolean status = this.plugin.getPlayerToggleStatusPublic(player.getUniqueId());
                return status ? "true" : "false";
            }
            return null;
        }
    }
}

