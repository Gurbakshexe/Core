package exe.gurbaksh.combat;

import exe.gurbaksh.combat.Combat;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlaceholderManager
extends PlaceholderExpansion {
    private final Combat plugin;

    public PlaceholderManager(Combat plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "combat";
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
        UUID uuid = player.getUniqueId();
        Combat.CombatData data = this.plugin.getCombatData(uuid);
        switch (params.toLowerCase()) {
            case "time_left": {
                if (data != null) {
                    return String.valueOf(data.getRemaining());
                }
                return "0";
            }
            case "status": {
                if (data != null) {
                    return this.plugin.getMessage("placeholder.in-combat");
                }
                return this.plugin.getMessage("placeholder.not-in-combat");
            }
        }
        return null;
    }
}

