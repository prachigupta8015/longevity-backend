package com.crystal_global.longevity.profile.dto;

import java.math.BigDecimal;

import com.crystal_global.longevity.profile.BloodGroup;

import jakarta.validation.constraints.*;

/** Replaces the whole profile; leaving out bloodGroup clears it. */
public record HealthProfileRequest(
        @NotNull @DecimalMin("30") @DecimalMax("250") @Digits(integer = 3, fraction = 1) BigDecimal heightCm,
        @NotNull @DecimalMin("1") @DecimalMax("400") @Digits(integer = 3, fraction = 1) BigDecimal weightKg,
        BloodGroup bloodGroup
) {
}
