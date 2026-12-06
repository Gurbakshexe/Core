package exe.gurbaksh.paycore.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.core.utils.NumberFormatting;
import exe.gurbaksh.paycore.manager.ConfigManager;
import exe.gurbaksh.paycore.manager.DataManager;
import exe.gurbaksh.paycore.manager.LangManager;
import exe.gurbaksh.paycore.Paycore;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class MoneyManager
implements Economy {
    private final Paycore plugin;
    private final ConfigManager configManager;
    private final DataManager dataManager;
    private final LangManager langManager;
    private final DecimalFormat decimalFormat;
    private final Map<String, Double> abbreviationMultipliers;
    private final Pattern numberPattern;
    private final Map<UUID, Double> balanceCache;
    private long lastCacheClear = System.currentTimeMillis();
    private final Random random = new Random();

    public MoneyManager(Paycore plugin, ConfigManager configManager, DataManager dataManager, LangManager langManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.dataManager = dataManager;
        this.langManager = langManager;
        this.decimalFormat = configManager.getDecimalFormat();
        this.abbreviationMultipliers = new ConcurrentHashMap<String, Double>();
        this.numberPattern = Pattern.compile("^([0-9]+(\\.[0-9]+)?)([a-zA-Z]+)$");
        this.balanceCache = new ConcurrentHashMap<UUID, Double>();
        this.initializeMultipliers();
    }

    private void initializeMultipliers() {
        this.abbreviationMultipliers.put("k", 1000.0);
        this.abbreviationMultipliers.put("m", 1000000.0);
        this.abbreviationMultipliers.put("b", 1.0E9);
        this.abbreviationMultipliers.put("t", 1.0E12);
    }

    private void clearOldCache() {
        if (System.currentTimeMillis() - this.lastCacheClear > 120000L) {
            if (!this.balanceCache.isEmpty() && this.random.nextInt(5) == 0) {
                Iterator<UUID> iterator = this.balanceCache.keySet().iterator();
                int toRemove = Math.max(1, this.balanceCache.size() / 5);
                for (int removed = 0; iterator.hasNext() && removed < toRemove; ++removed) {
                    iterator.next();
                    iterator.remove();
                }
            }
            this.lastCacheClear = System.currentTimeMillis();
        }
    }

    private static EconomyResponse banksUnsupported() {
        return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.NOT_IMPLEMENTED, "Paycore does not support banks");
    }

    /** Exact-name lookup: Bukkit.getPlayer(String) matches prefixes, which could debit the wrong player. */
    private static Player onlineExact(String name) {
        return name == null ? null : Bukkit.getPlayerExact(name);
    }

    @Override
    public boolean isEnabled() {
        return this.plugin != null && this.plugin.isEnabled();
    }

    @Override
    public String getName() {
        return "Paycore";
    }

    @Override
    public boolean hasBankSupport() {
        return false;
    }

    @Override
    public int fractionalDigits() {
        return -1;
    }

    @Override
    public String format(double amount) {
        return this.formatMoney(amount);
    }

    @Override
    public String currencyNamePlural() {
        return "$";
    }

    @Override
    public String currencyNameSingular() {
        return "$";
    }

    @Override
    public boolean hasAccount(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return false;
        }
        Player player = MoneyManager.onlineExact(playerName);
        if (player != null) {
            return this.hasAccount((OfflinePlayer)player);
        }
        return this.dataManager.playerExists(playerName);
    }

    @Override
    public boolean hasAccount(OfflinePlayer player) {
        if (player == null) {
            return false;
        }
        return this.dataManager.playerExists(player.getUniqueId());
    }

    @Override
    public boolean hasAccount(String playerName, String worldName) {
        return this.hasAccount(playerName);
    }

    @Override
    public boolean hasAccount(OfflinePlayer player, String worldName) {
        return this.hasAccount(player);
    }

    @Override
    public double getBalance(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return 0.0;
        }
        this.clearOldCache();
        Player player = MoneyManager.onlineExact(playerName);
        if (player != null) {
            return this.getBalance(player);
        }
        if (this.dataManager.playerExists(playerName)) {
            return this.getBalanceByName(playerName);
        }
        return this.configManager.getDefaultBalance();
    }

    @Override
    public double getBalance(String playerName, String world) {
        return this.getBalance(playerName);
    }

    @Override
    public double getBalance(OfflinePlayer player, String world) {
        return this.getBalance(player);
    }

    @Override
    public boolean has(String playerName, double amount) {
        return this.getBalance(playerName) >= amount;
    }

    @Override
    public boolean has(OfflinePlayer player, double amount) {
        return this.getBalance(player) >= amount;
    }

    @Override
    public boolean has(String playerName, String worldName, double amount) {
        return this.has(playerName, amount);
    }

    @Override
    public boolean has(OfflinePlayer player, String worldName, double amount) {
        return this.has(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, double amount) {
        UUID uuid;
        if (playerName == null || playerName.trim().isEmpty()) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getPlayerNotFound());
        }
        if (!(amount >= 0.0) || !Double.isFinite(amount)) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getAmountPositive());
        }
        Player player = MoneyManager.onlineExact(playerName);
        if (player != null) {
            return this.withdrawPlayer(player, amount);
        }
        if (this.dataManager.playerExists(playerName) && (uuid = this.dataManager.getUUIDFromName(playerName)) != null) {
            double balance = this.getBalanceByName(playerName);
            if (balance < amount) {
                return new EconomyResponse(0.0, balance, EconomyResponse.ResponseType.FAILURE, this.langManager.getNotEnoughMoney());
            }
            boolean success = this.withdrawDirect(uuid, playerName, amount, "Outgoing Withdrawal");
            if (success) {
                double newBalance = balance - amount;
                this.balanceCache.put(uuid, newBalance);
                return new EconomyResponse(amount, newBalance, EconomyResponse.ResponseType.SUCCESS, null);
            }
        }
        return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getPlayerNotFound());
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, String worldName, double amount) {
        return this.withdrawPlayer(playerName, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, String worldName, double amount) {
        return this.withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, double amount) {
        boolean success;
        UUID uuid;
        if (playerName == null || playerName.trim().isEmpty()) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getPlayerNotFound());
        }
        if (!(amount >= 0.0) || !Double.isFinite(amount)) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getAmountPositive());
        }
        Player player = MoneyManager.onlineExact(playerName);
        if (player != null) {
            return this.depositPlayer(player, amount);
        }
        if (this.dataManager.playerExists(playerName) && (uuid = this.dataManager.getUUIDFromName(playerName)) != null && (success = this.depositDirect(uuid, playerName, amount, "Incoming Deposit"))) {
            double newBalance = this.getBalanceDirect(uuid, playerName);
            this.balanceCache.put(uuid, newBalance);
            return new EconomyResponse(amount, newBalance, EconomyResponse.ResponseType.SUCCESS, null);
        }
        return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, this.langManager.getPlayerNotFound());
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, String worldName, double amount) {
        return this.depositPlayer(playerName, amount);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, String worldName, double amount) {
        return this.depositPlayer(player, amount);
    }

    @Override
    public EconomyResponse createBank(String s, String s1) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse createBank(String s, OfflinePlayer offlinePlayer) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse deleteBank(String s) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse bankBalance(String s) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse bankHas(String s, double v) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse bankWithdraw(String s, double v) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse bankDeposit(String s, double v) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse isBankOwner(String s, String s1) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse isBankOwner(String s, OfflinePlayer offlinePlayer) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse isBankMember(String s, String s1) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public EconomyResponse isBankMember(String s, OfflinePlayer offlinePlayer) {
        return MoneyManager.banksUnsupported();
    }

    @Override
    public List<String> getBanks() {
        return List.of();
    }

    @Override
    public boolean createPlayerAccount(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return false;
        }
        Player player = MoneyManager.onlineExact(playerName);
        if (player != null) {
            return this.createPlayerAccount((OfflinePlayer)player);
        }
        if (this.dataManager.playerExists(playerName)) {
            return true;
        }
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
        this.getPlayerDataDirect(uuid, playerName);
        return true;
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player) {
        if (player == null) {
            return false;
        }
        this.getPlayerDataDirect(player.getUniqueId(), player.getName());
        return true;
    }

    @Override
    public boolean createPlayerAccount(String playerName, String worldName) {
        return this.createPlayerAccount(playerName);
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player, String worldName) {
        return this.createPlayerAccount(player);
    }

    private DataManager.PlayerData getPlayerDataDirect(UUID uuid, String currentPlayerName) {
        return this.dataManager.getPlayerData(uuid, currentPlayerName);
    }

    public double getBalanceByName(String playerName) {
        UUID uuid;
        if (this.dataManager.playerExists(playerName) && (uuid = this.dataManager.getUUIDFromName(playerName)) != null) {
            return this.getBalanceDirect(uuid, playerName);
        }
        return this.configManager.getDefaultBalance();
    }

    public String formatMoney(double amount) {
        if (this.configManager.isAbbreviationsEnabled() && Math.abs(amount) >= 1000.0) {
            return this.formatWithAbbreviations(amount);
        }
        return this.formatPlain(amount);
    }

    private String formatWithAbbreviations(double amount) {
        double formattedAmount;
        String[] units = new String[]{"K", "M", "B", "T"};
        int index = -1;
        for (formattedAmount = Math.abs(amount); formattedAmount >= 1000.0 && index < units.length - 1; formattedAmount /= 1000.0, ++index) {
        }
        if (index >= 0) {
            String sign = amount < 0.0 ? "-" : "";
            return this.getCurrencySymbol() + sign + NumberFormatting.format(this.decimalFormat, formattedAmount) + units[index];
        }
        return this.formatPlain(amount);
    }

    public String formatPlain(double amount) {
        return this.getCurrencySymbol() + NumberFormatting.format(this.decimalFormat, amount);
    }

    public String formatDetailed(double amount) {
        String abbreviated = this.formatMoney(amount);
        if (!this.configManager.isAbbreviationsEnabled() || Math.abs(amount) >= 1000.0) {
            // empty if block
        }
        return abbreviated;
    }

    private String getCurrencySymbol() {
        return "$";
    }

    public double parseNumber(String input) throws NumberFormatException {
        if (input == null || input.trim().isEmpty()) {
            throw new NumberFormatException(this.langManager.getMessage("invalid_amount"));
        }
        String cleanedInput = input.trim().replace(",", ".");
        try {
            if (cleanedInput.matches("^[0-9]+(\\.[0-9]+)?$")) {
                return Double.parseDouble(cleanedInput);
            }
            return this.parseWithAbbreviations(cleanedInput);
        }
        catch (Exception e) {
            throw new NumberFormatException(this.langManager.getMessage("invalid_amount") + " (" + e.getMessage() + ")");
        }
    }

    private double parseWithAbbreviations(String input) throws NumberFormatException {
        Matcher matcher = this.numberPattern.matcher(input);
        if (matcher.matches()) {
            String numberPart = matcher.group(1);
            String abbreviationPart = matcher.group(3).toLowerCase();
            try {
                double number = Double.parseDouble(numberPart);
                Double multiplier = this.abbreviationMultipliers.get(abbreviationPart);
                if (multiplier != null) {
                    return number * multiplier;
                }
            }
            catch (NumberFormatException number) { CoreLog.debug("MoneyManager", number); }
        }
        for (Map.Entry<String, Double> entry : this.abbreviationMultipliers.entrySet()) {
            String abbr = entry.getKey();
            if (!input.toLowerCase().endsWith(abbr)) continue;
            String numberStr = input.substring(0, input.length() - abbr.length());
            try {
                double number = Double.parseDouble(numberStr);
                return number * entry.getValue();
            }
            catch (NumberFormatException numberFormatException) { CoreLog.debug("MoneyManager", numberFormatException); }
        }
        throw new NumberFormatException();
    }

    public boolean isValidNumber(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }
        try {
            this.parseNumber(input);
            return true;
        }
        catch (NumberFormatException e) {
            return false;
        }
    }

    public String getUsageExamples() {
        StringBuilder examples = new StringBuilder();
        for (Map.Entry<String, Double> entry : this.abbreviationMultipliers.entrySet()) {
            if (!entry.getKey().equals(entry.getKey().toLowerCase())) continue;
            examples.append("1").append(entry.getKey()).append(" (").append(this.formatNumber(entry.getValue())).append("), ");
        }
        if (examples.length() > 0) {
            examples.setLength(examples.length() - 2);
        }
        return this.langManager.getNumberUsage(examples.toString());
    }

    private String formatNumber(double number) {
        if (number >= 1.0E12) {
            return number / 1.0E12 + " Billionen";
        }
        if (number >= 1.0E9) {
            return number / 1.0E9 + " Milliarden";
        }
        if (number >= 1000000.0) {
            return number / 1000000.0 + " Millionen";
        }
        if (number >= 1000.0) {
            return number / 1000.0 + " Tausend";
        }
        return String.valueOf((int)number);
    }

    public void setBalance(OfflinePlayer player, double amount) {
        this.setBalance(player.getUniqueId(), player.getName(), amount);
    }

    public void setBalance(Player player, double amount) {
        this.setBalance(player.getUniqueId(), player.getName(), amount);
    }

    public boolean transfer(Player from, Player to, double amount, String reason) {
        return this.transfer(from.getUniqueId(), from.getName(), to.getUniqueId(), to.getName(), amount, reason);
    }

    public double getBalance(Player player) {
        return this.getBalance((OfflinePlayer)player);
    }

    public boolean has(Player player, double amount) {
        return this.has((OfflinePlayer)player, amount);
    }

    public EconomyResponse withdrawPlayer(Player player, double amount) {
        return this.withdrawPlayer((OfflinePlayer)player, amount);
    }

    public EconomyResponse depositPlayer(Player player, double amount) {
        return this.depositPlayer((OfflinePlayer)player, amount);
    }

    public void saveAllData() {
        this.dataManager.saveAllData();
        this.balanceCache.clear();
    }

    public void unloadPlayerData(UUID uuid) {
        this.dataManager.unloadPlayerData(uuid);
        this.balanceCache.remove(uuid);
    }

    public void cleanup() {
        this.dataManager.unloadAllData();
        this.balanceCache.clear();
        this.abbreviationMultipliers.clear();
    }

    public List<String> getAllPlayerNames() {
        return this.dataManager.getAllPlayerNames();
    }

    private double getBalanceDirect(UUID uUID, String string) {
        return this.dataManager.getBalanceAtomic(uUID, string);
    }

    private boolean depositDirect(UUID uUID, String string, double d, String string2) {
        if (!this.dataManager.depositAtomic(uUID, string, d)) {
            return false;
        }
        this.balanceCache.remove(uUID);
        if (this.configManager.isSavePaymentHistoryEnabled()) {
            DataManager.PlayerData playerData = this.getPlayerDataDirect(uUID, string);
            playerData.addPaymentRecord(new DataManager.PaymentRecord(DataManager.PaymentRecord.PaymentType.ADMIN_GIVE, null, "SYSTEM", uUID, string, d, string2 != null ? string2 : "Income Deposit"));
        }
        return true;
    }

    private boolean withdrawDirect(UUID uUID, String string, double d, String string2) {
        if (!this.dataManager.tryWithdraw(uUID, string, d)) {
            return false;
        }
        this.balanceCache.remove(uUID);
        if (this.configManager.isSavePaymentHistoryEnabled()) {
            DataManager.PlayerData playerData = this.getPlayerDataDirect(uUID, string);
            playerData.addPaymentRecord(new DataManager.PaymentRecord(DataManager.PaymentRecord.PaymentType.ADMIN_TAKE, uUID, string, null, "SYSTEM", d, string2 != null ? string2 : "Outgoing Withdrawal"));
        }
        return true;
    }

    public void setBalance(UUID uUID, String string, double d) {
        if (!this.dataManager.setBalanceAtomic(uUID, string, d)) {
            return;
        }
        this.balanceCache.remove(uUID);
        if (this.configManager.isSavePaymentHistoryEnabled()) {
            DataManager.PlayerData playerData = this.getPlayerDataDirect(uUID, string);
            playerData.addPaymentRecord(new DataManager.PaymentRecord(DataManager.PaymentRecord.PaymentType.ADMIN_SET, null, "", uUID, string, d, "Balance set to " + d));
        }
    }

    public boolean transfer(UUID uUID, String string, UUID uUID2, String string2, double d, String string3) {
        if (!this.dataManager.transferAtomic(uUID, string, uUID2, string2, d)) {
            return false;
        }
        this.balanceCache.remove(uUID);
        this.balanceCache.remove(uUID2);
        if (this.configManager.isSavePaymentHistoryEnabled()) {
            DataManager.PlayerData playerData = this.getPlayerDataDirect(uUID, string);
            DataManager.PlayerData playerData2 = this.getPlayerDataDirect(uUID2, string2);
            DataManager.PaymentRecord paymentRecord = new DataManager.PaymentRecord(DataManager.PaymentRecord.PaymentType.PAY, uUID, string, uUID2, string2, d, string3 != null ? string3 : "Player Transfer");
            playerData.addPaymentRecord(paymentRecord);
            playerData2.addPaymentRecord(paymentRecord);
        }
        return true;
    }

    @Override
    public double getBalance(OfflinePlayer offlinePlayer) {
        if (offlinePlayer == null) {
            return 0.0;
        }
        return this.dataManager.getBalanceAtomic(offlinePlayer.getUniqueId(), offlinePlayer.getName());
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer offlinePlayer, double d) {
        String string;
        if (offlinePlayer == null) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "Player not found");
        }
        if (!(d >= 0.0) || !Double.isFinite(d)) {
            return new EconomyResponse(0.0, this.getBalance(offlinePlayer), EconomyResponse.ResponseType.FAILURE, this.langManager.getAmountPositive());
        }
        UUID uUID = offlinePlayer.getUniqueId();
        if (!this.withdrawDirect(uUID, string = offlinePlayer.getName(), d, "Outgoing Withdrawal")) {
            return new EconomyResponse(0.0, this.getBalanceDirect(uUID, string), EconomyResponse.ResponseType.FAILURE, this.langManager.getNotEnoughMoney());
        }
        double d2 = this.getBalanceDirect(uUID, string);
        return new EconomyResponse(d, d2, EconomyResponse.ResponseType.SUCCESS, null);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer offlinePlayer, double d) {
        String string;
        if (offlinePlayer == null) {
            return new EconomyResponse(0.0, 0.0, EconomyResponse.ResponseType.FAILURE, "Player not found");
        }
        if (!(d >= 0.0) || !Double.isFinite(d)) {
            return new EconomyResponse(0.0, this.getBalance(offlinePlayer), EconomyResponse.ResponseType.FAILURE, this.langManager.getAmountPositive());
        }
        UUID uUID = offlinePlayer.getUniqueId();
        if (!this.depositDirect(uUID, string = offlinePlayer.getName(), d, "Income Deposit")) {
            return new EconomyResponse(0.0, this.getBalanceDirect(uUID, string), EconomyResponse.ResponseType.FAILURE, "Deposit failed");
        }
        double d2 = this.getBalanceDirect(uUID, string);
        return new EconomyResponse(d, d2, EconomyResponse.ResponseType.SUCCESS, null);
    }
}

