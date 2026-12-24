package com.crystal_global.longevity.auth.session;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "refresh_tokens")
class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id")
    private UserSession session;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "used_at")
    private Instant usedAt;

    protected RefreshToken() {
        // for JPA
    }

    RefreshToken(UserSession session, String tokenHash) {
        this.session = session;
        this.tokenHash = tokenHash;
    }

    boolean isUsed() {
        return usedAt != null;
    }

    void markUsed() {
        usedAt = Instant.now();
    }

    UserSession getSession() {
        return session;
    }
}
