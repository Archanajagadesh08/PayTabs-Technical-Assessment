package com.paytabs.backend;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface CardRepository extends JpaRepository<Card, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c where c.cardFingerprint = :fingerprint")
    Optional<Card> findByCardFingerprintForUpdate(@Param("fingerprint") String fingerprint);
}
