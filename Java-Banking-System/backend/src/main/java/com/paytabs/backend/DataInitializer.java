package com.paytabs.backend;

import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seedDemoCards(CardRepository cardRepository, CardNumberCrypto cardNumberCrypto) {
        return args -> {
            seedCard(cardRepository, cardNumberCrypto, "4123456789012345", "Olivia Carter",
                    "1234", "1500.00");
            seedCard(cardRepository, cardNumberCrypto, "4123456789012346", "Ethan Davis",
                    "5678", "850.00");
        };
    }

    private void seedCard(CardRepository repository, CardNumberCrypto crypto, String cardNumber,
                          String cardHolder, String demoPin, String openingBalance) {
        String fingerprint = crypto.fingerprint(cardNumber);
        if (!repository.existsById(fingerprint)) {
            repository.save(new Card(fingerprint, crypto.encrypt(cardNumber), cardHolder,
                    PinHasher.sha256(demoPin), new BigDecimal(openingBalance), "ACTIVE"));
        }
    }
}
