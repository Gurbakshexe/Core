package exe.gurbaksh.order;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.FeatureModule;
import exe.gurbaksh.order.gui.CollectItemsGUI;
import exe.gurbaksh.order.gui.ConfirmCancelGUI;
import exe.gurbaksh.order.gui.ConfirmDeliveryGUI;
import exe.gurbaksh.order.gui.EditOrderGUI;
import exe.gurbaksh.order.gui.OrderChatListener;
import exe.gurbaksh.order.gui.OrderDeliveryGUI;
import exe.gurbaksh.order.gui.OrderGUI;
import exe.gurbaksh.order.manager.CollectItemsManager;
import exe.gurbaksh.order.manager.ConfirmCancelManager;
import exe.gurbaksh.order.manager.ConfirmDeliveryManager;
import exe.gurbaksh.order.manager.DataManager;
import exe.gurbaksh.order.manager.EditOrderManager;
import exe.gurbaksh.order.manager.LangManager;
import exe.gurbaksh.order.manager.MaterialsManager;
import exe.gurbaksh.order.manager.OrderDeliveryManager;
import exe.gurbaksh.order.manager.OrderManager;
import exe.gurbaksh.order.manager.SignManager;
import exe.gurbaksh.order.manager.SoundManager;
import exe.gurbaksh.order.commands.OrderCommand;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

