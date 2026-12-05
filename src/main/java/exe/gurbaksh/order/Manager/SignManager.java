package exe.gurbaksh.order.Manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.order.Order;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

public class SignManager
implements Listener {
    private final Order plugin;
    private final Map<UUID, SignSession> activeSessions;
    private final Map<UUID, Location> signLocations;
    private boolean useSignAPI;
    private List<String> signLayoutItem;
    private List<String> signLayoutAmount;
    private List<String> signLayoutPrice;

    public SignManager(Order plugin) {
        this.plugin = plugin;
        this.activeSessions = new HashMap<UUID, SignSession>();
        this.signLocations = new HashMap<UUID, Location>();
        this.reloadConfig();
        plugin.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
    }

    public void reloadConfig() {
        this.useSignAPI = this.plugin.getConfig().getBoolean("chat-input.SignAPI", true);
        this.signLayoutItem = this.plugin.getConfig().getStringList("sign-gui.item");
        this.signLayoutAmount = this.plugin.getConfig().getStringList("sign-gui.amount");
        this.signLayoutPrice = this.plugin.getConfig().getStringList("sign-gui.price");
        while (this.signLayoutItem.size() < 4) {
            this.signLayoutItem.add("");
        }
        while (this.signLayoutAmount.size() < 4) {
            this.signLayoutAmount.add("");
        }
        while (this.signLayoutPrice.size() < 4) {
            this.signLayoutPrice.add("");
        }
    }

    public void openSignEditor(Player player, String type, String defaultText, BiConsumer<Player, String> callback) {
        List<String> layout = this.getLayoutByType(type);
        String[] lines = this.getSignLines(layout, defaultText);
        this.openSignEditor(player, lines, callback);
    }

    public void openSignEditor(Player player, String type, BiConsumer<Player, String> callback) {
        this.openSignEditor(player, type, null, callback);
    }

    public void openSignEditor(Player player, String[] defaultLines, BiConsumer<Player, String> callback) {
        if (!this.useSignAPI) {
            if (callback != null) {
                callback.accept(player, null);
            }
            return;
        }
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
        BlockState blockState = block.getState();
        if (blockState instanceof Sign) {
            String[] stringArray;
            Sign sign = (Sign)blockState;
            if (defaultLines != null) {
                stringArray = defaultLines;
            } else {
                String[] stringArray2 = new String[4];
                stringArray2[0] = "";
                stringArray2[1] = "";
                stringArray2[2] = "";
                stringArray = stringArray2;
                stringArray2[3] = "";
            }
            String[] lines = stringArray;
            for (int i = 0; i < Math.min(4, lines.length); ++i) {
                String line = lines[i];
                if (line != null) {
                    sign.setLine(i, ColorUtils.color(line));
                    continue;
                }
                sign.setLine(i, "");
            }
            sign.update();
        }
        if (this.plugin.isFolia()) {
            player.getScheduler().run((Plugin)this.plugin, task -> {
                Block currentBlock;
                BlockState patt0$temp;
                Location currentLoc;
                if (player.isOnline() && (currentLoc = this.signLocations.get(uuid)) != null && currentLoc.isWorldLoaded() && (patt0$temp = (currentBlock = currentLoc.getBlock()).getState()) instanceof Sign) {
                    Sign sign = (Sign)patt0$temp;
                    player.openSign(sign);
                }
            }, null);
        } else {
            Bukkit.getScheduler().runTask((Plugin)this.plugin, () -> {
                Block currentBlock;
                BlockState patt0$temp;
                Location currentLoc;
                if (player.isOnline() && (currentLoc = this.signLocations.get(uuid)) != null && currentLoc.isWorldLoaded() && (patt0$temp = (currentBlock = currentLoc.getBlock()).getState()) instanceof Sign) {
                    Sign sign = (Sign)patt0$temp;
                    player.openSign(sign);
                }
            });
        }
    }

    private List<String> getLayoutByType(String type) {
        if (type == null) {
            return this.signLayoutItem;
        }
        switch (type.toLowerCase()) {
            case "amount": {
                return this.signLayoutAmount;
            }
            case "price": {
                return this.signLayoutPrice;
            }
        }
        return this.signLayoutItem;
    }

    private String[] getSignLines(List<String> layout, String defaultText) {
        int i;
        String[] lines = new String[4];
        for (i = 0; i < 4 && i < layout.size(); ++i) {
            String line = layout.get(i);
            lines[i] = line != null && !line.isEmpty() ? line : "";
        }
        if (defaultText != null && !defaultText.isEmpty()) {
            for (i = 0; i < 4; ++i) {
                if (lines[i] != null && !lines[i].isEmpty() && !lines[i].equals("")) continue;
                lines[i] = defaultText;
                break;
            }
        }
        return lines;
    }

    public void closeSession(Player player) {
        Block block;
        Location loc;
        UUID uuid = player.getUniqueId();
        SignSession session = this.activeSessions.remove(uuid);
        if (session != null && (loc = this.signLocations.remove(uuid)) != null && loc.isWorldLoaded() && (block = loc.getBlock()) != null && block.getType() == Material.OAK_SIGN) {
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
            String defaultLine;
            String currentLine = event.getLine(i);
            if (currentLine == null || currentLine.isEmpty()) continue;
            boolean isDefaultLine = false;
            if (session.defaultLines != null && i < session.defaultLines.length && (defaultLine = session.defaultLines[i]) != null && (defaultLine.equals(currentLine) || ColorUtils.color(defaultLine).equals(currentLine))) {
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
        if (loc != null && loc.isWorldLoaded() && (block = loc.getBlock()) != null) {
            if (session.oldBlockType != null && session.oldBlockType != Material.AIR) {
                block.setType(session.oldBlockType);
                if (session.oldBlockData != null) {
                    block.setBlockData(session.oldBlockData);
                }
            } else {
                block.setType(Material.AIR);
            }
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
        if (this.activeSessions.containsKey(uuid) && (signLoc = this.signLocations.get(uuid)) != null && signLoc.isWorldLoaded() && event.getBlock().getLocation().equals((Object)signLoc)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.closeSession(event.getPlayer());
    }

    public boolean isUseSignAPI() {
        return this.useSignAPI;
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

