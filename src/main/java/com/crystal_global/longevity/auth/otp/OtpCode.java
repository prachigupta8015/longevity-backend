package com.crystal_global.longevity.auth.otp;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "otp_codes")
class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "mobile_number", nullable = false)
    private String mobileNumber;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "ip_address", nullable = false)
    private String ipAddress;

    @Column(nullable = false)
    private int attempts; // wrong guesses so far

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    protected OtpCode() {
        // for JPA
    }

    OtpCode(String mobileNumber, String codeHash, String ipAddress, Duration ttl) {
        this.mobileNumber = mobileNumber;
        this.codeHash = codeHash;
        this.ipAddress = ipAddress;
        this.createdAt = Instant.now();
        this.expiresAt = createdAt.plus(ttl);
    }

    boolean isUsable(int maxAttempts) {
        return !isConsumed() && attempts < maxAttempts && Instant.now().isBefore(expiresAt);
    }

    boolean isConsumed() {
        return consumedAt != null;
    }

    void countWrongAttempt() {
        attempts++;
    }

    void consume() {
        consumedAt = Instant.now();
    }

    String getCodeHash() {
        return codeHash;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
