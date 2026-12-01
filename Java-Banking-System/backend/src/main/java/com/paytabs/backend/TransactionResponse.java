package com.paytabs.backend;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        boolean success,
        String responseCode,
        String message,
        String transactionId,
        String cardNumber,
        String type,
        BigDecimal amount,
        BigDecimal balance,
        String status,
        LocalDateTime timestamp
) {}
