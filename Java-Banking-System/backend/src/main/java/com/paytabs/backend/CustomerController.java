
package com.paytabs.backend;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    // The demo customer account is intentionally mapped to one seeded card.
    private static final String CUSTOMER_CARD_NUMBER = "4123456789012345";

    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionGatewayService gatewayService;
    private final CardNumberCrypto cardNumberCrypto;

    public CustomerController(CardRepository cardRepository, TransactionRepository transactionRepository,
                              TransactionGatewayService gatewayService, CardNumberCrypto cardNumberCrypto) {
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
        this.gatewayService = gatewayService;
        this.cardNumberCrypto = cardNumberCrypto;
    }

    @GetMapping("/dashboard")
    public CustomerDashboardResponse dashboard(Principal principal) {
        // Ensure the authenticated user is authorized to access the demo customer dashboard.
        requireDemoCustomer(principal);

        String cardFingerprint = cardNumberCrypto.fingerprint(CUSTOMER_CARD_NUMBER);
        Card card = cardRepository.findById(cardFingerprint)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer card not found"));

        // Retrieve the customer's transaction history in reverse chronological order.
        List<TransactionView> history = transactionRepository
                .findByCardFingerprintOrderByCreatedAtDesc(cardFingerprint)
                .stream().map(TransactionView::from).toList();

        // Decrypt the card number only when needed, then mask it before returning the response.
        String plainCardNumber = cardNumberCrypto.decrypt(card.getEncryptedCardNumber());
        return new CustomerDashboardResponse(cardNumberCrypto.mask(plainCardNumber), card.getCardHolder(),
                card.getBalance(), card.getStatus(), history);
    }

    @PostMapping("/topup")
    public TransactionResponse topUp(Principal principal, @Valid @RequestBody TopUpRequest request) {
        // Restrict top-up requests to the authenticated demo customer.
        requireDemoCustomer(principal);

        // Route the top-up through the transaction gateway for normal validation and processing.
        return gatewayService.submit(new TransactionRequest(CUSTOMER_CARD_NUMBER,
                request.pin(), request.amount(), "topup"));
    }

    private void requireDemoCustomer(Principal principal) {
        // Reject unauthenticated users and accounts not mapped to the demo customer card.
        if (principal == null || !"customer".equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Customer account is not mapped to a demo card");
        }
    }
}
