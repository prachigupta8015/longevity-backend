package com.crystal_global.longevity.auth.session;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE) // two refreshes with one token: the second waits, then sees it is used
    Optional<RefreshToken> findByTokenHash(String tokenHash);
}
