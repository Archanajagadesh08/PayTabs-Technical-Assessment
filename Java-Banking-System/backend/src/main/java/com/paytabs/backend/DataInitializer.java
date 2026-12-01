package com.paytabs.backend;

import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seedDemoCards(CardRepository cardRepository) {
        return args -> {
            if (!cardRepository.existsById("4123456789012345")) {
                cardRepository.save(new Card("4123456789012345", "Olivia Carter",
                        PinHasher.sha256("1234"), new BigDecimal("1500.00"), "ACTIVE"));
            }
            if (!cardRepository.existsById("4123456789012346")) {
                cardRepository.save(new Card("4123456789012346", "Ethan Davis",
                        PinHasher.sha256("5678"), new BigDecimal("850.00"), "ACTIVE"));
            }
        };
    }
}
