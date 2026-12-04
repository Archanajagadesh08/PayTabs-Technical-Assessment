
package com.paytabs.backend;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** System 2: core card, PIN, balance and transaction processing. */
@Service
public class CoreBankingService {
    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final CardNumberCrypto cardNumberCrypto;

    public CoreBankingService(CardRepository cardRepository, TransactionRepository transactionRepository,
                              CardNumberCrypto cardNumberCrypto) {
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
        this.cardNumberCrypto = cardNumberCrypto;
    }

    @Transactional
    public TransactionResponse process(TransactionRequest request) {
        // Validate the transaction type and amount before accessing the card.
        String type = normalizeType(request.type());
        if (!type.equals("withdraw") && !type.equals("topup")) {
            return decline(request, null, "12", "Unsupported transaction type");
        }
        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            return decline(request, null, "12", "Amount must be greater than zero");
        }

        // Use the keyed fingerprint to find the card without querying by plaintext PAN.
        String cardFingerprint = cardNumberCrypto.fingerprint(request.cardNumber());

        // Lock the card row while processing to prevent concurrent balance updates.
        Card card = cardRepository.findByCardFingerprintForUpdate(cardFingerprint).orElse(null);
        if (card == null) return decline(request, null, "05", "Invalid card");

        // Only active cards are permitted to perform transactions.
        if (!"ACTIVE".equalsIgnoreCase(card.getStatus())) {
            return decline(request, card, "05", "Card is not active");
        }

        // Verify the submitted PIN against its stored hash; never store the plaintext PIN.
        if (!PinHasher.matches(request.pin(), card.getPinHash())) {
            return decline(request, card, "06", "Invalid PIN");
        }

        // Normalize the transaction amount to two decimal places for currency calculations.
        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance;

        if (type.equals("withdraw")) {
            // Prevent withdrawals that exceed the available account balance.
            if (card.getBalance().compareTo(amount) < 0) {
                return decline(request, card, "51", "Insufficient balance");
            }
            newBalance = card.getBalance().subtract(amount);
        } else {
            // Top-ups increase the existing balance by the requested amount.
            newBalance = card.getBalance().add(amount);
        }

        // Persist the updated balance before recording the approved transaction.
        card.setBalance(newBalance);
        cardRepository.save(card);
        return approve(request, type, amount, newBalance);
    }

    @Transactional
    public TransactionResponse decline(TransactionRequest request, Card card, String code, String message) {
        String type = request.type() == null ? "unknown" : normalizeType(request.type());
        BigDecimal amount = request.amount() == null ? BigDecimal.ZERO : request.amount();
        String id = newTransactionId();
        LocalDateTime now = LocalDateTime.now();
        String cardNumber = request.cardNumber();

        // Store a keyed fingerprint and masked card number instead of the full card number.
        String fingerprint = hasCardNumber(cardNumber) ? cardNumberCrypto.fingerprint(cardNumber) : null;
        String maskedCardNumber = cardNumberCrypto.mask(cardNumber);

        // Record declined attempts so they remain visible in the transaction history.
        transactionRepository.save(new BankTransaction(id, fingerprint, maskedCardNumber, type, amount,
                "DECLINED", code, message, now));

        BigDecimal currentBalance = card == null ? null : card.getBalance();
        return new TransactionResponse(false, code, message, id, maskedCardNumber,
                type, amount, currentBalance, "DECLINED", now);
    }

    private TransactionResponse approve(TransactionRequest request, String type, BigDecimal amount, BigDecimal balance) {
        String id = newTransactionId();
        LocalDateTime now = LocalDateTime.now();
        String fingerprint = cardNumberCrypto.fingerprint(request.cardNumber());
        String maskedCardNumber = cardNumberCrypto.mask(request.cardNumber());

        // Save the approved transaction with its response code and resulting balance.
        transactionRepository.save(new BankTransaction(id, fingerprint, maskedCardNumber, type, amount,
                "APPROVED", "00", "Transaction approved", now));

        return new TransactionResponse(true, "00", "Transaction approved", id, maskedCardNumber,
                type, amount, balance, "APPROVED", now);
    }

    private String newTransactionId() {
        // Generate a unique reference for each transaction.
        return "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private String normalizeType(String type) {
        return type == null ? "unknown" : type.trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasCardNumber(String cardNumber) {
        return cardNumber != null && !cardNumber.isBlank();
    }
}
