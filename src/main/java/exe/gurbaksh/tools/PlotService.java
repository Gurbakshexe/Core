package exe.gurbaksh.tools;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.CoreBridge;
import exe.gurbaksh.tools.Tools;
import java.lang.reflect.Method;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class PlotService {
    private final Tools plugin;
    private Boolean plotSquaredEnabled = null;
    private Object plotSquaredInstance = null;
    private Method getPlotAreaManagerMethod = null;
    private Method getPlotAreaMethod = null;
    private Method getPlotAtMethod = null;
    private Method isOwnerMethod = null;
    private Method isAddedMethod = null;
    private Method getOwnerMethod = null;
    private Method wrapPlayerMethod = null;
    private Method getUUIDMethod = null;

    public PlotService(Tools plugin) {
        this.plugin = plugin;
    }

    public boolean canBuild(Player player, Location location) {
        if (this.plotSquaredEnabled == null) {
            this.checkPlotSquared();
        }
        if (!this.plotSquaredEnabled.booleanValue()) {
            return true;
        }
        try {
            return this.checkPlotBuild(player, location);
        }
        catch (Throwable t) {
            this.plotSquaredEnabled = false;
            return true;
        }
    }

    private void checkPlotSquared() {
        try {
            Plugin plotPlugin = CoreBridge.getPlugin(this.plugin.getServer().getPluginManager(), "PlotSquared");
            this.plotSquaredEnabled = plotPlugin != null && plotPlugin.isEnabled();
            if (this.plotSquaredEnabled.booleanValue()) {
                this.initReflectionMethods();
            }
        }
        catch (Throwable t) {
            this.plotSquaredEnabled = false;
        }
    }

    private void initReflectionMethods() {
        try {
            Class<?> plotSquaredClass = Class.forName("com.plotsquared.core.PlotSquared");
            Method platformMethod = plotSquaredClass.getMethod("platform", new Class[0]);
            Object platform = platformMethod.invoke(null, new Object[0]);
            this.getPlotAreaManagerMethod = platform.getClass().getMethod("getPlotAreaManager", new Class[0]);
            Object plotAreaManager = this.getPlotAreaManagerMethod.invoke(platform, new Object[0]);
            Class<?> plotAreaManagerClass = plotAreaManager.getClass();
            try {
                this.getPlotAreaMethod = plotAreaManagerClass.getMethod("getPlotArea", Location.class);
            }
            catch (NoSuchMethodException e) {
                try {
                    this.getPlotAreaMethod = plotAreaManagerClass.getMethod("getPlotArea", String.class, Integer.TYPE, Integer.TYPE);
                }
                catch (NoSuchMethodException noSuchMethodException) { CoreLog.debug("PlotService", noSuchMethodException); }
            }
            Class<?> plotClass = Class.forName("com.plotsquared.core.plot.Plot");
            Class<?> plotAreaClass = Class.forName("com.plotsquared.core.plot.PlotArea");
            try {
                this.getPlotAtMethod = plotAreaClass.getMethod("getPlotAt", Location.class);
            }
            catch (NoSuchMethodException e) {
                try {
                    this.getPlotAtMethod = plotAreaClass.getMethod("getPlot", Location.class);
                }
                catch (NoSuchMethodException noSuchMethodException) { CoreLog.debug("PlotService", noSuchMethodException); }
            }
            this.isOwnerMethod = plotClass.getMethod("isOwner", UUID.class);
            this.isAddedMethod = plotClass.getMethod("isAdded", UUID.class);
            this.getOwnerMethod = plotClass.getMethod("getOwner", new Class[0]);
            Class<?> plotPlayerClass = Class.forName("com.plotsquared.core.player.PlotPlayer");
            try {
                this.wrapPlayerMethod = plotPlayerClass.getMethod("wrap", Player.class);
            }
            catch (NoSuchMethodException e) {
                try {
                    this.wrapPlayerMethod = plotPlayerClass.getMethod("from", Player.class);
                }
                catch (NoSuchMethodException noSuchMethodException) { CoreLog.debug("PlotService", noSuchMethodException); }
            }
            this.getUUIDMethod = plotPlayerClass.getMethod("getUUID", new Class[0]);
        }
        catch (Throwable t) {
            this.plotSquaredEnabled = false;
        }
    }

    private boolean checkPlotBuild(Player player, Location location) {
        try {
            Object plotPlayer = this.wrapPlayerMethod.invoke(null, player);
            UUID playerUUID = (UUID)this.getUUIDMethod.invoke(plotPlayer, new Object[0]);
            Object plotSquared = Class.forName("com.plotsquared.core.PlotSquared").getMethod("platform", new Class[0]).invoke(null, new Object[0]);
            Object plotAreaManager = this.getPlotAreaManagerMethod.invoke(plotSquared, new Object[0]);
            Object plotArea = null;
            plotArea = this.getPlotAreaMethod.getParameterCount() == 1 ? this.getPlotAreaMethod.invoke(plotAreaManager, location) : this.getPlotAreaMethod.invoke(plotAreaManager, location.getWorld().getName(), location.getBlockX(), location.getBlockZ());
            if (plotArea == null) {
                return true;
            }
            Object plot = this.getPlotAtMethod.invoke(plotArea, location);
            if (plot == null) {
                return true;
            }
            boolean isOwner = (Boolean)this.isOwnerMethod.invoke(plot, playerUUID);
            if (isOwner) {
                return true;
            }
            boolean isAdded = (Boolean)this.isAddedMethod.invoke(plot, playerUUID);
            if (isAdded) {
                return true;
            }
            return player.hasPermission("plots.admin.build");
        }
        catch (Throwable t) {
            return true;
        }
    }

    public boolean isInPlot(Location location) {
        if (this.plotSquaredEnabled == null) {
            this.checkPlotSquared();
        }
        if (!this.plotSquaredEnabled.booleanValue()) {
            return false;
        }
        try {
            Object plotSquared = Class.forName("com.plotsquared.core.PlotSquared").getMethod("platform", new Class[0]).invoke(null, new Object[0]);
            Object plotAreaManager = this.getPlotAreaManagerMethod.invoke(plotSquared, new Object[0]);
            Object plotArea = null;
            plotArea = this.getPlotAreaMethod.getParameterCount() == 1 ? this.getPlotAreaMethod.invoke(plotAreaManager, location) : this.getPlotAreaMethod.invoke(plotAreaManager, location.getWorld().getName(), location.getBlockX(), location.getBlockZ());
            if (plotArea == null) {
                return false;
            }
            Object plot = this.getPlotAtMethod.invoke(plotArea, location);
            return plot != null;
        }
        catch (Throwable t) {
            return false;
        }
    }

    public UUID getPlotOwner(Location location) {
        if (this.plotSquaredEnabled == null) {
            this.checkPlotSquared();
        }
        if (!this.plotSquaredEnabled.booleanValue()) {
            return null;
        }
        try {
            Object plotSquared = Class.forName("com.plotsquared.core.PlotSquared").getMethod("platform", new Class[0]).invoke(null, new Object[0]);
            Object plotAreaManager = this.getPlotAreaManagerMethod.invoke(plotSquared, new Object[0]);
            Object plotArea = null;
            plotArea = this.getPlotAreaMethod.getParameterCount() == 1 ? this.getPlotAreaMethod.invoke(plotAreaManager, location) : this.getPlotAreaMethod.invoke(plotAreaManager, location.getWorld().getName(), location.getBlockX(), location.getBlockZ());
            if (plotArea == null) {
                return null;
            }
            Object plot = this.getPlotAtMethod.invoke(plotArea, location);
            if (plot == null) {
                return null;
            }
            Object ownerObj = this.getOwnerMethod.invoke(plot, new Object[0]);
            if (ownerObj == null) {
                return null;
            }
            if (ownerObj instanceof UUID) {
                return (UUID)ownerObj;
            }
            return null;
        }
        catch (Throwable t) {
            return null;
        }
    }

    public boolean isPlotSquaredEnabled() {
        if (this.plotSquaredEnabled == null) {
            this.checkPlotSquared();
        }
        return this.plotSquaredEnabled;
    }
}

