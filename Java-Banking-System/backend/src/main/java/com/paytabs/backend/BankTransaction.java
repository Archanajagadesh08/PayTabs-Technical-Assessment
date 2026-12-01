package com.paytabs.backend;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions")
public class BankTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false, unique = true, length = 40)
    private String transactionId;

    @Column(name = "card_number", nullable = false, length = 32)
    private String cardNumber;

    @Column(name = "transaction_type", nullable = false, length = 20)
    private String type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "response_code", nullable = false, length = 8)
    private String responseCode;

    @Column(nullable = false, length = 180)
    private String message;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected BankTransaction() {}

    public BankTransaction(String transactionId, String cardNumber, String type,
                           BigDecimal amount, String status, String responseCode,
                           String message, LocalDateTime createdAt) {
        this.transactionId = transactionId;
        this.cardNumber = cardNumber;
        this.type = type;
        this.amount = amount;
        this.status = status;
        this.responseCode = responseCode;
        this.message = message;
        this.createdAt = createdAt;
    }

    public String getTransactionId() { return transactionId; }
    public String getCardNumber() { return cardNumber; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getResponseCode() { return responseCode; }
    public String getMessage() { return message; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
