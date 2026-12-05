package exe.gurbaksh.tpa;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.tpa.Manager.ConfigManager;
import exe.gurbaksh.tpa.Manager.DataManager;
import exe.gurbaksh.tpa.Manager.GUIManager;
import exe.gurbaksh.tpa.Manager.GUIToggleManager;
import exe.gurbaksh.tpa.Manager.LanguageManager;
import exe.gurbaksh.tpa.Manager.SoundManager;
import exe.gurbaksh.tpa.Manager.TPARequest;
import exe.gurbaksh.tpa.Manager.TPAutoManager;
import exe.gurbaksh.tpa.gui.TPAAcceptGUI;
import exe.gurbaksh.tpa.gui.TPAHereAcceptGUI;
import exe.gurbaksh.tpa.gui.TPAHereSendGUI;
import exe.gurbaksh.tpa.gui.TPASendGUI;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Content;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class TPA
extends FeatureModule
implements Listener {
    private HashMap<UUID, TPARequest> pendingRequests;
    private HashMap<UUID, Long> cooldowns;
    private HashSet<UUID> disabledPlayers;
    private HashSet<UUID> disabledTpaherePlayers;
    private HashMap<UUID, Location> teleportLocations;
    private HashMap<UUID, ScheduledTask> teleportTasks;
    private HashMap<UUID, ScheduledTask> timeoutTasks;
    private ConfigManager configManager;
    private LanguageManager languageManager;
    private GUIManager guiManager;
    private SoundManager soundManager;
    private DataManager dataManager;
    private GUIToggleManager guiToggleManager;
    private TPAutoManager tpaAutoManager;

    @Override
    public void onEnable() {
        this.pendingRequests = new HashMap();
        this.cooldowns = new HashMap();
        this.disabledPlayers = new HashSet();
        this.disabledTpaherePlayers = new HashSet();
        this.teleportLocations = new HashMap();
        this.teleportTasks = new HashMap();
        this.timeoutTasks = new HashMap();
        if (!this.getDataFolder().exists()) {
            this.getDataFolder().mkdirs();
        }
        this.configManager = new ConfigManager(this);
        this.languageManager = new LanguageManager(this);
        this.guiManager = new GUIManager(this);
        this.soundManager = new SoundManager(this);
        this.dataManager = new DataManager(this);
        this.guiToggleManager = new GUIToggleManager(this);
        this.tpaAutoManager = new TPAutoManager(this);
        this.configManager.loadConfig();
        this.languageManager.loadMessages();
        this.guiManager.loadGUIConfigs();
        this.soundManager.loadSounds();
        this.dataManager.loadToggleStatus(this.disabledPlayers, this.disabledTpaherePlayers);
        this.guiToggleManager.loadGuiModes();
        this.tpaAutoManager.loadAutoAcceptStatus();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
    }

    @Override
    public void onDisable() {
        for (UUID playerId : this.disabledPlayers) {
            this.dataManager.updateTPAStatus(playerId, true);
        }
        for (UUID playerId : this.disabledTpaherePlayers) {
            this.dataManager.updateTPAHereStatus(playerId, true);
        }
        for (UUID playerId : this.guiToggleManager.getGuiModePlayers()) {
            this.dataManager.updateGuiModeStatus(playerId, true, false);
        }
        for (UUID playerId : this.guiToggleManager.getGuiModeTpaHerePlayers()) {
            this.dataManager.updateGuiModeStatus(playerId, false, true);
        }
        for (UUID playerId : this.tpaAutoManager.getAutoAcceptPlayers()) {
            this.dataManager.updateAutoAcceptStatus(playerId, true);
        }
        for (ScheduledTask task : this.teleportTasks.values()) {
            if (task == null || task.isCancelled()) continue;
            task.cancel();
        }
        for (ScheduledTask task : this.timeoutTasks.values()) {
            if (task == null || task.isCancelled()) continue;
            task.cancel();
        }
        this.pendingRequests.clear();
        this.cooldowns.clear();
        this.disabledPlayers.clear();
        this.disabledTpaherePlayers.clear();
        this.teleportLocations.clear();
        this.teleportTasks.clear();
        this.timeoutTasks.clear();
        this.dataManager.closeConnection();
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        ScheduledTask teleportTask;
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        boolean tpaDisabled = this.disabledPlayers.contains(playerId);
        boolean tpahereDisabled = this.disabledTpaherePlayers.contains(playerId);
        this.dataManager.saveToggleStatus(playerId, tpaDisabled, tpahereDisabled);
        boolean tpaGui = this.guiToggleManager.isGuiModeEnabled(player, false);
        boolean tpahereGui = this.guiToggleManager.isGuiModeEnabled(player, true);
        this.dataManager.updateGuiModeStatus(playerId, tpaGui, tpahereGui);
        boolean auto = this.tpaAutoManager.isAutoAcceptEnabled(player);
        this.dataManager.updateAutoAcceptStatus(playerId, auto);
        this.pendingRequests.values().removeIf(request -> request.getSender().equals(playerId) || request.getTarget().equals(playerId));
        ScheduledTask timeoutTask = this.timeoutTasks.remove(playerId);
        if (timeoutTask != null && !timeoutTask.isCancelled()) {
            timeoutTask.cancel();
        }
        if ((teleportTask = this.teleportTasks.remove(playerId)) != null && !teleportTask.isCancelled()) {
            teleportTask.cancel();
        }
        this.teleportLocations.remove(playerId);
        this.guiToggleManager.removePlayer(playerId);
        this.tpaAutoManager.removePlayer(playerId);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("tpa")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            if (args.length != 1) {
                this.sendUsage(sender);
                return true;
            }
            this.handleTPARequest((Player)sender, args[0], false);
            return true;
        }
        if (cmd.equals("tpahere")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            if (args.length != 1) {
                this.sendUsage(sender);
                return true;
            }
            this.handleTPARequest((Player)sender, args[0], true);
            return true;
        }
        if (cmd.equals("tpaccept")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAAccept((Player)sender);
            return true;
        }
        if (cmd.equals("tpadeny")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPADeny((Player)sender);
            return true;
        }
        if (cmd.equals("tpacancel")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPACancel((Player)sender);
            return true;
        }
        if (cmd.equals("tpatoggle")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAToggle((Player)sender);
            return true;
        }
        if (cmd.equals("tpaheretoggle")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAHereToggle((Player)sender);
            return true;
        }
        if (cmd.equals("tpareload")) {
            if (sender.hasPermission("tpa.admin")) {
                this.reloadConfigs();
                if (sender instanceof Player) {
                    this.soundManager.playReloadSound((Player)sender);
                }
                this.sendActionBarIfPossible(sender, this.languageManager.getActionBar("reload-success"));
                sender.sendMessage(this.languageManager.getMessage("reload-success"));
            } else {
                sender.sendMessage(this.languageManager.getMessage("no-permission"));
                this.sendUsage(sender);
            }
            return true;
        }
        if (cmd.equals("tpagui")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAGUIToggle((Player)sender, false);
            return true;
        }
        if (cmd.equals("tpaheregui")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAGUIToggle((Player)sender, true);
            return true;
        }
        if (cmd.equals("tpauto")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.languageManager.getMessage("player-only"));
                return true;
            }
            this.handleTPAuto((Player)sender);
            return true;
        }
        this.sendUsage(sender);
        return true;
    }

    private void sendUsage(CommandSender sender) {
        String adminUsage;
        String usage = this.languageManager.getCommandUsage();
        if (usage != null) {
            sender.sendMessage(usage);
        }
        if (sender.hasPermission("tpa.admin") && (adminUsage = this.languageManager.getAdminCommandUsage()) != null) {
            sender.sendMessage(adminUsage);
        }
    }

    private void sendClickableRequestMessage(Player target, Player sender, boolean isTpaHere) {
        String messageKey = isTpaHere ? "tpahere-received-clickable" : "tpa-received-clickable";
        String message = this.languageManager.getMessageWithoutPrefix(messageKey).replace("%player%", sender.getName());
        TextComponent mainComponent = new TextComponent(ColorUtils.color(message));
        String acceptText = this.languageManager.getMessageWithoutPrefix("clickable-accept");
        String acceptHover = this.languageManager.getMessageWithoutPrefix("clickable-accept-hover");
        TextComponent acceptComponent = new TextComponent(acceptText);
        acceptComponent.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept"));
        acceptComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Content[]{new Text(acceptHover)}));
        String denyText = this.languageManager.getMessageWithoutPrefix("clickable-deny");
        String denyHover = this.languageManager.getMessageWithoutPrefix("clickable-deny-hover");
        TextComponent denyComponent = new TextComponent(denyText);
        denyComponent.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpadeny"));
        denyComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Content[]{new Text(denyHover)}));
        mainComponent.addExtra(" ");
        mainComponent.addExtra((BaseComponent)acceptComponent);
        mainComponent.addExtra(" ");
        mainComponent.addExtra((BaseComponent)denyComponent);
        target.spigot().sendMessage((BaseComponent)mainComponent);
    }

    private void handleTPARequest(Player sender, String targetName, boolean isTpaHere) {
        Player target = Bukkit.getPlayer((String)targetName);
        if (target == null) {
            sender.sendMessage(this.languageManager.getMessage("player-offline"));
        } else if (sender.equals((Object)target)) {
            sender.sendMessage(this.languageManager.getMessage("self-request"));
        } else {
            boolean useGui;
            if (isTpaHere) {
                if (this.disabledTpaherePlayers.contains(target.getUniqueId())) {
                    sender.sendMessage(this.languageManager.getMessage("player-disabled-tpahere"));
                    return;
                }
            } else if (this.disabledPlayers.contains(target.getUniqueId())) {
                sender.sendMessage(this.languageManager.getMessage("player-disabled"));
                return;
            }
            if (useGui = this.guiToggleManager.isGuiModeEnabled(sender, isTpaHere)) {
                if (isTpaHere) {
                    TPAHereSendGUI gui = new TPAHereSendGUI(this, sender, target);
                    gui.open();
                } else {
                    TPASendGUI gui = new TPASendGUI(this, sender, target);
                    gui.open();
                }
            } else {
                this.sendTPARequestDirect(sender, target, isTpaHere);
            }
        }
    }

    private void handleTPAAccept(Player target) {
        TPARequest request = this.pendingRequests.get(target.getUniqueId());
        if (request == null) {
            target.sendMessage(this.languageManager.getMessage("no-pending-requests"));
        } else {
            Player sender = Bukkit.getPlayer((UUID)request.getSender());
            if (sender == null || !sender.isOnline()) {
                target.sendMessage(this.languageManager.getMessage("sender-offline"));
                this.pendingRequests.remove(target.getUniqueId());
                return;
            }
            boolean useGui = this.guiToggleManager.isGuiModeEnabled(target, request.isTpaHere());
            if (useGui) {
                if (!request.isTpaHere()) {
                    TPAAcceptGUI gui = new TPAAcceptGUI(this, target, request);
                    gui.open();
                } else {
                    TPAHereAcceptGUI gui = new TPAHereAcceptGUI(this, target, request);
                    gui.open();
                }
            } else {
                this.performTeleportWithDelay(request, sender, target);
                this.pendingRequests.remove(target.getUniqueId());
                ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
                if (timeoutTask != null) {
                    timeoutTask.cancel();
                }
                this.soundManager.playButtonClickSound(target);
                this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("request-accepted"));
                target.sendMessage(this.languageManager.getMessage("request-accepted"));
            }
        }
    }

    public void handleTPAAcceptDirect(Player target, TPARequest request) {
        Player sender = Bukkit.getPlayer((UUID)request.getSender());
        if (sender != null && sender.isOnline()) {
            this.performTeleportWithDelay(request, sender, target);
            this.pendingRequests.remove(target.getUniqueId());
            ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
            if (timeoutTask != null) {
                timeoutTask.cancel();
            }
            this.soundManager.playButtonClickSound(target);
            this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("request-accepted"));
            target.sendMessage(this.languageManager.getMessage("request-accepted"));
        } else {
            target.sendMessage(this.languageManager.getMessage("sender-offline"));
            this.pendingRequests.remove(target.getUniqueId());
        }
    }

    public void handleTPAHereAcceptDirect(Player target, TPARequest request) {
        Player sender = Bukkit.getPlayer((UUID)request.getSender());
        if (sender != null && sender.isOnline()) {
            this.performTeleportWithDelay(request, sender, target);
            this.pendingRequests.remove(target.getUniqueId());
            ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
            if (timeoutTask != null) {
                timeoutTask.cancel();
            }
            this.soundManager.playButtonClickSound(target);
            this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("request-accepted"));
            target.sendMessage(this.languageManager.getMessage("request-accepted"));
        } else {
            target.sendMessage(this.languageManager.getMessage("sender-offline"));
            this.pendingRequests.remove(target.getUniqueId());
        }
    }

    public void handleTPADenyDirect(Player target, TPARequest request) {
        Player sender = Bukkit.getPlayer((UUID)request.getSender());
        if (sender != null && sender.isOnline()) {
            sender.sendMessage(this.languageManager.getMessage("request-denied"));
        }
        target.sendMessage(this.languageManager.getMessage("request-denied"));
        this.soundManager.playButtonClickSound(target);
        this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("request-denied"));
        this.pendingRequests.remove(target.getUniqueId());
        ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
        if (timeoutTask != null) {
            timeoutTask.cancel();
        }
    }

    public void sendTPARequestDirect(Player sender, Player target, boolean isTpaHere) {
        TPARequest existingRequest;
        if (this.tpaAutoManager.isAutoAcceptEnabled(target)) {
            TPARequest request2 = new TPARequest(sender.getUniqueId(), target.getUniqueId(), isTpaHere);
            this.performTeleportWithDelay(request2, sender, target);
            sender.sendMessage(this.languageManager.getMessage("tpa-auto-accepted").replace("%player%", target.getName()));
            target.sendMessage(this.languageManager.getMessage("tpa-auto-accepted-target").replace("%player%", sender.getName()));
            this.soundManager.playTeleportSuccessSound(sender);
            this.soundManager.playTeleportSuccessSound(target);
            return;
        }
        if (isTpaHere) {
            if (this.disabledTpaherePlayers.contains(target.getUniqueId())) {
                sender.sendMessage(this.languageManager.getMessage("player-disabled-tpahere"));
                return;
            }
        } else if (this.disabledPlayers.contains(target.getUniqueId())) {
            sender.sendMessage(this.languageManager.getMessage("player-disabled"));
            return;
        }
        if ((existingRequest = this.pendingRequests.get(target.getUniqueId())) != null && existingRequest.getSender().equals(sender.getUniqueId())) {
            sender.sendMessage(this.languageManager.getMessage("already-teleporting"));
            return;
        }
        this.pendingRequests.values().removeIf(request -> request.getSender().equals(sender.getUniqueId()));
        TPARequest request3 = new TPARequest(sender.getUniqueId(), target.getUniqueId(), isTpaHere);
        this.pendingRequests.put(target.getUniqueId(), request3);
        if (isTpaHere) {
            sender.sendMessage(this.languageManager.getMessage("tpahere-sent").replace("%player%", target.getName()));
            this.sendClickableRequestMessage(target, sender, true);
        } else {
            sender.sendMessage(this.languageManager.getMessage("tpa-sent").replace("%player%", target.getName()));
            this.sendClickableRequestMessage(target, sender, false);
        }
        this.soundManager.playButtonClickSound(sender);
        int timeout = this.configManager.getRequestTimeout();
        ScheduledTask timeoutTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate((Plugin)this, task -> {
            if (this.pendingRequests.containsValue(request3)) {
                this.pendingRequests.remove(target.getUniqueId());
                sender.sendMessage(this.languageManager.getMessage("request-expired-sender").replace("%player%", target.getName()));
                target.sendMessage(this.languageManager.getMessage("request-expired-receiver").replace("%player%", sender.getName()));
            }
            task.cancel();
        }, (long)timeout * 20L, (long)timeout * 20L);
        this.timeoutTasks.put(target.getUniqueId(), timeoutTask);
    }

    private void performTeleportWithDelay(final TPARequest request, final Player sender, final Player target) {
        final int teleportDelay = this.configManager.getTeleportDelay();
        if (teleportDelay <= 0) {
            this.executeTeleport(request, sender, target);
        } else {
            Player playerToTeleport;
            Player player = playerToTeleport = request.isTpaHere() ? target : sender;
            if (this.teleportTasks.containsKey(playerToTeleport.getUniqueId())) {
                playerToTeleport.sendMessage(this.languageManager.getMessage("already-teleporting"));
                this.soundManager.playTeleportFailSound(playerToTeleport);
            } else {
                if (this.configManager.isCancelOnMove()) {
                    this.teleportLocations.put(playerToTeleport.getUniqueId(), playerToTeleport.getLocation().clone());
                }
                ScheduledTask teleportTask = playerToTeleport.getScheduler().runAtFixedRate((Plugin)this, (Consumer)new Consumer<ScheduledTask>(){
                    int countdown;
                    final /* synthetic */ TPA this$0;
                    {
                        this.this$0 = this$0;
                        this.countdown = teleportDelay;
                    }

                    @Override
                    public void accept(ScheduledTask task) {
                        if (!playerToTeleport.isOnline()) {
                            this.this$0.cancelTeleport(playerToTeleport);
                            task.cancel();
                        } else if (this.this$0.configManager.isCancelOnMove() && this.this$0.hasPlayerMoved(playerToTeleport)) {
                            this.this$0.cancelTeleport(playerToTeleport);
                            task.cancel();
                        } else if (this.countdown <= 0) {
                            this.this$0.executeTeleport(request, sender, target);
                            this.this$0.teleportLocations.remove(playerToTeleport.getUniqueId());
                            this.this$0.teleportTasks.remove(playerToTeleport.getUniqueId());
                            task.cancel();
                        } else {
                            if (this.countdown <= 5) {
                                String countdownActionBar = this.this$0.languageManager.getActionBar("teleport-started").replace("%count%", String.valueOf(this.countdown));
                                this.this$0.sendActionBarIfPossible((CommandSender)playerToTeleport, countdownActionBar);
                                playerToTeleport.sendMessage(this.this$0.languageManager.getMessage("teleport-started").replace("%count%", String.valueOf(this.countdown)));
                                this.this$0.soundManager.playTeleportingSound(playerToTeleport);
                            }
                            --this.countdown;
                        }
                    }
                }, () -> {
                    this.teleportLocations.remove(playerToTeleport.getUniqueId());
                    this.teleportTasks.remove(playerToTeleport.getUniqueId());
                }, 1L, 20L);
                if (teleportTask != null) {
                    this.teleportTasks.put(playerToTeleport.getUniqueId(), teleportTask);
                }
            }
        }
    }

    private boolean hasPlayerMoved(Player player) {
        Location originalLocation = this.teleportLocations.get(player.getUniqueId());
        if (originalLocation == null) {
            return false;
        }
        Location currentLocation = player.getLocation();
        return originalLocation.getBlockX() != currentLocation.getBlockX() || originalLocation.getBlockY() != currentLocation.getBlockY() || originalLocation.getBlockZ() != currentLocation.getBlockZ();
    }

    private void cancelTeleport(Player player) {
        player.sendMessage(this.languageManager.getMessage("teleport-cancelled"));
        this.sendActionBarIfPossible((CommandSender)player, this.languageManager.getActionBar("teleport-cancelled"));
        this.soundManager.playTeleportFailSound(player);
        this.teleportLocations.remove(player.getUniqueId());
        ScheduledTask task = this.teleportTasks.remove(player.getUniqueId());
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
    }

    private void executeTeleport(TPARequest request, Player sender, Player target) {
        if (request.isTpaHere()) {
            sender.getScheduler().run((Plugin)this, destTask -> target.teleportAsync(sender.getLocation()).thenAccept(success -> {
                if (success.booleanValue()) {
                    target.sendMessage(this.languageManager.getMessage("teleported-to-sender").replace("%player%", sender.getName()));
                    sender.sendMessage(this.languageManager.getMessage("target-teleported-to-you").replace("%player%", target.getName()));
                    this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("teleported-to-sender").replace("%player%", sender.getName()));
                    this.sendActionBarIfPossible((CommandSender)sender, this.languageManager.getActionBar("target-teleported-to-you").replace("%player%", target.getName()));
                    this.soundManager.playTeleportSuccessSound(target);
                    this.soundManager.playTeleportSuccessSound(sender);
                }
            }), null);
        } else {
            target.getScheduler().run((Plugin)this, destTask -> sender.teleportAsync(target.getLocation()).thenAccept(success -> {
                if (success.booleanValue()) {
                    sender.sendMessage(this.languageManager.getMessage("teleported-to-sender").replace("%player%", target.getName()));
                    target.sendMessage(this.languageManager.getMessage("target-teleported-to-you").replace("%player%", sender.getName()));
                    this.sendActionBarIfPossible((CommandSender)sender, this.languageManager.getActionBar("teleported-to-sender").replace("%player%", target.getName()));
                    this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("target-teleported-to-you").replace("%player%", sender.getName()));
                    this.soundManager.playTeleportSuccessSound(sender);
                    this.soundManager.playTeleportSuccessSound(target);
                }
            }), null);
        }
    }

    private void handleTPADeny(Player target) {
        TPARequest request = this.pendingRequests.get(target.getUniqueId());
        if (request == null) {
            target.sendMessage(this.languageManager.getMessage("no-pending-requests"));
        } else {
            Player sender = Bukkit.getPlayer((UUID)request.getSender());
            if (sender != null && sender.isOnline()) {
                sender.sendMessage(this.languageManager.getMessage("request-denied"));
            }
            target.sendMessage(this.languageManager.getMessage("request-denied"));
            this.sendActionBarIfPossible((CommandSender)target, this.languageManager.getActionBar("request-denied"));
            this.pendingRequests.remove(target.getUniqueId());
            ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
            if (timeoutTask != null) {
                timeoutTask.cancel();
            }
        }
    }

    private void handleTPACancel(Player sender) {
        TPARequest requestToRemove = null;
        for (TPARequest request : this.pendingRequests.values()) {
            if (!request.getSender().equals(sender.getUniqueId())) continue;
            requestToRemove = request;
            break;
        }
        if (requestToRemove == null) {
            sender.sendMessage(this.languageManager.getMessage("no-requests-to-cancel"));
        } else {
            Player target = Bukkit.getPlayer((UUID)requestToRemove.getTarget());
            if (target != null && target.isOnline()) {
                target.sendMessage(this.languageManager.getMessage("request-cancelled-receiver").replace("%player%", sender.getName()));
                ScheduledTask timeoutTask = this.timeoutTasks.remove(target.getUniqueId());
                if (timeoutTask != null) {
                    timeoutTask.cancel();
                }
            }
            this.pendingRequests.values().removeIf(requestx -> requestx.getSender().equals(sender.getUniqueId()));
            sender.sendMessage(this.languageManager.getMessage("request-cancelled"));
            this.sendActionBarIfPossible((CommandSender)sender, this.languageManager.getActionBar("request-cancelled"));
        }
    }

    private void handleTPAToggle(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.disabledPlayers.contains(playerId)) {
            this.disabledPlayers.remove(playerId);
            player.sendMessage(this.languageManager.getMessage("tpa-enabled"));
            this.dataManager.updateTPAStatus(playerId, false);
        } else {
            this.pendingRequests.values().removeIf(request -> request.getTarget().equals(playerId) && !request.isTpaHere());
            this.disabledPlayers.add(playerId);
            player.sendMessage(this.languageManager.getMessage("tpa-disabled"));
            this.dataManager.updateTPAStatus(playerId, true);
        }
    }

    private void handleTPAHereToggle(Player player) {
        UUID playerId = player.getUniqueId();
        if (this.disabledTpaherePlayers.contains(playerId)) {
            this.disabledTpaherePlayers.remove(playerId);
            player.sendMessage(this.languageManager.getMessage("tpahere-enabled"));
            this.dataManager.updateTPAHereStatus(playerId, false);
        } else {
            this.pendingRequests.values().removeIf(request -> request.getTarget().equals(playerId) && request.isTpaHere());
            this.disabledTpaherePlayers.add(playerId);
            player.sendMessage(this.languageManager.getMessage("tpahere-disabled"));
            this.dataManager.updateTPAHereStatus(playerId, true);
        }
    }

    private void handleTPAGUIToggle(Player player, boolean isTpaHere) {
        this.guiToggleManager.toggleGuiMode(player, isTpaHere);
    }

    private void handleTPAuto(Player player) {
        this.tpaAutoManager.toggleAutoAccept(player);
    }

    private void reloadConfigs() {
        this.configManager.loadConfig();
        this.languageManager.loadMessages();
        this.guiManager.reloadGUIConfigs();
        this.soundManager.loadSounds();
    }

    private void sendActionBarIfPossible(CommandSender sender, String message) {
        if (message != null && sender instanceof Player) {
            Player p = (Player)sender;
            try {
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText((String)message));
            }
            catch (Throwable var9) {
                try {
                    Method m = p.getClass().getMethod("sendActionBar", String.class);
                    m.invoke((Object)p, message);
                }
                catch (Throwable var8) {
                    try {
                        p.sendMessage(message);
                    }
                    catch (Throwable throwable) { CoreLog.warn("TPA", throwable); }
                }
            }
        }
    }

    public LanguageManager getLanguageManager() {
        return this.languageManager;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public GUIManager getGUIManager() {
        return this.guiManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public GUIToggleManager getGUIToggleManager() {
        return this.guiToggleManager;
    }

    public TPAutoManager getTPAutoManager() {
        return this.tpaAutoManager;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String cmd = command.getName().toLowerCase();
        if ((cmd.equals("tpa") || cmd.equals("tpahere")) && args.length == 1) {
            ArrayList<String> matches = new ArrayList<String>();
            if (!(sender instanceof Player)) {
                return matches;
            }
            Player player = (Player)sender;
            String partialName = args[0].toLowerCase();
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.equals((Object)player)) continue;
                String playerName = onlinePlayer.getName();
                if (!partialName.isEmpty() && !playerName.toLowerCase().startsWith(partialName)) continue;
                matches.add(playerName);
            }
            Collections.sort(matches);
            return matches;
        }
        return super.onTabComplete(sender, command, alias, args);
    }
}

