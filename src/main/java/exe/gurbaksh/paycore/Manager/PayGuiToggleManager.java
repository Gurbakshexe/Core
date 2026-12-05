package exe.gurbaksh.paycore.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.paycore.Manager.DataManager;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PayGuiToggleManager {
    private final FeatureModule plugin;
    private final Map<UUID, Boolean> payGuiToggleStatus;
    private final DataManager dataManager;

    public PayGuiToggleManager(FeatureModule plugin, DataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
        this.payGuiToggleStatus = new ConcurrentHashMap<UUID, Boolean>();
    }

    public boolean isPayGuiEnabled(UUID playerUUID) {
        return this.payGuiToggleStatus.getOrDefault(playerUUID, true);
    }

    public boolean togglePlayer(UUID playerUUID) {
        boolean currentStatus = this.payGuiToggleStatus.getOrDefault(playerUUID, true);
        boolean newStatus = !currentStatus;
        this.payGuiToggleStatus.put(playerUUID, newStatus);
        this.saveStatus(playerUUID, newStatus);
        return newStatus;
    }

    public void setPayGuiStatus(UUID playerUUID, boolean enabled) {
        this.payGuiToggleStatus.put(playerUUID, enabled);
        this.saveStatus(playerUUID, enabled);
    }

    private void saveStatus(UUID playerUUID, boolean enabled) {
        try {
            DataManager.PlayerData playerData = this.dataManager.getPlayerData(playerUUID, "");
            if (playerData != null) {
                playerData.setPayGuiEnabled(enabled);
            }
        }
        catch (Exception e) {
            CoreLog.error("PayGuiToggleManager", e);
        }
    }

    public void loadStatus(UUID playerUUID) {
        try {
            DataManager.PlayerData playerData = this.dataManager.getPlayerData(playerUUID, "");
            if (playerData != null) {
                boolean status = playerData.isPayGuiEnabled();
                this.payGuiToggleStatus.put(playerUUID, status);
            }
        }
        catch (Exception e) {
            this.payGuiToggleStatus.put(playerUUID, true);
        }
    }

    public void unloadPlayer(UUID playerUUID) {
        this.payGuiToggleStatus.remove(playerUUID);
    }
}

