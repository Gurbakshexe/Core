package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import exe.gurbaksh.crates.manager.CrateManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlaceholderManager
extends PlaceholderExpansion {
    private final Crates plugin;

    public PlaceholderManager(Crates plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "crate";
    }

    @NotNull
    public String getAuthor() {
        return "EliVB";
    }

    @NotNull
    public String getVersion() {
        return "1.0";
    }

    public boolean persist() {
        return true;
    }

    @Nullable
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) {
            return "";
        }
        if (params.startsWith("keys_")) {
            String crateName = params.substring(5);
            return String.valueOf(this.getTotalKeyCount(player, crateName));
        }
        if (params.startsWith("name_")) {
            String crateName = params.substring(5);
            String displayName = this.getCrateDisplayName(crateName);
            return displayName != null ? displayName : crateName;
        }
        return null;
    }

    private int getTotalKeyCount(Player player, String crateName) {
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            String keyCrate;
            if (item == null || (keyCrate = this.plugin.getKeyManager().getCrateFromKey(item)) == null || !keyCrate.equalsIgnoreCase(crateName)) continue;
            total += item.getAmount();
        }
        return total += this.plugin.getKeyManager().getVirtualKeyCount(player, crateName);
    }

    private String getCrateDisplayName(String crateName) {
        CrateManager.CrateData crate = this.plugin.getCrateManager().getCrate(crateName);
        if (crate != null && crate.inventoryName != null) {
            return ColorUtils.stripColors((String)crate.inventoryName);
        }
        return crateName;
    }

    public void registerExpansion() {
        if (this.isRegistered()) {
            return;
        }
        this.register();
    }

    public void unregisterExpansion() {
    }
}

