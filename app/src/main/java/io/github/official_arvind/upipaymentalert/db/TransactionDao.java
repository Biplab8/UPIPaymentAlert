package io.github.official_arvind.upipaymentalert.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface TransactionDao {

    @Insert
    void insert(Transaction transaction);

    @Query("DELETE FROM transactions WHERE id = :id")
    void deleteById(int id);

    @Query("UPDATE transactions SET status = 'CONFIRMED' WHERE id = :id")
    void confirmById(int id);

    // Home: Today's confirmed transactions
    @Query("SELECT * FROM transactions WHERE status = 'CONFIRMED' AND timestamp >= :startOfDay ORDER BY timestamp DESC")
    List<Transaction> getTodayTransactions(long startOfDay);

    // All Transactions
    @Query("SELECT * FROM transactions WHERE status = 'CONFIRMED' ORDER BY timestamp DESC")
    List<Transaction> getAllConfirmed();

    // Search by sender/payee or source app
    @Query("SELECT * FROM transactions WHERE status = 'CONFIRMED' AND (senderOrPayee LIKE '%' || :query || '%' OR sourceApp LIKE '%' || :query || '%') ORDER BY timestamp DESC")
    List<Transaction> searchTransactions(String query);

    // Review tab: pending payments
    @Query("SELECT * FROM transactions WHERE status = 'PENDING_REVIEW' ORDER BY timestamp DESC")
    List<Transaction> getPendingReview();

    // Totals for This Week / This Month / Insights (type = 'CREDIT' or 'DEBIT')
    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE status = 'CONFIRMED' AND type = :type AND timestamp >= :since")
    double getTotalSince(String type, long since);

    @Query("SELECT COUNT(*) FROM transactions WHERE status = 'CONFIRMED' AND type = :type AND timestamp >= :since")
    int getCountSince(String type, long since);

    // Net balance (All Credits - All Debits)
    @Query("SELECT COALESCE(SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE -amount END), 0) FROM transactions WHERE status = 'CONFIRMED'")
    double getNetBalance();
}
