package com.paytabs.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class TransactionGatewayServiceTest {
    @Test
    void routesCardsStartingWithFourToCoreBanking() {
        CoreBankingService core = mock(CoreBankingService.class);
        TransactionGatewayService gateway = new TransactionGatewayService(core);
        TransactionRequest request = new TransactionRequest(
                "4123456789012345", "1234", new BigDecimal("10.00"), "withdraw");
        TransactionResponse approved = new TransactionResponse(
                true, "00", "Transaction approved", "TXN-TEST",
                request.cardNumber(), "withdraw", request.amount(),
                new BigDecimal("1490.00"), "APPROVED", LocalDateTime.now());
        when(core.process(request)).thenReturn(approved);

        gateway.submit(request);

        verify(core).process(request);
        verify(core, never()).decline(any(), any(), any(), any());
    }

    @Test
    void declinesCardRangesThatDoNotStartWithFour() {
        CoreBankingService core = mock(CoreBankingService.class);
        TransactionGatewayService gateway = new TransactionGatewayService(core);
        TransactionRequest request = new TransactionRequest(
                "5123456789012345", "1234", new BigDecimal("10.00"), "withdraw");
        TransactionResponse declined = new TransactionResponse(
                false, "62", "Card range not supported", "TXN-TEST",
                request.cardNumber(), "withdraw", request.amount(), null,
                "DECLINED", LocalDateTime.now());
        when(core.decline(request, null, "62", "Card range not supported")).thenReturn(declined);

        TransactionResponse result = gateway.submit(request);

        assertEquals("62", result.responseCode());
        verify(core).decline(request, null, "62", "Card range not supported");
        verify(core, never()).process(any());
    }
}
