package com.crystal_global.longevity.auth.otp;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "registration_tokens")
class RegistrationToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "mobile_number", nullable = false)
    private String mobileNumber;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected RegistrationToken() {
        // for JPA
    }

    RegistrationToken(String mobileNumber, String tokenHash, Instant expiresAt) {
        this.mobileNumber = mobileNumber;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    String getMobileNumber() {
        return mobileNumber;
    }
}
