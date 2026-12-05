package exe.gurbaksh.paycore.Manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.ColorUtils;
import exe.gurbaksh.core.FeatureModule;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.Configuration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class LangManager {
    private final FeatureModule plugin;
    private FileConfiguration langConfig;
    private File langFile;
    private final Map<String, String> messages;
    private boolean prefixEnabled;
    private String prefix;

    public LangManager(FeatureModule plugin) {
        this.plugin = plugin;
        this.messages = new HashMap<String, String>();
        this.loadLangFile();
    }

    private void loadLangFile() {
        this.langFile = new File(this.plugin.getDataFolder(), "lang.yml");
        if (!this.langFile.exists()) {
            this.plugin.saveResource("lang.yml", false);
        }
        this.langConfig = YamlConfiguration.loadConfiguration((File)this.langFile);
        InputStream defaultStream = this.plugin.getResource("lang.yml");
        if (defaultStream != null) {
            YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration((Reader)new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            this.langConfig.setDefaults((Configuration)defaultConfig);
        }
        this.loadAllMessages();
    }

    private void loadAllMessages() {
        this.messages.clear();
        this.prefixEnabled = this.langConfig.getBoolean("prefix-enable", false);
        this.prefix = this.getString("prefix", "&#00FF00&lPAY &7\u00bb ");
        this.messages.put("no_permission", this.getString("no-permission", "&cYou have no permission to use this command!"));
        this.messages.put("player_only", this.getString("player-only", "Only players can use this command!"));
        this.messages.put("player_not_found", this.getString("player-not-found", "&cPlayer not found!"));
        this.messages.put("reload_success", this.getString("reload-success", "&aPlugin successfully reloaded!"));
        this.messages.put("invalid_amount", this.getString("invalid-number", "&cInvalid number!"));
        this.messages.put("not_enough_money", this.getString("not-enough-money", "&cYou don't have enough money!"));
        this.messages.put("pay_self", this.getString("self-pay", "&cYou can't pay yourself!"));
        this.messages.put("transaction_failed", this.getString("transaction-failed", "&cTransaction failed! Please try again."));
        this.messages.put("clear-all-success", this.getString("clear-all-success", "&aAll balances have been cleared!"));
        this.messages.put("money_balance_self", this.getString("balance", "&7You have &#0bf52b%balance%"));
        this.messages.put("money_balance_other", this.getString("money_balance_other", "&#00A0FC%player% &7has &#0bf52b%balance%"));
        this.messages.put("pay_success_sender", this.getString("send", "&7You paid &#0bf52b%bal_send% &7to &#00A0FC%player%"));
        this.messages.put("pay_success_receiver", this.getString("received", "&7You received &#0bf52b%bal_received% &7from &#00A0FC%target_player%"));
        this.messages.put("eco_give_success", this.getString("given", "&7You gave &#0bf52b%bal_given% &7to &#00A0FC%player%"));
        this.messages.put("eco_take_success", this.getString("taken", "&7You took &#0bf52b%bal_taken% &7from &#00A0FC%player%"));
        this.messages.put("eco_set_success", this.getString("set", "&7You set &#00A0FC%player%'s &7money to &#0bf52b%bal_set%"));
        this.messages.put("eco_give_all", this.getString("eco-give-all", "&7You gave &#0bf52b%bal_given% &7to all players!"));
        this.messages.put("eco_take_all", this.getString("eco-take-all", "&7You took &#0bf52b%bal_taken% &7from all players!"));
        this.messages.put("pay_toggle_enabled", this.getString("pay-toggle-enabled", "&aYou have &lENABLED &aPayToggle! You can no longer receive payments."));
        this.messages.put("pay_toggle_disabled", this.getString("pay-toggle-disabled", "&cYou have &lDISABLED &cPayToggle! You can now receive payments again."));
        this.messages.put("pay_toggle_receiver_blocked", this.getString("pay-toggle-receiver-blocked", "&c%player% has disabled receiving payments!"));
        this.messages.put("pay_gui_toggle_enabled", this.getString("pay-gui-toggle-enabled", "&aYou have &lENABLED &aPayment GUI! You will now see a confirmation GUI before sending payments."));
        this.messages.put("pay_gui_toggle_disabled", this.getString("pay-gui-toggle-disabled", "&cYou have &lDISABLED &cPayment GUI! Payments will be sent immediately without confirmation."));
        this.messages.put("pay_usage", this.getString("command-usage", "&#00FF00&lPAY\n&#00FF00\u27a4 &f/pay <player> <amount>\n&#00FF00\u27a4 &f/bal\n&#00FF00\u27a4 &f/paytoggle\n&#00FF00\u27a4 &f/payguitoggle"));
        this.messages.put("pay_usage_admin", this.getString("command-usage-admin", "&#FF0000&lPAY ADMIN\n&#FF0000\u27a4 &f/pay reload\n&#FF0000\u27a4 &f/eco give <player> <amount>\n&#FF0000\u27a4 &f/eco take <player> <amount>\n&#FF0000\u27a4 &f/eco set <player> <amount>"));
        this.saveLangFile();
    }

    private String getString(String path, String defaultValue) {
        String value = this.langConfig.getString(path);
        if (value == null || value.isEmpty()) {
            this.langConfig.set(path, (Object)defaultValue);
            return defaultValue;
        }
        return value;
    }

    private void saveLangFile() {
        try {
            this.langConfig.save(this.langFile);
        }
        catch (Exception exception) { CoreLog.warn("LangManager", exception); }
    }

    public void reloadLang() {
        this.loadLangFile();
    }

    public String getMessage(String key) {
        return this.getMessage(key, null, false);
    }

    public String getMessage(String key, boolean noPrefix) {
        return this.getMessage(key, null, noPrefix);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        return this.getMessage(key, placeholders, false);
    }

    public String getMessage(String key, Map<String, String> placeholders, boolean noPrefix) {
        String message = this.messages.getOrDefault(key, "Message not found: " + key);
        message = this.replacePlaceholders(message);
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                message = message.replace("%" + entry.getKey() + "%", entry.getValue());
            }
        }
        if (noPrefix || this.isHelpMessage(key)) {
            return ColorUtils.color(message);
        }
        if (this.prefixEnabled && !key.equals("prefix") && !this.isHelpMessage(key)) {
            return ColorUtils.color(this.prefix + message);
        }
        return ColorUtils.color(message);
    }

    private boolean isHelpMessage(String key) {
        return key.contains("usage") || key.contains("_help") || key.contains("number_");
    }

    private String replacePlaceholders(String message) {
        return message.replace("%balance%", "%balance%").replace("%bal_send%", "%amount%").replace("%bal_received%", "%amount%").replace("%bal_given%", "%amount%").replace("%bal_taken%", "%amount%").replace("%bal_set%", "%amount%").replace("%target_player%", "%sender%").replace("$ $", "$").replace("$$", "$");
    }

    public String getNoPermission() {
        return this.getMessage("no_permission");
    }

    public String getPlayerNotFound() {
        return this.getMessage("player_not_found");
    }

    public String getPlayerOnly() {
        return this.getMessage("player_only");
    }

    public String getInvalidAmount() {
        return this.getMessage("invalid_amount");
    }

    public String getAmountPositive() {
        return this.getMessage("invalid_amount");
    }

    public String getAmountTooLarge() {
        return this.getMessage("invalid_amount");
    }

    public String getAmountTooSmall() {
        return this.getMessage("invalid_amount");
    }

    public String getNotEnoughMoney() {
        return this.getMessage("not_enough_money");
    }

    public String getTransactionFailed() {
        return this.getMessage("transaction_failed");
    }

    public String getClearAllSuccess() {
        return this.getMessage("clear-all-success");
    }

    public String getEcoGiveAll(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_give_all", placeholders);
    }

    public String getEcoTakeAll(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_take_all", placeholders);
    }

    public String getPrefix() {
        return ColorUtils.color(this.prefix);
    }

    public boolean isPrefixEnabled() {
        return this.prefixEnabled;
    }

    public String getPayToggleEnabled() {
        return this.getMessage("pay_toggle_enabled");
    }

    public String getPayToggleDisabled() {
        return this.getMessage("pay_toggle_disabled");
    }

    public String getPayToggleReceiverBlocked(String playerName) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player", playerName);
        return this.getMessage("pay_toggle_receiver_blocked", placeholders);
    }

    public String getPayGuiToggleEnabled() {
        return this.getMessage("pay_gui_toggle_enabled");
    }

    public String getPayGuiToggleDisabled() {
        return this.getMessage("pay_gui_toggle_disabled");
    }

    public String getMoneyBalanceSelf(String balance) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("balance", balance);
        return this.getMessage("money_balance_self", placeholders);
    }

    public String getMoneyBalanceSelfActionBar(String balance) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("balance", balance);
        return this.getMessage("money_balance_self", placeholders, true);
    }

    public String getMoneyBalanceOther(String player, String balance) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player", player);
        placeholders.put("balance", balance);
        return this.getMessage("money_balance_other", placeholders);
    }

    public String getMoneyBalanceOtherActionBar(String player, String balance) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("player", player);
        placeholders.put("balance", balance);
        return this.getMessage("money_balance_other", placeholders, true);
    }

    public String getPaySuccessSender(String amount, String player) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("player", player);
        return this.getMessage("pay_success_sender", placeholders);
    }

    public String getPaySuccessReceiver(String amount, String sender) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("sender", sender);
        return this.getMessage("pay_success_receiver", placeholders);
    }

    public String getPaySuccessReceiverActionBar(String amount, String sender) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("sender", sender);
        return this.getMessage("pay_success_receiver", placeholders, true);
    }

    public String getEcoGiveSuccess(String amount, String player) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("player", player);
        return this.getMessage("eco_give_success", placeholders);
    }

    public String getEcoGiveReceiver(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_give_receiver", placeholders);
    }

    public String getEcoGiveReceiverActionBar(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_give_receiver", placeholders, true);
    }

    public String getEcoTakeSuccess(String amount, String player) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("player", player);
        return this.getMessage("eco_take_success", placeholders);
    }

    public String getEcoTakeReceiver(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_take_receiver", placeholders);
    }

    public String getEcoTakeReceiverActionBar(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_take_receiver", placeholders, true);
    }

    public String getEcoSetSuccess(String amount, String player) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        placeholders.put("player", player);
        return this.getMessage("eco_set_success", placeholders);
    }

    public String getEcoSetReceiver(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_set_receiver", placeholders);
    }

    public String getEcoSetReceiverActionBar(String amount) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("amount", amount);
        return this.getMessage("eco_set_receiver", placeholders, true);
    }

    public String getPayUsage() {
        return this.getMessage("pay_usage", true);
    }

    public String getPayUsageAdmin() {
        return this.getMessage("pay_usage_admin", true);
    }

    public String getEcoInvalidOperation() {
        return this.getMessage("eco_invalid_operation", true);
    }

    public String getReloadSuccess() {
        return this.getMessage("reload_success");
    }

    public String getNumberUsage(String examples) {
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("examples", examples);
        return this.getMessage("number_usage", placeholders, true) + "\n" + this.getMessage("number_normal", null, true) + "\n" + this.getMessage("number_abbreviations", placeholders, true);
    }
}

