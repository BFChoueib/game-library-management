package model;

import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.UUID;

public class Transaction {
    private String transactionId;
    private String username;
    private String gameId;
    private Date transactionDate;
    private double amount;

    public Transaction(String transactionId, String username, String gameId, double amount) {
        this(transactionId, username, gameId, amount, new Date());
    }

    public Transaction(String transactionId, String username, String gameId, double amount, Date transactionDate) {
        this.transactionId = transactionId;
        this.username = username;
        this.gameId = gameId;
        this.amount = amount;
        this.transactionDate = transactionDate != null ? new Date(transactionDate.getTime()) : new Date();
    }

    /**
     * Generates a short, unique transaction identifier that fits the
     * {@code VARCHAR(20)} column (for example {@code T8F3A1B2C4D5E}).
     */
    public static String generateId() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        return "T" + suffix;
    }

    public String getTransactionId() { return transactionId; }
    public String getUsername() { return username; }
    public String getGameId() { return gameId; }
    public Date getTransactionDate() { return new Date(transactionDate.getTime()); }
    public double getAmount() { return amount; }

    @Override
    public String toString() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return String.format("Transaction ID: %s | User: %s | Game ID: %s | Amount: $%.2f | Date: %s",
                           transactionId, username, gameId, amount, dateFormat.format(transactionDate));
    }
}