public final class Order
extends FeatureModule {
    private static Order instance;
    private OrderManager orderManager;
    private MaterialsManager materialsManager;
    private OrderGUI orderGUI;
    private OrderDeliveryManager deliveryManager;
    private OrderDeliveryGUI deliveryGUI;
    private EditOrderManager editOrderManager;
    private EditOrderGUI editOrderGUI;
    private CollectItemsManager collectItemsManager;
    private CollectItemsGUI collectItemsGUI;
    private OrderChatListener chatListener;
    private DataManager dataManager;
    private ConfirmDeliveryManager confirmDeliveryManager;
    private ConfirmDeliveryGUI confirmDeliveryGUI;
    private ConfirmCancelManager confirmCancelManager;
    private ConfirmCancelGUI confirmCancelGUI;
    private SoundManager soundManager;
    private LangManager langManager;
    private SignManager signManager;
    private boolean isFolia = false;

    @Override
    public void onEnable() {
        File guiFolder;
        instance = this;
        this.isFolia = this.checkFolia();
        if (!this.getDataFolder().exists()) {
            this.getDataFolder().mkdirs();
        }
        if (!(guiFolder = new File(this.getDataFolder(), "gui")).exists()) {
            guiFolder.mkdirs();
        }
        this.saveDefaultConfig();
        this.saveResourceIfNotExists("order-view.yml", guiFolder);
        this.saveResourceIfNotExists("your-orders.yml", guiFolder);
        this.saveResourceIfNotExists("new-order.yml", guiFolder);
        this.saveResourceIfNotExists("list-materials.yml", guiFolder);
        this.saveResourceIfNotExists("edit-order.yml", guiFolder);
        this.saveResourceIfNotExists("collect-items.yml", guiFolder);
        this.saveResourceIfNotExists("confirm-delivery.yml", guiFolder);
        this.saveResourceIfNotExists("confirm-cancel.yml", guiFolder);
        File itemsFile = new File(this.getDataFolder(), "items.yml");
        if (!itemsFile.exists()) {
            try {
                this.saveResource("items.yml", false);
            }
            catch (IllegalArgumentException e) {
                try {
                    itemsFile.createNewFile();
                }
                catch (IOException iOException) { CoreLog.warn("Order", iOException); }
            }
        }
        this.dataManager = new DataManager(this);
        this.materialsManager = new MaterialsManager(this);
        this.orderManager = new OrderManager(this, this.dataManager);
        this.editOrderManager = new EditOrderManager(this);
        this.collectItemsManager = new CollectItemsManager(this);
        this.confirmDeliveryManager = new ConfirmDeliveryManager(this);
        this.confirmCancelManager = new ConfirmCancelManager(this);
        this.soundManager = new SoundManager(this);
        this.langManager = new LangManager(this);
        this.signManager = new SignManager(this);
        this.deliveryManager = new OrderDeliveryManager(this, this.orderManager);
        this.deliveryGUI = new OrderDeliveryGUI(this, this.orderManager, this.deliveryManager, this.materialsManager);
        this.editOrderGUI = new EditOrderGUI(this, this.editOrderManager, this.orderManager, this.materialsManager, this.deliveryGUI);
        this.orderGUI = new OrderGUI(this, this.orderManager, this.materialsManager, this.editOrderGUI);
        this.collectItemsGUI = new CollectItemsGUI(this, this.collectItemsManager, this.orderManager, this.orderGUI);
        this.confirmDeliveryGUI = new ConfirmDeliveryGUI(this, this.orderManager, this.deliveryManager, this.materialsManager, this.confirmDeliveryManager, this.orderGUI);
        this.confirmCancelGUI = new ConfirmCancelGUI(this, this.orderManager, this.confirmCancelManager, this.editOrderGUI);
        this.chatListener = new OrderChatListener(this, this.orderGUI);
        this.registerCommands();
        this.getServer().getPluginManager().registerEvents((Listener)this.orderGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.deliveryGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.editOrderGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.collectItemsGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.confirmDeliveryGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.confirmCancelGUI, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.chatListener, (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)this.signManager, (Plugin)this);
        if (this.orderManager.hasEconomy()) {
            // empty if block
        }
        if (this.orderManager.hasEconomy()) {
            // empty if block
        }
    }

    private void registerCommands() {
        try {
            List<String> aliases;
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap)commandMapField.get(Bukkit.getServer());
            try {
                Field knownCommandsField = SimpleCommandMap.class.getDeclaredField("knownCommands");
                knownCommandsField.setAccessible(true);
                Map knownCommands = (Map)knownCommandsField.get(commandMap);
                knownCommands.remove("order");
                knownCommands.remove("core:order");
                aliases = this.getConfig().getStringList("command-aliases");
                for (String alias : aliases) {
                    knownCommands.remove(alias);
                    knownCommands.remove("core:" + alias);
                }
            }
            catch (Exception knownCommandsField) { CoreLog.warn("Order", knownCommandsField); }
            OrderCommand executor = new OrderCommand(this, this.orderGUI);
            PluginCommand mainCommand = this.createCommand("order");
            if (mainCommand != null) {
                mainCommand.setExecutor((CommandExecutor)executor);
                mainCommand.setTabCompleter((TabCompleter)executor);
                mainCommand.setPermission("order.use");
                mainCommand.setUsage("/order");
                mainCommand.setLabel("order");
                mainCommand.setAliases(new ArrayList());
                commandMap.register("core", (Command)mainCommand);
            }
            aliases = this.getConfig().getStringList("command-aliases");
            for (String alias : aliases) {
                PluginCommand aliasCommand;
                if (alias.equals("order") || (aliasCommand = this.createCommand(alias)) == null) continue;
                aliasCommand.setExecutor((CommandExecutor)executor);
                aliasCommand.setTabCompleter((TabCompleter)executor);
                aliasCommand.setPermission("order.use");
                aliasCommand.setUsage("/" + alias);
                aliasCommand.setLabel(alias);
                aliasCommand.setAliases(new ArrayList());
                commandMap.register("core", (Command)aliasCommand);
            }
        }
        catch (Exception e) {
            CoreLog.error("Order", e);
        }
    }

    private PluginCommand createCommand(String name) {
        try {
            Constructor constructor = PluginCommand.class.getDeclaredConstructor(String.class, Plugin.class);
            constructor.setAccessible(true);
            return (PluginCommand)constructor.newInstance(name, this);
        }
        catch (Exception e) {
            return null;
        }
    }

    @Override
    public void onDisable() {
        if (this.dataManager != null) {
            this.dataManager.close();
        }
        if (this.orderManager != null) {
            this.orderManager.onDisable();
        }
        if (this.signManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                this.signManager.closeSession(player);
            }
        }
    }

    public static Order getInstance() {
        return instance;
    }

    public OrderManager getOrderManager() {
        return this.orderManager;
    }

    public MaterialsManager getMaterialsManager() {
        return this.materialsManager;
    }

    public OrderGUI getOrderGUI() {
        return this.orderGUI;
    }

    public OrderDeliveryManager getDeliveryManager() {
        return this.deliveryManager;
    }

    public OrderDeliveryGUI getDeliveryGUI() {
        return this.deliveryGUI;
    }

    public EditOrderManager getEditOrderManager() {
        return this.editOrderManager;
    }

    public EditOrderGUI getEditOrderGUI() {
        return this.editOrderGUI;
    }

    public CollectItemsManager getCollectItemsManager() {
        return this.collectItemsManager;
    }

    public CollectItemsGUI getCollectItemsGUI() {
        return this.collectItemsGUI;
    }

    public DataManager getDataManager() {
        return this.dataManager;
    }

    public ConfirmDeliveryManager getConfirmDeliveryManager() {
        return this.confirmDeliveryManager;
    }

    public ConfirmDeliveryGUI getConfirmDeliveryGUI() {
        return this.confirmDeliveryGUI;
    }

    public ConfirmCancelManager getConfirmCancelManager() {
        return this.confirmCancelManager;
    }

    public ConfirmCancelGUI getConfirmCancelGUI() {
        return this.confirmCancelGUI;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public LangManager getLangManager() {
        return this.langManager;
    }

    public SignManager getSignManager() {
        return this.signManager;
    }

    public boolean isFolia() {
        return this.isFolia;
    }

    private boolean checkFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    private void saveResourceIfNotExists(String fileName, File folder) {
        File file = new File(folder, fileName);
        if (!file.exists()) {
            try {
                this.saveResource("gui/" + fileName, false);
            }
            catch (IllegalArgumentException e) {
                try {
                    file.createNewFile();
                }
                catch (IOException iOException) { CoreLog.warn("Order", iOException); }
            }
        }
    }

    public void reloadAll() {
        this.reloadConfig();
        if (this.langManager != null) {
            this.langManager.reload();
        }
        if (this.soundManager != null) {
            this.soundManager.reload();
        }
        if (this.signManager != null) {
            this.signManager.reloadConfig();
        }
        if (this.orderManager != null) {
            this.orderManager.reloadConfigs();
        }
        if (this.materialsManager != null) {
            this.materialsManager.reloadConfig();
        }
        if (this.editOrderManager != null) {
            this.editOrderManager.reloadConfig();
        }
        if (this.collectItemsManager != null) {
            this.collectItemsManager.reloadConfig();
        }
        if (this.confirmDeliveryManager != null) {
            this.confirmDeliveryManager.reloadConfig();
        }
        if (this.confirmCancelManager != null) {
            this.confirmCancelManager.reloadConfig();
        }
        if (this.orderGUI != null && this.orderGUI.getOrderViewHandler() != null) {
            this.orderGUI.getOrderViewHandler().reload();
        }
        if (this.orderGUI != null) {
            // empty if block
        }
    }
}

