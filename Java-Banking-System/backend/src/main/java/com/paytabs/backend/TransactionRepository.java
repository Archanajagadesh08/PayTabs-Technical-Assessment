package com.paytabs.backend;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<BankTransaction, Long> {
    List<BankTransaction> findAllByOrderByCreatedAtDesc();
    List<BankTransaction> findByCardFingerprintOrderByCreatedAtDesc(String cardFingerprint);
}
