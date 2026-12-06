package exe.gurbaksh.bounty.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.bounty.Bounty;
import exe.gurbaksh.bounty.utils.MessageUtils;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import org.bukkit.Bukkit;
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
import org.bukkit.entity.Entity;
import exe.gurbaksh.core.Sched;

public class SignManager
implements Listener {
    private final Bounty plugin;
    private final Map<UUID, SignSession> activeSessions;
    private final Map<UUID, Location> signLocations;

    public SignManager(Bounty plugin) {
        this.plugin = plugin;
        this.activeSessions = new ConcurrentHashMap<UUID, SignSession>();
        this.signLocations = new ConcurrentHashMap<UUID, Location>();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void openSignEditor(Player player, BiConsumer<Player, String> callback) {
        Object line;
        UUID uuid = player.getUniqueId();
        this.closeSession(player);
        SignSession session = new SignSession(callback);
        this.activeSessions.put(uuid, session);
        Location signLoc = player.getLocation().getBlock().getLocation();
        Block block = signLoc.getBlock();
        session.oldBlockType = block.getType();
        session.oldBlockData = block.getBlockData();
        block.setType(Material.OAK_SIGN);
        this.signLocations.put(uuid, signLoc);
        List signLines = this.plugin.getConfig().getStringList("sign-gui");
        String[] lines = new String[4];
        for (int i = 0; i < 4 && i < signLines.size(); ++i) {
            line = (String)signLines.get(i);
            lines[i] = line != null ? ColorUtils.color((String)line) : "";
        }
        line = block.getState();
        if (line instanceof Sign) {
            Sign sign = (Sign)line;
            for (int i = 0; i < 4; ++i) {
                sign.setLine(i, lines[i]);
            }
            sign.update();
        }
        player.sendSignChange(signLoc, lines);
        try {
            if (player.getScheduler() != null) {
                player.getScheduler().run((Plugin)this.plugin, scheduledTask -> {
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
                }, null);
            } else {
                Sched.entityLater((Plugin)this.plugin, (Entity)player, () -> {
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
        catch (Exception e) {
            try {
                Block currentBlock;
                BlockState blockState;
                Location currentLoc = this.signLocations.get(uuid);
                if (currentLoc != null && currentLoc.getWorld() != null && (blockState = (currentBlock = currentLoc.getBlock()).getState()) instanceof Sign) {
                    Sign sign = (Sign)blockState;
                    player.openSign(sign);
                }
            }
            catch (Exception exception) { CoreLog.warn("SignManager", exception); }
        }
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
        String input = event.getLine(0);
        if (input == null || input.isEmpty()) {
            input = event.getLine(1);
        }
        if (input == null || input.isEmpty()) {
            this.closeSession(player);
            return;
        }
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
        if (session.callback != null && !input.isEmpty()) {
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
        Material oldBlockType;
        BlockData oldBlockData;

        SignSession(BiConsumer<Player, String> callback) {
            this.callback = callback;
            this.oldBlockType = Material.AIR;
        }
    }
}

