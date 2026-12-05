package exe.gurbaksh.auction.manager;

import exe.gurbaksh.core.utils.CoreLog;
import exe.gurbaksh.auction.AuctionHouse;
import exe.gurbaksh.auction.utils.Transaction;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TransactionDataManager {
    private Connection connection;
    private final AuctionHouse plugin = AuctionHouse.getInstance();

    public TransactionDataManager() {
        this.initDatabase();
    }

    private void initDatabase() {
        try {
            File dataFolder = this.plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }
            File dbFile = new File(dataFolder, "Data/storage.db");
            Class.forName("org.sqlite.JDBC");
            this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            this.createTables();
        }
        catch (ClassNotFoundException | SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
    }

    private void createTables() throws SQLException {
        String createTransactionsTable = "    CREATE TABLE IF NOT EXISTS transactions (\n        transaction_id VARCHAR(36) PRIMARY KEY,\n        buyer_uuid VARCHAR(36) NOT NULL,\n        buyer_name VARCHAR(16) NOT NULL,\n        seller_uuid VARCHAR(36) NOT NULL,\n        seller_name VARCHAR(16) NOT NULL,\n        auction_id VARCHAR(36) NOT NULL,\n        item_stack_base64 TEXT NOT NULL,\n        item_name VARCHAR(255) NOT NULL,\n        item_amount INTEGER NOT NULL,\n        price DOUBLE NOT NULL,\n        fee DOUBLE NOT NULL,\n        transaction_time BIGINT NOT NULL,\n        type VARCHAR(10) NOT NULL\n    )\n";
        String createIndexes = "    CREATE INDEX IF NOT EXISTS idx_buyer_uuid ON transactions(buyer_uuid);\n    CREATE INDEX IF NOT EXISTS idx_seller_uuid ON transactions(seller_uuid);\n    CREATE INDEX IF NOT EXISTS idx_auction_id ON transactions(auction_id);\n    CREATE INDEX IF NOT EXISTS idx_transaction_time ON transactions(transaction_time);\n";
        try (Statement stmt = this.connection.createStatement();){
            stmt.execute(createTransactionsTable);
            stmt.execute(createIndexes);
        }
    }

    public void saveTransaction(Transaction transaction) {
        String sql = "    INSERT OR REPLACE INTO transactions (\n        transaction_id, buyer_uuid, buyer_name, seller_uuid, seller_name,\n        auction_id, item_stack_base64, item_name, item_amount,\n        price, fee, transaction_time, type\n    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, transaction.getTransactionId().toString());
            pstmt.setString(2, transaction.getBuyerUUID().toString());
            pstmt.setString(3, transaction.getBuyerName());
            pstmt.setString(4, transaction.getSellerUUID().toString());
            pstmt.setString(5, transaction.getSellerName());
            pstmt.setString(6, transaction.getAuctionId().toString());
            pstmt.setString(7, transaction.getItemStackBase64());
            pstmt.setString(8, transaction.getItemName());
            pstmt.setInt(9, transaction.getItemAmount());
            pstmt.setDouble(10, transaction.getPrice());
            pstmt.setDouble(11, transaction.getFee());
            pstmt.setLong(12, transaction.getTransactionTime());
            pstmt.setString(13, transaction.getType().name());
            pstmt.executeUpdate();
        }
        catch (SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
    }

    public List<Transaction> getPlayerTransactions(UUID playerUUID, int page, int limit) {
        ArrayList<Transaction> transactions = new ArrayList<Transaction>();
        int offset = (page - 1) * limit;
        String sql = "    SELECT * FROM transactions\n    WHERE buyer_uuid = ? OR seller_uuid = ?\n    GROUP BY auction_id\n    ORDER BY transaction_time DESC\n    LIMIT ? OFFSET ?\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, playerUUID.toString());
            pstmt.setInt(3, limit);
            pstmt.setInt(4, offset);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                transactions.add(this.resultSetToTransaction(rs));
            }
        }
        catch (SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
        return transactions;
    }

    public List<Transaction> searchPlayerTransactions(UUID playerUUID, String searchTerm, int page, int limit) {
        ArrayList<Transaction> transactions = new ArrayList<Transaction>();
        int offset = (page - 1) * limit;
        String searchPattern = "%" + searchTerm.toLowerCase() + "%";
        String sql = "    SELECT * FROM transactions\n    WHERE (buyer_uuid = ? OR seller_uuid = ?)\n    AND (LOWER(item_name) LIKE ? OR LOWER(buyer_name) LIKE ? OR LOWER(seller_name) LIKE ?)\n    GROUP BY auction_id\n    ORDER BY transaction_time DESC\n    LIMIT ? OFFSET ?\n";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, playerUUID.toString());
            pstmt.setString(3, searchPattern);
            pstmt.setString(4, searchPattern);
            pstmt.setString(5, searchPattern);
            pstmt.setInt(6, limit);
            pstmt.setInt(7, offset);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                transactions.add(this.resultSetToTransaction(rs));
            }
        }
        catch (SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
        return transactions;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public int getPlayerTransactionCount(UUID playerUUID) {
        String sql = "SELECT COUNT(DISTINCT auction_id) FROM transactions WHERE buyer_uuid = ? OR seller_uuid = ?";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerUUID.toString());
            pstmt.setString(2, playerUUID.toString());
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return 0;
            int n = rs.getInt(1);
            return n;
        }
        catch (SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
        return 0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public double getTotalSpent(UUID playerUUID) {
        PreparedStatement pstmt;
        block7: {
            String sql = "SELECT SUM(price) FROM transactions WHERE buyer_uuid = ? AND type = 'PURCHASE'";
            try {
                double d;
                pstmt = this.connection.prepareStatement(sql);
                try {
                    pstmt.setString(1, playerUUID.toString());
                    ResultSet rs = pstmt.executeQuery();
                    if (!rs.next()) break block7;
                    d = rs.getDouble(1);
                    if (pstmt == null) return d;
                }
                catch (Throwable throwable) {
                    if (pstmt == null) throw throwable;
                    try {
                        pstmt.close();
                        throw throwable;
                    }
                    catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                    throw throwable;
                }
                pstmt.close();
                return d;
            }
            catch (SQLException e) {
                CoreLog.error("TransactionDataManager", e);
                return 0.0;
            }
        }
        if (pstmt == null) return 0.0;
        try {
            pstmt.close();
        }
        catch (SQLException closeError) { CoreLog.debug("TransactionDataManager", closeError); }
        return 0.0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public double getTotalMade(UUID playerUUID) {
        PreparedStatement pstmt;
        block7: {
            String sql = "SELECT SUM(price) FROM transactions WHERE seller_uuid = ? AND type = 'SALE'";
            try {
                double d;
                pstmt = this.connection.prepareStatement(sql);
                try {
                    pstmt.setString(1, playerUUID.toString());
                    ResultSet rs = pstmt.executeQuery();
                    if (!rs.next()) break block7;
                    d = rs.getDouble(1);
                    if (pstmt == null) return d;
                }
                catch (Throwable throwable) {
                    if (pstmt == null) throw throwable;
                    try {
                        pstmt.close();
                        throw throwable;
                    }
                    catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                    throw throwable;
                }
                pstmt.close();
                return d;
            }
            catch (SQLException e) {
                CoreLog.error("TransactionDataManager", e);
                return 0.0;
            }
        }
        if (pstmt == null) return 0.0;
        try {
            pstmt.close();
        }
        catch (SQLException closeError) { CoreLog.debug("TransactionDataManager", closeError); }
        return 0.0;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public UUID getPlayerUUIDByName(String playerName) {
        if (playerName == null) return null;
        if (playerName.isEmpty()) {
            return null;
        }
        String sql = "SELECT DISTINCT buyer_uuid, buyer_name, seller_uuid, seller_name FROM transactions WHERE LOWER(buyer_name) = LOWER(?) OR LOWER(seller_name) = LOWER(?) LIMIT 1";
        try (PreparedStatement pstmt = this.connection.prepareStatement(sql);){
            pstmt.setString(1, playerName);
            pstmt.setString(2, playerName);
            ResultSet rs = pstmt.executeQuery();
            if (!rs.next()) return null;
            String buyerUUID = rs.getString("buyer_uuid");
            String buyerName = rs.getString("buyer_name");
            String sellerUUID = rs.getString("seller_uuid");
            String sellerName = rs.getString("seller_name");
            if (buyerName != null && buyerName.equalsIgnoreCase(playerName) && buyerUUID != null) {
                UUID uUID = UUID.fromString(buyerUUID);
                return uUID;
            }
            if (sellerName == null) return null;
            if (!sellerName.equalsIgnoreCase(playerName)) return null;
            if (sellerUUID == null) return null;
            UUID uUID = UUID.fromString(sellerUUID);
            return uUID;
        }
        catch (SQLException e) {
            CoreLog.error("TransactionDataManager", e);
        }
        return null;
    }

    private Transaction resultSetToTransaction(ResultSet rs) throws SQLException {
        return new Transaction(UUID.fromString(rs.getString("transaction_id")), UUID.fromString(rs.getString("buyer_uuid")), rs.getString("buyer_name"), UUID.fromString(rs.getString("seller_uuid")), rs.getString("seller_name"), UUID.fromString(rs.getString("auction_id")), rs.getString("item_stack_base64"), rs.getString("item_name"), rs.getInt("item_amount"), rs.getDouble("price"), rs.getDouble("fee"), rs.getLong("transaction_time"), Transaction.TransactionType.valueOf(rs.getString("type")));
    }

    public void closeConnection() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                this.connection.close();
            }
        }
        catch (SQLException sQLException) { CoreLog.warn("TransactionDataManager", sQLException); }
    }
}

