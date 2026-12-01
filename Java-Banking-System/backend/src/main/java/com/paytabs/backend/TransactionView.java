package com.paytabs.backend;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionView(
        String transactionId,
        String cardNumber,
        String type,
        BigDecimal amount,
        String status,
        String responseCode,
        String message,
        LocalDateTime createdAt
) {
    public static TransactionView from(BankTransaction tx) {
        return new TransactionView(tx.getTransactionId(), tx.getCardNumber(), tx.getType(),
                tx.getAmount(), tx.getStatus(), tx.getResponseCode(), tx.getMessage(), tx.getCreatedAt());
    }
}
