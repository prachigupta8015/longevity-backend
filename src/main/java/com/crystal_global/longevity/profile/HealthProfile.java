package com.crystal_global.longevity.profile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

/** Body details of one member. Name, date of birth and gender are on Member. */
@Entity
@Table(name = "health_profiles")
public class HealthProfile {

    @Id
    @Column(name = "member_id")
    private UUID memberId;

    @Column(name = "height_cm", nullable = false)
    private BigDecimal heightCm;

    @Column(name = "weight_kg", nullable = false)
    private BigDecimal weightKg;

    @Enumerated(EnumType.STRING)
    @Column(name = "blood_group")
    private BloodGroup bloodGroup;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected HealthProfile() {
    }

    HealthProfile(UUID memberId) {
        this.memberId = memberId;
    }

    void update(BigDecimal heightCm, BigDecimal weightKg, BloodGroup bloodGroup) {
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.bloodGroup = bloodGroup;
        this.updatedAt = Instant.now();
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public BloodGroup getBloodGroup() {
        return bloodGroup;
    }
}
