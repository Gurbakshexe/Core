package exe.gurbaksh.shop.utils;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.core.utils.NumberFormatting;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class PlayerDataManager {
    private final FeatureModule plugin;
    private final File playerDataFolder;
    private final SimpleDateFormat dateFormat;

    public PlayerDataManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.playerDataFolder = new File(plugin.getDataFolder(), "Data/players");
        this.dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
        if (!this.playerDataFolder.exists()) {
            this.playerDataFolder.mkdirs();
        }
    }

    public void logPurchase(Player player, String itemName, int amount, double price) {
        try {
            UUID uuid = player.getUniqueId();
            String playerName = player.getName();
            File playerFile = this.findPlayerFile(uuid, playerName);
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
            if (!config.contains("uuid")) {
                config.set("uuid", (Object)uuid.toString());
            }
            config.set("name", (Object)playerName);
            double currentTotalBuy = config.getDouble("totalbuy", 0.0);
            int currentTotalItems = config.getInt("totalItems", 0);
            config.set("totalbuy", (Object)(currentTotalBuy + price));
            config.set("totalItems", (Object)(currentTotalItems + amount));
            Map<String, Object> logs = config.getConfigurationSection("logs") != null ? config.getConfigurationSection("logs").getValues(false) : new HashMap<String, Object>();
            String timestampKey = String.valueOf(System.currentTimeMillis());
            HashMap<String, Object> logEntry = new HashMap<String, Object>();
            logEntry.put("timestamp", this.dateFormat.format(new Date()));
            logEntry.put("items", amount);
            logEntry.put("price", this.formatPrice(price));
            logEntry.put("itemsbuy", itemName + ":" + amount);
            logs.put(timestampKey, logEntry);
            config.set("logs", logs);
            config.save(playerFile);
        }
        catch (IOException iOException) { CoreLog.warn("PlayerDataManager", iOException); }
    }

    private File findPlayerFile(UUID uuid, String playerName) {
        File nameFile = new File(this.playerDataFolder, playerName + ".yml");
        if (nameFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)nameFile);
            String storedUUID = config.getString("uuid");
            if (storedUUID != null && storedUUID.equals(uuid.toString())) {
                return nameFile;
            }
            return this.createNewPlayerFile(uuid, playerName);
        }
        for (File file : this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"))) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
            String storedUUID = config.getString("uuid");
            if (storedUUID == null || !storedUUID.equals(uuid.toString())) continue;
            String newFileName = playerName + ".yml";
            File newFile = new File(this.playerDataFolder, newFileName);
            if (newFile.exists()) {
                String safeFileName = playerName + "_" + uuid.toString().substring(0, 8) + ".yml";
                newFile = new File(this.playerDataFolder, safeFileName);
            }
            file.renameTo(newFile);
            return newFile;
        }
        return this.createNewPlayerFile(uuid, playerName);
    }

    private File createNewPlayerFile(UUID uuid, String playerName) {
        File playerFile;
        block0: {
            playerFile = new File(this.playerDataFolder, playerName + ".yml");
            boolean counter = true;
            if (!playerFile.exists()) break block0;
            String safeFileName = playerName + "_" + uuid.toString().substring(0, 8) + ".yml";
            playerFile = new File(this.playerDataFolder, safeFileName);
        }
        return playerFile;
    }

    private String formatPrice(double price) {
        if (price >= 1.0E9) {
            return NumberFormatting.stringFormat("%.1fB", new Object[]{price / 1.0E9});
        }
        if (price >= 1000000.0) {
            return NumberFormatting.stringFormat("%.1fM", new Object[]{price / 1000000.0});
        }
        if (price >= 1000.0) {
            return NumberFormatting.stringFormat("%.1fk", new Object[]{price / 1000.0});
        }
        return NumberFormatting.stringFormat("%.0f", new Object[]{price});
    }

    public double getTotalSpent(UUID uuid) {
        File playerFile = this.findPlayerFileByUUID(uuid);
        if (playerFile != null && playerFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
            return config.getDouble("totalbuy", 0.0);
        }
        return 0.0;
    }

    public int getTotalItemsBought(UUID uuid) {
        File playerFile = this.findPlayerFileByUUID(uuid);
        if (playerFile != null && playerFile.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)playerFile);
            return config.getInt("totalItems", 0);
        }
        return 0;
    }

    public Map<String, Object> getPurchaseLogs(UUID uuid) {
        YamlConfiguration config;
        File playerFile = this.findPlayerFileByUUID(uuid);
        if (playerFile != null && playerFile.exists() && (config = YamlConfiguration.loadConfiguration((File)playerFile)).getConfigurationSection("logs") != null) {
            return config.getConfigurationSection("logs").getValues(false);
        }
        return new HashMap<String, Object>();
    }

    private File findPlayerFileByUUID(UUID uuid) {
        if (this.playerDataFolder.exists() && this.playerDataFolder.isDirectory()) {
            for (File file : this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"))) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                String storedUUID = config.getString("uuid");
                if (storedUUID == null || !storedUUID.equals(uuid.toString())) continue;
                return file;
            }
        }
        return null;
    }

    public boolean hasPlayerData(UUID uuid) {
        return this.findPlayerFileByUUID(uuid) != null;
    }

    public void deletePlayerData(UUID uuid) {
        File playerFile = this.findPlayerFileByUUID(uuid);
        if (playerFile != null && playerFile.exists()) {
            playerFile.delete();
        }
    }

    public File getPlayerFile(UUID uuid) {
        return this.findPlayerFileByUUID(uuid);
    }

    public FileConfiguration getPlayerConfig(UUID uuid) {
        File playerFile = this.getPlayerFile(uuid);
        if (playerFile != null && playerFile.exists()) {
            return YamlConfiguration.loadConfiguration((File)playerFile);
        }
        return null;
    }

    public void cleanupDuplicateFiles() {
        HashMap<String, File> uuidToFileMap = new HashMap<String, File>();
        if (this.playerDataFolder.exists() && this.playerDataFolder.isDirectory()) {
            for (File file : this.playerDataFolder.listFiles((dir, name) -> name.endsWith(".yml"))) {
                try {
                    YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
                    String storedUUID = config.getString("uuid");
                    if (storedUUID == null) continue;
                    if (uuidToFileMap.containsKey(storedUUID)) {
                        File file2 = (File)uuidToFileMap.get(storedUUID);
                        continue;
                    }
                    uuidToFileMap.put(storedUUID, file);
                }
                catch (Exception exception) { CoreLog.warn("PlayerDataManager", exception); }
            }
        }
    }
}

