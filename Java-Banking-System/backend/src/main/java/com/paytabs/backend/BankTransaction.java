
package com.paytabs.backend;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// Maps each approved or declined banking transaction to the database ledger.
@Entity
@Table(name = "bank_transactions")
public class BankTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique reference used to identify and track each transaction.
    @Column(name = "transaction_id", nullable = false, unique = true, length = 40)
    private String transactionId;

    /** Keyed HMAC reference used to associate the transaction with a card. */
    @Column(name = "card_fingerprint", length = 64)
    private String cardFingerprint;

    /** Only a masked PAN is retained in the transaction ledger. */
    @Column(name = "card_number", nullable = false, length = 32)
    private String cardNumber;

    @Column(name = "transaction_type", nullable = false, length = 20)
    private String type;

    // BigDecimal avoids floating-point precision issues in monetary values.
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    // Stores whether the transaction was approved or declined.
    @Column(nullable = false, length = 16)
    private String status;

    // Retains the processing result code for transaction auditing.
    @Column(name = "response_code", nullable = false, length = 8)
    private String responseCode;

    @Column(nullable = false, length = 180)
    private String message;

    // Records when the transaction was processed.
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // Required by JPA when loading entity objects from the database.
    protected BankTransaction() {}

    public BankTransaction(String transactionId, String cardFingerprint, String maskedCardNumber,
                           String type, BigDecimal amount, String status, String responseCode,
                           String message, LocalDateTime createdAt) {
        this.transactionId = transactionId;
        this.cardFingerprint = cardFingerprint;
        this.cardNumber = maskedCardNumber;
        this.type = type;
        this.amount = amount;
        this.status = status;
        this.responseCode = responseCode;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getTransactionId() { return transactionId; }
    public String getCardFingerprint() { return cardFingerprint; }
    public String getCardNumber() { return cardNumber; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getResponseCode() { return responseCode; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
