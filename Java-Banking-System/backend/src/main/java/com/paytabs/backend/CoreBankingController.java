package com.paytabs.backend;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CoreBankingController {
    private final CoreBankingService coreBankingService;

    public CoreBankingController(CoreBankingService coreBankingService) {
        this.coreBankingService = coreBankingService;
    }

    @PostMapping("/process")
    public ResponseEntity<TransactionResponse> process(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.ok(coreBankingService.process(request));
    }
}
