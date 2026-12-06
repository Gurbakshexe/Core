package exe.gurbaksh.homes.listeners;

import exe.gurbaksh.homes.Home;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener
implements Listener {
    private final Home plugin;

    public PlayerJoinListener(Home plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.plugin.getMainGUI().loadPlayerData(event.getPlayer());
    }
}

