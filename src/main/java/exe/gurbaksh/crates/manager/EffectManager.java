package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class EffectManager {
    private final Crates plugin;
    private final Map<String, EffectData> effects = new HashMap<String, EffectData>();
    private final Map<String, RollingData> rollingEffects = new HashMap<String, RollingData>();

    public EffectManager(Crates plugin) {
        this.plugin = plugin;
        this.loadEffects();
    }

    public void loadEffects() {
        File effectsDir = new File(this.plugin.getDataFolder(), "effects");
        if (!effectsDir.exists()) {
            effectsDir.mkdirs();
            return;
        }
        this.effects.clear();
        this.rollingEffects.clear();
        File[] ymlFiles = effectsDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (ymlFiles == null) {
            return;
        }
        for (File file : ymlFiles) {
            String effectName = file.getName().replace(".yml", "").toLowerCase();
            YamlConfiguration config = YamlConfiguration.loadConfiguration((File)file);
            if (config.contains("rolling-gui")) {
                RollingData rollingData = new RollingData();
                ConfigurationSection rollingSection = config.getConfigurationSection("rolling-gui");
                if (rollingSection != null) {
                    List<String> items;
                    ConfigurationSection soundsSection;
                    rollingData.name = ColorUtils.color(rollingSection.getString("name", "&8\u0280\u1d0f\u029f\u029f\u026a\u0274\u0262"));
                    rollingData.rows = rollingSection.getInt("rows", 3);
                    ConfigurationSection settings = rollingSection.getConfigurationSection("rolling-settings");
                    if (settings != null) {
                        String direction = settings.getString("Direction", "LEFT-TO-RIGHT");
                        rollingData.direction = direction.equalsIgnoreCase("RIGHT-TO-LEFT") ? RollingDirection.RIGHT_TO_LEFT : RollingDirection.LEFT_TO_RIGHT;
                        rollingData.rewardItemSlots = settings.getIntegerList("reward-item-slots");
                        rollingData.rollingSpeed = settings.getInt("rolling-speed", 100);
                        rollingData.rollingDuration = settings.getInt("rolling-duration", 1000);
                        String aboveBelowItem = settings.getString("above-below-item-reward");
                        if (aboveBelowItem != null && !aboveBelowItem.isEmpty()) {
                            rollingData.aboveBelowItemReward = aboveBelowItem;
                        }
                    }
                    if ((soundsSection = rollingSection.getConfigurationSection("sounds")) != null) {
                        rollingData.rollingSound = soundsSection.getString("rolling");
                        rollingData.rewardGetSound = soundsSection.getString("reward-get");
                    }
                    if ((items = rollingSection.getStringList("rolling.items")) != null) {
                        rollingData.rollingItems.clear();
                        for (String itemName : items) {
                            try {
                                Material material = Material.valueOf((String)itemName.toUpperCase());
                                rollingData.rollingItems.add(material);
                            }
                            catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("EffectManager", illegalArgumentException); }
                        }
                    }
                }
                this.rollingEffects.put(effectName, rollingData);
            }
            EffectData data = new EffectData();
            if (config.contains("sound.enabled") && config.getBoolean("sound.enabled")) {
                data.soundEnabled = true;
                data.soundName = config.getString("sound.name", "ENTITY_PLAYER_LEVELUP");
                data.soundVolume = (float)config.getDouble("sound.volume", 0.5);
                data.soundPitch = (float)config.getDouble("sound.pitch", 1.0);
            }
            if (config.contains("particle.enabled") && config.getBoolean("particle.enabled")) {
                data.particleEnabled = true;
                String particleName = config.getString("particle.type", "TOTEM");
                try {
                    data.particle = Particle.valueOf((String)particleName.toUpperCase());
                }
                catch (IllegalArgumentException e) {
                    this.plugin.getLogger().warning("Unknown particle type: " + particleName);
                    data.particle = Particle.TOTEM_OF_UNDYING;
                }
                data.particleCount = config.getInt("particle.count", 30);
                data.particleOffset = (float)config.getDouble("particle.offset", 0.5);
            }
            this.effects.put(effectName, data);
        }
    }

    public void playEffect(String effectName, Player player, Location location) {
        EffectData data = this.effects.get(effectName.toLowerCase());
        if (data == null) {
            return;
        }
        if (data.soundEnabled && data.soundName != null) {
            try {
                Sound sound = Sound.valueOf((String)data.soundName.toUpperCase());
                player.playSound(location, sound, data.soundVolume, data.soundPitch);
            }
            catch (IllegalArgumentException illegalArgumentException) { CoreLog.debug("EffectManager", illegalArgumentException); }
        }
        if (data.particleEnabled && data.particle != null) {
            location.getWorld().spawnParticle(data.particle, location.clone().add(0.5, 0.5, 0.5), data.particleCount, (double)data.particleOffset, (double)data.particleOffset, (double)data.particleOffset, 0.0);
        }
    }

    public void playEffect(String effectName, Player player) {
        this.playEffect(effectName, player, player.getLocation());
    }

    public boolean hasEffect(String effectName) {
        return this.effects.containsKey(effectName.toLowerCase());
    }

    public boolean hasRollingEffect(String effectName) {
        return this.rollingEffects.containsKey(effectName.toLowerCase());
    }

    public RollingData getRollingData(String effectName) {
        return this.rollingEffects.get(effectName.toLowerCase());
    }

    public static class RollingData {
        public String name = "&8\u0280\u1d0f\u029f\u029f\u026a\u0274\u0262";
        public int rows = 3;
        public RollingDirection direction = RollingDirection.LEFT_TO_RIGHT;
        public List<Integer> rewardItemSlots = new ArrayList<Integer>();
        public int rollingSpeed = 100;
        public int rollingDuration = 1000;
        public List<Material> rollingItems = new ArrayList<Material>();
        public String rollingSound = null;
        public String rewardGetSound = null;
        public String aboveBelowItemReward = null;

        public RollingData() {
            this.direction = RollingDirection.LEFT_TO_RIGHT;
            this.rewardItemSlots = new ArrayList<Integer>();
            this.rollingItems = new ArrayList<Material>();
        }
    }

    public static enum RollingDirection {
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT;

    }

    public static class EffectData {
        public boolean soundEnabled = false;
        public String soundName = null;
        public float soundVolume = 0.5f;
        public float soundPitch = 1.0f;
        public boolean particleEnabled = false;
        public Particle particle = null;
        public int particleCount = 30;
        public float particleOffset = 0.5f;
    }
}

