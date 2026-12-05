package exe.gurbaksh.crates.manager;

import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.crates.Crates;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class LangManager {
    private final Crates plugin;
    private YamlConfiguration langConfig;
    private String prefix;
    private boolean prefixEnabled;
    private final Map<String, String> messages = new HashMap<String, String>();

    public LangManager(Crates plugin) {
        this.plugin = plugin;
        this.loadLanguage();
    }

    public void loadLanguage() {
        String commandUsage;
        File langFile;
        File langDir = new File(this.plugin.getDataFolder(), "lang");
        if (!langDir.exists()) {
            langDir.mkdirs();
        }
        if (!(langFile = new File(langDir, "lang.yml")).exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)langFile);
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enabled", false);
        this.prefix = ColorUtils.color(this.langConfig.getString("prefix", "&#7afc00&lCRATES &7\u00bb "));
        this.loadMessage("messages.no-permission");
        this.loadMessage("messages.player-only");
        this.loadMessage("messages.reloaded");
        this.loadMessage("messages.invalid-usage");
        this.loadMessage("messages.crate-not-found");
        this.loadMessage("messages.invalid-amount");
        this.loadMessage("messages.player-not-found");
        this.loadMessage("messages.bind");
        this.loadMessage("messages.unbind");
        this.loadMessage("messages.no-crate-bind");
        this.loadMessage("messages.no-block");
        this.loadMessage("messages.effect-set");
        this.loadMessage("messages.effect-removed");
        this.loadMessage("messages.invalid-effect");
        this.loadMessage("messages.no-key");
        this.loadMessage("messages.received-keys");
        this.loadMessage("messages.given-keys");
        this.loadMessage("messages.removed-keys");
        this.loadMessage("messages.removed-all-keys");
        this.loadMessage("messages.inventory-full");
        this.loadMessage("messages.no-rewards");
        this.loadMessage("messages.reward-received");
        this.loadMessage("messages.no-players-online");
        this.loadMessage("messages.invalid-type");
        this.loadMessage("messages.keyall-success");
        this.loadMessage("messages.crate-already-exists");
        this.loadMessage("messages.crate-created");
        this.loadMessage("messages.crate-create-failed");
        this.loadMessage("messages.crate-removed");
        this.loadMessage("messages.crate-remove-partial");
        this.loadMessage("messages.crate-delete-failed");
        this.loadMessage("messages.key-create-failed");
        this.loadMessage("messages.key-delete-failed");
        String listCrates = this.langConfig.getString("list-crates");
        if (listCrates != null) {
            this.messages.put("list-crates", ColorUtils.color(listCrates));
        }
        if ((commandUsage = this.langConfig.getString("command-usage")) != null) {
            this.messages.put("command-usage", ColorUtils.color(commandUsage));
        }
    }

    private void loadMessage(String path) {
        String message = this.langConfig.getString(path);
        if (message != null) {
            this.messages.put(path, ColorUtils.color(message));
        }
    }

    public String getMessage(String path, Object ... placeholders) {
        String message = this.messages.getOrDefault(path, path);
        if (placeholders.length > 0) {
            for (int i = 0; i < placeholders.length; i += 2) {
                if (i + 1 >= placeholders.length) continue;
                String key = "%" + String.valueOf(placeholders[i]) + "%";
                String value = String.valueOf(placeholders[i + 1]);
                message = message.replace(key, value);
            }
        }
        if (this.prefixEnabled && !path.equals("list-crates") && !path.equals("command-usage")) {
            return this.prefix + message;
        }
        return message;
    }

    public void sendMessage(Player player, String path, Object ... placeholders) {
        String message = this.getMessage(path, placeholders);
        if (message != null && !message.isEmpty()) {
            player.sendMessage(message);
        }
    }

    public void sendHelp(Player player) {
        String help = this.getMessage("command-usage", new Object[0]);
        for (String line : help.split("\n")) {
            player.sendMessage(line);
        }
    }

    public void sendList(Player player, String crates, String effect) {
        String list = this.getMessage("list-crates", "crates", crates, "effect", effect);
        for (String line : list.split("\n")) {
            player.sendMessage(line);
        }
    }

    public String getPrefix() {
        return this.prefix;
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }
}

