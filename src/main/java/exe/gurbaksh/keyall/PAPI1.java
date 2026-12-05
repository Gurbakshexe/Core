package exe.gurbaksh.keyall;

import exe.gurbaksh.keyall.KeyAll;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PAPI1
extends PlaceholderExpansion {
    private final KeyAll plugin;

    public PAPI1(KeyAll plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "keyall";
    }

    @NotNull
    public String getAuthor() {
        return "\u1d07\u029f\u026a\u1d20\u0299";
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
        if (player == null || !player.isOnline()) {
            return "Not available";
        }
        Player onlinePlayer = player.getPlayer();
        if (onlinePlayer == null) {
            return "Not available";
        }
        for (String keyType : this.plugin.getEnabledKeyTypes()) {
            if (!params.equalsIgnoreCase(keyType)) continue;
            return this.plugin.getCooldownFormatted(player.getUniqueId(), keyType);
        }
        return null;
    }
}

