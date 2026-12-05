package exe.gurbaksh.teams;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.teams.Manager.DataManager;
import exe.gurbaksh.teams.Manager.TeamManager;
import exe.gurbaksh.teams.Team;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Papi1
extends PlaceholderExpansion {
    private final Team plugin;

    public Papi1(Team plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "team";
    }

    @NotNull
    public String getAuthor() {
        return "elivb";
    }

    @NotNull
    public String getVersion() {
        return "1.0";
    }

    public boolean persist() {
        return true;
    }

    @Nullable
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }
        TeamManager teamManager = this.plugin.getTeamManager();
        DataManager team = teamManager.getPlayerTeam(player.getName());
        if (team != null) {
            String cleanName = ColorUtils.stripColors(team.getName());
            return cleanName;
        }
        return "N/A";
    }
}

