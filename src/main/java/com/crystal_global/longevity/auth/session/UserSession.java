package com.crystal_global.longevity.auth.session;

import java.time.Instant;
import java.util.UUID;

import com.crystal_global.longevity.user.User;

import jakarta.persistence.*;

/** One signed-in device. */
@Entity
@Table(name = "user_sessions")
class UserSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String platform; // "ios" or "android"

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected UserSession() {
        // for JPA
    }

    UserSession(User user, String platform, Instant expiresAt) {
        this.user = user;
        this.platform = platform;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    boolean isActive() {
        return revokedAt == null && Instant.now().isBefore(expiresAt);
    }

    void extendTo(Instant newExpiry) {
        expiresAt = newExpiry;
    }

    void revoke() {
        revokedAt = Instant.now();
    }

    UUID getId() {
        return id;
    }

    User getUser() {
        return user;
    }
}
