package exe.gurbaksh.leaderboards.managers;

import exe.gurbaksh.leaderboards.Leaderboards;
import java.io.File;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class GUIProvider {
    private final Leaderboards plugin;
    private final ConcurrentHashMap<String, FileConfiguration> guiCache = new ConcurrentHashMap();
    private final long CACHE_DURATION = 60000L;
    private final ConcurrentHashMap<String, Long> cacheTime = new ConcurrentHashMap();

    public GUIProvider(Leaderboards plugin) {
        this.plugin = plugin;
    }

    public FileConfiguration getGUI(String name) {
        Long time;
        String cacheKey = name;
        if (this.guiCache.containsKey(cacheKey) && (time = this.cacheTime.get(cacheKey)) != null && System.currentTimeMillis() - time < 60000L) {
            return this.guiCache.get(cacheKey);
        }
        File file = new File(this.plugin.getDataFolder(), "gui/" + name + ".yml");
        if (!file.exists()) {
            this.plugin.saveResource("gui/" + name + ".yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
        this.guiCache.put(cacheKey, (FileConfiguration)config);
        this.cacheTime.put(cacheKey, System.currentTimeMillis());
        return config;
    }

    public void clearCache() {
        this.guiCache.clear();
        this.cacheTime.clear();
    }
}

