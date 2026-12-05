package exe.gurbaksh.tools;

import exe.gurbaksh.tools.EnderPearl;
import exe.gurbaksh.tools.Tools;
import exe.gurbaksh.tools.WorldGuardService;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;

public class EnderPearlListener
implements Listener {
    private final Tools plugin;
    private WorldGuardService worldGuardService;

    public EnderPearlListener(Tools plugin) {
        this.plugin = plugin;
        try {
            this.worldGuardService = new WorldGuardService(plugin);
        }
        catch (Throwable t) {
            this.worldGuardService = null;
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        EnderPearl.DurabilityMode mode;
        PersistentDataContainer container;
        String modeStr;
        Player player = event.getPlayer();
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();
        ItemStack item = null;
        EquipmentSlot usedHand = null;
        if (this.plugin.getEnderPearl().isEnderPearl(mainHand)) {
            item = mainHand;
            usedHand = EquipmentSlot.HAND;
        } else if (this.plugin.getEnderPearl().isEnderPearl(offHand)) {
            item = offHand;
            usedHand = EquipmentSlot.OFF_HAND;
        }
        if (item == null) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        ItemMeta meta = item.getItemMeta();
        if (meta != null && this.plugin.getEnderPearl().isExpired(meta)) {
            this.plugin.getEnderPearl().handleExpiredTool(player, item);
            return;
        }
        Location location = player.getLocation();
        Location targetLocation = location.add(location.getDirection().multiply(10));
        if (this.worldGuardService != null && !this.worldGuardService.canBuild(player, targetLocation)) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        if (this.plugin.getPlotService().isPlotSquaredEnabled() && !this.plugin.getPlotService().canBuild(player, targetLocation)) {
            player.sendMessage(this.plugin.getLang("plot-protected"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        if (player.hasCooldown(Material.ENDER_PEARL)) {
            player.sendActionBar(this.plugin.getLang("enderpearl-cooldown"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        if (meta != null && (modeStr = (String)(container = meta.getPersistentDataContainer()).get(this.plugin.getEnderPearl().getModeKey(), PersistentDataType.STRING)) != null && (mode = EnderPearl.DurabilityMode.valueOf(modeStr)) == EnderPearl.DurabilityMode.USES) {
            if (!this.plugin.getEnderPearl().decreaseUses(meta)) {
                this.plugin.getEnderPearl().handleExpiredTool(player, item);
                return;
            }
            item.setItemMeta(meta);
            if (usedHand == EquipmentSlot.OFF_HAND) {
                player.getInventory().setItemInOffHand(item);
            }
        }
        if (this.isSoundEnabled()) {
            Sound sound = this.getSound("sound.type", "ENTITY_ENDERMAN_TELEPORT");
            float volume = (float)this.getSoundVolume();
            float pitch = (float)this.getSoundPitch();
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
        if (this.isParticleEnabled()) {
            Location loc = player.getLocation().add(0.0, 1.0, 0.0);
            Particle particle = this.getParticle("particle.type", "PORTAL");
            int count = this.getParticleCount();
            this.spawnParticleSafely(player.getWorld(), particle, loc, count, 0.5, 0.5, 0.5, 0.1);
        }
        final org.bukkit.entity.EnderPearl pearl = (org.bukkit.entity.EnderPearl)player.launchProjectile(org.bukkit.entity.EnderPearl.class);
        pearl.setShooter((ProjectileSource)player);
        pearl.setVelocity(player.getLocation().getDirection().multiply(1.5));
        player.setCooldown(Material.ENDER_PEARL, 60);
        if (this.isAdditionalParticleEnabled()) {
            this.plugin.runAtLocationTimer(pearl.getLocation(), new Runnable(){
                final /* synthetic */ EnderPearlListener this$0;
                {
                    this.this$0 = this$0;
                }

                @Override
                public void run() {
                    if (pearl.isValid() && !pearl.isDead()) {
                        Particle additionalParticle = this.this$0.getParticle("particle.additional-particle.type", "DRAGON_BREATH");
                        int additionalCount = this.this$0.getAdditionalParticleCount();
                        this.this$0.spawnParticleSafely(pearl.getWorld(), additionalParticle, pearl.getLocation(), additionalCount, 0.2, 0.2, 0.2, 0.05);
                    }
                }
            }, 1L, 5L);
        }
    }

    private void spawnParticleSafely(World world, Particle particle, Location location, int count, double offsetX, double offsetY, double offsetZ, double extra) {
        try {
            switch (particle.name()) {
                case "DUST": 
                case "REDSTONE": {
                    Particle.DustOptions dustOptions = new Particle.DustOptions(Color.fromRGB((int)255, (int)0, (int)0), 1.0f);
                    world.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ, extra, (Object)dustOptions);
                    break;
                }
                case "DUST_COLOR_TRANSITION": {
                    Particle.DustTransition dustTransition = new Particle.DustTransition(Color.fromRGB((int)255, (int)0, (int)0), Color.fromRGB((int)0, (int)0, (int)255), 1.0f);
                    world.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ, extra, (Object)dustTransition);
                    break;
                }
                default: {
                    world.spawnParticle(particle, location, count, offsetX, offsetY, offsetZ, extra);
                    break;
                }
            }
        }
        catch (IllegalArgumentException e) {
            world.spawnParticle(Particle.PORTAL, location, count, offsetX, offsetY, offsetZ, extra);
        }
    }

    private boolean isSoundEnabled() {
        return this.plugin.getEnderPearl().getConfig().getBoolean("sound.enabled", true);
    }

    private boolean isParticleEnabled() {
        return this.plugin.getEnderPearl().getConfig().getBoolean("particle.enabled", true);
    }

    private boolean isAdditionalParticleEnabled() {
        return this.plugin.getEnderPearl().getConfig().getBoolean("particle.additional-particle.enabled", true);
    }

    private Sound getSound(String path, String defaultSound) {
        String soundName = this.plugin.getEnderPearl().getConfig().getString(path, defaultSound);
        Registry soundRegistry = Bukkit.getRegistry(Sound.class);
        Sound sound = (Sound)soundRegistry.get(NamespacedKey.minecraft((String)soundName.toLowerCase().replace("_", ".")));
        if (sound == null) {
            sound = (Sound)soundRegistry.get(NamespacedKey.minecraft((String)defaultSound.toLowerCase().replace("_", ".")));
        }
        if (sound == null) {
            // empty if block
        }
        return sound;
    }

    private Particle getParticle(String path, String defaultParticle) {
        String particleName = this.plugin.getEnderPearl().getConfig().getString(path, defaultParticle);
        Registry particleRegistry = Bukkit.getRegistry(Particle.class);
        Particle particle = (Particle)particleRegistry.get(NamespacedKey.minecraft((String)particleName.toLowerCase().replace("_", ".")));
        if (particle == null) {
            particle = (Particle)particleRegistry.get(NamespacedKey.minecraft((String)defaultParticle.toLowerCase().replace("_", ".")));
        }
        if (particle == null) {
            try {
                particle = Particle.valueOf((String)defaultParticle);
            }
            catch (IllegalArgumentException e) {
                return Particle.PORTAL;
            }
        }
        if (this.requiresData(particle)) {
            return Particle.PORTAL;
        }
        return particle;
    }

    private boolean requiresData(Particle particle) {
        String name = particle.name();
        return name.equals("DUST") || name.equals("REDSTONE") || name.equals("DUST_COLOR_TRANSITION") || name.equals("VIBRATION") || name.equals("BLOCK_MARKER") || name.equals("FALLING_DUST") || name.equals("ITEM") || name.equals("BLOCK") || name.equals("SCULK_CHARGE");
    }

    private double getSoundVolume() {
        return this.plugin.getEnderPearl().getConfig().getDouble("sound.volume", 1.0);
    }

    private double getSoundPitch() {
        return this.plugin.getEnderPearl().getConfig().getDouble("sound.pitch", 1.0);
    }

    private int getParticleCount() {
        return this.plugin.getEnderPearl().getConfig().getInt("particle.count", 50);
    }

    private int getAdditionalParticleCount() {
        return this.plugin.getEnderPearl().getConfig().getInt("particle.additional-particle.count", 30);
    }
}

