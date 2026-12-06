package exe.gurbaksh.homes.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.homes.Home;
import exe.gurbaksh.homes.manager.ChatManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class SignManager
implements Listener {
    private final Home plugin;
    private final ChatManager chatManager;
    private final Map<UUID, SignSession> activeSessions;
    private final Map<UUID, Location> signLocations;
    private boolean useSignAPI;
    private List<String> signGuiLines;

    public SignManager(Home plugin, ChatManager chatManager) {
        this.plugin = plugin;
        this.chatManager = chatManager;
        this.activeSessions = new ConcurrentHashMap<UUID, SignSession>();
        this.signLocations = new ConcurrentHashMap<UUID, Location>();
        this.loadConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void loadConfig() {
        this.useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
        this.signGuiLines = this.plugin.getConfig().getStringList("sign-gui");
        while (this.signGuiLines.size() < 4) {
            this.signGuiLines.add("");
        }
    }

    public void openSignEditor(Player player, String[] defaultLines, BiConsumer<Player, String> callback) {
        UUID uuid = player.getUniqueId();
        this.closeSession(player);
        if (!this.useSignAPI) {
            this.chatManager.openChatEditor(player, "Enter the name for your home:", callback);
            return;
        }
        SignSession session = new SignSession(callback, defaultLines);
        this.activeSessions.put(uuid, session);
        Location signLoc = player.getLocation().getBlock().getLocation();
        Block block = signLoc.getBlock();
        session.oldBlockType = block.getType();
        session.oldBlockData = block.getBlockData();
        block.setType(Material.OAK_SIGN);
        this.signLocations.put(uuid, signLoc);
        String[] lines = this.getSignLines(defaultLines);
        BlockState blockState = block.getState();
        if (blockState instanceof Sign) {
            Sign sign = (Sign)blockState;
            for (int i = 0; i < 4; ++i) {
                sign.setLine(i, lines[i]);
            }
            sign.update();
        }
        if (this.plugin.isFolia()) {
            player.sendSignChange(signLoc, lines);
            player.getScheduler().runDelayed((Plugin)this.plugin, scheduledTask -> {
                if (!player.isOnline()) {
                    return;
                }
                Location currentLoc = this.signLocations.get(uuid);
                if (currentLoc == null || currentLoc.getWorld() == null) {
                    return;
                }
                Block currentBlock = currentLoc.getBlock();
                BlockState patt0$temp = currentBlock.getState();
                if (patt0$temp instanceof Sign) {
                    Sign sign = (Sign)patt0$temp;
                    try {
                        player.openSign(sign);
                    }
                    catch (Exception e) {
                        this.chatManager.openChatEditor(player, "Enter the name for your home:", callback);
                    }
                }
            }, null, 2L);
        } else {
            player.sendSignChange(signLoc, lines);
            this.plugin.runGlobalLater(() -> {
                if (!player.isOnline()) {
                    return;
                }
                Location currentLoc = this.signLocations.get(uuid);
                if (currentLoc == null || currentLoc.getWorld() == null) {
                    return;
                }
                Block currentBlock = currentLoc.getBlock();
                BlockState patt0$temp = currentBlock.getState();
                if (patt0$temp instanceof Sign) {
                    Sign sign = (Sign)patt0$temp;
                    try {
                        player.openSign(sign);
                    }
                    catch (Exception e) {
                        this.chatManager.openChatEditor(player, "Enter the name for your home:", callback);
                    }
                }
            }, 2L);
        }
    }

    public void openSignEditor(Player player, String defaultText, BiConsumer<Player, String> callback) {
        String[] lines = this.getSignLines(null);
        if (defaultText != null && !defaultText.isEmpty()) {
            lines[0] = defaultText;
        }
        this.openSignEditor(player, lines, callback);
    }

    public void openSignEditor(Player player, BiConsumer<Player, String> callback) {
        this.openSignEditor(player, (String[])null, callback);
    }

    private String[] getSignLines(String[] defaultLines) {
        String[] lines = new String[4];
        if (defaultLines != null && defaultLines.length >= 4) {
            for (int i = 0; i < 4; ++i) {
                String line = defaultLines[i];
                lines[i] = line != null ? ColorUtils.color(line) : "";
            }
        } else {
            for (int i = 0; i < 4 && i < this.signGuiLines.size(); ++i) {
                String line = this.signGuiLines.get(i);
                lines[i] = line != null ? ColorUtils.color(line) : "";
            }
        }
        return lines;
    }

    public void closeSession(Player player) {
        Block block;
        Location loc;
        UUID uuid = player.getUniqueId();
        SignSession session = this.activeSessions.remove(uuid);
        if (session != null && (loc = this.signLocations.remove(uuid)) != null && loc.getWorld() != null && (block = loc.getBlock()) != null && block.getType() == Material.OAK_SIGN) {
            if (session.oldBlockType != null && session.oldBlockType != Material.AIR) {
                block.setType(session.oldBlockType);
                if (session.oldBlockData != null) {
                    block.setBlockData(session.oldBlockData);
                }
            } else {
                block.setType(Material.AIR);
            }
        }
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        Block block;
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!this.activeSessions.containsKey(uuid)) {
            return;
        }
        SignSession session = this.activeSessions.get(uuid);
        event.setCancelled(true);
        StringBuilder textBuilder = new StringBuilder();
        for (int i = 0; i < event.getLines().length; ++i) {
            String strippedConfig;
            String configLine;
            String strippedCurrent;
            String strippedDefault;
            String defaultLine;
            String currentLine = event.getLine(i);
            if (currentLine == null || currentLine.isEmpty()) continue;
            boolean isDefaultLine = false;
            if (session.defaultLines != null && i < session.defaultLines.length && (defaultLine = session.defaultLines[i]) != null && (strippedDefault = ColorUtils.stripColors((String)ColorUtils.color(defaultLine))).equals(strippedCurrent = ColorUtils.stripColors((String)currentLine))) {
                isDefaultLine = true;
            }
            if (!isDefaultLine && i < this.signGuiLines.size() && (configLine = this.signGuiLines.get(i)) != null && !configLine.isEmpty() && (strippedConfig = ColorUtils.stripColors((String)ColorUtils.color(configLine))).equals(strippedCurrent = ColorUtils.stripColors((String)currentLine))) {
                isDefaultLine = true;
            }
            if (isDefaultLine) continue;
            if (textBuilder.length() > 0) {
                textBuilder.append(" ");
            }
            textBuilder.append(currentLine);
        }
        String input = textBuilder.toString().trim();
        this.activeSessions.remove(uuid);
        Location loc = this.signLocations.remove(uuid);
        if (loc != null && loc.getWorld() != null && (block = loc.getBlock()) != null && block.getType() == Material.OAK_SIGN) {
            if (session.oldBlockType != null && session.oldBlockType != Material.AIR) {
                block.setType(session.oldBlockType);
                if (session.oldBlockData != null) {
                    block.setBlockData(session.oldBlockData);
                }
            } else {
                block.setType(Material.AIR);
            }
        }
        if (input.isEmpty()) {
            return;
        }
        if (session.callback != null) {
            session.callback.accept(player, input);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!this.activeSessions.containsKey(uuid)) {
            return;
        }
        if ((event.getAction() == Action.RIGHT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_BLOCK) && event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.OAK_SIGN) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Location signLoc;
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (this.activeSessions.containsKey(uuid) && (signLoc = this.signLocations.get(uuid)) != null && signLoc.getWorld() != null && event.getBlock().getLocation().equals((Object)signLoc)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.closeSession(event.getPlayer());
    }

    public void reload() {
        this.loadConfig();
    }

    private static class SignSession {
        final BiConsumer<Player, String> callback;
        final String[] defaultLines;
        Material oldBlockType;
        BlockData oldBlockData;

        SignSession(BiConsumer<Player, String> callback, String[] defaultLines) {
            this.callback = callback;
            this.defaultLines = defaultLines;
            this.oldBlockType = Material.AIR;
        }
    }
}

