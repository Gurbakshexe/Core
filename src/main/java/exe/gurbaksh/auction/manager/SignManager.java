package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.gui.AuctionGUI;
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
    private final AuctionHouse plugin;
    private final Map<UUID, SignSession> activeSessions;
    private final Map<UUID, Location> signLocations;

    public SignManager(AuctionHouse plugin) {
        this.plugin = plugin;
        this.activeSessions = new ConcurrentHashMap<UUID, SignSession>();
        this.signLocations = new ConcurrentHashMap<UUID, Location>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openSignEditor(Player player, String[] defaultLines, BiConsumer<Player, String> callback) {
        int i;
        String line;
        UUID uuid = player.getUniqueId();
        this.closeSession(player);
        SignSession session = new SignSession(callback, defaultLines);
        this.activeSessions.put(uuid, session);
        Location signLoc = player.getLocation().getBlock().getLocation();
        Block block = signLoc.getBlock();
        session.oldBlockType = block.getType();
        session.oldBlockData = block.getBlockData();
        block.setType(Material.OAK_SIGN);
        this.signLocations.put(uuid, signLoc);
        String[] lines = new String[4];
        if (defaultLines != null) {
            for (i = 0; i < Math.min(4, defaultLines.length); ++i) {
                line = defaultLines[i];
                lines[i] = line != null ? ColorUtils.color((String)line) : "";
            }
        } else {
            for (i = 0; i < 4; ++i) {
                lines[i] = "";
            }
        }
        if ((line = block.getState()) instanceof Sign) {
            Sign sign = (Sign)line;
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
                    catch (Exception exception) { CoreLog.warn("SignManager", exception); }
                }
            }, null, 2L);
        } else {
            player.sendSignChange(signLoc, lines);
            this.plugin.runLater(() -> {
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
                    catch (Exception exception) { CoreLog.warn("SignManager", exception); }
                }
            }, 2L);
        }
    }

    public void openSignEditor(Player player, String defaultText, BiConsumer<Player, String> callback) {
        String[] lines = new String[]{defaultText != null && !defaultText.isEmpty() ? defaultText : "", "\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191\u2191", "   Item    ", ""};
        this.openSignEditor(player, lines, callback);
    }

    public void openSignEditor(Player player, BiConsumer<Player, String> callback) {
        this.openSignEditor(player, (String[])null, callback);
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
            String strippedCurrent;
            String defaultLine;
            String strippedDefault;
            String currentLine = event.getLine(i);
            if (currentLine == null || currentLine.isEmpty()) continue;
            boolean isDefaultLine = false;
            if (session.defaultLines != null && i < session.defaultLines.length && (strippedDefault = ColorUtils.stripColors((String)((defaultLine = session.defaultLines[i]) != null ? ColorUtils.color(defaultLine) : ""))).equals(strippedCurrent = ColorUtils.stripColors((String)currentLine))) {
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
            if (this.plugin.isFolia()) {
                player.getScheduler().run((Plugin)this.plugin, task -> {
                    if (player.isOnline()) {
                        AuctionGUI.openAuctionHouse(player);
                    }
                }, null);
            } else {
                this.plugin.runGlobal(() -> {
                    if (player.isOnline()) {
                        AuctionGUI.openAuctionHouse(player);
                    }
                });
            }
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

