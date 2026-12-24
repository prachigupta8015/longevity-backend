package com.crystal_global.longevity.profile.dto;

import java.math.BigDecimal;

import com.crystal_global.longevity.profile.BloodGroup;
import com.crystal_global.longevity.profile.HealthProfile;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Empty until the profile has been filled in. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HealthProfileResponse(BigDecimal heightCm, BigDecimal weightKg, BloodGroup bloodGroup) {

    public static final HealthProfileResponse EMPTY = new HealthProfileResponse(null, null, null);

    public static HealthProfileResponse from(HealthProfile profile) {
        return new HealthProfileResponse(profile.getHeightCm(), profile.getWeightKg(), profile.getBloodGroup());
    }
}
