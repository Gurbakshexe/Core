package exe.gurbaksh.paycore.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.paycore.manager.DataManager;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

public class PayToggleManager {
    private final FeatureModule plugin;
    private final Map<UUID, Boolean> payToggleStatus;
    private final DataManager dataManager;

    public PayToggleManager(FeatureModule plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.payToggleStatus = new ConcurrentHashMap<UUID, Boolean>();
        this.loadAllStatus();
    }

    private void loadAllStatus() {
    }

    public boolean isPayToggleEnabled(UUID playerUUID) {
        return this.payToggleStatus.getOrDefault(playerUUID, false);
    }

    public boolean isPayToggleEnabled(Player player) {
        return this.isPayToggleEnabled(player.getUniqueId());
    }

    public boolean togglePlayer(UUID playerUUID) {
        boolean currentStatus = this.payToggleStatus.getOrDefault(playerUUID, false);
        boolean newStatus = !currentStatus;
        this.payToggleStatus.put(playerUUID, newStatus);
        this.saveStatus(playerUUID, newStatus);
        return newStatus;
    }

    public void setPayToggleStatus(UUID playerUUID, boolean enabled) {
        this.payToggleStatus.put(playerUUID, enabled);
        this.saveStatus(playerUUID, enabled);
    }

    private void saveStatus(UUID playerUUID, boolean enabled) {
        try {
            DataManager.PlayerData playerData = this.dataManager.getPlayerData(playerUUID, "");
            if (playerData != null) {
                playerData.setPayToggleEnabled(enabled);
            }
        }
        catch (Exception e) {
            CoreLog.error("PayToggleManager", e);
        }
    }

    public void loadStatus(UUID playerUUID) {
        try {
            DataManager.PlayerData playerData = this.dataManager.getPlayerData(playerUUID, "");
            if (playerData != null) {
                boolean status = playerData.isPayToggleEnabled();
                this.payToggleStatus.put(playerUUID, status);
            }
        }
        catch (Exception e) {
            this.payToggleStatus.put(playerUUID, false);
        }
    }

    public void unloadPlayer(UUID playerUUID) {
        this.payToggleStatus.remove(playerUUID);
    }

    public Map<UUID, Boolean> getAllPayToggleStatus() {
        return new ConcurrentHashMap<UUID, Boolean>(this.payToggleStatus);
    }
}

