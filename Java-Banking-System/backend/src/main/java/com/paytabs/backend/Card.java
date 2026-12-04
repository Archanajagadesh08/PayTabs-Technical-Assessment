
package com.paytabs.backend;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

// Represents a bank card and its account details in the database.
@Entity
@Table(name = "bank_cards")
public class Card {
    /** Keyed HMAC fingerprint used as the stable primary key; it is not the card number. */
    @Id
    @Column(name = "card_fingerprint", length = 64, nullable = false, updatable = false)
    private String cardFingerprint;

    /** AES-256-GCM ciphertext containing the card number. */
    @Column(name = "encrypted_card_number", nullable = false, length = 512, updatable = false)
    private String encryptedCardNumber;

    @Column(name = "card_holder", nullable = false, length = 120)
    private String cardHolder;

    // Only the SHA-256 digest is stored. Plaintext PINs are never persisted.
    @Column(name = "pin_hash", nullable = false, length = 64)
    private String pinHash;

    // BigDecimal provides precise decimal arithmetic for account balances.
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    // Indicates whether the card is active or blocked.
    @Column(nullable = false, length = 16)
    private String status;

    // Enables optimistic locking to detect conflicting concurrent updates.
    @Version
    private Long version;

    // Required by JPA when loading card records from the database.
    protected Card() {}

    public Card(String cardFingerprint, String encryptedCardNumber, String cardHolder,
                String pinHash, BigDecimal balance, String status) {
        this.cardFingerprint = cardFingerprint;
        this.encryptedCardNumber = encryptedCardNumber;
        this.cardHolder = cardHolder;
        this.pinHash = pinHash;
        this.balance = balance;
        this.status = status;
    }

    public String getCardFingerprint() { return cardFingerprint; }
    public String getEncryptedCardNumber() { return encryptedCardNumber; }
    public String getCardHolder() { return cardHolder; }
    public String getPinHash() { return pinHash; }
    public BigDecimal getBalance() { return balance; }
    public String getStatus() { return status; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
