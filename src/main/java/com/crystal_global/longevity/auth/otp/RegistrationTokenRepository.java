package com.crystal_global.longevity.auth.otp;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

interface RegistrationTokenRepository extends JpaRepository<RegistrationToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE) // two sign-ups with one token: the second waits, then finds nothing
    Optional<RegistrationToken> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);

    @Modifying
    @Query("DELETE FROM RegistrationToken t WHERE t.mobileNumber = :mobileNumber")
    void deleteForNumber(String mobileNumber);

    @Modifying
    @Query("DELETE FROM RegistrationToken t WHERE t.expiresAt < :now")
    void deleteExpired(Instant now);
}
