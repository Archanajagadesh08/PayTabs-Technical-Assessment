package com.paytabs.backend;

import org.springframework.stereotype.Service;

/** System 1: validates the card range before delegating to System 2. */
@Service
public class TransactionGatewayService {
    private final CoreBankingService coreBankingService;

    public TransactionGatewayService(CoreBankingService coreBankingService) {
        this.coreBankingService = coreBankingService;
    }

    public TransactionResponse submit(TransactionRequest request) {
        if (request.cardNumber() == null || !request.cardNumber().startsWith("4")) {
            return coreBankingService.decline(request, null, "62", "Card range not supported");
        }
        return coreBankingService.process(request);
    }
}
