package com.paytabs.backend;

import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class GatewayController {
    private final TransactionGatewayService gatewayService;

    public GatewayController(TransactionGatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @PostMapping("/transaction")
    public ResponseEntity<TransactionResponse> transact(
            Principal principal, @Valid @RequestBody TransactionRequest request) {
        // The demo customer may only top up the one card linked to their account.
        if (principal != null && "customer".equals(principal.getName())) {
            boolean ownCard = "4123456789012345".equals(request.cardNumber());
            boolean isTopUp = "topup".equalsIgnoreCase(request.type());
            if (!ownCard || !isTopUp) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Customers may top up only their linked card");
            }
        }
        return ResponseEntity.ok(gatewayService.submit(request));
    }
}
