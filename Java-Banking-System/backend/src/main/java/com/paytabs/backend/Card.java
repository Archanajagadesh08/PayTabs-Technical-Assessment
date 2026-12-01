package com.paytabs.backend;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "bank_cards")
public class Card {
    @Id
    @Column(name = "card_number", length = 32, nullable = false, updatable = false)
    private String cardNumber;

    @Column(name = "card_holder", nullable = false, length = 120)
    private String cardHolder;

    // Only the SHA-256 digest is stored. Plaintext PINs are never persisted.
    @Column(name = "pin_hash", nullable = false, length = 64)
    private String pinHash;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, length = 16)
    private String status;

    @Version
    private Long version;

    protected Card() {}

    public Card(String cardNumber, String cardHolder, String pinHash,
                BigDecimal balance, String status) {
        this.cardNumber = cardNumber;
        this.cardHolder = cardHolder;
        this.pinHash = pinHash;
        this.balance = balance;
        this.status = status;
    }

    public String getCardNumber() { return cardNumber; }
    public String getCardHolder() { return cardHolder; }
    public String getPinHash() { return pinHash; }
    public BigDecimal getBalance() { return balance; }
    public String getStatus() { return status; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
