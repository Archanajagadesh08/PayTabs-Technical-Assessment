package com.paytabs.backend;

import java.math.BigDecimal;
import java.util.List;

public record CustomerDashboardResponse(
        String cardNumber, String cardHolder, BigDecimal balance,
        String status, List<TransactionView> transactions
) {}
