package com.crystal_global.longevity.auth.session;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    @Modifying // the database deletes their refresh tokens too
    @Query("DELETE FROM UserSession s WHERE s.expiresAt < :now")
    void deleteExpired(Instant now);
}
