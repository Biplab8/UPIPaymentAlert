package io.github.official_arvind.upipaymentalert.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "transactions")
public class Transaction {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public double amount;
    public String type;          // "CREDIT" or "DEBIT"
    public String senderOrPayee; // e.g., "Swiggy" or sender name
    public String sourceApp;     // e.g., "FamPay", "GPay", "Manual"
    public String packageName;   // e.g., "com.fampay.in"
    public String accountName;   // e.g., "Main Account"
    public String utrId;         // Reference / UTR ID (nullable)
    public String rawMessage;    // Original notification/SMS for "View alert"
    public String status;        // "CONFIRMED" or "PENDING_REVIEW"
    public long timestamp;       // Epoch millis
}
